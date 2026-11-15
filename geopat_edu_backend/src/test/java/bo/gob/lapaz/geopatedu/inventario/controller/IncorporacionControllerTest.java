package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.inventario.dto.DetalleIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.service.IncorporacionService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(IncorporacionController.class)
class IncorporacionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private IncorporacionService incorporacionService;

    @Test
    void testCrearSolicitudIncorporacion() throws Exception {
        DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                .idAmbiente(1)
                .nombreBien("Mesa")
                .estadoFisico(701)
                .descripcionCaracteristicas("Mesa de roble")
                .costoAdquisicion(BigDecimal.valueOf(800))
                .fotoEvidencia(new byte[]{1, 2})
                .build();

        SolicitudIncorporacionCreateDTO req = SolicitudIncorporacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(10)
                .origenIncorporacion(602)
                .documentoActa(new byte[]{3, 4})
                .detalles(List.of(det))
                .build();

        SolicitudIncorporacionDTO res = SolicitudIncorporacionDTO.builder()
                .idSolicitudInc(10)
                .idUe(1)
                .estadoTramite(1)
                .build();

        when(incorporacionService.crearSolicitudIncorporacion(any(SolicitudIncorporacionCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/inventario/incorporaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitudInc").value(10))
                .andExpect(jsonPath("$.estadoTramite").value(1));

        verify(incorporacionService).crearSolicitudIncorporacion(any(SolicitudIncorporacionCreateDTO.class));
    }

    @Test
    void testEvaluarSolicitudUbm() throws Exception {
        EvaluacionIncorporacionDTO req = EvaluacionIncorporacionDTO.builder()
                .usuarioEvaluadorUbm(3)
                .aprobado(true)
                .observacion("Conforme")
                .build();

        SolicitudIncorporacionDTO res = SolicitudIncorporacionDTO.builder()
                .idSolicitudInc(10)
                .estadoTramite(2)
                .build();

        when(incorporacionService.evaluarSolicitudUbm(eq(10), any(EvaluacionIncorporacionDTO.class))).thenReturn(res);

        mockMvc.perform(put("/api/inventario/incorporaciones/10/evaluar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoTramite").value(2));

        verify(incorporacionService).evaluarSolicitudUbm(eq(10), any(EvaluacionIncorporacionDTO.class));
    }

    @Test
    void testListarPorEstado() throws Exception {
        SolicitudIncorporacionDTO res = SolicitudIncorporacionDTO.builder()
                .idSolicitudInc(1)
                .estadoTramite(1)
                .build();

        when(incorporacionService.listarPorEstado(1)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/inventario/incorporaciones/estado/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSolicitudInc").value(1));
    }

    @Test
    void testListarPorUnidadEducativa() throws Exception {
        SolicitudIncorporacionDTO res = SolicitudIncorporacionDTO.builder()
                .idSolicitudInc(1)
                .idUe(5)
                .build();

        when(incorporacionService.listarPorUnidadEducativa(5)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/inventario/incorporaciones/unidad-educativa/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idUe").value(5));
    }
}

