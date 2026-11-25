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
public class DocumentoAdjuntoDTO {
    private Long idAdjunto;
    private Integer idMovimiento;
    private Integer idSolicitudInc;
    private String tipoDocumento;
    private String descripcion;
    private String nombreArchivo;
    private String contentType;
    private Long tamanoBytes;
    private String hashSha256;
    private Integer usuarioSubida;
    private String nombreUsuarioSubida;
    private LocalDateTime fechaSubida;
    private Boolean esLegado;
}
