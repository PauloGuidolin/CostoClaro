package ar.com.costoclaro.unidad;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class UnidadMedidaDtos {

    private UnidadMedidaDtos() {
    }

    public record UnidadDto(Long id, String nombre, String simbolo, Magnitud magnitud, String magnitudDescripcion,
                            String unidadBase, BigDecimal factor) {
        public static UnidadDto de(UnidadMedida u) {
            return new UnidadDto(u.getId(), u.getNombre(), u.getSimbolo(), u.getMagnitud(),
                    u.getMagnitud().getDescripcion(), u.getMagnitud().getSimboloBase(), u.getFactor().stripTrailingZeros());
        }
    }

    public record GuardarUnidad(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 60) String nombre,
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 10, message = "Máximo 10 caracteres") String simbolo,
            @NotNull(message = "Este campo es obligatorio") Magnitud magnitud,
            @NotNull(message = "Este campo es obligatorio")
            @DecimalMin(value = "0", inclusive = false, message = "Debe ser mayor a cero") BigDecimal factor) {
    }

    public record ResultadoConversion(BigDecimal cantidad, String de, BigDecimal resultado, String a) {
    }
}
