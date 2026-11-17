package bo.gob.lapaz.geopatedu.trazabilidad.dto;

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
@Schema(description = "Contexto consolidado de competencias y Unidades Educativas vinculadas a un Director Escolar")
public class ContextoJurisdiccionDirectivaDTO {

    @Schema(description = "ID del usuario director", example = "4")
    private Integer idUsuario;

    @Schema(description = "Nombre completo del director", example = "Víctor Hugo Morales Mamani")
    private String nombreDirector;

    @Schema(description = "Indica si el director está operando simultáneamente en dos Unidades Educativas (una entrante y una saliente)", example = "true")
    private boolean tieneDobleJurisdiccion;

    @Schema(description = "Unidad Educativa donde ejerce como Titular Actual o Entrante (con gestión total)")
    private JurisdiccionUeDTO ueEntranteTitular;

    @Schema(description = "Unidad Educativa previa de donde está saliendo y mantiene activos bajo su custodia para entrega")
    private JurisdiccionUeDTO ueSalienteEnRelevo;
}
