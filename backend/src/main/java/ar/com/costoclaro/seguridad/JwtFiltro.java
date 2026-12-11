package ar.com.costoclaro.seguridad;

import java.io.IOException;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import ar.com.costoclaro.usuario.UsuarioRepositorio;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Lee el encabezado "Authorization: Bearer ..." y autentica la petición. */
@Component
public class JwtFiltro extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepositorio usuarios;
    private final TokenRevocadoRepositorio revocados;

    public JwtFiltro(JwtService jwtService, UsuarioRepositorio usuarios, TokenRevocadoRepositorio revocados) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
        this.revocados = revocados;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String encabezado = request.getHeader("Authorization");
        if (encabezado != null && encabezado.startsWith("Bearer ")) {
            JwtService.TokenValido token = jwtService.leer(encabezado.substring(7));
            // Además de la firma y el vencimiento se verifica que el usuario no haya sido dado de baja ni su empresa
            // suspendida (la suspensión corta el acceso en el momento), que la sesión no se haya cerrado (historia #4,
            // criterio 5) y que el token no sea anterior a un cambio de contraseña (historia #5, criterio 5).
            UsuarioAutenticado usuario = token == null ? null : token.usuario();
            if (usuario != null
                    && (token.jti() == null || !revocados.existsById(token.jti()))
                    && usuarios.estaHabilitado(usuario.id(), token.versionSesion())) {
                var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol().name()));
                var auth = new UsernamePasswordAuthenticationToken(usuario, null, autoridades);
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(request, response);
    }
}
