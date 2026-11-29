package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ActaDocumentalDTO {

    private Integer idRegistro;
    private String tipoActo;
    private String tipoActoEtiqueta;
    private String codigoActa;
    private LocalDateTime fechaActo;
    private Integer gestion;
    private Integer idUe;
    private Integer idUeOrigen;
    private Integer idUeDestino;
    private String nombreUnidadEducativa;
    private String responsableResumen;
    private Integer cantidadActivos;
    private String estadoDocumental;
    private String estadoDetalleEtiqueta;
    private boolean tienePdfFirmado;
    private boolean tienePdfOficial;
    private String urlPdfFirmado;
    private String urlPdfOficial;
}
