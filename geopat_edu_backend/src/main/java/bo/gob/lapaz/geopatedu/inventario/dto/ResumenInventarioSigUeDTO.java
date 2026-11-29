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
public class ResumenInventarioSigUeDTO {

    private Integer idUe;
    private String codigoSieAcademico;
    private String nombreColegio;
    private Integer turno;
    private Integer nivelEducativo;
    private int matriculaEstudiantes;
    private int totalActivosVigentes;
    private int totalOperativos;
    private int totalFueraDeUso;
    private double porcentajeOperatividad;
    private int totalCompartidos;
    private int totalExclusivos;
    private String estadoOperativoSemaforo;
    private List<ConteoCategoriaSigDTO> conteoPorCategoria;
}
