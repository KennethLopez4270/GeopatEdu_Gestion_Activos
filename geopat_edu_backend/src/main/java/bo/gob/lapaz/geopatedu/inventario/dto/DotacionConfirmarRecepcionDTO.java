package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Confirmación y firma de recepción de dotación por el Director")
public class DotacionConfirmarRecepcionDTO {

    @Schema(description = "ID del Director de la Unidad Educativa", example = "4")
    private Integer usuarioDirector;

    @Schema(description = "Documento escaneado o foto en formato Base64 con la firma de recepción")
    private String actaFirmadaBase64;
}

