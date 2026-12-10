package ar.com.costoclaro.manoobra;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PuestoRepositorio extends JpaRepository<Puesto, Long> {

    List<Puesto> findByEmpresaIdAndActivoTrueOrderByNombre(Long empresaId);

    Optional<Puesto> findByIdAndEmpresaIdAndActivoTrue(Long id, Long empresaId);

    boolean existsByEmpresaIdAndActivoTrueAndNombreIgnoreCase(Long empresaId, String nombre);

    long countByEmpresaId(Long empresaId);
}
