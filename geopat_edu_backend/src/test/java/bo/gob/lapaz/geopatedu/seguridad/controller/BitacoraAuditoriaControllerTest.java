package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.common.config.GlobalExceptionHandler;
import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BitacoraAuditoriaController.class)
@Import(GlobalExceptionHandler.class)
class BitacoraAuditoriaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BitacoraAuditoriaService bitacoraAuditoriaService;

    @Test
    void testListarTodo() throws Exception {
        BitacoraDTO dto = BitacoraDTO.builder()
                .idLog(1)
                .idUsuario(10)
                .accionRealizada("INICIO_SESION")
                .ipOrigen("192.168.1.1")
                .fechaHora(LocalDateTime.now())
                .build();

        when(bitacoraAuditoriaService.listarTodo()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/seguridad/bitacora"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idLog").value(1))
                .andExpect(jsonPath("$[0].accionRealizada").value("INICIO_SESION"));
    }

    @Test
    void testListarPorUsuario() throws Exception {
        BitacoraDTO dto = BitacoraDTO.builder()
                .idLog(1)
                .idUsuario(10)
                .accionRealizada("INICIO_SESION")
                .ipOrigen("192.168.1.1")
                .fechaHora(LocalDateTime.now())
                .build();

        when(bitacoraAuditoriaService.listarPorUsuario(10)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/seguridad/bitacora/usuario/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idUsuario").value(10));
    }

    @Test
    void testBuscarPorUuid() throws Exception {
        BitacoraDTO dto = BitacoraDTO.builder()
                .idLog(1)
                .idUsuario(10)
                .accionRealizada("REGISTRO_ACTIVO")
                .codigoUuidRespaldo("uuid-xyz")
                .fechaHora(LocalDateTime.now())
                .build();

        when(bitacoraAuditoriaService.buscarPorUuid("uuid-xyz")).thenReturn(dto);

        mockMvc.perform(get("/api/seguridad/bitacora/uuid/uuid-xyz"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoUuidRespaldo").value("uuid-xyz"))
                .andExpect(jsonPath("$.accionRealizada").value("REGISTRO_ACTIVO"));
    }

    @Test
    void testBitacora_RechazaNoUbmCon403() throws Exception {
        mockMvc.perform(get("/api/seguridad/bitacora")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 4))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/seguridad/bitacora/usuario/10")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 3))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(get("/api/seguridad/bitacora/uuid/uuid-xyz")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 5))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void testListarTodo_ConRangoFechas_EnviaParametrosAlServicio() throws Exception {
        BitacoraDTO dto = BitacoraDTO.builder()
                .idLog(412)
                .idUsuario(1)
                .accionRealizada("CREACION_ACTIVO")
                .ipOrigen("127.0.0.1")
                .fechaHora(LocalDateTime.of(2026, 11, 15, 10, 30))
                .build();

        java.time.LocalDate desde = java.time.LocalDate.of(2026, 11, 1);
        java.time.LocalDate hasta = java.time.LocalDate.of(2026, 11, 30);
        when(bitacoraAuditoriaService.listarTodo(desde, hasta)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/auditoria/logs")
                        .param("fechaDesde", "2026-11-01")
                        .param("fechaHasta", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idLog").value(412));
    }

    @Test
    void testListarTodo_RangoFechasInvertido_Responde400() throws Exception {
        java.time.LocalDate desde = java.time.LocalDate.of(2026, 12, 1);
        java.time.LocalDate hasta = java.time.LocalDate.of(2026, 11, 1);
        when(bitacoraAuditoriaService.listarTodo(desde, hasta))
                .thenThrow(new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final."));

        mockMvc.perform(get("/api/auditoria/logs")
                        .param("fechaDesde", "2026-12-01")
                        .param("fechaHasta", "2026-11-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value("La fecha inicial no puede ser posterior a la fecha final."));
    }
}

