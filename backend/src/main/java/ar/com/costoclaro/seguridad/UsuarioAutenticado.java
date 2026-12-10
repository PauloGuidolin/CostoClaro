package ar.com.costoclaro.seguridad;

import ar.com.costoclaro.usuario.Rol;

/** Datos del usuario que viajan dentro del token JWT y quedan disponibles en cada petición. */
public record UsuarioAutenticado(Long id, Long empresaId, String email, String nombre, Rol rol) {
}
