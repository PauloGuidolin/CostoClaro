package ar.com.costoclaro.categoria;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.categoria.CategoriaProductoDtos.CategoriaDto;
import ar.com.costoclaro.categoria.CategoriaProductoDtos.GuardarCategoria;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.producto.ProductoRepositorio;

/** Historia #15: categorías de productos. */
@Service
public class CategoriaProductoServicio {

    private final CategoriaProductoRepositorio categorias;
    private final EmpresaRepositorio empresas;
    private final ProductoRepositorio productos;

    public CategoriaProductoServicio(CategoriaProductoRepositorio categorias, EmpresaRepositorio empresas,
                                     ProductoRepositorio productos) {
        this.categorias = categorias;
        this.empresas = empresas;
        this.productos = productos;
    }

    /** {@code soloActivas} se usa al crear productos: las categorías inactivas no se ofrecen (criterio 4). */
    @Transactional(readOnly = true)
    public List<CategoriaDto> listar(Long empresaId, boolean soloActivas) {
        List<CategoriaProducto> lista = soloActivas
                ? categorias.findByEmpresaIdAndActivaTrueOrderByNombre(empresaId)
                : categorias.findByEmpresaIdOrderByNombre(empresaId);
        return lista.stream().map(c -> CategoriaDto.de(c, cantidadProductos(c))).toList();
    }

    @Transactional
    public CategoriaDto crear(Long empresaId, GuardarCategoria d) {
        String nombre = d.nombre().trim();
        if (categorias.existsByEmpresaIdAndNombreIgnoreCase(empresaId, nombre)) {
            throw ApiException.conflicto("Ya existe una categoría con ese nombre");
        }
        CategoriaProducto c = new CategoriaProducto(empresas.getReferenceById(empresaId));
        copiar(c, d);
        return CategoriaDto.de(categorias.save(c), 0);
    }

    @Transactional
    public CategoriaDto editar(Long empresaId, Long id, GuardarCategoria d) {
        CategoriaProducto c = buscar(empresaId, id);
        String nombre = d.nombre().trim();
        if (!c.getNombre().equalsIgnoreCase(nombre) && categorias.existsByEmpresaIdAndNombreIgnoreCase(empresaId, nombre)) {
            throw ApiException.conflicto("Ya existe una categoría con ese nombre");
        }
        copiar(c, d);
        return CategoriaDto.de(c, cantidadProductos(c));
    }

    /** Solo se elimina si no tiene productos (criterio 5); si los tiene, hay que desactivarla. */
    @Transactional
    public void eliminar(Long empresaId, Long id) {
        CategoriaProducto c = buscar(empresaId, id);
        long productos = cantidadProductos(c);
        if (productos > 0) {
            throw ApiException.invalido("No se puede eliminar: la categoría tiene " + productos
                    + " producto(s). Podés desactivarla para que no aparezca en productos nuevos.");
        }
        categorias.delete(c);
    }

    /** Productos activos o en borrador de la categoría (los dados de baja no cuentan). */
    private long cantidadProductos(CategoriaProducto c) {
        return productos.contarPorCategoria(c.getId());
    }

    private CategoriaProducto buscar(Long empresaId, Long id) {
        return categorias.findByIdAndEmpresaId(id, empresaId)
                .orElseThrow(() -> ApiException.noEncontrado("Categoría no encontrada"));
    }

    private static void copiar(CategoriaProducto c, GuardarCategoria d) {
        c.setNombre(d.nombre().trim());
        c.setDescripcion(d.descripcion() == null || d.descripcion().isBlank() ? null : d.descripcion().trim());
        c.setActiva(d.activa());
    }
}
