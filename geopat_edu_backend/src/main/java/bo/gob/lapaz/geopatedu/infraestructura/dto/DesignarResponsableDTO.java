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
@Schema(description = "Datos para designar la Unidad Educativa responsable de bienes compartidos")
public class DesignarResponsableDTO {

    @Schema(description = "ID de la Unidad Educativa a designar como responsable", example = "1")
    private Integer idUeResponsable;

    @Schema(description = "ID del usuario UBM que ejecuta la designación", example = "1")
    private Integer usuarioUbm;

    @Schema(description = "Justificación u observaciones del cambio", example = "Designación oficial por Resolución UBM")
    private String observaciones;
}
