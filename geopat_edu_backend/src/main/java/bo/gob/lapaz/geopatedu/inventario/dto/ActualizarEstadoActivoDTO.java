package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para la actualización del estado físico, operatividad y evidencia fotográfica del activo")
public class ActualizarEstadoActivoDTO {

    @Schema(description = "Código del nuevo estado físico (1: Bueno, 2: Regular, 3: Malo, 4: Irreparable)", example = "3")
    private Integer estadoFisico;

    @Schema(description = "Indica si el activo se encuentra operativo para el uso pedagógico", example = "false")
    private Boolean esOperativo;

    @Schema(description = "Observaciones técnicas o motivo del deterioro reportado", example = "Estructura metálica fisurada y tablero desprendido")
    private String observacion;

    @Schema(description = "Evidencia fotográfica en base64 (Data URI) o ruta", example = "data:image/jpeg;base64,...")
    private String evidenciaFoto;

    @Schema(description = "ID del usuario que realiza la modificación", example = "5")
    private Integer idUsuario;

    @Schema(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17) si aplica", example = "1")
    private Integer tipoBaja;
}

