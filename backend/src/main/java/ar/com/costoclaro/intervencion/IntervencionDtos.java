package ar.com.costoclaro.intervencion;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Historia #32: intervenciones e impacto de la asistencia técnica. */
public final class IntervencionDtos {

    private IntervencionDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    /** Criterio 1. */
    public record GuardarIntervencion(
            @NotBlank(message = OBLIGATORIO) @Size(max = 150, message = "Máximo 150 caracteres") String titulo,
            @NotNull(message = OBLIGATORIO) Intervencion.Tipo tipo,
            @NotEmpty(message = "Elegí al menos un producto") List<Long> productoIds,
            @Size(max = 3000, message = "Máximo 3000 caracteres") String descripcion,
            @NotNull(message = OBLIGATORIO) LocalDate fechaInicio,
            @NotNull(message = OBLIGATORIO) LocalDate fechaFin) {
    }

    public record IntervencionFila(Long id, Long empresaId, String empresa, String asesor, String titulo, Intervencion.Tipo tipo,
                                   String tipoDescripcion, LocalDate fechaInicio, LocalDate fechaFin, Intervencion.Estado estado,
                                   List<String> productos) {
    }

    /**
     * Criterios 3 y 4: valores de la línea de base y actuales de un producto. Las variaciones de merma y margen son en
     * puntos; la del costo, en porcentaje. {@code ahorroAnual} es {@code null} si la empresa no informó el volumen.
     */
    public record ProductoImpacto(Long productoId, String producto, String presentacion,
                                  BigDecimal costoBase, BigDecimal costoActual, BigDecimal variacionCosto,
                                  BigDecimal mermaBase, BigDecimal mermaActual, BigDecimal kwhBase, BigDecimal kwhActual,
                                  BigDecimal margenBase, BigDecimal margenActual, Integer volumenAnual, BigDecimal ahorroAnual) {
    }

    /** Resumen de todos los productos involucrados (promedios simples; el ahorro es la suma). */
    public record Resumen(BigDecimal mermaBase, BigDecimal mermaActual, BigDecimal variacionCosto, BigDecimal costoBase,
                          BigDecimal costoActual, BigDecimal margenBase, BigDecimal margenActual, BigDecimal ahorroAnual,
                          boolean faltaVolumen) {
    }

    /** Criterio 5: costo unitario mensual de cada producto; {@code inicio} y {@code fin} son índices de {@code meses}. */
    public record Evolucion(List<String> meses, List<SerieProducto> series, Integer inicio, Integer fin) {
    }

    public record SerieProducto(String nombre, List<BigDecimal> valores) {
    }

    public record Detalle(IntervencionFila intervencion, String descripcion, List<ProductoImpacto> productos, Resumen resumen,
                          Evolucion evolucion, List<String> notas, boolean editable) {
    }
}
