package bo.gob.lapaz.geopatedu.inspeccion.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.entity.VerificacionPerimetral;
import bo.gob.lapaz.geopatedu.inspeccion.repository.VerificacionPerimetralRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InspeccionEscaneoAutomaticoTest {

    @Mock
    private VerificacionPerimetralRepository verificacionRepository;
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
    private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock
    private ConceptoRepository conceptoRepository;
    @Mock
    private NotificacionService notificacionService;
    @Mock
    private NotificacionRepository notificacionRepository;
    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;

    @InjectMocks
    private InspeccionPerimetralServiceImpl service;

    private SieInfraestructura predioA;
    private SieInfraestructura predioB;
    private UnidadEducativa ueA;
    private UnidadEducativa ueB;
    private Ambiente aulaA;
    private Ambiente aulaB;
    private ActivoFijo activoUeA;
    private ActivoFijo activoUeB;
    private ActivoFijo activoDadoDeBaja;
    private Usuario directorUeA;
    private Usuario directorUeB;
    private Usuario adminUbm;

    private static final String WKT_PREDIO_A = "POLYGON((-68.1200 -16.4950, -68.1180 -16.4950, -68.1180 -16.4965, -68.1200 -16.4965, -68.1200 -16.4950))";
    private static final String WKT_PREDIO_B = "POLYGON((-68.1350 -16.5100, -68.1330 -16.5100, -68.1330 -16.5115, -68.1350 -16.5115, -68.1350 -16.5100))";

    @BeforeEach
    void setUp() {
        service.setPostGisDisponibleForTest(false);

        predioA = new SieInfraestructura();
        predioA.setIdSieInfraestructura(1);
        predioA.setCodigoSieInfraestructura("80730001");
        predioA.setNombreEdificio("Módulo Copacabana");
        predioA.setAreaPoligonoGps(WKT_PREDIO_A);

        predioB = new SieInfraestructura();
        predioB.setIdSieInfraestructura(2);
        predioB.setCodigoSieInfraestructura("80730002");
        predioB.setNombreEdificio("Edificio Bolívar");
        predioB.setAreaPoligonoGps(WKT_PREDIO_B);

        ueA = new UnidadEducativa();
        ueA.setIdUe(1);
        ueA.setCodigoSieAcademico("80730011");
        ueA.setNombreColegio("U.E. Copacabana");
        ueA.setSieInfraestructura(predioA);
        ueA.setUsuarioDirectorTitularActual(40);

        ueB = new UnidadEducativa();
        ueB.setIdUe(2);
        ueB.setCodigoSieAcademico("80730022");
        ueB.setNombreColegio("U.E. Bolívar");
        ueB.setSieInfraestructura(predioB);
        ueB.setUsuarioDirectorTitularActual(41);

        aulaA = new Ambiente();
        aulaA.setIdAmbiente(10);
        aulaA.setNombreAmbiente("Aula 101");
        aulaA.setTipoUso(1);
        aulaA.setSieInfraestructura(predioA);
        aulaA.setUnidadEducativa(ueA);

        aulaB = new Ambiente();
        aulaB.setIdAmbiente(20);
        aulaB.setNombreAmbiente("Aula 205");
        aulaB.setTipoUso(1);
        aulaB.setSieInfraestructura(predioB);
        aulaB.setUnidadEducativa(ueB);

        directorUeA = new Usuario();
        directorUeA.setIdUsuario(40);
        directorUeA.setRol(4);
        directorUeA.setUnidadEducativa(ueA);
        directorUeA.setNombres("Director");
        directorUeA.setApellidos("Copacabana");
        directorUeA.setMarcaBaja(false);

        directorUeB = new Usuario();
        directorUeB.setIdUsuario(41);
        directorUeB.setRol(4);
        directorUeB.setUnidadEducativa(ueB);
        directorUeB.setNombres("Director");
        directorUeB.setApellidos("Bolívar");
        directorUeB.setMarcaBaja(false);

        adminUbm = new Usuario();
        adminUbm.setIdUsuario(1);
        adminUbm.setRol(1);
        adminUbm.setNombres("Admin");
        adminUbm.setApellidos("UBM");
        adminUbm.setMarcaBaja(false);

        CatalogoBien pupitre = new CatalogoBien();
        pupitre.setIdCatalogo(1);
        pupitre.setNombreBien("Pupitre Escolar Metálico");
        pupitre.setCategoria(1);

        activoUeA = new ActivoFijo();
        activoUeA.setIdActivo(101);
        activoUeA.setCodigoPatrimonial("100000000000017");
        activoUeA.setAmbiente(aulaA);
        activoUeA.setCatalogoBien(pupitre);
        activoUeA.setUsuarioCustodio(40);
        activoUeA.setEstadoFisico(1);
        activoUeA.setEsOperativo(true);
        activoUeA.setEstadoLegal(1);
        activoUeA.setMarcaBaja(false);

        activoUeB = new ActivoFijo();
        activoUeB.setIdActivo(202);
        activoUeB.setCodigoPatrimonial("100000000000202");
        activoUeB.setAmbiente(aulaB);
        activoUeB.setCatalogoBien(pupitre);
        activoUeB.setUsuarioCustodio(41);
        activoUeB.setEstadoFisico(1);
        activoUeB.setEsOperativo(true);
        activoUeB.setEstadoLegal(1);
        activoUeB.setMarcaBaja(false);

        activoDadoDeBaja = new ActivoFijo();
        activoDadoDeBaja.setIdActivo(303);
        activoDadoDeBaja.setCodigoPatrimonial("100000000000303");
        activoDadoDeBaja.setAmbiente(aulaA);
        activoDadoDeBaja.setCatalogoBien(pupitre);
        activoDadoDeBaja.setEstadoFisico(4);
        activoDadoDeBaja.setEsOperativo(false);
        activoDadoDeBaja.setEstadoLegal(4);
        activoDadoDeBaja.setMarcaBaja(true);
    }

    @Test
    void testEscaneoConforme_PersisteInmediatamentePorDefecto() {
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUeA));
        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ueA));
        when(activoFijoRepository.findByCodigoPatrimonial("100000000000017")).thenReturn(Optional.of(activoUeA));
        when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101)).thenReturn(Optional.empty());
        when(verificacionRepository
                .findFirstByActivo_IdActivoAndUsuarioVerificador_IdUsuarioAndSieInfraestructura_IdSieInfraestructuraAndFechaVerificacionAfterOrderByFechaVerificacionDesc(
                        eq(101), eq(40), eq(1), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());
        when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
            VerificacionPerimetral v = inv.getArgument(0);
            v.setIdVerificacion(501);
            return v;
        });

        EscaneoLibreRequestDTO req = new EscaneoLibreRequestDTO();
        req.setCodigoPatrimonial("100000000000017");
        req.setLatitud(-16.4957);
        req.setLongitud(-68.1190);
        req.setPrecisionGpsM(6.0);
        req.setIdUeInspeccion(1);
        // registrarVerificacion omitido (null) -> debe persistir automáticamente

        EscaneoLibreResponseDTO resp = service.escaneoLibre(req, 40);

        assertTrue(Boolean.TRUE.equals(resp.getVerificacionRegistrada()));
        assertEquals(501, resp.getIdVerificacionRegistrada());
        assertEquals("CONFORME", resp.getTipoHallazgo());
        assertFalse(resp.isEsActivoOtraUe());
        assertFalse(resp.isDuplicadoReciente());
        verify(verificacionRepository, times(1)).save(any(VerificacionPerimetral.class));
    }

    @Test
    void testEscaneoActivoOtraUe_PersisteSinRollbackRegistraAuditoriaYNotificaUbm() {
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUeA));
        when(usuarioRepository.findById(41)).thenReturn(Optional.of(directorUeB));
        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ueA));
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(predioA));
        when(activoFijoRepository.findByCodigoPatrimonial("100000000000202")).thenReturn(Optional.of(activoUeB));
        when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(202)).thenReturn(Optional.empty());
        when(verificacionRepository
                .findFirstByActivo_IdActivoAndUsuarioVerificador_IdUsuarioAndSieInfraestructura_IdSieInfraestructuraAndFechaVerificacionAfterOrderByFechaVerificacionDesc(
                        eq(202), eq(40), eq(1), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());
        when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
            VerificacionPerimetral v = inv.getArgument(0);
            v.setIdVerificacion(601);
            return v;
        });
        when(notificacionRepository
                .existsByUsuarioDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
                        any(), any(), any(), any()))
                .thenReturn(false);

        EscaneoLibreRequestDTO req = new EscaneoLibreRequestDTO();
        req.setCodigoPatrimonial("100000000000202");
        req.setLatitud(-16.4957);
        req.setLongitud(-68.1190);
        req.setIdSieInfraestructuraInspeccion(1);
        req.setIdUeInspeccion(1);
        req.setRegistrarVerificacion(true);

        EscaneoLibreResponseDTO resp = service.escaneoLibre(req, 40);

        assertTrue(Boolean.TRUE.equals(resp.getVerificacionRegistrada()));
        assertEquals(601, resp.getIdVerificacionRegistrada());
        assertEquals("ACTIVO_OTRA_UE", resp.getTipoHallazgo());
        assertTrue(resp.isEsActivoOtraUe());
        assertEquals("U.E. Bolívar", resp.getNombreUePropietaria());
        assertNotNull(resp.getAlertaMensaje());
        assertTrue(resp.getAlertaMensaje().contains("U.E. Bolívar"));

        ArgumentCaptor<VerificacionPerimetral> captor = ArgumentCaptor.forClass(VerificacionPerimetral.class);
        verify(verificacionRepository, times(1)).save(captor.capture());
        VerificacionPerimetral guardada = captor.getValue();
        assertEquals(Boolean.FALSE, guardada.getPerteneceUe());
        assertEquals("OTRA_UE_EDIFICIO", guardada.getTipoDiscrepancia());
        assertEquals(1, guardada.getUnidadEducativaContexto().getIdUe());
        assertTrue(guardada.getObservacion().contains("HALLAZGO FORÁNEO"));
        assertTrue(guardada.getObservacion().contains("U.E. Bolívar"));

        ArgumentCaptor<BitacoraCreateDTO> bitacoraCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService, times(1)).registrarEvento(bitacoraCaptor.capture());
        assertEquals("INSPECCION_HALLAZGO_OTRA_UE", bitacoraCaptor.getValue().getAccionRealizada());
        assertTrue(bitacoraCaptor.getValue().getDetalleCambio().contains("HALLAZGO FORÁNEO"));
        assertTrue(bitacoraCaptor.getValue().getDetalleCambio().contains("U.E. Bolívar"));

        verify(notificacionService, atLeastOnce()).crearNotificacion(argThat((NotificacionCreateDTO n) ->
                Integer.valueOf(1).equals(n.getRolDestino())));
    }

    @Test
    void testEscaneoActivoDadoDeBaja_PersisteSinRollbackRegistraAuditoriaYNotificaUbm() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ueA));
        when(activoFijoRepository.findByCodigoPatrimonial("100000000000303")).thenReturn(Optional.of(activoDadoDeBaja));
        when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(303)).thenReturn(Optional.empty());
        when(verificacionRepository
                .findFirstByActivo_IdActivoAndUsuarioVerificador_IdUsuarioAndSieInfraestructura_IdSieInfraestructuraAndFechaVerificacionAfterOrderByFechaVerificacionDesc(
                        eq(303), eq(1), eq(1), any(LocalDateTime.class)))
                .thenReturn(Optional.empty());
        when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
            VerificacionPerimetral v = inv.getArgument(0);
            v.setIdVerificacion(701);
            return v;
        });

        EscaneoLibreRequestDTO req = new EscaneoLibreRequestDTO();
        req.setCodigoPatrimonial("100000000000303");
        req.setLatitud(-16.4957);
        req.setLongitud(-68.1190);
        req.setIdUeInspeccion(1);
        req.setRegistrarVerificacion(true);

        EscaneoLibreResponseDTO resp = service.escaneoLibre(req, 1);

        assertTrue(Boolean.TRUE.equals(resp.getVerificacionRegistrada()));
        assertEquals(701, resp.getIdVerificacionRegistrada());
        assertEquals("ACTIVO_DADO_DE_BAJA", resp.getTipoHallazgo());

        ArgumentCaptor<VerificacionPerimetral> captor = ArgumentCaptor.forClass(VerificacionPerimetral.class);
        verify(verificacionRepository, times(1)).save(captor.capture());
        assertEquals("ACTIVO_DADO_DE_BAJA", captor.getValue().getTipoDiscrepancia());

        ArgumentCaptor<BitacoraCreateDTO> bitacoraCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService, times(1)).registrarEvento(bitacoraCaptor.capture());
        assertEquals("INSPECCION_HALLAZGO_BAJA", bitacoraCaptor.getValue().getAccionRealizada());

        verify(notificacionService, atLeastOnce()).crearNotificacion(argThat((NotificacionCreateDTO n) ->
                Integer.valueOf(1).equals(n.getRolDestino())));
    }

    @Test
    void testDobleLecturaEn30Segundos_NoDuplicaVerificacion() {
        VerificacionPerimetral previa = new VerificacionPerimetral();
        previa.setIdVerificacion(888);
        previa.setActivo(activoUeA);
        previa.setUsuarioVerificador(directorUeA);
        previa.setSieInfraestructura(predioA);
        previa.setFechaVerificacion(LocalDateTime.now().minusSeconds(5));

        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUeA));
        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ueA));
        when(activoFijoRepository.findByCodigoPatrimonial("100000000000017")).thenReturn(Optional.of(activoUeA));
        when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(101)).thenReturn(Optional.of(previa));
        when(verificacionRepository
                .findFirstByActivo_IdActivoAndUsuarioVerificador_IdUsuarioAndSieInfraestructura_IdSieInfraestructuraAndFechaVerificacionAfterOrderByFechaVerificacionDesc(
                        eq(101), eq(40), eq(1), any(LocalDateTime.class)))
                .thenReturn(Optional.of(previa));

        EscaneoLibreRequestDTO req = new EscaneoLibreRequestDTO();
        req.setCodigoPatrimonial("100000000000017");
        req.setLatitud(-16.4957);
        req.setLongitud(-68.1190);
        req.setIdUeInspeccion(1);
        req.setRegistrarVerificacion(true);

        EscaneoLibreResponseDTO resp = service.escaneoLibre(req, 40);

        assertTrue(Boolean.TRUE.equals(resp.getVerificacionRegistrada()));
        assertEquals(888, resp.getIdVerificacionRegistrada());
        assertTrue(resp.isDuplicadoReciente());
        verify(verificacionRepository, never()).save(any(VerificacionPerimetral.class));
    }

    @Test
    void testAntiIdor_DirectorNoPuedeInspeccionarOtraUe() {
        when(usuarioRepository.findById(40)).thenReturn(Optional.of(directorUeA));
        when(activoFijoRepository.findByCodigoPatrimonial("100000000000202")).thenReturn(Optional.of(activoUeB));
        when(unidadEducativaRepository.findById(2)).thenReturn(Optional.of(ueB));

        EscaneoLibreRequestDTO req = new EscaneoLibreRequestDTO();
        req.setCodigoPatrimonial("100000000000202");
        req.setIdUeInspeccion(2);

        assertThrows(SecurityException.class, () -> service.escaneoLibre(req, 40));
        verify(verificacionRepository, never()).save(any(VerificacionPerimetral.class));
    }
}
