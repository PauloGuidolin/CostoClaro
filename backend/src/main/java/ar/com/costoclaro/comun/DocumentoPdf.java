package ar.com.costoclaro.comun;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

/**
 * Arma documentos PDF con el estilo de CostoClaro usando OpenPDF: membrete con logo y datos de la empresa, títulos,
 * tablas e indicadores. Uso: {@code new DocumentoPdf(membrete, "Lista de precios").tabla(...).generar()}.
 */
public final class DocumentoPdf {

    /** Verde de la marca (mismo que el tema del frontend). */
    public static final Color VERDE = new Color(0x1B, 0x6E, 0x5A);
    private static final Color GRIS_CLARO = new Color(0xF2, 0xF4, 0xF3);
    private static final Color GRIS = new Color(0x6B, 0x72, 0x80);

    private static final Font TITULO = new Font(Font.HELVETICA, 16, Font.BOLD, VERDE);
    private static final Font SUBTITULO = new Font(Font.HELVETICA, 10, Font.NORMAL, GRIS);
    private static final Font SECCION = new Font(Font.HELVETICA, 11, Font.BOLD, Color.BLACK);
    private static final Font NORMAL = new Font(Font.HELVETICA, 9, Font.NORMAL, Color.BLACK);
    private static final Font NEGRITA = new Font(Font.HELVETICA, 9, Font.BOLD, Color.BLACK);
    private static final Font ENCABEZADO = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
    private static final Font EMPRESA = new Font(Font.HELVETICA, 13, Font.BOLD, Color.BLACK);
    private static final Font PEQUENA = new Font(Font.HELVETICA, 8, Font.NORMAL, GRIS);
    private static final Font INDICADOR = new Font(Font.HELVETICA, 14, Font.BOLD, VERDE);

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DecimalFormatSymbols AR = new DecimalFormatSymbols(Locale.forLanguageTag("es-AR"));

    private final ByteArrayOutputStream salida = new ByteArrayOutputStream();
    private final Document documento;

    public DocumentoPdf(Membrete membrete, String titulo) {
        this(membrete, titulo, false);
    }

    public DocumentoPdf(Membrete membrete, String titulo, boolean apaisado) {
        documento = new Document(apaisado ? PageSize.A4.rotate() : PageSize.A4, 36, 36, 36, 42);
        try {
            PdfWriter writer = PdfWriter.getInstance(documento, salida);
            writer.setPageEvent(new PiePagina());
            documento.addTitle(titulo);
            documento.addCreator("CostoClaro");
            documento.open();
            membrete(membrete);
            Paragraph t = new Paragraph(titulo, TITULO);
            t.setSpacingBefore(10);
            documento.add(t);
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF", e);
        }
    }

    // ---------- Contenido ----------

    public DocumentoPdf subtitulo(String texto) {
        return agregar(new Paragraph(texto, SUBTITULO));
    }

    public DocumentoPdf seccion(String texto) {
        Paragraph p = new Paragraph(texto, SECCION);
        p.setSpacingBefore(12);
        p.setSpacingAfter(4);
        return agregar(p);
    }

    public DocumentoPdf texto(String texto) {
        return agregar(new Paragraph(texto, NORMAL));
    }

    public DocumentoPdf nota(String texto) {
        Paragraph p = new Paragraph(texto, PEQUENA);
        p.setSpacingBefore(4);
        return agregar(p);
    }

    /** Fila de tarjetas con un título chico y un valor grande (indicadores). */
    public DocumentoPdf indicadores(List<String[]> tituloValor) {
        PdfPTable t = new PdfPTable(tituloValor.size());
        t.setWidthPercentage(100);
        t.setSpacingBefore(10);
        for (String[] tv : tituloValor) {
            PdfPCell c = new PdfPCell();
            c.setBackgroundColor(GRIS_CLARO);
            c.setBorderColor(Color.WHITE);
            c.setBorderWidth(3);
            c.setPadding(8);
            c.addElement(new Paragraph(tv[0], PEQUENA));
            c.addElement(new Paragraph(tv[1], INDICADOR));
            if (tv.length > 2 && tv[2] != null) c.addElement(new Paragraph(tv[2], PEQUENA));
            t.addCell(c);
        }
        return agregar(t);
    }

    /**
     * Tabla con encabezado verde. {@code anchos} son proporciones relativas; {@code derecha[i]} alinea la columna a la
     * derecha (importes). Las filas que empiezan con "**" se muestran en negrita (totales).
     */
    public DocumentoPdf tabla(List<String> encabezados, float[] anchos, boolean[] derecha, List<List<String>> filas) {
        PdfPTable t = new PdfPTable(anchos);
        t.setWidthPercentage(100);
        t.setHeaderRows(1);
        t.setSpacingBefore(4);
        for (int i = 0; i < encabezados.size(); i++) {
            PdfPCell c = new PdfPCell(new Phrase(encabezados.get(i), ENCABEZADO));
            c.setBackgroundColor(VERDE);
            c.setBorderColor(VERDE);
            c.setPadding(5);
            c.setHorizontalAlignment(derecha[i] ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
            t.addCell(c);
        }
        boolean par = false;
        for (List<String> fila : filas) {
            boolean total = !fila.isEmpty() && fila.get(0) != null && fila.get(0).startsWith("**");
            for (int i = 0; i < fila.size(); i++) {
                String v = fila.get(i) == null ? "" : fila.get(i);
                if (i == 0 && total) v = v.substring(2);
                PdfPCell c = new PdfPCell(new Phrase(v, total ? NEGRITA : NORMAL));
                c.setPadding(4);
                c.setBorder(Rectangle.BOTTOM);
                c.setBorderColor(new Color(0xE5, 0xE7, 0xEB));
                if (par) c.setBackgroundColor(new Color(0xFA, 0xFB, 0xFA));
                c.setHorizontalAlignment(derecha[i] ? Element.ALIGN_RIGHT : Element.ALIGN_LEFT);
                t.addCell(c);
            }
            par = !par;
        }
        return agregar(t);
    }

    /** Dos bloques lado a lado (por ejemplo, una tabla y una lista de valores). */
    public DocumentoPdf columnas(Element izquierda, Element derecha, float[] anchos) {
        PdfPTable t = new PdfPTable(anchos);
        t.setWidthPercentage(100);
        PdfPCell a = new PdfPCell();
        a.setBorder(Rectangle.NO_BORDER);
        a.setPaddingRight(10);
        a.addElement(izquierda);
        PdfPCell b = new PdfPCell();
        b.setBorder(Rectangle.NO_BORDER);
        b.addElement(derecha);
        t.addCell(a);
        t.addCell(b);
        return agregar(t);
    }

    public byte[] generar() {
        documento.close();
        return salida.toByteArray();
    }

    // ---------- Formatos ----------

    /** 1427.5 → "1.427,50" */
    public static String pesos(BigDecimal v) {
        return v == null ? "—" : new DecimalFormat("#,##0.00", AR).format(v);
    }

    /** 35.5 → "35,5 %" */
    public static String porcentaje(BigDecimal v) {
        return v == null ? "—" : new DecimalFormat("#,##0.#", AR).format(v) + " %";
    }

    /** 0.5 → "0,5" */
    public static String numero(BigDecimal v) {
        return v == null ? "—" : new DecimalFormat("#,##0.###", AR).format(v);
    }

    public static String fecha(LocalDate f) {
        return f == null ? "—" : f.format(FECHA);
    }

    // ---------- Internos ----------

    private DocumentoPdf agregar(Element e) {
        try {
            documento.add(e);
        } catch (DocumentException ex) {
            throw new IllegalStateException("No se pudo generar el PDF", ex);
        }
        return this;
    }

    private void membrete(Membrete m) throws DocumentException {
        Image img = null;
        if (m.logo() != null) {
            try {
                img = Image.getInstance(m.logo());
                img.scaleToFit(60, 48);
            } catch (Exception e) {
                img = null; // logo dañado o en un formato no soportado: el documento sale igual, sin logo
            }
        }
        // Sin logo, los datos de la empresa arrancan desde el margen izquierdo
        PdfPTable t = new PdfPTable(img != null ? new float[] { 1.2f, 4f, 2.2f } : new float[] { 5.2f, 2.2f });
        t.setWidthPercentage(100);
        if (img != null) {
            PdfPCell logo = new PdfPCell();
            logo.setBorder(Rectangle.NO_BORDER);
            logo.setVerticalAlignment(Element.ALIGN_MIDDLE);
            logo.addElement(img);
            t.addCell(logo);
        }

        PdfPCell datos = new PdfPCell();
        datos.setBorder(Rectangle.NO_BORDER);
        datos.addElement(new Paragraph(m.razonSocial(), EMPRESA));
        if (m.cuit() != null) datos.addElement(new Paragraph("CUIT " + m.cuitFormateado() + " · " + m.condicionIvaTexto(), PEQUENA));
        if (m.domicilio() != null) datos.addElement(new Paragraph(m.domicilio(), PEQUENA));
        t.addCell(datos);

        PdfPCell emision = new PdfPCell();
        emision.setBorder(Rectangle.NO_BORDER);
        Paragraph f = new Paragraph("Emitido el " + fecha(m.fecha()), PEQUENA);
        f.setAlignment(Element.ALIGN_RIGHT);
        emision.addElement(f);
        t.addCell(emision);

        documento.add(t);
        Paragraph linea = new Paragraph(new Chunk(new com.lowagie.text.pdf.draw.LineSeparator(1.2f, 100, VERDE, Element.ALIGN_CENTER, -4)));
        documento.add(linea);
    }

    /** Pie con "Generado con CostoClaro" y número de página. */
    private static final class PiePagina extends com.lowagie.text.pdf.PdfPageEventHelper {
        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            var cb = writer.getDirectContent();
            com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                    new Phrase("Generado con CostoClaro", PEQUENA), document.left(), document.bottom() - 18, 0);
            com.lowagie.text.pdf.ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT,
                    new Phrase("Página " + writer.getPageNumber(), PEQUENA), document.right(), document.bottom() - 18, 0);
        }
    }
}
