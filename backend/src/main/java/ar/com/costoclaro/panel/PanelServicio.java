package ar.com.costoclaro.panel;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.alerta.AlertaServicio;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.gasto.GastoFijoRepositorio;
import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.PrecioInsumo;
import ar.com.costoclaro.insumo.PrecioInsumoRepositorio;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.manoobra.PuestoRepositorio;
import ar.com.costoclaro.panel.PanelDtos.Aumento;
import ar.com.costoclaro.panel.PanelDtos.MargenProducto;
import ar.com.costoclaro.panel.PanelDtos.Panel;
import ar.com.costoclaro.panel.PanelDtos.Pasos;
import ar.com.costoclaro.producto.EstadoProducto;
import ar.com.costoclaro.producto.ProductoDtos.EstadoMargen;
import ar.com.costoclaro.producto.ProductoDtos.ProductoFila;
import ar.com.costoclaro.producto.ProductoServicio;

/** Historia #24: resumen del estado de costos y márgenes de la empresa. */
@Service
public class PanelServicio {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final ProductoServicio productos;
    private final InsumoRepositorio insumos;
    private final PrecioInsumoRepositorio precios;
    private final PuestoRepositorio puestos;
    private final GastoFijoRepositorio gastos;
    private final ParametrosCosteoRepositorio parametros;
    private final AlertaServicio alertas;

    public PanelServicio(ProductoServicio productos, InsumoRepositorio insumos, PrecioInsumoRepositorio precios,
                         PuestoRepositorio puestos, GastoFijoRepositorio gastos, ParametrosCosteoRepositorio parametros,
                         AlertaServicio alertas) {
        this.productos = productos;
        this.insumos = insumos;
        this.precios = precios;
        this.puestos = puestos;
        this.gastos = gastos;
        this.parametros = parametros;
        this.alertas = alertas;
    }

    @Transactional(readOnly = true)
    public Panel panel(Long empresaId) {
        ParametrosCosteo par = parametros.findByEmpresaId(empresaId).orElse(null);
        BigDecimal minimo = par != null ? par.getMargenMinimo() : new BigDecimal("20");
        int dias = par != null ? par.getDiasDesactualizado() : 60;

        // Criterios 1 y 2: indicadores y margen por producto
        List<ProductoFila> activos = productos.listar(empresaId).stream().filter(p -> p.estado() == EstadoProducto.ACTIVO).toList();
        List<MargenProducto> margenes = activos.stream().filter(p -> p.margenReal() != null)
                .map(p -> new MargenProducto(p.id(), p.nombre(), p.margenReal(), p.estadoMargen() == EstadoMargen.BAJO_MINIMO))
                .sorted(Comparator.comparing(MargenProducto::margen).reversed()).toList();
        int bajo = (int) activos.stream().filter(p -> p.estadoMargen() == EstadoMargen.BAJO_MINIMO).count();
        BigDecimal promedio = alertas.margenPromedio(empresaId);
        BigDecimal anterior = alertas.margenMesAnterior(empresaId);
        BigDecimal variacion = promedio != null && anterior != null ? promedio.subtract(anterior).setScale(1, RoundingMode.HALF_UP) : null;

        // Precios desactualizados y mayores aumentos (criterio 3)
        LocalDate hoy = LocalDate.now();
        LocalDate hace30 = hoy.minusDays(30);
        int desactualizados = 0;
        List<Aumento> aumentos = new ArrayList<>();
        for (TipoInsumo tipo : TipoInsumo.values()) {
            for (Insumo i : insumos.listarActivos(empresaId, tipo)) {
                if (ChronoUnit.DAYS.between(i.getFechaPrecio(), hoy) > dias) desactualizados++;
                Aumento a = aumento(i, tipo, hace30);
                if (a != null) aumentos.add(a);
            }
        }
        aumentos.sort(Comparator.comparing(Aumento::variacion).reversed());

        Pasos pasos = new Pasos(insumos.countByEmpresaId(empresaId) > 0, puestos.countByEmpresaId(empresaId) > 0,
                gastos.countByEmpresaId(empresaId) > 0, !activos.isEmpty());
        return new Panel(activos.size(), promedio, variacion, bajo, desactualizados, dias, minimo, margenes,
                aumentos.stream().limit(5).toList(), alertas.recientes(empresaId), alertas.noLeidas(empresaId), pasos);
    }

    /** Aumento del precio por unidad de uso en los últimos 30 días; null si no subió. */
    private Aumento aumento(Insumo i, TipoInsumo tipo, LocalDate desde) {
        if (i.getFechaPrecio().isBefore(desde)) return null; // no cambió en el período
        BigDecimal antes = precios.findFirstByInsumoIdAndFechaLessThanEqualOrderByFechaDescIdDesc(i.getId(), desde.minusDays(1))
                .or(() -> precios.findFirstByInsumoIdAndFechaGreaterThanEqualOrderByFechaAscIdAsc(i.getId(), desde))
                .map(PrecioInsumo::getPrecioUnitario).orElse(null);
        BigDecimal ahora = i.getPrecioUnitario();
        if (antes == null || antes.signum() <= 0 || ahora.compareTo(antes) <= 0) return null;
        BigDecimal variacion = ahora.subtract(antes).multiply(CIEN).divide(antes, 1, RoundingMode.HALF_UP);
        return new Aumento(i.getId(), i.getNombre(), tipo.name(), antes, ahora, variacion);
    }
}
