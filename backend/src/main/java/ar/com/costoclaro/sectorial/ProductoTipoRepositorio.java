package ar.com.costoclaro.sectorial;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductoTipoRepositorio extends JpaRepository<ProductoTipo, Long> {

    @Query("select t from ProductoTipo t order by t.orden, t.nombre")
    List<ProductoTipo> todos();

    Optional<ProductoTipo> findByNombreIgnoreCase(String nombre);

    @Query("select coalesce(max(t.orden), 0) from ProductoTipo t")
    int ultimoOrden();

    @Query("select count(p) from Producto p where p.productoTipoId = :tipoId and p.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO")
    long productosQueLoUsan(Long tipoId);
}
