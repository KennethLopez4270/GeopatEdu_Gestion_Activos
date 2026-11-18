package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionGpsCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReasignacionMasivaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TraspasoCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.MovimientoTrazabilidadService;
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

@WebMvcTest(MovimientoTrazabilidadController.class)
class MovimientoTrazabilidadControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MovimientoTrazabilidadService movimientoTrazabilidadService;

    @MockitoBean
    private bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService generadorPdfService;

    @MockitoBean
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

    @MockitoBean
    private bo.gob.lapaz.geopatedu.seguridad.service.JwtService jwtService;

    @Test
    void testRegistrarInspeccionInSitu() throws Exception {
        InspeccionGpsCreateDTO req = InspeccionGpsCreateDTO.builder()
                .idActivo(1)
                .usuarioInspector(2)
                .latitud(-16.500)
                .longitud(-68.132)
                .nuevoEstadoFisico(701)
                .build();

        HistorialMovimientoDTO res = HistorialMovimientoDTO.builder()
                .idMovimiento(10)
                .idActivo(1)
                .tipoMovimiento(8)
                .build();

        when(movimientoTrazabilidadService.registrarInspeccionInSitu(any(InspeccionGpsCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/trazabilidad/movimientos/inspeccion-gps")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idMovimiento").value(10))
                .andExpect(jsonPath("$.tipoMovimiento").value(8));
    }

    @Test
    void testSolicitarTrasladoAmbiente() throws Exception {
        TrasladoAmbienteCreateDTO req = TrasladoAmbienteCreateDTO.builder()
                .idActivo(1)
                .idAmbienteDestino(3)
                .usuarioSolicitante(10)
                .esDirectorCustodio(true)
                .build();

        HistorialMovimientoDTO res = HistorialMovimientoDTO.builder()
                .idMovimiento(11)
                .idActivo(1)
                .tipoMovimiento(2)
                .estadoMovimiento(4)
                .build();

        when(movimientoTrazabilidadService.solicitarTrasladoAmbiente(any(TrasladoAmbienteCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/trazabilidad/movimientos/traslado-ambiente")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idMovimiento").value(11));
    }

    @Test
    void testIniciarTraspasoCustodia() throws Exception {
        TraspasoCustodiaCreateDTO req = TraspasoCustodiaCreateDTO.builder()
                .idsActivos(List.of(1, 2))
                .usuarioEmisor(10)
                .usuarioReceptor(12)
                .build();

        HistorialMovimientoDTO res1 = HistorialMovimientoDTO.builder().idMovimiento(1).build();

        when(movimientoTrazabilidadService.iniciarTraspasoCustodia(any(TraspasoCustodiaCreateDTO.class)))
                .thenReturn(List.of(res1));

        mockMvc.perform(post("/api/trazabilidad/movimientos/traspaso-custodia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].idMovimiento").value(1));
    }

    @Test
    void testEjecutarReasignacionMasivaUbm() throws Exception {
        ReasignacionMasivaUbmDTO req = ReasignacionMasivaUbmDTO.builder()
                .idSieInfraestructura(1)
                .usuarioAnterior(10)
                .nuevoUsuarioCustodio(15)
                .usuarioAutorizadorUbm(2)
                .nroResolucionRespaldo("RES-2026-001")
                .build();

        when(movimientoTrazabilidadService.ejecutarReasignacionMasivaUbm(any(ReasignacionMasivaUbmDTO.class)))
                .thenReturn(15);

        mockMvc.perform(post("/api/trazabilidad/movimientos/reasignacion-masiva")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").value(15));
    }

    @Test
    void testSolicitarBajaActivo() throws Exception {
        SolicitudBajaCreateDTO req = SolicitudBajaCreateDTO.builder()
                .idActivo(1)
                .usuarioEmisor(10)
                .esDirectorCustodio(true)
                .observaciones("Destrucción total")
                .archivoFotografia(new byte[]{1, 2})
                .build();

        HistorialMovimientoDTO res = HistorialMovimientoDTO.builder()
                .idMovimiento(20)
                .tipoMovimiento(6)
                .build();

        when(movimientoTrazabilidadService.solicitarBajaActivo(any(SolicitudBajaCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/trazabilidad/movimientos/solicitud-baja")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idMovimiento").value(20));
    }

    @Test
    void testProcesarAutorizacionMovimiento() throws Exception {
        ResolucionMovimientoDTO req = ResolucionMovimientoDTO.builder()
                .usuarioAutorizador(2)
                .aprobado(true)
                .build();

        HistorialMovimientoDTO res = HistorialMovimientoDTO.builder()
                .idMovimiento(10)
                .estadoMovimiento(4)
                .build();

        when(movimientoTrazabilidadService.procesarAutorizacionMovimiento(eq(10), any(ResolucionMovimientoDTO.class)))
                .thenReturn(res);

        mockMvc.perform(patch("/api/trazabilidad/movimientos/10/autorizar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoMovimiento").value(4));
    }

    @Test
    void testObtenerLineaTiempoActivo() throws Exception {
        HistorialMovimientoDTO res = HistorialMovimientoDTO.builder()
                .idMovimiento(1)
                .idActivo(5)
                .codigoPatrimonial("PAT-005")
                .build();

        when(movimientoTrazabilidadService.obtenerLineaTiempoActivo(5)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/trazabilidad/movimientos/activo/5/historial"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoPatrimonial").value("PAT-005"));
    }

    @Test
    void testObtenerDocumentoSelladoMovimiento() throws Exception {
        byte[] pdfBytes = "%PDF-1.4 sellado movimiento".getBytes();
        when(movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(10)).thenReturn(pdfBytes);

        mockMvc.perform(get("/api/trazabilidad/movimientos/10/documento-sellado"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void testGenerarActaPdfBorrador() throws Exception {
        bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento mov = new bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento();
        mov.setIdMovimiento(10);
        byte[] pdfBytes = "%PDF-1.4 acta borrador".getBytes();

        when(historialMovimientoRepository.findById(10)).thenReturn(java.util.Optional.of(mov));
        when(generadorPdfService.generarPdfActaMovimiento(mov)).thenReturn(pdfBytes);

        mockMvc.perform(get("/api/trazabilidad/movimientos/10/acta-pdf-borrador"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdfBytes));
    }

    @Test
    void testAutorizarConArchivo() throws Exception {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
                "archivoSellado",
                "resolucion_sellada.pdf",
                MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4 resolucion sellada".getBytes()
        );

        HistorialMovimientoDTO res = HistorialMovimientoDTO.builder()
                .idMovimiento(10)
                .estadoMovimiento(4)
                .estaSellado(true)
                .tieneDocumentoSellado(true)
                .build();

        when(movimientoTrazabilidadService.procesarAutorizacionMovimiento(eq(10), any(ResolucionMovimientoDTO.class))).thenReturn(res);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/trazabilidad/movimientos/10/autorizar-con-archivo")
                        .file(file)
                        .param("usuarioAutorizador", "1")
                        .param("aprobado", "true")
                        .param("nuevoEstadoMovimiento", "4")
                        .param("nroResolucionRespaldo", "RES-UBM-2026-001")
                        .param("observaciones", "Aprobado formalmente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idMovimiento").value(10))
                .andExpect(jsonPath("$.estadoMovimiento").value(4));

        verify(movimientoTrazabilidadService).procesarAutorizacionMovimiento(eq(10), any(ResolucionMovimientoDTO.class));
    }
}

