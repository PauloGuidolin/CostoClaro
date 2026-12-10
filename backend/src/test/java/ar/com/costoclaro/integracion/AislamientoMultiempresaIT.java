package ar.com.costoclaro.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.fasterxml.jackson.databind.JsonNode;

/** Requerimiento de aislamiento multiempresa: un usuario nunca puede ver ni tocar datos de otra empresa. */
class AislamientoMultiempresaIT extends PruebaIntegracion {

    @Test
    void otraEmpresaNoVeNiTocaLosDatosDeConservasDelValle() throws Exception {
        String maria = ingresarDemo("maria@demo.com");
        JsonNode productos = get("/api/productos", maria).cuerpo();
        JsonNode insumos = get("/api/insumos", maria).cuerpo();
        assertTrue(productos.size() > 0 && insumos.size() > 0, "la empresa demo tiene datos");
        long producto = productos.get(0).path("id").asLong();
        long insumo = insumos.get(0).path("id").asLong();

        String intrusa = registrarEmpresa("Empresa Intrusa", cuit(3072000001L), "intrusa-" + System.nanoTime() + "@test.com");

        assertEquals(0, get("/api/productos", intrusa).cuerpo().size(), "una empresa nueva no ve productos ajenos");
        assertEquals(0, get("/api/insumos", intrusa).cuerpo().size());
        assertNotEquals(200, get("/api/productos/" + producto + "/hoja", intrusa).estado());
        assertNotEquals(200, get("/api/productos/" + producto + "/hoja/pdf", intrusa).estado());
        assertNotEquals(200, get("/api/insumos/" + insumo + "/historial", intrusa).estado());
        assertNotEquals(200, get("/api/precios/productos/" + producto, intrusa).estado());
        assertNotEquals(200, delete("/api/productos/" + producto, intrusa).estado());

        // El producto de Conservas del Valle sigue intacto.
        assertEquals(200, get("/api/productos/" + producto + "/hoja", maria).estado());
        assertEquals(productos.size(), get("/api/productos", maria).cuerpo().size());
    }
}
