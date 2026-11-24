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
@Schema(description = "Solicitud de creación o actualización de categoría de bienes (solo ADMIN_UBM)")
public class CategoriaBienRequestDTO {

    @Schema(description = "Descripción de la categoría (entre 3 y 120 caracteres)", example = "Equipamiento Audiovisual y Multimedia")
    private String descripcion;

    @Schema(description = "ID del usuario operador (opcional si se extrae del token Bearer JWT)", example = "1")
    private Integer usuarioOperador;
}
