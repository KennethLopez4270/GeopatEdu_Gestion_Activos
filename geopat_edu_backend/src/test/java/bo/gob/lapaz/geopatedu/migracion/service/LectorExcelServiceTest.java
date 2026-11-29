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
import org.apache.poi.ss.usermodel.DataValidation;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LectorExcelServiceTest {

    private LectorExcelService lectorExcelService;
    private AmbienteService ambienteServiceMock;
    private UnidadEducativaRepository ueRepoMock;

    @BeforeEach
    void setUp() {
        ambienteServiceMock = mock(AmbienteService.class);
        ueRepoMock = mock(UnidadEducativaRepository.class);
        lectorExcelService = new LectorExcelServiceImpl(null, ambienteServiceMock, ueRepoMock, null);
    }

    @Test
    void testGenerarPlantillaExcel_SinIdUe_LanzaIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> lectorExcelService.generarPlantillaExcel(null));
        assertThrows(IllegalArgumentException.class, () -> lectorExcelService.generarPlantillaExcelVacia());
    }

    @Test
    void testGenerarYProcesarPlantillaExcel() {
        // Configurar ambientes para UE 14
        AmbienteDTO ambDireccion = AmbienteDTO.builder()
                .idAmbiente(1)
                .nombreAmbiente("DIRECCION")
                .tipoUso(1)
                .nombreUnidadEducativa("U.E. Copacabana \"C\" Secundaria")
                .build();
        when(ambienteServiceMock.listarAmbientesVisiblesPorUnidad(eq(14))).thenReturn(List.of(ambDireccion));

        // 1. Generar la plantilla oficial en memoria para UE 14
        byte[] plantillaBytes = lectorExcelService.generarPlantillaExcel(14);

        assertNotNull(plantillaBytes);
        assertTrue(plantillaBytes.length > 1000, "La plantilla .xlsx debe contener estructura y estilos válidos");

        // 2. Encapsular en MockMultipartFile simulando subida por Swagger UI
        MockMultipartFile file = new MockMultipartFile(
                "archivoExcel",
                "plantilla_inventario_historico_gamlp.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                plantillaBytes
        );

        LocalDateTime fechaDoc = LocalDateTime.of(2020, 2, 15, 10, 0);

        // 3. Procesar la planilla
        LoteHistoricoCreateDTO lote = lectorExcelService.procesarPlanillaExcel(
                file,
                1,
                "San Antonio",
                "80730091",
                "U.E. Copacabana \"C\" Secundaria",
                "Mañana",
                "Víctor Hugo Morales Mamani",
                "4000004",
                fechaDoc
        );

        assertNotNull(lote);
        assertEquals(1, lote.getUsuarioRegistro());
        assertEquals("San Antonio", lote.getMacrodistrito());
        assertEquals("80730091", lote.getCodigoSie());
        assertEquals("U.E. Copacabana \"C\" Secundaria", lote.getCentroEducativo());
        assertEquals("Mañana", lote.getTurno());
        assertEquals("Víctor Hugo Morales Mamani", lote.getNombreDirector());
        assertEquals("4000004", lote.getCiDirector());
        assertEquals(fechaDoc, lote.getFechaDocumentoOriginal());

        // 4. Verificar extracción de la fila de ejemplo
        assertNotNull(lote.getActivos());
        assertEquals(1, lote.getActivos().size(), "Debe extraer la fila de ejemplo de la plantilla");

        ItemHistoricoCreateDTO item = lote.getActivos().get(0);
        assertEquals("ESCRITORIO EJECUTIVO METALICO", item.getDescripcionOriginal());
        assertEquals("BUENO", item.getEstadoOriginal());
        assertEquals("GAMLP", item.getDotacionOriginal());
        assertEquals("DIRECCION", item.getUbicacionOriginal());
        assertEquals("CON VIDRIO SUPERIOR", item.getObservacionesExcel());

        // 5. Verificar códigos antiguos extraídos (SISPAM y Berthin)
        assertNotNull(item.getCodigosAntiguos());
        assertEquals(2, item.getCodigosAntiguos().size());

        CodigoAntiguoDTO codSispam = item.getCodigosAntiguos().stream()
                .filter(c -> c.getTipoCodigo() == 1)
                .findFirst()
                .orElse(null);
        assertNotNull(codSispam);
        assertEquals("10039-0019336", codSispam.getValorCodigo());

        CodigoAntiguoDTO codBerthin = item.getCodigosAntiguos().stream()
                .filter(c -> c.getTipoCodigo() == 2)
                .findFirst()
                .orElse(null);
        assertNotNull(codBerthin);
        assertEquals("4-006979", codBerthin.getValorCodigo());
    }

    @Test
    void testProcesarArchivoNuloOVacio_DebeLanzarExcepcion() {
        assertThrows(IllegalArgumentException.class, () -> lectorExcelService.procesarPlanillaExcel(
                null, 1, "Centro", "80730001", "Colegio", "Tarde", "Dir", "123", LocalDateTime.now()
        ));

        MockMultipartFile emptyFile = new MockMultipartFile("archivoExcel", new byte[0]);
        assertThrows(IllegalArgumentException.class, () -> lectorExcelService.procesarPlanillaExcel(
                emptyFile, 1, "Centro", "80730001", "Colegio", "Tarde", "Dir", "123", LocalDateTime.now()
        ));
    }

    @Test
    void testProcesarPdfRenombradoAXlsx_LanzaIllegalArgumentException400() {
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n".getBytes(java.nio.charset.StandardCharsets.UTF_8);
        MockMultipartFile fakeXlsx = new MockMultipartFile(
                "archivoExcel",
                "falso_inventario.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                pdfBytes
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> lectorExcelService.procesarPlanillaExcel(
                fakeXlsx, 1, "Centro", "80730001", "Colegio", "Mañana", "Dir", "123", LocalDateTime.now()
        ));
        assertNotNull(ex.getMessage());
        assertTrue(!ex.getMessage().isBlank());
    }

    @Test
    void testProcesarExcelSoloCabecerasSinFilas_LanzaIllegalArgumentException400() throws Exception {
        byte[] soloCabeceras;
        try (org.apache.poi.xssf.usermodel.XSSFWorkbook wb = new org.apache.poi.xssf.usermodel.XSSFWorkbook();
             java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream()) {
            org.apache.poi.ss.usermodel.Sheet sheet = wb.createSheet("Inventario");
            org.apache.poi.ss.usermodel.Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("DESCRIPCION DEL BIEN");
            header.createCell(1).setCellValue("ESTADO");
            wb.write(out);
            soloCabeceras = out.toByteArray();
        }

        MockMultipartFile fileSoloHeader = new MockMultipartFile(
                "archivoExcel",
                "solo_cabeceras.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                soloCabeceras
        );

        assertThrows(IllegalArgumentException.class, () -> lectorExcelService.procesarPlanillaExcel(
                fileSoloHeader, 1, "Centro", "80730001", "Colegio", "Mañana", "Dir", "123", LocalDateTime.now()
        ));
    }

    @Test
    void testGenerarPlantillaDinamica2Hojas_EstructuraYValidaciones() throws Exception {
        CatalogoBienRepository catalogoBienRepo = mock(CatalogoBienRepository.class);
        AmbienteService ambienteServ = mock(AmbienteService.class);
        UnidadEducativaRepository ueRepo = mock(UnidadEducativaRepository.class);
        UsuarioRepository usuarioRepo = mock(UsuarioRepository.class);

        CatalogoBien bien1 = new CatalogoBien();
        bien1.setCodigoClasificador("43110-01");
        bien1.setNombreBien("Pupitre Unipersonal Metálico");
        bien1.setCategoria(1);

        CatalogoBien bien2 = new CatalogoBien();
        bien2.setCodigoClasificador("43210-01");
        bien2.setNombreBien("Computadora Portátil / Laptop");
        bien2.setCategoria(2);

        when(catalogoBienRepo.findCatalogoActivo()).thenReturn(List.of(bien1, bien2));

        AmbienteDTO amb1 = AmbienteDTO.builder()
                .idAmbiente(101)
                .nombreAmbiente("Aula 1A - Primaria")
                .tipoUso(1)
                .nombreUnidadEducativa("U.E. Simón Bolívar")
                .build();
        AmbienteDTO amb2 = AmbienteDTO.builder()
                .idAmbiente(102)
                .nombreAmbiente("Cancha Polifuncional")
                .tipoUso(2)
                .nombreUnidadEducativa("COMPARTIDO")
                .build();

        when(ambienteServ.listarAmbientesVisiblesPorUnidad(eq(14))).thenReturn(List.of(amb1, amb2));

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue14 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue14.setIdUe(14);
        ue14.setNombreColegio("U.E. Simón Bolívar");
        ue14.setCodigoSieAcademico("80730091");
        when(ueRepo.findById(eq(14))).thenReturn(java.util.Optional.of(ue14));

        LectorExcelService serviceDinamico = new LectorExcelServiceImpl(
                catalogoBienRepo, ambienteServ, ueRepo, usuarioRepo
        );

        byte[] bytes = serviceDinamico.generarPlantillaExcel(14);
        assertNotNull(bytes);
        assertTrue(bytes.length > 2000, "La plantilla generada debe ser un .xlsx válido con tamaño mayor a 2KB");

        assertEquals("Plantilla_Migracion_SIE_80730091.xlsx", serviceDinamico.resolverNombreArchivoPlantilla(14));

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            assertEquals(2, wb.getNumberOfSheets(), "Debe contener exactamente 2 hojas de cálculo");
            assertEquals("Plantilla_Migracion", wb.getSheetName(0), "Hoja 0 debe ser Plantilla_Migracion");
            assertEquals("Datos_Validos", wb.getSheetName(1), "Hoja 1 debe ser Datos_Validos");

            Sheet hoja0 = wb.getSheetAt(0);
            Sheet hoja1 = wb.getSheetAt(1);

            // Hoja 0: Cabeceras, fila de ejemplo con primer ambiente y validaciones de datos
            Row headerHoja0 = hoja0.getRow(0);
            assertNotNull(headerHoja0);
            assertEquals("CODIGO_SISPAM", headerHoja0.getCell(0).getStringCellValue());
            assertEquals("DESCRIPCION_ORIGINAL", headerHoja0.getCell(3).getStringCellValue());
            assertEquals("ESTADO_ORIGINAL", headerHoja0.getCell(4).getStringCellValue());
            assertEquals("UBICACION_ORIGINAL", headerHoja0.getCell(6).getStringCellValue());

            Row exampleHoja0 = hoja0.getRow(1);
            assertNotNull(exampleHoja0);
            assertEquals("Aula 1A - Primaria", exampleHoja0.getCell(6).getStringCellValue(),
                    "La celda de ejemplo UBICACION_ORIGINAL debe tomar el primer ambiente válido de la U.E.");

            List<? extends DataValidation> validations = hoja0.getDataValidations();
            assertNotNull(validations);
            assertFalse(validations.isEmpty(), "Hoja 0 debe tener validaciones de datos (listas desplegables)");

            // Hoja 1: Banner informativo y bloques de datos válidos
            Row bannerRow = hoja1.getRow(0);
            assertNotNull(bannerRow);
            assertTrue(bannerRow.getCell(0).getStringCellValue().contains("HOJA DE REFERENCIA"),
                    "Fila 0 de Datos_Validos debe contener el banner informativo");

            Row subtitleRow = hoja1.getRow(1);
            assertNotNull(subtitleRow);
            assertTrue(subtitleRow.getCell(0).getStringCellValue().contains("Unidad Educativa: U.E. Simón Bolívar (SIE: 80730091) — Ambientes autorizados del predio escolar."),
                    "Fila 1 de Datos_Validos debe mostrar el nombre y SIE de la U.E. seleccionada");

            Row headersHoja1 = hoja1.getRow(2);
            assertNotNull(headersHoja1);
            assertEquals("CODIGO_CLASIFICADOR", headersHoja1.getCell(0).getStringCellValue());
            assertEquals("NOMBRE_BIEN", headersHoja1.getCell(1).getStringCellValue());
            assertEquals("NOMBRE_AMBIENTE", headersHoja1.getCell(4).getStringCellValue());
            assertEquals("REGIMEN", headersHoja1.getCell(5).getStringCellValue());
            assertEquals("ESTADO_FISICO", headersHoja1.getCell(8).getStringCellValue());
            assertEquals("OPERATIVIDAD", headersHoja1.getCell(11).getStringCellValue());

            // Fila 3 (datos): verificar que pobló catálogo y ambientes
            Row dataRow1 = hoja1.getRow(3);
            assertNotNull(dataRow1);
            assertEquals("43110-01", dataRow1.getCell(0).getStringCellValue());
            assertEquals("Pupitre Unipersonal Metálico", dataRow1.getCell(1).getStringCellValue());
            assertEquals("Aula 1A - Primaria", dataRow1.getCell(4).getStringCellValue());
            assertEquals("EXCLUSIVO", dataRow1.getCell(5).getStringCellValue());
            assertEquals("BUENO", dataRow1.getCell(8).getStringCellValue());
            assertEquals("OPERATIVO", dataRow1.getCell(11).getStringCellValue());
        }
    }

    @Test
    void testGenerarPlantillaExcel_UeSinAmbientes_MuestraAvisoYOmitValidation() throws Exception {
        CatalogoBienRepository catalogoBienRepo = mock(CatalogoBienRepository.class);
        AmbienteService ambienteServ = mock(AmbienteService.class);
        UnidadEducativaRepository ueRepo = mock(UnidadEducativaRepository.class);
        UsuarioRepository usuarioRepo = mock(UsuarioRepository.class);

        when(ambienteServ.listarAmbientesVisiblesPorUnidad(eq(20))).thenReturn(List.of());

        bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue20 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
        ue20.setIdUe(20);
        ue20.setNombreColegio("U.E. Nueva Creacion");
        ue20.setCodigoSieAcademico("80739999");
        when(ueRepo.findById(eq(20))).thenReturn(java.util.Optional.of(ue20));

        LectorExcelService service = new LectorExcelServiceImpl(
                catalogoBienRepo, ambienteServ, ueRepo, usuarioRepo
        );

        byte[] bytes = service.generarPlantillaExcel(20);
        assertNotNull(bytes);

        try (Workbook wb = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet hoja0 = wb.getSheetAt(0);
            Sheet hoja1 = wb.getSheetAt(1);

            // Hoja 1 fila 3 col 4 tiene el aviso
            Row row3 = hoja1.getRow(3);
            assertEquals("(Sin ambientes registrados para esta U.E.)", row3.getCell(4).getStringCellValue());

            // En Hoja 0, las validaciones NO deben incluir la columna 6
            List<? extends DataValidation> validations = hoja0.getDataValidations();
            boolean hasCol6Validation = validations.stream()
                    .anyMatch(v -> {
                        for (var address : v.getRegions().getCellRangeAddresses()) {
                            if (address.getFirstColumn() == 6 && address.getLastColumn() == 6) return true;
                        }
                        return false;
                    });
            assertFalse(hasCol6Validation, "No debe aplicar DataValidation en columna 6 si no hay ambientes");
        }
    }

    @Test
    void testImportarExcelCon2Hojas_LeeEstrictamenteHoja1EIgnoraHoja2() throws Exception {
        byte[] excel2Hojas;
        try (Workbook wb = new XSSFWorkbook();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // Hoja 0: Datos reales a importar
            Sheet hoja0 = wb.createSheet("Plantilla_Migracion");
            Row h0 = hoja0.createRow(0);
            h0.createCell(0).setCellValue("CODIGO_SISPAM");
            h0.createCell(1).setCellValue("CODIGO_BERTHIN");
            h0.createCell(2).setCellValue("OTRO_CODIGO");
            h0.createCell(3).setCellValue("DESCRIPCION_ORIGINAL");
            h0.createCell(4).setCellValue("ESTADO_ORIGINAL");
            h0.createCell(5).setCellValue("DOTACION_ORIGINAL");
            h0.createCell(6).setCellValue("UBICACION_ORIGINAL");
            h0.createCell(7).setCellValue("OBSERVACIONES_EXCEL");

            Row r1 = hoja0.createRow(1);
            r1.createCell(0).setCellValue("SIS-101");
            r1.createCell(1).setCellValue("BER-201");
            r1.createCell(2).setCellValue("");
            r1.createCell(3).setCellValue("SILLA ESCOLAR METALICA");
            r1.createCell(4).setCellValue("BUENO");
            r1.createCell(5).setCellValue("GAMLP");
            r1.createCell(6).setCellValue("AULA 1");
            r1.createCell(7).setCellValue("EN BUEN ESTADO");

            Row r2 = hoja0.createRow(2);
            r2.createCell(0).setCellValue("SIS-102");
            r2.createCell(1).setCellValue("BER-202");
            r2.createCell(2).setCellValue("");
            r2.createCell(3).setCellValue("MESA DE COMPUTACION");
            r2.createCell(4).setCellValue("REGULAR");
            r2.createCell(5).setCellValue("GAMLP");
            r2.createCell(6).setCellValue("SALA COMPUTO");
            r2.createCell(7).setCellValue("DETALLE MENOR");

            // Hoja 1: Datos de referencia (debe ser completamente ignorada)
            Sheet hoja1 = wb.createSheet("Datos_Validos");
            Row banner = hoja1.createRow(0);
            banner.createCell(0).setCellValue("HOJA DE REFERENCIA");
            for (int i = 1; i <= 20; i++) {
                Row refRow = hoja1.createRow(i);
                refRow.createCell(0).setCellValue("43110-" + i);
                refRow.createCell(1).setCellValue("BIEN_REFERENCIA_IGNORADO_" + i);
            }

            // Hoja 2: Hoja extra (también ignorada)
            Sheet hoja2 = wb.createSheet("Notas_Borrador");
            hoja2.createRow(0).createCell(0).setCellValue("TEXTO_FANTASMA");
            hoja2.createRow(1).createCell(0).setCellValue("NO_DEBE_IMPORTARSE");

            wb.write(out);
            excel2Hojas = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "archivoExcel",
                "migracion_2_hojas.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                excel2Hojas
        );

        LoteHistoricoCreateDTO lote = lectorExcelService.procesarPlanillaExcel(
                file, 1, "Centro", "80730001", "Colegio Bolivar", "Mañana", "Dir", "123", LocalDateTime.now()
        );

        assertNotNull(lote);
        assertEquals(2, lote.getActivos().size(), "El parser debe procesar estricta y únicamente las 2 filas de la Hoja 1");
        assertEquals("SILLA ESCOLAR METALICA", lote.getActivos().get(0).getDescripcionOriginal());
        assertEquals("MESA DE COMPUTACION", lote.getActivos().get(1).getDescripcionOriginal());
        assertEquals("SIS-101", lote.getActivos().get(0).getCodigosAntiguos().get(0).getValorCodigo());
        assertEquals("SIS-102", lote.getActivos().get(1).getCodigosAntiguos().get(0).getValorCodigo());
    }
}

