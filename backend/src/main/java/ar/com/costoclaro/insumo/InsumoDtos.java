package ar.com.costoclaro.insumo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;

public final class InsumoDtos {

    private InsumoDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    /** Fila de la tabla de insumos o envases, con el estado de su precio (historia #8, criterio 2). */
    public record InsumoDto(Long id, TipoInsumo tipo, String nombre, String categoria, TipoEnvase tipoEnvase,
                            String tipoEnvaseDescripcion, Long unidadId, String unidadSimbolo, String unidadCompra,
                            BigDecimal cantidadPorCompra, BigDecimal merma, String proveedor, BigDecimal precioCompra,
                            BigDecimal precioUnitario, LocalDate fechaPrecio, boolean desactualizado) {

        public static InsumoDto de(Insumo i, int diasDesactualizado) {
            boolean desactualizado = i.getFechaPrecio().isBefore(LocalDate.now().minusDays(diasDesactualizado));
            return new InsumoDto(i.getId(), i.getTipo(), i.getNombre(), i.getCategoria(), i.getTipoEnvase(),
                    i.getTipoEnvase() != null ? i.getTipoEnvase().getDescripcion() : null,
                    i.getUnidad().getId(), i.getUnidad().getSimbolo(), i.getUnidadCompra(),
                    i.getCantidadPorCompra().stripTrailingZeros(), i.getMerma(), i.getProveedor(),
                    i.getPrecioCompra(), i.getPrecioUnitario(), i.getFechaPrecio(), desactualizado);
        }
    }

    /** Alta y edición de insumo (historia #9). */
    public record GuardarInsumo(
            @NotBlank(message = OBLIGATORIO) @Size(max = 120) String nombre,
            @NotBlank(message = OBLIGATORIO) @Size(max = 60) String categoria,
            @NotNull(message = OBLIGATORIO) Long unidadId,
            @NotBlank(message = OBLIGATORIO) @Size(max = 60) String unidadCompra,
            @NotNull(message = OBLIGATORIO)
            @DecimalMin(value = "0", inclusive = false, message = "El precio debe ser mayor a cero") BigDecimal precioCompra,
            @NotNull(message = OBLIGATORIO)
            @DecimalMin(value = "0", inclusive = false, message = "Debe ser mayor a cero") BigDecimal cantidadPorCompra,
            @NotNull(message = OBLIGATORIO)
            @DecimalMin(value = "0", message = "La merma debe estar entre 0 % y 99 %")
            @DecimalMax(value = "99", message = "La merma debe estar entre 0 % y 99 %") BigDecimal merma,
            @Size(max = 120) String proveedor,
            @NotNull(message = OBLIGATORIO) @PastOrPresent(message = "La fecha no puede ser futura") LocalDate fechaPrecio) {
    }

    /**
     * Alta y edición de envase (historia #12). El precio se informa por unidad ({@code precioUnitario}) o por empaque de
     * compra ({@code precioEmpaque}, por ejemplo el pack de 50 u); si viene el del empaque, tiene prioridad.
     */
    public record GuardarEnvase(
            @NotBlank(message = OBLIGATORIO) @Size(max = 120) String nombre,
            @NotNull(message = OBLIGATORIO) TipoEnvase tipoEnvase,
            @DecimalMin(value = "0", inclusive = false, message = "El precio debe ser mayor a cero") BigDecimal precioUnitario,
            @DecimalMin(value = "0", inclusive = false, message = "El precio debe ser mayor a cero") BigDecimal precioEmpaque,
            @NotNull(message = OBLIGATORIO)
            @DecimalMin(value = "1", message = "Debe ser al menos 1") BigDecimal unidadesPorEmpaque,
            @Size(max = 120) String proveedor,
            @NotNull(message = OBLIGATORIO) @PastOrPresent(message = "La fecha no puede ser futura") LocalDate fechaPrecio) {
    }

    public record PrecioDto(Long id, LocalDate fecha, BigDecimal precioCompra, BigDecimal precioUnitario, String usuario) {
        public static PrecioDto de(PrecioInsumo p) {
            return new PrecioDto(p.getId(), p.getFecha(), p.getPrecioCompra(), p.getPrecioUnitario(),
                    p.getUsuario() != null ? p.getUsuario().getNombre() : null);
        }
    }

    public record Historial(Long insumoId, String nombre, String unidadSimbolo, List<PrecioDto> precios) {
    }

    public record Exportar(@NotEmpty(message = "No hay filas para exportar") List<Long> ids) {
    }

    // ---------- Actualización masiva (historia #11) ----------

    public enum TipoAjuste { PORCENTAJE, MONTO }

    public record AjusteMasivo(
            @NotEmpty(message = "Seleccioná al menos un insumo") List<Long> ids,
            @NotNull(message = OBLIGATORIO) TipoAjuste tipo,
            @NotNull(message = OBLIGATORIO) BigDecimal valor,
            @NotNull(message = OBLIGATORIO) @PastOrPresent(message = "La fecha no puede ser futura") LocalDate fecha) {
    }

    public record FilaAjuste(Long id, String nombre, String unidadSimbolo, BigDecimal precioActual, BigDecimal precioNuevo,
                             BigDecimal variacion, String error) {
    }

    /**
     * Vista previa del ajuste. {@code productosAfectados} y {@code productosBajoMargen} quedan en 0 hasta que existan
     * los productos (Sprint 4). Si {@code valido} es false, no se puede aplicar.
     */
    public record VistaPreviaAjuste(List<FilaAjuste> filas, int productosAfectados, int productosBajoMargen,
                                    boolean valido, String mensaje) {
    }
}
