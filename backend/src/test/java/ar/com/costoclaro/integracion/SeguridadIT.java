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

    /** Historia #4, criterio 5: el token de una sesión cerrada ya no sirve, aunque no haya vencido. */
    @Test
    void cerrarSesionInvalidaElToken() throws Exception {
        String email = "salir-" + System.nanoTime() + "@test.com";
        registrarEmpresa("Empresa Salir", cuit(3078000001L), email);
        String token = ingresar(email, "Prueba1234");
        String otro = ingresar(email, "Prueba1234");
        assertEquals(200, get("/api/auth/yo", token).estado());
        assertEquals(204, post("/api/auth/salir", token, null).estado());
        assertEquals(401, get("/api/auth/yo", token).estado());
        // Las otras sesiones del mismo usuario siguen abiertas
        assertEquals(200, get("/api/auth/yo", otro).estado());
    }

    /** Historia #5, criterio 5: al cambiar la contraseña se cierran las demás sesiones y la actual sigue abierta. */
    @Test
    void cambiarContrasenaCierraLasDemasSesiones() throws Exception {
        String email = "cambio-" + System.nanoTime() + "@test.com";
        registrarEmpresa("Empresa Cambio", cuit(3079000001L), email);
        String esta = ingresar(email, "Prueba1234");
        String otra = ingresar(email, "Prueba1234");
        Respuesta r = put("/api/perfil/password", esta, java.util.Map.of("actual", "Prueba1234", "nueva", "Cambiada1234"));
        assertEquals(200, r.estado(), r.cuerpo().toString());
        String nuevo = r.texto("token");
        assertEquals(401, get("/api/auth/yo", otra).estado(), "la otra sesión se cierra");
        assertEquals(401, get("/api/auth/yo", esta).estado(), "el token anterior de esta sesión también");
        assertEquals(200, get("/api/auth/yo", nuevo).estado(), "con el token nuevo la sesión sigue abierta");
        assertEquals(400, put("/api/perfil/password", nuevo, java.util.Map.of("actual", "Prueba1234", "nueva", "Otra12345")).estado(),
                "la contraseña actual ya no es la anterior");
    }
}
