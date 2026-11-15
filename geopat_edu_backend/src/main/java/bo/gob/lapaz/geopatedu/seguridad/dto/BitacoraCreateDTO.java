package bo.gob.lapaz.geopatedu.seguridad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO de solicitud para registrar un nuevo evento en la bitácora inmutable de auditoría")
public class BitacoraCreateDTO {

    @Schema(description = "ID del usuario responsable de la acción", example = "1")
    private Integer idUsuario;

    @Schema(description = "Descripción de la acción realizada", example = "REGISTRO_ACTIVO_FIJO")
    private String accionRealizada;

    @Schema(description = "Tipo de acción estandarizada", example = "CREACION")
    private String accion;

    @Schema(description = "Nombre de la tabla afectada", example = "activos_fijos")
    private String tablaAfectada;

    @Schema(description = "ID del registro afectado en la entidad", example = "10")
    private Integer idRegistroAfectado;

    @Schema(description = "Detalle estructurado o forense del cambio realizado")
    private String detalleCambio;

    @Schema(description = "Dirección IP de origen", example = "192.168.1.100")
    private String ipOrigen;

    @Schema(description = "Coordenadas GPS de captura o ubicación", example = "-16.50009,-68.15002")
    private String coordenadasGps;

    @Schema(description = "Código UUID de respaldo documental o transacción asociada", example = "550e8400-e29b-41d4-a716-446655440000")
    private String codigoUuidRespaldo;
}
