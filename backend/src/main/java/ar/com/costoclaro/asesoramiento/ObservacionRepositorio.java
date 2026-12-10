package ar.com.costoclaro.asesoramiento;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ObservacionRepositorio extends JpaRepository<Observacion, Long> {

    List<Observacion> findByEmpresaIdOrderByFechaDescIdDesc(Long empresaId);

    List<Observacion> findByAsesorIdOrderByFechaDescIdDesc(Long asesorId);

    List<Observacion> findByEmpresaIdAndAsesorIdOrderByFechaDescIdDesc(Long empresaId, Long asesorId);

    Optional<Observacion> findByIdAndEmpresaId(Long id, Long empresaId);

    long countByAsesorIdAndEstado(Long asesorId, Observacion.Estado estado);
}
