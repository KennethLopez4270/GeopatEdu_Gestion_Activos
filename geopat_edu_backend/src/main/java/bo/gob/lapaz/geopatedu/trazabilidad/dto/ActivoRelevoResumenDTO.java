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
@Schema(description = "Resumen del activo incluido en el padrón de relevo de custodia escolar")
public class ActivoRelevoResumenDTO {

    @Schema(description = "ID del activo fijo", example = "101")
    private Integer idActivo;

    @Schema(description = "Código patrimonial institucional", example = "PAT-2026-0045")
    private String codigoPatrimonial;

    @Schema(description = "Nombre o denominación del bien", example = "Pupitre bipersonal de madera")
    private String nombreBien;

    @Schema(description = "Ambiente o aula donde se encuentra ubicado", example = "Aula 3A Primaria")
    private String nombreAmbiente;

    @Schema(description = "Código de estado físico (1=Bueno, 2=Regular, 3=Malo, 4=Irreparable)", example = "3")
    private Integer estadoFisico;

    @Schema(description = "Descripción legible del estado físico", example = "Malo")
    private String estadoFisicoDesc;

    @Schema(description = "Estado legal patrimonial (1=Operativo, 2=Pendiente relevo, 3=Congelado por trámite de baja)", example = "3")
    private Integer estadoLegal;

    @Schema(description = "Indica si el activo tiene un trámite de baja preventivo en curso (estados 1, 3 o 5)", example = "true")
    private Boolean enTramiteBaja;
}
