package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Solicitud para validación de geocerca perimetral GPS de una infraestructura escolar")
public class ValidacionGpsRequestDTO {

    @Schema(description = "ID de la infraestructura educativa a validar", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idSieInfraestructura;

    @Schema(description = "Latitud actual reportada por el dispositivo móvil o técnico", example = "-16.500210", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double latitud;

    @Schema(description = "Longitud actual reportada por el dispositivo móvil o técnico", example = "-68.132450", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double longitud;
}

