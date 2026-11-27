package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.migracion.dto.CodigoAntiguoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class LectorExcelServiceImpl implements LectorExcelService {

    private static final String[] CABECERAS = {
            "CODIGO_SISPAM",
            "CODIGO_BERTHIN",
            "OTRO_CODIGO",
            "DESCRIPCION_ORIGINAL",
            "ESTADO_ORIGINAL",
            "DOTACION_ORIGINAL",
            "UBICACION_ORIGINAL",
            "OBSERVACIONES_EXCEL"
    };

    private static final String[] FILA_EJEMPLO = {
            "10039-0019336",
            "4-006979",
            "",
            "ESCRITORIO EJECUTIVO METALICO",
            "BUENO",
            "GAMLP",
            "DIRECCION",
            "CON VIDRIO SUPERIOR"
    };

    @Override
    public byte[] generarPlantillaExcelVacia() {
        log.info("Generando plantilla Excel oficial en memoria para inventario histórico GAMLP");

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Inventario_Historico");

            // Estilo para cabecera
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setBorderBottom(BorderStyle.THIN);
            headerStyle.setBorderTop(BorderStyle.THIN);
            headerStyle.setBorderLeft(BorderStyle.THIN);
            headerStyle.setBorderRight(BorderStyle.THIN);

            // Estilo para datos
            CellStyle dataStyle = workbook.createCellStyle();
            dataStyle.setBorderBottom(BorderStyle.THIN);
            dataStyle.setBorderTop(BorderStyle.THIN);
            dataStyle.setBorderLeft(BorderStyle.THIN);
            dataStyle.setBorderRight(BorderStyle.THIN);

            // Fila 0: Cabeceras
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < CABECERAS.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(CABECERAS[i]);
                cell.setCellStyle(headerStyle);
            }

            // Fila 1: Datos de ejemplo
            Row exampleRow = sheet.createRow(1);
            for (int i = 0; i < FILA_EJEMPLO.length; i++) {
                Cell cell = exampleRow.createCell(i);
                cell.setCellValue(FILA_EJEMPLO[i]);
                cell.setCellStyle(dataStyle);
            }

            // Ajustar automáticamente anchos de columnas
            for (int i = 0; i < CABECERAS.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(baos);
            log.info("Plantilla Excel generada exitosamente (tamaño: {} bytes)", baos.size());
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error al generar plantilla Excel: {}", e.getMessage(), e);
            throw new RuntimeException("Error al generar plantilla Excel: " + e.getMessage(), e);
        }
    }

    @Override
    public LoteHistoricoCreateDTO procesarPlanillaExcel(
            MultipartFile archivoExcel,
            Integer usuarioRegistro,
            String macrodistrito,
            String codigoSie,
            String centroEducativo,
            String turno,
            String nombreDirector,
            String ciDirector,
            LocalDateTime fechaDocumentoOriginal) {

        log.info("Procesando planilla Excel masiva para SIE: {}, establecimiento: {}", codigoSie, centroEducativo);

        if (archivoExcel == null || archivoExcel.isEmpty()) {
            log.warn("Archivo Excel no proporcionado o vacío para procesamiento");
            throw new IllegalArgumentException("El archivo Excel es obligatorio y no puede estar vacío");
        }

        try (InputStream is = archivoExcel.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException("El archivo Excel no contiene ninguna hoja de cálculo.");
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            List<ItemHistoricoCreateDTO> items = new ArrayList<>();

            int totalRows = sheet.getLastRowNum();
            log.info("Leyendo hoja '{}' con {} filas detectadas", sheet.getSheetName(), totalRows);

            for (int r = 1; r <= totalRows; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }

                String sispam = getCellValue(row.getCell(0), formatter);
                String berthin = getCellValue(row.getCell(1), formatter);
                String otro = getCellValue(row.getCell(2), formatter);
                String desc = getCellValue(row.getCell(3), formatter);
                String estado = getCellValue(row.getCell(4), formatter);
                String dotacion = getCellValue(row.getCell(5), formatter);
                String ubicacion = getCellValue(row.getCell(6), formatter);
                String obs = getCellValue(row.getCell(7), formatter);

                // Si toda la fila está completamente en blanco, se omite
                if (sispam.isEmpty() && berthin.isEmpty() && otro.isEmpty() && desc.isEmpty()
                        && estado.isEmpty() && dotacion.isEmpty() && ubicacion.isEmpty() && obs.isEmpty()) {
                    continue;
                }

                // Si la descripción está vacía, se mantiene vacía para que MigracionHistoricaService
                // la descarte en totalDescartadosPorAnomalia (HU-04)
                String descFinal = desc;
                String estadoFinal = estado.isEmpty() ? "SIN ESPECIFICAR" : estado;
                String dotacionFinal = dotacion.isEmpty() ? "SIN ESPECIFICAR" : dotacion;
                String ubicacionFinal = ubicacion.isEmpty() ? "SIN ESPECIFICAR" : ubicacion;
                String obsFinal = obs.isEmpty() ? null : obs;

                List<CodigoAntiguoDTO> codigos = new ArrayList<>();
                if (!sispam.isEmpty()) {
                    codigos.add(CodigoAntiguoDTO.builder()
                            .tipoCodigo(1)
                            .valorCodigo(sispam)
                            .build());
                }
                if (!berthin.isEmpty()) {
                    codigos.add(CodigoAntiguoDTO.builder()
                            .tipoCodigo(2)
                            .valorCodigo(berthin)
                            .build());
                }
                if (!otro.isEmpty()) {
                    codigos.add(CodigoAntiguoDTO.builder()
                            .tipoCodigo(3)
                            .valorCodigo(otro)
                            .build());
                }

                ItemHistoricoCreateDTO item = ItemHistoricoCreateDTO.builder()
                        .descripcionOriginal(descFinal)
                        .estadoOriginal(estadoFinal)
                        .dotacionOriginal(dotacionFinal)
                        .ubicacionOriginal(ubicacionFinal)
                        .observacionesExcel(obsFinal)
                        .codigosAntiguos(codigos)
                        .build();

                items.add(item);
            }

            if (items.isEmpty()) {
                throw new IllegalArgumentException(
                        "El archivo Excel no contiene registros de bienes válidos (solo cabeceras o filas vacías).");
            }

            LocalDateTime fechaDoc = fechaDocumentoOriginal != null ? fechaDocumentoOriginal : LocalDateTime.now();

            log.info("Planilla Excel procesada: {} registros extraídos para el lote SIE {}", items.size(), codigoSie);

            return LoteHistoricoCreateDTO.builder()
                    .usuarioRegistro(usuarioRegistro)
                    .macrodistrito(macrodistrito)
                    .codigoSie(codigoSie)
                    .centroEducativo(centroEducativo)
                    .turno(turno)
                    .nombreDirector(nombreDirector)
                    .ciDirector(ciDirector)
                    .fechaDocumentoOriginal(fechaDoc)
                    .activos(items)
                    .build();
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Archivo Excel inválido o corrupto: {}", e.getMessage());
            throw new IllegalArgumentException(
                    "El archivo cargado no es un libro Excel (.xlsx) válido o se encuentra dañado.", e);
        }
    }

    private String getCellValue(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return "";
        }
        String text = formatter.formatCellValue(cell);
        return text != null ? text.trim() : "";
    }
}

