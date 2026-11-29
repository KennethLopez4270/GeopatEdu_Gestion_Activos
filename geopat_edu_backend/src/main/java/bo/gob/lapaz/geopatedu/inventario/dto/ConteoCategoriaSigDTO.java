package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConteoCategoriaSigDTO {

    private Integer idCategoria;
    private String nombreCategoria;
    private int totalActivos;
    private int operativos;
    private int fueraDeUso;
    private List<DetalleBienResumenDTO> detalleBienes;
}
