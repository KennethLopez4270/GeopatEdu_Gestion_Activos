package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionGpsCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReasignacionMasivaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.MonitoreoPlazoRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TraspasoCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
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
class MovimientoTrazabilidadServiceTest {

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
        private bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository unidadEducativaRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository usuarioRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService generadorPdfService;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository declaracionJuradaRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private ResolutorCustodioService resolutorCustodioService;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository transferenciaCustodiaRepository;

        @InjectMocks
        private MovimientoTrazabilidadServiceImpl movimientoTrazabilidadService;

        @Test
        void testRegistrarInspeccionInSitu_Success() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(1);
                amb.setSieInfraestructura(infra);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(10);
                activo.setCodigoPatrimonial("PAT-001");
                activo.setAmbiente(amb);
                activo.setEstadoFisico(701);

                InspeccionGpsCreateDTO dto = InspeccionGpsCreateDTO.builder()
                                .idActivo(10)
                                .usuarioInspector(2)
                                .latitud(-16.500)
                                .longitud(-68.132)
                                .nuevoEstadoFisico(702)
                                .observaciones("Verificado")
                                .build();

                ValidacionGpsResponseDTO gpsResp = ValidacionGpsResponseDTO.builder()
                                .dentroDelPerimetro(true)
                                .build();

                when(activoFijoRepository.findById(10)).thenReturn(Optional.of(activo));
                when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class)))
                                .thenReturn(gpsResp);
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(100);
                        return m;
                });

                HistorialMovimientoDTO res = movimientoTrazabilidadService.registrarInspeccionInSitu(dto);

                assertNotNull(res);
                assertEquals(100, res.getIdMovimiento());
                assertEquals(702, activo.getEstadoFisico());
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testRegistrarInspeccionInSitu_OutsideGeofence_ThrowsException() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                Ambiente amb = new Ambiente();
                amb.setSieInfraestructura(infra);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(10);
                activo.setCodigoPatrimonial("PAT-001");
                activo.setAmbiente(amb);

                InspeccionGpsCreateDTO dto = InspeccionGpsCreateDTO.builder()
                                .idActivo(10)
                                .usuarioInspector(2)
                                .latitud(-16.600)
                                .longitud(-68.132)
                                .nuevoEstadoFisico(702)
                                .build();

                ValidacionGpsResponseDTO gpsResp = ValidacionGpsResponseDTO.builder()
                                .dentroDelPerimetro(false)
                                .build();

                when(activoFijoRepository.findById(10)).thenReturn(Optional.of(activo));
                when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class)))
                                .thenReturn(gpsResp);

                assertThrows(IllegalStateException.class,
                                () -> movimientoTrazabilidadService.registrarInspeccionInSitu(dto));
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testRegistrarInspeccionInSitu_IrreparableWithoutPhoto_ThrowsException() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                Ambiente amb = new Ambiente();
                amb.setSieInfraestructura(infra);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(10);
                activo.setAmbiente(amb);

                InspeccionGpsCreateDTO dto = InspeccionGpsCreateDTO.builder()
                                .idActivo(10)
                                .usuarioInspector(2)
                                .latitud(-16.500)
                                .longitud(-68.132)
                                .nuevoEstadoFisico(4) // 4 = Irreparable
                                .archivoFotografia(null)
                                .build();

                ValidacionGpsResponseDTO gpsResp = ValidacionGpsResponseDTO.builder()
                                .dentroDelPerimetro(true)
                                .build();

                when(activoFijoRepository.findById(10)).thenReturn(Optional.of(activo));
                when(sieInfraestructuraService.validarPerimetroGps(any(ValidacionGpsRequestDTO.class)))
                                .thenReturn(gpsResp);

                assertThrows(IllegalArgumentException.class,
                                () -> movimientoTrazabilidadService.registrarInspeccionInSitu(dto));
        }

        @Test
        void testSolicitarTrasladoAmbiente_SuccessDirectorImmediate() {
                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);
                destino.setNivelEscolar(2); // Primaria
                destino.setMarcaBaja(false);

                CatalogoBien cat = new CatalogoBien();
                cat.setNivelRecomendado(2); // Primaria

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(5);
                activo.setEstadoLegal(1);
                activo.setUsuarioCustodio(10);
                activo.setCatalogoBien(cat);

                Usuario director = new Usuario();
                director.setIdUsuario(10);
                director.setRol(4);
                director.setMarcaBaja(false);

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(5)
                                .idAmbienteDestino(2)
                                .usuarioSolicitante(10)
                                .esDirectorCustodio(true)
                                .build();

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(director));
                when(activoFijoRepository.findById(5)).thenReturn(Optional.of(activo));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                HistorialMovimientoDTO res = movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoMovimiento()); // 4 = Aprobado inmediato
                assertEquals(destino, activo.getAmbiente());
        }

        @Test
        void testSolicitarTrasladoAmbiente_FrozenByBaja_ThrowsException() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(5);
                activo.setEstadoLegal(3); // 3 = Congelado por trámite de baja
                activo.setUsuarioCustodio(10);

                Usuario director = new Usuario();
                director.setIdUsuario(10);
                director.setRol(4);
                director.setMarcaBaja(false);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);
                destino.setMarcaBaja(false);

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(5)
                                .idAmbienteDestino(2)
                                .usuarioSolicitante(10)
                                .build();

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(director));
                when(activoFijoRepository.findById(5)).thenReturn(Optional.of(activo));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));

                assertThrows(IllegalStateException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto));
        }

        @Test
        void testSolicitarTrasladoAmbiente_IncompatibleLevel_ThrowsException() {
                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);
                destino.setNivelEscolar(3); // 3 = Secundaria
                destino.setMarcaBaja(false);

                CatalogoBien cat = new CatalogoBien();
                cat.setNivelRecomendado(1); // 1 = Inicial

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(5);
                activo.setEstadoLegal(1);
                activo.setUsuarioCustodio(10);
                activo.setCatalogoBien(cat);

                Usuario director = new Usuario();
                director.setIdUsuario(10);
                director.setRol(4);
                director.setMarcaBaja(false);

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(5)
                                .idAmbienteDestino(2)
                                .usuarioSolicitante(10)
                                .build();

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(director));
                when(activoFijoRepository.findById(5)).thenReturn(Optional.of(activo));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));

                assertThrows(IllegalArgumentException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto));
        }

        @Test
        void testIniciarTraspasoCustodia() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);

                TraspasoCustodiaCreateDTO dto = TraspasoCustodiaCreateDTO.builder()
                                .idsActivos(List.of(1))
                                .usuarioEmisor(10)
                                .usuarioReceptor(12)
                                .build();

                when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                List<HistorialMovimientoDTO> list = movimientoTrazabilidadService.iniciarTraspasoCustodia(dto);

                assertEquals(1, list.size());
                assertEquals(2, activo.getEstadoLegal()); // 2 = Custodia Pendiente
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testEjecutarReasignacionMasivaUbm_Success() {
                ActivoFijo a1 = new ActivoFijo();
                a1.setIdActivo(1);
                a1.setUsuarioCustodio(10);

                ActivoFijo a2 = new ActivoFijo();
                a2.setIdActivo(2);
                a2.setUsuarioCustodio(10);

                ReasignacionMasivaUbmDTO dto = ReasignacionMasivaUbmDTO.builder()
                                .idSieInfraestructura(1)
                                .usuarioAnterior(10)
                                .nuevoUsuarioCustodio(15)
                                .usuarioAutorizadorUbm(2)
                                .nroResolucionRespaldo("RES-2026-001")
                                .build();

                when(activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(1))
                                .thenReturn(List.of(a1, a2));

                int total = movimientoTrazabilidadService.ejecutarReasignacionMasivaUbm(dto);

                assertEquals(2, total);
                assertEquals(15, a1.getUsuarioCustodio());
                assertEquals(15, a2.getUsuarioCustodio());
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testSolicitarBajaActivo_Success() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setCodigoPatrimonial("PAT-001");

                SolicitudBajaCreateDTO dto = SolicitudBajaCreateDTO.builder()
                                .idActivo(1)
                                .usuarioEmisor(10)
                                .esDirectorCustodio(true)
                                .observaciones("Destruido")
                                .archivoFotografia(new byte[] { 1, 2, 3 })
                                .build();

                when(activoFijoRepository.findById(1)).thenReturn(Optional.of(activo));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(10);
                        return m;
                });

                HistorialMovimientoDTO res = movimientoTrazabilidadService.solicitarBajaActivo(dto);

                assertNotNull(res);
                assertEquals(4, activo.getEstadoFisico()); // Daño grave / irreparable
                assertEquals(false, activo.getEsOperativo()); // Inoperativo de inmediato
                assertEquals(3, activo.getEstadoLegal()); // Congelado por baja
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testProcesarAutorizacionMovimiento_AprobadoTraslado() {
                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(5);
                destino.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(1);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setMarcaBaja(false);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(10);
                mov.setActivoFijo(activo);
                mov.setTipoMovimiento(2); // Traslado
                mov.setAmbienteDestino(destino);
                mov.setEstadoMovimiento(1);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                                .usuarioAutorizador(4)
                                .aprobado(true)
                                .build();

                HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoMovimiento());
                assertEquals(destino, activo.getAmbiente());
        }

        @Test
        void testProcesarAutorizacionMovimiento_AprobadoBajaDefinitiva() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);
                activo.setEstadoLegal(3);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(10);
                mov.setActivoFijo(activo);
                mov.setTipoMovimiento(6); // Baja

                when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                                .usuarioAutorizador(2)
                                .aprobado(true)
                                .nuevoEstadoMovimiento(4)
                                .nroResolucionRespaldo("RES-BAJA-2026")
                                .build();

                HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoMovimiento());
                assertEquals(4, activo.getEstadoLegal()); // Baja definitiva
                assertTrue(activo.getMarcaBaja());
        }

        @Test
        void testProcesarAutorizacionMovimiento_ConDocumentoSellado() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(1);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(10);
                mov.setActivoFijo(activo);
                mov.setTipoMovimiento(3); // Traspaso
                mov.setUsuarioReceptor(12);

                when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                                .usuarioAutorizador(2)
                                .aprobado(true)
                                .documentoRespaldoSellado("%PDF sellado".getBytes())
                                .build();

                HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoMovimiento());
                assertTrue(res.getEstaSellado());
                assertTrue(res.getTieneDocumentoSellado());
        }

        @Test
        void testObtenerDocumentoSelladoMovimiento_Success() {
                byte[] pdf = "%PDF-1.4 test".getBytes();
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(10);
                mov.setEstaSellado(true);
                mov.setDocumentoRespaldoSellado(pdf);

                when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));

                byte[] resultado = movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(10);
                assertEquals(pdf, resultado);
        }

        @Test
        void testObtenerDocumentoSelladoMovimiento_NotSealed_ThrowsException() {
                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(10);
                mov.setEstaSellado(false);

                when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));

                assertThrows(IllegalArgumentException.class,
                                () -> movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(10));
        }

        @Test
        void testObtenerContextoJurisdiccionDirectiva_TitularYSaliente() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(4);
                dir.setNombres("Víctor Hugo");
                dir.setApellidos("Morales Mamani");
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue2 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue2.setIdUe(2);
                ue2.setNombreColegio("U.E. Copacabana Primaria");
                ue2.setTurno(2);
                dir.setUnidadEducativa(ue2);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setNombreColegio("U.E. Copacabana Secundaria");
                ue1.setTurno(1);

                bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia relevo = bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia
                                .builder()
                                .idRelevo(1)
                                .unidadEducativa(ue1)
                                .directorSaliente(dir)
                                .estadoRelevo("PENDIENTE_FIRMA")
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ue2));
                when(relevoCustodiaRepository.findFirstByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(4), any()))
                                .thenReturn(Optional.of(relevo));
                when(activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(4))
                                .thenReturn(List.of(new ActivoFijo(), new ActivoFijo()));

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO ctx = movimientoTrazabilidadService
                                .obtenerContextoJurisdiccionDirectiva(4);

                assertNotNull(ctx);
                assertTrue(ctx.isTieneDobleJurisdiccion());
                assertNotNull(ctx.getUeEntranteTitular());
                assertEquals(2, ctx.getUeEntranteTitular().getIdUe());
                assertTrue(ctx.getUeEntranteTitular().isAccesoPleno());
                assertNotNull(ctx.getUeSalienteEnRelevo());
                assertEquals(1, ctx.getUeSalienteEnRelevo().getIdUe());
                assertTrue(ctx.getUeSalienteEnRelevo().isSoloRevisionYRelevo());
                assertEquals(2L, ctx.getUeSalienteEnRelevo().getTotalActivosACustodia());
        }

        @Test
        void testObtenerContextoJurisdiccionDirectiva_SinRelevoActivo() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue2 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue2.setIdUe(2);
                ue2.setNombreColegio("U.E. Copacabana Primaria");
                dir.setUnidadEducativa(ue2);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ue2));
                when(relevoCustodiaRepository.findFirstByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(4), any()))
                                .thenReturn(Optional.empty());
                when(activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(4)).thenReturn(List.of());

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO ctx = movimientoTrazabilidadService
                                .obtenerContextoJurisdiccionDirectiva(4);

                assertNotNull(ctx);
                org.junit.jupiter.api.Assertions.assertFalse(ctx.isTieneDobleJurisdiccion());
                assertNotNull(ctx.getUeEntranteTitular());
                assertEquals(2, ctx.getUeEntranteTitular().getIdUe());
                org.junit.jupiter.api.Assertions.assertNull(ctx.getUeSalienteEnRelevo());
        }

        @Test
        void testObtenerContextoJurisdiccionDirectiva_RelevoAprobadoFinal_NoSaliente() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue2 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue2.setIdUe(2);
                dir.setUnidadEducativa(ue2);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ue2));
                when(relevoCustodiaRepository.findFirstByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(4), any()))
                                .thenReturn(Optional.empty());
                when(activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(4)).thenReturn(List.of());

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO ctx = movimientoTrazabilidadService
                                .obtenerContextoJurisdiccionDirectiva(4);

                assertNotNull(ctx);
                org.junit.jupiter.api.Assertions.assertFalse(ctx.isTieneDobleJurisdiccion());
                org.junit.jupiter.api.Assertions.assertNull(ctx.getUeSalienteEnRelevo());
        }

        @Test
        void testObtenerContextoJurisdiccionDirectiva_DirectorSalienteSinNuevaTitularidad() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(4);
                dir.setNombres("Víctor Hugo");
                dir.setApellidos("Morales");
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setNombreColegio("U.E. Copacabana Secundaria");
                ue1.setTurno(1);
                ue1.setUsuarioDirectorTitularActual(7); // Ya reemplazado por otro director
                dir.setUnidadEducativa(ue1); // Aún mantiene vínculo con UE anterior por activos bajo custodia

                bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia relevo = bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia
                                .builder()
                                .idRelevo(10)
                                .unidadEducativa(ue1)
                                .directorSaliente(dir)
                                .estadoRelevo("PENDIENTE_FIRMA")
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.empty()); // No es titular en ninguna UE
                when(relevoCustodiaRepository.findByUsuarioParticipante(4))
                                .thenReturn(List.of(relevo));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(5L);

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO ctx = movimientoTrazabilidadService
                                .obtenerContextoJurisdiccionDirectiva(4);

                assertNotNull(ctx);
                org.junit.jupiter.api.Assertions.assertFalse(ctx.isTieneDobleJurisdiccion(),
                                "No debe tener doble jurisdiccion al no ser titular");
                org.junit.jupiter.api.Assertions.assertNull(ctx.getUnidadTitular(),
                                "No debe tener unidad titular asignada");
                org.junit.jupiter.api.Assertions.assertNull(ctx.getUeEntranteTitular(),
                                "No debe tener titular entrante");
                assertNotNull(ctx.getUeSalienteEnRelevo(), "Debe contar con contexto de director saliente");
                assertEquals(1, ctx.getUeSalienteEnRelevo().getIdUe());
                assertEquals("SALIENTE", ctx.getUeSalienteEnRelevo().getModo());
                assertTrue(ctx.getUeSalienteEnRelevo().isSoloRevisionYRelevo());
                assertEquals(1, ctx.getUnidadesCustodiaPendiente().size());
        }

        @Test
        void testObtenerContextoJurisdiccionDirectiva_RelevoObservadoRechazado_IncluidoEnSaliente() {
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario dir = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                dir.setIdUsuario(4);
                dir.setRol(4);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setUsuarioDirectorTitularActual(7);

                bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia relevo = bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia
                                .builder()
                                .idRelevo(11)
                                .unidadEducativa(ue1)
                                .directorSaliente(dir)
                                .estadoRelevo("OBSERVADO_RECHAZADO")
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.empty());
                when(relevoCustodiaRepository.findByUsuarioParticipante(4))
                                .thenReturn(List.of(relevo));
                when(activoFijoRepository.contarActivosCustodioEnUe(4, 1)).thenReturn(3L);

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO ctx = movimientoTrazabilidadService
                                .obtenerContextoJurisdiccionDirectiva(4);

                assertNotNull(ctx);
                assertNotNull(ctx.getUeSalienteEnRelevo());
                assertEquals("OBSERVADO_RECHAZADO", ctx.getUeSalienteEnRelevo().getEstadoRelevo());
                assertEquals("SALIENTE", ctx.getUeSalienteEnRelevo().getModo());
        }

        @Test
        void testResolverRelevoPorUbm_Aprobado_EfectosColaterales() {
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setUsuarioDirectorTitularActual(4); // Inicialmente el saliente

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario saliente = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                saliente.setIdUsuario(4);
                saliente.setMarcaBaja(false);
                // Si el saliente ya tenía reasignación a otra UE (ej. UE 2), se conserva
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue2 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue2.setIdUe(2);
                saliente.setUnidadEducativa(ue2);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario entrante = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                entrante.setIdUsuario(7);
                entrante.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(101);
                activo.setUsuarioCustodio(4);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(1);
                mov.setTipoMovimiento(3);
                mov.setEstadoMovimiento(3);
                mov.setEstaSellado(true);
                mov.setDocumentoRespaldoSellado("%PDF-1.4\nacta_firmada".getBytes());
                mov.setCodigoVerificacionUuid("RELEVO_UUID_1");
                mov.setActivoFijo(activo);
                mov.setUsuarioEmisor(4);
                mov.setUsuarioReceptor(7);

                bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia rel = bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia
                                .builder()
                                .idRelevo(1)
                                .unidadEducativa(ue1)
                                .directorSaliente(saliente)
                                .directorEntrante(entrante)
                                .estadoRelevo("EN_VALIDACION_UBM")
                                .documentoActa("%PDF-1.4\nacta_firmada".getBytes())
                                .build();

                Usuario operadorUbm = new Usuario();
                operadorUbm.setIdUsuario(2);
                operadorUbm.setRol(1); // UBM Rol 1
                when(usuarioRepository.findById(2)).thenReturn(Optional.of(operadorUbm));

                when(historialMovimientoRepository.findById(1)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository
                                .findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc("RELEVO_UUID_1"))
                                .thenReturn(List.of(mov));
                when(relevoCustodiaRepository.findById(1)).thenReturn(Optional.of(rel));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(entrante));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(saliente));

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO
                                .builder()
                                .idUsuarioUbm(2)
                                .aprobado(true)
                                .nroResolucion("RES-UBM-2026-001")
                                .observaciones("Relevo homologado satisfactoriamente")
                                .actaContrafirmadaBase64(java.util.Base64.getEncoder()
                                                .encodeToString("%PDF-1.4 contrafirma UBM".getBytes()))
                                .build();

                movimientoTrazabilidadService.resolverRelevoUbm(1, dto);

                // 1. Titularidad pasa al entrante
                assertEquals(7, ue1.getUsuarioDirectorTitularActual());
                verify(unidadEducativaRepository).save(ue1);

                // 2. id_ue del entrante se actualiza a la UE relevada
                assertEquals(1, entrante.getUnidadEducativa().getIdUe());
                verify(usuarioRepository).save(entrante);

                // 3. Saliente conserva su nueva UE (idUe = 2) y no se da de baja
                assertEquals(2, saliente.getUnidadEducativa().getIdUe());
                org.junit.jupiter.api.Assertions.assertFalse(saliente.getMarcaBaja());

                // 4. Activo pasa a custodia del entrante
                assertEquals(7, activo.getUsuarioCustodio());
                verify(activoFijoRepository).save(activo);

                // 5. Relevo queda en APROBADO_FINAL
                assertEquals("APROBADO_FINAL", rel.getEstadoRelevo());
                verify(relevoCustodiaRepository).save(rel);
        }

        @Test
        void testResolverRelevoPorUbm_RolNoUbm_LanzaSecurityException() {
                Usuario operadorDme = new Usuario();
                operadorDme.setIdUsuario(3);
                operadorDme.setRol(3); // DME Rol 3 intenta resolver relevo
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(operadorDme));

                bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO
                                .builder()
                                .idUsuarioUbm(3)
                                .aprobado(true)
                                .nroResolucion("RES-DME-2026-001")
                                .observaciones("Intento no autorizado de resolución por DME")
                                .build();

                assertThrows(SecurityException.class, () -> movimientoTrazabilidadService.resolverRelevoUbm(1, dto));
        }

        @Test
        void testSolicitarTrasladoAmbiente_DirectorSalienteBloqueado() {
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(1);

                Ambiente aulaDestino = new Ambiente();
                aulaDestino.setIdAmbiente(20);
                aulaDestino.setUnidadEducativa(ue1);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario directorSaliente = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                directorSaliente.setIdUsuario(4);
                directorSaliente.setRol(4);

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idsActivos(List.of(1))
                                .idAmbienteDestino(20)
                                .usuarioSolicitante(4)
                                .observaciones("Traslado no permitido en UE saliente")
                                .build();

                when(ambienteRepository.findById(20)).thenReturn(Optional.of(aulaDestino));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorSaliente));
                when(relevoCustodiaRepository
                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(4),
                                                any()))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto));

                assertTrue(ex.getMessage().contains(
                                "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada."));
        }

        @Test
        void testSolicitarBajaActivo_DirectorSalienteHabilitadoParaCustodio() {
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(1);

                Ambiente aula = new Ambiente();
                aula.setIdAmbiente(10);
                aula.setUnidadEducativa(ue1);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(50);
                activo.setAmbiente(aula);
                activo.setUsuarioCustodio(4); // Saliente es custodio

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario directorSaliente = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                directorSaliente.setIdUsuario(4);
                directorSaliente.setRol(4);

                SolicitudBajaCreateDTO dto = SolicitudBajaCreateDTO.builder()
                                .idActivo(50)
                                .usuarioEmisor(4)
                                .esDirectorCustodio(true)
                                .observaciones("Baja de activo inservible bajo custodia de director saliente")
                                .archivoFotografia("foto.jpg".getBytes())
                                .build();

                when(activoFijoRepository.findById(50)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(directorSaliente));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(150);
                        return m;
                });

                HistorialMovimientoDTO resultado = movimientoTrazabilidadService.solicitarBajaActivo(dto);
                assertNotNull(resultado);
                assertEquals(50, resultado.getIdActivo());
        }

        @Test
        void testIniciarRelevoCustodia_UeResponsable_AsignaAlcance3() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("Colegio Copacabana");
                ue.setSieInfraestructura(infra);
                infra.setUeResponsable(ue); // UE 10 es responsable

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario saliente = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                saliente.setIdUsuario(4);
                saliente.setRol(4);
                saliente.setNombres("Víctor");
                saliente.setApellidos("Morales");

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario entrante = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                entrante.setIdUsuario(7);
                entrante.setRol(4);
                entrante.setNombres("Marcos");
                entrante.setApellidos("Camacho");

                Ambiente ambExcl = new Ambiente();
                ambExcl.setIdAmbiente(1);
                ambExcl.setTipoUso(1);

                Ambiente ambComp = new Ambiente();
                ambComp.setIdAmbiente(2);
                ambComp.setTipoUso(2);

                ActivoFijo a1 = new ActivoFijo();
                a1.setIdActivo(1);
                a1.setAmbiente(ambExcl);
                a1.setUsuarioCustodio(4);

                ActivoFijo a2 = new ActivoFijo();
                a2.setIdActivo(2);
                a2.setAmbiente(ambComp);
                a2.setUsuarioCustodio(4);

                bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO
                                .builder()
                                .idUe(10)
                                .idUsuarioSaliente(4)
                                .idUsuarioEntrante(7)
                                .observaciones("Relevo directivo fin de gestión")
                                .build();

                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(10), any()))
                                .thenReturn(false);
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(saliente));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(entrante));
                when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of(a1));
                when(activoFijoRepository.findActivosCompartidosPorInfraestructura(1)).thenReturn(List.of(a2));
                when(relevoCustodiaRepository
                                .save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia.class)))
                                .thenAnswer(i -> {
                                        bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia r = i.getArgument(0);
                                        r.setIdRelevo(1);
                                        return r;
                                });
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(100);
                        return m;
                });

                bo.gob.lapaz.geopatedu.trazabilidad.dto.RelevoCustodiaDTO res = movimientoTrazabilidadService
                                .iniciarRelevoCustodia(dto);

                assertNotNull(res);
                assertEquals(3, res.getTipoAlcance());
                assertEquals("Completa (Exclusivos y Compartidos)", res.getNombreAlcance());
                assertEquals(2, res.getTotalActivos());
                verify(relevoCustodiaRepository)
                                .save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia.class));
        }

        @Test
        void testIniciarRelevoCustodia_UeNoResponsable_AsignaAlcance1() {
                SieInfraestructura infra = new SieInfraestructura();
                infra.setIdSieInfraestructura(1);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueResp = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueResp.setIdUe(99);
                infra.setUeResponsable(ueResp); // Otra UE es la responsable

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("Colegio Copacabana Turno Tarde");
                ue.setSieInfraestructura(infra);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario saliente = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                saliente.setIdUsuario(4);
                saliente.setRol(4);
                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario entrante = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                entrante.setIdUsuario(7);
                entrante.setRol(4);

                Ambiente ambExcl = new Ambiente();
                ambExcl.setIdAmbiente(1);
                ambExcl.setTipoUso(1);

                ActivoFijo a1 = new ActivoFijo();
                a1.setIdActivo(1);
                a1.setAmbiente(ambExcl);
                a1.setUsuarioCustodio(4);

                bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO
                                .builder()
                                .idUe(10)
                                .idUsuarioSaliente(4)
                                .idUsuarioEntrante(7)
                                .observaciones("Relevo directivo turno tarde")
                                .build();

                when(unidadEducativaRepository.findById(10)).thenReturn(Optional.of(ue));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(10), any()))
                                .thenReturn(false);
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(saliente));
                when(usuarioRepository.findById(7)).thenReturn(Optional.of(entrante));
                when(activoFijoRepository.findActivosExclusivosPorUe(10)).thenReturn(List.of(a1));
                when(relevoCustodiaRepository
                                .save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia.class)))
                                .thenAnswer(i -> {
                                        bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia r = i.getArgument(0);
                                        r.setIdRelevo(1);
                                        return r;
                                });
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(i -> {
                        HistorialMovimiento m = i.getArgument(0);
                        m.setIdMovimiento(100);
                        return m;
                });

                bo.gob.lapaz.geopatedu.trazabilidad.dto.RelevoCustodiaDTO res = movimientoTrazabilidadService
                                .iniciarRelevoCustodia(dto);

                assertNotNull(res);
                assertEquals(1, res.getTipoAlcance());
                assertEquals("Solo Bienes Exclusivos", res.getNombreAlcance());
                assertEquals(1, res.getTotalActivos());
                verify(relevoCustodiaRepository)
                                .save(any(bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia.class));
        }

        @Test
        void testSolicitarTrasladoAmbiente_HaciaAmbienteCompartido_RecalculaCustodioYRegistraHistorial() {
                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);
                origen.setTipoUso(1); // Exclusivo

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);
                destino.setTipoUso(2); // Compartido

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(15);
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(4); // Custodio actual
                activo.setEstadoLegal(1);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario solicitante = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                solicitante.setIdUsuario(4);
                solicitante.setRol(4); // Director

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(15)
                                .idAmbienteDestino(2)
                                .usuarioSolicitante(4)
                                .esDirectorCustodio(true)
                                .build();

                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));
                when(activoFijoRepository.findById(15)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(solicitante));
                when(resolutorCustodioService.resolverCustodioPorAmbiente(destino, 4)).thenReturn(8); // Director
                                                                                                      // responsable de
                                                                                                      // lo compartido
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                HistorialMovimientoDTO res = movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto);

                assertNotNull(res);
                assertEquals(destino, activo.getAmbiente());
                assertEquals(8, activo.getUsuarioCustodio());
                verify(activoFijoRepository).save(activo);
                verify(historialMovimientoRepository)
                                .save(org.mockito.ArgumentMatchers.argThat(mov -> mov.getTipoMovimiento() == 2 &&
                                                Integer.valueOf(8).equals(mov.getUsuarioReceptor())));
        }

        @Test
        void testProcesarResolucionMovimiento_AprobarTraslado_RecalculaCustodioYRegistraHistorial() {
                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(5);
                destino.setTipoUso(2); // Compartido
                destino.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(25);
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(1);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setMarcaBaja(false);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(10);
                mov.setTipoMovimiento(2); // Traslado
                mov.setEstadoMovimiento(1); // Pendiente
                mov.setActivoFijo(activo);
                mov.setAmbienteDestino(destino);

                ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                                .aprobado(true)
                                .usuarioAutorizador(4)
                                .observaciones("Traslado aprobado por Director")
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(historialMovimientoRepository.findById(10)).thenReturn(Optional.of(mov));
                when(resolutorCustodioService.resolverCustodioPorAmbiente(destino, 4)).thenReturn(8); // Director
                                                                                                      // responsable
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                HistorialMovimientoDTO res = movimientoTrazabilidadService.procesarAutorizacionMovimiento(10, dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoMovimiento()); // Aprobado
                assertEquals(8, activo.getUsuarioCustodio());
                assertEquals(destino, activo.getAmbiente());
                verify(activoFijoRepository).save(activo);
                verify(historialMovimientoRepository).save(mov);
        }

        @Test
        void testSolicitarTrasladoAmbiente_DirectorOtraInfraestructura_LanzaSecurityException() {
                SieInfraestructura sie1 = new SieInfraestructura();
                sie1.setIdSieInfraestructura(1);
                SieInfraestructura sie2 = new SieInfraestructura();
                sie2.setIdSieInfraestructura(2);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueOtroEdificio = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueOtroEdificio.setIdUe(99);
                ueOtroEdificio.setSieInfraestructura(sie2);

                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(1);
                origen.setSieInfraestructura(sie1);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(2);
                destino.setSieInfraestructura(sie1);
                destino.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(15);
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(12);
                activo.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario solicitante = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                solicitante.setIdUsuario(4);
                solicitante.setRol(4);
                solicitante.setUnidadEducativa(ueOtroEdificio);
                solicitante.setMarcaBaja(false);

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(15)
                                .idAmbienteDestino(2)
                                .usuarioSolicitante(4)
                                .esDirectorCustodio(true)
                                .build();

                when(ambienteRepository.findById(2)).thenReturn(Optional.of(destino));
                when(activoFijoRepository.findById(15)).thenReturn(Optional.of(activo));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(solicitante));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(4))
                                .thenReturn(Optional.of(ueOtroEdificio));

                assertThrows(SecurityException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto));
        }

        @Test
        void testIniciarTraspasoCustodia_DirectorNoCustodio_LanzaSecurityException() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(20);
                activo.setUsuarioCustodio(12); // Custodio es Director 12

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario emisor = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                emisor.setIdUsuario(4);
                emisor.setRol(4); // Director 4

                TraspasoCustodiaCreateDTO dto = TraspasoCustodiaCreateDTO.builder()
                                .idsActivos(List.of(20))
                                .usuarioEmisor(4)
                                .usuarioReceptor(15)
                                .observaciones("Intento de traspaso no autorizado")
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(emisor));
                when(activoFijoRepository.findById(20)).thenReturn(Optional.of(activo));

                SecurityException ex = assertThrows(SecurityException.class,
                                () -> movimientoTrazabilidadService.iniciarTraspasoCustodia(dto));

                assertEquals("Acceso denegado: Solo el custodio actual del activo puede trasladarlo o transferir su custodia.",
                                ex.getMessage());
        }

        @Test
        void testIniciarTraspasoCustodia_DirectorCustodio_Exitoso() {
                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(21);
                activo.setUsuarioCustodio(4); // Custodio legítimo es Director 4

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario emisor = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                emisor.setIdUsuario(4);
                emisor.setRol(4); // Director 4

                TraspasoCustodiaCreateDTO dto = TraspasoCustodiaCreateDTO.builder()
                                .idsActivos(List.of(21))
                                .usuarioEmisor(4)
                                .usuarioReceptor(15)
                                .observaciones("Traspaso legítimo de custodia")
                                .build();

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(emisor));
                when(activoFijoRepository.findById(21)).thenReturn(Optional.of(activo));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class)))
                                .thenAnswer(i -> i.getArgument(0));

                List<HistorialMovimientoDTO> resultado = movimientoTrazabilidadService.iniciarTraspasoCustodia(dto);

                assertNotNull(resultado);
                assertEquals(1, resultado.size());
                assertEquals(2, activo.getEstadoLegal()); // Custodia Pendiente
                verify(activoFijoRepository).save(activo);
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testMonitorearPlazosRelevos_CalculosNivelAlerta() {
                LocalDateTime ahora = LocalDateTime.now();

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. República de Cuba");

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario saliente = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                saliente.setIdUsuario(4);
                saliente.setNombres("Carlos");
                saliente.setApellidos("Mamani");
                saliente.setCarnetIdentidad("4567890");

                bo.gob.lapaz.geopatedu.seguridad.entity.Usuario entrante = new bo.gob.lapaz.geopatedu.seguridad.entity.Usuario();
                entrante.setIdUsuario(7);
                entrante.setNombres("Patricia");
                entrante.setApellidos("Flores");
                entrante.setCarnetIdentidad("7891234");

                // Caso 1: NORMAL (30 días transcurridos)
                RelevoCustodia rNormal = RelevoCustodia.builder()
                                .idRelevo(1)
                                .unidadEducativa(ue)
                                .directorSaliente(saliente)
                                .directorEntrante(entrante)
                                .fechaInicioProceso(ahora.minusDays(30))
                                .fechaLimiteEstimada(ahora.minusDays(30).plusDays(90))
                                .estadoRelevo("PENDIENTE_FIRMA")
                                .build();

                // Caso 2: ADVERTENCIA (70 días transcurridos)
                RelevoCustodia rAdvertencia = RelevoCustodia.builder()
                                .idRelevo(2)
                                .unidadEducativa(ue)
                                .directorSaliente(saliente)
                                .directorEntrante(entrante)
                                .fechaInicioProceso(ahora.minusDays(70))
                                .fechaLimiteEstimada(ahora.minusDays(70).plusDays(90))
                                .estadoRelevo("PENDIENTE_FIRMA")
                                .build();

                // Caso 3: CRITICO (85 días transcurridos)
                RelevoCustodia rCritico = RelevoCustodia.builder()
                                .idRelevo(3)
                                .unidadEducativa(ue)
                                .directorSaliente(saliente)
                                .directorEntrante(entrante)
                                .fechaInicioProceso(ahora.minusDays(85))
                                .fechaLimiteEstimada(ahora.minusDays(85).plusDays(90))
                                .estadoRelevo("EN_VALIDACION_UBM")
                                .build();

                // Caso 4: VENCIDO (95 días transcurridos)
                RelevoCustodia rVencido = RelevoCustodia.builder()
                                .idRelevo(4)
                                .unidadEducativa(ue)
                                .directorSaliente(saliente)
                                .directorEntrante(entrante)
                                .fechaInicioProceso(ahora.minusDays(95))
                                .fechaLimiteEstimada(ahora.minusDays(95).plusDays(90))
                                .estadoRelevo("PENDIENTE_FIRMA")
                                .build();

                // Caso 5: COMPLETADO (0 activos pendientes)
                RelevoCustodia rCompletado = RelevoCustodia.builder()
                                .idRelevo(5)
                                .unidadEducativa(ue)
                                .directorSaliente(saliente)
                                .directorEntrante(entrante)
                                .fechaInicioProceso(ahora.minusDays(95))
                                .fechaLimiteEstimada(ahora.minusDays(95).plusDays(90))
                                .estadoRelevo("APROBADO_FINAL")
                                .build();

                when(relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc())
                                .thenReturn(List.of(rNormal, rAdvertencia, rCritico, rVencido, rCompletado));

                when(activoFijoRepository.contarActivosCustodioEnUe(4, 10)).thenAnswer(inv -> 3L);

                List<MonitoreoPlazoRelevoDTO> lista = movimientoTrazabilidadService.monitorearPlazosRelevos();

                assertNotNull(lista);
                assertEquals(5, lista.size());

                MonitoreoPlazoRelevoDTO dtoVencido = lista.stream().filter(m -> m.getIdRelevo().equals(4)).findFirst()
                                .orElseThrow();
                assertEquals("VENCIDO", dtoVencido.getNivelAlerta());
                assertTrue(dtoVencido.getDiasTranscurridos() >= 95);
                assertTrue(dtoVencido.getDiasRestantes() < 0);

                MonitoreoPlazoRelevoDTO dtoCritico = lista.stream().filter(m -> m.getIdRelevo().equals(3)).findFirst()
                                .orElseThrow();
                assertEquals("CRITICO", dtoCritico.getNivelAlerta());
                assertTrue(dtoCritico.getDiasTranscurridos() >= 85);
                assertTrue(dtoCritico.getDiasRestantes() > 0 && dtoCritico.getDiasRestantes() <= 10);

                MonitoreoPlazoRelevoDTO dtoAdv = lista.stream().filter(m -> m.getIdRelevo().equals(2)).findFirst()
                                .orElseThrow();
                assertEquals("ADVERTENCIA", dtoAdv.getNivelAlerta());
                assertTrue(dtoAdv.getDiasTranscurridos() >= 70);

                MonitoreoPlazoRelevoDTO dtoNorm = lista.stream().filter(m -> m.getIdRelevo().equals(1)).findFirst()
                                .orElseThrow();
                assertEquals("NORMAL", dtoNorm.getNivelAlerta());
                assertTrue(dtoNorm.getDiasTranscurridos() <= 60);

                MonitoreoPlazoRelevoDTO dtoComp = lista.stream().filter(m -> m.getIdRelevo().equals(5)).findFirst()
                                .orElseThrow();
                assertEquals("COMPLETADO", dtoComp.getNivelAlerta());
        }

        @Test
        void testObtenerDocumentoSelladoMovimiento_FallbackActaFirmadaBase64EnDotacionPrevia() {
                bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion dotacion = new bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion();
                dotacion.setIdSolicitudDotacion(13);
                dotacion.setNumeroActaAsignacion("ACTA-DOT-2026-0013");
                dotacion.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK");

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(500);
                activo.setCodigoPatrimonial("100000000000500");
                activo.setSolicitudDotacion(dotacion);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(5001);
                mov.setActivoFijo(activo);
                mov.setTipoMovimiento(1); // Asignación Inicial
                mov.setEstadoMovimiento(4);
                mov.setEstaSellado(true);
                mov.setNroResolucionRespaldo("ACTA-DOT-2026-0013");
                mov.setDocumentoRespaldoSellado(null); // Consolidada previamente antes del fix

                when(historialMovimientoRepository.findById(5001)).thenReturn(Optional.of(mov));
                when(historialMovimientoRepository.findByActivoFijo_IdActivoOrderByFechaHoraMovimientoDesc(500))
                                .thenReturn(List.of(mov));

                byte[] bytes = movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(5001);
                assertNotNull(bytes);
                assertTrue(bytes.length > 0);
                assertTrue(new String(bytes, java.nio.charset.StandardCharsets.UTF_8).startsWith("%PDF-1.4"));

                List<HistorialMovimientoDTO> lineaTiempo = movimientoTrazabilidadService.obtenerLineaTiempoActivo(500);
                assertEquals(1, lineaTiempo.size());
                assertTrue(Boolean.TRUE.equals(lineaTiempo.get(0).getTieneDocumentoSellado()));
        }

        @Test
        void testSolicitarTrasladoAmbiente_BloqueaBypassEsDirectorCustodioPorRolNoAutorizadoYUsuarioInactivo() {
                Usuario conserje = new Usuario();
                conserje.setIdUsuario(60);
                conserje.setRol(6);
                conserje.setMarcaBaja(false);

                Usuario directorInactivo = new Usuario();
                directorInactivo.setIdUsuario(61);
                directorInactivo.setRol(4);
                directorInactivo.setMarcaBaja(true);

                when(usuarioRepository.findById(60)).thenReturn(Optional.of(conserje));
                when(usuarioRepository.findById(61)).thenReturn(Optional.of(directorInactivo));

                TrasladoAmbienteCreateDTO dtoConserje = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(5).idAmbienteDestino(2).usuarioSolicitante(60).esDirectorCustodio(true)
                                .build();
                assertThrows(SecurityException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dtoConserje));

                TrasladoAmbienteCreateDTO dtoInactivo = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(5).idAmbienteDestino(2).usuarioSolicitante(61).esDirectorCustodio(true)
                                .build();
                assertThrows(SecurityException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(dtoInactivo));
        }

        @Test
        void testSolicitarTrasladoAmbiente_ValidacionesAmbienteDestino_OtroEdificioExclusivoAjenoMismaAula() {
                SieInfraestructura sie1 = new SieInfraestructura();
                sie1.setIdSieInfraestructura(1);
                SieInfraestructura sie2 = new SieInfraestructura();
                sie2.setIdSieInfraestructura(2);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue1 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue1.setIdUe(10);
                ue1.setSieInfraestructura(sie1);
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue2 = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue2.setIdUe(20);
                ue2.setSieInfraestructura(sie1);

                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(100);
                origen.setSieInfraestructura(sie1);
                origen.setUnidadEducativa(ue1);
                origen.setTipoUso(1);
                origen.setMarcaBaja(false);

                Ambiente destOtroEdificio = new Ambiente();
                destOtroEdificio.setIdAmbiente(200);
                destOtroEdificio.setSieInfraestructura(sie2);
                destOtroEdificio.setMarcaBaja(false);

                Ambiente destExclusivoAjeno = new Ambiente();
                destExclusivoAjeno.setIdAmbiente(201);
                destExclusivoAjeno.setSieInfraestructura(sie1);
                destExclusivoAjeno.setUnidadEducativa(ue2);
                destExclusivoAjeno.setTipoUso(1);
                destExclusivoAjeno.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setUnidadEducativa(ue1);
                director.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(50);
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(1);
                activo.setMarcaBaja(false);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(activoFijoRepository.findById(50)).thenReturn(Optional.of(activo));
                when(ambienteRepository.findById(100)).thenReturn(Optional.of(origen));
                when(ambienteRepository.findById(200)).thenReturn(Optional.of(destOtroEdificio));

                // 1. Misma aula
                assertThrows(IllegalArgumentException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                                TrasladoAmbienteCreateDTO.builder().idActivo(50).idAmbienteDestino(100)
                                                                .usuarioSolicitante(4).build()));
                // 2. Otro edificio SIE
                assertThrows(IllegalArgumentException.class,
                                () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                                TrasladoAmbienteCreateDTO.builder().idActivo(50).idAmbienteDestino(200)
                                                                .usuarioSolicitante(4).build()));
        }

        @Test
        void testTrasladoInterno_BloqueoPorRelevoAbiertoYRolesNoAutorizadosYDobleAprobacion() {
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue.setIdUe(10);

                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(101);
                origen.setUnidadEducativa(ue);
                origen.setMarcaBaja(false);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(102);
                destino.setUnidadEducativa(ue);
                destino.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(5);
                secretaria.setRol(5);
                secretaria.setUnidadEducativa(ue);
                secretaria.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setUnidadEducativa(ue);
                director.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(77);
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(1);
                activo.setMarcaBaja(false);

                when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(10), any())).thenReturn(true);

                // 1. Secretaría bloqueada (solo Director Titular de infraestructura o Admin UBM)
                assertThrows(SecurityException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                TrasladoAmbienteCreateDTO.builder().idActivo(77).idAmbienteDestino(102)
                                                .usuarioSolicitante(5).build()));

                // 2. Director bloqueado al aprobar solicitud previa cuando hay relevo abierto
                HistorialMovimiento movPendiente = new HistorialMovimiento();
                movPendiente.setIdMovimiento(300);
                movPendiente.setTipoMovimiento(2);
                movPendiente.setEstadoMovimiento(1);
                movPendiente.setActivoFijo(activo);
                movPendiente.setAmbienteOrigen(origen);
                movPendiente.setAmbienteDestino(destino);
                when(historialMovimientoRepository.findById(300)).thenReturn(Optional.of(movPendiente));

                assertThrows(IllegalStateException.class,
                                () -> movimientoTrazabilidadService.procesarAutorizacionMovimiento(
                                                300, ResolucionMovimientoDTO.builder().usuarioAutorizador(4)
                                                                .aprobado(true).build()));

                // 3. Doble aprobación bloqueada cuando estadoMovimiento != 1
                movPendiente.setEstadoMovimiento(4);
                assertThrows(IllegalStateException.class,
                                () -> movimientoTrazabilidadService.procesarAutorizacionMovimiento(
                                                300, ResolucionMovimientoDTO.builder().usuarioAutorizador(4)
                                                                .aprobado(true).build()));
        }

        @Test
        void testTrasladoInterno_SecretariaBloqueadaYDirectorRechazaSolicitudLegada_NotificaYRegistraBitacora() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);
                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ue = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ue.setIdUe(10);
                ue.setSieInfraestructura(sie);

                Ambiente origen = new Ambiente();
                origen.setIdAmbiente(101);
                origen.setNombreAmbiente("Aula 1A");
                origen.setSieInfraestructura(sie);
                origen.setUnidadEducativa(ue);
                origen.setMarcaBaja(false);

                Ambiente destino = new Ambiente();
                destino.setIdAmbiente(102);
                destino.setNombreAmbiente("Aula 2B");
                destino.setSieInfraestructura(sie);
                destino.setUnidadEducativa(ue);
                destino.setMarcaBaja(false);

                Usuario secretaria = new Usuario();
                secretaria.setIdUsuario(5);
                secretaria.setRol(5);
                secretaria.setUnidadEducativa(ue);
                secretaria.setMarcaBaja(false);

                Usuario director = new Usuario();
                director.setIdUsuario(4);
                director.setRol(4);
                director.setUnidadEducativa(ue);
                director.setMarcaBaja(false);

                CatalogoBien cat = new CatalogoBien();
                cat.setNombreBien("Pizarra Acrílica");

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(88);
                activo.setCodigoPatrimonial("100000000000088");
                activo.setCatalogoBien(cat);
                activo.setAmbiente(origen);
                activo.setUsuarioCustodio(4);
                activo.setEstadoLegal(1);
                activo.setMarcaBaja(false);

                when(usuarioRepository.findById(5)).thenReturn(Optional.of(secretaria));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(director));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> {
                        HistorialMovimiento m = inv.getArgument(0);
                        if (m.getIdMovimiento() == null)
                                m.setIdMovimiento(401);
                        return m;
                });

                // Secretaría (Rol 5) bloqueada con SecurityException (HTTP 403)
                assertThrows(SecurityException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                TrasladoAmbienteCreateDTO.builder()
                                                .idActivo(88).idAmbienteDestino(102).usuarioSolicitante(5)
                                                .esDirectorCustodio(true).observaciones("Solicitud de apoyo").build()));

                // Director rechaza solicitud legada -> notifica a Secretaría (usuario 5) y registra RECHAZO_TRASLADO_INTERNO
                HistorialMovimiento movGuardado = new HistorialMovimiento();
                movGuardado.setIdMovimiento(401);
                movGuardado.setTipoMovimiento(2);
                movGuardado.setEstadoMovimiento(1);
                movGuardado.setUsuarioEmisor(5);
                movGuardado.setActivoFijo(activo);
                movGuardado.setAmbienteOrigen(origen);
                movGuardado.setAmbienteDestino(destino);
                when(historialMovimientoRepository.findById(401)).thenReturn(Optional.of(movGuardado));

                HistorialMovimientoDTO rech = movimientoTrazabilidadService.procesarAutorizacionMovimiento(
                                401, ResolucionMovimientoDTO.builder()
                                                .usuarioAutorizador(4).aprobado(false)
                                                .observaciones("Aula en reparación").build());
                assertEquals(5, rech.getEstadoMovimiento());

                org.mockito.ArgumentCaptor<NotificacionCreateDTO> notifCaptor = org.mockito.ArgumentCaptor
                                .forClass(NotificacionCreateDTO.class);
                verify(notificacionService, org.mockito.Mockito.atLeastOnce()).crearNotificacion(notifCaptor.capture());
                assertTrue(notifCaptor.getAllValues().stream()
                                .anyMatch(n -> Integer.valueOf(5).equals(n.getUsuarioDestino())
                                                && n.getMensajeAlerta().contains("rechazada")
                                                && n.getMensajeAlerta().contains("Aula en reparación")));

                org.mockito.ArgumentCaptor<BitacoraCreateDTO> bitCaptor = org.mockito.ArgumentCaptor
                                .forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService, org.mockito.Mockito.atLeastOnce()).registrarEvento(bitCaptor.capture());
                assertTrue(bitCaptor.getAllValues().stream()
                                .anyMatch(b -> "RECHAZO_TRASLADO_INTERNO".equals(b.getAccionRealizada())
                                                && "historial_movimientos".equals(b.getTablaAfectada())));
        }

        @Test
        void testObtenerDocumentoSelladoMovimiento_FallbackTransferenciaEntreUe() {
                byte[] pdfTrf = "%PDF-1.4 acta trf".getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
                bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia trf = new bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia();
                trf.setIdTransferencia(99);
                trf.setMarcaBaja(false);
                trf.setActaFirmadaPdf(pdfTrf);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setIdMovimiento(9001);
                mov.setTipoMovimiento(9);
                mov.setIdTransferencia(99);
                mov.setEstaSellado(false);
                mov.setDocumentoRespaldoSellado(null);

                when(historialMovimientoRepository.findById(9001)).thenReturn(Optional.of(mov));
                when(transferenciaCustodiaRepository.findById(99)).thenReturn(Optional.of(trf));

                byte[] descargado = movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(9001);
                assertNotNull(descargado);
                assertEquals("%PDF-1.4 acta trf", new String(descargado, java.nio.charset.StandardCharsets.ISO_8859_1));
        }

        @Test
        void testMovimientoEntreAulas_DirectorTurnoTardeMismaInfraestructura_EjecutaDirectoSinActaYNotificaOtrosTurnos() {
                SieInfraestructura edificio = new SieInfraestructura();
                edificio.setIdSieInfraestructura(50);
                edificio.setNombreEdificio("Edificio Escolar Copacabana");

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueManana = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueManana.setIdUe(101);
                ueManana.setTurno(1);
                ueManana.setSieInfraestructura(edificio);
                ueManana.setUsuarioDirectorTitularActual(10);
                ueManana.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueTarde = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueTarde.setIdUe(102);
                ueTarde.setTurno(2);
                ueTarde.setSieInfraestructura(edificio);
                ueTarde.setUsuarioDirectorTitularActual(20);
                ueTarde.setMarcaBaja(false);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueNoche = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueNoche.setIdUe(103);
                ueNoche.setTurno(3);
                ueNoche.setSieInfraestructura(edificio);
                ueNoche.setUsuarioDirectorTitularActual(30);
                ueNoche.setMarcaBaja(false);

                Usuario dirManana = new Usuario();
                dirManana.setIdUsuario(10);
                dirManana.setRol(4);
                dirManana.setNombres("Carlos");
                dirManana.setApellidos("Mañana");
                dirManana.setMarcaBaja(false);

                Usuario dirTarde = new Usuario();
                dirTarde.setIdUsuario(20);
                dirTarde.setRol(4);
                dirTarde.setNombres("Elena");
                dirTarde.setApellidos("Tarde");
                dirTarde.setUnidadEducativa(ueTarde);
                dirTarde.setMarcaBaja(false);

                Usuario dirNoche = new Usuario();
                dirNoche.setIdUsuario(30);
                dirNoche.setRol(4);
                dirNoche.setNombres("Luis");
                dirNoche.setApellidos("Noche");
                dirNoche.setMarcaBaja(false);

                Ambiente aula101 = new Ambiente();
                aula101.setIdAmbiente(101);
                aula101.setNombreAmbiente("Aula 101");
                aula101.setSieInfraestructura(edificio);
                aula101.setUnidadEducativa(ueManana);
                aula101.setTipoUso(1);
                aula101.setMarcaBaja(false);

                Ambiente aula104 = new Ambiente();
                aula104.setIdAmbiente(104);
                aula104.setNombreAmbiente("Aula 104");
                aula104.setSieInfraestructura(edificio);
                aula104.setUnidadEducativa(ueTarde);
                aula104.setTipoUso(1);
                aula104.setMarcaBaja(false);

                CatalogoBien cat = new CatalogoBien();
                cat.setNombreBien("Pupitre Bipersonal");

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(500);
                activo.setCodigoPatrimonial("100000000000500");
                activo.setCatalogoBien(cat);
                activo.setAmbiente(aula101);
                activo.setUsuarioCustodio(10); // Custodio era Turno Mañana, pero Turno Tarde está en la misma infraestructura
                activo.setEstadoLegal(1);
                activo.setMarcaBaja(false);

                when(usuarioRepository.findById(20)).thenReturn(Optional.of(dirTarde));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dirManana));
                when(usuarioRepository.findById(30)).thenReturn(Optional.of(dirNoche));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(20))
                                .thenReturn(Optional.of(ueTarde));
                when(unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(50))
                                .thenReturn(List.of(ueManana, ueTarde, ueNoche));
                when(ambienteRepository.findById(104)).thenReturn(Optional.of(aula104));
                when(activoFijoRepository.findById(500)).thenReturn(Optional.of(activo));
                when(historialMovimientoRepository.save(any(HistorialMovimiento.class))).thenAnswer(inv -> {
                        HistorialMovimiento m = inv.getArgument(0);
                        m.setIdMovimiento(777);
                        return m;
                });

                TrasladoAmbienteCreateDTO dto = TrasladoAmbienteCreateDTO.builder()
                                .idActivo(500)
                                .idAmbienteDestino(104)
                                .usuarioSolicitante(20)
                                .observaciones("Reacomodo de mobiliario por examen")
                                .build();

                HistorialMovimientoDTO res = movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto);

                // 1. Ejecución inmediata sin estado pendiente ni acta PDF
                assertNotNull(res);
                assertEquals(4, res.getEstadoMovimiento());
                assertEquals(aula104, activo.getAmbiente());
                assertTrue(res.getObservaciones().contains("Traslado interno: Aula 101 -> Aula 104"));
                org.junit.jupiter.api.Assertions.assertFalse(Boolean.TRUE.equals(res.getTieneDocumentoSellado()));
                org.junit.jupiter.api.Assertions.assertNull(res.getNroResolucionRespaldo());

                // 2. Notifica a Turno Mañana (10) y Turno Noche (30), y NO al ejecutor Turno Tarde (20)
                org.mockito.ArgumentCaptor<NotificacionCreateDTO> notifCaptor = org.mockito.ArgumentCaptor.forClass(NotificacionCreateDTO.class);
                verify(notificacionService, org.mockito.Mockito.times(2)).crearNotificacion(notifCaptor.capture());
                List<Integer> destinatarios = notifCaptor.getAllValues().stream()
                                .map(NotificacionCreateDTO::getUsuarioDestino).toList();
                assertTrue(destinatarios.contains(10));
                assertTrue(destinatarios.contains(30));
                org.junit.jupiter.api.Assertions.assertFalse(destinatarios.contains(20));
                assertTrue(notifCaptor.getAllValues().stream().allMatch(n ->
                                n.getMensajeAlerta().contains("Aula 101 → Aula 104")
                                                && n.getMensajeAlerta().contains("Elena Tarde")
                                                && n.getMensajeAlerta().contains("Edificio Escolar Copacabana")));

                // 3. Registra evento en BitacoraAuditoria
                verify(bitacoraAuditoriaService, org.mockito.Mockito.atLeastOnce()).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testMovimientoEntreAulas_AntiIdorOtroEdificioModoSalienteYMismaAula() {
                SieInfraestructura edificioA = new SieInfraestructura();
                edificioA.setIdSieInfraestructura(50);
                SieInfraestructura edificioB = new SieInfraestructura();
                edificioB.setIdSieInfraestructura(60);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueEdificioB = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueEdificioB.setIdUe(200);
                ueEdificioB.setSieInfraestructura(edificioB);
                ueEdificioB.setUsuarioDirectorTitularActual(40);

                bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa ueEdificioA = new bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa();
                ueEdificioA.setIdUe(101);
                ueEdificioA.setSieInfraestructura(edificioA);
                ueEdificioA.setUsuarioDirectorTitularActual(99); // Otro director ya es titular

                Usuario dirOtroEdificio = new Usuario();
                dirOtroEdificio.setIdUsuario(40);
                dirOtroEdificio.setRol(4);
                dirOtroEdificio.setUnidadEducativa(ueEdificioB);
                dirOtroEdificio.setMarcaBaja(false);

                Usuario dirSalienteSinTitularidad = new Usuario();
                dirSalienteSinTitularidad.setIdUsuario(41);
                dirSalienteSinTitularidad.setRol(4);
                dirSalienteSinTitularidad.setUnidadEducativa(ueEdificioA);
                dirSalienteSinTitularidad.setMarcaBaja(false);

                Ambiente aula101 = new Ambiente();
                aula101.setIdAmbiente(101);
                aula101.setSieInfraestructura(edificioA);
                aula101.setMarcaBaja(false);

                Ambiente aula104 = new Ambiente();
                aula104.setIdAmbiente(104);
                aula104.setSieInfraestructura(edificioA);
                aula104.setMarcaBaja(false);

                Ambiente aulaOtroEdificio = new Ambiente();
                aulaOtroEdificio.setIdAmbiente(204);
                aulaOtroEdificio.setSieInfraestructura(edificioB);
                aulaOtroEdificio.setMarcaBaja(false);

                ActivoFijo activo = new ActivoFijo();
                activo.setIdActivo(501);
                activo.setAmbiente(aula101);
                activo.setEstadoLegal(1);
                activo.setMarcaBaja(false);

                when(usuarioRepository.findById(40)).thenReturn(Optional.of(dirOtroEdificio));
                when(usuarioRepository.findById(41)).thenReturn(Optional.of(dirSalienteSinTitularidad));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(40))
                                .thenReturn(Optional.of(ueEdificioB));
                when(unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(41))
                                .thenReturn(Optional.empty());
                when(ambienteRepository.findById(101)).thenReturn(Optional.of(aula101));
                when(ambienteRepository.findById(104)).thenReturn(Optional.of(aula104));
                when(ambienteRepository.findById(204)).thenReturn(Optional.of(aulaOtroEdificio));
                when(activoFijoRepository.findById(501)).thenReturn(Optional.of(activo));

                // 1. Director de otro edificio -> SecurityException (HTTP 403)
                assertThrows(SecurityException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                TrasladoAmbienteCreateDTO.builder().idActivo(501).idAmbienteDestino(104).usuarioSolicitante(40).build()));

                // 2. Director en Modo Saliente (sin titularidad en edificio A) -> SecurityException (HTTP 403)
                assertThrows(SecurityException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                TrasladoAmbienteCreateDTO.builder().idActivo(501).idAmbienteDestino(104).usuarioSolicitante(41).build()));

                // 3. Misma aula -> IllegalArgumentException (HTTP 400)
                assertThrows(IllegalArgumentException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                TrasladoAmbienteCreateDTO.builder().idActivo(501).idAmbienteDestino(101).usuarioSolicitante(40).build()));

                // 4. Destino en otro edificio -> IllegalArgumentException (HTTP 400)
                assertThrows(IllegalArgumentException.class, () -> movimientoTrazabilidadService.solicitarTrasladoAmbiente(
                                TrasladoAmbienteCreateDTO.builder().idActivo(501).idAmbienteDestino(204).usuarioSolicitante(40).build()));
        }
}
