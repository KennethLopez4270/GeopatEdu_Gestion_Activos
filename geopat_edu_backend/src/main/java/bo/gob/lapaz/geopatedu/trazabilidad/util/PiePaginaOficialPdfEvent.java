package bo.gob.lapaz.geopatedu.trazabilidad.util;

import com.lowagie.text.Document;
import com.lowagie.text.ExceptionConverter;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfTemplate;
import com.lowagie.text.pdf.PdfWriter;

import java.awt.Color;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Evento transversal de pie de página anti-adulteración para todos los PDFs oficiales de GEOPAT-EDU (GAMLP).
 * Estampa en todas las páginas:
 * - Izquierda: GEOPAT-EDU · GAMLP | Elaborado por: <usuario> | Ref: <nroDocumento>
 * - Derecha:   Fecha de impresión: dd/MM/yyyy HH:mm | Página X de Y (con total real vía PdfTemplate)
 */
public class PiePaginaOficialPdfEvent extends PdfPageEventHelper {

    private static final DateTimeFormatter PRINT_DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final float FONT_SIZE = 7f;
    private static final float TEMPLATE_WIDTH = 28f;
    private static final Color COLOR_TEXTO = new Color(90, 100, 115);
    private static final Color COLOR_LINEA = new Color(200, 208, 218);

    private final String elaboradoPor;
    private final String referenciaDocumento;
    private final String fechaImpresion;

    private PdfTemplate totalPagesTemplate;
    private BaseFont baseFont;
    private int totalPaginasRenderizadas = 0;

    public PiePaginaOficialPdfEvent(String elaboradoPor, String referenciaDocumento) {
        this.elaboradoPor = truncar(
                (elaboradoPor != null && !elaboradoPor.isBlank()) ? elaboradoPor.trim() : "Sistema GEOPAT-EDU",
                36);
        this.referenciaDocumento = truncar(
                (referenciaDocumento != null && !referenciaDocumento.isBlank()) ? referenciaDocumento.trim() : "DOC-OFICIAL",
                32);
        this.fechaImpresion = LocalDateTime.now().format(PRINT_DATE_FMT);
    }

    @Override
    public void onOpenDocument(PdfWriter writer, Document document) {
        totalPagesTemplate = writer.getDirectContent().createTemplate(TEMPLATE_WIDTH, 12f);
        try {
            baseFont = BaseFont.createFont(BaseFont.HELVETICA, BaseFont.CP1252, BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            throw new ExceptionConverter(e);
        }
    }

    @Override
    public void onEndPage(PdfWriter writer, Document document) {
        int paginaActual = writer.getPageNumber();
        if (paginaActual > totalPaginasRenderizadas) {
            totalPaginasRenderizadas = paginaActual;
        }

        PdfContentByte cb = writer.getDirectContent();
        float left = document.left();
        float right = document.right();
        float yLinea = Math.max(30f, document.bottom() - 12f);
        float yTexto = yLinea - 11f;

        cb.saveState();

        // Línea separadora sutil
        cb.setColorStroke(COLOR_LINEA);
        cb.setLineWidth(0.5f);
        cb.moveTo(left, yLinea);
        cb.lineTo(right, yLinea);
        cb.stroke();

        // Texto izquierdo
        String textoIzq = "GEOPAT-EDU · GAMLP | Elaborado por: " + elaboradoPor + " | Ref: " + referenciaDocumento;
        cb.beginText();
        cb.setFontAndSize(baseFont, FONT_SIZE);
        cb.setColorFill(COLOR_TEXTO);
        cb.setTextMatrix(left, yTexto);
        cb.showText(textoIzq);
        cb.endText();

        // Texto derecho + espacio reservado para el total de páginas (PdfTemplate)
        String textoDer = "Fecha de impresión: " + fechaImpresion + " | Página " + paginaActual + " de ";
        float anchoDer = baseFont.getWidthPoint(textoDer, FONT_SIZE);
        float xInicioDer = right - anchoDer - TEMPLATE_WIDTH;

        cb.beginText();
        cb.setFontAndSize(baseFont, FONT_SIZE);
        cb.setColorFill(COLOR_TEXTO);
        cb.setTextMatrix(xInicioDer, yTexto);
        cb.showText(textoDer);
        cb.endText();

        cb.addTemplate(totalPagesTemplate, right - TEMPLATE_WIDTH, yTexto);
        cb.restoreState();
    }

    @Override
    public void onCloseDocument(PdfWriter writer, Document document) {
        int totalFinal = totalPaginasRenderizadas > 0
                ? totalPaginasRenderizadas
                : Math.max(1, writer.getPageNumber() - 1);

        totalPagesTemplate.beginText();
        totalPagesTemplate.setFontAndSize(baseFont, FONT_SIZE);
        totalPagesTemplate.setColorFill(COLOR_TEXTO);
        totalPagesTemplate.setTextMatrix(0, 0);
        totalPagesTemplate.showText(String.valueOf(totalFinal));
        totalPagesTemplate.endText();
    }

    private static String truncar(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }
}
