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
@Schema(description = "Detalle del activo fijo validado y congelado en una Declaración Jurada")
public class DetalleDeclaracionActivoDTO {

    @Schema(description = "ID del detalle en la declaración jurada", example = "1")
    private Integer idDetalleDeclaracion;

    @Schema(description = "ID del activo fijo", example = "1")
    private Integer idActivo;

    @Schema(description = "Código patrimonial oficial del activo", example = "PAT-2026-00001")
    private String codigoPatrimonial;

    @Schema(description = "Nombre oficial del bien según catálogo", example = "Pupitre Unipersonal Escolar")
    private String nombreBien;

    @Schema(description = "Código de estado físico congelado al momento exacto de la firma digital", example = "701")
    private Integer estadoFisicoAlFirmar;

    @Schema(description = "Estado de operatividad congelado al momento exacto de la firma digital", example = "true")
    private Boolean esOperativoAlFirmar;
}

