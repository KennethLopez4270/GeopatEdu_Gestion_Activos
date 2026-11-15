package bo.gob.lapaz.geopatedu.migracion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos informativos de la vinculación entre un activo histórico y un activo patrimonial moderno")
public class ActivoHistoricoDTO {

    @Schema(description = "ID único de la vinculación", example = "1")
    private Integer idActivoHistorico;

    @Schema(description = "ID del activo histórico", example = "10")
    private Integer idHistoricoActivo;

    @Schema(description = "Descripción original del bien en planillas históricas", example = "Pupitre bipersonal de madera cedro")
    private String descripcionOriginal;

    @Schema(description = "ID del activo fijo oficial en el padrón", example = "45")
    private Integer idActivo;

    @Schema(description = "Código patrimonial oficial asignado", example = "PAT-2026-00045")
    private String codigoPatrimonial;

    @Schema(description = "Fecha y hora en que se efectuó la vinculación", example = "2026-03-22T11:15:00")
    private LocalDateTime fechaVinculacion;
}

