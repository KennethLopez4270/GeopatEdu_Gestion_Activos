package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(NotificacionController.class)
class NotificacionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NotificacionService notificacionService;

    @Test
    void testObtenerAlertasPorUsuario() throws Exception {
        NotificacionDTO dto = NotificacionDTO.builder()
                .idNotificacion(1)
                .usuarioDestino(10)
                .rolDestino(2)
                .tipoNotificacion(1)
                .tituloAlerta("Alerta Test")
                .mensajeAlerta("Mensaje de prueba")
                .leido(false)
                .fechaEmision(LocalDateTime.now())
                .build();

        when(notificacionService.obtenerAlertasPorUsuario(10, 2)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/parametros/notificaciones/usuario/10/rol/2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idNotificacion").value(1))
                .andExpect(jsonPath("$[0].usuarioDestino").value(10))
                .andExpect(jsonPath("$[0].rolDestino").value(2))
                .andExpect(jsonPath("$[0].tituloAlerta").value("Alerta Test"))
                .andExpect(jsonPath("$[0].mensajeAlerta").value("Mensaje de prueba"));
    }

    @Test
    void testMarcarComoLeida() throws Exception {
        mockMvc.perform(patch("/api/parametros/notificaciones/1/leer"))
                .andExpect(status().isOk());

        verify(notificacionService).marcarComoLeida(1);
    }

    @Test
    void testObtenerMisAlertasConIdentidadJwt() throws Exception {
        NotificacionDTO dto = NotificacionDTO.builder()
                .idNotificacion(55)
                .usuarioDestino(15)
                .rolDestino(4)
                .tituloAlerta("Alerta Propia")
                .mensajeAlerta("Contenido propio")
                .leido(false)
                .fechaEmision(LocalDateTime.now())
                .build();

        when(notificacionService.obtenerAlertasPorUsuario(15, 4)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/parametros/notificaciones/mias")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 15)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idNotificacion").value(55))
                .andExpect(jsonPath("$[0].tituloAlerta").value("Alerta Propia"));

        verify(notificacionService).obtenerAlertasPorUsuario(15, 4);
    }

    @Test
    void testContarMisNoLeidasConIdentidadJwt() throws Exception {
        when(notificacionService.contarNoLeidas(15, 4)).thenReturn(9L);

        mockMvc.perform(get("/api/parametros/notificaciones/mias/no-leidas/count")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 15)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noLeidas").value(9));

        verify(notificacionService).contarNoLeidas(15, 4);
    }

    @Test
    void testMarcarTodasComoLeidasConIdentidadJwt() throws Exception {
        when(notificacionService.marcarTodasComoLeidas(15, 4)).thenReturn(4);

        mockMvc.perform(patch("/api/parametros/notificaciones/leer-todas")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 15)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 4))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marcadas").value(4));

        verify(notificacionService).marcarTodasComoLeidas(15, 4);
    }

    @Test
    void testObtenerAlertasPorUsuario_RechazaIdorCon403() throws Exception {
        mockMvc.perform(get("/api/parametros/notificaciones/usuario/1/rol/1")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 60)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 6))
                .andExpect(status().isForbidden());

        verify(notificacionService, never()).obtenerAlertasPorUsuario(1, 1);
    }

    @Test
    void testMarcarComoLeida_ConIdentidadJwt_RechazaIdorCon403() throws Exception {
        doThrow(new SecurityException("No autorizado"))
                .when(notificacionService).marcarComoLeida(99, 60, 6);

        mockMvc.perform(patch("/api/parametros/notificaciones/99/leer")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 60)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 6))
                .andExpect(status().isForbidden());

        verify(notificacionService).marcarComoLeida(99, 60, 6);
    }

    @Test
    void testMarcarComoLeida_ConIdentidadJwt_DelegaConOperadorYRol() throws Exception {
        mockMvc.perform(patch("/api/parametros/notificaciones/10/leer")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 5)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 4))
                .andExpect(status().isOk());

        verify(notificacionService).marcarComoLeida(10, 5, 4);
    }
}

