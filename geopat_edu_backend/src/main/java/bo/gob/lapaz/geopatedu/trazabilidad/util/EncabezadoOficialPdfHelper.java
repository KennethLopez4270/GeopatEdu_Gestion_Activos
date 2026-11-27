package bo.gob.lapaz.geopatedu.trazabilidad.util;

import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import lombok.extern.slf4j.Slf4j;

import java.awt.Color;
import java.io.InputStream;

/**
 * Helper institucional reutilizable para construir el encabezado oficial GAMLP
 * de 3 columnas con logos embebidos (Escudo GAMLP a la izquierda y Logo La Paz
 * a la derecha) y texto institucional centrado, con caché en memoria y fallback
 * silencioso ante recursos faltantes.
 */
@Slf4j
public final class EncabezadoOficialPdfHelper {

    public static final String RUTA_ESCUDO_GAMLP = "/img/escudo_gamlp.jpg";
    public static final String RUTA_LOGO_LAPAZ = "/img/logo_lapaz.jpg";

    private static final Color COLOR_PRIMARIO = new Color(20, 50, 90);
    private static final float MAX_LOGO_ANCHO = 74f;
    private static final float MAX_LOGO_ALTO = 48f;

    private static final byte[] ESCUDO_GAMLP_BYTES = cargarRecursoSilencioso(RUTA_ESCUDO_GAMLP);
    private static final byte[] LOGO_LAPAZ_BYTES = cargarRecursoSilencioso(RUTA_LOGO_LAPAZ);

    private EncabezadoOficialPdfHelper() {
    }

    /**
     * Carga un recurso del classpath en memoria sin lanzar excepciones si no existe.
     */
    public static byte[] cargarRecursoSilencioso(String rutaClasspath) {
        if (rutaClasspath == null || rutaClasspath.isBlank()) {
            return null;
        }
        try (InputStream is = EncabezadoOficialPdfHelper.class.getResourceAsStream(rutaClasspath)) {
            if (is == null) {
                log.debug("Recurso gráfico PDF no encontrado en classpath (se aplicará fallback de texto): {}", rutaClasspath);
                return null;
            }
            byte[] bytes = is.readAllBytes();
            return bytes.length > 0 ? bytes : null;
        } catch (Exception e) {
            log.warn("No se pudo cargar el recurso gráfico PDF {} (fallback silencioso): {}", rutaClasspath, e.getMessage());
            return null;
        }
    }

    public static boolean tieneEscudoGamlp() {
        return ESCUDO_GAMLP_BYTES != null && ESCUDO_GAMLP_BYTES.length > 0;
    }

    public static boolean tieneLogoLaPaz() {
        return LOGO_LAPAZ_BYTES != null && LOGO_LAPAZ_BYTES.length > 0;
    }

    public static PdfPTable crearEncabezadoInstitucional(String subtituloInstitucional, String tituloDocumento) {
        return crearEncabezadoInstitucional(subtituloInstitucional, tituloDocumento, null);
    }

    public static PdfPTable crearEncabezadoInstitucional(
            String subtituloInstitucional,
            String tituloDocumento,
            String subtituloDocumento) {
        return construirTablaEncabezado(
                ESCUDO_GAMLP_BYTES,
                LOGO_LAPAZ_BYTES,
                subtituloInstitucional,
                tituloDocumento,
                subtituloDocumento);
    }

    /**
     * Variante parametrizable (útil para pruebas de fallback silencioso sin imágenes).
     */
    public static PdfPTable construirTablaEncabezado(
            byte[] bytesIzquierda,
            byte[] bytesDerecha,
            String subtituloInstitucional,
            String tituloDocumento,
            String subtituloDocumento) {
        PdfPTable tabla = new PdfPTable(3);
        tabla.setWidthPercentage(100f);
        try {
            tabla.setWidths(new float[]{18f, 64f, 18f});
        } catch (Exception ignored) {
            // OpenPDF conserva anchos proporcionales si hubiera un error inesperado
        }
        tabla.setSpacingAfter(8f);

        Font fontEntidad = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10.5f, COLOR_PRIMARIO);
        Font fontSubInst = FontFactory.getFont(FontFactory.HELVETICA, 7.6f, Color.DARK_GRAY);
        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.6f, COLOR_PRIMARIO);
        Font fontSubDoc = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.2f, Color.DARK_GRAY);

        // Columna izquierda (~18%): Escudo GAMLP
        tabla.addCell(crearCeldaLogo(bytesIzquierda, Element.ALIGN_LEFT));

        // Columna central (~64%): Membrete y título centrados
        PdfPCell cellCentro = new PdfPCell();
        aplicarBordeInferiorUnico(cellCentro);
        cellCentro.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cellCentro.setHorizontalAlignment(Element.ALIGN_CENTER);
        cellCentro.setPaddingTop(2f);
        cellCentro.setPaddingBottom(6f);
        cellCentro.setPaddingLeft(4f);
        cellCentro.setPaddingRight(4f);

        Paragraph pEntidad = new Paragraph("GOBIERNO AUTÓNOMO MUNICIPAL DE LA PAZ", fontEntidad);
        pEntidad.setAlignment(Element.ALIGN_CENTER);
        pEntidad.setLeading(12f);
        cellCentro.addElement(pEntidad);

        if (subtituloInstitucional != null && !subtituloInstitucional.isBlank()) {
            Paragraph pSub = new Paragraph(subtituloInstitucional.trim(), fontSubInst);
            pSub.setAlignment(Element.ALIGN_CENTER);
            pSub.setLeading(9.5f);
            pSub.setSpacingBefore(1.5f);
            cellCentro.addElement(pSub);
        }

        if (tituloDocumento != null && !tituloDocumento.isBlank()) {
            Paragraph pTit = new Paragraph(tituloDocumento.trim(), fontTitulo);
            pTit.setAlignment(Element.ALIGN_CENTER);
            pTit.setLeading(11.5f);
            pTit.setSpacingBefore(3.5f);
            cellCentro.addElement(pTit);
        }

        if (subtituloDocumento != null && !subtituloDocumento.isBlank()) {
            Paragraph pSubDoc = new Paragraph(subtituloDocumento.trim(), fontSubDoc);
            pSubDoc.setAlignment(Element.ALIGN_CENTER);
            pSubDoc.setLeading(10f);
            pSubDoc.setSpacingBefore(1.5f);
            cellCentro.addElement(pSubDoc);
        }

        tabla.addCell(cellCentro);

        // Columna derecha (~18%): Logo La Paz
        tabla.addCell(crearCeldaLogo(bytesDerecha, Element.ALIGN_RIGHT));

        return tabla;
    }

    private static PdfPCell crearCeldaLogo(byte[] imagenBytes, int alineacionHorizontal) {
        PdfPCell cell = new PdfPCell();
        aplicarBordeInferiorUnico(cell);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        cell.setHorizontalAlignment(alineacionHorizontal);
        cell.setPaddingTop(2f);
        cell.setPaddingBottom(6f);
        cell.setPaddingLeft(2f);
        cell.setPaddingRight(2f);

        if (imagenBytes != null && imagenBytes.length > 0) {
            try {
                Image img = Image.getInstance(imagenBytes);
                img.scaleToFit(MAX_LOGO_ANCHO, MAX_LOGO_ALTO);
                img.setAlignment(alineacionHorizontal);
                cell.addElement(img);
            } catch (Exception e) {
                log.warn("No se pudo incrustar imagen de logo en encabezado PDF (fallback silencioso): {}", e.getMessage());
            }
        }
        return cell;
    }

    private static void aplicarBordeInferiorUnico(PdfPCell cell) {
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderWidthBottom(1.2f);
        cell.setBorderColorBottom(COLOR_PRIMARIO);
    }
}
