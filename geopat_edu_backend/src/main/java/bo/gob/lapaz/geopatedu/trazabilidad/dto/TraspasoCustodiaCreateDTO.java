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
@Schema(description = "Solicitud de traspaso de custodia de bienes entre responsables (HU-11)")
public class TraspasoCustodiaCreateDTO {

    @Schema(description = "Lista de IDs de activos fijos a traspasar", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<Integer> idsActivos;

    @Schema(description = "ID del usuario custodio emisor actual", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioEmisor;

    @Schema(description = "ID del usuario custodio receptor propuesto", example = "12", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioReceptor;

    @Schema(description = "Coordenadas GPS del punto de entrega", example = "-16.500210,-68.132450")
    private String coordenadasGps;

    @Schema(description = "Motivo del traspaso de custodia", example = "Cambio de docente responsable de laboratorio")
    private String observaciones;
}

