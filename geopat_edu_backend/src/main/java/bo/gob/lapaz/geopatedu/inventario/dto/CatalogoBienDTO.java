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
@Schema(description = "Datos informativos de un ítem del Catálogo Institucional de Bienes")
public class CatalogoBienDTO {

    @Schema(description = "ID único del ítem de catálogo", example = "1")
    private Integer idCatalogo;

    @Schema(description = "Código clasificador presupuestario / partida", example = "43110")
    private String codigoClasificador;

    @Schema(description = "Código de catálogo oficial del bien (alias normalizado)", example = "43110")
    private String codigoCatalogo;

    @Schema(description = "Nombre formal del bien", example = "Pupitre Unipersonal Escolar")
    private String nombreBien;

    @Schema(description = "Código de categoría", example = "1")
    private Integer categoria;

    @Schema(description = "Nombre legible de la categoría", example = "Mobiliario Escolar")
    private String nombreCategoria;

    @Schema(description = "Código de nivel escolar recomendado", example = "201")
    private Integer nivelRecomendado;

    @Schema(description = "Nivel educativo numérico recomendado (alias)", example = "201")
    private Integer nivelEducativo;

    @Schema(description = "Nombre descriptivo del nivel escolar recomendado", example = "Primaria")
    private String nombreNivelRecomendado;

    @Schema(description = "Descripción o ficha técnica general del bien", example = "Mesa pupitre de estructura metálica y tablero de melamina")
    private String descripcion;

    @Schema(description = "Descripción técnica estándar del clasificador (alias)", example = "Mesa pupitre de estructura metálica y tablero de melamina")
    private String descripcionEstandar;

    @Schema(description = "Estado de baja lógica del ítem de catálogo", example = "false")
    private Boolean marcaBaja;
}

