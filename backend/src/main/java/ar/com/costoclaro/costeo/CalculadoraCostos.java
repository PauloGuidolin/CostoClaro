package ar.com.costoclaro.costeo;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.List;

/**
 * Motor de costeo por absorción de CostoClaro (punto 2.2 de la propuesta).
 *
 * <pre>
 * MP  = Σ cantidad × precio ÷ (1 − merma)
 * MO  = Σ horas × costo hora
 * E   = kWh × precio kWh + m³ × precio m³
 * U   = ⌊ rendimiento × (1 − merma de proceso) ⌋
 * T   = gastos fijos mensuales ÷ horas de MO mensuales
 * CU  = (MP + MO + E) ÷ U + envase + T × horas MO del lote ÷ U
 * P   = CU ÷ (1 − margen)          P_IVA = P × (1 + IVA)
 * </pre>
 *
 * Es una clase pura (sin base de datos) para poder probarla con tests unitarios.
 * Los porcentajes se reciben como número de 0 a 100 (por ejemplo 15 = 15 %).
 */
public final class CalculadoraCostos {

    private static final MathContext MC = MathContext.DECIMAL64;
    private static final BigDecimal CIEN = new BigDecimal("100");

    private CalculadoraCostos() {
    }

    public record Ingrediente(String nombre, BigDecimal cantidad, BigDecimal precioUnitario, BigDecimal mermaPct) {
    }

    public record ManoDeObra(String puesto, BigDecimal horas, BigDecimal costoHora) {
    }

    public record Lote(List<Ingrediente> ingredientes, List<ManoDeObra> manoDeObra,
                       BigDecimal kwh, BigDecimal gasM3, BigDecimal rendimiento, BigDecimal mermaProcesoPct) {
    }

    public record Parametros(BigDecimal precioKwh, BigDecimal precioM3Gas,
                             BigDecimal gastosFijosMes, BigDecimal horasMoMes) {
    }

    public record Resultado(BigDecimal materiaPrima, BigDecimal manoDeObra, BigDecimal energia,
                            BigDecimal costoDirectoLote, int unidadesUtiles, BigDecimal costoDirectoUnitario,
                            BigDecimal envaseUnitario, BigDecimal tasaIndirectos, BigDecimal indirectoUnitario,
                            BigDecimal costoUnitario) {
    }

    public static BigDecimal materiaPrima(List<Ingrediente> ingredientes) {
        BigDecimal total = BigDecimal.ZERO;
        for (Ingrediente i : ingredientes) {
            BigDecimal factor = BigDecimal.ONE.subtract(pct(i.mermaPct()));
            if (factor.signum() <= 0) {
                throw new IllegalArgumentException("La merma de " + i.nombre() + " debe ser menor a 100 %");
            }
            total = total.add(i.cantidad().multiply(i.precioUnitario(), MC).divide(factor, MC));
        }
        return total;
    }

    public static Resultado calcular(Lote lote, BigDecimal envaseUnitario, Parametros p) {
        BigDecimal mp = materiaPrima(lote.ingredientes());
        BigDecimal mo = BigDecimal.ZERO;
        BigDecimal horasLote = BigDecimal.ZERO;
        for (ManoDeObra m : lote.manoDeObra()) {
            mo = mo.add(m.horas().multiply(m.costoHora(), MC));
            horasLote = horasLote.add(m.horas());
        }
        BigDecimal energia = cero(lote.kwh()).multiply(cero(p.precioKwh()), MC)
                .add(cero(lote.gasM3()).multiply(cero(p.precioM3Gas()), MC));
        BigDecimal directoLote = mp.add(mo).add(energia);

        int unidades = lote.rendimiento()
                .multiply(BigDecimal.ONE.subtract(pct(lote.mermaProcesoPct())), MC)
                .setScale(0, RoundingMode.FLOOR).intValueExact();
        if (unidades <= 0) {
            throw new IllegalArgumentException("El lote no produce unidades útiles");
        }
        BigDecimal u = BigDecimal.valueOf(unidades);
        BigDecimal directoU = directoLote.divide(u, MC);

        BigDecimal tasa = p.horasMoMes() == null || p.horasMoMes().signum() == 0
                ? BigDecimal.ZERO
                : cero(p.gastosFijosMes()).divide(p.horasMoMes(), MC);
        BigDecimal indirectoU = tasa.multiply(horasLote, MC).divide(u, MC);
        BigDecimal envase = cero(envaseUnitario);
        BigDecimal costoU = directoU.add(envase).add(indirectoU);

        return new Resultado(r2(mp), r2(mo), r2(energia), r2(directoLote), unidades, r2(directoU),
                r2(envase), r2(tasa), r2(indirectoU), r2(costoU));
    }

    /** Precio sin IVA para un margen sobre el precio: P = costo ÷ (1 − margen). */
    public static BigDecimal precioSugerido(BigDecimal costoUnitario, BigDecimal margenPct) {
        BigDecimal factor = BigDecimal.ONE.subtract(pct(margenPct));
        if (factor.signum() <= 0) {
            throw new IllegalArgumentException("El margen debe ser menor a 100 %");
        }
        return r2(costoUnitario.divide(factor, MC));
    }

    public static BigDecimal conIva(BigDecimal precio, BigDecimal ivaPct) {
        return r2(precio.multiply(BigDecimal.ONE.add(pct(ivaPct)), MC));
    }

    /** Margen real en %: (P − CU) ÷ P × 100. */
    public static BigDecimal margenReal(BigDecimal precio, BigDecimal costoUnitario) {
        if (precio.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return r2(precio.subtract(costoUnitario).divide(precio, MC).multiply(CIEN));
    }

    /** Criterios de redondeo de la formación de precio (historia #22, criterio 4). */
    public enum Redondeo {
        SIN("Sin redondeo", BigDecimal.ZERO),
        DECENA("A la decena", BigDecimal.TEN),
        CENTENA("A la centena", CIEN);

        private final String descripcion;
        private final BigDecimal multiplo;

        Redondeo(String descripcion, BigDecimal multiplo) {
            this.descripcion = descripcion;
            this.multiplo = multiplo;
        }

        public String getDescripcion() { return descripcion; }
    }

    /** Redondea siempre hacia arriba al múltiplo elegido (2.196,17 a la decena → 2.200). */
    public static BigDecimal redondearArriba(BigDecimal precio, Redondeo redondeo) {
        if (redondeo == null || redondeo == Redondeo.SIN) {
            return precio.setScale(2, RoundingMode.CEILING);
        }
        return precio.divide(redondeo.multiplo, 0, RoundingMode.CEILING).multiply(redondeo.multiplo).setScale(2);
    }

    /** Precio mayorista sin IVA: minorista × (1 − descuento), redondeado hacia arriba con el mismo criterio. */
    public static BigDecimal precioMayorista(BigDecimal minorista, BigDecimal descuentoPct, Redondeo redondeo) {
        BigDecimal factor = BigDecimal.ONE.subtract(pct(descuentoPct));
        if (factor.signum() <= 0) {
            throw new IllegalArgumentException("El descuento mayorista debe ser menor a 100 %");
        }
        return redondearArriba(minorista.multiply(factor, MC), redondeo);
    }

    /** Costo hora de un puesto (historia #13): sueldo bruto × (1 + cargas sociales) ÷ horas mensuales. */
    public static BigDecimal costoHora(BigDecimal sueldoBruto, BigDecimal cargasPct, BigDecimal horasMensuales) {
        if (horasMensuales == null || horasMensuales.signum() <= 0) {
            throw new IllegalArgumentException("Las horas mensuales deben ser mayores a cero");
        }
        return r2(sueldoBruto.multiply(BigDecimal.ONE.add(pct(cargasPct)), MC).divide(horasMensuales, MC));
    }

    /** Tasa de gastos indirectos (punto 2.2): T = gastos fijos mensuales ÷ horas de MO mensuales. */
    public static BigDecimal tasaIndirectos(BigDecimal gastosFijosMensuales, BigDecimal horasMoMensuales) {
        if (horasMoMensuales == null || horasMoMensuales.signum() <= 0) {
            return BigDecimal.ZERO;
        }
        return r2(cero(gastosFijosMensuales).divide(horasMoMensuales, MC));
    }

    private static BigDecimal pct(BigDecimal v) {
        return cero(v).divide(CIEN, MC);
    }

    private static BigDecimal cero(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }

    private static BigDecimal r2(BigDecimal v) {
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
