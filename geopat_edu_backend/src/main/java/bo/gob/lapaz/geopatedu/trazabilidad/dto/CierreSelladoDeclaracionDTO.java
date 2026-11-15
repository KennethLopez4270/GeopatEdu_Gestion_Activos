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
@Schema(description = "Datos para el registro y sellado físico escaneado de una Declaración Jurada")
public class CierreSelladoDeclaracionDTO {

    @Schema(description = "ID del usuario (Director o Técnico) que sube y consolida el documento sellado", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioEjecutor;

    @Schema(description = "Documento PDF sellado y firmado físicamente escaneado en formato binario", requiredMode = Schema.RequiredMode.REQUIRED)
    private byte[] documentoSellado;
}

