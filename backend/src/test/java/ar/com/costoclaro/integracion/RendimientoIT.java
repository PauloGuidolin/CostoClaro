package ar.com.costoclaro.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import ar.com.costoclaro.producto.CosteoServicio;

/**
 * Requerimiento de rendimiento de la propuesta: el recálculo de una empresa con hasta 200 productos tiene que tardar
 * menos de 3 segundos y las consultas de las páginas, menos de 2.
 */
class RendimientoIT extends PruebaIntegracion {

    @Autowired
    private CosteoServicio costeo;

    @Test
    void recalculoDe200ProductosEnMenosDe3Segundos() throws Exception {
        String maria = ingresarDemo("maria@demo.com");
        long empresaId = get("/api/empresa", maria).cuerpo().path("id").asLong();
        var lista = get("/api/productos", maria).cuerpo();
        long mermelada = FlujoCosteoIT.buscar(lista, "Mermelada de durazno 454 g").path("id").asLong();

        int faltan = 200 - lista.size();
        for (int i = 0; i < faltan; i++) {
            Respuesta r = post("/api/productos/" + mermelada + "/duplicar", maria, null);
            assertEquals(201, r.estado(), r.cuerpo().toString());
        }
        assertTrue(get("/api/productos", maria).cuerpo().size() >= 200);

        costeo.recalcularEmpresa(empresaId, null); // calentamiento (carga de clases, caché de Hibernate)
        long inicio = System.nanoTime();
        int recalculados = costeo.recalcularEmpresa(empresaId, "prueba de rendimiento");
        long ms = (System.nanoTime() - inicio) / 1_000_000;
        System.out.printf("Recálculo de %d productos: %d ms%n", recalculados, ms);
        assertTrue(recalculados >= 190, "recalculados: " + recalculados);
        assertTrue(ms < 3000, "el recálculo tardó " + ms + " ms");

        for (String url : new String[] { "/api/productos", "/api/panel", "/api/precios/lista", "/api/reportes/COSTOS", "/api/insumos" }) {
            inicio = System.nanoTime();
            assertEquals(200, get(url, maria).estado(), url);
            ms = (System.nanoTime() - inicio) / 1_000_000;
            System.out.printf("%s con 200 productos: %d ms%n", url, ms);
            assertTrue(ms < 2000, url + " tardó " + ms + " ms");
        }
    }
}
