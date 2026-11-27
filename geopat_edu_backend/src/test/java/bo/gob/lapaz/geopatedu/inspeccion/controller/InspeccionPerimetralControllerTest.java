package bo.gob.lapaz.geopatedu.inspeccion.controller;

import bo.gob.lapaz.geopatedu.common.config.GlobalExceptionHandler;
import bo.gob.lapaz.geopatedu.inspeccion.dto.VerificacionPerimetralHistorialDTO;
import bo.gob.lapaz.geopatedu.inspeccion.service.InspeccionPerimetralService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class InspeccionPerimetralControllerTest {

    @Mock
    private InspeccionPerimetralService inspeccionPerimetralService;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private InspeccionPerimetralController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private Claims claimsConUsuario(Integer idUsuario) {
        Claims claims = mock(Claims.class);
        when(claims.get("idUsuario")).thenReturn(idUsuario);
        return claims;
    }

    @Test
    void listarHistorialPorActivo_ResuelveIdentidadDesdeJwtYRetorna200() throws Exception {
        Claims claims = claimsConUsuario(4);
        when(jwtService.extraerClaims("jwt-valido")).thenReturn(claims);

        VerificacionPerimetralHistorialDTO dtoReciente = VerificacionPerimetralHistorialDTO.builder()
                .idVerificacion(902)
                .fechaVerificacion(LocalDateTime.of(2026, 11, 27, 9, 30))
                .modoEscaneo("LIBRE")
                .idUsuarioVerificador(4)
                .nombreVerificador("Elena Mamani")
                .dentroPerimetro(false)
                .distanciaPerimetroM(85.4)
                .precisionGpsM(9.0)
                .latitud(-16.501)
                .longitud(-68.122)
                .coincideAmbiente(false)
                .perteneceUe(false)
                .tipoDiscrepancia("FUERA_PERIMETRO_GPS")
                .lugarHallazgo("Fuera del perímetro escolar")
                .ambienteEscaneado(null)
                .ambienteRegistrado("Dirección Turno Mañana")
                .edificioSie("Módulo Escolar Copacabana")
                .unidadEducativaContexto("U.E. Copacabana Mañana")
                .observacion("Detectado fuera de predio")
                .build();

        when(inspeccionPerimetralService.listarHistorialPorActivo(500, 4))
                .thenReturn(List.of(dtoReciente));

        mockMvc.perform(get("/api/inspeccion-perimetral/activo/500/historial")
                        .param("idUsuario", "999")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-valido"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].idVerificacion", is(902)))
                .andExpect(jsonPath("$[0].nombreVerificador", is("Elena Mamani")))
                .andExpect(jsonPath("$[0].modoEscaneo", is("LIBRE")))
                .andExpect(jsonPath("$[0].dentroPerimetro", is(false)))
                .andExpect(jsonPath("$[0].distanciaPerimetroM", is(85.4)))
                .andExpect(jsonPath("$[0].tipoDiscrepancia", is("FUERA_PERIMETRO_GPS")));

        // Debe ignorar el query param manipulado (999) y usar el ID del JWT (4)
        verify(inspeccionPerimetralService).listarHistorialPorActivo(500, 4);
    }

    @Test
    void listarHistorialPorActivo_Retorna403CuandoHayViolacionAntiIdorORolNoAutorizado() throws Exception {
        Claims claims = claimsConUsuario(24);
        when(jwtService.extraerClaims("jwt-ajeno")).thenReturn(claims);
        when(inspeccionPerimetralService.listarHistorialPorActivo(500, 24))
                .thenThrow(new SecurityException("Acceso denegado: no tiene jurisdicción territorial."));

        mockMvc.perform(get("/api/inspeccion-perimetral/activo/500/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-ajeno"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status", is(403)))
                .andExpect(jsonPath("$.mensaje", is("Acceso denegado: no tiene jurisdicción territorial.")));
    }

    @Test
    void listarHistorialPorActivo_Retorna404CuandoActivoNoExiste() throws Exception {
        Claims claims = claimsConUsuario(1);
        when(jwtService.extraerClaims("jwt-ubm")).thenReturn(claims);
        when(inspeccionPerimetralService.listarHistorialPorActivo(9999, 1))
                .thenThrow(new EntityNotFoundException("Activo fijo no encontrado con ID: 9999"));

        mockMvc.perform(get("/api/inspeccion-perimetral/activo/9999/historial")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-ubm"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status", is(404)))
                .andExpect(jsonPath("$.mensaje", is("Activo fijo no encontrado con ID: 9999")));
    }
}
