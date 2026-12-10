package ar.com.costoclaro.panel;

import java.math.BigDecimal;
import java.util.List;

import ar.com.costoclaro.alerta.AlertaDtos.AlertaDto;

/** Historia #24: panel principal. */
public final class PanelDtos {

    private PanelDtos() {
    }

    public record MargenProducto(Long id, String nombre, BigDecimal margen, boolean bajoMinimo) {
    }

    public record Aumento(Long id, String nombre, String tipo, BigDecimal precioAnterior, BigDecimal precioActual, BigDecimal variacion) {
    }

    /** Criterio 6: guía de primeros pasos. */
    public record Pasos(boolean insumos, boolean manoObra, boolean gastos, boolean productos) {
    }

    public record Panel(int productosActivos, BigDecimal margenPromedio, BigDecimal variacionMargen, int bajoMinimo,
                        int preciosDesactualizados, int diasDesactualizado, BigDecimal margenMinimo, List<MargenProducto> margenes,
                        List<Aumento> aumentos, List<AlertaDto> alertas, long alertasNoLeidas, Pasos pasos) {
    }
}
