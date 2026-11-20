package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DotacionActaFirmadaArchivoDTO {
    private byte[] contenido;
    private String contentType;
    private String nombreArchivo;
}
