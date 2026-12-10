package ar.com.costoclaro.unidad;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import ar.com.costoclaro.comun.ApiException;

/** Historia #34, criterios 3 y 4. */
class ConversorUnidadesTest {

    private static UnidadMedida unidad(String simbolo, Magnitud magnitud, String factor) {
        UnidadMedida u = new UnidadMedida();
        u.setNombre(simbolo);
        u.setSimbolo(simbolo);
        u.setMagnitud(magnitud);
        u.setFactor(new BigDecimal(factor));
        return u;
    }

    private final UnidadMedida kg = unidad("kg", Magnitud.MASA, "1");
    private final UnidadMedida g = unidad("g", Magnitud.MASA, "0.001");
    private final UnidadMedida t = unidad("t", Magnitud.MASA, "1000");
    private final UnidadMedida l = unidad("l", Magnitud.VOLUMEN, "1");
    private final UnidadMedida u = unidad("u", Magnitud.CANTIDAD, "1");
    private final UnidadMedida doc = unidad("doc", Magnitud.CANTIDAD, "12");

    @Test
    void convierteGramosAKilos() {
        // Ejemplo de la maqueta: 750 g = 0,75 kg
        assertEquals(0, new BigDecimal("0.75").compareTo(ConversorUnidades.convertir(new BigDecimal("750"), g, kg)));
    }

    @Test
    void convierteToneladasAGramos() {
        assertEquals(0, new BigDecimal("2500000").compareTo(ConversorUnidades.convertir(new BigDecimal("2.5"), t, g)));
    }

    @Test
    void convierteDocenasAUnidades() {
        assertEquals(0, new BigDecimal("36").compareTo(ConversorUnidades.convertir(new BigDecimal("3"), doc, u)));
    }

    @Test
    void impideConvertirEntreMagnitudesDistintas() {
        ApiException e = assertThrows(ApiException.class, () -> ConversorUnidades.convertir(BigDecimal.ONE, kg, l));
        assertTrue(e.getMessage().contains("magnitudes distintas"));
    }
}
