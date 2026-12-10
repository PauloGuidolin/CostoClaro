package ar.com.costoclaro.intervencion;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IntervencionRepositorio extends JpaRepository<Intervencion, Long> {

    List<Intervencion> findByAsesorIdOrderByFechaInicioDescIdDesc(Long asesorId);

    List<Intervencion> findByEmpresaIdOrderByFechaInicioDescIdDesc(Long empresaId);

    Optional<Intervencion> findByIdAndAsesorId(Long id, Long asesorId);

    Optional<Intervencion> findByIdAndEmpresaId(Long id, Long empresaId);
}
