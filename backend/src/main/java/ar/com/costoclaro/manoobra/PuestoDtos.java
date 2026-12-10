package ar.com.costoclaro.manoobra;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class PuestoDtos {

    private PuestoDtos() {
    }

    /**
     * Fila de la tabla de puestos. Si {@code verSueldos} es false (encargado de producción, historia #13 criterio 6)
     * el sueldo, las cargas y las horas viajan en null.
     */
    public record PuestoDto(Long id, String nombre, boolean costoDirecto, BigDecimal sueldoBruto,
                            BigDecimal cargasSociales, BigDecimal horasMensuales, BigDecimal costoHora) {
        public static PuestoDto de(Puesto p, boolean verSueldos) {
            return new PuestoDto(p.getId(), p.getNombre(), p.isCostoDirecto(),
                    verSueldos ? p.getSueldoBruto() : null,
                    verSueldos ? p.getCargasSociales() : null,
                    verSueldos ? p.getHorasMensuales() : null,
                    p.getCostoHora());
        }
    }

    /** Si {@code costoDirecto} es true solo se usa {@code costoHora}; si no, sueldo, cargas y horas (validados en el servicio). */
    public record GuardarPuesto(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 100) String nombre,
            boolean costoDirecto,
            @DecimalMin(value = "0", message = "No puede ser negativo") BigDecimal sueldoBruto,
            @DecimalMin(value = "0", message = "No puede ser negativo")
            @DecimalMax(value = "200", message = "Debe ser como máximo 200 %") BigDecimal cargasSociales,
            @DecimalMin(value = "0", inclusive = false, message = "Las horas deben ser mayores a cero") BigDecimal horasMensuales,
            @DecimalMin(value = "0", inclusive = false, message = "Debe ser mayor a cero") BigDecimal costoHora) {
    }
}
