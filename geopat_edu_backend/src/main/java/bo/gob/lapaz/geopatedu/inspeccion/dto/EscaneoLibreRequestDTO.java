package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EscaneoLibreRequestDTO {
    private String codigoPatrimonial;
    private Double latitud;
    private Double longitud;
    private Double precisionGpsM;
    private Boolean registrarVerificacion;
    private String observacion;
    private Integer idSieInfraestructuraInspeccion;
    private Integer idUeInspeccion;
    private Integer idAmbienteInspeccion;
}
