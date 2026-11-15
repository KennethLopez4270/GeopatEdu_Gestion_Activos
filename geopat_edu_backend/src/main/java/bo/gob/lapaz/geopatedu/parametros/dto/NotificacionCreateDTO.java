package bo.gob.lapaz.geopatedu.parametros.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO de solicitud para creación de una nueva notificación")
public class NotificacionCreateDTO {

    @Schema(description = "ID del usuario destinatario (opcional si es para rol)", example = "10")
    private Integer usuarioDestino;

    @Schema(description = "ID del rol destinatario (opcional si es para usuario específico)", example = "4")
    private Integer rolDestino;

    @Schema(description = "Código de tipo de notificación", example = "2")
    private Integer tipoNotificacion;

    @Schema(description = "Título de la alerta", example = "Nuevo Movimiento de Activo")
    private String tituloAlerta;

    @Schema(description = "Mensaje detallado", example = "Se requiere validación de recepción para el activo #12.")
    private String mensajeAlerta;
}
