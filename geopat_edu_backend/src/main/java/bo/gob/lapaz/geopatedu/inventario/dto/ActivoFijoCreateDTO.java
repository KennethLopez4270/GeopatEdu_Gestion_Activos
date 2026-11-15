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
@Schema(description = "Datos para el registro individual de un Activo Fijo patrimonial")
public class ActivoFijoCreateDTO {

    @Schema(description = "Código patrimonial único oficial", example = "PAT-2026-00001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String codigoPatrimonial;

    @Schema(description = "Código de origen de adquisición (Concepto catálogo: Compra GAMLP, Donación, etc.)", example = "601", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer origenAdquisicion;

    @Schema(description = "Código de estado físico (Concepto catálogo: Bueno, Regular, Malo, Irreparable)", example = "701", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer estadoFisico;

    @Schema(description = "Indica si el activo se encuentra plenamente operativo para su uso", example = "true", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private Boolean esOperativo;

    @Schema(description = "ID del usuario custodio responsable actual", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioCustodio;

    @Schema(description = "Código de estado legal (Concepto catálogo: Activo, En Baja, En Transferencia)", example = "801", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer estadoLegal;

    @Schema(description = "ID del ambiente donde se ubica físicamente el activo", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idAmbiente;

    @Schema(description = "ID del ítem correspondiente en el Catálogo de Bienes", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idCatalogo;

    @Schema(description = "ID del usuario que registra el activo", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioCreacion;
}

