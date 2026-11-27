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
@Schema(description = "Solicitud para generar la Declaración Jurada Anual de Cierre de Gestión (Etapa 1)")
public class DeclaracionCierreAnualCreateDTO {

    @Schema(description = "ID de la Unidad Educativa", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUe;

    @Schema(description = "ID del usuario Director declarante", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioDirector;

    @Schema(description = "Gestión fiscal a cerrar", example = "2026")
    private Integer gestion;

    @Schema(description = "Tipo de alcance del acta (1 = solo exclusivos, 2 = solo compartidos, 3 = completa)", example = "1")
    private Integer tipoAlcance;

    @Schema(description = "Glosa o declaración de conformidad institucional")
    private String observacion;

    @Schema(description = "Indica si la emisión es realizada de forma asistida por un Administrador UBM (Rol 1)", example = "false")
    private Boolean emisionAsistidaUbm;

    @Schema(description = "Motivo técnico o administrativo obligatorio cuando la emisión es asistida por UBM")
    private String motivoEmisionAsistida;
}

