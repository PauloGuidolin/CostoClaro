package ar.com.costoclaro.producto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.alerta.AlertaServicio;
import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.costeo.CalculadoraCostos.Ingrediente;
import ar.com.costoclaro.costeo.CalculadoraCostos.Lote;
import ar.com.costoclaro.costeo.CalculadoraCostos.ManoDeObra;
import ar.com.costoclaro.costeo.CalculadoraCostos.Parametros;
import ar.com.costoclaro.costeo.CalculadoraCostos.Resultado;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.gasto.GastoFijoRepositorio;
import ar.com.costoclaro.insumo.Insumo;
import ar.com.costoclaro.insumo.InsumoRepositorio;
import ar.com.costoclaro.insumo.TipoInsumo;
import ar.com.costoclaro.manoobra.Puesto;
import ar.com.costoclaro.manoobra.PuestoRepositorio;
import ar.com.costoclaro.producto.ProductoDtos.Costeo;
import ar.com.costoclaro.producto.ProductoDtos.CosteoPresentacion;
import ar.com.costoclaro.producto.ProductoDtos.EnvaseDto;
import ar.com.costoclaro.producto.ProductoDtos.Ficha;
import ar.com.costoclaro.producto.ProductoDtos.IngredienteDto;
import ar.com.costoclaro.producto.ProductoDtos.LineaIngrediente;
import ar.com.costoclaro.producto.ProductoDtos.LineaManoObra;
import ar.com.costoclaro.producto.ProductoDtos.ManoObraDto;
import ar.com.costoclaro.producto.ProductoDtos.PresentacionDto;
import ar.com.costoclaro.unidad.ConversorUnidades;
import ar.com.costoclaro.unidad.UnidadMedida;
import ar.com.costoclaro.unidad.UnidadMedidaRepositorio;

/**
 * Conecta la ficha técnica con el motor {@link CalculadoraCostos}: arma el lote con los precios vigentes de insumos,
 * envases y puestos, los parámetros y los gastos fijos de la empresa, y guarda el resultado en cada producto.
 * Es el único lugar donde se calculan costos, tanto para la vista previa del asistente como para los recálculos.
 */
@Service
public class CosteoServicio {

    private final ProductoRepositorio productos;
    private final InsumoRepositorio insumos;
    private final PuestoRepositorio puestos;
    private final UnidadMedidaRepositorio unidades;
    private final ParametrosCosteoRepositorio parametros;
    private final GastoFijoRepositorio gastos;
    private final AlertaServicio alertas;

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager em;

    public CosteoServicio(ProductoRepositorio productos, InsumoRepositorio insumos, PuestoRepositorio puestos,
                          UnidadMedidaRepositorio unidades, ParametrosCosteoRepositorio parametros, GastoFijoRepositorio gastos,
                          AlertaServicio alertas) {
        this.productos = productos;
        this.insumos = insumos;
        this.puestos = puestos;
        this.unidades = unidades;
        this.parametros = parametros;
        this.gastos = gastos;
        this.alertas = alertas;
    }

    /**
     * Calcula el costo de una ficha sin guardar nada. {@code productoId} es el producto que se está editando (null si es
     * nuevo) y sirve para impedir referencias circulares entre semielaborados (historia #18, criterio 6).
     */
    @Transactional(readOnly = true)
    public Costeo costear(Long empresaId, Ficha f, Long productoId) {
        return costear(empresaId, f, productoId, Supuestos.NINGUNO);
    }

    /**
     * Valores que reemplazan a los reales al costear, para simular (historias #11 y #25). Un null o una clave ausente
     * significa "usar el valor real". {@code costoSemielaborado} lo completa el simulador a medida que recalcula.
     */
    public record Supuestos(Map<Long, BigDecimal> preciosInsumo, Map<Long, BigDecimal> costoHoraPuesto, BigDecimal precioKwh,
                            BigDecimal precioGas, BigDecimal gastosFijos, Map<Long, BigDecimal> costoSemielaborado) {
        public static final Supuestos NINGUNO = new Supuestos(Map.of(), Map.of(), null, null, null, Map.of());

        public static Supuestos precios(Map<Long, BigDecimal> preciosInsumo) {
            return new Supuestos(preciosInsumo, Map.of(), null, null, null, Map.of());
        }
    }

    /** Costea con supuestos: lo usa el simulador de escenarios (historia #25). No guarda nada. */
    public Costeo costear(Long empresaId, Ficha f, Long productoId, Supuestos s) {
        return costearInterno(empresaId, f, productoId, s);
    }

    /** Resultado de simular precios nuevos de insumos (historia #11, criterio 4). */
    public record Impacto(int productosAfectados, int productosBajoMargen) {
    }

    /**
     * Cuántos productos activos usan los insumos o envases indicados y cuántos quedarían con margen real debajo del mínimo si
     * sus precios por unidad de uso pasaran a {@code preciosNuevos}, manteniendo el precio de venta actual.
     */
    @Transactional(readOnly = true)
    public Impacto impacto(Long empresaId, Map<Long, BigDecimal> preciosNuevos) {
        if (preciosNuevos.isEmpty()) {
            return new Impacto(0, 0);
        }
        BigDecimal minimo = parametros.findByEmpresaId(empresaId).map(ParametrosCosteo::getMargenMinimo).orElse(new BigDecimal("20"));
        Set<Long> unicos = new java.util.LinkedHashSet<>(productos.idsQueUsanInsumos(preciosNuevos.keySet()));
        unicos.addAll(productos.idsQueUsanEnvases(preciosNuevos.keySet()));
        List<Long> ids = new ArrayList<>(unicos);
        int bajo = 0;
        for (Long id : ids) {
            Producto p = productos.findByIdAndEmpresaId(id, empresaId).orElse(null);
            if (p == null || p.esSemielaborado() || p.getPresentaciones().isEmpty()) {
                continue;
            }
            BigDecimal venta = p.getPresentaciones().get(0).getPrecioVenta();
            try {
                Costeo c = costear(empresaId, ProductoServicio.fichaDe(p), p.getId(), Supuestos.precios(preciosNuevos));
                BigDecimal costo = c.presentaciones().isEmpty() ? null : c.presentaciones().get(0).costoTotal();
                if (venta != null && costo != null && CalculadoraCostos.margenReal(venta, costo).compareTo(minimo) < 0) {
                    bajo++;
                }
            } catch (ApiException | IllegalArgumentException e) {
                // producto con datos incompletos: no se cuenta
            }
        }
        return new Impacto(ids.size(), bajo);
    }

    private Costeo costearInterno(Long empresaId, Ficha f, Long productoId, Supuestos sup) {
        Map<Long, BigDecimal> preciosSimulados = sup.preciosInsumo();
        List<String> avisos = new ArrayList<>();
        ParametrosCosteo par = parametros.findByEmpresaId(empresaId).orElse(null);
        BigDecimal precioKwh = sup.precioKwh() != null ? sup.precioKwh() : par != null ? par.getPrecioKwh() : BigDecimal.ZERO;
        BigDecimal precioGas = sup.precioGas() != null ? sup.precioGas() : par != null ? par.getPrecioM3Gas() : BigDecimal.ZERO;
        BigDecimal horasMes = par != null ? par.getHorasMoMes() : new BigDecimal("160");
        BigDecimal margenMinimo = par != null ? par.getMargenMinimo() : new BigDecimal("20");
        BigDecimal margen = f.margen() != null ? f.margen() : margenMinimo;
        BigDecimal iva = f.iva() != null ? f.iva() : (par != null ? par.getIvaDefecto() : new BigDecimal("21"));

        // Materia prima
        List<Ingrediente> ingredientes = new ArrayList<>();
        List<LineaIngrediente> lineasIngr = new ArrayList<>();
        for (IngredienteDto d : nulo(f.ingredientes())) {
            Linea l = resolverIngrediente(empresaId, d, productoId, sup);
            Ingrediente ing = new Ingrediente(l.nombre, l.cantidad, l.precio, l.merma);
            ingredientes.add(ing);
            BigDecimal costo = CalculadoraCostos.materiaPrima(List.of(ing)).setScale(2, RoundingMode.HALF_UP);
            lineasIngr.add(new LineaIngrediente(l.nombre, l.semielaborado, l.cantidad.stripTrailingZeros(), l.unidad,
                    l.precio, l.merma, costo));
        }
        if (ingredientes.isEmpty()) {
            avisos.add("Agregá al menos un ingrediente para calcular el costo.");
        }

        // Mano de obra
        List<ManoDeObra> mo = new ArrayList<>();
        List<LineaManoObra> lineasMo = new ArrayList<>();
        for (ManoObraDto d : nulo(f.manoObra())) {
            Puesto p = puestos.findByIdAndEmpresaIdAndActivoTrue(d.puestoId(), empresaId)
                    .orElseThrow(() -> ApiException.invalido("Uno de los puestos de mano de obra no existe o fue dado de baja"));
            BigDecimal costoHora = sup.costoHoraPuesto().getOrDefault(p.getId(), p.getCostoHora());
            mo.add(new ManoDeObra(p.getNombre(), d.horas(), costoHora));
            lineasMo.add(new LineaManoObra(p.getNombre(), d.horas(), costoHora,
                    d.horas().multiply(costoHora).setScale(2, RoundingMode.HALF_UP)));
        }
        if (mo.isEmpty()) {
            avisos.add("No cargaste mano de obra: el costo puede estar subestimado.");
        }
        BigDecimal kwh = cero(f.kwh());
        BigDecimal gas = cero(f.gasM3());
        if (kwh.signum() == 0 && gas.signum() == 0) {
            avisos.add("El consumo de energía está en cero: el costo puede estar subestimado.");
        }

        BigDecimal gastosMes = sup.gastosFijos() != null ? sup.gastosFijos() : gastosFijosVigentes(empresaId);
        Parametros p = new Parametros(precioKwh, precioGas, gastosMes, horasMes);
        BigDecimal rendimiento = f.datos() != null ? f.datos().rendimiento() : null;
        BigDecimal merma = f.datos() != null ? f.datos().mermaProceso() : BigDecimal.ZERO;

        Resultado r = null;
        if (rendimiento != null && rendimiento.signum() > 0) {
            try {
                r = CalculadoraCostos.calcular(new Lote(ingredientes, mo, kwh, gas, rendimiento, merma), BigDecimal.ZERO, p);
            } catch (IllegalArgumentException e) {
                avisos.add(e.getMessage() + ".");
            }
        }
        BigDecimal mp = CalculadoraCostos.materiaPrima(ingredientes).setScale(2, RoundingMode.HALF_UP);
        BigDecimal moTotal = lineasMo.stream().map(LineaManoObra::costo).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal energia = kwh.multiply(precioKwh).add(gas.multiply(precioGas)).setScale(2, RoundingMode.HALF_UP);
        boolean calculable = r != null && !ingredientes.isEmpty();

        // Presentaciones (solo productos terminados)
        List<CosteoPresentacion> presentaciones = new ArrayList<>();
        boolean semielaborado = f.datos() != null && f.datos().tipo() == TipoProducto.SEMIELABORADO;
        if (!semielaborado) {
            for (PresentacionDto pd : nulo(f.presentaciones())) {
                BigDecimal envase = BigDecimal.ZERO;
                for (EnvaseDto e : nulo(pd.envases())) {
                    Insumo env = insumos.findByIdAndEmpresaIdAndTipo(e.envaseId(), empresaId, TipoInsumo.ENVASE)
                            .orElseThrow(() -> ApiException.invalido("Uno de los envases no existe"));
                    envase = envase.add(preciosSimulados.getOrDefault(env.getId(), env.getPrecioUnitario()).multiply(e.cantidad()));
                }
                envase = envase.setScale(2, RoundingMode.HALF_UP);
                if (!calculable) {
                    presentaciones.add(new CosteoPresentacion(pd.id(), pd.nombre(), pd.factor(), null, null, null, null, envase,
                            null, null, null, null, null, null, null, null, null));
                    continue;
                }
                BigDecimal directo = r.costoDirectoUnitario().multiply(pd.factor()).setScale(2, RoundingMode.HALF_UP);
                BigDecimal indirecto = r.indirectoUnitario().multiply(pd.factor()).setScale(2, RoundingMode.HALF_UP);
                BigDecimal total = directo.add(envase).add(indirecto);
                BigDecimal sugerido = CalculadoraCostos.precioSugerido(total, margen);
                BigDecimal u = BigDecimal.valueOf(r.unidadesUtiles());
                presentaciones.add(new CosteoPresentacion(pd.id(), pd.nombre(), pd.factor(),
                        porUnidad(mpTotal(ingredientes), u, pd.factor()), porUnidad(moTotal(lineasMo), u, pd.factor()),
                        porUnidad(kwh.multiply(precioKwh).add(gas.multiply(precioGas)), u, pd.factor()),
                        directo, envase, indirecto, total, sugerido, CalculadoraCostos.conIva(sugerido, iva),
                        null, null, null, null, null));
            }
        }

        return new Costeo(lineasIngr, mp, lineasMo, moTotal, energia,
                mp.add(moTotal).add(energia),
                calculable ? r.unidadesUtiles() : null,
                calculable ? r.costoDirectoUnitario() : null,
                r != null ? r.tasaIndirectos() : CalculadoraCostos.tasaIndirectos(gastosMes, horasMes),
                calculable ? r.indirectoUnitario() : null,
                calculable ? r.costoDirectoUnitario().add(r.indirectoUnitario()) : null,
                presentaciones, margen, iva, margenMinimo, avisos);
    }

    /**
     * Guarda el costeo en el producto y sus presentaciones. Nunca cambia el precio de venta: lo fija "Formación de
     * precio" (historia #22), así un aumento de costos se ve como una baja del margen real.
     */
    void aplicar(Producto prod, Costeo c) {
        prod.aplicarCosteo(c.materiaPrima(), c.manoObraTotal(), c.energia(), c.costoDirectoLote(), c.unidadesUtiles(),
                c.costoDirectoUnitario(), c.costoIndirectoUnitario(), c.costoUnitario());
        List<Presentacion> lista = prod.getPresentaciones();
        for (int i = 0; i < lista.size() && i < c.presentaciones().size(); i++) {
            Presentacion p = lista.get(i);
            CosteoPresentacion cp = c.presentaciones().get(i);
            p.setCostoEnvase(cp.costoEnvase());
            p.setCostoTotal(cp.costoTotal());
            p.setPrecioSugerido(cp.precioSugerido());
        }
    }

    /**
     * Recalcula todos los productos activos de la empresa. Los semielaborados se calculan antes que los productos que
     * los usan. Se llama cuando cambia un precio, un puesto, un gasto fijo del mes vigente o un parámetro.
     */
    @Transactional
    public int recalcularEmpresa(Long empresaId) {
        return recalcularEmpresa(empresaId, null);
    }

    /**
     * Igual que {@link #recalcularEmpresa(Long)} y además genera o resuelve las alertas de margen (historia #26,
     * criterio 1). {@code causa} explica el cambio en el mensaje de la alerta, por ejemplo "por el aumento de Azúcar".
     */
    @Transactional
    public int recalcularEmpresa(Long empresaId, String causa) {
        Set<Long> hechos = new HashSet<>();
        List<Producto> activos = productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO);
        // Requerimiento de rendimiento (200 productos en menos de 3 s): mientras se recalcula, las consultas no fuerzan a
        // Hibernate a revisar y guardar los productos ya modificados (eso hacía que el tiempo creciera con el cuadrado de
        // la cantidad). Los costos nuevos se guardan todos juntos antes de evaluar las alertas.
        jakarta.persistence.FlushModeType modo = em.getFlushMode();
        em.setFlushMode(jakarta.persistence.FlushModeType.COMMIT);
        try {
            for (Producto p : activos) {
                recalcular(empresaId, p, hechos, new HashSet<>());
            }
        } finally {
            em.setFlushMode(modo);
        }
        em.flush();
        alertas.evaluarMargenes(empresaId, causa);
        return hechos.size();
    }

    private void recalcular(Long empresaId, Producto p, Set<Long> hechos, Set<Long> enCurso) {
        if (hechos.contains(p.getId()) || !enCurso.add(p.getId())) {
            return;
        }
        for (IngredienteReceta i : p.getIngredientes()) {
            if (i.getSemielaborado() != null && i.getSemielaborado().getEstado() == EstadoProducto.ACTIVO) {
                recalcular(empresaId, i.getSemielaborado(), hechos, enCurso);
            }
        }
        try {
            aplicar(p, costear(empresaId, ProductoServicio.fichaDe(p), p.getId()));
        } catch (ApiException e) {
            // Un dato inválido (por ejemplo, un insumo dado de baja) no debe frenar el recálculo del resto.
            p.aplicarCosteo(null, null, null, null, null, null, null, null);
        }
        hechos.add(p.getId());
    }

    /** Costo actual y simulado de una presentación (historia #25). */
    public record CostoSimulado(Long productoId, String producto, Long presentacionId, String presentacion, String categoria,
                                BigDecimal precioVenta, BigDecimal costoActual, BigDecimal costoSimulado) {
    }

    /**
     * Simulador de escenarios (historia #25): costea todos los productos terminados activos con los supuestos indicados,
     * recalculando primero los semielaborados para que los cambios se propaguen. No modifica nada (criterio 5).
     */
    @Transactional(readOnly = true)
    public List<CostoSimulado> simular(Long empresaId, Supuestos s) {
        Map<Long, BigDecimal> semis = new java.util.HashMap<>();
        Supuestos sup = new Supuestos(s.preciosInsumo(), s.costoHoraPuesto(), s.precioKwh(), s.precioGas(), s.gastosFijos(), semis);
        List<Producto> activos = productos.findByEmpresaIdAndEstado(empresaId, EstadoProducto.ACTIVO);
        Set<Long> hechos = new HashSet<>();
        for (Producto p : activos) {
            simularSemielaborado(empresaId, p, sup, hechos, new HashSet<>());
        }
        List<CostoSimulado> res = new ArrayList<>();
        for (Producto p : activos) {
            if (p.esSemielaborado()) continue;
            try {
                Costeo c = costearInterno(empresaId, ProductoServicio.fichaDe(p), p.getId(), sup);
                for (int i = 0; i < p.getPresentaciones().size() && i < c.presentaciones().size(); i++) {
                    Presentacion pr = p.getPresentaciones().get(i);
                    res.add(new CostoSimulado(p.getId(), p.getNombre(), pr.getId(), pr.getNombre(), p.getCategoria().getNombre(),
                            pr.getPrecioVenta(), pr.getCostoTotal(), c.presentaciones().get(i).costoTotal()));
                }
            } catch (ApiException | IllegalArgumentException e) {
                // producto con datos incompletos: queda fuera de la simulación
            }
        }
        return res;
    }

    private void simularSemielaborado(Long empresaId, Producto p, Supuestos sup, Set<Long> hechos, Set<Long> enCurso) {
        if (!p.esSemielaborado() || hechos.contains(p.getId()) || !enCurso.add(p.getId())) return;
        for (IngredienteReceta i : p.getIngredientes()) {
            if (i.getSemielaborado() != null && i.getSemielaborado().getEstado() == EstadoProducto.ACTIVO) {
                simularSemielaborado(empresaId, i.getSemielaborado(), sup, hechos, enCurso);
            }
        }
        try {
            Costeo c = costearInterno(empresaId, ProductoServicio.fichaDe(p), p.getId(), sup);
            if (c.costoUnitario() != null) sup.costoSemielaborado().put(p.getId(), c.costoUnitario());
        } catch (ApiException | IllegalArgumentException e) {
            // se usa el costo guardado
        }
        hechos.add(p.getId());
    }

    /** Gastos fijos del mes actual o, si todavía no se cargaron, del último mes con gastos. */
    public BigDecimal gastosFijosVigentes(Long empresaId) {
        return gastos.findFirstByEmpresaIdAndPeriodoLessThanEqualOrderByPeriodoDesc(empresaId, YearMonth.now().toString())
                .map(g -> gastos.total(empresaId, g.getPeriodo()))
                .orElse(BigDecimal.ZERO);
    }

    // ---------- Ingredientes ----------

    private record Linea(String nombre, boolean semielaborado, BigDecimal cantidad, String unidad, BigDecimal precio, BigDecimal merma) {
    }

    private Linea resolverIngrediente(Long empresaId, IngredienteDto d, Long productoId, Supuestos sup) {
        Map<Long, BigDecimal> simulados = sup.preciosInsumo();
        UnidadMedida ingresada = unidades.findById(d.unidadId())
                .orElseThrow(() -> ApiException.invalido("La unidad de medida no es válida"));
        if ((d.insumoId() == null) == (d.semielaboradoId() == null)) {
            throw ApiException.invalido("Cada ingrediente debe ser un insumo o un semielaborado");
        }
        if (d.insumoId() != null) {
            Insumo i = insumos.findByIdAndEmpresaIdAndTipo(d.insumoId(), empresaId, TipoInsumo.INSUMO)
                    .orElseThrow(() -> ApiException.invalido("Uno de los insumos no existe"));
            BigDecimal cantidad = ConversorUnidades.convertir(d.cantidad(), ingresada, i.getUnidad());
            BigDecimal precio = simulados.getOrDefault(i.getId(), i.getPrecioUnitario());
            return new Linea(i.getNombre(), false, cantidad, i.getUnidad().getSimbolo(), precio, i.getMerma());
        }
        Producto s = productos.findByIdAndEmpresaId(d.semielaboradoId(), empresaId)
                .filter(p -> p.esSemielaborado() && p.getEstado() == EstadoProducto.ACTIVO)
                .orElseThrow(() -> ApiException.invalido("Uno de los semielaborados no existe o no está activo"));
        if (productoId != null && contiene(s, productoId, new HashSet<>())) {
            throw ApiException.invalido("No se puede agregar \"" + s.getNombre() + "\": generaría una referencia circular");
        }
        if (s.getUnidad() == null) {
            throw ApiException.invalido("El semielaborado \"" + s.getNombre() + "\" no tiene unidad de medida");
        }
        BigDecimal costoSemi = sup.costoSemielaborado().getOrDefault(s.getId(), s.getCostoUnitario());
        if (costoSemi == null) {
            throw ApiException.invalido("El semielaborado \"" + s.getNombre() + "\" todavía no tiene costo calculado");
        }
        BigDecimal cantidad = ConversorUnidades.convertir(d.cantidad(), ingresada, s.getUnidad());
        return new Linea(s.getNombre(), true, cantidad, s.getUnidad().getSimbolo(),
                costoSemi.setScale(2, RoundingMode.HALF_UP), BigDecimal.ZERO);
    }

    /** true si {@code producto} es {@code buscado} o lo usa (directa o indirectamente) como ingrediente. */
    static boolean contiene(Producto producto, Long buscado, Set<Long> visitados) {
        if (producto.getId().equals(buscado)) {
            return true;
        }
        if (!visitados.add(producto.getId())) {
            return false;
        }
        for (IngredienteReceta i : producto.getIngredientes()) {
            if (i.getSemielaborado() != null && contiene(i.getSemielaborado(), buscado, visitados)) {
                return true;
            }
        }
        return false;
    }

    private static BigDecimal porUnidad(BigDecimal totalLote, BigDecimal unidades, BigDecimal factor) {
        return totalLote.multiply(factor).divide(unidades, 2, RoundingMode.HALF_UP);
    }

    private static BigDecimal mpTotal(List<Ingrediente> ingredientes) {
        return CalculadoraCostos.materiaPrima(ingredientes);
    }

    private static BigDecimal moTotal(List<LineaManoObra> lineas) {
        return lineas.stream().map(LineaManoObra::costo).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static <T> List<T> nulo(List<T> l) {
        return l == null ? List.of() : l;
    }

    private static BigDecimal cero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
