package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Notificacion;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificacionServiceTest {

    @Mock
    private NotificacionRepository notificacionRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private NotificacionServiceImpl notificacionService;

    private Notificacion notif1;
    private Notificacion notif2;

    @BeforeEach
    void setUp() {
        notif1 = new Notificacion(1, 5, null, 1, "Alerta 1", "Mensaje 1", false, LocalDateTime.now().minusHours(1), null);
        notif2 = new Notificacion(2, null, 2, 2, "Alerta Rol", "Mensaje Rol", false, LocalDateTime.now(), null);
    }

    @Test
    void testCrearNotificacion() {
        NotificacionCreateDTO dto = NotificacionCreateDTO.builder()
                .usuarioDestino(10)
                .rolDestino(3)
                .tipoNotificacion(1)
                .tituloAlerta("Nueva Solicitud")
                .mensajeAlerta("Se ha registrado una nueva solicitud")
                .build();

        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(invocation -> {
            Notificacion n = invocation.getArgument(0);
            n.setIdNotificacion(1);
            return n;
        });

        notificacionService.crearNotificacion(dto);

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(captor.capture());

        Notificacion saved = captor.getValue();
        assertEquals(10, saved.getUsuarioDestino());
        assertEquals("Nueva Solicitud", saved.getTituloAlerta());
        assertFalse(saved.getLeido());
        assertNotNull(saved.getFechaEmision());
    }

    @Test
    void testObtenerAlertasPorUsuario() {
        when(notificacionRepository.findAlertasParaUsuarioYRol(5, 2))
                .thenReturn(List.of(notif2, notif1));

        List<NotificacionDTO> result = notificacionService.obtenerAlertasPorUsuario(5, 2);

        assertEquals(2, result.size());
        // Should be sorted by fechaEmision desc (notif2 is newer than notif1)
        assertEquals(2, result.get(0).getIdNotificacion());
        assertEquals(1, result.get(1).getIdNotificacion());
    }

    @Test
    void testMarcarComoLeida() {
        when(notificacionRepository.findById(1)).thenReturn(Optional.of(notif1));

        notificacionService.marcarComoLeida(1);

        assertTrue(notif1.getLeido());
        assertNotNull(notif1.getFechaLeido());
        verify(notificacionRepository).save(notif1);
    }

    @Test
    void testCrearNotificacion_TituloYMensajeLargos_RecortaTituloYConservaMensajeConRequiresNew() throws Exception {
        String tituloLargo = "Daño Reportado en Ambiente Compartido: " + "A".repeat(260);
        String mensajeLargo = "[REPORTE DE DAÑO EN ESPACIO COMPARTIDO] " + "Detalle extenso del deterioro físico constatado en el aula compartida multiturno. ".repeat(6);
        assertTrue(tituloLargo.length() > 260);
        assertTrue(mensajeLargo.length() > 350);

        NotificacionCreateDTO dto = NotificacionCreateDTO.builder()
                .usuarioDestino(10)
                .rolDestino(4)
                .tipoNotificacion(1)
                .tituloAlerta(tituloLargo)
                .mensajeAlerta(mensajeLargo)
                .build();

        when(notificacionRepository.save(any(Notificacion.class))).thenAnswer(invocation -> {
            Notificacion n = invocation.getArgument(0);
            n.setIdNotificacion(99);
            return n;
        });

        notificacionService.crearNotificacion(dto);

        ArgumentCaptor<Notificacion> captor = ArgumentCaptor.forClass(Notificacion.class);
        verify(notificacionRepository).save(captor.capture());

        Notificacion saved = captor.getValue();
        assertEquals(250, saved.getTituloAlerta().length());
        assertTrue(saved.getTituloAlerta().endsWith("..."));
        assertEquals(mensajeLargo, saved.getMensajeAlerta());

        Method metodo = NotificacionServiceImpl.class.getMethod("crearNotificacion", NotificacionCreateDTO.class);
        Transactional tx = metodo.getAnnotation(Transactional.class);
        assertNotNull(tx);
        assertEquals(Propagation.REQUIRES_NEW, tx.propagation());
    }

    @Test
    void testContarNoLeidas_UsaConsultaDirecta() {
        when(notificacionRepository.countAlertasParaUsuarioYRol(5, 4)).thenReturn(7L);

        long total = notificacionService.contarNoLeidas(5, 4);

        assertEquals(7L, total);
        verify(notificacionRepository).countAlertasParaUsuarioYRol(5, 4);
    }

    @Test
    void testMarcarTodasComoLeidas_EnLoteUnico() {
        when(notificacionRepository.marcarTodasComoLeidasParaUsuarioYRol(eq(5), eq(4), any(LocalDateTime.class)))
                .thenReturn(3);

        int marcadas = notificacionService.marcarTodasComoLeidas(5, 4);

        assertEquals(3, marcadas);
        verify(notificacionRepository).marcarTodasComoLeidasParaUsuarioYRol(eq(5), eq(4), any(LocalDateTime.class));
    }

    @Test
    void testMarcarComoLeida_RechazaIdorNotificacionNominalAjena() {
        when(notificacionRepository.findById(1)).thenReturn(Optional.of(notif1)); // usuarioDestino = 5

        assertThrows(SecurityException.class, () -> notificacionService.marcarComoLeida(1, 99, 4));

        assertFalse(notif1.getLeido());
        verify(notificacionRepository, never()).save(any());
    }

    @Test
    void testMarcarComoLeida_RechazaIdorNotificacionRolGlobalDeOtroRol() {
        Notificacion alertaUbm = new Notificacion(10, null, 1, 1, "Alerta UBM", "Solo UBM", false, LocalDateTime.now(), null);
        when(notificacionRepository.findById(10)).thenReturn(Optional.of(alertaUbm));

        assertThrows(SecurityException.class, () -> notificacionService.marcarComoLeida(10, 44, 4));

        assertFalse(alertaUbm.getLeido());
        verify(notificacionRepository, never()).save(any());
    }

    @Test
    void testMarcarComoLeida_PermiteNotificacionRolGlobalMismoRol() {
        Notificacion alertaUbm = new Notificacion(11, null, 1, 1, "Alerta UBM", "Compartida UBM", false, LocalDateTime.now(), null);
        when(notificacionRepository.findById(11)).thenReturn(Optional.of(alertaUbm));

        notificacionService.marcarComoLeida(11, 2, 1);

        assertTrue(alertaUbm.getLeido());
        assertNotNull(alertaUbm.getFechaLeido());
        verify(notificacionRepository).save(alertaUbm);
    }

    @Test
    void testObtenerAlertasPorUsuario_PrecargaNombresEnBloqueSinNMasUno() {
        Notificacion nA = new Notificacion(101, 5, 4, 1, "A", "Msg A", false, LocalDateTime.now().minusMinutes(5), null);
        Notificacion nB = new Notificacion(102, 8, 4, 1, "B", "Msg B", false, LocalDateTime.now(), null);
        Notificacion nC = new Notificacion(103, 5, 4, 1, "C", "Msg C", false, LocalDateTime.now().minusMinutes(2), null);

        Usuario u5 = new Usuario();
        u5.setIdUsuario(5);
        u5.setNombres("Elena");
        u5.setApellidos("Quispe");

        Usuario u8 = new Usuario();
        u8.setIdUsuario(8);
        u8.setNombres("Carlos");
        u8.setApellidos("Mamani");

        when(notificacionRepository.findAlertasParaUsuarioYRol(5, 4)).thenReturn(List.of(nA, nB, nC));
        when(usuarioRepository.findAllById(Set.of(5, 8))).thenReturn(List.of(u5, u8));

        List<NotificacionDTO> resultado = notificacionService.obtenerAlertasPorUsuario(5, 4);

        assertEquals(3, resultado.size());
        assertEquals("Carlos Mamani", resultado.get(0).getNombreUsuarioDestino());
        assertEquals("Elena Quispe", resultado.get(1).getNombreUsuarioDestino());
        assertEquals("Elena Quispe", resultado.get(2).getNombreUsuarioDestino());
        verify(usuarioRepository, times(1)).findAllById(anyIterable());
        verify(usuarioRepository, never()).findById(any());
    }
}

