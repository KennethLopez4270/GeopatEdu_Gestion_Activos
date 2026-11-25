package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransferenciaCustodiaCreateDTO {
    private Integer idUeOrigen;
    private Integer idUeDestino;
    private Integer idAmbienteDestino;
    private String motivo;
    private List<Integer> activosIds;
}
