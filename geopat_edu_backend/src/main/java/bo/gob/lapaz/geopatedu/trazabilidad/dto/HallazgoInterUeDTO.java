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
@Schema(description = "Solicitud de registro de hallazgo de activo perteneciente a otra Unidad Educativa durante inspección GPS")
public class HallazgoInterUeDTO {

    @Schema(description = "ID del activo fijo hallado", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idActivo;

    @Schema(description = "ID del funcionario que reporta el hallazgo", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioReporto;

    @Schema(description = "ID del ambiente donde fue encontrado físicamente", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idAmbienteDondeSeEncontro;

    @Schema(description = "Latitud GPS capturada al momento del hallazgo", example = "-16.4955", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double latitud;

    @Schema(description = "Longitud GPS capturada al momento del hallazgo", example = "-68.1190", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double longitud;

    @Schema(description = "Observaciones o detalle de la constatación in situ", example = "Bien encontrado en depósito auxiliar sin registro de traslado previo")
    private String observacion;
}

