package ar.com.costoclaro.auth;

import ar.com.costoclaro.comun.CorreoServicio;
import ar.com.costoclaro.comun.CorreoServicio.Boton;
import ar.com.costoclaro.comun.CorreoServicio.Correo;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.auth.AuthDtos.Login;
import ar.com.costoclaro.auth.AuthDtos.Registro;
import ar.com.costoclaro.auth.AuthDtos.RespuestaSesion;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.admin.RubroRepositorio;
import ar.com.costoclaro.comun.ValidadorCuit;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.seguridad.JwtService;
import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioDtos.UsuarioDto;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

@Service
public class AuthServicio {

    private final RubroRepositorio rubros;

    private static final String CREDENCIALES_INVALIDAS = "Email o contraseña incorrectos";

    private final EmpresaRepositorio empresas;
    private final ParametrosCosteoRepositorio parametros;
    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final CorreoServicio correo;
    private final ar.com.costoclaro.seguridad.TokenRevocadoRepositorio revocados;

    public AuthServicio(EmpresaRepositorio empresas, ParametrosCosteoRepositorio parametros,
                        UsuarioRepositorio usuarios, PasswordEncoder encoder, JwtService jwt, RubroRepositorio rubros,
                        CorreoServicio correo, ar.com.costoclaro.seguridad.TokenRevocadoRepositorio revocados) {
        this.revocados = revocados;
        this.correo = correo;
        this.rubros = rubros;
        this.empresas = empresas;
        this.parametros = parametros;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    /** Historia #2: registro de empresa. Crea la empresa, sus parámetros y el usuario administrador. */
    @Transactional
    public RespuestaSesion registrar(Registro r) {
        String cuit = ValidadorCuit.normalizar(r.cuit());
        if (!ValidadorCuit.esValido(cuit)) {
            throw ApiException.invalido("El CUIT ingresado no es válido");
        }
        if (!rubros.existsByNombreAndActivoTrue(r.rubro())) {
            throw ApiException.invalido("El rubro seleccionado no es válido");
        }
        if (empresas.existsByCuit(cuit)) {
            throw ApiException.conflicto("Ya hay una cuenta registrada con ese CUIT");
        }
        String email = r.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflicto("Ya hay una cuenta registrada con ese email");
        }

        Empresa e = new Empresa();
        e.setRazonSocial(r.razonSocial().trim());
        e.setCuit(cuit);
        e.setRubro(r.rubro());
        e.setLocalidad(r.localidad().trim());
        empresas.save(e);
        parametros.save(new ParametrosCosteo(e));

        Usuario u = new Usuario();
        u.setEmpresa(e);
        u.setNombre(r.nombre().trim());
        u.setEmail(email);
        u.setTelefono(r.telefono());
        u.setRol(Rol.ADMIN_EMPRESA);
        u.setPasswordHash(encoder.encode(r.password()));
        usuarios.save(u);

        // Criterio 6: email de bienvenida
        correo.enviar(new Correo(email, "¡Bienvenido/a a CostoClaro!", "Hola, " + u.getNombre() + ":",
                java.util.List.of("Ya creamos la cuenta de " + e.getRazonSocial() + " en CostoClaro. Tu usuario es " + email + ".",
                        "Para empezar, revisá los parámetros de costeo de tu empresa y cargá tus insumos, la mano de obra "
                                + "y los gastos fijos. Con eso ya podés armar la ficha técnica de tu primer producto y conocer su costo real."),
                new Boton("Ingresar a CostoClaro", correo.enlace("/ingresar")), null));
        return new RespuestaSesion(jwt.generar(u, false), UsuarioDto.de(u));
    }

    /** Historia #3: inicio de sesión con bloqueo tras 5 intentos fallidos. */
    @Transactional(noRollbackFor = ApiException.class)
    public RespuestaSesion ingresar(Login l) {
        Usuario u = usuarios.findByEmailIgnoreCase(l.email().trim())
                .orElseThrow(() -> ApiException.noAutorizado(CREDENCIALES_INVALIDAS));

        if (u.estaBloqueado()) {
            throw new ApiException(HttpStatus.LOCKED,
                    "La cuenta está bloqueada por intentos fallidos. Probá de nuevo en " + Usuario.MINUTOS_BLOQUEO + " minutos.");
        }
        if (!encoder.matches(l.password(), u.getPasswordHash())) {
            u.registrarIntentoFallido();
            throw ApiException.noAutorizado(CREDENCIALES_INVALIDAS);
        }
        if (!u.isActivo()) {
            throw ApiException.prohibido("Tu cuenta está inactiva. Consultá con el administrador de tu empresa.");
        }
        if (u.getEmpresa() != null && !u.getEmpresa().isActiva()) {
            throw ApiException.prohibido("La empresa está suspendida. Contactá al soporte de CostoClaro.");
        }
        u.registrarIngresoExitoso();
        return new RespuestaSesion(jwt.generar(u, l.recordarme()), UsuarioDto.de(u));
    }

    /** Historia #4, criterio 5: el token de la sesión que se cierra deja de valer en el servidor. */
    @Transactional
    public void salir(String token) {
        var t = jwt.leer(token);
        if (t != null && t.jti() != null && !revocados.existsById(t.jti())) {
            revocados.save(new ar.com.costoclaro.seguridad.TokenRevocado(t.jti(),
                    java.time.LocalDateTime.ofInstant(t.vence(), java.time.ZoneId.systemDefault())));
        }
    }

    @Transactional(readOnly = true)
    public UsuarioDto yo(Long usuarioId) {
        return usuarios.findById(usuarioId).map(UsuarioDto::de)
                .orElseThrow(() -> ApiException.noAutorizado("Tu sesión expiró. Ingresá nuevamente."));
    }
}
