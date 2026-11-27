package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.config.GlobalExceptionHandler;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.JurisdiccionUeDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.MonitoreoPlazoRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.RelevoCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.MovimientoTrazabilidadService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(RelevoCustodiaController.class)
@Import(GlobalExceptionHandler.class)
class RelevoCustodiaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MovimientoTrazabilidadService movimientoTrazabilidadService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    void testObtenerMiContextoDirectivo_PorParametro() throws Exception {
        ContextoJurisdiccionDirectivaDTO ctx = ContextoJurisdiccionDirectivaDTO.builder()
                .idUsuario(4)
                .nombreDirector("Víctor Hugo Morales")
                .tieneDobleJurisdiccion(true)
                .ueEntranteTitular(JurisdiccionUeDTO.builder().idUe(2).nombreColegio("U.E. Copacabana Primaria").accesoPleno(true).build())
                .ueSalienteEnRelevo(JurisdiccionUeDTO.builder().idUe(1).nombreColegio("U.E. Copacabana Secundaria").soloRevisionYRelevo(true).build())
                .build();

        when(movimientoTrazabilidadService.obtenerContextoJurisdiccionDirectiva(4)).thenReturn(ctx);

        mockMvc.perform(get("/api/trazabilidad/relevos/mi-contexto-directivo").param("idUsuario", "4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(4))
                .andExpect(jsonPath("$.tieneDobleJurisdiccion").value(true))
                .andExpect(jsonPath("$.ueEntranteTitular.idUe").value(2))
                .andExpect(jsonPath("$.ueSalienteEnRelevo.idUe").value(1));

        verify(movimientoTrazabilidadService).obtenerContextoJurisdiccionDirectiva(4);
    }

    @Test
    void testObtenerMiContextoDirectivo_RutaAlias() throws Exception {
        ContextoJurisdiccionDirectivaDTO ctx = ContextoJurisdiccionDirectivaDTO.builder()
                .idUsuario(7)
                .nombreDirector("Ramiro Quispe")
                .tieneDobleJurisdiccion(false)
                .build();

        when(movimientoTrazabilidadService.obtenerContextoJurisdiccionDirectiva(7)).thenReturn(ctx);

        mockMvc.perform(get("/api/relevos-custodia/mi-contexto-directivo").param("idUsuario", "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(7))
                .andExpect(jsonPath("$.tieneDobleJurisdiccion").value(false));

        verify(movimientoTrazabilidadService).obtenerContextoJurisdiccionDirectiva(7);
    }

    @Test
    void testListarRelevosCustodia() throws Exception {
        RelevoCustodiaDTO dto = RelevoCustodiaDTO.builder()
                .idRelevo(1)
                .idUe(1)
                .nombreColegio("U.E. Copacabana")
                .idUsuarioSaliente(4)
                .idUsuarioEntrante(7)
                .estadoRelevo("PENDIENTE_FIRMA")
                .build();

        when(movimientoTrazabilidadService.listarRelevosCustodia()).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/trazabilidad/relevos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idRelevo").value(1))
                .andExpect(jsonPath("$[0].estadoRelevo").value("PENDIENTE_FIRMA"));

        verify(movimientoTrazabilidadService).listarRelevosCustodia();
    }

    @Test
    void testMonitorearPlazosRelevos_Exitoso() throws Exception {
        MonitoreoPlazoRelevoDTO m1 = MonitoreoPlazoRelevoDTO.builder()
                .idRelevo(1)
                .idUe(10)
                .nombreColegio("U.E. República de Cuba")
                .diasTranscurridos(45L)
                .diasRestantes(45L)
                .nivelAlerta("NORMAL")
                .activosPendientesCustodia(8L)
                .build();

        when(movimientoTrazabilidadService.monitorearPlazosRelevos()).thenReturn(List.of(m1));

        mockMvc.perform(get("/api/trazabilidad/relevos/monitoreo-plazos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idRelevo").value(1))
                .andExpect(jsonPath("$[0].nombreColegio").value("U.E. República de Cuba"))
                .andExpect(jsonPath("$[0].nivelAlerta").value("NORMAL"))
                .andExpect(jsonPath("$[0].diasRestantes").value(45));

        verify(movimientoTrazabilidadService).monitorearPlazosRelevos();
    }

    @Test
    void testMonitorearPlazosRelevos_RutaAlias() throws Exception {
        MonitoreoPlazoRelevoDTO m1 = MonitoreoPlazoRelevoDTO.builder()
                .idRelevo(2)
                .idUe(12)
                .nombreColegio("U.E. Brasil")
                .diasTranscurridos(95L)
                .diasRestantes(-5L)
                .nivelAlerta("VENCIDO")
                .activosPendientesCustodia(3L)
                .build();

        when(movimientoTrazabilidadService.monitorearPlazosRelevos()).thenReturn(List.of(m1));

        mockMvc.perform(get("/api/relevos-custodia/monitoreo-plazos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idRelevo").value(2))
                .andExpect(jsonPath("$[0].nivelAlerta").value("VENCIDO"));

        verify(movimientoTrazabilidadService).monitorearPlazosRelevos();
    }

    @Test
    void testSubirActaFirmada_DirectorSalienteConJwt_Responde200() throws Exception {
        Claims claimsSaliente = Jwts.claims().add("idUsuario", 4).add("rol", 4).build();
        when(jwtService.extraerClaims("jwt-saliente")).thenReturn(claimsSaliente);

        MockMultipartFile pdf = new MockMultipartFile(
                "archivoFirmado", "acta.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII));

        RelevoCustodiaDTO dto = RelevoCustodiaDTO.builder()
                .idRelevo(5).idMovimiento(5).estadoRelevo("EN_VALIDACION_UBM").build();
        when(movimientoTrazabilidadService.subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(4)))
                .thenReturn(dto);

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/trazabilidad/relevos/5/subir-acta-firmada")
                        .file(pdf)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-saliente"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoRelevo").value("EN_VALIDACION_UBM"));

        verify(movimientoTrazabilidadService).subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(4));
    }

    @Test
    void testSubirActaFirmada_DirectorEntranteConJwt_Responde200() throws Exception {
        Claims claimsEntrante = Jwts.claims().add("idUsuario", 7).add("rol", 4).build();
        when(jwtService.extraerClaims("jwt-entrante")).thenReturn(claimsEntrante);

        MockMultipartFile pdf = new MockMultipartFile(
                "archivoFirmado", "acta.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII));

        RelevoCustodiaDTO dto = RelevoCustodiaDTO.builder()
                .idRelevo(5).idMovimiento(5).estadoRelevo("EN_VALIDACION_UBM").build();
        when(movimientoTrazabilidadService.subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(7)))
                .thenReturn(dto);

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/trazabilidad/relevos/5/subir-acta-firmada")
                        .file(pdf)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-entrante"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoRelevo").value("EN_VALIDACION_UBM"));

        verify(movimientoTrazabilidadService).subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(7));
    }

    @Test
    void testSubirActaFirmada_AdminUbmConJwt_Responde200() throws Exception {
        Claims claimsUbm = Jwts.claims().add("idUsuario", 1).add("rol", 1).build();
        when(jwtService.extraerClaims("jwt-ubm")).thenReturn(claimsUbm);

        MockMultipartFile pdf = new MockMultipartFile(
                "archivoFirmado", "acta.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII));

        RelevoCustodiaDTO dto = RelevoCustodiaDTO.builder()
                .idRelevo(5).idMovimiento(5).estadoRelevo("EN_VALIDACION_UBM").build();
        when(movimientoTrazabilidadService.subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(1)))
                .thenReturn(dto);

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/trazabilidad/relevos/5/subir-acta-firmada")
                        .file(pdf)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-ubm"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoRelevo").value("EN_VALIDACION_UBM"));

        verify(movimientoTrazabilidadService).subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(1));
    }

    @Test
    void testSubirActaFirmada_UsuarioAjenoConJwt_Responde403() throws Exception {
        Claims claimsAjeno = Jwts.claims().add("idUsuario", 99).add("rol", 5).build();
        when(jwtService.extraerClaims("jwt-ajeno")).thenReturn(claimsAjeno);

        MockMultipartFile pdf = new MockMultipartFile(
                "archivoFirmado", "acta.pdf", MediaType.APPLICATION_PDF_VALUE,
                "%PDF-1.4\n%%EOF".getBytes(StandardCharsets.US_ASCII));

        when(movimientoTrazabilidadService.subirActaFirmadaRelevo(eq(5), any(byte[].class), eq(99)))
                .thenThrow(new SecurityException("Operación no autorizada: solo el Administrador UBM o los directores participantes pueden cargar el acta firmada"));

        mockMvc.perform(multipart(HttpMethod.PATCH, "/api/trazabilidad/relevos/5/subir-acta-firmada")
                        .file(pdf)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer jwt-ajeno"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.mensaje").value("Operación no autorizada: solo el Administrador UBM o los directores participantes pueden cargar el acta firmada"));
    }
}
