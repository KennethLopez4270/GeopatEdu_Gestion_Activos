package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidarUbicacionRequestDTO {
    private Integer idSieInfraestructura;
    private Double latitud;
    private Double longitud;
    private Double precisionGpsM;
}
