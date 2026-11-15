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
@Schema(description = "Dictamen definitivo de la Unidad de Bienes Municipales (UBM) sobre la baja patrimonial (Paso 3)")
public class ResolucionBajaUbmDTO {

    @Schema(description = "ID del usuario administrador o técnico UBM que dictamina", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioUbm;

    @Schema(description = "Indica si la baja es admitida y ejecutada (true) u observada/rechazada (false)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean aprobado;

    @Schema(description = "Número oficial de resolución administrativa UBM", example = "RES-UBM-BAJA-2026-003")
    private String nroResolucion;

    @Schema(description = "Fundamentación técnica del dictamen UBM", example = "Baja física y contable aprobada por siniestro con daño irreparable.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dictamenUbm;
}

