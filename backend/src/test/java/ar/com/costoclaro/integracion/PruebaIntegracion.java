package ar.com.costoclaro.integracion;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Base de las pruebas de integración: levanta la aplicación completa (seguridad, servicios, MySQL) con el perfil
 * "dev" (datos demo de Conservas del Valle) y "test" (base costoclaro_test, que se recrea al empezar).
 * Los pedidos pasan por MockMvc con un token real obtenido en /api/auth/login.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({ "dev", "test" })
@org.springframework.context.annotation.Import(PruebaIntegracion.BaseLimpia.class)
public abstract class PruebaIntegracion {

    protected static final String DEMO = "Demo1234";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    /** Base limpia en cada corrida: borra todo y aplica las migraciones desde cero. */
    @TestConfiguration
    static class BaseLimpia {
        @Bean
        FlywayMigrationStrategy limpiarYMigrar() {
            return flyway -> {
                flyway.clean();
                flyway.migrate();
            };
        }
    }

    /** Respuesta simplificada: estado HTTP y cuerpo JSON (si lo hay). */
    public record Respuesta(int estado, JsonNode cuerpo, byte[] bytes) {
        public String texto(String campo) {
            return cuerpo.path(campo).asText();
        }
    }

    protected Respuesta pedir(HttpMethod metodo, String url, String token, Object cuerpo) throws Exception {
        MockHttpServletRequestBuilder r = request(metodo, url);
        if (token != null) r.header("Authorization", "Bearer " + token);
        if (cuerpo != null) r.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsBytes(cuerpo));
        MvcResult res = mvc.perform(r).andReturn();
        byte[] bytes = res.getResponse().getContentAsByteArray();
        String tipo = res.getResponse().getContentType();
        JsonNode nodo = bytes.length > 0 && tipo != null && tipo.contains("json") ? json.readTree(bytes) : json.nullNode();
        return new Respuesta(res.getResponse().getStatus(), nodo, bytes);
    }

    protected Respuesta get(String url, String token) throws Exception { return pedir(HttpMethod.GET, url, token, null); }
    protected Respuesta post(String url, String token, Object cuerpo) throws Exception { return pedir(HttpMethod.POST, url, token, cuerpo); }
    protected Respuesta put(String url, String token, Object cuerpo) throws Exception { return pedir(HttpMethod.PUT, url, token, cuerpo); }
    protected Respuesta delete(String url, String token) throws Exception { return pedir(HttpMethod.DELETE, url, token, null); }

    protected String ingresar(String email, String password) throws Exception {
        Respuesta r = post("/api/auth/login", null, Map.of("email", email, "password", password));
        if (r.estado() != 200) throw new IllegalStateException("No se pudo ingresar con " + email + ": " + r.cuerpo());
        return r.texto("token");
    }

    protected String ingresarDemo(String email) throws Exception {
        return ingresar(email, DEMO);
    }

    /** Registra una empresa nueva (con su administrador) y devuelve el token. */
    protected String registrarEmpresa(String razonSocial, String cuit, String email) throws Exception {
        Respuesta r = post("/api/auth/registro", null, Map.of("razonSocial", razonSocial, "cuit", cuit, "rubro", "Bebidas",
                "localidad", "Mendoza", "nombre", "Admin " + razonSocial, "email", email, "password", "Prueba1234",
                "aceptaTerminos", true));
        if (r.estado() != 201 && r.estado() != 200) throw new IllegalStateException("Registro fallido: " + r.cuerpo());
        return r.texto("token");
    }

    /** CUIT válido (con dígito verificador) a partir de los 10 primeros dígitos; si no tiene dígito posible, prueba el siguiente. */
    protected static String cuit(long prefijo) {
        int[] pesos = { 5, 4, 3, 2, 7, 6, 5, 4, 3, 2 };
        for (long p = prefijo; ; p++) {
            String d = String.format("%010d", p);
            int suma = 0;
            for (int i = 0; i < 10; i++) suma += (d.charAt(i) - '0') * pesos[i];
            int dv = 11 - suma % 11;
            if (dv == 10) continue;
            if (dv == 11) dv = 0;
            return d.substring(0, 2) + "-" + d.substring(2) + "-" + dv;
        }
    }
}
