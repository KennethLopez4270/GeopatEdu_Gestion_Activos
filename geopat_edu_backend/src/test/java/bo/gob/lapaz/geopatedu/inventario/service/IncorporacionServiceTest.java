package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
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
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncorporacionServiceTest {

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
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository relevoCustodiaRepository;

    @Mock
    private ResolutorCustodioService resolutorCustodioService;

    @Mock
    private bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository historialMovimientoRepository;

    @InjectMocks
    private IncorporacionServiceImpl incorporacionService;

    @Test
    void testCrearSolicitudIncorporacion_Success() {
        DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                .idAmbiente(1)
                .nombreBien("Mesa de Madera")
                .estadoFisico(1)
                .descripcionCaracteristicas("Mesa rústica")
                .costoAdquisicion(BigDecimal.valueOf(500))
                .fotoEvidencia(new byte[]{1, 2, 3})
                .build();

        SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(10)
                .origenIncorporacion(602)
                .documentoActa(new byte[]{4, 5, 6})
                .detalles(List.of(det))
                .build();

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("Colegio Bolivar");

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Aula 101");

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
    }

    @Test
    void testCrearSolicitudIncorporacion_MissingActa_ThrowsException() {
        SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                .idUe(1)
                .documentoActa(null)
                .build();

        assertThrows(IllegalArgumentException.class, () -> incorporacionService.crearSolicitudIncorporacion(dto));
    }

    @Test
    void testCrearSolicitudIncorporacion_EmptyDetalles_ThrowsException() {
        SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                .idUe(1)
                .documentoActa(new byte[]{1})
                .detalles(List.of())
                .build();

        assertThrows(IllegalArgumentException.class, () -> incorporacionService.crearSolicitudIncorporacion(dto));
    }

    @Test
    void testEvaluarSolicitudUbm_Observado() {
        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setIdSolicitudInc(1);
        solicitud.setUsuarioDirector(10);
        solicitud.setEstadoTramite(1);

        when(solicitudIncorporacionRepository.findById(1)).thenReturn(Optional.of(solicitud));
        when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> i.getArgument(0));

        EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                .usuarioEvaluadorUbm(3)
                .aprobado(false)
                .observacion("Falta firma en acta notariada")
                .build();

        SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(1, evaluacion);

        assertNotNull(res);
        assertEquals(3, res.getEstadoTramite()); // 3 = Observado
        verify(notificacionService).crearNotificacion(any(NotificacionCreateDTO.class));
    }

    @Test
    void testEvaluarSolicitudUbm_Aprobado() {
        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setIdSolicitudInc(1);
        solicitud.setUsuarioDirector(10);
        solicitud.setOrigenIncorporacion(602);
        solicitud.setEstadoTramite(1);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(2);

        DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
        det.setIdDetalleInc(50);
        det.setAmbiente(amb);
        det.setEstadoFisico(1);

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(8);

        when(solicitudIncorporacionRepository.findById(1)).thenReturn(Optional.of(solicitud));
        when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(1))
                .thenReturn(List.of(det));
        when(catalogoBienRepository.findById(8)).thenReturn(Optional.of(cat));
        when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> i.getArgument(0));

        CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                .idDetalleInc(50)
                .idCatalogo(8)
                .build();

        EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                .usuarioEvaluadorUbm(3)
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
                .detalles(List.of(DetalleIncorporacionCreateDTO.builder().idAmbiente(1).nombreBien("Silla").build()))
                .build();

        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(4), any())).thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> incorporacionService.crearSolicitudIncorporacion(dto));

        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada."));
    }

    @Test
    void testAprobarIncorporacion_AmbienteCompartido_AsignaCustodioDirectorResponsable() {
        Ambiente ambCompartido = new Ambiente();
        ambCompartido.setIdAmbiente(5);
        ambCompartido.setTipoUso(2); // Compartido

        SolicitudIncorporacion sol = new SolicitudIncorporacion();
        sol.setIdSolicitudInc(10);
        sol.setUsuarioDirector(4); // Director solicitante
        sol.setOrigenIncorporacion(602);
        sol.setEstadoTramite(1); // Pendiente

        DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
        det.setIdDetalleInc(100);
        det.setSolicitudIncorporacion(sol);
        det.setAmbiente(ambCompartido);
        det.setNombreBien("Proyector Multimedia");
        det.setEstadoFisico(1);

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(50);
        cat.setCodigoClasificador("43120");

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

        when(solicitudIncorporacionRepository.findById(10)).thenReturn(Optional.of(sol));
        when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(10)).thenReturn(List.of(det));
        when(catalogoBienRepository.findById(50)).thenReturn(Optional.of(cat));
        when(resolutorCustodioService.resolverCustodioPorAmbiente(ambCompartido, 4)).thenReturn(8); // Director responsable de lo compartido
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
        when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> i.getArgument(0));

        SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(10, evaluacion);

        assertNotNull(res);
        verify(activoFijoRepository).save(org.mockito.ArgumentMatchers.argThat(a ->
                Integer.valueOf(8).equals(a.getUsuarioCustodio()) &&
                a.getAmbiente().equals(ambCompartido)
        ));
    }

    @Test
    void testCrearSolicitudIncorporacion_ConIdCatalogo_AsignaCatalogoBienYExponeEnDTO() {
        DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                .idAmbiente(1)
                .idCatalogo(17)
                .nombreBien("Laptop Donada")
                .estadoFisico(1)
                .descripcionCaracteristicas("Lenovo ThinkPad 16GB RAM")
                .costoAdquisicion(BigDecimal.valueOf(4500))
                .fotoEvidencia(new byte[]{1, 2, 3})
                .build();

        SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(10)
                .origenIncorporacion(602)
                .documentoActa(new byte[]{4, 5, 6})
                .detalles(List.of(det))
                .build();

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("Colegio Bolivar");

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);
        amb.setNombreAmbiente("Aula 101");

        CatalogoBien cat = new CatalogoBien();
        cat.setIdCatalogo(17);
        cat.setCodigoClasificador("48111");
        cat.setNombreBien("Computadora Portátil (Laptop)");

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

        verify(detalleActivoIncorporacionRepository).save(org.mockito.ArgumentMatchers.argThat(d ->
                d.getCatalogoBien() != null && Integer.valueOf(17).equals(d.getCatalogoBien().getIdCatalogo())
        ));
    }

    @Test
    void testCrearSolicitudIncorporacion_SinIdCatalogo_PermiteNull() {
        DetalleIncorporacionCreateDTO det = DetalleIncorporacionCreateDTO.builder()
                .idAmbiente(1)
                .idCatalogo(null)
                .nombreBien("Bien sin homologar")
                .estadoFisico(1)
                .descripcionCaracteristicas("Declaración libre")
                .costoAdquisicion(BigDecimal.valueOf(100))
                .fotoEvidencia(new byte[]{1})
                .build();

        SolicitudIncorporacionCreateDTO dto = SolicitudIncorporacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(10)
                .origenIncorporacion(602)
                .documentoActa(new byte[]{4, 5, 6})
                .detalles(List.of(det))
                .build();

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("Colegio Bolivar");

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);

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
        org.junit.jupiter.api.Assertions.assertNull(res.getDetalles().get(0).getIdCatalogo());
        verify(detalleActivoIncorporacionRepository).save(org.mockito.ArgumentMatchers.argThat(d ->
                d.getCatalogoBien() == null
        ));
    }

    @Test
    void testEvaluarSolicitudUbm_FaltaIdCatalogoAlAprobar_LanzaExcepcion() {
        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setIdSolicitudInc(2);
        solicitud.setUsuarioDirector(10);
        solicitud.setOrigenIncorporacion(602);
        solicitud.setEstadoTramite(1);

        DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
        det.setIdDetalleInc(80);

        when(solicitudIncorporacionRepository.findById(2)).thenReturn(Optional.of(solicitud));
        when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(2))
                .thenReturn(List.of(det));

        CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                .idDetalleInc(80)
                .idCatalogo(null)
                .build();

        EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                .usuarioEvaluadorUbm(3)
                .aprobado(true)
                .catalogaciones(List.of(catDto))
                .build();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> incorporacionService.evaluarSolicitudUbm(2, evaluacion));

        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Todos los bienes del lote deben tener un catálogo válido asignado para ser aprobados"));
    }

    @Test
    void testEvaluarSolicitudUbm_PreservaIdCatalogoElegido() {
        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setIdSolicitudInc(3);
        solicitud.setUsuarioDirector(10);
        solicitud.setOrigenIncorporacion(602);
        solicitud.setEstadoTramite(1);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(1);

        DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
        det.setIdDetalleInc(90);
        det.setAmbiente(amb);
        det.setNombreBien("Computadora Portátil");
        det.setEstadoFisico(1);

        CatalogoBien catLaptop = new CatalogoBien();
        catLaptop.setIdCatalogo(17);
        catLaptop.setCodigoClasificador("48111");
        catLaptop.setNombreBien("Computadora Portátil (Laptop)");

        when(solicitudIncorporacionRepository.findById(3)).thenReturn(Optional.of(solicitud));
        when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(3))
                .thenReturn(List.of(det));
        when(catalogoBienRepository.findById(17)).thenReturn(Optional.of(catLaptop));
        when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> i.getArgument(0));

        CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                .idDetalleInc(90)
                .idCatalogo(17)
                .codigoPatrimonial("100000000000099")
                .build();

        EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                .usuarioEvaluadorUbm(3)
                .aprobado(true)
                .observacion("Laptop homologada y aprobada")
                .catalogaciones(List.of(catDto))
                .build();

        SolicitudIncorporacionDTO res = incorporacionService.evaluarSolicitudUbm(3, evaluacion);

        assertNotNull(res);
        verify(activoFijoRepository).save(org.mockito.ArgumentMatchers.argThat(a ->
                a.getCatalogoBien() != null &&
                Integer.valueOf(17).equals(a.getCatalogoBien().getIdCatalogo()) &&
                "100000000000099".equals(a.getCodigoPatrimonial())
        ));
    }

    @Test
    void testEvaluarSolicitudUbmAprobada_RegistraAsignacionInicialEnHistorialMovimientos() {
        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setIdSolicitudInc(44);
        solicitud.setUsuarioDirector(10);
        solicitud.setOrigenIncorporacion(2); // 2 = Donación Institucional / ONG
        solicitud.setEstadoTramite(1);

        Ambiente amb = new Ambiente();
        amb.setIdAmbiente(7);
        amb.setNombreAmbiente("Laboratorio de Computación");

        DetalleActivoIncorporacion det = new DetalleActivoIncorporacion();
        det.setIdDetalleInc(91);
        det.setAmbiente(amb);
        det.setNombreBien("Proyector Multimedia");
        det.setEstadoFisico(1);

        CatalogoBien catProyector = new CatalogoBien();
        catProyector.setIdCatalogo(22);
        catProyector.setCodigoClasificador("48220");
        catProyector.setNombreBien("Proyector Multimedia");

        when(solicitudIncorporacionRepository.findById(44)).thenReturn(Optional.of(solicitud));
        when(detalleActivoIncorporacionRepository.findBySolicitudIncorporacion_IdSolicitudInc(44))
                .thenReturn(List.of(det));
        when(catalogoBienRepository.findById(22)).thenReturn(Optional.of(catProyector));
        when(resolutorCustodioService.resolverCustodioPorAmbiente(amb, 10)).thenReturn(10);
        when(activoFijoRepository.save(any(ActivoFijo.class))).thenAnswer(i -> i.getArgument(0));
        when(solicitudIncorporacionRepository.save(any(SolicitudIncorporacion.class))).thenAnswer(i -> i.getArgument(0));

        CatalogacionDetalleDTO catDto = CatalogacionDetalleDTO.builder()
                .idDetalleInc(91)
                .idCatalogo(22)
                .codigoPatrimonial("100000000000441")
                .build();

        EvaluacionIncorporacionDTO evaluacion = EvaluacionIncorporacionDTO.builder()
                .usuarioEvaluadorUbm(3)
                .aprobado(true)
                .observacion("Donación aprobada e incorporada")
                .catalogaciones(List.of(catDto))
                .build();

        incorporacionService.evaluarSolicitudUbm(44, evaluacion);

        org.mockito.ArgumentCaptor<bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento> captor =
                org.mockito.ArgumentCaptor.forClass(bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento.class);
        verify(historialMovimientoRepository).save(captor.capture());

        bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento mov = captor.getValue();
        assertEquals(1, mov.getTipoMovimiento());
        assertEquals(4, mov.getEstadoMovimiento());
        assertEquals(10, mov.getUsuarioEmisor());
        assertEquals(10, mov.getUsuarioReceptor());
        assertEquals(3, mov.getUsuarioAutorizador());
        assertEquals(amb, mov.getAmbienteDestino());
        org.junit.jupiter.api.Assertions.assertTrue(Boolean.TRUE.equals(mov.getEstaSellado()));
        assertNotNull(mov.getFechaHoraMovimiento());
        assertNotNull(mov.getFechaAutorizacion());
        assertNotNull(mov.getCodigoVerificacionUuid());
        org.junit.jupiter.api.Assertions.assertTrue(mov.getObservaciones().contains("Donación"));
        org.junit.jupiter.api.Assertions.assertTrue(mov.getObservaciones().contains("#44"));
    }
}

