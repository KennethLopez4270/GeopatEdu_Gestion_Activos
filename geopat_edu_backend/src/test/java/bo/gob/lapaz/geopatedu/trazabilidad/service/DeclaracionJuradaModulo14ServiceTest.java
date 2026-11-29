package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.util.DeclaracionHashUtil;
import com.lowagie.text.pdf.PdfReader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeclaracionJuradaModulo14ServiceTest {

        @Mock
        private DeclaracionJuradaRepository declaracionJuradaRepository;
        @Mock
        private DetalleDeclaracionActivoRepository detalleDeclaracionActivoRepository;
        @Mock
        private SieInfraestructuraRepository sieInfraestructuraRepository;
        @Mock
        private UnidadEducativaRepository unidadEducativaRepository;
        @Mock
        private ActivoFijoRepository activoFijoRepository;
        @Mock
        private UsuarioRepository usuarioRepository;
        @Mock
        private NotificacionService notificacionService;
        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;
        @Mock
        private GeneradorPdfService generadorPdfService;
        @Mock
        private RelevoCustodiaRepository relevoCustodiaRepository;
        @Mock
        private HistorialMovimientoRepository historialMovimientoRepository;
        @Mock
        private TransferenciaCustodiaRepository transferenciaCustodiaRepository;

        @InjectMocks
        private DeclaracionJuradaServiceImpl service;

        private SieInfraestructura infra;
        private UnidadEducativa ue;
        private Usuario directorTitular;
        private Usuario adminUbm;

        @BeforeEach
        void setUp() {
                infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);
                infra.setCodigoSieInfraestructura("80730001");
                infra.setNombreEdificio("Edificio Central");

                ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Copacabana");
                ue.setCodigoSieAcademico("80731010");
                ue.setTurno(4);
                ue.setSieInfraestructura(infra);
                ue.setUsuarioDirectorTitularActual(4);
                infra.setUeResponsable(ue);

                directorTitular = new Usuario();
                directorTitular.setIdUsuario(4);
                directorTitular.setRol(4);
                directorTitular.setNombres("Elena");
                directorTitular.setApellidos("Paredes");
                directorTitular.setMarcaBaja(false);
                directorTitular.setUnidadEducativa(ue);

                adminUbm = new Usuario();
                adminUbm.setIdUsuario(1);
                adminUbm.setRol(1);
                adminUbm.setCarnetIdentidad("1000001");
                adminUbm.setNombres("Admin");
                adminUbm.setApellidos("UBM");
                adminUbm.setMarcaBaja(false);

                ReflectionTestUtils.setField(service, "historialMovimientoRepository", historialMovimientoRepository);
                ReflectionTestUtils.setField(service, "transferenciaCustodiaRepository",
                                transferenciaCustodiaRepository);
        }

        @Test
        void testListarTodasDeclaracionesPorUe_NoFiltraDatosDeOtrasUesCuandoEstaVacia() {
                when(declaracionJuradaRepository.findByUnidadEducativa_IdUeOrderByFechaFirmaDigitalDesc(99))
                                .thenReturn(List.of());

                List<DeclaracionJuradaDTO> resultado = service.listarTodasDeclaraciones(99);

                assertTrue(resultado.isEmpty());
                verify(declaracionJuradaRepository, never()).findAllByOrderByFechaFirmaDigitalDesc();
        }

        @Test
        void testGenerarCierreGestionAnual_BloqueaRelevoAbiertoUeAcefalaInactivoYCeroActivos() {
                DeclaracionCierreAnualCreateDTO dto = DeclaracionCierreAnualCreateDTO.builder()
                                .idUe(10)
                                .usuarioDirector(4)
                                .gestion(2026)
                                .tipoAlcance(1)
                                .build();

                // 1. Director inactivo
                Usuario inactivo = new Usuario();
                inactivo.setIdUsuario(4);
                inactivo.setRol(4);
                inactivo.setMarcaBaja(true);
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(inactivo));
                assertThrows(SecurityException.class, () -> service.generarCierreGestionAnual(dto));

                // 2. U.E. acéfala (usuarioDirectorTitularActual == null)
                ue.setUsuarioDirectorTitularActual(null);
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
                assertThrows(SecurityException.class, () -> service.generarCierreGestionAnual(dto));

                // 3. Relevo de custodia abierto en PENDIENTE_FIRMA / EN_VALIDACION_UBM
                ue.setUsuarioDirectorTitularActual(4);
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));

                // 4. 0 activos en el alcance seleccionado
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                                .thenReturn(false);
                when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026)).thenReturn(List.of());
                when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of());
                assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));
        }

        @Test
        void testSubirPdfSelladoCierre_ValidaMagiaPdfTamanoEstadoYBitacora() {
                DeclaracionJurada dec = new DeclaracionJurada();
                dec.setIdDeclaracion(50);
                dec.setUnidadEducativa(ue);
                dec.setSieInfraestructura(infra);
                dec.setCodigoVerificacionUuid("UUID-DEC-50");
                dec.setEstadoDeclaracion(1);

                byte[] pdfValido = "%PDF-1.4 contenido sellado oficial".getBytes(StandardCharsets.US_ASCII);
                byte[] noPdf = "<html>no soy pdf</html>".getBytes(StandardCharsets.UTF_8);
                byte[] gigante = new byte[15 * 1024 * 1024 + 10];
                gigante[0] = '%';
                gigante[1] = 'P';
                gigante[2] = 'D';
                gigante[3] = 'F';
                gigante[4] = '-';

                // Rechaza no-PDF y > 15MB
                assertThrows(IllegalArgumentException.class, () -> service.subirPdfSelladoCierre(50, noPdf, 4));
                assertThrows(IllegalArgumentException.class, () -> service.subirPdfSelladoCierre(50, gigante, 4));

                // Rechaza estados 3 (Enviada) y 4 (Aprobada)
                when(declaracionJuradaRepository.findById(50)).thenReturn(Optional.of(dec));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));

                dec.setEstadoDeclaracion(3);
                assertThrows(IllegalStateException.class, () -> service.subirPdfSelladoCierre(50, pdfValido, 4));

                dec.setEstadoDeclaracion(4);
                assertThrows(IllegalStateException.class, () -> service.subirPdfSelladoCierre(50, pdfValido, 4));

                // Acepta estado 5 (Observada) -> pasa a 3 y registra CARGA_PDF_CIERRE_GESTION
                dec.setEstadoDeclaracion(5);
                when(declaracionJuradaRepository.save(any(DeclaracionJurada.class)))
                                .thenAnswer(inv -> inv.getArgument(0));
                when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(50))
                                .thenReturn(List.of());

                DeclaracionJuradaDTO res = service.subirPdfSelladoCierre(50, pdfValido, 4);

                assertEquals(3, res.getEstadoDeclaracion());
                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(captor.capture());
                assertEquals("DECLARACION_FIRMADA_DIRECTOR", captor.getValue().getAccionRealizada());
                assertEquals("declaraciones_juradas", captor.getValue().getTablaAfectada());
                assertEquals(50, captor.getValue().getIdRegistroAfectado());
        }

        @Test
        void testValidarCierreUbm_ValidaRolEstadoPdfDictamenYBitacora() {
                DeclaracionJurada dec = new DeclaracionJurada();
                dec.setIdDeclaracion(60);
                dec.setUnidadEducativa(ue);
                dec.setSieInfraestructura(infra);
                dec.setUsuarioDirector(4);
                dec.setGestion(2026);
                dec.setCodigoVerificacionUuid("UUID-DEC-60");
                dec.setEstadoDeclaracion(3);
                dec.setDocumentoSellado("%PDF-1.4 sellado".getBytes(StandardCharsets.US_ASCII));

                when(declaracionJuradaRepository.findById(60)).thenReturn(Optional.of(dec));

                // 1. Usuario null o no-Rol 1 rechazado
                assertThrows(SecurityException.class, () -> service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(null).aprobado(true).build()));

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
                assertThrows(SecurityException.class, () -> service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(4).aprobado(true).build()));

                // 2. Estado distinto de 3 rechazado
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                dec.setEstadoDeclaracion(1);
                assertThrows(IllegalStateException.class, () -> service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).aprobado(true).build()));

                // 3. Sin documentoSellado rechazado
                dec.setEstadoDeclaracion(3);
                dec.setDocumentoSellado(null);
                assertThrows(IllegalStateException.class, () -> service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).aprobado(true).build()));

                // 4. Observar sin dictamenUbm rechazado
                dec.setDocumentoSellado("%PDF-1.4 sellado".getBytes(StandardCharsets.US_ASCII));
                assertThrows(IllegalArgumentException.class, () -> service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).aprobado(false).dictamenUbm("   ")
                                                .build()));

                // 5. Aprobación exitosa (3 -> 4) registra DECLARACION_SELLADA_UBM
                when(declaracionJuradaRepository.save(any(DeclaracionJurada.class)))
                                .thenAnswer(inv -> inv.getArgument(0));
                when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(60))
                                .thenReturn(List.of());

                DeclaracionJuradaDTO aprobada = service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder()
                                                .idUsuarioUbm(1)
                                                .aprobado(true)
                                                .archivoContrafirmaPdf("%PDF-1.4 contrafirmado UBM"
                                                                .getBytes(StandardCharsets.US_ASCII))
                                                .dictamenUbm("Validado conforme al padrón UBM.")
                                                .build());

                assertEquals(4, aprobada.getEstadoDeclaracion());

                // 6. Observación exitosa (3 -> 5) registra OBSERVACION_CIERRE_UBM
                dec.setEstadoDeclaracion(3);
                DeclaracionJuradaDTO observada = service.validarCierreUbm(60,
                                ValidacionUbmDeclaracionDTO.builder()
                                                .idUsuarioUbm(1)
                                                .aprobado(false)
                                                .dictamenUbm("Falta sello seco en hoja 2.")
                                                .build());

                assertEquals(5, observada.getEstadoDeclaracion());

                ArgumentCaptor<BitacoraCreateDTO> captor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService, org.mockito.Mockito.times(2)).registrarEvento(captor.capture());
                assertEquals("DECLARACION_SELLADA_UBM", captor.getAllValues().get(0).getAccionRealizada());
                assertEquals("OBSERVACION_CIERRE_UBM", captor.getAllValues().get(1).getAccionRealizada());
        }

        private ActivoFijo crearActivoConsolidado(int id, String codigo, int estadoLegal) {
                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(100);
                amb.setNombreAmbiente("Aula 1A");
                amb.setTipoUso(1);
                amb.setUnidadEducativa(ue);
                amb.setSieInfraestructura(infra);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setNombreBien("Pupitre Bipersonal");

                ActivoFijo a = new ActivoFijo();
                a.setIdActivo(id);
                a.setCodigoPatrimonial(codigo);
                a.setEstadoFisico(1);
                a.setEstadoLegal(estadoLegal);
                a.setEsOperativo(true);
                a.setMarcaBaja(false);
                a.setAmbiente(amb);
                a.setCatalogoBien(cat);
                return a;
        }

        @Test
        void testGenerarCierreGestionAnual_EmisionAsistidaPorUbm_ExitoNotificacionBitacoraYHash() {
                ActivoFijo act1 = crearActivoConsolidado(101, "100000000000101", 1);
                ActivoFijo act2 = crearActivoConsolidado(102, "100000000000102", 1);

                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                                .thenReturn(false);
                when(transferenciaCustodiaRepository
                                .findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
                                                10, 10))
                                .thenReturn(List.of());
                when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026)).thenReturn(List.of());
                when(declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraAndGestion(1, 2026))
                                .thenReturn(List.of());
                when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of(act1, act2));
                when(historialMovimientoRepository.findIdsActivosConTramiteBajaAbierto(List.of(101, 102)))
                                .thenReturn(List.of());
                when(generadorPdfService.generarPdfDeclaracionJuradaAnual(any(), eq(ue), eq(directorTitular), any()))
                                .thenReturn("%PDF-1.4 asistido".getBytes(StandardCharsets.US_ASCII));
                when(declaracionJuradaRepository.save(any(DeclaracionJurada.class))).thenAnswer(inv -> {
                        DeclaracionJurada d = inv.getArgument(0);
                        d.setIdDeclaracion(77);
                        return d;
                });
                when(detalleDeclaracionActivoRepository.save(any(DetalleDeclaracionActivo.class)))
                                .thenAnswer(inv -> inv.getArgument(0));

                DeclaracionCierreAnualCreateDTO dto = DeclaracionCierreAnualCreateDTO.builder()
                                .idUe(10)
                                .usuarioDirector(1)
                                .gestion(2026)
                                .tipoAlcance(1)
                                .emisionAsistidaUbm(true)
                                .motivoEmisionAsistida("Asistencia presencial en oficina UBM por corte de red")
                                .observacion("Conformidad general.")
                                .build();

                DeclaracionJuradaDTO res = service.generarCierreGestionAnual(dto);

                assertEquals(77, res.getIdDeclaracion());
                assertEquals(4, res.getUsuarioDirector());
                assertEquals(Boolean.TRUE, res.getEmisionAsistidaUbm());
                assertTrue(res.getObservacion().startsWith("[EMISIÓN ASISTIDA POR UBM"));
                assertTrue(res.getObservacion().contains("Asistencia presencial en oficina UBM"));
                assertNotNull(res.getHashSha256Padron());
                assertEquals(64, res.getHashSha256Padron().length());

                // Notificación enviada al Director Titular
                ArgumentCaptor<NotificacionCreateDTO> notifCaptor = ArgumentCaptor
                                .forClass(NotificacionCreateDTO.class);
                verify(notificacionService).crearNotificacion(notifCaptor.capture());
                assertEquals(4, notifCaptor.getValue().getUsuarioDestino());

                // Bitácora registrada con operador UBM y acción específica
                ArgumentCaptor<BitacoraCreateDTO> bitCaptor = ArgumentCaptor.forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(bitCaptor.capture());
                assertEquals(1, bitCaptor.getValue().getIdUsuario());
                assertEquals("GENERACION_CIERRE_GESTION_ASISTIDA_UBM", bitCaptor.getValue().getAccionRealizada());
                assertEquals("declaraciones_juradas", bitCaptor.getValue().getTablaAfectada());
        }

        @Test
        void testGenerarCierreGestionAnual_RechazaUbmSinConfirmacionOMotivoYRechazaRol3Dme() {
                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));

                // 1. Admin UBM sin emisionAsistidaUbm=true -> SecurityException
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                assertThrows(SecurityException.class, () -> service.generarCierreGestionAnual(
                                DeclaracionCierreAnualCreateDTO.builder()
                                                .idUe(10).usuarioDirector(1).gestion(2026).tipoAlcance(1)
                                                .emisionAsistidaUbm(false).motivoEmisionAsistida("Motivo").build()));

                // 2. Admin UBM con emisionAsistidaUbm=true pero motivo vacío ->
                // IllegalArgumentException
                assertThrows(IllegalArgumentException.class, () -> service.generarCierreGestionAnual(
                                DeclaracionCierreAnualCreateDTO.builder()
                                                .idUe(10).usuarioDirector(1).gestion(2026).tipoAlcance(1)
                                                .emisionAsistidaUbm(true).motivoEmisionAsistida("   ").build()));

                // 3. Rol 3 DME -> SecurityException
                Usuario dme = new Usuario();
                dme.setIdUsuario(3);
                dme.setRol(3);
                dme.setMarcaBaja(false);
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(dme));
                assertThrows(SecurityException.class, () -> service.generarCierreGestionAnual(
                                DeclaracionCierreAnualCreateDTO.builder()
                                                .idUe(10).usuarioDirector(3).gestion(2026).tipoAlcance(1).build()));
        }

        @Test
        void testGenerarCierreGestionAnual_BloqueaTransferenciaPendienteEstadoLegal2y3YBajaAbierta() {
                DeclaracionCierreAnualCreateDTO dto = DeclaracionCierreAnualCreateDTO.builder()
                                .idUe(10).usuarioDirector(4).gestion(2026).tipoAlcance(1).build();

                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), any()))
                                .thenReturn(false);

                // 1. Transferencia entre U.E. en PENDIENTE_FIRMA
                TransferenciaCustodia trfPendiente = new TransferenciaCustodia();
                trfPendiente.setIdTransferencia(9);
                trfPendiente.setCodigoActa("TRF-2026-0009");
                trfPendiente.setEstadoActa("PENDIENTE_FIRMA");
                when(transferenciaCustodiaRepository
                                .findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
                                                10, 10))
                                .thenReturn(List.of(trfPendiente));
                assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));

                // 2. Activo con estadoLegal = 2 (transitorio)
                when(transferenciaCustodiaRepository
                                .findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
                                                10, 10))
                                .thenReturn(List.of());
                when(declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(10, 2026)).thenReturn(List.of());
                when(activoFijoRepository.findActivosExclusivosPorUe(10))
                                .thenReturn(List.of(crearActivoConsolidado(201, "100000000000201", 2)));
                assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));

                // 3. Activo con estadoLegal = 3 (congelado en baja)
                when(activoFijoRepository.findActivosExclusivosPorUe(10))
                                .thenReturn(List.of(crearActivoConsolidado(202, "100000000000202", 3)));
                assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));

                // 4. Activo consolidado pero con trámite de baja abierto en
                // historial_movimientos
                when(activoFijoRepository.findActivosExclusivosPorUe(10))
                                .thenReturn(List.of(crearActivoConsolidado(203, "100000000000203", 1)));
                when(historialMovimientoRepository.findIdsActivosConTramiteBajaAbierto(List.of(203)))
                                .thenReturn(List.of(203));
                assertThrows(IllegalStateException.class, () -> service.generarCierreGestionAnual(dto));
        }

        @Test
        void testHashSha256Deterministico_EmisionVerificarUuidYPdfImpreso() throws Exception {
                ActivoFijo a1 = crearActivoConsolidado(301, "100000000000301", 1);
                ActivoFijo a2 = crearActivoConsolidado(302, "100000000000302", 1);

                DeclaracionJurada decl = new DeclaracionJurada();
                decl.setIdDeclaracion(88);
                decl.setUnidadEducativa(ue);
                decl.setSieInfraestructura(infra);
                decl.setUsuarioDirector(4);
                decl.setGestion(2026);
                decl.setTipoAlcance(1);
                decl.setTotalActivosValidados(2);
                decl.setCodigoVerificacionUuid("550e8400-e29b-41d4-a716-446655440088");
                decl.setObservacion("[EMISIÓN ASISTIDA POR UBM — Operador: Admin UBM | Motivo: Prueba]");

                String hashDesdeActivos = DeclaracionHashUtil.calcularSha256PadronDesdeActivos(decl, List.of(a2, a1));

                DetalleDeclaracionActivo d1 = new DetalleDeclaracionActivo();
                d1.setActivoFijo(a1);
                d1.setEstadoFisicoAlFirmar(1);
                d1.setEsOperativoAlFirmar(true);
                DetalleDeclaracionActivo d2 = new DetalleDeclaracionActivo();
                d2.setActivoFijo(a2);
                d2.setEstadoFisicoAlFirmar(1);
                d2.setEsOperativoAlFirmar(true);

                when(declaracionJuradaRepository.findByCodigoVerificacionUuid("550e8400-e29b-41d4-a716-446655440088"))
                                .thenReturn(Optional.of(decl));
                when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(88))
                                .thenReturn(List.of(d1, d2));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));

                DeclaracionJuradaDTO verificado = service.verificarPorUuid("550e8400-e29b-41d4-a716-446655440088");
                assertEquals(hashDesdeActivos, verificado.getHashSha256Padron());
                assertEquals(Boolean.TRUE, verificado.getEmisionAsistidaUbm());

                // Verificar impresión física del SHA-256 en el PDF real generado por OpenPDF
                GeneradorPdfServiceImpl generadorReal = new GeneradorPdfServiceImpl();
                byte[] pdfBytes = generadorReal.generarPdfDeclaracionJuradaAnual(decl, ue, directorTitular,
                                List.of(a1, a2));
                PdfReader reader = new PdfReader(pdfBytes);
                String contenidoPdf = new String(reader.getPageContent(1), StandardCharsets.ISO_8859_1);
                reader.close();

                assertTrue(contenidoPdf.contains(hashDesdeActivos),
                                "El PDF oficial debe imprimir la huella SHA-256 exacta");
                assertTrue(contenidoPdf.contains("EMIS") && contenidoPdf.contains("ASISTIDA UBM"),
                                "El PDF oficial debe señalar la modalidad de emisión asistida UBM");
        }

        @Test
        void testSubirPdfSelladoCierre_AntiIdor_BloqueaDirectorOtraUeYModoSaliente() {
                DeclaracionJurada dec = new DeclaracionJurada();
                dec.setIdDeclaracion(50);
                dec.setUnidadEducativa(ue);
                dec.setSieInfraestructura(infra);
                dec.setCodigoVerificacionUuid("UUID-DEC-50");
                dec.setEstadoDeclaracion(1);

                byte[] pdfValido = "%PDF-1.4 contenido sellado oficial".getBytes(StandardCharsets.US_ASCII);

                when(declaracionJuradaRepository.findById(50)).thenReturn(Optional.of(dec));

                // 1. Director de otra U.E. (idUe = 99) intentando firmar acta de U.E. 10 ->
                // Bloqueado con SecurityException
                Usuario directorOtraUe = new Usuario();
                directorOtraUe.setIdUsuario(5);
                directorOtraUe.setRol(4);
                directorOtraUe.setMarcaBaja(false);
                UnidadEducativa ueOtra = new UnidadEducativa();
                ueOtra.setIdUe(99);
                directorOtraUe.setUnidadEducativa(ueOtra);

                when(usuarioRepository.findById(5)).thenReturn(Optional.of(directorOtraUe));
                assertThrows(SecurityException.class, () -> service.subirPdfSelladoCierre(50, pdfValido, 5));

                // 2. Rol no autorizado (ej. Rol 2 Docente) -> Bloqueado con SecurityException
                Usuario docente = new Usuario();
                docente.setIdUsuario(6);
                docente.setRol(2);
                docente.setMarcaBaja(false);
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(docente));
                assertThrows(SecurityException.class, () -> service.subirPdfSelladoCierre(50, pdfValido, 6));
        }

        @Test
        void testContrafirmarDeclaracionUbm_ExclusivoRol1_ValidacionesYTransicion() {
                DeclaracionJurada dec = new DeclaracionJurada();
                dec.setIdDeclaracion(70);
                dec.setUnidadEducativa(ue);
                dec.setSieInfraestructura(infra);
                dec.setUsuarioDirector(4);
                dec.setGestion(2026);
                dec.setCodigoVerificacionUuid("UUID-DEC-70");
                dec.setEstadoDeclaracion(3); // PENDIENTE_CONTRAFIRMA_UBM
                dec.setDocumentoSellado("%PDF-1.4 firma director".getBytes(StandardCharsets.US_ASCII));
                dec.setEstaSellado(false);

                when(declaracionJuradaRepository.findById(70)).thenReturn(Optional.of(dec));

                byte[] contrafirmaPdf = "%PDF-1.4 contrafirma oficial UBM con doble firma"
                                .getBytes(StandardCharsets.US_ASCII);

                // 1. Rol no UBM (Director) bloqueado con SecurityException
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
                assertThrows(SecurityException.class, () -> service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(4).accion("APROBAR").build(),
                                contrafirmaPdf));

                // 2. Estado incorrecto (ej. 1 PENDIENTE_FIRMA_DIRECTOR) rechazado con
                // IllegalStateException
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                dec.setEstadoDeclaracion(1);
                assertThrows(IllegalStateException.class, () -> service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).accion("APROBAR").build(),
                                contrafirmaPdf));

                dec.setEstadoDeclaracion(3);

                // 3. Decisión APROBAR sin PDF obligatorio o no-PDF -> Rechazado con
                // IllegalArgumentException
                assertThrows(IllegalArgumentException.class, () -> service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).accion("APROBAR").build(),
                                null));

                byte[] archivoInvalido = "no-es-pdf".getBytes(StandardCharsets.UTF_8);
                assertThrows(IllegalArgumentException.class, () -> service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).accion("APROBAR").build(),
                                archivoInvalido));

                // 4. Decisión APROBAR exitosa con PDF: transiciona a 4, estaSellado=true,
                // fechaSellado != null, sobreescribe documento
                when(declaracionJuradaRepository.save(any(DeclaracionJurada.class)))
                                .thenAnswer(inv -> inv.getArgument(0));
                when(detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(70))
                                .thenReturn(List.of());

                DeclaracionJuradaDTO aprobada = service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder()
                                                .idUsuarioUbm(1)
                                                .accion("APROBAR")
                                                .dictamenUbm("Aprobado y sellado oficialmente por UBM")
                                                .build(),
                                contrafirmaPdf);

                assertEquals(4, aprobada.getEstadoDeclaracion());
                assertTrue(dec.getEstaSellado());
                assertNotNull(dec.getFechaSellado());
                assertEquals(contrafirmaPdf, dec.getDocumentoSellado());

                // 5. Decisión OBSERVAR_ACTA sin dictamen -> Rechazado con
                // IllegalArgumentException
                dec.setEstadoDeclaracion(3);
                assertThrows(IllegalArgumentException.class, () -> service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder().idUsuarioUbm(1).accion("OBSERVAR_ACTA")
                                                .dictamenUbm("  ").build(),
                                null));

                // 6. Decisión OBSERVAR_ACTA exitosa: transiciona a 5, estaSellado=false, no
                // exige PDF
                DeclaracionJuradaDTO observada = service.contrafirmarDeclaracionUbm(70,
                                ValidacionUbmDeclaracionDTO.builder()
                                                .idUsuarioUbm(1)
                                                .accion("OBSERVAR_ACTA")
                                                .dictamenUbm("Corregir firma ilegible en casilla Director")
                                                .build(),
                                null);

                assertEquals(5, observada.getEstadoDeclaracion());
                assertEquals(Boolean.FALSE, dec.getEstaSellado());
        }

        @Test
        void testObtenerPdfSellado_RBAC_AntiIdor() {
                DeclaracionJurada dec = new DeclaracionJurada();
                dec.setIdDeclaracion(80);
                dec.setUnidadEducativa(ue);
                dec.setSieInfraestructura(infra);
                dec.setEstadoDeclaracion(3);
                byte[] docBytes = "%PDF-1.4 documento preliminar firmado".getBytes(StandardCharsets.US_ASCII);
                dec.setDocumentoSellado(docBytes);

                when(declaracionJuradaRepository.findById(80)).thenReturn(Optional.of(dec));

                // 1. Rol 1 UBM puede descargar en estado 3
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(adminUbm));
                byte[] pdfUbm = service.obtenerPdfSellado(80, 1);
                assertEquals(docBytes, pdfUbm);

                // 2. Rol 4 Director de la misma U.E. puede descargar en estado 3
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorTitular));
                byte[] pdfDir = service.obtenerPdfSellado(80, 4);
                assertEquals(docBytes, pdfDir);

                // 3. Rol 4 Director de OTRA U.E. es bloqueado con SecurityException
                Usuario dirOtraUe = new Usuario();
                dirOtraUe.setIdUsuario(9);
                dirOtraUe.setRol(4);
                dirOtraUe.setMarcaBaja(false);
                UnidadEducativa ueOtra = new UnidadEducativa();
                ueOtra.setIdUe(99);
                dirOtraUe.setUnidadEducativa(ueOtra);

                when(usuarioRepository.findById(9)).thenReturn(Optional.of(dirOtraUe));
                assertThrows(SecurityException.class, () -> service.obtenerPdfSellado(80, 9));
        }

    @Test
    void testResolverActivosPorAlcanceYCustodio_ExcluyeEstrictamenteActivosDadosDeBajaEnAlcances123() {
        ActivoFijo vigenteExcl = new ActivoFijo();
        vigenteExcl.setIdActivo(901);
        vigenteExcl.setCodigoPatrimonial("100000000000901");
        vigenteExcl.setUsuarioCustodio(4);
        vigenteExcl.setEstadoLegal(1);
        vigenteExcl.setMarcaBaja(false);

        ActivoFijo bajaExcl = new ActivoFijo();
        bajaExcl.setIdActivo(902);
        bajaExcl.setCodigoPatrimonial("100000000000902");
        bajaExcl.setUsuarioCustodio(1);
        bajaExcl.setEstadoLegal(4);
        bajaExcl.setMarcaBaja(true);

        ActivoFijo vigenteComp = new ActivoFijo();
        vigenteComp.setIdActivo(903);
        vigenteComp.setCodigoPatrimonial("100000000000903");
        vigenteComp.setUsuarioCustodio(4);
        vigenteComp.setEstadoLegal(1);
        vigenteComp.setMarcaBaja(false);

        ActivoFijo bajaComp = new ActivoFijo();
        bajaComp.setIdActivo(904);
        bajaComp.setCodigoPatrimonial("100000000000904");
        bajaComp.setUsuarioCustodio(null);
        bajaComp.setEstadoLegal(4);
        bajaComp.setMarcaBaja(true);

        when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(infra.getIdSieInfraestructura()))
                .thenReturn(List.of(ue));
        when(activoFijoRepository.findActivosExclusivosPorUe(ue.getIdUe())).thenReturn(List.of(vigenteExcl, bajaExcl));
        when(activoFijoRepository.findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura()))
                .thenReturn(List.of(vigenteComp, bajaComp));

        List<ActivoFijo> alc1 = service.resolverActivosPorAlcanceYCustodio(ue, infra, 1, 4, true);
        assertEquals(1, alc1.size());
        assertEquals(901, alc1.get(0).getIdActivo());

        List<ActivoFijo> alc2 = service.resolverActivosPorAlcanceYCustodio(ue, infra, 2, 4, true);
        assertEquals(1, alc2.size());
        assertEquals(903, alc2.get(0).getIdActivo());

        List<ActivoFijo> alc3 = service.resolverActivosPorAlcanceYCustodio(ue, infra, 3, 4, true);
        assertEquals(2, alc3.size());
        assertTrue(alc3.stream().noneMatch(a -> Boolean.TRUE.equals(a.getMarcaBaja()) || Integer.valueOf(4).equals(a.getEstadoLegal())));
    }
}
