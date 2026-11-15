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
@Schema(description = "Detalle opcional de ítem para dotación de activos")
public class DotacionItemDetalleDTO {

    @Schema(description = "Descripción puntual del bien")
    private String descripcion;

    @Schema(description = "Marca comercial")
    private String marca;

    @Schema(description = "Modelo")
    private String modelo;

    @Schema(description = "Color")
    private String color;

    @Schema(description = "Número de serie de fábrica")
    private String serie;
}

