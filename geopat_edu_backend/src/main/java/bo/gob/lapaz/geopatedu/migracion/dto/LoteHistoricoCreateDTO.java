package bo.gob.lapaz.geopatedu.migracion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Lote masivo de inventario histórico correspondiente a un acta de recepción o custodia (HU-04)")
public class LoteHistoricoCreateDTO {

    @Schema(description = "ID del usuario digitador o responsable de la carga", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioRegistro;

    @Schema(description = "Nombre del macrodistrito municipal", example = "Cotahuma", requiredMode = Schema.RequiredMode.REQUIRED)
    private String macrodistrito;

    @Schema(description = "Código SIE del establecimiento educativo", example = "80730001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String codigoSie;

    @Schema(description = "Nombre del centro educativo", example = "Colegio Nacional Simón Bolívar", requiredMode = Schema.RequiredMode.REQUIRED)
    private String centroEducativo;

    @Schema(description = "Turno escolar", example = "Mañana", requiredMode = Schema.RequiredMode.REQUIRED)
    private String turno;

    @Schema(description = "Nombre del director que firmó la custodia original", example = "Prof. Juan Carlos Pérez", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreDirector;

    @Schema(description = "Cédula de identidad del director", example = "3456789 LP", requiredMode = Schema.RequiredMode.REQUIRED)
    private String ciDirector;

    @Schema(description = "Fecha de emisión del documento físico original", example = "2020-02-15T10:00:00", requiredMode = Schema.RequiredMode.REQUIRED)
    private LocalDateTime fechaDocumentoOriginal;

    @Schema(description = "Lista de activos históricos contenidos en la planilla", requiredMode = Schema.RequiredMode.REQUIRED)
    private List<ItemHistoricoCreateDTO> activos;
}

