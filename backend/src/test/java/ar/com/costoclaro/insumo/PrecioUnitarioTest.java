package ar.com.costoclaro.insumo;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import ar.com.costoclaro.insumo.InsumoDtos.TipoAjuste;

/** Historia #9, criterio 2: conversión del precio de compra a precio por unidad de uso. */
class PrecioUnitarioTest {

    @Test
    void envasePorPackDe50A7000Da140PorUnidad() {
        var d = new InsumoDtos.GuardarEnvase("Pote", TipoEnvase.OTRO, null, new BigDecimal("7000"), new BigDecimal("50"), null, java.time.LocalDate.now());
        var p = InsumoServicio.precioEnvase(d);
        assertEquals(new BigDecimal("7000.00"), p.empaque());
        assertEquals(new BigDecimal("140.0000"), p.unitario());
    }

    @Test
    void envasePorUnidadCalculaElEmpaque() {
        var d = new InsumoDtos.GuardarEnvase("Pote", TipoEnvase.OTRO, new BigDecimal("5000"), null, new BigDecimal("50"), null, java.time.LocalDate.now());
        assertEquals(new BigDecimal("250000.00"), InsumoServicio.precioEnvase(d).empaque());
    }

    @Test
    void cajonDe20KgA18000Da900PorKg() {
        assertEquals(new BigDecimal("900.0000"), InsumoServicio.precioUnitario(new BigDecimal("18000"), new BigDecimal("20")));
    }

    @Test
    void redondeaACuatroDecimales() {
        assertEquals(new BigDecimal("333.3333"), InsumoServicio.precioUnitario(new BigDecimal("1000"), new BigDecimal("3")));
    }

    @Test
    void ajustePorcentual() {
        // Maqueta de la historia #11: azúcar $ 1.100 + 12 % = $ 1.232
        assertEquals(new BigDecimal("1232.00"), InsumoServicio.aplicarAjuste(new BigDecimal("1100"), TipoAjuste.PORCENTAJE, new BigDecimal("12")));
    }

    @Test
    void ajusteMontoFijo() {
        assertEquals(new BigDecimal("150.00"), InsumoServicio.aplicarAjuste(new BigDecimal("100"), TipoAjuste.MONTO, new BigDecimal("50")));
        assertEquals(0, InsumoServicio.aplicarAjuste(new BigDecimal("100"), TipoAjuste.MONTO, new BigDecimal("-100")).signum());
    }
}
