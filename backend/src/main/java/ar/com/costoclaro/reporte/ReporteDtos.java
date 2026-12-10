package ar.com.costoclaro.reporte;

import java.math.BigDecimal;
import java.util.List;

/**
 * Historia #27. Todos los reportes comparten esta forma: indicadores, un gráfico, una tabla y notas. Así la vista previa,
 * el PDF y el Excel se arman de la misma manera para los seis reportes.
 */
public final class ReporteDtos {

    private ReporteDtos() {
    }

    public enum TipoReporte { COSTOS, RENTABILIDAD, EVOLUCION, EQUILIBRIO, INSUMOS, GASTOS }

    public enum TipoColumna { TEXTO, PESOS, PORCENTAJE, NUMERO }

    public enum TipoGrafico { BARRAS, APILADO, LINEA }

    public record Columna(String titulo, TipoColumna tipo) {
    }

    public record Serie(String nombre, List<BigDecimal> valores) {
    }

    /** {@code referencia} dibuja una línea de referencia (por ejemplo, el margen mínimo); {@code destacados} marca barras. */
    public record Grafico(TipoGrafico tipo, String titulo, String unidad, List<String> etiquetas, List<Serie> series,
                          BigDecimal referencia, String referenciaTexto, List<Boolean> destacados) {
    }

    public record Indicador(String titulo, String valor) {
    }

    /** {@code filasTotal} son los índices de las filas que se muestran en negrita (totales). */
    public record Reporte(TipoReporte tipo, String titulo, String subtitulo, List<Indicador> indicadores, Grafico grafico,
                          List<Columna> columnas, List<List<Object>> filas, List<Integer> filasTotal, List<String> notas) {
    }

    /** Filtros (criterio 2). Períodos con formato AAAA-MM; {@code mezcla} es "idProducto:porcentaje,...". */
    public record Filtros(String desde, String hasta, Long categoriaId, Long productoId, String categoriaInsumo, String mezcla) {
    }
}
