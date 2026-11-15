package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.CierreSelladoDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.DeclaracionJuradaService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeclaracionJuradaController.class)
class DeclaracionJuradaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private DeclaracionJuradaService declaracionJuradaService;

    @Test
    void testEmitirDeclaracionJurada() throws Exception {
        DeclaracionJuradaCreateDTO req = DeclaracionJuradaCreateDTO.builder()
                .idSieInfraestructura(1)
                .usuarioDirector(5)
                .tipoActa(1001)
                .documentoPdf("PDF original test bytes".getBytes())
                .build();

        DeclaracionJuradaDTO res = DeclaracionJuradaDTO.builder()
                .idDeclaracion(1)
                .codigoVerificacionUuid("uuid-12345")
                .totalActivosValidados(25)
                .estaSellado(false)
                .build();

        when(declaracionJuradaService.emitirDeclaracionJurada(any(DeclaracionJuradaCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/trazabilidad/declaraciones-juradas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idDeclaracion").value(1))
                .andExpect(jsonPath("$.codigoVerificacionUuid").value("uuid-12345"))
                .andExpect(jsonPath("$.estaSellado").value(false));

        verify(declaracionJuradaService).emitirDeclaracionJurada(any(DeclaracionJuradaCreateDTO.class));
    }

    @Test
    void testRegistrarDocumentoSellado() throws Exception {
        CierreSelladoDeclaracionDTO req = CierreSelladoDeclaracionDTO.builder()
                .usuarioEjecutor(5)
                .documentoSellado("PDF sellado bytes".getBytes())
                .build();

        DeclaracionJuradaDTO res = DeclaracionJuradaDTO.builder()
                .idDeclaracion(1)
                .codigoVerificacionUuid("uuid-12345")
                .estaSellado(true)
                .totalActivosValidados(25)
                .build();

        when(declaracionJuradaService.registrarDocumentoSellado(eq(1), any(CierreSelladoDeclaracionDTO.class))).thenReturn(res);

        mockMvc.perform(patch("/api/trazabilidad/declaraciones-juradas/1/sellar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idDeclaracion").value(1))
                .andExpect(jsonPath("$.estaSellado").value(true));

        verify(declaracionJuradaService).registrarDocumentoSellado(eq(1), any(CierreSelladoDeclaracionDTO.class));
    }

    @Test
    void testVerificarPorUuid() throws Exception {
        DeclaracionJuradaDTO res = DeclaracionJuradaDTO.builder()
                .idDeclaracion(1)
                .codigoVerificacionUuid("uuid-12345")
                .totalActivosValidados(25)
                .build();

        when(declaracionJuradaService.verificarPorUuid(eq("uuid-12345"))).thenReturn(res);

        mockMvc.perform(get("/api/trazabilidad/declaraciones-juradas/verificar/uuid-12345"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoVerificacionUuid").value("uuid-12345"))
                .andExpect(jsonPath("$.totalActivosValidados").value(25));
    }

    @Test
    void testListarPorInfraestructura() throws Exception {
        DeclaracionJuradaDTO res = DeclaracionJuradaDTO.builder()
                .idDeclaracion(1)
                .idSieInfraestructura(1)
                .build();

        when(declaracionJuradaService.listarPorInfraestructura(eq(1))).thenReturn(List.of(res));

        mockMvc.perform(get("/api/trazabilidad/declaraciones-juradas/edificio/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idDeclaracion").value(1));
    }

    @Test
    void testListarSelladasPorInfraestructura() throws Exception {
        DeclaracionJuradaDTO res = DeclaracionJuradaDTO.builder()
                .idDeclaracion(1)
                .idSieInfraestructura(1)
                .estaSellado(true)
                .build();

        when(declaracionJuradaService.listarSelladasPorInfraestructura(eq(1))).thenReturn(List.of(res));

        mockMvc.perform(get("/api/trazabilidad/declaraciones-juradas/edificio/1/selladas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idDeclaracion").value(1))
                .andExpect(jsonPath("$[0].estaSellado").value(true));
    }

    @Test
    void testObtenerPdfOriginal() throws Exception {
        byte[] pdfBytes = "%PDF-1.4 original".getBytes();
        when(declaracionJuradaService.obtenerPdfOriginal(eq(1))).thenReturn(pdfBytes);

        mockMvc.perform(get("/api/trazabilidad/declaraciones-juradas/1/pdf-original"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void testObtenerPdfSellado() throws Exception {
        byte[] pdfBytes = "%PDF-1.4 sellado".getBytes();
        when(declaracionJuradaService.obtenerPdfSellado(eq(1))).thenReturn(pdfBytes);

        mockMvc.perform(get("/api/trazabilidad/declaraciones-juradas/1/pdf-sellado"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void testSellarConArchivo() throws Exception {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
                "archivoSellado",
                "declaracion_sellada.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4 sellado firmado".getBytes()
        );

        DeclaracionJuradaDTO res = DeclaracionJuradaDTO.builder()
                .idDeclaracion(1)
                .codigoVerificacionUuid("uuid-12345")
                .estaSellado(true)
                .tieneDocumentoSellado(true)
                .build();

        when(declaracionJuradaService.registrarDocumentoSellado(eq(1), any(CierreSelladoDeclaracionDTO.class))).thenReturn(res);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/trazabilidad/declaraciones-juradas/1/sellar-archivo")
                        .file(file)
                        .param("usuarioEjecutor", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idDeclaracion").value(1))
                .andExpect(jsonPath("$.estaSellado").value(true));

        verify(declaracionJuradaService).registrarDocumentoSellado(eq(1), any(CierreSelladoDeclaracionDTO.class));
    }
}
