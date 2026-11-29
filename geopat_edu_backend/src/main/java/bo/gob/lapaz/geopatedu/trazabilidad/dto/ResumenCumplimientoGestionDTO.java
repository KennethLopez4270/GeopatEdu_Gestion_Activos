package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Resumen consolidado municipal de cumplimiento de Declaraciones Juradas por gestión")
public class ResumenCumplimientoGestionDTO {

    private Integer gestion;
    private int totalUnidadesEducativas;
    private int totalSelladasUbm;
    private int totalPendienteContrafirma;
    private int totalPendienteFirmaDirector;
    private int totalObservadas;
    private int totalNoPresentaron;
    private double porcentajeCumplimiento;
    private List<CumplimientoDeclaracionUeDTO> unidades;
}
