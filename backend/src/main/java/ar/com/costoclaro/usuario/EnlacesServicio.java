package ar.com.costoclaro.usuario;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.CorreoServicio;
import ar.com.costoclaro.comun.CorreoServicio.Boton;
import ar.com.costoclaro.comun.CorreoServicio.Correo;
import ar.com.costoclaro.usuario.TokenUsuario.Tipo;

/**
 * Enlaces de un solo uso enviados por email: recuperación de contraseña (historia #3, criterios 6 y 7) e invitación
 * para que un usuario o asesor nuevo cree su contraseña (historias #7 y #33).
 */
@Service
public class EnlacesServicio {

    public static final int MINUTOS_RECUPERACION = 30;
    public static final int DIAS_INVITACION = 7;
    private static final String ENLACE_INVALIDO = "El enlace venció o ya se usó. Pedí uno nuevo desde \"¿Olvidaste tu contraseña?\".";

    /** Datos que muestra la página del enlace antes de pedir la contraseña nueva. */
    public record DatosEnlace(Tipo tipo, String nombre, String email) {
    }

    private final SecureRandom azar = new SecureRandom();
    private final TokenUsuarioRepositorio tokens;
    private final UsuarioRepositorio usuarios;
    private final PasswordEncoder encoder;
    private final CorreoServicio correo;

    public EnlacesServicio(TokenUsuarioRepositorio tokens, UsuarioRepositorio usuarios, PasswordEncoder encoder,
                           CorreoServicio correo) {
        this.tokens = tokens;
        this.usuarios = usuarios;
        this.encoder = encoder;
        this.correo = correo;
    }

    /**
     * Criterio 6: si el email corresponde a un usuario activo se le envía el enlace; si no, no pasa nada. La respuesta al
     * cliente es siempre la misma, así no se puede averiguar qué emails están registrados.
     */
    @Transactional
    public void solicitarRecuperacion(String email) {
        usuarios.findByEmailIgnoreCase(email.trim()).filter(Usuario::isActivo).ifPresent(u -> {
            // Evita usar el formulario para inundar la casilla de alguien: como máximo un enlace por minuto
            if (tokens.existsByUsuarioIdAndTipoAndFechaAltaAfter(u.getId(), Tipo.RECUPERACION, LocalDateTime.now().minusMinutes(1))) {
                return;
            }
            String token = emitir(u, Tipo.RECUPERACION, LocalDateTime.now().plusMinutes(MINUTOS_RECUPERACION));
            correo.enviar(new Correo(u.getEmail(), "Recuperá tu contraseña de CostoClaro", "Hola, " + u.getNombre() + ":",
                    List.of("Recibimos un pedido para crear una contraseña nueva para tu cuenta de CostoClaro.",
                            "El enlace sirve una sola vez y vence en " + MINUTOS_RECUPERACION + " minutos."),
                    new Boton("Crear contraseña nueva", correo.enlace("/restablecer?token=" + token)),
                    "Si no lo pediste vos, ignorá este email: tu contraseña actual sigue funcionando."));
        });
    }

    /**
     * Invitación a un usuario o asesor recién creado sin contraseña inicial: recibe un enlace para crearla. Mientras no lo
     * use, la cuenta tiene una contraseña al azar que nadie conoce.
     */
    @Transactional
    public void invitar(Usuario u, String organizacion) {
        u.setPasswordHash(encoder.encode(UUID.randomUUID().toString()));
        String token = emitir(u, Tipo.INVITACION, LocalDateTime.now().plusDays(DIAS_INVITACION));
        correo.enviar(new Correo(u.getEmail(), "Te invitaron a CostoClaro", "Hola, " + u.getNombre() + ":",
                List.of("Te crearon una cuenta en CostoClaro" + (organizacion == null ? "" : " para " + organizacion)
                                + " con el rol " + u.getRol().getDescripcion() + ".",
                        "Para empezar, creá tu contraseña. El enlace vence en " + DIAS_INVITACION + " días."),
                new Boton("Crear mi contraseña", correo.enlace("/restablecer?token=" + token)),
                "Tu usuario para ingresar es " + u.getEmail() + "."));
    }

    /** Aviso de cuenta creada cuando el administrador le definió una contraseña inicial (no se incluye en el email). */
    public void avisarCuentaCreada(Usuario u, String organizacion) {
        correo.enviar(new Correo(u.getEmail(), "Tu cuenta de CostoClaro", "Hola, " + u.getNombre() + ":",
                List.of("Te crearon una cuenta en CostoClaro" + (organizacion == null ? "" : " para " + organizacion)
                                + " con el rol " + u.getRol().getDescripcion() + ".",
                        "Tu usuario es " + u.getEmail() + ". La contraseña inicial te la pasa quien creó la cuenta; "
                                + "te recomendamos cambiarla desde \"Mi perfil\" al ingresar."),
                new Boton("Ingresar a CostoClaro", correo.enlace("/ingresar")), null));
    }

    @Transactional(readOnly = true)
    public DatosEnlace consultar(String token) {
        TokenUsuario t = vigente(token);
        return new DatosEnlace(t.getTipo(), t.getUsuario().getNombre(), t.getUsuario().getEmail());
    }

    /** Criterio 7: guarda la contraseña nueva, invalida el enlace, desbloquea la cuenta y cierra las sesiones abiertas. */
    @Transactional
    public void restablecer(String token, String password) {
        TokenUsuario t = vigente(token);
        Usuario u = t.getUsuario();
        u.setPasswordHash(encoder.encode(password));
        u.registrarIngresoExitoso();
        u.cerrarSesiones(); // si alguien tenía la sesión abierta con la contraseña anterior, se corta
        t.usar();
        // Cualquier otro enlace pendiente de la cuenta deja de servir
        tokens.anular(u.getId(), Tipo.RECUPERACION, LocalDateTime.now());
        tokens.anular(u.getId(), Tipo.INVITACION, LocalDateTime.now());
    }

    private String emitir(Usuario u, Tipo tipo, LocalDateTime vence) {
        tokens.anular(u.getId(), tipo, LocalDateTime.now());
        byte[] bytes = new byte[32];
        azar.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.save(new TokenUsuario(u, hash(token), tipo, vence));
        return token;
    }

    private TokenUsuario vigente(String token) {
        if (token == null || token.isBlank()) throw ApiException.invalido(ENLACE_INVALIDO);
        return tokens.findByTokenHash(hash(token)).filter(TokenUsuario::vigente)
                .filter(t -> t.getUsuario().isActivo())
                .orElseThrow(() -> ApiException.invalido(ENLACE_INVALIDO));
    }

    private static String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
