package ar.com.costoclaro.intervencion;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IntervencionProductoRepositorio extends JpaRepository<IntervencionProducto, Long> {

    List<IntervencionProducto> findByIntervencionIdOrderById(Long intervencionId);

    void deleteByIntervencionId(Long intervencionId);
}
