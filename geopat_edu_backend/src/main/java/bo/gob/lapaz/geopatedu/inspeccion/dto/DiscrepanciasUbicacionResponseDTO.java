package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DiscrepanciasUbicacionResponseDTO {

    private long totalDiscrepancias;
    private long porOtraUe;
    private long porAmbienteAjeno;
    private long porFueraPerimetro;
    private boolean esVistaGlobal;
    private List<DiscrepanciaUbicacionItemDTO> discrepancias;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DiscrepanciaUbicacionItemDTO {
        private Integer idVerificacion;
        private Integer idActivo;
        private LocalDateTime fechaVerificacion;
        private String codigoPatrimonial;
        private String nombreBien;
        private Integer idUePropietaria;
        private String nombreUePropietaria;
        private String nombreDirectorCustodio;
        private Integer idEdificioHallazgo;
        private String nombreEdificioHallazgo;
        private String nombreAmbienteHallazgo;
        private Boolean perteneceUe;
        private String tipoDiscrepancia;
        private String lugarHallazgo;
        private Double distanciaMetros;
        private Boolean dentroPerimetro;
        private Double latitud;
        private Double longitud;
        private String nombreInspector;
    }
}
