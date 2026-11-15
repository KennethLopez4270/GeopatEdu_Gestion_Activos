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
@Schema(description = "Datos para el registro de un nuevo ítem en el Catálogo Institucional de Bienes")
public class CatalogoBienCreateDTO {

    @Schema(description = "Código clasificador presupuestario / partida", example = "43110", requiredMode = Schema.RequiredMode.REQUIRED)
    private String codigoClasificador;

    @Schema(description = "Nombre formal del bien", example = "Pupitre Unipersonal Escolar", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreBien;

    @Schema(description = "Código de categoría (Concepto catálogo: Mobiliario, Computación, etc.)", example = "501", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer categoria;

    @Schema(description = "Código de nivel escolar recomendado (Concepto catálogo: Inicial, Primaria, Secundaria, General)", example = "201")
    private Integer nivelRecomendado;

    @Schema(description = "Descripción o ficha técnica general del bien", example = "Mesa pupitre de estructura metálica y tablero de melamina", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcion;

    @Schema(description = "ID del usuario creador", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioCreacion;
}

