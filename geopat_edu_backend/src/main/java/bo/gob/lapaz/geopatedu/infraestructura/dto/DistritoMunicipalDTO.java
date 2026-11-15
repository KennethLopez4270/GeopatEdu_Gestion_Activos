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
@Schema(description = "DTO de Distrito Municipal territorial")
public class DistritoMunicipalDTO {

    @Schema(description = "Identificador único del distrito", example = "1")
    private Integer idDistrito;

    @Schema(description = "Número del distrito municipal", example = "1")
    private Integer numeroDistrito;

    @Schema(description = "ID de la subalcaldía a la que pertenece", example = "1")
    private Integer idSubalcaldia;

    @Schema(description = "Nombre de la subalcaldía", example = "Subalcaldía Centro")
    private String nombreSubalcaldia;
}

