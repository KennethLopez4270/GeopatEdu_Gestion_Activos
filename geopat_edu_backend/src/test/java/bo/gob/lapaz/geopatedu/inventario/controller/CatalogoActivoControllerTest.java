package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoService;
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

@WebMvcTest(CatalogoActivoController.class)
class CatalogoActivoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private CatalogoActivoService catalogoActivoService;

    @Test
    void testRegistrarItemCatalogo() throws Exception {
        CatalogoBienCreateDTO req = CatalogoBienCreateDTO.builder()
                .codigoClasificador("43110")
                .nombreBien("Pupitre Escolar")
                .categoria(501)
                .descripcion("Pupitre de madera")
                .usuarioCreacion(1)
                .build();

        CatalogoBienDTO res = CatalogoBienDTO.builder()
                .idCatalogo(1)
                .codigoClasificador("43110")
                .nombreBien("Pupitre Escolar")
                .build();

        when(catalogoActivoService.registrarItemCatalogo(any(CatalogoBienCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/inventario/activos/catalogo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idCatalogo").value(1))
                .andExpect(jsonPath("$.nombreBien").value("Pupitre Escolar"));
    }

    @Test
    void testListarCatalogoActivo() throws Exception {
        CatalogoBienDTO res = CatalogoBienDTO.builder()
                .idCatalogo(1)
                .nombreBien("Silla")
                .build();

        when(catalogoActivoService.listarCatalogoActivo()).thenReturn(List.of(res));

        mockMvc.perform(get("/api/inventario/activos/catalogo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombreBien").value("Silla"));
    }

    @Test
    void testRegistrarActivoIndividual() throws Exception {
        ActivoFijoCreateDTO req = ActivoFijoCreateDTO.builder()
                .codigoPatrimonial("PAT-2026-00001")
                .origenAdquisicion(601)
                .estadoFisico(701)
                .usuarioCustodio(10)
                .estadoLegal(801)
                .idAmbiente(1)
                .idCatalogo(2)
                .usuarioCreacion(1)
                .build();

        ActivoFijoDTO res = ActivoFijoDTO.builder()
                .idActivo(5)
                .codigoPatrimonial("PAT-2026-00001")
                .build();

        when(catalogoActivoService.registrarActivoIndividual(any(ActivoFijoCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/inventario/activos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idActivo").value(5))
                .andExpect(jsonPath("$.codigoPatrimonial").value("PAT-2026-00001"));
    }

    @Test
    void testListarPorAmbiente() throws Exception {
        ActivoFijoDTO res = ActivoFijoDTO.builder()
                .idActivo(1)
                .codigoPatrimonial("PAT-001")
                .build();

        when(catalogoActivoService.listarPorAmbiente(1)).thenReturn(List.of(res));

        mockMvc.perform(get("/api/inventario/activos/ambiente/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoPatrimonial").value("PAT-001"));
    }

    @Test
    void testActualizarEstadoFisico() throws Exception {
        ActivoFijoDTO res = ActivoFijoDTO.builder()
                .idActivo(1)
                .estadoFisico(702)
                .build();

        when(catalogoActivoService.actualizarEstadoFisico(eq(1), eq(702), eq(2))).thenReturn(res);

        mockMvc.perform(patch("/api/inventario/activos/1/estado-fisico")
                        .param("estadoFisico", "702")
                        .param("usuarioModificacion", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoFisico").value(702));
    }

    @Test
    void testCambiarOperatividad() throws Exception {
        ActivoFijoDTO res = ActivoFijoDTO.builder()
                .idActivo(1)
                .esOperativo(true)
                .build();

        when(catalogoActivoService.cambiarOperatividad(eq(1), eq(true), eq(2))).thenReturn(res);

        mockMvc.perform(patch("/api/inventario/activos/1/operatividad")
                        .param("esOperativo", "true")
                        .param("usuarioModificacion", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idActivo").value(1))
                .andExpect(jsonPath("$.esOperativo").value(true));
    }

    @Test
    void testCalcularDeficitPorInfraestructura() throws Exception {
        DeficitMobiliarioDTO res = DeficitMobiliarioDTO.builder()
                .idSieInfraestructura(1)
                .matriculaMaximaTurno(400)
                .totalMobiliarioOperativo(350L)
                .diferenciaDeficitSuperavit(-50L)
                .estadoSemaforo("DEFICIT_CRITICO")
                .build();

        when(catalogoActivoService.calcularDeficitPorInfraestructura(1)).thenReturn(res);

        mockMvc.perform(get("/api/inventario/activos/edificio/1/deficit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoSemaforo").value("DEFICIT_CRITICO"));
    }

    @Test
    void testConsultarPublicoPorCodigo() throws Exception {
        ActivoFijoDTO res = ActivoFijoDTO.builder()
                .idActivo(1)
                .codigoPatrimonial("PAT-001")
                .build();

        when(catalogoActivoService.consultarPublicoPorCodigo("PAT-001")).thenReturn(res);

        mockMvc.perform(get("/api/inventario/activos/publico/PAT-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoPatrimonial").value("PAT-001"));
    }

    @Test
    void testReportarAnomaliaPublica() throws Exception {
        DenunciaPublicaCreateDTO req = DenunciaPublicaCreateDTO.builder()
                .codigoPatrimonial("PAT-001")
                .descripcionAnomalia("Bien fuera de recinto")
                .ubicacionAvistamiento("Calle 10")
                .build();

        mockMvc.perform(post("/api/inventario/activos/publico/denuncia")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        verify(catalogoActivoService).reportarAnomaliaPublica(any(DenunciaPublicaCreateDTO.class));
    }

    @Test
    void testListarPorDirector_Success() throws Exception {
        ActivoFijoDTO dto = ActivoFijoDTO.builder()
                .idActivo(10)
                .codigoPatrimonial("PAT-DIR-001")
                .usuarioCustodio(4)
                .build();

        when(catalogoActivoService.listarActivosParaDirector(4)).thenReturn(List.of(dto));

        mockMvc.perform(get("/api/inventario/activos/director/4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].idActivo").value(10))
                .andExpect(jsonPath("$[0].codigoPatrimonial").value("PAT-DIR-001"));

        verify(catalogoActivoService).listarActivosParaDirector(4);
    }
}

