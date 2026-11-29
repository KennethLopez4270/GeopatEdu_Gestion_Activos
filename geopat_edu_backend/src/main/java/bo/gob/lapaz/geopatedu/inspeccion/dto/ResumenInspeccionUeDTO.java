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
public class ResumenInspeccionUeDTO {
    private Integer idUe;
    private String nombreColegio;
    private Integer idSieInfraestructura;
    private String nombrePredio;
    private LocalDateTime ultimaFechaInspeccion;
    private String nombreUltimoVerificador;
    private Boolean ultimoDentroPerimetro;
    private Integer totalActivosVigentes;
    private Integer totalActivosVerificados;
    private Double porcentajeCobertura;
    private List<ResumenAmbienteDTO> desgloseAmbientes;
    private List<HistorialVerificacionDTO> historialReciente;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ResumenAmbienteDTO {
        private Integer idAmbiente;
        private String nombreAmbiente;
        private Integer tipoUso;
        private Integer totalActivos;
        private Integer activosVerificados;
        private Double porcentajeVerificado;
        private LocalDateTime ultimaFechaVerificacion;
        private Boolean ultimoDentroPerimetro;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HistorialVerificacionDTO {
        private Integer idVerificacion;
        private LocalDateTime fechaVerificacion;
        private String modoEscaneo;
        private String codigoPatrimonial;
        private String nombreBien;
        private String nombreAmbienteEscaneado;
        private String nombreAmbienteRegistrado;
        private Boolean coincideAmbiente;
        private Boolean perteneceUe;
        private String tipoDiscrepancia;
        private String lugarHallazgo;
        private Boolean dentroPerimetro;
        private Double distanciaPerimetroM;
        private String nombreVerificador;
        private String observacion;
        private String tipoHallazgo;
        private boolean esActivoOtraUe;
        private String nombreUePropietaria;
        private Double latitud;
        private Double longitud;
    }
}
