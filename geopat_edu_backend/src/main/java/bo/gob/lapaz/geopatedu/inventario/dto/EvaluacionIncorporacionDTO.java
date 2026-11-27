package bo.gob.lapaz.geopatedu.inventario.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Dictamen de evaluación técnica UBM para trámite de incorporación de bienes (HU-06)")
public class EvaluacionIncorporacionDTO {

    @JsonCreator
    public EvaluacionIncorporacionDTO() {
    }

    @Schema(description = "ID del usuario evaluador técnico UBM", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioEvaluadorUbm;

    @Schema(description = "Indica si la solicitud fue aprobada (true) u observada/rechazada (false)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean aprobado;

    @Schema(description = "Observación o justificación del dictamen técnico", example = "Documentación completa y bienes homologados conforme a catálogo")
    private String observacion;

    @Schema(description = "Lista de catalogaciones asignadas por UBM a cada bien del lote (requerido si es aprobado)")
    private List<CatalogacionDetalleDTO> catalogaciones;
}

