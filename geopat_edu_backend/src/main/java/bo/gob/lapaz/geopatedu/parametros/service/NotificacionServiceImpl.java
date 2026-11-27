package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Notificacion;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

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

        Map<Integer, String> nombresUsuarios = precargarNombresUsuarios(alertas);

        List<NotificacionDTO> dtos = alertas.stream()
                .sorted(Comparator.comparing(Notificacion::getFechaEmision, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(entity -> mapToDTO(entity, nombresUsuarios))
                .toList();
        log.info("Total de alertas no leídas: {}", dtos.size());
        return dtos;
    }

    @Override
    @Transactional(readOnly = true)
    public long contarNoLeidas(Integer usuarioDestino, Integer rolDestino) {
        if (usuarioDestino != null && rolDestino != null) {
            return notificacionRepository.countAlertasParaUsuarioYRol(usuarioDestino, rolDestino);
        }
        if (usuarioDestino != null) {
            return notificacionRepository.countByUsuarioDestinoAndLeidoFalse(usuarioDestino);
        }
        if (rolDestino != null) {
            return notificacionRepository.countByUsuarioDestinoIsNullAndRolDestinoAndLeidoFalse(rolDestino);
        }
        return 0L;
    }

    @Override
    @Transactional
    public void marcarComoLeida(Integer idNotificacion) {
        marcarComoLeida(idNotificacion, null, null);
    }

    @Override
    @Transactional
    public void marcarComoLeida(Integer idNotificacion, Integer idOperador, Integer rolOperador) {
        log.info("Marcando como leída la notificación ID: {} (operador={}, rol={})",
                idNotificacion, idOperador, rolOperador);
        Notificacion notificacion = notificacionRepository.findById(idNotificacion)
                .orElseThrow(() -> {
                    log.warn("Notificación no encontrada con ID: {}", idNotificacion);
                    return new EntityNotFoundException("Notificación no encontrada con ID: " + idNotificacion);
                });

        if (idOperador != null || rolOperador != null) {
            boolean esDestinatarioNominal = notificacion.getUsuarioDestino() != null
                    && Objects.equals(notificacion.getUsuarioDestino(), idOperador);
            boolean esDestinatarioRolGlobal = notificacion.getUsuarioDestino() == null
                    && notificacion.getRolDestino() != null
                    && Objects.equals(notificacion.getRolDestino(), rolOperador);
            if (!esDestinatarioNominal && !esDestinatarioRolGlobal) {
                log.warn("Acceso denegado (anti-IDOR): operador={} (rol={}) intentó leer notificación ID={} (usuarioDestino={}, rolDestino={})",
                        idOperador, rolOperador, idNotificacion, notificacion.getUsuarioDestino(), notificacion.getRolDestino());
                throw new SecurityException("No tiene permisos para marcar como leída una notificación que no le pertenece.");
            }
        }

        notificacion.setLeido(true);
        notificacion.setFechaLeido(LocalDateTime.now());
        notificacionRepository.save(notificacion);
        log.info("Notificación ID: {} marcada como leída satisfactoriamente", idNotificacion);
    }

    @Override
    @Transactional
    public int marcarTodasComoLeidas(Integer usuarioDestino, Integer rolDestino) {
        if (usuarioDestino == null && rolDestino == null) {
            return 0;
        }
        int marcadas = notificacionRepository.marcarTodasComoLeidasParaUsuarioYRol(
                usuarioDestino,
                rolDestino,
                LocalDateTime.now());
        log.info("Notificaciones marcadas como leídas en lote para usuario={} / rol={}: {}",
                usuarioDestino, rolDestino, marcadas);
        return marcadas;
    }

    private Map<Integer, String> precargarNombresUsuarios(List<Notificacion> alertas) {
        if (alertas == null || alertas.isEmpty() || usuarioRepository == null) {
            return Collections.emptyMap();
        }
        Set<Integer> idsUsuarios = alertas.stream()
                .map(Notificacion::getUsuarioDestino)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (idsUsuarios.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Integer, String> nombres = new HashMap<>();
        try {
            Iterable<Usuario> usuarios = usuarioRepository.findAllById(idsUsuarios);
            if (usuarios != null) {
                for (Usuario u : usuarios) {
                    if (u != null && u.getIdUsuario() != null) {
                        String nombreCompleto = ((u.getNombres() != null ? u.getNombres() : "") + " "
                                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
                        nombres.put(u.getIdUsuario(), nombreCompleto.isEmpty() ? null : nombreCompleto);
                    }
                }
            }
        } catch (Exception e) {
            log.debug("No se pudo precargar nombres de usuarios destino: {}", e.getMessage());
        }
        return nombres;
    }

    private NotificacionDTO mapToDTO(Notificacion entity, Map<Integer, String> nombresUsuarios) {
        String nombreDestino = entity.getUsuarioDestino() != null
                ? nombresUsuarios.get(entity.getUsuarioDestino())
                : null;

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
