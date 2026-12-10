package ar.com.costoclaro.producto;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductoRepositorio extends JpaRepository<Producto, Long> {

    @Query("select p from Producto p join fetch p.categoria where p.empresa.id = :empresaId and p.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO order by p.nombre")
    List<Producto> listarVisibles(Long empresaId);

    List<Producto> findByEmpresaIdAndEstado(Long empresaId, EstadoProducto estado);

    Optional<Producto> findByIdAndEmpresaId(Long id, Long empresaId);

    @Query("select count(p) > 0 from Producto p where p.empresa.id = :empresaId and lower(p.nombre) = lower(:nombre) and p.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO and (:excluirId is null or p.id <> :excluirId)")
    boolean existeNombre(Long empresaId, String nombre, Long excluirId);

    @Query("select count(p) from Producto p where p.categoria.id = :categoriaId and p.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO")
    long contarPorCategoria(Long categoriaId);

    long countByEmpresaId(Long empresaId);

    // ---------- Uso de insumos, envases, puestos y semielaborados en recetas activas ----------

    @Query("select distinct i.producto.nombre from IngredienteReceta i where i.insumo.id = :insumoId and i.producto.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO order by i.producto.nombre")
    List<String> productosQueUsanInsumo(Long insumoId);

    @Query("select distinct i.producto.id from IngredienteReceta i where i.insumo.id in :insumoIds and i.producto.estado = ar.com.costoclaro.producto.EstadoProducto.ACTIVO")
    List<Long> idsQueUsanInsumos(Collection<Long> insumoIds);

    @Query("select distinct e.presentacion.producto.id from EnvasePresentacion e where e.envase.id in :envaseIds and e.presentacion.producto.estado = ar.com.costoclaro.producto.EstadoProducto.ACTIVO")
    List<Long> idsQueUsanEnvases(Collection<Long> envaseIds);

    @Query("select distinct i.producto.nombre from IngredienteReceta i where i.semielaborado.id = :productoId and i.producto.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO order by i.producto.nombre")
    List<String> productosQueUsanSemielaborado(Long productoId);

    @Query("select distinct concat(e.presentacion.producto.nombre, ' · ', e.presentacion.nombre) from EnvasePresentacion e where e.envase.id = :envaseId and e.presentacion.producto.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO")
    List<String> presentacionesQueUsanEnvase(Long envaseId);

    @Query("select distinct m.producto.nombre from ManoObraReceta m where m.puesto.id = :puestoId and m.producto.estado <> ar.com.costoclaro.producto.EstadoProducto.INACTIVO order by m.producto.nombre")
    List<String> productosQueUsanPuesto(Long puestoId);
}
