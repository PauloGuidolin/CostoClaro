package ar.com.costoclaro.costeo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import ar.com.costoclaro.costeo.CalculadoraCostos.Ingrediente;
import ar.com.costoclaro.costeo.CalculadoraCostos.Lote;
import ar.com.costoclaro.costeo.CalculadoraCostos.ManoDeObra;
import ar.com.costoclaro.costeo.CalculadoraCostos.Redondeo;
import ar.com.costoclaro.costeo.CalculadoraCostos.Parametros;
import ar.com.costoclaro.costeo.CalculadoraCostos.Resultado;

/** Verifica el ejemplo de la propuesta (punto 2.3): Mermelada de durazno 454 g. */
class CalculadoraCostosTest {

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    private final Lote mermelada = new Lote(
            List.of(new Ingrediente("Durazno fresco", d("60"), d("900"), d("15")),
                    new Ingrediente("Azúcar común tipo A", d("40"), d("1100"), d("0")),
                    new Ingrediente("Pectina cítrica", d("0.5"), d("28000"), d("0")),
                    new Ingrediente("Ácido cítrico", d("0.2"), d("9000"), d("0"))),
            List.of(new ManoDeObra("Operario de elaboración", d("6"), d("6500"))),
            d("25"), d("12"), d("210"), d("5"));

    private final Parametros parametros = new Parametros(d("180"), d("350"), d("2400000"), d("640"));

    @Test
    void calculaElCostoUnitarioDelEjemploDeLaPropuesta() {
        Resultado r = CalculadoraCostos.calcular(mermelada, d("455"), parametros);

        assertEquals(d("123329.41"), r.materiaPrima());
        assertEquals(d("39000.00"), r.manoDeObra());
        assertEquals(d("8700.00"), r.energia());
        assertEquals(d("171029.41"), r.costoDirectoLote());
        assertEquals(199, r.unidadesUtiles());
        assertEquals(d("859.44"), r.costoDirectoUnitario());
        assertEquals(d("3750.00"), r.tasaIndirectos());
        assertEquals(d("113.07"), r.indirectoUnitario());
        assertEquals(d("1427.51"), r.costoUnitario());
    }

    @Test
    void calculaPrecioSugeridoYConIva() {
        BigDecimal precio = CalculadoraCostos.precioSugerido(d("1427.51"), d("35"));
        assertEquals(d("2196.17"), precio);
        assertEquals(d("2657.37"), CalculadoraCostos.conIva(precio, d("21")));
    }

    @Test
    void calculaMargenReal() {
        assertEquals(d("24.87"), CalculadoraCostos.margenReal(d("1900"), d("1427.51")));
    }

    @Test
    void rechazaMargenDeCienPorCiento() {
        assertThrows(IllegalArgumentException.class, () -> CalculadoraCostos.precioSugerido(d("100"), d("100")));
    }

    @Test
    void costoHoraDeUnPuesto() {
        // Maqueta de la historia #13: $ 780.000 con 33 % de cargas y 160 h → $ 6.483,75
        assertEquals(d("6483.75"), CalculadoraCostos.costoHora(d("780000"), d("33"), d("160")));
        assertEquals(d("8690.34"), CalculadoraCostos.costoHora(d("1150000"), d("33"), d("176")));
    }

    @Test
    void costoHoraConHorasEnCeroFalla() {
        assertThrows(IllegalArgumentException.class, () -> CalculadoraCostos.costoHora(d("780000"), d("33"), d("0")));
    }

    @Test
    void tasaDeIndirectos() {
        // Ejemplo de la propuesta: $ 2.400.000 ÷ 640 h = $ 3.750 por hora de MO
        assertEquals(d("3750.00"), CalculadoraCostos.tasaIndirectos(d("2400000"), d("640")));
    }

    @Test
    void redondeoHaciaArriba() {
        // Maqueta de la historia #22: $ 2.196,17 a la decena → $ 2.200
        assertEquals(d("2200.00"), CalculadoraCostos.redondearArriba(d("2196.17"), Redondeo.DECENA));
        assertEquals(d("2200.00"), CalculadoraCostos.redondearArriba(d("2196.17"), Redondeo.CENTENA));
        assertEquals(d("2300.00"), CalculadoraCostos.redondearArriba(d("2200.01"), Redondeo.CENTENA));
        assertEquals(d("2200.00"), CalculadoraCostos.redondearArriba(d("2200"), Redondeo.DECENA));
        assertEquals(d("2196.17"), CalculadoraCostos.redondearArriba(d("2196.17"), Redondeo.SIN));
    }

    @Test
    void precioMayoristaYSuMargen() {
        // Maqueta de la historia #22: minorista $ 2.200 con 15 % de descuento → $ 1.870 y margen 23,66 %
        BigDecimal mayorista = CalculadoraCostos.precioMayorista(d("2200"), d("15"), Redondeo.DECENA);
        assertEquals(d("1870.00"), mayorista);
        assertEquals(d("23.66"), CalculadoraCostos.margenReal(mayorista, d("1427.51")));
        assertEquals(d("2662.00"), CalculadoraCostos.conIva(d("2200"), d("21")));
    }
}
