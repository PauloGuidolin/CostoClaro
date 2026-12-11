package ar.com.costoclaro.integracion;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import ar.com.costoclaro.alerta.Alerta;
import ar.com.costoclaro.alerta.AlertaRepositorio;
import ar.com.costoclaro.alerta.ResumenAlertas;
import ar.com.costoclaro.alerta.TipoAlerta;
import ar.com.costoclaro.comun.CorreoServicio;
import ar.com.costoclaro.comun.CorreoServicio.Correo;

/**
 * Emails: bienvenida (#2 criterio 6), recuperación de contraseña (#3 criterios 6 y 7), invitación de usuarios (#7) y
 * asesores (#33), aviso de acceso compartido (#28 criterio 3) y resumen diario de alertas (#26 criterio 7).
 * El servicio de correo se espía: se verifica qué se habría enviado sin depender de un servidor SMTP.
 */
class CorreosIT extends PruebaIntegracion {

    @MockitoSpyBean
    CorreoServicio correo;

    @Autowired
    ResumenAlertas resumen;

    @Autowired
    AlertaRepositorio alertas;

    @BeforeEach
    void limpiar() {
        clearInvocations(correo);
    }

    @Test
    void recuperacionDeContrasenaConEnlaceDeUnSoloUso() throws Exception {
        String email = "recupera-" + System.nanoTime() + "@test.com";
        registrarEmpresa("Empresa Recupera", cuit(3074000001L), email);
        Correo bienvenida = ultimoPara(email);
        assertTrue(bienvenida.asunto().contains("Bienvenido"), "email de bienvenida al registrarse");
        clearInvocations(correo);

        // Criterio 6: la respuesta es la misma exista o no el email, y al email inexistente no se le manda nada
        Respuesta inexistente = post("/api/auth/recuperar", null, Map.of("email", "nadie-" + System.nanoTime() + "@test.com"));
        assertEquals(200, inexistente.estado());
        Respuesta existente = post("/api/auth/recuperar", null, Map.of("email", email));
        assertEquals(inexistente.texto("mensaje"), existente.texto("mensaje"));
        assertEquals(1, enviados().size(), "solo se envía al email registrado");

        String token = token(ultimoPara(email));
        Respuesta enlace = post("/api/auth/enlace", null, Map.of("token", token));
        assertEquals(200, enlace.estado());
        assertEquals("RECUPERACION", enlace.texto("tipo"));
        assertEquals(email, enlace.texto("email"));

        // La contraseña tiene que cumplir los requisitos
        assertEquals(400, post("/api/auth/restablecer", null, Map.of("token", token, "password", "corta")).estado());
        // Criterio 7: se actualiza la contraseña y se puede ingresar con la nueva
        assertEquals(200, post("/api/auth/restablecer", null, Map.of("token", token, "password", "Nueva1234")).estado());
        assertNotNull(ingresar(email, "Nueva1234"));
        assertEquals(401, post("/api/auth/login", null, Map.of("email", email, "password", "Prueba1234")).estado());
        // El enlace sirve una sola vez
        assertEquals(400, post("/api/auth/restablecer", null, Map.of("token", token, "password", "Otra12345")).estado());
        assertEquals(400, post("/api/auth/enlace", null, Map.of("token", "inventado")).estado());
    }

    @Test
    void usuarioNuevoSinContrasenaRecibeInvitacion() throws Exception {
        String admin = registrarEmpresa("Empresa Invita", cuit(3075000001L), "invita-" + System.nanoTime() + "@test.com");
        String email = "nuevo-" + System.nanoTime() + "@test.com";
        Map<String, Object> usuario = new HashMap<>(Map.of("nombre", "Usuario Invitado", "email", email, "rol", "ENCARGADO_PRODUCCION"));
        Respuesta alta = post("/api/usuarios", admin, usuario);
        assertTrue(alta.estado() == 200 || alta.estado() == 201, alta.cuerpo().toString());

        Correo invitacion = ultimoPara(email);
        assertTrue(invitacion.asunto().contains("invitaron"));
        assertTrue(invitacion.parrafos().get(0).contains("Empresa Invita"));
        String token = token(invitacion);
        assertEquals("INVITACION", post("/api/auth/enlace", null, Map.of("token", token)).texto("tipo"));
        assertEquals(200, post("/api/auth/restablecer", null, Map.of("token", token, "password", "Propia1234")).estado());
        assertNotNull(ingresar(email, "Propia1234"));

        // Con contraseña inicial se avisa que se creó la cuenta, sin enlace ni contraseña en el email
        String otro = "conclave-" + System.nanoTime() + "@test.com";
        usuario.put("email", otro);
        usuario.put("passwordInicial", "Inicial1234");
        post("/api/usuarios", admin, usuario);
        Correo aviso = ultimoPara(otro);
        assertTrue(aviso.boton().url().endsWith("/ingresar"));
        assertTrue(aviso.parrafos().stream().noneMatch(p -> p.contains("Inicial1234")));
    }

    @Test
    void asesorNuevoRecibeInvitacionYAvisoAlCompartirAcceso() throws Exception {
        String sistema = ingresarDemo("admin@demo.com");
        String email = "asesor-" + System.nanoTime() + "@test.com";
        Respuesta alta = post("/api/admin/asesores", sistema, Map.of("nombre", "Asesora Invitada", "email", email,
                "organismo", "INTI Mendoza", "especialidad", "Bromatología"));
        assertTrue(alta.estado() == 200 || alta.estado() == 201, alta.cuerpo().toString());
        String token = token(ultimoPara(email));
        assertEquals(200, post("/api/auth/restablecer", null, Map.of("token", token, "password", "Asesora1234")).estado());

        String admin = registrarEmpresa("Empresa Comparte", cuit(3076000001L), "comparte-" + System.nanoTime() + "@test.com");
        Map<String, Object> acceso = new HashMap<>();
        acceso.put("asesorId", alta.cuerpo().path("id").asLong());
        acceso.put("categoriaId", null);
        acceso.put("vigencia", LocalDate.now().plusMonths(3).toString());
        acceso.put("incluyeGastos", true);
        Respuesta r = post("/api/asesoramiento/accesos", admin, acceso);
        assertTrue(r.estado() == 200 || r.estado() == 201, r.cuerpo().toString());
        Correo aviso = ultimoPara(email);
        assertTrue(aviso.asunto().startsWith("Empresa Comparte"));
        assertTrue(aviso.boton().url().contains("/asesor/empresas/"));
    }

    @Test
    void resumenDiarioDeAlertasSoloParaQuienLoActivo() throws Exception {
        String email = "resumen-" + System.nanoTime() + "@test.com";
        String admin = registrarEmpresa("Empresa Resumen", cuit(3077000001L), email);
        long empresaId = get("/api/auth/yo", admin).cuerpo().path("empresaId").asLong();
        alertas.save(new Alerta(empresaId, TipoAlerta.MARGEN, "prueba-resumen", "El margen de Producto X bajó a 12 %", null, null, "/app/productos"));
        clearInvocations(correo); // descarta el email de bienvenida

        // Sin activar la opción no recibe nada
        resumen.enviar(LocalDateTime.now().minusDays(1));
        assertNull(ultimoParaONull(email));

        assertTrue(put("/api/perfil/resumen-alertas", admin, Map.of("activo", true)).cuerpo().path("resumenAlertas").asBoolean());
        resumen.enviar(LocalDateTime.now().minusDays(1));
        Correo c = ultimoPara(email);
        assertTrue(c.asunto().contains("(1)"));
        assertTrue(c.parrafos().get(1).contains("Producto X"));

        // Solo el administrador de empresa puede activarlo
        assertEquals(403, put("/api/perfil/resumen-alertas", ingresarDemo("jorge@demo.com"), Map.of("activo", true)).estado());
    }

    // ---------- Ayudas ----------

    private List<Correo> enviados() {
        ArgumentCaptor<Correo> captor = ArgumentCaptor.forClass(Correo.class);
        try {
            verify(correo, atLeastOnce()).enviar(captor.capture());
        } catch (AssertionError e) {
            return List.of();
        }
        return captor.getAllValues();
    }

    private Correo ultimoParaONull(String email) {
        List<Correo> lista = enviados().stream().filter(c -> c.para().equals(email)).toList();
        return lista.isEmpty() ? null : lista.get(lista.size() - 1);
    }

    private Correo ultimoPara(String email) {
        Correo c = ultimoParaONull(email);
        assertNotNull(c, "no se envió ningún email a " + email);
        return c;
    }

    private static String token(Correo c) {
        assertNotNull(c.boton(), "el email no tiene enlace");
        String url = c.boton().url();
        assertTrue(url.contains("/restablecer?token="), url);
        return url.substring(url.indexOf("token=") + 6);
    }
}
