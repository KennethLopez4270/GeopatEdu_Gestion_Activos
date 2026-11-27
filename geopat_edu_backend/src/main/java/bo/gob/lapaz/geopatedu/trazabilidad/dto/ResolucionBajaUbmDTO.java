package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Dictamen de la Unidad de Bienes Municipales (UBM) sobre la baja patrimonial (Paso 3)")
public class ResolucionBajaUbmDTO {

    @JsonCreator
    public ResolucionBajaUbmDTO() {
    }

    @Schema(description = "ID del usuario administrador o técnico UBM que dictamina", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioUbm;

    @Schema(description = "Indica si la baja es admitida (true) o no admitida (false)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean aprobado;

    @Schema(description = "Número oficial de resolución administrativa UBM (obligatorio al admitir baja definitiva)", example = "RES-UBM-BAJA-2026-003")
    private String nroResolucion;

    @Schema(description = "Fundamentación técnica o legal del dictamen UBM", example = "Baja física y contable aprobada por siniestro con daño irreparable.", requiredMode = Schema.RequiredMode.REQUIRED)
    private String dictamenUbm;

    @Schema(description = "Acción explícita del dictamen: APROBAR, OBSERVAR, RECHAZAR", example = "OBSERVAR")
    private String accion;

    @Schema(description = "Indica si la no aprobación es un rechazo definitivo (true) que restaura el activo a estadoLegal=1, o una observación (false) que lo mantiene congelado en estadoLegal=3", example = "false")
    private Boolean rechazoDefinitivo;

    @Schema(description = "Código explícito del nuevo estado del movimiento (4=Aprobada, 5=Observada, 6=Rechazada Definitivamente)", example = "5")
    private Integer nuevoEstadoMovimiento;

    @Schema(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17)", example = "1")
    private Integer tipoBaja;

    @Schema(description = "Bytes opcionales del PDF de la Resolución Administrativa firmada por UBM")
    private byte[] archivoResolucionPdf;

    @Schema(description = "PDF opcional en Base64 (o DataURL) de la Resolución Administrativa firmada por UBM")
    private String archivoResolucionPdfBase64;

    public boolean esAprobado() {
        if (aprobado) return true;
        if ("APROBAR".equalsIgnoreCase(accion) || "APROBADA".equalsIgnoreCase(accion)) return true;
        return nuevoEstadoMovimiento != null && nuevoEstadoMovimiento == 4;
    }

    public boolean esRechazoDefinitivo() {
        if (Boolean.TRUE.equals(rechazoDefinitivo)) return true;
        if ("RECHAZAR".equalsIgnoreCase(accion) || "RECHAZADA".equalsIgnoreCase(accion)
                || "RECHAZO_DEFINITIVO".equalsIgnoreCase(accion) || "RECHAZADA_DEFINITIVAMENTE".equalsIgnoreCase(accion)) {
            return true;
        }
        return nuevoEstadoMovimiento != null && nuevoEstadoMovimiento == 6;
    }

    public boolean esObservado() {
        return !esAprobado() && !esRechazoDefinitivo();
    }
}
