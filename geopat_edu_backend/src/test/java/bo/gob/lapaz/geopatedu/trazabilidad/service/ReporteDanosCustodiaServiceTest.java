package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VistoBuenoDirectorDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReporteDanosCustodiaServiceTest {

    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;

    @Mock
    private DocumentoAdjuntoTramiteRepository documentoAdjuntoTramiteRepository;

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
    private ResolutorCustodioService resolutorCustodioService;

    @InjectMocks
    private MovimientoTrazabilidadServiceImpl service;

    private byte[] pdfValidoBytes;
    private ActivoFijo activoEnAulaCompartida;
    private Ambiente aulaCompartida;
    private SieInfraestructura infraCompartida;
    private UnidadEducativa ueManana;
    private UnidadEducativa ueNoche;
    private Usuario directorMananaCustodio;
    private Usuario directorNocheNoCustodio;
    private Usuario usuarioSecretaria;
    private Usuario usuarioConserje;

    @BeforeEach
    void setUp() {
        pdfValidoBytes = "%PDF-1.4 Mock valid content for PDF testing".getBytes(StandardCharsets.UTF_8);

        infraCompartida = new SieInfraestructura();
        infraCompartida.setIdSieInfraestructura(1);
        infraCompartida.setNombreEdificio("Edificio Escolar Central");

        ueManana = new UnidadEducativa();
        ueManana.setIdUe(10);
        ueManana.setNombreColegio("Colegio Nacional Simón Bolívar - Turno Mañana");
        ueManana.setTurno(1); // 1 = Mañana
        ueManana.setSieInfraestructura(infraCompartida);

        ueNoche = new UnidadEducativa();
        ueNoche.setIdUe(20);
        ueNoche.setNombreColegio("Colegio Nacional Simón Bolívar - Turno Noche");
        ueNoche.setTurno(3); // 3 = Noche
        ueNoche.setSieInfraestructura(infraCompartida);

        directorMananaCustodio = new Usuario();
        directorMananaCustodio.setIdUsuario(4);
        directorMananaCustodio.setNombres("Víctor");
        directorMananaCustodio.setApellidos("Morales");
        directorMananaCustodio.setRol(4);
        directorMananaCustodio.setUnidadEducativa(ueManana);

        directorNocheNoCustodio = new Usuario();
        directorNocheNoCustodio.setIdUsuario(14);
        directorNocheNoCustodio.setNombres("Elena");
        directorNocheNoCustodio.setApellidos("Choque");
        directorNocheNoCustodio.setRol(4);
        directorNocheNoCustodio.setUnidadEducativa(ueNoche);

        usuarioSecretaria = new Usuario();
        usuarioSecretaria.setIdUsuario(5);
        usuarioSecretaria.setNombres("Patricia");
        usuarioSecretaria.setApellidos("Mamani");
        usuarioSecretaria.setRol(5); // Secretaría
        usuarioSecretaria.setUnidadEducativa(ueManana);

        usuarioConserje = new Usuario();
        usuarioConserje.setIdUsuario(6);
        usuarioConserje.setNombres("Ramiro");
        usuarioConserje.setApellidos("Quispe");
        usuarioConserje.setRol(6); // Conserje
        usuarioConserje.setUnidadEducativa(ueManana);

        aulaCompartida = new Ambiente();
        aulaCompartida.setIdAmbiente(101);
        aulaCompartida.setNombreAmbiente("Aula 101 - Multiuso");
        aulaCompartida.setTipoUso(2); // 2 = Compartido
        aulaCompartida.setSieInfraestructura(infraCompartida);

        CatalogoBien bien = new CatalogoBien();
        bien.setIdCatalogo(1);
        bien.setNombreBien("Pupitre Unipersonal Metálico");

        activoEnAulaCompartida = new ActivoFijo();
        activoEnAulaCompartida.setIdActivo(101);
        activoEnAulaCompartida.setCodigoPatrimonial("100000000000101");
        activoEnAulaCompartida.setAmbiente(aulaCompartida);
        activoEnAulaCompartida.setCatalogoBien(bien);
        activoEnAulaCompartida.setUsuarioCustodio(4); // Custodio nominal es Director Mañana (4)
        activoEnAulaCompartida.setEstadoFisico(2); // Regular
        activoEnAulaCompartida.setEsOperativo(true);
        activoEnAulaCompartida.setEstadoLegal(1); // Vigente
    }

    @Test
    @DisplayName("Director turno Noche no custodio PUEDE registrar reporte de dano en estado 1 sin PDF inicial (sin remitir a UBM)")
    void testReportarDano_DirectorTurnoNocheNoCustodio_RegistraEnEstado1SinPdf() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(101)
                .usuarioReporto(14) // Elena Choque (Turno Noche, no custodio)
                .nuevoEstadoFisico(3) // Malo
                .esOperativo(false)
                .observacion("Soldadura partida en pata delantera derecha en aula multiuso")
                .evidenciaFoto("data:image/jpeg;base64,mockFotoBase64")
                .esDirectorCustodio(false)
                .build();

        when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activoEnAulaCompartida));
        when(usuarioRepository.findById(14)).thenReturn(Optional.of(directorNocheNoCustodio));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ueManana, ueNoche));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 10))
                .thenReturn(List.of(directorMananaCustodio));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 20))
                .thenReturn(List.of(directorNocheNoCustodio));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
            HistorialMovimiento m = i.getArgument(0);
            m.setIdMovimiento(201);
            return m;
        });

        HistorialMovimientoDTO resultado = service.reportarDanoActivo(dto);

        assertNotNull(resultado);
        assertEquals(201, resultado.getIdMovimiento());
        assertEquals(1, resultado.getEstadoMovimiento()); // Permanece en estado 1 para revision directiva
        assertEquals(3, activoEnAulaCompartida.getEstadoFisico());
        assertEquals(false, activoEnAulaCompartida.getEsOperativo());
        verify(activoFijoRepository).save(activoEnAulaCompartida);
    }

    @Test
    @DisplayName("Director turno Noche no custodio PUEDE registrar reporte de dano en estado 1 adjuntando PDF inicial (sin remitir a UBM)")
    void testReportarDano_DirectorTurnoNocheNoCustodio_RegistraEnEstado1ConPdfInicial() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(101)
                .usuarioReporto(14) // Elena Choque (Turno Noche, no custodio)
                .nuevoEstadoFisico(4) // Muy Malo / Baja
                .esOperativo(false)
                .observacion("Estructura metalica colapsada sin posibilidad de reparacion")
                .evidenciaFoto("data:image/jpeg;base64,mockFotoBase64")
                .esDirectorCustodio(false)
                .archivoExpedientePdf(pdfValidoBytes)
                .nombreArchivoExpedientePdf("informe_dano_inicial.pdf")
                .build();

        when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activoEnAulaCompartida));
        when(usuarioRepository.findById(14)).thenReturn(Optional.of(directorNocheNoCustodio));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ueManana, ueNoche));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 10))
                .thenReturn(List.of(directorMananaCustodio));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 20))
                .thenReturn(List.of(directorNocheNoCustodio));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
            HistorialMovimiento m = i.getArgument(0);
            m.setIdMovimiento(202);
            return m;
        });

        HistorialMovimientoDTO resultado = service.reportarDanoActivo(dto);

        assertNotNull(resultado);
        assertEquals(202, resultado.getIdMovimiento());
        assertEquals(1, resultado.getEstadoMovimiento()); // Estado 1 (no remitido a UBM)
        assertTrue(Boolean.TRUE.equals(resultado.getTieneExpedientePdf()));
        assertEquals("informe_dano_inicial.pdf", resultado.getExpedienteNombreArchivo());
    }

    @Test
    @DisplayName("Director no custodio recibe SecurityException (HTTP 403) si intenta emitir VoBo directivo hacia UBM (1 -> 3)")
    void testProcesarVistoBuenoDirector_DirectorNoCustodio_LanzaSecurityException() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(203);
        mov.setActivoFijo(activoEnAulaCompartida);
        mov.setAmbienteOrigen(aulaCompartida);
        mov.setEstadoMovimiento(1); // En revision directiva

        when(historialMovimientoRepository.findById(203)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(14)).thenReturn(Optional.of(directorNocheNoCustodio));

        VistoBuenoDirectorDTO dtoVoBo = VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(14) // Director Noche (no custodio de este activo)
                .accion("SOLICITAR_BAJA_UBM")
                .observacionesDirectivas("Intento de remitir a UBM por director no custodio")
                .build();

        SecurityException ex = assertThrows(SecurityException.class, () ->
                service.procesarVistoBuenoDirector(203, dtoVoBo)
        );

        assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.", ex.getMessage());
    }

    @Test
    @DisplayName("Director no custodio recibe SecurityException (HTTP 403) si intenta subsanar tramite observado (5 -> 3)")
    void testSubsanacionDirector_DirectorNoCustodio_LanzaSecurityException() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(204);
        mov.setActivoFijo(activoEnAulaCompartida);
        mov.setAmbienteOrigen(aulaCompartida);
        mov.setEstadoMovimiento(5); // Estado 5: Observado por UBM

        when(historialMovimientoRepository.findById(204)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(14)).thenReturn(Optional.of(directorNocheNoCustodio));

        VistoBuenoDirectorDTO dtoSubsanacion = VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(14)
                .accion("SOLICITAR_BAJA_UBM")
                .observacionesDirectivas("Intento de subsanar por director ajeno a la custodia")
                .archivoExpedientePdf(pdfValidoBytes)
                .build();

        SecurityException ex = assertThrows(SecurityException.class, () ->
                service.procesarVistoBuenoDirector(204, dtoSubsanacion)
        );

        assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.", ex.getMessage());
    }

    @Test
    @DisplayName("Secretaria (Rol 5) PUEDE registrar reporte de dano en estado 1")
    void testReportarDano_Secretaria_RegistraEnEstado1() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(101)
                .usuarioReporto(5) // Secretaria
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Reporte redactado por secretaria segun queja docente")
                .evidenciaFoto("data:image/jpeg;base64,mockFotoSecretaria")
                .build();

        when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activoEnAulaCompartida));
        when(usuarioRepository.findById(5)).thenReturn(Optional.of(usuarioSecretaria));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ueManana, ueNoche));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 10))
                .thenReturn(List.of(directorMananaCustodio));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 20))
                .thenReturn(List.of(directorNocheNoCustodio));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
            HistorialMovimiento m = i.getArgument(0);
            m.setIdMovimiento(205);
            return m;
        });

        HistorialMovimientoDTO resultado = service.reportarDanoActivo(dto);

        assertNotNull(resultado);
        assertEquals(205, resultado.getIdMovimiento());
        assertEquals(1, resultado.getEstadoMovimiento());
    }

    @Test
    @DisplayName("Conserje (Rol 6) PUEDE registrar reporte de dano en estado 1")
    void testReportarDano_Conserje_RegistraEnEstado1() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(101)
                .usuarioReporto(6) // Conserje
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Dano constatado durante la ronda de limpieza nocturna")
                .evidenciaFoto("data:image/jpeg;base64,mockFotoConserje")
                .build();

        when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activoEnAulaCompartida));
        when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));
        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(1))
                .thenReturn(List.of(ueManana, ueNoche));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 10))
                .thenReturn(List.of(directorMananaCustodio));
        when(usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, 20))
                .thenReturn(List.of(directorNocheNoCustodio));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
            HistorialMovimiento m = i.getArgument(0);
            m.setIdMovimiento(206);
            return m;
        });

        HistorialMovimientoDTO resultado = service.reportarDanoActivo(dto);

        assertNotNull(resultado);
        assertEquals(206, resultado.getIdMovimiento());
        assertEquals(1, resultado.getEstadoMovimiento());
    }

    @Test
    @DisplayName("Reporte con archivo PDF de 0 bytes lanza IllegalArgumentException (HTTP 400)")
    void testReportarDano_PdfVacio_LanzaIllegalArgumentException() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(101)
                .usuarioReporto(14)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Intento con archivo PDF vacio de 0 bytes")
                .evidenciaFoto("data:image/jpeg;base64,mockFoto")
                .archivoExpedientePdf(new byte[0])
                .nombreArchivoExpedientePdf("archivo_vacio.pdf")
                .build();

        when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activoEnAulaCompartida));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.reportarDanoActivo(dto)
        );

        assertEquals("El archivo PDF del expediente está vacío (0 bytes)", ex.getMessage());
    }

    @Test
    @DisplayName("Reporte con archivo no PDF (sin cabecera %PDF-) lanza IllegalArgumentException (HTTP 400)")
    void testReportarDano_PdfSinCabeceraMagica_LanzaIllegalArgumentException() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(101)
                .usuarioReporto(14)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Intento con archivo corrupto sin cabecera PDF")
                .evidenciaFoto("data:image/jpeg;base64,mockFoto")
                .archivoExpedientePdf("ESTE_NO_ES_UN_PDF_VALIDO".getBytes(StandardCharsets.UTF_8))
                .nombreArchivoExpedientePdf("archivo_corrupto.pdf")
                .build();

        when(activoFijoRepository.findById(101)).thenReturn(Optional.of(activoEnAulaCompartida));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.reportarDanoActivo(dto)
        );

        assertEquals("El archivo debe ser un documento PDF válido (cabecera %PDF no encontrada)", ex.getMessage());
    }
}
