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
@Schema(description = "Datos para la gestión de un activo en aula por el director o secretaría")
public class GestionAulaDTO {

    @Schema(description = "Código del nuevo estado físico (1: Bueno, 2: Regular, 3: Malo, 4: Irreparable)", example = "1")
    private Integer estadoFisico;

    @Schema(description = "Indica si el activo está operativo para uso de los estudiantes", example = "true")
    private Boolean esOperativo;

    @Schema(description = "ID del nuevo ambiente escolar asignado", example = "2")
    private Integer idAmbiente;

    @Schema(description = "Observación o justificativo del cambio de estado o reubicación", example = "Reubicado al Aula 102 por redistribución de mobiliario")
    private String observacion;

    @Schema(description = "ID del usuario que realiza la modificación", example = "4")
    private Integer idUsuario;

    @Schema(description = "Evidencia fotográfica en base64 (Data URI) o ruta", example = "data:image/jpeg;base64,...")
    private String evidenciaFoto;

    @Schema(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17) cuando se cataloga como Irreparable / Para Baja", example = "1")
    private Integer tipoBaja;
}

