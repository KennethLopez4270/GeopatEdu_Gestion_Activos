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
@Schema(description = "Homologación o asignación de ítem de catálogo a un bien de incorporación")
public class CatalogacionDetalleDTO {

    @Schema(description = "ID del ítem en detalle_activos_incorporacion", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idDetalleInc;

    @Schema(description = "ID del ítem asignado en catalogo_bienes", example = "5", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idCatalogo;

    @Schema(description = "Código patrimonial personalizado opcional asignado por UBM", example = "GAMLP-ACT-2026-0001")
    private String codigoPatrimonial;
}

