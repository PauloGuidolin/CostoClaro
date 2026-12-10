package ar.com.costoclaro.producto;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PrecioProductoRepositorio extends JpaRepository<PrecioProducto, Long> {

    @Query("select p from PrecioProducto p left join fetch p.usuario where p.presentacion.id = :presentacionId order by p.fecha desc, p.id desc")
    List<PrecioProducto> historial(Long presentacionId);

    @Query("select count(p) from PrecioProducto p where p.presentacion.producto.empresa.id = :empresaId and p.usuario is not null")
    long contarCargadosPorUsuarios(Long empresaId);
}
