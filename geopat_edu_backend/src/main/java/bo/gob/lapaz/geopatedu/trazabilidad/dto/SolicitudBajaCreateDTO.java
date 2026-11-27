package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Solicitud de baja definitiva por daño irreparable o pérdida (HU-12)")
public class SolicitudBajaCreateDTO {

    @JsonCreator
    public SolicitudBajaCreateDTO() {
    }

    @Schema(description = "ID del activo fijo a dar de baja", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idActivo;

    @Schema(description = "ID del usuario emisor solicitante", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioEmisor;

    @Schema(description = "Indica si el solicitante es el director custodio", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean esDirectorCustodio;

    @Schema(description = "Coordenadas GPS del lugar del reporte", example = "-16.500210,-68.132450")
    private String coordenadasGps;

    @Schema(description = "Detalle del siniestro, rotura o justificación técnica de baja", example = "Destrucción total de estructura por colapso de muro perimetral", requiredMode = Schema.RequiredMode.REQUIRED)
    private String observaciones;

    @Schema(description = "Fotografía obligatoria de respaldo técnico que evidencia el daño irreparable", requiredMode = Schema.RequiredMode.REQUIRED)
    private byte[] archivoFotografia;

    @Schema(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17)", example = "1")
    private Integer tipoBaja;
}

