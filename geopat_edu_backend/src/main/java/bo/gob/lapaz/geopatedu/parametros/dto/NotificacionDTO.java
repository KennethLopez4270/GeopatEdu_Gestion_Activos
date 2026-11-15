package bo.gob.lapaz.geopatedu.parametros.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO representativo de una notificación o alerta del sistema")
public class NotificacionDTO {

    @Schema(description = "Identificador único de la notificación", example = "101")
    private Integer idNotificacion;

    @Schema(description = "ID del usuario destinatario (si es directa)", example = "5")
    private Integer usuarioDestino;

    @Schema(description = "Nombre completo del usuario destinatario nominal", example = "Víctor Hugo Morales")
    private String nombreUsuarioDestino;

    @Schema(description = "ID del rol destinatario (si es grupal)", example = "4")
    private Integer rolDestino;

    @Schema(description = "Tipo de notificación según catálogo", example = "1")
    private Integer tipoNotificacion;

    @Schema(description = "Título de la alerta", example = "Solicitud de Dotación Aprobada")
    private String tituloAlerta;

    @Schema(description = "Mensaje detallado de la alerta", example = "La solicitud #45 ha sido aprobada por la DDE.")
    private String mensajeAlerta;

    @Schema(description = "Estado de lectura de la notificación", example = "false")
    private Boolean leido;

    @Schema(description = "Fecha y hora de emisión")
    private LocalDateTime fechaEmision;
}
