package bo.gob.lapaz.geopatedu.inspeccion.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inspeccion.dto.DiscrepanciasUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.RegistrarInspeccionAmbienteRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResultadoInspeccionAmbienteDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.entity.VerificacionPerimetral;
import bo.gob.lapaz.geopatedu.inspeccion.repository.VerificacionPerimetralRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import com.lowagie.text.pdf.PdfDictionary;
import com.lowagie.text.pdf.PdfName;
import com.lowagie.text.pdf.PdfObject;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.PdfStream;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InspeccionPerimetralModulo13ServiceTest {

    private static final String POLIGONO_PREDIO_1 =
            "POLYGON((-68.1200 -16.4950, -68.1180 -16.4950, -68.1180 -16.4965, -68.1200 -16.4965, -68.1200 -16.4950))";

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

    private SieInfraestructura predio1;
    private SieInfraestructura predio2;
    private UnidadEducativa ueManana;
    private UnidadEducativa ueTarde;
    private UnidadEducativa uePredio2;
    private Ambiente aulaExclusivaTarde;
    private Ambiente aulaExclusivaManana;
    private ActivoFijo activoPredio1;
    private Usuario adminUbm;
    private Usuario directorManana;
    private Usuario directorPredio2;

    @BeforeEach
    void setUp() {
        service.setPostGisDisponibleForTest(false);

        predio1 = new SieInfraestructura();
        predio1.setIdSieInfraestructura(1);
        predio1.setCodigoSieInfraestructura("80730001");
        predio1.setNombreEdificio("Módulo Escolar Copacabana");
        predio1.setAreaPoligonoGps(POLIGONO_PREDIO_1);

        predio2 = new SieInfraestructura();
        predio2.setIdSieInfraestructura(2);
        predio2.setCodigoSieInfraestructura("80730002");
        predio2.setNombreEdificio("Edificio Escolar Bolívar");
        predio2.setAreaPoligonoGps(POLIGONO_PREDIO_1);

        ueManana = new UnidadEducativa();
        ueManana.setIdUe(10);
        ueManana.setNombreColegio("U.E. Copacabana Mañana");
        ueManana.setCodigoSieAcademico("80731111");
        ueManana.setTurno(1);
        ueManana.setSieInfraestructura(predio1);
        ueManana.setUsuarioDirectorTitularActual(4);

        ueTarde = new UnidadEducativa();
        ueTarde.setIdUe(11);
        ueTarde.setNombreColegio("U.E. Copacabana Tarde");
        ueTarde.setCodigoSieAcademico("80732222");
        ueTarde.setTurno(2);
        ueTarde.setSieInfraestructura(predio1);
        ueTarde.setUsuarioDirectorTitularActual(14);

        uePredio2 = new UnidadEducativa();
        uePredio2.setIdUe(20);
        uePredio2.setNombreColegio("U.E. Bolívar");
        uePredio2.setCodigoSieAcademico("80733333");
        uePredio2.setTurno(1);
        uePredio2.setSieInfraestructura(predio2);
        uePredio2.setUsuarioDirectorTitularActual(24);

        aulaExclusivaManana = new Ambiente();
        aulaExclusivaManana.setIdAmbiente(101);
        aulaExclusivaManana.setNombreAmbiente("Dirección Turno Mañana");
        aulaExclusivaManana.setTipoUso(1);
        aulaExclusivaManana.setSieInfraestructura(predio1);
        aulaExclusivaManana.setUnidadEducativa(ueManana);

        aulaExclusivaTarde = new Ambiente();
        aulaExclusivaTarde.setIdAmbiente(102);
        aulaExclusivaTarde.setNombreAmbiente("Dirección Turno Tarde");
        aulaExclusivaTarde.setTipoUso(1);
        aulaExclusivaTarde.setSieInfraestructura(predio1);
        aulaExclusivaTarde.setUnidadEducativa(ueTarde);

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(1);
        cat.setNombreBien("Computadora de Escritorio");
        cat.setCategoria(2);

        activoPredio1 = new ActivoFijo();
        activoPredio1.setIdActivo(501);
        activoPredio1.setCodigoPatrimonial("100000000000501");
        activoPredio1.setCatalogoBien(cat);
        activoPredio1.setAmbiente(aulaExclusivaManana);
        activoPredio1.setEstadoFisico(1);
        activoPredio1.setEstadoLegal(1);
        activoPredio1.setEsOperativo(true);
        activoPredio1.setMarcaBaja(false);

        adminUbm = new Usuario();
        adminUbm.setIdUsuario(1);
        adminUbm.setRol(1);
        adminUbm.setNombres("Admin");
        adminUbm.setApellidos("UBM");
        adminUbm.setMarcaBaja(false);

        directorManana = new Usuario();
        directorManana.setIdUsuario(4);
        directorManana.setRol(4);
        directorManana.setNombres("Carlos");
        directorManana.setApellidos("Mendoza");
        directorManana.setMarcaBaja(false);
        directorManana.setUnidadEducativa(ueManana);

        directorPredio2 = new Usuario();
        directorPredio2.setIdUsuario(24);
        directorPredio2.setRol(4);
        directorPredio2.setNombres("Lucia");
        directorPredio2.setApellidos("Quispe");
        directorPredio2.setMarcaBaja(false);
        directorPredio2.setUnidadEducativa(uePredio2);
    }

    @Test
    void testOperadorInactivoORol2Legado_RechazadoConSecurityException() {
        Usuario inactivo = new Usuario();
        inactivo.setIdUsuario(99);
        inactivo.setRol(4);
        inactivo.setMarcaBaja(true);
        inactivo.setUnidadEducativa(ueManana);

        Usuario rol2Legado = new Usuario();
        rol2Legado.setIdUsuario(2);
        rol2Legado.setRol(2);
        rol2Legado.setMarcaBaja(false);

        when(usuarioRepository.findById(99)).thenReturn(Optional.of(inactivo));
        when(usuarioRepository.findById(2)).thenReturn(Optional.of(rol2Legado));

        assertThrows(SecurityException.class, () -> service.escaneoLibre(
                EscaneoLibreRequestDTO.builder().codigoPatrimonial("100000000000501").build(), 99));

        assertThrows(SecurityException.class, () -> service.escaneoLibre(
                EscaneoLibreRequestDTO.builder().codigoPatrimonial("100000000000501").build(), 2));

        assertThrows(SecurityException.class, () -> service.obtenerResumenUe(10, 2));
    }

    @Test
    void testDirectorSalienteConRelevoEnValidacionUbm_AutorizadoEnPredioSaliente() {
        RelevoCustodia relevo = new RelevoCustodia();
        relevo.setDirectorSaliente(directorPredio2);
        relevo.setUnidadEducativa(ueManana);
        relevo.setEstadoRelevo("EN_VALIDACION_UBM");

        when(usuarioRepository.findById(24)).thenReturn(Optional.of(directorPredio2));
        when(sieInfraestructuraRepository.findById(1)).thenReturn(Optional.of(predio1));
        when(relevoCustodiaRepository.findByUsuarioParticipante(24)).thenReturn(List.of(relevo));

        ValidarUbicacionResponseDTO res = service.validarUbicacion(
                ValidarUbicacionRequestDTO.builder()
                        .idSieInfraestructura(1)
                        .latitud(-16.4957)
                        .longitud(-68.1190)
                        .build(),
                24);

        assertNotNull(res);
        assertTrue(res.getDentroPerimetro());
    }

    @Test
    void testEscaneoLibreActivoDeOtroEdificio_DetectaOtraUeEdificioSinSecurityException() {
        when(usuarioRepository.findById(24)).thenReturn(Optional.of(directorPredio2));
        when(activoFijoRepository.findByCodigoPatrimonial("100000000000501")).thenReturn(Optional.of(activoPredio1));
        when(sieInfraestructuraRepository.findById(2)).thenReturn(Optional.of(predio2));
        when(verificacionRepository.findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(501)).thenReturn(Optional.empty());
        when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
            VerificacionPerimetral v = inv.getArgument(0);
            v.setIdVerificacion(900);
            return v;
        });
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorManana));

        EscaneoLibreResponseDTO res = service.escaneoLibre(
                EscaneoLibreRequestDTO.builder()
                        .codigoPatrimonial("100000000000501")
                        .idSieInfraestructuraInspeccion(2)
                        .latitud(-16.4957)
                        .longitud(-68.1190)
                        .registrarVerificacion(true)
                        .build(),
                24);

        assertNotNull(res);
        assertFalse(Boolean.TRUE.equals(res.getPerteneceUe()));
        assertEquals("OTRA_UE_EDIFICIO", res.getTipoDiscrepancia());
        assertTrue(Boolean.TRUE.equals(res.getVerificacionRegistrada()));
    }

    @Test
    void testListarDiscrepanciasUbicacion_PopulaIdActivo() {
        VerificacionPerimetral v = VerificacionPerimetral.builder()
                .idVerificacion(77)
                .activo(activoPredio1)
                .sieInfraestructura(predio2)
                .ambienteRegistrado(aulaExclusivaManana)
                .usuarioVerificador(adminUbm)
                .perteneceUe(false)
                .tipoDiscrepancia("OTRA_UE_EDIFICIO")
                .lugarHallazgo("Hallado en Edificio Escolar Bolívar")
                .dentroPerimetro(false)
                .fechaVerificacion(LocalDateTime.now())
                .build();

        when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
        when(verificacionRepository.findByPerteneceUeFalseOrderByFechaVerificacionDesc()).thenReturn(List.of(v));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorManana));

        DiscrepanciasUbicacionResponseDTO res = service.listarDiscrepanciasUbicacion(null, null, null, null, 1);

        assertEquals(1, res.getTotalDiscrepancias());
        assertEquals(501, res.getDiscrepancias().get(0).getIdActivo());
    }

    @Test
    void testAulaExclusivaOtroTurnoEnMismoEdificio_BloqueadaParaDirectorOtroTurno() {
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorManana));
        when(ambienteRepository.findById(102)).thenReturn(Optional.of(aulaExclusivaTarde));
        when(relevoCustodiaRepository.findByUsuarioParticipante(4)).thenReturn(Collections.emptyList());

        assertThrows(SecurityException.class, () -> service.obtenerPadronAmbiente(102, 4));
    }

    @Test
    void testRegistrarInspeccionAmbiente_RegistraBitacoraAuditoriaLegible() {
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorManana));
        when(ambienteRepository.findById(101)).thenReturn(Optional.of(aulaExclusivaManana));
        when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(101)).thenReturn(List.of(activoPredio1));
        when(verificacionRepository.save(any(VerificacionPerimetral.class))).thenAnswer(inv -> {
            VerificacionPerimetral v = inv.getArgument(0);
            v.setIdVerificacion(888);
            return v;
        });

        ResultadoInspeccionAmbienteDTO res = service.registrarInspeccionAmbiente(
                101,
                RegistrarInspeccionAmbienteRequestDTO.builder()
                        .latitud(-16.4957)
                        .longitud(-68.1190)
                        .precisionGpsM(6.0)
                        .codigosEscaneados(List.of("100000000000501"))
                        .observacion("Control trimestral aula")
                        .build(),
                4);

        assertNotNull(res);
        assertEquals(1, res.getTotalVerificadosEnAula());

        ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
        verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
        BitacoraCreateDTO logDto = captor.getValue();
        assertEquals("INSPECCION_PERIMETRAL_AMBIENTE", logDto.getAccionRealizada());
        assertEquals("verificaciones_perimetrales", logDto.getTablaAfectada());
        assertEquals(888, logDto.getIdRegistroAfectado());
        assertNotNull(logDto.getDetalleCambio());
        assertTrue(logDto.getDetalleCambio().contains("Dirección Turno Mañana"));
    }

    @Test
    void testGenerarConstanciaPdfAmbiente_ContieneLogosSieNormativaYFirmas() throws Exception {
        VerificacionPerimetral v = VerificacionPerimetral.builder()
                .idVerificacion(33)
                .activo(activoPredio1)
                .sieInfraestructura(predio1)
                .ambienteEscaneado(aulaExclusivaManana)
                .ambienteRegistrado(aulaExclusivaManana)
                .usuarioVerificador(directorManana)
                .modoEscaneo("AMBIENTE")
                .latitud(-16.4957)
                .longitud(-68.1190)
                .distanciaPerimetroM(3.5)
                .dentroPerimetro(true)
                .coincideAmbiente(true)
                .fechaVerificacion(LocalDateTime.now())
                .build();

        when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorManana));
        when(ambienteRepository.findById(101)).thenReturn(Optional.of(aulaExclusivaManana));
        when(activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(101)).thenReturn(List.of(activoPredio1));
        when(verificacionRepository.findTop50ByAmbienteEscaneado_IdAmbienteOrderByFechaVerificacionDesc(101)).thenReturn(List.of(v));

        byte[] pdf = service.generarConstanciaPdfAmbiente(101, 4);

        assertNotNull(pdf);
        try (PdfReader reader = new PdfReader(pdf)) {
            assertEquals(2, contarImagenes(reader, 1), "Debe incrustar los 2 logos oficiales GAMLP");
            String texto = new PdfTextExtractor(reader).getTextFromPage(1).replaceAll("\\s+", " ");
            assertTrue(texto.contains("UNIDAD DE BIENES MUEBLES (UBM)"));
            assertTrue(texto.contains("80730001"), "Debe incluir SIE Infraestructura");
            assertTrue(texto.contains("80731111"), "Debe incluir SIE Académico");
            assertTrue(texto.contains("0181") && texto.contains("1178"), "Debe incluir normativa D.S. 0181 y Ley 1178");
            assertTrue(texto.contains("VERIFICADOR") && texto.contains("DIRECTOR"), "Debe incluir bloque de firmas");
        }
    }

    private int contarImagenes(PdfReader reader, int pageNum) {
        PdfDictionary page = reader.getPageN(pageNum);
        PdfDictionary resources = page.getAsDict(PdfName.RESOURCES);
        PdfDictionary xObjects = resources != null ? resources.getAsDict(PdfName.XOBJECT) : null;
        if (xObjects == null) {
            return 0;
        }
        int count = 0;
        for (PdfName key : xObjects.getKeys()) {
            PdfObject obj = xObjects.getDirectObject(key);
            if (obj instanceof PdfStream stream && PdfName.IMAGE.equals(stream.getAsName(PdfName.SUBTYPE))) {
                count++;
            }
        }
        return count;
    }
}
