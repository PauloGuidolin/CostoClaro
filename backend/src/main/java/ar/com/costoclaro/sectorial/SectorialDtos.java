package ar.com.costoclaro.sectorial;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Historias #30 (indicadores sectoriales) y #31 (comparativa con el rubro). Los porcentajes van de 0 a 100. */
public final class SectorialDtos {

    private SectorialDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    // ---------- Catálogo de tipos de producto ----------

    public record ProductoTipoDto(Long id, String nombre, String rubro, boolean activo, long productos) {
    }

    public record GuardarProductoTipo(
            @NotBlank(message = OBLIGATORIO) @Size(max = 80, message = "Máximo 80 caracteres") String nombre,
            @Size(max = 80) String rubro) {
    }

    // ---------- Indicadores sectoriales (#30) ----------

    public record Composicion(BigDecimal materiaPrima, BigDecimal manoObra, BigDecimal energia, BigDecimal envase,
                              BigDecimal indirectos) {
    }

    /** Criterio 4: {@code valor} es {@code null} si el rubro tiene menos empresas que el mínimo. */
    public record EnergiaRubro(String rubro, int empresas, BigDecimal valor) {
    }

    /** Criterio 6. {@code oportunidad}: Alta, Media o Baja según el rango entre empresas. */
    public record FilaDispersion(String tipo, int empresas, BigDecimal promedio, BigDecimal minimo, BigDecimal maximo,
                                 String oportunidad) {
    }

    /** Si {@code suficiente} es falso, los indicadores del rubro vienen en {@code null} (criterio 2). */
    public record Indicadores(String rubro, String periodo, String periodoTexto, int minimo, boolean suficiente, int empresas,
                              int productos, BigDecimal mermaPromedio, BigDecimal pesoEnergia, BigDecimal energiaPorKg,
                              List<EnergiaRubro> energiaRubros, Composicion composicion, List<FilaDispersion> dispersion,
                              int tiposSinDatos, List<String> notas, LocalDateTime fechaCalculo) {
    }

    public record PeriodoOpcion(String valor, String texto) {
    }

    public record Filtros(List<String> rubros, List<PeriodoOpcion> periodos) {
    }

    // ---------- Comparativa (#31) ----------

    public enum Posicion { MEJOR, PROMEDIO, PEOR, SIN_DATOS }

    /**
     * Una fila de la comparativa. {@code pesos} = el valor es $ (si no, %). {@code p25}/{@code p75}: percentiles del rubro
     * (criterio 5). {@code interpretacion}: estimación del criterio 4, solo cuando la empresa está peor que el promedio.
     */
    public record FilaComparativa(String clave, String indicador, boolean pesos, boolean mayorEsMejor, BigDecimal miValor,
                                  BigDecimal promedio, BigDecimal p25, BigDecimal p75, int empresas, Posicion posicion,
                                  String interpretacion, String tema) {
    }

    public record Comparativa(boolean participa, String rubro, int empresas, int minimo, boolean suficiente, String periodoTexto,
                              List<FilaComparativa> filas, int productosSinTipo, List<String> notas) {
    }

    // ---------- Solicitudes de asistencia (#31, criterio 6) ----------

    public record NuevaSolicitud(
            @NotBlank(message = OBLIGATORIO) @Size(max = 150, message = "Máximo 150 caracteres") String tema,
            @NotBlank(message = OBLIGATORIO) @Size(max = 2000, message = "Máximo 2000 caracteres") String mensaje) {
    }

    public record SolicitudDto(Long id, Long empresaId, String empresa, String rubro, String localidad, String contacto, String email,
                               String telefono, String tema, String mensaje, SolicitudAsistencia.Estado estado, LocalDateTime fecha,
                               String asesor, LocalDateTime fechaAtencion) {
    }
}
