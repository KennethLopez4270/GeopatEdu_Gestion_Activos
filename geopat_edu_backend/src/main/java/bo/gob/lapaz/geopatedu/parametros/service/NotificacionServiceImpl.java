package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Notificacion;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificacionServiceImpl implements NotificacionService {

    private final NotificacionRepository notificacionRepository;
    private final UsuarioRepository usuarioRepository;

    private static final int MAX_TITULO_ALERTA = 250;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void crearNotificacion(NotificacionCreateDTO dto) {
        String tituloSeguro = recortarTituloSeguro(dto.getTituloAlerta());
        String mensajeSeguro = dto.getMensajeAlerta() != null ? dto.getMensajeAlerta() : "";
        log.info("Creando notificación: título='{}', usuarioDestino={}, rolDestino={}",
                tituloSeguro, dto.getUsuarioDestino(), dto.getRolDestino());
        Notificacion notificacion = new Notificacion();
        notificacion.setUsuarioDestino(dto.getUsuarioDestino());
        notificacion.setRolDestino(dto.getRolDestino());
        notificacion.setTipoNotificacion(dto.getTipoNotificacion());
        notificacion.setTituloAlerta(tituloSeguro);
        notificacion.setMensajeAlerta(mensajeSeguro);
        notificacion.setLeido(false);
        notificacion.setFechaEmision(LocalDateTime.now());
        Notificacion guardada = notificacionRepository.save(notificacion);
        if (guardada != null) {
            log.info("Notificación creada exitosamente con ID: {}", guardada.getIdNotificacion());
        }
    }

    private String recortarTituloSeguro(String titulo) {
        if (titulo == null || titulo.isBlank()) {
            return "Alerta del sistema";
        }
        String limpio = titulo.trim();
        if (limpio.length() <= MAX_TITULO_ALERTA) {
            return limpio;
        }
        return limpio.substring(0, MAX_TITULO_ALERTA - 3) + "...";
    }

    @Override
    @Transactional(readOnly = true)
    public List<NotificacionDTO> obtenerAlertasPorUsuario(Integer usuarioDestino, Integer rolDestino) {
        log.info("Obteniendo alertas activas para usuarioDestino={} y rolDestino={}", usuarioDestino, rolDestino);
        List<Notificacion> alertas;
        if (usuarioDestino != null && rolDestino != null) {
            alertas = notificacionRepository.findAlertasParaUsuarioYRol(usuarioDestino, rolDestino);
        } else if (usuarioDestino != null) {
            alertas = notificacionRepository.findByUsuarioDestinoAndLeidoFalseOrderByFechaEmisionDesc(usuarioDestino);
        } else if (rolDestino != null) {
            alertas = notificacionRepository.findByRolDestinoAndLeidoFalseOrderByFechaEmisionDesc(rolDestino);
        } else {
            alertas = Collections.emptyList();
        }

        List<NotificacionDTO> dtos = alertas.stream()
                .sorted((a, b) -> b.getFechaEmision().compareTo(a.getFechaEmision()))
                .map(this::mapToDTO)
                .toList();
        log.info("Total de alertas no leídas: {}", dtos.size());
        return dtos;
    }

    @Override
    @Transactional
    public void marcarComoLeida(Integer idNotificacion) {
        log.info("Marcando como leída la notificación ID: {}", idNotificacion);
        Notificacion notificacion = notificacionRepository.findById(idNotificacion)
                .orElseThrow(() -> {
                    log.warn("Notificación no encontrada con ID: {}", idNotificacion);
                    return new EntityNotFoundException("Notificación no encontrada con ID: " + idNotificacion);
                });
        notificacion.setLeido(true);
        notificacion.setFechaLeido(LocalDateTime.now());
        notificacionRepository.save(notificacion);
        log.info("Notificación ID: {} marcada como leída satisfactoriamente", idNotificacion);
    }

    private NotificacionDTO mapToDTO(Notificacion entity) {
        String nombreDestino = null;
        if (entity.getUsuarioDestino() != null && usuarioRepository != null) {
            try {
                nombreDestino = usuarioRepository.findById(entity.getUsuarioDestino())
                        .map(u -> u.getNombres() + " " + u.getApellidos())
                        .orElse(null);
            } catch (Exception e) {
                log.debug("No se pudo obtener nombre de usuario destino: {}", e.getMessage());
            }
        }

        return NotificacionDTO.builder()
                .idNotificacion(entity.getIdNotificacion())
                .usuarioDestino(entity.getUsuarioDestino())
                .nombreUsuarioDestino(nombreDestino)
                .rolDestino(entity.getRolDestino())
                .tipoNotificacion(entity.getTipoNotificacion())
                .tituloAlerta(entity.getTituloAlerta())
                .mensajeAlerta(entity.getMensajeAlerta())
                .leido(entity.getLeido())
                .fechaEmision(entity.getFechaEmision())
                .build();
    }
}
