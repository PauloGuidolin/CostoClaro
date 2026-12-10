package ar.com.costoclaro.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Flujo completo de la historia principal: un aumento de un insumo recalcula los productos que lo usan, el precio de
 * venta no cambia solo (baja el margen real) y la hoja de costos, la lista de precios y los reportes se generan.
 */
class FlujoCosteoIT extends PruebaIntegracion {

    @Test
    void aumentoDeInsumoRecalculaElCostoSinTocarElPrecio() throws Exception {
        String maria = ingresarDemo("maria@demo.com");
        JsonNode mermelada = buscar(get("/api/productos", maria).cuerpo(), "Mermelada de durazno 454 g");
        long id = mermelada.path("id").asLong();
        BigDecimal costoAntes = mermelada.path("costoUnitario").decimalValue();
        BigDecimal precioAntes = mermelada.path("precioVenta").decimalValue();
        BigDecimal margenAntes = mermelada.path("margenReal").decimalValue();

        JsonNode azucar = buscar(get("/api/insumos", maria).cuerpo(), "Azúcar común tipo A");
        Map<String, Object> cuerpo = new HashMap<>();
        cuerpo.put("nombre", azucar.path("nombre").asText());
        cuerpo.put("categoria", azucar.path("categoria").asText());
        cuerpo.put("unidadId", azucar.path("unidadId").asLong());
        cuerpo.put("unidadCompra", azucar.path("unidadCompra").asText());
        cuerpo.put("precioCompra", azucar.path("precioCompra").decimalValue().multiply(new BigDecimal("1.5")));
        cuerpo.put("cantidadPorCompra", azucar.path("cantidadPorCompra").decimalValue());
        cuerpo.put("merma", azucar.path("merma").decimalValue());
        cuerpo.put("proveedor", azucar.path("proveedor").asText());
        cuerpo.put("fechaPrecio", LocalDate.now().toString());
        Respuesta r = put("/api/insumos/" + azucar.path("id").asLong(), maria, cuerpo);
        assertEquals(200, r.estado(), r.cuerpo().toString());

        JsonNode despues = buscar(get("/api/productos", maria).cuerpo(), "Mermelada de durazno 454 g");
        assertTrue(despues.path("costoUnitario").decimalValue().compareTo(costoAntes) > 0, "el costo sube");
        assertEquals(0, precioAntes.compareTo(despues.path("precioVenta").decimalValue()), "el precio de venta no cambia solo");
        assertTrue(despues.path("margenReal").decimalValue().compareTo(margenAntes) < 0, "baja el margen real");

        // El historial guarda el precio nuevo sin pisar el anterior.
        JsonNode historial = get("/api/insumos/" + azucar.path("id").asLong() + "/historial", maria).cuerpo().path("precios");
        assertTrue(historial.size() >= 3, "historial: " + historial);

        // Hoja de costos, lista de precios, reportes y alertas responden con la empresa recalculada.
        JsonNode hoja = get("/api/productos/" + id + "/hoja", maria).cuerpo();
        // La lista muestra el costo total de la presentación principal (con envase e indirectos).
        BigDecimal costoPrincipal = hoja.path("costeo").path("presentaciones").get(0).path("costoTotal").decimalValue();
        assertEquals(0, costoPrincipal.compareTo(despues.path("costoUnitario").decimalValue()));
        assertEquals(200, get("/api/productos/" + id + "/hoja/pdf", maria).estado());
        assertEquals(200, get("/api/precios/lista/pdf", maria).estado());
        assertEquals(200, get("/api/precios/lista/excel", maria).estado());
        for (String reporte : new String[] { "COSTOS", "RENTABILIDAD", "EVOLUCION", "EQUILIBRIO", "INSUMOS", "GASTOS" }) {
            assertEquals(200, get("/api/reportes/" + reporte, maria).estado(), reporte);
            assertEquals(200, get("/api/reportes/" + reporte + "/pdf", maria).estado(), reporte + " PDF");
        }
        assertEquals(200, get("/api/alertas", maria).estado());
        assertEquals(200, get("/api/panel", maria).estado());
    }

    @Test
    void validacionesDevuelvenErroresPorCampo() throws Exception {
        String maria = ingresarDemo("maria@demo.com");
        Respuesta r = post("/api/insumos", maria, Map.of("nombre", ""));
        assertEquals(400, r.estado());
        assertTrue(r.cuerpo().path("campos").has("nombre"), r.cuerpo().toString());
    }

    static JsonNode buscar(JsonNode lista, String nombre) {
        for (JsonNode n : lista) if (nombre.equals(n.path("nombre").asText())) return n;
        throw new AssertionError("No se encontró " + nombre);
    }
}
