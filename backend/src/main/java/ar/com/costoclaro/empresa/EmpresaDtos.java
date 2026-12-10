package ar.com.costoclaro.empresa;

import java.math.BigDecimal;

import ar.com.costoclaro.empresa.ParametrosCosteo.CriterioProrrateo;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class EmpresaDtos {

    private EmpresaDtos() {
    }

    public record EmpresaDto(Long id, String razonSocial, String cuit, String rubro, String condicionIva,
                             String domicilio, String localidad, boolean participaIndicadores, boolean tieneLogo) {
        public static EmpresaDto de(Empresa e) {
            return new EmpresaDto(e.getId(), e.getRazonSocial(), e.getCuit(), e.getRubro(), e.getCondicionIva(),
                    e.getDomicilio(), e.getLocalidad(), e.isParticipaIndicadores(), e.getLogoTipo() != null);
        }
    }

    /** El CUIT no se puede modificar (historia #6). */
    public record EditarEmpresa(
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 150) String razonSocial,
            @NotBlank(message = "Este campo es obligatorio") String rubro,
            @NotBlank(message = "Este campo es obligatorio") String condicionIva,
            @Size(max = 200) String domicilio,
            @NotBlank(message = "Este campo es obligatorio") @Size(max = 100) String localidad,
            boolean participaIndicadores) {
    }

    public record ParametrosDto(
            @NotNull @DecimalMin(value = "0", message = "No puede ser negativo") BigDecimal precioKwh,
            @NotNull @DecimalMin(value = "0", message = "No puede ser negativo") BigDecimal precioM3Gas,
            @NotNull @DecimalMin(value = "0") @DecimalMax(value = "100") BigDecimal ivaDefecto,
            @NotNull @DecimalMin(value = "0") @DecimalMax(value = "99", message = "Debe ser menor a 100") BigDecimal margenMinimo,
            @NotNull @DecimalMin(value = "1", message = "Debe ser mayor a cero") BigDecimal horasMoMes,
            @Min(value = 1, message = "Debe ser al menos 1 día") int diasDesactualizado,
            @NotNull CriterioProrrateo criterioProrrateo) {

        public static ParametrosDto de(ParametrosCosteo p) {
            return new ParametrosDto(p.getPrecioKwh(), p.getPrecioM3Gas(), p.getIvaDefecto(), p.getMargenMinimo(),
                    p.getHorasMoMes(), p.getDiasDesactualizado(), p.getCriterioProrrateo());
        }
    }

    /** Imagen del logo con su tipo de contenido (image/png o image/jpeg). */
    public record Logo(byte[] datos, String tipo) {
    }
}
