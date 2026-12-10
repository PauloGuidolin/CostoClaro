package ar.com.costoclaro.reporte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.comun.ExportadorExcel;
import ar.com.costoclaro.comun.Membrete;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.gasto.CategoriaGasto;
import ar.com.costoclaro.gasto.GastoFijo;
import ar.com.costoclaro.gasto.GastoFijoRepositorio;
import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.PrecioInsumo;
import ar.com.costoclaro.insumo.PrecioInsumoRepositorio;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.producto.CosteoServicio;
import ar.com.costoclaro.producto.CosteoServicio.CostoSimulado;
import ar.com.costoclaro.producto.CosteoServicio.Supuestos;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.producto.Presentacion;
import ar.com.costoclaro.producto.Producto;
import ar.com.costoclaro.producto.ProductoDtos.CosteoPresentacion;
import ar.com.costoclaro.producto.ProductoDtos.HojaCostos;
import ar.com.costoclaro.producto.ProductoRepositorio;
import ar.com.costoclaro.producto.ProductoServicio;
import ar.com.costoclaro.reporte.ReporteDtos.Columna;
import ar.com.costoclaro.reporte.ReporteDtos.Filtros;
import ar.com.costoclaro.reporte.ReporteDtos.Grafico;
import ar.com.costoclaro.reporte.ReporteDtos.Indicador;
import ar.com.costoclaro.reporte.ReporteDtos.Reporte;
import ar.com.costoclaro.reporte.ReporteDtos.Serie;
import ar.com.costoclaro.reporte.ReporteDtos.TipoColumna;
import ar.com.costoclaro.reporte.ReporteDtos.TipoGrafico;
import ar.com.costoclaro.reporte.ReporteDtos.TipoReporte;

/** Historia #27: los seis reportes, su vista previa y la exportación a PDF y Excel. Solo lee datos. */
@Service
public class ReporteServicio {

    private static final BigDecimal CIEN = new BigDecimal("100");
    private static final String[] MESES = { "Ene", "Feb", "Mar", "Abr", "May", "Jun", "Jul", "Ago", "Sep", "Oct", "Nov", "Dic" };

    private final ProductoRepositorio productos;
    private final ProductoServicio productoServicio;
    private final CosteoServicio costeo;
    private final InsumoRepositorio insumos;
    private final PrecioInsumoRepositorio precios;
    private final GastoFijoRepositorio gastos;
    private final ParametrosCosteoRepositorio parametros;

    public ReporteServicio(ProductoRepositorio productos, ProductoServicio productoServicio, CosteoServicio costeo,
                           InsumoRepositorio insumos, PrecioInsumoRepositorio precios, GastoFijoRepositorio gastos,
                           ParametrosCosteoRepositorio parametros) {
        this.productos = productos;
        this.productoServicio = productoServicio;
        this.costeo = costeo;
        this.insumos = insumos;
        this.precios = precios;
        this.gastos = gastos;
        this.parametros = parametros;
    }

    @Transactional(readOnly = true)
    public Reporte generar(Long empresaId, TipoReporte tipo, Filtros f) {
        return switch (tipo) {
            case COSTOS -> costos(empresaId, f);
            case RENTABILIDAD -> rentabilidad(empresaId, f);
            case EVOLUCION -> evolucion(empresaId, f);
            case EQUILIBRIO -> equilibrio(empresaId, f);
            case INSUMOS -> insumos(empresaId, f);
            case GASTOS -> gastos(empresaId, f);
        };
    }

    // ---------- Costos por producto ----------

    private Reporte costos(Long empresaId, Filtros f) {
        List<List<Object>> filas = new ArrayList<>();
        List<String> etiquetas = new ArrayList<>();
        List<List<BigDecimal>> series = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (Producto p : terminados(empresaId, f.categoriaId())) {
            HojaCostos h = productoServicio.hoja(empresaId, p.getId());
            boolean primera = true;
            for (CosteoPresentacion cp : h.costeo().presentaciones()) {
                if (cp.costoTotal() == null) continue;
                filas.add(Arrays.asList(p.getNombre(), cp.nombre(), cp.materiaPrima(), cp.manoObra(), cp.energia(), cp.costoEnvase(),
                        cp.costoIndirecto(), cp.costoTotal()));
                if (primera) {
                    etiquetas.add(p.getNombre());
                    BigDecimal[] v = { cp.materiaPrima(), cp.manoObra(), cp.energia(), cp.costoEnvase(), cp.costoIndirecto() };
                    for (int i = 0; i < 5; i++) series.get(i).add(cero(v[i]));
                    primera = false;
                }
            }
        }
        String[] nombres = { "Materia prima", "Mano de obra", "Energía", "Envase", "Gastos indirectos" };
        List<Serie> s = new ArrayList<>();
        for (int i = 0; i < 5; i++) s.add(new Serie(nombres[i], series.get(i)));
        return new Reporte(TipoReporte.COSTOS, "Costos por producto", subtituloCategoria(f), List.of(
                new Indicador("Productos", String.valueOf(etiquetas.size()))),
                new Grafico(TipoGrafico.APILADO, "Composición del costo unitario (presentación principal)", "$", etiquetas, s, null, null, null),
                List.of(col("Producto"), col("Presentación"), pesos("Materia prima"), pesos("Mano de obra"), pesos("Energía"),
                        pesos("Envase"), pesos("Indirectos"), pesos("Costo unitario")),
                filas, List.of(), List.of("Costos calculados con los precios vigentes de hoy."));
    }

    // ---------- Ranking de rentabilidad ----------

    private record FilaMargen(String producto, String presentacion, BigDecimal precio, BigDecimal costo, BigDecimal margen) {
        String nombre() {
            return producto + (presentacion.isEmpty() ? "" : " · " + presentacion);
        }
    }

    private Reporte rentabilidad(Long empresaId, Filtros f) {
        BigDecimal minimo = margenMinimo(empresaId);
        List<FilaMargen> lista = new ArrayList<>();
        for (Producto p : terminados(empresaId, f.categoriaId())) {
            for (Presentacion pr : p.getPresentaciones()) {
                if (pr.getPrecioVenta() == null || pr.getCostoTotal() == null) continue;
                String pres = p.getPresentaciones().size() > 1 ? pr.getNombre() : "";
                lista.add(new FilaMargen(p.getNombre(), pres, pr.getPrecioVenta(), pr.getCostoTotal(),
                        CalculadoraCostos.margenReal(pr.getPrecioVenta(), pr.getCostoTotal())));
            }
        }
        lista.sort(Comparator.comparing(FilaMargen::margen).reversed());
        List<List<Object>> filas = new ArrayList<>();
        int i = 1;
        for (FilaMargen m : lista) {
            filas.add(Arrays.asList(String.valueOf(i++), m.nombre(), m.precio(), m.costo(), m.precio().subtract(m.costo()), m.margen(),
                    m.margen().compareTo(minimo) < 0 ? "Bajo mínimo" : "En margen"));
        }
        BigDecimal promedio = lista.isEmpty() ? null : lista.stream().map(FilaMargen::margen).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(lista.size()), 2, RoundingMode.HALF_UP);
        long bajo = lista.stream().filter(m -> m.margen().compareTo(minimo) < 0).count();
        return new Reporte(TipoReporte.RENTABILIDAD, "Ranking de rentabilidad", subtituloCategoria(f), List.of(
                new Indicador("Margen promedio", promedio == null ? "—" : DocumentoPdf.porcentaje(promedio)),
                new Indicador("Margen mínimo", DocumentoPdf.porcentaje(minimo)),
                new Indicador("Bajo el mínimo", String.valueOf(bajo))),
                new Grafico(TipoGrafico.BARRAS, "Margen real por producto", "%", lista.stream().map(FilaMargen::nombre).toList(),
                        List.of(new Serie("Margen real", lista.stream().map(FilaMargen::margen).toList())), minimo, "Margen mínimo",
                        lista.stream().map(m -> m.margen().compareTo(minimo) < 0).toList()),
                List.of(col("#"), col("Producto"), pesos("Precio s/IVA"), pesos("Costo unitario"), pesos("Ganancia por unidad"),
                        pct("Margen real"), col("Estado")),
                filas, List.of(), List.of("Margen real = (precio de venta − costo unitario) ÷ precio de venta, sin IVA."));
    }

    // ---------- Evolución de costos ----------

    private Reporte evolucion(Long empresaId, Filtros f) {
        List<Producto> lista = terminados(empresaId, null);
        if (lista.isEmpty()) throw ApiException.invalido("Todavía no hay productos activos para analizar");
        Producto p = f.productoId() == null ? lista.get(0)
                : lista.stream().filter(x -> x.getId().equals(f.productoId())).findFirst()
                        .orElseThrow(() -> ApiException.noEncontrado("Producto no encontrado"));
        if (p.getPresentaciones().isEmpty()) throw ApiException.invalido("El producto no tiene presentaciones");
        Long presentacionId = p.getPresentaciones().get(0).getId();
        List<YearMonth> meses = meses(f);
        List<String> etiquetas = new ArrayList<>();
        List<BigDecimal> valores = new ArrayList<>();
        List<List<Object>> filas = new ArrayList<>();
        boolean usoPrimerPrecio = false;
        BigDecimal anterior = null;
        BigDecimal inicial = null;
        LocalDate hoy = LocalDate.now();
        for (YearMonth m : meses) {
            LocalDate fecha = m.equals(YearMonth.now()) ? hoy : m.atEndOfMonth();
            CostosEnFecha c = costosEnFecha(empresaId, fecha);
            usoPrimerPrecio |= c.usoPrimerPrecio();
            BigDecimal costo = c.porPresentacion().get(presentacionId);
            if (costo == null) continue;
            if (inicial == null) inicial = costo;
            etiquetas.add(mes(m));
            valores.add(costo);
            filas.add(Arrays.asList(mes(m), costo, anterior == null ? null : variacion(anterior, costo), variacion(inicial, costo)));
            anterior = costo;
        }
        List<String> notas = new ArrayList<>(List.of("Cada mes se recalcula con los precios de insumos y envases vigentes a fin de mes "
                + "y los gastos fijos de ese mes. La mano de obra y la energía se toman con sus valores actuales."));
        if (usoPrimerPrecio) notas.add("Para los meses anteriores al primer precio cargado de un insumo se usa ese primer precio.");
        String presentacion = p.getPresentaciones().get(0).getNombre();
        return new Reporte(TipoReporte.EVOLUCION, "Evolución del costo · " + p.getNombre(),
                presentacion + " · " + periodoTexto(meses), List.of(
                        new Indicador("Costo inicial", inicial == null ? "—" : "$ " + DocumentoPdf.pesos(inicial)),
                        new Indicador("Costo actual", anterior == null ? "—" : "$ " + DocumentoPdf.pesos(anterior)),
                        new Indicador("Variación del período", inicial == null ? "—" : DocumentoPdf.porcentaje(variacion(inicial, anterior)))),
                new Grafico(TipoGrafico.LINEA, "Costo unitario por mes", "$", etiquetas, List.of(new Serie("Costo unitario", valores)),
                        null, null, null),
                List.of(col("Mes"), pesos("Costo unitario"), pct("Variación mensual"), pct("Variación acumulada")),
                filas, List.of(), notas);
    }

    /** Costo unitario de cada presentación a una fecha. {@code usoPrimerPrecio}: algún insumo no tenía precio todavía. */
    public record CostosEnFecha(Map<Long, BigDecimal> porPresentacion, boolean usoPrimerPrecio) {
    }

    /**
     * Reconstruye el costo de todas las presentaciones a una fecha con los precios de insumos y envases vigentes ese día
     * y los gastos fijos de ese mes, usando el mismo motor del simulador (no guarda nada). La mano de obra y la energía se
     * toman con sus valores actuales. Lo usan la evolución de costos y las intervenciones (historia #32).
     */
    @Transactional(readOnly = true)
    public CostosEnFecha costosEnFecha(Long empresaId, LocalDate fecha) {
        List<Insumo> todos = new ArrayList<>(insumos.listarActivos(empresaId, TipoInsumo.INSUMO));
        todos.addAll(insumos.listarActivos(empresaId, TipoInsumo.ENVASE));
        Map<Long, BigDecimal> preciosDia = new HashMap<>();
        boolean usoPrimerPrecio = false;
        for (Insumo i : todos) {
            var vigente = precios.findFirstByInsumoIdAndFechaLessThanEqualOrderByFechaDescIdDesc(i.getId(), fecha);
            if (vigente.isEmpty()) {
                usoPrimerPrecio = true;
                vigente = precios.findFirstByInsumoIdAndFechaGreaterThanEqualOrderByFechaAscIdAsc(i.getId(), LocalDate.of(1900, 1, 1));
            }
            vigente.ifPresent(v -> preciosDia.put(i.getId(), v.getPrecioUnitario()));
        }
        String periodo = YearMonth.from(fecha).toString();
        BigDecimal gastosMes = gastos.findFirstByEmpresaIdAndPeriodoLessThanEqualOrderByPeriodoDesc(empresaId, periodo)
                .map(g -> gastos.total(empresaId, g.getPeriodo())).orElse(BigDecimal.ZERO);
        Map<Long, BigDecimal> resultado = new HashMap<>();
        for (CostoSimulado c : costeo.simular(empresaId, new Supuestos(preciosDia, Map.of(), null, null, gastosMes, new HashMap<>()))) {
            if (c.costoSimulado() != null) resultado.put(c.presentacionId(), c.costoSimulado());
        }
        return new CostosEnFecha(resultado, usoPrimerPrecio);
    }

    // ---------- Punto de equilibrio ----------

    private record FilaEquilibrio(Long id, String nombre, BigDecimal precio, BigDecimal variable, BigDecimal contribucion) {
    }

    private Reporte equilibrio(Long empresaId, Filtros f) {
        BigDecimal fijos = costeo.gastosFijosVigentes(empresaId);
        List<FilaEquilibrio> lista = new ArrayList<>();
        for (Producto p : terminados(empresaId, f.categoriaId())) {
            if (p.getPresentaciones().isEmpty() || p.getPresentaciones().get(0).getPrecioVenta() == null) continue;
            HojaCostos h = productoServicio.hoja(empresaId, p.getId());
            if (h.costeo().presentaciones().isEmpty()) continue;
            CosteoPresentacion cp = h.costeo().presentaciones().get(0);
            if (cp.costoTotal() == null) continue;
            BigDecimal precio = p.getPresentaciones().get(0).getPrecioVenta();
            // Costo variable = costo unitario sin los gastos fijos prorrateados
            BigDecimal variable = cp.costoTotal().subtract(cero(cp.costoIndirecto()));
            lista.add(new FilaEquilibrio(p.getId(), p.getNombre() + " · " + cp.nombre(), precio, variable, precio.subtract(variable)));
        }
        // Mezcla de ventas (criterio 4): la indicada por el usuario o, si no hay, partes iguales
        Map<Long, BigDecimal> mezcla = mezcla(f.mezcla());
        List<FilaEquilibrio> validos = lista.stream().filter(x -> x.contribucion().signum() > 0).toList();
        Map<Long, BigDecimal> pesos = new LinkedHashMap<>();
        for (FilaEquilibrio x : validos) {
            BigDecimal w = mezcla.isEmpty() ? BigDecimal.ONE : mezcla.getOrDefault(x.id(), BigDecimal.ZERO);
            if (w.signum() > 0) pesos.put(x.id(), w);
        }
        BigDecimal suma = pesos.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal contribucionPonderada = BigDecimal.ZERO;
        for (FilaEquilibrio x : validos) {
            BigDecimal w = pesos.getOrDefault(x.id(), BigDecimal.ZERO);
            if (suma.signum() > 0) {
                contribucionPonderada = contribucionPonderada.add(x.contribucion().multiply(w).divide(suma, 10, RoundingMode.HALF_UP));
            }
        }
        BigDecimal totalUnidades = contribucionPonderada.signum() > 0 && fijos.signum() > 0
                ? fijos.divide(contribucionPonderada, 0, RoundingMode.CEILING) : null;

        List<List<Object>> filas = new ArrayList<>();
        List<String> etiquetas = new ArrayList<>();
        List<BigDecimal> valores = new ArrayList<>();
        BigDecimal facturacion = BigDecimal.ZERO;
        for (FilaEquilibrio x : lista) {
            boolean cubre = x.contribucion().signum() > 0;
            BigDecimal pe = cubre && fijos.signum() > 0 ? fijos.divide(x.contribucion(), 0, RoundingMode.CEILING) : null;
            BigDecimal w = pesos.getOrDefault(x.id(), BigDecimal.ZERO);
            BigDecimal porcentaje = suma.signum() > 0 ? w.multiply(CIEN).divide(suma, 1, RoundingMode.HALF_UP) : BigDecimal.ZERO;
            BigDecimal unidadesMezcla = totalUnidades == null || porcentaje.signum() == 0 ? null
                    : totalUnidades.multiply(porcentaje).divide(CIEN, 0, RoundingMode.CEILING);
            if (unidadesMezcla != null) facturacion = facturacion.add(unidadesMezcla.multiply(x.precio()));
            filas.add(Arrays.asList(x.nombre(), x.precio(), x.variable(), x.contribucion(),
                    pe != null ? pe : cubre ? null : "No alcanza", porcentaje, unidadesMezcla));
            if (pe != null) {
                etiquetas.add(x.nombre());
                valores.add(pe);
            }
        }
        List<String> notas = new ArrayList<>(List.of(
                "Punto de equilibrio = gastos fijos ÷ (precio − costo variable unitario). El costo variable es el costo unitario sin los gastos indirectos.",
                "\"Solo este producto\": unidades a vender por mes si fuera el único producto. \"Con la mezcla\": unidades de cada uno para cubrir los gastos fijos vendiendo en esa proporción."));
        if (mezcla.isEmpty()) notas.add("No indicaste una mezcla de ventas: se supone que todos los productos se venden en partes iguales.");
        if (lista.stream().anyMatch(x -> x.contribucion().signum() <= 0)) notas.add("\"No alcanza\": el precio no cubre ni el costo variable.");
        if (fijos.signum() == 0) notas.add("No hay gastos fijos cargados: el punto de equilibrio no se puede calcular.");
        return new Reporte(TipoReporte.EQUILIBRIO, "Punto de equilibrio", "Mensual · " + subtituloCategoria(f), List.of(
                new Indicador("Gastos fijos mensuales", "$ " + DocumentoPdf.pesos(fijos)),
                new Indicador("Unidades con la mezcla", totalUnidades == null ? "—" : DocumentoPdf.numero(totalUnidades)),
                new Indicador("Facturación de equilibrio", totalUnidades == null ? "—" : "$ " + DocumentoPdf.pesos(facturacion))),
                new Grafico(TipoGrafico.BARRAS, "Unidades por mes para cubrir los gastos fijos (solo ese producto)", "u",
                        etiquetas, List.of(new Serie("Unidades", valores)), null, null, null),
                List.of(col("Producto"), pesos("Precio s/IVA"), pesos("Costo variable"), pesos("Contribución"),
                        num("Equilibrio solo este producto (u)"), pct("Mezcla"), num("Equilibrio con la mezcla (u)")),
                filas, List.of(), notas);
    }

    static Map<Long, BigDecimal> mezcla(String texto) {
        Map<Long, BigDecimal> m = new HashMap<>();
        if (texto == null || texto.isBlank()) return m;
        try {
            for (String parte : texto.split(",")) {
                String[] kv = parte.trim().split(":");
                if (kv.length != 2) continue;
                BigDecimal v = new BigDecimal(kv[1].trim());
                if (v.signum() < 0) throw ApiException.invalido("Los porcentajes de la mezcla no pueden ser negativos");
                m.put(Long.valueOf(kv[0].trim()), v);
            }
        } catch (NumberFormatException e) {
            throw ApiException.invalido("La mezcla de ventas no es válida");
        }
        return m;
    }

    // ---------- Variación de precios de insumos ----------

    private record FilaInsumo(String nombre, String tipo, String categoria, String unidad, BigDecimal inicial, BigDecimal fin,
                              BigDecimal variacion) {
    }

    private Reporte insumos(Long empresaId, Filtros f) {
        List<YearMonth> meses = meses(f);
        LocalDate inicio = meses.get(0).atDay(1);
        LocalDate fin = meses.get(meses.size() - 1).atEndOfMonth().isAfter(LocalDate.now()) ? LocalDate.now()
                : meses.get(meses.size() - 1).atEndOfMonth();
        boolean filtra = f.categoriaInsumo() != null && !f.categoriaInsumo().isBlank();
        List<FilaInsumo> lista = new ArrayList<>();
        for (TipoInsumo tipo : TipoInsumo.values()) {
            for (Insumo i : insumos.listarActivos(empresaId, tipo)) {
                if (filtra && !f.categoriaInsumo().equalsIgnoreCase(i.getCategoria())) continue;
                BigDecimal antes = precios.findFirstByInsumoIdAndFechaLessThanEqualOrderByFechaDescIdDesc(i.getId(), inicio.minusDays(1))
                        .or(() -> precios.findFirstByInsumoIdAndFechaGreaterThanEqualOrderByFechaAscIdAsc(i.getId(), inicio)
                                .filter(p -> !p.getFecha().isAfter(fin)))
                        .map(PrecioInsumo::getPrecioUnitario).orElse(null);
                BigDecimal despues = precios.findFirstByInsumoIdAndFechaLessThanEqualOrderByFechaDescIdDesc(i.getId(), fin)
                        .map(PrecioInsumo::getPrecioUnitario).orElse(null);
                if (antes == null || despues == null || antes.signum() == 0) continue;
                lista.add(new FilaInsumo(i.getNombre(), tipo == TipoInsumo.ENVASE ? "Envase" : "Insumo",
                        i.getCategoria() == null ? "—" : i.getCategoria(), i.getUnidad().getSimbolo(), antes, despues, variacion(antes, despues)));
            }
        }
        lista.sort(Comparator.comparing(FilaInsumo::variacion).reversed());
        List<List<Object>> filas = lista.stream().map(x -> Arrays.<Object>asList(x.nombre(), x.tipo(), x.categoria(), x.unidad(),
                x.inicial(), x.fin(), x.variacion())).toList();
        List<FilaInsumo> conCambio = lista.stream().filter(x -> x.variacion().signum() != 0).limit(15).toList();
        long aumentos = lista.stream().filter(x -> x.variacion().signum() > 0).count();
        BigDecimal promedio = lista.isEmpty() ? null : lista.stream().map(FilaInsumo::variacion).reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(lista.size()), 1, RoundingMode.HALF_UP);
        return new Reporte(TipoReporte.INSUMOS, "Variación de precios de insumos",
                periodoTexto(meses) + (filtra ? " · Categoría " + f.categoriaInsumo() : ""),
                List.of(new Indicador("Insumos y envases", String.valueOf(lista.size())), new Indicador("Con aumento", String.valueOf(aumentos)),
                        new Indicador("Variación promedio", promedio == null ? "—" : DocumentoPdf.porcentaje(promedio))),
                new Grafico(TipoGrafico.BARRAS, "Variación del precio en el período", "%", conCambio.stream().map(FilaInsumo::nombre).toList(),
                        List.of(new Serie("Variación", conCambio.stream().map(FilaInsumo::variacion).toList())), null, null, null),
                List.of(col("Insumo o envase"), col("Tipo"), col("Categoría"), col("Unidad"), pesos("Precio inicial"),
                        pesos("Precio final"), pct("Variación")),
                filas, List.of(), List.of("Precios por unidad de uso, sin IVA. Precio inicial: el vigente al comenzar el período."));
    }

    // ---------- Gastos fijos ----------

    private Reporte gastos(Long empresaId, Filtros f) {
        List<YearMonth> meses = meses(f);
        Map<CategoriaGasto, BigDecimal[]> porCategoria = new EnumMap<>(CategoriaGasto.class);
        BigDecimal[] totales = ceros(meses.size());
        for (int i = 0; i < meses.size(); i++) {
            for (GastoFijo g : gastos.findByEmpresaIdAndPeriodoOrderByCategoriaAscConceptoAsc(empresaId, meses.get(i).toString())) {
                BigDecimal[] fila = porCategoria.computeIfAbsent(g.getCategoria(), k -> ceros(meses.size()));
                fila[i] = fila[i].add(g.getMonto());
                totales[i] = totales[i].add(g.getMonto());
            }
        }
        List<Columna> columnas = new ArrayList<>(List.of(col("Categoría")));
        meses.forEach(m -> columnas.add(pesos(mes(m))));
        columnas.add(pesos("Total"));
        List<List<Object>> filas = new ArrayList<>();
        List<Serie> series = new ArrayList<>();
        porCategoria.forEach((cat, valores) -> {
            List<Object> fila = new ArrayList<>(List.of(cat.getDescripcion()));
            fila.addAll(Arrays.asList(valores));
            fila.add(Arrays.stream(valores).reduce(BigDecimal.ZERO, BigDecimal::add));
            filas.add(fila);
            series.add(new Serie(cat.getDescripcion(), Arrays.asList(valores)));
        });
        BigDecimal total = Arrays.stream(totales).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<Object> filaTotal = new ArrayList<>(List.of("Total"));
        filaTotal.addAll(Arrays.asList(totales));
        filaTotal.add(total);
        filas.add(filaTotal);
        long conGastos = Arrays.stream(totales).filter(t -> t.signum() > 0).count();
        return new Reporte(TipoReporte.GASTOS, "Gastos fijos", periodoTexto(meses), List.of(
                new Indicador("Total del período", "$ " + DocumentoPdf.pesos(total)),
                new Indicador("Promedio mensual", conGastos == 0 ? "—"
                        : "$ " + DocumentoPdf.pesos(total.divide(BigDecimal.valueOf(conGastos), 2, RoundingMode.HALF_UP))),
                new Indicador("Meses con gastos cargados", conGastos + " de " + meses.size())),
                new Grafico(TipoGrafico.APILADO, "Gastos fijos mensuales por categoría", "$", meses.stream().map(ReporteServicio::mes).toList(),
                        series, null, null, null),
                columnas, filas, List.of(filas.size() - 1),
                conGastos < meses.size() ? List.of("Los meses sin gastos cargados figuran en cero.") : List.of());
    }

    // ---------- Exportación (criterio 5) ----------

    public byte[] pdf(Reporte r, Membrete membrete) {
        DocumentoPdf doc = new DocumentoPdf(membrete, r.titulo(), r.columnas().size() > 7);
        doc.subtitulo(r.subtitulo());
        if (!r.indicadores().isEmpty()) {
            doc.indicadores(r.indicadores().stream().map(i -> new String[] { i.titulo(), i.valor() }).toList());
        }
        if (r.filas().isEmpty()) {
            doc.texto("No hay datos para los filtros elegidos.");
        } else {
            int n = r.columnas().size();
            float[] anchos = new float[n];
            boolean[] derecha = new boolean[n];
            for (int i = 0; i < n; i++) {
                Columna c = r.columnas().get(i);
                derecha[i] = c.tipo() != TipoColumna.TEXTO;
                anchos[i] = c.tipo() != TipoColumna.TEXTO ? 1.5f : i == 0 || c.titulo().equals("Producto") ? 3f : 1.4f;
            }
            if (r.columnas().get(0).titulo().equals("#")) anchos[0] = 0.5f;
            List<List<String>> filas = new ArrayList<>();
            for (int f = 0; f < r.filas().size(); f++) {
                List<Object> fila = r.filas().get(f);
                List<String> texto = new ArrayList<>();
                for (int c = 0; c < fila.size(); c++) texto.add(formato(fila.get(c), r.columnas().get(c).tipo()));
                if (r.filasTotal().contains(f)) texto.set(0, "**" + texto.get(0));
                filas.add(texto);
            }
            doc.seccion("Detalle");
            doc.tabla(r.columnas().stream().map(ReporteServicio::titulo).toList(), anchos, derecha, filas);
        }
        r.notas().forEach(doc::nota);
        return doc.generar();
    }

    public byte[] excel(Reporte r, Membrete membrete) {
        List<List<Object>> filas = new ArrayList<>(r.filas());
        filas.add(List.of());
        r.indicadores().forEach(i -> filas.add(List.of(i.titulo() + ": " + i.valor())));
        r.notas().forEach(n -> filas.add(List.of(n)));
        String hoja = r.titulo().length() > 31 ? r.titulo().substring(0, 31) : r.titulo();
        return ExportadorExcel.generar(hoja.replaceAll("[\\\\/?*\\[\\]:]", "-"), membrete, r.titulo() + " · " + r.subtitulo(),
                r.columnas().stream().map(ReporteServicio::titulo).toList(), filas);
    }

    private static String titulo(Columna c) {
        return switch (c.tipo()) {
            case PESOS -> c.titulo() + " ($)";
            case PORCENTAJE -> c.titulo() + " (%)";
            default -> c.titulo();
        };
    }

    private static String formato(Object v, TipoColumna t) {
        if (v == null) return "—";
        if (v instanceof BigDecimal n) {
            return switch (t) {
                case PESOS -> DocumentoPdf.pesos(n);
                case PORCENTAJE -> DocumentoPdf.porcentaje(n);
                default -> DocumentoPdf.numero(n);
            };
        }
        return v.toString();
    }

    // ---------- Auxiliares ----------

    private List<Producto> terminados(Long empresaId, Long categoriaId) {
        return productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO).stream()
                .filter(p -> !p.esSemielaborado())
                .filter(p -> categoriaId == null || p.getCategoria().getId().equals(categoriaId))
                .sorted(Comparator.comparing(Producto::getNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private String subtituloCategoria(Filtros f) {
        if (f.categoriaId() == null) return "Todas las categorías";
        return productos.findAll().stream().filter(p -> p.getCategoria().getId().equals(f.categoriaId())).findFirst()
                .map(p -> "Categoría " + p.getCategoria().getNombre()).orElse("Categoría seleccionada");
    }

    /** Meses del período (por defecto, los últimos 6). Máximo 24 meses. */
    static List<YearMonth> meses(Filtros f) {
        YearMonth hasta = parse(f.hasta(), YearMonth.now());
        if (hasta.isAfter(YearMonth.now())) hasta = YearMonth.now();
        YearMonth desde = parse(f.desde(), hasta.minusMonths(5));
        if (desde.isAfter(hasta)) throw ApiException.invalido("El período \"desde\" tiene que ser anterior o igual a \"hasta\"");
        if (desde.plusMonths(23).isBefore(hasta)) throw ApiException.invalido("El período puede abarcar como máximo 24 meses");
        List<YearMonth> lista = new ArrayList<>();
        for (YearMonth m = desde; !m.isAfter(hasta); m = m.plusMonths(1)) lista.add(m);
        return lista;
    }

    private static YearMonth parse(String s, YearMonth porDefecto) {
        if (s == null || s.isBlank()) return porDefecto;
        try {
            return YearMonth.parse(s);
        } catch (DateTimeParseException e) {
            throw ApiException.invalido("El período debe tener el formato AAAA-MM");
        }
    }

    static String mes(YearMonth m) {
        return MESES[m.getMonthValue() - 1] + " " + m.getYear();
    }

    private static String periodoTexto(List<YearMonth> meses) {
        return meses.size() == 1 ? mes(meses.get(0)) : mes(meses.get(0)) + " a " + mes(meses.get(meses.size() - 1));
    }

    public static BigDecimal variacion(BigDecimal antes, BigDecimal despues) {
        if (antes == null || despues == null || antes.signum() == 0) return null;
        return despues.subtract(antes).multiply(CIEN).divide(antes, 1, RoundingMode.HALF_UP);
    }

    private BigDecimal margenMinimo(Long empresaId) {
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getMargenMinimo).orElse(new BigDecimal("20"));
    }

    private static BigDecimal[] ceros(int n) {
        BigDecimal[] a = new BigDecimal[n];
        Arrays.fill(a, BigDecimal.ZERO);
        return a;
    }

    private static BigDecimal cero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static Columna col(String t) {
        return new Columna(t, TipoColumna.TEXTO);
    }

    private static Columna pesos(String t) {
        return new Columna(t, TipoColumna.PESOS);
    }

    private static Columna pct(String t) {
        return new Columna(t, TipoColumna.PORCENTAJE);
    }

    private static Columna num(String t) {
        return new Columna(t, TipoColumna.NUMERO);
    }
}
