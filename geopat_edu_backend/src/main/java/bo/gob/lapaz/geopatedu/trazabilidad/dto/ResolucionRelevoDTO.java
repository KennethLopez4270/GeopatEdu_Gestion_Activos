package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@AllArgsConstructor
@Schema(description = "Resolución y dictamen final de la Unidad de Bienes Municipales (UBM) para relevo de custodia (Etapa 3)")
public class ResolucionRelevoDTO {

    @JsonCreator
    public ResolucionRelevoDTO() {
    }

    @Schema(description = "ID del usuario administrador o técnico UBM que dictamina", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioUbm;

    public Integer getUsuarioAutorizador() {
        return idUsuarioUbm;
    }

    @Schema(description = "Indica si el trámite es formalmente aprobado (true) u observado (false)", example = "true", requiredMode = Schema.RequiredMode.REQUIRED)
    private boolean aprobado;

    @Schema(description = "Número o código de resolución administrativa de respaldo UBM", example = "RES-UBM-2026-REL-014")
    private String nroResolucion;

    public String getNroResolucionRespaldo() {
        return nroResolucion;
    }

    @Schema(description = "Observaciones técnicas o fundamentación de la resolución UBM", example = "Expediente verificado con acta física sellada por ambas autoridades")
    private String observaciones;

    @Schema(description = "Documento PDF final contrafirmado por UBM (3 firmas: Director Saliente, Director Entrante y firma/sello UBM) en Base64; obligatorio cuando aprobado = true")
    private String actaContrafirmadaBase64;

    @Schema(description = "Alias opcional del documento PDF final contrafirmado por UBM en Base64")
    private String documentoFinalBase64;

    @Schema(description = "Nombre opcional del archivo PDF contrafirmado por UBM", example = "acta_relevo_3_firmas.pdf")
    private String nombreArchivoPdf;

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
