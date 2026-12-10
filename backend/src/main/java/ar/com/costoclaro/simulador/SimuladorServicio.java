package ar.com.costoclaro.simulador;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.comun.ExportadorExcel;
import ar.com.costoclaro.comun.Membrete;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.manoobra.Puesto;
import ar.com.costoclaro.manoobra.PuestoRepositorio;
import ar.com.costoclaro.producto.CosteoServicio;
import ar.com.costoclaro.producto.CosteoServicio.CostoSimulado;
import ar.com.costoclaro.producto.CosteoServicio.Supuestos;
import ar.com.costoclaro.simulador.SimuladorDtos.EscenarioDto;
import ar.com.costoclaro.simulador.SimuladorDtos.FilaResultado;
import ar.com.costoclaro.simulador.SimuladorDtos.GuardarEscenario;
import ar.com.costoclaro.simulador.SimuladorDtos.OpcionInsumo;
import ar.com.costoclaro.simulador.SimuladorDtos.OpcionPuesto;
import ar.com.costoclaro.simulador.SimuladorDtos.Opciones;
import ar.com.costoclaro.simulador.SimuladorDtos.Resultado;
import ar.com.costoclaro.simulador.SimuladorDtos.TipoCambio;
import ar.com.costoclaro.simulador.SimuladorDtos.Variable;
import ar.com.costoclaro.simulador.SimuladorDtos.VariableResuelta;
import ar.com.costoclaro.usuario.UsuarioRepositorio;

/**
 * Historia #25: simula cambios de precios de insumos, costo hora, energía o gastos fijos y muestra su impacto en cada
 * producto, sin modificar ningún dato real (criterio 5). Usa el mismo motor que los costos reales ({@link CosteoServicio}).
 */
@Service
public class SimuladorServicio {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final CosteoServicio costeo;
    private final InsumoRepositorio insumos;
    private final PuestoRepositorio puestos;
    private final ParametrosCosteoRepositorio parametros;
    private final EscenarioRepositorio escenarios;
    private final UsuarioRepositorio usuarios;
    private final ObjectMapper json;

    public SimuladorServicio(CosteoServicio costeo, InsumoRepositorio insumos, PuestoRepositorio puestos,
                             ParametrosCosteoRepositorio parametros, EscenarioRepositorio escenarios, UsuarioRepositorio usuarios,
                             ObjectMapper json) {
        this.costeo = costeo;
        this.insumos = insumos;
        this.puestos = puestos;
        this.parametros = parametros;
        this.escenarios = escenarios;
        this.usuarios = usuarios;
        this.json = json;
    }

    @Transactional(readOnly = true)
    public Opciones opciones(Long empresaId) {
        List<OpcionInsumo> lista = new ArrayList<>();
        for (TipoInsumo tipo : TipoInsumo.values()) {
            for (Insumo i : insumos.listarActivos(empresaId, tipo)) {
                lista.add(new OpcionInsumo(i.getId(), i.getNombre(), tipo.name(), i.getCategoria(), i.getUnidad().getSimbolo(),
                        i.getPrecioUnitario()));
            }
        }
        ParametrosCosteo par = parametros.findByEmpresaId(empresaId).orElse(null);
        return new Opciones(lista, insumos.categorias(empresaId, TipoInsumo.INSUMO),
                puestos.findByEmpresaIdAndActivoTrueOrderByNombre(empresaId).stream()
                        .map(p -> new OpcionPuesto(p.getId(), p.getNombre(), p.getCostoHora())).toList(),
                par != null ? par.getPrecioKwh() : BigDecimal.ZERO, par != null ? par.getPrecioM3Gas() : BigDecimal.ZERO,
                costeo.gastosFijosVigentes(empresaId));
    }

    /** Criterio 3: costo y margen actuales y simulados de cada producto afectado. */
    @Transactional(readOnly = true)
    public Resultado simular(Long empresaId, List<Variable> variables) {
        List<VariableResuelta> resueltas = new ArrayList<>();
        Supuestos sup = supuestos(empresaId, variables, resueltas);
        BigDecimal minimo = parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getMargenMinimo).orElse(new BigDecimal("20"));

        List<FilaResultado> filas = new ArrayList<>();
        for (CostoSimulado c : costeo.simular(empresaId, sup)) {
            if (c.costoActual() == null || c.costoSimulado() == null || c.costoActual().compareTo(c.costoSimulado()) == 0) continue;
            BigDecimal variacion = c.costoActual().signum() == 0 ? null
                    : c.costoSimulado().subtract(c.costoActual()).multiply(CIEN).divide(c.costoActual(), 2, RoundingMode.HALF_UP);
            BigDecimal margenActual = null, margenSimulado = null, necesario = null;
            if (c.precioVenta() != null) {
                margenActual = CalculadoraCostos.margenReal(c.precioVenta(), c.costoActual());
                margenSimulado = CalculadoraCostos.margenReal(c.precioVenta(), c.costoSimulado());
                // Criterio 4: precio para conservar el margen actual
                if (margenSimulado.compareTo(margenActual) < 0 && margenActual.compareTo(new BigDecimal("99")) < 0) {
                    necesario = CalculadoraCostos.precioSugerido(c.costoSimulado(), margenActual.max(BigDecimal.ZERO));
                }
            }
            String nombre = c.producto();
            filas.add(new FilaResultado(c.productoId(), nombre, c.presentacion(), c.categoria(), c.precioVenta(), c.costoActual(),
                    c.costoSimulado(), variacion, margenActual, margenSimulado,
                    margenSimulado != null && margenSimulado.compareTo(minimo) < 0, necesario));
        }
        filas.sort(Comparator.comparing((FilaResultado f) -> f.variacionCosto() == null ? BigDecimal.ZERO : f.variacionCosto()).reversed());
        long productos = filas.stream().map(FilaResultado::productoId).distinct().count();
        int bajo = (int) filas.stream().filter(FilaResultado::bajoMinimo).map(FilaResultado::productoId).distinct().count();
        return new Resultado(resueltas, filas, (int) productos, bajo, minimo, resumen(filas, bajo));
    }

    private static String resumen(List<FilaResultado> filas, int bajo) {
        if (filas.isEmpty()) return "Ningún producto usa lo que cambiaste: los costos no se modifican.";
        StringBuilder sb = new StringBuilder();
        sb.append(bajo == 0 ? "Ningún producto quedaría por debajo del margen mínimo."
                : bajo == 1 ? "1 producto quedaría por debajo del margen mínimo."
                : bajo + " productos quedarían por debajo del margen mínimo.");
        filas.stream().filter(f -> f.precioNecesario() != null).findFirst().ifPresent(f -> sb.append(" Para mantener un ")
                .append(DocumentoPdf.porcentaje(f.margenActual())).append(" en ").append(f.producto())
                .append(", el precio debería subir a $ ").append(DocumentoPdf.pesos(f.precioNecesario())).append("."));
        return sb.toString();
    }

    /** Arma los valores simulados a partir de las variables; se aplican en orden (criterio 2). */
    private Supuestos supuestos(Long empresaId, List<Variable> variables, List<VariableResuelta> resueltas) {
        ParametrosCosteo par = parametros.findByEmpresaId(empresaId).orElse(null);
        Map<Long, BigDecimal> precios = new HashMap<>();
        Map<Long, BigDecimal> horas = new HashMap<>();
        BigDecimal kwh = null, gas = null, gastos = null;
        for (Variable v : variables) {
            switch (v.tipo()) {
                case INSUMO -> {
                    Insumo i = insumo(empresaId, v.id());
                    BigDecimal actual = precios.getOrDefault(i.getId(), i.getPrecioUnitario());
                    BigDecimal nuevo = aplicar(actual, v, 4);
                    precios.put(i.getId(), nuevo);
                    resueltas.add(new VariableResuelta(i.getNombre(), "$/" + i.getUnidad().getSimbolo(), i.getPrecioUnitario(), nuevo));
                }
                case CATEGORIA_INSUMO -> {
                    if (v.categoria() == null || v.categoria().isBlank()) throw ApiException.invalido("Elegí la categoría de insumos");
                    if (v.cambio() != TipoCambio.PORCENTAJE) throw ApiException.invalido("Para una categoría completa, indicá el cambio como porcentaje");
                    List<Insumo> lista = insumos.listarActivos(empresaId, TipoInsumo.INSUMO).stream()
                            .filter(i -> v.categoria().equalsIgnoreCase(i.getCategoria())).toList();
                    for (Insumo i : lista) {
                        precios.put(i.getId(), aplicar(precios.getOrDefault(i.getId(), i.getPrecioUnitario()), v, 4));
                    }
                    resueltas.add(new VariableResuelta("Categoría " + v.categoria() + " (" + lista.size() + " insumos)", "%", null, v.valor()));
                }
                case PUESTO -> {
                    Puesto p = puestos.findByIdAndEmpresaIdAndActivoTrue(v.id() == null ? -1L : v.id(), empresaId)
                            .orElseThrow(() -> ApiException.invalido("Elegí un puesto de mano de obra"));
                    BigDecimal nuevo = aplicar(horas.getOrDefault(p.getId(), p.getCostoHora()), v, 2);
                    horas.put(p.getId(), nuevo);
                    resueltas.add(new VariableResuelta("Costo hora " + p.getNombre(), "$/h", p.getCostoHora(), nuevo));
                }
                case ENERGIA_ELECTRICA -> {
                    BigDecimal base = par != null ? par.getPrecioKwh() : BigDecimal.ZERO;
                    kwh = aplicar(kwh != null ? kwh : base, v, 4);
                    resueltas.add(new VariableResuelta("Precio energía eléctrica", "$/kWh", base, kwh));
                }
                case GAS -> {
                    BigDecimal base = par != null ? par.getPrecioM3Gas() : BigDecimal.ZERO;
                    gas = aplicar(gas != null ? gas : base, v, 4);
                    resueltas.add(new VariableResuelta("Precio gas natural", "$/m³", base, gas));
                }
                case GASTOS_FIJOS -> {
                    BigDecimal base = costeo.gastosFijosVigentes(empresaId);
                    gastos = aplicar(gastos != null ? gastos : base, v, 2);
                    resueltas.add(new VariableResuelta("Gastos fijos mensuales", "$", base, gastos));
                }
                default -> throw ApiException.invalido("Variable no válida");
            }
        }
        return new Supuestos(precios, horas, kwh, gas, gastos, new HashMap<>());
    }

    private static BigDecimal aplicar(BigDecimal base, Variable v, int escala) {
        if (v.cambio() == TipoCambio.PORCENTAJE) {
            if (v.valor().compareTo(new BigDecimal("-100")) <= 0) {
                throw ApiException.invalido("Una baja no puede ser del 100 % o más");
            }
            return base.multiply(BigDecimal.ONE.add(v.valor().divide(CIEN))).setScale(escala, RoundingMode.HALF_UP);
        }
        if (v.valor().signum() < 0) throw ApiException.invalido("El nuevo valor no puede ser negativo");
        return v.valor().setScale(escala, RoundingMode.HALF_UP);
    }

    private Insumo insumo(Long empresaId, Long id) {
        if (id == null) throw ApiException.invalido("Elegí el insumo o envase");
        return insumos.findByIdAndEmpresaIdAndTipo(id, empresaId, TipoInsumo.INSUMO)
                .or(() -> insumos.findByIdAndEmpresaIdAndTipo(id, empresaId, TipoInsumo.ENVASE))
                .filter(Insumo::isActivo)
                .orElseThrow(() -> ApiException.invalido("Uno de los insumos o envases no existe o fue dado de baja"));
    }

    // ---------- Exportar ----------

    @Transactional(readOnly = true)
    public byte[] excel(Long empresaId, Membrete membrete, List<Variable> variables) {
        Resultado r = simular(empresaId, variables);
        List<List<Object>> filas = new ArrayList<>();
        for (FilaResultado f : r.filas()) {
            filas.add(java.util.Arrays.asList(f.producto(), f.presentacion(), f.costoActual(), f.costoSimulado(), f.margenActual(),
                    f.margenSimulado(), f.precioVenta(), f.precioNecesario() == null ? "" : f.precioNecesario(),
                    f.bajoMinimo() ? "Sí" : "No"));
        }
        String cambios = String.join(" · ", r.variables().stream().map(v -> v.descripcion() + ": "
                + (v.valorActual() == null ? "+" + v.valorSimulado() + " %" : v.valorActual().stripTrailingZeros().toPlainString()
                + " → " + v.valorSimulado().stripTrailingZeros().toPlainString())).toList());
        filas.add(List.of());
        filas.add(List.of("Cambios simulados: " + cambios));
        filas.add(List.of(r.resumen()));
        return ExportadorExcel.generar("Simulación", membrete, "Simulación de escenario", List.of("Producto", "Presentación",
                "Costo actual ($)", "Costo simulado ($)", "Margen actual (%)", "Margen simulado (%)", "Precio de venta ($)",
                "Precio necesario ($)", "Bajo mínimo"), filas);
    }

    // ---------- Escenarios guardados (criterio 6) ----------

    @Transactional(readOnly = true)
    public List<EscenarioDto> escenarios(Long empresaId) {
        return escenarios.listar(empresaId).stream().map(this::dto).toList();
    }

    @Transactional
    public EscenarioDto guardar(Long empresaId, Long usuarioId, GuardarEscenario d) {
        supuestos(empresaId, d.variables(), new ArrayList<>()); // valida las variables
        String variables = aJson(d.variables());
        var usuario = usuarios.getReferenceById(usuarioId);
        Escenario e = escenarios.findByEmpresaIdAndNombreIgnoreCase(empresaId, d.nombre().trim())
                .map(x -> { x.actualizar(variables, usuario); return x; })
                .orElseGet(() -> escenarios.save(new Escenario(empresaId, d.nombre().trim(), variables, usuario)));
        return dto(e);
    }

    @Transactional
    public void eliminar(Long empresaId, Long id) {
        escenarios.delete(escenarios.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Escenario no encontrado")));
    }

    private EscenarioDto dto(Escenario e) {
        try {
            List<Variable> vars = json.readValue(e.getVariables(), new TypeReference<List<Variable>>() { });
            return new EscenarioDto(e.getId(), e.getNombre(), vars, e.getUsuario() != null ? e.getUsuario().getNombre() : null, e.getFecha());
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Escenario con variables inválidas: " + e.getId(), ex);
        }
    }

    private String aJson(List<Variable> variables) {
        try {
            return json.writeValueAsString(variables);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
