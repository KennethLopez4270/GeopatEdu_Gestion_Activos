package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Solicitud formal de incorporación de bienes por donación o ingreso extraordinario (HU-05)")
public class SolicitudIncorporacionCreateDTO {

    @Schema(description = "ID de la Unidad Educativa solicitante", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUe;

    @Schema(description = "ID del usuario director de la UE que emite la solicitud", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioDirector;

    @Schema(description = "Código del origen de incorporación (Concepto catálogo: Donación Junta Escolar, ONG, etc.)", example = "602", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer origenIncorporacion;

    @Schema(description = "Documento de acta notariada o respaldatoria de donación en PDF/imagen (en bytes)", requiredMode = Schema.RequiredMode.REQUIRED)
    private byte[] documentoActa;

    @Schema(description = "Código del estado físico constatado (1=Bueno, 2=Regular, 3=Malo)", example = "1")
    private Integer estadoFisico;

    @Schema(description = "Costo estimado o facturado en Bs.", example = "850.00")
    private java.math.BigDecimal costoEstimado;

    @Schema(description = "Fotografía de evidencia física del activo (Base64/DataURL)")
    private String evidenciaFoto;

    @Schema(description = "Observaciones o justificación del ingreso", example = "Donación entregada por la Junta Escolar")
    private String observacion;

    @Schema(description = "Lista de bienes individuales que componen el lote a incorporar")
    private List<DetalleIncorporacionCreateDTO> detalles;
}

