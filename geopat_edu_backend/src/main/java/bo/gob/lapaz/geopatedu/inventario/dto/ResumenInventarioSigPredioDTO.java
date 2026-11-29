package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResumenInventarioSigPredioDTO {

    private Integer idSieInfraestructura;
    private String codigoSieInfraestructura;
    private String nombreEdificio;
    private Integer numeroDistrito;
    private String nombreSubalcaldia;
    private int matriculaMaximaTurno;
    private int totalActivosVigentes;
    private int totalOperativos;
    private int totalFueraDeUso;
    private double porcentajeOperatividad;
    private int totalCompartidos;
    private int totalExclusivos;
    private String estadoOperativoSemaforo;
    private String estadoSemaforo;
    private List<ConteoCategoriaSigDTO> conteoPorCategoria;
    private List<ResumenInventarioSigUeDTO> unidadesEducativas;
}
