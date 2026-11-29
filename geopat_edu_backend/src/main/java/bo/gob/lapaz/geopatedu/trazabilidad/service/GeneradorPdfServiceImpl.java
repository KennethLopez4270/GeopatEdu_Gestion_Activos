package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.inventario.dto.ReporteAsignacionesFuncionarioDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.DetalleActivoIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.trazabilidad.util.DeclaracionHashUtil;
import bo.gob.lapaz.geopatedu.trazabilidad.util.EncabezadoOficialPdfHelper;
import bo.gob.lapaz.geopatedu.trazabilidad.util.PiePaginaOficialPdfEvent;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class GeneradorPdfServiceImpl implements GeneradorPdfService {

        private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");
        private static final Color COLOR_PRIMARIO = new Color(20, 50, 90);
        private static final Color COLOR_GRIS_FONDO = new Color(245, 247, 250);
        private static final Color COLOR_BORDE = new Color(210, 215, 222);

        @Override
        public byte[] generarPdfDeclaracionJurada(DeclaracionJurada declaracion,
                        List<DetalleDeclaracionActivo> detalles) {
                log.info("Generando PDF institucional en tamaño Carta para Declaración Jurada UUID: {}",
                                declaracion != null ? declaracion.getCodigoVerificacionUuid() : "N/A");

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 40, 40, 40, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String refDj = declaracion != null && declaracion.getCodigoVerificacionUuid() != null
                                        ? "DJ-" + declaracion.getCodigoVerificacionUuid().substring(0,
                                                        Math.min(8, declaracion.getCodigoVerificacionUuid().length()))
                                        : "DJ-OFICIAL";
                        String elabDj = declaracion != null && declaracion.getUsuarioDirector() != null
                                        ? "Director ID #" + declaracion.getUsuarioDirector()
                                        : "GEOPAT-EDU";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elabDj, refDj));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        // 1. Encabezado Institucional con Logos Oficiales GAMLP
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL",
                                        "ACTA DE DECLARACIÓN JURADA DE INVENTARIO Y CUSTODIA ESCOLAR"));

                        // 2. Metadatos de la Declaración
                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(12f);

                        SieInfraestructura infra = declaracion != null ? declaracion.getSieInfraestructura() : null;
                        String sieTexto = infra != null
                                        ? (infra.getNombreEdificio() != null ? infra.getNombreEdificio() : "SIE") +
                                                        " ("
                                                        + (infra.getCodigoSieInfraestructura() != null
                                                                        ? infra.getCodigoSieInfraestructura()
                                                                        : "N/A")
                                                        + ")"
                                        : "No especificado";

                        String uuid = declaracion != null && declaracion.getCodigoVerificacionUuid() != null
                                        ? declaracion.getCodigoVerificacionUuid()
                                        : "N/A";
                        String director = declaracion != null && declaracion.getUsuarioDirector() != null
                                        ? "ID #" + declaracion.getUsuarioDirector()
                                        : "N/A";
                        String tipoActa = declaracion != null ? formatearTipoActa(declaracion.getTipoActa())
                                        : "Ordinaria";
                        String fechaEmision = declaracion != null && declaracion.getFechaFirmaDigital() != null
                                        ? declaracion.getFechaFirmaDigital().format(DATE_TIME_FORMATTER)
                                        : "N/A";
                        int totalActivos = detalles != null ? detalles.size()
                                        : (declaracion != null && declaracion.getTotalActivosValidados() != null
                                                        ? declaracion.getTotalActivosValidados()
                                                        : 0);
                        int totalExclusivo = 0;
                        int totalCompartido = 0;
                        if (detalles != null) {
                                for (DetalleDeclaracionActivo det : detalles) {
                                        ActivoFijo act = det.getActivoFijo();
                                        Ambiente a = act != null ? act.getAmbiente() : null;
                                        boolean comp = a != null && (Integer.valueOf(2).equals(a.getTipoUso())
                                                        || a.getUnidadEducativa() == null);
                                        if (comp)
                                                totalCompartido++;
                                        else
                                                totalExclusivo++;
                                }
                        }

                        agregarCeldaMeta(metaTable, "Código Verificación UUID:", uuid, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Edificio Escolar (Predio):", sieTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Director Custodio:", director, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Tipo de Acta:", tipoActa, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha de Emisión:", fechaEmision, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Total Activos Validados:", String.valueOf(totalActivos), fontBold,
                                        fontRegular);
                        agregarCeldaMeta(metaTable, "Activos de Uso Exclusivo:", String.valueOf(totalExclusivo),
                                        fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Activos de Uso Compartido:", String.valueOf(totalCompartido),
                                        fontBold, fontRegular);

                        document.add(metaTable);

                        // 3. Tabla de Activos Verificados Físicamente (7 columnas)
                        PdfPTable tablaActivos = new PdfPTable(7);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 4f, 16f, 26f, 16f, 14f, 12f, 12f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSpacingAfter(15f);

                        String[] headers = { "N°", "Código Patrimonial", "Nombre del Bien", "Ambiente",
                                        "Régimen de Uso", "Estado Físico", "En Uso / Operativo" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(5f);
                                tablaActivos.addCell(cell);
                        }

                        if (detalles != null && !detalles.isEmpty()) {
                                int index = 1;
                                for (DetalleDeclaracionActivo det : detalles) {
                                        ActivoFijo activo = det.getActivoFijo();
                                        String codigoPatrimonial = activo != null
                                                        && activo.getCodigoPatrimonial() != null
                                                                        ? activo.getCodigoPatrimonial()
                                                                        : "N/A";

                                        CatalogoBien cat = activo != null ? activo.getCatalogoBien() : null;
                                        String nombreBien = cat != null && cat.getNombreBien() != null
                                                        ? cat.getNombreBien()
                                                        : "Bien sin catalogar";

                                        Ambiente amb = activo != null ? activo.getAmbiente() : null;
                                        String nombreAmbiente = amb != null && amb.getNombreAmbiente() != null
                                                        ? amb.getNombreAmbiente()
                                                        : "Sin asignar";

                                        boolean esComp = amb != null && (Integer.valueOf(2).equals(amb.getTipoUso())
                                                        || amb.getUnidadEducativa() == null);
                                        String regimenTexto = esComp ? "USO COMPARTIDO" : "USO EXCLUSIVO";

                                        String estadoFisico = formatearEstadoFisico(det.getEstadoFisicoAlFirmar());
                                        boolean enUso = det.getEsOperativoAlFirmar() != null
                                                        ? det.getEsOperativoAlFirmar()
                                                        : true;
                                        String operativoTexto = enUso ? "SÍ (EN USO)" : "NO (FUERA DE USO)";

                                        Color filaColor = (index % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;

                                        agregarCeldaFila(tablaActivos, String.valueOf(index++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, codigoPatrimonial, Element.ALIGN_CENTER,
                                                        fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos, nombreBien, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, nombreAmbiente, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, regimenTexto, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, estadoFisico, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, operativoTexto, Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                }
                        } else {
                                PdfPCell emptyCell = new PdfPCell(new Phrase(
                                                "No se registraron activos en esta declaración jurada.", fontRegular));
                                emptyCell.setColspan(7);
                                emptyCell.setPadding(10f);
                                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(emptyCell);
                        }

                        document.add(tablaActivos);

                        // 4. Cláusula normativa Art. 148° D.S. N° 0181 (NB-SABS) y Ley N° 1178 (SAFCO)
                        Paragraph pClausula = new Paragraph(
                                        "DECLARACIÓN DE RESPONSABILIDAD PATRIMONIAL: En cumplimiento del Art. 148° del Decreto Supremo N° 0181 "
                                                        + "(Normas Básicas del Sistema de Administración de Bienes y Servicios — NB-SABS) y la Ley N° 1178 "
                                                        + "(SAFCO), el funcionario suscrito asume la custodia, conservación y salvaguarda de los bienes muebles "
                                                        + "declarados en la presente acta.\n"
                                                        + "CLÁUSULA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO: En caso de cesación de funciones, "
                                                        + "rotación o traslado, la autoridad custodio se obliga a efectuar la entrega formal mediante Acta de "
                                                        + "Relevo de Custodia homologada por la Unidad de Bienes Muebles (UBM).",
                                        fontRegular);
                        pClausula.setAlignment(Element.ALIGN_JUSTIFIED);
                        pClausula.setSpacingAfter(10f);
                        document.add(pClausula);

                        // 5. Recuadros de Firma y Sello Físico
                        PdfPTable firmasTable = new PdfPTable(2);
                        firmasTable.setWidthPercentage(100f);
                        firmasTable.setWidths(new float[] { 50f, 50f });
                        firmasTable.setSpacingBefore(10f);
                        firmasTable.setSpacingAfter(12f);

                        PdfPCell cellFirmaDirector = new PdfPCell();
                        cellFirmaDirector.setBorder(PdfPCell.NO_BORDER);
                        cellFirmaDirector.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pFirmaDir = new Paragraph("\n\n\n_________________________________________\n" +
                                        "FIRMA Y SELLO REDONDO\n" +
                                        "DIRECTOR(A) UNIDAD EDUCATIVA (CUSTODIO)\n" +
                                        director, fontBold);
                        pFirmaDir.setAlignment(Element.ALIGN_CENTER);
                        cellFirmaDirector.addElement(pFirmaDir);
                        firmasTable.addCell(cellFirmaDirector);

                        PdfPCell cellFirmaUbm = new PdfPCell();
                        cellFirmaUbm.setBorder(PdfPCell.NO_BORDER);
                        cellFirmaUbm.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pFirmaUbm = new Paragraph("\n\n\n_________________________________________\n" +
                                        "FIRMA Y SELLO DE RECEPCIÓN\n" +
                                        "UNIDAD DE BIENES MUEBLES (UBM)\n" +
                                        "DIRECCIÓN DE ADMINISTRACIÓN GENERAL — GAMLP", fontBold);
                        pFirmaUbm.setAlignment(Element.ALIGN_CENTER);
                        cellFirmaUbm.addElement(pFirmaUbm);
                        firmasTable.addCell(cellFirmaUbm);

                        document.add(firmasTable);

                        // 6. Leyenda legal de verificación
                        Paragraph pLegal = new Paragraph(
                                        "Documento oficial emitido conforme al Art. 148° del Decreto Supremo N° 0181 (NB-SABS) y la Ley N° 1178 (SAFCO), validado electrónicamente en la plataforma GEOPAT-EDU del GAMLP mediante código de verificación UUID: "
                                                        + uuid,
                                        fontFooter);
                        pLegal.setAlignment(Element.ALIGN_CENTER);
                        document.add(pLegal);

                        document.close();
                        log.info("PDF de Declaración Jurada generado exitosamente (tamaño: {} bytes)", baos.size());
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar PDF de declaración jurada: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar PDF de declaración jurada", e);
                }
        }

        @Override
        public byte[] generarPdfActaMovimiento(HistorialMovimiento movimiento) {
                log.info("Generando PDF en tamaño Carta para Acta de Movimiento ID: {}",
                                movimiento != null ? movimiento.getIdMovimiento() : "N/A");

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 40, 40, 40, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String refMov = movimiento != null && movimiento.getNroResolucionRespaldo() != null
                                        && !movimiento.getNroResolucionRespaldo().isBlank()
                                                        ? movimiento.getNroResolucionRespaldo()
                                                        : ("MOV-" + (movimiento != null
                                                                        && movimiento.getIdMovimiento() != null
                                                                                        ? movimiento.getIdMovimiento()
                                                                                        : "OFICIAL"));
                        String elabMov = movimiento != null && movimiento.getUsuarioAutorizador() != null
                                        ? "Usuario #" + movimiento.getUsuarioAutorizador()
                                        : (movimiento != null && movimiento.getUsuarioEmisor() != null
                                                        ? "Usuario #" + movimiento.getUsuarioEmisor()
                                                        : "UBM - GAMLP");
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elabMov, refMov));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        // 1. Encabezado Institucional con Logos Oficiales GAMLP
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) · SISTEMA GEOPAT-EDU",
                                        "ACTA OFICIAL DE MOVIMIENTO Y TRAZABILIDAD PATRIMONIAL"));

                        // 2. Tabla de Metadatos y Datos del Movimiento
                        PdfPTable table = new PdfPTable(4);
                        table.setWidthPercentage(100f);
                        table.setWidths(new float[] { 24f, 26f, 24f, 26f });
                        table.setSpacingAfter(15f);

                        String uuid = movimiento != null && movimiento.getCodigoVerificacionUuid() != null
                                        ? movimiento.getCodigoVerificacionUuid()
                                        : "N/A";
                        String tipoMovimiento = movimiento != null
                                        ? formatearTipoMovimiento(movimiento.getTipoMovimiento())
                                        : "N/A";
                        String estadoMovimiento = movimiento != null
                                        ? formatearEstadoMovimiento(movimiento.getEstadoMovimiento())
                                        : "N/A";
                        String fecha = movimiento != null && movimiento.getFechaHoraMovimiento() != null
                                        ? movimiento.getFechaHoraMovimiento().format(DATE_TIME_FORMATTER)
                                        : "N/A";

                        ActivoFijo activo = movimiento != null ? movimiento.getActivoFijo() : null;
                        String codPatrimonial = activo != null && activo.getCodigoPatrimonial() != null
                                        ? activo.getCodigoPatrimonial()
                                        : "N/A";

                        CatalogoBien cat = activo != null ? activo.getCatalogoBien() : null;
                        String nombreBien = cat != null && cat.getNombreBien() != null
                                        ? cat.getNombreBien()
                                        : "N/A";

                        Ambiente ambOrigen = movimiento != null ? movimiento.getAmbienteOrigen() : null;
                        String nombreOrigen = ambOrigen != null && ambOrigen.getNombreAmbiente() != null
                                        ? ambOrigen.getNombreAmbiente()
                                        : "N/A";

                        Ambiente ambDestino = movimiento != null ? movimiento.getAmbienteDestino() : null;
                        String nombreDestino = ambDestino != null && ambDestino.getNombreAmbiente() != null
                                        ? ambDestino.getNombreAmbiente()
                                        : "N/A";

                        String emisor = movimiento != null && movimiento.getUsuarioEmisor() != null
                                        ? "ID #" + movimiento.getUsuarioEmisor()
                                        : "N/A";
                        String receptor = movimiento != null && movimiento.getUsuarioReceptor() != null
                                        ? "ID #" + movimiento.getUsuarioReceptor()
                                        : "N/A";
                        String autorizador = movimiento != null && movimiento.getUsuarioAutorizador() != null
                                        ? "ID #" + movimiento.getUsuarioAutorizador()
                                        : "Pendiente";
                        String gps = movimiento != null && movimiento.getCoordenadasGps() != null
                                        ? movimiento.getCoordenadasGps()
                                        : "No georreferenciado";
                        String nroResolucion = movimiento != null && movimiento.getNroResolucionRespaldo() != null
                                        ? movimiento.getNroResolucionRespaldo()
                                        : "S/N";
                        String observaciones = movimiento != null && movimiento.getObservaciones() != null
                                        ? movimiento.getObservaciones()
                                        : "Sin observaciones registradas";

                        agregarCeldaMeta(table, "Código UUID Verificación:", uuid, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Fecha y Hora Registro:", fecha, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Tipo de Movimiento:", tipoMovimiento, fontBold, fontRegular);
                        if (movimiento != null && movimiento.getTipoBaja() != null) {
                                agregarCeldaMeta(table, "Tipo / Motivo de Baja:",
                                                formatearTipoBaja(movimiento.getTipoBaja()), fontBold, fontRegular);
                        }
                        agregarCeldaMeta(table, "Estado del Trámite:", estadoMovimiento, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Código Patrimonial:", codPatrimonial, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Descripción del Bien:", nombreBien, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Ambiente Origen:", nombreOrigen, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Ambiente Destino:", nombreDestino, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Usuario Emisor:", emisor, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Usuario Receptor:", receptor, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Usuario Autorizador:", autorizador, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Coordenadas GPS:", gps, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Nro. Resolución / Respaldo:", nroResolucion, fontBold, fontRegular);
                        agregarCeldaMeta(table, "Observaciones:", observaciones, fontBold, fontRegular);

                        document.add(table);

                        // 3. Tres Recuadros de Firmas (Entregante, Receptor, Visto Bueno UBM)
                        PdfPTable firmasTable = new PdfPTable(3);
                        firmasTable.setWidthPercentage(100f);
                        firmasTable.setWidths(new float[] { 33.3f, 33.3f, 33.3f });
                        firmasTable.setSpacingBefore(20f);
                        firmasTable.setSpacingAfter(20f);

                        PdfPCell cellEntregante = new PdfPCell();
                        cellEntregante.setBorder(PdfPCell.NO_BORDER);
                        cellEntregante.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pEntregante = new Paragraph("\n\n\n_________________________\n" +
                                        "FIRMA Y SELLO\nENTREGANTE", fontBold);
                        pEntregante.setAlignment(Element.ALIGN_CENTER);
                        cellEntregante.addElement(pEntregante);
                        firmasTable.addCell(cellEntregante);

                        PdfPCell cellReceptor = new PdfPCell();
                        cellReceptor.setBorder(PdfPCell.NO_BORDER);
                        cellReceptor.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pReceptor = new Paragraph("\n\n\n_________________________\n" +
                                        "FIRMA Y SELLO\nRECEPTOR", fontBold);
                        pReceptor.setAlignment(Element.ALIGN_CENTER);
                        cellReceptor.addElement(pReceptor);
                        firmasTable.addCell(cellReceptor);

                        PdfPCell cellUbm = new PdfPCell();
                        cellUbm.setBorder(PdfPCell.NO_BORDER);
                        cellUbm.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pUbm = new Paragraph("\n\n\n_________________________\n" +
                                        "SELLO VISTO BUENO\nUNIDAD BIENES MUEBLES", fontBold);
                        pUbm.setAlignment(Element.ALIGN_CENTER);
                        cellUbm.addElement(pUbm);
                        firmasTable.addCell(cellUbm);

                        document.add(firmasTable);

                        // 4. Leyenda y Cláusula de Validación Legal (D.S. 181 Art. 148° / Ley N° 1178)
                        Paragraph pNormativa = new Paragraph(
                                        "MARCO NORMATIVO: El presente movimiento se registra en cumplimiento del Art. 148° del D.S. 181 "
                                                        +
                                                        "(Normas Básicas del Sistema de Administración de Bienes y Servicios - NB-SABS) y la Ley N° 1178 (SAFCO) "
                                                        +
                                                        "de Administración y Control Gubernamentales. El servidor público custodio es responsable del uso, resguardo y conservación del bien asignado.",
                                        fontFooter);
                        pNormativa.setAlignment(Element.ALIGN_JUSTIFIED);
                        pNormativa.setSpacingAfter(6f);
                        document.add(pNormativa);

                        Paragraph pLegal = new Paragraph(
                                        "Acta oficial generada por el Sistema GEOPAT-EDU (GAMLP). Respaldo inmutable con código de verificación UUID: "
                                                        + uuid,
                                        fontFooter);
                        pLegal.setAlignment(Element.ALIGN_CENTER);
                        document.add(pLegal);

                        document.close();
                        log.info("PDF de Acta de Movimiento generado exitosamente (tamaño: {} bytes)", baos.size());
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar PDF de acta de movimiento: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar PDF de acta de movimiento", e);
                }
        }

        @Override
        public byte[] generarPdfActaRelevo(HistorialMovimiento movimiento, UnidadEducativa ue, Usuario saliente,
                        Usuario entrante, List<ActivoFijo> activos) {
                return generarPdfActaRelevo(movimiento, ue, saliente, entrante, activos,
                                java.util.Collections.emptySet());
        }

        @Override
        public byte[] generarPdfActaRelevo(HistorialMovimiento movimiento, UnidadEducativa ue, Usuario saliente,
                        Usuario entrante, List<ActivoFijo> activos, java.util.Set<Integer> idsActivosEnBaja) {
                log.info("Generando Acta Oficial de Entrega-Recepción y Conformidad de Custodia para Relevo UUID: {}",
                                movimiento != null ? movimiento.getCodigoVerificacionUuid() : "N/A");

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 36, 36, 36, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        java.time.LocalDateTime fechaBaseRel = (movimiento != null
                                        && movimiento.getFechaHoraMovimiento() != null)
                                                        ? movimiento.getFechaHoraMovimiento()
                                                        : java.time.LocalDateTime.now();
                        int numCorrelativoRel = 0;
                        if (movimiento != null && movimiento.getIdMovimiento() != null
                                        && movimiento.getIdMovimiento() > 0) {
                                numCorrelativoRel = movimiento.getIdMovimiento();
                        } else if (movimiento != null && movimiento.getCodigoVerificacionUuid() != null
                                        && movimiento.getCodigoVerificacionUuid().startsWith("RELEVO_EXP_")) {
                                try {
                                        numCorrelativoRel = Integer.parseInt(movimiento.getCodigoVerificacionUuid()
                                                        .replace("RELEVO_EXP_", "").trim());
                                } catch (NumberFormatException ignored) {
                                }
                        }
                        String nroActaRel = String.format("ACTA-REL-%d-%05d", fechaBaseRel.getYear(),
                                        numCorrelativoRel);
                        String refRel = movimiento != null && movimiento.getNroResolucionRespaldo() != null
                                        && !movimiento.getNroResolucionRespaldo().isBlank()
                                                        ? movimiento.getNroResolucionRespaldo()
                                                        : nroActaRel;
                        String elabRel = saliente != null
                                        ? ((saliente.getNombres() != null ? saliente.getNombres() : "") + " "
                                                        + (saliente.getApellidos() != null ? saliente.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "UBM - GAMLP";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elabRel, refRel));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontLegal = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.DARK_GRAY);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        // 1. Membrete Institucional GAMLP con Logos Oficiales
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL",
                                        "ACTA OFICIAL DE ENTREGA-RECEPCIÓN Y CONFORMIDAD DE CUSTODIA PATRIMONIAL"));

                        // 2. Metadatos del Trámite
                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(12f);

                        String sieTexto = (ue != null && ue.getSieInfraestructura() != null)
                                        ? (ue.getSieInfraestructura().getNombreEdificio() != null
                                                        ? ue.getSieInfraestructura().getNombreEdificio()
                                                        : "SIE") +
                                                        " (" + ue.getSieInfraestructura().getCodigoSieInfraestructura()
                                                        + ")"
                                        : "No especificado";
                        String codigoSieAcademicoTexto = (ue != null && ue.getCodigoSieAcademico() != null
                                        && !ue.getCodigoSieAcademico().isBlank())
                                                        ? ue.getCodigoSieAcademico()
                                                        : "N/A";
                        String colegioTexto = ue != null ? ue.getNombreColegio() : "Unidad Educativa";
                        String turnoTexto = ue != null ? formatearTurno(ue.getTurno()) : "N/A";
                        String fechaTexto = (movimiento != null && movimiento.getFechaHoraMovimiento() != null)
                                        ? movimiento.getFechaHoraMovimiento().format(DATE_TIME_FORMATTER)
                                        : java.time.LocalDateTime.now().format(DATE_TIME_FORMATTER);
                        String uuidTexto = movimiento != null && movimiento.getCodigoVerificacionUuid() != null
                                        ? movimiento.getCodigoVerificacionUuid()
                                        : "N/A";

                        String salienteTexto = saliente != null
                                        ? saliente.getNombres() + " " + saliente.getApellidos() + " (CI: "
                                                        + saliente.getCarnetIdentidad() + ")"
                                        : "N/A";
                        String entranteTexto = entrante != null
                                        ? entrante.getNombres() + " " + entrante.getApellidos() + " (CI: "
                                                        + entrante.getCarnetIdentidad() + ")"
                                        : "N/A";

                        boolean esRespEdificio = (ue != null && ue.getSieInfraestructura() != null
                                        && ue.getSieInfraestructura().getUeResponsable() != null
                                        && Objects.equals(ue.getSieInfraestructura().getUeResponsable().getIdUe(),
                                                        ue.getIdUe()));
                        String textoAlcanceRelevo = esRespEdificio
                                        ? "Completa: Bienes Exclusivos y Compartidos (Alcance 3)"
                                        : "Solo Bienes Exclusivos (Alcance 1)";

                        long totalEnBaja = (activos != null)
                                        ? activos.stream()
                                                        .filter(a -> (idsActivosEnBaja != null
                                                                        && idsActivosEnBaja.contains(a.getIdActivo()))
                                                                        || Objects.equals(a.getEstadoLegal(), 3))
                                                        .count()
                                        : 0;

                        agregarCeldaMeta(metaTable, "N° Acta de Relevo:", nroActaRel, fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Fecha de Elaboración:", fechaTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Edificio Escolar (Predio):", sieTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código SIE Académico:", codigoSieAcademicoTexto, fontBold,
                                        fontBold);
                        agregarCeldaMeta(metaTable, "Unidad Educativa:", colegioTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Turno Escolar:", turnoTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Alcance del Relevo:", textoAlcanceRelevo, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Total Bienes en Padrón:",
                                        String.valueOf(activos != null ? activos.size() : 0), fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Código Verificación UUID:", uuidTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Régimen de Entrega:",
                                        esRespEdificio ? "Custodia Titular + Áreas Compartidas"
                                                        : "Custodia Exclusiva de Turno",
                                        fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Director Saliente (Entrega):", salienteTexto, fontBold,
                                        fontRegular);
                        agregarCeldaMeta(metaTable, "Director Entrante (Recibe):", entranteTexto, fontBold,
                                        fontRegular);
                        if (totalEnBaja > 0) {
                                agregarCeldaMeta(metaTable, "Bienes en Trámite de Baja:",
                                                totalEnBaja + " activos (congelados)", fontBold, fontRegular);
                                agregarCeldaMeta(metaTable, "Estado del Trámite:", "Entrega-Recepción de Custodia",
                                                fontBold, fontRegular);
                        }

                        document.add(metaTable);

                        // 3. Tabla de Activos Físicos del Padrón (6 columnas)
                        PdfPTable tablaActivos = new PdfPTable(6);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 6f, 20f, 32f, 18f, 12f, 12f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSplitLate(false);
                        tablaActivos.setSpacingAfter(12f);

                        String[] headers = { "N°", "Código Patrimonial", "Descripción del Bien", "Aula / Ambiente",
                                        "Régimen Uso", "Estado Físico" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4f);
                                tablaActivos.addCell(cell);
                        }

                        if (activos != null && !activos.isEmpty()) {
                                int idx = 1;
                                for (ActivoFijo a : activos) {
                                        Color filaColor = (idx % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        String cod = a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                        : "N/A";
                                        String bien = a.getCatalogoBien() != null ? a.getCatalogoBien().getNombreBien()
                                                        : "Sin descripción";
                                        String aula = a.getAmbiente() != null ? a.getAmbiente().getNombreAmbiente()
                                                        : "Sin aula";
                                        String uso = (a.getAmbiente() != null && a.getAmbiente().getTipoUso() != null
                                                        && a.getAmbiente().getTipoUso() == 2)
                                                                        ? "COMPARTIDO"
                                                                        : "EXCLUSIVO";
                                        String est = formatearEstadoFisico(a.getEstadoFisico());

                                        boolean enBaja = (idsActivosEnBaja != null
                                                        && idsActivosEnBaja.contains(a.getIdActivo()))
                                                        || Objects.equals(a.getEstadoLegal(), 3);
                                        if (enBaja) {
                                                bien = bien + " [En trámite de baja]";
                                                est = est + "\n(En trámite de baja)";
                                        }

                                        agregarCeldaFila(tablaActivos, String.valueOf(idx++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, cod, Element.ALIGN_CENTER, fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos, bien, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, aula, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, uso, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, est, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                }
                        } else {
                                PdfPCell empty = new PdfPCell(new Phrase(
                                                "No se registran activos inventariados pendientes de entrega.",
                                                fontRegular));
                                empty.setColspan(6);
                                empty.setPadding(8f);
                                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(empty);
                        }

                        document.add(tablaActivos);

                        // 4. Cláusula Legal de Entrega-Recepción (Art. 148° D.S. 0181 NB-SABS, Ley N°
                        // 1178 y Devolución Obligatoria)
                        String textoLegal = "CONFORMIDAD Y COMPROMISO DE CUSTODIA PATRIMONIAL:\n" +
                                        "En la ciudad de La Paz, en la fecha consignada, se suscribe la presente Acta Oficial en cumplimiento estricto del "
                                        +
                                        "Art. 148° del Decreto Supremo N° 0181 (Normas Básicas del Sistema de Administración de Bienes y Servicios — NB-SABS), "
                                        +
                                        "la Ley N° 1178 (SAFCO) de Administración y Control Gubernamentales y el Reglamento Municipal de Bienes del GAMLP. "
                                        +
                                        "La autoridad saliente hace entrega formal del inventario activo detallado, y la autoridad entrante declara recibirlo conforme "
                                        +
                                        "tras la verificación física in situ, asumiendo plena custodia administrativa, guarda, conservación y responsabilidad patrimonial sobre los mismos.\n\n"
                                        +
                                        "CLÁUSULA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO: " +
                                        "Al cesar en sus funciones, ser trasladado o reasignado a otra Unidad Educativa, la autoridad receptora queda obligada "
                                        +
                                        "a efectuar la devolución formal e íntegra de los bienes recibidos mediante Acta de Relevo homologada por la UBM, "
                                        +
                                        "dentro del plazo institucional vigente y bajo responsabilidad administrativa, ejecutiva o civil prevista en la Ley N° 1178.";

                        if (totalEnBaja > 0) {
                                textoLegal += "\n\nNOTA DE CUSTODIA PREVENTIVA: Se hace constar expresamente que "
                                                + totalEnBaja +
                                                " bien(es) se encuentra(n) identificado(s) [En trámite de baja] preventiva ante la UBM. "
                                                +
                                                "La autoridad escolar entrante asume la verificación física in situ y custodia material del bien, "
                                                +
                                                "manteniéndose congelada toda reubicación administrativa hasta la emisión del dictamen definitivo por la UBM.";
                        }

                        PdfPTable legalTable = new PdfPTable(1);
                        legalTable.setWidthPercentage(100f);
                        legalTable.setSpacingAfter(14f);
                        Paragraph pLegal = new Paragraph(textoLegal, fontLegal);
                        pLegal.setAlignment(Element.ALIGN_JUSTIFIED);
                        pLegal.setLeading(10f);
                        PdfPCell cellLegal = new PdfPCell();
                        cellLegal.setBorder(PdfPCell.NO_BORDER);
                        cellLegal.setPaddingLeft(0f);
                        cellLegal.setPaddingRight(2f);
                        cellLegal.setPaddingTop(0f);
                        cellLegal.setPaddingBottom(0f);
                        cellLegal.addElement(pLegal);
                        legalTable.addCell(cellLegal);
                        document.add(legalTable);

                        // 5. Tres Bloques Formales de Firma (Director Saliente, Director Entrante y
                        // Homologación UBM)
                        PdfPTable firmasTable = new PdfPTable(3);
                        firmasTable.setWidthPercentage(100f);
                        firmasTable.setWidths(new float[] { 33.33f, 33.33f, 33.34f });
                        firmasTable.setSpacingAfter(12f);

                        PdfPCell cellSaliente = new PdfPCell();
                        cellSaliente.setBorder(PdfPCell.NO_BORDER);
                        cellSaliente.setHorizontalAlignment(Element.ALIGN_CENTER);
                        String nomSaliente = saliente != null ? ((saliente.getNombres() != null ? saliente.getNombres()
                                        : "") + " " + (saliente.getApellidos() != null ? saliente.getApellidos() : ""))
                                        .trim() : "Director Saliente";
                        String ciSaliente = saliente != null && saliente.getCarnetIdentidad() != null
                                        ? saliente.getCarnetIdentidad()
                                        : "N/A";
                        Paragraph pFirmaSaliente = new Paragraph(
                                        "\n\n\n___________________________\n" +
                                                        "DIRECTOR(A) SALIENTE (ENTREGÓ)\n" +
                                                        nomSaliente + "\n" +
                                                        "CI: " + ciSaliente,
                                        fontBold);
                        pFirmaSaliente.setAlignment(Element.ALIGN_CENTER);
                        cellSaliente.addElement(pFirmaSaliente);
                        firmasTable.addCell(cellSaliente);

                        PdfPCell cellEntrante = new PdfPCell();
                        cellEntrante.setBorder(PdfPCell.NO_BORDER);
                        cellEntrante.setHorizontalAlignment(Element.ALIGN_CENTER);
                        String nomEntrante = entrante != null ? ((entrante.getNombres() != null ? entrante.getNombres()
                                        : "") + " " + (entrante.getApellidos() != null ? entrante.getApellidos() : ""))
                                        .trim() : "Director Entrante";
                        String ciEntrante = entrante != null && entrante.getCarnetIdentidad() != null
                                        ? entrante.getCarnetIdentidad()
                                        : "N/A";
                        Paragraph pFirmaEntrante = new Paragraph(
                                        "\n\n\n___________________________\n" +
                                                        "DIRECTOR(A) ENTRANTE (RECIBIÓ)\n" +
                                                        nomEntrante + "\n" +
                                                        "CI: " + ciEntrante,
                                        fontBold);
                        pFirmaEntrante.setAlignment(Element.ALIGN_CENTER);
                        cellEntrante.addElement(pFirmaEntrante);
                        firmasTable.addCell(cellEntrante);

                        PdfPCell cellUbm = new PdfPCell();
                        cellUbm.setBorder(PdfPCell.NO_BORDER);
                        cellUbm.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pFirmaUbm = new Paragraph(
                                        "\n\n\n___________________________\n" +
                                                        "HOMOLOGACIÓN Y V°B° UBM\n" +
                                                        "Administrador / Técnico UBM — Firma y Sello Oficial\n" +
                                                        "Unidad de Bienes Muebles — GAMLP",
                                        fontBold);
                        pFirmaUbm.setAlignment(Element.ALIGN_CENTER);
                        cellUbm.addElement(pFirmaUbm);
                        firmasTable.addCell(cellUbm);

                        document.add(firmasTable);

                        // 6. Pie de página institucional
                        Paragraph pFooter = new Paragraph(
                                        "Documento oficial del Sistema GEOPAT-EDU (GAMLP). Verificable institucionalmente mediante código UUID: "
                                                        + uuidTexto,
                                        fontFooter);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        log.info("PDF de Acta de Relevo generado con éxito (tamaño: {} bytes)", baos.size());
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar PDF de acta de relevo: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar PDF de acta de relevo", e);
                }
        }

        private String formatearTurno(Integer turno) {
                if (turno == null)
                        return "N/A";
                return switch (turno) {
                        case 1 -> "Mañana";
                        case 2 -> "Tarde";
                        case 3 -> "Noche";
                        case 4 -> "Continuo";
                        default -> "Turno #" + turno;
                };
        }

        private void agregarCeldaMeta(PdfPTable table, String etiqueta, String valor, Font fontBold, Font fontRegular) {
                PdfPCell cEtiqueta = new PdfPCell(new Phrase(etiqueta, fontBold));
                cEtiqueta.setBackgroundColor(COLOR_GRIS_FONDO);
                cEtiqueta.setBorderColor(COLOR_BORDE);
                cEtiqueta.setPadding(4f);
                table.addCell(cEtiqueta);

                PdfPCell cValor = new PdfPCell(new Phrase(valor != null ? valor : "", fontRegular));
                cValor.setBorderColor(COLOR_BORDE);
                cValor.setPadding(4f);
                table.addCell(cValor);
        }

        private void agregarCeldaFila(PdfPTable table, String texto, int alineacion, Font font, Color background) {
                PdfPCell cell = new PdfPCell(new Phrase(texto != null ? texto : "", font));
                cell.setHorizontalAlignment(alineacion);
                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                cell.setBackgroundColor(background);
                cell.setBorderColor(COLOR_BORDE);
                cell.setPadding(4f);
                table.addCell(cell);
        }

        @Override
        public byte[] generarPdfDeclaracionJuradaAnual(DeclaracionJurada declaracion, UnidadEducativa ue,
                        Usuario director, List<ActivoFijo> activos) {
                log.info("Generando PDF de Cierre Anual en tamaño Carta para Declaración UUID: {}",
                                declaracion != null ? declaracion.getCodigoVerificacionUuid() : "N/A");

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 36, 36, 36, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        int gestionActual = (declaracion != null && declaracion.getGestion() != null
                                        && declaracion.getGestion() > 0)
                                                        ? declaracion.getGestion()
                                                        : java.time.Year.now().getValue();
                        String refAnual = "DJ-ANUAL-" + gestionActual;
                        String elabAnual = director != null
                                        ? ((director.getNombres() != null ? director.getNombres() : "") + " "
                                                        + (director.getApellidos() != null ? director.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Director Titular";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elabAnual, refAnual));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        // 1. Membrete Institucional con Logos Oficiales GAMLP
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL",
                                        "DECLARACIÓN JURADA ANUAL DE INVENTARIO Y CIERRE DE GESTIÓN PATRIMONIAL"));

                        // 2. Metadatos de la Unidad Educativa y Cierre
                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(10f);

                        String nombreColegio = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Unidad Educativa";
                        String codigoSie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "N/A";
                        String turno = ue != null && ue.getTurno() != null ? formatearTurno(ue.getTurno()) : "Mañana";

                        SieInfraestructura infra = declaracion != null ? declaracion.getSieInfraestructura() : null;
                        if (infra == null && ue != null)
                                infra = ue.getSieInfraestructura();
                        String predioTexto = infra != null
                                        ? (infra.getNombreEdificio() != null ? infra.getNombreEdificio() : "SIE") +
                                                        " ("
                                                        + (infra.getCodigoSieInfraestructura() != null
                                                                        ? infra.getCodigoSieInfraestructura()
                                                                        : "N/A")
                                                        + ")"
                                        : "Predio Escolar";

                        String nombreDirSolo = director != null
                                        ? ((director.getNombres() != null ? director.getNombres() : "") + " "
                                                        + (director.getApellidos() != null ? director.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Director Titular";
                        String ciDir = director != null && director.getCarnetIdentidad() != null
                                        ? director.getCarnetIdentidad()
                                        : "N/A";
                        String nombreDir = nombreDirSolo + " (CI: " + ciDir + ")";

                        String uuid = declaracion != null && declaracion.getCodigoVerificacionUuid() != null
                                        ? declaracion.getCodigoVerificacionUuid()
                                        : "N/A";
                        String hashSha256 = DeclaracionHashUtil.calcularSha256PadronDesdeActivos(declaracion, activos);
                        boolean esAsistidaUbm = DeclaracionHashUtil.esEmisionAsistidaUbm(
                                        declaracion != null ? declaracion.getObservacion() : null);
                        String gestion = String.valueOf(gestionActual);
                        String fechaEmision = declaracion != null && declaracion.getFechaFirmaDigital() != null
                                        ? declaracion.getFechaFirmaDigital().format(DATE_TIME_FORMATTER)
                                        : LocalDateTime.now().format(DATE_TIME_FORMATTER);

                        int totalExclusivos = 0;
                        int totalCompartidos = 0;
                        if (activos != null) {
                                for (ActivoFijo act : activos) {
                                        Ambiente amb = act.getAmbiente();
                                        boolean comp = amb != null && (Integer.valueOf(2).equals(amb.getTipoUso())
                                                        || amb.getUnidadEducativa() == null);
                                        if (comp)
                                                totalCompartidos++;
                                        else
                                                totalExclusivos++;
                                }
                        }

                        String textoAlcance = switch (declaracion != null && declaracion.getTipoAlcance() != null
                                        ? declaracion.getTipoAlcance()
                                        : 1) {
                                case 2 -> "Solo Bienes Compartidos (Alcance 2)";
                                case 3 -> "Completa: Exclusivos y Compartidos (Alcance 3)";
                                default -> "Solo Bienes Exclusivos (Alcance 1)";
                        };

                        agregarCeldaMeta(metaTable, "Unidad Educativa:", nombreColegio, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código SIE U.E.:", codigoSie, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Edificio Escolar (Predio):", predioTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Turno Escolar:", turno, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Director Custodio:", nombreDir, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Gestión Fiscal:", gestion, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Alcance del Acta:", textoAlcance, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código Verificación UUID:", uuid, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha de Emisión:", fechaEmision, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Activos de Uso Exclusivo:", String.valueOf(totalExclusivos),
                                        fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Activos de Uso Compartido:", String.valueOf(totalCompartidos),
                                        fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Total Inventario Declarado:",
                                        String.valueOf(totalExclusivos + totalCompartidos), fontBold, fontRegular);

                        PdfPCell cHashLabel = new PdfPCell(new Phrase("Huella Digital SHA-256:", fontBold));
                        cHashLabel.setBackgroundColor(COLOR_GRIS_FONDO);
                        cHashLabel.setBorderColor(COLOR_BORDE);
                        cHashLabel.setPadding(4f);
                        metaTable.addCell(cHashLabel);

                        PdfPCell cHashValor = new PdfPCell(new Phrase(hashSha256,
                                        FontFactory.getFont(FontFactory.COURIER_BOLD, 7, COLOR_PRIMARIO)));
                        cHashValor.setColspan(3);
                        cHashValor.setBorderColor(COLOR_BORDE);
                        cHashValor.setPadding(4f);
                        metaTable.addCell(cHashValor);

                        if (esAsistidaUbm) {
                                PdfPCell cAsistidaLabel = new PdfPCell(new Phrase("Modalidad de Emisión:", fontBold));
                                cAsistidaLabel.setBackgroundColor(new Color(254, 243, 199));
                                cAsistidaLabel.setBorderColor(COLOR_BORDE);
                                cAsistidaLabel.setPadding(4f);
                                metaTable.addCell(cAsistidaLabel);

                                String textoConstancia = declaracion.getObservacion() != null
                                                ? declaracion.getObservacion().trim()
                                                : "EMISIÓN ASISTIDA POR UBM";
                                PdfPCell cAsistidaValor = new PdfPCell(
                                                new Phrase("EMISIÓN ASISTIDA UBM — " + textoConstancia, fontBold));
                                cAsistidaValor.setColspan(3);
                                cAsistidaValor.setBackgroundColor(new Color(255, 251, 235));
                                cAsistidaValor.setBorderColor(COLOR_BORDE);
                                cAsistidaValor.setPadding(4f);
                                metaTable.addCell(cAsistidaValor);
                        }

                        document.add(metaTable);

                        // 3. Cuadro de Resumen Estadístico de Cierre
                        int totalVigentes = declaracion != null && declaracion.getTotalActivosValidados() != null
                                        ? declaracion.getTotalActivosValidados()
                                        : (activos != null ? activos.size() : 0);
                        int totalOp = declaracion != null && declaracion.getTotalOperativos() != null
                                        ? declaracion.getTotalOperativos()
                                        : 0;
                        int totalNoOp = declaracion != null && declaracion.getTotalNoOperativos() != null
                                        ? declaracion.getTotalNoOperativos()
                                        : 0;
                        int totalBajas = declaracion != null && declaracion.getTotalBajas() != null
                                        ? declaracion.getTotalBajas()
                                        : 0;

                        PdfPTable statsTable = new PdfPTable(4);
                        statsTable.setWidthPercentage(100f);
                        statsTable.setWidths(new float[] { 25f, 25f, 25f, 25f });
                        statsTable.setSpacingAfter(12f);

                        agregarCeldaResumenKpi(statsTable, "ACTIVOS VIGENTES", String.valueOf(totalVigentes),
                                        new Color(16, 185, 129), fontBold, fontTitulo);
                        agregarCeldaResumenKpi(statsTable, "OPERATIVOS EN AULA", String.valueOf(totalOp),
                                        new Color(14, 165, 233), fontBold, fontTitulo);
                        agregarCeldaResumenKpi(statsTable, "EN DETERIORO / REP.", String.valueOf(totalNoOp),
                                        new Color(245, 158, 11), fontBold, fontTitulo);
                        agregarCeldaResumenKpi(statsTable, "DADOS DE BAJA", String.valueOf(totalBajas),
                                        new Color(239, 68, 68), fontBold, fontTitulo);

                        document.add(statsTable);

                        // 4. Tabla Detallada de Activos (7 columnas con Régimen de Uso)
                        PdfPTable tablaActivos = new PdfPTable(7);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 4f, 16f, 26f, 16f, 14f, 12f, 12f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSpacingAfter(12f);

                        String[] headers = { "N°", "Código Patrimonial", "Descripción del Bien", "Aula / Ubicación",
                                        "Régimen de Uso", "Estado Físico", "Condición" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4f);
                                tablaActivos.addCell(cell);
                        }

                        if (activos != null && !activos.isEmpty()) {
                                int index = 1;
                                for (ActivoFijo activo : activos) {
                                        String codigoPatrimonial = activo.getCodigoPatrimonial() != null
                                                        ? activo.getCodigoPatrimonial()
                                                        : "S/C";
                                        CatalogoBien cat = activo.getCatalogoBien();
                                        String nombreBien = cat != null && cat.getNombreBien() != null
                                                        ? cat.getNombreBien()
                                                        : "Bien inventariado";
                                        Ambiente amb = activo.getAmbiente();
                                        String nombreAmbiente = amb != null && amb.getNombreAmbiente() != null
                                                        ? amb.getNombreAmbiente()
                                                        : "Sin asignar";

                                        boolean esComp = amb != null && (Integer.valueOf(2).equals(amb.getTipoUso())
                                                        || amb.getUnidadEducativa() == null);
                                        String regimenTexto = esComp ? "USO COMPARTIDO" : "USO EXCLUSIVO";

                                        String estadoFisico = formatearEstadoFisico(activo.getEstadoFisico());
                                        boolean enUso = activo.getEsOperativo() != null ? activo.getEsOperativo()
                                                        : true;
                                        String operativoTexto = enUso ? "OPERATIVO" : "FUERA DE USO";

                                        Color filaColor = (index % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;

                                        agregarCeldaFila(tablaActivos, String.valueOf(index++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, codigoPatrimonial, Element.ALIGN_CENTER,
                                                        fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos, nombreBien, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, nombreAmbiente, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, regimenTexto, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, estadoFisico, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, operativoTexto, Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                }
                        } else {
                                PdfPCell emptyCell = new PdfPCell(
                                                new Phrase("No se registraron activos en esta gestión.", fontRegular));
                                emptyCell.setColspan(7);
                                emptyCell.setPadding(8f);
                                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(emptyCell);
                        }

                        document.add(tablaActivos);

                        // 5. Cláusulas Normativas Obligatorias (Art. 148° D.S. N° 0181 NB-SABS, Ley N°
                        // 1178 SAFCO y Devolución Obligatoria)
                        Paragraph pNormativa = new Paragraph(
                                        "DECLARACIÓN JURADA DE CUSTODIA Y SALVAGUARDA: En estricto cumplimiento del Art. 148° del Decreto "
                                                        + "Supremo N° 0181 (Normas Básicas del Sistema de Administración de Bienes y Servicios — NB-SABS) y "
                                                        + "la Ley N° 1178 (SAFCO), la autoridad educativa suscrita declara bajo juramento que los bienes muebles "
                                                        + "detallados en el presente cierre de gestión existen físicamente y se encuentran bajo su custodia "
                                                        + "administrativa y patrimonial.\n"
                                                        + "CLÁUSULA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO: Al cesar en funciones, rotar o ser "
                                                        + "trasladado(a) de Unidad Educativa, el(la) Director(a) custodio queda obligado(a) a efectuar la "
                                                        + "entrega física total del inventario mediante Acta de Relevo de Custodia homologada por la Unidad "
                                                        + "de Bienes Muebles (UBM).",
                                        fontRegular);
                        pNormativa.setAlignment(Element.ALIGN_JUSTIFIED);
                        pNormativa.setSpacingAfter(10f);
                        document.add(pNormativa);

                        // 6. Recuadros de Firma y Sello
                        PdfPTable firmasTable = new PdfPTable(2);
                        firmasTable.setWidthPercentage(100f);
                        firmasTable.setWidths(new float[] { 50f, 50f });
                        firmasTable.setSpacingBefore(10f);

                        PdfPCell cellDirector = new PdfPCell();
                        cellDirector.setBorder(PdfPCell.NO_BORDER);
                        cellDirector.setHorizontalAlignment(Element.ALIGN_CENTER);
                        String sieTexto = (codigoSie != null && !codigoSie.isBlank() && !"N/A".equals(codigoSie))
                                        ? " • SIE: " + codigoSie
                                        : "";
                        Paragraph pFirma1 = new Paragraph("\n\n_________________________________________\n" +
                                        "DIRECTOR / FUNCIONARIO CUSTODIO\n" +
                                        nombreDirSolo + "\n" +
                                        "CI: " + (ciDir != null ? ciDir : "—") + "\n" +
                                        nombreColegio.toUpperCase() + sieTexto + "\n" +
                                        "FIRMA Y SELLO OFICIAL", fontBold);
                        pFirma1.setAlignment(Element.ALIGN_CENTER);
                        cellDirector.addElement(pFirma1);
                        firmasTable.addCell(cellDirector);

                        PdfPCell cellUbm = new PdfPCell();
                        cellUbm.setBorder(PdfPCell.NO_BORDER);
                        cellUbm.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pFirma2 = new Paragraph("\n\n_________________________________________\n" +
                                        "RECEPCIÓN Y CONFORMIDAD — UNIDAD DE BIENES MUEBLES (UBM / GAMLP)\n" +
                                        "FIRMA Y SELLO OFICIAL UBM\n" +
                                        "UNIDAD DE BIENES MUEBLES (UBM)\n" +
                                        "DIRECCIÓN DE ADMINISTRACIÓN GENERAL — GAMLP", fontBold);
                        pFirma2.setAlignment(Element.ALIGN_CENTER);
                        cellUbm.addElement(pFirma2);
                        firmasTable.addCell(cellUbm);

                        document.add(firmasTable);

                        // 7. Pie Legal
                        Paragraph pPie = new Paragraph(
                                        "\nEl presente documento constituye Declaración Jurada formal conforme al Art. 148° del Decreto Supremo N° 0181 (NB-SABS), la Ley N° 1178 (SAFCO) y la normativa de administración de bienes muebles del GAMLP. Código de verificación UUID: "
                                                        + uuid + " | Huella Digital SHA-256 del Padrón: " + hashSha256,
                                        fontFooter);
                        pPie.setAlignment(Element.ALIGN_CENTER);
                        document.add(pPie);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar PDF de Cierre Anual: {}", e.getMessage(), e);
                        throw new RuntimeException("Error en la generación del PDF de Declaración Jurada Anual", e);
                }
        }

        private void agregarCeldaResumenKpi(PdfPTable table, String titulo, String valor, Color colorValor,
                        Font fontLabel, Font fontValue) {
                PdfPCell cell = new PdfPCell();
                cell.setBackgroundColor(COLOR_GRIS_FONDO);
                cell.setBorderColor(COLOR_BORDE);
                cell.setPadding(6f);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);

                Paragraph pLabel = new Paragraph(titulo,
                                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7, Color.DARK_GRAY));
                pLabel.setAlignment(Element.ALIGN_CENTER);
                cell.addElement(pLabel);

                Paragraph pVal = new Paragraph(valor, FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, colorValor));
                pVal.setAlignment(Element.ALIGN_CENTER);
                cell.addElement(pVal);

                table.addCell(cell);
        }

        private String formatearEstadoFisico(Integer estado) {
                if (estado == null)
                        return "N/A";
                return switch (estado) {
                        case 1 -> "Bueno";
                        case 2 -> "Regular";
                        case 3 -> "Malo";
                        case 4 -> "Irreparable";
                        default -> String.valueOf(estado);
                };
        }

        private String formatearTipoActa(Integer tipo) {
                if (tipo == null)
                        return "Ordinaria";
                return switch (tipo) {
                        case 1 -> "Acta de Inicio de Gestión";
                        case 2 -> "Acta de Medio Término (Invernal)";
                        case 3 -> "Acta de Cierre de Gestión";
                        case 4 -> "Acta Extraordinaria Relevo";
                        default -> "Acta #" + tipo;
                };
        }

        @Override
        public byte[] generarPdfPadronActivos(UnidadEducativa ue, List<ActivoFijo> activos) {
                log.info("Generando Padrón Oficial de Activos en PDF Tamaño Carta para UE: {}",
                                ue != null ? ue.getNombreColegio() : "Global");
                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 40, 40, 40, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String refPad = "PADRON-"
                                        + (ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                                        : "GENERAL");
                        writer.setPageEvent(new PiePaginaOficialPdfEvent("UBM - GAMLP", refPad));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "SECRETARÍA MUNICIPAL DE EDUCACIÓN Y DESARROLLO SOCIAL · UBM",
                                        "PADRÓN OFICIAL DE INVENTARIO FÍSICO DE BIENES MUEBLES ESCOLARES"));

                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(10f);

                        String nombreColegio = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Padrón General Municipal";
                        String codigoSie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "TODAS LAS U.E.";
                        String turno = ue != null && ue.getTurno() != null
                                        ? (ue.getTurno() == 1 ? "Mañana" : (ue.getTurno() == 2 ? "Tarde" : "Noche"))
                                        : "Multiturno";
                        String predio = ue != null && ue.getSieInfraestructura() != null
                                        ? ue.getSieInfraestructura().getNombreEdificio()
                                        : "Infraestructuras Municipales";
                        int total = activos != null ? activos.size() : 0;
                        String fecha = LocalDateTime.now().format(DATE_TIME_FORMATTER);

                        agregarCeldaMeta(metaTable, "Unidad Educativa:", nombreColegio, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código SIE:", codigoSie, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Predio Escolar (SIE):", predio, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Turno Escolar:", turno, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha de Emisión:", fecha, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Total Bienes Listados:", String.valueOf(total), fontBold,
                                        fontRegular);
                        document.add(metaTable);

                        PdfPTable tablaActivos = new PdfPTable(6);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 5f, 18f, 32f, 20f, 12f, 13f });
                        tablaActivos.setSpacingAfter(15f);

                        String[] headers = { "N°", "Código Patrimonial", "Clasificador / Descripción",
                                        "Ambiente Escolar", "Régimen Uso", "Estado Físico" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4f);
                                tablaActivos.addCell(cell);
                        }

                        if (activos != null && !activos.isEmpty()) {
                                int idx = 1;
                                for (ActivoFijo a : activos) {
                                        Color filaColor = (idx % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        Ambiente amb = a.getAmbiente();
                                        String reg = amb != null && amb.getTipoUso() != null && amb.getTipoUso() == 2
                                                        ? "COMPARTIDO"
                                                        : "EXCLUSIVO";

                                        agregarCeldaFila(tablaActivos, String.valueOf(idx++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                                        : "S/C",
                                                        Element.ALIGN_CENTER, fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        a.getCatalogoBien() != null
                                                                        ? a.getCatalogoBien().getNombreBien()
                                                                        : "Bien mueble",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        amb != null ? amb.getNombreAmbiente() : "Aula General",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, reg, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, formatearEstadoFisico(a.getEstadoFisico()),
                                                        Element.ALIGN_CENTER, fontRegular, filaColor);
                                }
                        } else {
                                PdfPCell emptyCell = new PdfPCell(new Phrase(
                                                "No existen bienes muebles registrados para los filtros seleccionados.",
                                                fontRegular));
                                emptyCell.setColspan(6);
                                emptyCell.setPadding(8f);
                                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(emptyCell);
                        }
                        document.add(tablaActivos);

                        Paragraph pFirmas = new Paragraph();
                        pFirmas.setSpacingBefore(20f);
                        PdfPTable tablaFirmas = new PdfPTable(2);
                        tablaFirmas.setWidthPercentage(90f);
                        tablaFirmas.setWidths(new float[] { 50f, 50f });

                        PdfPCell cellFirma1 = new PdfPCell();
                        cellFirma1.setBorder(PdfPCell.NO_BORDER);
                        cellFirma1.setHorizontalAlignment(Element.ALIGN_CENTER);
                        cellFirma1.addElement(new Paragraph(
                                        "\n\n___________________________________\nResponsable de Activos Fijos UBM\nUnidad de Bienes Municipales - GAMLP",
                                        fontRegular));

                        PdfPCell cellFirma2 = new PdfPCell();
                        cellFirma2.setBorder(PdfPCell.NO_BORDER);
                        cellFirma2.setHorizontalAlignment(Element.ALIGN_CENTER);
                        cellFirma2.addElement(new Paragraph(
                                        "\n\n___________________________________\nDirección de la Unidad Educativa\nFirma y Sello Oficial",
                                        fontRegular));

                        tablaFirmas.addCell(cellFirma1);
                        tablaFirmas.addCell(cellFirma2);
                        document.add(tablaFirmas);

                        Paragraph pFooter = new Paragraph(
                                        "\nDocumento oficial emitido por el Sistema GEOPAT-EDU (GAMLP). Tamaño Carta. Validez legal e integridad asegurada con código UUID.",
                                        fontFooter);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Padrón de Activos en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Padrón Oficial en PDF", e);
                }
        }

        @Override
        public byte[] generarPdfActaCustodia(UnidadEducativa ue, Usuario director, List<ActivoFijo> activos) {
                log.info("Generando Acta Oficial de Custodia en PDF Tamaño Carta");
                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 40, 40, 40, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String refCust = "CUSTODIA-"
                                        + (ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                                        : "OFICIAL");
                        String elabCust = director != null
                                        ? ((director.getNombres() != null ? director.getNombres() : "") + " "
                                                        + (director.getApellidos() != null ? director.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "UBM - GAMLP";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elabCust, refCust));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUNICIPALES (UBM) · SISTEMA GEOPAT-EDU",
                                        "ACTA OFICIAL DE CUSTODIA Y CONFORMIDAD PATRIMONIAL ESCOLAR"));

                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(10f);

                        String nombreColegio = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Unidad Educativa";
                        String codigoSie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "N/A";
                        String dirNombre = director != null ? director.getNombres() + " " + director.getApellidos()
                                        : "Director Titular";
                        String ci = director != null ? String.valueOf(director.getCarnetIdentidad()) : "N/A";
                        int total = activos != null ? activos.size() : 0;
                        String fecha = LocalDateTime.now().format(DATE_TIME_FORMATTER);

                        agregarCeldaMeta(metaTable, "Unidad Educativa:", nombreColegio, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código SIE U.E.:", codigoSie, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Director Custodio:", dirNombre, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Carnet Identidad:", ci, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha de Custodia:", fecha, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Total Bienes Asignados:", String.valueOf(total), fontBold,
                                        fontRegular);
                        document.add(metaTable);

                        Paragraph pClausula = new Paragraph(
                                        "CLÁUSULA DE RESPONSABILIDAD PATRIMONIAL: Por medio de la presente acta oficial, el Director de la Unidad Educativa asume formalmente la custodia legal, salvaguarda, conservación y uso adecuado del mobiliario y equipamiento escolar detallado a continuación, comprometiéndose a reportar oportunamente cualquier traslado, deterioro o siniestro a la Unidad de Bienes Municipales (UBM) conforme al Reglamento Municipal de Bienes.",
                                        fontRegular);
                        pClausula.setAlignment(Element.ALIGN_JUSTIFIED);
                        pClausula.setSpacingAfter(10f);
                        document.add(pClausula);

                        PdfPTable tablaActivos = new PdfPTable(5);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 6f, 22f, 38f, 20f, 14f });
                        tablaActivos.setSpacingAfter(15f);

                        String[] headers = { "N°", "Código Patrimonial", "Descripción del Bien", "Aula Asignada",
                                        "Estado Físico" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4f);
                                tablaActivos.addCell(cell);
                        }

                        if (activos != null && !activos.isEmpty()) {
                                int idx = 1;
                                for (ActivoFijo a : activos) {
                                        Color filaColor = (idx % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        Ambiente amb = a.getAmbiente();

                                        agregarCeldaFila(tablaActivos, String.valueOf(idx++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                                        : "S/C",
                                                        Element.ALIGN_CENTER, fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        a.getCatalogoBien() != null
                                                                        ? a.getCatalogoBien().getNombreBien()
                                                                        : "Bien escolar",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        amb != null ? amb.getNombreAmbiente() : "Aula General",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, formatearEstadoFisico(a.getEstadoFisico()),
                                                        Element.ALIGN_CENTER, fontRegular, filaColor);
                                }
                        } else {
                                PdfPCell emptyCell = new PdfPCell(new Phrase(
                                                "No hay activos registrados bajo esta custodia.", fontRegular));
                                emptyCell.setColspan(5);
                                emptyCell.setPadding(8f);
                                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(emptyCell);
                        }
                        document.add(tablaActivos);

                        PdfPTable tablaFirmas = new PdfPTable(3);
                        tablaFirmas.setWidthPercentage(100f);
                        tablaFirmas.setWidths(new float[] { 33f, 34f, 33f });

                        PdfPCell cellF1 = new PdfPCell(new Paragraph(
                                        "\n\n_______________________\nDirector(a) de la U.E.\nCustodio Responsable",
                                        fontRegular));
                        cellF1.setBorder(PdfPCell.NO_BORDER);
                        cellF1.setHorizontalAlignment(Element.ALIGN_CENTER);

                        PdfPCell cellF2 = new PdfPCell(new Paragraph(
                                        "\n\n_______________________\nJunta Escolar de Padres\nControl Social Escolar",
                                        fontRegular));
                        cellF2.setBorder(PdfPCell.NO_BORDER);
                        cellF2.setHorizontalAlignment(Element.ALIGN_CENTER);

                        PdfPCell cellF3 = new PdfPCell(new Paragraph(
                                        "\n\n_______________________\nFiscalizador UBM - GAMLP\nAprobación Oficial de Custodia",
                                        fontRegular));
                        cellF3.setBorder(PdfPCell.NO_BORDER);
                        cellF3.setHorizontalAlignment(Element.ALIGN_CENTER);

                        tablaFirmas.addCell(cellF1);
                        tablaFirmas.addCell(cellF2);
                        tablaFirmas.addCell(cellF3);
                        document.add(tablaFirmas);

                        Paragraph pFooter = new Paragraph(
                                        "\nActa de Custodia legal generada por GEOPAT-EDU. Formato oficial en Tamaño Carta (PageSize.LETTER).",
                                        fontFooter);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Acta de Custodia en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Acta de Custodia en PDF", e);
                }
        }

        @Override
        public byte[] generarPdfInformeBajasDeterioro(UnidadEducativa ue, List<ActivoFijo> activos) {
                log.info("Generando Informe Técnico de Bajas y Deterioro en PDF Tamaño Carta");
                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 40, 40, 40, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String refBaja = "INF-BAJAS-"
                                        + (ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                                        : "GENERAL");
                        writer.setPageEvent(new PiePaginaOficialPdfEvent("UBM - GAMLP", refBaja));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL",
                                        "INFORME TÉCNICO DE MOBILIARIO EN DETERIORO Y BAJAS PATRIMONIALES"));

                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(10f);

                        String nombreColegio = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Padrón Municipal";
                        String codigoSie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "N/A";
                        int total = activos != null ? activos.size() : 0;
                        String fecha = LocalDateTime.now().format(DATE_TIME_FORMATTER);

                        agregarCeldaMeta(metaTable, "Unidad Educativa:", nombreColegio, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código SIE:", codigoSie, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha de Inspección:", fecha, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Ítems Observados:", String.valueOf(total), fontBold, fontRegular);
                        document.add(metaTable);

                        // 3 Cajas KPI
                        long enMalo = activos != null
                                        ? activos.stream()
                                                        .filter(a -> a.getEstadoFisico() != null
                                                                        && a.getEstadoFisico() == 3)
                                                        .count()
                                        : 0;
                        long irreparables = activos != null
                                        ? activos.stream()
                                                        .filter(a -> a.getEstadoFisico() != null
                                                                        && a.getEstadoFisico() == 4)
                                                        .count()
                                        : 0;
                        long bajasDef = activos != null
                                        ? activos.stream().filter(a -> Boolean.TRUE.equals(a.getMarcaBaja())).count()
                                        : 0;

                        PdfPTable statsTable = new PdfPTable(3);
                        statsTable.setWidthPercentage(100f);
                        statsTable.setWidths(new float[] { 33.3f, 33.3f, 33.3f });
                        statsTable.setSpacingAfter(12f);

                        agregarCeldaResumenKpi(statsTable, "EN MAL ESTADO (REPARACIÓN)", String.valueOf(enMalo),
                                        new Color(245, 158, 11), fontBold, fontTitulo);
                        agregarCeldaResumenKpi(statsTable, "IRREPARABLES (EN BAJA)", String.valueOf(irreparables),
                                        new Color(239, 68, 68), fontBold, fontTitulo);
                        agregarCeldaResumenKpi(statsTable, "BAJAS CONSOLIDADAS", String.valueOf(bajasDef),
                                        new Color(107, 114, 128), fontBold, fontTitulo);
                        document.add(statsTable);

                        PdfPTable tablaActivos = new PdfPTable(6);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 5f, 18f, 32f, 18f, 13f, 14f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSpacingAfter(15f);

                        String[] headers = { "N°", "Código Patrimonial", "Descripción del Bien", "Ubicación Origen",
                                        "Estado Físico", "Situación Legal" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4f);
                                tablaActivos.addCell(cell);
                        }

                        if (activos != null && !activos.isEmpty()) {
                                int idx = 1;
                                for (ActivoFijo a : activos) {
                                        Color filaColor = (idx % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        Ambiente amb = a.getAmbiente();
                                        String sit = Boolean.TRUE.equals(a.getMarcaBaja()) ? "BAJA DEFINITIVA"
                                                        : "EN TRÁMITE / REP.";

                                        agregarCeldaFila(tablaActivos, String.valueOf(idx++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                                        : "S/C",
                                                        Element.ALIGN_CENTER, fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        a.getCatalogoBien() != null
                                                                        ? a.getCatalogoBien().getNombreBien()
                                                                        : "Bien escolar",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        amb != null ? amb.getNombreAmbiente() : "Aula General",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, formatearEstadoFisico(a.getEstadoFisico()),
                                                        Element.ALIGN_CENTER, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, sit, Element.ALIGN_CENTER, fontBold, filaColor);
                                }
                        } else {
                                PdfPCell emptyCell = new PdfPCell(new Phrase(
                                                "No se registran bienes en deterioro ni solicitudes de baja pendientes.",
                                                fontRegular));
                                emptyCell.setColspan(6);
                                emptyCell.setPadding(8f);
                                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(emptyCell);
                        }
                        document.add(tablaActivos);

                        Paragraph pNormativaBajas = new Paragraph(
                                        "MARCO NORMATIVO: El presente Informe Técnico de Deterioro y Bajas Patrimoniales se emite en cumplimiento del "
                                                        +
                                                        "D.S. 181 (Normas Básicas del Sistema de Administración de Bienes y Servicios — NB-SABS), la Ley N° 1178 (SAFCO) "
                                                        +
                                                        "de Administración y Control Gubernamentales y la Resolución Administrativa N° 002/2008 D.A.G. (Dirección de Administración General del GAMLP), "
                                                        +
                                                        "que regula los procedimientos de descargo, disposición y baja definitiva de bienes muebles municipales.",
                                        fontRegular);
                        pNormativaBajas.setAlignment(Element.ALIGN_JUSTIFIED);
                        pNormativaBajas.setSpacingAfter(12f);
                        document.add(pNormativaBajas);

                        PdfPTable tablaFirmas = new PdfPTable(2);
                        tablaFirmas.setWidthPercentage(90f);
                        tablaFirmas.setWidths(new float[] { 50f, 50f });

                        PdfPCell cellF1 = new PdfPCell(new Paragraph(
                                        "\n\n___________________________________\nInspector Técnico de Campo\nUnidad de Bienes Muebles (UBM)",
                                        fontRegular));
                        cellF1.setBorder(PdfPCell.NO_BORDER);
                        cellF1.setHorizontalAlignment(Element.ALIGN_CENTER);

                        PdfPCell cellF2 = new PdfPCell(new Paragraph(
                                        "\n\n___________________________________\nJefe de Unidad de Bienes Muebles (UBM)\nDirección de Administración General - GAMLP",
                                        fontRegular));
                        cellF2.setBorder(PdfPCell.NO_BORDER);
                        cellF2.setHorizontalAlignment(Element.ALIGN_CENTER);

                        tablaFirmas.addCell(cellF1);
                        tablaFirmas.addCell(cellF2);
                        document.add(tablaFirmas);

                        Paragraph pFooter = new Paragraph(
                                        "\nInforme Técnico oficial emitido por GEOPAT-EDU (UBM — Dirección de Administración General, GAMLP) conforme al D.S. 181 NB-SABS, Ley N° 1178 y R.A. N° 002/2008 D.A.G.",
                                        fontFooter);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Informe Técnico de Bajas en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Informe Técnico de Bajas en PDF", e);
                }
        }

        private String formatearTipoMovimiento(Integer tipo) {
                if (tipo == null)
                        return "N/A";
                return switch (tipo) {
                        case 1 -> "Asignación Inicial de Custodia";
                        case 2 -> "Traslado de Ambiente Interno";
                        case 3 -> "Traspaso de Custodia Personal";
                        case 4 -> "Traspaso Interinstitucional";
                        case 5 -> "Reasignación Masiva UBM";
                        case 6 -> "Solicitud de Baja Definitiva";
                        case 7 -> "Mantenimiento / Reparación Técnica";
                        case 8 -> "Inspección Física In Situ Georreferenciada";
                        case 9 -> "Transferencia entre Unidades Educativas";
                        default -> "Movimiento #" + tipo;
                };
        }

        private String formatearTipoBaja(Integer tipoBaja) {
                if (tipoBaja == null)
                        return "No especificado";
                return switch (tipoBaja) {
                        case 1 -> "Deterioro o Desgaste Irreparable";
                        case 2 -> "Obsolescencia Tecnológica o Funcional";
                        case 3 -> "Robo o Hurto";
                        case 4 -> "Extravío o Pérdida";
                        case 5 -> "Siniestro o Caso Fortuito";
                        case 6 -> "Destrucción Accidental o Vandalismo";
                        default -> "Motivo #" + tipoBaja;
                };
        }

        private String formatearEstadoMovimiento(Integer estado) {
                if (estado == null)
                        return "N/A";
                return switch (estado) {
                        case 1 -> "Solicitado / Pendiente";
                        case 2 -> "Visto Bueno Dirección Escolar";
                        case 3 -> "Derivado a UBM Central";
                        case 4 -> "Aprobado y Ejecutado";
                        case 5 -> "Observado por UBM";
                        case 6 -> "Rechazado Definitivamente por UBM";
                        case 7 -> "Cerrado - Reparación Interna en Colegio";
                        default -> "Estado #" + estado;
                };
        }

        @Override
        public byte[] generarPdfActaDotacion(SolicitudDotacion dotacion, List<ActivoFijo> activos) {
                return generarPdfActaDotacion(dotacion, activos, null, null, null);
        }

        @Override
        public byte[] generarPdfActaDotacion(SolicitudDotacion dotacion, List<ActivoFijo> activos,
                        Usuario directorTitular, Usuario operadorUbm, String nombreAmbienteDestino) {
                log.info("Generando Formulario I (Asignación) de Dotación en PDF Tamaño Carta para solicitud ID: {}",
                                dotacion != null ? dotacion.getIdSolicitudDotacion() : "N/A");
                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 36, 36, 36, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);

                        UnidadEducativa ue = dotacion != null ? dotacion.getUnidadEducativa() : null;
                        LocalDateTime fechaBase = (dotacion != null && dotacion.getFechaDictamen() != null)
                                        ? dotacion.getFechaDictamen()
                                        : ((dotacion != null && dotacion.getFechaSolicitud() != null)
                                                        ? dotacion.getFechaSolicitud()
                                                        : LocalDateTime.now());

                        String nroActa = (dotacion != null && dotacion.getNumeroActaAsignacion() != null
                                        && !dotacion.getNumeroActaAsignacion().isBlank())
                                                        ? dotacion.getNumeroActaAsignacion().trim()
                                                        : ("ACTA-DOT-" + fechaBase.getYear() + "-" + String.format(
                                                                        "%05d",
                                                                        dotacion != null && dotacion
                                                                                        .getIdSolicitudDotacion() != null
                                                                                                        ? dotacion.getIdSolicitudDotacion()
                                                                                                        : 0));

                        String nomOperadorUbm = operadorUbm != null
                                        ? ((operadorUbm.getNombres() != null ? operadorUbm.getNombres() : "") + " "
                                                        + (operadorUbm.getApellidos() != null
                                                                        ? operadorUbm.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Técnico Inventariador - UBM";
                        if (nomOperadorUbm.isBlank()) {
                                nomOperadorUbm = "Técnico Inventariador - UBM";
                        }

                        writer.setPageEvent(new PiePaginaOficialPdfEvent(nomOperadorUbm, nroActa));
                        document.open();

                        Font fontInst = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, COLOR_PRIMARIO);
                        Font fontInstSub = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.DARK_GRAY);
                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11.5f, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9f, Color.DARK_GRAY);
                        Font fontSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, COLOR_PRIMARIO);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.WHITE);
                        Font fontLegal = FontFactory.getFont(FontFactory.HELVETICA, 7f, Color.DARK_GRAY);
                        Font fontAdvNegrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8f, COLOR_PRIMARIO);

                        String subalcaldia = "Municipio de La Paz";
                        if (ue != null && ue.getSieInfraestructura() != null
                                        && ue.getSieInfraestructura().getDistritoMunicipal() != null
                                        && ue.getSieInfraestructura().getDistritoMunicipal().getSubalcaldia() != null
                                        && ue.getSieInfraestructura().getDistritoMunicipal().getSubalcaldia()
                                                        .getNombreSubalcaldia() != null) {
                                subalcaldia = ue.getSieInfraestructura().getDistritoMunicipal().getSubalcaldia()
                                                .getNombreSubalcaldia();
                        }
                        String colegio = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Unidad Educativa";
                        String sie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "N/A";

                        // 1. Encabezado Institucional con Logos Oficiales GAMLP
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "Secretaría Ejecutiva · Dirección de Administración General · Unidad de Bienes Muebles (UBM)",
                                        "FORMULARIO I (ASIGNACIÓN)",
                                        "INVENTARIO INDIVIDUALIZADO DE BIENES DE USO"));

                        // 1b. Banda de Sector y Recuadro de Control Superior Derecho
                        PdfPTable headerTable = new PdfPTable(2);
                        headerTable.setWidthPercentage(100f);
                        headerTable.setWidths(new float[] { 58f, 42f });
                        headerTable.setSpacingAfter(8f);

                        PdfPCell cellIzq = new PdfPCell();
                        cellIzq.setBorderColor(COLOR_BORDE);
                        cellIzq.setVerticalAlignment(Element.ALIGN_MIDDLE);
                        cellIzq.setPadding(6f);
                        cellIzq.addElement(new Paragraph("SECTOR: 3 - EDUCACIÓN", fontInst));
                        cellIzq.addElement(new Paragraph("Subalcaldía / Macrodistrito: " + subalcaldia, fontBold));
                        cellIzq.addElement(new Paragraph("Unidad Educativa: " + colegio + " (SIE: " + sie + ")",
                                        fontInstSub));
                        headerTable.addCell(cellIzq);

                        PdfPCell cellDer = new PdfPCell();
                        cellDer.setBorderColor(COLOR_BORDE);
                        cellDer.setBackgroundColor(COLOR_GRIS_FONDO);
                        cellDer.setPadding(4f);
                        PdfPTable ctrlTable = new PdfPTable(2);
                        ctrlTable.setWidthPercentage(100f);
                        ctrlTable.setWidths(new float[] { 42f, 58f });
                        agregarCeldaMeta(ctrlTable, "N° Acta Asig.:", nroActa, fontBold, fontBold);
                        agregarCeldaMeta(ctrlTable, "Día / Mes / Año:",
                                        String.format("%02d / %02d / %04d", fechaBase.getDayOfMonth(),
                                                        fechaBase.getMonthValue(), fechaBase.getYear()),
                                        fontBold, fontRegular);
                        agregarCeldaMeta(ctrlTable, "Referencia:", "Formulario I (Ver pie pág.)", fontBold,
                                        fontRegular);
                        cellDer.addElement(ctrlTable);
                        headerTable.addCell(cellDer);

                        document.add(headerTable);

                        // 2. Datos del Responsable
                        Paragraph pSecResp = new Paragraph("DATOS DEL RESPONSABLE DE CUSTODIA", fontSeccion);
                        pSecResp.setSpacingAfter(3f);
                        document.add(pSecResp);

                        String ciDir = directorTitular != null && directorTitular.getCarnetIdentidad() != null
                                        ? directorTitular.getCarnetIdentidad()
                                        : "N/D";
                        String apellidosDir = directorTitular != null && directorTitular.getApellidos() != null
                                        ? directorTitular.getApellidos()
                                        : "Por asignar";
                        String nombresDir = directorTitular != null && directorTitular.getNombres() != null
                                        ? directorTitular.getNombres()
                                        : "Director Titular";
                        String areaFuncional = subalcaldia + " / " + colegio;
                        String cargoSie = "Director(a) de Unidad Educativa · SIE " + sie;

                        PdfPTable respTable = new PdfPTable(4);
                        respTable.setWidthPercentage(100f);
                        respTable.setWidths(new float[] { 20f, 30f, 20f, 30f });
                        respTable.setSpacingAfter(8f);
                        agregarCeldaMeta(respTable, "Cédula de Identidad:", ciDir, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Cargo / SIE:", cargoSie, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Apellidos:", apellidosDir, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Nombres:", nombresDir, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Área Funcional:", areaFuncional, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Trámite Origen:", "Solicitud de Dotación #"
                                        + (dotacion != null && dotacion.getIdSolicitudDotacion() != null
                                                        ? dotacion.getIdSolicitudDotacion()
                                                        : "-"),
                                        fontBold, fontRegular);
                        document.add(respTable);

                        // 3. Detalle de Movimiento (con repetición de encabezado al cambiar de hoja)
                        Paragraph pSecDet = new Paragraph("DETALLE DE MOVIMIENTO DE BIENES DE USO ASIGNADOS",
                                        fontSeccion);
                        pSecDet.setSpacingAfter(3f);
                        document.add(pSecDet);

                        PdfPTable tablaActivos = new PdfPTable(5);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 6f, 22f, 30f, 21f, 21f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSplitLate(false);
                        tablaActivos.setSpacingAfter(8f);

                        String[] headersDot = { "Nro.", "Código", "Descripción", "Ambiente / Otr. Códigos",
                                        "Observaciones" };
                        for (String h : headersDot) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4.5f);
                                tablaActivos.addCell(cell);
                        }

                        int totalBienes = (activos != null && !activos.isEmpty())
                                        ? activos.size()
                                        : (dotacion != null && dotacion.getCantidad() != null ? dotacion.getCantidad()
                                                        : 0);

                        String obsGeneral = (dotacion != null && dotacion.getMotivoDictamen() != null
                                        && !dotacion.getMotivoDictamen().isBlank())
                                                        ? dotacion.getMotivoDictamen().trim()
                                                        : ((dotacion != null && dotacion.getDescripcionPedido() != null)
                                                                        ? dotacion.getDescripcionPedido().trim()
                                                                        : "Dotación Escolar GAMLP");

                        if (activos != null && !activos.isEmpty()) {
                                int idx = 1;
                                for (ActivoFijo a : activos) {
                                        Color filaColor = (idx % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        String codPat = a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                        : "-";
                                        CatalogoBien cat = a.getCatalogoBien();
                                        String desc = cat != null
                                                        ? ((cat.getNombreBien() != null ? cat.getNombreBien()
                                                                        : "Bien Mueble")
                                                                        + (cat.getDescripcion() != null && !cat
                                                                                        .getDescripcion().isBlank()
                                                                                                        ? " — " + cat.getDescripcion()
                                                                                                        : ""))
                                                        : "Mobiliario Escolar";
                                        String amb = (a.getAmbiente() != null
                                                        && a.getAmbiente().getNombreAmbiente() != null)
                                                                        ? a.getAmbiente().getNombreAmbiente()
                                                                        : (nombreAmbienteDestino != null
                                                                                        && !nombreAmbienteDestino
                                                                                                        .isBlank() ? nombreAmbienteDestino
                                                                                                                        : "Aula Asignada");
                                        String clasif = (cat != null && cat.getCodigoClasificador() != null)
                                                        ? (" | Clasif: " + cat.getCodigoClasificador())
                                                        : "";
                                        String estado = formatearEstadoFisico(a.getEstadoFisico());

                                        agregarCeldaFila(tablaActivos, String.valueOf(idx++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, codPat, Element.ALIGN_CENTER, fontBold,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, desc, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, amb + clasif, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, "Estado: " + estado + " · " + obsGeneral,
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                }
                        } else {
                                PdfPCell empty = new PdfPCell(new Phrase("Detalle de dotación: "
                                                + (dotacion != null && dotacion.getDescripcionPedido() != null
                                                                ? dotacion.getDescripcionPedido()
                                                                : "Bienes escolares")
                                                + " (" + totalBienes + " unidades)", fontRegular));
                                empty.setColspan(5);
                                empty.setPadding(8f);
                                tablaActivos.addCell(empty);
                        }

                        // Totalizador oficial
                        PdfPCell cellTotLabel = new PdfPCell(
                                        new Phrase("TOTAL BIENES DE USO: " + totalBienes, fontBold));
                        cellTotLabel.setColspan(5);
                        cellTotLabel.setHorizontalAlignment(Element.ALIGN_RIGHT);
                        cellTotLabel.setBackgroundColor(COLOR_GRIS_FONDO);
                        cellTotLabel.setBorderColor(COLOR_BORDE);
                        cellTotLabel.setPadding(5f);
                        tablaActivos.addCell(cellTotLabel);

                        document.add(tablaActivos);

                        // 4. Cláusula (a): Art. 148° D.S. 181 NB-SABS y Ley N° 1178 (envuelta en tabla
                        // 100% para evitar recorte en margen derecho)
                        PdfPTable clausulaATable = new PdfPTable(1);
                        clausulaATable.setWidthPercentage(100f);
                        clausulaATable.setSpacingAfter(6f);
                        Paragraph pClausulaA = new Paragraph(
                                        "RESPONSABILIDAD POR CUSTODIA Y USO (ART. 148° D.S. 181 NB-SABS Y LEY N° 1178): "
                                                        + "En cumplimiento del Art. 148° del D.S. 181 (Normas Básicas del Sistema de Administración de Bienes y Servicios - NB-SABS) "
                                                        + "y en estricta sujeción a la Ley N° 1178 de Administración y Control Gubernamentales, el funcionario responsable que suscribe "
                                                        + "asume plena responsabilidad administrativa y civil por el uso adecuado, custodia, salvaguarda, conservación, así como por "
                                                        + "la pérdida, destrucción, daño o maltrato de los bienes de uso detallados en el presente formulario.",
                                        fontLegal);
                        pClausulaA.setAlignment(Element.ALIGN_JUSTIFIED);
                        pClausulaA.setLeading(10f);
                        PdfPCell cellClausulaA = new PdfPCell();
                        cellClausulaA.setBorder(PdfPCell.NO_BORDER);
                        cellClausulaA.setPaddingLeft(0f);
                        cellClausulaA.setPaddingRight(2f);
                        cellClausulaA.setPaddingTop(0f);
                        cellClausulaA.setPaddingBottom(0f);
                        cellClausulaA.addElement(pClausulaA);
                        clausulaATable.addCell(cellClausulaA);
                        document.add(clausulaATable);

                        // 5. Cláusula (c): Advertencia destacada en negrita
                        Paragraph pClausulaC = new Paragraph(
                                        "El presente formulario no constituye la totalidad de los bienes asignados al funcionario.",
                                        fontAdvNegrita);
                        pClausulaC.setAlignment(Element.ALIGN_CENTER);
                        pClausulaC.setSpacingAfter(10f);
                        document.add(pClausulaC);

                        // 6. Bloques de Firma y Sello
                        PdfPTable tablaFirmas = new PdfPTable(2);
                        tablaFirmas.setWidthPercentage(100f);
                        tablaFirmas.setWidths(new float[] { 50f, 50f });
                        tablaFirmas.setSpacingBefore(12f);
                        tablaFirmas.setSpacingAfter(10f);

                        String nombreCompletoDir = (nombresDir + " " + apellidosDir).trim();
                        PdfPCell cellF1 = new PdfPCell();
                        cellF1.setBorder(PdfPCell.NO_BORDER);
                        Paragraph pF1 = new Paragraph(
                                        "\n\n___________________________________\n"
                                                        + "FUNCIONARIO RESPONSABLE\n"
                                                        + nombreCompletoDir + "\n"
                                                        + "CI: " + ciDir + "\n"
                                                        + colegio + " (SIE: " + sie + ")",
                                        fontBold);
                        pF1.setAlignment(Element.ALIGN_CENTER);
                        cellF1.addElement(pF1);

                        PdfPCell cellF2 = new PdfPCell();
                        cellF2.setBorder(PdfPCell.NO_BORDER);
                        Paragraph pF2 = new Paragraph(
                                        "\n\n___________________________________\n"
                                                        + "TÉCNICO INVENTARIADOR - UBM\n"
                                                        + nomOperadorUbm + "\n"
                                                        + "Unidad de Bienes Muebles (GAMLP)\n"
                                                        + "Firma y Sello Oficial",
                                        fontBold);
                        pF2.setAlignment(Element.ALIGN_CENTER);
                        cellF2.addElement(pF2);

                        tablaFirmas.addCell(cellF1);
                        tablaFirmas.addCell(cellF2);
                        document.add(tablaFirmas);

                        // 7. Cláusula (b) debajo de firmas: Advertencia de Devolución Obligatoria por
                        // Cesación o Traslado
                        PdfPTable advTable = new PdfPTable(1);
                        advTable.setWidthPercentage(100f);
                        PdfPCell advCell = new PdfPCell(new Phrase(
                                        "ADVERTENCIA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO: "
                                                        + "Al dejar de prestar servicios en el Gobierno Autónomo Municipal de La Paz (GAMLP) o al ser transferido/rotado de Unidad Educativa o dependencia, "
                                                        + "el funcionario responsable tiene la obligación ineludible de devolver la totalidad de los activos fijos asignados a través de la Unidad de Bienes Muebles (UBM), "
                                                        + "bajo alternativa de determinarse responsabilidad por la Función Pública conforme a la Ley N° 1178.",
                                        fontLegal));
                        advCell.setHorizontalAlignment(Element.ALIGN_JUSTIFIED);
                        advCell.setBackgroundColor(COLOR_GRIS_FONDO);
                        advCell.setBorderColor(COLOR_BORDE);
                        advCell.setPadding(6f);
                        advTable.addCell(advCell);
                        document.add(advTable);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Formulario I de Dotación en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Acta de Dotación en PDF", e);
                }
        }

        @Override
        public byte[] generarPdfReporteAsignacionesFuncionario(ReporteAsignacionesFuncionarioDTO reporte) {
                String ciRef = reporte != null && reporte.getCarnetIdentidad() != null ? reporte.getCarnetIdentidad()
                                : "SN";
                log.info("Generando Reporte Oficial: Asignaciones por Funcionario (Detallado) para CI: {}", ciRef);

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 32, 32, 32, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String elab = reporte != null && reporte.getElaboradoPor() != null ? reporte.getElaboradoPor()
                                        : "UBM - GAMLP";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elab, "REP-FUNC-" + ciRef));
                        document.open();

                        Font fontInst = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, COLOR_PRIMARIO);
                        Font fontInstSub = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.DARK_GRAY);
                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11.5f, COLOR_PRIMARIO);
                        Font fontSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, COLOR_PRIMARIO);
                        Font fontBloque = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8f, Color.WHITE);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 7.3f, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.3f, Color.WHITE);
                        Font fontTotalFinal = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, COLOR_PRIMARIO);
                        Font fontLegal = FontFactory.getFont(FontFactory.HELVETICA, 7f, Color.DARK_GRAY);

                        DateTimeFormatter fmtFechaCorta = DateTimeFormatter.ofPattern("dd/MM/yyyy");

                        // 1. Encabezado Institucional con Logos Oficiales GAMLP
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "Secretaría Ejecutiva · Dirección de Administración General · Unidad de Bienes Muebles (UBM)",
                                        "REPORTE — ASIGNACIONES POR FUNCIONARIO (DETALLADO)"));

                        // 2. Cabecera del Funcionario
                        String ci = reporte != null && reporte.getCarnetIdentidad() != null
                                        ? reporte.getCarnetIdentidad()
                                        : "N/D";
                        String cargoSie = reporte != null && reporte.getCargoSie() != null ? reporte.getCargoSie()
                                        : "Funcionario Custodio";
                        String apellidos = reporte != null && reporte.getApellidos() != null ? reporte.getApellidos()
                                        : "";
                        String nombres = reporte != null && reporte.getNombres() != null ? reporte.getNombres() : "";
                        String subalcaldia = reporte != null && reporte.getSubalcaldia() != null
                                        ? reporte.getSubalcaldia()
                                        : "Municipio de La Paz";
                        String nombreColegio = reporte != null && reporte.getNombreColegio() != null
                                        ? reporte.getNombreColegio()
                                        : "Unidad Educativa";
                        String ubicacion = reporte != null && reporte.getUbicacionCompleta() != null
                                        ? reporte.getUbicacionCompleta()
                                        : ("EDUCACIÓN / " + subalcaldia + " / " + nombreColegio);
                        String fechaEmisionStr = (reporte != null && reporte.getFechaEmision() != null)
                                        ? reporte.getFechaEmision().format(DATE_TIME_FORMATTER)
                                        : LocalDateTime.now().format(DATE_TIME_FORMATTER);

                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 18f, 32f, 18f, 32f });
                        metaTable.setSpacingAfter(8f);
                        agregarCeldaMeta(metaTable, "CI:", ci, fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Cargo / SIE:", cargoSie, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Apellidos:", apellidos, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Nombres:", nombres, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Ubicación:", ubicacion, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha Emisión:", fechaEmisionStr, fontBold, fontRegular);
                        document.add(metaTable);

                        // 3. Jerarquía Institucional
                        PdfPTable jerarquiaTable = new PdfPTable(1);
                        jerarquiaTable.setWidthPercentage(100f);
                        jerarquiaTable.setSpacingAfter(8f);
                        PdfPCell jCell = new PdfPCell(new Phrase(
                                        "Activos Registrados en GEOPAT-EDU  >  Sector: EDUCACIÓN  >  Área Funcional: "
                                                        + subalcaldia + "  >  Oficina / U.E.: " + nombreColegio,
                                        fontBold));
                        jCell.setBackgroundColor(COLOR_GRIS_FONDO);
                        jCell.setBorderColor(COLOR_BORDE);
                        jCell.setPadding(5f);
                        jerarquiaTable.addCell(jCell);
                        document.add(jerarquiaTable);

                        List<ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO> bloques = (reporte != null
                                        && reporte.getBloques() != null) ? reporte.getBloques()
                                                        : java.util.Collections.emptyList();
                        int totalActivos = reporte != null ? reporte.getTotalActivos() : 0;

                        // 4. Bloques Agrupados por Formulario / Acta y Fecha de Asignación
                        if (bloques.isEmpty() || totalActivos == 0) {
                                PdfPTable emptyTable = new PdfPTable(1);
                                emptyTable.setWidthPercentage(100f);
                                emptyTable.setSpacingAfter(10f);
                                PdfPCell emptyCell = new PdfPCell(new Phrase(
                                                "No registra bienes muebles vigentes bajo su custodia a la fecha.",
                                                fontRegular));
                                emptyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                emptyCell.setPadding(12f);
                                emptyCell.setBorderColor(COLOR_BORDE);
                                emptyTable.addCell(emptyCell);
                                document.add(emptyTable);
                        } else {
                                for (ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO bloque : bloques) {
                                        String formResp = bloque.getFormularioRespaldo() != null
                                                        ? bloque.getFormularioRespaldo()
                                                        : "SIN-REF";
                                        String fechaAsigStr = bloque.getFechaAsignacion() != null
                                                        ? bloque.getFechaAsignacion().format(fmtFechaCorta)
                                                        : "N/D";
                                        String origenStr = bloque.getOrigenEtiqueta() != null
                                                        ? ("  |  Origen: " + bloque.getOrigenEtiqueta())
                                                        : "";

                                        PdfPTable bannerBloque = new PdfPTable(1);
                                        bannerBloque.setWidthPercentage(100f);
                                        bannerBloque.setSpacingBefore(4f);
                                        PdfPCell bCell = new PdfPCell(new Phrase(
                                                        "Formulario / Respaldo: " + formResp
                                                                        + "   |   Fecha Asignación: " + fechaAsigStr
                                                                        + origenStr,
                                                        fontBloque));
                                        bCell.setBackgroundColor(new Color(45, 78, 120));
                                        bCell.setPadding(4.5f);
                                        bCell.setBorderColor(COLOR_BORDE);
                                        bannerBloque.addCell(bCell);
                                        document.add(bannerBloque);

                                        PdfPTable tablaBloque = new PdfPTable(5);
                                        tablaBloque.setWidthPercentage(100f);
                                        tablaBloque.setWidths(new float[] { 18f, 15f, 20f, 31f, 16f });
                                        tablaBloque.setHeaderRows(1);
                                        tablaBloque.setSpacingAfter(6f);

                                        String[] cols = { "CÓDIGO", "CÓDIGO ANTERIOR", "AMBIENTE / ESTADO",
                                                        "DESCRIPCIÓN", "ACTA / RESPALDO" };
                                        for (String col : cols) {
                                                PdfPCell hc = new PdfPCell(new Phrase(col, fontHeaderTabla));
                                                hc.setBackgroundColor(COLOR_PRIMARIO);
                                                hc.setHorizontalAlignment(Element.ALIGN_CENTER);
                                                hc.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                                hc.setPadding(4f);
                                                tablaBloque.addCell(hc);
                                        }

                                        List<ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO> items = bloque
                                                        .getItems() != null ? bloque.getItems()
                                                                        : java.util.Collections.emptyList();
                                        int idx = 1;
                                        for (ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO item : items) {
                                                Color bg = (idx++ % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                                agregarCeldaFila(tablaBloque, item.getCodigoPatrimonial(),
                                                                Element.ALIGN_CENTER, fontBold, bg);
                                                agregarCeldaFila(tablaBloque,
                                                                item.getCodigoAnterior() != null
                                                                                ? item.getCodigoAnterior()
                                                                                : "-",
                                                                Element.ALIGN_CENTER, fontRegular, bg);
                                                agregarCeldaFila(tablaBloque, item.getAmbienteEstado(),
                                                                Element.ALIGN_LEFT, fontRegular, bg);
                                                agregarCeldaFila(tablaBloque, item.getDescripcion(), Element.ALIGN_LEFT,
                                                                fontRegular, bg);
                                                agregarCeldaFila(tablaBloque, item.getActaRespaldo(),
                                                                Element.ALIGN_CENTER, fontRegular, bg);
                                        }

                                        PdfPCell subCell = new PdfPCell(new Phrase(
                                                        "Subtotal Formulario (" + formResp + "): " + items.size()
                                                                        + " activo(s)",
                                                        fontBold));
                                        subCell.setColspan(5);
                                        subCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                                        subCell.setBackgroundColor(COLOR_GRIS_FONDO);
                                        subCell.setBorderColor(COLOR_BORDE);
                                        subCell.setPadding(4f);
                                        tablaBloque.addCell(subCell);

                                        document.add(tablaBloque);
                                }
                        }

                        // 5. Totales Jerárquicos y Cierre Final
                        PdfPTable totTable = new PdfPTable(2);
                        totTable.setWidthPercentage(100f);
                        totTable.setWidths(new float[] { 75f, 25f });
                        totTable.setSpacingBefore(6f);
                        totTable.setSpacingAfter(8f);

                        agregarCeldaFila(totTable, "Total Oficina / U.E. (" + nombreColegio + ")", Element.ALIGN_RIGHT,
                                        fontRegular, Color.WHITE);
                        agregarCeldaFila(totTable, String.valueOf(totalActivos), Element.ALIGN_CENTER, fontBold,
                                        Color.WHITE);

                        agregarCeldaFila(totTable, "Total Área Funcional (" + subalcaldia + ")", Element.ALIGN_RIGHT,
                                        fontRegular, COLOR_GRIS_FONDO);
                        agregarCeldaFila(totTable, String.valueOf(totalActivos), Element.ALIGN_CENTER, fontBold,
                                        COLOR_GRIS_FONDO);

                        agregarCeldaFila(totTable, "Total Sector: EDUCACIÓN", Element.ALIGN_RIGHT, fontRegular,
                                        Color.WHITE);
                        agregarCeldaFila(totTable, String.valueOf(totalActivos), Element.ALIGN_CENTER, fontBold,
                                        Color.WHITE);

                        PdfPCell cierreCell = new PdfPCell(new Phrase(
                                        "Total activos asignados al funcionario: " + totalActivos, fontTotalFinal));
                        cierreCell.setColspan(2);
                        cierreCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
                        cierreCell.setBackgroundColor(new Color(232, 240, 250));
                        cierreCell.setBorderColor(COLOR_PRIMARIO);
                        cierreCell.setPadding(6f);
                        totTable.addCell(cierreCell);

                        document.add(totTable);

                        // 6. Nota Normativa
                        Paragraph pNota = new Paragraph(
                                        "NOTA NORMATIVA: El presente reporte consolidado se emite conforme al Art. 148° del D.S. 181 (NB-SABS) "
                                                        + "y la Ley N° 1178 de Administración y Control Gubernamentales, reflejando el estado vigente de custodia patrimonial en GEOPAT-EDU.",
                                        fontLegal);
                        pNota.setAlignment(Element.ALIGN_JUSTIFIED);
                        document.add(pNota);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Reporte de Asignaciones por Funcionario en PDF: {}", e.getMessage(),
                                        e);
                        throw new RuntimeException("Error al generar Reporte de Asignaciones por Funcionario en PDF",
                                        e);
                }
        }

        @Override
        public byte[] generarPdfActaTransferenciaEntreUe(TransferenciaCustodia transferencia,
                        List<ActivoFijo> activos) {
                String codigoActa = transferencia != null && transferencia.getCodigoActa() != null
                                ? transferencia.getCodigoActa()
                                : "TRF-SIN-CODIGO";
                log.info("Generando Acta Oficial de Transferencia entre U.E. en PDF para código: {}", codigoActa);

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 36, 36, 36, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String elabTrf = (transferencia != null && transferencia.getUsuarioUbm() != null)
                                        ? ((transferencia.getUsuarioUbm().getNombres() != null
                                                        ? transferencia.getUsuarioUbm().getNombres()
                                                        : "") + " "
                                                        + (transferencia.getUsuarioUbm().getApellidos() != null
                                                                        ? transferencia.getUsuarioUbm().getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "UBM - GAMLP";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent(elabTrf, codigoActa));
                        document.open();

                        Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, COLOR_PRIMARIO);
                        Font fontSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Color.DARK_GRAY);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
                        Font fontLegal = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.DARK_GRAY);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.WHITE);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) · SISTEMA GEOPAT-EDU",
                                        "ACTA OFICIAL DE TRANSFERENCIA PARCIAL DE CUSTODIA ENTRE UNIDADES EDUCATIVAS"));

                        String fechaTexto = (transferencia != null && transferencia.getFechaCreacion() != null)
                                        ? transferencia.getFechaCreacion().format(DATE_TIME_FORMATTER)
                                        : LocalDateTime.now().format(DATE_TIME_FORMATTER);
                        String ueOrigenNombre = (transferencia != null && transferencia.getUeOrigen() != null)
                                        ? transferencia.getUeOrigen().getNombreColegio()
                                        : "No especificada";
                        String ueDestinoNombre = (transferencia != null && transferencia.getUeDestino() != null)
                                        ? transferencia.getUeDestino().getNombreColegio()
                                        : "No especificada";
                        String ambDestinoNombre = (transferencia != null && transferencia.getAmbienteDestino() != null)
                                        ? transferencia.getAmbienteDestino().getNombreAmbiente()
                                        : "No especificado";

                        Usuario dirOrig = transferencia != null ? transferencia.getDirectorOrigen() : null;
                        Usuario dirDest = transferencia != null ? transferencia.getDirectorDestino() : null;
                        Usuario userUbm = transferencia != null ? transferencia.getUsuarioUbm() : null;

                        String nomDirOrig = dirOrig != null
                                        ? ((dirOrig.getNombres() != null ? dirOrig.getNombres() : "") + " "
                                                        + (dirOrig.getApellidos() != null ? dirOrig.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Dirección Vacante / Sin Titular";
                        String ciDirOrig = (dirOrig != null && dirOrig.getCarnetIdentidad() != null)
                                        ? dirOrig.getCarnetIdentidad()
                                        : "N/A";
                        String nomDirDest = dirDest != null
                                        ? ((dirDest.getNombres() != null ? dirDest.getNombres() : "") + " "
                                                        + (dirDest.getApellidos() != null ? dirDest.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Director Destino";
                        String ciDirDest = (dirDest != null && dirDest.getCarnetIdentidad() != null)
                                        ? dirDest.getCarnetIdentidad()
                                        : "N/A";
                        String nomUbm = userUbm != null
                                        ? ((userUbm.getNombres() != null ? userUbm.getNombres() : "") + " "
                                                        + (userUbm.getApellidos() != null ? userUbm.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Unidad de Bienes Muebles";

                        String motivo = (transferencia != null && transferencia.getMotivo() != null)
                                        ? transferencia.getMotivo()
                                        : "-";
                        int total = activos != null ? activos.size()
                                        : (transferencia != null && transferencia.getTotalActivos() != null
                                                        ? transferencia.getTotalActivos()
                                                        : 0);

                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 22f, 28f, 22f, 28f });
                        metaTable.setSpacingAfter(10f);

                        agregarCeldaMeta(metaTable, "Código de Acta:", codigoActa, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Fecha de Emisión:", fechaTexto, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "U.E. de Origen (Entrega):", ueOrigenNombre, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Director Origen:", nomDirOrig + " (CI: " + ciDirOrig + ")",
                                        fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "U.E. de Destino (Recibe):", ueDestinoNombre, fontBold,
                                        fontRegular);
                        agregarCeldaMeta(metaTable, "Director Destino:", nomDirDest + " (CI: " + ciDirDest + ")",
                                        fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Ambiente Destino:", ambDestinoNombre, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Total Bienes Transferidos:", String.valueOf(total), fontBold,
                                        fontRegular);

                        document.add(metaTable);

                        PdfPTable motivoTable = new PdfPTable(1);
                        motivoTable.setWidthPercentage(100f);
                        motivoTable.setSpacingAfter(12f);
                        PdfPCell motivoCell = new PdfPCell(
                                        new Phrase("Motivo / Respaldo Administrativo: " + motivo, fontRegular));
                        motivoCell.setBackgroundColor(COLOR_GRIS_FONDO);
                        motivoCell.setBorderColor(COLOR_BORDE);
                        motivoCell.setPadding(6f);
                        motivoTable.addCell(motivoCell);
                        document.add(motivoTable);

                        // Tabla numerada de bienes transferidos
                        PdfPTable tablaActivos = new PdfPTable(5);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 6f, 22f, 30f, 26f, 16f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSpacingAfter(12f);

                        String[] headers = { "N°", "Código Patrimonial (15 dígitos)", "Bien Clasificador",
                                        "Descripción / Detalle", "Estado Físico" };
                        for (String h : headers) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4.5f);
                                tablaActivos.addCell(cell);
                        }

                        if (activos != null && !activos.isEmpty()) {
                                int idx = 1;
                                for (ActivoFijo a : activos) {
                                        Color filaColor = (idx % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        String cod = a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                        : "N/A";
                                        CatalogoBien cat = a.getCatalogoBien();
                                        String nombreBien = cat != null && cat.getNombreBien() != null
                                                        ? cat.getNombreBien()
                                                        : "Bien Mueble";
                                        String descripcion = cat != null && cat.getDescripcion() != null
                                                        && !cat.getDescripcion().isBlank()
                                                                        ? cat.getDescripcion()
                                                                        : "-";
                                        String estado = formatearEstadoFisico(a.getEstadoFisico());

                                        agregarCeldaFila(tablaActivos, String.valueOf(idx++), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, cod, Element.ALIGN_CENTER, fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos, nombreBien, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, descripcion, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, estado, Element.ALIGN_CENTER, fontRegular,
                                                        filaColor);
                                }
                        } else {
                                PdfPCell empty = new PdfPCell(new Phrase(
                                                "No se registran bienes en este lote de transferencia.", fontRegular));
                                empty.setColspan(5);
                                empty.setPadding(8f);
                                empty.setHorizontalAlignment(Element.ALIGN_CENTER);
                                tablaActivos.addCell(empty);
                        }
                        document.add(tablaActivos);

                        // Cláusula legal normativa completa (Art. 148° D.S. 181 NB-SABS, Ley N° 1178 y
                        // devolución obligatoria)
                        Paragraph pLegal = new Paragraph(
                                        "CONFORMIDAD ADMINISTRATIVA Y CUSTODIA PATRIMONIAL:\n" +
                                                        "En cumplimiento del Art. 148° del D.S. 181 (Normas Básicas del Sistema de Administración de Bienes y Servicios — NB-SABS), "
                                                        +
                                                        "la Ley N° 1178 (SAFCO) de Administración y Control Gubernamentales y las disposiciones de la Unidad de Bienes Muebles (UBM) del GAMLP, "
                                                        +
                                                        "se deja constancia de la transferencia parcial de custodia de los bienes detallados desde "
                                                        + ueOrigenNombre + " hacia " + ueDestinoNombre +
                                                        " (ambiente destino: " + ambDestinoNombre
                                                        + "). La autoridad de origen queda descargada de la custodia patrimonial de los bienes detallados "
                                                        +
                                                        "y la autoridad de destino asume plena responsabilidad administrativa, civil y física sobre su uso, conservación y salvaguarda a partir de la "
                                                        +
                                                        "presente fecha, quedando sujeta a la devolución obligatoria de los bienes recibidos al término de sus funciones o ante requerimiento institucional.",
                                        fontLegal);
                        pLegal.setAlignment(Element.ALIGN_JUSTIFIED);
                        pLegal.setSpacingAfter(16f);
                        document.add(pLegal);

                        String ciUbm = (userUbm != null && userUbm.getCarnetIdentidad() != null
                                        && !userUbm.getCarnetIdentidad().isBlank())
                                                        ? userUbm.getCarnetIdentidad()
                                                        : "N/A";

                        // Bloque de 3 firmas: Director(a) Origen, Director(a) Destino y V°B°
                        // Funcionario UBM Autorizador
                        PdfPTable firmasTable = new PdfPTable(3);
                        firmasTable.setWidthPercentage(100f);
                        firmasTable.setWidths(new float[] { 33.3f, 33.3f, 33.4f });
                        firmasTable.setSpacingBefore(18f);
                        firmasTable.setSpacingAfter(12f);

                        PdfPCell cellF1 = new PdfPCell();
                        cellF1.setBorder(PdfPCell.NO_BORDER);
                        cellF1.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pF1 = new Paragraph("\n\n\n___________________________\n" +
                                        "ENTREGA CONFORME\n" +
                                        "DIRECTOR(A) U.E. DE ORIGEN\n" +
                                        nomDirOrig + "\n" +
                                        "CI: " + ciDirOrig + "\n" +
                                        ueOrigenNombre, fontBold);
                        pF1.setAlignment(Element.ALIGN_CENTER);
                        cellF1.addElement(pF1);

                        PdfPCell cellF2 = new PdfPCell();
                        cellF2.setBorder(PdfPCell.NO_BORDER);
                        cellF2.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pF2 = new Paragraph("\n\n\n___________________________\n" +
                                        "RECIBE CONFORME\n" +
                                        "DIRECTOR(A) U.E. DE DESTINO\n" +
                                        nomDirDest + "\n" +
                                        "CI: " + ciDirDest + "\n" +
                                        ueDestinoNombre, fontBold);
                        pF2.setAlignment(Element.ALIGN_CENTER);
                        cellF2.addElement(pF2);

                        PdfPCell cellF3 = new PdfPCell();
                        cellF3.setBorder(PdfPCell.NO_BORDER);
                        cellF3.setHorizontalAlignment(Element.ALIGN_CENTER);
                        Paragraph pF3 = new Paragraph("\n\n\n___________________________\n" +
                                        "V°B° AUTORIZACIÓN UBM\n" +
                                        "UNIDAD DE BIENES MUEBLES\n" +
                                        nomUbm + "\n" +
                                        "CI: " + ciUbm + "\n" +
                                        "GAMLP - UBM", fontBold);
                        pF3.setAlignment(Element.ALIGN_CENTER);
                        cellF3.addElement(pF3);

                        firmasTable.addCell(cellF1);
                        firmasTable.addCell(cellF2);
                        firmasTable.addCell(cellF3);
                        document.add(firmasTable);

                        Paragraph pFooter = new Paragraph(
                                        "\nDocumento oficial generado por GEOPAT-EDU (Código " + codigoActa
                                                        + " | Registrado por UBM: " + nomUbm + "). " +
                                                        "Una vez suscrito por ambos Directores, subir el ejemplar firmado en PDF al sistema para respaldo documental.",
                                        fontFooter);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Acta de Transferencia entre U.E. en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Acta de Transferencia entre U.E. en PDF", e);
                }
        }

        @Override
        public byte[] generarPdfActaIncorporacion(
                        SolicitudIncorporacion solicitud,
                        List<DetalleActivoIncorporacion> detalles,
                        List<ActivoFijo> activos,
                        Usuario directorTitular,
                        Usuario evaluadorUbm) {
                Integer idInc = solicitud != null ? solicitud.getIdSolicitudInc() : 0;
                log.info("Generando Formulario I — Acta de Incorporación de Bienes de Uso en PDF para solicitud ID: {}",
                                idInc);
                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 34, 34, 34, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);

                        UnidadEducativa ue = solicitud != null ? solicitud.getUnidadEducativa() : null;
                        LocalDateTime fechaBase = (solicitud != null && solicitud.getFechaRegistro() != null)
                                        ? solicitud.getFechaRegistro()
                                        : LocalDateTime.now();

                        String nroActa = null;
                        if (solicitud != null && solicitud.getObservacion() != null) {
                                java.util.regex.Matcher mActa = java.util.regex.Pattern
                                                .compile("ACTA-INC-\\d{4}-\\d{1,5}")
                                                .matcher(solicitud.getObservacion());
                                if (mActa.find()) {
                                        nroActa = mActa.group(0);
                                }
                        }
                        if (nroActa == null || nroActa.isBlank()) {
                                nroActa = "ACTA-INC-" + fechaBase.getYear() + "-"
                                                + String.format("%05d", idInc != null ? idInc : 0);
                        }

                        String nomEvaluador = evaluadorUbm != null
                                        ? ((evaluadorUbm.getNombres() != null ? evaluadorUbm.getNombres() : "") + " "
                                                        + (evaluadorUbm.getApellidos() != null
                                                                        ? evaluadorUbm.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Técnico Evaluador - UBM";
                        if (nomEvaluador.isBlank()) {
                                nomEvaluador = "Técnico Evaluador - UBM";
                        }

                        writer.setPageEvent(new PiePaginaOficialPdfEvent(nomEvaluador, nroActa));
                        document.open();

                        Font fontInst = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, COLOR_PRIMARIO);
                        Font fontInstSub = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.DARK_GRAY);
                        Font fontSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, COLOR_PRIMARIO);
                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.BLACK);
                        Font fontHeaderTabla = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.WHITE);
                        Font fontLegal = FontFactory.getFont(FontFactory.HELVETICA, 7f, Color.DARK_GRAY);
                        Font fontAdvNegrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8f, COLOR_PRIMARIO);

                        String subalcaldia = "Municipio de La Paz";
                        if (ue != null && ue.getSieInfraestructura() != null
                                        && ue.getSieInfraestructura().getDistritoMunicipal() != null
                                        && ue.getSieInfraestructura().getDistritoMunicipal().getSubalcaldia() != null
                                        && ue.getSieInfraestructura().getDistritoMunicipal().getSubalcaldia()
                                                        .getNombreSubalcaldia() != null) {
                                subalcaldia = ue.getSieInfraestructura().getDistritoMunicipal().getSubalcaldia()
                                                .getNombreSubalcaldia();
                        }
                        String colegio = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Unidad Educativa";
                        String sie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "N/A";
                        Integer origCod = solicitud != null ? solicitud.getOrigenIncorporacion() : null;
                        String origenTexto = Integer.valueOf(3).equals(origCod)
                                        ? "Recursos Propios / Junta Escolar"
                                        : (Integer.valueOf(2).equals(origCod) ? "Donación Externa / ONG"
                                                        : "Incorporación Patrimonial");

                        // 1. Encabezado Institucional con Logos Oficiales GAMLP
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "Secretaría Ejecutiva · Dirección de Administración General · Unidad de Bienes Muebles (UBM)",
                                        "FORMULARIO I — ACTA DE INCORPORACIÓN DE BIENES DE USO",
                                        "REGISTRO PATRIMONIAL POR DONACIÓN O RECURSOS PROPIOS"));

                        // 1b. Banda de Sector y Recuadro de Control Superior Derecho
                        PdfPTable headerTable = new PdfPTable(2);
                        headerTable.setWidthPercentage(100f);
                        headerTable.setWidths(new float[] { 58f, 42f });
                        headerTable.setSpacingAfter(8f);

                        PdfPCell cellIzq = new PdfPCell();
                        cellIzq.setBorderColor(COLOR_BORDE);
                        cellIzq.setVerticalAlignment(Element.ALIGN_MIDDLE);
                        cellIzq.setPadding(6f);
                        cellIzq.addElement(new Paragraph("SECTOR: 3 - EDUCACIÓN", fontInst));
                        cellIzq.addElement(new Paragraph("Subalcaldía / Macrodistrito: " + subalcaldia, fontBold));
                        cellIzq.addElement(new Paragraph("Unidad Educativa: " + colegio + " (SIE: " + sie + ")",
                                        fontInstSub));
                        headerTable.addCell(cellIzq);

                        PdfPCell cellDer = new PdfPCell();
                        cellDer.setBorderColor(COLOR_BORDE);
                        cellDer.setBackgroundColor(COLOR_GRIS_FONDO);
                        cellDer.setPadding(4f);
                        PdfPTable ctrlTable = new PdfPTable(2);
                        ctrlTable.setWidthPercentage(100f);
                        ctrlTable.setWidths(new float[] { 42f, 58f });
                        agregarCeldaMeta(ctrlTable, "N° Acta Inc.:", nroActa, fontBold, fontBold);
                        agregarCeldaMeta(ctrlTable, "Día / Mes / Año:",
                                        String.format("%02d / %02d / %04d", fechaBase.getDayOfMonth(),
                                                        fechaBase.getMonthValue(), fechaBase.getYear()),
                                        fontBold, fontRegular);
                        agregarCeldaMeta(ctrlTable, "Origen:", origenTexto, fontBold, fontRegular);
                        cellDer.addElement(ctrlTable);
                        headerTable.addCell(cellDer);
                        document.add(headerTable);

                        // 2. Datos del Responsable de Custodia
                        Paragraph pSecResp = new Paragraph("DATOS DEL RESPONSABLE DE CUSTODIA", fontSeccion);
                        pSecResp.setSpacingAfter(3f);
                        document.add(pSecResp);

                        String ciDir = directorTitular != null && directorTitular.getCarnetIdentidad() != null
                                        ? directorTitular.getCarnetIdentidad()
                                        : "N/D";
                        String apellidosDir = directorTitular != null && directorTitular.getApellidos() != null
                                        ? directorTitular.getApellidos()
                                        : "Por asignar";
                        String nombresDir = directorTitular != null && directorTitular.getNombres() != null
                                        ? directorTitular.getNombres()
                                        : "Director Titular";

                        PdfPTable respTable = new PdfPTable(4);
                        respTable.setWidthPercentage(100f);
                        respTable.setWidths(new float[] { 20f, 30f, 20f, 30f });
                        respTable.setSpacingAfter(8f);
                        agregarCeldaMeta(respTable, "Cédula de Identidad:", ciDir, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Cargo / SIE:", "Director(a) de Unidad Educativa · SIE " + sie,
                                        fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Apellidos:", apellidosDir, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Nombres:", nombresDir, fontBold, fontRegular);
                        agregarCeldaMeta(respTable, "Área Funcional:", subalcaldia + " / " + colegio, fontBold,
                                        fontRegular);
                        agregarCeldaMeta(respTable, "Trámite Origen:",
                                        "Solicitud de Incorporación #INC-" + (idInc != null ? idInc : 0), fontBold,
                                        fontRegular);
                        document.add(respTable);

                        // 3. Tabla de Bienes Incorporados con repetición de encabezados
                        Paragraph pSecDet = new Paragraph("DETALLE DE BIENES DE USO INCORPORADOS AL PADRÓN MUNICIPAL",
                                        fontSeccion);
                        pSecDet.setSpacingAfter(3f);
                        document.add(pSecDet);

                        PdfPTable tablaActivos = new PdfPTable(5);
                        tablaActivos.setWidthPercentage(100f);
                        tablaActivos.setWidths(new float[] { 6f, 20f, 34f, 24f, 16f });
                        tablaActivos.setHeaderRows(1);
                        tablaActivos.setSpacingAfter(8f);

                        String[] headersInc = { "Nro.", "Código Patrimonial", "Bien / Clasificador Municipal",
                                        "Ambiente / Estado", "Valor Est. (Bs.)" };
                        for (String h : headersInc) {
                                PdfPCell cell = new PdfPCell(new Phrase(h, fontHeaderTabla));
                                cell.setBackgroundColor(COLOR_PRIMARIO);
                                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                                cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                cell.setPadding(4.5f);
                                tablaActivos.addCell(cell);
                        }

                        int totalBienes = (activos != null && !activos.isEmpty())
                                        ? activos.size()
                                        : (detalles != null ? detalles.size() : 0);

                        if (activos != null && !activos.isEmpty()) {
                                for (int i = 0; i < activos.size(); i++) {
                                        ActivoFijo a = activos.get(i);
                                        DetalleActivoIncorporacion det = (detalles != null && i < detalles.size())
                                                        ? detalles.get(i)
                                                        : null;
                                        Color filaColor = ((i + 1) % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        String codPat = a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial()
                                                        : "-";
                                        CatalogoBien cat = a.getCatalogoBien() != null ? a.getCatalogoBien()
                                                        : (det != null ? det.getCatalogoBien() : null);
                                        String desc = cat != null
                                                        ? ((cat.getNombreBien() != null ? cat.getNombreBien()
                                                                        : "Bien Mueble")
                                                                        + (cat.getCodigoClasificador() != null ? " ["
                                                                                        + cat.getCodigoClasificador()
                                                                                        + "]" : ""))
                                                        : (det != null && det.getNombreBien() != null
                                                                        ? det.getNombreBien()
                                                                        : "Bien Mueble");
                                        if (det != null && det.getDescripcionCaracteristicas() != null
                                                        && !det.getDescripcionCaracteristicas().isBlank()) {
                                                desc += " — " + det.getDescripcionCaracteristicas();
                                        }
                                        String amb = a.getAmbiente() != null
                                                        && a.getAmbiente().getNombreAmbiente() != null
                                                                        ? a.getAmbiente().getNombreAmbiente()
                                                                        : (det != null && det.getAmbiente() != null
                                                                                        ? det.getAmbiente()
                                                                                                        .getNombreAmbiente()
                                                                                        : "Aula Asignada");
                                        String estado = formatearEstadoFisico(a.getEstadoFisico());
                                        String valorStr = (det != null && det.getCostoAdquisicion() != null)
                                                        ? String.format("Bs. %.2f", det.getCostoAdquisicion())
                                                        : "-";

                                        agregarCeldaFila(tablaActivos, String.valueOf(i + 1), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, codPat, Element.ALIGN_CENTER, fontBold,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, desc, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos, amb + " (" + estado + ")", Element.ALIGN_LEFT,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, valorStr, Element.ALIGN_RIGHT, fontRegular,
                                                        filaColor);
                                }
                        } else if (detalles != null && !detalles.isEmpty()) {
                                for (int i = 0; i < detalles.size(); i++) {
                                        DetalleActivoIncorporacion det = detalles.get(i);
                                        Color filaColor = ((i + 1) % 2 == 0) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        CatalogoBien cat = det.getCatalogoBien();
                                        String desc = (det.getNombreBien() != null ? det.getNombreBien()
                                                        : "Bien Mueble")
                                                        + (cat != null && cat.getCodigoClasificador() != null
                                                                        ? " [" + cat.getCodigoClasificador() + "]"
                                                                        : "");
                                        String amb = det.getAmbiente() != null
                                                        && det.getAmbiente().getNombreAmbiente() != null
                                                                        ? det.getAmbiente().getNombreAmbiente()
                                                                        : "Aula Asignada";
                                        String valorStr = det.getCostoAdquisicion() != null
                                                        ? String.format("Bs. %.2f", det.getCostoAdquisicion())
                                                        : "-";

                                        agregarCeldaFila(tablaActivos, String.valueOf(i + 1), Element.ALIGN_CENTER,
                                                        fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, "-", Element.ALIGN_CENTER, fontBold, filaColor);
                                        agregarCeldaFila(tablaActivos, desc, Element.ALIGN_LEFT, fontRegular,
                                                        filaColor);
                                        agregarCeldaFila(tablaActivos,
                                                        amb + " (" + formatearEstadoFisico(det.getEstadoFisico()) + ")",
                                                        Element.ALIGN_LEFT, fontRegular, filaColor);
                                        agregarCeldaFila(tablaActivos, valorStr, Element.ALIGN_RIGHT, fontRegular,
                                                        filaColor);
                                }
                        } else {
                                PdfPCell empty = new PdfPCell(new Phrase(
                                                "No se registraron ítems en esta solicitud de incorporación.",
                                                fontRegular));
                                empty.setColspan(5);
                                empty.setPadding(8f);
                                tablaActivos.addCell(empty);
                        }

                        PdfPCell cellTot = new PdfPCell(
                                        new Phrase("TOTAL BIENES INCORPORADOS: " + totalBienes, fontBold));
                        cellTot.setColspan(5);
                        cellTot.setHorizontalAlignment(Element.ALIGN_RIGHT);
                        cellTot.setBackgroundColor(COLOR_GRIS_FONDO);
                        cellTot.setBorderColor(COLOR_BORDE);
                        cellTot.setPadding(5f);
                        tablaActivos.addCell(cellTot);
                        document.add(tablaActivos);

                        if (solicitud != null && solicitud.getObservacion() != null
                                        && !solicitud.getObservacion().isBlank()) {
                                PdfPTable obsTable = new PdfPTable(1);
                                obsTable.setWidthPercentage(100f);
                                obsTable.setSpacingAfter(6f);
                                PdfPCell obsCell = new PdfPCell(new Phrase(
                                                "Observaciones / Dictamen UBM: " + solicitud.getObservacion().trim(),
                                                fontRegular));
                                obsCell.setBackgroundColor(COLOR_GRIS_FONDO);
                                obsCell.setBorderColor(COLOR_BORDE);
                                obsCell.setPadding(5f);
                                obsTable.addCell(obsCell);
                                document.add(obsTable);
                        }

                        // 4. Cláusula Art. 148° D.S. 181 NB-SABS y Ley N° 1178
                        Paragraph pClausulaA = new Paragraph(
                                        "RESPONSABILIDAD POR CUSTODIA Y USO (ART. 148° D.S. 181 NB-SABS Y LEY N° 1178): "
                                                        + "En cumplimiento del Art. 148° del D.S. 181 (Normas Básicas del Sistema de Administración de Bienes y Servicios - NB-SABS) "
                                                        + "y en estricta sujeción a la Ley N° 1178 de Administración y Control Gubernamentales, los bienes detallados quedan incorporados "
                                                        + "al patrimonio del Gobierno Autónomo Municipal de La Paz (GAMLP), asumiendo el Director responsable plena custodia administrativa "
                                                        + "y civil por su conservación, uso adecuado y salvaguarda.",
                                        fontLegal);
                        pClausulaA.setAlignment(Element.ALIGN_JUSTIFIED);
                        pClausulaA.setSpacingAfter(6f);
                        document.add(pClausulaA);

                        Paragraph pClausulaC = new Paragraph(
                                        "El presente formulario no constituye la totalidad de los bienes asignados al funcionario.",
                                        fontAdvNegrita);
                        pClausulaC.setAlignment(Element.ALIGN_CENTER);
                        pClausulaC.setSpacingAfter(10f);
                        document.add(pClausulaC);

                        // 5. Bloques de Firma
                        PdfPTable tablaFirmas = new PdfPTable(2);
                        tablaFirmas.setWidthPercentage(100f);
                        tablaFirmas.setWidths(new float[] { 50f, 50f });
                        tablaFirmas.setSpacingBefore(12f);
                        tablaFirmas.setSpacingAfter(10f);

                        String nombreCompletoDir = (nombresDir + " " + apellidosDir).trim();
                        PdfPCell cellF1 = new PdfPCell();
                        cellF1.setBorder(PdfPCell.NO_BORDER);
                        Paragraph pF1 = new Paragraph(
                                        "\n\n___________________________________\n"
                                                        + "DIRECTOR(A) RESPONSABLE DE CUSTODIA\n"
                                                        + nombreCompletoDir + "\n"
                                                        + "CI: " + ciDir + "\n"
                                                        + colegio + " (SIE: " + sie + ")",
                                        fontBold);
                        pF1.setAlignment(Element.ALIGN_CENTER);
                        cellF1.addElement(pF1);

                        PdfPCell cellF2 = new PdfPCell();
                        cellF2.setBorder(PdfPCell.NO_BORDER);
                        Paragraph pF2 = new Paragraph(
                                        "\n\n___________________________________\n"
                                                        + "EVALUADOR / HOMOLOGADOR UBM\n"
                                                        + nomEvaluador + "\n"
                                                        + "Unidad de Bienes Muebles (GAMLP)\n"
                                                        + "Firma y Sello Oficial",
                                        fontBold);
                        pF2.setAlignment(Element.ALIGN_CENTER);
                        cellF2.addElement(pF2);

                        tablaFirmas.addCell(cellF1);
                        tablaFirmas.addCell(cellF2);
                        document.add(tablaFirmas);

                        // 6. Cláusula de Devolución Obligatoria por Cesación o Traslado
                        PdfPTable advTable = new PdfPTable(1);
                        advTable.setWidthPercentage(100f);
                        PdfPCell advCell = new PdfPCell(new Phrase(
                                        "ADVERTENCIA DE DEVOLUCIÓN OBLIGATORIA POR CESACIÓN O TRASLADO: "
                                                        + "Al dejar de prestar servicios en el Gobierno Autónomo Municipal de La Paz (GAMLP) o al ser transferido/rotado de Unidad Educativa o dependencia, "
                                                        + "el funcionario responsable tiene la obligación ineludible de devolver la totalidad de los activos fijos incorporados y asignados a través de la Unidad de Bienes Muebles (UBM), "
                                                        + "bajo alternativa de determinarse responsabilidad por la Función Pública conforme a la Ley N° 1178.",
                                        fontLegal));
                        advCell.setHorizontalAlignment(Element.ALIGN_JUSTIFIED);
                        advCell.setBackgroundColor(COLOR_GRIS_FONDO);
                        advCell.setBorderColor(COLOR_BORDE);
                        advCell.setPadding(6f);
                        advTable.addCell(advCell);
                        document.add(advTable);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Acta Oficial de Incorporación en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Acta Oficial de Incorporación en PDF", e);
                }
        }

        @Override
        public byte[] generarPdfActaBajaDefinitiva(
                        HistorialMovimiento movimiento,
                        Usuario directorCustodio,
                        Usuario evaluadorUbm) {
                log.info("Generando Acta / Resolución Oficial de Baja Definitiva en PDF para movimiento ID: {}",
                                movimiento != null ? movimiento.getIdMovimiento() : "N/A");

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 40, 40, 40, 54);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);

                        String nroResRaw = (movimiento != null && movimiento.getNroResolucionRespaldo() != null
                                        && !movimiento.getNroResolucionRespaldo().isBlank())
                                                        ? movimiento.getNroResolucionRespaldo().trim()
                                                        : ("ACTA-BAJ-" + LocalDateTime.now().getYear() + "-"
                                                                        + String.format("%05d", movimiento != null
                                                                                        && movimiento.getIdMovimiento() != null
                                                                                                        ? movimiento.getIdMovimiento()
                                                                                                        : 1));
                        String codigoActaBaja = nroResRaw;
                        String nroResolucionTecnica = nroResRaw;
                        if (nroResRaw.contains(" | ")) {
                                String[] partes = nroResRaw.split("\\s*\\|\\s*", 2);
                                codigoActaBaja = partes[0].trim();
                                nroResolucionTecnica = partes.length > 1 && !partes[1].isBlank() ? partes[1].trim()
                                                : codigoActaBaja;
                        }
                        String nomEval = evaluadorUbm != null
                                        ? ((evaluadorUbm.getNombres() != null ? evaluadorUbm.getNombres() : "") + " "
                                                        + (evaluadorUbm.getApellidos() != null
                                                                        ? evaluadorUbm.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Unidad de Bienes Muebles (UBM)";
                        if (nomEval.isBlank())
                                nomEval = "Unidad de Bienes Muebles (UBM)";

                        writer.setPageEvent(new PiePaginaOficialPdfEvent(nomEval, codigoActaBaja));
                        document.open();

                        Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8, Color.BLACK);
                        Font fontRegular = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.BLACK);
                        Font fontLegal = FontFactory.getFont(FontFactory.HELVETICA, 7.5f, Color.DARK_GRAY);
                        Font fontFooter = FontFactory.getFont(FontFactory.HELVETICA, 7, Color.GRAY);

                        // 1. Encabezado Oficial GAMLP con ambos logos
                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL",
                                        "ACTA Y RESOLUCIÓN OFICIAL DE BAJA DEFINITIVA DE BIEN MUEBLE ESCOLAR"));

                        ActivoFijo activo = movimiento != null ? movimiento.getActivoFijo() : null;
                        CatalogoBien cat = activo != null ? activo.getCatalogoBien() : null;
                        Ambiente amb = movimiento != null && movimiento.getAmbienteOrigen() != null
                                        ? movimiento.getAmbienteOrigen()
                                        : (activo != null ? activo.getAmbiente() : null);
                        UnidadEducativa ue = amb != null && amb.getUnidadEducativa() != null
                                        ? amb.getUnidadEducativa()
                                        : (directorCustodio != null ? directorCustodio.getUnidadEducativa() : null);

                        String codPat = activo != null && activo.getCodigoPatrimonial() != null
                                        ? activo.getCodigoPatrimonial()
                                        : "S/C";
                        String nombreBien = cat != null && cat.getNombreBien() != null ? cat.getNombreBien()
                                        : "Bien Mueble Escolar";
                        String descripcionBien = cat != null && cat.getDescripcion() != null
                                        && !cat.getDescripcion().isBlank()
                                                        ? cat.getDescripcion()
                                                        : "-";
                        String nombreUe = ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio()
                                        : "Unidad Educativa Municipal";
                        String codigoSie = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico()
                                        : "N/A";
                        String nombreAmbiente = amb != null && amb.getNombreAmbiente() != null ? amb.getNombreAmbiente()
                                        : "Ambiente Escolar";
                        String fechaRes = (movimiento != null && movimiento.getFechaAutorizacion() != null)
                                        ? movimiento.getFechaAutorizacion().format(DATE_TIME_FORMATTER)
                                        : LocalDateTime.now().format(DATE_TIME_FORMATTER);
                        String uuid = movimiento != null && movimiento.getCodigoVerificacionUuid() != null
                                        ? movimiento.getCodigoVerificacionUuid()
                                        : "N/A";
                        Integer tipoBajaCod = movimiento != null && movimiento.getTipoBaja() != null
                                        ? movimiento.getTipoBaja()
                                        : (activo != null ? activo.getTipoBaja() : null);
                        String tipoBajaDesc = formatearTipoBaja(tipoBajaCod);
                        String dictamen = movimiento != null && movimiento.getDictamenUbm() != null
                                        && !movimiento.getDictamenUbm().isBlank()
                                                        ? movimiento.getDictamenUbm()
                                                        : "Baja definitiva admitida conforme a evaluación técnica UBM.";
                        String obs = movimiento != null && movimiento.getObservaciones() != null
                                        && !movimiento.getObservaciones().isBlank()
                                                        ? movimiento.getObservaciones()
                                                        : "Sin observaciones adicionales.";

                        String nomDir = directorCustodio != null
                                        ? ((directorCustodio.getNombres() != null ? directorCustodio.getNombres() : "")
                                                        + " "
                                                        + (directorCustodio.getApellidos() != null
                                                                        ? directorCustodio.getApellidos()
                                                                        : ""))
                                                        .trim()
                                        : "Director(a) de Unidad Educativa";
                        if (nomDir.isBlank())
                                nomDir = "Director(a) de Unidad Educativa";
                        String ciDir = (directorCustodio != null && directorCustodio.getCarnetIdentidad() != null
                                        && !directorCustodio.getCarnetIdentidad().isBlank())
                                                        ? directorCustodio.getCarnetIdentidad()
                                                        : "N/A";
                        String ciUbm = (evaluadorUbm != null && evaluadorUbm.getCarnetIdentidad() != null
                                        && !evaluadorUbm.getCarnetIdentidad().isBlank())
                                                        ? evaluadorUbm.getCarnetIdentidad()
                                                        : "N/A";

                        // 2. Tabla de Metadatos del Expediente y del Activo
                        PdfPTable metaTable = new PdfPTable(4);
                        metaTable.setWidthPercentage(100f);
                        metaTable.setWidths(new float[] { 24f, 26f, 24f, 26f });
                        metaTable.setSpacingAfter(12f);

                        agregarCeldaMeta(metaTable, "N° Acta de Baja:", codigoActaBaja, fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Nro. Resolución UBM:", nroResolucionTecnica, fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Fecha de Emisión:", fechaRes, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Código SIE Académico:", codigoSie, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Unidad Educativa:", nombreUe, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Ambiente / Ubicación:", nombreAmbiente, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Director Custodio:", nomDir + " (CI: " + ciDir + ")", fontBold,
                                        fontRegular);
                        agregarCeldaMeta(metaTable, "Código Patrimonial:", codPat, fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Bien Clasificador:", nombreBien, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Descripción del Bien:", descripcionBien, fontBold, fontRegular);
                        agregarCeldaMeta(metaTable, "Causal / Motivo de Baja:", tipoBajaDesc, fontBold, fontBold);
                        agregarCeldaMeta(metaTable, "Código UUID Verificación:", uuid, fontBold, fontRegular);
                        document.add(metaTable);

                        // 3. Dictamen Técnico UBM y Antecedentes
                        PdfPTable dictamenTable = new PdfPTable(1);
                        dictamenTable.setWidthPercentage(100f);
                        dictamenTable.setSpacingAfter(12f);
                        PdfPCell cDict = new PdfPCell(new Phrase(
                                        "DICTAMEN TÉCNICO Y RESOLUTIVO UBM:\n" + dictamen
                                                        + "\n\nANTECEDENTES DEL EXPEDIENTE:\n" + obs,
                                        fontRegular));
                        cDict.setBackgroundColor(COLOR_GRIS_FONDO);
                        cDict.setBorderColor(COLOR_BORDE);
                        cDict.setPadding(7f);
                        dictamenTable.addCell(cDict);
                        document.add(dictamenTable);

                        // 4. Cláusula Normativa Oficial envuelta en tabla 100% para proteger márgenes
                        PdfPTable normativaTable = new PdfPTable(1);
                        normativaTable.setWidthPercentage(100f);
                        normativaTable.setSpacingAfter(14f);
                        PdfPCell cNorm = new PdfPCell(new Phrase(
                                        "MARCO LEGAL Y RESOLUCIÓN DE DESCARGO PATRIMONIAL:\n"
                                                        + "En cumplimiento del Decreto Supremo N° 0181 (Normas Básicas del Sistema de Administración de Bienes y Servicios — NB-SABS, "
                                                        + "Capítulo de Disposición y Baja de Bienes), la Ley N° 1178 (SAFCO) de Administración y Control Gubernamentales y la "
                                                        + "Resolución Administrativa N° 002/2008 D.A.G. (Dirección de Administración General del GAMLP), la Unidad de Bienes Muebles (UBM) "
                                                        + "resuelve emitir la presente Acta Oficial de Baja ("
                                                        + codigoActaBaja
                                                        + "). La baja definitiva y exclusión del Padrón Municipal "
                                                        + "de Activos Fijos se consolidará una vez suscritas y selladas ambas firmas físicas (Director Custodio y Responsable UBM).",
                                        fontLegal));
                        cNorm.setBorder(PdfPCell.BOX);
                        cNorm.setBorderColor(COLOR_BORDE);
                        cNorm.setPadding(6f);
                        cNorm.setHorizontalAlignment(Element.ALIGN_JUSTIFIED);
                        normativaTable.addCell(cNorm);
                        document.add(normativaTable);

                        // 5. Bloques de Firma (Izquierda: Director Custodio | Derecha: Administrador /
                        // Técnico UBM)
                        PdfPTable firmasTable = new PdfPTable(2);
                        firmasTable.setWidthPercentage(100f);
                        firmasTable.setWidths(new float[] { 50f, 50f });
                        firmasTable.setSpacingBefore(12f);
                        firmasTable.setSpacingAfter(12f);

                        PdfPCell cDir = new PdfPCell();
                        cDir.setBorder(PdfPCell.NO_BORDER);
                        cDir.setPaddingRight(8f);
                        Paragraph pDir = new Paragraph(
                                        "\n\n\n___________________________________\n"
                                                        + "DIRECTOR / FUNCIONARIO CUSTODIO\n"
                                                        + nomDir + "\n"
                                                        + "CI: " + ciDir + "\n"
                                                        + nombreUe + " (SIE: " + codigoSie + ")\n"
                                                        + "Firma y Sello",
                                        fontBold);
                        pDir.setAlignment(Element.ALIGN_CENTER);
                        cDir.addElement(pDir);

                        PdfPCell cUbm = new PdfPCell();
                        cUbm.setBorder(PdfPCell.NO_BORDER);
                        cUbm.setPaddingLeft(8f);
                        Paragraph pUbm = new Paragraph(
                                        "\n\n\n___________________________________\n"
                                                        + "ADMINISTRADOR / TÉCNICO UBM — GAMLP\n"
                                                        + nomEval + "\n"
                                                        + "CI: " + ciUbm + "\n"
                                                        + "Unidad de Bienes Muebles (D.A.G. - GAMLP)\n"
                                                        + "Firma y Sello Oficial",
                                        fontBold);
                        pUbm.setAlignment(Element.ALIGN_CENTER);
                        cUbm.addElement(pUbm);

                        firmasTable.addCell(cDir);
                        firmasTable.addCell(cUbm);
                        document.add(firmasTable);

                        Paragraph pFooter = new Paragraph(
                                        "Documento oficial emitido por el Sistema GEOPAT-EDU (GAMLP) — Acta "
                                                        + codigoActaBaja
                                                        + " | Resolución: " + nroResolucionTecnica + " | UUID: " + uuid,
                                        fontFooter);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Acta Oficial de Baja Definitiva en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Acta Oficial de Baja Definitiva en PDF", e);
                }
        }

        @Override
        public byte[] generarPdfReporteInfraestructuraSig(
                        bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO resumenPredio,
                        Integer idUeSeleccionada) {
                log.info("Generando Reporte Técnico SIG en PDF para predio {} (idUe={})",
                                resumenPredio != null ? resumenPredio.getCodigoSieInfraestructura() : "N/A",
                                idUeSeleccionada);
                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.LETTER, 36, 36, 36, 48);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        String codigoDocSig = resumenPredio != null
                                        && resumenPredio.getCodigoSieInfraestructura() != null
                                                        ? "SIG-" + resumenPredio.getCodigoSieInfraestructura()
                                                        : "SIG-INFRA";
                        writer.setPageEvent(new PiePaginaOficialPdfEvent("Visor Geográfico SIG — GAMLP", codigoDocSig));
                        document.open();

                        Font fontBold = new Font(Font.HELVETICA, 8.5f, Font.BOLD, Color.BLACK);
                        Font fontNormal = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, Color.BLACK);
                        Font fontHeader = new Font(Font.HELVETICA, 8f, Font.BOLD, Color.WHITE);
                        Font fontFooter = new Font(Font.HELVETICA, 7.5f, Font.ITALIC, Color.GRAY);

                        bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigUeDTO ueFoco = null;
                        if (idUeSeleccionada != null && resumenPredio != null
                                        && resumenPredio.getUnidadesEducativas() != null) {
                                ueFoco = resumenPredio.getUnidadesEducativas().stream()
                                                .filter(u -> java.util.Objects.equals(u.getIdUe(), idUeSeleccionada))
                                                .findFirst()
                                                .orElse(null);
                        }

                        document.add(EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                                        "DIRECCIÓN MUNICIPAL DE EDUCACIÓN / UNIDAD DE BIENES MUEBLES — GAMLP",
                                        ueFoco != null
                                                        ? "REPORTE PATRIMONIAL SIG — UNIDAD EDUCATIVA (CATEGORÍAS MEFP 2026)"
                                                        : "REPORTE PATRIMONIAL SIG — INFRAESTRUCTURA ESCOLAR (CATEGORÍAS MEFP 2026)"));

                        int totalVigentes = ueFoco != null ? ueFoco.getTotalActivosVigentes()
                                        : (resumenPredio != null ? resumenPredio.getTotalActivosVigentes() : 0);
                        int totalOperativos = ueFoco != null ? ueFoco.getTotalOperativos()
                                        : (resumenPredio != null ? resumenPredio.getTotalOperativos() : 0);
                        int totalFueraDeUso = ueFoco != null ? ueFoco.getTotalFueraDeUso()
                                        : (resumenPredio != null ? resumenPredio.getTotalFueraDeUso() : 0);
                        double porcentajeOp = ueFoco != null ? ueFoco.getPorcentajeOperatividad()
                                        : (resumenPredio != null ? resumenPredio.getPorcentajeOperatividad() : 0.0);
                        int totalCompartidos = ueFoco != null ? ueFoco.getTotalCompartidos()
                                        : (resumenPredio != null ? resumenPredio.getTotalCompartidos() : 0);
                        int totalExclusivos = ueFoco != null ? ueFoco.getTotalExclusivos()
                                        : (resumenPredio != null ? resumenPredio.getTotalExclusivos() : 0);
                        String semaforo = ueFoco != null ? ueFoco.getEstadoOperativoSemaforo()
                                        : (resumenPredio != null ? resumenPredio.getEstadoOperativoSemaforo()
                                                        : "CRITICO");
                        List<bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO> categorias = ueFoco != null
                                        ? ueFoco.getConteoPorCategoria()
                                        : (resumenPredio != null ? resumenPredio.getConteoPorCategoria() : List.of());

                        PdfPTable meta = new PdfPTable(2);
                        meta.setWidthPercentage(100f);
                        meta.setSpacingBefore(6f);
                        meta.setSpacingAfter(8f);
                        String nomEdif = resumenPredio != null && resumenPredio.getNombreEdificio() != null
                                        ? resumenPredio.getNombreEdificio()
                                        : "N/A";
                        String sieEdif = resumenPredio != null && resumenPredio.getCodigoSieInfraestructura() != null
                                        ? resumenPredio.getCodigoSieInfraestructura()
                                        : "N/A";
                        String subalc = resumenPredio != null && resumenPredio.getNombreSubalcaldia() != null
                                        ? resumenPredio.getNombreSubalcaldia()
                                        : "Central";
                        String dist = resumenPredio != null && resumenPredio.getNumeroDistrito() != null
                                        ? "Distrito " + resumenPredio.getNumeroDistrito()
                                        : "N/A";

                        meta.addCell(celdaMeta("Predio / Edificio:", nomEdif + " (SIE: " + sieEdif + ")", fontBold,
                                        fontNormal));
                        meta.addCell(celdaMeta("Jurisdicción:", dist + " — " + subalc, fontBold, fontNormal));
                        if (ueFoco != null) {
                                meta.addCell(celdaMeta("Unidad Educativa:",
                                                ueFoco.getNombreColegio() + " (SIE: " + ueFoco.getCodigoSieAcademico()
                                                                + ")",
                                                fontBold, fontNormal));
                                meta.addCell(celdaMeta("Matrícula (Informativa):",
                                                ueFoco.getMatriculaEstudiantes() + " alumnos", fontBold, fontNormal));
                        } else {
                                meta.addCell(celdaMeta("Alcance del Reporte:", "Consolidado del Predio Completo",
                                                fontBold, fontNormal));
                                meta.addCell(celdaMeta("Semáforo Operativo:",
                                                semaforo + " (" + porcentajeOp + "% operativo)", fontBold, fontNormal));
                        }
                        meta.addCell(celdaMeta("Activos Vigentes:",
                                        totalVigentes + " (Operativos: " + totalOperativos + " | Fuera de uso: "
                                                        + totalFueraDeUso + ")",
                                        fontBold, fontNormal));
                        meta.addCell(celdaMeta("Régimen de Espacios:",
                                        "Exclusivos: " + totalExclusivos + " | Compartidos: " + totalCompartidos
                                                        + " | Estado: " + semaforo,
                                        fontBold, fontNormal));
                        document.add(meta);

                        // 1. Tabla de Resumen por Categoría MEFP 2026
                        Paragraph pSecCat = new Paragraph("1. Conteo de Activos Vigentes por Categoría (MEFP 2026)",
                                        fontBold);
                        pSecCat.setSpacingBefore(4f);
                        pSecCat.setSpacingAfter(4f);
                        document.add(pSecCat);

                        PdfPTable tablaCat = new PdfPTable(4);
                        tablaCat.setWidthPercentage(100f);
                        tablaCat.setWidths(new float[] { 58f, 14f, 14f, 14f });
                        String[] headersCat = { "Categoría MEFP 2026", "Total", "Operativos", "Fuera de Uso" };
                        for (int idx = 0; idx < headersCat.length; idx++) {
                                PdfPCell hc = new PdfPCell(new Phrase(headersCat[idx], fontHeader));
                                hc.setBackgroundColor(COLOR_PRIMARIO);
                                hc.setPadding(5f);
                                hc.setHorizontalAlignment(idx == 0 ? Element.ALIGN_LEFT : Element.ALIGN_CENTER);
                                tablaCat.addCell(hc);
                        }

                        if (categorias == null || categorias.isEmpty()) {
                                PdfPCell empty = new PdfPCell(new Phrase(
                                                "Sin activos vigentes registrados en este alcance.", fontNormal));
                                empty.setColspan(4);
                                empty.setPadding(6f);
                                empty.setBorderColor(COLOR_BORDE);
                                tablaCat.addCell(empty);
                        } else {
                                int filaCat = 0;
                                for (bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO cat : categorias) {
                                        Color bg = (filaCat++ % 2 == 1) ? COLOR_GRIS_FONDO : Color.WHITE;
                                        tablaCat.addCell(celdaTablaSig(
                                                        cat.getNombreCategoria() != null ? cat.getNombreCategoria()
                                                                        : "General",
                                                        fontBold, Element.ALIGN_LEFT, bg));
                                        tablaCat.addCell(celdaTablaSig(String.valueOf(cat.getTotalActivos()), fontBold,
                                                        Element.ALIGN_CENTER, bg));
                                        tablaCat.addCell(celdaTablaSig(String.valueOf(cat.getOperativos()), fontNormal,
                                                        Element.ALIGN_CENTER, bg));
                                        tablaCat.addCell(celdaTablaSig(String.valueOf(cat.getFueraDeUso()), fontNormal,
                                                        Element.ALIGN_CENTER, bg));
                                }
                                // Fila Total General
                                tablaCat.addCell(celdaTablaSig("TOTAL GENERAL", fontBold, Element.ALIGN_RIGHT,
                                                COLOR_GRIS_FONDO));
                                tablaCat.addCell(celdaTablaSig(String.valueOf(totalVigentes), fontBold,
                                                Element.ALIGN_CENTER, COLOR_GRIS_FONDO));
                                tablaCat.addCell(celdaTablaSig(String.valueOf(totalOperativos), fontBold,
                                                Element.ALIGN_CENTER, COLOR_GRIS_FONDO));
                                tablaCat.addCell(celdaTablaSig(String.valueOf(totalFueraDeUso), fontBold,
                                                Element.ALIGN_CENTER, COLOR_GRIS_FONDO));
                        }
                        document.add(tablaCat);

                        // 2. Tabla de Desglose Detallado por Tipo de Bien
                        Paragraph pSecBien = new Paragraph("2. Desglose Detallado por Tipo de Bien", fontBold);
                        pSecBien.setSpacingBefore(10f);
                        pSecBien.setSpacingAfter(4f);
                        document.add(pSecBien);

                        PdfPTable tablaBienes = new PdfPTable(7);
                        tablaBienes.setWidthPercentage(100f);
                        tablaBienes.setWidths(new float[] { 6f, 12f, 26f, 32f, 8f, 8f, 8f });
                        String[] headersBienes = { "N°", "Cód. Clasif.", "Categoría MEFP 2026", "Tipo de Bien", "Total",
                                        "Operat.", "Fuera Uso" };
                        for (int idx = 0; idx < headersBienes.length; idx++) {
                                PdfPCell hb = new PdfPCell(new Phrase(headersBienes[idx], fontHeader));
                                hb.setBackgroundColor(COLOR_PRIMARIO);
                                hb.setPadding(5f);
                                hb.setHorizontalAlignment(
                                                (idx == 2 || idx == 3) ? Element.ALIGN_LEFT : Element.ALIGN_CENTER);
                                tablaBienes.addCell(hb);
                        }

                        int nroBien = 0;
                        if (categorias != null) {
                                for (bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO cat : categorias) {
                                        if (cat.getDetalleBienes() == null)
                                                continue;
                                        String nomCat = cat.getNombreCategoria() != null ? cat.getNombreCategoria()
                                                        : "General";
                                        for (bo.gob.lapaz.geopatedu.inventario.dto.DetalleBienResumenDTO bien : cat
                                                        .getDetalleBienes()) {
                                                Color bg = (nroBien % 2 == 1) ? COLOR_GRIS_FONDO : Color.WHITE;
                                                nroBien++;
                                                tablaBienes.addCell(celdaTablaSig(String.valueOf(nroBien), fontNormal,
                                                                Element.ALIGN_CENTER, bg));
                                                tablaBienes.addCell(celdaTablaSig(
                                                                bien.getCodigoClasificador() != null
                                                                                ? bien.getCodigoClasificador()
                                                                                : "S/C",
                                                                fontNormal, Element.ALIGN_CENTER, bg));
                                                tablaBienes.addCell(celdaTablaSig(nomCat, fontNormal,
                                                                Element.ALIGN_LEFT, bg));
                                                tablaBienes.addCell(celdaTablaSig(
                                                                bien.getNombreBien() != null ? bien.getNombreBien()
                                                                                : "Bien sin clasificar",
                                                                fontBold, Element.ALIGN_LEFT, bg));
                                                tablaBienes.addCell(celdaTablaSig(String.valueOf(bien.getCantidad()),
                                                                fontBold, Element.ALIGN_CENTER, bg));
                                                tablaBienes.addCell(celdaTablaSig(String.valueOf(bien.getOperativos()),
                                                                fontNormal, Element.ALIGN_CENTER, bg));
                                                tablaBienes.addCell(celdaTablaSig(String.valueOf(bien.getFueraDeUso()),
                                                                fontNormal, Element.ALIGN_CENTER, bg));
                                        }
                                }
                        }
                        if (nroBien == 0) {
                                PdfPCell emptyBien = new PdfPCell(new Phrase(
                                                "Sin bienes vigentes registrados en este alcance.", fontNormal));
                                emptyBien.setColspan(7);
                                emptyBien.setPadding(6f);
                                emptyBien.setBorderColor(COLOR_BORDE);
                                tablaBienes.addCell(emptyBien);
                        }
                        document.add(tablaBienes);

                        Paragraph pFooter = new Paragraph(
                                        "Documento técnico emitido por GEOPAT-EDU (GAMLP) — Visor Geográfico SIG | Emisión: "
                                                        + LocalDateTime.now().format(DATE_TIME_FORMATTER),
                                        fontFooter);
                        pFooter.setSpacingBefore(10f);
                        pFooter.setAlignment(Element.ALIGN_CENTER);
                        document.add(pFooter);

                        document.close();
                        return baos.toByteArray();
                } catch (Exception e) {
                        log.error("Error al generar Reporte Técnico SIG en PDF: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar Reporte Técnico SIG en PDF", e);
                }
        }

        private PdfPCell celdaMeta(String etiqueta, String valor, Font fontBold, Font fontNormal) {
                PdfPCell c = new PdfPCell();
                c.setBorderColor(COLOR_BORDE);
                c.setPadding(4.5f);
                Paragraph p = new Paragraph();
                p.add(new com.lowagie.text.Chunk(etiqueta + " ", fontBold));
                p.add(new com.lowagie.text.Chunk(valor != null ? valor : "—", fontNormal));
                c.addElement(p);
                return c;
        }

        private PdfPCell celdaTablaSig(String texto, Font font, int align, Color bg) {
                PdfPCell c = new PdfPCell(new Phrase(texto != null ? texto : "—", font));
                c.setHorizontalAlignment(align);
                c.setVerticalAlignment(Element.ALIGN_MIDDLE);
                c.setBackgroundColor(bg);
                c.setBorderColor(COLOR_BORDE);
                c.setPadding(4.5f);
                return c;
        }

        @Override
        public byte[] generarPdfEtiquetasMasivasA4(
                        List<ActivoFijo> activos,
                        String formatoGrilla,
                        int copiasPorActivo,
                        String codigoUuidLote,
                        String nombreOperador,
                        String nombreUeResumen) {
                if (activos == null || activos.isEmpty()) {
                        throw new IllegalArgumentException("Debe proporcionar al menos un activo para generar etiquetas A4.");
                }
                int copias = Math.max(1, Math.min(copiasPorActivo, 5));
                boolean es2x7 = "2x7".equalsIgnoreCase(formatoGrilla != null ? formatoGrilla.trim() : "3x8");
                int columnas = es2x7 ? 2 : 3;
                float altoCelda = es2x7 ? 110f : 96f;
                String uuidEfectivo = (codigoUuidLote != null && !codigoUuidLote.isBlank())
                                ? codigoUuidLote.trim()
                                : java.util.UUID.randomUUID().toString();
                String operadorEfectivo = (nombreOperador != null && !nombreOperador.isBlank())
                                ? nombreOperador.trim()
                                : "Operador GEOPAT-EDU";
                String ueFallback = (nombreUeResumen != null && !nombreUeResumen.isBlank())
                                ? nombreUeResumen.trim()
                                : "GAMLP";

                log.info("Generando PDF A4 de etiquetas Code 128 (formato={}, activos={}, copias={}, uuid={})",
                                es2x7 ? "2x7" : "3x8", activos.size(), copias, uuidEfectivo);

                try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                        Document document = new Document(PageSize.A4, 18f, 18f, 18f, 32f);
                        PdfWriter writer = PdfWriter.getInstance(document, baos);
                        writer.setPageEvent(new PiePaginaEtiquetasA4Event(uuidEfectivo, operadorEfectivo));
                        document.open();

                        Font fontHeaderInst = FontFactory.getFont(FontFactory.HELVETICA_BOLD, es2x7 ? 7.2f : 6.2f, COLOR_PRIMARIO);
                        Font fontHeaderUe = FontFactory.getFont(FontFactory.HELVETICA, es2x7 ? 6.8f : 5.8f, Color.DARK_GRAY);
                        Font fontCodigo = FontFactory.getFont(FontFactory.COURIER_BOLD, es2x7 ? 9.5f : 8.2f, Color.BLACK);
                        Font fontBien = FontFactory.getFont(FontFactory.HELVETICA_BOLD, es2x7 ? 7.8f : 6.6f, Color.BLACK);
                        Font fontMeta = FontFactory.getFont(FontFactory.HELVETICA, es2x7 ? 6.6f : 5.6f, new Color(75, 85, 99));

                        PdfPTable tabla = new PdfPTable(columnas);
                        tabla.setWidthPercentage(100f);
                        tabla.setSplitLate(false);
                        tabla.setSplitRows(false);

                        com.lowagie.text.pdf.PdfPCellEvent bordePunteadoEvent = (cell, position, canvases) -> {
                                com.lowagie.text.pdf.PdfContentByte cb = canvases[PdfPTable.LINECANVAS];
                                cb.saveState();
                                cb.setColorStroke(new Color(165, 175, 190));
                                cb.setLineWidth(0.55f);
                                cb.setLineDash(2.5f, 2.0f, 0f);
                                cb.rectangle(
                                                position.getLeft() + 1.5f,
                                                position.getBottom() + 1.5f,
                                                position.getWidth() - 3.0f,
                                                position.getHeight() - 3.0f);
                                cb.stroke();
                                cb.restoreState();
                        };

                        int totalEtiquetas = 0;
                        com.lowagie.text.pdf.PdfContentByte cbDirect = writer.getDirectContent();

                        for (ActivoFijo activo : activos) {
                                if (activo == null) continue;
                                String codigoPatrimonial = (activo.getCodigoPatrimonial() != null
                                                && !activo.getCodigoPatrimonial().isBlank())
                                                                ? activo.getCodigoPatrimonial().trim()
                                                                : ("SIN-COD-" + (activo.getIdActivo() != null ? activo.getIdActivo() : "0"));

                                String nombreUe = resolverNombreUeCortoEtiqueta(activo, ueFallback, es2x7 ? 32 : 22);
                                String nombreBienRaw = (activo.getCatalogoBien() != null
                                                && activo.getCatalogoBien().getNombreBien() != null
                                                && !activo.getCatalogoBien().getNombreBien().isBlank())
                                                                ? activo.getCatalogoBien().getNombreBien().trim()
                                                                : "Bien Mueble Escolar";
                                String nombreBien = truncarTextoEtiqueta(nombreBienRaw, es2x7 ? 42 : 28);

                                String codMefp = (activo.getCatalogoBien() != null
                                                && activo.getCatalogoBien().getCodigoClasificador() != null
                                                && !activo.getCatalogoBien().getCodigoClasificador().isBlank())
                                                                ? activo.getCatalogoBien().getCodigoClasificador().trim()
                                                                : "S/C";
                                String nombreAmb = (activo.getAmbiente() != null
                                                && activo.getAmbiente().getNombreAmbiente() != null
                                                && !activo.getAmbiente().getNombreAmbiente().isBlank())
                                                                ? activo.getAmbiente().getNombreAmbiente().trim()
                                                                : "Sin ambiente";
                                String lineaMefpAmb = truncarTextoEtiqueta("MEFP: " + codMefp + " · " + nombreAmb, es2x7 ? 46 : 32);

                                com.lowagie.text.pdf.Barcode128 barcode = new com.lowagie.text.pdf.Barcode128();
                                barcode.setCodeType(com.lowagie.text.pdf.Barcode128.CODE128);
                                barcode.setCode(codigoPatrimonial);
                                barcode.setFont(null);
                                barcode.setBarHeight(es2x7 ? 34f : 27f);
                                barcode.setX(es2x7 ? 0.95f : 0.78f);

                                for (int c = 0; c < copias; c++) {
                                        PdfPCell cell = new PdfPCell();
                                        cell.setFixedHeight(altoCelda);
                                        cell.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
                                        cell.setCellEvent(bordePunteadoEvent);
                                        cell.setPaddingTop(es2x7 ? 5f : 4f);
                                        cell.setPaddingBottom(es2x7 ? 4f : 3f);
                                        cell.setPaddingLeft(es2x7 ? 7f : 5f);
                                        cell.setPaddingRight(es2x7 ? 7f : 5f);
                                        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);
                                        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

                                        // 1. Encabezado compacto: GEOPAT-EDU • GAMLP y nombre corto de la U.E.
                                        Paragraph pHead = new Paragraph();
                                        pHead.setAlignment(Element.ALIGN_CENTER);
                                        pHead.setSpacingAfter(es2x7 ? 3f : 2f);
                                        pHead.setLeading(es2x7 ? 8.5f : 7.2f);
                                        pHead.add(new com.lowagie.text.Chunk("GEOPAT-EDU • GAMLP", fontHeaderInst));
                                        pHead.add(new com.lowagie.text.Chunk(" | " + nombreUe, fontHeaderUe));
                                        cell.addElement(pHead);

                                        // 2. Código de barras Code 128 vectorial
                                        com.lowagie.text.Image imgBarcode = barcode.createImageWithBarcode(cbDirect, Color.BLACK, Color.BLACK);
                                        imgBarcode.scaleToFit(es2x7 ? 235f : 162f, es2x7 ? 36f : 28f);
                                        imgBarcode.setAlignment(Element.ALIGN_CENTER);
                                        cell.addElement(imgBarcode);

                                        // 3. Código patrimonial legible en fuente monoespaciada/negrita
                                        Paragraph pCod = new Paragraph(codigoPatrimonial, fontCodigo);
                                        pCod.setAlignment(Element.ALIGN_CENTER);
                                        pCod.setSpacingBefore(es2x7 ? 2f : 1.5f);
                                        pCod.setSpacingAfter(es2x7 ? 2f : 1.5f);
                                        pCod.setLeading(es2x7 ? 10f : 8.5f);
                                        cell.addElement(pCod);

                                        // 4. Nombre del bien + código MEFP y Ambiente
                                        Paragraph pBien = new Paragraph(nombreBien, fontBien);
                                        pBien.setAlignment(Element.ALIGN_CENTER);
                                        pBien.setLeading(es2x7 ? 9f : 7.5f);
                                        cell.addElement(pBien);

                                        Paragraph pMeta = new Paragraph(lineaMefpAmb, fontMeta);
                                        pMeta.setAlignment(Element.ALIGN_CENTER);
                                        pMeta.setLeading(es2x7 ? 8f : 6.8f);
                                        cell.addElement(pMeta);

                                        tabla.addCell(cell);
                                        totalEtiquetas++;
                                }
                        }

                        // Completar celdas vacías de la última fila para que OpenPDF nunca descarte la fila incompleta
                        int resto = totalEtiquetas % columnas;
                        if (resto != 0) {
                                int faltantes = columnas - resto;
                                for (int i = 0; i < faltantes; i++) {
                                        PdfPCell emptyCell = new PdfPCell(new Phrase(""));
                                        emptyCell.setFixedHeight(altoCelda);
                                        emptyCell.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
                                        tabla.addCell(emptyCell);
                                }
                        }

                        document.add(tabla);
                        document.close();
                        return baos.toByteArray();
                } catch (IllegalArgumentException e) {
                        throw e;
                } catch (Exception e) {
                        log.error("Error al generar PDF masivo A4 de etiquetas Code 128: {}", e.getMessage(), e);
                        throw new RuntimeException("Error al generar el PDF A4 de etiquetas patrimoniales", e);
                }
        }

        private String resolverNombreUeCortoEtiqueta(ActivoFijo activo, String fallback, int maxLen) {
                String nombre = null;
                if (activo.getAmbiente() != null) {
                        if (activo.getAmbiente().getUnidadEducativa() != null
                                        && activo.getAmbiente().getUnidadEducativa().getNombreColegio() != null
                                        && !activo.getAmbiente().getUnidadEducativa().getNombreColegio().isBlank()) {
                                nombre = activo.getAmbiente().getUnidadEducativa().getNombreColegio().trim();
                        } else if (activo.getAmbiente().getSieInfraestructura() != null
                                        && activo.getAmbiente().getSieInfraestructura().getNombreEdificio() != null
                                        && !activo.getAmbiente().getSieInfraestructura().getNombreEdificio().isBlank()) {
                                nombre = activo.getAmbiente().getSieInfraestructura().getNombreEdificio().trim();
                        }
                }
                if (nombre == null || nombre.isBlank()) {
                        nombre = fallback;
                }
                return truncarTextoEtiqueta(nombre, maxLen);
        }

        private String truncarTextoEtiqueta(String texto, int maxLen) {
                if (texto == null) return "";
                String limpio = texto.replaceAll("\\s+", " ").trim();
                if (limpio.length() <= maxLen) return limpio;
                return limpio.substring(0, Math.max(1, maxLen - 1)).trim() + "…";
        }

        private static class PiePaginaEtiquetasA4Event extends com.lowagie.text.pdf.PdfPageEventHelper {
                private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
                private static final float FONT_SIZE = 7f;
                private final String uuidLote;
                private final String nombreOperador;
                private final String fechaStr;
                private com.lowagie.text.pdf.BaseFont baseFont;

                PiePaginaEtiquetasA4Event(String uuidLote, String nombreOperador) {
                        this.uuidLote = uuidLote != null ? uuidLote : "N/A";
                        this.nombreOperador = nombreOperador != null && nombreOperador.length() > 36
                                        ? nombreOperador.substring(0, 33) + "..."
                                        : (nombreOperador != null ? nombreOperador : "Operador");
                        this.fechaStr = LocalDateTime.now().format(FMT);
                }

                @Override
                public void onOpenDocument(PdfWriter writer, Document document) {
                        try {
                                this.baseFont = com.lowagie.text.pdf.BaseFont.createFont(
                                                com.lowagie.text.pdf.BaseFont.HELVETICA,
                                                com.lowagie.text.pdf.BaseFont.CP1252,
                                                com.lowagie.text.pdf.BaseFont.NOT_EMBEDDED);
                        } catch (Exception e) {
                                throw new com.lowagie.text.ExceptionConverter(e);
                        }
                }

                @Override
                public void onEndPage(PdfWriter writer, Document document) {
                        com.lowagie.text.pdf.PdfContentByte cb = writer.getDirectContent();
                        float left = document.left();
                        float right = document.right();
                        float yLinea = 24f;
                        float yTexto = 14f;

                        cb.saveState();
                        cb.setColorStroke(new Color(205, 213, 224));
                        cb.setLineWidth(0.5f);
                        cb.moveTo(left, yLinea);
                        cb.lineTo(right, yLinea);
                        cb.stroke();

                        String texto = "Lote impresión UUID: " + uuidLote
                                        + " | Operador: " + nombreOperador
                                        + " | Fecha: " + fechaStr
                                        + " | Página " + writer.getPageNumber();

                        cb.beginText();
                        cb.setFontAndSize(baseFont, FONT_SIZE);
                        cb.setColorFill(new Color(90, 100, 115));
                        cb.showTextAligned(Element.ALIGN_CENTER, texto, (left + right) / 2f, yTexto, 0f);
                        cb.endText();
                        cb.restoreState();
                }
        }
}
