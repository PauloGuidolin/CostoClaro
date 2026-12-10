package ar.com.costoclaro.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import ar.com.costoclaro.comun.ApiException;

/** Acceso al usuario autenticado y a su empresa (aislamiento multiempresa). */
public final class SesionActual {

    private SesionActual() {
    }

    public static UsuarioAutenticado usuario() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UsuarioAutenticado u)) {
            throw ApiException.noAutorizado("Tu sesión expiró. Ingresá nuevamente.");
        }
        return u;
    }

    /** Id de la empresa del usuario. Toda consulta de datos de negocio se filtra por este valor. */
    public static Long empresaId() {
        Long id = usuario().empresaId();
        if (id == null) {
            throw ApiException.prohibido("Tu usuario no pertenece a ninguna empresa");
        }
        return id;
    }
}
