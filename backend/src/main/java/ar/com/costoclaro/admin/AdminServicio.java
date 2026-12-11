package ar.com.costoclaro.admin;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.admin.AdminDtos.AsesorDto;
import ar.com.costoclaro.admin.AdminDtos.EmpresaFila;
import ar.com.costoclaro.admin.AdminDtos.GuardarAsesor;
import ar.com.costoclaro.admin.AdminDtos.GuardarRubro;
import ar.com.costoclaro.admin.AdminDtos.Resumen;
import ar.com.costoclaro.admin.AdminDtos.RubroDto;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/** Historia #33: empresas, asesores técnicos y rubros. Solo datos generales, nunca costos (criterio 3). */
@Service
public class AdminServicio {

    private final EmpresaRepositorio empresas;
    private final UsuarioRepositorio usuarios;
    private final RubroRepositorio rubros;
    private final PasswordEncoder encoder;
    private final ar.com.costoclaro.asesoramiento.AccesoAsesorRepositorio accesos;
    private final ar.com.costoclaro.usuario.EnlacesServicio enlaces;

    public AdminServicio(EmpresaRepositorio empresas, UsuarioRepositorio usuarios, RubroRepositorio rubros, PasswordEncoder encoder,
                         ar.com.costoclaro.asesoramiento.AccesoAsesorRepositorio accesos,
                         ar.com.costoclaro.usuario.EnlacesServicio enlaces) {
        this.enlaces = enlaces;
        this.accesos = accesos;
        this.empresas = empresas;
        this.usuarios = usuarios;
        this.rubros = rubros;
        this.encoder = encoder;
    }

    // ---------- Empresas (criterios 1 y 2) ----------

    @Transactional(readOnly = true)
    public Resumen resumen() {
        List<Empresa> todas = empresas.findAll();
        LocalDate inicioMes = LocalDate.now().withDayOfMonth(1);
        long activas = todas.stream().filter(Empresa::isActiva).count();
        long altas = todas.stream().filter(e -> !e.getFechaAlta().toLocalDate().isBefore(inicioMes)).count();
        long usuariosEmpresa = usuarios.findAll().stream().filter(u -> u.getEmpresa() != null && u.isActivo()).count();
        return new Resumen(activas, todas.size() - activas, usuariosEmpresa, usuarios.countByRolAndActivoTrue(Rol.ASESOR), altas);
    }

    @Transactional(readOnly = true)
    public List<EmpresaFila> empresas() {
        return empresas.findAll().stream()
                .sorted((a, b) -> b.getFechaAlta().compareTo(a.getFechaAlta()))
                .map(e -> new EmpresaFila(e.getId(), e.getRazonSocial(), e.getCuit(), e.getRubro(), e.getLocalidad(),
                        usuarios.countByEmpresaId(e.getId()), e.getFechaAlta(), e.isActiva()))
                .toList();
    }

    /** Criterio 2: los usuarios de una empresa suspendida no pueden entrar; sus datos se conservan. */
    @Transactional
    public EmpresaFila cambiarEstado(Long id, boolean activa) {
        Empresa e = empresas.findById(id).orElseThrow(() -> ApiException.noEncontrado("Empresa no encontrada"));
        e.setActiva(activa);
        return new EmpresaFila(e.getId(), e.getRazonSocial(), e.getCuit(), e.getRubro(), e.getLocalidad(),
                usuarios.countByEmpresaId(e.getId()), e.getFechaAlta(), e.isActiva());
    }

    // ---------- Asesores (criterios 4 y 5) ----------

    @Transactional(readOnly = true)
    public List<AsesorDto> asesores() {
        return usuarios.findByRolOrderByNombre(Rol.ASESOR).stream().map(AdminServicio::asesor).toList();
    }

    @Transactional
    public AsesorDto crearAsesor(GuardarAsesor d) {
        String email = d.email().trim().toLowerCase();
        if (usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException.campos(Map.of("email", "Ya existe un usuario con ese email"));
        }
        boolean conPassword = d.passwordInicial() != null && !d.passwordInicial().isBlank();
        Usuario u = new Usuario();
        u.setRol(Rol.ASESOR);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(conPassword ? d.passwordInicial() : java.util.UUID.randomUUID().toString()));
        copiar(u, d);
        usuarios.save(u);
        // Criterio 4 de #33: sin contraseña inicial, el asesor recibe un email para crear la suya
        if (conPassword) {
            enlaces.avisarCuentaCreada(u, u.getOrganismo());
        } else {
            enlaces.invitar(u, u.getOrganismo());
        }
        return asesor(u);
    }

    @Transactional
    public AsesorDto editarAsesor(Long id, GuardarAsesor d) {
        Usuario u = buscarAsesor(id);
        String email = d.email().trim().toLowerCase();
        if (!u.getEmail().equalsIgnoreCase(email) && usuarios.existsByEmailIgnoreCase(email)) {
            throw ApiException.campos(Map.of("email", "Ya existe un usuario con ese email"));
        }
        u.setEmail(email);
        copiar(u, d);
        if (d.passwordInicial() != null && !d.passwordInicial().isBlank()) {
            u.setPasswordHash(encoder.encode(d.passwordInicial()));
        }
        return asesor(u);
    }

    /**
     * Criterio 5: un asesor dado de baja no puede iniciar sesión, la sesión abierta se corta en la próxima acción y se
     * revocan sus accesos a empresas (al reactivarlo, cada empresa tiene que volver a compartirle el acceso).
     */
    @Transactional
    public AsesorDto cambiarEstadoAsesor(Long id, boolean activo) {
        Usuario u = buscarAsesor(id);
        u.setActivo(activo);
        if (!activo) accesos.revocarDelAsesor(id, java.time.LocalDateTime.now());
        return asesor(u);
    }

    private Usuario buscarAsesor(Long id) {
        return usuarios.findById(id).filter(u -> u.getRol() == Rol.ASESOR)
                .orElseThrow(() -> ApiException.noEncontrado("Asesor no encontrado"));
    }

    private static void copiar(Usuario u, GuardarAsesor d) {
        u.setNombre(d.nombre().trim());
        u.setOrganismo(d.organismo().trim());
        u.setEspecialidad(d.especialidad() == null || d.especialidad().isBlank() ? null : d.especialidad().trim());
    }

    private static AsesorDto asesor(Usuario u) {
        return new AsesorDto(u.getId(), u.getNombre(), u.getEmail(), u.getOrganismo(), u.getEspecialidad(), u.isActivo(), u.getFechaAlta());
    }

    // ---------- Rubros (criterio 6) ----------

    @Transactional(readOnly = true)
    public List<RubroDto> rubros() {
        Map<String, Long> uso = empresas.findAll().stream().collect(Collectors.groupingBy(Empresa::getRubro, Collectors.counting()));
        return rubros.todos().stream().map(r -> new RubroDto(r.getId(), r.getNombre(), r.isActivo(), uso.getOrDefault(r.getNombre(), 0L))).toList();
    }

    @Transactional
    public RubroDto crearRubro(GuardarRubro d) {
        String nombre = d.nombre().trim();
        rubros.findByNombreIgnoreCase(nombre).ifPresent(r -> {
            throw ApiException.campos(Map.of("nombre", r.isActivo() ? "Ya existe ese rubro" : "Ese rubro existe pero está dado de baja: reactivalo"));
        });
        Rubro r = rubros.save(new Rubro(nombre, rubros.ultimoOrden() + 1));
        return new RubroDto(r.getId(), r.getNombre(), true, 0);
    }

    /** Al renombrar, las empresas que tenían el nombre anterior pasan al nuevo. */
    @Transactional
    public RubroDto editarRubro(Long id, GuardarRubro d) {
        Rubro r = rubros.findById(id).orElseThrow(() -> ApiException.noEncontrado("Rubro no encontrado"));
        String nombre = d.nombre().trim();
        rubros.findByNombreIgnoreCase(nombre).filter(x -> !x.getId().equals(id)).ifPresent(x -> {
            throw ApiException.campos(Map.of("nombre", "Ya existe ese rubro"));
        });
        String anterior = r.getNombre();
        r.setNombre(nombre);
        long n = 0;
        for (Empresa e : empresas.findAll()) {
            if (anterior.equals(e.getRubro())) { e.setRubro(nombre); n++; }
        }
        return new RubroDto(r.getId(), r.getNombre(), r.isActivo(), n);
    }

    /** Un rubro dado de baja deja de ofrecerse en el registro; las empresas que ya lo tienen lo conservan. */
    @Transactional
    public RubroDto cambiarEstadoRubro(Long id, boolean activo) {
        Rubro r = rubros.findById(id).orElseThrow(() -> ApiException.noEncontrado("Rubro no encontrado"));
        if (!activo && rubros.nombresActivos().size() <= 1) {
            throw ApiException.invalido("Tiene que quedar al menos un rubro disponible para el registro");
        }
        r.setActivo(activo);
        long n = empresas.findAll().stream().filter(e -> r.getNombre().equals(e.getRubro())).count();
        return new RubroDto(r.getId(), r.getNombre(), r.isActivo(), n);
    }
}
