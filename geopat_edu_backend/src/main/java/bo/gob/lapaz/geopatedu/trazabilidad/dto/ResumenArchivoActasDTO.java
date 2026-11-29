package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumenArchivoActasDTO {

    private int totalActas;
    private int totalSelladasRespaldadas;
    private int totalPendientesFirmaRevision;
    private int totalObservadas;
    private Map<String, Integer> conteoPorTipo;
    private List<ActaDocumentalDTO> actas;
}
