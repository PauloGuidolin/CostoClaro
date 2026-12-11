package ar.com.costoclaro.asesoramiento;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.alerta.AlertaServicio;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.AccesoDto;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.AccesoEmpresa;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.AsesorOpcion;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.CompartirAcceso;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.EmpresaAsesorada;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.MisEmpresas;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.NuevaObservacion;
import ar.com.costoclaro.asesoramiento.AsesoramientoDtos.ObservacionDto;
import ar.com.costoclaro.categoria.CategoriaProducto;
import ar.com.costoclaro.categoria.CategoriaProductoRepositorio;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.producto.Producto;
import ar.com.costoclaro.producto.ProductoDtos.Costeo;
import ar.com.costoclaro.producto.ProductoDtos.EstadoMargen;
import ar.com.costoclaro.producto.ProductoDtos.HojaCostos;
import ar.com.costoclaro.producto.ProductoDtos.ProductoFila;
import ar.com.costoclaro.producto.ProductoRepositorio;
import ar.com.costoclaro.producto.ProductoServicio;
import ar.com.costoclaro.producto.TipoProducto;
import ar.com.costoclaro.reporte.ReporteDtos.Filtros;
import ar.com.costoclaro.reporte.ReporteDtos.TipoReporte;
import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Historias #28 y #29. La empresa comparte un acceso de solo lectura con un asesor del INTI; el asesor consulta la
 * empresa dentro del alcance autorizado y le deja observaciones. Todo acceso del asesor pasa por {@link #acceso}.
 */
@Service
public class AsesoramientoServicio {

    private final AccesoAsesorRepositorio accesos;
    private final ObservacionRepositorio observaciones;
    private final UsuarioRepositorio usuarios;
    private final EmpresaRepositorio empresas;
    private final CategoriaProductoRepositorio categorias;
    private final ProductoRepositorio productos;
    private final ProductoServicio productoServicio;
    private final AlertaServicio alertas;
    private final ar.com.costoclaro.comun.CorreoServicio correo;

    public AsesoramientoServicio(AccesoAsesorRepositorio accesos, ObservacionRepositorio observaciones, UsuarioRepositorio usuarios,
                                 EmpresaRepositorio empresas, CategoriaProductoRepositorio categorias, ProductoRepositorio productos,
                                 ProductoServicio productoServicio, AlertaServicio alertas,
                                 ar.com.costoclaro.comun.CorreoServicio correo) {
        this.correo = correo;
        this.accesos = accesos;
        this.observaciones = observaciones;
        this.usuarios = usuarios;
        this.empresas = empresas;
        this.categorias = categorias;
        this.productos = productos;
        this.productoServicio = productoServicio;
        this.alertas = alertas;
    }

    /** Criterio 5 de #28: pasa a "Vencido" todo acceso cuya vigencia ya terminó. Lo usa también el proceso diario. */
    @Transactional
    public int vencerAccesos() {
        return accesos.vencerAccesos(LocalDate.now(), LocalDateTime.now());
    }

    // =====================================================================
    // Lado de la empresa (historia #28)
    // =====================================================================

    @Transactional(readOnly = true)
    public List<AsesorOpcion> asesoresDisponibles() {
        return usuarios.findByRolOrderByNombre(Rol.ASESOR).stream().filter(Usuario::isActivo)
                .map(u -> new AsesorOpcion(u.getId(), u.getNombre(), u.getOrganismo(), u.getEspecialidad())).toList();
    }

    @Transactional
    public List<AccesoDto> accesos(Long empresaId) {
        vencerAccesos();
        return accesos.findByEmpresaIdOrderByFechaAltaDesc(empresaId).stream().map(this::dto).toList();
    }

    @Transactional
    public AccesoDto compartir(Long empresaId, Long usuarioId, CompartirAcceso d) {
        vencerAccesos();
        Usuario asesor = usuarios.findById(d.asesorId()).filter(u -> u.getRol() == Rol.ASESOR && u.isActivo())
                .orElseThrow(() -> ApiException.campos(Map.of("asesorId", "Elegí un asesor habilitado")));
        if (d.vigencia().isBefore(LocalDate.now())) {
            throw ApiException.campos(Map.of("vigencia", "La vigencia tiene que ser hoy o una fecha futura"));
        }
        if (d.categoriaId() != null) {
            categorias.findById(d.categoriaId()).filter(c -> c.getEmpresa().getId().equals(empresaId))
                    .orElseThrow(() -> ApiException.campos(Map.of("categoriaId", "La categoría no es válida")));
        }
        if (accesos.findFirstByEmpresaIdAndAsesorIdAndEstado(empresaId, asesor.getId(), AccesoAsesor.Estado.ACTIVO).isPresent()) {
            throw ApiException.conflicto(asesor.getNombre() + " ya tiene un acceso activo. Revocalo si querés cambiar el alcance o la vigencia.");
        }
        AccesoAsesor a = accesos.save(new AccesoAsesor(empresaId, asesor.getId(), d.categoriaId(), d.vigencia(), d.incluyeGastos(), usuarioId));
        avisarAcceso(asesor, empresaId, d);
        return dto(a);
    }

    /** Criterio 3 de #28: el asesor recibe un email y la empresa aparece en "Mis empresas". */
    private void avisarAcceso(Usuario asesor, Long empresaId, CompartirAcceso d) {
        String empresa = empresas.findById(empresaId).map(e -> e.getRazonSocial()).orElse("Una empresa");
        String alcance = d.categoriaId() == null ? "todos los productos"
                : "los productos de la categoría " + categorias.findById(d.categoriaId()).map(c -> c.getNombre()).orElse("elegida");
        correo.enviar(new ar.com.costoclaro.comun.CorreoServicio.Correo(asesor.getEmail(),
                empresa + " te compartió su información en CostoClaro", "Hola, " + asesor.getNombre() + ":",
                java.util.List.of(empresa + " te dio acceso de solo lectura a " + alcance
                                + (d.incluyeGastos() ? ", incluidos los gastos fijos" : "") + ".",
                        "El acceso está vigente hasta el " + d.vigencia().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                                + ". Ya aparece en tu página \"Mis empresas\"."),
                new ar.com.costoclaro.comun.CorreoServicio.Boton("Ver la empresa", correo.enlace("/asesor/empresas/" + empresaId)), null));
    }

    /** Criterio 4 de #28: el asesor deja de ver la información en el momento. */
    @Transactional
    public AccesoDto revocar(Long empresaId, Long id) {
        AccesoAsesor a = accesos.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Acceso no encontrado"));
        if (a.getEstado() != AccesoAsesor.Estado.ACTIVO) throw ApiException.invalido("Ese acceso ya no está activo");
        a.revocar();
        return dto(a);
    }

    /** Criterio 6 de #28: observaciones de la más reciente a la más antigua. */
    @Transactional(readOnly = true)
    public List<ObservacionDto> observacionesDeEmpresa(Long empresaId) {
        return observaciones.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(this::dto).toList();
    }

    /** Criterio 5 de #29: la empresa marca la observación como atendida (o la vuelve a abrir). */
    @Transactional
    public ObservacionDto atender(Long empresaId, Long id, boolean atendida) {
        Observacion o = observaciones.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Observación no encontrada"));
        if (atendida) o.atender(); else o.reabrir();
        return dto(o);
    }

    // =====================================================================
    // Lado del asesor (historia #29)
    // =====================================================================

    /** Criterio 1 y 6 de #29: solo las empresas con acceso vigente. */
    @Transactional
    public MisEmpresas misEmpresas(Long asesorId) {
        vencerAccesos();
        List<EmpresaAsesorada> lista = accesos.findByAsesorIdAndEstado(asesorId, AccesoAsesor.Estado.ACTIVO).stream()
                .filter(AccesoAsesor::vigente)
                .map(a -> {
                    Empresa e = empresas.findById(a.getEmpresaId()).orElseThrow();
                    List<ProductoFila> lp = productosVisibles(a);
                    int bajo = (int) lp.stream().filter(p -> p.estadoMargen() == EstadoMargen.BAJO_MINIMO).count();
                    long abiertas = observaciones.findByEmpresaIdAndAsesorIdOrderByFechaDescIdDesc(e.getId(), asesorId).stream()
                            .filter(o -> o.getEstado() == Observacion.Estado.ABIERTA).count();
                    return new EmpresaAsesorada(e.getId(), e.getRazonSocial(), e.getRubro(), e.getLocalidad(), lp.size(), bajo,
                            promedio(lp), a.getVigencia(), alcance(a), a.isIncluyeGastos(), abiertas);
                })
                .filter(x -> empresas.findById(x.empresaId()).map(Empresa::isActiva).orElse(false))
                .sorted((x, y) -> x.razonSocial().compareToIgnoreCase(y.razonSocial()))
                .toList();
        return new MisEmpresas(lista.size(), lista.stream().mapToInt(EmpresaAsesorada::bajoMinimo).sum(),
                observaciones.countByAsesorIdAndEstado(asesorId, Observacion.Estado.ABIERTA), lista);
    }

    /** Verifica que el asesor tenga acceso vigente a la empresa (y que la empresa no esté suspendida). */
    @Transactional(readOnly = true)
    public AccesoAsesor acceso(Long asesorId, Long empresaId) {
        AccesoAsesor a = accesos.findFirstByEmpresaIdAndAsesorIdAndEstado(empresaId, asesorId, AccesoAsesor.Estado.ACTIVO)
                .filter(AccesoAsesor::vigente)
                .orElseThrow(() -> ApiException.prohibido("No tenés acceso vigente a esta empresa"));
        if (!empresas.findById(empresaId).map(Empresa::isActiva).orElse(false)) {
            throw ApiException.prohibido("La empresa está suspendida");
        }
        return a;
    }

    @Transactional(readOnly = true)
    public AccesoEmpresa encabezado(Long asesorId, Long empresaId) {
        AccesoAsesor a = acceso(asesorId, empresaId);
        Empresa e = empresas.findById(empresaId).orElseThrow();
        return new AccesoEmpresa(e.getId(), e.getRazonSocial(), e.getRubro(), alcance(a), a.getCategoriaId(), a.getVigencia(), a.isIncluyeGastos());
    }

    @Transactional(readOnly = true)
    public List<ProductoFila> productos(Long asesorId, Long empresaId) {
        return productosVisibles(acceso(asesorId, empresaId));
    }

    /**
     * Hoja de costos en modo lectura. Si la empresa no compartió gastos fijos y mano de obra, se ocultan el detalle de
     * puestos (costo hora) y la tasa de indirectos; los totales se mantienen para que el costo cierre.
     */
    @Transactional(readOnly = true)
    public HojaCostos hoja(Long asesorId, Long empresaId, Long productoId) {
        AccesoAsesor a = acceso(asesorId, empresaId);
        verificarProducto(a, productoId);
        HojaCostos h = productoServicio.hoja(empresaId, productoId);
        if (a.isIncluyeGastos()) return h;
        Costeo c = h.costeo();
        Costeo oculto = new Costeo(c.ingredientes(), c.materiaPrima(), List.of(), c.manoObraTotal(), c.energia(), c.costoDirectoLote(),
                c.unidadesUtiles(), c.costoDirectoUnitario(), null, c.costoIndirectoUnitario(), c.costoUnitario(), c.presentaciones(),
                c.margen(), c.iva(), c.margenMinimo(), c.avisos());
        return new HojaCostos(h.id(), h.nombre(), h.categoria(), h.tipo(), h.estado(), h.codigo(), h.rendimiento(), h.unidadRendimiento(),
                h.mermaProceso(), h.descripcion(), h.fechaCalculo(), oculto, h.insumosDesactualizados(), h.diasDesactualizado(), h.volumenAnual());
    }

    /** Ajusta los filtros de un reporte al alcance autorizado. */
    @Transactional(readOnly = true)
    public Filtros filtrosReporte(Long asesorId, Long empresaId, TipoReporte tipo, Filtros f) {
        AccesoAsesor a = acceso(asesorId, empresaId);
        if (!a.isIncluyeGastos() && (tipo == TipoReporte.GASTOS || tipo == TipoReporte.EQUILIBRIO)) {
            throw ApiException.prohibido("La empresa no compartió sus gastos fijos ni su mano de obra");
        }
        Long categoriaId = a.getCategoriaId() != null ? a.getCategoriaId() : f.categoriaId();
        Long productoId = f.productoId();
        if (tipo == TipoReporte.EVOLUCION) {
            List<ProductoFila> visibles = productosVisibles(a).stream()
                    .filter(p -> p.tipo() == TipoProducto.TERMINADO && p.estado() == EstadoProducto.ACTIVO).toList();
            if (visibles.isEmpty()) throw ApiException.invalido("No hay productos activos dentro del alcance autorizado");
            if (productoId == null || visibles.stream().noneMatch(p -> p.id().equals(f.productoId()))) {
                productoId = visibles.stream().sorted((x, y) -> x.nombre().compareToIgnoreCase(y.nombre())).findFirst().get().id();
            }
        }
        return new Filtros(f.desde(), f.hasta(), categoriaId, productoId, f.categoriaInsumo(), f.mezcla());
    }

    /** Observaciones del asesor (todas o las de una empresa), para ver si la empresa ya las atendió. */
    @Transactional(readOnly = true)
    public List<ObservacionDto> observacionesDelAsesor(Long asesorId, Long empresaId) {
        List<Observacion> l = empresaId == null ? observaciones.findByAsesorIdOrderByFechaDescIdDesc(asesorId)
                : observaciones.findByEmpresaIdAndAsesorIdOrderByFechaDescIdDesc(empresaId, asesorId);
        return l.stream().map(this::dto).toList();
    }

    /** Criterios 3 y 4 de #29: nueva observación y alerta de tipo "Asesoramiento" para la empresa. */
    @Transactional
    public ObservacionDto observar(Long asesorId, Long empresaId, NuevaObservacion d) {
        AccesoAsesor a = acceso(asesorId, empresaId);
        String producto = null;
        if (d.productoId() != null) producto = verificarProducto(a, d.productoId()).getNombre();
        Observacion o = observaciones.save(new Observacion(empresaId, asesorId, d.productoId(), d.tema(), d.texto().trim()));
        String asesor = usuarios.findById(asesorId).map(Usuario::getNombre).orElse("El asesor");
        alertas.avisarAsesoramiento(empresaId, o.getId(), asesor + " dejó una observación sobre " + d.tema().getDescripcion().toLowerCase()
                + (producto != null ? " en " + producto : ""), d.productoId());
        return dto(o);
    }

    // =====================================================================
    // Auxiliares
    // =====================================================================

    private List<ProductoFila> productosVisibles(AccesoAsesor a) {
        return productoServicio.listar(a.getEmpresaId()).stream()
                .filter(p -> a.getCategoriaId() == null || a.getCategoriaId().equals(p.categoriaId()))
                .toList();
    }

    private Producto verificarProducto(AccesoAsesor a, Long productoId) {
        Producto p = productos.findByIdAndEmpresaId(productoId, a.getEmpresaId())
                .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado"));
        if (a.getCategoriaId() != null && !a.getCategoriaId().equals(p.getCategoria().getId())) {
            throw ApiException.prohibido("Ese producto está fuera del alcance que te compartieron");
        }
        return p;
    }

    private static BigDecimal promedio(List<ProductoFila> lista) {
        List<BigDecimal> m = lista.stream().filter(p -> p.tipo() == TipoProducto.TERMINADO && p.estado() == EstadoProducto.ACTIVO)
                .map(ProductoFila::margenReal).filter(Objects::nonNull).toList();
        if (m.isEmpty()) return null;
        return m.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(m.size()), 1, RoundingMode.HALF_UP);
    }

    private String alcance(AccesoAsesor a) {
        return a.getCategoriaId() == null ? "Todos los productos"
                : categorias.findById(a.getCategoriaId()).map(CategoriaProducto::getNombre).orElse("Categoría");
    }

    private AccesoDto dto(AccesoAsesor a) {
        Usuario u = usuarios.findById(a.getAsesorId()).orElseThrow();
        return new AccesoDto(a.getId(), u.getId(), u.getNombre(), u.getOrganismo(), alcance(a), a.getCategoriaId(), a.getVigencia(),
                a.isIncluyeGastos(), a.getEstado(), a.getFechaAlta());
    }

    private ObservacionDto dto(Observacion o) {
        Usuario u = usuarios.findById(o.getAsesorId()).orElseThrow();
        String empresa = empresas.findById(o.getEmpresaId()).map(Empresa::getRazonSocial).orElse("");
        String producto = o.getProductoId() == null ? null : productos.findById(o.getProductoId()).map(Producto::getNombre).orElse(null);
        return new ObservacionDto(o.getId(), o.getEmpresaId(), empresa, u.getNombre(), u.getOrganismo(), o.getProductoId(), producto,
                o.getTema(), o.getTema().getDescripcion(), o.getTexto(), o.getEstado(), o.getFecha(), o.getFechaAtencion());
    }
}
