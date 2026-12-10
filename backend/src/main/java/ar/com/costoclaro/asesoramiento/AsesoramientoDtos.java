package ar.com.costoclaro.asesoramiento;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Historias #28 y #29: accesos de asesores y observaciones. */
public final class AsesoramientoDtos {

    private AsesoramientoDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    /** Asesor habilitado que la empresa puede elegir (criterio 1 de #28). */
    public record AsesorOpcion(Long id, String nombre, String organismo, String especialidad) {
    }

    /** {@code categoriaId} {@code null} = todos los productos. */
    public record CompartirAcceso(
            @NotNull(message = OBLIGATORIO) Long asesorId,
            Long categoriaId,
            @NotNull(message = OBLIGATORIO) LocalDate vigencia,
            boolean incluyeGastos) {
    }

    public record AccesoDto(Long id, Long asesorId, String asesor, String organismo, String alcance, Long categoriaId,
                            LocalDate vigencia, boolean incluyeGastos, AccesoAsesor.Estado estado, LocalDateTime fechaAlta) {
    }

    public record NuevaObservacion(
            Long productoId,
            @NotNull(message = OBLIGATORIO) Observacion.Tema tema,
            @NotBlank(message = OBLIGATORIO) @Size(max = 2000, message = "Máximo 2000 caracteres") String texto) {
    }

    public record ObservacionDto(Long id, Long empresaId, String empresa, String asesor, String organismo, Long productoId,
                                 String producto, Observacion.Tema tema, String temaDescripcion, String texto,
                                 Observacion.Estado estado, LocalDateTime fecha, LocalDateTime fechaAtencion) {
    }

    /** Fila de "Mis empresas" (criterio 1 de #29). */
    public record EmpresaAsesorada(Long empresaId, String razonSocial, String rubro, String localidad, int productos,
                                   int bajoMinimo, BigDecimal margenPromedio, LocalDate vigencia, String alcance,
                                   boolean incluyeGastos, long observacionesAbiertas) {
    }

    public record MisEmpresas(int empresas, int bajoMinimo, long observacionesAbiertas, List<EmpresaAsesorada> lista) {
    }

    /** Lo que el asesor puede ver de una empresa (encabezado de la consulta). */
    public record AccesoEmpresa(Long empresaId, String razonSocial, String rubro, String alcance, Long categoriaId,
                                LocalDate vigencia, boolean incluyeGastos) {
    }
}
