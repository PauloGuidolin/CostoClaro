package ar.com.costoclaro.gasto;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import ar.com.costoclaro.comun.ApiException;
import ar.com.costoclaro.costeo.CalculadoraCostos;
import ar.com.costoclaro.empresa.EmpresaRepositorio;
import ar.com.costoclaro.empresa.ParametrosCosteo;
import ar.com.costoclaro.empresa.ParametrosCosteo.CriterioProrrateo;
import ar.com.costoclaro.empresa.ParametrosCosteoRepositorio;
import ar.com.costoclaro.gasto.GastoFijoDtos.GastoDto;
import ar.com.costoclaro.gasto.GastoFijoDtos.GuardarGasto;
import ar.com.costoclaro.gasto.GastoFijoDtos.ResumenMes;
import ar.com.costoclaro.gasto.GastoFijoDtos.TotalCategoria;
import ar.com.costoclaro.comun.OpcionDto;
import ar.com.costoclaro.producto.CosteoServicio;

/** Historia #14: gastos fijos mensuales y tasa de gastos indirectos. */
@Service
public class GastoFijoServicio {

    private static final BigDecimal CIEN = new BigDecimal("100");

    private final GastoFijoRepositorio gastos;
    private final EmpresaRepositorio empresas;
    private final ParametrosCosteoRepositorio parametros;
    private final CosteoServicio costeo;

    public GastoFijoServicio(GastoFijoRepositorio gastos, EmpresaRepositorio empresas, ParametrosCosteoRepositorio parametros,
                             CosteoServicio costeo) {
        this.gastos = gastos;
        this.empresas = empresas;
        this.parametros = parametros;
        this.costeo = costeo;
    }

    public List<OpcionDto> categorias() {
        return Arrays.stream(CategoriaGasto.values()).map(c -> new OpcionDto(c.name(), c.getDescripcion())).toList();
    }

    @Transactional(readOnly = true)
    public ResumenMes resumen(Long empresaId, String periodo) {
        YearMonth mes = parsear(periodo);
        List<GastoFijo> lista = gastos.findByEmpresaIdAndPeriodoOrderByCategoriaAscConceptoAsc(empresaId, mes.toString());
        BigDecimal total = lista.stream().map(GastoFijo::getMonto).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<CategoriaGasto, BigDecimal> sumas = new EnumMap<>(CategoriaGasto.class);
        lista.forEach(g -> sumas.merge(g.getCategoria(), g.getMonto(), BigDecimal::add));
        List<TotalCategoria> porCategoria = sumas.entrySet().stream()
                .sorted(Map.Entry.<CategoriaGasto, BigDecimal>comparingByValue().reversed())
                .map(e -> new TotalCategoria(e.getKey(), e.getKey().getDescripcion(), e.getValue(),
                        e.getValue().multiply(CIEN).divide(total, 1, RoundingMode.HALF_UP)))
                .toList();

        ParametrosCosteo p = parametros.findByEmpresaId(empresaId).orElse(null);
        CriterioProrrateo criterio = p != null ? p.getCriterioProrrateo() : CriterioProrrateo.HORAS_MO;
        BigDecimal horas = p != null ? p.getHorasMoMes() : new BigDecimal("160");
        BigDecimal tasa = criterio == CriterioProrrateo.HORAS_MO ? CalculadoraCostos.tasaIndirectos(total, horas) : null;

        String anterior = mes.minusMonths(1).toString();
        boolean puedeCopiar = lista.isEmpty() && gastos.existsByEmpresaIdAndPeriodo(empresaId, anterior);
        return new ResumenMes(mes.toString(), lista.stream().map(GastoDto::de).toList(), total, porCategoria,
                criterio, horas, tasa, anterior, puedeCopiar);
    }

    /** Cada cambio recalcula el costo indirecto de los productos si afecta al mes vigente (criterio 6). */
    @Transactional
    public GastoDto crear(Long empresaId, GuardarGasto d) {
        GastoFijo g = new GastoFijo(empresas.getReferenceById(empresaId), parsear(d.periodo()).toString());
        copiar(g, d);
        gastos.save(g);
        recalcular(empresaId, g.getPeriodo());
        return GastoDto.de(g);
    }

    @Transactional
    public GastoDto editar(Long empresaId, Long id, GuardarGasto d) {
        GastoFijo g = buscar(empresaId, id);
        copiar(g, d);
        recalcular(empresaId, g.getPeriodo());
        return GastoDto.de(g);
    }

    @Transactional
    public void eliminar(Long empresaId, Long id) {
        GastoFijo g = buscar(empresaId, id);
        gastos.delete(g);
        recalcular(empresaId, g.getPeriodo());
    }

    /** Copia los gastos del mes anterior a un mes que todavía no tiene gastos (criterio 3). */
    @Transactional
    public ResumenMes copiarMesAnterior(Long empresaId, String periodo) {
        YearMonth mes = parsear(periodo);
        if (gastos.existsByEmpresaIdAndPeriodo(empresaId, mes.toString())) {
            throw ApiException.invalido("El mes ya tiene gastos cargados");
        }
        List<GastoFijo> anteriores = gastos.findByEmpresaIdAndPeriodoOrderByCategoriaAscConceptoAsc(empresaId, mes.minusMonths(1).toString());
        if (anteriores.isEmpty()) {
            throw ApiException.invalido("El mes anterior no tiene gastos para copiar");
        }
        for (GastoFijo a : anteriores) {
            GastoFijo g = new GastoFijo(empresas.getReferenceById(empresaId), mes.toString());
            g.setConcepto(a.getConcepto());
            g.setCategoria(a.getCategoria());
            g.setMonto(a.getMonto());
            gastos.save(g);
        }
        recalcular(empresaId, mes.toString());
        return resumen(empresaId, mes.toString());
    }

    private GastoFijo buscar(Long empresaId, Long id) {
        return gastos.findByIdAndEmpresaId(id, empresaId).orElseThrow(() -> ApiException.noEncontrado("Gasto no encontrado"));
    }

    private static void copiar(GastoFijo g, GuardarGasto d) {
        g.setConcepto(d.concepto().trim());
        g.setCategoria(d.categoria());
        g.setMonto(d.monto());
    }

    static YearMonth parsear(String periodo) {
        try {
            return YearMonth.parse(periodo);
        } catch (DateTimeParseException | NullPointerException e) {
            throw ApiException.invalido("El período debe tener el formato AAAA-MM");
        }
    }

    /** Los productos usan los gastos del mes actual (o del último mes cargado): solo recalcula si no es un mes futuro. */
    private void recalcular(Long empresaId, String periodo) {
        if (periodo.compareTo(YearMonth.now().toString()) <= 0) {
            gastos.flush();
            costeo.recalcularEmpresa(empresaId, "por el cambio en los gastos fijos");
        }
    }
}
