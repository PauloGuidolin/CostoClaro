package ar.com.costoclaro.usuario;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class UsuarioDtos {

    private UsuarioDtos() {
    }

    /** Regla de contraseña: mínimo 8 caracteres, al menos una letra y un número. */
    public static final String REGEX_PASSWORD = "^(?=.*[A-Za-z])(?=.*\\d).{8,}$";
    public static final String MSJ_PASSWORD = "La contraseña debe tener al menos 8 caracteres, una letra y un número";

    public record UsuarioDto(Long id, String nombre, String email, String telefono, Rol rol, String rolDescripcion,
                             boolean activo, Long empresaId, String empresaNombre, boolean resumenAlertas) {

        public static UsuarioDto de(Usuario u) {
            return new UsuarioDto(u.getId(), u.getNombre(), u.getEmail(), u.getTelefono(), u.getRol(),
                    u.getRol().getDescripcion(), u.isActivo(),
                    u.getEmpresa() != null ? u.getEmpresa().getId() : null,
                    u.getEmpresa() != null ? u.getEmpresa().getRazonSocial() : u.getOrganismo(), u.isResumenAlertas());
        }
    }

    public record CrearUsuario(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 120) String nombre,
            @NotBlank(message = "Este campo es obligatorio") @Email(message = "El email no es válido") String email,
            @NotNull(message = "Este campo es obligatorio") Rol rol,
            String telefono,
            // Opcional: sin contraseña inicial, el usuario recibe un email para crear la suya
            @Pattern(regexp = REGEX_PASSWORD, message = MSJ_PASSWORD) String passwordInicial) {
    }

    public record EditarUsuario(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 120) String nombre,
            @NotBlank(message = "Este campo es obligatorio") @Email(message = "El email no es válido") String email,
            @NotNull(message = "Este campo es obligatorio") Rol rol,
            String telefono) {
    }

    public record CambiarEstado(boolean activo) {
    }

    public record EditarPerfil(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 120) String nombre,
            @NotBlank(message = "Este campo es obligatorio") @Email(message = "El email no es válido") String email,
            String telefono) {
    }

    /** Historia #26, criterio 7. */
    public record ResumenAlertas(boolean activo) {
    }

    public record CambiarPassword(
            @NotBlank(message = "Este campo es obligatorio") String actual,
            @NotBlank(message = "Este campo es obligatorio") @Pattern(regexp = REGEX_PASSWORD, message = MSJ_PASSWORD) String nueva) {
    }
}
