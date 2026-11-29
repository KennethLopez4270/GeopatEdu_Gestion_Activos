package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogacionDetalleDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DetalleIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.DetalleActivoIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.DetalleActivoIncorporacionRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudIncorporacionRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncorporacionServiceTest {

        private static final byte[] PDF_VALIDO = "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF"
                        .getBytes(StandardCharsets.US_ASCII);

        @Mock
        private SolicitudIncorporacionRepository solicitudIncorporacionRepository;

        @Mock
        private DetalleActivoIncorporacionRepository detalleActivoIncorporacionRepository;

        @Mock
        private UnidadEducativaRepository unidadEducativaRepository;

        @Mock
        private AmbienteRepository ambienteRepository;

        @Mock
        private CatalogoBienRepository catalogoBienRepository;

        @Mock
        private ActivoFijoRepository activoFijoRepository;

        @Mock
        private NotificacionService notificacionService;

        @Mock
        private BitacoraAuditoriaService bitacoraAuditoriaService;

        @Mock
        private UsuarioRepository usuarioRepository;

        @Mock
        private RelevoCustodiaRepository relevoCustodiaRepository;

        @Mock
        private ResolutorCustodioService resolutorCustodioService;

        @Mock
        private HistorialMovimientoRepository historialMovimientoRepository;

        @InjectMocks
        private IncorporacionServiceImpl incorporacionService;

        private UnidadEducativa crearUe(int idUe, int idDirectorTitular) {
                SieInfraestructura sie = new SieInfraestructura();
                sie.setIdSieInfraestructura(1);
                sie.setNombreEdificio("Edificio Central");
                UnidadEducativa ue = new UnidadEducativa();
                ue.setIdUe(idUe);
                ue.setNombreColegio("Colegio Bolivar");
                ue.setCodigoSieAcademico("80730001");
                ue.setMarcaBaja(false);
                ue.setUsuarioDirectorTitularActual(idDirectorTitular);
                ue.setSieInfraestructura(sie);
                return ue;
        }

        private Usuario crearUsuario(int id, int rol, UnidadEducativa ue) {
                Usuario u = new Usuario();
                u.setIdUsuario(id);
                u.setRol(rol);
                u.setNombres("Usuario");
                u.setApellidos("#" + id);
                u.setMarcaBaja(false);
                u.setUnidadEducativa(ue);
                return u;
        }

        private Ambiente crearAmbiente(int idAmb, UnidadEducativa ue, int tipoUso) {
                Ambiente amb = new Ambiente();
                amb.setIdAmbiente(idAmb);
                amb.setNombreAmbiente("Aula " + idAmb);
                amb.setTipoUso(tipoUso);
                amb.setMarcaBaja(false);
                amb.setSieInfraestructura(ue.getSieInfraestructura());
                amb.setUnidadEducativa(tipoUso == 1 ? ue : null);
                return amb;
        }

        @Test
        void testCrearSolicitudIncorporacion_Success() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(1, ue, 1);

                DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                                .idAmbiente(1)
                                .nombreBien("Mesa de Madera")
                                .estadoFisico(1)
                                .descripcionCaracteristicas("Mesa rústica")
                                .costoAdquisicion(BigDecimal.valueOf(500))
                                .fotoEvidencia(new byte[] { 1, 2, 3 })
                                .build();

                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1)
                                .usuarioDirector(10)
                                .origenIncorporacion(2)
                                .documentoActa(PDF_VALIDO)
                                .detalles(List.of(det))
                                .build();

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(ambienteRepository.findById(1)).thenReturn(Optional.of(amb));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> {
                        SolicitudIncorporacion s = i.getArgument(0);
                        s.setIdSolicitudInc(5);
                        return s;
                });
                when(detalleActivoIncorporacionRepository.save(any(DetalleActivoIncorporacion.class))).thenAnswer(i -> {
                        DetalleActivoIncorporacion d = i.getArgument(0);
                        d.setIdDetalleInc(50);
                        return d;
                });

                SolicitudIncorporacionDTO res = incorporacionService.crearSolicitudIncorporacion(dto);

                assertNotNull(res);
                assertEquals(5, res.getIdSolicitudInc());
                assertEquals(1, res.getEstadoTramite()); // 1 = Pendiente UBM
                assertEquals(1, res.getDetalles().size());
                verify(solicitudIncorporacionRepository).save(any(SolicitudIncorporacion.class));
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testCrearSolicitudIncorporacion_MissingActa_ThrowsException() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario dir = crearUsuario(10, 4, ue);
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));

                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1)
                                .usuarioDirector(10)
                                .documentoActa(null)
                                .build();

                assertThrows(IllegalArgumentException.class,
                                () -> incorporacionService.crearSolicitudIncorporacion(dto));
        }

        @Test
        void testCrearSolicitudIncorporacion_EmptyDetalles_ThrowsException() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario dir = crearUsuario(10, 4, ue);
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));

                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1)
                                .usuarioDirector(10)
                                .documentoActa(PDF_VALIDO)
                                .detalles(List.of())
                                .build();

                assertThrows(IllegalArgumentException.class,
                                () -> incorporacionService.crearSolicitudIncorporacion(dto));
        }

        @Test
        void testEvaluarSolicitudUbm_Observado() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(10, 4, ue);

                SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
                solicitud.setIdSolicitudInc(1);
                solicitud.setUnidadEducativa(ue);
                solicitud.setUsuarioDirector(10);
                solicitud.setEstadoTramite(1);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(1)).thenReturn(Optional.of(solicitud));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1)
                                .aprobado(false)
                                .observacion("Falta firma en acta notariada")
                                .build();

                SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(1, evaluacion);

                assertNotNull(res);
                assertEquals(3, res.getEstadoTramite()); // 3 = Observado
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
        }

        @Test
        void testEvaluarSolicitudUbm_Aprobado() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(2, ue, 1);

                SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
                solicitud.setIdSolicitudInc(1);
                solicitud.setUnidadEducativa(ue);
                solicitud.setUsuarioDirector(10);
                solicitud.setOrigenIncorporacion(2);
                solicitud.setDocumentoActa(PDF_VALIDO);
                solicitud.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(50);
                det.setAmbiente(amb);
                det.setEstadoFisico(1);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(8);
                cat.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(1)).thenReturn(Optional.of(solicitud));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(1))
                                .thenReturn(List.of(det));
                when(catalogoBienRepository.findById(8)).thenReturn(Optional.of(cat));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                                .idDetalleInc(50)
                                .idCatalogo(8)
                                .build();

                EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1)
                                .aprobado(true)
                                .observacion("Todo conforme")
                                .catalogaciones(List.of(catDto))
                                .build();

                SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(1, evaluacion);

                assertNotNull(res);
                assertEquals(2, res.getEstadoTramite()); // 2 = Procesado
                verify(activoFijoRepository).save(any(ActivoFijo.class));
                verify(bitacoraAuditoriaService).registrarEvento(any(BitacoraCreateDTO.class));
                verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
        }

        @Test
        void testRegistrarSolicitudIncorporacion_DirectorSalienteBloqueado() {
                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1)
                                .usuarioDirector(4)
                                .observacion("Donación")
                                .detalles(List.of(DetalleIncorporacionCreateDTO.builder().idAmbiente(1)
                                                .nombreBien("Silla").build()))
                                .build();

                when(relevoCustodiaRepository
                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                eq(1), eq(4), any()))
                                .thenReturn(true);

                IllegalStateException ex = assertThrows(IllegalStateException.class,
                                () -> incorporacionService.crearSolicitudIncorporacion(dto));

                assertTrue(ex.getMessage().contains(
                                "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada."));
        }

        @Test
        void testAprobarIncorporacion_AmbienteCompartido_AsignaCustodioDirectorResponsable() {
                UnidadEducativa ue = crearUe(1, 4);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(4, 4, ue);
                Ambiente ambCompartido = crearAmbiente(5, ue, 2);

                SolicitudIncorporacion sol = new SolicitudIncorporacion();
                sol.setIdSolicitudInc(10);
                sol.setUnidadEducativa(ue);
                sol.setUsuarioDirector(4);
                sol.setOrigenIncorporacion(2);
                sol.setDocumentoActa(PDF_VALIDO);
                sol.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(100);
                det.setSolicitudIncorporacion(sol);
                det.setAmbiente(ambCompartido);
                det.setNombreBien("Proyector Multimedia");
                det.setEstadoFisico(1);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(50);
                cat.setCodigoClasificador("43120");
                cat.setMarcaBaja(false);

                CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                                .idDetalleInc(100)
                                .idCatalogo(50)
                                .build();

                EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                                .aprobado(true)
                                .usuarioEvaluadorUbm(1)
                                .observacion("Incorporación aprobada en aula compartida")
                                .catalogaciones(List.of(catDto))
                                .build();

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(4)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(10)).thenReturn(Optional.of(sol));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(10))
                                .thenReturn(List.of(det));
                when(catalogoBienRepository.findById(50)).thenReturn(Optional.of(cat));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(10, evaluacion);

                assertNotNull(res);
                // Custodio fiel al Director Titular de la U.E. solicitante (4), incluso en aula
                // compartida
                verify(activoFijoRepository).save(argThat(a -> Integer.valueOf(4).equals(a.getUsuarioCustodio()) &&
                                a.getAmbiente().equals(ambCompartido)));
        }

        @Test
        void testCrearSolicitudIncorporacion_ConIdCatalogo_AsignaCatalogoBienYExponeEnDTO() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(1, ue, 1);

                DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                                .idAmbiente(1)
                                .idCatalogo(17)
                                .nombreBien("Laptop Donada")
                                .estadoFisico(1)
                                .descripcionCaracteristicas("Lenovo ThinkPad 16GB RAM")
                                .costoAdquisicion(BigDecimal.valueOf(4500))
                                .fotoEvidencia(new byte[] { 1, 2, 3 })
                                .build();

                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1)
                                .usuarioDirector(10)
                                .origenIncorporacion(2)
                                .documentoActa(PDF_VALIDO)
                                .detalles(List.of(det))
                                .build();

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(17);
                cat.setCodigoClasificador("48111");
                cat.setNombreBien("Computadora Portátil (Laptop)");
                cat.setMarcaBaja(false);

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(ambienteRepository.findById(1)).thenReturn(Optional.of(amb));
                when(catalogoBienRepository.findById(17)).thenReturn(Optional.of(cat));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> {
                        SolicitudIncorporacion s = i.getArgument(0);
                        s.setIdSolicitudInc(6);
                        return s;
                });
                when(detalleActivoIncorporacionRepository.save(any(DetalleActivoIncorporacion.class))).thenAnswer(i -> {
                        DetalleActivoIncorporacion d = i.getArgument(0);
                        d.setIdDetalleInc(60);
                        return d;
                });

                SolicitudIncorporacionDTO res = incorporacionService.crearSolicitudIncorporacion(dto);

                assertNotNull(res);
                assertEquals(1, res.getDetalles().size());
                assertEquals(17, res.getDetalles().get(0).getIdCatalogo());
                assertEquals("48111", res.getDetalles().get(0).getCodigoClasificador());
                assertEquals("Computadora Portátil (Laptop)", res.getDetalles().get(0).getNombreBienCatalogo());
                assertEquals("Laptop Donada", res.getDetalles().get(0).getNombreBien());

                verify(detalleActivoIncorporacionRepository).save(argThat(d -> d.getCatalogoBien() != null
                                && Integer.valueOf(17).equals(d.getCatalogoBien().getIdCatalogo())));
        }

        @Test
        void testCrearSolicitudIncorporacion_SinIdCatalogo_PermiteNull() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(1, ue, 1);

                DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                                .idAmbiente(1)
                                .idCatalogo(null)
                                .nombreBien("Bien sin homologar")
                                .estadoFisico(1)
                                .descripcionCaracteristicas("Declaración libre")
                                .costoAdquisicion(BigDecimal.valueOf(100))
                                .fotoEvidencia(new byte[] { 1 })
                                .build();

                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1)
                                .usuarioDirector(10)
                                .origenIncorporacion(2)
                                .documentoActa(PDF_VALIDO)
                                .detalles(List.of(det))
                                .build();

                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
                when(ambienteRepository.findById(1)).thenReturn(Optional.of(amb));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> {
                        SolicitudIncorporacion s = i.getArgument(0);
                        s.setIdSolicitudInc(7);
                        return s;
                });
                when(detalleActivoIncorporacionRepository.save(any(DetalleActivoIncorporacion.class))).thenAnswer(i -> {
                        DetalleActivoIncorporacion d = i.getArgument(0);
                        d.setIdDetalleInc(70);
                        return d;
                });

                SolicitudIncorporacionDTO res = incorporacionService.crearSolicitudIncorporacion(dto);

                assertNotNull(res);
                assertNull(res.getDetalles().get(0).getIdCatalogo());
                verify(detalleActivoIncorporacionRepository).save(argThat(d -> d.getCatalogoBien() == null));
        }

        @Test
        void testEvaluarSolicitudUbm_FaltaIdCatalogoAlAprobar_LanzaExcepcion() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(10, 4, ue);

                SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
                solicitud.setIdSolicitudInc(2);
                solicitud.setUnidadEducativa(ue);
                solicitud.setUsuarioDirector(10);
                solicitud.setOrigenIncorporacion(2);
                solicitud.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(80);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(2)).thenReturn(Optional.of(solicitud));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(2))
                                .thenReturn(List.of(det));

                CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                                .idDetalleInc(80)
                                .idCatalogo(null)
                                .build();

                EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1)
                                .aprobado(true)
                                .catalogaciones(List.of(catDto))
                                .build();

                IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                                () -> incorporacionService.evaluarSolicitudUbm(2, evaluacion));

                assertTrue(ex.getMessage().contains(
                                "Todos los bienes del lote deben tener un catálogo válido asignado para ser aprobados"));
        }

        @Test
        void testEvaluarSolicitudUbm_PreservaIdCatalogoElegido() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(1, ue, 1);

                SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
                solicitud.setIdSolicitudInc(3);
                solicitud.setUnidadEducativa(ue);
                solicitud.setUsuarioDirector(10);
                solicitud.setOrigenIncorporacion(2);
                solicitud.setDocumentoActa(PDF_VALIDO);
                solicitud.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(90);
                det.setAmbiente(amb);
                det.setNombreBien("Computadora Portátil");
                det.setEstadoFisico(1);

                CatalogoBien catLaptop = new CatalogoBien();
                catLaptop.setIdCatalogo(17);
                catLaptop.setCodigoClasificador("48111");
                catLaptop.setNombreBien("Computadora Portátil (Laptop)");
                catLaptop.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(3)).thenReturn(Optional.of(solicitud));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(3))
                                .thenReturn(List.of(det));
                when(catalogoBienRepository.findById(17)).thenReturn(Optional.of(catLaptop));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                                .idDetalleInc(90)
                                .idCatalogo(17)
                                .codigoPatrimonial("100000000000099")
                                .build();

                EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1)
                                .aprobado(true)
                                .observacion("Laptop homologada y aprobada")
                                .catalogaciones(List.of(catDto))
                                .build();

                SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(3, evaluacion);

                assertNotNull(res);
                verify(activoFijoRepository).save(argThat(a -> a.getCatalogoBien() != null &&
                                Integer.valueOf(17).equals(a.getCatalogoBien().getIdCatalogo()) &&
                                "100000000000099".equals(a.getCodigoPatrimonial())));
        }

        @Test
        void testEvaluarSolicitudUbmAprobada_RegistraAsignacionInicialEnHistorialMovimientos() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(7, ue, 1);
                amb.setNombreAmbiente("Laboratorio de Computación");

                SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
                solicitud.setIdSolicitudInc(44);
                solicitud.setUnidadEducativa(ue);
                solicitud.setUsuarioDirector(10);
                solicitud.setOrigenIncorporacion(2);
                solicitud.setDocumentoActa(PDF_VALIDO);
                solicitud.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(91);
                det.setAmbiente(amb);
                det.setNombreBien("Proyector Multimedia");
                det.setEstadoFisico(1);

                CatalogoBien catProyector = new CatalogoBien();
                catProyector.setIdCatalogo(22);
                catProyector.setCodigoClasificador("48220");
                catProyector.setNombreBien("Proyector Multimedia");
                catProyector.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(44)).thenReturn(Optional.of(solicitud));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(44))
                                .thenReturn(List.of(det));
                when(catalogoBienRepository.findById(22)).thenReturn(Optional.of(catProyector));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                                .idDetalleInc(91)
                                .idCatalogo(22)
                                .codigoPatrimonial("100000000000441")
                                .build();

                EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1)
                                .aprobado(true)
                                .observacion("Donación aprobada e incorporada")
                                .catalogaciones(List.of(catDto))
                                .build();

                incorporacionService.evaluarSolicitudUbm(44, evaluacion);

                org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento> captor = org.mockito.ArgumentCaptor
                                .forClass(bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento.class);
                verify(historialMovimientoRepository).save(captor.capture());

                bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento mov = captor.getValue();
                assertEquals(1, mov.getTipoMovimiento());
                assertEquals(4, mov.getEstadoMovimiento());
                assertEquals(10, mov.getUsuarioEmisor());
                assertEquals(10, mov.getUsuarioReceptor());
                assertEquals(1, mov.getUsuarioAutorizador());
                assertEquals(amb, mov.getAmbienteDestino());
                assertTrue(Boolean.TRUE.equals(mov.getEstaSellado()));
                assertNotNull(mov.getDocumentoRespaldoSellado());
                assertTrue(mov.getNroResolucionRespaldo().startsWith("ACTA-INC-")
                                && mov.getNroResolucionRespaldo().matches("^ACTA-INC-\\d{4}-\\d{5}$"));
                assertNotNull(mov.getFechaHoraMovimiento());
                assertNotNull(mov.getFechaAutorizacion());
                assertNotNull(mov.getCodigoVerificacionUuid());
                assertTrue(mov.getObservaciones().contains("Donación"));
                assertTrue(mov.getObservaciones().contains("#44"));
        }

        @Test
        void testEvaluarSolicitudUbm_BloqueaDobleAprobacionYRechazoPostDictamen() {
                Usuario ubm = crearUsuario(1, 1, null);
                SolicitudIncorporacion yaAprobada = new SolicitudIncorporacion();
                yaAprobada.setIdSolicitudInc(77);
                yaAprobada.setEstadoTramite(2); // Ya aprobada

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(solicitudIncorporacionRepository.findById(77)).thenReturn(Optional.of(yaAprobada));

                EvaluacionIncorporacionDTO evalAprobar = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1).aprobado(true).observacion("Intento doble").build();
                EvaluacionIncorporacionDTO evalRechazar = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1).aprobado(false).observacion("Intento revertir").build();

                assertThrows(IllegalStateException.class,
                                () -> incorporacionService.evaluarSolicitudUbm(77, evalAprobar));
                assertThrows(IllegalStateException.class,
                                () -> incorporacionService.evaluarSolicitudUbm(77, evalRechazar));
        }

        @Test
        void testAprobarIncorporacion_RegistradaPorSecretaria_AsignaCustodioDirectorTitularYNotificaAmbos() {
                UnidadEducativa ue = crearUe(1, 40);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dirTitular = crearUsuario(40, 4, ue);
                Ambiente amb = crearAmbiente(5, ue, 1);

                SolicitudIncorporacion sol = new SolicitudIncorporacion();
                sol.setIdSolicitudInc(55);
                sol.setUnidadEducativa(ue);
                sol.setUsuarioDirector(55); // Registrada por Secretaría (Rol 5)
                sol.setOrigenIncorporacion(3); // Recursos Propios
                sol.setDocumentoActa(PDF_VALIDO);
                sol.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(501);
                det.setAmbiente(amb);
                det.setNombreBien("Impresora Láser");
                det.setEstadoFisico(1);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(30);
                cat.setNombreBien("Impresora");
                cat.setMarcaBaja(false);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(40)).thenReturn(Optional.of(dirTitular));
                when(solicitudIncorporacionRepository.findById(55)).thenReturn(Optional.of(sol));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(55))
                                .thenReturn(List.of(det));
                when(catalogoBienRepository.findById(30)).thenReturn(Optional.of(cat));
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                EvaluacionIncorporacionDTO eval = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1)
                                .aprobado(true)
                                .observacion("Aprobada compra con recursos propios")
                                .catalogaciones(List.of(CatalogacionDetalleDTO.builder().idDetalleInc(501)
                                                .idCatalogo(30).build()))
                                .build();

                incorporacionService.evaluarSolicitudUbm(55, eval);

                // Custodio asignado es Director Titular (40), NUNCA Secretaría (55)
                verify(activoFijoRepository).save(argThat(a -> Integer.valueOf(40).equals(a.getUsuarioCustodio())));

                // Notifica tanto a Secretaría (55) como al Director Titular (40)
                org.mockito.ArgumentCaptor<NotificacionCreateDTO> notifCaptor = org.mockito.ArgumentCaptor
                                .forClass(NotificacionCreateDTO.class);
                verify(notificacionService, org.mockito.Mockito.times(2)).crearNotificacion(notifCaptor.capture());
                List<Integer> destinos = notifCaptor.getAllValues().stream()
                                .map(NotificacionCreateDTO::getUsuarioDestino).toList();
                assertTrue(destinos.contains(55) && destinos.contains(40));

                // Bitácora legible con acción APROBACION_INCORPORACION y tabla
                // solicitudes_incorporacion
                org.mockito.ArgumentCaptor<BitacoraCreateDTO> logCaptor = org.mockito.ArgumentCaptor
                                .forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService).registrarEvento(logCaptor.capture());
                assertEquals("APROBACION_INCORPORACION", logCaptor.getValue().getAccionRealizada());
                assertEquals("solicitudes_incorporacion", logCaptor.getValue().getTablaAfectada());
                assertEquals(55, logCaptor.getValue().getIdRegistroAfectado());
                assertTrue(logCaptor.getValue().getDetalleCambio().contains("Recursos Propios"));
        }

        @Test
        void testCrearYAprobarIncorporacion_BloqueaPorRelevoAbiertoYAmbienteDeOtraUe() {
                UnidadEducativa ue1 = crearUe(1, 10);
                UnidadEducativa ue2 = crearUe(2, 20);
                ue2.setSieInfraestructura(ue1.getSieInfraestructura()); // Mismo edificio pero otra UE

                Usuario secUe1 = crearUsuario(50, 5, ue1);
                Usuario dirUe1 = crearUsuario(10, 4, ue1);
                Usuario ubm = crearUsuario(1, 1, null);
                Ambiente ambExclusivoOtraUe = crearAmbiente(99, ue2, 1);

                DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                                .idAmbiente(99).nombreBien("Silla").estadoFisico(1)
                                .descripcionCaracteristicas("Madera").costoAdquisicion(BigDecimal.TEN)
                                .fotoEvidencia(new byte[] { 1, 2 }).build();
                SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                                .idUe(1).usuarioDirector(50).origenIncorporacion(2)
                                .documentoActa(PDF_VALIDO).detalles(List.of(det)).build();

                // 1. Bloqueo por relevo abierto incluso cuando registra Secretaría (Rol 5)
                when(usuarioRepository.findById(50)).thenReturn(Optional.of(secUe1));
                when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue1));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(1), any()))
                                .thenReturn(true);

                assertThrows(IllegalStateException.class, () -> incorporacionService.crearSolicitudIncorporacion(dto));

                // 2. Sin relevo abierto, bloquea ambiente exclusivo perteneciente a otra U.E.
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(1), any()))
                                .thenReturn(false);
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dirUe1));
                when(ambienteRepository.findById(99)).thenReturn(Optional.of(ambExclusivoOtraUe));

                IllegalArgumentException exAmb = assertThrows(IllegalArgumentException.class,
                                () -> incorporacionService.crearSolicitudIncorporacion(dto));
                assertTrue(exAmb.getMessage().contains("exclusivo de otra Unidad Educativa"));

                // 3. Bloqueo al aprobar si la U.E. abrió relevo
                SolicitudIncorporacion solPend = new SolicitudIncorporacion();
                solPend.setIdSolicitudInc(66);
                solPend.setUnidadEducativa(ue1);
                solPend.setUsuarioDirector(10);
                solPend.setEstadoTramite(1);
                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(solicitudIncorporacionRepository.findById(66)).thenReturn(Optional.of(solPend));
                when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(eq(1), any()))
                                .thenReturn(true);

                EvaluacionIncorporacionDTO eval = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1).aprobado(true).observacion("OK").build();
                assertThrows(IllegalStateException.class, () -> incorporacionService.evaluarSolicitudUbm(66, eval));
        }

        @Test
        void testAprobarIncorporacion_GeneraCode128SinColisionesYRegistraBitacoraRechazo() {
                UnidadEducativa ue = crearUe(1, 10);
                Usuario ubm = crearUsuario(1, 1, null);
                Usuario dir = crearUsuario(10, 4, ue);
                Ambiente amb = crearAmbiente(3, ue, 1);

                SolicitudIncorporacion sol = new SolicitudIncorporacion();
                sol.setIdSolicitudInc(88);
                sol.setUnidadEducativa(ue);
                sol.setUsuarioDirector(10);
                sol.setOrigenIncorporacion(2);
                sol.setDocumentoActa(PDF_VALIDO);
                sol.setEstadoTramite(1);

                DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
                det.setIdDetalleInc(10);
                det.setAmbiente(amb);
                det.setNombreBien("Pizarra");
                det.setEstadoFisico(1);

                CatalogoBien cat = new CatalogoBien();
                cat.setIdCatalogo(5);
                cat.setMarcaBaja(false);

                String colisionado = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                                .generarCodigo15Digitos(10);
                String libreEsperado = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                                .generarCodigo15Digitos(11);

                when(usuarioRepository.findById(1)).thenReturn(Optional.of(ubm));
                when(usuarioRepository.findById(10)).thenReturn(Optional.of(dir));
                when(solicitudIncorporacionRepository.findById(88)).thenReturn(Optional.of(sol));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(88))
                                .thenReturn(List.of(det));
                when(catalogoBienRepository.findById(5)).thenReturn(Optional.of(cat));
                when(activoFijoRepository.count()).thenReturn(1L);
                when(activoFijoRepository.existsByCodigoPatrimonial(colisionado)).thenReturn(true);
                when(activoFijoRepository.existsByCodigoPatrimonial(libreEsperado)).thenReturn(false);
                when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
                when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class)))
                                .thenAnswer(i -> i.getArgument(0));

                EvaluacionIncorporacionDTO eval = EvaluacionIncorporacionDTO.builder()
                                .usuarioEvaluadorUbm(1).aprobado(true).observacion("OK")
                                .catalogaciones(List.of(CatalogacionDetalleDTO.builder().idDetalleInc(10).idCatalogo(5)
                                                .build()))
                                .build();

                incorporacionService.evaluarSolicitudUbm(88, eval);

                verify(activoFijoRepository).save(argThat(a -> libreEsperado.equals(a.getCodigoPatrimonial())));

                // También verificar rechazo con motivo vacío -> bloqueado; y con motivo ->
                // registra RECHAZO_INCORPORACION
                SolicitudIncorporacion solRech = new SolicitudIncorporacion();
                solRech.setIdSolicitudInc(89);
                solRech.setUnidadEducativa(ue);
                solRech.setUsuarioDirector(10);
                solRech.setOrigenIncorporacion(2);
                solRech.setEstadoTramite(1);
                when(solicitudIncorporacionRepository.findById(89)).thenReturn(Optional.of(solRech));

                assertThrows(IllegalArgumentException.class, () -> incorporacionService.evaluarSolicitudUbm(89,
                                EvaluacionIncorporacionDTO.builder().usuarioEvaluadorUbm(1).aprobado(false)
                                                .observacion("   ").build()));

                incorporacionService.evaluarSolicitudUbm(89,
                                EvaluacionIncorporacionDTO.builder().usuarioEvaluadorUbm(1).aprobado(false)
                                                .observacion("Factura ilegible").build());

                org.mockito.ArgumentCaptor<BitacoraCreateDTO> logCaptor = org.mockito.ArgumentCaptor
                                .forClass(BitacoraCreateDTO.class);
                verify(bitacoraAuditoriaService, org.mockito.Mockito.atLeast(2)).registrarEvento(logCaptor.capture());
                BitacoraCreateDTO ultimo = logCaptor.getAllValues().get(logCaptor.getAllValues().size() - 1);
                assertEquals("RECHAZO_INCORPORACION", ultimo.getAccionRealizada());
                assertEquals("solicitudes_incorporacion", ultimo.getTablaAfectada());
                assertEquals(89, ultimo.getIdRegistroAfectado());
                assertTrue(ultimo.getDetalleCambio().contains("Factura ilegible"));
        }

        @Test
        void testListarIncorporaciones_DevuelveTotalDocumentosAdjuntosRealYFallbackLegado() {
                bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository adjRepo = org.mockito.Mockito
                                .mock(bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository.class);
                org.springframework.test.util.ReflectionTestUtils.setField(
                                incorporacionService, "documentoAdjuntoTramiteRepository", adjRepo);

                UnidadEducativa ue = crearUe(1, 10);

                SolicitudIncorporacion solConMultiples = new SolicitudIncorporacion();
                solConMultiples.setIdSolicitudInc(201);
                solConMultiples.setUnidadEducativa(ue);
                solConMultiples.setUsuarioDirector(10);
                solConMultiples.setOrigenIncorporacion(2);
                solConMultiples.setEstadoTramite(1);
                solConMultiples.setDocumentoActa("%PDF-1.4".getBytes());

                SolicitudIncorporacion solSoloLegado = new SolicitudIncorporacion();
                solSoloLegado.setIdSolicitudInc(202);
                solSoloLegado.setUnidadEducativa(ue);
                solSoloLegado.setUsuarioDirector(10);
                solSoloLegado.setOrigenIncorporacion(3);
                solSoloLegado.setEstadoTramite(2);
                solSoloLegado.setDocumentoActa("%PDF-1.4 legado".getBytes());

                when(solicitudIncorporacionRepository.findAllByOrderByFechaRegistroDesc())
                                .thenReturn(List.of(solConMultiples, solSoloLegado));
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(201))
                                .thenReturn(List.of());
                when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(202))
                                .thenReturn(List.of());
                when(adjRepo.countBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalse(201)).thenReturn(3L);
                when(adjRepo.countBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalse(202)).thenReturn(0L);

                List<SolicitudIncorporacionDTO> lista = incorporacionService.listarTodas();

                assertEquals(2, lista.size());
                assertEquals(3, lista.get(0).getTotalDocumentosAdjuntos(),
                                "Debe reflejar el conteo real de 3 adjuntos activos");
                assertEquals(1, lista.get(1).getTotalDocumentosAdjuntos(),
                                "Debe retornar 1 como respaldo legado cuando hay 0 filas en adjuntos pero existe documentoActa");
        }

    @Test
    void testGenerarCorrelativoActaIncorporacionAnual_SinRegistrosPrevios_Genera00001() {
        int anio = 2026;
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-" + anio + "-"))
                .thenReturn(List.of());

        String correlativo = incorporacionService.generarCorrelativoActaIncorporacionAnual(anio);

        assertEquals("ACTA-INC-2026-00001", correlativo,
                "En una gestión sin registros previos debe iniciar con el correlativo 00001 de 5 dígitos");
    }

    @Test
    void testGenerarCorrelativoActaIncorporacionAnual_ContinuidadDesdeRegistro4Digitos() {
        int anio = 2026;
        // Registro histórico previo con formato de 4 dígitos
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-" + anio + "-"))
                .thenReturn(List.of("ACTA-INC-2026-0012"));

        String correlativo = incorporacionService.generarCorrelativoActaIncorporacionAnual(anio);

        assertEquals("ACTA-INC-2026-00013", correlativo,
                "Debe continuar secuencialmente desde un registro previo de 4 dígitos (0012 -> 00013)");
    }

    @Test
    void testGenerarCorrelativoActaIncorporacionAnual_ContinuidadConFormatoCombinado() {
        int anio = 2026;
        // Registros que incluyen texto complementario de resolución
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-" + anio + "-"))
                .thenReturn(List.of("ACTA-INC-2026-0012 | RES-UBM-001", "ACTA-INC-2026-00025"));

        String correlativo = incorporacionService.generarCorrelativoActaIncorporacionAnual(anio);

        assertEquals("ACTA-INC-2026-00026", correlativo,
                "Debe extraer correctamente el máximo incluso si el registro contiene separadores o sufijos");
    }

    @Test
    void testGenerarCorrelativoActaIncorporacionAnual_SoportaMasDe9999() {
        int anio = 2026;
        // Supera el umbral de 4 dígitos hacia los 5 dígitos
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-" + anio + "-"))
                .thenReturn(List.of("ACTA-INC-2026-09999"));

        String correlativo10000 = incorporacionService.generarCorrelativoActaIncorporacionAnual(anio);
        assertEquals("ACTA-INC-2026-10000", correlativo10000,
                "Al superar 9999 debe generar correlativo 10000 sin desbordar");

        // Caso en límite superior
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-" + anio + "-"))
                .thenReturn(List.of("ACTA-INC-2026-99998"));

        String correlativo99999 = incorporacionService.generarCorrelativoActaIncorporacionAnual(anio);
        assertEquals("ACTA-INC-2026-99999", correlativo99999,
                "Debe soportar correlativos hasta el límite máximo 99999");
    }

    @Test
    void testGenerarCorrelativoActaIncorporacionAnual_ExcederLimite99999_LanzaIllegalStateException() {
        int anio = 2026;
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-" + anio + "-"))
                .thenReturn(List.of("ACTA-INC-2026-99999"));

        IllegalStateException ex = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalStateException.class,
                () -> incorporacionService.generarCorrelativoActaIncorporacionAnual(anio)
        );

        assertTrue(ex.getMessage().contains("límite máximo anual de 99999"));
    }

    @Test
    void testGenerarCorrelativoActaIncorporacionAnual_CambioGestion_ReiniciaCorrelativo() {
        when(historialMovimientoRepository.findNrosResolucionConPrefijo("ACTA-INC-2027-"))
                .thenReturn(List.of());

        String correlativo2027 = incorporacionService.generarCorrelativoActaIncorporacionAnual(2027);

        assertEquals("ACTA-INC-2027-00001", correlativo2027,
                "Al cambiar de gestión anual, el correlativo debe reiniciar en 00001");
    }
}
