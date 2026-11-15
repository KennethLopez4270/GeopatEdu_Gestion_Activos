package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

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
}

