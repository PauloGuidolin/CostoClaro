package ar.com.costoclaro.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;

/** Requerimiento de seguridad: autenticación JWT, bloqueo por intentos y autorización por rol en cada endpoint. */
class SeguridadIT extends PruebaIntegracion {

    @Test
    void sinTokenPideIngresarNuevamente() throws Exception {
        Respuesta r = get("/api/productos", null);
        assertEquals(401, r.estado());
        assertEquals("Tu sesión expiró. Ingresá nuevamente.", r.texto("mensaje"));
    }

    @Test
    void tokenInvalidoEsRechazado() throws Exception {
        assertEquals(401, get("/api/productos", "token-inventado").estado());
    }

    @Test
    void rutasPublicas() throws Exception {
        assertEquals(200, get("/api/salud", null).estado());
        assertEquals(200, get("/api/rubros", null).estado());
        assertEquals(200, get("/v3/api-docs", null).estado(), "la documentación OpenAPI es pública");
    }

    @Test
    void contrasenaIncorrectaNoDaToken() throws Exception {
        Respuesta r = post("/api/auth/login", null, Map.of("email", "maria@demo.com", "password", "Incorrecta1"));
        assertEquals(401, r.estado());
        assertTrue(r.cuerpo().path("token").isMissingNode());
    }

    @Test
    void cincoIntentosFallidosBloqueanLaCuenta() throws Exception {
        String email = "bloqueo-" + System.nanoTime() + "@test.com";
        registrarEmpresa("Empresa Bloqueo", cuit(3071000001L), email);
        for (int i = 0; i < 5; i++) post("/api/auth/login", null, Map.of("email", email, "password", "Mala12345"));
        Respuesta r = post("/api/auth/login", null, Map.of("email", email, "password", "Prueba1234"));
        assertFalse(r.estado() == 200, "con la contraseña correcta igual queda bloqueada");
        assertTrue(r.texto("mensaje").contains("bloqueada"), r.texto("mensaje"));
    }

    /** Tabla de accesos (punto 5 de la propuesta): una muestra por rol. */
    @Test
    void cadaRolSoloVeLoSuyo() throws Exception {
        String encargado = ingresarDemo("jorge@demo.com");
        String comercial = ingresarDemo("lucia@demo.com");
        String asesor = ingresarDemo("asesor@demo.com");
        String admin = ingresarDemo("admin@demo.com");
        String maria = ingresarDemo("maria@demo.com");

        assertEquals(200, get("/api/productos", encargado).estado());
        assertEquals(403, get("/api/admin/resumen", encargado).estado());
        assertEquals(403, get("/api/comparativa", encargado).estado(), "la comparativa es del administrador y el comercial");

        assertEquals(200, get("/api/precios/lista", comercial).estado());
        // Con un cuerpo válido, para que la respuesta dependa solo del permiso (la validación corre antes que el rol).
        Map<String, Object> insumo = new java.util.HashMap<>(Map.of("nombre", "Insumo de prueba", "categoria", "Varios",
                "unidadId", 1, "unidadCompra", "Bolsa", "precioCompra", 100, "cantidadPorCompra", 1, "merma", 0,
                "fechaPrecio", java.time.LocalDate.now().toString()));
        assertEquals(403, post("/api/insumos", comercial, insumo).estado(), "el comercial no edita insumos");

        assertEquals(403, get("/api/productos", asesor).estado(), "el asesor solo ve empresas que le compartieron");
        assertEquals(200, get("/api/asesor/indicadores/filtros", asesor).estado());

        assertEquals(200, get("/api/admin/resumen", admin).estado());
        assertEquals(403, get("/api/productos", admin).estado(), "el administrador del sistema no ve costos");

        assertEquals(403, get("/api/admin/empresas", maria).estado());
        assertEquals(200, get("/api/empresa", maria).estado());
    }
}
