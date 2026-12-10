package ar.com.costoclaro.simulador;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Historia #25: simulador de escenarios. */
public final class SimuladorDtos {

    private SimuladorDtos() {
    }

    private static final String OBLIGATORIO = "Este campo es obligatorio";

    /** Criterio 1: qué se puede modificar. */
    public enum TipoVariable { INSUMO, CATEGORIA_INSUMO, PUESTO, ENERGIA_ELECTRICA, GAS, GASTOS_FIJOS }

    /** Criterio 2: el cambio como porcentaje o como nuevo valor. */
    public enum TipoCambio { PORCENTAJE, VALOR }

    /**
     * Una variable del escenario. {@code id} es el insumo, envase o puesto; {@code categoria}, la categoría de insumos.
     * Con VALOR, el nuevo valor es: precio por unidad de uso (insumos y envases), costo hora (puestos), $/kWh, $/m³ o total
     * mensual de gastos fijos.
     */
    public record Variable(@NotNull(message = OBLIGATORIO) TipoVariable tipo, Long id, String categoria,
                           @NotNull(message = OBLIGATORIO) TipoCambio cambio, @NotNull(message = OBLIGATORIO) BigDecimal valor) {
    }

    public record Simular(@NotEmpty(message = "Agregá al menos una variable") @Valid List<Variable> variables) {
    }

    public record GuardarEscenario(@NotBlank(message = OBLIGATORIO) @Size(max = 100, message = "Máximo 100 caracteres") String nombre,
                                   @NotEmpty(message = "Agregá al menos una variable") @Valid List<Variable> variables) {
    }

    /** Cómo queda cada variable: valor real y simulado. */
    public record VariableResuelta(String descripcion, String unidad, BigDecimal valorActual, BigDecimal valorSimulado) {
    }

    /** Criterios 3 y 4: costo y margen actuales y simulados, y el precio necesario para mantener el margen. */
    public record FilaResultado(Long productoId, String producto, String presentacion, String categoria, BigDecimal precioVenta,
                                BigDecimal costoActual, BigDecimal costoSimulado, BigDecimal variacionCosto,
                                BigDecimal margenActual, BigDecimal margenSimulado, boolean bajoMinimo,
                                BigDecimal precioNecesario) {
    }

    public record Resultado(List<VariableResuelta> variables, List<FilaResultado> filas, int productosAfectados,
                            int productosBajoMinimo, BigDecimal margenMinimo, String resumen) {
    }

    // ---------- Opciones para armar las variables ----------

    public record OpcionInsumo(Long id, String nombre, String tipo, String categoria, String unidad, BigDecimal precioUnitario) {
    }

    public record OpcionPuesto(Long id, String nombre, BigDecimal costoHora) {
    }

    public record Opciones(List<OpcionInsumo> insumos, List<String> categorias, List<OpcionPuesto> puestos, BigDecimal precioKwh,
                           BigDecimal precioGas, BigDecimal gastosFijos) {
    }

    public record EscenarioDto(Long id, String nombre, List<Variable> variables, String usuario, LocalDateTime fecha) {
    }
}
