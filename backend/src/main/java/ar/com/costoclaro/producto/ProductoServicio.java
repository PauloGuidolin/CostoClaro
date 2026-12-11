package ar.com.costoclaro.producto;

import ar.com.costoclaro.auditoria.AuditoriaServicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.categoria.CategoriaProducto;
import ar.com.costoclaro.categoria.CategoriaProductoRepositorio;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.manoobra.PuestoRepositorio;
import ar.com.costoclaro.producto.ProductoDtos.Costeo;
import ar.com.costoclaro.producto.ProductoDtos.CosteoPresentacion;
import ar.com.costoclaro.producto.ProductoDtos.DatosGenerales;
import ar.com.costoclaro.producto.ProductoDtos.EnvaseDto;
import ar.com.costoclaro.producto.ProductoDtos.EstadoMargen;
import ar.com.costoclaro.producto.ProductoDtos.Ficha;
import ar.com.costoclaro.producto.ProductoDtos.HojaCostos;
import ar.com.costoclaro.producto.ProductoDtos.IngredienteDto;
import ar.com.costoclaro.producto.ProductoDtos.Ingredientes;
import ar.com.costoclaro.producto.ProductoDtos.ManoObraDto;
import ar.com.costoclaro.producto.ProductoDtos.PresentacionDto;
import ar.com.costoclaro.producto.ProductoDtos.Presentaciones;
import ar.com.costoclaro.producto.ProductoDtos.Proceso;
import ar.com.costoclaro.producto.ProductoDtos.ProductoFila;
import ar.com.costoclaro.unidad.UnidadMedida;
import ar.com.costoclaro.unidad.UnidadMedidaRepositorio;

/** Historias #16 (página de productos) y #17 a #20 (ficha técnica en cuatro pasos). */
@Service
public class ProductoServicio {

    private final ProductoRepositorio productos;
    private final CategoriaProductoRepositorio categorias;
    private final EmpresaRepositorio empresas;
    private final UnidadMedidaRepositorio unidades;
    private final InsumoRepositorio insumos;
    private final PuestoRepositorio puestos;
    private final ParametrosCosteoRepositorio parametros;
    private final CosteoServicio costeo;
    private final PrecioServicio precios;
    private final ar.com.costoclaro.sectorial.ProductoTipoRepositorio tiposProducto;
    private final AuditoriaServicio auditoria;

    public ProductoServicio(ProductoRepositorio productos, CategoriaProductoRepositorio categorias, EmpresaRepositorio empresas,
                            UnidadMedidaRepositorio unidades, InsumoRepositorio insumos, PuestoRepositorio puestos,
                            ParametrosCosteoRepositorio parametros, CosteoServicio costeo,
                            PrecioServicio precios, ar.com.costoclaro.sectorial.ProductoTipoRepositorio tiposProducto,
                            AuditoriaServicio auditoria) {
        this.auditoria = auditoria;
        this.productos = productos;
        this.categorias = categorias;
        this.empresas = empresas;
        this.unidades = unidades;
        this.insumos = insumos;
        this.puestos = puestos;
        this.parametros = parametros;
        this.costeo = costeo;
        this.precios = precios;
        this.tiposProducto = tiposProducto;
    }

    // ---------- Consultas ----------

    @Transactional(readOnly = true)
    public List<ProductoFila> listar(Long empresaId) {
        BigDecimal margenMinimo = margenMinimo(empresaId);
        return productos.listarVisibles(empresaId).stream().map(p -> fila(p, margenMinimo)).toList();
    }

    /** Semielaborados activos, para usarlos como ingrediente (historia #18, criterio 6). */
    @Transactional(readOnly = true)
    public List<ProductoFila> semielaborados(Long empresaId) {
        BigDecimal margenMinimo = margenMinimo(empresaId);
        return productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO).stream()
                .filter(Producto::esSemielaborado).map(p -> fila(p, margenMinimo)).toList();
    }

    @Transactional(readOnly = true)
    public Ficha ficha(Long empresaId, Long id) {
        return fichaDe(buscar(empresaId, id));
    }

    @Transactional(readOnly = true)
    public HojaCostos hoja(Long empresaId, Long id) {
        Producto p = buscar(empresaId, id);
        Costeo c = costeo.costear(empresaId, fichaDe(p), p.getId());
        // Agrega el precio de venta vigente y el margen real de cada presentación (historia #21, criterio 1)
        List<CosteoPresentacion> pres = new ArrayList<>();
        for (int i = 0; i < c.presentaciones().size(); i++) {
            CosteoPresentacion cp = c.presentaciones().get(i);
            Presentacion pr = i < p.getPresentaciones().size() ? p.getPresentaciones().get(i) : null;
            BigDecimal venta = pr != null ? pr.getPrecioVenta() : null;
            BigDecimal margenReal = venta != null && cp.costoTotal() != null ? CalculadoraCostos.margenReal(venta, cp.costoTotal()) : null;
            pres.add(new CosteoPresentacion(cp.id(), cp.nombre(), cp.factor(), cp.materiaPrima(), cp.manoObra(), cp.energia(),
                    cp.costoDirecto(), cp.costoEnvase(), cp.costoIndirecto(), cp.costoTotal(), cp.precioSugerido(),
                    cp.precioSugeridoConIva(), venta, venta == null ? null : CalculadoraCostos.conIva(venta, c.iva()),
                    pr != null ? pr.getPrecioMayorista() : null, pr != null ? pr.getFechaPrecio() : null, margenReal));
        }
        Costeo completo = new Costeo(c.ingredientes(), c.materiaPrima(), c.manoObra(), c.manoObraTotal(), c.energia(),
                c.costoDirectoLote(), c.unidadesUtiles(), c.costoDirectoUnitario(), c.tasaIndirectos(),
                c.costoIndirectoUnitario(), c.costoUnitario(), pres, c.margen(), c.iva(), c.margenMinimo(), c.avisos());
        return new HojaCostos(p.getId(), p.getNombre(), p.getCategoria().getNombre(), p.getTipo(), p.getEstado(), p.getCodigo(),
                p.getRendimiento(), p.getUnidadRendimiento(), p.getMermaProceso(), p.getDescripcion(), p.getFechaCalculo(), completo,
                desactualizados(empresaId, p), diasDesactualizado(empresaId), p.getVolumenAnual());
    }

    /** Historia #21, criterio 7: insumos y envases del producto con el precio más viejo que lo configurado. */
    private List<String> desactualizados(Long empresaId, Producto p) {
        java.time.LocalDate limite = java.time.LocalDate.now().minusDays(diasDesactualizado(empresaId));
        java.util.Set<String> nombres = new java.util.TreeSet<>();
        for (IngredienteReceta i : p.getIngredientes()) {
            if (i.getInsumo() != null && i.getInsumo().getFechaPrecio().isBefore(limite)) nombres.add(i.getInsumo().getNombre());
        }
        for (Presentacion pr : p.getPresentaciones()) {
            for (EnvasePresentacion e : pr.getEnvases()) {
                if (e.getEnvase().getFechaPrecio().isBefore(limite)) nombres.add(e.getEnvase().getNombre());
            }
        }
        return List.copyOf(nombres);
    }

    private int diasDesactualizado(Long empresaId) {
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getDiasDesactualizado).orElse(60);
    }

    @Transactional(readOnly = true)
    public Costeo costear(Long empresaId, Ficha f, Long productoId) {
        if (productoId != null) {
            buscar(empresaId, productoId);
        }
        return costeo.costear(empresaId, f, productoId);
    }

    // ---------- Asistente de la ficha técnica ----------

    /** Paso 1: crea el producto como borrador (historia #17, criterio 4). */
    @Transactional
    public Ficha crear(Long empresaId, DatosGenerales d) {
        Producto p = new Producto(empresas.getReferenceById(empresaId));
        copiarDatos(empresaId, p, d, true);
        productos.save(p);
        return fichaDe(p);
    }

    @Transactional
    public Ficha guardarDatos(Long empresaId, Long id, DatosGenerales d) {
        Producto p = buscar(empresaId, id);
        if (p.esSemielaborado() && d.tipo() == TipoProducto.TERMINADO) {
            List<String> usan = productos.productosQueUsanSemielaborado(id);
            if (!usan.isEmpty()) {
                throw ApiException.invalido("No se puede cambiar a producto terminado: lo usan como ingrediente " + String.join(", ", usan));
            }
        }
        copiarDatos(empresaId, p, d, false);
        recalcularSiActivo(empresaId, p);
        return fichaDe(p);
    }

    /** Paso 2 (historia #18). */
    @Transactional
    public Ficha guardarIngredientes(Long empresaId, Long id, Ingredientes d) {
        Producto p = buscar(empresaId, id);
        String recetaAnterior = resumenReceta(p);
        // Valida conversiones de unidades y referencias circulares antes de guardar
        Ficha prueba = new Ficha(p.getId(), p.getEstado(), datosDe(p), d.ingredientes(), List.of(), null, null, null, null, List.of());
        costeo.costear(empresaId, prueba, p.getId());

        p.getIngredientes().clear();
        productos.flush();
        int orden = 0;
        for (IngredienteDto i : d.ingredientes()) {
            UnidadMedida ingresada = unidades.findById(i.unidadId()).orElseThrow();
            if (i.insumoId() != null) {
                var insumo = insumos.findByIdAndEmpresaIdAndTipo(i.insumoId(), empresaId, TipoInsumo.INSUMO).orElseThrow();
                p.getIngredientes().add(new IngredienteReceta(p, insumo, null,
                        ar.com.costoclaro.unidad.ConversorUnidades.convertir(i.cantidad(), ingresada, insumo.getUnidad()),
                        i.cantidad(), ingresada, orden++));
            } else {
                Producto semi = productos.findByIdAndEmpresaId(i.semielaboradoId(), empresaId).orElseThrow();
                p.getIngredientes().add(new IngredienteReceta(p, null, semi,
                        ar.com.costoclaro.unidad.ConversorUnidades.convertir(i.cantidad(), ingresada, semi.getUnidad()),
                        i.cantidad(), ingresada, orden++));
            }
        }
        String recetaNueva = resumenReceta(p);
        if (!recetaNueva.equals(recetaAnterior)) {
            auditoria.registrar(empresaId, AuditoriaServicio.RECETA, p.getNombre(),
                    recetaAnterior.isEmpty() ? "Alta de receta" : "Modificación de receta",
                    recetaAnterior.isEmpty() ? null : recetaAnterior, recetaNueva);
        }
        recalcularSiActivo(empresaId, p);
        return fichaDe(p);
    }

    /** Ingredientes de la receta en texto ("Azúcar: 3 kg; Durazno: 10 kg"), para la auditoría. */
    private static String resumenReceta(Producto p) {
        return p.getIngredientes().stream()
                .map(i -> (i.getInsumo() != null ? i.getInsumo().getNombre() : i.getSemielaborado().getNombre()) + ": "
                        + i.getCantidadIngresada().stripTrailingZeros().toPlainString() + " " + i.getUnidadIngresada().getSimbolo())
                .collect(java.util.stream.Collectors.joining("; "));
    }

    /** Paso 3 (historia #19). La falta de mano de obra es solo una advertencia. */
    @Transactional
    public Ficha guardarProceso(Long empresaId, Long id, Proceso d) {
        Producto p = buscar(empresaId, id);
        p.getManoObra().clear();
        productos.flush();
        for (ManoObraDto m : d.manoObra()) {
            var puesto = puestos.findByIdAndEmpresaIdAndActivoTrue(m.puestoId(), empresaId)
                    .orElseThrow(() -> ApiException.invalido("Uno de los puestos no existe o fue dado de baja"));
            p.getManoObra().add(new ManoObraReceta(p, puesto, m.horas()));
        }
        p.setKwh(d.kwh());
        p.setGasM3(d.gasM3());
        if (p.esSemielaborado()) {
            // Historia #20, criterio 6: los semielaborados no tienen paso 4; se activan al terminar el proceso.
            activar(empresaId, p);
        } else {
            recalcularSiActivo(empresaId, p);
        }
        return fichaDe(p);
    }

    /** Paso 4 (historia #20): presentaciones, margen e IVA. Al guardar, el producto pasa a activo. */
    @Transactional
    public Ficha guardarPresentaciones(Long empresaId, Long id, Presentaciones d) {
        Producto p = buscar(empresaId, id);
        if (p.esSemielaborado()) {
            throw ApiException.invalido("Los semielaborados no tienen presentaciones");
        }
        if (d.presentaciones().isEmpty()) {
            throw ApiException.invalido("Agregá al menos una presentación");
        }
        // Conserva el precio de venta de las presentaciones existentes; las nuevas se agregan al final
        List<Presentacion> actuales = p.getPresentaciones();
        List<Presentacion> nuevas = new ArrayList<>();
        int orden = 0;
        for (PresentacionDto pd : d.presentaciones()) {
            Presentacion pr = pd.id() == null ? null
                    : actuales.stream().filter(a -> a.getId().equals(pd.id())).findFirst().orElse(null);
            if (pr == null) {
                pr = new Presentacion(p, pd.nombre().trim(), pd.factor(), orden);
            }
            pr.setNombre(pd.nombre().trim());
            pr.setFactor(pd.factor());
            pr.setOrden(orden++);
            pr.getEnvases().clear();
            for (EnvaseDto e : pd.envases()) {
                var envase = insumos.findByIdAndEmpresaIdAndTipo(e.envaseId(), empresaId, TipoInsumo.ENVASE)
                        .filter(ar.com.costoclaro.insumo.Insumo::isActivo)
                        .orElseThrow(() -> ApiException.invalido("Uno de los envases no existe o fue dado de baja"));
                pr.getEnvases().add(new EnvasePresentacion(pr, envase, e.cantidad()));
            }
            nuevas.add(pr);
        }
        actuales.retainAll(nuevas);
        for (Presentacion n : nuevas) {
            if (!actuales.contains(n)) actuales.add(n);
        }
        actuales.sort((a, b) -> Integer.compare(a.getOrden(), b.getOrden()));
        p.setMargen(d.margen());
        p.setIva(d.iva());
        activar(empresaId, p);
        return fichaDe(p);
    }

    // ---------- Acciones de la tabla ----------

    /** Historia #16, criterio 7: copia con la receta completa y el nombre "Copia de ...". */
    @Transactional
    public Ficha duplicar(Long empresaId, Long id) {
        Producto o = buscar(empresaId, id);
        Producto c = new Producto(o.getEmpresa());
        String base = "Copia de " + o.getNombre();
        String nombre = base;
        for (int n = 2; productos.existeNombre(empresaId, nombre, null); n++) {
            nombre = base + " (" + n + ")";
        }
        c.setNombre(nombre.length() > 120 ? nombre.substring(0, 120) : nombre);
        c.setCategoria(o.getCategoria());
        c.setTipo(o.getTipo());
        c.setCodigo(null);
        c.setRendimiento(o.getRendimiento());
        c.setUnidadRendimiento(o.getUnidadRendimiento());
        c.setUnidad(o.getUnidad());
        c.setMermaProceso(o.getMermaProceso());
        c.setDescripcion(o.getDescripcion());
        c.setProductoTipoId(o.getProductoTipoId());
        c.setKwh(o.getKwh());
        c.setGasM3(o.getGasM3());
        c.setMargen(o.getMargen());
        c.setIva(o.getIva());
        c.setEstado(o.getEstado());
        for (IngredienteReceta i : o.getIngredientes()) {
            c.getIngredientes().add(new IngredienteReceta(c, i.getInsumo(), i.getSemielaborado(), i.getCantidad(),
                    i.getCantidadIngresada(), i.getUnidadIngresada(), i.getOrden()));
        }
        for (ManoObraReceta m : o.getManoObra()) {
            c.getManoObra().add(new ManoObraReceta(c, m.getPuesto(), m.getHoras()));
        }
        for (Presentacion p : o.getPresentaciones()) {
            Presentacion np = new Presentacion(c, p.getNombre(), p.getFactor(), p.getOrden());
            for (EnvasePresentacion e : p.getEnvases()) {
                np.getEnvases().add(new EnvasePresentacion(np, e.getEnvase(), e.getCantidad()));
            }
            c.getPresentaciones().add(np);
        }
        productos.save(c);
        if (c.getEstado() == EstadoProducto.ACTIVO) {
            costeo.aplicar(c, costeo.costear(empresaId, fichaDe(c), c.getId()));
            productos.flush();
            // La copia arranca con el mismo precio vigente que el original (queda en su propio historial)
            for (int i = 0; i < o.getPresentaciones().size(); i++) {
                precios.copiarVigente(o.getPresentaciones().get(i), c.getPresentaciones().get(i), c.getIva());
            }
        }
        return fichaDe(c);
    }

    /** Historia #32, criterio 4: volumen anual de producción informado por la empresa (0 o vacío = sin informar). */
    @Transactional
    public Integer guardarVolumen(Long empresaId, Long id, Integer volumen) {
        Producto p = productos.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado"));
        p.setVolumenAnual(volumen == null || volumen == 0 ? null : volumen);
        return p.getVolumenAnual();
    }

    /** Un borrador se descarta; un producto activo se da de baja si ningún otro lo usa como ingrediente. */
    @Transactional
    public void darDeBaja(Long empresaId, Long id) {
        Producto p = buscar(empresaId, id);
        if (p.getEstado() == EstadoProducto.BORRADOR) {
            productos.delete(p);
            return;
        }
        List<String> usan = productos.productosQueUsanSemielaborado(id);
        if (!usan.isEmpty()) {
            throw ApiException.invalido("No se puede dar de baja: lo usan como ingrediente " + String.join(", ", usan));
        }
        p.setEstado(EstadoProducto.INACTIVO);
    }

    // ---------- Auxiliares ----------

    /** Pasa el producto a activo, guarda su costo y registra el precio inicial de las presentaciones nuevas. */
    private void activar(Long empresaId, Producto p) {
        if (p.getIngredientes().isEmpty()) {
            throw ApiException.invalido("Agregá al menos un ingrediente antes de guardar el producto");
        }
        Costeo c = costeo.costear(empresaId, fichaDe(p), p.getId());
        if (c.unidadesUtiles() == null) {
            throw ApiException.invalido(c.avisos().isEmpty() ? "No se pudo calcular el costo del producto" : c.avisos().get(0));
        }
        p.setEstado(EstadoProducto.ACTIVO);
        costeo.aplicar(p, c);
        productos.flush();
        // Otros productos pueden usar este como semielaborado
        costeo.recalcularEmpresa(empresaId);
        precios.registrarIniciales(p);
    }

    private void recalcularSiActivo(Long empresaId, Producto p) {
        if (p.getEstado() == EstadoProducto.ACTIVO) {
            productos.flush();
            costeo.recalcularEmpresa(empresaId);
        }
    }

    private void copiarDatos(Long empresaId, Producto p, DatosGenerales d, boolean nuevo) {
        String nombre = d.nombre().trim();
        if (productos.existeNombre(empresaId, nombre, nuevo ? null : p.getId())) {
            throw ApiException.conflicto("Ya existe un producto con ese nombre");
        }
        CategoriaProducto cat = categorias.findByIdAndEmpresaId(d.categoriaId(), empresaId)
                .orElseThrow(() -> ApiException.invalido("La categoría no es válida"));
        boolean mismaCategoria = !nuevo && p.getCategoria() != null && p.getCategoria().getId().equals(cat.getId());
        if (!cat.isActiva() && !mismaCategoria) {
            throw ApiException.invalido("La categoría está inactiva: elegí otra");
        }
        UnidadMedida unidad = null;
        if (d.unidadId() != null) {
            unidad = unidades.findById(d.unidadId()).orElseThrow(() -> ApiException.invalido("La unidad de medida no es válida"));
        }
        if (d.tipo() == TipoProducto.SEMIELABORADO && unidad == null) {
            throw ApiException.campos(java.util.Map.of("unidadId", "Los semielaborados necesitan una unidad de medida (kg, l, u…)"));
        }
        p.setNombre(nombre);
        p.setCategoria(cat);
        p.setTipo(d.tipo());
        p.setCodigo(d.codigo() == null || d.codigo().isBlank() ? null : d.codigo().trim());
        p.setRendimiento(d.rendimiento());
        p.setUnidadRendimiento(d.unidadRendimiento().trim());
        p.setUnidad(unidad);
        p.setMermaProceso(d.mermaProceso());
        p.setDescripcion(d.descripcion() == null || d.descripcion().isBlank() ? null : d.descripcion().trim());
        if (d.productoTipoId() != null && !tiposProducto.existsById(d.productoTipoId())) {
            throw ApiException.campos(java.util.Map.of("productoTipoId", "El tipo de producto no es válido"));
        }
        p.setProductoTipoId(d.productoTipoId());
    }

    private Producto buscar(Long empresaId, Long id) {
        return productos.findByIdAndEmpresaId(id, empresaId)
                .filter(p -> p.getEstado() != EstadoProducto.INACTIVO)
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado"));
    }

    private BigDecimal margenMinimo(Long empresaId) {
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getMargenMinimo).orElse(new BigDecimal("20"));
    }

    private static ProductoFila fila(Producto p, BigDecimal margenMinimo) {
        Presentacion principal = p.getPresentaciones().isEmpty() ? null : p.getPresentaciones().get(0);
        BigDecimal costo = p.esSemielaborado() ? redondear(p.getCostoUnitario()) : principal != null ? principal.getCostoTotal() : null;
        BigDecimal precio = p.esSemielaborado() || principal == null ? null : principal.getPrecioVenta();
        BigDecimal margenReal = precio != null && costo != null ? CalculadoraCostos.margenReal(precio, costo) : null;
        EstadoMargen estado;
        if (p.getEstado() == EstadoProducto.BORRADOR) estado = EstadoMargen.BORRADOR;
        else if (p.esSemielaborado()) estado = EstadoMargen.SEMIELABORADO;
        else if (margenReal == null) estado = EstadoMargen.SIN_COSTO;
        else estado = margenReal.compareTo(margenMinimo) < 0 ? EstadoMargen.BAJO_MINIMO : EstadoMargen.EN_MARGEN;
        return new ProductoFila(p.getId(), p.getNombre(), p.getCategoria().getId(), p.getCategoria().getNombre(), p.getTipo(),
                p.getEstado(), p.getCodigo(), p.getUnidadRendimiento(),
                p.getUnidad() != null ? p.getUnidad().getId() : null, p.getUnidad() != null ? p.getUnidad().getSimbolo() : null, principal != null ? principal.getNombre() : null,
                p.getPresentaciones().size(), costo, precio, margenReal, estado);
    }

    private static BigDecimal redondear(BigDecimal v) {
        return v == null ? null : v.setScale(2, RoundingMode.HALF_UP);
    }

    static DatosGenerales datosDe(Producto p) {
        return new DatosGenerales(p.getNombre(), p.getCategoria().getId(), p.getTipo(), p.getCodigo(), p.getRendimiento(),
                p.getUnidadRendimiento(), p.getUnidad() != null ? p.getUnidad().getId() : null, p.getMermaProceso(), p.getDescripcion(),
                p.getProductoTipoId());
    }

    static Ficha fichaDe(Producto p) {
        List<IngredienteDto> ingr = p.getIngredientes().stream().map(i -> new IngredienteDto(
                i.getInsumo() != null ? i.getInsumo().getId() : null,
                i.getSemielaborado() != null ? i.getSemielaborado().getId() : null,
                i.getCantidadIngresada().stripTrailingZeros(), i.getUnidadIngresada().getId())).toList();
        List<ManoObraDto> mo = p.getManoObra().stream().map(m -> new ManoObraDto(m.getPuesto().getId(), m.getHoras())).toList();
        List<PresentacionDto> pres = p.getPresentaciones().stream().map(pr -> new PresentacionDto(pr.getId(), pr.getNombre(),
                pr.getFactor().stripTrailingZeros(),
                pr.getEnvases().stream().map(e -> new EnvaseDto(e.getEnvase().getId(), e.getCantidad().stripTrailingZeros())).toList())).toList();
        return new Ficha(p.getId(), p.getEstado(), datosDe(p), ingr, mo, p.getKwh().stripTrailingZeros(),
                p.getGasM3().stripTrailingZeros(), p.getMargen(), p.getIva(), pres);
    }
}
