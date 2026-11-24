package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidarUbicacionResponseDTO {
    private Integer idSieInfraestructura;
    private String nombrePredio;
    private Boolean poligonoDisponible;
    private Boolean dentroPerimetro;
    private Double distanciaMetros;
    private Double toleranciaMetros;
    private Double precisionGpsM;
    private String poligonoWkt;
    private String mensaje;
}
