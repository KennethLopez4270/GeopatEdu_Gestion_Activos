package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Dictamen de validación o devolución de la UBM sobre el cierre anual")
public class ValidacionUbmDeclaracionDTO {

    @Schema(description = "ID del usuario Administrador UBM", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioUbm;

    @Schema(description = "Indica si el cierre anual es aprobado y archivado oficialmente", example = "true")
    private boolean aprobado;

    @Schema(description = "Dictamen técnico o fundamentación de la UBM", example = "Cierre anual validado conforme a normativa")
    private String dictamenUbm;
}

