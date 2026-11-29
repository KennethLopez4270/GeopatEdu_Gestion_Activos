package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.service.AmbienteService;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.migracion.dto.CodigoAntiguoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.DataValidationConstraint;
import org.apache.poi.ss.usermodel.DataValidationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellRangeAddressList;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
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

    private final CatalogoBienRepository catalogoBienRepository;
    private final AmbienteService ambienteService;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;

    public LectorExcelServiceImpl() {
        this(null, null, null, null);
    }

    @Autowired
    public LectorExcelServiceImpl(
            CatalogoBienRepository catalogoBienRepository,
            AmbienteService ambienteService,
            UnidadEducativaRepository unidadEducativaRepository,
            UsuarioRepository usuarioRepository) {
        this.catalogoBienRepository = catalogoBienRepository;
        this.ambienteService = ambienteService;
        this.unidadEducativaRepository = unidadEducativaRepository;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public byte[] generarPlantillaExcelVacia() {
        return generarPlantillaExcel(null);
    }

    @Override
    public byte[] generarPlantillaExcel(Integer idUe) {
        log.info("Generando plantilla Excel oficial dinámica de 2 hojas para inventario histórico GAMLP (idUe: {})", idUe);

        if (idUe == null) {
            throw new IllegalArgumentException("Debe seleccionar una Unidad Educativa para descargar la plantilla personalizada con sus ambientes válidos.");
        }

        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {

            // =========================================================================
            // 1. OBTENCIÓN DE DATOS DINÁMICOS DE REFERENCIA DESDE LA BD
            // =========================================================================
            String nombreColegio = "UNIDAD EDUCATIVA";
            String codigoSieColegio = "";
            if (unidadEducativaRepository != null) {
                try {
                    var optUe = unidadEducativaRepository.findById(idUe);
                    if (optUe.isPresent()) {
                        var ue = optUe.get();
                        if (ue.getNombreColegio() != null && !ue.getNombreColegio().isBlank()) {
                            nombreColegio = ue.getNombreColegio().trim();
                        }
                        if (ue.getCodigoSieAcademico() != null && !ue.getCodigoSieAcademico().isBlank()) {
                            codigoSieColegio = ue.getCodigoSieAcademico().trim();
                        }
                    }
                } catch (Exception e) {
                    log.warn("No se pudo obtener datos de la U.E. con id {}: {}", idUe, e.getMessage());
                }
            }

            List<CatalogoBien> bienes = obtenerCatalogoVigente();
            List<AmbienteDTO> ambientes = obtenerAmbientesValidos(idUe);
            List<EstadoFisicoRef> estadosFisicos = obtenerEstadosFisicosOficiales();
            List<OperatividadRef> operatividadLista = obtenerOperatividadOficial();

            // =========================================================================
            // 2. CREACIÓN DE HOJA 1: Plantilla_Migracion (Índice 0)
            // =========================================================================
            Sheet sheetMigracion = workbook.createSheet("Plantilla_Migracion");

            // Estilos para Hoja 1
            CellStyle headerStyle1 = workbook.createCellStyle();
            Font headerFont1 = workbook.createFont();
            headerFont1.setBold(true);
            headerFont1.setColor(IndexedColors.WHITE.getIndex());
            headerStyle1.setFont(headerFont1);
            headerStyle1.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle1.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle1.setAlignment(HorizontalAlignment.CENTER);
            headerStyle1.setBorderBottom(BorderStyle.THIN);
            headerStyle1.setBorderTop(BorderStyle.THIN);
            headerStyle1.setBorderLeft(BorderStyle.THIN);
            headerStyle1.setBorderRight(BorderStyle.THIN);

            CellStyle dataStyle1 = workbook.createCellStyle();
            dataStyle1.setBorderBottom(BorderStyle.THIN);
            dataStyle1.setBorderTop(BorderStyle.THIN);
            dataStyle1.setBorderLeft(BorderStyle.THIN);
            dataStyle1.setBorderRight(BorderStyle.THIN);

            // Fila 0: Cabeceras oficiales
            Row headerRow1 = sheetMigracion.createRow(0);
            for (int i = 0; i < CABECERAS.length; i++) {
                Cell cell = headerRow1.createCell(i);
                cell.setCellValue(CABECERAS[i]);
                cell.setCellStyle(headerStyle1);
            }

            // Fila 1: Fila de ejemplo / guía visual
            Row exampleRow = sheetMigracion.createRow(1);
            for (int i = 0; i < CABECERAS.length; i++) {
                Cell cell = exampleRow.createCell(i);
                String valor = (i < FILA_EJEMPLO.length) ? FILA_EJEMPLO[i] : "";
                if (i == 6 && !ambientes.isEmpty()) {
                    valor = ambientes.get(0).getNombreAmbiente();
                }
                cell.setCellValue(valor);
                cell.setCellStyle(dataStyle1);
            }

            // Auto-ajustar anchos en Hoja 1
            for (int i = 0; i < CABECERAS.length; i++) {
                sheetMigracion.autoSizeColumn(i);
            }

            // =========================================================================
            // 3. CREACIÓN DE HOJA 2: Datos_Validos (Índice 1)
            // =========================================================================
            Sheet sheetDatos = workbook.createSheet("Datos_Validos");

            // Estilo Banner informativo superior
            CellStyle bannerStyle = workbook.createCellStyle();
            Font bannerFont = workbook.createFont();
            bannerFont.setBold(true);
            bannerFont.setColor(IndexedColors.DARK_RED.getIndex());
            bannerFont.setFontHeightInPoints((short) 10);
            bannerStyle.setFont(bannerFont);
            bannerStyle.setFillForegroundColor(IndexedColors.LIGHT_YELLOW.getIndex());
            bannerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            bannerStyle.setAlignment(HorizontalAlignment.CENTER);
            bannerStyle.setBorderBottom(BorderStyle.THIN);
            bannerStyle.setBorderTop(BorderStyle.THIN);
            bannerStyle.setBorderLeft(BorderStyle.THIN);
            bannerStyle.setBorderRight(BorderStyle.THIN);

            // Estilo Subtítulo informativo
            CellStyle subtitleStyle = workbook.createCellStyle();
            Font subtitleFont = workbook.createFont();
            subtitleFont.setItalic(true);
            subtitleFont.setFontHeightInPoints((short) 9);
            subtitleFont.setColor(IndexedColors.GREY_50_PERCENT.getIndex());
            subtitleStyle.setFont(subtitleFont);
            subtitleStyle.setAlignment(HorizontalAlignment.CENTER);

            // Estilos de encabezados por bloque
            CellStyle headerCatStyle = crearHeaderStyle(workbook, IndexedColors.TEAL.getIndex());
            CellStyle headerAmbStyle = crearHeaderStyle(workbook, IndexedColors.SEA_GREEN.getIndex());
            CellStyle headerEstadoStyle = crearHeaderStyle(workbook, IndexedColors.INDIGO.getIndex());
            CellStyle headerOpStyle = crearHeaderStyle(workbook, IndexedColors.GREY_50_PERCENT.getIndex());

            CellStyle dataStyle2 = workbook.createCellStyle();
            Font dataFont2 = workbook.createFont();
            dataFont2.setFontHeightInPoints((short) 9);
            dataStyle2.setFont(dataFont2);
            dataStyle2.setBorderBottom(BorderStyle.THIN);
            dataStyle2.setBorderTop(BorderStyle.THIN);
            dataStyle2.setBorderLeft(BorderStyle.THIN);
            dataStyle2.setBorderRight(BorderStyle.THIN);

            // Fila 0: Banner informativo superior
            Row bannerRow = sheetDatos.createRow(0);
            for (int c = 0; c <= 12; c++) {
                Cell cell = bannerRow.createCell(c);
                cell.setCellStyle(bannerStyle);
                if (c == 0) {
                    cell.setCellValue("HOJA DE REFERENCIA — SOLO LECTURA INFORMATIVA. El sistema importa únicamente la Hoja 1 (Plantilla_Migracion).");
                }
            }
            sheetDatos.addMergedRegion(new CellRangeAddress(0, 0, 0, 12));

            // Fila 1: Subtítulo con contexto explícito de la Unidad Educativa
            Row subtitleRow = sheetDatos.createRow(1);
            String textoSubtitulo = "Unidad Educativa: " + nombreColegio
                    + (!codigoSieColegio.isEmpty() ? " (SIE: " + codigoSieColegio + ")" : "")
                    + " — Ambientes autorizados del predio escolar.";
            for (int c = 0; c <= 12; c++) {
                Cell cell = subtitleRow.createCell(c);
                cell.setCellStyle(subtitleStyle);
                if (c == 0) {
                    cell.setCellValue(textoSubtitulo);
                }
            }
            sheetDatos.addMergedRegion(new CellRangeAddress(1, 1, 0, 12));

            // Fila 2: Cabeceras de Bloques (Excel Fila 3)
            Row tableHeaderRow = sheetDatos.createRow(2);

            // Bloque 1: Catálogo MEFP 2026 (Cols 0-2)
            crearCeldaHeader(tableHeaderRow, 0, "CODIGO_CLASIFICADOR", headerCatStyle);
            crearCeldaHeader(tableHeaderRow, 1, "NOMBRE_BIEN", headerCatStyle);
            crearCeldaHeader(tableHeaderRow, 2, "CATEGORIA", headerCatStyle);

            // Separador (Col 3)
            tableHeaderRow.createCell(3);

            // Bloque 2: Ambientes / Aulas Válidos (Cols 4-6)
            crearCeldaHeader(tableHeaderRow, 4, "NOMBRE_AMBIENTE", headerAmbStyle);
            crearCeldaHeader(tableHeaderRow, 5, "REGIMEN", headerAmbStyle);
            crearCeldaHeader(tableHeaderRow, 6, "UNIDAD_EDUCATIVA", headerAmbStyle);

            // Separador (Col 7)
            tableHeaderRow.createCell(7);

            // Bloque 3: Estados Físicos Válidos (Cols 8-9)
            crearCeldaHeader(tableHeaderRow, 8, "ESTADO_FISICO", headerEstadoStyle);
            crearCeldaHeader(tableHeaderRow, 9, "DESCRIPCION_ESTADO", headerEstadoStyle);

            // Separador (Col 10)
            tableHeaderRow.createCell(10);

            // Bloque 4: Operatividad (Cols 11-12)
            crearCeldaHeader(tableHeaderRow, 11, "OPERATIVIDAD", headerOpStyle);
            crearCeldaHeader(tableHeaderRow, 12, "VALOR_LOGICO", headerOpStyle);

            // Poblar filas de datos a partir de fila 3 (Excel fila 4)
            int totalFilasDatos = Math.max(
                    Math.max(bienes.size(), Math.max(ambientes.size(), 1)),
                    Math.max(estadosFisicos.size(), operatividadLista.size())
            );

            for (int i = 0; i < totalFilasDatos; i++) {
                Row row = sheetDatos.createRow(3 + i);

                // Bloque 1: Catálogo de Bienes
                if (i < bienes.size()) {
                    CatalogoBien cb = bienes.get(i);
                    crearCeldaDato(row, 0, cb.getCodigoClasificador(), dataStyle2);
                    crearCeldaDato(row, 1, cb.getNombreBien(), dataStyle2);
                    crearCeldaDato(row, 2, cb.getCategoria() != null ? ("Cat. " + cb.getCategoria()) : "", dataStyle2);
                } else {
                    crearCeldaVacia(row, 0, dataStyle2);
                    crearCeldaVacia(row, 1, dataStyle2);
                    crearCeldaVacia(row, 2, dataStyle2);
                }

                // Bloque 2: Ambientes válidos
                if (!ambientes.isEmpty()) {
                    if (i < ambientes.size()) {
                        AmbienteDTO amb = ambientes.get(i);
                        String regimen = (amb.getTipoUso() != null && amb.getTipoUso() == 2) ? "COMPARTIDO" : "EXCLUSIVO";
                        String ueNombre = amb.getNombreUnidadEducativa() != null ? amb.getNombreUnidadEducativa()
                                : (amb.getNombreEdificio() != null ? amb.getNombreEdificio() : nombreColegio);
                        crearCeldaDato(row, 4, amb.getNombreAmbiente(), dataStyle2);
                        crearCeldaDato(row, 5, regimen, dataStyle2);
                        crearCeldaDato(row, 6, ueNombre, dataStyle2);
                    } else {
                        crearCeldaVacia(row, 4, dataStyle2);
                        crearCeldaVacia(row, 5, dataStyle2);
                        crearCeldaVacia(row, 6, dataStyle2);
                    }
                } else {
                    // Aviso explícito cuando la U.E. no tiene ambientes registrados
                    if (i == 0) {
                        crearCeldaDato(row, 4, "(Sin ambientes registrados para esta U.E.)", dataStyle2);
                        crearCeldaDato(row, 5, "-", dataStyle2);
                        crearCeldaDato(row, 6, "-", dataStyle2);
                    } else {
                        crearCeldaVacia(row, 4, dataStyle2);
                        crearCeldaVacia(row, 5, dataStyle2);
                        crearCeldaVacia(row, 6, dataStyle2);
                    }
                }

                // Bloque 3: Estados Físicos
                if (i < estadosFisicos.size()) {
                    EstadoFisicoRef ef = estadosFisicos.get(i);
                    crearCeldaDato(row, 8, ef.estado(), dataStyle2);
                    crearCeldaDato(row, 9, ef.descripcion(), dataStyle2);
                } else {
                    crearCeldaVacia(row, 8, dataStyle2);
                    crearCeldaVacia(row, 9, dataStyle2);
                }

                // Bloque 4: Operatividad
                if (i < operatividadLista.size()) {
                    OperatividadRef op = operatividadLista.get(i);
                    crearCeldaDato(row, 11, op.estado(), dataStyle2);
                    crearCeldaDato(row, 12, op.valor(), dataStyle2);
                } else {
                    crearCeldaVacia(row, 11, dataStyle2);
                    crearCeldaVacia(row, 12, dataStyle2);
                }
            }

            // Auto-ajustar anchos en Hoja 2
            int[] columnasAuto = {0, 1, 2, 4, 5, 6, 8, 9, 11, 12};
            for (int col : columnasAuto) {
                sheetDatos.autoSizeColumn(col);
            }
            sheetDatos.setColumnWidth(3, 800);
            sheetDatos.setColumnWidth(7, 800);
            sheetDatos.setColumnWidth(10, 800);

            // =========================================================================
            // 4. VALIDACIONES DE DATOS (LISTAS DESPLEGABLES) EN HOJA 1
            // =========================================================================
            DataValidationHelper dvHelper = sheetMigracion.getDataValidationHelper();

            // Desplegable de Bien / Descripción en Columna 3 (DESCRIPCION_ORIGINAL)
            if (!bienes.isEmpty()) {
                int maxRowBienes = 3 + bienes.size(); // Fila 1-based en Excel (fila inicial es 4)
                DataValidationConstraint constrBienes = dvHelper.createFormulaListConstraint("Datos_Validos!$B$4:$B$" + maxRowBienes);
                CellRangeAddressList addressBienes = new CellRangeAddressList(1, 500, 3, 3);
                DataValidation valBienes = dvHelper.createValidation(constrBienes, addressBienes);
                valBienes.setShowErrorBox(true);
                valBienes.setErrorStyle(DataValidation.ErrorStyle.WARNING);
                valBienes.createErrorBox("Aviso Catálogo Oficial", "Seleccione un valor de la hoja Datos_Validos");
                valBienes.setSuppressDropDownArrow(true);
                sheetMigracion.addValidationData(valBienes);
            }

            // Desplegable de Estado Físico en Columna 4 (ESTADO_ORIGINAL)
            if (!estadosFisicos.isEmpty()) {
                int maxRowEstados = 3 + estadosFisicos.size();
                DataValidationConstraint constrEstados = dvHelper.createFormulaListConstraint("Datos_Validos!$I$4:$I$" + maxRowEstados);
                CellRangeAddressList addressEstados = new CellRangeAddressList(1, 500, 4, 4);
                DataValidation valEstados = dvHelper.createValidation(constrEstados, addressEstados);
                valEstados.setShowErrorBox(true);
                valEstados.setErrorStyle(DataValidation.ErrorStyle.WARNING);
                valEstados.createErrorBox("Estado Físico Inválido", "Seleccione un valor de la hoja Datos_Validos (BUENO, REGULAR, MALO, IRREPARABLE)");
                valEstados.setSuppressDropDownArrow(true);
                sheetMigracion.addValidationData(valEstados);
            }

            // Desplegable de Ambiente en Columna 6 (UBICACION_ORIGINAL)
            if (!ambientes.isEmpty()) {
                int maxRowAmbientes = 3 + ambientes.size();
                DataValidationConstraint constrAmbientes = dvHelper.createFormulaListConstraint("Datos_Validos!$E$4:$E$" + maxRowAmbientes);
                CellRangeAddressList addressAmbientes = new CellRangeAddressList(1, 500, 6, 6);
                DataValidation valAmbientes = dvHelper.createValidation(constrAmbientes, addressAmbientes);
                valAmbientes.setShowErrorBox(true);
                valAmbientes.setErrorStyle(DataValidation.ErrorStyle.WARNING);
                valAmbientes.createErrorBox("Ambiente Escolar Inválido", "Seleccione un valor de la hoja Datos_Validos");
                valAmbientes.setSuppressDropDownArrow(true);
                sheetMigracion.addValidationData(valAmbientes);
            }

            workbook.write(baos);
            log.info("Plantilla Excel oficial dinámica generada exitosamente (2 hojas: {}, {} | tamaño: {} bytes)",
                    workbook.getSheetAt(0).getSheetName(), workbook.getSheetAt(1).getSheetName(), baos.size());
            return baos.toByteArray();
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error al generar plantilla Excel dinámica: {}", e.getMessage(), e);
            throw new RuntimeException("Error al generar plantilla Excel dinámica: " + e.getMessage(), e);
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

            // =========================================================================
            // BLINDAJE ESTRICTO: LECTURA ÚNICAMENTE DE LA HOJA 1 (Índice 0, Plantilla_Migracion)
            // Se ignora deliberadamente la Hoja 2 ('Datos_Validos') y cualquier otra hoja.
            // =========================================================================
            Sheet sheet = workbook.getSheetAt(0);
            log.info("Lectura estricta de migración: procesando únicamente Hoja 1 (índice 0, '{}'). Total hojas en el libro: {} (la Hoja 2 'Datos_Validos' y adicionales son ignoradas por completo).",
                    sheet.getSheetName(), workbook.getNumberOfSheets());

            DataFormatter formatter = new DataFormatter();
            List<ItemHistoricoCreateDTO> items = new ArrayList<>();

            int totalRows = sheet.getLastRowNum();
            log.info("Leyendo hoja de datos '{}' con {} filas detectadas", sheet.getSheetName(), totalRows);

            // Mapeo dinámico de cabeceras para máxima resiliencia
            Row headerRow = sheet.getRow(0);
            int colSispam = 0;
            int colBerthin = 1;
            int colOtro = 2;
            int colDesc = 3;
            int colEstado = 4;
            int colDotacion = 5;
            int colUbicacion = 6;
            int colObs = 7;
            Integer colClasif = null;

            if (headerRow != null) {
                int lastCell = headerRow.getLastCellNum();
                for (int c = 0; c < lastCell; c++) {
                    String h = getCellValue(headerRow.getCell(c), formatter).toUpperCase();
                    if (h.contains("SISPAM")) colSispam = c;
                    else if (h.contains("BERTHIN")) colBerthin = c;
                    else if (h.contains("OTRO") || h.contains("PLACA")) colOtro = c;
                    else if (h.contains("DESC") || h.contains("BIEN") || h.contains("NOMBRE")) colDesc = c;
                    else if (h.contains("ESTADO")) colEstado = c;
                    else if (h.contains("DOTAC")) colDotacion = c;
                    else if (h.contains("UBIC") || h.contains("AMB") || h.contains("AULA")) colUbicacion = c;
                    else if (h.contains("OBS")) colObs = c;
                    else if (h.contains("CLASIF")) colClasif = c;
                }
            }

            for (int r = 1; r <= totalRows; r++) {
                Row row = sheet.getRow(r);
                if (row == null) {
                    continue;
                }

                String sispam = getCellValue(row.getCell(colSispam), formatter);
                String berthin = getCellValue(row.getCell(colBerthin), formatter);
                String otro = getCellValue(row.getCell(colOtro), formatter);
                String desc = getCellValue(row.getCell(colDesc), formatter);
                String estado = getCellValue(row.getCell(colEstado), formatter);
                String dotacion = getCellValue(row.getCell(colDotacion), formatter);
                String ubicacion = getCellValue(row.getCell(colUbicacion), formatter);
                String obs = getCellValue(row.getCell(colObs), formatter);

                if (colClasif != null) {
                    String clasif = getCellValue(row.getCell(colClasif), formatter);
                    if (!clasif.isEmpty() && !obs.toUpperCase().contains("CLASIFICADOR")) {
                        obs = obs.isEmpty() ? ("Clasificador: " + clasif) : (obs + " | Clasificador: " + clasif);
                    }
                }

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

    private CellStyle crearHeaderStyle(Workbook workbook, short colorIndex) {
        CellStyle style = workbook.createCellStyle();
        Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setFontHeightInPoints((short) 9);
        style.setFont(font);
        style.setFillForegroundColor(colorIndex);
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        return style;
    }

    private void crearCeldaHeader(Row row, int colIndex, String valor, CellStyle style) {
        Cell cell = row.createCell(colIndex);
        cell.setCellValue(valor);
        cell.setCellStyle(style);
    }

    private void crearCeldaDato(Row row, int colIndex, String valor, CellStyle style) {
        Cell cell = row.createCell(colIndex);
        cell.setCellValue(valor != null ? valor : "");
        cell.setCellStyle(style);
    }

    private void crearCeldaVacia(Row row, int colIndex, CellStyle style) {
        Cell cell = row.createCell(colIndex);
        cell.setCellValue("");
        cell.setCellStyle(style);
    }

    private List<CatalogoBien> obtenerCatalogoVigente() {
        if (catalogoBienRepository != null) {
            try {
                List<CatalogoBien> lista = catalogoBienRepository.findCatalogoActivo();
                if (lista != null && !lista.isEmpty()) {
                    return lista;
                }
            } catch (Exception e) {
                log.warn("No se pudo obtener el catálogo de bienes activo desde BD: {}", e.getMessage());
            }
        }
        // Fallback robusto con catálogo oficial MEFP 2026
        return List.of(
                crearBienFallback("43110-01", "Pupitre Unipersonal Metálico", 1),
                crearBienFallback("43110-02", "Silla Escolar Ergonómica", 1),
                crearBienFallback("43110-03", "Mesa Trapezoidal para Aula", 1),
                crearBienFallback("43110-04", "Escritorio Metálico Docente", 1),
                crearBienFallback("43120-01", "Estante Metálico de 5 Bandejas", 1),
                crearBienFallback("43210-01", "Computadora Portátil / Laptop", 2),
                crearBienFallback("43220-01", "Impresora Multifuncional Láser", 2),
                crearBienFallback("43230-01", "Proyector Multimedia / Data Show", 2)
        );
    }

    private CatalogoBien crearBienFallback(String codigo, String nombre, int categoria) {
        CatalogoBien cb = new CatalogoBien();
        cb.setCodigoClasificador(codigo);
        cb.setNombreBien(nombre);
        cb.setCategoria(categoria);
        return cb;
    }

    @Override
    public String resolverNombreArchivoPlantilla(Integer idUe) {
        if (idUe == null) {
            return "plantilla_inventario_historico_gamlp.xlsx";
        }
        if (unidadEducativaRepository != null) {
            try {
                return unidadEducativaRepository.findById(idUe)
                        .map(ue -> {
                            String sie = ue.getCodigoSieAcademico();
                            if (sie != null && !sie.isBlank()) {
                                return "Plantilla_Migracion_SIE_" + sie.trim() + ".xlsx";
                            }
                            String nombre = ue.getNombreColegio();
                            if (nombre != null && !nombre.isBlank()) {
                                String clean = nombre.trim().replaceAll("[^a-zA-Z0-9_-]", "_");
                                return "Plantilla_Migracion_" + clean + ".xlsx";
                            }
                            return "Plantilla_Migracion_UE_" + idUe + ".xlsx";
                        })
                        .orElse("Plantilla_Migracion_UE_" + idUe + ".xlsx");
            } catch (Exception e) {
                log.warn("Error resolviendo nombre de archivo de plantilla para U.E. {}: {}", idUe, e.getMessage());
            }
        }
        return "Plantilla_Migracion_UE_" + idUe + ".xlsx";
    }

    private List<AmbienteDTO> obtenerAmbientesValidos(Integer idUe) {
        if (ambienteService != null && idUe != null) {
            try {
                List<AmbienteDTO> lista = ambienteService.listarAmbientesVisiblesPorUnidad(idUe);
                if (lista != null) {
                    return lista;
                }
            } catch (Exception e) {
                log.warn("No se pudo obtener la lista de ambientes visibles para U.E. {}: {}", idUe, e.getMessage());
            }
        }
        return List.of();
    }

    private List<EstadoFisicoRef> obtenerEstadosFisicosOficiales() {
        return List.of(
                new EstadoFisicoRef("BUENO", "Buen estado de conservación y funcionamiento"),
                new EstadoFisicoRef("REGULAR", "Estado regular con desgaste por uso normal"),
                new EstadoFisicoRef("MALO", "Deteriorado o con fallas que requieren mantenimiento"),
                new EstadoFisicoRef("IRREPARABLE", "Inservible o daño irreparable (para trámite de baja)")
        );
    }

    private List<OperatividadRef> obtenerOperatividadOficial() {
        return List.of(
                new OperatividadRef("OPERATIVO", "true"),
                new OperatividadRef("NO OPERATIVO", "false")
        );
    }

    public record EstadoFisicoRef(String estado, String descripcion) {}
    public record OperatividadRef(String estado, String valor) {}
}
