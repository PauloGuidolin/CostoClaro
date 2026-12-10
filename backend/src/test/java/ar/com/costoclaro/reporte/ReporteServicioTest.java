package ar.com.costoclaro.reporte;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.YearMonth;

import org.junit.jupiter.api.Test;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.reporte.ReporteDtos.Filtros;

class ReporteServicioTest {

    private static Filtros periodo(String desde, String hasta) {
        return new Filtros(desde, hasta, null, null, null, null);
    }

    @Test
    void periodoPorDefectoSonLosUltimosSeisMeses() {
        var meses = ReporteServicio.meses(periodo(null, null));
        assertEquals(6, meses.size());
        assertEquals(YearMonth.now(), meses.get(5));
    }

    @Test
    void periodoInvertidoOMuyLargoEsInvalido() {
        assertThrows(ApiException.class, () -> ReporteServicio.meses(periodo("2026-06", "2026-01")));
        assertThrows(ApiException.class, () -> ReporteServicio.meses(periodo("2023-01", "2026-01")));
        assertThrows(ApiException.class, () -> ReporteServicio.meses(periodo("enero", null)));
    }

    @Test
    void variacionPorcentual() {
        assertEquals(new BigDecimal("15.4"), ReporteServicio.variacion(new BigDecimal("1335.69"), new BigDecimal("1541.27")));
        assertEquals(new BigDecimal("-50.0"), ReporteServicio.variacion(new BigDecimal("10"), new BigDecimal("5")));
        assertNull(ReporteServicio.variacion(BigDecimal.ZERO, BigDecimal.TEN));
    }

    @Test
    void mezclaDeVentas() {
        var m = ReporteServicio.mezcla("2:70, 3:30");
        assertEquals(new BigDecimal("70"), m.get(2L));
        assertEquals(new BigDecimal("30"), m.get(3L));
        assertEquals(0, ReporteServicio.mezcla("").size());
        assertThrows(ApiException.class, () -> ReporteServicio.mezcla("2:abc"));
        assertThrows(ApiException.class, () -> ReporteServicio.mezcla("2:-5"));
    }

    @Test
    void nombreDelMes() {
        assertEquals("Dic 2026", ReporteServicio.mes(YearMonth.of(2026, 12)));
    }
}
