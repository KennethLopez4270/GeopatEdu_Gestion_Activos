package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionAprobarRegistrarDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionActaFirmadaArchivoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionValidarActaDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;
import org.springframework.web.server.ResponseStatusException;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SolicitudDotacionServiceTest {

        @Mock
        private SolicitudDotacionRepository solicitudDotacionRepository;

        @Mock
        private UnidadEducativaRepository unidadEducativaRepository;

        @Mock
        private NotificacionService notificacionService;

        @Mock
        private UsuarioRepository usuarioRepository;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private AmbienteRepository ambienteRepository;

        @Mock
        private CatalogoBienRepository catalogoBienRepository;

        @Mock
        private ActivoFijoRepository activoFijoRepository;

        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;

        @Mock
        private ResolutorCustodioService resolutorCustodioService;

        @Mock
        private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

        @InjectMocks
        private SolicitudDotacionServiceImpl solicitudDotacionService;

        private Usuario crearUsuarioDirector(Integer id, String nombres, String apellidos) {
                Usuario u = new Usuario();
                u.setIdUsuario(id);
                u.setNombres(nombres);
                u.setApellidos(apellidos);
                u.setRol(4);
                u.setMarcaBaja(false);
                return u;
        }

        private Usuario crearUsuarioConRol(Integer id, int rol) {
                Usuario u = new Usuario();
                u.setIdUsuario(id);
                u.setNombres("Operador");
                u.setApellidos("Rol" + rol);
                u.setRol(rol);
                u.setMarcaBaja(false);
                return u;
        }

        @Test
        void testCrearSolicitudDotacion_Success() {
                SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(1)
                                .usuarioDirector(10)
                                .descripcionPedido("50 Pupitres")
                                .cantidad(50)
                                .build();

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Bolivar");
                ue.setUsuarioDirectorTitularActual(10);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setNombreBien("Pupitre Unipersonal Escolar");
                cat.setCategoria(1);

                when(usuarioRepository.findById(10))
                                .thenReturn(Optional.of(crearUsuarioDirector(10, "Director", "Bolivar")));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> {
                        SolicitudDotacion s = i.getArgument(0);
                        s.setIdSolicitudDotacion(5);
                        return s;
                });

                SolicitudDotacionDTO res = solicitudDotacionService.crearSolicitudDotacion(dto);

                assertNotNull(res);
                assertEquals(5, res.getIdSolicitudDotacion());
                assertEquals(1, res.getEstadoFlujo()); // 1 = Solicitado
                assertEquals(50, res.getCantidad());
                assertEquals(1, res.getTipoOrigen());
                verify(solicitudDotacionRepository).save(any(SolicitudDotacion.class));
        }

        @Test
        void testCrearSolicitudDotacion_ZeroQuantity_ThrowsException() {
                SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                                .cantidad(0)
                                .build();

                assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.crearSolicitudDotacion(dto));
        }

        @Test
        void testDerivarAUbm() {
                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setIdSolicitudDotacion(1);
                dotacion.setEstadoFlujo(1);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioConRol(4, 3)));
                when(solicitudDotacionRepository.findById(1)).thenReturn(Optional.of(dotacion));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.derivarAUbm(1, 4);

                assertNotNull(res);
                assertEquals(2, res.getEstadoFlujo()); // 2 = Derivado a UBM
                assertEquals(4, res.getUsuarioDirEducacion());
        }

        @Test
        void testDictaminarPorUbm_Aprobado() {
                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setIdSolicitudDotacion(1);
                dotacion.setUsuarioDirector(10);
                dotacion.setEstadoFlujo(2);

                when(usuarioRepository.findById(6)).thenReturn(Optional.of(crearUsuarioConRol(6, 1)));
                when(solicitudDotacionRepository.findById(1)).thenReturn(Optional.of(dotacion));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.dictaminarPorUbm(1, 6, true);

                assertNotNull(res);
                assertEquals(3, res.getEstadoFlujo()); // 3 = Aprobado
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testDictaminarPorUbm_Rechazado() {
                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setIdSolicitudDotacion(1);
                dotacion.setUsuarioDirector(10);
                dotacion.setEstadoFlujo(2);

                when(usuarioRepository.findById(6)).thenReturn(Optional.of(crearUsuarioConRol(6, 1)));
                when(solicitudDotacionRepository.findById(1)).thenReturn(Optional.of(dotacion));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.dictaminarPorUbm(1, 6, false);

                assertNotNull(res);
                assertEquals(4, res.getEstadoFlujo()); // 4 = Rechazado
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testListarPorUnidadEducativa() {
                SolicitudDotacion d = new SolicitudDotacion();
                d.setIdSolicitudDotacion(1);

                when(solicitudDotacionRepository.findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(1))
                                .thenReturn(List.of(d));

                List<SolicitudDotacionDTO> list = solicitudDotacionService.listarPorUnidadEducativa(1);
                assertEquals(1, list.size());
        }

        @Test
        void testCrearSolicitudDotacion_DirectorSalienteBloqueado() {
                SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(1)
                                .usuarioDirector(4)
                                .descripcionPedido("Pupitres")
                                .cantidad(20)
                                .build();

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Bolivar");
                ue.setUsuarioDirectorTitularActual(4);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                when(usuarioRepository.findById(4))
                                .thenReturn(Optional.of(crearUsuarioDirector(4, "Director", "Saliente")));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(relevoCustodiaRepository
                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(4),
                                                any()))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.crearSolicitudDotacion(dto));

                org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains(
                                "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada."));
        }

        @Test
        void testAprobarYRegistrarDotacion_AmbienteCompartido_AsignaCustodioDirectorResponsable() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Bolivar");
                ue.setUsuarioDirectorTitularActual(4);
                ue.setSieInfraestructura(sie);

                Usuario dirTitular = crearUsuarioDirector(4, "Director", "Titular");
                Usuario dirResponsable = crearUsuarioDirector(8, "Director", "Responsable");

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(5);
                sol.setUnidadEducativa(ue);
                sol.setUsuarioDirector(4);
                sol.setCantidad(2);
                sol.setEstadoFlujo(2); // Derivado a UBM

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(10);
                ambCompartido.setTipoUso(2); // Compartido
                ambCompartido.setSieInfraestructura(sie);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);
                cat.setCodigoClasificador("43110");

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(10)
                                .cantidad(2)
                                .observaciones("Dotación en ambiente compartido")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(5)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(10)).thenReturn(Optional.of(ambCompartido));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dirTitular));
                when(activoFijoRepository.count()).thenReturn(100L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.aprobarYRegistrarDotacion(5, dto);

                assertNotNull(res);
                // Custodio fiel al Director Titular de la U.E. solicitante (4), incluso en ambiente compartido
                verify(activoFijoRepository, org.mockito.Mockito.times(2)).save(org.mockito.ArgumentMatchers
                                .argThat(a -> Integer.valueOf(4).equals(a.getUsuarioCustodio())));
        }

        @Test
        void testCrearSolicitudDotacion_DirectorResueltoDesdeUnidad_IgnoraValorDeCliente() {
                SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(10)
                                .usuarioDirector(999) // Cliente envía 999
                                .usuarioSolicitante(4)
                                .descripcionPedido("Requerimiento de mesas")
                                .cantidad(25)
                                .build();

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Franz Tamayo");
                ue.setUsuarioDirectorTitularActual(15); // Titular real en BD es 15

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(10);
                cat.setNombreBien("Mesa Escolar Grupal");
                cat.setCategoria(1);

                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioConRol(4, 1)));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(catalogoBienRepository.findById(10)).thenReturn(Optional.of(cat));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> {
                        SolicitudDotacion s = i.getArgument(0);
                        s.setIdSolicitudDotacion(12);
                        return s;
                });

                SolicitudDotacionDTO res = solicitudDotacionService.crearSolicitudDotacion(dto);

                assertNotNull(res);
                assertEquals(15, res.getUsuarioDirector());
                verify(solicitudDotacionRepository).save(org.mockito.ArgumentMatchers
                                .argThat(s -> Integer.valueOf(15).equals(s.getUsuarioDirector())));
        }

        @Test
        void testCrearSolicitudDotacion_SinDirectorTitular_LanzaIllegalStateException() {
                SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(10)
                                .descripcionPedido("Requerimiento")
                                .cantidad(25)
                                .build();

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Sin Director");
                ue.setUsuarioDirectorTitularActual(null); // Sin titular

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(10);

                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(catalogoBienRepository.findById(10)).thenReturn(Optional.of(cat));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.crearSolicitudDotacion(dto));

                org.junit.jupiter.api.Assertions
                                .assertTrue(ex.getMessage().contains("no cuenta con un Director Titular"));
        }

        @Test
        void testRechazarSolicitudDotacion_SinMotivo_LanzaIllegalArgumentException() {
                bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO dtoVacio = bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO
                                .builder()
                                .usuarioUbm(1)
                                .motivoRechazo("")
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.rechazarSolicitudDotacion(5, dtoVacio));

                org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("rechazo son obligatorios")
                                || ex.getMessage().contains("motivo"));
        }

        @Test
        void testRechazarSolicitudDotacion_ConMotivo_RegistraFechaDictamenYAuditoria() {
                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setIdSolicitudDotacion(5);
                dotacion.setEstadoFlujo(2);
                dotacion.setUsuarioDirector(10);

                bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO
                                .builder()
                                .usuarioUbm(1)
                                .motivoRechazo("Falta de disponibilidad presupuestaria para el ítem")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(5)).thenReturn(Optional.of(dotacion));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.rechazarSolicitudDotacion(5, dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoFlujo());
                assertEquals("Falta de disponibilidad presupuestaria para el ítem", res.getMotivoRechazo());
                assertEquals("Falta de disponibilidad presupuestaria para el ítem", res.getMotivoDictamen());
                assertNotNull(res.getFechaDictamen());
                verify(bitacoraAuditoriaService)
                                .registrarEvento(any(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.class));
        }

        @Test
        void testRegistrarFechasEtapas_CicloCompleto() {
                // 1. Derivar
                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setIdSolicitudDotacion(8);
                dotacion.setEstadoFlujo(1);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(crearUsuarioConRol(3, 3)));
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(usuarioRepository.findById(10))
                                .thenReturn(Optional.of(crearUsuarioDirector(10, "Director", "Test")));
                when(solicitudDotacionRepository.findById(8)).thenReturn(Optional.of(dotacion));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO resDerivada = solicitudDotacionService.derivarAUbm(8, 3);
                assertNotNull(resDerivada.getFechaDerivacion());
                assertEquals(2, resDerivada.getEstadoFlujo());

                // 2. Dictaminar
                SolicitudDotacionDTO resDictamen = solicitudDotacionService.dictaminarPorUbm(8, 1, true);
                assertNotNull(resDictamen.getFechaDictamen());
                assertEquals(3, resDictamen.getEstadoFlujo());

                // 3. Confirmar Recepcion
                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO recDto = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(10)
                                .actaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK")
                                .build();

                SolicitudDotacionDTO resRecepcion = solicitudDotacionService.confirmarRecepcionDirector(8, recDto);
                assertNotNull(resRecepcion.getFechaRecepcion());
                assertNotNull(resRecepcion.getFechaRecepcionDirector());
                assertEquals(5, resRecepcion.getEstadoFlujo());
        }

        @Test
        void testAprobarYRegistrarDotacion_CreaActivosConCatalogoBienYVinculoASolicitud() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Simón Bolívar");
                ue.setUsuarioDirectorTitularActual(10);
                ue.setSieInfraestructura(sie);

                Usuario dir10 = crearUsuarioDirector(10, "Director", "Bolivar");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(7);
                cat.setNombreBien("Pupitre Escolar Bipersonal");
                cat.setCategoria(1);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(20);
                sol.setUnidadEducativa(ue);
                sol.setCatalogoBien(cat);
                sol.setUsuarioDirector(10);
                sol.setCantidad(3);
                sol.setEstadoFlujo(2);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(15);
                amb.setTipoUso(1);
                amb.setSieInfraestructura(sie);
                amb.setUnidadEducativa(ue);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(7)
                                .idAmbienteDestino(15)
                                .cantidad(3)
                                .marca("Industria Nacional")
                                .modelo("2026")
                                .color("Madera/Azul")
                                .observaciones("Dotación aprobada")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(20)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(15)).thenReturn(Optional.of(amb));
                when(catalogoBienRepository.findById(7)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir10));
                when(activoFijoRepository.count()).thenReturn(500L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(20))
                                .thenReturn(3L);

                SolicitudDotacionDTO res = solicitudDotacionService.aprobarYRegistrarDotacion(20, dto);

                assertNotNull(res);
                assertEquals(3, res.getCantidadEntregada());
                assertEquals(7, res.getIdCatalogo());
                assertEquals("Pupitre Escolar Bipersonal", res.getNombreBien());

                // Verificar que cada activo creado tiene el catalogo bien y el vínculo a la
                // solicitud
                verify(activoFijoRepository, org.mockito.Mockito.times(3))
                                .save(org.mockito.ArgumentMatchers.argThat(a -> a.getCatalogoBien() != null &&
                                                Integer.valueOf(7).equals(a.getCatalogoBien().getIdCatalogo()) &&
                                                a.getSolicitudDotacion() != null &&
                                                Integer.valueOf(20).equals(
                                                                a.getSolicitudDotacion().getIdSolicitudDotacion())
                                                &&
                                                a.getCodigoPatrimonial() != null &&
                                                a.getCodigoPatrimonial().length() == 15));
        }

        @Test
        void testCrearDotacionOficio_UeSinDirectorTitular_GuardaConDirectorNullYSinActivos() {
                SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                                .idUe(5)
                                .idCatalogo(3)
                                .descripcionPedido("Dotación de Oficio de Emergencia")
                                .cantidad(10)
                                .usuarioSolicitante(3) // Funcionario DME
                                .build();

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(5);
                ue.setNombreColegio("Colegio Franz Tamayo");
                ue.setUsuarioDirectorTitularActual(null); // U.E. acéfala sin director titular

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(3);
                cat.setNombreBien("Silla Universitaria");
                cat.setCategoria(1);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(crearUsuarioConRol(3, 3)));
                when(unidadEducativaRepository.findById(5)).thenReturn(Optional.of(ue));
                when(catalogoBienRepository.findById(3)).thenReturn(Optional.of(cat));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> {
                        SolicitudDotacion s = i.getArgument(0);
                        s.setIdSolicitudDotacion(55);
                        return s;
                });

                SolicitudDotacionDTO res = solicitudDotacionService.crearDotacionOficio(dto);

                assertNotNull(res);
                assertEquals(55, res.getIdSolicitudDotacion());
                assertEquals(2, res.getTipoOrigen()); // 2 = De Oficio (DME)
                assertEquals(2, res.getEstadoFlujo()); // 2 = Derivado directamente a UBM
                assertNull(res.getUsuarioDirector(), "El usuarioDirector debe quedar null cuando la U.E. está acéfala");

                // Verificar que la solicitud fue guardada con usuarioDirector = null y origen =
                // 2
                verify(solicitudDotacionRepository)
                                .save(org.mockito.ArgumentMatchers.argThat(s -> s.getUsuarioDirector() == null &&
                                                Integer.valueOf(2).equals(s.getTipoOrigen()) &&
                                                Integer.valueOf(2).equals(s.getEstadoFlujo())));

                // Verificar que NO se insertó ninguna fila en activos_fijos al crear el trámite
                // de oficio
                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testAprobarYRegistrarDotacion_UeSigueSinDirectorTitular_FallaConIllegalStateExceptionSinCrearActivos() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(5);
                ue.setNombreColegio("Colegio Franz Tamayo");
                ue.setUsuarioDirectorTitularActual(null); // Sigue sin director titular

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(3);
                cat.setNombreBien("Silla Universitaria");
                cat.setCategoria(1);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(55);
                sol.setUnidadEducativa(ue);
                sol.setCatalogoBien(cat);
                sol.setUsuarioDirector(null); // Dotación registrada cuando la UE estaba acéfala
                sol.setCantidad(10);
                sol.setEstadoFlujo(2); // Derivado a UBM

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(12);
                amb.setTipoUso(1); // Exclusivo

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(3)
                                .idAmbienteDestino(12)
                                .cantidad(10)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(55)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(12)).thenReturn(Optional.of(amb));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(55, dto));

                assertTrue(ex.getMessage().contains("debe tener un Director Titular activo vinculado"),
                                "El mensaje debe indicar claramente que la U.E. debe tener Director Titular activo vinculado: "
                                                + ex.getMessage());

                // Verificar que NO se crearon activos fijos
                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testAprobarYRegistrarDotacion_UeAsignoDirectorTitularPosterior_CreaActivosConEseCustodioYActualizaSolicitud() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(5);
                ue.setNombreColegio("Colegio Franz Tamayo");
                ue.setUsuarioDirectorTitularActual(18); // Se asignó director titular (ID 18) posteriormente
                ue.setSieInfraestructura(sie);

                Usuario dir18 = crearUsuarioDirector(18, "Director", "Titular");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(3);
                cat.setNombreBien("Silla Universitaria");
                cat.setCategoria(1);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(55);
                sol.setUnidadEducativa(ue);
                sol.setCatalogoBien(cat);
                sol.setUsuarioDirector(null); // Solicitud original tenía usuarioDirector = null
                sol.setCantidad(2);
                sol.setEstadoFlujo(2);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(12);
                amb.setTipoUso(1);
                amb.setSieInfraestructura(sie);
                amb.setUnidadEducativa(ue);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(3)
                                .idAmbienteDestino(12)
                                .cantidad(2)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(55)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(12)).thenReturn(Optional.of(amb));
                when(catalogoBienRepository.findById(3)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(18)).thenReturn(Optional.of(dir18));
                when(activoFijoRepository.count()).thenReturn(200L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(55))
                                .thenReturn(2L);

                SolicitudDotacionDTO res = solicitudDotacionService.aprobarYRegistrarDotacion(55, dto);

                assertNotNull(res);
                assertEquals(18, res.getUsuarioDirector(),
                                "El usuarioDirector de la solicitud debió actualizarse con el nuevo titular");
                assertEquals(18, sol.getUsuarioDirector(),
                                "La entidad SolicitudDotacion debe tener usuarioDirector actualizado a 18");
                assertEquals(2, res.getCantidadEntregada());

                // Verificar que los 2 activos creados tienen el custodio resuelto (18) y
                // vinculación a la solicitud (55)
                verify(activoFijoRepository, times(2)).save(org.mockito.ArgumentMatchers
                                .argThat(a -> Integer.valueOf(18).equals(a.getUsuarioCustodio()) &&
                                                a.getSolicitudDotacion() != null &&
                                                Integer.valueOf(55).equals(
                                                                a.getSolicitudDotacion().getIdSolicitudDotacion())));
        }

        @Test
        void testValidarActaUbm_Aprobar_ConsolidaActivosEstado1YCambiaFlujo7() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Bolivar");
                ue.setUsuarioDirectorTitularActual(4);

                Usuario dir4 = crearUsuarioDirector(4, "Director", "Bolivar");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(10);
                amb.setTipoUso(1);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(100);
                sol.setUnidadEducativa(ue);
                sol.setCatalogoBien(cat);
                sol.setUsuarioDirector(4);
                sol.setUsuarioSolicitante(2);
                sol.setCantidad(2);
                sol.setIdAmbienteDestino(10);
                sol.setEstadoFlujo(5); // Acta Firmada en Validación UBM
                sol.setActaFirmadaBase64("JVBERi0xLjQKJcTl8uXr...data");

                ActivoFijo af1 = new ActivoFijo();
                af1.setIdActivo(101);
                af1.setEstadoLegal(2);
                af1.setAmbiente(amb);
                af1.setUsuarioCustodio(4);
                af1.setSolicitudDotacion(sol);

                ActivoFijo af2 = new ActivoFijo();
                af2.setIdActivo(102);
                af2.setEstadoLegal(2);
                af2.setAmbiente(amb);
                af2.setUsuarioCustodio(4);
                af2.setSolicitudDotacion(sol);

                List<ActivoFijo> activos = List.of(af1, af2);

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Acta verificada y conforme")
                                .actaContrafirmadaBase64("data:application/pdf;base64,JVBERi0xLjQKJcTl8uXr")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(100)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(10)).thenReturn(Optional.of(amb));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir4));
                when(activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(100)).thenReturn(activos);
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.validarActaUbm(100, dto);

                assertNotNull(res);
                assertEquals(7, res.getEstadoFlujo(),
                                "El estado de flujo debe ser 7 (Concluida / Consolidada por UBM)");
                assertEquals(1, af1.getEstadoLegal(), "El activo af1 debe pasar a estadoLegal = 1");
                assertEquals(1, af2.getEstadoLegal(), "El activo af2 debe pasar a estadoLegal = 1");
                verify(activoFijoRepository, times(2)).save(any(ActivoFijo.class));
                verify(notificacionService).crearNotificacion(org.mockito.ArgumentMatchers
                                .argThat(n -> Integer.valueOf(4).equals(n.getUsuarioDestino()) && n.getMensajeAlerta()
                                                .contains("La UBM ha validado y aprobado el Acta firmada")));
                verify(notificacionService).crearNotificacion(org.mockito.ArgumentMatchers
                                .argThat(n -> Integer.valueOf(3).equals(n.getRolDestino()) && n.getMensajeAlerta()
                                                .contains("ha sido concluido y consolidado por la UBM")));
        }

        @Test
        void testValidarActaUbm_Observar_RequiereMotivoYCambiaFlujo6() {
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(101);
                sol.setUsuarioDirector(4);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0...");

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("OBSERVAR")
                                .motivo("Firma ilegible en el sello del director")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(101)).thenReturn(Optional.of(sol));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.validarActaUbm(101, dto);

                assertNotNull(res);
                assertEquals(6, res.getEstadoFlujo(), "El estado de flujo debe ser 6 (Acta Observada por UBM)");
                assertEquals("Firma ilegible en el sello del director", sol.getMotivoDictamen());
                verify(notificacionService).crearNotificacion(org.mockito.ArgumentMatchers
                                .argThat(n -> Integer.valueOf(4).equals(n.getUsuarioDestino()) && n.getMensajeAlerta()
                                                .contains("La UBM ha observado el acta de dotación")));
        }

        @Test
        void testValidarActaUbm_Observar_SinMotivo_LanzaExcepcion() {
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(102);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0...");

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("OBSERVAR")
                                .motivo("  ")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(102)).thenReturn(Optional.of(sol));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.validarActaUbm(102, dto));
                assertTrue(ex.getMessage().contains("El motivo de observación del acta es obligatorio"));
        }

        @Test
        void testValidarActaUbm_Rechazar_EliminaActivosTransitoriosYCambiaFlujo4() {
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(103);
                sol.setUsuarioDirector(4);
                sol.setUsuarioSolicitante(2);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("base64data");

                ActivoFijo af = new ActivoFijo();
                af.setIdActivo(10);
                af.setEstadoLegal(2);
                List<ActivoFijo> activos = List.of(af);

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("RECHAZAR")
                                .motivo("Documentación adulterada")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(103)).thenReturn(Optional.of(sol));
                when(activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(103)).thenReturn(activos);
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                SolicitudDotacionDTO res = solicitudDotacionService.validarActaUbm(103, dto);

                assertNotNull(res);
                assertEquals(4, res.getEstadoFlujo(), "El estado de flujo debe ser 4 (Rechazado por UBM)");
                verify(activoFijoRepository).deleteAll(activos);
        }

        @Test
        void testValidarActaUbm_EstadoInvalido_LanzaExcepcion() {
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(104);
                sol.setEstadoFlujo(3); // Aún no recepcionado ni firmado
                sol.setActaFirmadaBase64(null);

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(104)).thenReturn(Optional.of(sol));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.validarActaUbm(104, dto));
                assertTrue(ex.getMessage().contains("Solo se puede validar el acta en dotaciones"));
        }

        @Test
        void testObtenerActaFirmada_Exitoso() {
                String base64Content = "JVBERi0xLjQKJcTl8uXr";
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(105);
                sol.setActaFirmadaBase64("data:application/pdf;base64," + base64Content);

                when(solicitudDotacionRepository.findById(105)).thenReturn(Optional.of(sol));

                DotacionActaFirmadaArchivoDTO archivo = solicitudDotacionService.obtenerActaFirmada(105);

                assertNotNull(archivo);
                assertEquals("application/pdf", archivo.getContentType());
                assertEquals("acta_firmada_dotacion_105.pdf", archivo.getNombreArchivo());
                assertTrue(archivo.getContenido().length > 0);
        }

        @Test
        void testObtenerActaFirmada_NoExiste_Lanza404() {
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(106);
                sol.setActaFirmadaBase64(null);

                when(solicitudDotacionRepository.findById(106)).thenReturn(Optional.of(sol));

                ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                                () -> solicitudDotacionService.obtenerActaFirmada(106));
                assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex.getStatusCode());
        }

        @Test
        void testAprobarYRegistrarDotacion_BeneficiariaSinDirector_AmbienteCompartidoConResponsableConDirector_FallaIllegalStateExceptionSinCrearActivos() {
                UnidadEducativa ueBeneficiaria = new UnidadEducativa();
                ueBeneficiaria.setIdUe(1);
                ueBeneficiaria.setNombreColegio("Colegio Franz Tamayo");
                ueBeneficiaria.setUsuarioDirectorTitularActual(null); // Beneficiaria acéfala

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(70);
                sol.setUnidadEducativa(ueBeneficiaria);
                sol.setUsuarioDirector(null);
                sol.setCantidad(5);
                sol.setEstadoFlujo(2); // Derivado a UBM

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(25);
                ambCompartido.setTipoUso(2); // Compartido

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(25)
                                .cantidad(5)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(70)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(25)).thenReturn(Optional.of(ambCompartido));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(70, dto));

                assertTrue(ex.getMessage()
                                .contains("debe tener un Director Titular activo vinculado para recibir los bienes"),
                                "Debe bloquearse aunque el ambiente sea compartido y la responsable tenga director: "
                                                + ex.getMessage());

                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testAprobarYRegistrarDotacion_DirectorTitularConMarcaBajaTrue_FallaIllegalStateException() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(2);
                ue.setNombreColegio("Colegio Inactivo");
                ue.setUsuarioDirectorTitularActual(22);

                Usuario directorInactivo = crearUsuarioDirector(22, "Juan", "Perez");
                directorInactivo.setMarcaBaja(true); // Dado de baja

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(71);
                sol.setUnidadEducativa(ue);
                sol.setCantidad(5);
                sol.setEstadoFlujo(2);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(30);
                amb.setTipoUso(1);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(30)
                                .cantidad(5)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(71)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(30)).thenReturn(Optional.of(amb));
                when(usuarioRepository.findById(22)).thenReturn(Optional.of(directorInactivo));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(71, dto));

                assertTrue(ex.getMessage().contains("debe tener un Director Titular activo vinculado"),
                                "Debe fallar si el director titular tiene marca_baja = true: " + ex.getMessage());

                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testValidarActaUbm_Aprobar_UeQuedoSinDirectorTitularActivo_FallaIllegalStateException() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(3);
                ue.setNombreColegio("Colegio Sin Titular");
                ue.setUsuarioDirectorTitularActual(null); // Quedó acéfala

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(72);
                sol.setUnidadEducativa(ue);
                sol.setUsuarioDirector(null);
                sol.setEstadoFlujo(5); // Acta cargada
                sol.setActaFirmadaBase64("JVBERi0xLjQKJcTl8uXr");

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Aprobando acta")
                                .actaContrafirmadaBase64("data:application/pdf;base64,JVBERi0xLjQKJcTl8uXr")
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(72)).thenReturn(Optional.of(sol));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.validarActaUbm(72, dto));

                assertTrue(ex.getMessage().contains("debe tener un Director Titular activo vinculado"),
                                "Debe fallar validación de acta con APROBAR si la U.E. quedó sin director: "
                                                + ex.getMessage());
        }

        @Test
        void testAprobarYRegistrarDotacion_Y_ValidarActaUbm_ConDirectorTitularActivo_Exito() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(4);
                ue.setNombreColegio("Colegio Titular Vigente");
                ue.setUsuarioDirectorTitularActual(33);
                ue.setSieInfraestructura(sie);

                Usuario dirTitular = crearUsuarioDirector(33, "Carlos", "Mendoza");

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(40);
                amb.setTipoUso(1);
                amb.setSieInfraestructura(sie);
                amb.setUnidadEducativa(ue);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(73);
                sol.setUnidadEducativa(ue);
                sol.setCatalogoBien(cat);
                sol.setUsuarioDirector(null); // Inicialmente null de oficio
                sol.setCantidad(2);
                sol.setEstadoFlujo(2);

                DotacionAprobarRegistrarDTO dtoAprobar = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(40)
                                .cantidad(2)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(73)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(40)).thenReturn(Optional.of(amb));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(33)).thenReturn(Optional.of(dirTitular));
                when(activoFijoRepository.count()).thenReturn(600L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(73))
                                .thenReturn(2L);

                // 1. Aprobar y registrar dotación funciona normalmente
                SolicitudDotacionDTO resAprobacion = solicitudDotacionService.aprobarYRegistrarDotacion(73, dtoAprobar);
                assertNotNull(resAprobacion);
                assertEquals(3, resAprobacion.getEstadoFlujo());
                assertEquals(33, resAprobacion.getUsuarioDirector());
                assertTrue(resAprobacion.getTieneDirectorTitularActivo());

                // 2. Simular que el director sube acta y UBM valida con APROBAR
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0...");
                sol.setIdAmbienteDestino(40);

                ActivoFijo af1 = new ActivoFijo();
                af1.setIdActivo(601);
                af1.setEstadoLegal(2);
                when(activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(73)).thenReturn(List.of(af1));

                DotacionValidarActaDTO dtoValidar = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Acta conforme")
                                .actaContrafirmadaBase64("data:application/pdf;base64,JVBERi0xLjQKJcTl8uXr")
                                .build();

                SolicitudDotacionDTO resValidacion = solicitudDotacionService.validarActaUbm(73, dtoValidar);
                assertNotNull(resValidacion);
                assertEquals(7, resValidacion.getEstadoFlujo());
                assertEquals(1, af1.getEstadoLegal());
        }

        @Test
        void testAprobarYRegistrarDotacion_AmbientePerteneceAOtroEdificio_FallaIllegalArgumentExceptionSinCrearActivos() {
                SieInfraestructura sieUe = new SieInfraestructura();
                sieUe.setIdSieInfraestructura(3);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(6);
                ue.setNombreColegio("U.E. Prueba Tarde");
                ue.setUsuarioDirectorTitularActual(15);
                ue.setSieInfraestructura(sieUe);

                Usuario dir15 = crearUsuarioDirector(15, "Director", "Tarde");

                // Ambiente en edificio 1 (diferente al edificio 3 de la U.E.)
                SieInfraestructura sieOtroEdificio = new SieInfraestructura();
                sieOtroEdificio.setIdSieInfraestructura(1);

                Ambiente ambEdificio1 = new Ambiente();
                ambEdificio1.setIdAmbiente(2);
                ambEdificio1.setNombreAmbiente("Aula 101 - Multiuso Copacabana");
                ambEdificio1.setTipoUso(2);
                ambEdificio1.setSieInfraestructura(sieOtroEdificio);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(80);
                sol.setUnidadEducativa(ue);
                sol.setCantidad(10);
                sol.setEstadoFlujo(2);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(2)
                                .cantidad(10)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(80)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(ambEdificio1));
                when(usuarioRepository.findById(15)).thenReturn(Optional.of(dir15));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(80, dto));

                assertTrue(ex.getMessage()
                                .contains("no pertenece a la infraestructura de la Unidad Educativa beneficiaria"),
                                "Debe indicar que el ambiente no pertenece a la infraestructura de la U.E.: "
                                                + ex.getMessage());

                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testAprobarYRegistrarDotacion_AmbienteExclusivoDeOtraUeMismoEdificio_FallaIllegalArgumentExceptionSinCrearActivos() {
                SieInfraestructura sieCompartido = new SieInfraestructura();
                sieCompartido.setIdSieInfraestructura(1);

                UnidadEducativa ue1 = new UnidadEducativa();
                ue1.setIdUe(1);
                ue1.setNombreColegio("Copacabana Secundaria");
                ue1.setUsuarioDirectorTitularActual(8);
                ue1.setSieInfraestructura(sieCompartido);

                UnidadEducativa ue2 = new UnidadEducativa();
                ue2.setIdUe(2);
                ue2.setNombreColegio("Copacabana Primaria");
                ue2.setSieInfraestructura(sieCompartido);

                Usuario dir8 = crearUsuarioDirector(8, "Ramiro", "Quispe");

                // Ambiente exclusivo de U.E. 2 (Primaria)
                Ambiente ambExclusivoPrimaria = new Ambiente();
                ambExclusivoPrimaria.setIdAmbiente(6);
                ambExclusivoPrimaria.setNombreAmbiente("Dirección y Secretaría Primaria");
                ambExclusivoPrimaria.setTipoUso(1); // Exclusivo
                ambExclusivoPrimaria.setSieInfraestructura(sieCompartido);
                ambExclusivoPrimaria.setUnidadEducativa(ue2); // Asignado a Primaria

                // Solicitud hecha para U.E. 1 (Secundaria)
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(81);
                sol.setUnidadEducativa(ue1);
                sol.setCantidad(5);
                sol.setEstadoFlujo(2);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(6)
                                .cantidad(5)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(81)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(6)).thenReturn(Optional.of(ambExclusivoPrimaria));
                when(usuarioRepository.findById(8)).thenReturn(Optional.of(dir8));

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(81, dto));

                assertTrue(ex.getMessage().contains("es de uso exclusivo de otra Unidad Educativa"),
                                "Debe indicar que el ambiente es exclusivo de otra U.E.: " + ex.getMessage());

                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testAprobarYRegistrarDotacion_AmbienteExclusivoMismaUe_Exito() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(2);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(4);
                ue.setNombreColegio("Simón Bolívar Central");
                ue.setUsuarioDirectorTitularActual(10);
                ue.setSieInfraestructura(sie);

                Usuario dir10 = crearUsuarioDirector(10, "Director", "Bolivar");

                Ambiente ambExclusivo = new Ambiente();
                ambExclusivo.setIdAmbiente(9);
                ambExclusivo.setNombreAmbiente("Aula 201 - Simón Bolívar");
                ambExclusivo.setTipoUso(1); // Exclusivo
                ambExclusivo.setSieInfraestructura(sie);
                ambExclusivo.setUnidadEducativa(ue);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(82);
                sol.setUnidadEducativa(ue);
                sol.setCantidad(2);
                sol.setEstadoFlujo(2);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(9)
                                .cantidad(2)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(82)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(9)).thenReturn(Optional.of(ambExclusivo));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir10));
                when(activoFijoRepository.count()).thenReturn(700L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(82))
                                .thenReturn(2L);

                SolicitudDotacionDTO res = solicitudDotacionService.aprobarYRegistrarDotacion(82, dto);

                assertNotNull(res);
                assertEquals(3, res.getEstadoFlujo());
                assertEquals(10, res.getUsuarioDirector());
                verify(activoFijoRepository, times(2)).save(any(ActivoFijo.class));
        }

        @Test
        void testAprobarYRegistrarDotacion_AmbienteCompartidoMismoEdificio_Exito() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);

                UnidadEducativa ueBeneficiaria = new UnidadEducativa();
                ueBeneficiaria.setIdUe(2);
                ueBeneficiaria.setNombreColegio("Copacabana Primaria");
                ueBeneficiaria.setUsuarioDirectorTitularActual(5);
                ueBeneficiaria.setSieInfraestructura(sie);

                Usuario dir5 = crearUsuarioDirector(5, "Directora", "Primaria");
                Usuario dir8Resp = crearUsuarioDirector(8, "Ramiro", "Quispe");

                Ambiente ambCompartido = new Ambiente();
                ambCompartido.setIdAmbiente(2);
                ambCompartido.setNombreAmbiente("Aula 101 - Multiuso");
                ambCompartido.setTipoUso(2); // Compartido
                ambCompartido.setSieInfraestructura(sie);
                ambCompartido.setUnidadEducativa(null);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(1);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(83);
                sol.setUnidadEducativa(ueBeneficiaria);
                sol.setCantidad(2);
                sol.setEstadoFlujo(2);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(1)
                                .idAmbienteDestino(2)
                                .cantidad(2)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(83)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(2)).thenReturn(Optional.of(ambCompartido));
                when(catalogoBienRepository.findById(1)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(dir5));
                when(activoFijoRepository.count()).thenReturn(702L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(83))
                                .thenReturn(2L);

                SolicitudDotacionDTO res = solicitudDotacionService.aprobarYRegistrarDotacion(83, dto);

                assertNotNull(res);
                assertEquals(3, res.getEstadoFlujo());
                assertEquals(5, res.getUsuarioDirector());
                verify(activoFijoRepository, times(2)).save(any(ActivoFijo.class));
        }

        @Test
        void testValidarActaUbmAprobar_RegistraAsignacionInicialEnHistorialMovimientos() {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(5);

                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(15);
                ue.setNombreColegio("U.E. Copacabana");
                ue.setSieInfraestructura(sie);
                ue.setUsuarioDirectorTitularActual(33);

                Usuario dirTitular = crearUsuarioDirector(33, "Carlos", "Mendoza");

                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(40);
                amb.setNombreAmbiente("Aula 201");
                amb.setTipoUso(1);
                amb.setSieInfraestructura(sie);
                amb.setUnidadEducativa(ue);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(74);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK");
                sol.setIdAmbienteDestino(40);
                sol.setNumeroActaAsignacion("ACTA-DOT-2026-0074");

                ActivoFijo af1 = new ActivoFijo();
                af1.setIdActivo(701);
                af1.setCodigoPatrimonial("100000000000701");
                af1.setAmbiente(amb);
                af1.setEstadoLegal(2);

                ActivoFijo af2 = new ActivoFijo();
                af2.setIdActivo(702);
                af2.setCodigoPatrimonial("100000000000702");
                af2.setAmbiente(amb);
                af2.setEstadoLegal(2);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(74)).thenReturn(Optional.of(sol));
                when(unidadEducativaRepository.findById(15)).thenReturn(Optional.of(ue));
                when(ambienteRepository.findById(40)).thenReturn(Optional.of(amb));
                when(usuarioRepository.findById(33)).thenReturn(Optional.of(dirTitular));
                when(activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(74))
                                .thenReturn(List.of(af1, af2));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                DotacionValidarActaDTO dtoValidar = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Consolidado conforme a acta firmada")
                                .actaContrafirmadaBase64("data:application/pdf;base64,JVBERi0xLjQKJcTl8uXr")
                                .build();

                solicitudDotacionService.validarActaUbm(74, dtoValidar);

                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento> captor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento.class);
                verify(historialMovimientoRepository, times(2)).save(captor.capture());

                List<bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento> movimientos = captor
                                .getAllValues();
                assertEquals(2, movimientos.size());
                for (bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento mov : movimientos) {
                        assertEquals(1, mov.getTipoMovimiento());
                        assertEquals(4, mov.getEstadoMovimiento());
                        assertEquals(1, mov.getUsuarioEmisor());
                        assertEquals(33, mov.getUsuarioReceptor());
                        assertEquals(1, mov.getUsuarioAutorizador());
                        assertEquals(amb, mov.getAmbienteDestino());
                        assertEquals("ACTA-DOT-2026-0074", mov.getNroResolucionRespaldo());
                        assertTrue(Boolean.TRUE.equals(mov.getEstaSellado()));
                        assertNotNull(mov.getDocumentoRespaldoSellado());
                        assertTrue(mov.getDocumentoRespaldoSellado().length > 0);
                        assertNotNull(mov.getFechaHoraMovimiento());
                        assertNotNull(mov.getFechaAutorizacion());
                        assertNotNull(mov.getCodigoVerificacionUuid());
                        assertTrue(mov.getObservaciones().contains("Dotación Escolar"));
                }
        }

        @Test
        void testAprobarYRegistrarDotacion_BloqueaDobleDespachoSiEstadoNoEs2() {
                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(90);
                sol.setEstadoFlujo(3); // Ya despachada

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idAmbienteDestino(10)
                                .cantidad(5)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(90)).thenReturn(Optional.of(sol));

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(90, dto));
                assertTrue(ex.getMessage().contains("estado 2"));
                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testRechazarSolicitudDotacion_DmeEnEstado1YBloqueoEnEstado2() {
                SolicitudDotacion solEstado1 = new SolicitudDotacion();
                solEstado1.setIdSolicitudDotacion(91);
                solEstado1.setEstadoFlujo(1);
                solEstado1.setUsuarioDirector(10);

                SolicitudDotacion solEstado2 = new SolicitudDotacion();
                solEstado2.setIdSolicitudDotacion(92);
                solEstado2.setEstadoFlujo(2);

                when(usuarioRepository.findById(3)).thenReturn(Optional.of(crearUsuarioConRol(3, 3)));
                when(solicitudDotacionRepository.findById(91)).thenReturn(Optional.of(solEstado1));
                when(solicitudDotacionRepository.findById(92)).thenReturn(Optional.of(solEstado2));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO dtoDme = bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO
                                .builder()
                                .usuarioUbm(3)
                                .motivoRechazo("Requerimiento fuera de cronograma POA")
                                .build();

                SolicitudDotacionDTO res = solicitudDotacionService.rechazarSolicitudDotacion(91, dtoDme);
                assertEquals(4, res.getEstadoFlujo());
                assertEquals(3, res.getUsuarioDirEducacion());

                assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.rechazarSolicitudDotacion(92, dtoDme));
        }

        @Test
        void testRechazarSolicitudDotacion_UbmBloqueadoEnEstado1() {
                SolicitudDotacion solEstado1 = new SolicitudDotacion();
                solEstado1.setIdSolicitudDotacion(93);
                solEstado1.setEstadoFlujo(1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(93)).thenReturn(Optional.of(solEstado1));

                bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO dtoUbm = bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO
                                .builder()
                                .usuarioUbm(1)
                                .motivoRechazo("Intento de rechazo prematuro")
                                .build();

                assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.rechazarSolicitudDotacion(93, dtoUbm));
        }

        @Test
        void testAprobarYRegistrarDotacion_BloqueaSiUeTieneRelevoAbierto() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(15);
                ue.setNombreColegio("U.E. En Relevo");
                ue.setUsuarioDirectorTitularActual(10);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(94);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(2);

                DotacionAprobarRegistrarDTO dto = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idAmbienteDestino(10)
                                .cantidad(3)
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(94)).thenReturn(Optional.of(sol));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                org.mockito.ArgumentMatchers.eq(15), any())).thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.aprobarYRegistrarDotacion(94, dto));
                assertTrue(ex.getMessage().contains("Relevo de Custodia abierto"));
                verify(activoFijoRepository, never()).save(any(ActivoFijo.class));
        }

        @Test
        void testListarPorUnidadEducativa_ResuelveCategorias3a7YTurno4Continuo() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(25);
                ue.setNombreColegio("U.E. Turno Continuo");
                ue.setTurno(4);

                CatalogoBien cat5 = new CatalogoBien();
                cat5.setIdCatalogo(5);
                cat5.setNombreBien("Balón Deportivo");
                cat5.setCategoria(5);

                CatalogoBien cat6 = new CatalogoBien();
                cat6.setIdCatalogo(6);
                cat6.setNombreBien("Trompeta Banda");
                cat6.setCategoria(6);

                SolicitudDotacion d1 = new SolicitudDotacion();
                d1.setIdSolicitudDotacion(95);
                d1.setUnidadEducativa(ue);
                d1.setCatalogoBien(cat5);
                d1.setEstadoFlujo(1);

                SolicitudDotacion d2 = new SolicitudDotacion();
                d2.setIdSolicitudDotacion(96);
                d2.setUnidadEducativa(ue);
                d2.setCatalogoBien(cat6);
                d2.setEstadoFlujo(2);

                when(solicitudDotacionRepository.findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(25))
                                .thenReturn(List.of(d1, d2));

                List<SolicitudDotacionDTO> lista = solicitudDotacionService.listarPorUnidadEducativa(25);
                assertEquals(2, lista.size());
                assertEquals("Continuo", lista.get(0).getTurno());
                assertEquals("Equipamiento Deportivo y Educación Física", lista.get(0).getNombreCategoria());
                assertEquals("Equipamiento de Educación Musical", lista.get(1).getNombreCategoria());
        }

        @Test
        void testCrearSolicitudDotacion_CantidadMayorA5000OBienInactivo_Rechaza() {
                SolicitudDotacionCreateDTO exceso = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(1)
                                .cantidad(5001)
                                .usuarioSolicitante(10)
                                .build();
                assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.crearSolicitudDotacion(exceso));

                CatalogoBien catBaja = new CatalogoBien();
                catBaja.setIdCatalogo(9);
                catBaja.setMarcaBaja(true);

                SolicitudDotacionCreateDTO bienInactivo = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(9)
                                .cantidad(10)
                                .usuarioSolicitante(10)
                                .build();
                when(catalogoBienRepository.findById(9)).thenReturn(Optional.of(catBaja));
                assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.crearSolicitudDotacion(bienInactivo));
        }

        @Test
        void testCrearDotacionOficio_RolNoAutorizadoDirectorOSecretaria_Rechaza403() {
                SolicitudDotacionCreateDTO dtoDir = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(1)
                                .cantidad(10)
                                .usuarioSolicitante(4)
                                .build();
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioConRol(4, 4)));
                assertThrows(SecurityException.class, () -> solicitudDotacionService.crearDotacionOficio(dtoDir));

                SolicitudDotacionCreateDTO dtoSec = SolicitudDotacionCreateDTO.builder()
                                .idUe(1)
                                .idCatalogo(1)
                                .cantidad(10)
                                .usuarioSolicitante(5)
                                .build();
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(crearUsuarioConRol(5, 5)));
                assertThrows(SecurityException.class, () -> solicitudDotacionService.crearDotacionOficio(dtoSec));
        }

        @Test
        void testDictaminarPorUbm_RolNoUbmOEstadoDistintoDe2_Rechaza() {
                when(usuarioRepository.findById(3)).thenReturn(Optional.of(crearUsuarioConRol(3, 3)));
                assertThrows(SecurityException.class, () -> solicitudDotacionService.dictaminarPorUbm(1, 3, true));

                SolicitudDotacion enEstado1 = new SolicitudDotacion();
                enEstado1.setIdSolicitudDotacion(1);
                enEstado1.setEstadoFlujo(1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(1)).thenReturn(Optional.of(enEstado1));
                assertThrows(IllegalStateException.class, () -> solicitudDotacionService.dictaminarPorUbm(1, 1, true));
        }

        @Test
        void testConfirmarRecepcionDirector_Base64InvalidoOMagicBytesFalsosOExceso15MB_Rechaza400() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Prueba");
                ue.setUsuarioDirectorTitularActual(10);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(300);
                sol.setUnidadEducativa(ue);
                sol.setUsuarioDirector(10);
                sol.setEstadoFlujo(3);

                when(solicitudDotacionRepository.findById(300)).thenReturn(Optional.of(sol));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(crearUsuarioDirector(10, "Dir", "Prueba")));

                // 1. Base64 corrupto
                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO corrupto = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(10)
                                .actaFirmadaBase64("@@@NO-ES-BASE64@@@")
                                .build();
                assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.confirmarRecepcionDirector(300, corrupto));

                // 2. Base64 válido pero texto plano (sin magic bytes PDF/PNG/JPEG)
                String textoPlanoB64 = java.util.Base64.getEncoder()
                                .encodeToString("esto no es un pdf ni imagen"
                                                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO textoPlano = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(10)
                                .actaFirmadaBase64(textoPlanoB64)
                                .build();
                assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.confirmarRecepcionDirector(300, textoPlano));

                // 3. Payload PDF > 15 MB
                byte[] gigante = new byte[(15 * 1024 * 1024) + 10];
                gigante[0] = '%';
                gigante[1] = 'P';
                gigante[2] = 'D';
                gigante[3] = 'F';
                gigante[4] = '-';
                String giganteB64 = java.util.Base64.getEncoder().encodeToString(gigante);
                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO exceso = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(10)
                                .actaFirmadaBase64(giganteB64)
                                .build();
                assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.confirmarRecepcionDirector(300, exceso));
        }

        @Test
        void testConfirmarRecepcionDirector_DirectorAjenoOSecretaria_Rechaza403() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(1);
                ue.setNombreColegio("Colegio Prueba");
                ue.setUsuarioDirectorTitularActual(10);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(301);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(3);

                when(solicitudDotacionRepository.findById(301)).thenReturn(Optional.of(sol));
                when(usuarioRepository.findById(10))
                                .thenReturn(Optional.of(crearUsuarioDirector(10, "Titular", "UE1")));
                when(usuarioRepository.findById(99)).thenReturn(Optional.of(crearUsuarioDirector(99, "Ajeno", "UE2")));
                when(usuarioRepository.findById(5)).thenReturn(Optional.of(crearUsuarioConRol(5, 5)));

                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO dirAjeno = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(99)
                                .actaFirmadaBase64("JVBERi0xLjQK")
                                .build();
                assertThrows(SecurityException.class,
                                () -> solicitudDotacionService.confirmarRecepcionDirector(301, dirAjeno));

                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO secretaria = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(5)
                                .actaFirmadaBase64("JVBERi0xLjQK")
                                .build();
                assertThrows(SecurityException.class,
                                () -> solicitudDotacionService.confirmarRecepcionDirector(301, secretaria));
        }

        @Test
        void testValidarActaUbm_RolNoUbm_Rechaza403() {
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(crearUsuarioDirector(4, "Dir", "NoUbm")));
                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(4)
                                .decision("APROBAR")
                                .build();
                assertThrows(SecurityException.class, () -> solicitudDotacionService.validarActaUbm(100, dto));
        }

        @Test
        void testAntiIdorLecturasYDescargas_DirectorAjenoBloqueado403() {
                UnidadEducativa uePropia = new UnidadEducativa();
                uePropia.setIdUe(1);
                UnidadEducativa ueAjena = new UnidadEducativa();
                ueAjena.setIdUe(2);
                ueAjena.setUsuarioDirectorTitularActual(20);

                Usuario dirUe1 = crearUsuarioDirector(10, "Director", "UE1");
                dirUe1.setUnidadEducativa(uePropia);

                SolicitudDotacion dotUe2 = new SolicitudDotacion();
                dotUe2.setIdSolicitudDotacion(400);
                dotUe2.setUnidadEducativa(ueAjena);
                dotUe2.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK");

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dirUe1));
                when(unidadEducativaRepository.findById(2)).thenReturn(Optional.of(ueAjena));
                when(solicitudDotacionRepository.findById(400)).thenReturn(Optional.of(dotUe2));

                assertThrows(SecurityException.class, () -> solicitudDotacionService.listarPorUnidadEducativa(2, 10));
                assertThrows(SecurityException.class, () -> solicitudDotacionService.obtenerActaFirmada(400, 10));
                assertThrows(SecurityException.class, () -> solicitudDotacionService.generarPdfActaDotacion(400, 10));
                assertThrows(SecurityException.class, () -> solicitudDotacionService.listarPorEstado(1, 10));
                assertThrows(SecurityException.class,
                                () -> solicitudDotacionService.listarConFiltros(null, null, null, null, null, null,
                                                null, 10));
        }

        @Test
        void testRelevoObservadoRechazado_BloqueaConfirmacionRecepcionDotacion() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(8);
                ue.setNombreColegio("Colegio Relevo Observado");
                ue.setUsuarioDirectorTitularActual(10);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(401);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(3);

                when(solicitudDotacionRepository.findById(401)).thenReturn(Optional.of(sol));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(crearUsuarioDirector(10, "Dir", "Obs")));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                8, List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO")))
                                .thenReturn(true);

                bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO dto = bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO
                                .builder()
                                .usuarioDirector(10)
                                .actaFirmadaBase64("JVBERi0xLjQK")
                                .build();

                assertThrows(IllegalStateException.class,
                                () -> solicitudDotacionService.confirmarRecepcionDirector(401, dto));
        }

        // =========================================================================
        // TESTS CORRELATIVO ANUAL 5 DÍGITOS (99.999) Y CONTRAFIRMA PDF OBLIGATORIA UBM
        // =========================================================================

        @Test
        void testGenerarNumeroActaDotacionAnual_IniciaEn00001YSecuencialEnMismoAnio() {
                when(solicitudDotacionRepository.findByNumeroActaAsignacionStartingWith("ACTA-DOT-2026-"))
                                .thenReturn(List.of());
                when(solicitudDotacionRepository.existsByNumeroActaAsignacion("ACTA-DOT-2026-00001"))
                                .thenReturn(false);

                String primero = solicitudDotacionService.generarNumeroActaDotacionAnual(2026);
                assertEquals("ACTA-DOT-2026-00001", primero,
                                "El primer correlativo del año debe iniciar en 00001 con 5 dígitos");

                SolicitudDotacion d1 = new SolicitudDotacion();
                d1.setNumeroActaAsignacion("ACTA-DOT-2026-00003");
                SolicitudDotacion d2 = new SolicitudDotacion();
                d2.setNumeroActaAsignacion("ACTA-DOT-2026-00014");
                SolicitudDotacion d3 = new SolicitudDotacion();
                d3.setNumeroActaAsignacion("ACTA-DOT-2026-00009");

                when(solicitudDotacionRepository.findByNumeroActaAsignacionStartingWith("ACTA-DOT-2026-"))
                                .thenReturn(List.of(d1, d2, d3));
                when(solicitudDotacionRepository.existsByNumeroActaAsignacion("ACTA-DOT-2026-00015"))
                                .thenReturn(false);

                String siguiente = solicitudDotacionService.generarNumeroActaDotacionAnual(2026);
                assertEquals("ACTA-DOT-2026-00015", siguiente,
                                "Debe tomar el máximo correlativo existente del mismo año e incrementar +1 en 5 dígitos");
        }

        @Test
        void testGenerarNumeroActaDotacionAnual_ReiniciaAutomaticamenteEnNuevoAnio() {
                SolicitudDotacion d2026 = new SolicitudDotacion();
                d2026.setNumeroActaAsignacion("ACTA-DOT-2026-00450");

                when(solicitudDotacionRepository.findByNumeroActaAsignacionStartingWith("ACTA-DOT-2026-"))
                                .thenReturn(List.of(d2026));
                when(solicitudDotacionRepository.existsByNumeroActaAsignacion("ACTA-DOT-2026-00451"))
                                .thenReturn(false);
                when(solicitudDotacionRepository.findByNumeroActaAsignacionStartingWith("ACTA-DOT-2027-"))
                                .thenReturn(List.of());
                when(solicitudDotacionRepository.existsByNumeroActaAsignacion("ACTA-DOT-2027-00001"))
                                .thenReturn(false);

                assertEquals("ACTA-DOT-2026-00451", solicitudDotacionService.generarNumeroActaDotacionAnual(2026));
                String primero2027 = solicitudDotacionService.generarNumeroActaDotacionAnual(2027);
                assertEquals("ACTA-DOT-2027-00001", primero2027,
                                "Al cambiar de año (2027), el correlativo debe reiniciarse automáticamente en 00001");
        }

        @Test
        void testValidarActaUbm_AprobarSinPdfContrafirmado_RechazaConIllegalArgumentException() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Contrafirma");
                ue.setUsuarioDirectorTitularActual(4);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(501);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(501)).thenReturn(Optional.of(sol));

                DotacionValidarActaDTO dtoSinPdf = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Intento aprobar sin PDF contrafirmado")
                                .actaContrafirmadaBase64("   ")
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.validarActaUbm(501, dtoSinPdf));
                assertTrue(ex.getMessage().contains("ambas firmas"),
                                "Debe exigir PDF contrafirmado con ambas firmas: " + ex.getMessage());
        }

        @Test
        void testValidarActaUbm_AprobarConArchivoNoPdf_RechazaConIllegalArgumentException() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Contrafirma");
                ue.setUsuarioDirectorTitularActual(4);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(502);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(502)).thenReturn(Optional.of(sol));

                String falsoPdf = "data:application/pdf;base64,"
                                + java.util.Base64.getEncoder().encodeToString("MZ_NOT_A_PDF_EXECUTABLE"
                                                .getBytes(java.nio.charset.StandardCharsets.UTF_8));

                DotacionValidarActaDTO dtoFalso = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .actaContrafirmadaBase64(falsoPdf)
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.validarActaUbm(502, dtoFalso));
                assertTrue(ex.getMessage().contains("PDF"),
                                "Debe rechazar archivos sin firma mágica %PDF-: " + ex.getMessage());
        }

        @Test
        void testValidarActaUbm_AprobarConPdfMayorA15Mb_RechazaConIllegalArgumentException() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(10);
                ue.setNombreColegio("U.E. Contrafirma");
                ue.setUsuarioDirectorTitularActual(4);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(503);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQK");

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(503)).thenReturn(Optional.of(sol));

                byte[] oversized = new byte[15 * 1024 * 1024 + 10];
                oversized[0] = '%';
                oversized[1] = 'P';
                oversized[2] = 'D';
                oversized[3] = 'F';
                oversized[4] = '-';
                String pdfGigante = java.util.Base64.getEncoder().encodeToString(oversized);

                DotacionValidarActaDTO dtoGigante = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .actaContrafirmadaBase64(pdfGigante)
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> solicitudDotacionService.validarActaUbm(503, dtoGigante));
                assertTrue(ex.getMessage().contains("15 MB"),
                                "Debe rechazar PDFs mayores a 15 MB: " + ex.getMessage());
        }

        @Test
        void testValidarActaUbm_AprobarConPdfContrafirmadoValido_SobrescribeActaYConsolidaEstado7() {
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(15);
                ue.setNombreColegio("U.E. Contrafirma Final");
                ue.setUsuarioDirectorTitularActual(33);

                Usuario dirTitular = crearUsuarioDirector(33, "Carlos", "Mendoza");
                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(40);
                amb.setNombreAmbiente("Aula 201");

                String actaSoloDirector = "data:application/pdf;base64,"
                                + java.util.Base64.getEncoder().encodeToString("%PDF-1.4\n%SOLO_DIRECTOR"
                                                .getBytes(java.nio.charset.StandardCharsets.UTF_8));
                byte[] bytesContrafirmado = "%PDF-1.4\n%AMBAS_FIRMAS_DIRECTOR_Y_UBM\n%%EOF"
                                .getBytes(java.nio.charset.StandardCharsets.UTF_8);
                String actaContrafirmada = "data:application/pdf;base64,"
                                + java.util.Base64.getEncoder().encodeToString(bytesContrafirmado);

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(504);
                sol.setUnidadEducativa(ue);
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64(actaSoloDirector);
                sol.setIdAmbienteDestino(40);
                sol.setNumeroActaAsignacion("ACTA-DOT-2026-00015");

                ActivoFijo af = new ActivoFijo();
                af.setIdActivo(801);
                af.setCodigoPatrimonial("100000000000801");
                af.setAmbiente(amb);
                af.setEstadoLegal(2);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(504)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(40)).thenReturn(Optional.of(amb));
                when(usuarioRepository.findById(33)).thenReturn(Optional.of(dirTitular));
                when(activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(504)).thenReturn(List.of(af));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));

                DotacionValidarActaDTO dto = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Contrafirmado por UBM")
                                .actaContrafirmadaBase64(actaContrafirmada)
                                .build();

                SolicitudDotacionDTO res = solicitudDotacionService.validarActaUbm(504, dto);

                assertEquals(7, res.getEstadoFlujo(), "Debe consolidar en estado 7");
                assertEquals(actaContrafirmada, sol.getActaFirmadaBase64(),
                                "Debe sobrescribir el acta almacenada con el PDF contrafirmado (ambas firmas)");
                assertEquals(1, af.getEstadoLegal(), "El activo debe quedar en estadoLegal=1");

                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento> captor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento.class);
                verify(historialMovimientoRepository).save(captor.capture());
                org.junit.jupiter.api.Assertions.assertArrayEquals(bytesContrafirmado,
                                captor.getValue().getDocumentoRespaldoSellado(),
                                "El respaldo sellado en historial debe ser exactamente el PDF contrafirmado");
                assertTrue(Boolean.TRUE.equals(captor.getValue().getEstaSellado()));
        }

        @Test
        void testDotacionTurnoTardeEnAulaCompartida_ConservaCustodioDirectorTardeEnDespachoYConsolidacion() {
                // Edificio compartido cuya ue_responsable es Turno Mañana (Director ID 4)
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(50);

                UnidadEducativa ueManana = new UnidadEducativa();
                ueManana.setIdUe(501);
                ueManana.setNombreColegio("U.E. Bolívar Mañana");
                ueManana.setUsuarioDirectorTitularActual(4);
                ueManana.setSieInfraestructura(sie);
                sie.setUeResponsable(ueManana);

                // U.E. solicitante es Turno Tarde (Director ID 15)
                UnidadEducativa ueTarde = new UnidadEducativa();
                ueTarde.setIdUe(502);
                ueTarde.setNombreColegio("U.E. Bolívar Tarde");
                ueTarde.setUsuarioDirectorTitularActual(15);
                ueTarde.setSieInfraestructura(sie);

                Usuario dirTarde = crearUsuarioDirector(15, "Laura", "Quispe");

                // Aula 101 compartida (tipoUso = 2, unidadEducativa = null)
                Ambiente aulaCompartida = new Ambiente();
                aulaCompartida.setIdAmbiente(101);
                aulaCompartida.setNombreAmbiente("Aula 101 - Multiuso");
                aulaCompartida.setTipoUso(2);
                aulaCompartida.setSieInfraestructura(sie);
                aulaCompartida.setUnidadEducativa(null);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(9);
                cat.setCodigoClasificador("43120");
                cat.setNombreBien("Proyector Multimedia");

                SolicitudDotacion sol = new SolicitudDotacion();
                sol.setIdSolicitudDotacion(601);
                sol.setUnidadEducativa(ueTarde);
                sol.setUsuarioDirector(15);
                sol.setCantidad(1);
                sol.setEstadoFlujo(2); // Derivado a UBM

                DotacionAprobarRegistrarDTO dtoDespacho = DotacionAprobarRegistrarDTO.builder()
                                .usuarioUbm(1)
                                .idCatalogo(9)
                                .idAmbienteDestino(101)
                                .cantidad(1)
                                .observaciones("Dotación solicitada por Turno Tarde para Aula 101 compartida")
                                .build();

                List<ActivoFijo> creados = new java.util.ArrayList<>();
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(crearUsuarioConRol(1, 1)));
                when(solicitudDotacionRepository.findById(601)).thenReturn(Optional.of(sol));
                when(ambienteRepository.findById(101)).thenReturn(Optional.of(aulaCompartida));
                when(catalogoBienRepository.findById(9)).thenReturn(Optional.of(cat));
                when(usuarioRepository.findById(15)).thenReturn(Optional.of(dirTarde));
                when(activoFijoRepository.count()).thenReturn(900L);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> {
                        ActivoFijo a = i.getArgument(0);
                        if (a.getIdActivo() == null) {
                                a.setIdActivo(9001);
                                creados.add(a);
                        }
                        return a;
                });
                when(solicitudDotacionRepository.save(any(SolicitudDotacion.class))).thenAnswer(i -> i.getArgument(0));
                when(activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(601))
                                .thenReturn(1L);

                // Paso 1: Despacho UBM
                SolicitudDotacionDTO resDespacho = solicitudDotacionService.aprobarYRegistrarDotacion(601, dtoDespacho);
                assertNotNull(resDespacho);
                assertEquals(15, resDespacho.getUsuarioDirector(),
                                "El director de la dotación debe seguir siendo el Director de Turno Tarde (15)");
                assertEquals(1, creados.size());
                assertEquals(15, creados.get(0).getUsuarioCustodio(),
                                "En el despacho, el custodio debe ser Director Tarde (15) y NO Director Mañana (4)");

                // Paso 2: Consolidación final UBM con contrafirma
                sol.setEstadoFlujo(5);
                sol.setActaFirmadaBase64("data:application/pdf;base64,JVBERi0xLjQKJcTl8uXr");
                String actaContrafirmada = "data:application/pdf;base64,"
                                + java.util.Base64.getEncoder().encodeToString("%PDF-1.4\n%%EOF".getBytes());
                when(activoFijoRepository.findBySolicitudDotacion_IdSolicitudDotacion(601)).thenReturn(creados);

                DotacionValidarActaDTO dtoValidar = DotacionValidarActaDTO.builder()
                                .usuarioUbm(1)
                                .decision("APROBAR")
                                .motivo("Acta contrafirmada conforme")
                                .actaContrafirmadaBase64(actaContrafirmada)
                                .build();

                SolicitudDotacionDTO resFinal = solicitudDotacionService.validarActaUbm(601, dtoValidar);
                assertEquals(7, resFinal.getEstadoFlujo());
                assertEquals(1, creados.get(0).getEstadoLegal());
                assertEquals(15, creados.get(0).getUsuarioCustodio(),
                                "Tras validarActaUbm, el custodio consolidado debe seguir siendo Director Tarde (15), coincidiendo con el firmante del PDF");
                verify(historialMovimientoRepository).save(org.mockito.ArgumentMatchers.argThat(m ->
                                Integer.valueOf(1).equals(m.getTipoMovimiento())
                                                && Integer.valueOf(15).equals(m.getUsuarioReceptor())));
        }
}
