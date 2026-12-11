package ar.com.costoclaro.auth;

import ar.com.costoclaro.usuario.UsuarioDtos;
import ar.com.costoclaro.usuario.UsuarioDtos.UsuarioDto;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record Registro(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 150) String razonSocial,
            @NotBlank(message = "Este campo es obligatorio") String cuit,
            @NotBlank(message = "Este campo es obligatorio") String rubro,
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 100) String localidad,
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 120) String nombre,
            String telefono,
            @NotBlank(message = "Este campo es obligatorio") @Email(message = "El email no es válido") String email,
            @NotBlank(message = "Este campo es obligatorio")
            @Pattern(regexp = UsuarioDtos.REGEX_PASSWORD, message = UsuarioDtos.MSJ_PASSWORD) String password,
            @AssertTrue(message = "Tenés que aceptar los términos y condiciones") boolean aceptaTerminos) {
    }

    public record Login(
            @NotBlank(message = "Este campo es obligatorio") String email,
            @NotBlank(message = "Este campo es obligatorio") String password,
            boolean recordarme) {
    }

    public record RespuestaSesion(String token, UsuarioDto usuario) {
    }

    /** Historia #3, criterio 6. */
    public record PedidoRecuperacion(
            @NotBlank(message = "Este campo es obligatorio") @Email(message = "El email no es válido") String email) {
    }

    public record Enlace(@NotBlank(message = "El enlace no es válido") String token) {
    }

    /** Historia #3, criterio 7 (también para crear la contraseña desde una invitación). */
    public record NuevaPassword(
            @NotBlank(message = "El enlace no es válido") String token,
            @NotBlank(message = "Este campo es obligatorio")
            @Pattern(regexp = UsuarioDtos.REGEX_PASSWORD, message = UsuarioDtos.MSJ_PASSWORD) String password) {
    }
}
