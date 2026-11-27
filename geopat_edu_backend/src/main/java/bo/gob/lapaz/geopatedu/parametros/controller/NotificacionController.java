package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.Objects;

@Slf4j
@RestController
@RequestMapping("/api/parametros/notificaciones")
@RequiredArgsConstructor
@Tag(name = "Parámetros - Notificaciones", description = "Gestión del buzón de alertas y avisos del sistema")
public class NotificacionController {

    private final NotificacionService notificacionService;
    private final ObjectProvider<OperadorAutenticadoResolver> operadorAutenticadoResolverProvider;

    @Operation(summary = "Obtener mis alertas activas", description = "Retorna las notificaciones no leídas del operador autenticado según su JWT")
    @GetMapping("/mias")
    public ResponseEntity<List<NotificacionDTO>> obtenerMisAlertas() {
        Integer idUsuario = resolverIdUsuarioAutenticado();
        Integer rol = resolverRolAutenticado();
        if (idUsuario == null && rol == null) {
            throw new SecurityException("Se requiere un operador autenticado para consultar sus notificaciones.");
        }
        log.info("REST: Petición GET /api/parametros/notificaciones/mias (usuario={}, rol={})", idUsuario, rol);
        return ResponseEntity.ok(notificacionService.obtenerAlertasPorUsuario(idUsuario, rol));
    }

    @Operation(summary = "Contar mis alertas no leídas", description = "Retorna el total de notificaciones no leídas del operador autenticado según su JWT")
    @GetMapping("/mias/no-leidas/count")
    public ResponseEntity<Map<String, Long>> contarMisNoLeidas() {
        Integer idUsuario = resolverIdUsuarioAutenticado();
        Integer rol = resolverRolAutenticado();
        if (idUsuario == null && rol == null) {
            throw new SecurityException("Se requiere un operador autenticado para consultar el contador de notificaciones.");
        }
        long total = notificacionService.contarNoLeidas(idUsuario, rol);
        return ResponseEntity.ok(Map.of("noLeidas", total));
    }

    @Operation(summary = "Marcar todas mis notificaciones como leídas", description = "Marca en lote todas las notificaciones no leídas pertenecientes al usuario o rol autenticado")
    @PatchMapping("/leer-todas")
    public ResponseEntity<Map<String, Integer>> marcarTodasComoLeidas() {
        Integer idUsuario = resolverIdUsuarioAutenticado();
        Integer rol = resolverRolAutenticado();
        if (idUsuario == null && rol == null) {
            throw new SecurityException("Se requiere un operador autenticado para marcar sus notificaciones como leídas.");
        }
        log.info("REST: Petición PATCH /api/parametros/notificaciones/leer-todas (usuario={}, rol={})", idUsuario, rol);
        int marcadas = notificacionService.marcarTodasComoLeidas(idUsuario, rol);
        return ResponseEntity.ok(Map.of("marcadas", marcadas));
    }

    @Operation(summary = "Obtener alertas activas por usuario y rol", description = "Retorna la lista unificada de notificaciones no leídas para un usuario y su respectivo rol")
    @GetMapping("/usuario/{usuarioDestino}/rol/{rolDestino}")
    public ResponseEntity<List<NotificacionDTO>> obtenerAlertasPorUsuario(
            @Parameter(description = "ID del usuario destinatario", required = true, example = "5")
            @PathVariable Integer usuarioDestino,
            @Parameter(description = "ID del rol destinatario", required = true, example = "4")
            @PathVariable Integer rolDestino) {
        Integer idAutenticado = resolverIdUsuarioAutenticado();
        Integer rolAutenticado = resolverRolAutenticado();
        if (idAutenticado != null || rolAutenticado != null) {
            if ((idAutenticado != null && !Objects.equals(idAutenticado, usuarioDestino))
                    || (rolAutenticado != null && !Objects.equals(rolAutenticado, rolDestino))) {
                log.warn("Acceso denegado (anti-IDOR): operador={} (rol={}) intentó consultar notificaciones de usuario={} (rol={})",
                        idAutenticado, rolAutenticado, usuarioDestino, rolDestino);
                throw new SecurityException("No tiene permisos para consultar notificaciones de otro usuario o rol.");
            }
        }
        log.info("REST: Petición GET /api/parametros/notificaciones/usuario/{}/rol/{}", usuarioDestino, rolDestino);
        List<NotificacionDTO> alertas = notificacionService.obtenerAlertasPorUsuario(usuarioDestino, rolDestino);
        return ResponseEntity.ok(alertas);
    }

    @Operation(summary = "Marcar notificación como leída", description = "Actualiza el estado de la notificación a leída con la fecha y hora actual")
    @PatchMapping("/{idNotificacion}/leer")
    public ResponseEntity<Void> marcarComoLeida(
            @Parameter(description = "ID único de la notificación", required = true, example = "101")
            @PathVariable Integer idNotificacion) {
        Integer idAutenticado = resolverIdUsuarioAutenticado();
        Integer rolAutenticado = resolverRolAutenticado();
        log.info("REST: Petición PATCH /api/parametros/notificaciones/{}/leer (operador={}, rol={})",
                idNotificacion, idAutenticado, rolAutenticado);
        if (idAutenticado != null || rolAutenticado != null) {
            notificacionService.marcarComoLeida(idNotificacion, idAutenticado, rolAutenticado);
        } else {
            notificacionService.marcarComoLeida(idNotificacion);
        }
        return ResponseEntity.ok().build();
    }

    private Integer resolverIdUsuarioAutenticado() {
        OperadorAutenticadoResolver resolver = operadorAutenticadoResolverProvider != null
                ? operadorAutenticadoResolverProvider.getIfAvailable()
                : null;
        return resolver != null
                ? resolver.resolverIdUsuario(null)
                : OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
    }

    private Integer resolverRolAutenticado() {
        OperadorAutenticadoResolver resolver = operadorAutenticadoResolverProvider != null
                ? operadorAutenticadoResolverProvider.getIfAvailable()
                : null;
        return resolver != null
                ? resolver.resolverRol(null)
                : OperadorAutenticadoResolver.resolverRolEstatico(null, null, null);
    }
}
