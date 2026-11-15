package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.infraestructura.dto.DistritoMunicipalDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SubalcaldiaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SieInfraestructuraController.class)
class SieInfraestructuraControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private SieInfraestructuraService sieInfraestructuraService;

    @MockitoBean
    private bo.gob.lapaz.geopatedu.infraestructura.service.AmbienteService ambienteService;

    @Test
    void testListarSubalcaldias() throws Exception {
        SubalcaldiaDTO dto = SubalcaldiaDTO.builder()
                .idSubalcaldia(1)
                .nombreSubalcaldia("Cotahuma")
                .build();

        when(sieInfraestructuraService.listarSubalcaldias()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/edificios/subalcaldias"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idSubalcaldia").value(1))
                .andExpect(jsonPath("$[0].nombreSubalcaldia").value("Cotahuma"));
    }

    @Test
    void testListarDistritos() throws Exception {
        DistritoMunicipalDTO dto = DistritoMunicipalDTO.builder()
                .idDistrito(1)
                .numeroDistrito(3)
                .idSubalcaldia(1)
                .nombreSubalcaldia("Cotahuma")
                .build();

        when(sieInfraestructuraService.listarDistritosPorSubalcaldia(1)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/edificios/subalcaldias/1/distritos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numeroDistrito").value(3))
                .andExpect(jsonPath("$[0].nombreSubalcaldia").value("Cotahuma"));
    }

    @Test
    void testRegistrarInfraestructura() throws Exception {
        SieInfraestructuraCreateDTO createDTO = SieInfraestructuraCreateDTO.builder()
                .codigoSieInfraestructura("SIE-INF-001")
                .nombreEdificio("Edificio Escolar Central")
                .areaPoligonoGps("POLYGON((-68.133 -16.501, -68.131 -16.501, -68.131 -16.499, -68.133 -16.499, -68.133 -16.501))")
                .idDistrito(1)
                .usuarioCreacion(1)
                .build();

        SieInfraestructuraDTO responseDTO = SieInfraestructuraDTO.builder()
                .idSieInfraestructura(10)
                .codigoSieInfraestructura("SIE-INF-001")
                .nombreEdificio("Edificio Escolar Central")
                .areaPoligonoGps(createDTO.getAreaPoligonoGps())
                .idDistrito(1)
                .numeroDistrito(3)
                .nombreSubalcaldia("Cotahuma")
                .matriculaMaximaTurno(0)
                .marcaBaja(false)
                .build();

        when(sieInfraestructuraService.registrarInfraestructura(any(SieInfraestructuraCreateDTO.class))).thenReturn(responseDTO);

        mockMvc.perform(post("/api/infraestructura/edificios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createDTO)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idSieInfraestructura").value(10))
                .andExpect(jsonPath("$.codigoSieInfraestructura").value("SIE-INF-001"));

        verify(sieInfraestructuraService).registrarInfraestructura(any(SieInfraestructuraCreateDTO.class));
    }

    @Test
    void testListar() throws Exception {
        SieInfraestructuraDTO dto = SieInfraestructuraDTO.builder()
                .idSieInfraestructura(1)
                .codigoSieInfraestructura("SIE-001")
                .nombreEdificio("Colegio A")
                .matriculaMaximaTurno(450)
                .build();

        when(sieInfraestructuraService.listarInfraestructurasActivas()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/infraestructura/edificios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].matriculaMaximaTurno").value(450));
    }

    @Test
    void testValidarGeocerca() throws Exception {
        ValidacionGpsRequestDTO req = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(1)
                .latitud(-16.5000)
                .longitud(-68.1320)
                .build();

        ValidacionGpsResponseDTO res = ValidacionGpsResponseDTO.builder()
                .idSieInfraestructura(1)
                .codigoSieInfraestructura("SIE-001")
                .dentroDelPerimetro(true)
                .mensaje("Ubicación verificada dentro del perímetro escolar")
                .build();

        when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/infraestructura/edificios/validar-geofencing")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dentroDelPerimetro").value(true))
                .andExpect(jsonPath("$.codigoSieInfraestructura").value("SIE-001"));
    }
}

