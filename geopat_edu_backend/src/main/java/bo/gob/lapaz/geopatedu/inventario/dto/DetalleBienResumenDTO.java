package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetalleBienResumenDTO {

    private String codigoClasificador;
    private String nombreBien;
    private int cantidad;
    private int operativos;
    private int fueraDeUso;
}
