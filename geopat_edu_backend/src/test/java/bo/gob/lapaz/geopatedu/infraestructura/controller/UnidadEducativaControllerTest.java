package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.UnidadEducativaService;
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

@WebMvcTest(UnidadEducativaController.class)
class UnidadEducativaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private UnidadEducativaService unidadEducativaService;

    @Test
    void testRegistrar() throws Exception {
        UnidadEducativaCreateDTO createDTO = UnidadEducativaCreateDTO.builder()
                .idSieInfraestructura(1)
                .nombreColegio("Colegio Nacional Simón Bolívar")
                .codigoSieAcademico("80730001")
                .turno(101)
                .nivelEducativo(201)
                .cantidadEstudiantes(450)
                .usuarioCreacion(1)
                .build();

        UnidadEducativaDTO responseDTO = UnidadEducativaDTO.builder()
                .idUe(1)
                .idSieInfraestructura(1)
                .nombreColegio("Colegio Nacional Simón Bolívar")
                .codigoSieAcademico("80730001")
                .cantidadEstudiantes(450)
                .build();

        when(unidadEducativaService.registrarUnidadEducativa(any(UnidadEducativaCreateDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/infraestructura/unidades-educativas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idUe").value(1))
                .andExpect(jsonPath("$.codigoSieAcademico").value("80730001"));

        verify(unidadEducativaService).registrarUnidadEducativa(any(UnidadEducativaCreateDTO.class));
    }

    @Test
    void testListarTodas() throws Exception {
        UnidadEducativaDTO dto = UnidadEducativaDTO.builder()
                .idUe(1)
                .nombreColegio("Colegio Bolivar")
                .build();

        when(unidadEducativaService.listarTodasActivas()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/unidades-educativas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreColegio").value("Colegio Bolivar"));
    }

    @Test
    void testListarPorEdificio() throws Exception {
        UnidadEducativaDTO dto = UnidadEducativaDTO.builder()
                .idUe(2)
                .nombreColegio("Colegio Murillo")
                .build();

        when(unidadEducativaService.listarPorInfraestructura(1)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/unidades-educativas/edificio/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreColegio").value("Colegio Murillo"));
    }

    @Test
    void testActualizarMatricula() throws Exception {
        UnidadEducativaDTO dto = UnidadEducativaDTO.builder()
                .idUe(1)
                .cantidadEstudiantes(520)
                .build();

        when(unidadEducativaService.actualizarMatricula(eq(1), eq(520), eq(1))).thenReturn(dto);

        mockMvc.perform(patch("/api/infraestructura/unidades-educativas/1/matricula")
                        .param("cantidadEstudiantes", "520")
                        .param("usuarioModificacion", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cantidadEstudiantes").value(520));

        verify(unidadEducativaService).actualizarMatricula(1, 520, 1);
    }
}

