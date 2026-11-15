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
@Schema(description = "DTO de Subalcaldía municipal")
public class SubalcaldiaDTO {

    @Schema(description = "Identificador único de la subalcaldía", example = "1")
    private Integer idSubalcaldia;

    @Schema(description = "Nombre oficial de la subalcaldía", example = "Subalcaldía Centro")
    private String nombreSubalcaldia;
}

