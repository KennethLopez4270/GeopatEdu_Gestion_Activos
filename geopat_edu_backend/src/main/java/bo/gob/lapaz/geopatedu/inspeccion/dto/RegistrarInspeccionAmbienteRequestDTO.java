package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrarInspeccionAmbienteRequestDTO {
    private Double latitud;
    private Double longitud;
    private Double precisionGpsM;
    private String observacion;
    private List<String> codigosEscaneados;
}
