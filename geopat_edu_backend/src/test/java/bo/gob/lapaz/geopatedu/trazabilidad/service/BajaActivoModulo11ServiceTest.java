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
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BajaActivoModulo11ServiceTest {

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

        private UnidadEducativa ue;
        private UnidadEducativa ueOtra;
        private Ambiente ambiente;
        private ActivoFijo activo;
        private Usuario usuarioDirector;
        private Usuario usuarioConserje;
        private Usuario usuarioUbm;
        private byte[] pdfValido;

        @BeforeEach
        void setUp() {
                pdfValido = "%PDF-1.4 Documento oficial GAMLP".getBytes(StandardCharsets.UTF_8);

                ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Copacabana");
                ue.setCodigoSieAcademico("80730001");
                ue.setUsuarioDirectorTitularActual(4);

                ueOtra = new UnidadEducativa();
                ueOtra.setIdUe(20);
                ueOtra.setNombreColegio("U.E. Bolívar");

                ambiente = new Ambiente();
                ambiente.setIdAmbiente(101);
                ambiente.setNombreAmbiente("Aula 101");
                ambiente.setUnidadEducativa(ue);
                ambiente.setTipoUso(1);

                CatalogoBien cat = new CatalogoBien();
                cat.setNombreBien("Pupitre Metálico");

                activo = new ActivoFijo();
                activo.setIdActivo(500);
                activo.setCodigoPatrimonial("100000000000500");
                activo.setAmbiente(ambiente);
                activo.setCatalogoBien(cat);
                activo.setUsuarioCustodio(4);
                activo.setEstadoFisico(1);
                activo.setEstadoLegal(1);
                activo.setEsOperativo(true);
                activo.setMarcaBaja(false);

                usuarioDirector = new Usuario();
                usuarioDirector.setIdUsuario(4);
                usuarioDirector.setRol(4);
                usuarioDirector.setUnidadEducativa(ue);
                usuarioDirector.setNombres("Víctor");
                usuarioDirector.setApellidos("Morales");
                usuarioDirector.setMarcaBaja(false);

                usuarioConserje = new Usuario();
                usuarioConserje.setIdUsuario(6);
                usuarioConserje.setRol(6);
                usuarioConserje.setUnidadEducativa(ue);
                usuarioConserje.setNombres("Juan");
                usuarioConserje.setApellidos("Pérez");
                usuarioConserje.setMarcaBaja(false);

                usuarioUbm = new Usuario();
                usuarioUbm.setIdUsuario(1);
                usuarioUbm.setRol(1);
                usuarioUbm.setNombres("Elena");
                usuarioUbm.setApellidos("Paredes");
                usuarioUbm.setMarcaBaja(false);
        }

        @Test
        @DisplayName("Estado 7 (REPARAR_EN_COLEGIO) separado de 5 (OBSERVADO_UBM): cierra trámite, restaura estadoLegal=1, audita y bloquea reenvío a UBM")
        void testRepararEnColegioUsaEstado7YBloqueaReenvioAUbm() {
                activo.setEstadoLegal(3);
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(70);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(1);
                mov.setTipoMovimiento(6);
                mov.setUsuarioEmisor(6);

                when(historialMovimientoRepository.findById(70)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                VistoBuenoDirectorDTO dtoReparar = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("REPARAR_EN_COLEGIO")
                                .observacionesDirectivas("Se ordena soldadura y refuerzo en taller del colegio")
                                .build();

                HistorialMovimientoDTO res = service.procesarVistoBuenoDirector(70, dtoReparar);
                assertEquals(7, res.getEstadoMovimiento());
                assertEquals(1, activo.getEstadoLegal());
                verify(bitacoraAuditoriaService)
                                .registrarEvento(argThat(b -> "REPARACION_INTERNA_ACTIVO".equals(b.getAccionRealizada())
                                                && "historial_movimientos".equals(b.getTablaAfectada())
                                                && Integer.valueOf(70).equals(b.getIdRegistroAfectado())));

                // Intentar reenviar a UBM un expediente ya cerrado en estado 7 debe fallar
                VistoBuenoDirectorDTO dtoReenvio = VistoBuenoDirectorDTO.builder()
                                .idUsuarioDirector(4)
                                .accion("SOLICITAR_BAJA_UBM")
                                .observacionesDirectivas("Intento de reabrir trámite ya reparado internamente")
                                .build();
                assertThrows(IllegalStateException.class, () -> service.procesarVistoBuenoDirector(70, dtoReenvio));
        }

        @Test
        @DisplayName("reportarDanoActivo: bloquea duplicado, activo dado de baja, estadoLegal=2, relevo abierto y RBAC inválido; audita REPORTE_DANO_ACTIVO")
        void testReportarDanoBloqueosIntegridadRbacYBitacora() {
                ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                                .idActivo(500)
                                .usuarioReporto(6)
                                .nuevoEstadoFisico(4)
                                .esOperativo(false)
                                .observacion("Estructura totalmente vencida y sin reparación")
                                .evidenciaFoto("data:image/jpeg;base64,/9j/4AAQ==")
                                .tipoBaja(1)
                                .build();

                // 1. Usuario inactivo -> 403
                Usuario inactivo = new Usuario();
                inactivo.setIdUsuario(6);
                inactivo.setRol(6);
                inactivo.setUnidadEducativa(ue);
                inactivo.setMarcaBaja(true);
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(inactivo));
                assertThrows(SecurityException.class, () -> service.reportarDanoActivo(dto));

                // 2. Rol no autorizado (DME rol 3) -> 403
                Usuario dme = new Usuario();
                dme.setIdUsuario(6);
                dme.setRol(3);
                dme.setMarcaBaja(false);
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(dme));
                assertThrows(SecurityException.class, () -> service.reportarDanoActivo(dto));

                // 3. Funcionario de otra UE -> 403
                Usuario ajeno = new Usuario();
                ajeno.setIdUsuario(6);
                ajeno.setRol(6);
                ajeno.setUnidadEducativa(ueOtra);
                ajeno.setMarcaBaja(false);
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(ajeno));
                when(activoFijoRepository.findById(500)).thenReturn(Optional.of(activo));
                assertThrows(SecurityException.class, () -> service.reportarDanoActivo(dto));

                // 4. Activo con marcaBaja = true -> IllegalStateException
                when(usuarioRepository.findById(6)).thenReturn(Optional.of(usuarioConserje));
                activo.setMarcaBaja(true);
                assertThrows(IllegalStateException.class, () -> service.reportarDanoActivo(dto));
                activo.setMarcaBaja(false);

                // 5. Activo con estadoLegal = 2 (en relevo/traspaso) -> IllegalStateException
                activo.setEstadoLegal(2);
                assertThrows(IllegalStateException.class, () -> service.reportarDanoActivo(dto));
                activo.setEstadoLegal(1);

                // 6. Trámite de baja abierto duplicado -> IllegalStateException
                when(historialMovimientoRepository.existeTramiteBajaAbierto(500)).thenReturn(true);
                assertThrows(IllegalStateException.class, () -> service.reportarDanoActivo(dto));
                when(historialMovimientoRepository.existeTramiteBajaAbierto(500)).thenReturn(false);

                // 7. Relevo abierto en la UE -> IllegalStateException
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), anyCollection()))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> service.reportarDanoActivo(dto));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), anyCollection()))
                                .thenReturn(false);

                // 8. Caso exitoso registra REPORTE_DANO_ACTIVO en bitácora
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(505);
                        return m;
                });

                HistorialMovimientoDTO creado = service.reportarDanoActivo(dto);
                assertEquals(505, creado.getIdMovimiento());
                assertEquals(1, creado.getEstadoMovimiento());
                verify(bitacoraAuditoriaService)
                                .registrarEvento(argThat(b -> "REPORTE_DANO_ACTIVO".equals(b.getAccionRealizada())
                                                && "historial_movimientos".equals(b.getTablaAfectada())
                                                && Integer.valueOf(505).equals(b.getIdRegistroAfectado())));
        }

        @Test
        @DisplayName("resolverBajaUbm: RBAC activo, estado==3 estricto, relevo abierto, PDF sellado al aprobar, restauración físico 4->3 al rechazar y bitácora")
        void testResolverBajaUbmReglasIntegrales() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(80);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3);
                mov.setTipoMovimiento(6);
                activo.setEstadoFisico(4);
                activo.setEstadoLegal(3);
                activo.setEsOperativo(false);

                // 1. No-UBM o UBM inactivo -> SecurityException
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                ResolucionBajaUbmDTO dtoNoUbm = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(4).aprobado(true).nroResolucion("RES-1")
                                .dictamenUbm("Dictamen de prueba válido").build();
                assertThrows(SecurityException.class, () -> service.resolverBajaUbm(80, dtoNoUbm));

                usuarioUbm.setMarcaBaja(true);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                ResolucionBajaUbmDTO dtoInactivo = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1).aprobado(true).nroResolucion("RES-1")
                                .dictamenUbm("Dictamen de prueba válido").build();
                assertThrows(SecurityException.class, () -> service.resolverBajaUbm(80, dtoInactivo));
                usuarioUbm.setMarcaBaja(false);

                // 2. Estado != 3 bloqueado
                mov.setEstadoMovimiento(1);
                when(historialMovimientoRepository.findById(80)).thenReturn(Optional.of(mov));
                assertThrows(IllegalStateException.class, () -> service.resolverBajaUbm(80, dtoInactivo));
                mov.setEstadoMovimiento(3);

                // 3. Relevo abierto bloquea dictamen UBM
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), anyCollection()))
                                .thenReturn(true);
                assertThrows(IllegalStateException.class, () -> service.resolverBajaUbm(80, dtoInactivo));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(10), anyCollection()))
                                .thenReturn(false);

                // 4. APROBAR sin nroResolucion -> IllegalArgumentException
                ResolucionBajaUbmDTO dtoSinRes = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1).aprobado(true).nroResolucion("   ")
                                .dictamenUbm("Dictamen válido de aprobación").build();
                assertThrows(IllegalArgumentException.class, () -> service.resolverBajaUbm(80, dtoSinRes));

                // 5. RECHAZAR restaura estadoLegal=1, esOperativo=true y estadoFisico 4->3
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));
                ResolucionBajaUbmDTO dtoRechazo = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(false)
                                .rechazoDefinitivo(true)
                                .accion("RECHAZAR")
                                .dictamenUbm("Rechazado: el bien puede ser rehabilitado en taller escolar.")
                                .build();
                HistorialMovimientoDTO resRechazo = service.resolverBajaUbm(80, dtoRechazo);
                assertEquals(6, resRechazo.getEstadoMovimiento());
                assertEquals(1, activo.getEstadoLegal());
                assertTrue(Boolean.TRUE.equals(activo.getEsOperativo()));
                assertEquals(3, activo.getEstadoFisico());
                verify(bitacoraAuditoriaService)
                                .registrarEvento(argThat(b -> "RECHAZO_BAJA_UBM".equals(b.getAccionRealizada())
                                                && "historial_movimientos".equals(b.getTablaAfectada())));

                // 6. APROBAR con PDF firmado guarda documentoRespaldoSellado + estaSellado=true
                // y audita APROBACION_BAJA_UBM
                mov.setEstadoMovimiento(3);
                activo.setEstadoLegal(3);
                activo.setMarcaBaja(false);
                when(documentoAdjuntoTramiteRepository
                                .existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(80,
                                                "application/pdf"))
                                .thenReturn(true);
                ResolucionBajaUbmDTO dtoAprobar = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .accion("APROBAR")
                                .nroResolucion("RES-UBM-BAJA-2026-080")
                                .dictamenUbm("Aprobación definitiva conforme a R.A. 002/2008 D.A.G.")
                                .tipoBaja(1)
                                .archivoResolucionPdf(pdfValido)
                                .build();

                HistorialMovimientoDTO resAprob = service.resolverBajaUbm(80, dtoAprobar);
                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR,
                                resAprob.getEstadoMovimiento());
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                assertEquals(3, activo.getEstadoLegal());
                assertFalse(Boolean.TRUE.equals(mov.getEstaSellado()));
                assertTrue(resAprob.getNroResolucionRespaldo().startsWith("ACTA-BAJ-"));
                assertTrue(resAprob.getNroResolucionRespaldo().contains("RES-UBM-BAJA-2026-080"));
                verify(bitacoraAuditoriaService).registrarEvento(
                                argThat(b -> "BAJA_PREAPROBADA_ACTA_EMITIDA".equals(b.getAccionRealizada())
                                                && "historial_movimientos".equals(b.getTablaAfectada())));
        }

        @Test
        @DisplayName("generarActaOficialBajaPdf: solo permitido en estado 4 (Aprobado) e invoca GeneradorPdfService")
        void testGenerarActaOficialBajaPdf() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(91);
                mov.setActivoFijo(activo);
                mov.setEstadoMovimiento(3);
                mov.setUsuarioAutorizador(1);
                when(historialMovimientoRepository.findById(91)).thenReturn(Optional.of(mov));

                assertThrows(IllegalStateException.class, () -> service.generarActaOficialBajaPdf(91));

                mov.setEstadoMovimiento(4);
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(generadorPdfService.generarPdfActaBajaDefinitiva(mov, usuarioDirector, usuarioUbm))
                                .thenReturn(pdfValido);

                byte[] resultado = service.generarActaOficialBajaPdf(91);
                assertArrayEquals(pdfValido, resultado);
                verify(generadorPdfService).generarPdfActaBajaDefinitiva(mov, usuarioDirector, usuarioUbm);
        }

        @Test
        @DisplayName("listarSolicitudesBaja: devuelve totalDocumentosAdjuntos real y fallback legado cuando hay 0 filas en tabla")
        void testListarBajas_TotalDocumentosAdjuntosRealYFallbackLegado() {
                HistorialMovimiento movConAdjuntos = new HistorialMovimiento();
                movConAdjuntos.setIdMovimiento(92);
                movConAdjuntos.setActivoFijo(activo);
                movConAdjuntos.setTipoMovimiento(6);
                movConAdjuntos.setEstadoMovimiento(3);
                movConAdjuntos.setEvidenciaFoto("data:image/jpeg;base64,/9j/4AAQ");

                HistorialMovimiento movSoloLegado = new HistorialMovimiento();
                movSoloLegado.setIdMovimiento(93);
                movSoloLegado.setActivoFijo(activo);
                movSoloLegado.setTipoMovimiento(6);
                movSoloLegado.setEstadoMovimiento(3);
                movSoloLegado.setEvidenciaFoto("data:image/jpeg;base64,/9j/4AAQ");

                DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen resPdf = org.mockito.Mockito
                                .mock(DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen.class);
                when(resPdf.getIdMovimiento()).thenReturn(92);
                when(resPdf.getContentType()).thenReturn("application/pdf");
                when(resPdf.getNombreArchivo()).thenReturn("informe.pdf");

                DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen resImg = org.mockito.Mockito
                                .mock(DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen.class);
                when(resImg.getIdMovimiento()).thenReturn(92);
                when(resImg.getContentType()).thenReturn("image/jpeg");

                when(historialMovimientoRepository.findBajasYReportesDano())
                                .thenReturn(java.util.List.of(movConAdjuntos, movSoloLegado));
                when(documentoAdjuntoTramiteRepository.findResumenesActivosByMovimientoIds(java.util.List.of(92, 93)))
                                .thenReturn(java.util.List.of(resPdf, resImg));

                java.util.List<HistorialMovimientoDTO> lista = service.listarTramitesBajas(null);

                assertEquals(2, lista.size());
                assertEquals(2, lista.get(0).getTotalDocumentosAdjuntos(),
                                "Debe exponer el conteo real de 2 adjuntos activos desde la tabla multi-adjuntos");
                assertEquals(1, lista.get(1).getTotalDocumentosAdjuntos(),
                                "Debe usar fallback legado (1 por evidenciaFoto) cuando hay 0 filas en tabla multi-adjuntos");
        }

        @Test
        @DisplayName("Pre-aprobación UBM genera ACTA-BAJ-YYYY-00001 secuencial/anual, pasa a estado 8 y mantiene marcaBaja=false, estadoLegal=3")
        void testPreaprobacionBaja_GeneraCorrelativoAnualSecuencialYMantieneCongelado() {
                int anio = java.time.LocalDateTime.now().getYear();
                when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-BAJ-" + anio + "-"))
                                .thenReturn(java.util.List.of());
                assertEquals("ACTA-BAJ-" + anio + "-00001", service.generarCorrelativoActaBajaAnual(anio));

                when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-BAJ-" + anio + "-"))
                                .thenReturn(java.util.List.of("ACTA-BAJ-" + anio + "-00001 | RES-01"));
                assertEquals("ACTA-BAJ-" + anio + "-00002", service.generarCorrelativoActaBajaAnual(anio));

                when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-BAJ-" + (anio + 1) + "-"))
                                .thenReturn(java.util.List.of());
                assertEquals("ACTA-BAJ-" + (anio + 1) + "-00001", service.generarCorrelativoActaBajaAnual(anio + 1));

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(120);
                mov.setActivoFijo(activo);
                mov.setAmbienteOrigen(ambiente);
                mov.setTipoMovimiento(6);
                mov.setEstadoMovimiento(3);
                mov.setUsuarioEmisor(4);
                mov.setCodigoVerificacionUuid("uuid-baja-120");
                activo.setMarcaBaja(false);
                activo.setEstadoLegal(3);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(historialMovimientoRepository.findById(120)).thenReturn(Optional.of(mov));
                when(documentoAdjuntoTramiteRepository
                                .existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(120,
                                                "application/pdf"))
                                .thenReturn(true);
                when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-BAJ-" + anio + "-"))
                                .thenReturn(java.util.List.of());
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResolucionBajaUbmDTO dto = ResolucionBajaUbmDTO.builder()
                                .idUsuarioUbm(1)
                                .aprobado(true)
                                .accion("APROBAR")
                                .nroResolucion("RES-UBM-2026-120")
                                .dictamenUbm("Procedente emisión de Acta Oficial de Baja.")
                                .build();

                HistorialMovimientoDTO res = service.resolverBajaUbm(120, dto);
                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR,
                                res.getEstadoMovimiento());
                assertTrue(res.getNroResolucionRespaldo().startsWith("ACTA-BAJ-" + anio + "-00001"));
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                assertEquals(3, activo.getEstadoLegal());
        }

        @Test
        @DisplayName("subirActaBajaDirector: Anti-IDOR 403 a otra U.E., rechaza no-PDF / >15MB, avanza a estado 9 manteniendo marcaBaja=false")
        void testSubirActaBajaDirector_AntiIdorValidacionPdfYAvanceAEstado9() {
                ue.setUsuarioDirectorTitularActual(4);

                UnidadEducativa otraUe = new UnidadEducativa();
                otraUe.setIdUe(99);
                otraUe.setNombreColegio("U.E. Ajena");
                Usuario dirAjeno = new Usuario();
                dirAjeno.setIdUsuario(44);
                dirAjeno.setRol(4);
                dirAjeno.setMarcaBaja(false);
                dirAjeno.setUnidadEducativa(otraUe);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(121);
                mov.setActivoFijo(activo);
                mov.setAmbienteOrigen(ambiente);
                mov.setTipoMovimiento(6);
                mov.setEstadoMovimiento(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR);
                mov.setNroResolucionRespaldo("ACTA-BAJ-2026-00001");
                mov.setCodigoVerificacionUuid("uuid-baja-121");
                activo.setMarcaBaja(false);
                activo.setEstadoLegal(3);

                when(historialMovimientoRepository.findById(121)).thenReturn(Optional.of(mov));
                when(usuarioRepository.findById(44)).thenReturn(Optional.of(dirAjeno));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(44))
                                .thenReturn(Optional.of(otraUe));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ue));

                byte[] pdfValido = "%PDF-1.4\ncontenido firmado director"
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
                byte[] noPdf = "NO_ES_PDF".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                byte[] muyGrande = new byte[(15 * 1024 * 1024) + 10];
                System.arraycopy("%PDF-".getBytes(java.nio.charset.StandardCharsets.US_ASCII), 0, muyGrande, 0, 5);

                // 1. Director de otra U.E. -> SecurityException (HTTP 403)
                assertThrows(SecurityException.class, () -> service.subirActaBajaDirector(121, 44, pdfValido));

                // 2. Archivo no PDF y archivo > 15 MB -> IllegalArgumentException (HTTP 400)
                assertThrows(IllegalArgumentException.class, () -> service.subirActaBajaDirector(121, 4, noPdf));
                assertThrows(IllegalArgumentException.class, () -> service.subirActaBajaDirector(121, 4, muyGrande));

                // 3. PDF válido del Director Titular -> avanza a estado 9 manteniendo
                // marcaBaja=false y estadoLegal=3
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                HistorialMovimientoDTO res = service.subirActaBajaDirector(121, 4, pdfValido);
                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM,
                                res.getEstadoMovimiento());
                assertFalse(Boolean.TRUE.equals(mov.getEstaSellado()));
                assertArrayEquals(pdfValido, mov.getDocumentoRespaldoSellado());
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                assertEquals(3, activo.getEstadoLegal());
        }

        @Test
        @DisplayName("finalizarBajaContrafirmaUbm: APROBAR exige PDF y ejecuta marcaBaja=true/estadoLegal=4; OBSERVAR_ACTA devuelve a estado 8 sin PDF")
        void testFinalizarBajaContrafirmaUbm_AprobarConPdfYObservarSinPdf() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(122);
                mov.setActivoFijo(activo);
                mov.setAmbienteOrigen(ambiente);
                mov.setTipoMovimiento(6);
                mov.setEstadoMovimiento(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM);
                mov.setNroResolucionRespaldo("ACTA-BAJ-2026-00001");
                mov.setCodigoVerificacionUuid("uuid-baja-122");
                mov.setTipoBaja(1);
                activo.setMarcaBaja(false);
                activo.setEstadoLegal(3);
                activo.setEsOperativo(true);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(usuarioUbm));
                when(historialMovimientoRepository.findById(122)).thenReturn(Optional.of(mov));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                // 1. APROBAR sin PDF o con no-PDF -> IllegalArgumentException (HTTP 400)
                assertThrows(IllegalArgumentException.class,
                                () -> service.finalizarBajaContrafirmaUbm(122, 1, "APROBAR", null, null));
                assertThrows(IllegalArgumentException.class,
                                () -> service.finalizarBajaContrafirmaUbm(122, 1, "APROBAR", null, "BAD".getBytes()));

                // 2. OBSERVAR_ACTA sin PDF con motivo obligatorio -> devuelve a estado 8
                // manteniendo marcaBaja=false
                HistorialMovimientoDTO resObs = service.finalizarBajaContrafirmaUbm(
                                122, 1, "OBSERVAR_ACTA", "Firma del director ilegible en el escaneo.", null);
                assertEquals(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR,
                                resObs.getEstadoMovimiento());
                assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
                assertEquals(3, activo.getEstadoLegal());

                // 3. De vuelta en estado 9, APROBAR con PDF contrafirmado válido ->
                // marcaBaja=true, estadoLegal=4, esOperativo=false
                mov.setEstadoMovimiento(MovimientoTrazabilidadServiceImpl.ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM);
                byte[] pdfFinal = "%PDF-1.4\nacta final contrafirmada director + ubm"
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
                HistorialMovimientoDTO resFinal = service.finalizarBajaContrafirmaUbm(122, 1, "APROBAR", null,
                                pdfFinal);

        assertEquals(4, resFinal.getEstadoMovimiento());
        assertTrue(Boolean.TRUE.equals(mov.getEstaSellado()));
        assertArrayEquals(pdfFinal, mov.getDocumentoRespaldoSellado());
        assertTrue(Boolean.TRUE.equals(activo.getMarcaBaja()));
        assertEquals(4, activo.getEstadoLegal());
        assertFalse(Boolean.TRUE.equals(activo.getEsOperativo()));
        // El Director custodio (ID 4) queda desvinculado; respetando NOT NULL en usuario_custodio se reasigna a UBM (ID 1)
        assertNotEquals(4, activo.getUsuarioCustodio());
        assertEquals(1, activo.getUsuarioCustodio());
        assertNotNull(activo.getAmbiente(), "Debe preservar ambiente/UE para trazabilidad histórica UBM y DME");
        assertEquals("Sin custodio (Dado de Baja)", resFinal.getNombreUsuarioCustodio());
    }

    @Test
    @DisplayName("REPARAR_EN_COLEGIO: rehabilita a OPERATIVO (EN USO) con estado REGULAR (default), MALO o BUENO, y rechaza IRREPARABLE (HTTP 400)")
    void testRepararEnColegio_RehabilitaAOperativoConEstadoSeleccionable_YRechazaIrreparable() {
        when(usuarioRepository.findById(4)).thenReturn(Optional.of(usuarioDirector));
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
        when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> i.getArgument(0));

        // 1. Elegir REGULAR (2) desde FUERA DE USO + IRREPARABLE
        activo.setEstadoFisico(4);
        activo.setEsOperativo(false);
        activo.setEstadoLegal(3);
        activo.setMarcaBaja(false);
        activo.setTipoBaja(1);

        HistorialMovimiento mov1 = new HistorialMovimiento();
        mov1.setIdMovimiento(71);
        mov1.setActivoFijo(activo);
        mov1.setAmbienteOrigen(ambiente);
        mov1.setEstadoMovimiento(1);
        mov1.setTipoMovimiento(6);
        mov1.setUsuarioEmisor(6);
        when(historialMovimientoRepository.findById(71)).thenReturn(Optional.of(mov1));

        HistorialMovimientoDTO resRegular = service.procesarVistoBuenoDirector(71, VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(4)
                .accion("REPARAR_EN_COLEGIO")
                .nuevoEstadoFisico(2)
                .observacionesDirectivas("Se realizó reparación de estructura metálica en taller.")
                .build());

        assertEquals(7, resRegular.getEstadoMovimiento());
        assertTrue(Boolean.TRUE.equals(activo.getEsOperativo()), "Debe retornar a OPERATIVO (EN USO)");
        assertEquals(2, activo.getEstadoFisico(), "Debe quedar en estado físico REGULAR (2)");
        assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()), "Debe permanecer vigente (marcaBaja=false)");
        assertEquals(1, activo.getEstadoLegal(), "Debe quedar en estado patrimonial de alta (1)");
        assertNull(activo.getTipoBaja(), "Debe limpiar motivo de baja al rehabilitarse");

        // 2. Elegir MALO (3) -> queda OPERATIVO (EN USO) y estadoFisico = MALO (3)
        activo.setEstadoFisico(4);
        activo.setEsOperativo(false);
        activo.setEstadoLegal(3);
        HistorialMovimiento mov2 = new HistorialMovimiento();
        mov2.setIdMovimiento(72);
        mov2.setActivoFijo(activo);
        mov2.setAmbienteOrigen(ambiente);
        mov2.setEstadoMovimiento(1);
        mov2.setTipoMovimiento(6);
        mov2.setUsuarioEmisor(6);
        when(historialMovimientoRepository.findById(72)).thenReturn(Optional.of(mov2));

        service.procesarVistoBuenoDirector(72, VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(4)
                .accion("REPARAR_EN_COLEGIO")
                .nuevoEstadoFisico(3)
                .observacionesDirectivas("Reparación parcial funcional en uso escolar.")
                .build());
        assertTrue(Boolean.TRUE.equals(activo.getEsOperativo()));
        assertEquals(3, activo.getEstadoFisico());
        assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));

        // 3. Elegir IRREPARABLE (4) -> IllegalArgumentException (HTTP 400)
        HistorialMovimiento mov3 = new HistorialMovimiento();
        mov3.setIdMovimiento(73);
        mov3.setActivoFijo(activo);
        mov3.setAmbienteOrigen(ambiente);
        mov3.setEstadoMovimiento(1);
        mov3.setTipoMovimiento(6);
        mov3.setUsuarioEmisor(6);
        when(historialMovimientoRepository.findById(73)).thenReturn(Optional.of(mov3));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.procesarVistoBuenoDirector(73, VistoBuenoDirectorDTO.builder()
                        .idUsuarioDirector(4)
                        .accion("REPARAR_EN_COLEGIO")
                        .nuevoEstadoFisico(4)
                        .observacionesDirectivas("Intento inválido con estado irreparable")
                        .build()));
        assertEquals(
                "Un activo rehabilitado por reparación debe quedar en estado físico Bueno, Regular o Malo (no Irreparable).",
                ex.getMessage());

        // 4. Sin enviar nuevoEstadoFisico (null) -> aplica REGULAR (2) por defecto y queda OPERATIVO (EN USO)
        activo.setEstadoFisico(4);
        activo.setEsOperativo(false);
        activo.setEstadoLegal(3);
        service.procesarVistoBuenoDirector(73, VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(4)
                .accion("REPARAR_EN_COLEGIO")
                .nuevoEstadoFisico(null)
                .observacionesDirectivas("Reparación con estado por defecto Regular")
                .build());
        assertTrue(Boolean.TRUE.equals(activo.getEsOperativo()));
        assertEquals(2, activo.getEstadoFisico());
        assertFalse(Boolean.TRUE.equals(activo.getMarcaBaja()));
    }
}
