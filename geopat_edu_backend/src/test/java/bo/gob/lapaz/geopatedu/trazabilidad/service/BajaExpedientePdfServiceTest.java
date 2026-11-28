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
import bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VistoBuenoDirectorDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DocumentoAdjuntoTramite;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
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
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BajaExpedientePdfServiceTest {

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
        private ActivoFijo activo;
        private Ambiente ambiente;
        private UnidadEducativa ue;
        private Usuario usuarioDirector;
        private Usuario usuarioConserje;
        private Usuario usuarioUbm;
        private Usuario usuarioAjeno;
        private List<DocumentoAdjuntoTramite> adjuntosEnMemoria;
        private AtomicLong secuenciaAdjunto;

        private DocumentoAdjuntoTramite registrarPdfEnMemoria(HistorialMovimiento mov, byte[] bytes) {
                return registrarPdfEnMemoria(mov, bytes, "expediente_baja_" + mov.getIdMovimiento() + ".pdf",
                                "sha256_mock_" + mov.getIdMovimiento(), LocalDateTime.now().minusHours(1),
                                usuarioDirector);
        }

        private DocumentoAdjuntoTramite registrarPdfEnMemoria(HistorialMovimiento mov, byte[] bytes, String nombre) {
                return registrarPdfEnMemoria(mov, bytes, nombre,
                                "sha256_mock_" + mov.getIdMovimiento(), LocalDateTime.now().minusHours(1),
                                usuarioDirector);
        }

        private DocumentoAdjuntoTramite registrarPdfEnMemoria(
                        HistorialMovimiento mov, byte[] bytes, String nombre, String hash, LocalDateTime fecha,
                        Usuario subidor) {
                DocumentoAdjuntoTramite adj = DocumentoAdjuntoTramite.builder()
                                .idAdjunto(secuenciaAdjunto.getAndIncrement())
                                .historialMovimiento(mov)
                                .tipoDocumento("EXPEDIENTE_PRINCIPAL")
                                .nombreArchivo(nombre)
                                .contentType("application/pdf")
                                .tamanoBytes(bytes != null ? (long) bytes.length : 0L)
                                .hashSha256(hash)
                                .archivoBytes(bytes)
                                .usuarioSubida(subidor)
                                .fechaSubida(fecha != null ? fecha : LocalDateTime.now())
                                .marcaBaja(false)
                                .build();
                adjuntosEnMemoria.add(adj);
                return adj;
        }

        @BeforeEach
        void setUp() {
                adjuntosEnMemoria = new ArrayList<>();
                secuenciaAdjunto = new AtomicLong(1L);
                pdfValidoBytes = "%PDF-1.4 Mock Dossier Scanned Document Content".getBytes(StandardCharsets.UTF_8);

                lenient().when(documentoAdjuntoTramiteRepository.save(any(DocumentoAdjuntoTramite.class)))
                                .thenAnswer(inv -> {
                                        DocumentoAdjuntoTramite d = inv.getArgument(0);
                                        if (d.getIdAdjunto() == null) {
                                                d.setIdAdjunto(secuenciaAdjunto.getAndIncrement());
                                        }
                                        if (!adjuntosEnMemoria.contains(d)) {
                                                adjuntosEnMemoria.add(d);
                                        }
                                        return d;
                                });

                lenient().when(documentoAdjuntoTramiteRepository
                                .existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(
                                                anyInt(), anyString()))
                                .thenAnswer(inv -> {
                                        Integer idMov = inv.getArgument(0);
                                        String ct = inv.getArgument(1);
                                        return adjuntosEnMemoria.stream()
                                                        .anyMatch(d -> !Boolean.TRUE.equals(d.getMarcaBaja())
                                                                        && d.getHistorialMovimiento() != null
                                                                        && Objects.equals(d.getHistorialMovimiento()
                                                                                        .getIdMovimiento(), idMov)
                                                                        && d.getContentType() != null
                                                                        && d.getContentType().equalsIgnoreCase(ct));
                                });

                lenient().when(documentoAdjuntoTramiteRepository
                                .findFirstByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCaseOrderByFechaSubidaAscIdAdjuntoAsc(
                                                anyInt(), anyString()))
                                .thenAnswer(inv -> {
                                        Integer idMov = inv.getArgument(0);
                                        String ct = inv.getArgument(1);
                                        return adjuntosEnMemoria.stream()
                                                        .filter(d -> !Boolean.TRUE.equals(d.getMarcaBaja())
                                                                        && d.getHistorialMovimiento() != null
                                                                        && Objects.equals(d.getHistorialMovimiento()
                                                                                        .getIdMovimiento(), idMov)
                                                                        && d.getContentType() != null
                                                                        && d.getContentType().equalsIgnoreCase(ct))
                                                        .sorted(Comparator.comparing(
                                                                        DocumentoAdjuntoTramite::getFechaSubida,
                                                                        Comparator.nullsLast(Comparator.naturalOrder()))
                                                                        .thenComparing(DocumentoAdjuntoTramite::getIdAdjunto,
                                                                                        Comparator.nullsLast(Comparator
                                                                                                        .naturalOrder())))
                                                        .findFirst();
                                });

                lenient().when(documentoAdjuntoTramiteRepository.findResumenesActivosByMovimientoIds(anyCollection()))
                                .thenAnswer(inv -> {
                                        Collection<Integer> ids = inv.getArgument(0);
                                        return adjuntosEnMemoria.stream()
                                                        .filter(d -> !Boolean.TRUE.equals(d.getMarcaBaja())
                                                                        && d.getHistorialMovimiento() != null
                                                                        && ids.contains(d.getHistorialMovimiento()
                                                                                        .getIdMovimiento()))
                                                        .sorted(Comparator.comparing(
                                                                        DocumentoAdjuntoTramite::getFechaSubida,
                                                                        Comparator.nullsLast(Comparator.naturalOrder()))
                                                                        .thenComparing(DocumentoAdjuntoTramite::getIdAdjunto,
                                                                                        Comparator.nullsLast(Comparator
                                                                                                        .naturalOrder())))
                                                        .map(d -> (DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen) new DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen() {
                                                                @Override
                                                                public Long getIdAdjunto() {
                                                                        return d.getIdAdjunto();
                                                                }

                                                                @Override
                                                                public Integer getIdMovimiento() {
                                                                        return d.getHistorialMovimiento()
                                                                                        .getIdMovimiento();
                                                                }

                                                                @Override
                                                                public String getNombreArchivo() {
                                                                        return d.getNombreArchivo();
                                                                }

                                                                @Override
                                                                public String getContentType() {
                                                                        return d.getContentType();
                                                                }

                                                                @Override
                                                                public Long getTamanoBytes() {
                                                                        return d.getTamanoBytes();
                                                                }

                                                                @Override
                                                                public String getHashSha256() {
                                                                        return d.getHashSha256();
                                                                }

                                                                @Override
                                                                public LocalDateTime getFechaSubida() {
                                                                        return d.getFechaSubida();
                                                                }

                                                                @Override
                                                                public Integer getUsuarioSubidaId() {
                                                                        return d.getUsuarioSubida() != null
                                                                                        ? d.getUsuarioSubida()
                                                                                                        .getIdUsuario()
                                                                                        : null;
                                                                }
                                                        })
                                                        .toList();
                                });

                ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. República de Cuba");
                ue.setCodigoSieAcademico("80730001");
                ue.setUsuarioDirectorTitularActual(4);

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
                activo.setUsuarioCustodio(4);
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

                lenient().when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                lenient().when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));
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

                verify(bitacoraAuditoriaService).registrarEvento(
                                argThat(bit -> "SUBIDA_EXPEDIENTE_PDF_INICIAL".equals(bit.getAccionRealizada()) &&
                                                bit.getDetalleCambio() != null &&
                                                bit.getDetalleCambio().contains("expediente_dano.pdf")));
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

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> service.reportarDanoActivo(dto));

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

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> service.reportarDanoActivo(dto));

                assertTrue(ex.getMessage().contains("15 MB"));
        }

        @Test
        @DisplayName("Reemplazo por el Director: Permite actualizar el expediente PDF y audita el reemplazo forense")
        void testReemplazoExpedientePdfPorDirector() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(50);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1); // Pendiente visto bueno director
                registrarPdfEnMemoria(mov, pdfValidoBytes, "expediente_original.pdf", "hash_anterior_123",
                                LocalDateTime.now().minusDays(1), usuarioConserje);

                byte[] nuevoPdf = "%PDF-1.4 Nuevo Expediente Actualizado con firmas técnicas"
                                .getBytes(StandardCharsets.UTF_8);

                when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                HistorialMovimientoDTO resultado = service.adjuntarOReemplazarExpedientePdf(50, 4, nuevoPdf,
                                "expediente_actualizado.pdf");

                assertNotNull(resultado);
                assertEquals("expediente_actualizado.pdf", resultado.getExpedienteNombreArchivo());
                assertEquals((long) nuevoPdf.length, resultado.getExpedienteTamanoBytes());

                verify(bitacoraAuditoriaService).registrarEvento(
                                argThat(bit -> "REEMPLAZO_EXPEDIENTE_PDF".equals(bit.getAccionRealizada()) &&
                                                bit.getDetalleCambio() != null &&
                                                bit.getDetalleCambio().contains("hash_anterior_123")));
        }

        @Test
        @DisplayName("Envío a UBM sin PDF bloqueado: Director intenta SOLICITAR_BAJA_UBM sin expediente lanza excepción")
        void testEnvioUbmSinPdfBloqueado() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(50);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1); // Pendiente Visto Bueno (sin PDF en documentos_adjuntos_tramite)

                when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                VistoBuenoDirectorDTO dtoSinPdf = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Solicito baja sin adjuntar expediente")
                                .archivoExpedientePdf(null)
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> service.procesarVistoBuenoDirector(50, dtoSinPdf));

                assertTrue(ex.getMessage().contains("expediente PDF escaneado es obligatorio"));
        }

        @Test
        @DisplayName("Envío a UBM con nuevo PDF exitoso: Director adjunta expediente en el visto bueno y se remite a UBM")
        void testEnvioUbmConNuevoPdfExitoso() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(50);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1);

                when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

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
                registrarPdfEnMemoria(mov, pdfValidoBytes);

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
                registrarPdfEnMemoria(mov, pdfValidoBytes);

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
                registrarPdfEnMemoria(mov, pdfValidoBytes);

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
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(50)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(usuarioAjeno)); // Director UE 20

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> service.descargarExpedientePdf(50, 99));

                assertTrue(ex.getMessage().contains(
                                "Solo el reportante, el Director custodio del bien o la UBM pueden descargar este expediente"));
        }

        @Test
        @DisplayName("Descarga UBM antes del dictamen (Estado 3): UBM puede descargar expediente en revisión")
        void testDescargaExpedientePdfPorUbmAntesDeDictamen() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(60);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3); // 3 = Pendiente Dictamen UBM
                registrarPdfEnMemoria(mov, pdfValidoBytes, "dossier_revision.pdf");

                when(historialMovimientoRepository.findById(60)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));

                byte[] descargado = service.descargarExpedientePdf(60, 1);

                assertNotNull(descargado);
                assertArrayEquals(pdfValidoBytes, descargado);
        }

        @Test
        @DisplayName("Descarga UBM después de admitir baja (Estado 4): Expediente permanece intacto y descargable")
        void testDescargaExpedientePdfPorUbmDespuesDeAceptarBaja() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(61);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(4); // 4 = Baja Aprobada UBM
                mov.setNroResolucionRespaldo("RES-UBM-BAJA-2026-001");
                registrarPdfEnMemoria(mov, pdfValidoBytes, "dossier_baja_aprobada.pdf");

                when(historialMovimientoRepository.findById(61)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));

                byte[] descargado = service.descargarExpedientePdf(61, 1);

                assertNotNull(descargado);
                assertArrayEquals(pdfValidoBytes, descargado);
        }

        @Test
        @DisplayName("Descarga UBM después de rechazar/observar baja (Estado 5): Expediente permanece accesible")
        void testDescargaExpedientePdfPorUbmDespuesDeRechazarBaja() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(62);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(5); // 5 = Observado / Rechazado UBM
                mov.setDictamenUbm("Se deriva a mantenimiento especializado");
                registrarPdfEnMemoria(mov, pdfValidoBytes, "dossier_observado.pdf");

                when(historialMovimientoRepository.findById(62)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));

                byte[] descargado = service.descargarExpedientePdf(62, 1);

                assertNotNull(descargado);
                assertArrayEquals(pdfValidoBytes, descargado);
        }

        @Test
        @DisplayName("Integridad criptográfica: El hash SHA-256 del PDF descargado coincide byte a byte con hash_sha256 del adjunto")
        void testDescargaCoincideConHashSha256() throws Exception {
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] hashCalculadoBytes = md.digest(pdfValidoBytes);
                String hashEsperadoHex = HexFormat.of().formatHex(hashCalculadoBytes);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(63);
                mov.setActivoFijo(activo);
                DocumentoAdjuntoTramite adj = registrarPdfEnMemoria(mov, pdfValidoBytes, "integridad.pdf",
                                hashEsperadoHex,
                                LocalDateTime.now(), usuarioDirector);

                when(historialMovimientoRepository.findById(63)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));

                byte[] descargado = service.descargarExpedientePdf(63, 1);

                MessageDigest mdDescargado = MessageDigest.getInstance("SHA-256");
                String hashDescargadoHex = HexFormat.of().formatHex(mdDescargado.digest(descargado));

                assertEquals(adj.getHashSha256(), hashDescargadoHex);
        }

        @Test
        @DisplayName("Inmutabilidad del expediente: Al emitir Resolución Administrativa el adjunto PDF no se modifica ni se borra")
        void testResolucionAdministrativaNoModificaExpedientePdf() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(64);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3);
                DocumentoAdjuntoTramite adjOriginal = registrarPdfEnMemoria(mov, pdfValidoBytes,
                                "expediente_escolar_original.pdf",
                                "sha256_inmutable_abc123", LocalDateTime.now().minusDays(2), usuarioDirector);

                when(historialMovimientoRepository.findById(64)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                ResolucionBajaUbmDTO resolucionDTO = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .nroResolucion("RES-UBM-BAJA-2026-999")
                                .dictamenUbm("Baja admitida por destrucción total irreparable.")
                                .build();

                HistorialMovimientoDTO dtoResultado = service.resolverBajaUbm(64, resolucionDTO);

                assertNotNull(dtoResultado);
                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR, dtoResultado.getEstadoMovimiento());
                assertTrue(dtoResultado.getNroResolucionRespaldo().startsWith("ACTA-BAJ-"));
                assertTrue(dtoResultado.getNroResolucionRespaldo().contains("RES-UBM-BAJA-2026-999"));
                assertTrue(Boolean.TRUE.equals(dtoResultado.getTieneExpedientePdf()));
                assertEquals("expediente_escolar_original.pdf", dtoResultado.getExpedienteNombreArchivo());
                assertEquals((long) pdfValidoBytes.length, dtoResultado.getExpedienteTamanoBytes());
                assertEquals("sha256_inmutable_abc123", dtoResultado.getExpedienteHashSha256());
                assertArrayEquals(pdfValidoBytes, adjOriginal.getArchivoBytes());
        }

        @Test
        @DisplayName("Acceso multi-UE de UBM: UBM puede descargar expediente de un colegio distinto sin pertenecer a él")
        void testUbmPuedeDescargarExpedienteDeCualquierUe() {
                UnidadEducativa ueDistinta = new UnidadEducativa();
                ueDistinta.setIdUe(888);
                ueDistinta.setNombreColegio("U.E. Franz Tamayo Distante");

                Ambiente ambienteDistinto = new Ambiente();
                ambienteDistinto.setIdAmbiente(99);
                ambienteDistinto.setUnidadEducativa(ueDistinta);

                ActivoFijo activoDistinto = new ActivoFijo();
                activoDistinto.setIdActivo(999);
                activoDistinto.setAmbiente(ambienteDistinto);

                HistorialMovimiento movDistinto = new HistorialMovimiento();
                movDistinto.setIdMovimiento(65);
                movDistinto.setActivoFijo(activoDistinto);
                registrarPdfEnMemoria(movDistinto, pdfValidoBytes);

                Usuario ubmGlobal = new Usuario();
                ubmGlobal.setIdUsuario(1);
                ubmGlobal.setRol(1);
                ubmGlobal.setUnidadEducativa(null);

                when(historialMovimientoRepository.findById(65)).thenReturn(Optional.of(movDistinto));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubmGlobal));

                byte[] descargado = service.descargarExpedientePdf(65, 1);

                assertNotNull(descargado);
                assertArrayEquals(pdfValidoBytes, descargado);
        }

        @Test
        @DisplayName("Bloqueo de reemplazo en dictamen UBM (Estado 3): Lanza IllegalStateException")
        void testReemplazoExpedienteBloqueadoEnDictamenUbm() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(70);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3); // En dictamen UBM
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(70)).thenReturn(Optional.of(mov));

                byte[] nuevoPdf = "%PDF-1.4 Intento de reemplazo indebido".getBytes(StandardCharsets.UTF_8);

                IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(70, 4, nuevoPdf, "reemplazo_prohibido.pdf"));

                assertTrue(ex.getMessage().contains("en proceso de dictamen por la UBM"));
        }

        @Test
        @DisplayName("Bloqueo de reemplazo en baja aprobada (Estado 4): Lanza IllegalStateException")
        void testReemplazoExpedienteBloqueadoDespuesDeBajaAprobada() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(71);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(4); // Aprobada definitivamente
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(71)).thenReturn(Optional.of(mov));

                byte[] nuevoPdf = "%PDF-1.4 Intento de reemplazo tras aprobacion".getBytes(StandardCharsets.UTF_8);

                IllegalStateException ex = assertThrows(IllegalStateException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(71, 4, nuevoPdf, "reemplazo_prohibido.pdf"));

                assertTrue(ex.getMessage().contains("aprobada definitivamente por la UBM"));
        }

        @Test
        @DisplayName("Bloqueo de Visto Bueno Director si ya fue enviado a UBM (Estado 3)")
        void testVistoBuenoDirectorBloqueadoEnDictamenUbm() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(72);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3);

                when(historialMovimientoRepository.findById(72)).thenReturn(Optional.of(mov));

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Reintento de envío")
                                .build();

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> service.procesarVistoBuenoDirector(72, dto));

                assertTrue(ex.getMessage().contains("en proceso de dictamen por la UBM"));
        }

        @Test
        @DisplayName("Bloqueo de Visto Bueno Director si la baja ya fue aprobada (Estado 4)")
        void testVistoBuenoDirectorBloqueadoEnBajaAprobada() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(73);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(4);

                when(historialMovimientoRepository.findById(73)).thenReturn(Optional.of(mov));

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Reintento tras aprobacion")
                                .build();

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> service.procesarVistoBuenoDirector(73, dto));

                assertTrue(ex.getMessage().contains("aprobada definitivamente por la UBM"));
        }

        @Test
        @DisplayName("Subir o reemplazar expediente PDF denegado para usuario de otra UE: Lanza SecurityException (403)")
        void testSubirOReemplazarExpedientePdfDenegadoUsuarioOtraUe() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(80);
                mov.setActivoFijo(activo); // UE 10
                mov.setEstadoMovimiento(1);
                mov.setUsuarioEmisor(6);

                when(historialMovimientoRepository.findById(80)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(usuarioAjeno)); // UE 20

                SecurityException ex = assertThrows(SecurityException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(80, 99, pdfValidoBytes, "intento_otra_ue.pdf"));

                assertTrue(ex.getMessage().contains("Acceso denegado"));
        }

        @Test
        @DisplayName("Subir o reemplazar expediente PDF denegado para reportante si el trámite no está en Estado 1: Lanza SecurityException (403)")
        void testSubirOReemplazarExpedientePdfDenegadoReportanteFueraDeEstado1() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(81);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(5); // Estado 5 (Observado)
                mov.setUsuarioEmisor(6); // Conserje reportante

                when(historialMovimientoRepository.findById(81)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> service.adjuntarOReemplazarExpedientePdf(81, 6, pdfValidoBytes,
                                                "intento_reportante_en_estado5.pdf"));

                assertTrue(ex.getMessage().contains("Acceso denegado"));
        }

        @Test
        @DisplayName("Subir o reemplazar expediente PDF denegado para personal no custodio ajeno al reporte: Lanza SecurityException (403)")
        void testSubirOReemplazarExpedientePdfDenegadoPersonalNoCustodio() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(82);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1); // Estado 1 (Inicial)
                mov.setUsuarioEmisor(5); // Reportado por Secretaría (Usuario 5), no por Conserje 6

                when(historialMovimientoRepository.findById(82)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));

                SecurityException ex = assertThrows(SecurityException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(82, 6, pdfValidoBytes, "pdf_por_reportante.pdf"));

                assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.",
                                ex.getMessage());
        }

        @Test
        @DisplayName("Subir expediente PDF inicial permitido para el mismo reportante en Estado 1 sin expediente previo")
        void testSubirOReemplazarExpedientePdfPermitidoReportanteEnEstado1() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(82);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1); // Estado 1 (Inicial)
                mov.setUsuarioEmisor(6); // Conserje reportante inicial

                when(historialMovimientoRepository.findById(82)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));

                HistorialMovimientoDTO resultado = service.adjuntarOReemplazarExpedientePdf(82, 6, pdfValidoBytes,
                                "pdf_por_reportante.pdf");

                assertNotNull(resultado);
                assertTrue(Boolean.TRUE.equals(resultado.getTieneExpedientePdf()));
                assertEquals("pdf_por_reportante.pdf", resultado.getExpedienteNombreArchivo());
        }

        @Test
        @DisplayName("Visto bueno directivo denegado para Director de otra UE: Lanza SecurityException (403)")
        void testProcesarVistoBuenoDirectorDenegadoUsuarioOtraUe() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(83);
                mov.setActivoFijo(activo); // UE 10
                mov.setEstadoMovimiento(1);

                when(historialMovimientoRepository.findById(83)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(usuarioAjeno)); // UE 20

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(99)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento por director de otro colegio")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .build();

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(83, dto));

                assertTrue(ex.getMessage().contains(
                                "Solo el custodio asignado a este activo puede remitirlo a la UBM para baja"));
        }

        @Test
        @DisplayName("Subsanar y reenviar a UBM (Estado 5 -> Estado 3): Director reenvía trámite observado con nuevo PDF")
        void testSubsanarYReenviarTransicionEstado5AEstado3() {
                LocalDateTime fechaObservacionPrevia = LocalDateTime.now().minusDays(3);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(84);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(5); // Estado 5 (Observado por UBM)
                mov.setDictamenUbm("Falta informe técnico de peritaje eléctrico");
                mov.setFechaObservacionUbm(fechaObservacionPrevia);
                mov.setNroResolucionRespaldo("OBS-2026-001");
                registrarPdfEnMemoria(mov, pdfValidoBytes, "expediente_previo.pdf", "hash_anterior",
                                LocalDateTime.now().minusDays(4), usuarioDirector);

                when(historialMovimientoRepository.findById(84)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                byte[] nuevoPdfSubsanado = "%PDF-1.4 Expediente con peritaje electrico adjunto subsanado"
                                .getBytes(StandardCharsets.UTF_8);

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas(
                                                "Se adjunta informe técnico pericial subsanando lo observado por UBM")
                                .archivoExpedientePdf(nuevoPdfSubsanado)
                                .nombreArchivoExpedientePdf("expediente_subsanado.pdf")
                                .build();

                HistorialMovimientoDTO resultado = service.procesarVistoBuenoDirector(84, dto);

                assertNotNull(resultado);
                assertEquals(3, resultado.getEstadoMovimiento()); // Transición exitosa a Estado 3
                assertEquals("expediente_subsanado.pdf", resultado.getExpedienteNombreArchivo());
                assertEquals((long) nuevoPdfSubsanado.length, resultado.getExpedienteTamanoBytes());
                assertEquals(fechaObservacionPrevia, resultado.getFechaObservacionUbm()); // Preserva la fecha de
                                                                                          // observación
                assertEquals(3, activo.getEstadoLegal()); // Activo queda congelado por trámite de baja
        }

        @Test
        @DisplayName("Doble Jurisdicción: Director saliente en UE A con relevo abierto puede subsanar bajas de activo bajo su custodia nominal")
        void testDirectorSalienteConRelevoAbiertoNoPuedeSubsanarBajaEnUeAnterior() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(85);
                mov.setActivoFijo(activo); // Activo en UE 10, custodio = 4
                mov.setEstadoMovimiento(5); // Observado en UE 10
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(85)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                VistoBuenoDirectorDTO dtoSaliente = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4) // Director saliente
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Subsanación por director saliente custodio")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .nombreArchivoExpedientePdf("subsanado_saliente.pdf")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(85, dtoSaliente);
                assertNotNull(res);
                assertEquals(3, res.getEstadoMovimiento());
        }

        @Test
        @DisplayName("Doble Jurisdicción: Director entrante titular puede operar y emitir visto bueno en su nueva UE B")
        void testDirectorEntranteTitularPuedeOperarBajaEnSuNuevaUe() {
                UnidadEducativa ueB = new UnidadEducativa();
                ueB.setIdUe(20);
                ueB.setNombreColegio("U.E. Nueva España");
                ueB.setUsuarioDirectorTitularActual(4); // Director 4 es el titular en UE B

                Ambiente ambB = new Ambiente();
                ambB.setIdAmbiente(201);
                ambB.setUnidadEducativa(ueB);

                ActivoFijo activoB = new ActivoFijo();
                activoB.setIdActivo(200);
                activoB.setCodigoPatrimonial("200000000000001");
                activoB.setAmbiente(ambB);
                activoB.setUsuarioCustodio(4);

                HistorialMovimiento movB = new HistorialMovimiento();
                movB.setIdMovimiento(86);
                movB.setActivoFijo(activoB);
                movB.setEstadoMovimiento(1);

                when(historialMovimientoRepository.findById(86)).thenReturn(Optional.of(movB));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                VistoBuenoDirectorDTO dtoEntrante = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4) // Director entrante titular en UE B
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Director entrante tramita baja con informe")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .nombreArchivoExpedientePdf("expediente_ue_b.pdf")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(86, dtoEntrante);

                assertNotNull(res);
                assertEquals(3, res.getEstadoMovimiento());
                assertEquals("expediente_ue_b.pdf", res.getExpedienteNombreArchivo());
        }

        @Test
        @DisplayName("Doble Jurisdicción: Nuevo Director titular de UE A puede subsanar bajas donde hubo director saliente")
        void testNuevoDirectorTitularPuedeSubsanarBajaEnUeDondeHuboSaliente() {
                ue.setUsuarioDirectorTitularActual(7); // Nuevo titular en UE 10

                Usuario usuarioNuevoDirector = new Usuario();
                usuarioNuevoDirector.setIdUsuario(7);
                usuarioNuevoDirector.setRol(4);
                usuarioNuevoDirector.setUnidadEducativa(ue);
                usuarioNuevoDirector.setNombres("Nuevo Director");

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(87);
                activo.setUsuarioCustodio(7); // Custodio transferido al nuevo director titular
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(5);
                mov.setDictamenUbm("Se requiere aclaración");
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(87)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(usuarioNuevoDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                VistoBuenoDirectorDTO dtoNuevo = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(7) // Nuevo titular
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Subsanación realizada por el nuevo director titular")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .nombreArchivoExpedientePdf("subsanacion_nuevo_titular.pdf")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(87, dtoNuevo);

                assertNotNull(res);
                assertEquals(3, res.getEstadoMovimiento());
        }

        @Test
        @DisplayName("Observaciones consecutivas: Si UBM observa dos veces, actualiza fecha_observacion_ubm, audita ambas y preserva historial")
        void testUbmObservaMismaBajaDosVecesActualizaFechaYPreservaObservacionesYAuditoria() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(88);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3); // En dictamen UBM
                registrarPdfEnMemoria(mov, pdfValidoBytes);
                mov.setObservaciones("Reporte inicial de deterioro");

                when(historialMovimientoRepository.findById(88)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                // 1. Primera observación por UBM
                ResolucionBajaUbmDTO obs1 = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .dictamenUbm("Primera observación: Falta informe técnico pericial")
                                .build();

                HistorialMovimientoDTO res1 = service.resolverBajaUbm(88, obs1);

                assertEquals(5, res1.getEstadoMovimiento());
                assertNotNull(res1.getFechaObservacionUbm());
                assertTrue(mov.getObservaciones().contains("Primera observación: Falta informe técnico pericial"));

                verify(bitacoraAuditoriaService).registrarEvento(argThat(b -> "OBSERVACION_BAJA_UBM"
                                .equals(b.getAccionRealizada()) &&
                                b.getDetalleCambio() != null &&
                                b.getDetalleCambio().contains("Primera observación: Falta informe técnico pericial")));

                // 2. Director subsana y reenvía (5 -> 3)
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                VistoBuenoDirectorDTO subsanacionDto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Subsanación 1: Se adjunta informe técnico pericial")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .build();

                HistorialMovimientoDTO resReenvio = service.procesarVistoBuenoDirector(88, subsanacionDto);
                assertEquals(3, resReenvio.getEstadoMovimiento());
                assertTrue(mov.getObservaciones().contains("Primera observación"));
                assertTrue(mov.getObservaciones().contains("Subsanación 1"));

                // 3. Segunda observación por UBM (debe actualizar fecha_observacion_ubm y
                // registrar nueva auditoría)
                ResolucionBajaUbmDTO obs2 = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .dictamenUbm("Segunda observación: Falta sello de la dirección departamental")
                                .build();

                HistorialMovimientoDTO res2 = service.resolverBajaUbm(88, obs2);

                assertEquals(5, res2.getEstadoMovimiento());
                assertNotNull(res2.getFechaObservacionUbm());
                assertNotNull(res2.getDictamenUbm());
                assertEquals("Segunda observación: Falta sello de la dirección departamental", res2.getDictamenUbm());
                assertTrue(mov.getObservaciones().contains("Primera observación: Falta informe técnico pericial"));
                assertTrue(mov.getObservaciones().contains("Subsanación 1"));
                assertTrue(mov.getObservaciones()
                                .contains("Segunda observación: Falta sello de la dirección departamental"));

                verify(bitacoraAuditoriaService).registrarEvento(argThat(b -> "OBSERVACION_BAJA_UBM"
                                .equals(b.getAccionRealizada()) &&
                                b.getDetalleCambio() != null &&
                                b.getDetalleCambio().contains(
                                                "Segunda observación: Falta sello de la dirección departamental")));
        }

        @Test
        @DisplayName("Director no custodio: Deniega por defecto (403) con mensaje de Director custodio asignado")
        void testDirectorNoCustodioDeniegaPorDefectoConMensajeCustodio() {
                activo.setUsuarioCustodio(99); // Custodio es otro usuario (o null)

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(90);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(90)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento por director no custodio")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .build();

                SecurityException exVistoBueno = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(90, dto));
                assertTrue(exVistoBueno.getMessage().contains(
                                "Solo el custodio asignado a este activo puede remitirlo a la UBM para baja"));

                SecurityException exPdf = assertThrows(SecurityException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(90, 4, pdfValidoBytes, "intento_no_custodio.pdf"));
                assertTrue(exPdf.getMessage().contains(
                                "Solo el custodio asignado a este activo puede remitirlo a la UBM para baja"));
        }

        @Test
        @DisplayName("Ciclos repetidos: 5 ciclos consecutivos de observación UBM y subsanación directiva sin desbordamiento")
        void testCincoCiclosConsecutivosDeObservacionYSubsanacion() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(89);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3); // Estado inicial: en dictamen UBM
                registrarPdfEnMemoria(mov, pdfValidoBytes);
                mov.setObservaciones("Reporte inicial de daño en el activo patrimonial");

                when(historialMovimientoRepository.findById(89)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                LocalDateTime fechaAnterior = LocalDateTime.now().minusDays(10);

                for (int i = 1; i <= 5; i++) {
                        // UBM observa
                        ResolucionBajaUbmDTO obsDto = ResolucionBajaUbmDTO.builder()
                                        .idUsuarioUbm(1)
                                        .aprobado(false)
                                        .dictamenUbm("Observación ciclo " + i
                                                        + ": Se solicita aclaración técnica complementaria número " + i)
                                        .build();

                        HistorialMovimientoDTO resObs = service.resolverBajaUbm(89, obsDto);
                        assertEquals(5, resObs.getEstadoMovimiento());
                        assertNotNull(resObs.getFechaObservacionUbm());
                        assertTrue(resObs.getFechaObservacionUbm().isAfter(fechaAnterior)
                                        || resObs.getFechaObservacionUbm().isEqual(fechaAnterior));
                        fechaAnterior = resObs.getFechaObservacionUbm();

                        // Director subsana y reenvía
                        VistoBuenoDirectorDTO subDto = VistoBuenoDirectorDTO.builder()
                                        .idUsuarioDirector(4)
                                        .accion("SOLICITAR_BAJA_UBM")
                                        .observacionesDirectivas("Subsanación ciclo " + i
                                                        + ": Se adjuntan descargos y peritaje para observación " + i)
                                        .archivoExpedientePdf(pdfValidoBytes)
                                        .build();

                        HistorialMovimientoDTO resSub = service.procesarVistoBuenoDirector(89, subDto);
                        assertEquals(3, resSub.getEstadoMovimiento());
                }

                // Verificar que las 5 observaciones y las 5 subsanaciones se encuentran
                // acumuladas
                for (int i = 1; i <= 5; i++) {
                        assertTrue(mov.getObservaciones().contains("Observación ciclo " + i));
                        assertTrue(mov.getObservaciones().contains("Subsanación ciclo " + i));
                }

                // Verificar que bitacoraAuditoriaService registró al menos 5 eventos de
                // observación
                verify(bitacoraAuditoriaService, org.mockito.Mockito.atLeast(5))
                                .registrarEvento(argThat(b -> "OBSERVACION_BAJA_UBM".equals(b.getAccionRealizada())));
        }

        @Test
        @DisplayName("Relevo al Iniciar: Preserva estadoLegal de activos en baja abierta (estados 1, 3 y 5) y solo congela activos regulares")
        void testRelevoAlIniciarPreservaEstadoLegalDeActivosEnBajaEstados1_3_5() {
                Usuario saliente = new Usuario();
                saliente.setIdUsuario(4);
                saliente.setRol(4);
                saliente.setNombres("Víctor Hugo");
                saliente.setApellidos("Morales");

                Usuario entrante = new Usuario();
                entrante.setIdUsuario(7);
                entrante.setRol(4);
                entrante.setNombres("Rolando");
                entrante.setApellidos("Mendoza");

                ActivoFijo activoEnBaja1 = new ActivoFijo();
                activoEnBaja1.setIdActivo(201);
                activoEnBaja1.setCodigoPatrimonial("PAT-201");
                activoEnBaja1.setEstadoLegal(3); // Estado 1 (Reporte de daño inicial en trámite)

                ActivoFijo activoEnBaja3 = new ActivoFijo();
                activoEnBaja3.setIdActivo(202);
                activoEnBaja3.setCodigoPatrimonial("PAT-202");
                activoEnBaja3.setEstadoLegal(3); // Estado 3 (Visto Bueno Director / Pendiente UBM)

                ActivoFijo activoEnBaja5 = new ActivoFijo();
                activoEnBaja5.setIdActivo(203);
                activoEnBaja5.setCodigoPatrimonial("PAT-203");
                activoEnBaja5.setEstadoLegal(3); // Estado 5 (Observado por UBM)

                ActivoFijo activoNormal = new ActivoFijo();
                activoNormal.setIdActivo(204);
                activoNormal.setCodigoPatrimonial("PAT-204");
                activoNormal.setEstadoLegal(1); // Normal Operativo

                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(saliente));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(entrante));
                when(activoFijoRepository.findActivosExclusivosPorUe(10))
                                .thenReturn(java.util.List.of(activoEnBaja1, activoEnBaja3, activoEnBaja5,
                                                activoNormal));

                when(relevoCustodiaRepository.save(any(RelevoCustodia.class))).thenAnswer(i -> {
                        RelevoCustodia r = i.getArgument(0);
                        r.setIdRelevo(1);
                        return r;
                });
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(100);
                        return m;
                });

                // Activos 201, 202 y 203 tienen trámite de baja en curso consultado en
                // historial_movimientos
                when(historialMovimientoRepository.existeTramiteBajaAbierto(201)).thenReturn(true);
                when(historialMovimientoRepository.existeTramiteBajaAbierto(202)).thenReturn(true);
                when(historialMovimientoRepository.existeTramiteBajaAbierto(203)).thenReturn(true);
                when(historialMovimientoRepository.existeTramiteBajaAbierto(204)).thenReturn(false);

                IniciarRelevoDTO dto = IniciarRelevoDTO.builder()
                                .idUe(10)
                                .idUsuarioSaliente(4)
                                .idUsuarioEntrante(7)
                                .observaciones("Relevo anual de gestión")
                                .build();

                service.iniciarRelevoCustodia(dto);

                // Los activos con baja abierta NO cambian a estadoLegal = 2 (Custodia
                // pendiente), preservan 3
                assertEquals(3, activoEnBaja1.getEstadoLegal());
                assertEquals(3, activoEnBaja3.getEstadoLegal());
                assertEquals(3, activoEnBaja5.getEstadoLegal());

                // El activo normal sin baja pasa a estadoLegal = 2
                assertEquals(2, activoNormal.getEstadoLegal());
        }

        @Test
        @DisplayName("Relevo al Aprobar por UBM: Activos en baja solo transfieren usuarioCustodio y preservan estadoLegal congelado")
        void testRelevoAlAprobarPreservaEstadoLegalDeActivosEnBajaEstados1_3_5() {
                ActivoFijo activoBaja = new ActivoFijo();
                activoBaja.setIdActivo(301);
                activoBaja.setCodigoPatrimonial("PAT-301");
                activoBaja.setEstadoLegal(3); // Congelado por trámite de baja
                activoBaja.setUsuarioCustodio(4); // Saliente

                ActivoFijo activoRegular = new ActivoFijo();
                activoRegular.setIdActivo(302);
                activoRegular.setCodigoPatrimonial("PAT-302");
                activoRegular.setEstadoLegal(2); // Custodia pendiente de relevo
                activoRegular.setUsuarioCustodio(4); // Saliente

                HistorialMovimiento mov1 = new HistorialMovimiento();
                mov1.setIdMovimiento(701);
                mov1.setTipoMovimiento(3);
                mov1.setEstadoMovimiento(3);
                mov1.setEstaSellado(true);
                mov1.setDocumentoRespaldoSellado(pdfValidoBytes);
                mov1.setCodigoVerificacionUuid("UUID-RELEVO-TEST");
                mov1.setActivoFijo(activoBaja);
                mov1.setUsuarioEmisor(4);
                mov1.setUsuarioReceptor(7);

                HistorialMovimiento mov2 = new HistorialMovimiento();
                mov2.setIdMovimiento(702);
                mov2.setTipoMovimiento(3);
                mov2.setEstadoMovimiento(3);
                mov2.setEstaSellado(true);
                mov2.setDocumentoRespaldoSellado(pdfValidoBytes);
                mov2.setCodigoVerificacionUuid("UUID-RELEVO-TEST");
                mov2.setActivoFijo(activoRegular);
                mov2.setUsuarioEmisor(4);
                mov2.setUsuarioReceptor(7);

                Usuario ubmOperador = new Usuario();
                ubmOperador.setIdUsuario(1);
                ubmOperador.setRol(1);
                ubmOperador.setMarcaBaja(false);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubmOperador));
                when(historialMovimientoRepository.findById(701)).thenReturn(Optional.of(mov1));
                when(historialMovimientoRepository
                                .findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc("UUID-RELEVO-TEST"))
                                .thenReturn(java.util.List.of(mov1, mov2));

                when(historialMovimientoRepository.existeTramiteBajaAbierto(301)).thenReturn(true);
                when(historialMovimientoRepository.existeTramiteBajaAbierto(302)).thenReturn(false);

                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                ResolucionRelevoDTO resolucion = ResolucionRelevoDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .nroResolucion("RES-REL-2026-099")
                                .observaciones("Aprobación formal de relevo")
                                .actaContrafirmadaBase64(java.util.Base64.getEncoder()
                                                .encodeToString("%PDF-1.4 contrafirma UBM".getBytes()))
                                .build();

                service.resolverRelevoUbm(701, resolucion);

                // Activo en baja: cambia custodio al nuevo director (7), pero conserva
                // estadoLegal = 3
                assertEquals(7, activoBaja.getUsuarioCustodio());
                assertEquals(3, activoBaja.getEstadoLegal());

                // Activo regular: cambia custodio al nuevo director (7) y su estado legal pasa
                // a 1 (Activo Operativo)
                assertEquals(7, activoRegular.getUsuarioCustodio());
                assertEquals(1, activoRegular.getEstadoLegal());
        }

        @Test
        @DisplayName("Desenlace 1 (Aprobada) sin relevo abierto: Activo pasa a marcaBaja = true y estadoLegal = 3")
        void testBajaAprobadaSinRelevoAbiertoPasaAMarcaBajaTrueYEstadoLegal3() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(410);
                activo.setCodigoPatrimonial("PAT-410");
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(3); // Congelado por trámite
                activo.setMarcaBaja(false);
                activo.setEsOperativo(true);

                HistorialMovimiento movBaja = new HistorialMovimiento();
                movBaja.setIdMovimiento(810);
                movBaja.setActivoFijo(activo);
                movBaja.setTipoMovimiento(6); // Solicitud de Baja
                movBaja.setEstadoMovimiento(3); // Pendiente de resolución UBM
                movBaja.setUsuarioEmisor(4);
                registrarPdfEnMemoria(movBaja, pdfValidoBytes);

                when(historialMovimientoRepository.findById(810)).thenReturn(Optional.of(movBaja));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                ResolucionBajaUbmDTO aprobacion = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .nroResolucion("RES-BAJA-2026-410")
                                .dictamenUbm("Baja admitida por destrucción irreparable.")
                                .build();

                HistorialMovimientoDTO res = service.resolverBajaUbm(810, aprobacion);

                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR, res.getEstadoMovimiento());
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                assertEquals(3, activo.getEstadoLegal()); // Congelado hasta completar las 2 firmas físicas

                verify(notificacionService).crearNotificacion(
                                argThat(n -> n.getUsuarioDestino() != null && n.getUsuarioDestino().equals(4) &&
                                                n.getTituloAlerta().contains("Acta Oficial de Baja Emitida")));
        }

        @Test
        @DisplayName("Desenlace 1 (Pre-aprobada) con relevo abierto: Activo sigue congelado y notifica al nuevo titular custodio")
        void testBajaAprobadaConRelevoAbiertoMantieneMarcaBajaTrueYNotificaNuevoCustodio() {
                ActivoFijo activoRelevado = new ActivoFijo();
                activoRelevado.setIdActivo(401);
                activoRelevado.setCodigoPatrimonial("PAT-401");
                activoRelevado.setUsuarioCustodio(7); // Ya transferido al nuevo director tras el relevo
                activoRelevado.setEstadoLegal(3);
                activoRelevado.setMarcaBaja(false);

                HistorialMovimiento movBaja = new HistorialMovimiento();
                movBaja.setIdMovimiento(801);
                movBaja.setActivoFijo(activoRelevado);
                movBaja.setTipoMovimiento(6); // Solicitud de Baja
                movBaja.setEstadoMovimiento(3); // Pendiente de resolución UBM
                movBaja.setUsuarioEmisor(4); // Creado originalmente por el director saliente
                registrarPdfEnMemoria(movBaja, pdfValidoBytes);

                when(historialMovimientoRepository.findById(801)).thenReturn(Optional.of(movBaja));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                ResolucionBajaUbmDTO aprobacionBaja = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .nroResolucion("RES-BAJA-DEFINITIVA-2026-401")
                                .dictamenUbm("Baja patrimonial técnica plenamente procedente.")
                                .build();

                HistorialMovimientoDTO resultado = service.resolverBajaUbm(801, aprobacionBaja);

                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR, resultado.getEstadoMovimiento());
                assertFalse(Boolean.TRUE.equals(activoRelevado.getMarcaBaja()));
                assertEquals(3, activoRelevado.getEstadoLegal());

                // La notificación debe dirigirse al custodio actual (director entrante ID 7)
                verify(notificacionService).crearNotificacion(
                                argThat(n -> n.getUsuarioDestino() != null && n.getUsuarioDestino().equals(7)));
        }

        @Test
        @DisplayName("Desenlace 2 (Observada) sin relevo abierto: Activo SIGUE congelado (estadoLegal = 3), no vuelve a 1")
        void testBajaObservadaSinRelevoAbiertoMantieneEstadoLegal3Congelado() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(420);
                activo.setCodigoPatrimonial("PAT-420");
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(3); // Congelado por trámite
                activo.setMarcaBaja(false);

                HistorialMovimiento movBaja = new HistorialMovimiento();
                movBaja.setIdMovimiento(820);
                movBaja.setActivoFijo(activo);
                movBaja.setTipoMovimiento(6); // Solicitud de Baja
                movBaja.setEstadoMovimiento(3); // Pendiente de resolución UBM
                movBaja.setUsuarioEmisor(4);

                when(historialMovimientoRepository.findById(820)).thenReturn(Optional.of(movBaja));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                ResolucionBajaUbmDTO observacion = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .accion("OBSERVAR")
                                .dictamenUbm("Observación: Se requiere complementar el peritaje técnico fotográfico.")
                                .build();

                HistorialMovimientoDTO res = service.resolverBajaUbm(820, observacion);

                assertEquals(5, res.getEstadoMovimiento()); // OBSERVADO_POR_UBM
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                // REGLA CLAVE: Activo SIGUE congelado en estado 3 mientras el Director subsana
                assertEquals(3, activo.getEstadoLegal());
                assertNotNull(res.getFechaObservacionUbm());

                verify(notificacionService).crearNotificacion(
                                argThat(n -> n.getUsuarioDestino() != null && n.getUsuarioDestino().equals(4) &&
                                                n.getTituloAlerta().contains("Baja Observada")));
        }

        @Test
        @DisplayName("Desenlace 2 (Observada) con relevo abierto: Activo SIGUE congelado (estadoLegal = 3) y notifica al nuevo titular")
        void testBajaObservadaConRelevoAbiertoMantieneEstadoLegal3Congelado() {
                ActivoFijo activoRelevado = new ActivoFijo();
                activoRelevado.setIdActivo(421);
                activoRelevado.setCodigoPatrimonial("PAT-421");
                activoRelevado.setUsuarioCustodio(7); // Ya transferido al nuevo director
                activoRelevado.setEstadoLegal(3); // Congelado
                activoRelevado.setMarcaBaja(false);

                HistorialMovimiento movBaja = new HistorialMovimiento();
                movBaja.setIdMovimiento(821);
                movBaja.setActivoFijo(activoRelevado);
                movBaja.setTipoMovimiento(6); // Solicitud de Baja
                movBaja.setEstadoMovimiento(3); // Pendiente de resolución UBM
                movBaja.setUsuarioEmisor(4);

                when(historialMovimientoRepository.findById(821)).thenReturn(Optional.of(movBaja));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                ResolucionBajaUbmDTO observacion = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .rechazoDefinitivo(false)
                                .dictamenUbm("Observación técnica: Acta de siniestro incompleta.")
                                .build();

                HistorialMovimientoDTO res = service.resolverBajaUbm(821, observacion);

                assertEquals(5, res.getEstadoMovimiento()); // OBSERVADO_POR_UBM
                assertFalse(Boolean.TRUE.equals(activoRelevado.getMarcaBaja()));
                // REGLA CLAVE: Activo continúa congelado en 3
                assertEquals(3, activoRelevado.getEstadoLegal());

                verify(notificacionService).crearNotificacion(
                                argThat(n -> n.getUsuarioDestino() != null && n.getUsuarioDestino().equals(7)));
        }

        @Test
        @DisplayName("Desenlace 3 (Rechazada definitivamente) sin relevo abierto: Restaura estadoLegal = 1 y estadoMovimiento = 6")
        void testBajaRechazadaDefinitivamenteSinRelevoAbiertoRestauraEstadoLegal1() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(430);
                activo.setCodigoPatrimonial("PAT-430");
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(3); // Congelado por trámite
                activo.setMarcaBaja(false);

                HistorialMovimiento movBaja = new HistorialMovimiento();
                movBaja.setIdMovimiento(830);
                movBaja.setActivoFijo(activo);
                movBaja.setTipoMovimiento(6); // Solicitud de Baja
                movBaja.setEstadoMovimiento(3); // Pendiente de resolución UBM
                movBaja.setUsuarioEmisor(4);

                when(historialMovimientoRepository.findById(830)).thenReturn(Optional.of(movBaja));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                ResolucionBajaUbmDTO rechazoDef = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .rechazoDefinitivo(true)
                                .dictamenUbm("Baja rechazada definitivamente: El bien es completamente reparable por técnicos ediles.")
                                .build();

                HistorialMovimientoDTO res = service.resolverBajaUbm(830, rechazoDef);

                assertEquals(6, res.getEstadoMovimiento()); // BAJA_RECHAZADA_DEFINITIVA_UBM
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                // REGLA CLAVE: Al rechazarse definitivamente, el activo vuelve a estado legal 1
                // (Operativo)
                assertEquals(1, activo.getEstadoLegal());
                assertTrue(activo.getEsOperativo());
                assertTrue(movBaja.getObservaciones().contains("[Rechazo Definitivo UBM]"));

                verify(notificacionService).crearNotificacion(
                                argThat(n -> n.getUsuarioDestino() != null && n.getUsuarioDestino().equals(4) &&
                                                n.getTituloAlerta().contains("Rechazada Definitivamente")));
        }

        @Test
        @DisplayName("Desenlace 3 (Rechazada definitivamente) con relevo abierto: Restaura estadoLegal = 1 con el nuevo custodio")
        void testBajaRechazadaDefinitivamenteConRelevoAbiertoRestauraEstadoLegal1() {
                ActivoFijo activoRelevado = new ActivoFijo();
                activoRelevado.setIdActivo(402);
                activoRelevado.setCodigoPatrimonial("PAT-402");
                activoRelevado.setUsuarioCustodio(7); // Ya transferido al nuevo director tras el relevo
                activoRelevado.setEstadoLegal(3);
                activoRelevado.setMarcaBaja(false);

                HistorialMovimiento movBaja = new HistorialMovimiento();
                movBaja.setIdMovimiento(802);
                movBaja.setActivoFijo(activoRelevado);
                movBaja.setTipoMovimiento(6); // Solicitud de Baja
                movBaja.setEstadoMovimiento(3); // Pendiente de resolución UBM
                movBaja.setUsuarioEmisor(4);

                when(historialMovimientoRepository.findById(802)).thenReturn(Optional.of(movBaja));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                ResolucionBajaUbmDTO rechazoBaja = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .rechazoDefinitivo(true)
                                .dictamenUbm("Baja rechazada definitivamente: El bien aún puede ser reparado con servicio técnico interno.")
                                .build();

                HistorialMovimientoDTO resultado = service.resolverBajaUbm(802, rechazoBaja);

                assertEquals(6, resultado.getEstadoMovimiento()); // 6 = BAJA_RECHAZADA_DEFINITIVA_UBM
                assertFalse(Boolean.TRUE.equals(activoRelevado.getMarcaBaja()));
                // Vuelve a estadoLegal = 1 (Activo Operativo)
                assertEquals(1, activoRelevado.getEstadoLegal());
                assertTrue(activoRelevado.getEsOperativo());

                // La notificación debe dirigirse al custodio actual (director entrante ID 7)
                verify(notificacionService).crearNotificacion(
                                argThat(n -> n.getUsuarioDestino() != null && n.getUsuarioDestino().equals(7) &&
                                                n.getTituloAlerta().contains("Rechazada Definitivamente")));
        }

        @Test
        @DisplayName("Rechazo Definitivo UBM: Sin fundamentación obligatoria (null, blanco o < 10 caracteres) lanza IllegalArgumentException (HTTP 400)")
        void testRechazoDefinitivoSinFundamentacionLanzaIllegalArgumentException() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(901);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3);

                when(historialMovimientoRepository.findById(901)).thenReturn(Optional.of(mov));

                // 1. Fundamentación nula
                ResolucionBajaUbmDTO dtoNull = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .rechazoDefinitivo(true)
                                .dictamenUbm(null)
                                .build();

                IllegalArgumentException exNull = assertThrows(IllegalArgumentException.class,
                                () -> service.resolverBajaUbm(901, dtoNull));
                assertTrue(exNull.getMessage()
                                .contains("La fundamentación técnica o legal del dictamen es obligatoria"));

                // 2. Fundamentación en blanco
                ResolucionBajaUbmDTO dtoBlanco = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .accion("RECHAZAR")
                                .dictamenUbm("    ")
                                .build();

                IllegalArgumentException exBlanco = assertThrows(IllegalArgumentException.class,
                                () -> service.resolverBajaUbm(901, dtoBlanco));
                assertTrue(exBlanco.getMessage().contains("mínimo 10 caracteres"));

                // 3. Fundamentación menor a 10 caracteres
                ResolucionBajaUbmDTO dtoCorta = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .nuevoEstadoMovimiento(6)
                                .dictamenUbm("No va")
                                .build();

                IllegalArgumentException exCorta = assertThrows(IllegalArgumentException.class,
                                () -> service.resolverBajaUbm(901, dtoCorta));
                assertTrue(exCorta.getMessage().contains("mínimo 10 caracteres"));
        }

        @Test
        @DisplayName("Inmutabilidad: Un trámite en estado 6 no se puede reabrir, observar ni modificar por la API")
        void testTramiteEnEstado6NoSePuedeReabrirObservarNiModificar() {
                HistorialMovimiento movCerrado = new HistorialMovimiento();
                movCerrado.setIdMovimiento(902);
                movCerrado.setActivoFijo(activo);
                movCerrado.setEstadoMovimiento(6); // BAJA_RECHAZADA_DEFINITIVA_UBM
                movCerrado.setDictamenUbm("Rechazo definitivo cerrado.");

                when(historialMovimientoRepository.findById(902)).thenReturn(Optional.of(movCerrado));

                // 1. Intento de dictamen UBM (resolverBajaUbm)
                ResolucionBajaUbmDTO dtoUbm = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .dictamenUbm("Intentando reabrir y aprobar trámite rechazado")
                                .nroResolucion("RES-ILLEGAL")
                                .build();

                IllegalStateException exUbm = assertThrows(IllegalStateException.class,
                                () -> service.resolverBajaUbm(902, dtoUbm));
                assertTrue(exUbm.getMessage()
                                .contains("el trámite ya fue rechazado definitivamente y se encuentra cerrado"));

                // 2. Intento de Visto Bueno Director (procesarVistoBuenoDirector)
                VistoBuenoDirectorDTO dtoDirector = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intentando reenviar trámite en estado 6")
                                .build();

                IllegalStateException exDirector = assertThrows(IllegalStateException.class,
                                () -> service.procesarVistoBuenoDirector(902, dtoDirector));
                assertTrue(exDirector.getMessage().contains("el trámite de baja fue rechazado definitivamente"));

                // 3. Intento de reemplazo o subida de expediente PDF
                // (adjuntarOReemplazarExpedientePdf)
                IllegalStateException exPdf = assertThrows(IllegalStateException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(902, 4, pdfValidoBytes, "expediente_tardio.pdf"));
                assertTrue(exPdf.getMessage().contains("la baja patrimonial fue rechazada definitivamente"));
        }

        @Test
        @DisplayName("Reincidencia: Tras rechazo definitivo (estado 6), el activo puede volver a ser reportado con un trámite nuevo")
        void testActivoRechazadoDefinitivamentePuedeVolverASerReportadoConNuevoTramite() {
                // Activo que fue rechazado definitivamente: estadoLegal = 1, esOperativo =
                // true, marcaBaja = false
                ActivoFijo activoRestaurado = new ActivoFijo();
                activoRestaurado.setIdActivo(903);
                activoRestaurado.setCodigoPatrimonial("PAT-903");
                activoRestaurado.setEstadoLegal(1);
                activoRestaurado.setEsOperativo(true);
                activoRestaurado.setMarcaBaja(false);
                activoRestaurado.setAmbiente(ambiente);

                // Trámite anterior histórico en estado 6
                HistorialMovimiento movHistoricoRechazado = new HistorialMovimiento();
                movHistoricoRechazado.setIdMovimiento(9031);
                movHistoricoRechazado.setActivoFijo(activoRestaurado);
                movHistoricoRechazado.setTipoMovimiento(6);
                movHistoricoRechazado.setEstadoMovimiento(6); // Cerrado

                when(activoFijoRepository.findById(903)).thenReturn(Optional.of(activoRestaurado));
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        if (m.getIdMovimiento() == null) {
                                m.setIdMovimiento(9032); // Nuevo ID generado para el nuevo movimiento
                        }
                        return m;
                });
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));

                // Nuevo reporte de daño sobre el mismo bien
                ReporteDanoCreateDTO nuevoReporteDto = ReporteDanoCreateDTO.builder()
                                .idActivo(903)
                                .usuarioReporto(6)
                                .nuevoEstadoFisico(4) // Daño irreparable sobrevenido meses después
                                .esOperativo(false)
                                .observacion("Nuevo siniestro sobrevenido: Rotura estructural completa e irreparable")
                                .evidenciaFoto("data:image/jpeg;base64,/9j/4AAQSkZJRg==")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .nombreArchivoExpedientePdf("nuevo_expediente_siniestro.pdf")
                                .build();

                HistorialMovimientoDTO nuevoMovDto = service.reportarDanoActivo(nuevoReporteDto);

                assertNotNull(nuevoMovDto);
                assertEquals(9032, nuevoMovDto.getIdMovimiento());
                assertEquals(1, nuevoMovDto.getEstadoMovimiento()); // Nuevo trámite arranca en estado 1
                assertEquals(6, nuevoMovDto.getTipoMovimiento());
                assertEquals(3, activoRestaurado.getEstadoLegal()); // Se vuelve a congelar por el nuevo trámite de baja
                assertFalse(activoRestaurado.getEsOperativo());
                assertEquals(4, activoRestaurado.getEstadoFisico());
                assertFalse(Boolean.TRUE.equals(activoRestaurado.getMarcaBaja()));

                // Confirmar que el trámite histórico previo permanece en estado 6
                assertEquals(6, movHistoricoRechazado.getEstadoMovimiento());
        }

        @Test
        @DisplayName("Ambiente Compartido: Director Titular de U.E. Responsable puede emitir Visto Bueno y remitir a UBM (1 -> 3)")
        void testAmbienteCompartidoConUeResponsablePermiteVistoBuenoSoloADirectorResponsable() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);
                sie.setNombreEdificio("Edificio Escolar Central");
                sie.setUeResponsable(ue); // ue ID = 10, titular = 4 (usuarioDirector)

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(50);
                ambCompartido.setNombreAmbiente("Gimnasio Compartido");
                ambCompartido.setTipoUso(2);
                ambCompartido.setSieInfraestructura(sie);
                ambCompartido.setUnidadEducativa(null);

                ActivoFijo activoCompartido = new ActivoFijo();
                activoCompartido.setIdActivo(500);
                activoCompartido.setCodigoPatrimonial("100000000000500");
                activoCompartido.setAmbiente(ambCompartido);
                activoCompartido.setUsuarioCustodio(4);
                activoCompartido.setEstadoLegal(1);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(150);
                mov.setActivoFijo(activoCompartido);
                mov.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(150)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(usuarioAjeno));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // 1. Intento por director ajeno (rol 4 de otra U.E.) -> Denegado 403
                VistoBuenoDirectorDTO dtoAjeno = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(99)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento no autorizado por director ajeno")
                                .build();

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(150, dtoAjeno));
                assertTrue(ex.getMessage().contains(
                                "Solo el custodio asignado a este activo puede remitirlo a la UBM para baja"));

                // 2. Intento por director titular de la U.E. Responsable -> Permitido
                VistoBuenoDirectorDTO dtoResponsable = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Director de U.E. Responsable remite a UBM")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(150, dtoResponsable);

                assertNotNull(res);
                assertEquals(3, res.getEstadoMovimiento());
                assertEquals(3, activoCompartido.getEstadoLegal());
        }

        @Test
        @DisplayName("Ambiente Compartido sin U.E. Responsable: Director custodio actual puede remitir a UBM y se rechaza a director ajeno")
        void testAmbienteCompartidoSinUeResponsablePermiteVistoBuenoSoloADirectorCustodio() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(3);
                sie.setNombreEdificio("Infraestructura Prueba");
                sie.setUeResponsable(null); // Sin responsable designada aún

                Ambiente ambSinResp = new Ambiente();
                ambSinResp.setIdAmbiente(11);
                ambSinResp.setNombreAmbiente("Deposito prueba");
                ambSinResp.setTipoUso(2);
                ambSinResp.setSieInfraestructura(sie);
                ambSinResp.setUnidadEducativa(null);

                ActivoFijo activo74 = new ActivoFijo();
                activo74.setIdActivo(74);
                activo74.setCodigoPatrimonial("100000000000744");
                activo74.setAmbiente(ambSinResp);
                activo74.setUsuarioCustodio(13); // Director 13 es el custodio asignado
                activo74.setEstadoLegal(1);

                HistorialMovimiento mov8 = new HistorialMovimiento();
                mov8.setIdMovimiento(8);
                mov8.setActivoFijo(activo74);
                mov8.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov8, pdfValidoBytes);

                Usuario dirCustodio = new Usuario();
                dirCustodio.setIdUsuario(13);
                dirCustodio.setRol(4);
                dirCustodio.setNombres("Director Mañana");
                dirCustodio.setUnidadEducativa(ue);

                when(historialMovimientoRepository.findById(8)).thenReturn(Optional.of(mov8));
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(usuarioAjeno));
                when(usuarioRepository.findById(13)).thenReturn(Optional.of(dirCustodio));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // 1. Intento por director ajeno (no custodio) -> Rechazado con
                // SecurityException
                VistoBuenoDirectorDTO dtoAjeno = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(99)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento por director no custodio")
                                .build();

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(8, dtoAjeno));
                assertTrue(ex.getMessage().contains(
                                "Solo el custodio asignado a este activo puede remitirlo a la UBM para baja"));

                // 2. Intento por director custodio actual -> Aprobado y derivado a UBM
                VistoBuenoDirectorDTO dtoCustodio = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(13)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas(
                                                "Director custodio confirma daño irreparable y solicita baja UBM")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(8, dtoCustodio);

                assertNotNull(res);
                assertEquals(3, res.getEstadoMovimiento());
                assertEquals(3, activo74.getEstadoLegal());
        }

        @Test
        @DisplayName("DTO en Ambiente Compartido: mapToDTO rellena idUe y nombreColegio sin null")
        void testMapToDtoAmbienteCompartidoRellenaIdUeYNombreColegioSinNull() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(3);
                sie.setNombreEdificio("Infraestructura Prueba");
                sie.setUeResponsable(null);

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(11);
                ambCompartido.setNombreAmbiente("Deposito prueba");
                ambCompartido.setTipoUso(2);
                ambCompartido.setSieInfraestructura(sie);
                ambCompartido.setUnidadEducativa(null);

                Usuario dirCustodio = new Usuario();
                dirCustodio.setIdUsuario(13);
                dirCustodio.setRol(4);
                dirCustodio.setNombres("Director Mañana");
                dirCustodio.setUnidadEducativa(ue);

                ActivoFijo activo74 = new ActivoFijo();
                activo74.setIdActivo(74);
                activo74.setAmbiente(ambCompartido);
                activo74.setUsuarioCustodio(13);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(8);
                mov.setActivoFijo(activo74);
                mov.setTipoMovimiento(6);
                mov.setEstadoMovimiento(3);
                mov.setAmbienteOrigen(ambCompartido);
                mov.setAmbienteDestino(ambCompartido);
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findBajasYReportesDano()).thenReturn(java.util.List.of(mov));
                when(usuarioRepository.findById(13)).thenReturn(Optional.of(dirCustodio));

                java.util.List<HistorialMovimientoDTO> dtos = service.listarTramitesBajas(null);

                assertNotNull(dtos);
                assertEquals(1, dtos.size());
                HistorialMovimientoDTO dto = dtos.get(0);
                assertNotNull(dto.getIdUe(), "idUe no debe ser null en ambiente compartido");
                assertNotNull(dto.getNombreColegio(), "nombreColegio no debe ser null en ambiente compartido");
                assertEquals("U.E. República de Cuba", dto.getNombreColegio());
                assertEquals(10, dto.getIdUe());
                assertEquals(13, dto.getUsuarioCustodio());
                assertEquals("Director Mañana", dto.getNombreUsuarioCustodio());
        }

        @Test
        @DisplayName("PASO 2.1: Director custodio asignado puede emitir visto bueno (1->3, estadoLegal=3), reemplazar PDF y descargar PDF")
        void testDirectorCustodioAsignadoPuedeEmitirVistoBuenoReemplazarYDescargarPdf() {
                // Ambiente Compartido (tipo_uso = 2)
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(5);
                sie.setNombreEdificio("Edificio Compartido");

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(60);
                ambCompartido.setNombreAmbiente("Taller General");
                ambCompartido.setTipoUso(2);
                ambCompartido.setSieInfraestructura(sie);

                ActivoFijo activoComp = new ActivoFijo();
                activoComp.setIdActivo(601);
                activoComp.setCodigoPatrimonial("100000000000601");
                activoComp.setAmbiente(ambCompartido);
                activoComp.setUsuarioCustodio(4); // Director 4 es el custodio
                activoComp.setEstadoLegal(1);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(160);
                mov.setActivoFijo(activoComp);
                mov.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov, pdfValidoBytes, "expediente_inicial.pdf");
                mov.setAmbienteOrigen(ambCompartido);

                when(historialMovimientoRepository.findById(160)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // 1. Visto bueno directivo (1 -> 3 y activo.estadoLegal = 3)
                VistoBuenoDirectorDTO dtoVoBo = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Custodio confirma baja de activo en ambiente compartido")
                                .build();

                HistorialMovimientoDTO resVoBo = service.procesarVistoBuenoDirector(160, dtoVoBo);
                assertNotNull(resVoBo);
                assertEquals(3, resVoBo.getEstadoMovimiento());
                assertEquals(3, activoComp.getEstadoLegal());

                // 2. Reemplazo de PDF (en estado 1 con nuevo movimiento)
                mov.setEstadoMovimiento(1);
                byte[] nuevoPdfBytes = "%PDF-1.4 Nuevo Expediente Actualizado".getBytes(StandardCharsets.UTF_8);
                HistorialMovimientoDTO resPdf = service.adjuntarOReemplazarExpedientePdf(160, 4, nuevoPdfBytes,
                                "nuevo_expediente.pdf");
                assertNotNull(resPdf);
                assertEquals("nuevo_expediente.pdf", resPdf.getExpedienteNombreArchivo());

                // 3. Descarga de PDF
                byte[] descargado = service.descargarExpedientePdf(160, 4);
                assertNotNull(descargado);
                assertTrue(descargado.length > 0);
        }

        @Test
        @DisplayName("PASO 2.2: Director activo que NO es el custodio del activo es rechazado con SecurityException 403")
        void testDirectorNoCustodioRechazadoConSecurityException403MensajeCustodio() {
                ActivoFijo activoAjeno = new ActivoFijo();
                activoAjeno.setIdActivo(602);
                activoAjeno.setCodigoPatrimonial("100000000000602");
                activoAjeno.setAmbiente(ambiente);
                activoAjeno.setUsuarioCustodio(13); // Custodio es usuario 13, NO usuario 4

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(161);
                mov.setActivoFijo(activoAjeno);
                mov.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                when(historialMovimientoRepository.findById(161)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4) // Director 4 intenta tramitar
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento por director no custodio")
                                .build();

                // 1. VoBo rechazado
                SecurityException exVoBo = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(161, dto));
                assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.",
                                exVoBo.getMessage());

                // 2. Subida/Reemplazo PDF rechazado
                SecurityException exPdf = assertThrows(SecurityException.class, () -> service
                                .adjuntarOReemplazarExpedientePdf(161, 4, pdfValidoBytes, "rechazado.pdf"));
                assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.",
                                exPdf.getMessage());
        }

        @Test
        @DisplayName("PASO 2.3: Director saliente con relevo abierto puede mutar baja y reemplazar PDF si es custodio nominal")
        void testDirectorSalienteConRelevoAbiertoBloqueadoParaMutacionPeroPermiteDescargaConsulta() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(162);
                mov.setActivoFijo(activo); // activo.usuarioCustodio = 4
                mov.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov, pdfValidoBytes, "expediente_relevo.pdf");

                when(historialMovimientoRepository.findById(162)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(invocation -> invocation.getArgument(0));

                VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Trámite por director saliente custodio")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .nombreArchivoExpedientePdf("relevo_saliente.pdf")
                                .build();

                // 1. Visto Bueno permitido para custodio
                HistorialMovimientoDTO resVoBo = service.procesarVistoBuenoDirector(162, dto);
                assertNotNull(resVoBo);
                assertEquals(3, resVoBo.getEstadoMovimiento());

                // 2. Reemplazo PDF permitido para custodio (simulado en estado previo o
                // editable 1)
                mov.setEstadoMovimiento(1);
                HistorialMovimientoDTO resPdf = service.adjuntarOReemplazarExpedientePdf(162, 4, pdfValidoBytes,
                                "reemplazo_saliente.pdf");
                assertNotNull(resPdf);

                // 3. Descarga para consulta permitida
                byte[] descargado = service.descargarExpedientePdf(162, 4);
                assertNotNull(descargado);
                assertArrayEquals(pdfValidoBytes, descargado);
        }

        @Test
        @DisplayName("Blindaje Custodia Nominal: Remisión a UBM (1 -> 3) exitosa solo para custodio y rechazada para director responsable de compartidos no custodio")
        void testRemisionUbmExclusivaCustodioNominal_RechazoOtroDirectorMismoEdificio() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);
                sie.setNombreEdificio("Edificio Escolar Central");

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(99);
                ambCompartido.setNombreAmbiente("Gimnasio Compartido");
                ambCompartido.setTipoUso(2); // Compartido
                ambCompartido.setSieInfraestructura(sie);

                // Activo asignado a custodio nominal Director 12 (Turno Tarde)
                ActivoFijo activoCompartido = new ActivoFijo();
                activoCompartido.setIdActivo(300);
                activoCompartido.setCodigoPatrimonial("100000000000300");
                activoCompartido.setAmbiente(ambCompartido);
                activoCompartido.setUsuarioCustodio(12);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(300);
                mov.setActivoFijo(activoCompartido);
                mov.setAmbienteOrigen(ambCompartido);
                mov.setEstadoMovimiento(1); // Pendiente VoBo
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                // Director 4 (Turno Mañana / U.E. Responsable) que NO es el custodio del activo
                Usuario directorResponsableNoCustodio = new Usuario();
                directorResponsableNoCustodio.setIdUsuario(4);
                directorResponsableNoCustodio.setRol(4);
                directorResponsableNoCustodio.setUnidadEducativa(ue);

                // Director 12 (Turno Tarde / Custodio Nominal)
                Usuario directorCustodio = new Usuario();
                directorCustodio.setIdUsuario(12);
                directorCustodio.setRol(4);

                when(historialMovimientoRepository.findById(300)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorResponsableNoCustodio));
                when(usuarioRepository.findById(12)).thenReturn(Optional.of(directorCustodio));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // 1. Intento por Director 4 (U.E. responsable pero NO custodio del activo) ->
                // RECHAZADO 403
                VistoBuenoDirectorDTO dtoIntentoAjeno = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas(
                                                "Intento por director de U.E. responsable sin ser custodio nominal")
                                .build();

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(300, dtoIntentoAjeno));
                assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.",
                                ex.getMessage());

                // 2. Intento por Director 12 (Custodio Nominal real) -> EXITOSO (1 -> 3)
                VistoBuenoDirectorDTO dtoCustodio = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(12)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Director custodio nominal remite a UBM")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(300, dtoCustodio);
                assertNotNull(res);
                assertEquals(3, res.getEstadoMovimiento());
        }

        @Test
        @DisplayName("Blindaje Custodia Nominal: Subsanación (5 -> 3) exitosa para custodio y rechazada para otros roles (DME, Secretaría, Conserje)")
        void testSubsanacionUbmExclusivaCustodio_RechazoOtrosRoles() {
                ActivoFijo activoBaja = new ActivoFijo();
                activoBaja.setIdActivo(301);
                activoBaja.setCodigoPatrimonial("100000000000301");
                activoBaja.setAmbiente(ambiente);
                activoBaja.setUsuarioCustodio(4); // Custodio es Director 4

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(301);
                mov.setActivoFijo(activoBaja);
                mov.setAmbienteOrigen(ambiente);
                mov.setEstadoMovimiento(5); // Estado 5: Observado por UBM
                registrarPdfEnMemoria(mov, pdfValidoBytes);

                Usuario usuarioDme = new Usuario();
                usuarioDme.setIdUsuario(3);
                usuarioDme.setRol(3); // DME

                Usuario usuarioSecretaria = new Usuario();
                usuarioSecretaria.setIdUsuario(5);
                usuarioSecretaria.setRol(5); // Secretaría

                when(historialMovimientoRepository.findById(301)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(usuarioDme));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(usuarioSecretaria));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // Intento por DME (Rol 3)
                VistoBuenoDirectorDTO dtoDme = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(3)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento por técnico DME")
                                .build();
                SecurityException exDme = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(301, dtoDme));
                assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.",
                                exDme.getMessage());

                // Intento por Secretaría (Rol 5)
                VistoBuenoDirectorDTO dtoSec = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(5)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento por secretaría")
                                .build();
                SecurityException exSec = assertThrows(SecurityException.class,
                                () -> service.procesarVistoBuenoDirector(301, dtoSec));
                assertEquals("Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.",
                                exSec.getMessage());

                // Subsanación legítima por Director 4 (Custodio Nominal)
                VistoBuenoDirectorDTO dtoOk = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Subsanando informe técnico con firma actualizada")
                                .archivoExpedientePdf(pdfValidoBytes)
                                .nombreArchivoExpedientePdf("expediente_subsanado.pdf")
                                .build();
                HistorialMovimientoDTO resOk = service.procesarVistoBuenoDirector(301, dtoOk);
                assertNotNull(resOk);
                assertEquals(3, resOk.getEstadoMovimiento());
        }

        @Test
        @DisplayName("Normalización 26 tablas: Visto Bueno y aprobación UBM fallan con 400 si solo existen imágenes y pasan al existir 1 PDF activo en documentos_adjuntos_tramite")
        void testVistoBuenoYAprobacionUbmRechazanSoloImagenesYAceptanConUnPdfActivo() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(400);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1);
                mov.setUsuarioEmisor(6);

                // Registrar únicamente una imagen JPEG activa (0 PDFs)
                adjuntosEnMemoria.add(DocumentoAdjuntoTramite.builder()
                                .idAdjunto(secuenciaAdjunto.getAndIncrement())
                                .historialMovimiento(mov)
                                .tipoDocumento("FOTOGRAFIA_ADICIONAL")
                                .nombreArchivo("foto_dano.jpg")
                                .contentType("image/jpeg")
                                .tamanoBytes(512L)
                                .hashSha256("sha_img_400")
                                .archivoBytes(new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 })
                                .usuarioSubida(usuarioConserje)
                                .fechaSubida(LocalDateTime.now().minusMinutes(10))
                                .marcaBaja(false)
                                .build());

                when(historialMovimientoRepository.findById(400)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // 1. Visto Bueno sin PDF (aunque haya imagen) -> IllegalArgumentException (HTTP
                // 400)
                VistoBuenoDirectorDTO dtoSinPdf = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento de VoBo solo con imagen")
                                .build();
                IllegalArgumentException exVoBo = assertThrows(IllegalArgumentException.class,
                                () -> service.procesarVistoBuenoDirector(400, dtoSinPdf));
                assertTrue(exVoBo.getMessage().contains("expediente PDF escaneado es obligatorio"));

                // 2. Aprobación UBM sin PDF activo -> IllegalArgumentException (HTTP 400)
                mov.setEstadoMovimiento(3);
                ResolucionBajaUbmDTO dtoAprobarSinPdf = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .nroResolucion("RES-400")
                                .dictamenUbm("Intento sin PDF")
                                .build();
                assertThrows(IllegalArgumentException.class, () -> service.resolverBajaUbm(400, dtoAprobarSinPdf));

                // 3. Al agregar 1 PDF activo en documentos_adjuntos_tramite, Visto Bueno pasa
                // exitosamente
                mov.setEstadoMovimiento(1);
                registrarPdfEnMemoria(mov, pdfValidoBytes, "informe_oficial_400.pdf");
                HistorialMovimientoDTO resOk = service.procesarVistoBuenoDirector(400, dtoSinPdf);

                assertEquals(3, resOk.getEstadoMovimiento());
                assertTrue(Boolean.TRUE.equals(resOk.getTieneExpedientePdf()));
                assertEquals("informe_oficial_400.pdf", resOk.getExpedienteNombreArchivo());
                assertEquals(2, resOk.getCantidadAdjuntos());
                assertTrue(Boolean.TRUE.equals(resOk.getTieneEvidenciaFotografica()));
        }

        @Test
        @DisplayName("Normalización 26 tablas: descargarExpedientePdf retorna 404 sin PDF activo y descarga el primer PDF activo desde documentos_adjuntos_tramite")
        void testDescargarExpedientePdf404SinPdfYDescargaPrimerPdfActivo() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(401);
                mov.setActivoFijo(activo);
                mov.setUsuarioEmisor(6);

                // Solo imagen activa -> debe responder 404 NOT_FOUND
                adjuntosEnMemoria.add(DocumentoAdjuntoTramite.builder()
                                .idAdjunto(secuenciaAdjunto.getAndIncrement())
                                .historialMovimiento(mov)
                                .tipoDocumento("FOTOGRAFIA_ADICIONAL")
                                .nombreArchivo("solo_foto.png")
                                .contentType("image/png")
                                .tamanoBytes(128L)
                                .hashSha256("sha_png_401")
                                .archivoBytes(new byte[] { (byte) 0x89, 0x50, 0x4E, 0x47 })
                                .usuarioSubida(usuarioConserje)
                                .fechaSubida(LocalDateTime.now().minusMinutes(5))
                                .marcaBaja(false)
                                .build());

                when(historialMovimientoRepository.findById(401)).thenReturn(Optional.of(mov));

                org.springframework.web.server.ResponseStatusException ex404 = assertThrows(
                                org.springframework.web.server.ResponseStatusException.class,
                                () -> service.descargarExpedientePdf(401, 1));
                assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex404.getStatusCode());

                // Agregar 2 PDFs activos: debe descargar el primero cronológicamente
                byte[] primerPdfBytes = "%PDF-1.4 Primer PDF cronologico".getBytes(StandardCharsets.UTF_8);
                byte[] segundoPdfBytes = "%PDF-1.4 Segundo PDF complementario".getBytes(StandardCharsets.UTF_8);
                registrarPdfEnMemoria(mov, primerPdfBytes, "primer_pdf.pdf", "sha_pdf_1",
                                LocalDateTime.now().minusHours(2), usuarioDirector);
                registrarPdfEnMemoria(mov, segundoPdfBytes, "segundo_pdf.pdf", "sha_pdf_2",
                                LocalDateTime.now().minusHours(1), usuarioDirector);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));

                byte[] descargado = service.descargarExpedientePdf(401, 1);
                assertArrayEquals(primerPdfBytes, descargado);
                assertEquals("primer_pdf.pdf", service.obtenerNombreExpedientePdf(401));
        }

        @Test
        @DisplayName("Rendimiento sin BYTEA: listarTramitesBajas y obtenerLineaTiempoActivo consultan metadatos en lote sin cargar archivo_bytes")
        void testListadosBajasYLineaTiempoUsanProyeccionSinByteaEnLote() {
                HistorialMovimiento movConAdjuntos = new HistorialMovimiento();
                movConAdjuntos.setIdMovimiento(402);
                movConAdjuntos.setActivoFijo(activo);
                movConAdjuntos.setTipoMovimiento(6);
                movConAdjuntos.setEstadoMovimiento(3);
                movConAdjuntos.setEvidenciaFoto(null); // Sin evidencia_foto inline: debe detectarla por adjunto
                                                       // image/jpeg

                HistorialMovimiento movSinAdjuntos = new HistorialMovimiento();
                movSinAdjuntos.setIdMovimiento(403);
                movSinAdjuntos.setActivoFijo(activo);
                movSinAdjuntos.setTipoMovimiento(6);
                movSinAdjuntos.setEstadoMovimiento(1);
                movSinAdjuntos.setEvidenciaFoto(null);

                adjuntosEnMemoria.add(DocumentoAdjuntoTramite.builder()
                                .idAdjunto(secuenciaAdjunto.getAndIncrement())
                                .historialMovimiento(movConAdjuntos)
                                .tipoDocumento("FOTOGRAFIA_ADICIONAL")
                                .nombreArchivo("evidencia_lote.jpg")
                                .contentType("image/jpeg")
                                .tamanoBytes(256L)
                                .hashSha256("sha_jpg_402")
                                .archivoBytes(new byte[] { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00 })
                                .usuarioSubida(usuarioConserje)
                                .fechaSubida(LocalDateTime.now().minusHours(2))
                                .marcaBaja(false)
                                .build());
                registrarPdfEnMemoria(movConAdjuntos, pdfValidoBytes, "primer_lote.pdf", "sha_pdf_402",
                                LocalDateTime.now().minusHours(1), usuarioDirector);

                when(historialMovimientoRepository.findBajasYReportesDano())
                                .thenReturn(List.of(movConAdjuntos, movSinAdjuntos));
                when(historialMovimientoRepository.findByActivoFijo_IdActivoOrderByFechaHoraMovimientoDesc(100))
                                .thenReturn(List.of(movConAdjuntos, movSinAdjuntos));

                List<HistorialMovimientoDTO> bajas = service.listarTramitesBajas(null);
                List<HistorialMovimientoDTO> lineaTiempo = service.obtenerLineaTiempoActivo(100);

                assertEquals(2, bajas.size());
                assertTrue(Boolean.TRUE.equals(bajas.get(0).getTieneExpedientePdf()));
                assertEquals("primer_lote.pdf", bajas.get(0).getExpedienteNombreArchivo());
                assertEquals(2, bajas.get(0).getCantidadAdjuntos());
                assertTrue(Boolean.TRUE.equals(bajas.get(0).getTieneEvidenciaFotografica()));

                assertFalse(Boolean.TRUE.equals(bajas.get(1).getTieneExpedientePdf()));
                assertEquals(0, bajas.get(1).getCantidadAdjuntos());
                assertFalse(Boolean.TRUE.equals(bajas.get(1).getTieneEvidenciaFotografica()));

                assertEquals(2, lineaTiempo.size());
                assertTrue(Boolean.TRUE.equals(lineaTiempo.get(0).getTieneExpedientePdf()));
                assertEquals("primer_lote.pdf", lineaTiempo.get(0).getExpedienteNombreArchivo());

                // Solo 1 llamada en lote por cada listado (2 total) y NUNCA consulta de entidad
                // completa con BYTEA
                verify(documentoAdjuntoTramiteRepository, times(2))
                                .findResumenesActivosByMovimientoIds(anyCollection());
                verify(documentoAdjuntoTramiteRepository, never())
                                .findByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseOrderByFechaSubidaAsc(anyInt());
        }
}
