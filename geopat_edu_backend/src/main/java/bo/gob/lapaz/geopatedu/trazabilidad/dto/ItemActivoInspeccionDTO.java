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
@Schema(description = "Detalle de verificación de un activo fijo durante la inspección física in situ")
public class ItemActivoInspeccionDTO {

    @Schema(description = "ID del activo fijo inspeccionado", example = "1")
    private Integer idActivo;

    @Schema(description = "Código del estado físico constatado (1=Bueno, 2=Regular, 3=Malo, 4=Irreparable)", example = "1")
    private Integer estadoFisico;

    @Schema(description = "Indica si el activo continúa operativo para uso escolar", example = "true")
    private Boolean esOperativo;

    @Schema(description = "Indica si el activo fue constatado físicamente presente en el aula", example = "true")
    private Boolean presente;

    @Schema(description = "Observaciones específicas del bien durante la inspección", example = "Estructura metálica en buen estado")
    private String observacion;
}

