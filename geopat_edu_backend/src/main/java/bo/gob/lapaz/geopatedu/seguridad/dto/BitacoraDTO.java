package bo.gob.lapaz.geopatedu.seguridad.dto;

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
@Schema(description = "Registro inmutable de trazabilidad y auditoría")
public class BitacoraDTO {

    @Schema(description = "Identificador único secuencial del log", example = "501")
    private Integer idLog;

    @Schema(description = "ID del usuario responsable", example = "1")
    private Integer idUsuario;

    @Schema(description = "Nombre completo del usuario responsable", example = "Gonzalo Alarcón Quiroga")
    private String nombreUsuario;

    @Schema(description = "Rol del usuario ejecutor (1..6)", example = "1")
    private Integer rolUsuario;

    @Schema(description = "Descripción del rol ejecutor", example = "Administrador Central UBM")
    private String rolDescripcion;

    @Schema(description = "Tipo de acción estandarizada", example = "RESOLUCION_UBM")
    private String accion;

    @Schema(description = "Acción o evento ejecutado", example = "RESOLUCION_BAJA_APROBADA")
    private String accionRealizada;

    @Schema(description = "Tabla o entidad de base de datos afectada", example = "activos_fijos")
    private String tablaAfectada;

    @Schema(description = "ID del registro afectado en la base de datos", example = "10")
    private Integer idRegistroAfectado;

    @Schema(description = "Detalle técnico estructurado o resumen del cambio")
    private String detalleCambio;

    @Schema(description = "IP de origen de la solicitud", example = "192.168.1.100")
    private String ipOrigen;

    @Schema(description = "Coordenadas GPS registradas", example = "-16.50009,-68.15002")
    private String coordenadasGps;

    @Schema(description = "Código UUID de respaldo", example = "550e8400-e29b-41d4-a716-446655440000")
    private String codigoUuidRespaldo;

    @Schema(description = "Fecha y hora exacta de registro del evento")
    private LocalDateTime fechaHora;
}
