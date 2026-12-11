package ar.com.costoclaro.usuario;

import java.util.List;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.usuario.UsuarioDtos.CambiarPassword;
import ar.com.costoclaro.usuario.UsuarioDtos.CrearUsuario;
import ar.com.costoclaro.usuario.UsuarioDtos.EditarPerfil;
import ar.com.costoclaro.usuario.UsuarioDtos.EditarUsuario;
import ar.com.costoclaro.usuario.UsuarioDtos.UsuarioDto;

/** Historias #5 (perfil) y #7 (usuarios de la empresa). */
@Service
public class UsuarioServicio {

    private final UsuarioRepositorio usuarios;
    private final EmpresaRepositorio empresas;
    private final PasswordEncoder encoder;
    private final EnlacesServicio enlaces;
    private final ar.com.costoclaro.seguridad.JwtService jwt;

    public UsuarioServicio(UsuarioRepositorio usuarios, EmpresaRepositorio empresas, PasswordEncoder encoder,
                           EnlacesServicio enlaces, ar.com.costoclaro.seguridad.JwtService jwt) {
        this.jwt = jwt;
        this.enlaces = enlaces;
        this.usuarios = usuarios;
        this.empresas = empresas;
        this.encoder = encoder;
    }

    @Transactional(readOnly = true)
    public List<UsuarioDto> listar(Long empresaId) {
        return usuarios.findByEmpresaIdOrderByNombre(empresaId).stream().map(UsuarioDto::de).toList();
    }

    /** Criterio 2 de #7: sin contraseña inicial, el usuario recibe un email para crear la suya. */
    @Transactional
    public UsuarioDto crear(Long empresaId, CrearUsuario d) {
        validarRolDeEmpresa(d.rol());
        String email = d.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflicto("Ya existe un usuario con ese email");
        }
        Usuario u = new Usuario();
        u.setEmpresa(empresas.getReferenceById(empresaId));
        u.setNombre(d.nombre().trim());
        u.setEmail(email);
        u.setTelefono(d.telefono());
        u.setRol(d.rol());
        boolean conPassword = d.passwordInicial() != null && !d.passwordInicial().isBlank();
        u.setPasswordHash(encoder.encode(conPassword ? d.passwordInicial() : java.util.UUID.randomUUID().toString()));
        usuarios.save(u);
        String empresa = empresas.findById(empresaId).map(e -> e.getRazonSocial()).orElse(null);
        if (conPassword) {
            enlaces.avisarCuentaCreada(u, empresa);
        } else {
            enlaces.invitar(u, empresa);
        }
        return UsuarioDto.de(usuarios.findById(u.getId()).orElseThrow());
    }

    @Transactional
    public UsuarioDto editar(Long empresaId, Long id, EditarUsuario d) {
        validarRolDeEmpresa(d.rol());
        Usuario u = buscar(empresaId, id);
        String email = d.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(email) && usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflicto("Ya existe un usuario con ese email");
        }
        if (u.getRol() == Rol.ADMIN_EMPRESA && d.rol() != Rol.ADMIN_EMPRESA) {
            validarNoEsUltimoAdmin(empresaId);
        }
        u.setNombre(d.nombre().trim());
        u.setEmail(email);
        u.setTelefono(d.telefono());
        u.setRol(d.rol());
        return UsuarioDto.de(u);
    }

    @Transactional
    public UsuarioDto cambiarEstado(Long empresaId, Long id, boolean activo) {
        Usuario u = buscar(empresaId, id);
        if (!activo && u.getRol() == Rol.ADMIN_EMPRESA && u.isActivo()) {
            validarNoEsUltimoAdmin(empresaId);
        }
        u.setActivo(activo);
        return UsuarioDto.de(u);
    }

    @Transactional(readOnly = true)
    public UsuarioDto perfil(Long usuarioId) {
        return UsuarioDto.de(usuarios.findById(usuarioId).orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado")));
    }

    @Transactional
    public UsuarioDto editarPerfil(Long usuarioId, EditarPerfil d) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado"));
        String email = d.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(email) && usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflicto("Ya existe un usuario con ese email");
        }
        u.setNombre(d.nombre().trim());
        u.setEmail(email);
        u.setTelefono(d.telefono());
        return UsuarioDto.de(u);
    }

    /** Historia #26, criterio 7: solo el administrador de empresa recibe el resumen diario de alertas. */
    @Transactional
    public UsuarioDto cambiarResumenAlertas(Long usuarioId, boolean activo) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado"));
        if (activo && u.getRol() != Rol.ADMIN_EMPRESA) {
            throw ApiException.prohibido("El resumen de alertas por email es para el administrador de la empresa");
        }
        u.setResumenAlertas(activo);
        return UsuarioDto.de(u);
    }

    /**
     * Historia #5, criterios 5 y 6. Se cierran todas las sesiones abiertas y se devuelve un token nuevo para que la sesión
     * actual siga abierta (con la misma duración que tenía: 8 horas o 7 días con "Recordarme").
     */
    @Transactional
    public String cambiarPassword(Long usuarioId, CambiarPassword d, boolean recordarme) {
        Usuario u = usuarios.findById(usuarioId).orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado"));
        if (!encoder.matches(d.actual(), u.getPasswordHash())) {
            throw ApiException.invalido("La contraseña actual no es correcta");
        }
        u.setPasswordHash(encoder.encode(d.nueva()));
        u.cerrarSesiones();
        return jwt.generar(u, recordarme);
    }

    private Usuario buscar(Long empresaId, Long id) {
        return usuarios.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> ApiException.noEncontrado("Usuario no encontrado"));
    }

    private void validarRolDeEmpresa(Rol rol) {
        if (!rol.esDeEmpresa()) {
            throw ApiException.invalido("Ese rol no se puede asignar a un usuario de empresa");
        }
    }

    private void validarNoEsUltimoAdmin(Long empresaId) {
        if (usuarios.countByEmpresaIdAndRolAndActivoTrue(empresaId, Rol.ADMIN_EMPRESA) <= 1) {
            throw ApiException.invalido("No se puede quitar al único administrador activo de la empresa");
        }
    }
}
