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
@Schema(description = "Solicitud para emitir una Declaración Jurada o Acta de Recepción Digital con código UUID (HU-13)")
public class DeclaracionJuradaCreateDTO {

    @Schema(description = "ID del edificio de infraestructura escolar", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idSieInfraestructura;

    @Schema(description = "ID del director custodio que emite y firma digitalmente la declaración", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioDirector;

    @Schema(description = "Código del tipo de acta (Concepto catálogo: Acta de Inicio de Gestión, Fin de Gestión, Cierre)", example = "1001", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer tipoActa;

    @Schema(description = "Contenido en bytes del documento PDF oficial generado (si no se envía, el sistema genera el respaldo básico)", requiredMode = Schema.RequiredMode.NOT_REQUIRED)
    private byte[] documentoPdf;
}

