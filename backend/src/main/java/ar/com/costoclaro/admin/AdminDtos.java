package ar.com.costoclaro.admin;

import java.time.LocalDateTime;

import ar.com.costoclaro.usuario.UsuarioDtos;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Historia #33: administración del sistema. Nunca incluye costos, recetas ni precios de las empresas (criterio 3). */
public final class AdminDtos {

    private AdminDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    public record Resumen(long empresasActivas, long empresasSuspendidas, long usuarios, long asesores, long altasDelMes) {
    }

    public record EmpresaFila(Long id, String razonSocial, String cuit, String rubro, String localidad, long usuarios,
                              LocalDateTime fechaAlta, boolean activa) {
    }

    public record AsesorDto(Long id, String nombre, String email, String organismo, String especialidad, boolean activo,
                            LocalDateTime fechaAlta) {
    }

    /**
     * Criterio 4. Hasta que se configure el envío de emails, el administrador define una contraseña inicial (igual que en
     * el alta de usuarios de una empresa).
     */
    public record GuardarAsesor(
            @NotBlank(message = OBLIGATORIO) @Size(max = 120, message = "Máximo 120 caracteres") String nombre,
            @NotBlank(message = OBLIGATORIO) @Email(message = "El email no es válido") String email,
            @NotBlank(message = OBLIGATORIO) @Size(max = 120, message = "Máximo 120 caracteres") String organismo,
            @Size(max = 100, message = "Máximo 100 caracteres") String especialidad,
            @Pattern(regexp = UsuarioDtos.REGEX_PASSWORD, message = UsuarioDtos.MSJ_PASSWORD) String passwordInicial) {
    }

    public record RubroDto(Long id, String nombre, boolean activo, long empresas) {
    }

    public record GuardarRubro(@NotBlank(message = OBLIGATORIO) @Size(max = 80, message = "Máximo 80 caracteres") String nombre) {
    }
}
