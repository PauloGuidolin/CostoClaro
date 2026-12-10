package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import ar.com.costoclaro.costeo.CalculadoraCostos.Redondeo;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/** Historias #22 (formación de precio) y #23 (lista de precios). */
public final class PrecioDtos {

    private PrecioDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    public enum TipoLista { MINORISTA, MAYORISTA }

    /** Datos que el usuario define en "Formación de precio" (criterios 1, 3 y 4). */
    public record DefinirPrecio(
            @NotNull(message = OBLIGATORIO) Long presentacionId,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", message = "El margen debe estar entre 0 % y 99 %")
            @DecimalMax(value = "99", message = "El margen debe estar entre 0 % y 99 %") BigDecimal margen,
            @NotNull(message = OBLIGATORIO) @DecimalMin(value = "0", message = "El descuento debe estar entre 0 % y 99 %")
            @DecimalMax(value = "99", message = "El descuento debe estar entre 0 % y 99 %") BigDecimal descuentoMayorista,
            @NotNull(message = OBLIGATORIO) Redondeo redondeo) {
    }

    /** Resultado del cálculo (criterios 2 a 5). Los precios son sin IVA salvo los "ConIva". */
    public record ResultadoPrecio(BigDecimal costoTotal, BigDecimal precioSinRedondeo, BigDecimal minorista,
                                  BigDecimal minoristaConIva, BigDecimal mayorista, BigDecimal mayoristaConIva,
                                  BigDecimal margenMinorista, BigDecimal margenMayorista, BigDecimal margenMinimo,
                                  BigDecimal iva, boolean minoristaBajoMinimo, boolean mayoristaBajoMinimo) {
    }

    public record PrecioVigente(BigDecimal minorista, BigDecimal mayorista, LocalDate fecha, BigDecimal margen,
                                BigDecimal descuentoMayorista, Redondeo redondeo, BigDecimal margenRealMinorista,
                                BigDecimal margenRealMayorista) {
    }

    public record PresentacionPrecio(Long id, String nombre, BigDecimal costoTotal, PrecioVigente vigente) {
    }

    /** Pantalla "Formación de precio" de un producto. */
    public record FormacionPrecio(Long productoId, String producto, String codigo, BigDecimal margenFicha, BigDecimal iva,
                                  BigDecimal margenMinimo, List<PresentacionPrecio> presentaciones) {
    }

    public record PrecioHistorial(Long id, LocalDate fecha, BigDecimal costoTotal, BigDecimal margen,
                                  BigDecimal descuentoMayorista, Redondeo redondeo, BigDecimal minorista,
                                  BigDecimal mayorista, String usuario) {
    }

    /** Fila de la lista de precios (historia #23). {@code bajoMinimo} solo se muestra dentro del sistema. */
    public record FilaLista(Long productoId, Long presentacionId, String codigo, String producto, Long categoriaId,
                            String categoria, String presentacion, BigDecimal precioSinIva, BigDecimal precioConIva,
                            LocalDate vigenteDesde, BigDecimal margenReal, boolean bajoMinimo) {
    }
}
