package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Resultado consolidado de la reasignación de directores ejecutada")
public class EjecutarReasignacionResponseDTO {

    @Schema(description = "Total de unidades educativas reasignadas exitosamente", example = "4")
    private int totalReasignados;

    @Schema(description = "Total de procesos de Relevo de Custodia generados automáticamente (con activos a custodia)", example = "3")
    private int totalRelevosCreados;

    @Schema(description = "Total de asignaciones directas sin trámite de relevo (saliente sin activos)", example = "1")
    private int totalSinRelevo;

    @Schema(description = "Mensaje informativo del proceso", example = "Se completaron 4 reasignaciones y se abrieron 3 relevos de custodia en PENDIENTE_FIRMA.")
    private String mensaje;
}
