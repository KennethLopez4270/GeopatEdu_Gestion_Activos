package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Estado de cumplimiento de Declaración Jurada Anual por Unidad Educativa para una gestión")
public class CumplimientoDeclaracionUeDTO {

    private Integer idUe;
    private String codigoSie;
    private String nombreColegio;
    private Integer turno;
    private String nombreTurno;
    private String macrodistrito;
    private String nombreEdificio;

    private Integer idDirectorTitular;
    private String nombreDirectorTitular;
    private String ciDirectorTitular;

    private Integer gestion;

    @Schema(description = "SELLADA_UBM | ENVIADA_PENDIENTE_UBM | OBSERVADA_UBM | PENDIENTE_FIRMA_DIRECTOR | NO_PRESENTO")
    private String estadoCumplimiento;

    @Schema(description = "true si SELLADA_UBM o ENVIADA_PENDIENTE_UBM; false en caso contrario")
    private boolean presentoDeclaracion;

    private Integer idDeclaracion;
    private Integer estadoNumerico;
    private Integer alcance;
    private String nombreAlcance;
    private LocalDateTime fechaGeneracion;
    private LocalDateTime fechaSellado;
    private Integer totalActivosDeclarados;
    private String dictamenUbm;
    private Integer cantidadDeclaracionesGestion;
}
