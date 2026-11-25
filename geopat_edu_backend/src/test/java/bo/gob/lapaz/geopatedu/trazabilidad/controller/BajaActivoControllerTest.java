package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.MovimientoTrazabilidadService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BajaActivoController.class)
class BajaActivoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovimientoTrazabilidadService movimientoTrazabilidadService;

    @MockitoBean
    private HistorialMovimientoRepository historialMovimientoRepository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @DisplayName("Paso 1 Multipart: Reportar daño con expediente PDF multipart retorna 201 Created")
    void testReportarDanoMultipart() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
                "archivoExpedientePdf",
                "informe.pdf",
                "application/pdf",
                "%PDF-1.4 Mock Dossier Scanned Content".getBytes(StandardCharsets.UTF_8)
        );

        HistorialMovimientoDTO dtoRespuesta = HistorialMovimientoDTO.builder()
                .idMovimiento(10)
                .idActivo(5)
                .tieneExpedientePdf(true)
                .expedienteNombreArchivo("informe.pdf")
                .expedienteTamanoBytes(37L)
                .build();

        when(movimientoTrazabilidadService.reportarDanoActivo(any())).thenReturn(dtoRespuesta);

        mockMvc.perform(multipart("/api/trazabilidad/danos/reportar")
                        .file(pdfFile)
                        .param("idActivo", "5")
                        .param("usuarioReporto", "6")
                        .param("nuevoEstadoFisico", "4")
                        .param("esOperativo", "false")
                        .param("observacion", "Fractura total de estructura")
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idMovimiento").value(10))
                .andExpect(jsonPath("$.tieneExpedientePdf").value(true))
                .andExpect(jsonPath("$.expedienteNombreArchivo").value("informe.pdf"));
    }

    @Test
    @DisplayName("Paso 2 Multipart: Visto bueno directivo con archivo PDF de reemplazo")
    void testVistoBuenoDirectorMultipart() throws Exception {
        MockMultipartFile pdfFile = new MockMultipartFile(
                "archivoExpedientePdf",
                "expediente_reemplazado.pdf",
                "application/pdf",
                "%PDF-1.4 Nuevo contenido".getBytes(StandardCharsets.UTF_8)
        );

        HistorialMovimientoDTO dtoRespuesta = HistorialMovimientoDTO.builder()
                .idMovimiento(10)
                .estadoMovimiento(3)
                .tieneExpedientePdf(true)
                .expedienteNombreArchivo("expediente_reemplazado.pdf")
                .build();

        when(movimientoTrazabilidadService.procesarVistoBuenoDirector(eq(10), any())).thenReturn(dtoRespuesta);

        mockMvc.perform(multipart("/api/trazabilidad/bajas/10/visto-bueno-director")
                        .file(pdfFile)
                        .param("idUsuarioDirector", "4")
                        .param("accion", "SOLICITAR_BAJA_UBM")
                        .param("observacionesDirectivas", "Se adjunta nuevo informe técnico firmado")
                        .with(request -> {
                            request.setMethod("PATCH");
                            return request;
                        })
                        .contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idMovimiento").value(10))
                .andExpect(jsonPath("$.tieneExpedientePdf").value(true));
    }

    @Test
    @DisplayName("Descargar expediente PDF exitoso retorna 200 con MediaType application/pdf")
    void testDescargarExpedientePdfExitoso() throws Exception {
        byte[] pdfBytes = "%PDF-1.4 Contenido Descargado".getBytes(StandardCharsets.UTF_8);

        when(movimientoTrazabilidadService.obtenerNombreExpedientePdf(eq(10))).thenReturn("resolucion_tecnica.pdf");
        when(movimientoTrazabilidadService.descargarExpedientePdf(eq(10), eq(4))).thenReturn(pdfBytes);

        mockMvc.perform(get("/api/trazabilidad/bajas/10/expediente-pdf")
                        .param("idUsuario", "4"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"resolucion_tecnica.pdf\""))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    @DisplayName("Descargar expediente PDF sin permiso retorna 403 Forbidden")
    void testDescargarExpedientePdfSinPermisoRetorna403() throws Exception {
        when(movimientoTrazabilidadService.descargarExpedientePdf(eq(10), eq(99)))
                .thenThrow(new SecurityException("Acceso denegado: No tiene autorización"));

        mockMvc.perform(get("/api/trazabilidad/bajas/10/expediente-pdf")
                        .param("idUsuario", "99"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Acceso denegado: No tiene autorización"));
    }

    @Test
    @DisplayName("Descargar expediente PDF inexistente retorna 404 Not Found")
    void testDescargarExpedientePdfInexistenteRetorna404() throws Exception {
        when(movimientoTrazabilidadService.descargarExpedientePdf(eq(10), eq(1)))
                .thenThrow(new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND,
                        "El trámite no cuenta con expediente PDF escaneado adjunto"));

        mockMvc.perform(get("/api/trazabilidad/bajas/10/expediente-pdf")
                        .param("idUsuario", "1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.mensaje").value("El trámite no cuenta con expediente PDF escaneado adjunto"));
    }
}
