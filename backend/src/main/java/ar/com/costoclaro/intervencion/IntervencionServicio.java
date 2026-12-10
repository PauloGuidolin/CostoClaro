package ar.com.costoclaro.intervencion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.asesoramiento.AccesoAsesor;
import ar.com.costoclaro.asesoramiento.AsesoramientoServicio;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.comun.Membrete;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.intervencion.IntervencionDtos.Detalle;
import ar.com.costoclaro.intervencion.IntervencionDtos.Evolucion;
import ar.com.costoclaro.intervencion.IntervencionDtos.GuardarIntervencion;
import ar.com.costoclaro.intervencion.IntervencionDtos.IntervencionFila;
import ar.com.costoclaro.intervencion.IntervencionDtos.ProductoImpacto;
import ar.com.costoclaro.intervencion.IntervencionDtos.Resumen;
import ar.com.costoclaro.intervencion.IntervencionDtos.SerieProducto;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.producto.PrecioProducto;
import ar.com.costoclaro.producto.PrecioProductoRepositorio;
import ar.com.costoclaro.producto.Presentacion;
import ar.com.costoclaro.producto.Producto;
import ar.com.costoclaro.producto.ProductoRepositorio;
import ar.com.costoclaro.producto.TipoProducto;
import ar.com.costoclaro.reporte.ReporteServicio;
import ar.com.costoclaro.reporte.ReporteServicio.CostosEnFecha;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Historia #32. Al crear una intervención se guarda la línea de base de cada producto involucrado (costo unitario, merma,
 * consumo de energía y margen de la presentación principal) a la fecha de inicio; el impacto compara esa línea de base
 * con los valores actuales.
 */
@Service
public class IntervencionServicio {

    private static final String[] MESES = { "Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic" };
    private static final int MAX_MESES = 18;

    private final IntervencionRepositorio intervenciones;
    private final IntervencionProductoRepositorio lineas;
    private final ProductoRepositorio productos;
    private final PrecioProductoRepositorio preciosProducto;
    private final AsesoramientoServicio asesoramiento;
    private final ReporteServicio reportes;
    private final EmpresaRepositorio empresas;
    private final UsuarioRepositorio usuarios;

    public IntervencionServicio(IntervencionRepositorio intervenciones, IntervencionProductoRepositorio lineas, ProductoRepositorio productos,
                                PrecioProductoRepositorio preciosProducto, AsesoramientoServicio asesoramiento, ReporteServicio reportes,
                                EmpresaRepositorio empresas, UsuarioRepositorio usuarios) {
        this.intervenciones = intervenciones;
        this.lineas = lineas;
        this.productos = productos;
        this.preciosProducto = preciosProducto;
        this.asesoramiento = asesoramiento;
        this.reportes = reportes;
        this.empresas = empresas;
        this.usuarios = usuarios;
    }

    // ---------- Asesor ----------

    @Transactional(readOnly = true)
    public List<IntervencionFila> delAsesor(Long asesorId) {
        return intervenciones.findByAsesorIdOrderByFechaInicioDescIdDesc(asesorId).stream().map(this::fila).toList();
    }

    @Transactional
    public Detalle crear(Long asesorId, Long empresaId, GuardarIntervencion d) {
        AccesoAsesor acceso = asesoramiento.acceso(asesorId, empresaId);
        validarFechas(d);
        Intervencion i = new Intervencion(empresaId, asesorId);
        copiar(i, d);
        intervenciones.save(i);
        guardarLineaDeBase(i, productosValidos(acceso, d.productoIds()));
        return detalle(i, true);
    }

    /** Si cambian la fecha de inicio o los productos, la línea de base se vuelve a calcular. */
    @Transactional
    public Detalle editar(Long asesorId, Long id, GuardarIntervencion d) {
        Intervencion i = intervenciones.findByIdAndAsesorId(id, asesorId).orElseThrow(() -> ApiException.noEncontrado("Intervención no encontrada"));
        AccesoAsesor acceso = asesoramiento.acceso(asesorId, i.getEmpresaId());
        validarFechas(d);
        List<Long> antes = lineas.findByIntervencionIdOrderById(id).stream().map(IntervencionProducto::getProductoId).sorted().toList();
        boolean recalcular = !i.getFechaInicio().equals(d.fechaInicio()) || !antes.equals(d.productoIds().stream().distinct().sorted().toList());
        copiar(i, d);
        if (recalcular) {
            List<Producto> lista = productosValidos(acceso, d.productoIds());
            lineas.deleteByIntervencionId(id);
            lineas.flush();
            guardarLineaDeBase(i, lista);
        }
        return detalle(i, true);
    }

    @Transactional
    public void eliminar(Long asesorId, Long id) {
        Intervencion i = intervenciones.findByIdAndAsesorId(id, asesorId).orElseThrow(() -> ApiException.noEncontrado("Intervención no encontrada"));
        lineas.deleteByIntervencionId(id);
        intervenciones.delete(i);
    }

    /** El asesor ve el impacto mientras tenga acceso vigente a la empresa. */
    @Transactional(readOnly = true)
    public Detalle detalleAsesor(Long asesorId, Long id) {
        Intervencion i = intervenciones.findByIdAndAsesorId(id, asesorId).orElseThrow(() -> ApiException.noEncontrado("Intervención no encontrada"));
        asesoramiento.acceso(asesorId, i.getEmpresaId());
        return detalle(i, true);
    }

    // ---------- Empresa (criterio 6) ----------

    @Transactional(readOnly = true)
    public List<IntervencionFila> deEmpresa(Long empresaId) {
        return intervenciones.findByEmpresaIdOrderByFechaInicioDescIdDesc(empresaId).stream().map(this::fila).toList();
    }

    @Transactional(readOnly = true)
    public Detalle detalleEmpresa(Long empresaId, Long id) {
        Intervencion i = intervenciones.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Intervención no encontrada"));
        return detalle(i, false);
    }

    // ---------- Informe PDF (criterio 7) ----------

    public byte[] pdf(Detalle d, Membrete membrete) {
        IntervencionFila f = d.intervencion();
        Resumen r = d.resumen();
        DocumentoPdf doc = new DocumentoPdf(membrete, "Informe de impacto · " + f.titulo(), true);
        doc.subtitulo(f.empresa() + " · " + f.tipoDescripcion() + " · " + DocumentoPdf.fecha(f.fechaInicio()) + " al "
                + DocumentoPdf.fecha(f.fechaFin()) + " · " + estadoTexto(f.estado()) + " · Asesor: " + f.asesor());
        doc.indicadores(List.of(
                new String[] { "Merma de proceso", pct(r.mermaBase()) + " → " + pct(r.mermaActual()), puntos(r.mermaBase(), r.mermaActual()) },
                new String[] { "Costo unitario", r.variacionCosto() == null ? "—" : DocumentoPdf.porcentaje(r.variacionCosto()),
                        "$ " + DocumentoPdf.pesos(r.costoBase()) + " → $ " + DocumentoPdf.pesos(r.costoActual()) },
                new String[] { "Margen", pct(r.margenBase()) + " → " + pct(r.margenActual()), puntos(r.margenBase(), r.margenActual()) },
                new String[] { "Ahorro estimado anual", r.ahorroAnual() == null ? "—" : "$ " + DocumentoPdf.pesos(r.ahorroAnual()),
                        r.faltaVolumen() ? "Falta el volumen anual de algún producto" : "a volumen actual" }));
        if (d.descripcion() != null && !d.descripcion().isBlank()) {
            doc.seccion("Descripción");
            doc.texto(d.descripcion());
        }
        doc.seccion("Impacto por producto");
        List<List<String>> filas = new ArrayList<>();
        for (ProductoImpacto p : d.productos()) {
            filas.add(List.of(p.producto() + (p.presentacion() != null ? " · " + p.presentacion() : ""),
                    DocumentoPdf.pesos(p.costoBase()), DocumentoPdf.pesos(p.costoActual()),
                    p.variacionCosto() == null ? "—" : DocumentoPdf.porcentaje(p.variacionCosto()),
                    pct(p.mermaBase()) + " → " + pct(p.mermaActual()),
                    numero(p.kwhBase()) + " → " + numero(p.kwhActual()),
                    pct(p.margenBase()) + " → " + pct(p.margenActual()),
                    p.volumenAnual() == null ? "—" : DocumentoPdf.numero(BigDecimal.valueOf(p.volumenAnual())),
                    p.ahorroAnual() == null ? "—" : DocumentoPdf.pesos(p.ahorroAnual())));
        }
        doc.tabla(List.of("Producto", "Costo base ($)", "Costo actual ($)", "Variación", "Merma", "kWh por lote", "Margen",
                "Volumen anual (u)", "Ahorro anual ($)"),
                new float[] { 3f, 1.3f, 1.3f, 1f, 1.4f, 1.4f, 1.5f, 1.2f, 1.4f },
                new boolean[] { false, true, true, true, true, true, true, true, true }, filas);
        if (!d.evolucion().meses().isEmpty()) {
            doc.seccion("Costo unitario por mes ($)");
            List<String> encabezado = new ArrayList<>(List.of("Producto"));
            encabezado.addAll(d.evolucion().meses());
            float[] anchos = new float[encabezado.size()];
            boolean[] derecha = new boolean[encabezado.size()];
            anchos[0] = 2.5f;
            for (int k = 1; k < anchos.length; k++) { anchos[k] = 1f; derecha[k] = true; }
            List<List<String>> ev = new ArrayList<>();
            for (SerieProducto s : d.evolucion().series()) {
                List<String> fila = new ArrayList<>(List.of(s.nombre()));
                s.valores().forEach(v -> fila.add(v == null ? "—" : DocumentoPdf.pesos(v)));
                ev.add(fila);
            }
            doc.tabla(encabezado, anchos, derecha, ev);
        }
        d.notas().forEach(doc::nota);
        return doc.generar();
    }

    // =====================================================================
    // Cálculos
    // =====================================================================

    private void guardarLineaDeBase(Intervencion i, List<Producto> lista) {
        LocalDate hoy = LocalDate.now();
        boolean pasada = i.getFechaInicio().isBefore(hoy);
        CostosEnFecha historicos = pasada ? reportes.costosEnFecha(i.getEmpresaId(), i.getFechaInicio()) : null;
        for (Producto p : lista) {
            Presentacion pr = p.getPresentaciones().get(0);
            BigDecimal costo = pasada ? historicos.porPresentacion().getOrDefault(pr.getId(), pr.getCostoTotal()) : pr.getCostoTotal();
            BigDecimal precio = pasada ? precioEnFecha(pr, i.getFechaInicio()) : pr.getPrecioVenta();
            BigDecimal margen = precio != null && costo != null && precio.signum() > 0 ? CalculadoraCostos.margenReal(precio, costo) : null;
            IntervencionProducto l = new IntervencionProducto(i.getId(), p.getId());
            l.lineaDeBase(pr.getId(), costo, p.getMermaProceso(), p.getKwh(), margen);
            lineas.save(l);
        }
    }

    private BigDecimal precioEnFecha(Presentacion pr, LocalDate fecha) {
        return preciosProducto.historial(pr.getId()).stream().filter(h -> !h.getFecha().isAfter(fecha)).findFirst()
                .map(PrecioProducto::getPrecioMinorista).orElse(pr.getPrecioVenta());
    }

    private Detalle detalle(Intervencion i, boolean editable) {
        List<IntervencionProducto> ls = lineas.findByIntervencionIdOrderById(i.getId());
        List<ProductoImpacto> impactos = new ArrayList<>();
        Map<Long, String> nombres = new java.util.LinkedHashMap<>();
        for (IntervencionProducto l : ls) {
            Producto p = productos.findById(l.getProductoId()).orElse(null);
            if (p == null) continue;
            Presentacion pr = p.getPresentaciones().stream().filter(x -> x.getId().equals(l.getPresentacionId())).findFirst()
                    .orElse(p.getPresentaciones().isEmpty() ? null : p.getPresentaciones().get(0));
            BigDecimal costo = pr == null ? null : pr.getCostoTotal();
            BigDecimal precio = pr == null ? null : pr.getPrecioVenta();
            BigDecimal margen = precio != null && costo != null && precio.signum() > 0 ? CalculadoraCostos.margenReal(precio, costo) : null;
            BigDecimal ahorro = p.getVolumenAnual() == null || l.getCostoBase() == null || costo == null ? null
                    : l.getCostoBase().subtract(costo).multiply(BigDecimal.valueOf(p.getVolumenAnual())).setScale(2, RoundingMode.HALF_UP);
            impactos.add(new ProductoImpacto(p.getId(), p.getNombre(), pr == null ? null : pr.getNombre(), l.getCostoBase(), costo,
                    ReporteServicio.variacion(l.getCostoBase(), costo), l.getMermaBase(), p.getMermaProceso(), l.getKwhBase(), p.getKwh(),
                    l.getMargenBase(), margen, p.getVolumenAnual(), ahorro));
            if (pr != null) nombres.put(pr.getId(), p.getNombre());
        }
        Resumen resumen = new Resumen(promedio(impactos, ProductoImpacto::mermaBase), promedio(impactos, ProductoImpacto::mermaActual),
                promedio(impactos, ProductoImpacto::variacionCosto), promedio(impactos, ProductoImpacto::costoBase),
                promedio(impactos, ProductoImpacto::costoActual), promedio(impactos, ProductoImpacto::margenBase),
                promedio(impactos, ProductoImpacto::margenActual),
                impactos.stream().map(ProductoImpacto::ahorroAnual).filter(Objects::nonNull).reduce(BigDecimal::add).orElse(null),
                impactos.stream().anyMatch(x -> x.volumenAnual() == null));
        List<String> notas = new ArrayList<>();
        notas.add("Línea de base: valores de la presentación principal a la fecha de inicio. Para fechas pasadas, el costo se "
                + "reconstruye con los precios de insumos de ese día; la merma y el consumo de energía son los registrados al crear la intervención.");
        notas.add("Ahorro estimado anual = (costo unitario de base − costo unitario actual) × volumen anual informado por la empresa.");
        notas.add("La variación del costo incluye también los cambios de precio de los insumos (inflación), no solo el efecto de la intervención: "
                + "para aislarlo, mirá la merma y el consumo de energía.");
        if (i.estado() != Intervencion.Estado.FINALIZADA) notas.add("La intervención todavía no terminó: el impacto es parcial.");
        if (resumen.faltaVolumen()) notas.add("Falta el volumen anual de algún producto: la empresa lo carga en la hoja de costos.");
        return new Detalle(fila(i), i.getDescripcion(), impactos, resumen, evolucion(i, nombres), notas, editable);
    }

    /** Criterio 5: tres meses antes del inicio hasta dos después del fin (o hasta hoy), como máximo 18 meses. */
    private Evolucion evolucion(Intervencion i, Map<Long, String> nombres) {
        YearMonth ahora = YearMonth.now();
        YearMonth desde = YearMonth.from(i.getFechaInicio()).minusMonths(3);
        YearMonth hasta = YearMonth.from(i.getFechaFin()).plusMonths(2);
        if (hasta.isAfter(ahora)) hasta = ahora;
        if (desde.isAfter(hasta)) desde = hasta.minusMonths(5);
        if (desde.plusMonths(MAX_MESES - 1).isBefore(hasta)) desde = hasta.minusMonths(MAX_MESES - 1);
        List<String> meses = new ArrayList<>();
        Map<Long, List<BigDecimal>> valores = new java.util.LinkedHashMap<>();
        nombres.keySet().forEach(k -> valores.put(k, new ArrayList<>()));
        Integer inicio = null, fin = null;
        int idx = 0;
        for (YearMonth m = desde; !m.isAfter(hasta); m = m.plusMonths(1), idx++) {
            meses.add(MESES[m.getMonthValue() - 1] + " " + String.valueOf(m.getYear()).substring(2));
            if (m.equals(YearMonth.from(i.getFechaInicio()))) inicio = idx;
            if (m.equals(YearMonth.from(i.getFechaFin()))) fin = idx;
            Map<Long, BigDecimal> c = reportes.costosEnFecha(i.getEmpresaId(), m.equals(ahora) ? LocalDate.now() : m.atEndOfMonth()).porPresentacion();
            valores.forEach((k, l) -> l.add(c.get(k)));
        }
        List<SerieProducto> series = new ArrayList<>();
        valores.forEach((k, l) -> series.add(new SerieProducto(nombres.get(k), l)));
        return new Evolucion(meses, series, inicio, fin);
    }

    private static BigDecimal promedio(List<ProductoImpacto> l, Function<ProductoImpacto, BigDecimal> campo) {
        List<BigDecimal> v = l.stream().map(campo).filter(Objects::nonNull).toList();
        if (v.isEmpty()) return null;
        return v.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(v.size()), 2, RoundingMode.HALF_UP);
    }

    // ---------- Auxiliares ----------

    private List<Producto> productosValidos(AccesoAsesor acceso, List<Long> ids) {
        List<Producto> lista = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            Producto p = productos.findByIdAndEmpresaId(id, acceso.getEmpresaId())
                    .orElseThrow(() -> ApiException.campos(Map.of("productoIds", "Hay un producto que no es de la empresa")));
            if (acceso.getCategoriaId() != null && !acceso.getCategoriaId().equals(p.getCategoria().getId())) {
                throw ApiException.campos(Map.of("productoIds", p.getNombre() + " está fuera del alcance que te compartieron"));
            }
            if (p.getTipo() != TipoProducto.TERMINADO || p.getEstado() != EstadoProducto.ACTIVO || p.getPresentaciones().isEmpty()) {
                throw ApiException.campos(Map.of("productoIds", p.getNombre() + " no es un producto terminado activo"));
            }
            lista.add(p);
        }
        return lista;
    }

    private static void validarFechas(GuardarIntervencion d) {
        if (d.fechaFin().isBefore(d.fechaInicio())) {
            throw ApiException.campos(Map.of("fechaFin", "La fecha de fin tiene que ser igual o posterior al inicio"));
        }
    }

    private static void copiar(Intervencion i, GuardarIntervencion d) {
        i.setTitulo(d.titulo().trim());
        i.setTipo(d.tipo());
        i.setDescripcion(d.descripcion() == null || d.descripcion().isBlank() ? null : d.descripcion().trim());
        i.setFechaInicio(d.fechaInicio());
        i.setFechaFin(d.fechaFin());
    }

    private IntervencionFila fila(Intervencion i) {
        String empresa = empresas.findById(i.getEmpresaId()).map(Empresa::getRazonSocial).orElse("");
        String asesor = usuarios.findById(i.getAsesorId()).map(Usuario::getNombre).orElse("");
        List<String> nombres = lineas.findByIntervencionIdOrderById(i.getId()).stream()
                .map(l -> productos.findById(l.getProductoId()).map(Producto::getNombre).orElse("")).toList();
        return new IntervencionFila(i.getId(), i.getEmpresaId(), empresa, asesor, i.getTitulo(), i.getTipo(), i.getTipo().getDescripcion(),
                i.getFechaInicio(), i.getFechaFin(), i.estado(), nombres);
    }

    private static String estadoTexto(Intervencion.Estado e) {
        return switch (e) {
            case PLANIFICADA -> "Planificada";
            case EN_CURSO -> "En curso";
            case FINALIZADA -> "Finalizada";
        };
    }

    private static String pct(BigDecimal v) {
        return v == null ? "—" : DocumentoPdf.porcentaje(v);
    }

    private static String numero(BigDecimal v) {
        return v == null ? "—" : DocumentoPdf.numero(v);
    }

    private static String puntos(BigDecimal antes, BigDecimal despues) {
        if (antes == null || despues == null) return "";
        BigDecimal d = despues.subtract(antes).setScale(1, RoundingMode.HALF_UP);
        return (d.signum() > 0 ? "+" : "") + DocumentoPdf.numero(d) + " puntos";
    }
}
