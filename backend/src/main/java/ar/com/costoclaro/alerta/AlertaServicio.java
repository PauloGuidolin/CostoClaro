package ar.com.costoclaro.alerta;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.alerta.AlertaDtos.AlertaDto;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.producto.Presentacion;
import ar.com.costoclaro.producto.Producto;
import ar.com.costoclaro.producto.ProductoRepositorio;

/**
 * Historia #26: genera alertas de margen y de precios desactualizados, y las resuelve solas cuando desaparece la causa.
 * Las de margen se evalúan después de cada recálculo de costos y al fijar un precio; las de precios, en el proceso diario
 * y cada vez que se actualiza un precio.
 */
@Service
public class AlertaServicio {

    private final AlertaRepositorio alertas;
    private final ProductoRepositorio productos;
    private final InsumoRepositorio insumos;
    private final ParametrosCosteoRepositorio parametros;
    private final MargenMensualRepositorio margenes;

    public AlertaServicio(AlertaRepositorio alertas, ProductoRepositorio productos, InsumoRepositorio insumos,
                          ParametrosCosteoRepositorio parametros, MargenMensualRepositorio margenes) {
        this.alertas = alertas;
        this.productos = productos;
        this.insumos = insumos;
        this.parametros = parametros;
        this.margenes = margenes;
    }

    // ---------- Consultas ----------

    @Transactional(readOnly = true)
    public List<AlertaDto> listar(Long empresaId) {
        return alertas.findByEmpresaIdOrderByFechaDescIdDesc(empresaId).stream().map(AlertaDto::de).toList();
    }

    @Transactional(readOnly = true)
    public long noLeidas(Long empresaId) {
        return alertas.countByEmpresaIdAndEstado(empresaId, EstadoAlerta.NUEVA);
    }

    @Transactional(readOnly = true)
    public List<AlertaDto> recientes(Long empresaId) {
        return alertas.findTop5ByEmpresaIdAndEstadoOrderByFechaDescIdDesc(empresaId, EstadoAlerta.NUEVA).stream().map(AlertaDto::de).toList();
    }

    /** Criterio 5: al abrir una alerta nueva pasa a "Leída". */
    @Transactional
    public AlertaDto leer(Long empresaId, Long id) {
        Alerta a = alertas.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Alerta no encontrada"));
        a.marcarLeida();
        return AlertaDto.de(a);
    }

    @Transactional
    public int leerTodas(Long empresaId) {
        return alertas.marcarTodasLeidas(empresaId);
    }

    // ---------- Generación ----------

    /**
     * Criterio 1: una alerta por presentación con margen real debajo del mínimo; las que vuelven a estar en margen se
     * resuelven. {@code causa} completa el mensaje (por ejemplo, "por el aumento de Lata 820 g"); puede ser null.
     */
    @Transactional
    public void evaluarMargenes(Long empresaId, String causa) {
        BigDecimal minimo = margenMinimo(empresaId);
        Map<String, Alerta> abiertas = porClave(alertas.abiertas(empresaId, TipoAlerta.MARGEN));
        Set<String> vigentes = new HashSet<>();
        for (Producto p : productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO)) {
            if (p.esSemielaborado()) continue;
            for (Presentacion pr : p.getPresentaciones()) {
                if (pr.getPrecioVenta() == null || pr.getCostoTotal() == null) continue;
                BigDecimal margen = CalculadoraCostos.margenReal(pr.getPrecioVenta(), pr.getCostoTotal());
                if (margen.compareTo(minimo) >= 0) continue;
                String clave = "MARGEN:" + pr.getId();
                vigentes.add(clave);
                if (!abiertas.containsKey(clave)) {
                    String nombre = p.getNombre() + (p.getPresentaciones().size() > 1 ? " (" + pr.getNombre() + ")" : "");
                    alertas.save(new Alerta(empresaId, TipoAlerta.MARGEN, clave,
                            nombre + " quedó con " + pct(margen) + " de margen (mínimo " + pct(minimo) + ")"
                                    + (causa != null && !causa.isBlank() ? " " + causa : "") + ".",
                            p.getId(), null, "/app/productos/" + p.getId()));
                }
            }
        }
        resolverLasQueNoSiguen(abiertas, vigentes);
    }

    /** Criterio 2: insumos y envases con el precio sin actualizar hace más días que lo configurado. */
    @Transactional
    public void evaluarPreciosDesactualizados(Long empresaId) {
        int dias = parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getDiasDesactualizado).orElse(60);
        LocalDate hoy = LocalDate.now();
        Map<String, Alerta> abiertas = porClave(alertas.abiertas(empresaId, TipoAlerta.PRECIO_DESACTUALIZADO));
        Set<String> vigentes = new HashSet<>();
        for (TipoInsumo tipo : TipoInsumo.values()) {
            for (Insumo i : insumos.listarActivos(empresaId, tipo)) {
                long antiguedad = ChronoUnit.DAYS.between(i.getFechaPrecio(), hoy);
                if (antiguedad <= dias) continue;
                String clave = "PRECIO:" + i.getId();
                vigentes.add(clave);
                if (!abiertas.containsKey(clave)) {
                    String pantalla = tipo == TipoInsumo.ENVASE ? "/app/envases" : "/app/insumos";
                    alertas.save(new Alerta(empresaId, TipoAlerta.PRECIO_DESACTUALIZADO, clave,
                            "El precio de " + i.getNombre() + " no se actualiza hace " + antiguedad + " días.", null, i.getId(),
                            pantalla + "?buscar=" + URLEncoder.encode(i.getNombre(), StandardCharsets.UTF_8)));
                }
            }
        }
        resolverLasQueNoSiguen(abiertas, vigentes);
    }

    // ---------- Margen promedio (panel, historia #24) ----------

    /** Historia #29, criterio 4: alerta de tipo "Asesoramiento" cuando un asesor deja una observación. */
    @Transactional
    public void avisarAsesoramiento(Long empresaId, Long observacionId, String mensaje, Long productoId) {
        alertas.save(new Alerta(empresaId, TipoAlerta.ASESORAMIENTO, "OBSERVACION:" + observacionId, mensaje, productoId, null,
                "/app/asesoramiento"));
    }

    /** Promedio del margen real de la presentación principal de cada producto terminado activo con precio. */
    @Transactional(readOnly = true)
    public BigDecimal margenPromedio(Long empresaId) {
        List<BigDecimal> lista = productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO).stream()
                .filter(p -> !p.esSemielaborado() && !p.getPresentaciones().isEmpty())
                .map(p -> p.getPresentaciones().get(0))
                .filter(pr -> pr.getPrecioVenta() != null && pr.getCostoTotal() != null)
                .map(pr -> CalculadoraCostos.margenReal(pr.getPrecioVenta(), pr.getCostoTotal()))
                .toList();
        if (lista.isEmpty()) return null;
        return lista.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(lista.size()), 2, RoundingMode.HALF_UP);
    }

    /** Guarda el margen promedio del mes en curso (lo usa el proceso diario). */
    @Transactional
    public void registrarMargenMensual(Long empresaId) {
        BigDecimal promedio = margenPromedio(empresaId);
        if (promedio == null) return;
        String periodo = YearMonth.now().toString();
        margenes.findByEmpresaIdAndPeriodo(empresaId, periodo)
                .ifPresentOrElse(m -> m.setMargenPromedio(promedio), () -> margenes.save(new MargenMensual(empresaId, periodo, promedio)));
    }

    @Transactional(readOnly = true)
    public BigDecimal margenMesAnterior(Long empresaId) {
        return margenes.findByEmpresaIdAndPeriodo(empresaId, YearMonth.now().minusMonths(1).toString())
                .map(MargenMensual::getMargenPromedio).orElse(null);
    }

    // ---------- Auxiliares ----------

    private static Map<String, Alerta> porClave(List<Alerta> lista) {
        return lista.stream().collect(Collectors.toMap(Alerta::getClave, Function.identity(), (a, b) -> a));
    }

    private static void resolverLasQueNoSiguen(Map<String, Alerta> abiertas, Set<String> vigentes) {
        abiertas.forEach((clave, a) -> {
            if (!vigentes.contains(clave)) a.resolver();
        });
    }

    private BigDecimal margenMinimo(Long empresaId) {
        return parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getMargenMinimo).orElse(new BigDecimal("20"));
    }

    /** 12.3456 → "12,3 %"; 20.00 → "20 %". */
    static String pct(BigDecimal v) {
        return v.setScale(1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString().replace('.', ',') + " %";
    }
}
