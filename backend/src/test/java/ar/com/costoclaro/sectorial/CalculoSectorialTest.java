package ar.com.costoclaro.sectorial;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import ar.com.costoclaro.sectorial.CalculoSectorial.MuestraEmpresa;
import ar.com.costoclaro.sectorial.CalculoSectorial.MuestraProducto;
import ar.com.costoclaro.sectorial.CalculoSectorial.ResultadoRubro;
import ar.com.costoclaro.sectorial.CalculoSectorial.ResumenEmpresa;
import ar.com.costoclaro.sectorial.SectorialDtos.FilaComparativa;
import ar.com.costoclaro.sectorial.SectorialDtos.Posicion;

/** Historias #30 y #31: anonimato, promedios por empresa, dispersión, posición y estimaciones. */
class CalculoSectorialTest {

    private static final String RUBRO = "Conservas y dulces";

    private static BigDecimal d(String v) {
        return new BigDecimal(v);
    }

    /** Producto de "Duraznos en almíbar" con composición 50/15/5/20/10 y la merma, energía y margen dados. */
    private static MuestraProducto durazno(String merma, String energiaKg, String margen) {
        return new MuestraProducto(1L, "Duraznos en almíbar", d(merma), energiaKg == null ? null : d(energiaKg), d("50"), d("15"),
                d("5"), d("20"), d("10"), margen == null ? null : d(margen));
    }

    private static ResumenEmpresa empresa(long id, MuestraProducto... productos) {
        return CalculoSectorial.resumir(new MuestraEmpresa(id, RUBRO, List.of(productos)));
    }

    /** Cinco empresas con mermas 6, 8, 10, 12 y 14 % (promedio 10) y energía 80..120 $/kg (promedio 100). */
    private static List<ResumenEmpresa> cincoEmpresas() {
        List<ResumenEmpresa> l = new ArrayList<>();
        String[] mermas = { "6", "8", "10", "12", "14" };
        String[] energia = { "80", "90", "100", "110", "120" };
        for (int i = 0; i < 5; i++) l.add(empresa(i + 1, durazno(mermas[i], energia[i], "30")));
        return l;
    }

    @Test
    void conMenosDeCincoEmpresasNoMuestraNada() {
        ResultadoRubro r = CalculoSectorial.rubro(RUBRO, cincoEmpresas().subList(0, 4));
        assertFalse(r.suficiente());
        assertEquals(4, r.empresas());
        assertNull(r.mermaPromedio());
        assertNull(r.composicion());
        assertTrue(r.dispersion().isEmpty());
        assertNull(r.energiaRubros().get(0).valor(), "la energía del rubro tampoco se muestra con 4 empresas");
    }

    @Test
    void conCincoEmpresasCalculaLosPromedios() {
        ResultadoRubro r = CalculoSectorial.rubro(RUBRO, cincoEmpresas());
        assertTrue(r.suficiente());
        assertEquals(5, r.empresas());
        assertEquals(5, r.productos());
        assertEquals(d("10.0"), r.mermaPromedio());
        assertEquals(d("100.00"), r.energiaPorKg());
        assertEquals(d("5.0"), r.composicion().energia());
        assertEquals(1, r.dispersion().size());
        var f = r.dispersion().get(0);
        assertEquals(d("6.0"), f.minimo());
        assertEquals(d("14.0"), f.maximo());
        assertEquals("Media", f.oportunidad(), "rango de 8 puntos");
    }

    @Test
    void cadaEmpresaPesaLoMismo() {
        // La empresa 1 tiene 3 productos con merma 6 %: su promedio sigue siendo 6 % y cuenta una sola vez.
        List<ResumenEmpresa> l = new ArrayList<>(cincoEmpresas());
        l.set(0, empresa(1, durazno("6", "80", "30"), durazno("6", "80", "30"), durazno("6", "80", "30")));
        assertEquals(d("10.0"), CalculoSectorial.rubro(RUBRO, l).mermaPromedio());
    }

    @Test
    void oportunidadSegunElRango() {
        assertEquals("Alta", CalculoSectorial.oportunidad(d("15")));
        assertEquals("Media", CalculoSectorial.oportunidad(d("9")));
        assertEquals("Baja", CalculoSectorial.oportunidad(d("5")));
    }

    @Test
    void comparativaMarcaLaPosicionYEstimaElAhorro() {
        List<ResumenEmpresa> grupo = new ArrayList<>(cincoEmpresas());
        ResumenEmpresa mia = empresa(9, durazno("18", "100", "30"));
        grupo.add(mia);
        List<FilaComparativa> filas = CalculoSectorial.comparar(mia, grupo);

        FilaComparativa merma = filas.stream().filter(f -> f.clave().startsWith("MERMA:")).findFirst().orElseThrow();
        assertEquals(Posicion.PEOR, merma.posicion(), "18 % contra un promedio de 11,3 %");
        assertNotNull(merma.interpretacion());
        assertTrue(merma.interpretacion().contains("el margen pasaría de 30 %"), merma.interpretacion());

        FilaComparativa energia = filas.stream().filter(f -> f.clave().equals("ENERGIA")).findFirst().orElseThrow();
        assertEquals(Posicion.PROMEDIO, energia.posicion());
        assertNull(energia.interpretacion(), "solo se interpreta lo que está peor que el promedio");

        FilaComparativa margen = filas.stream().filter(f -> f.clave().equals("MARGEN")).findFirst().orElseThrow();
        assertEquals(Posicion.PROMEDIO, margen.posicion());
    }

    @Test
    void posicionDependeDeSiElIndicadorEsUnCosto() {
        assertEquals(Posicion.PEOR, CalculoSectorial.posicion(d("20"), d("10"), false, false));
        assertEquals(Posicion.MEJOR, CalculoSectorial.posicion(d("20"), d("10"), false, true));
        assertEquals(Posicion.PROMEDIO, CalculoSectorial.posicion(d("10.5"), d("10"), false, false));
        assertEquals(Posicion.PROMEDIO, CalculoSectorial.posicion(d("104"), d("100"), true, false), "dentro del 5 %");
    }

    @Test
    void reduccionAlLlevarElEnvaseAlPromedio() {
        // Envase 31,9 % del costo contra 22 % del rubro: el costo total baja ~12,7 %.
        BigDecimal r = CalculoSectorial.reduccionParticipacion(d("31.9"), d("22"));
        assertEquals(d("0.127"), r.setScale(3, java.math.RoundingMode.HALF_UP));
    }

    @Test
    void percentiles() {
        List<BigDecimal> v = List.of(d("6"), d("8"), d("10"), d("12"), d("14"));
        assertEquals(0, d("8").compareTo(CalculoSectorial.percentil(v, 25)));
        assertEquals(0, d("12").compareTo(CalculoSectorial.percentil(v, 75)));
    }
}
