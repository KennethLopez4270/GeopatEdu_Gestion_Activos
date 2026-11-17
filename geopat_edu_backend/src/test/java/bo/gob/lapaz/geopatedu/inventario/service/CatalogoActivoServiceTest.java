package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CatalogoActivoServiceTest {

    @Mock
    private CatalogoBienRepository catalogoBienRepository;

    @Mock
    private ActivoFijoRepository activoFijoRepository;

    @Mock
    private AmbienteRepository ambienteRepository;

    @Mock
    private SieInfraestructuraRepository sieInfraestructuraRepository;

    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;

    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;

    @Mock
    private NotificacionService notificacionService;

    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;

    @InjectMocks
    private CatalogoActivoServiceImpl catalogoActivoService;

    @Test
    void testRegistrarItemCatalogo() {
        CatalogoBienCreateDTO dto = CatalogoBienCreateDTO.builder()
                .codigoClasificador("43110")
                .nombreBien("Pupitre Unipersonal")
                .categoria(501)
                .nivelRecomendado(201)
                .descripcion("Pupitre escolar estándar")
                .usuarioCreacion(1)
                .build();

        when(catalogoBienRepository.save(any(CatalogoBien.class))).thenAnswer(invocation -> {
            CatalogoBien b = invocation.getArgument(0);
            b.setIdCatalogo(10);
            return b;
        });

        CatalogoBienDTO res = catalogoActivoService.registrarItemCatalogo(dto);

        assertNotNull(res);
        assertEquals(10, res.getIdCatalogo());
        assertEquals("Pupitre Unipersonal", res.getNombreBien());
        verify(catalogoBienRepository).save(any(CatalogoBien.class));
    }

    @Test
    void testListarCatalogoActivo() {
        CatalogoBien bien = new CatalogoBien();
        bien.setIdCatalogo(1);
        bien.setNombreBien("Silla Escolar");

        when(catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()).thenReturn(List.of(bien));

        List<CatalogoBienDTO> list = catalogoActivoService.listarCatalogoActivo();
        assertEquals(1, list.size());
        assertEquals("Silla Escolar", list.get(0).getNombreBien());
    }

    @Test
    void testRegistrarActivoIndividual_Success() {
        ActivoFijoCreateDTO dto = ActivoFijoCreateDTO.builder()
                .codigoPatrimonial("PAT-2026-00001")
                .origenAdquisicion(601)
                .estadoFisico(701)
                .usuarioCustodio(10)
                .estadoLegal(801)
                .idAmbiente(1)
                .idCatalogo(2)
                .usuarioCreacion(1)
                .build();

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Aula 101");

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(2);
        cat.setNombreBien("Pupitre");

        when(activoFijoRepository.existsByCodigoPatrimonial("PAT-2026-00001")).thenReturn(false);
        when(ambienteRepository.findById(1)).thenReturn(Optional.of(amb));
        when(catalogoBienRepository.findById(2)).thenReturn(Optional.of(cat));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(invocation -> {
            ActivoFijo a = invocation.getArgument(0);
            a.setIdActivo(100);
            return a;
        });

        ActivoFijoDTO res = catalogoActivoService.registrarActivoIndividual(dto);

        assertNotNull(res);
        assertEquals(100, res.getIdActivo());
        assertEquals("PAT-2026-00001", res.getCodigoPatrimonial());
        verify(activoFijoRepository).save(any(ActivoFijo.class));
    }

    @Test
    void testRegistrarActivoIndividual_Duplicate_ThrowsException() {
        ActivoFijoCreateDTO dto = ActivoFijoCreateDTO.builder()
                .codigoPatrimonial("PAT-2026-00001")
                .build();

        when(activoFijoRepository.existsByCodigoPatrimonial("PAT-2026-00001")).thenReturn(true);

        assertThrows(IllegalArgumentException.class, () -> catalogoActivoService.registrarActivoIndividual(dto));
    }

    @Test
    void testListarPorAmbiente() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setCodigoPatrimonial("PAT-001");

        when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(1)).thenReturn(List.of(activo));

        List<ActivoFijoDTO> list = catalogoActivoService.listarPorAmbiente(1);
        assertEquals(1, list.size());
        assertEquals("PAT-001", list.get(0).getCodigoPatrimonial());
    }

    @Test
    void testActualizarEstadoFisico() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setEstadoFisico(701);
        activo.setEsOperativo(true);
        activo.setMarcaBaja(false);

        when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

        ActivoFijoDTO res = catalogoActivoService.actualizarEstadoFisico(1, 703, 5);

        assertNotNull(res);
        assertEquals(703, res.getEstadoFisico());
        verify(activoFijoRepository).save(activo);
    }

    @Test
    void testActualizarEstadoFisico_Irreparable_SetsInoperativo() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setEstadoFisico(701);
        activo.setEsOperativo(true);
        activo.setMarcaBaja(false);

        when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

        ActivoFijoDTO res = catalogoActivoService.actualizarEstadoFisico(1, 4, 5);

        assertNotNull(res);
        assertEquals(4, res.getEstadoFisico());
        assertEquals(false, res.getEsOperativo());
        verify(activoFijoRepository).save(activo);
    }

    @Test
    void testCambiarOperatividad() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setEsOperativo(false);
        activo.setMarcaBaja(false);

        when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

        ActivoFijoDTO res = catalogoActivoService.cambiarOperatividad(1, true, 2);

        assertNotNull(res);
        assertEquals(true, res.getEsOperativo());
        verify(activoFijoRepository).save(activo);
    }

    @Test
    void testConsultarPublicoPorCodigo() {
        ActivoFijo activo = new ActivoFijo();
        activo.setIdActivo(1);
        activo.setCodigoPatrimonial("PAT-001");

        when(activoFijoRepository.findByCodigoPatrimonialAndMarcaBajaFalse("PAT-001")).thenReturn(Optional.of(activo));

        ActivoFijoDTO res = catalogoActivoService.consultarPublicoPorCodigo("PAT-001");
        assertNotNull(res);
        assertEquals("PAT-001", res.getCodigoPatrimonial());
    }

    @Test
    void testReportarAnomaliaPublica() {
        DenunciaPublicaCreateDTO dto = DenunciaPublicaCreateDTO.builder()
                .codigoPatrimonial("PAT-001")
                .descripcionAnomalia("Pupitre en venta")
                .ubicacionAvistamiento("Feria 16 de Julio")
                .build();

        catalogoActivoService.reportarAnomaliaPublica(dto);

        verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
    }

    @Test
    void testCalcularDeficitPorInfraestructura_DeficitCritico() {
        SieInfraestructura infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(1);
        infra.setCodigoSieInfraestructura("SIE-001");
        infra.setNombreEdificio("Colegio A");

        UnidadEducativa ue = new UnidadEducativa();
        ue.setCantidadEstudiantes(400);

        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(infra));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ue));
        when(activoFijoRepository.countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalse(1))
                .thenReturn(350L);

        DeficitMobiliarioDTO res = catalogoActivoService.calcularDeficitPorInfraestructura(1);

        assertNotNull(res);
        assertEquals(400, res.getMatriculaMaximaTurno());
        assertEquals(350L, res.getTotalMobiliarioOperativo());
        assertEquals(-50L, res.getDiferenciaDeficitSuperavit());
        assertEquals("DEFICIT_CRITICO", res.getEstadoSemaforo());
    }
}

