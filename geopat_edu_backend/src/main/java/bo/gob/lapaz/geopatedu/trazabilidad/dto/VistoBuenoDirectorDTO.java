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
@Schema(description = "Dictamen del Director Escolar sobre el reporte de daño (Paso 2)")
public class VistoBuenoDirectorDTO {

    @Schema(description = "ID del usuario Director que evalúa el daño", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioDirector;

    @Schema(description = "Acción tomada por el Director: 'REPARAR_EN_COLEGIO' o 'SOLICITAR_BAJA_UBM'", example = "SOLICITAR_BAJA_UBM", requiredMode = Schema.RequiredMode.REQUIRED)
    private String accion;

    @Schema(description = "Observaciones o justificativo técnico del Director", example = "Verificado in situ; daño estructural irreversible no reparable con recursos escolares.")
    private String observacionesDirectivas;

    @Schema(description = "Contenido binario opcional del archivo PDF del expediente escaneado a adjuntar o reemplazar")
    private byte[] archivoExpedientePdf;

    @Schema(description = "Nombre original del archivo PDF del expediente escaneado", example = "expediente_baja_final.pdf")
    private String nombreArchivoExpedientePdf;

    @Schema(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17)", example = "1")
    private Integer tipoBaja;

    @Schema(description = "Nuevo estado físico resultante tras reparación en colegio (1=Bueno, 2=Regular por defecto, 3=Malo; 4=Irreparable no permitido)", example = "2")
    private Integer nuevoEstadoFisico;
}

