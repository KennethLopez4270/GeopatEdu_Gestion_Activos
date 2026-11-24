package bo.gob.lapaz.geopatedu.parametros.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Categoría de bienes muebles del clasificador municipal (conceptos grupo_id = 6)")
public class CategoriaBienDTO {

    @Schema(description = "Identificador único del registro en conceptos", example = "26")
    private Integer conceptoId;

    @Schema(description = "Código correlativo de categoría dentro del grupo 6", example = "1")
    private Integer codigo;

    @Schema(description = "Descripción oficial de la categoría", example = "Mobiliario Escolar y de Oficina")
    private String descripcion;

    @Schema(description = "Cantidad de bienes activos en catalogo_bienes asociados a esta categoría", example = "8")
    private Long totalBienesCatalogo;

    @Schema(description = "Indica si es la categoría base protegida que rige el cálculo de déficit de mobiliario (código 1)", example = "true")
    private Boolean esCategoriaProtegida;
}
