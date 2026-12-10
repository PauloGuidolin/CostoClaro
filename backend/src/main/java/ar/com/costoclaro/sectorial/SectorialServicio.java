package ar.com.costoclaro.sectorial;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.ObjectMapper;

import ar.com.costoclaro.admin.RubroRepositorio;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.comun.ExportadorExcel;
import ar.com.costoclaro.comun.Membrete;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.Empresa;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.producto.IngredienteReceta;
import ar.com.costoclaro.producto.Presentacion;
import ar.com.costoclaro.producto.Producto;
import ar.com.costoclaro.producto.ProductoRepositorio;
import ar.com.costoclaro.producto.TipoProducto;
import ar.com.costoclaro.sectorial.CalculoSectorial.MuestraEmpresa;
import ar.com.costoclaro.sectorial.CalculoSectorial.MuestraProducto;
import ar.com.costoclaro.sectorial.CalculoSectorial.ResultadoRubro;
import ar.com.costoclaro.sectorial.CalculoSectorial.ResumenEmpresa;
import ar.com.costoclaro.sectorial.SectorialDtos.Comparativa;
import ar.com.costoclaro.sectorial.SectorialDtos.EnergiaRubro;
import ar.com.costoclaro.sectorial.SectorialDtos.FilaComparativa;
import ar.com.costoclaro.sectorial.SectorialDtos.FilaDispersion;
import ar.com.costoclaro.sectorial.SectorialDtos.Filtros;
import ar.com.costoclaro.sectorial.SectorialDtos.GuardarProductoTipo;
import ar.com.costoclaro.sectorial.SectorialDtos.Indicadores;
import ar.com.costoclaro.sectorial.SectorialDtos.NuevaSolicitud;
import ar.com.costoclaro.sectorial.SectorialDtos.PeriodoOpcion;
import ar.com.costoclaro.sectorial.SectorialDtos.ProductoTipoDto;
import ar.com.costoclaro.sectorial.SectorialDtos.SolicitudDto;
import ar.com.costoclaro.unidad.Magnitud;
import ar.com.costoclaro.usuario.Usuario;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Historias #30 y #31. Arma una muestra anónima por empresa participante (presentación principal de cada producto
 * terminado activo) y delega los promedios en {@link CalculoSectorial}. Nunca devuelve datos de otra empresa: solo
 * agregados de grupos con {@link CalculoSectorial#MINIMO} empresas o más.
 */
@Service
public class SectorialServicio {

    private static final Logger log = LoggerFactory.getLogger(SectorialServicio.class);
    private static final MathContext MC = new MathContext(20, RoundingMode.HALF_UP);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    private static final String[] MESES = { "enero", "febrero", "marzo", "abril", "mayo", "junio", "julio", "agosto",
            "septiembre", "octubre", "noviembre", "diciembre" };

    private final EmpresaRepositorio empresas;
    private final ProductoRepositorio productos;
    private final ProductoTipoRepositorio tipos;
    private final IndicadorSectorialRepositorio guardados;
    private final SolicitudAsistenciaRepositorio solicitudes;
    private final RubroRepositorio rubros;
    private final UsuarioRepositorio usuarios;
    private final ObjectMapper json;

    public SectorialServicio(EmpresaRepositorio empresas, ProductoRepositorio productos, ProductoTipoRepositorio tipos,
                             IndicadorSectorialRepositorio guardados, SolicitudAsistenciaRepositorio solicitudes, RubroRepositorio rubros,
                             UsuarioRepositorio usuarios, ObjectMapper json) {
        this.empresas = empresas;
        this.productos = productos;
        this.tipos = tipos;
        this.guardados = guardados;
        this.solicitudes = solicitudes;
        this.rubros = rubros;
        this.usuarios = usuarios;
        this.json = json;
    }

    // =====================================================================
    // Catálogo de tipos de producto
    // =====================================================================

    /** Tipos activos, para la ficha técnica. */
    @Transactional(readOnly = true)
    public List<ProductoTipoDto> tiposActivos() {
        return tipos.todos().stream().filter(ProductoTipo::isActivo)
                .map(t -> new ProductoTipoDto(t.getId(), t.getNombre(), t.getRubro(), true, 0)).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductoTipoDto> tiposAdmin() {
        return tipos.todos().stream().map(this::tipoDto).toList();
    }

    @Transactional
    public ProductoTipoDto crearTipo(GuardarProductoTipo d) {
        String nombre = d.nombre().trim();
        tipos.findByNombreIgnoreCase(nombre).ifPresent(t -> {
            throw ApiException.campos(Map.of("nombre", t.isActivo() ? "Ya existe ese tipo de producto"
                    : "Ese tipo existe pero está dado de baja: reactivalo"));
        });
        ProductoTipo t = tipos.save(new ProductoTipo(nombre, vacio(d.rubro()), tipos.ultimoOrden() + 1));
        return tipoDto(t);
    }

    @Transactional
    public ProductoTipoDto editarTipo(Long id, GuardarProductoTipo d) {
        ProductoTipo t = tipos.findById(id).orElseThrow(() -> ApiException.noEncontrado("Tipo de producto no encontrado"));
        String nombre = d.nombre().trim();
        tipos.findByNombreIgnoreCase(nombre).filter(x -> !x.getId().equals(id)).ifPresent(x -> {
            throw ApiException.campos(Map.of("nombre", "Ya existe ese tipo de producto"));
        });
        t.setNombre(nombre);
        t.setRubro(vacio(d.rubro()));
        return tipoDto(t);
    }

    /** Un tipo dado de baja deja de ofrecerse en la ficha técnica; los productos que ya lo tienen lo conservan. */
    @Transactional
    public ProductoTipoDto cambiarEstadoTipo(Long id, boolean activo) {
        ProductoTipo t = tipos.findById(id).orElseThrow(() -> ApiException.noEncontrado("Tipo de producto no encontrado"));
        t.setActivo(activo);
        return tipoDto(t);
    }

    private ProductoTipoDto tipoDto(ProductoTipo t) {
        return new ProductoTipoDto(t.getId(), t.getNombre(), t.getRubro(), t.isActivo(), tipos.productosQueLoUsan(t.getId()));
    }

    // =====================================================================
    // Historia #30: indicadores sectoriales
    // =====================================================================

    @Transactional(readOnly = true)
    public Filtros filtros() {
        Set<String> lista = new LinkedHashSet<>(rubros.nombresActivos());
        empresas.findAll().forEach(e -> { if (e.getRubro() != null) lista.add(e.getRubro()); });
        List<PeriodoOpcion> periodos = new ArrayList<>();
        String actual = YearMonth.now().toString();
        periodos.add(new PeriodoOpcion(actual, periodoTexto(actual) + " (al día de hoy)"));
        guardados.periodos().stream().filter(p -> !p.equals(actual)).forEach(p -> periodos.add(new PeriodoOpcion(p, periodoTexto(p))));
        return new Filtros(new ArrayList<>(lista), periodos);
    }

    /** Criterios 3 a 6. El mes en curso se calcula en el momento; los anteriores salen de lo guardado (criterio 8). */
    @Transactional(readOnly = true)
    public Indicadores indicadores(String rubro, String periodo) {
        String p = periodo == null || periodo.isBlank() ? YearMonth.now().toString() : periodo;
        if (!p.equals(YearMonth.now().toString())) {
            return guardados.findByPeriodoAndRubro(p, rubro).map(this::leer)
                    .orElseGet(() -> sinDatos(rubro, p, "No hay indicadores guardados de ese mes para el rubro."));
        }
        return calcular(rubro, p, resumenes());
    }

    /** Criterio 8: guarda los indicadores del mes en curso de cada rubro (lo llama el proceso diario; el último día queda). */
    @Transactional
    public int guardarPeriodo() {
        String periodo = YearMonth.now().toString();
        List<ResumenEmpresa> todas = resumenes();
        Set<String> lista = new LinkedHashSet<>(rubros.nombresActivos());
        todas.forEach(e -> lista.add(e.rubro()));
        int n = 0;
        for (String r : lista) {
            Indicadores ind = calcular(r, periodo, todas);
            IndicadorSectorial g = guardados.findByPeriodoAndRubro(periodo, r).orElseGet(() -> new IndicadorSectorial(periodo, r));
            try {
                g.guardar(json.writeValueAsString(ind));
            } catch (Exception e) {
                throw new IllegalStateException("No se pudieron guardar los indicadores", e);
            }
            guardados.save(g);
            n++;
        }
        log.info("Indicadores sectoriales de {} guardados para {} rubros", periodo, n);
        return n;
    }

    private Indicadores calcular(String rubro, String periodo, List<ResumenEmpresa> todas) {
        ResultadoRubro r = CalculoSectorial.rubro(rubro, todas);
        List<String> notas = new ArrayList<>();
        notas.add("Los indicadores solo se muestran cuando el grupo tiene " + CalculoSectorial.MINIMO
                + " empresas o más, para que no se pueda identificar a ninguna.");
        notas.add("Se toma la presentación principal de cada producto terminado activo. Cada empresa pesa lo mismo en el promedio.");
        notas.add("Costo energético por kg = energía del lote ÷ kilos producidos (ingredientes en kg o litros, descontada la merma).");
        if (r.tiposSinDatos() > 0) {
            notas.add(r.tiposSinDatos() + (r.tiposSinDatos() == 1 ? " tipo de producto no se muestra" : " tipos de producto no se muestran")
                    + " por tener menos de " + CalculoSectorial.MINIMO + " empresas.");
        }
        return new Indicadores(rubro, periodo, periodoTexto(periodo), CalculoSectorial.MINIMO, r.suficiente(), r.empresas(), r.productos(),
                r.mermaPromedio(), r.composicion() == null ? null : r.composicion().energia(), r.energiaPorKg(), r.energiaRubros(),
                r.composicion(), r.dispersion(), r.tiposSinDatos(), notas, LocalDateTime.now());
    }

    private Indicadores sinDatos(String rubro, String periodo, String nota) {
        return new Indicadores(rubro, periodo, periodoTexto(periodo), CalculoSectorial.MINIMO, false, 0, 0, null, null, null, List.of(),
                null, List.of(), 0, List.of(nota), null);
    }

    private Indicadores leer(IndicadorSectorial g) {
        try {
            return json.readValue(g.getDatos(), Indicadores.class);
        } catch (Exception e) {
            return sinDatos(g.getRubro(), g.getPeriodo(), "No se pudieron leer los indicadores guardados de ese mes.");
        }
    }

    // ---------- Exportación (criterio 7) ----------

    public byte[] pdf(Indicadores i) {
        DocumentoPdf doc = new DocumentoPdf(new Membrete("INTI Mendoza · Asesoría técnica", null, null, null, null, LocalDate.now()),
                "Indicadores sectoriales · " + i.rubro());
        doc.subtitulo("Datos agregados y anónimos de las empresas participantes · " + i.periodoTexto());
        if (!i.suficiente()) {
            doc.texto("Datos insuficientes para preservar el anonimato: el rubro tiene " + i.empresas() + " empresas participantes y se "
                    + "necesitan al menos " + i.minimo() + ".");
        } else {
            doc.indicadores(List.of(
                    new String[] { "Empresas participantes", String.valueOf(i.empresas()), "" },
                    new String[] { "Productos analizados", String.valueOf(i.productos()), "" },
                    new String[] { "Merma de proceso promedio", DocumentoPdf.porcentaje(i.mermaPromedio()), "" },
                    new String[] { "Peso de la energía en el costo", DocumentoPdf.porcentaje(i.pesoEnergia()), "" }));
            doc.seccion("Composición promedio del costo");
            var c = i.composicion();
            doc.tabla(List.of("Componente", "Participación"), new float[] { 3f, 1.5f }, new boolean[] { false, true }, List.of(
                    List.of("Materia prima", DocumentoPdf.porcentaje(c.materiaPrima())),
                    List.of("Mano de obra", DocumentoPdf.porcentaje(c.manoObra())),
                    List.of("Energía", DocumentoPdf.porcentaje(c.energia())),
                    List.of("Envase", DocumentoPdf.porcentaje(c.envase())),
                    List.of("Indirectos", DocumentoPdf.porcentaje(c.indirectos()))));
            doc.seccion("Procesos con mayor dispersión de merma");
            if (i.dispersion().isEmpty()) doc.texto("Ningún tipo de producto tiene empresas suficientes todavía.");
            else doc.tabla(List.of("Producto tipo", "Empresas", "Merma promedio", "Rango (mín. – máx.)", "Oportunidad"),
                    new float[] { 3f, 1f, 1.4f, 1.8f, 1.2f }, new boolean[] { false, true, true, true, false },
                    i.dispersion().stream().map(f -> List.of(f.tipo(), String.valueOf(f.empresas()), DocumentoPdf.porcentaje(f.promedio()),
                            DocumentoPdf.porcentaje(f.minimo()) + " – " + DocumentoPdf.porcentaje(f.maximo()), f.oportunidad())).toList());
        }
        doc.seccion("Costo energético por kg producido, por rubro ($/kg)");
        if (i.energiaRubros().isEmpty()) doc.texto("Todavía no hay datos de energía.");
        else doc.tabla(List.of("Rubro", "Costo por kg"), new float[] { 3f, 1.5f }, new boolean[] { false, true },
                i.energiaRubros().stream().map(e -> List.of(e.rubro(), e.valor() == null ? "Datos insuficientes" : "$ " + DocumentoPdf.pesos(e.valor())))
                        .toList());
        i.notas().forEach(doc::nota);
        return doc.generar();
    }

    public byte[] excel(Indicadores i) {
        List<List<Object>> filas = new ArrayList<>();
        filas.add(List.of("Rubro", i.rubro()));
        filas.add(List.of("Período", i.periodoTexto()));
        if (!i.suficiente()) {
            filas.add(List.of("Datos insuficientes para preservar el anonimato", ""));
        } else {
            filas.add(List.of("Empresas participantes", i.empresas()));
            filas.add(List.of("Productos analizados", i.productos()));
            filas.add(List.of("Merma de proceso promedio (%)", i.mermaPromedio()));
            filas.add(List.of("Peso de la energía en el costo (%)", i.pesoEnergia()));
            var c = i.composicion();
            filas.add(List.of("Composición · Materia prima (%)", c.materiaPrima()));
            filas.add(List.of("Composición · Mano de obra (%)", c.manoObra()));
            filas.add(List.of("Composición · Energía (%)", c.energia()));
            filas.add(List.of("Composición · Envase (%)", c.envase()));
            filas.add(List.of("Composición · Indirectos (%)", c.indirectos()));
            for (FilaDispersion f : i.dispersion()) {
                filas.add(List.of("Merma " + f.tipo() + " (%) · " + f.empresas() + " empresas · oportunidad " + f.oportunidad(),
                        DocumentoPdf.porcentaje(f.promedio()) + " (" + DocumentoPdf.porcentaje(f.minimo()) + " – "
                                + DocumentoPdf.porcentaje(f.maximo()) + ")"));
            }
        }
        for (EnergiaRubro e : i.energiaRubros()) {
            filas.add(List.of("Energía por kg · " + e.rubro() + " ($/kg)", e.valor() == null ? "Datos insuficientes" : e.valor()));
        }
        return ExportadorExcel.generar("Indicadores", List.of("Indicador", "Valor"), filas);
    }

    // =====================================================================
    // Historia #31: comparativa
    // =====================================================================

    @Transactional(readOnly = true)
    public Comparativa comparativa(Long empresaId) {
        Empresa e = empresas.findById(empresaId).orElseThrow(() -> ApiException.noEncontrado("Empresa no encontrada"));
        String periodo = periodoTexto(YearMonth.now().toString()) + " (al día de hoy)";
        if (!e.isParticipaIndicadores()) {
            return new Comparativa(false, e.getRubro(), 0, CalculoSectorial.MINIMO, false, periodo, List.of(), 0, List.of());
        }
        List<ResumenEmpresa> grupo = resumenes().stream().filter(r -> e.getRubro().equals(r.rubro())).toList();
        MuestraEmpresa muestra = muestra(e, nombresTipos());
        ResumenEmpresa mia = CalculoSectorial.resumir(muestra);
        int sinTipo = (int) muestra.productos().stream().filter(p -> p.tipo() == null).count();
        boolean suficiente = grupo.size() >= CalculoSectorial.MINIMO;
        List<FilaComparativa> filas = mia.productos() == 0 ? List.of() : CalculoSectorial.comparar(mia, grupo);
        List<String> notas = new ArrayList<>(List.of(
                "Nunca se muestran datos de otras empresas: solo el promedio y los percentiles 25 y 75 del rubro.",
                "Un indicador se compara solo si al menos " + CalculoSectorial.MINIMO + " empresas del rubro tienen ese dato.",
                "Las estimaciones suponen que todo lo demás queda igual; son orientativas."));
        if (sinTipo > 0) {
            notas.add(sinTipo + (sinTipo == 1 ? " producto no tiene" : " productos no tienen")
                    + " tipo de producto del sector: elegilo en la ficha técnica (paso 1) para comparar su merma.");
        }
        return new Comparativa(true, e.getRubro(), grupo.size(), CalculoSectorial.MINIMO, suficiente, periodo, filas, sinTipo, notas);
    }

    // ---------- Solicitudes de asistencia (criterio 6) ----------

    @Transactional
    public SolicitudDto solicitar(Long empresaId, Long usuarioId, NuevaSolicitud d) {
        SolicitudAsistencia s = solicitudes.save(new SolicitudAsistencia(empresaId, usuarioId, d.tema().trim(), d.mensaje().trim()));
        return solicitudDto(s);
    }

    @Transactional(readOnly = true)
    public List<SolicitudDto> solicitudesDeEmpresa(Long empresaId) {
        return solicitudes.findByEmpresaIdOrderByFechaDesc(empresaId).stream().map(this::solicitudDto).toList();
    }

    /** Los pedidos llegan a todos los asesores del INTI: la empresa pidió ayuda y por eso se identifica. */
    @Transactional(readOnly = true)
    public List<SolicitudDto> solicitudesParaAsesores() {
        return solicitudes.findAllByOrderByEstadoDescFechaDesc().stream().map(this::solicitudDto).toList();
    }

    @Transactional
    public SolicitudDto atender(Long asesorId, Long id) {
        SolicitudAsistencia s = solicitudes.findById(id).orElseThrow(() -> ApiException.noEncontrado("Solicitud no encontrada"));
        if (s.getEstado() == SolicitudAsistencia.Estado.ATENDIDA) throw ApiException.invalido("La solicitud ya fue atendida");
        s.atender(asesorId);
        return solicitudDto(s);
    }

    @Transactional(readOnly = true)
    public long solicitudesPendientes() {
        return solicitudes.countByEstado(SolicitudAsistencia.Estado.PENDIENTE);
    }

    private SolicitudDto solicitudDto(SolicitudAsistencia s) {
        Empresa e = empresas.findById(s.getEmpresaId()).orElse(null);
        Usuario u = usuarios.findById(s.getUsuarioId()).orElse(null);
        String asesor = s.getAsesorId() == null ? null : usuarios.findById(s.getAsesorId()).map(Usuario::getNombre).orElse(null);
        return new SolicitudDto(s.getId(), s.getEmpresaId(), e == null ? "" : e.getRazonSocial(), e == null ? null : e.getRubro(),
                e == null ? null : e.getLocalidad(), u == null ? "" : u.getNombre(), u == null ? null : u.getEmail(),
                u == null ? null : u.getTelefono(), s.getTema(), s.getMensaje(), s.getEstado(), s.getFecha(), asesor, s.getFechaAtencion());
    }

    // =====================================================================
    // Muestras
    // =====================================================================

    /** Resumen de cada empresa participante, activa y con al menos un producto analizable. */
    private List<ResumenEmpresa> resumenes() {
        Map<Long, String> nombres = nombresTipos();
        return empresas.findAll().stream()
                .filter(e -> e.isParticipaIndicadores() && e.isActiva() && e.getRubro() != null)
                .map(e -> CalculoSectorial.resumir(muestra(e, nombres)))
                .filter(r -> r.productos() > 0)
                .toList();
    }

    private Map<Long, String> nombresTipos() {
        return tipos.findAll().stream().collect(Collectors.toMap(ProductoTipo::getId, ProductoTipo::getNombre));
    }

    private MuestraEmpresa muestra(Empresa e, Map<Long, String> nombres) {
        List<MuestraProducto> l = new ArrayList<>();
        for (Producto p : productos.findByEmpresaIdAndEstado(e.getId(), EstadoProducto.ACTIVO)) {
            MuestraProducto m = muestra(p, nombres);
            if (m != null) l.add(m);
        }
        return new MuestraEmpresa(e.getId(), e.getRubro(), l);
    }

    /** Muestra de un producto terminado con costo calculado; {@code null} si no se puede analizar. */
    static MuestraProducto muestra(Producto p, Map<Long, String> nombres) {
        if (p.getTipo() != TipoProducto.TERMINADO || p.getPresentaciones().isEmpty() || p.getCostoDirectoLote() == null
                || p.getCostoDirectoUnitario() == null || p.getCostoDirectoLote().signum() <= 0) {
            return null;
        }
        Presentacion pr = p.getPresentaciones().get(0);
        if (pr.getCostoTotal() == null || pr.getCostoTotal().signum() <= 0) return null;
        BigDecimal factor = pr.getFactor() == null ? BigDecimal.ONE : pr.getFactor();
        BigDecimal directo = p.getCostoDirectoUnitario().multiply(factor, MC);
        BigDecimal indirecto = p.getCostoIndirectoUnitario() == null ? BigDecimal.ZERO : p.getCostoIndirectoUnitario().multiply(factor, MC);
        BigDecimal envase = pr.getCostoEnvase() == null ? BigDecimal.ZERO : pr.getCostoEnvase();
        BigDecimal total = directo.add(indirecto).add(envase);
        Function<BigDecimal, BigDecimal> partDirecto = parte -> parte == null ? BigDecimal.ZERO
                : parte.divide(p.getCostoDirectoLote(), MC).multiply(directo, MC).divide(total, MC).multiply(CIEN, MC);
        BigDecimal margen = pr.getPrecioVenta() != null && pr.getPrecioVenta().signum() > 0
                ? CalculadoraCostos.margenReal(pr.getPrecioVenta(), pr.getCostoTotal()) : null;
        return new MuestraProducto(p.getProductoTipoId(), p.getProductoTipoId() == null ? null : nombres.get(p.getProductoTipoId()),
                p.getMermaProceso(), energiaPorKg(p), partDirecto.apply(p.getCostoMateriaPrima()), partDirecto.apply(p.getCostoManoObra()),
                partDirecto.apply(p.getCostoEnergia()), envase.divide(total, MC).multiply(CIEN, MC),
                indirecto.divide(total, MC).multiply(CIEN, MC), margen);
    }

    /**
     * Costo de energía del lote ÷ kilos producidos. Los kilos son la suma de los ingredientes medidos en masa o volumen
     * (1 l ≈ 1 kg) menos la merma. {@code null} si el producto no tiene energía o ingredientes medibles.
     */
    static BigDecimal energiaPorKg(Producto p) {
        if (p.getCostoEnergia() == null || p.getCostoEnergia().signum() <= 0) return null;
        BigDecimal kg = BigDecimal.ZERO;
        for (IngredienteReceta i : p.getIngredientes()) {
            var u = i.getUnidadIngresada();
            if (u != null && (u.getMagnitud() == Magnitud.MASA || u.getMagnitud() == Magnitud.VOLUMEN)) {
                kg = kg.add(i.getCantidadIngresada().multiply(u.getFactor(), MC));
            }
        }
        BigDecimal merma = p.getMermaProceso() == null ? BigDecimal.ZERO : p.getMermaProceso();
        kg = kg.multiply(BigDecimal.ONE.subtract(merma.divide(CIEN, MC)), MC);
        if (kg.signum() <= 0) return null;
        return p.getCostoEnergia().divide(kg, MC);
    }

    // ---------- Auxiliares ----------

    static String periodoTexto(String periodo) {
        try {
            YearMonth m = YearMonth.parse(periodo);
            String mes = MESES[m.getMonthValue() - 1];
            return Character.toUpperCase(mes.charAt(0)) + mes.substring(1) + " " + m.getYear();
        } catch (Exception e) {
            return periodo;
        }
    }

    private static String vacio(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
