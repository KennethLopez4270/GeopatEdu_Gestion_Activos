package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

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
    private JurisdiccionUeDTO unidadTitular;

    @Schema(description = "Campo retrocompatible con cliente existente para titular/entrante")
    private JurisdiccionUeDTO ueEntranteTitular;

    @Schema(description = "Campo retrocompatible con cliente existente para primer relevo saliente")
    private JurisdiccionUeDTO ueSalienteEnRelevo;

    @Builder.Default
    @Schema(description = "Listado de Unidades Educativas previas donde el director mantiene activos bajo su custodia para entrega")
    private List<JurisdiccionUeDTO> unidadesCustodiaPendiente = new ArrayList<>();

    public JurisdiccionUeDTO getUeEntranteTitular() {
        return ueEntranteTitular != null ? ueEntranteTitular : unidadTitular;
    }

    public JurisdiccionUeDTO getUnidadTitular() {
        return unidadTitular != null ? unidadTitular : ueEntranteTitular;
    }

    public JurisdiccionUeDTO getUeSalienteEnRelevo() {
        if (ueSalienteEnRelevo != null) return ueSalienteEnRelevo;
        if (unidadesCustodiaPendiente != null && !unidadesCustodiaPendiente.isEmpty()) {
            return unidadesCustodiaPendiente.get(0);
        }
        return null;
    }
}
