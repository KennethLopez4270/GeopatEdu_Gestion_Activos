package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/parametros/notificaciones")
@RequiredArgsConstructor
@Tag(name = "Parámetros - Notificaciones", description = "Gestión del buzón de alertas y avisos del sistema")
public class NotificacionController {

    private final NotificacionService notificacionService;

    @Operation(summary = "Obtener alertas activas por usuario y rol", description = "Retorna la lista unificada de notificaciones no leídas para un usuario y su respectivo rol")
    @GetMapping("/usuario/{usuarioDestino}/rol/{rolDestino}")
    public ResponseEntity<List<NotificacionDTO>> obtenerAlertasPorUsuario(
            @Parameter(description = "ID del usuario destinatario", required = true, example = "5")
            @PathVariable Integer usuarioDestino,
            @Parameter(description = "ID del rol destinatario", required = true, example = "4")
            @PathVariable Integer rolDestino) {
        log.info("REST: Petición GET /api/parametros/notificaciones/usuario/{}/rol/{}", usuarioDestino, rolDestino);
        List<NotificacionDTO> alertas = notificacionService.obtenerAlertasPorUsuario(usuarioDestino, rolDestino);
        return ResponseEntity.ok(alertas);
    }

    @Operation(summary = "Marcar notificación como leída", description = "Actualiza el estado de la notificación a leída con la fecha y hora actual")
    @PatchMapping("/{idNotificacion}/leer")
    public ResponseEntity<Void> marcarComoLeida(
            @Parameter(description = "ID único de la notificación", required = true, example = "101")
            @PathVariable Integer idNotificacion) {
        log.info("REST: Petición PATCH /api/parametros/notificaciones/{}/leer", idNotificacion);
        notificacionService.marcarComoLeida(idNotificacion);
        return ResponseEntity.ok().build();
    }
}
