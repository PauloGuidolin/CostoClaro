package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ProductoDtos {

    private ProductoDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    public enum EstadoMargen { EN_MARGEN, BAJO_MINIMO, SEMIELABORADO, BORRADOR, SIN_COSTO }

    /** Fila de la página de productos (historia #16). Costo y precio son los de la presentación principal. */
    public record ProductoFila(Long id, String nombre, Long categoriaId, String categoria, TipoProducto tipo,
                               EstadoProducto estado, String codigo, String unidadRendimiento, Long unidadId, String unidadSimbolo, String presentacion,
                               int cantidadPresentaciones, BigDecimal costoUnitario, BigDecimal precioVenta,
                               BigDecimal margenReal, EstadoMargen estadoMargen) {
    }

    // ---------- Pasos de la ficha técnica ----------

    /** Paso 1 (historia #17). */
    public record DatosGenerales(
            @NotBlank(message = OBLIGATORIO) @Size(max = 120) String nombre,
            @NotNull(message = OBLIGATORIO) Long categoriaId,
            @NotNull(message = OBLIGATORIO) TipoProducto tipo,
            @Size(max = 30) String codigo,
            @NotNull(message = OBLIGATORIO)
            @DecimalMin(value = "0", inclusive = false, message = "El rendimiento debe ser mayor a cero") BigDecimal rendimiento,
            @NotBlank(message = OBLIGATORIO) @Size(max = 60) String unidadRendimiento,
            Long unidadId,
            @NotNull(message = OBLIGATORIO)
            @DecimalMin(value = "0", message = "La merma debe estar entre 0 % y 99 %")
            @DecimalMax(value = "99", message = "La merma debe estar entre 0 % y 99 %") BigDecimal mermaProceso,
            @Size(max = 500) String descripcion,
            Long productoTipoId) {
    }

    /** Un ingrediente: {@code insumoId} o {@code semielaboradoId}, con la cantidad en la unidad elegida. */
    public record IngredienteDto(
            Long insumoId,
            Long semielaboradoId,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", inclusive = false, message = "La cantidad debe ser mayor a cero") BigDecimal cantidad,
            @NotNull(message = OBLIGATORIO) Long unidadId) {
    }

    /** Paso 2 (historia #18). */
    public record Ingredientes(@NotEmpty(message = "Agregá al menos un ingrediente") List<@Valid IngredienteDto> ingredientes) {
    }

    public record ManoObraDto(
            @NotNull(message = OBLIGATORIO) Long puestoId,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", inclusive = false, message = "Las horas deben ser mayores a cero") BigDecimal horas) {
    }

    /** Paso 3 (historia #19). La energía puede quedar en cero. */
    public record Proceso(
            @NotNull List<@Valid ManoObraDto> manoObra,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", message = "No puede ser negativo") BigDecimal kwh,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", message = "No puede ser negativo") BigDecimal gasM3) {
    }

    public record EnvaseDto(
            @NotNull(message = OBLIGATORIO) Long envaseId,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", inclusive = false, message = "Debe ser mayor a cero") BigDecimal cantidad) {
    }

    public record PresentacionDto(
            Long id,
            @NotBlank(message = OBLIGATORIO) @Size(max = 80) String nombre,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", inclusive = false, message = "Debe ser mayor a cero") BigDecimal factor,
            @NotNull List<@Valid EnvaseDto> envases) {
    }

    /** Paso 4 (historia #20). */
    public record Presentaciones(
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", message = "Entre 0 % y 99 %")
            @DecimalMax(value = "99", message = "Entre 0 % y 99 %") BigDecimal margen,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", message = "Entre 0 % y 100 %")
            @DecimalMax(value = "100", message = "Entre 0 % y 100 %") BigDecimal iva,
            @NotNull List<@Valid PresentacionDto> presentaciones) {
    }

    /** Ficha completa: se usa para editar y para la vista previa del costo en el asistente. */
    public record Ficha(Long id, EstadoProducto estado, DatosGenerales datos, List<IngredienteDto> ingredientes,
                        List<ManoObraDto> manoObra, BigDecimal kwh, BigDecimal gasM3, BigDecimal margen, BigDecimal iva,
                        List<PresentacionDto> presentaciones) {
    }

    // ---------- Resultado del costeo ----------

    public record LineaIngrediente(String nombre, boolean semielaborado, BigDecimal cantidad, String unidad,
                                   BigDecimal precioUnitario, BigDecimal merma, BigDecimal costo) {
    }

    public record LineaManoObra(String puesto, BigDecimal horas, BigDecimal costoHora, BigDecimal costo) {
    }

    /**
     * Costo de una presentación. {@code materiaPrima}, {@code manoObra} y {@code energia} son la parte por unidad del
     * costo directo (historia #21, criterio 3). Los campos de precio vigente solo se completan en la hoja de costos.
     */
    public record CosteoPresentacion(Long id, String nombre, BigDecimal factor, BigDecimal materiaPrima, BigDecimal manoObra,
                                     BigDecimal energia, BigDecimal costoDirecto, BigDecimal costoEnvase,
                                     BigDecimal costoIndirecto, BigDecimal costoTotal, BigDecimal precioSugerido,
                                     BigDecimal precioSugeridoConIva, BigDecimal precioVenta, BigDecimal precioVentaConIva,
                                     BigDecimal precioMayorista, java.time.LocalDate fechaPrecio, BigDecimal margenReal) {
    }

    /**
     * Desglose completo del costo (historias #18–#20 y base de la hoja de costos). Los campos por unidad quedan en null
     * si todavía no se puede calcular (por ejemplo, sin ingredientes); el motivo va en {@code avisos}.
     */
    public record Costeo(List<LineaIngrediente> ingredientes, BigDecimal materiaPrima, List<LineaManoObra> manoObra,
                         BigDecimal manoObraTotal, BigDecimal energia, BigDecimal costoDirectoLote, Integer unidadesUtiles,
                         BigDecimal costoDirectoUnitario, BigDecimal tasaIndirectos, BigDecimal costoIndirectoUnitario,
                         BigDecimal costoUnitario, List<CosteoPresentacion> presentaciones, BigDecimal margen, BigDecimal iva,
                         BigDecimal margenMinimo, List<String> avisos) {
    }

    /** Hoja de costos simple: datos del producto + costeo (se amplía en el Sprint 5, historia #21). */
    public record HojaCostos(Long id, String nombre, String categoria, TipoProducto tipo, EstadoProducto estado,
                             String codigo, BigDecimal rendimiento, String unidadRendimiento, BigDecimal mermaProceso,
                             String descripcion, LocalDateTime fechaCalculo, Costeo costeo, List<String> insumosDesactualizados,
                             int diasDesactualizado, Integer volumenAnual) {
    }

    /** Historia #32, criterio 4: volumen anual de producción ({@code null} = no informado). */
    public record VolumenAnual(@jakarta.validation.constraints.Min(value = 0, message = "No puede ser negativo") Integer volumenAnual) {
    }
}
