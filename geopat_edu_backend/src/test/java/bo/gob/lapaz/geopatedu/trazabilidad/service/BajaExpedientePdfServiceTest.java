package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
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
import bo.gob.lapaz.geopatedu.trazabilidad.repository.EvidenciaDigitalRepository;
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
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BajaExpedientePdfServiceTest {

    @Mock
    private HistorialMovimientoRepository historialMovimientoRepository;

    @Mock
    private EvidenciaDigitalRepository evidenciaDigitalRepository;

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
    private ActivoFijo activo;
    private Ambiente ambiente;
    private UnidadEducativa ue;
    private Usuario usuarioDirector;
    private Usuario usuarioConserje;
    private Usuario usuarioUbm;
    private Usuario usuarioAjeno;

    @BeforeEach
    void setUp() {
        pdfValidoBytes = "%PDF-1.4 Mock Dossier Scanned Document Content".getBytes(StandardCharsets.UTF_8);

        ue = new UnidadEducativa();
        ue.setIdUe(10);
        ue.setNombreColegio("U.E. República de Cuba");
        ue.setCodigoSieAcademico("80730001");

        ambiente = new Ambiente();
        ambiente.setIdAmbiente(1);
        ambiente.setNombreAmbiente("Aula 101");
        ambiente.setUnidadEducativa(ue);
        ambiente.setTipoUso(1);

        CatalogoBien cat = new CatalogoBien();
        cat.setNombreBien("Pupitre Escolar");

        activo = new ActivoFijo();
        activo.setIdActivo(100);
        activo.setCodigoPatrimonial("100000000000001");
        activo.setAmbiente(ambiente);
        activo.setEstadoFisico(1);
        activo.setEsOperativo(true);
        activo.setCatalogoBien(cat);

        usuarioConserje = new Usuario();
        usuarioConserje.setIdUsuario(6);
        usuarioConserje.setRol(6);
        usuarioConserje.setUnidadEducativa(ue);
        usuarioConserje.setNombres("Conserje");
        usuarioConserje.setApellidos("Pérez");

        usuarioDirector = new Usuario();
        usuarioDirector.setIdUsuario(4);
        usuarioDirector.setRol(4);
        usuarioDirector.setUnidadEducativa(ue);
        usuarioDirector.setNombres("Director");
        usuarioDirector.setApellidos("Gómez");

        usuarioUbm = new Usuario();
        usuarioUbm.setIdUsuario(1);
        usuarioUbm.setRol(1);
        usuarioUbm.setNombres("Administrador");
        usuarioUbm.setApellidos("UBM");

        UnidadEducativa ueOtra = new UnidadEducativa();
        ueOtra.setIdUe(20);
        ueOtra.setNombreColegio("Otro Colegio");

        usuarioAjeno = new Usuario();
        usuarioAjeno.setIdUsuario(99);
        usuarioAjeno.setRol(4);
        usuarioAjeno.setUnidadEducativa(ueOtra);
        usuarioAjeno.setNombres("Director");
        usuarioAjeno.setApellidos("Otro Colegio");
    }

    @Test
    @DisplayName("Subida válida: Reporte de daño adjuntando expediente PDF calcula SHA256 y registra auditoría")
    void testSubidaValidaExpedientePdfEnReporteDano() {
        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(100)
                .usuarioReporto(6)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Pata rota e inutilizable")
                .evidenciaFoto("data:image/jpeg;base64,/9j/4AAQSkZJRg==")
                .archivoExpedientePdf(pdfValidoBytes)
                .nombreArchivoExpedientePdf("expediente_dano.pdf")
                .build();

        when(activoFijoRepository.findById(100)).thenReturn(Optional.of(activo));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(invocation -> {
            HistorialMovimiento m = invocation.getArgument(0);
            m.setIdMovimiento(50);
            return m;
        });

        HistorialMovimientoDTO resultado = service.reportarDanoActivo(dto);

        assertNotNull(resultado);
        assertTrue(Boolean.TRUE.equals(resultado.getTieneExpedientePdf()));
        assertEquals("expediente_dano.pdf", resultado.getExpedienteNombreArchivo());
        assertNotNull(resultado.getExpedienteHashSha256());
        assertEquals((long) pdfValidoBytes.length, resultado.getExpedienteTamanoBytes());

        verify(bitacoraAuditoriaService).registrarEvento(argThat(bit ->
                "SUBIDA_EXPEDIENTE_PDF_INICIAL".equals(bit.getAccionRealizada()) &&
                        bit.getDetalleCambio() != null &&
                        bit.getDetalleCambio().contains("expediente_dano.pdf")
        ));
    }

    @Test
    @DisplayName("Rechazo archivo no PDF: Firma magic bytes inválida lanza IllegalArgumentException")
    void testRechazoArchivoNoPdf() {
        byte[] archivoInvalido = "ESTO NO ES UN ARCHIVO PDF SINO TEXTO PLANO".getBytes(StandardCharsets.UTF_8);

        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(100)
                .usuarioReporto(6)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Reporte con archivo no PDF")
                .evidenciaFoto("data:image/jpeg;base64,/9j/4AAQSkZJRg==")
                .archivoExpedientePdf(archivoInvalido)
                .nombreArchivoExpedientePdf("archivo_falso.pdf")
                .build();

        when(activoFijoRepository.findById(100)).thenReturn(Optional.of(activo));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.reportarDanoActivo(dto)
        );

        assertTrue(ex.getMessage().contains("documento PDF válido"));
    }

    @Test
    @DisplayName("Rechazo archivo mayor a 15 MB: Tamaño excedido lanza IllegalArgumentException")
    void testRechazoArchivoMayor15Mb() {
        // Archivo que comienza con %PDF- pero mide 16 MB
        byte[] archivoGigante = new byte[16 * 1024 * 1024];
        System.arraycopy("%PDF-".getBytes(StandardCharsets.UTF_8), 0, archivoGigante, 0, 5);

        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(100)
                .usuarioReporto(6)
                .nuevoEstadoFisico(3)
                .esOperativo(false)
                .observacion("Reporte con archivo gigante")
                .evidenciaFoto("data:image/jpeg;base64,/9j/4AAQSkZJRg==")
                .archivoExpedientePdf(archivoGigante)
                .nombreArchivoExpedientePdf("expediente_enorme.pdf")
                .build();

        when(activoFijoRepository.findById(100)).thenReturn(Optional.of(activo));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.reportarDanoActivo(dto)
        );

        assertTrue(ex.getMessage().contains("15 MB"));
    }

    @Test
    @DisplayName("Reemplazo por el Director: Permite actualizar el expediente PDF y audita el reemplazo forense")
    void testReemplazoExpedientePdfPorDirector() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setActivoFijo(activo);
        mov.setEstadoMovimiento(1); // Pendiente visto bueno director
        mov.setExpedientePdf(pdfValidoBytes);
        mov.setExpedienteNombreArchivo("expediente_original.pdf");
        mov.setExpedienteTamanoBytes((long) pdfValidoBytes.length);
        mov.setExpedienteHashSha256("hash_anterior_123");
        mov.setExpedienteFechaSubida(LocalDateTime.now().minusDays(1));
        mov.setExpedienteUsuarioSubida(6);

        byte[] nuevoPdf = "%PDF-1.4 Nuevo Expediente Actualizado con firmas técnicas".getBytes(StandardCharsets.UTF_8);

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(invocation -> invocation.getArgument(0));

        HistorialMovimientoDTO resultado = service.adjuntarOReemplazarExpedientePdf(50, 4, nuevoPdf, "expediente_actualizado.pdf");

        assertNotNull(resultado);
        assertEquals("expediente_actualizado.pdf", resultado.getExpedienteNombreArchivo());
        assertEquals((long) nuevoPdf.length, resultado.getExpedienteTamanoBytes());

        verify(bitacoraAuditoriaService).registrarEvento(argThat(bit ->
                "REEMPLAZO_EXPEDIENTE_PDF".equals(bit.getAccionRealizada()) &&
                        bit.getDetalleCambio() != null &&
                        bit.getDetalleCambio().contains("hash_anterior_123")
        ));
    }

    @Test
    @DisplayName("Envío a UBM sin PDF bloqueado: Director intenta SOLICITAR_BAJA_UBM sin expediente lanza excepción")
    void testEnvioUbmSinPdfBloqueado() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setActivoFijo(activo);
        mov.setEstadoMovimiento(1); // Pendiente Visto Bueno
        mov.setExpedientePdf(null); // Sin PDF previo

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));

        VistoBuenoDirectorDTO dtoSinPdf = VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(4)
                .accion("SOLICITAR_BAJA_UBM")
                .observacionesDirectivas("Solicito baja sin adjuntar expediente")
                .archivoExpedientePdf(null)
                .build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                service.procesarVistoBuenoDirector(50, dtoSinPdf)
        );

        assertTrue(ex.getMessage().contains("expediente PDF escaneado es obligatorio"));
    }

    @Test
    @DisplayName("Envío a UBM con nuevo PDF exitoso: Director adjunta expediente en el visto bueno y se remite a UBM")
    void testEnvioUbmConNuevoPdfExitoso() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setActivoFijo(activo);
        mov.setEstadoMovimiento(1);
        mov.setExpedientePdf(null);

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(invocation -> invocation.getArgument(0));

        VistoBuenoDirectorDTO dtoConPdf = VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(4)
                .accion("SOLICITAR_BAJA_UBM")
                .observacionesDirectivas("Se adjunta informe pericial que demuestra daño irreparable")
                .archivoExpedientePdf(pdfValidoBytes)
                .nombreArchivoExpedientePdf("informe_pericial_director.pdf")
                .build();

        HistorialMovimientoDTO resultado = service.procesarVistoBuenoDirector(50, dtoConPdf);

        assertNotNull(resultado);
        assertEquals(3, resultado.getEstadoMovimiento()); // Solicitud de baja en trámite
        assertTrue(Boolean.TRUE.equals(resultado.getTieneExpedientePdf()));
        assertEquals("informe_pericial_director.pdf", resultado.getExpedienteNombreArchivo());
    }

    @Test
    @DisplayName("Descarga autorizada para reportante: El funcionario que emitió el reporte puede descargar el PDF")
    void testDescargaExpedientePdfPermitidaParaReportante() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setUsuarioEmisor(6); // Reportante
        mov.setActivoFijo(activo);
        mov.setExpedientePdf(pdfValidoBytes);

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));

        byte[] descargado = service.descargarExpedientePdf(50, 6);

        assertArrayEquals(pdfValidoBytes, descargado);
    }

    @Test
    @DisplayName("Descarga autorizada para Director de la UE del activo")
    void testDescargaExpedientePdfPermitidaParaDirectorDeLaUe() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setUsuarioEmisor(6);
        mov.setActivoFijo(activo); // activo.getAmbiente().getUnidadEducativa().getIdUe() == 10
        mov.setExpedientePdf(pdfValidoBytes);

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector)); // Director con idUe == 10

        byte[] descargado = service.descargarExpedientePdf(50, 4);

        assertArrayEquals(pdfValidoBytes, descargado);
    }

    @Test
    @DisplayName("Descarga autorizada para Administrador UBM (Rol 1)")
    void testDescargaExpedientePdfPermitidaParaUbm() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setUsuarioEmisor(6);
        mov.setActivoFijo(activo);
        mov.setExpedientePdf(pdfValidoBytes);

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm)); // Rol 1

        byte[] descargado = service.descargarExpedientePdf(50, 1);

        assertArrayEquals(pdfValidoBytes, descargado);
    }

    @Test
    @DisplayName("Descarga denegada para usuario ajeno: Lanza SecurityException")
    void testDescargaExpedientePdfDenegadaParaUsuarioAjeno() {
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setIdMovimiento(50);
        mov.setUsuarioEmisor(6);
        mov.setActivoFijo(activo); // UE 10
        mov.setExpedientePdf(pdfValidoBytes);

        when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
        when(usuarioRepository.findById(99)).thenReturn(Optional.of(usuarioAjeno)); // Director UE 20

        SecurityException ex = assertThrows(SecurityException.class, () ->
                service.descargarExpedientePdf(50, 99)
        );

        assertTrue(ex.getMessage().contains("Acceso denegado: Solo el reportante, el Director de la Unidad Educativa o la UBM pueden descargar este expediente"));
    }
}
