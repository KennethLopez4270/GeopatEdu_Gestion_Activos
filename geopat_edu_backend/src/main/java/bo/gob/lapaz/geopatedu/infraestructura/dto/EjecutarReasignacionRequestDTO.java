package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Petición para ejecutar la reasignación de directores en lote")
public class EjecutarReasignacionRequestDTO {

    @Schema(description = "Filas aprobadas para reasignar")
    private List<ReasignacionFilaDTO> filas;

    @Schema(description = "Gestión fiscal y escolar", example = "2026")
    private Integer gestion;

    @Schema(description = "Tipo de carga: INTERFAZ_INDIVIDUAL o MASIVA_ARCHIVO", example = "MASIVA_ARCHIVO")
    private String tipoAsignacion;

    @Schema(description = "Observaciones o fundamentación administrativa del lote", example = "Reasignación general de directores por convocatoria gestión 2026")
    private String observaciones;
}
