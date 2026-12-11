package ar.com.costoclaro.auditoria;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditoriaRepositorio extends JpaRepository<Auditoria, Long> {

    Page<Auditoria> findByEmpresaIdOrderByFechaDescIdDesc(Long empresaId, Pageable pagina);

    Page<Auditoria> findByEmpresaIdAndEntidadOrderByFechaDescIdDesc(Long empresaId, String entidad, Pageable pagina);
}
