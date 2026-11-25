package bo.gob.lapaz.geopatedu.inspeccion.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoInspeccionAmbienteDTO {
    private Integer idAmbiente;
    private String nombreAmbiente;
    private Integer idSieInfraestructura;
    private String nombrePredio;
    private Integer totalEsperados;
    private Integer totalVerificadosEnAula;
    private Integer totalDeOtroAmbiente;
    private Integer totalFaltantes;
    private Double porcentajeVerificado;
    private Boolean dentroPerimetro;
    private Double distanciaMetros;
    private Boolean poligonoDisponible;
    private LocalDateTime fechaVerificacion;
    private String nombreVerificador;
    private List<String> noEncontrados;
    private List<ItemResultadoDTO> verificadosEnAula;
    private List<ItemResultadoDTO> deOtroAmbiente;
    private List<ItemResultadoDTO> faltantes;
    private Map<String, Long> detallePorCategoria;
    private Boolean alertaUbicacionEnviada;
    private String destinatarioAlerta;
    private String lugarHallazgoResumen;
    private Boolean perteneceUe;
    private String tipoDiscrepancia;
    private String lugarHallazgo;
    private Boolean alertaUbmEnviada;
    private List<String> alertasUbicacionResumen;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemResultadoDTO {
        private Integer idActivo;
        private String codigoPatrimonial;
        private String nombreBien;
        private String nombreCategoria;
        private Integer idAmbienteRegistrado;
        private String nombreAmbienteRegistrado;
        private String nombrePredioRegistrado;
        private Boolean coincideAmbiente;
        private Boolean alertaUbicacionEnviada;
        private String destinatarioAlerta;
        private String lugarHallazgoResumen;
        private Boolean perteneceUe;
        private String tipoDiscrepancia;
        private String lugarHallazgo;
        private Boolean alertaUbmEnviada;
    }
}
