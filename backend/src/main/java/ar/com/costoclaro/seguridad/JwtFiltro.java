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

    public JwtFiltro(JwtService jwtService, UsuarioRepositorio usuarios) {
        this.jwtService = jwtService;
        this.usuarios = usuarios;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String encabezado = request.getHeader("Authorization");
        if (encabezado != null && encabezado.startsWith("Bearer ")) {
            UsuarioAutenticado usuario = jwtService.validar(encabezado.substring(7));
            // Un token sigue siendo válido hasta que vence: además se verifica que el usuario no haya sido dado de baja
            // ni su empresa suspendida, así la suspensión corta el acceso en el momento.
            if (usuario != null && usuarios.estaHabilitado(usuario.id())) {
                var autoridades = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol().name()));
                var auth = new UsernamePasswordAuthenticationToken(usuario, null, autoridades);
                SecurityContextHolder.getContext().setAuthentication(auth);
            }
        }
        chain.doFilter(request, response);
    }
}
