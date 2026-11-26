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
@Schema(description = "Respuesta del análisis y validación previa del lote de reasignación")
public class ValidacionReasignacionResponseDTO {

    @Schema(description = "Total de filas analizadas en el lote", example = "5")
    private int totalFilas;

    @Schema(description = "Cantidad de reasignaciones válidas y listas para aplicar", example = "3")
    private int totalValidos;

    @Schema(description = "Cantidad de filas donde el director propuesto es el mismo actual", example = "1")
    private int totalSinCambio;

    @Schema(description = "Cantidad de filas con errores que impiden la ejecución", example = "1")
    private int totalErrores;

    @Schema(description = "Indica si el lote completo es apto para ejecución atómica", example = "false")
    private boolean esValidoParaEjecutar;

    @Schema(description = "Cantidad de filas de la plantilla que no pudieron recuperarse para la tabla editable", example = "1")
    private int totalNoRecuperables;

    @Schema(description = "Listado de filas no recuperables con número de fila, valor y motivo exacto")
    private List<ReasignacionFilaDTO> filasNoRecuperables;

    @Schema(description = "Cantidad de Unidades Educativas activas del municipio que no fueron mencionadas en la plantilla", example = "2")
    private int totalUesNoMencionadas;

    @Schema(description = "Listado resumido de Unidades Educativas activas no mencionadas en la plantilla (ignoradas sin error)")
    private List<String> uesNoMencionadas;

    @Schema(description = "Listado detallado de filas analizadas")
    private List<ReasignacionFilaDTO> filas;
}
