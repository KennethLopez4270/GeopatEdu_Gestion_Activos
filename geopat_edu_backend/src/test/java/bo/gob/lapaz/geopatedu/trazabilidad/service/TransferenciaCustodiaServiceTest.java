package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidarRespaldoTransferenciaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransferenciaCustodiaServiceTest {

        @Mock
        private TransferenciaCustodiaRepository transferenciaRepository;
        @Mock
        private HistorialMovimientoRepository historialMovimientoRepository;
        @Mock
        private ActivoFijoRepository activoFijoRepository;
        @Mock
        private UnidadEducativaRepository unidadEducativaRepository;
        @Mock
        private AmbienteRepository ambienteRepository;
        @Mock
        private UsuarioRepository usuarioRepository;
        @Mock
        private NotificacionService notificacionService;
        @Mock
        private RelevoCustodiaRepository relevoCustodiaRepository;
        @Mock
        private ResolutorCustodioService resolutorCustodioService;
        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;

        private GeneradorPdfServiceImpl generadorPdfService;
        private TransferenciaCustodiaServiceImpl service;

        private Usuario adminUbm;
        private Usuario directorOrigen;
        private Usuario directorDestino;
        private Usuario directorTercerColegio;
        private SieInfraestructura sieA;
        private SieInfraestructura sieB;
        private UnidadEducativa ueA;
        private UnidadEducativa ueB;
        private UnidadEducativa ueC;
        private Ambiente aulaOrigen;
        private Ambiente aulaDestino;
        private ActivoFijo activo1;
        private ActivoFijo activo2;

        @BeforeEach
        void setUp() {
                generadorPdfService = new GeneradorPdfServiceImpl();
                service = new TransferenciaCustodiaServiceImpl(
                                transferenciaRepository,
                                historialMovimientoRepository,
                                activoFijoRepository,
                                unidadEducativaRepository,
                                ambienteRepository,
                                usuarioRepository,
                                generadorPdfService,
                                notificacionService,
                                relevoCustodiaRepository,
                                resolutorCustodioService,
                                bitacoraAuditoriaService);

                sieA = new SieInfraestructura();
                sieA.setIdSieInfraestructura(1);
                sieA.setNombreEdificio("Edificio Copacabana");

                sieB = new SieInfraestructura();
                sieB.setIdSieInfraestructura(2);
                sieB.setNombreEdificio("Edificio Bolívar");

                adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setNombres("Admin");
                adminUbm.setApellidos("UBM");
                adminUbm.setRol(1);
                adminUbm.setMarcaBaja(false);

                ueA = new UnidadEducativa();
                ueA.setIdUe(10);
                ueA.setNombreColegio("U.E. Copacabana");
                ueA.setSieInfraestructura(sieA);
                ueA.setUsuarioDirectorTitularActual(4);
                ueA.setMarcaBaja(false);

                ueB = new UnidadEducativa();
                ueB.setIdUe(20);
                ueB.setNombreColegio("U.E. Bolívar Tarde");
                ueB.setSieInfraestructura(sieB);
                ueB.setUsuarioDirectorTitularActual(7);
                ueB.setMarcaBaja(false);

                ueC = new UnidadEducativa();
                ueC.setIdUe(30);
                ueC.setNombreColegio("U.E. Ayacucho");
                ueC.setSieInfraestructura(sieB);
                ueC.setMarcaBaja(false);

                directorOrigen = new Usuario();
                directorOrigen.setIdUsuario(4);
                directorOrigen.setNombres("Víctor");
                directorOrigen.setApellidos("Morales");
                directorOrigen.setCarnetIdentidad("4001001");
                directorOrigen.setRol(4);
                directorOrigen.setUnidadEducativa(ueA);
                directorOrigen.setMarcaBaja(false);

                directorDestino = new Usuario();
                directorDestino.setIdUsuario(7);
                directorDestino.setNombres("Carlos");
                directorDestino.setApellidos("Quispe");
                directorDestino.setCarnetIdentidad("7002002");
                directorDestino.setRol(4);
                directorDestino.setUnidadEducativa(ueB);
                directorDestino.setMarcaBaja(false);

                directorTercerColegio = new Usuario();
                directorTercerColegio.setIdUsuario(9);
                directorTercerColegio.setNombres("Ana");
                directorTercerColegio.setApellidos("Mamani");
                directorTercerColegio.setRol(4);
                directorTercerColegio.setUnidadEducativa(ueC);
                directorTercerColegio.setMarcaBaja(false);

                aulaOrigen = new Ambiente();
                aulaOrigen.setIdAmbiente(101);
                aulaOrigen.setNombreAmbiente("Aula 1ro A");
                aulaOrigen.setSieInfraestructura(sieA);
                aulaOrigen.setUnidadEducativa(ueA);
                aulaOrigen.setMarcaBaja(false);

                aulaDestino = new Ambiente();
                aulaDestino.setIdAmbiente(201);
                aulaDestino.setNombreAmbiente("Aula 3ro B");
                aulaDestino.setSieInfraestructura(sieB);
                aulaDestino.setUnidadEducativa(ueB);
                aulaDestino.setMarcaBaja(false);

                CatalogoBien cat = new CatalogoBien();
                cat.setNombreBien("Pupitre Unipersonal Metálico");
                cat.setDescripcion("Estructura metálica con tablero de madera");
                cat.setCategoria(1);

                activo1 = new ActivoFijo();
                activo1.setIdActivo(1001);
                activo1.setCodigoPatrimonial("100000000000017");
                activo1.setCatalogoBien(cat);
                activo1.setAmbiente(aulaOrigen);
                activo1.setUsuarioCustodio(4);
                activo1.setEstadoFisico(1);
                activo1.setEstadoLegal(1);
                activo1.setMarcaBaja(false);

                activo2 = new ActivoFijo();
                activo2.setIdActivo(1002);
                activo2.setCodigoPatrimonial("100000000000025");
                activo2.setCatalogoBien(cat);
                activo2.setAmbiente(aulaOrigen);
                activo2.setUsuarioCustodio(4);
                activo2.setEstadoFisico(2);
                activo2.setEstadoLegal(1);
                activo2.setMarcaBaja(false);
        }

        @Test
        void testCrearTransferenciaLote2Activos_ActualizaCustodiaHistorialNotificaYGeneraPdfValido() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorDestino));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueA));
                when(unidadEducativaRepository.findById(20)).thenReturn(Optional.of(ueB));
                when(ambienteRepository.findById(201)).thenReturn(Optional.of(aulaDestino));
                when(activoFijoRepository.findById(1001)).thenReturn(Optional.of(activo1));
                when(activoFijoRepository.findById(1002)).thenReturn(Optional.of(activo2));
                when(transferenciaRepository.countByCodigoActaStartingWith(any())).thenReturn(0L);
                when(transferenciaRepository.existsByCodigoActa(any())).thenReturn(false);
                when(transferenciaRepository.save(any(TransferenciaCustodia.class))).thenAnswer(inv -> {
                        TransferenciaCustodia t = inv.getArgument(0);
                        t.setIdTransferencia(50);
                        return t;
                });
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> inv.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                TransferenciaCustodiaCreateDTO req = TransferenciaCustodiaCreateDTO.builder()
                                .idUeOrigen(10)
                                .idUeDestino(20)
                                .idAmbienteDestino(201)
                                .motivo("Redistribución de excedente escolar según Informe UBM-042")
                                .activosIds(List.of(1001, 1002))
                                .build();

                TransferenciaCustodiaDTO res = service.crearTransferencia(req, 1);

                assertNotNull(res);
                assertEquals(50, res.getIdTransferencia());
                assertTrue(res.getCodigoActa().startsWith("TRF-"));
                assertEquals(2, res.getTotalActivos());
                assertEquals("PENDIENTE_ACTA", res.getEstadoActa());

                // Ambos activos actualizados con nuevo ambiente y nuevo custodio
                assertEquals(201, activo1.getAmbiente().getIdAmbiente());
                assertEquals(7, activo1.getUsuarioCustodio());
                assertEquals(201, activo2.getAmbiente().getIdAmbiente());
                assertEquals(7, activo2.getUsuarioCustodio());
                verify(activoFijoRepository, times(2)).save(any(ActivoFijo.class));

                // 2 registros en historial_movimientos vinculados por id_transferencia
                ArgumentCaptor<HistorialMovimiento> movCaptor = ArgumentCaptor.forClass(HistorialMovimiento.class);
                verify(historialMovimientoRepository, times(2)).save(movCaptor.capture());
                for (HistorialMovimiento m : movCaptor.getAllValues()) {
                        assertEquals(50, m.getIdTransferencia());
                        assertEquals(TransferenciaCustodiaServiceImpl.TIPO_MOVIMIENTO_TRANSFERENCIA_UE,
                                        m.getTipoMovimiento());
                        assertEquals(TransferenciaCustodiaServiceImpl.ESTADO_MOVIMIENTO_APROBADO_UBM,
                                        m.getEstadoMovimiento());
                        assertEquals(7, m.getUsuarioReceptor());
                }

                // Notificación a ambos Directores (origen y destino)
                ArgumentCaptor<NotificacionCreateDTO> notifCaptor = ArgumentCaptor
                                .forClass(NotificacionCreateDTO.class);
                verify(notificacionService, times(2)).crearNotificacion(notifCaptor.capture());
                assertEquals(4, notifCaptor.getAllValues().get(0).getUsuarioDestino());
                assertEquals(7, notifCaptor.getAllValues().get(1).getUsuarioDestino());

                // Generación de Acta PDF oficial con cabecera %PDF-
                TransferenciaCustodia entity = new TransferenciaCustodia();
                entity.setIdTransferencia(50);
                entity.setCodigoActa(res.getCodigoActa());
                entity.setUeOrigen(ueA);
                entity.setUeDestino(ueB);
                entity.setAmbienteDestino(aulaDestino);
                entity.setDirectorOrigen(directorOrigen);
                entity.setDirectorDestino(directorDestino);
                entity.setUsuarioUbm(adminUbm);
                entity.setMotivo(req.getMotivo());
                entity.setTotalActivos(2);
                entity.setEstadoActa("PENDIENTE_FIRMA");
                entity.setMarcaBaja(false);
                entity.setFechaCreacion(LocalDateTime.now());

                when(transferenciaRepository.findById(50)).thenReturn(Optional.of(entity));
                when(historialMovimientoRepository.findByIdTransferenciaOrderByIdMovimientoAsc(50))
                                .thenReturn(movCaptor.getAllValues());

                byte[] pdfBytes = service.generarActaPdf(50, 1);
                assertNotNull(pdfBytes);
                assertTrue(pdfBytes.length > 500);
                assertEquals("%PDF-", new String(pdfBytes, 0, 5, StandardCharsets.ISO_8859_1));

                // Verificar que el Acta PDF contiene las 3 firmas (Directores Origen/Destino +
                // V°B° UBM) y cláusulas normativas
                try (PdfReader reader = new PdfReader(pdfBytes)) {
                        StringBuilder textoPdf = new StringBuilder();
                        PdfTextExtractor extractor = new PdfTextExtractor(reader);
                        for (int p = 1; p <= reader.getNumberOfPages(); p++) {
                                textoPdf.append(extractor.getTextFromPage(p)).append("\n");
                        }
                        String contenido = textoPdf.toString();
                        assertTrue(contenido.contains("ENTREGA CONFORME"));
                        assertTrue(contenido.contains("DIRECTOR(A) U.E. DE ORIGEN"));
                        assertTrue(contenido.contains("RECIBE CONFORME"));
                        assertTrue(contenido.contains("DIRECTOR(A) U.E. DE DESTINO"));
                        assertTrue(contenido.contains("AUTORIZACIÓN UBM"));
                        assertTrue(contenido.contains("UNIDAD DE BIENES MUEBLES"));
                        assertTrue(contenido.contains("148"));
                        assertTrue(contenido.contains("1178"));
                } catch (Exception e) {
                        fail("Error al inspeccionar el contenido del Acta PDF: " + e.getMessage());
                }
        }

        @Test
        void testRechazosValidacion400_MismaUe_CongeladoBaja_SinTitular_AmbienteAjeno_PdfInvalido() {
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));

                // 1. Misma UE origen y destino
                assertThrows(IllegalArgumentException.class, () -> service.crearTransferencia(
                                TransferenciaCustodiaCreateDTO.builder()
                                                .idUeOrigen(10).idUeDestino(10).idAmbienteDestino(101)
                                                .motivo("Motivo válido").activosIds(List.of(1001)).build(),
                                1));

                // 2. UE destino sin Director Titular
                ueB.setUsuarioDirectorTitularActual(null);
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueA));
                when(unidadEducativaRepository.findById(20)).thenReturn(Optional.of(ueB));
                assertThrows(IllegalArgumentException.class, () -> service.crearTransferencia(
                                TransferenciaCustodiaCreateDTO.builder()
                                                .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(201)
                                                .motivo("Motivo válido").activosIds(List.of(1001)).build(),
                                1));
                ueB.setUsuarioDirectorTitularActual(7);

                // 3. Ambiente de otra UE / otro edificio
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorDestino));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                when(ambienteRepository.findById(101)).thenReturn(Optional.of(aulaOrigen));
                assertThrows(IllegalArgumentException.class, () -> service.crearTransferencia(
                                TransferenciaCustodiaCreateDTO.builder()
                                                .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(101)
                                                .motivo("Motivo válido").activosIds(List.of(1001)).build(),
                                1));

                // 4. Activo congelado en trámite de baja (estadoLegal = 3)
                activo1.setEstadoLegal(3);
                when(ambienteRepository.findById(201)).thenReturn(Optional.of(aulaDestino));
                when(activoFijoRepository.findById(1001)).thenReturn(Optional.of(activo1));
                assertThrows(IllegalArgumentException.class, () -> service.crearTransferencia(
                                TransferenciaCustodiaCreateDTO.builder()
                                                .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(201)
                                                .motivo("Motivo válido").activosIds(List.of(1001)).build(),
                                1));

                // 5. Activo dado de baja (marcaBaja = true)
                activo1.setEstadoLegal(1);
                activo1.setMarcaBaja(true);
                assertThrows(IllegalArgumentException.class, () -> service.crearTransferencia(
                                TransferenciaCustodiaCreateDTO.builder()
                                                .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(201)
                                                .motivo("Motivo válido").activosIds(List.of(1001)).build(),
                                1));

                // 6. PDF inválido (sin cabecera %PDF-)
                TransferenciaCustodia t = new TransferenciaCustodia();
                t.setIdTransferencia(55);
                t.setCodigoActa("TRF-2026-0002");
                t.setUeOrigen(ueA);
                t.setUeDestino(ueB);
                t.setEstadoActa("PENDIENTE_FIRMA");
                t.setMarcaBaja(false);
                when(transferenciaRepository.findById(55)).thenReturn(Optional.of(t));

                assertThrows(IllegalArgumentException.class, () -> service.subirActaFirmada(
                                55, "NO_ES_UN_PDF".getBytes(StandardCharsets.UTF_8), "falso.pdf", 1));
        }

        @Test
        void testSubirActaFirmada_DirectorInvolucrado_TercerColegio403_NoSobrescribeDirector_UbmSiReemplaza() {
                TransferenciaCustodia t = new TransferenciaCustodia();
                t.setIdTransferencia(60);
                t.setCodigoActa("TRF-2026-0005");
                t.setUeOrigen(ueA);
                t.setUeDestino(ueB);
                t.setAmbienteDestino(aulaDestino);
                t.setDirectorOrigen(directorOrigen);
                t.setDirectorDestino(directorDestino);
                t.setUsuarioUbm(adminUbm);
                t.setEstadoActa("PENDIENTE_FIRMA");
                t.setTotalActivos(1);
                t.setMarcaBaja(false);

                byte[] pdfValido = "%PDF-1.4 contenido firmado".getBytes(StandardCharsets.ISO_8859_1);

                when(transferenciaRepository.findById(60)).thenReturn(Optional.of(t));
                when(transferenciaRepository.save(any(TransferenciaCustodia.class)))
                                .thenAnswer(inv -> inv.getArgument(0));
                when(historialMovimientoRepository.findByIdTransferenciaOrderByIdMovimientoAsc(60))
                                .thenReturn(List.of());

                // 1. Director de un tercer colegio -> SecurityException (403)
                when(usuarioRepository.findById(9)).thenReturn(Optional.of(directorTercerColegio));
                assertThrows(SecurityException.class, () -> service.subirActaFirmada(60, pdfValido, "acta.pdf", 9));

                // 2. Director Destino sube PDF válido -> pasa a PENDIENTE_REVISION_UBM (no auto-aprueba)
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorDestino));
                TransferenciaCustodiaDTO resDir = service.subirActaFirmada(60, pdfValido, "acta_firmada.pdf", 7);
                assertEquals("PENDIENTE_REVISION_UBM", resDir.getEstadoActa());
                assertEquals(7, resDir.getIdUsuarioSubioActa());
                assertTrue(Boolean.TRUE.equals(resDir.getTieneActaFirmada()));

                // 3. UBM sube reemplazo directo -> pasa a RESPALDADA
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                TransferenciaCustodiaDTO resUbm = service.subirActaFirmada(60, pdfValido, "acta_reemplazo_ubm.pdf", 1);
                assertEquals("RESPALDADA", resUbm.getEstadoActa());
                assertEquals(1, resUbm.getIdUsuarioSubioActa());
                assertEquals("acta_reemplazo_ubm.pdf", resUbm.getNombreArchivoPdf());

                // 4. Director Origen intenta sobrescribir acta ya RESPALDADA -> HTTP 400
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> service.subirActaFirmada(60, pdfValido, "otra.pdf", 4));
                assertTrue(ex.getMessage().contains("Solo la UBM puede reemplazar"));
        }

        @Test
        void testRbacEstricto_Roles2a6BloqueadosAlCrear_Rol4SoloListaSuUe() {
                for (int rol : List.of(2, 3, 4, 5, 6)) {
                        Usuario u = new Usuario();
                        u.setIdUsuario(100 + rol);
                        u.setRol(rol);
                        u.setMarcaBaja(false);
                        when(usuarioRepository.findById(100 + rol)).thenReturn(Optional.of(u));

                        assertThrows(SecurityException.class, () -> service.crearTransferencia(
                                        TransferenciaCustodiaCreateDTO.builder()
                                                        .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(201)
                                                        .motivo("Intento no autorizado").activosIds(List.of(1001))
                                                        .build(),
                                        100 + rol));
                }

                // Rol 4 (Director UE A) solo lista transferencias donde su UE es origen o
                // destino
                TransferenciaCustodia trfComoOrigen = new TransferenciaCustodia();
                trfComoOrigen.setIdTransferencia(70);
                trfComoOrigen.setCodigoActa("TRF-2026-0010");
                trfComoOrigen.setUeOrigen(ueA);
                trfComoOrigen.setUeDestino(ueB);
                trfComoOrigen.setAmbienteDestino(aulaDestino);
                trfComoOrigen.setDirectorOrigen(directorOrigen);
                trfComoOrigen.setDirectorDestino(directorDestino);
                trfComoOrigen.setUsuarioUbm(adminUbm);
                trfComoOrigen.setMotivo("Transferencia A -> B");
                trfComoOrigen.setTotalActivos(1);
                trfComoOrigen.setEstadoActa("PENDIENTE_FIRMA");
                trfComoOrigen.setMarcaBaja(false);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                when(transferenciaRepository
                                .findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
                                                10, 10))
                                .thenReturn(List.of(trfComoOrigen));
                when(historialMovimientoRepository.findByIdTransferenciaOrderByIdMovimientoAsc(70))
                                .thenReturn(List.of());

                List<TransferenciaCustodiaDTO> listaDir = service.listarTransferencias(null, null, null, 4);
                assertEquals(1, listaDir.size());
                assertEquals("ORIGEN", listaDir.get(0).getRolMiUe());
                assertEquals("TRF-2026-0010", listaDir.get(0).getCodigoActa());
        }

        @Test
        void testCrearTransferencia_BloqueaRelevoAbiertoEnOrigenODestinoYEstadoLegal2YOperadorInactivo() {
                // 1. Operador inactivo (marcaBaja = true) -> SecurityException
                Usuario ubmInactivo = new Usuario();
                ubmInactivo.setIdUsuario(99);
                ubmInactivo.setRol(1);
                ubmInactivo.setMarcaBaja(true);
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(ubmInactivo));

                TransferenciaCustodiaCreateDTO req = TransferenciaCustodiaCreateDTO.builder()
                                .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(201)
                                .motivo("Transferencia institucional").activosIds(List.of(1001)).build();
                assertThrows(SecurityException.class, () -> service.crearTransferencia(req, 99));

                // 2. Relevo abierto en UE origen -> IllegalStateException
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueA));
                when(unidadEducativaRepository.findById(20)).thenReturn(Optional.of(ueB));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> service.crearTransferencia(req, 1));

                // 3. Relevo abierto en UE destino -> IllegalStateException
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                                .thenReturn(false);
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(20), any()))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> service.crearTransferencia(req, 1));

                // 4. Activo en trámite transitorio (estadoLegal == 2) ->
                // IllegalArgumentException
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(20), any()))
                                .thenReturn(false);
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorDestino));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                when(ambienteRepository.findById(201)).thenReturn(Optional.of(aulaDestino));
                activo1.setEstadoLegal(2);
                when(activoFijoRepository.findById(1001)).thenReturn(Optional.of(activo1));
                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> service.crearTransferencia(req, 1));
                assertTrue(ex.getMessage().contains("dotación/incorporación"));
        }

        @Test
        void testCrearTransferencia_AulaCompartidaUsaResolutorCustodioYRegistraBitacora() {
                Ambiente aulaCompartida = new Ambiente();
                aulaCompartida.setIdAmbiente(205);
                aulaCompartida.setNombreAmbiente("Laboratorio Compartido");
                aulaCompartida.setSieInfraestructura(sieB);
                aulaCompartida.setTipoUso(2);
                aulaCompartida.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(directorDestino));
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ueA));
                when(unidadEducativaRepository.findById(20)).thenReturn(Optional.of(ueB));
                when(ambienteRepository.findById(205)).thenReturn(Optional.of(aulaCompartida));
                when(activoFijoRepository.findById(1001)).thenReturn(Optional.of(activo1));
                when(transferenciaRepository.countByCodigoActaStartingWith(any())).thenReturn(0L);
                when(transferenciaRepository.existsByCodigoActa(any())).thenReturn(false);
                when(transferenciaRepository.save(any(TransferenciaCustodia.class))).thenAnswer(inv -> {
                        TransferenciaCustodia t = inv.getArgument(0);
                        t.setIdTransferencia(88);
                        return t;
                });
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(inv -> inv.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                TransferenciaCustodiaCreateDTO req = TransferenciaCustodiaCreateDTO.builder()
                                .idUeOrigen(10).idUeDestino(20).idAmbienteDestino(205)
                                .motivo("Dotación compartida en laboratorio").activosIds(List.of(1001)).build();

                service.crearTransferencia(req, 1);

                // Custodio fiel al Director Titular de la U.E. destino (7), incluso en
                // laboratorio compartido
                assertEquals(7, activo1.getUsuarioCustodio());
                verify(bitacoraAuditoriaService)
                                .registrarEvento(argThat(b -> "CREACION_TRANSFERENCIA_UE".equals(b.getAccionRealizada())
                                                && "transferencias_custodia".equals(b.getTablaAfectada())
                                                && Integer.valueOf(88).equals(b.getIdRegistroAfectado())));
        }

        @Test
        void testSubirActaFirmada_SincronizaHistorialMovimientosYRegistraBitacora_YBloqueaSaliente() {
                TransferenciaCustodia t = new TransferenciaCustodia();
                t.setIdTransferencia(75);
                t.setCodigoActa("TRF-2026-0075");
                t.setUeOrigen(ueA);
                t.setUeDestino(ueB);
                t.setDirectorOrigen(directorOrigen);
                t.setDirectorDestino(directorDestino);
                t.setEstadoActa("PENDIENTE_FIRMA");
                t.setTotalActivos(1);
                t.setMarcaBaja(false);

                HistorialMovimiento movLote = new HistorialMovimiento();
                movLote.setIdMovimiento(750);
                movLote.setIdTransferencia(75);
                movLote.setEstaSellado(false);

                byte[] pdfValido = "%PDF-1.4 acta firmada completa".getBytes(StandardCharsets.ISO_8859_1);

                when(transferenciaRepository.findById(75)).thenReturn(Optional.of(t));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                when(relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(eq(4), any()))
                                .thenReturn(true);

                // Director saliente en relevo abierto bloqueado
                assertThrows(IllegalStateException.class, () -> service.subirActaFirmada(75, pdfValido, "acta.pdf", 4));

                // UBM sube acta firmada -> sincroniza historial_movimientos y registra bitácora
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(transferenciaRepository.save(any(TransferenciaCustodia.class)))
                                .thenAnswer(inv -> inv.getArgument(0));
                when(historialMovimientoRepository.findByIdTransferenciaOrderByIdMovimientoAsc(75))
                                .thenReturn(List.of(movLote));

                service.subirActaFirmada(75, pdfValido, "acta_firmada.pdf", 1);

                assertTrue(Boolean.TRUE.equals(movLote.getEstaSellado()));
                assertArrayEquals(pdfValido, movLote.getDocumentoRespaldoSellado());
                verify(historialMovimientoRepository).save(movLote);
                verify(bitacoraAuditoriaService).registrarEvento(
                                argThat(b -> ("CARGA_ACTA_TRANSFERENCIA_UE".equals(b.getAccionRealizada())
                                                || "TRANSFERENCIA_ACTA_SUBIDA_UBM".equals(b.getAccionRealizada()))
                                                && "transferencias_custodia".equals(b.getTablaAfectada())));
        }

        @Test
        void testConsultaTransferencias_DmeRol3AutorizadoGlobal_Rol2Rechazado() {
                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);

                Usuario rol2Historico = new Usuario();
                rol2Historico.setIdUsuario(2);
                rol2Historico.setRol(2);
                rol2Historico.setMarcaBaja(false);

                TransferenciaCustodia t = new TransferenciaCustodia();
                t.setIdTransferencia(90);
                t.setCodigoActa("TRF-2026-0090");
                t.setUeOrigen(ueA);
                t.setUeDestino(ueB);
                t.setEstadoActa("PENDIENTE_FIRMA");
                t.setMarcaBaja(false);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                when(usuarioRepository.findById(2)).thenReturn(Optional.of(rol2Historico));
                when(transferenciaRepository.findByMarcaBajaFalseOrderByFechaCreacionDesc()).thenReturn(List.of(t));
                when(historialMovimientoRepository.findByIdTransferenciaOrderByIdMovimientoAsc(90))
                                .thenReturn(List.of());

                List<TransferenciaCustodiaDTO> listaDme = service.listarTransferencias(null, null, null, 3);
                assertEquals(1, listaDme.size());
                assertEquals("TRF-2026-0090", listaDme.get(0).getCodigoActa());

                assertThrows(SecurityException.class, () -> service.listarTransferencias(null, null, null, 2));
        }

        @Test
        void testValidarRespaldoUbm_Aprobacion_Observacion_Y_FlujoReintentoDirector() {
                byte[] pdfValido = "%PDF-1.4 mock firmado".getBytes();

                TransferenciaCustodia t = new TransferenciaCustodia();
                t.setIdTransferencia(95);
                t.setCodigoActa("TRF-2026-0095");
                t.setUeOrigen(ueA);
                t.setUeDestino(ueB);
                t.setDirectorOrigen(directorOrigen);
                t.setDirectorDestino(directorDestino);
                t.setUsuarioUbm(adminUbm);
                t.setMotivo("Transferencia para laboratorio");
                t.setTotalActivos(1);
                t.setEstadoActa("PENDIENTE_REVISION_UBM");
                t.setActaFirmadaPdf(pdfValido);
                t.setNombreArchivoPdf("acta_director.pdf");
                t.setUsuarioSubioActa(directorOrigen);
                t.setFechaSubidaActa(LocalDateTime.now());
                t.setMarcaBaja(false);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(950);
                mov.setIdTransferencia(95);
                mov.setActivoFijo(activo1);
                mov.setEstaSellado(false);

                when(transferenciaRepository.findById(95)).thenReturn(Optional.of(t));
                when(transferenciaRepository.save(any(TransferenciaCustodia.class))).thenAnswer(inv -> inv.getArgument(0));
                when(historialMovimientoRepository.findByIdTransferenciaOrderByIdMovimientoAsc(95))
                                .thenReturn(List.of(mov));

                // 1. Rol distinto de UBM (Director Rol 4) -> HTTP 403
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorOrigen));
                assertThrows(SecurityException.class, () -> service.validarRespaldoUbm(
                                95, ValidarRespaldoTransferenciaDTO.builder().decision("APROBAR").build(), 4));

                // 2. Operador UBM (Rol 1)
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));

                // Transferencia no está en PENDIENTE_REVISION_UBM -> HTTP 400
                t.setEstadoActa("PENDIENTE_ACTA");
                assertThrows(IllegalArgumentException.class, () -> service.validarRespaldoUbm(
                                95, ValidarRespaldoTransferenciaDTO.builder().decision("APROBAR").build(), 1));
                t.setEstadoActa("PENDIENTE_REVISION_UBM");

                // Sin PDF adjunto -> HTTP 400
                t.setActaFirmadaPdf(null);
                assertThrows(IllegalArgumentException.class, () -> service.validarRespaldoUbm(
                                95, ValidarRespaldoTransferenciaDTO.builder().decision("APROBAR").build(), 1));
                t.setActaFirmadaPdf(pdfValido);

                // Decisión inválida -> HTTP 400
                assertThrows(IllegalArgumentException.class, () -> service.validarRespaldoUbm(
                                95, ValidarRespaldoTransferenciaDTO.builder().decision("INVALIDA").build(), 1));

                // Decisión OBSERVAR sin motivo -> HTTP 400
                assertThrows(IllegalArgumentException.class, () -> service.validarRespaldoUbm(
                                95, ValidarRespaldoTransferenciaDTO.builder().decision("OBSERVAR").observacion("").build(), 1));

                // 3. Decisión OBSERVAR con motivo -> pasa a OBSERVADA_UBM
                TransferenciaCustodiaDTO resObs = service.validarRespaldoUbm(
                                95,
                                ValidarRespaldoTransferenciaDTO.builder()
                                                .decision("OBSERVAR")
                                                .observacion("Falta sello de recepción del Director Destino.")
                                                .build(),
                                1);
                assertEquals("OBSERVADA_UBM", resObs.getEstadoActa());
                assertEquals("OBSERVADA_UBM", resObs.getEstadoDocumentalCodigo());
                assertEquals("Falta sello de recepción del Director Destino.", mov.getDictamenUbm());
                assertFalse(Boolean.TRUE.equals(mov.getEstaSellado()));
                verify(bitacoraAuditoriaService).registrarEvento(
                                argThat(b -> "TRANSFERENCIA_RESPALDO_OBSERVADO_UBM".equals(b.getAccionRealizada())
                                                && "transferencias_custodia".equals(b.getTablaAfectada())));

                // 4. Tras ser observada, el Director (Rol 4) vuelve a subir PDF subsanado
                // -> pasa nuevamente a PENDIENTE_REVISION_UBM y limpia observación
                byte[] pdfSubsanado = "%PDF-1.4 mock subsanado".getBytes();
                TransferenciaCustodiaDTO resReintento = service.subirActaFirmada(95, pdfSubsanado, "acta_subsanada.pdf", 4);
                assertEquals("PENDIENTE_REVISION_UBM", resReintento.getEstadoActa());
                assertNull(mov.getDictamenUbm());

                // 5. UBM valida con APROBAR sin subir PDF adicional -> pasa a RESPALDADA
                TransferenciaCustodiaDTO resApr = service.validarRespaldoUbm(
                                95, ValidarRespaldoTransferenciaDTO.builder().decision("APROBAR").build(), 1);
                assertEquals("RESPALDADA", resApr.getEstadoActa());
                assertEquals("RESPALDADA", resApr.getEstadoDocumentalCodigo());
                assertEquals("Respaldada", resApr.getEstadoDocumentalEtiqueta());
                assertTrue(Boolean.TRUE.equals(mov.getEstaSellado()));
                assertArrayEquals(pdfSubsanado, mov.getDocumentoRespaldoSellado());
                verify(bitacoraAuditoriaService).registrarEvento(
                                argThat(b -> "TRANSFERENCIA_RESPALDO_APROBADO_UBM".equals(b.getAccionRealizada())
                                                && "transferencias_custodia".equals(b.getTablaAfectada())));
        }
}
