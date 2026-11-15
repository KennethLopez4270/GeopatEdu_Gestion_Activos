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
@Schema(description = "Datos para homologar un bien histórico hacia activo fijo oficial y generar trazabilidad")
public class HomologacionItemDTO {

    @Schema(description = "ID del activo histórico en registro_historico_activo", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idHistoricoActivo;

    @Schema(description = "ID del ítem en catalogo_bienes", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idCatalogo;

    @Schema(description = "Código patrimonial oficial (opcional, si es nulo se autogenera)", example = "GAMLP-ACT-2026-0001")
    private String codigoPatrimonial;

    @Schema(description = "ID del ambiente donde se ubica el bien", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idAmbiente;

    @Schema(description = "ID del usuario custodio legal (ej. Director de la U.E.)", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioCustodio;

    @Schema(description = "Código del estado físico del activo", example = "701", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer estadoFisico;

    @Schema(description = "ID del usuario técnico UBM que ejecuta la homologación", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioEjecutor;
}

