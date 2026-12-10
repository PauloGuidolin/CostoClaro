package ar.com.costoclaro.seguridad;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import ar.com.costoclaro.usuario.Rol;
import ar.com.costoclaro.usuario.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/** Genera y valida los tokens JWT de sesión. */
@Service
public class JwtService {

    private final SecretKey clave;
    private final long horasSesion;
    private final long diasRecordarme;

    public JwtService(@Value("${costoclaro.jwt.secreto}") String secreto,
                      @Value("${costoclaro.jwt.horas-sesion}") long horasSesion,
                      @Value("${costoclaro.jwt.dias-recordarme}") long diasRecordarme) {
        if (secreto.length() < 32) {
            throw new IllegalStateException("costoclaro.jwt.secreto debe tener al menos 32 caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(secreto.getBytes(StandardCharsets.UTF_8));
        this.horasSesion = horasSesion;
        this.diasRecordarme = diasRecordarme;
    }

    public String generar(Usuario u, boolean recordarme) {
        Instant ahora = Instant.now();
        Duration duracion = recordarme ? Duration.ofDays(diasRecordarme) : Duration.ofHours(horasSesion);
        return Jwts.builder()
                .subject(String.valueOf(u.getId()))
                .claim("email", u.getEmail())
                .claim("nombre", u.getNombre())
                .claim("rol", u.getRol().name())
                .claim("empresaId", u.getEmpresa() != null ? u.getEmpresa().getId() : null)
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave)
                .compact();
    }

    /** Devuelve el usuario del token, o null si el token es inválido o expiró. */
    public UsuarioAutenticado validar(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            Number empresaId = c.get("empresaId", Number.class);
            return new UsuarioAutenticado(
                    Long.valueOf(c.getSubject()),
                    empresaId != null ? empresaId.longValue() : null,
                    c.get("email", String.class),
                    c.get("nombre", String.class),
                    Rol.valueOf(c.get("rol", String.class)));
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }
}
