package bo.gob.lapaz.geopatedu.migracion.dto;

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
@Schema(description = "Datos de un bien individual extraído de planillas históricas de inventario")
public class ItemHistoricoCreateDTO {

    @Schema(description = "Descripción original textual del bien en el inventario heredado", example = "Pupitre bipersonal de madera cedro", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcionOriginal;

    @Schema(description = "Estado físico original reportado en la planilla", example = "Regular", requiredMode = Schema.RequiredMode.REQUIRED)
    private String estadoOriginal;

    @Schema(description = "Referencia de donación o dotación original", example = "Donación Directa 2018", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dotacionOriginal;

    @Schema(description = "Ubicación original dentro del establecimiento", example = "Aula 3 - Piso 2", requiredMode = Schema.RequiredMode.REQUIRED)
    private String ubicacionOriginal;

    @Schema(description = "Observaciones adicionales registradas en Excel", example = "Presenta raspaduras en el tablero")
    private String observacionesExcel;

    @Schema(description = "Lista de códigos antiguos o stickers asociados al bien")
    private List<CodigoAntiguoDTO> codigosAntiguos;

    @Schema(description = "ID opcional del bien del catálogo municipal asignado para homologación", example = "12")
    private Integer idCatalogoBien;
}

