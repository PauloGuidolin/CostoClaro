package ar.com.costoclaro.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;

/** Auditoría (historia #6 criterio 5): los cambios de parámetros y recetas quedan con usuario, fecha y valores. */
class AuditoriaIT extends PruebaIntegracion {

    @Test
    void cambioDeParametrosQuedaRegistradoConValorAnteriorYNuevo() throws Exception {
        String admin = registrarEmpresa("Empresa Auditoria", cuit(3073000001L), "auditoria-" + System.nanoTime() + "@test.com");
        Map<String, Object> parametros = json.convertValue(get("/api/empresa/parametros", admin).cuerpo(),
                new TypeReference<Map<String, Object>>() { });
        parametros.put("margenMinimo", 27.5);
        assertEquals(200, put("/api/empresa/parametros", admin, parametros).estado());
        // Guardar sin cambios no agrega registros
        assertEquals(200, put("/api/empresa/parametros", admin, parametros).estado());

        JsonNode pagina = get("/api/auditoria", admin).cuerpo();
        assertEquals(1, pagina.path("total").asInt(), pagina.toString());
        JsonNode r = pagina.path("registros").get(0);
        assertEquals("PARAMETROS", r.path("entidad").asText());
        assertEquals("Margen mínimo aceptable", r.path("referencia").asText());
        assertEquals("20 %", r.path("valorAnterior").asText());
        assertEquals("27.5 %", r.path("valorNuevo").asText());
        assertEquals("Admin Empresa Auditoria", r.path("usuario").asText());
        assertTrue(!r.path("fecha").asText().isEmpty());
    }

    @Test
    void cambioDeRecetaQuedaRegistradoYSoloLoVeElAdministrador() throws Exception {
        String maria = ingresarDemo("maria@demo.com");
        JsonNode mermelada = FlujoCosteoIT.buscar(get("/api/productos", maria).cuerpo(), "Mermelada de durazno 454 g");
        // Se trabaja sobre una copia para no alterar el producto que usan las otras pruebas
        JsonNode copia = post("/api/productos/" + mermelada.path("id").asLong() + "/duplicar", maria, null).cuerpo();
        long id = copia.path("id").asLong();

        List<Map<String, Object>> ingredientes = new ArrayList<>();
        for (JsonNode i : copia.path("ingredientes")) {
            Map<String, Object> m = new HashMap<>();
            m.put("insumoId", i.path("insumoId").isNull() ? null : i.path("insumoId").asLong());
            m.put("semielaboradoId", i.path("semielaboradoId").isNull() ? null : i.path("semielaboradoId").asLong());
            m.put("cantidad", i.path("cantidad").decimalValue());
            m.put("unidadId", i.path("unidadId").asLong());
            ingredientes.add(m);
        }
        ingredientes.get(0).put("cantidad", ((BigDecimal) ingredientes.get(0).get("cantidad")).multiply(new BigDecimal("2")));
        String jorge = ingresarDemo("jorge@demo.com");
        assertEquals(200, put("/api/productos/" + id + "/ingredientes", jorge, Map.of("ingredientes", ingredientes)).estado());

        JsonNode r = get("/api/auditoria?entidad=RECETA", maria).cuerpo().path("registros").get(0);
        assertEquals(copia.path("datos").path("nombre").asText(), r.path("referencia").asText());
        assertEquals("Modificación de receta", r.path("accion").asText());
        assertTrue(!r.path("valorAnterior").asText().equals(r.path("valorNuevo").asText()));
        assertTrue(r.path("usuario").asText().startsWith("Jorge"), "lo hizo el encargado: " + r);

        // Encargado de producción y responsable comercial no ven la auditoría
        assertEquals(403, get("/api/auditoria", jorge).estado());
        assertEquals(403, get("/api/auditoria", ingresarDemo("lucia@demo.com")).estado());
        delete("/api/productos/" + id, maria);
    }
}
