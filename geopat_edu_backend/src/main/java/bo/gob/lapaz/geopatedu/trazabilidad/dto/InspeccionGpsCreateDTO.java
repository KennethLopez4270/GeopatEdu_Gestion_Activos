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
@Schema(description = "Datos para el registro de inspección física in situ con validación georreferenciada (HU-08)")
public class InspeccionGpsCreateDTO {

    @Schema(description = "ID del activo fijo a inspeccionar", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idActivo;

    @Schema(description = "ID del usuario inspector o técnico UBM", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioInspector;

    @Schema(description = "Latitud GPS capturada in situ", example = "-16.500210", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double latitud;

    @Schema(description = "Longitud GPS capturada in situ", example = "-68.132450", requiredMode = Schema.RequiredMode.REQUIRED)
    private Double longitud;

    @Schema(description = "Código del nuevo estado físico constatado (Bueno, Regular, Malo, Irreparable)", example = "702", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nuevoEstadoFisico;

    @Schema(description = "Indica si el activo continúa operativo para su uso educativo", example = "true")
    private Boolean esOperativo;

    @Schema(description = "Observaciones o hallazgos técnicos durante la inspección", example = "Bien verificado en aula asignada, desgaste normal de uso")
    private String observaciones;

    @Schema(description = "Fotografía de evidencia física (obligatoria si el estado es Irreparable)")
    private byte[] archivoFotografia;
}

