package ar.com.costoclaro.sectorial;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SolicitudAsistenciaRepositorio extends JpaRepository<SolicitudAsistencia, Long> {

    List<SolicitudAsistencia> findAllByOrderByEstadoDescFechaDesc();

    List<SolicitudAsistencia> findByEmpresaIdOrderByFechaDesc(Long empresaId);

    long countByEstado(SolicitudAsistencia.Estado estado);
}
