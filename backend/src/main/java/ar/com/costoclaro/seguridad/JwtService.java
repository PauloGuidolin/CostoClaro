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
                .id(java.util.UUID.randomUUID().toString())
                .subject(String.valueOf(u.getId()))
                .claim("email", u.getEmail())
                .claim("nombre", u.getNombre())
                .claim("rol", u.getRol().name())
                .claim("empresaId", u.getEmpresa() != null ? u.getEmpresa().getId() : null)
                .claim("sv", u.getVersionSesion())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(duracion)))
                .signWith(clave)
                .compact();
    }

    /** Token válido con su identificador, su emisión, su vencimiento y la versión de sesión con la que se emitió. */
    public record TokenValido(UsuarioAutenticado usuario, String jti, Instant emitido, Instant vence, int versionSesion) {
    }

    /** Devuelve el usuario del token, o null si el token es inválido o expiró. */
    public UsuarioAutenticado validar(String token) {
        TokenValido t = leer(token);
        return t == null ? null : t.usuario();
    }

    /** Lee y verifica el token. Devuelve null si la firma no es válida o si expiró. */
    public TokenValido leer(String token) {
        try {
            Claims c = Jwts.parser().verifyWith(clave).build().parseSignedClaims(token).getPayload();
            Number empresaId = c.get("empresaId", Number.class);
            UsuarioAutenticado u = new UsuarioAutenticado(
                    Long.valueOf(c.getSubject()),
                    empresaId != null ? empresaId.longValue() : null,
                    c.get("email", String.class),
                    c.get("nombre", String.class),
                    Rol.valueOf(c.get("rol", String.class)));
            Number version = c.get("sv", Number.class);
            return new TokenValido(u, c.getId(), c.getIssuedAt().toInstant(), c.getExpiration().toInstant(),
                    version == null ? 0 : version.intValue());
        } catch (JwtException | IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }
}
