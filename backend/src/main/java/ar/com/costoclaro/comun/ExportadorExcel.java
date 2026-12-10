package ar.com.costoclaro.comun;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

/** Genera planillas .xlsx (membrete opcional + encabezado + filas) con Apache POI. */
public final class ExportadorExcel {

    private ExportadorExcel() {
    }

    public static byte[] generar(String nombreHoja, List<String> encabezados, List<List<Object>> filas) {
        return generar(nombreHoja, null, null, encabezados, filas);
    }

    /**
     * Igual que {@link #generar(String, List, List)} pero con un membrete arriba: logo, razón social, CUIT, domicilio,
     * título y fecha de emisión (historias #23 y #27).
     */
    public static byte[] generar(String nombreHoja, Membrete membrete, String titulo, List<String> encabezados, List<List<Object>> filas) {
        try (XSSFWorkbook libro = new XSSFWorkbook(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Sheet hoja = libro.createSheet(nombreHoja);
            int inicio = membrete == null ? 0 : membrete(libro, hoja, membrete, titulo);

            Font negrita = libro.createFont();
            negrita.setBold(true);
            CellStyle estiloEncabezado = libro.createCellStyle();
            estiloEncabezado.setFont(negrita);
            estiloEncabezado.setFillForegroundColor(IndexedColors.LIGHT_TURQUOISE.getIndex());
            estiloEncabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            CellStyle estiloImporte = libro.createCellStyle();
            estiloImporte.setDataFormat(libro.createDataFormat().getFormat("#,##0.00"));
            CellStyle estiloFecha = libro.createCellStyle();
            estiloFecha.setDataFormat(libro.createDataFormat().getFormat("dd/mm/yyyy"));

            Row encabezado = hoja.createRow(inicio);
            for (int c = 0; c < encabezados.size(); c++) {
                var celda = encabezado.createCell(c);
                celda.setCellValue(encabezados.get(c));
                celda.setCellStyle(estiloEncabezado);
            }

            int r = inicio + 1;
            for (List<Object> fila : filas) {
                Row row = hoja.createRow(r++);
                for (int c = 0; c < fila.size(); c++) {
                    Object valor = fila.get(c);
                    var celda = row.createCell(c);
                    if (valor instanceof BigDecimal n) {
                        celda.setCellValue(n.doubleValue()); // solo para mostrar en la planilla
                        celda.setCellStyle(estiloImporte);
                    } else if (valor instanceof LocalDate f) {
                        celda.setCellValue(f);
                        celda.setCellStyle(estiloFecha);
                    } else if (valor != null) {
                        celda.setCellValue(valor.toString());
                    }
                }
            }
            for (int c = 0; c < encabezados.size(); c++) {
                hoja.setColumnWidth(c, Math.max(12, encabezados.get(c).length() + 4) * 256);
            }
            hoja.setColumnWidth(0, 32 * 256);
            hoja.createFreezePane(0, inicio + 1);

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo generar el archivo Excel", e);
        }
    }

    /** Escribe el membrete en las primeras filas y devuelve la fila donde empieza la tabla. */
    private static int membrete(XSSFWorkbook libro, Sheet hoja, Membrete m, String titulo) {
        // Con logo, los textos van en la columna B; sin logo, desde la A
        int col = 0;
        if (m.logo() != null) {
            try {
                int tipo = m.logo().length > 3 && (m.logo()[0] & 0xFF) == 0x89 ? Workbook.PICTURE_TYPE_PNG : Workbook.PICTURE_TYPE_JPEG;
                int idx = libro.addPicture(m.logo(), tipo);
                ClientAnchor ancla = libro.getCreationHelper().createClientAnchor();
                ancla.setCol1(0);
                ancla.setRow1(0);
                ancla.setCol2(1);
                ancla.setRow2(4);
                ancla.setAnchorType(ClientAnchor.AnchorType.MOVE_DONT_RESIZE);
                hoja.createDrawingPatriarch().createPicture(ancla, idx);
                col = 1;
            } catch (RuntimeException e) {
                col = 0; // logo dañado: se omite
            }
        }
        Font grande = libro.createFont();
        grande.setBold(true);
        grande.setFontHeightInPoints((short) 14);
        CellStyle estiloEmpresa = libro.createCellStyle();
        estiloEmpresa.setFont(grande);
        Font verde = libro.createFont();
        verde.setBold(true);
        verde.setColor(IndexedColors.DARK_TEAL.getIndex());
        CellStyle estiloTitulo = libro.createCellStyle();
        estiloTitulo.setFont(verde);

        celda(hoja, 0, col, m.razonSocial()).setCellStyle(estiloEmpresa);
        celda(hoja, 1, col, "CUIT " + m.cuitFormateado() + " · " + m.condicionIvaTexto());
        celda(hoja, 2, col, m.domicilio() == null ? "" : m.domicilio());
        celda(hoja, 3, col, (titulo == null ? "" : titulo + " · ") + "Emitido el "
                + m.fecha().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))).setCellStyle(estiloTitulo);
        return 5;
    }

    private static org.apache.poi.ss.usermodel.Cell celda(Sheet hoja, int fila, int col, String valor) {
        Row row = hoja.getRow(fila) == null ? hoja.createRow(fila) : hoja.getRow(fila);
        var c = row.createCell(col);
        c.setCellValue(valor);
        return c;
    }
}
