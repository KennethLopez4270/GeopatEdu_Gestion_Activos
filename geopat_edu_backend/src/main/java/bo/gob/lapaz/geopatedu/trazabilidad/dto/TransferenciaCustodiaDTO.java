package bo.gob.lapaz.geopatedu.trazabilidad.dto;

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
public class TransferenciaCustodiaDTO {

    private Integer idTransferencia;
    private String codigoActa;
    private LocalDateTime fechaCreacion;

    private Integer idUeOrigen;
    private String nombreUeOrigen;
    private Integer idDirectorOrigen;
    private String nombreDirectorOrigen;

    private Integer idUeDestino;
    private String nombreUeDestino;
    private Integer idDirectorDestino;
    private String nombreDirectorDestino;

    private Integer idAmbienteDestino;
    private String nombreAmbienteDestino;

    private Integer idUsuarioUbm;
    private String nombreUsuarioUbm;

    private String motivo;
    private Integer totalActivos;
    private String estadoActa;
    private String estadoDocumentalCodigo;
    private String estadoDocumentalEtiqueta;

    private Boolean tieneActaFirmada;
    private String nombreArchivoPdf;
    private Integer idUsuarioSubioActa;
    private String nombreUsuarioSubioActa;
    private LocalDateTime fechaSubidaActa;

    private String observacionUbm;
    private LocalDateTime fechaObservacionUbm;
    private Integer idUsuarioValidoUbm;
    private String nombreUsuarioValidoUbm;
    private LocalDateTime fechaValidacionUbm;

    /**
     * Para Rol 4 (Director): "ORIGEN" si su U.E. entregó los bienes, "DESTINO" si los recibió.
     * Null para roles globales (UBM / Inspector).
     */
    private String rolMiUe;

    private List<ActivoTransferidoDTO> activos;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivoTransferidoDTO {
        private Integer idActivo;
        private String codigoPatrimonial;
        private String nombreBien;
        private String descripcion;
        private String nombreCategoria;
        private Integer estadoFisico;
        private String nombreEstadoFisico;
        private String nombreAmbienteOrigen;
    }
}
