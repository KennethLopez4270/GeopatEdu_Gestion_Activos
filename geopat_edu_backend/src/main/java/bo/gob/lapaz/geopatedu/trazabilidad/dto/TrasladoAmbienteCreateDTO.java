package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Solicitud de traslado interno de activo entre ambientes de un mismo edificio escolar (HU-10)")
public class TrasladoAmbienteCreateDTO {

    @JsonCreator
    public TrasladoAmbienteCreateDTO() {
    }

    @Schema(description = "ID del activo fijo individual a trasladar", example = "1")
    private Integer idActivo;

    @Schema(description = "Lista de IDs de activos fijos para traslados múltiples", example = "[1, 2, 3]")
    private List<Integer> idsActivos;

    @Schema(description = "ID del ambiente o aula de destino", example = "3", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idAmbienteDestino;

    @Schema(description = "ID del usuario que solicita o ejecuta el traslado", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioSolicitante;

    @Schema(description = "Indica si quien ejecuta el traslado es el director custodio (true) o personal administrativo (false)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean esDirectorCustodio;

    @Schema(description = "Coordenadas GPS del traslado", example = "-16.500210,-68.132450")
    private String coordenadasGps;

    @Schema(description = "Motivo o justificación del traslado", example = "Reubicación por remodelación del aula")
    private String observaciones;
}

