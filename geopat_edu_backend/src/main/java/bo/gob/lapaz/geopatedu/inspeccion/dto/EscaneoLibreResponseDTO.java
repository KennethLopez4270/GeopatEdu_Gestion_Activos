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
public class EscaneoLibreResponseDTO {
    private Integer idActivo;
    private String codigoPatrimonial;
    private String nombreBien;
    private Integer categoria;
    private String nombreCategoria;
    private Integer estadoFisico;
    private String nombreEstadoFisico;
    private Boolean esOperativo;
    private Integer estadoLegal;
    private String nombreEstadoLegal;
    private Boolean marcaBaja;
    private Integer idAmbiente;
    private String nombreAmbiente;
    private Integer tipoUsoAmbiente;
    private Integer idUe;
    private String nombreUe;
    private Integer idSieInfraestructura;
    private String nombrePredio;
    private String nombreCustodio;
    private LocalDateTime ultimaFechaVerificacion;
    private Boolean ultimoDentroPerimetro;
    private String nombreUltimoVerificador;
    private Boolean verificacionRegistrada;
    private Integer idVerificacionRegistrada;
    private ValidarUbicacionResponseDTO resultadoGps;
    private Boolean alertaUbicacionEnviada;
    private String destinatarioAlerta;
    private String lugarHallazgoResumen;
    private Boolean perteneceUe;
    private String tipoDiscrepancia;
    private String lugarHallazgo;
    private Boolean alertaUbmEnviada;
    private String tipoHallazgo;
    private boolean esActivoOtraUe;
    private String nombreUePropietaria;
    private String alertaMensaje;
    private boolean duplicadoReciente;
}
