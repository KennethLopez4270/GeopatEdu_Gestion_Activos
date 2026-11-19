package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;
import bo.gob.lapaz.geopatedu.inventario.service.SolicitudDotacionService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SolicitudDotacionController.class)
class SolicitudDotacionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SolicitudDotacionService solicitudDotacionService;

    @Test
    void testCrearSolicitudDotacion() throws Exception {
        SolicitudDotacionCreateDTO req = SolicitudDotacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(10)
                .descripcionPedido("50 Pupitres")
                .cantidad(50)
                .build();

        SolicitudDotacionDTO res = SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(5)
                .idUe(1)
                .cantidad(50)
                .estadoFlujo(1)
                .build();

        when(solicitudDotacionService.crearSolicitudDotacion(any(SolicitudDotacionCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/inventario/dotaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitudDotacion").value(5))
                .andExpect(jsonPath("$.cantidad").value(50));

        verify(solicitudDotacionService).crearSolicitudDotacion(any(SolicitudDotacionCreateDTO.class));
    }

    @Test
    void testDerivarAUbm() throws Exception {
        SolicitudDotacionDTO res = SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(5)
                .estadoFlujo(2)
                .usuarioDirEducacion(3)
                .build();

        when(solicitudDotacionService.derivarAUbm(eq(5), eq(3))).thenReturn(res);

        mockMvc.perform(patch("/api/inventario/dotaciones/5/derivar-ubm")
                        .param("usuarioDirEducacion", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(2));

        verify(solicitudDotacionService).derivarAUbm(5, 3);
    }

    @Test
    void testDictaminarPorUbm() throws Exception {
        SolicitudDotacionDTO res = SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(5)
                .estadoFlujo(3)
                .usuarioUbm(6)
                .build();

        when(solicitudDotacionService.dictaminarPorUbm(eq(5), eq(6), eq(true))).thenReturn(res);

        mockMvc.perform(patch("/api/inventario/dotaciones/5/dictaminar")
                        .param("usuarioUbm", "6")
                        .param("aprobado", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFlujo").value(3));

        verify(solicitudDotacionService).dictaminarPorUbm(5, 6, true);
    }

    @Test
    void testListarPorUnidadEducativa() throws Exception {
        SolicitudDotacionDTO res = SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(1)
                .idUe(10)
                .build();

        when(solicitudDotacionService.listarPorUnidadEducativa(10)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/inventario/dotaciones/unidad-educativa/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idUe").value(10));
    }

    @Test
    void testListarPorEstado() throws Exception {
        SolicitudDotacionDTO res = SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(1)
                .estadoFlujo(1)
                .build();

        when(solicitudDotacionService.listarPorEstado(1)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/inventario/dotaciones/estado/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].estadoFlujo").value(1));
    }

    @Test
    void testCrearDotacionOficioConJsonExactoDeInterfazCantidad50() throws Exception {
        String jsonPayload = """
            {
                "idUe": 1,
                "idCatalogo": 2,
                "cantidad": 50,
                "descripcionPedido": "Dotación planificada por DME para cobertura de déficit en el predio San Antonio.",
                "usuarioDirector": 3,
                "usuarioSolicitante": 3
            }
            """;

        SolicitudDotacionDTO res = SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(10)
                .idUe(1)
                .cantidad(50)
                .estadoFlujo(2)
                .build();

        when(solicitudDotacionService.crearDotacionOficio(any(SolicitudDotacionCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/inventario/dotaciones/oficio")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSolicitudDotacion").value(10))
                .andExpect(jsonPath("$.cantidad").value(50));

        verify(solicitudDotacionService).crearDotacionOficio(argThat(dto ->
                dto.getCantidad() != null && dto.getCantidad() == 50 &&
                dto.getIdUe() == 1 &&
                "Dotación planificada por DME para cobertura de déficit en el predio San Antonio.".equals(dto.getDescripcionPedido())
        ));
    }
}

