package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VerificacionPerimetralHistorialDTO {

    private Integer idVerificacion;
    private LocalDateTime fechaVerificacion;
    private String modoEscaneo;
    private Integer idUsuarioVerificador;
    private String nombreVerificador;
    private Boolean dentroPerimetro;
    private Double distanciaPerimetroM;
    private Double precisionGpsM;
    private Double latitud;
    private Double longitud;
    private Boolean coincideAmbiente;
    private Boolean perteneceUe;
    private String tipoDiscrepancia;
    private String lugarHallazgo;
    private String ambienteEscaneado;
    private String ambienteRegistrado;
    private String edificioSie;
    private String unidadEducativaContexto;
    private String observacion;
}
