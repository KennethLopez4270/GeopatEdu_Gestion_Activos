package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Funcionario elegible para emitir el Reporte de Asignaciones por Funcionario (PDF)")
public class CustodioReporteDTO {

    private Integer idUsuario;
    private String carnetIdentidad;
    private String nombres;
    private String apellidos;
    private Integer rol;
    private String nombreColegio;
    private String codigoSieAcademico;
    private Long totalActivosCustodia;
}
