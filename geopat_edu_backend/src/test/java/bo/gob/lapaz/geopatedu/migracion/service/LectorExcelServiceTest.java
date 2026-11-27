package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.migracion.dto.CodigoAntiguoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LectorExcelServiceTest {

    private LectorExcelService lectorExcelService;

    @BeforeEach
    void setUp() {
        lectorExcelService = new LectorExcelServiceImpl();
    }

    @Test
    void testGenerarYProcesarPlantillaExcel() {
        // 1. Generar la plantilla oficial en memoria
        byte[] plantillaBytes = lectorExcelService.generarPlantillaExcelVacia();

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
}

