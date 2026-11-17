package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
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

    @InjectMocks
    private SolicitudDotacionServiceImpl solicitudDotacionService;

    @Test
    void testCrearSolicitudDotacion_Success() {
        SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(10)
                .descripcionPedido("50 Pupitres")
                .cantidad(50)
                .build();

        UnidadEducativa ue = new UnidadEducativa();
        ue.setIdUe(1);
        ue.setNombreColegio("Colegio Bolivar");

        when(unidadEducativaRepository.findById(1)).thenReturn(Optional.of(ue));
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
        verify(solicitudDotacionRepository).save(any(SolicitudDotacion.class));
    }

    @Test
    void testCrearSolicitudDotacion_ZeroQuantity_ThrowsException() {
        SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                .cantidad(0)
                .build();

        assertThrows(IllegalArgumentException.class, () -> solicitudDotacionService.crearSolicitudDotacion(dto));
    }

    @Test
    void testDerivarAUbm() {
        SolicitudDotacion dotacion = new SolicitudDotacion();
        dotacion.setIdSolicitudDotacion(1);
        dotacion.setEstadoFlujo(1);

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

        when(solicitudDotacionRepository.findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(1)).thenReturn(List.of(d));

        List<SolicitudDotacionDTO> list = solicitudDotacionService.listarPorUnidadEducativa(1);
        assertEquals(1, list.size());
    }

    @Test
    void testCrearSolicitudDotacion_DirectorSalienteBloqueado() {
        SolicitudDotacionCreateDTO dto = SolicitudDotacionCreateDTO.builder()
                .idUe(1)
                .usuarioDirector(4)
                .descripcionPedido("Pupitres")
                .cantidad(20)
                .build();

        when(relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                org.mockito.ArgumentMatchers.eq(1), org.mockito.ArgumentMatchers.eq(4), any())).thenReturn(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> solicitudDotacionService.crearSolicitudDotacion(dto));

        org.junit.jupiter.api.Assertions.assertTrue(ex.getMessage().contains("Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada."));
    }
}

