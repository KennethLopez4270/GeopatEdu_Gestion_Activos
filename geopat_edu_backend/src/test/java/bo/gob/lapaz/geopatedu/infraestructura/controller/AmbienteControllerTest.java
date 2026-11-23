package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.AmbienteService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AmbienteController.class)
class AmbienteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AmbienteService ambienteService;

    @Test
    void testRegistrar() throws Exception {
        AmbienteCreateDTO createDTO = AmbienteCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula 101 - Primaria")
                .tipoUso(301)
                .categoriaEspacio(401)
                .nivelEscolar(201)
                .capacidadAlumnos(35)
                .usuarioCreacion(1)
                .build();

        AmbienteDTO responseDTO = AmbienteDTO.builder()
                .idAmbiente(15)
                .idSieInfraestructura(1)
                .nombreAmbiente("Aula 101 - Primaria")
                .capacidadAlumnos(35)
                .build();

        when(ambienteService.registrarAmbiente(any(AmbienteCreateDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/infraestructura/ambientes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idAmbiente").value(15))
                .andExpect(jsonPath("$.nombreAmbiente").value("Aula 101 - Primaria"));

        verify(ambienteService).registrarAmbiente(any(AmbienteCreateDTO.class));
    }

    @Test
    void testListarPorEdificio() throws Exception {
        AmbienteDTO dto = AmbienteDTO.builder()
                .idAmbiente(15)
                .nombreAmbiente("Laboratorio Física")
                .build();

        when(ambienteService.listarPorInfraestructura(1)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/ambientes/edificio/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreAmbiente").value("Laboratorio Física"));
    }

    @Test
    void testListarPorEdificioYNivel() throws Exception {
        AmbienteDTO dto = AmbienteDTO.builder()
                .idAmbiente(16)
                .nombreAmbiente("Aula Primaria A")
                .nivelEscolar(201)
                .build();

        when(ambienteService.listarPorInfraestructuraYNivel(1, 201)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/ambientes/edificio/1/nivel/201"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreAmbiente").value("Aula Primaria A"))
                .andExpect(jsonPath("$[0].nivelEscolar").value(201));
    }

    @Test
    void testDarBajaLogica() throws Exception {
        mockMvc.perform(patch("/api/infraestructura/ambientes/15/baja")
                        .param("usuarioModificacion", "1"))
                .andExpect(status().isNoContent());

        verify(ambienteService).darBajaLogicaAmbiente(eq(15), eq(1));
    }

    @Test
    void testListarTodos() throws Exception {
        AmbienteDTO dto = AmbienteDTO.builder()
                .idAmbiente(1)
                .nombreAmbiente("Aula General")
                .build();

        when(ambienteService.listarTodos()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/ambientes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreAmbiente").value("Aula General"));
    }

    @Test
    void testListarPorUnidadEducativa() throws Exception {
        AmbienteDTO dto = AmbienteDTO.builder()
                .idAmbiente(1)
                .nombreAmbiente("Dirección Mañana")
                .idUe(1)
                .build();

        when(ambienteService.listarAmbientesVisiblesPorUnidad(1)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/ambientes/unidad-educativa/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreAmbiente").value("Dirección Mañana"));
    }

    @Test
    void testListarVisiblesPorUnidadEducativa() throws Exception {
        AmbienteDTO dto = AmbienteDTO.builder()
                .idAmbiente(1)
                .nombreAmbiente("Dirección")
                .idUe(1)
                .nombreUnidadEducativa("U.E. Copacabana")
                .tipoUso(1)
                .build();

        when(ambienteService.listarAmbientesVisiblesPorUnidadEducativa(1, 1)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/ambientes/edificio/1/unidad-educativa/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idAmbiente").value(1))
                .andExpect(jsonPath("$[0].idUe").value(1))
                .andExpect(jsonPath("$[0].nombreUnidadEducativa").value("U.E. Copacabana"));
    }

    @Test
    void testActualizarAmbiente() throws Exception {
        bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO updateDTO =
                bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO.builder()
                        .nombreAmbiente("Aula 101 Actualizada")
                        .tipoUso(1)
                        .idUe(1)
                        .categoriaEspacio(1)
                        .nivelEscolar(3)
                        .capacidadAlumnos(40)
                        .usuarioModificacion(3)
                        .build();

        AmbienteDTO responseDTO = AmbienteDTO.builder()
                .idAmbiente(1)
                .nombreAmbiente("Aula 101 Actualizada")
                .tipoUso(1)
                .idUe(1)
                .capacidadAlumnos(40)
                .build();

        when(ambienteService.actualizarAmbiente(eq(1), any(bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO.class)))
                .thenReturn(responseDTO);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/infraestructura/ambientes/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idAmbiente").value(1))
                .andExpect(jsonPath("$.nombreAmbiente").value("Aula 101 Actualizada"))
                .andExpect(jsonPath("$.capacidadAlumnos").value(40));

        verify(ambienteService).actualizarAmbiente(eq(1), any(bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO.class));
    }
}

