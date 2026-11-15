package bo.gob.lapaz.geopatedu.migracion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Código legado o correlativo histórico asociado al activo")
public class CodigoAntiguoDTO {

    @Schema(description = "ID único del código antiguo", example = "1")
    private Integer idCodigoAntiguo;

    @Schema(description = "Tipo de código (Concepto catálogo: Código Sticker Anterior, Código Placa Metálica, etc.)", example = "901", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer tipoCodigo;

    @Schema(description = "Valor alfanumérico o serial del código antiguo", example = "GAMLP-2015-8832", requiredMode = Schema.RequiredMode.REQUIRED)
    private String valorCodigo;
}

