package ar.com.costoclaro.unidad;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

import ar.com.costoclaro.comun.ApiException;

/** Convierte cantidades entre unidades de la misma magnitud usando sus factores (historia #34). */
public final class ConversorUnidades {

    private static final MathContext PRECISION = new MathContext(20, RoundingMode.HALF_UP);

    private ConversorUnidades() {
    }

    /**
     * Convierte {@code cantidad} expresada en {@code de} a la unidad {@code a}.
     * Lanza un error si las unidades son de distinta magnitud (por ejemplo, kg a litros).
     */
    public static BigDecimal convertir(BigDecimal cantidad, UnidadMedida de, UnidadMedida a) {
        if (de.getMagnitud() != a.getMagnitud()) {
            throw ApiException.invalido("No se puede convertir de " + de.getSimbolo() + " (" + de.getMagnitud().getDescripcion().toLowerCase()
                    + ") a " + a.getSimbolo() + " (" + a.getMagnitud().getDescripcion().toLowerCase()
                    + ") porque son magnitudes distintas");
        }
        BigDecimal enBase = cantidad.multiply(de.getFactor(), PRECISION);
        return enBase.divide(a.getFactor(), PRECISION).stripTrailingZeros();
    }
}
