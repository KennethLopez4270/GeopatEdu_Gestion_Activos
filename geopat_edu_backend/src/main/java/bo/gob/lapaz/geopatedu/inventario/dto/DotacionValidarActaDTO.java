package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO de solicitud para la validación final del acta firmada de dotación por la UBM")
public class DotacionValidarActaDTO {

    @Schema(description = "Decisión de validación formal: APROBAR, OBSERVAR o RECHAZAR", example = "APROBAR")
    private String decision;

    @Schema(description = "Motivo de la observación o justificación técnica de la decisión", example = "Acta revisada y validada en conformidad")
    private String motivo;

    @Schema(description = "ID del funcionario de la UBM que dictamina la validación", example = "1")
    private Integer usuarioUbm;

    @Schema(description = "Documento PDF final contrafirmado por UBM (ambas firmas: Director + UBM) en Base64; obligatorio cuando decision = APROBAR")
    private String actaContrafirmadaBase64;

    @Schema(description = "Alias opcional del documento PDF final contrafirmado por UBM en Base64")
    private String documentoFinalBase64;

    public String obtenerActaContrafirmadaBase64() {
        if (actaContrafirmadaBase64 != null && !actaContrafirmadaBase64.isBlank()) {
            return actaContrafirmadaBase64;
        }
        if (documentoFinalBase64 != null && !documentoFinalBase64.isBlank()) {
            return documentoFinalBase64;
        }
        return null;
    }
}
