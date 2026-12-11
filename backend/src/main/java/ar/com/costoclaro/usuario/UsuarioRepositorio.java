package ar.com.costoclaro.usuario;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepositorio extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmailIgnoreCase(String email);

    /**
     * El usuario sigue activo, su empresa no está suspendida (historia #33, criterio 2) y el token tiene la versión de
     * sesión vigente, es decir, es posterior al último cambio de contraseña (historia #5, criterio 5).
     */
    @org.springframework.data.jpa.repository.Query("select count(u) > 0 from Usuario u left join u.empresa e where u.id = :id and u.activo = true"
            + " and (e is null or e.activa = true) and u.versionSesion = :version")
    boolean estaHabilitado(Long id, int version);

    long countByEmpresaId(Long empresaId);

    long countByRol(Rol rol);

    long countByRolAndActivoTrue(Rol rol);

    List<Usuario> findByRolOrderByNombre(Rol rol);

    boolean existsByEmailIgnoreCase(String email);

    /** Historia #26, criterio 7: administradores que eligieron recibir el resumen diario de alertas. */
    List<Usuario> findByRolAndActivoTrueAndResumenAlertasTrue(Rol rol);


    List<Usuario> findByEmpresaIdOrderByNombre(Long empresaId);

    Optional<Usuario> findByIdAndEmpresaId(Long id, Long empresaId);

    long countByEmpresaIdAndRolAndActivoTrue(Long empresaId, Rol rol);
}
