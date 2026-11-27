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
@Schema(description = "Datos para actualizar un ítem existente del Catálogo Institucional de Bienes")
public class CatalogoBienUpdateDTO {

    @Schema(description = "Código clasificador presupuestario / partida", example = "43110", requiredMode = Schema.RequiredMode.REQUIRED)
    private String codigoClasificador;

    @Schema(description = "Nombre formal del bien", example = "Pupitre Unipersonal Escolar", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreBien;

    @Schema(description = "Código de categoría (Grupo 6)", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer categoria;

    @Schema(description = "Código de nivel escolar recomendado (1=Inicial..5=Alternativa, null=General)", example = "2")
    private Integer nivelRecomendado;

    @Schema(description = "Descripción o ficha técnica general del bien", example = "Mesa pupitre de estructura metálica y tablero de melamina", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcion;

    @Schema(description = "ID del usuario UBM que realiza la modificación", example = "1")
    private Integer usuarioModificacion;
}
