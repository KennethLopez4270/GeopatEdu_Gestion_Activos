package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.service.ConceptoService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConceptoController.class)
class ConceptoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConceptoService conceptoService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void testObtenerPorGrupo() throws Exception {
        ConceptoDTO dto = ConceptoDTO.builder()
                .conceptoId(1)
                .grupoId(10)
                .codigo(1)
                .descripcion("Bueno")
                .build();

        when(conceptoService.obtenerPorGrupo(10)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/parametros/conceptos/grupo/10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].conceptoId").value(1))
                .andExpect(jsonPath("$[0].grupoId").value(10))
                .andExpect(jsonPath("$[0].codigo").value(1))
                .andExpect(jsonPath("$[0].descripcion").value("Bueno"));
    }
}

