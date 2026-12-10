package ar.com.costoclaro.producto;

import static ar.com.costoclaro.comun.DocumentoPdf.numero;
import static ar.com.costoclaro.comun.DocumentoPdf.pesos;
import static ar.com.costoclaro.comun.DocumentoPdf.porcentaje;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import ar.com.costoclaro.comun.DocumentoPdf;
import ar.com.costoclaro.comun.Membrete;
import ar.com.costoclaro.producto.ProductoDtos.Costeo;
import ar.com.costoclaro.producto.ProductoDtos.CosteoPresentacion;
import ar.com.costoclaro.producto.ProductoDtos.HojaCostos;
import ar.com.costoclaro.producto.ProductoDtos.LineaIngrediente;
import ar.com.costoclaro.producto.ProductoDtos.LineaManoObra;

/** Historia #21, criterio 6: hoja de costos en PDF con el logo de la empresa y la fecha. */
public final class HojaCostosPdf {

    private HojaCostosPdf() {
    }

    /** Componente del costo unitario: nombre, importe por lote (puede ser null) e importe por unidad. */
    record Componente(String nombre, BigDecimal porLote, BigDecimal porUnidad) {
    }

    public static byte[] generar(HojaCostos h, Long presentacionId, Membrete membrete) {
        Costeo c = h.costeo();
        CosteoPresentacion p = c.presentaciones().stream().filter(x -> x.id() != null && x.id().equals(presentacionId)).findFirst()
                .orElse(c.presentaciones().isEmpty() ? null : c.presentaciones().get(0));
        boolean semi = h.tipo() == TipoProducto.SEMIELABORADO;

        String titulo = "Hoja de costos · " + h.nombre() + (p != null && !semi ? " · " + p.nombre() : "");
        DocumentoPdf doc = new DocumentoPdf(membrete, titulo);
        doc.subtitulo(h.categoria() + (h.codigo() != null ? " · Código " + h.codigo() : "")
                + (h.fechaCalculo() != null ? " · Costos actualizados al " + DocumentoPdf.fecha(h.fechaCalculo().toLocalDate()) : ""));

        if (c.unidadesUtiles() == null) {
            doc.texto("Todavía no se pudo calcular el costo de este producto: " + String.join(" ", c.avisos()));
            return doc.generar();
        }

        // Indicadores (criterio 1)
        List<String[]> ind = new ArrayList<>();
        if (semi) {
            ind.add(new String[] { "Costo unitario", "$ " + pesos(c.costoUnitario()), "por unidad de rendimiento" });
            ind.add(new String[] { "Unidades útiles por lote", numero(BigDecimal.valueOf(c.unidadesUtiles())), null });
        } else if (p != null) {
            ind.add(new String[] { "Costo unitario", "$ " + pesos(p.costoTotal()), null });
            ind.add(new String[] { "Precio sugerido s/IVA", "$ " + pesos(p.precioSugerido()), "margen " + porcentaje(c.margen()) });
            ind.add(new String[] { "Precio sugerido c/IVA", "$ " + pesos(p.precioSugeridoConIva()), "IVA " + porcentaje(c.iva()) });
            ind.add(new String[] { "Margen real", porcentaje(p.margenReal()), "Mínimo: " + porcentaje(c.margenMinimo()) });
        }
        doc.indicadores(ind);

        // Desglose por lote y por unidad (criterio 3)
        List<Componente> comp = componentes(c, p, semi);
        BigDecimal total = comp.stream().map(Componente::porUnidad).reduce(BigDecimal.ZERO, BigDecimal::add);
        List<List<String>> filas = new ArrayList<>();
        for (Componente k : comp) {
            filas.add(List.of(k.nombre(), k.porLote() == null ? "—" : pesos(k.porLote()), pesos(k.porUnidad()), participacion(k.porUnidad(), total)));
        }
        filas.add(List.of("**Total", "—", pesos(semi ? c.costoUnitario() : p.costoTotal()), "100 %"));
        doc.seccion("Composición y desglose del costo");
        doc.tabla(List.of("Componente", "Por lote ($)", "Por unidad ($)", "Participación"), new float[] { 3, 2, 2, 1.5f },
                new boolean[] { false, true, true, true }, filas);
        doc.nota("Lote: " + numero(h.rendimiento()) + " " + h.unidadRendimiento() + " − " + porcentaje(h.mermaProceso())
                + " de merma = " + c.unidadesUtiles() + " unidades útiles. Gastos indirectos: $ " + pesos(c.tasaIndirectos())
                + " por hora de mano de obra.");

        // Detalle de ingredientes (criterio 4)
        doc.seccion("Materia prima por lote");
        List<List<String>> ingr = new ArrayList<>();
        for (LineaIngrediente i : c.ingredientes()) {
            ingr.add(List.of(i.nombre() + (i.semielaborado() ? " (semielaborado)" : ""), numero(i.cantidad()) + " " + i.unidad(),
                    pesos(i.precioUnitario()), porcentaje(i.merma()), pesos(i.costo())));
        }
        ingr.add(List.of("**Total materia prima", "", "", "", pesos(c.materiaPrima())));
        doc.tabla(List.of("Ingrediente", "Cantidad", "Precio unit. ($)", "Merma", "Costo ($)"), new float[] { 3.5f, 1.6f, 1.6f, 1, 1.6f },
                new boolean[] { false, true, true, true, true }, ingr);

        doc.seccion("Mano de obra y energía por lote");
        List<List<String>> mo = new ArrayList<>();
        for (LineaManoObra m : c.manoObra()) {
            mo.add(List.of(m.puesto(), numero(m.horas()) + " h × $ " + pesos(m.costoHora()), pesos(m.costo())));
        }
        mo.add(List.of("Energía (electricidad y gas)", "", pesos(c.energia())));
        doc.tabla(List.of("Concepto", "Detalle", "Costo ($)"), new float[] { 3, 3, 1.6f }, new boolean[] { false, false, true }, mo);

        if (!semi && p != null && p.precioVenta() != null) {
            doc.seccion("Precio vigente");
            doc.texto("Minorista: $ " + pesos(p.precioVenta()) + " s/IVA ($ " + pesos(p.precioVentaConIva()) + " c/IVA)"
                    + (p.precioMayorista() != null ? " · Mayorista: $ " + pesos(p.precioMayorista()) + " s/IVA" : "")
                    + (p.fechaPrecio() != null ? " · Vigente desde el " + DocumentoPdf.fecha(p.fechaPrecio()) : ""));
        }
        if (!h.insumosDesactualizados().isEmpty()) {
            doc.nota("Atención: estos insumos tienen el precio desactualizado (más de " + h.diasDesactualizado() + " días): "
                    + String.join(", ", h.insumosDesactualizados()) + ".");
        }
        return doc.generar();
    }

    /** Componentes por unidad. En semielaborados no hay envase y la "unidad" es la de rendimiento. */
    static List<Componente> componentes(Costeo c, CosteoPresentacion p, boolean semi) {
        List<Componente> l = new ArrayList<>();
        if (semi) {
            BigDecimal u = BigDecimal.valueOf(c.unidadesUtiles());
            l.add(new Componente("Materia prima", c.materiaPrima(), c.materiaPrima().divide(u, 2, RoundingMode.HALF_UP)));
            l.add(new Componente("Mano de obra", c.manoObraTotal(), c.manoObraTotal().divide(u, 2, RoundingMode.HALF_UP)));
            l.add(new Componente("Energía", c.energia(), c.energia().divide(u, 2, RoundingMode.HALF_UP)));
            l.add(new Componente("Gastos indirectos", null, c.costoIndirectoUnitario().setScale(2, RoundingMode.HALF_UP)));
            return l;
        }
        l.add(new Componente("Materia prima", c.materiaPrima(), p.materiaPrima()));
        l.add(new Componente("Mano de obra", c.manoObraTotal(), p.manoObra()));
        l.add(new Componente("Energía", c.energia(), p.energia()));
        l.add(new Componente("Envase", null, p.costoEnvase()));
        l.add(new Componente("Gastos indirectos", null, p.costoIndirecto()));
        return l;
    }

    private static String participacion(BigDecimal parte, BigDecimal total) {
        if (total.signum() == 0) return "—";
        return porcentaje(parte.multiply(new BigDecimal("100")).divide(total, 1, RoundingMode.HALF_UP));
    }
}
