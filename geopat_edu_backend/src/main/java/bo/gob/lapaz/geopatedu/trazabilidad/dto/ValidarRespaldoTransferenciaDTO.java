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
@Schema(description = "Datos para la revisión y validación UBM del acta firmada de transferencia entre U.E.")
public class ValidarRespaldoTransferenciaDTO {

    @Schema(description = "Decisión administrativa UBM: APROBAR u OBSERVAR", example = "APROBAR", required = true)
    private String decision;

    @Schema(description = "Motivo de la observación (obligatorio si decision es OBSERVAR)", example = "Falta firma y sello del Director de la U.E. Destino.")
    private String observacion;
}
