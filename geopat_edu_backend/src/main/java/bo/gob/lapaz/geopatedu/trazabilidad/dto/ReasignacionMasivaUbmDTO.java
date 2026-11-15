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
@Schema(description = "Datos para reasignación masiva institucional de custodia por cambio de director (HU-11)")
public class ReasignacionMasivaUbmDTO {

    @Schema(description = "ID del edificio escolar donde opera el colegio", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idSieInfraestructura;

    @Schema(description = "ID del director saliente o custodio anterior", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioAnterior;

    @Schema(description = "ID del nuevo director o nuevo custodio responsable", example = "15", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nuevoUsuarioCustodio;

    @Schema(description = "ID del funcionario UBM que autoriza la reasignación masiva", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioAutorizadorUbm;

    @Schema(description = "Número o código de resolución administrativa de respaldo", example = "RES-ADM-UBM-2026-045", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nroResolucionRespaldo;

    @Schema(description = "Documento administrativo sellado de respaldo en formato PDF (byte array)", requiredMode = Schema.RequiredMode.REQUIRED)
    private byte[] documentoRespaldoSellado;

    @Schema(description = "Observaciones o justificativo del cambio de director", example = "Cambio de autoridad por memorándum de la Dirección Distrital")
    private String observaciones;
}

