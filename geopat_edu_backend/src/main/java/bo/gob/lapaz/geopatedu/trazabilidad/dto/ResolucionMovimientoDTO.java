package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Dictamen de aprobación, rechazo o pase de estado para un trámite de movimiento (HU-10, HU-11, HU-12)")
public class ResolucionMovimientoDTO {

    @JsonCreator
    public ResolucionMovimientoDTO() {
    }

    @Schema(description = "ID del usuario que autoriza o dictamina (Director o UBM)", example = "2", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioAutorizador;

    @Schema(description = "Indica si el trámite es aprobado (true) o rechazado (false)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean aprobado;

    @Schema(description = "Código del nuevo estado del movimiento (ej. 2: VoBo Director, 3: Derivado UBM, 4: Aprobado/Ejecutado, 5: Rechazado)", example = "4")
    private Integer nuevoEstadoMovimiento;

    @Schema(description = "Número de resolución administrativa o documento de respaldo (obligatorio para baja definitiva)", example = "RES-UBM-2026-088")
    private String nroResolucionRespaldo;

    @Schema(description = "Documento administrativo sellado de respaldo en formato PDF (byte array)")
    private byte[] documentoRespaldoSellado;

    @Schema(description = "Observaciones o dictamen motivado", example = "Verificado en sitio conforme a normativa vigente")
    private String observaciones;
}

