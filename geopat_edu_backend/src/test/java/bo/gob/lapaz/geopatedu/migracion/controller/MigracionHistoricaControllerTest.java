package bo.gob.lapaz.geopatedu.migracion.controller;

import bo.gob.lapaz.geopatedu.migracion.dto.ActivoHistoricoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.RegistroHistoricoActivoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ResumenCargaHistoricaDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.VinculacionHistoricaCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.service.MigracionHistoricaService;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MigracionHistoricaController.class)
class MigracionHistoricaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MigracionHistoricaService migracionHistoricaService;

    @MockitoBean
    private bo.gob.lapaz.geopatedu.migracion.service.LectorExcelService lectorExcelService;

    @Test
    void testProcesarLoteHistorico() throws Exception {
        LoteHistoricoCreateDTO req = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(1)
                .macrodistrito("Cotahuma")
                .codigoSie("80730001")
                .centroEducativo("Colegio Bolivar")
                .turno("Mañana")
                .nombreDirector("Juan Perez")
                .ciDirector("1234567")
                .fechaDocumentoOriginal(LocalDateTime.now())
                .activos(List.of())
                .build();

        ResumenCargaHistoricaDTO res = ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(1)
                .codigoSie("80730001")
                .totalRecibidos(10)
                .totalInsertados(10)
                .totalDescartadosPorAnomalia(0)
                .build();

        when(migracionHistoricaService.procesarLoteHistorico(any(LoteHistoricoCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/migracion/historico/lotes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idHistoricoCustodio").value(1))
                .andExpect(jsonPath("$.codigoSie").value("80730001"));

        verify(migracionHistoricaService).procesarLoteHistorico(any(LoteHistoricoCreateDTO.class));
    }

    @Test
    void testVincularConActivoOficial() throws Exception {
        VinculacionHistoricaCreateDTO req = VinculacionHistoricaCreateDTO.builder()
                .idHistoricoActivo(10)
                .idActivo(50)
                .usuarioEjecutor(1)
                .build();

        ActivoHistoricoDTO res = ActivoHistoricoDTO.builder()
                .idActivoHistorico(100)
                .idHistoricoActivo(10)
                .idActivo(50)
                .codigoPatrimonial("PAT-2026-00050")
                .build();

        when(migracionHistoricaService.vincularConActivoOficial(any(VinculacionHistoricaCreateDTO.class))).thenReturn(res);

        mockMvc.perform(post("/api/migracion/historico/vincular")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idActivoHistorico").value(100))
                .andExpect(jsonPath("$.codigoPatrimonial").value("PAT-2026-00050"));

        verify(migracionHistoricaService).vincularConActivoOficial(any(VinculacionHistoricaCreateDTO.class));
    }

    @Test
    void testBuscarPorCodigoAntiguo() throws Exception {
        RegistroHistoricoActivoDTO res = RegistroHistoricoActivoDTO.builder()
                .idHistoricoActivo(1)
                .descripcionOriginal("Pupitre")
                .build();

        when(migracionHistoricaService.buscarPorCodigoAntiguo(eq("GAMLP-123"))).thenReturn(List.of(res));

        mockMvc.perform(get("/api/migracion/historico/buscar-codigo/GAMLP-123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descripcionOriginal").value("Pupitre"));
    }

    @Test
    void testListarPorLoteCustodio() throws Exception {
        RegistroHistoricoActivoDTO res = RegistroHistoricoActivoDTO.builder()
                .idHistoricoActivo(1)
                .descripcionOriginal("Escritorio")
                .build();

        when(migracionHistoricaService.listarPorLoteCustodio(eq(5))).thenReturn(List.of(res));

        mockMvc.perform(get("/api/migracion/historico/lotes/5/activos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].descripcionOriginal").value("Escritorio"));
    }

    @Test
    void testListarLotesPorCodigoSie() throws Exception {
        ResumenCargaHistoricaDTO res = ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(1)
                .codigoSie("80730001")
                .build();

        when(migracionHistoricaService.listarLotesPorCodigoSie(eq("80730001"))).thenReturn(List.of(res));

        mockMvc.perform(get("/api/migracion/historico/sie/80730001/lotes"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigoSie").value("80730001"));
    }

    @Test
    void testDescargarPlantillaExcel() throws Exception {
        byte[] plantillaBytes = new byte[]{1, 2, 3, 4};
        when(lectorExcelService.generarPlantillaExcelVacia()).thenReturn(plantillaBytes);

        mockMvc.perform(get("/api/migracion/historico/plantilla-excel"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().contentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content().bytes(plantillaBytes));
    }

    @Test
    void testProcesarLoteExcel() throws Exception {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
                "archivoExcel",
                "inventario.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                new byte[]{1, 2, 3}
        );

        LoteHistoricoCreateDTO loteSimulado = LoteHistoricoCreateDTO.builder()
                .usuarioRegistro(1)
                .macrodistrito("San Antonio")
                .codigoSie("80730091")
                .centroEducativo("U.E. Copacabana")
                .turno("Mañana")
                .nombreDirector("Victor Hugo Morales")
                .ciDirector("4000004")
                .activos(List.of())
                .build();

        ResumenCargaHistoricaDTO resumen = ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(1)
                .codigoSie("80730091")
                .totalRecibidos(5)
                .totalInsertados(5)
                .totalDescartadosPorAnomalia(0)
                .build();

        when(lectorExcelService.procesarPlanillaExcel(any(), eq(1), eq("San Antonio"), eq("80730091"), eq("U.E. Copacabana"), eq("Mañana"), eq("Victor Hugo Morales"), eq("4000004"), any()))
                .thenReturn(loteSimulado);
        when(migracionHistoricaService.procesarLoteHistorico(loteSimulado)).thenReturn(resumen);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/migracion/historico/lotes/excel")
                        .file(file)
                        .param("usuarioRegistro", "1")
                        .param("macrodistrito", "San Antonio")
                        .param("codigoSie", "80730091")
                        .param("centroEducativo", "U.E. Copacabana")
                        .param("turno", "Mañana")
                        .param("nombreDirector", "Victor Hugo Morales")
                        .param("ciDirector", "4000004"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idHistoricoCustodio").value(1))
                .andExpect(jsonPath("$.codigoSie").value("80730091"))
                .andExpect(jsonPath("$.totalInsertados").value(5));

        verify(migracionHistoricaService).procesarLoteHistorico(loteSimulado);
    }
}

