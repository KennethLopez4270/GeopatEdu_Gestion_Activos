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
@Schema(description = "Tipo o motivo oficial de baja patrimonial (conceptos grupo_id = 17)")
public class TipoBajaDTO {

    @Schema(description = "ID interno del concepto", example = "84")
    private Integer conceptoId;

    @Schema(description = "Código correlativo 1..N del tipo de baja", example = "1")
    private Integer codigo;

    @Schema(description = "Descripción del motivo de baja patrimonial", example = "Deterioro o Desgaste Irreparable")
    private String descripcion;

    @Schema(description = "Cantidad de activos registrados con este tipo de baja", example = "3")
    private Long totalActivosConTipoBaja;
}
