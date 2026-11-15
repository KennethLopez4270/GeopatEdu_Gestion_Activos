package bo.gob.lapaz.geopatedu.trazabilidad.dto;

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
@Schema(description = "Datos para iniciar formalmente el trámite de relevo de custodia directiva escolar (Etapa 1)")
public class IniciarRelevoDTO {

    @Schema(description = "ID de la Unidad Educativa cuyo inventario se releva", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUe;

    @Schema(description = "ID del usuario director saliente que entrega el padrón", example = "4", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioSaliente;

    public Integer getUsuarioSaliente() {
        return idUsuarioSaliente;
    }

    @Schema(description = "ID del usuario director entrante habilitado que asumirá la custodia", example = "7", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUsuarioEntrante;

    @Schema(description = "Observaciones iniciales o motivo del relevo de autoridad", example = "Conclusión de gestión y transición de mando directivo")
    private String observaciones;

    @Schema(description = "Lista opcional de IDs de activos específicos comprendidos en el relevo (si es nulo o vacío se incluye el 100% de la UE)")
    private List<Integer> idsActivos;
}
