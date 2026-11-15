package bo.gob.lapaz.geopatedu.parametros.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO representativo de un concepto o parámetro del catálogo central")
public class ConceptoDTO {

    @Schema(description = "Identificador único del concepto", example = "1")
    private Integer conceptoId;

    @Schema(description = "Identificador del grupo o catálogo", example = "10")
    private Integer grupoId;

    @Schema(description = "Código numérico asignado dentro del grupo", example = "1")
    private Integer codigo;

    @Schema(description = "Descripción textual del concepto", example = "Mobiliario Escolar")
    private String descripcion;
}
