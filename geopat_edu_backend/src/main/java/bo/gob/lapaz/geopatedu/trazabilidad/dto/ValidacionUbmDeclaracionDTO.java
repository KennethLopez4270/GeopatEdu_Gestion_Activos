package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Dictamen de validación o devolución de la UBM sobre el cierre anual")
public class ValidacionUbmDeclaracionDTO {

    @JsonCreator
    public ValidacionUbmDeclaracionDTO() {
    }

    @Schema(description = "ID del usuario Administrador UBM", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioUbm;

    @Schema(description = "Indica si el cierre anual es aprobado y archivado oficialmente", example = "true")
    private boolean aprobado;

    @Schema(description = "Acción explícita del dictamen: APROBAR, OBSERVAR, OBSERVAR_ACTA", example = "APROBAR")
    private String accion;

    @Schema(description = "Dictamen técnico o fundamentación de la UBM", example = "Cierre anual validado conforme a normativa")
    private String dictamenUbm;

    @Schema(description = "Bytes del PDF contrafirmado y sellado por la UBM (con ambas firmas)")
    private byte[] archivoContrafirmaPdf;

    @Schema(description = "PDF en Base64 del documento contrafirmado por la UBM")
    private String archivoContrafirmaPdfBase64;

    public boolean esAprobado() {
        if (aprobado) return true;
        return "APROBAR".equalsIgnoreCase(accion) || "APROBADA".equalsIgnoreCase(accion);
    }

    public byte[] obtenerBytesPdf() {
        if (archivoContrafirmaPdf != null && archivoContrafirmaPdf.length > 0) {
            return archivoContrafirmaPdf;
        }
        if (archivoContrafirmaPdfBase64 != null && !archivoContrafirmaPdfBase64.isBlank()) {
            try {
                String base64Limpio = archivoContrafirmaPdfBase64;
                if (base64Limpio.contains(",")) {
                    base64Limpio = base64Limpio.substring(base64Limpio.indexOf(",") + 1);
                }
                return java.util.Base64.getDecoder().decode(base64Limpio.trim());
            } catch (Exception e) {
                // validado por método de validación PDF
            }
        }
        return null;
    }
}

