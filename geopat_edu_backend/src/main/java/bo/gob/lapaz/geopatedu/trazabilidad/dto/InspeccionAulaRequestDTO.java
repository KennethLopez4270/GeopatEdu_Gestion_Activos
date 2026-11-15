package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Solicitud de inspección física in situ de un ambiente escolar con validación georreferenciada")
public class InspeccionAulaRequestDTO {

    @Schema(description = "ID del ambiente o aula a inspeccionar", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idAmbiente;

    @Schema(description = "ID opcional de la Unidad Educativa", example = "1")
    private Integer idUe;

    @Schema(description = "ID del funcionario inspector (Director, Secretaría o Conserje)", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuario;

    @Schema(description = "Latitud GPS capturada in situ", example = "-16.4955", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double latitud;

    @Schema(description = "Longitud GPS capturada in situ", example = "-68.1190", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double longitud;

    @Schema(description = "Observaciones o dictamen general de la inspección física", example = "Inspección regular de inicio de bimestre en Aula 101")
    private String observaciones;

    @Schema(description = "Lista de activos físicos verificados en el aula")
    private List<ItemActivoInspeccionDTO> activos;
}

