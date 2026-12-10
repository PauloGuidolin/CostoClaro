package ar.com.costoclaro.sectorial;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;

import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.sectorial.SectorialDtos.Composicion;
import ar.com.costoclaro.sectorial.SectorialDtos.EnergiaRubro;
import ar.com.costoclaro.sectorial.SectorialDtos.FilaComparativa;
import ar.com.costoclaro.sectorial.SectorialDtos.FilaDispersion;
import ar.com.costoclaro.sectorial.SectorialDtos.Posicion;

/**
 * Cálculos de los indicadores sectoriales (historia #30) y de la comparativa (historia #31), sin base de datos.
 *
 * <p>Cada empresa pesa lo mismo: primero se promedian los productos de cada empresa y después se promedian las empresas,
 * así una empresa con muchos productos no domina el promedio del rubro. Un grupo con menos de {@link #MINIMO} empresas
 * nunca se muestra, para que no se pueda identificar a ninguna (criterio 2).
 */
public final class CalculoSectorial {

    /** Mínimo de empresas para mostrar un grupo (historia #30, criterio 2). */
    public static final int MINIMO = 5;

    private static final MathContext MC = new MathContext(20, RoundingMode.HALF_UP);
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);
    /** Diferencia máxima, en puntos, para considerar "en el promedio" un indicador en %. */
    private static final BigDecimal TOLERANCIA_PUNTOS = BigDecimal.ONE;
    /** Diferencia relativa máxima para considerar "en el promedio" un indicador en $. */
    private static final BigDecimal TOLERANCIA_RELATIVA = new BigDecimal("0.05");

    private CalculoSectorial() {
    }

    /**
     * Datos de un producto terminado activo (presentación principal). Las participaciones ({@code p...}) van de 0 a 100 y
     * suman 100. {@code energiaPorKg} y {@code margen} pueden ser {@code null} si no se pueden calcular.
     */
    public record MuestraProducto(Long tipoId, String tipo, BigDecimal merma, BigDecimal energiaPorKg, BigDecimal pMateriaPrima,
                                  BigDecimal pManoObra, BigDecimal pEnergia, BigDecimal pEnvase, BigDecimal pIndirectos,
                                  BigDecimal margen) {
    }

    public record MuestraEmpresa(Long empresaId, String rubro, List<MuestraProducto> productos) {
    }

    /** Promedios de una empresa (sus productos). */
    public record ResumenEmpresa(Long empresaId, String rubro, int productos, BigDecimal merma, BigDecimal energiaPorKg,
                                 Composicion composicion, BigDecimal margen, Map<String, BigDecimal> mermaPorTipo,
                                 Map<String, BigDecimal> directoPorTipo) {
    }

    public static ResumenEmpresa resumir(MuestraEmpresa e) {
        List<MuestraProducto> l = e.productos();
        Map<String, List<MuestraProducto>> porTipo = new TreeMap<>();
        for (MuestraProducto p : l) {
            if (p.tipo() != null) porTipo.computeIfAbsent(p.tipo(), k -> new ArrayList<>()).add(p);
        }
        Map<String, BigDecimal> mermaPorTipo = new LinkedHashMap<>();
        Map<String, BigDecimal> directoPorTipo = new LinkedHashMap<>();
        porTipo.forEach((t, ps) -> {
            mermaPorTipo.put(t, promedio(ps, MuestraProducto::merma));
            directoPorTipo.put(t, promedio(ps, p -> p.pMateriaPrima().add(p.pManoObra()).add(p.pEnergia())));
        });
        return new ResumenEmpresa(e.empresaId(), e.rubro(), l.size(), promedio(l, MuestraProducto::merma),
                promedio(l, MuestraProducto::energiaPorKg), composicion(l, x -> x), promedio(l, MuestraProducto::margen),
                mermaPorTipo, directoPorTipo);
    }

    // =====================================================================
    // Historia #30
    // =====================================================================

    public record ResultadoRubro(boolean suficiente, int empresas, int productos, BigDecimal mermaPromedio, BigDecimal energiaPorKg,
                                 Composicion composicion, List<EnergiaRubro> energiaRubros, List<FilaDispersion> dispersion,
                                 int tiposSinDatos) {
    }

    /** Indicadores del {@code rubro} a partir de todas las empresas participantes (de todos los rubros). */
    public static ResultadoRubro rubro(String rubro, List<ResumenEmpresa> todas) {
        List<ResumenEmpresa> grupo = todas.stream().filter(e -> rubro.equals(e.rubro()) && e.productos() > 0).toList();
        List<EnergiaRubro> energia = energiaPorRubro(todas);
        if (grupo.size() < MINIMO) {
            return new ResultadoRubro(false, grupo.size(), 0, null, null, null, energia, List.of(), 0);
        }
        Composicion comp = composicion(grupo, ResumenEmpresa::composicion);
        List<FilaDispersion> dispersion = new ArrayList<>();
        int sinDatos = 0;
        for (Map.Entry<String, List<BigDecimal>> t : valoresPorTipo(grupo).entrySet()) {
            List<BigDecimal> v = t.getValue();
            if (v.size() < MINIMO) { sinDatos++; continue; }
            BigDecimal min = v.stream().min(Comparator.naturalOrder()).orElseThrow();
            BigDecimal max = v.stream().max(Comparator.naturalOrder()).orElseThrow();
            dispersion.add(new FilaDispersion(t.getKey(), v.size(), r1(media(v)), r1(min), r1(max), oportunidad(max.subtract(min))));
        }
        dispersion.sort(Comparator.comparing((FilaDispersion f) -> f.maximo().subtract(f.minimo())).reversed());
        BigDecimal energiaKg = energia.stream().filter(x -> x.rubro().equals(rubro)).findFirst().map(EnergiaRubro::valor).orElse(null);
        return new ResultadoRubro(true, grupo.size(), grupo.stream().mapToInt(ResumenEmpresa::productos).sum(),
                r1(promedio(grupo, ResumenEmpresa::merma)), energiaKg, comp, energia, dispersion, sinDatos);
    }

    /** Criterio 4: costo energético promedio por kg de cada rubro, de mayor a menor. */
    static List<EnergiaRubro> energiaPorRubro(List<ResumenEmpresa> todas) {
        Map<String, List<BigDecimal>> porRubro = new TreeMap<>();
        for (ResumenEmpresa e : todas) {
            if (e.energiaPorKg() != null) porRubro.computeIfAbsent(e.rubro(), k -> new ArrayList<>()).add(e.energiaPorKg());
        }
        List<EnergiaRubro> l = new ArrayList<>();
        porRubro.forEach((r, v) -> l.add(new EnergiaRubro(r, v.size(), v.size() >= MINIMO ? r2(media(v)) : null)));
        l.sort(Comparator.comparing(EnergiaRubro::valor, Comparator.nullsLast(Comparator.reverseOrder())));
        return l;
    }

    /** Criterio 6: la oportunidad de mejora crece con la diferencia entre la empresa con más merma y la de menos. */
    static String oportunidad(BigDecimal rango) {
        if (rango.compareTo(BigDecimal.TEN) >= 0) return "Alta";
        if (rango.compareTo(BigDecimal.valueOf(5)) > 0) return "Media";
        return "Baja";
    }

    // =====================================================================
    // Historia #31
    // =====================================================================

    /** Filas de la comparativa de {@code mia} contra las empresas de su rubro (incluida ella). */
    public static List<FilaComparativa> comparar(ResumenEmpresa mia, List<ResumenEmpresa> rubro) {
        List<ResumenEmpresa> grupo = rubro.stream().filter(e -> e.productos() > 0).toList();
        List<FilaComparativa> filas = new ArrayList<>();
        BigDecimal margen = mia.margen();
        Composicion c = mia.composicion();

        Map<String, List<BigDecimal>> tipos = valoresPorTipo(grupo);
        for (Map.Entry<String, BigDecimal> t : mia.mermaPorTipo().entrySet()) {
            List<BigDecimal> v = tipos.getOrDefault(t.getKey(), List.of());
            BigDecimal directo = mia.directoPorTipo().get(t.getKey());
            filas.add(fila("MERMA:" + t.getKey(), "Merma de proceso · " + t.getKey(), false, false, t.getValue(), v,
                    (mio, prom) -> {
                        BigDecimal a = fraccion(directo).multiply(BigDecimal.ONE.subtract(
                                BigDecimal.ONE.subtract(fraccion(mio)).divide(BigDecimal.ONE.subtract(fraccion(prom)), MC)), MC);
                        return "Tu merma en " + t.getKey() + " es " + puntos(mio.subtract(prom)) + " mayor que el promedio. "
                                + siLlegaras(a, margen);
                    }, "Reducir la merma de proceso en " + t.getKey()));
        }
        filas.add(fila("ENERGIA", "Costo energético por kg producido", true, false, mia.energiaPorKg(),
                valores(grupo, ResumenEmpresa::energiaPorKg),
                (mio, prom) -> "Gastás " + DocumentoPdf.porcentaje(r1(mio.divide(prom, MC).subtract(BigDecimal.ONE).multiply(CIEN)))
                        + " más de energía por kilo que el promedio. "
                        + siLlegaras(fraccion(c.energia()).multiply(BigDecimal.ONE.subtract(prom.divide(mio, MC)), MC), margen),
                "Eficiencia energética"));
        filas.add(fila("ENVASE", "Peso del envase en el costo", false, false, c.envase(),
                valores(grupo, e -> e.composicion().envase()),
                (mio, prom) -> "El envase pesa " + puntos(mio.subtract(prom)) + " más en tu costo que en el promedio. "
                        + siLlegaras(reduccionParticipacion(mio, prom), margen),
                "Costo de envases y embalajes"));
        filas.add(fila("MANO_OBRA", "Peso de la mano de obra en el costo", false, false, c.manoObra(),
                valores(grupo, e -> e.composicion().manoObra()),
                (mio, prom) -> "La mano de obra pesa " + puntos(mio.subtract(prom)) + " más en tu costo que en el promedio. "
                        + siLlegaras(reduccionParticipacion(mio, prom), margen),
                "Productividad de la mano de obra"));
        filas.add(fila("MARGEN", "Margen promedio", false, true, margen, valores(grupo, ResumenEmpresa::margen),
                (mio, prom) -> {
                    BigDecimal baja = BigDecimal.ONE.subtract(BigDecimal.ONE.subtract(fraccion(prom))
                            .divide(BigDecimal.ONE.subtract(fraccion(mio)), MC));
                    return "Tu margen está " + puntos(prom.subtract(mio)) + " debajo del promedio. Para llegar al promedio con "
                            + "los mismos precios, tu costo unitario tendría que bajar aproximadamente un "
                            + DocumentoPdf.porcentaje(r1(baja.multiply(CIEN))) + ".";
                }, "Costos y formación de precios"));
        return filas;
    }

    @FunctionalInterface
    interface Interpretacion {
        String texto(BigDecimal mio, BigDecimal promedio);
    }

    static FilaComparativa fila(String clave, String indicador, boolean pesos, boolean mayorEsMejor, BigDecimal mio,
                                List<BigDecimal> grupo, Interpretacion interpretacion, String tema) {
        if (grupo.size() < MINIMO || mio == null) {
            return new FilaComparativa(clave, indicador, pesos, mayorEsMejor, mio == null ? null : redondear(mio, pesos), null, null,
                    null, grupo.size(), Posicion.SIN_DATOS, null, tema);
        }
        BigDecimal prom = media(grupo);
        Posicion pos = posicion(mio, prom, pesos, mayorEsMejor);
        String texto = pos == Posicion.PEOR ? interpretacion.texto(mio, prom) : null;
        return new FilaComparativa(clave, indicador, pesos, mayorEsMejor, redondear(mio, pesos), redondear(prom, pesos),
                redondear(percentil(grupo, 25), pesos), redondear(percentil(grupo, 75), pesos), grupo.size(), pos, texto, tema);
    }

    /** Criterio 2: mejor, en el promedio o peor, según si el indicador es un costo o un beneficio. */
    static Posicion posicion(BigDecimal mio, BigDecimal prom, boolean pesos, boolean mayorEsMejor) {
        BigDecimal dif = mio.subtract(prom);
        BigDecimal tolerancia = pesos ? prom.abs().multiply(TOLERANCIA_RELATIVA) : TOLERANCIA_PUNTOS;
        if (dif.abs().compareTo(tolerancia) <= 0) return Posicion.PROMEDIO;
        boolean mayor = dif.signum() > 0;
        return mayor == mayorEsMejor ? Posicion.MEJOR : Posicion.PEOR;
    }

    /**
     * Criterio 4: si una parte del costo pesa {@code mio} % y llegara a pesar {@code prom} % (con el resto igual), el costo
     * total baja {@code mio − prom·(1 − mio)/(1 − prom)} (en fracción).
     */
    static BigDecimal reduccionParticipacion(BigDecimal mio, BigDecimal prom) {
        BigDecimal s = fraccion(mio), p = fraccion(prom);
        return s.subtract(p.multiply(BigDecimal.ONE.subtract(s), MC).divide(BigDecimal.ONE.subtract(p), MC));
    }

    /** "Si llegaras al promedio, el costo unitario bajaría ~X % y el margen pasaría de A % a B %." */
    static String siLlegaras(BigDecimal reduccion, BigDecimal margen) {
        String texto = "Si llegaras al promedio, el costo unitario bajaría aproximadamente un "
                + DocumentoPdf.porcentaje(r1(reduccion.multiply(CIEN)));
        if (margen == null) return texto + ".";
        BigDecimal nuevo = BigDecimal.ONE.subtract(BigDecimal.ONE.subtract(fraccion(margen)).multiply(BigDecimal.ONE.subtract(reduccion), MC));
        return texto + " y el margen pasaría de " + DocumentoPdf.porcentaje(r1(margen)) + " a "
                + DocumentoPdf.porcentaje(r1(nuevo.multiply(CIEN))) + ".";
    }

    // =====================================================================
    // Auxiliares
    // =====================================================================

    /** Merma promedio de cada empresa por tipo de producto: tipo → valores (uno por empresa). */
    static Map<String, List<BigDecimal>> valoresPorTipo(List<ResumenEmpresa> grupo) {
        Map<String, List<BigDecimal>> m = new TreeMap<>();
        for (ResumenEmpresa e : grupo) e.mermaPorTipo().forEach((t, v) -> m.computeIfAbsent(t, k -> new ArrayList<>()).add(v));
        return m;
    }

    static List<BigDecimal> valores(List<ResumenEmpresa> grupo, Function<ResumenEmpresa, BigDecimal> campo) {
        return grupo.stream().map(campo).filter(Objects::nonNull).toList();
    }

    static <T> Composicion composicion(List<T> l, Function<T, Object> a) {
        Function<T, Composicion> c = x -> {
            Object o = a.apply(x);
            if (o instanceof Composicion k) return k;
            MuestraProducto p = (MuestraProducto) o;
            return new Composicion(p.pMateriaPrima(), p.pManoObra(), p.pEnergia(), p.pEnvase(), p.pIndirectos());
        };
        return new Composicion(r1(promedio(l, x -> c.apply(x).materiaPrima())), r1(promedio(l, x -> c.apply(x).manoObra())),
                r1(promedio(l, x -> c.apply(x).energia())), r1(promedio(l, x -> c.apply(x).envase())),
                r1(promedio(l, x -> c.apply(x).indirectos())));
    }

    static <T> BigDecimal promedio(List<T> l, Function<T, BigDecimal> campo) {
        List<BigDecimal> v = l.stream().map(campo).filter(Objects::nonNull).toList();
        return v.isEmpty() ? null : media(v);
    }

    static BigDecimal media(List<BigDecimal> v) {
        return v.stream().reduce(BigDecimal.ZERO, BigDecimal::add).divide(BigDecimal.valueOf(v.size()), MC);
    }

    /** Percentil con interpolación lineal (criterio 5 de la historia #31: solo promedios y percentiles del grupo). */
    static BigDecimal percentil(List<BigDecimal> v, int p) {
        List<BigDecimal> o = v.stream().sorted().toList();
        if (o.size() == 1) return o.get(0);
        BigDecimal pos = BigDecimal.valueOf(p).divide(CIEN, MC).multiply(BigDecimal.valueOf(o.size() - 1), MC);
        int i = pos.intValue();
        if (i >= o.size() - 1) return o.get(o.size() - 1);
        BigDecimal resto = pos.subtract(BigDecimal.valueOf(i));
        return o.get(i).add(o.get(i + 1).subtract(o.get(i)).multiply(resto, MC));
    }

    /** Tipos de producto distintos de una lista de muestras (sin repetir, en orden). */
    static Set<String> tipos(List<MuestraProducto> l) {
        Set<String> s = new LinkedHashSet<>();
        l.forEach(p -> { if (p.tipo() != null) s.add(p.tipo()); });
        return s;
    }

    private static BigDecimal fraccion(BigDecimal pct) {
        return pct == null ? BigDecimal.ZERO : pct.divide(CIEN, MC);
    }

    private static String puntos(BigDecimal d) {
        return DocumentoPdf.numero(r1(d)) + (r1(d).compareTo(BigDecimal.ONE) == 0 ? " punto" : " puntos");
    }

    private static BigDecimal redondear(BigDecimal v, boolean pesos) {
        return pesos ? r2(v) : r1(v);
    }

    static BigDecimal r1(BigDecimal v) {
        return v == null ? null : v.setScale(1, RoundingMode.HALF_UP);
    }

    static BigDecimal r2(BigDecimal v) {
        return v == null ? null : v.setScale(2, RoundingMode.HALF_UP);
    }
}
