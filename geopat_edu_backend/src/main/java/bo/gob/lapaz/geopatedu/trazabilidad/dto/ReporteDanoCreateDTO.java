package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para el reporte inicial de daño físico o deterioro de un activo en aula (Paso 1)")
public class ReporteDanoCreateDTO {

    @Schema(description = "ID del activo fijo dañado", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idActivo;

    @Schema(description = "ID del usuario que reporta el daño (Conserje, Secretaría o Director)", example = "6", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioReporto;

    @Schema(description = "Nuevo estado físico constatado (2=Regular, 3=Malo, 4=Irreparable)", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nuevoEstadoFisico;

    @Schema(description = "Indica si el activo sigue operativo en aula", example = "false", requiredMode = Schema.RequiredMode.REQUIRED)
    private Boolean esOperativo;

    @Schema(description = "Descripción detallada del daño o desperfecto observado", example = "Estructura metálica fracturada y tablero astillado en aula 101", requiredMode = Schema.RequiredMode.REQUIRED)
    private String observacion;

    @Schema(description = "Evidencia fotográfica obligatoria en formato DataURL o Base64", requiredMode = Schema.RequiredMode.REQUIRED)
    private String evidenciaFoto;

    @Schema(description = "Indica si el usuario que reporta es el custodio nominal asignado al activo")
    private Boolean esDirectorCustodio;

    @Schema(description = "Contenido binario opcional del archivo PDF del expediente escaneado")
    private byte[] archivoExpedientePdf;

    @Schema(description = "Nombre original del archivo PDF del expediente escaneado", example = "informe_rotura.pdf")
    private String nombreArchivoExpedientePdf;

    @Schema(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17)", example = "1")
    private Integer tipoBaja;
}

