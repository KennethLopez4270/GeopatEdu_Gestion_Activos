package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.common.config.GlobalExceptionHandler;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDemostracionDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.UsuarioService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(UsuarioAccesoDemostracionController.class)
@Import(GlobalExceptionHandler.class)
@TestPropertySource(properties = "geopatedu.demo.listado-usuarios-login=true")
class UsuarioAccesoDemostracionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UsuarioService usuarioService;

    @Test
    void testEndpointConPropiedadRespondeListaSinHash() throws Exception {
        UsuarioDemostracionDTO u1 = UsuarioDemostracionDTO.builder()
                .idUsuario(1)
                .rol(1)
                .nombres("Gonzalo")
                .apellidos("Alarcón Quiroga")
                .carnetIdentidad("1000001")
                .nombreColegio(null)
                .turno(null)
                .build();

        UsuarioDemostracionDTO u2 = UsuarioDemostracionDTO.builder()
                .idUsuario(4)
                .rol(4)
                .nombres("Víctor Hugo")
                .apellidos("Morales Mamani")
                .carnetIdentidad("4000004")
                .nombreColegio("U.E. Copacabana 'C' Secundaria")
                .turno("Mañana")
                .build();

        when(usuarioService.listarUsuariosDemostracion()).thenReturn(List.of(u1, u2));

        mockMvc.perform(get("/api/seguridad/usuarios/acceso-demostracion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].idUsuario").value(1))
                .andExpect(jsonPath("$[0].rol").value(1))
                .andExpect(jsonPath("$[0].nombres").value("Gonzalo"))
                .andExpect(jsonPath("$[0].apellidos").value("Alarcón Quiroga"))
                .andExpect(jsonPath("$[0].carnetIdentidad").value("1000001"))
                .andExpect(jsonPath("$[0].nombreColegio").doesNotExist())
                .andExpect(jsonPath("$[0].turno").doesNotExist())
                .andExpect(jsonPath("$[0].contrasenaHash").doesNotExist())
                .andExpect(jsonPath("$[0].hash").doesNotExist())
                .andExpect(jsonPath("$[0].password").doesNotExist())
                .andExpect(jsonPath("$[1].idUsuario").value(4))
                .andExpect(jsonPath("$[1].rol").value(4))
                .andExpect(jsonPath("$[1].nombreColegio").value("U.E. Copacabana 'C' Secundaria"))
                .andExpect(jsonPath("$[1].turno").value("Mañana"))
                .andExpect(jsonPath("$[1].contrasenaHash").doesNotExist())
                .andExpect(jsonPath("$[1].hash").doesNotExist())
                .andExpect(jsonPath("$[1].password").doesNotExist());
    }
}
