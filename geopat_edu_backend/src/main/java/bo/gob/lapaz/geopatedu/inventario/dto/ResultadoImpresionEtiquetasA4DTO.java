package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResultadoImpresionEtiquetasA4DTO {
    private byte[] pdfBytes;
    private String uuidLote;
    private int cantidadActivosUnicos;
    private int copiasPorActivo;
    private int totalEtiquetas;
    private String formatoGrilla;
}
