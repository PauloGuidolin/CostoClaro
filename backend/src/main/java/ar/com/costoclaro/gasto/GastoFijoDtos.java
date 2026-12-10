package ar.com.costoclaro.gasto;

import java.math.BigDecimal;
import java.util.List;

import ar.com.costoclaro.empresa.ParametrosCosteo.CriterioProrrateo;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class GastoFijoDtos {

    private GastoFijoDtos() {
    }

    public static final String REGEX_PERIODO = "^\\d{4}-(0[1-9]|1[0-2])$";

    public record GastoDto(Long id, String periodo, String concepto, CategoriaGasto categoria,
                           String categoriaDescripcion, BigDecimal monto) {
        public static GastoDto de(GastoFijo g) {
            return new GastoDto(g.getId(), g.getPeriodo(), g.getConcepto(), g.getCategoria(),
                    g.getCategoria().getDescripcion(), g.getMonto());
        }
    }

    public record TotalCategoria(CategoriaGasto categoria, String descripcion, BigDecimal monto, BigDecimal porcentaje) {
    }

    /**
     * Gastos de un mes con su total, distribución por categoría y tasa de indirectos (historia #14, criterios 1, 4 y 5).
     * {@code tasa} es null cuando el criterio de prorrateo no es por horas de MO (se calcula por producto en el Sprint 4).
     */
    public record ResumenMes(String periodo, List<GastoDto> gastos, BigDecimal total, List<TotalCategoria> porCategoria,
                             CriterioProrrateo criterio, BigDecimal horasMoMes, BigDecimal tasa,
                             String periodoAnterior, boolean puedeCopiarAnterior) {
    }

    public record GuardarGasto(
            @NotBlank(message = "Este campo es obligatorio") @Pattern(regexp = REGEX_PERIODO, message = "El período no es válido") String periodo,
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 120) String concepto,
            @NotNull(message = "Este campo es obligatorio") CategoriaGasto categoria,
            @NotNull(message = "Este campo es obligatorio")
            @DecimalMin(value = "0", inclusive = false, message = "El monto debe ser mayor a cero") BigDecimal monto) {
    }
}
