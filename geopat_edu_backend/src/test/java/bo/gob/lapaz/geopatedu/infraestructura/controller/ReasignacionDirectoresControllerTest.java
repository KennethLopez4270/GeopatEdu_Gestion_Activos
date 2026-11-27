package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.common.config.GlobalExceptionHandler;
import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ReasignacionFilaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.ReasignacionDirectoresService;
import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ReasignacionDirectoresController.class)
@Import(GlobalExceptionHandler.class)
class ReasignacionDirectoresControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ReasignacionDirectoresService reasignacionDirectoresService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @SuppressWarnings("unchecked")
    void testValidarLote_JsonMinimoFrontend_DeserializaSinErrorJackson3YResponde200() throws Exception {
        ValidacionReasignacionResponseDTO respuesta = ValidacionReasignacionResponseDTO.builder()
                .totalFilas(1)
                .totalValidos(1)
                .totalSinCambio(0)
                .totalErrores(0)
                .esValidoParaEjecutar(true)
                .filas(List.of(ReasignacionFilaDTO.builder()
                        .codigoSie("80730093")
                        .ciDirectorNuevo("4000007")
                        .estadoValidacion("VALIDO")
                        .build()))
                .build();

        when(reasignacionDirectoresService.validarMasivo(anyList())).thenReturn(respuesta);

        String payloadMinimo = "[{\"codigoSie\":\"80730093\",\"ciDirectorNuevo\":\"4000007\"}]";

        mockMvc.perform(post("/api/ubm/reasignacion-directores/validar")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 1)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadMinimo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalValidos").value(1))
                .andExpect(jsonPath("$.esValidoParaEjecutar").value(true));

        ArgumentCaptor<List<ReasignacionFilaDTO>> captor = ArgumentCaptor.forClass(List.class);
        verify(reasignacionDirectoresService).validarMasivo(captor.capture());

        List<ReasignacionFilaDTO> filasRecibidas = captor.getValue();
        assertThat(filasRecibidas).hasSize(1);
        ReasignacionFilaDTO fila = filasRecibidas.get(0);
        assertThat(fila.getCodigoSie()).isEqualTo("80730093");
        assertThat(fila.getCiDirectorNuevo()).isEqualTo("4000007");
        assertThat(fila.isRequiereRelevo()).isFalse();
        assertThat(fila.getTotalActivosCustodioSaliente()).isZero();
        assertThat(fila.isEsCambioCruzado()).isFalse();
        assertThat(fila.isTitularEnOtraUe()).isFalse();
        assertThat(fila.isDuplicadoEnLote()).isFalse();
        assertThat(fila.isCiNoRegistrado()).isFalse();
    }

    @Test
    void testEjecutarReasignacion_JsonMinimoFrontend_DeserializaSinErrorJackson3YResponde200() throws Exception {
        EjecutarReasignacionResponseDTO respuesta = EjecutarReasignacionResponseDTO.builder()
                .totalReasignados(1)
                .totalRelevosCreados(1)
                .totalSinRelevo(0)
                .mensaje("Reasignación ejecutada exitosamente.")
                .build();

        when(reasignacionDirectoresService.ejecutarReasignacion(
                any(EjecutarReasignacionRequestDTO.class), eq(1), any(String.class)))
                .thenReturn(respuesta);

        String payloadMinimo = "{"
                + "\"filas\":[{\"codigoSie\":\"80730093\",\"ciDirectorNuevo\":\"4000007\"}],"
                + "\"gestion\":2026,"
                + "\"tipoAsignacion\":\"ROTACION\","
                + "\"observaciones\":\"\""
                + "}";

        mockMvc.perform(post("/api/ubm/reasignacion-directores/ejecutar")
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ID_USUARIO, 1)
                        .requestAttr(OperadorAutenticadoResolver.ATTR_ROL, 1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadMinimo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReasignados").value(1))
                .andExpect(jsonPath("$.totalRelevosCreados").value(1));

        ArgumentCaptor<EjecutarReasignacionRequestDTO> captor =
                ArgumentCaptor.forClass(EjecutarReasignacionRequestDTO.class);
        verify(reasignacionDirectoresService).ejecutarReasignacion(captor.capture(), eq(1), any(String.class));

        EjecutarReasignacionRequestDTO dtoRecibido = captor.getValue();
        assertThat(dtoRecibido.getGestion()).isEqualTo(2026);
        assertThat(dtoRecibido.getTipoAsignacion()).isEqualTo("ROTACION");
        assertThat(dtoRecibido.getFilas()).hasSize(1);
        assertThat(dtoRecibido.getFilas().get(0).getCodigoSie()).isEqualTo("80730093");
        assertThat(dtoRecibido.getFilas().get(0).getCiDirectorNuevo()).isEqualTo("4000007");
        assertThat(dtoRecibido.getFilas().get(0).isRequiereRelevo()).isFalse();
    }

    @Test
    void testBarridoDtosBlindados_Jackson3DeserializaConPrimitivosOmitidosEnDefault() {
        JsonMapper jsonMapper = JsonMapper.builder().build();

        EvaluacionIncorporacionDTO eval = jsonMapper.readValue(
                "{\"usuarioEvaluadorUbm\":1,\"observacion\":\"Revisado\"}",
                EvaluacionIncorporacionDTO.class);
        assertThat(eval.getUsuarioEvaluadorUbm()).isEqualTo(1);
        assertThat(eval.isAprobado()).isFalse();

        ResolucionBajaUbmDTO bajaUbm = jsonMapper.readValue(
                "{\"idUsuarioUbm\":1,\"accion\":\"OBSERVAR\",\"dictamenUbm\":\"Falta respaldo\"}",
                ResolucionBajaUbmDTO.class);
        assertThat(bajaUbm.getIdUsuarioUbm()).isEqualTo(1);
        assertThat(bajaUbm.isAprobado()).isFalse();
        assertThat(bajaUbm.esObservado()).isTrue();

        ResolucionMovimientoDTO resMov = jsonMapper.readValue(
                "{\"usuarioAutorizador\":2,\"observaciones\":\"Observado\"}",
                ResolucionMovimientoDTO.class);
        assertThat(resMov.getUsuarioAutorizador()).isEqualTo(2);
        assertThat(resMov.isAprobado()).isFalse();

        ResolucionRelevoDTO resRel = jsonMapper.readValue(
                "{\"idUsuarioUbm\":1,\"observaciones\":\"Observado por UBM\"}",
                ResolucionRelevoDTO.class);
        assertThat(resRel.getIdUsuarioUbm()).isEqualTo(1);
        assertThat(resRel.isAprobado()).isFalse();

        SolicitudBajaCreateDTO solBaja = jsonMapper.readValue(
                "{\"idActivo\":10,\"usuarioEmisor\":5,\"observaciones\":\"Daño irreparable\"}",
                SolicitudBajaCreateDTO.class);
        assertThat(solBaja.getIdActivo()).isEqualTo(10);
        assertThat(solBaja.isEsDirectorCustodio()).isFalse();

        TrasladoAmbienteCreateDTO traslado = jsonMapper.readValue(
                "{\"idActivo\":10,\"idAmbienteDestino\":3,\"usuarioSolicitante\":5}",
                TrasladoAmbienteCreateDTO.class);
        assertThat(traslado.getIdAmbienteDestino()).isEqualTo(3);
        assertThat(traslado.isEsDirectorCustodio()).isFalse();

        ValidacionUbmDeclaracionDTO valDecl = jsonMapper.readValue(
                "{\"idUsuarioUbm\":1,\"dictamenUbm\":\"Devuelto para corrección\"}",
                ValidacionUbmDeclaracionDTO.class);
        assertThat(valDecl.getIdUsuarioUbm()).isEqualTo(1);
        assertThat(valDecl.isAprobado()).isFalse();
    }
}
