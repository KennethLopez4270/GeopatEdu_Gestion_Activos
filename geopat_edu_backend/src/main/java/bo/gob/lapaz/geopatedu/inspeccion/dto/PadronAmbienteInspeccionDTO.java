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
public class PadronAmbienteInspeccionDTO {
    private Integer idAmbiente;
    private String nombreAmbiente;
    private Integer tipoUso;
    private Integer idSieInfraestructura;
    private String nombrePredio;
    private String poligonoWkt;
    private Integer idUe;
    private String nombreUe;
    private Integer totalActivosEsperados;
    private List<ActivoPadronInspeccionDTO> activos;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivoPadronInspeccionDTO {
        private Integer idActivo;
        private String codigoPatrimonial;
        private String nombreBien;
        private Integer categoria;
        private String nombreCategoria;
        private Integer estadoFisico;
        private String nombreEstadoFisico;
        private Boolean esOperativo;
        private String nombreCustodio;
        private LocalDateTime ultimaFechaVerificacion;
        private Boolean ultimoDentroPerimetro;
        private String nombreUltimoVerificador;
    }
}
