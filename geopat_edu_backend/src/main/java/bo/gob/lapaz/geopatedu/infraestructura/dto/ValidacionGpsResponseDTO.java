package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Respuesta del análisis de geocerca perimetral GPS")
public class ValidacionGpsResponseDTO {

    @Schema(description = "ID de la infraestructura educativa evaluada", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de la infraestructura evaluada", example = "SIE-INF-001")
    private String codigoSieInfraestructura;

    @Schema(description = "Indica si las coordenadas GPS están contenidas dentro del polígono delimitado", example = "true")
    private Boolean dentroDelPerimetro;

    @Schema(description = "Mensaje informativo o causa en caso de hallarse fuera del perímetro", example = "Ubicación verificada dentro del perímetro escolar")
    private String mensaje;

    @Schema(description = "Distancia en metros calculada respecto al centroide del predio", example = "12.5")
    private Double distanciaMetros;

    @Schema(description = "Polígono perimetral en formato WKT", example = "POLYGON((-68.12 -16.49, ...))")
    private String poligonoWkt;

    @Schema(description = "Latitud del centroide del predio escolar", example = "-16.4955")
    private Double centroideLat;

    @Schema(description = "Longitud del centroide del predio escolar", example = "-68.1190")
    private Double centroideLng;
}

