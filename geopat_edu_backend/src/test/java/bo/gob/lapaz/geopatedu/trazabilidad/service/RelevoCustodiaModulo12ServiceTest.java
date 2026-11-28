package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelevoCustodiaModulo12ServiceTest {

    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;
    @Mock
    private ActivoFijoRepository activoFijoRepository;
    @Mock
    private AmbienteRepository ambienteRepository;
    @Mock
    private SieInfraestructuraService sieInfraestructuraService;
    @Mock
    private NotificacionService notificacionService;
    @Mock
    private BitacoraAuditoriaService bitacoraAuditoriaService;
    @Mock
    private UnidadEducativaRepository unidadEducativaRepository;
    @Mock
    private UsuarioRepository usuarioRepository;
    @Mock
    private GeneradorPdfService generadorPdfService;
    @Mock
    private DeclaracionJuradaRepository declaracionJuradaRepository;
    @Mock
    private RelevoCustodiaRepository relevoCustodiaRepository;
    @Mock
    private DocumentoAdjuntoTramiteRepository documentoAdjuntoTramiteRepository;
    @Mock
    private TransferenciaCustodiaRepository transferenciaCustodiaRepository;
    @Mock
    private ConceptoRepository conceptoRepository;

    @InjectMocks
    private MovimientoTrazabilidadServiceImpl service;

    private byte[] pdfValido;
    private Usuario ubm;
    private Usuario dirSaliente;
    private Usuario dirEntrante;
    private SieInfraestructura infra;
    private UnidadEducativa ue1;

    @BeforeEach
    void setUp() {
        pdfValido = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF".getBytes(StandardCharsets.US_ASCII);

        ubm = new Usuario();
        ubm.setIdUsuario(1);
        ubm.setRol(1);
        ubm.setMarcaBaja(false);
        ubm.setNombres("Elena");
        ubm.setApellidos("Paredes");

        infra = new SieInfraestructura();
        infra.setIdSieInfraestructura(10);
        infra.setCodigoSieInfraestructura("80730001");

        ue1 = new UnidadEducativa();
        ue1.setIdUe(1);
        ue1.setCodigoSieAcademico("80730001");
        ue1.setNombreColegio("U.E. Copacabana");
        ue1.setSieInfraestructura(infra);

        dirSaliente = new Usuario();
        dirSaliente.setIdUsuario(4);
        dirSaliente.setRol(4);
        dirSaliente.setMarcaBaja(false);
        dirSaliente.setNombres("Víctor");
        dirSaliente.setApellidos("Morales");
        dirSaliente.setUnidadEducativa(ue1);

        dirEntrante = new Usuario();
        dirEntrante.setIdUsuario(7);
        dirEntrante.setRol(4);
        dirEntrante.setMarcaBaja(false);
        dirEntrante.setNombres("Rolando");
        dirEntrante.setApellidos("Mendoza");
    }

    @Test
    void testIniciarRelevoCustodia_SalienteOEntranteInactivoORolInvalido_LanzaSecurityException() {
        Usuario secretaria = new Usuario();
        secretaria.setIdUsuario(5);
        secretaria.setRol(5);
        secretaria.setMarcaBaja(false);

        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirEntrante));

        IniciarRelevoDTO dtoRolMal = IniciarRelevoDTO.builder()
                .idUe(1)
                .idUsuarioSaliente(5)
                .idUsuarioEntrante(7)
                .build();
        assertThrows(SecurityException.class, () -> service.iniciarRelevoCustodia(dtoRolMal));

        dirEntrante.setMarcaBaja(true);
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
        IniciarRelevoDTO dtoInactivo = IniciarRelevoDTO.builder()
                .idUe(1)
                .idUsuarioSaliente(4)
                .idUsuarioEntrante(7)
                .build();
        assertThrows(SecurityException.class, () -> service.iniciarRelevoCustodia(dtoInactivo));
    }

    @Test
    void testIniciarRelevoCustodia_Exitoso_RegistraBitacoraCanonizadaEnTablaRelevosCustodia() {
        Ambiente aula = new Ambiente();
        aula.setIdAmbiente(101);
        aula.setUnidadEducativa(ue1);
        ActivoFijo a1 = new ActivoFijo();
        a1.setIdActivo(501);
        a1.setAmbiente(aula);
        a1.setUsuarioCustodio(4);
        a1.setEstadoLegal(1);

        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirEntrante));
        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(1), any())).thenReturn(false);
        when(relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(eq(7), any())).thenReturn(false);
        when(activoFijoRepository.findActivosExclusivosPorUe(1)).thenReturn(List.of(a1));
        when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenAnswer(inv -> {
            RelevoCustodia r = inv.getArgument(0);
            r.setIdRelevo(88);
            return r;
        });
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> {
            HistorialMovimiento m = inv.getArgument(0);
            m.setIdMovimiento(901);
            return m;
        });

        service.iniciarRelevoCustodia(IniciarRelevoDTO.builder()
                .idUe(1)
                .idUsuarioSaliente(4)
                .idUsuarioEntrante(7)
                .observaciones("Entrega formal")
                .build());

        ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
        assertEquals("INICIO_RELEVO_CUSTODIA", captor.getValue().getAccionRealizada());
        assertEquals("relevos_custodia", captor.getValue().getTablaAfectada());
        assertEquals(88, captor.getValue().getIdRegistroAfectado());
        assertTrue(captor.getValue().getDetalleCambio().contains("U.E. Copacabana"));
    }

    @Test
    void testSubirActaFirmadaRelevo_RechazaNoPdfYTamanoMayor15Mb() {
        byte[] noPdf = "esto no es un pdf".getBytes(StandardCharsets.UTF_8);
        assertThrows(IllegalArgumentException.class, () -> service.subirActaFirmadaRelevo(10, noPdf, 4));

        byte[] gigante = new byte[15 * 1024 * 1024 + 10];
        gigante[0] = '%';
        gigante[1] = 'P';
        gigante[2] = 'D';
        gigante[3] = 'F';
        gigante[4] = '-';
        assertThrows(IllegalArgumentException.class, () -> service.subirActaFirmadaRelevo(10, gigante, 4));
    }

    @Test
    void testSubirActaFirmadaRelevo_RechazaEstadosEnValidacionYAprobado_PermitePendienteYObservado() {
        RelevoCustodia relValidacion = RelevoCustodia.builder()
                .idRelevo(10)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .estadoRelevo("EN_VALIDACION_UBM")
                .build();
        when(historialMovimientoRepository.findById(10)).thenReturn(Optional.empty());
        when(relevoCustodiaRepository.findById(10)).thenReturn(Optional.of(relValidacion));

        assertThrows(IllegalStateException.class, () -> service.subirActaFirmadaRelevo(10, pdfValido, 4));

        relValidacion.setEstadoRelevo("APROBADO_FINAL");
        assertThrows(IllegalStateException.class, () -> service.subirActaFirmadaRelevo(10, pdfValido, 4));

        // En OBSERVADO_RECHAZADO SÍ permite volver a subir
        relValidacion.setEstadoRelevo("OBSERVADO_RECHAZADO");
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirEntrante));
        when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc()).thenReturn(List.of());
        when(historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3)).thenReturn(List.of());

        service.subirActaFirmadaRelevo(10, pdfValido, 7);

        assertEquals("EN_VALIDACION_UBM", relValidacion.getEstadoRelevo());
        assertArrayEquals(pdfValido, relValidacion.getDocumentoActa());
        verify(relevoCustodiaRepository).save(relValidacion);

        ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
        assertEquals("CARGA_ACTA_RELEVO", bitCaptor.getValue().getAccionRealizada());
        assertEquals("relevos_custodia", bitCaptor.getValue().getTablaAfectada());
        assertEquals(10, bitCaptor.getValue().getIdRegistroAfectado());
    }

    @Test
    void testSubirActaFirmadaRelevo_RechazaOperadorAjenoOInactivo() {
        RelevoCustodia rel = RelevoCustodia.builder()
                .idRelevo(12)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .estadoRelevo("PENDIENTE_FIRMA")
                .build();
        Usuario ajeno = new Usuario();
        ajeno.setIdUsuario(99);
        ajeno.setRol(4);
        ajeno.setMarcaBaja(false);

        when(historialMovimientoRepository.findById(12)).thenReturn(Optional.empty());
        when(relevoCustodiaRepository.findById(12)).thenReturn(Optional.of(rel));
        when(usuarioRepository.findById(99)).thenReturn(Optional.of(ajeno));

        assertThrows(SecurityException.class, () -> service.subirActaFirmadaRelevo(12, pdfValido, 99));
        verify(relevoCustodiaRepository, never()).save(any());
    }

    @Test
    void testResolverRelevoUbm_RechazaAutorizadorNuloInactivoONoRol1() {
        ResolucionRelevoDTO sinUsuario = ResolucionRelevoDTO.builder().aprobado(true).nroResolucion("RES-1").build();
        assertThrows(SecurityException.class, () -> service.resolverRelevoUbm(10, sinUsuario));

        ubm.setMarcaBaja(true);
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        ResolucionRelevoDTO ubmInactivo = ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1).aprobado(true).nroResolucion("RES-1").build();
        assertThrows(SecurityException.class, () -> service.resolverRelevoUbm(10, ubmInactivo));
    }

    @Test
    void testResolverRelevoUbm_RechazaDobleAprobacionSinPdfSinResolucionYObservarSinObservaciones() {
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));

        RelevoCustodia relAprobado = RelevoCustodia.builder()
                .idRelevo(20).unidadEducativa(ue1).directorSaliente(dirSaliente).directorEntrante(dirEntrante)
                .estadoRelevo("APROBADO_FINAL").documentoActa(pdfValido).build();
        when(historialMovimientoRepository.findById(20)).thenReturn(Optional.empty());
        when(relevoCustodiaRepository.findById(20)).thenReturn(Optional.of(relAprobado));

        ResolucionRelevoDTO dtoOk = ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1).aprobado(true).nroResolucion("RES-UBM-2026-020").observaciones("OK").build();
        assertThrows(IllegalStateException.class, () -> service.resolverRelevoUbm(20, dtoOk));

        // Sin PDF cargado
        relAprobado.setEstadoRelevo("EN_VALIDACION_UBM");
        relAprobado.setDocumentoActa(null);
        assertThrows(IllegalStateException.class, () -> service.resolverRelevoUbm(20, dtoOk));

        // Con PDF pero sin número de resolución
        relAprobado.setDocumentoActa(pdfValido);
        ResolucionRelevoDTO sinRes = ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1).aprobado(true).nroResolucion("   ").build();
        assertThrows(IllegalArgumentException.class, () -> service.resolverRelevoUbm(20, sinRes));

        // Observar sin observaciones
        ResolucionRelevoDTO sinObs = ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1).aprobado(false).observaciones("  ").build();
        assertThrows(IllegalArgumentException.class, () -> service.resolverRelevoUbm(20, sinObs));
    }

    @Test
    void testResolverRelevoUbm_RelevoDeReasignacionAlcance1_TransfiereSoloExclusivosSinTocarOtraUeYGeneraHistorial() {
        Ambiente aulaUe1 = new Ambiente();
        aulaUe1.setIdAmbiente(101);
        aulaUe1.setUnidadEducativa(ue1);
        aulaUe1.setTipoUso(1);

        ActivoFijo activoUe1 = new ActivoFijo();
        activoUe1.setIdActivo(1001);
        activoUe1.setAmbiente(aulaUe1);
        activoUe1.setUsuarioCustodio(4);
        activoUe1.setEstadoLegal(2);
        activoUe1.setMarcaBaja(false);

        // Activo de otra UE bajo custodia del mismo director saliente (NO debe tocarse)
        ActivoFijo activoOtraUe = new ActivoFijo();
        activoOtraUe.setIdActivo(2002);
        activoOtraUe.setUsuarioCustodio(4);
        activoOtraUe.setEstadoLegal(1);
        activoOtraUe.setMarcaBaja(false);

        RelevoCustodia relReasignacion = RelevoCustodia.builder()
                .idRelevo(30)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .tipoAlcance(1)
                .estadoRelevo("EN_VALIDACION_UBM")
                .documentoActa(pdfValido)
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirEntrante));
        when(historialMovimientoRepository.findById(30)).thenReturn(Optional.empty());
        when(relevoCustodiaRepository.findById(30)).thenReturn(Optional.of(relReasignacion));
        when(activoFijoRepository.findActivosExclusivosPorUe(1)).thenReturn(List.of(activoUe1));
        when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc()).thenReturn(List.of());
        when(historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3)).thenReturn(List.of());

        ResolucionRelevoDTO dto = ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1)
                .aprobado(true)
                .nroResolucion("RES-UBM-2026-REL-030")
                .observaciones("Homologado")
                .actaContrafirmadaBase64(java.util.Base64.getEncoder().encodeToString(pdfValido))
                .build();

        service.resolverRelevoUbm(30, dto);

        // Solo activoUe1 pasa al director entrante; activoOtraUe permanece intacto con custodio 4
        assertEquals(7, activoUe1.getUsuarioCustodio());
        assertEquals(1, activoUe1.getEstadoLegal());
        assertEquals(4, activoOtraUe.getUsuarioCustodio());
        verify(activoFijoRepository, never()).findActivosPorUeOCustodio(any(), any());
        verify(activoFijoRepository, never()).findActivosCompartidosPorInfraestructura(any());

        // Se crea HistorialMovimiento tipo 3 estado 4 sellado para trazabilidad histórica
        ArgumentCaptor<HistorialMovimiento> movCaptor = ArgumentCaptor.forClass(HistorialMovimiento.class);
        verify(historialMovimientoRepository, times(1)).save(movCaptor.capture());
        HistorialMovimiento movCreado = movCaptor.getValue();
        assertEquals(3, movCreado.getTipoMovimiento());
        assertEquals(4, movCreado.getEstadoMovimiento());
        assertEquals(4, movCreado.getUsuarioEmisor());
        assertEquals(7, movCreado.getUsuarioReceptor());
        assertEquals(1, movCreado.getUsuarioAutorizador());
        assertEquals("RES-UBM-2026-REL-030", movCreado.getNroResolucionRespaldo());
        assertTrue(Boolean.TRUE.equals(movCreado.getEstaSellado()));
        assertArrayEquals(pdfValido, movCreado.getDocumentoRespaldoSellado());

        ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
        assertEquals("APROBACION_RELEVO_UBM", bitCaptor.getValue().getAccionRealizada());
        assertEquals("relevos_custodia", bitCaptor.getValue().getTablaAfectada());
        assertEquals(30, bitCaptor.getValue().getIdRegistroAfectado());
    }

    @Test
    void testResolverRelevoUbm_RelevoDeReasignacionAlcance3_TransfiereExclusivosYCompartidosYGeneraHistorialSellado() {
        infra.setUeResponsable(ue1);
        ActivoFijo excl = new ActivoFijo();
        excl.setIdActivo(101);
        excl.setUsuarioCustodio(4);
        excl.setEstadoLegal(2);
        excl.setMarcaBaja(false);

        ActivoFijo comp = new ActivoFijo();
        comp.setIdActivo(102);
        comp.setUsuarioCustodio(4);
        comp.setEstadoLegal(2);
        comp.setMarcaBaja(false);

        RelevoCustodia rel = RelevoCustodia.builder()
                .idRelevo(31)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .tipoAlcance(3)
                .estadoRelevo("EN_VALIDACION_UBM")
                .documentoActa(pdfValido)
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirEntrante));
        when(historialMovimientoRepository.findById(31)).thenReturn(Optional.empty());
        when(relevoCustodiaRepository.findById(31)).thenReturn(Optional.of(rel));
        when(activoFijoRepository.findActivosExclusivosPorUe(1)).thenReturn(List.of(excl));
        when(activoFijoRepository.findActivosCompartidosPorInfraestructura(10)).thenReturn(List.of(comp));
        when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc()).thenReturn(List.of());
        when(historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3)).thenReturn(List.of());

        service.resolverRelevoUbm(31, ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1)
                .aprobado(true)
                .nroResolucion("RES-UBM-2026-REL-031")
                .observaciones("OK")
                .actaContrafirmadaBase64(java.util.Base64.getEncoder().encodeToString(pdfValido))
                .build());

        assertEquals(7, excl.getUsuarioCustodio());
        assertEquals(7, comp.getUsuarioCustodio());
        verify(historialMovimientoRepository, times(2)).save(any(HistorialMovimiento.class));
        assertEquals("APROBADO_FINAL", rel.getEstadoRelevo());
    }

    @Test
    void testResolverRelevoUbm_Observado_ActualizaEstadoYRegistraBitacoraObservacion() {
        RelevoCustodia rel = RelevoCustodia.builder()
                .idRelevo(35)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .tipoAlcance(1)
                .estadoRelevo("EN_VALIDACION_UBM")
                .documentoActa(pdfValido)
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(historialMovimientoRepository.findById(35)).thenReturn(Optional.empty());
        when(relevoCustodiaRepository.findById(35)).thenReturn(Optional.of(rel));
        when(activoFijoRepository.findActivosExclusivosPorUe(1)).thenReturn(List.of());
        when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc()).thenReturn(List.of());
        when(historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3)).thenReturn(List.of());

        service.resolverRelevoUbm(35, ResolucionRelevoDTO.builder()
                .idUsuarioUbm(1)
                .aprobado(false)
                .observaciones("Falta sello redondo del Director Entrante")
                .build());

        assertEquals("OBSERVADO_RECHAZADO", rel.getEstadoRelevo());
        ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
        assertEquals("OBSERVACION_RELEVO_UBM", bitCaptor.getValue().getAccionRealizada());
        assertEquals("relevos_custodia", bitCaptor.getValue().getTablaAfectada());
        assertEquals(35, bitCaptor.getValue().getIdRegistroAfectado());
    }

    @Test
    void testColisionIdMovimientoVsRelevo_NoCruzaConMovimientoTipo2YDescargaActaDesdeRelevoCustodia() {
        // Existe en historial_movimientos un traslado interno (tipo 2) con ID = 5 sin documento sellado
        HistorialMovimiento trasladoInterno = new HistorialMovimiento();
        trasladoInterno.setIdMovimiento(5);
        trasladoInterno.setTipoMovimiento(2);
        trasladoInterno.setEstadoMovimiento(4);
        trasladoInterno.setEstaSellado(false);

        // Y en relevos_custodia existe el expediente ID = 5 con su PDF firmado
        RelevoCustodia rel5 = RelevoCustodia.builder()
                .idRelevo(5)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .tipoAlcance(1)
                .estadoRelevo("PENDIENTE_FIRMA")
                .documentoActa(pdfValido)
                .build();

        when(historialMovimientoRepository.findById(5)).thenReturn(Optional.of(trasladoInterno));
        when(relevoCustodiaRepository.findById(5)).thenReturn(Optional.of(rel5));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
        when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc()).thenReturn(List.of());
        when(historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3)).thenReturn(List.of());

        // 1. subirActaFirmadaRelevo(5, ...) NO debe tocar el trasladoInterno (tipo 2)
        service.subirActaFirmadaRelevo(5, pdfValido, 4);
        verify(historialMovimientoRepository, never()).save(trasladoInterno);
        verify(relevoCustodiaRepository, atLeastOnce()).save(rel5);

        // 2. obtenerDocumentoSelladoMovimiento(5) devuelve el PDF desde relevos_custodia
        byte[] descargado = service.obtenerDocumentoSelladoMovimiento(5);
        assertNotNull(descargado);
        assertArrayEquals(pdfValido, descargado);
    }

    @Test
    void testSubirActaFirmadaRelevo_ColisionIdConRelevoAnteriorTipo3_PermiteSalienteEntranteYUbmYBloqueaAjeno() {
        // HistorialMovimiento tipo 3 antiguo con mismo ID=5 pero otros directores (80 -> 81)
        HistorialMovimiento relevoAntiguoAjeno = new HistorialMovimiento();
        relevoAntiguoAjeno.setIdMovimiento(5);
        relevoAntiguoAjeno.setTipoMovimiento(3);
        relevoAntiguoAjeno.setEstadoMovimiento(2);
        relevoAntiguoAjeno.setUsuarioEmisor(80);
        relevoAntiguoAjeno.setUsuarioReceptor(81);
        relevoAntiguoAjeno.setCodigoVerificacionUuid("UUID-OLD-80-81");

        // RelevoCustodia ID=5 creado por Reasignación Masiva (4 -> 7)
        RelevoCustodia relActual = RelevoCustodia.builder()
                .idRelevo(5)
                .unidadEducativa(ue1)
                .directorSaliente(dirSaliente)
                .directorEntrante(dirEntrante)
                .tipoAlcance(1)
                .estadoRelevo("PENDIENTE_FIRMA")
                .build();

        Usuario secretaria = new Usuario();
        secretaria.setIdUsuario(50);
        secretaria.setRol(5);
        secretaria.setMarcaBaja(false);

        Usuario conserje = new Usuario();
        conserje.setIdUsuario(60);
        conserje.setRol(6);
        conserje.setMarcaBaja(false);

        Usuario directorAjeno = new Usuario();
        directorAjeno.setIdUsuario(99);
        directorAjeno.setRol(4);
        directorAjeno.setMarcaBaja(false);

        when(historialMovimientoRepository.findById(5)).thenReturn(Optional.of(relevoAntiguoAjeno));
        when(relevoCustodiaRepository.findById(5)).thenReturn(Optional.of(relActual));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirSaliente));
        when(usuarioRepository.findById(7)).thenReturn(Optional.of(dirEntrante));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
        when(usuarioRepository.findById(50)).thenReturn(Optional.of(secretaria));
        when(usuarioRepository.findById(60)).thenReturn(Optional.of(conserje));
        when(usuarioRepository.findById(99)).thenReturn(Optional.of(directorAjeno));
        when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc()).thenReturn(List.of());
        when(historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3)).thenReturn(List.of());

        // 1. Director Saliente (ID 4) -> permitido
        service.subirActaFirmadaRelevo(5, pdfValido, 4);
        assertEquals("EN_VALIDACION_UBM", relActual.getEstadoRelevo());
        verify(historialMovimientoRepository, never()).save(relevoAntiguoAjeno);

        // 2. Director Entrante (ID 7) -> permitido
        relActual.setEstadoRelevo("PENDIENTE_FIRMA");
        service.subirActaFirmadaRelevo(5, pdfValido, 7);
        assertEquals("EN_VALIDACION_UBM", relActual.getEstadoRelevo());

        // 3. Admin UBM (ID 1) -> permitido
        relActual.setEstadoRelevo("OBSERVADO_RECHAZADO");
        service.subirActaFirmadaRelevo(5, pdfValido, 1);
        assertEquals("EN_VALIDACION_UBM", relActual.getEstadoRelevo());

        // 4. Secretaría (Rol 5), Conserje (Rol 6) y Director Ajeno (Rol 4) -> bloqueados (SecurityException -> 403)
        relActual.setEstadoRelevo("PENDIENTE_FIRMA");
        assertThrows(SecurityException.class, () -> service.subirActaFirmadaRelevo(5, pdfValido, 50));
        assertThrows(SecurityException.class, () -> service.subirActaFirmadaRelevo(5, pdfValido, 60));
        assertThrows(SecurityException.class, () -> service.subirActaFirmadaRelevo(5, pdfValido, 99));
    }
}
