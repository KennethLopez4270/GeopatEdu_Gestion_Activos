package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO de solicitud para actualización de una Unidad Educativa (colegio/turno)")
public class UnidadEducativaUpdateDTO {

    @Schema(description = "Nombre formal del colegio o unidad educativa", example = "Colegio Nacional Simón Bolívar")
    private String nombreColegio;

    @Schema(description = "Código SIE académico oficial asignado por el Ministerio de Educación", example = "80730001")
    private String codigoSieAcademico;

    @Schema(description = "Código o texto del turno (1=Mañana, 2=Tarde, 3=Noche)", example = "1")
    private Object turno;

    @Schema(description = "Código del nivel educativo (1=Inicial, 2=Primaria, 3=Secundaria, 4=General, 5=Nocturno)", example = "3")
    private Integer nivelEducativo;

    @Schema(description = "Cantidad de estudiantes matriculados en este turno", example = "450")
    private Integer cantidadEstudiantes;

    @Schema(description = "ID del usuario Director Titular Actual asignado (Rol 4)", example = "4")
    private Integer usuarioDirectorTitularActual;

    @Schema(description = "Alias para ID del Director Titular Actual asignado (Rol 4)", example = "4")
    private Integer idDirectorTitularActual;

    @Schema(description = "ID del usuario que realiza la modificación (UBM Rol 1 o DME Rol 3)", example = "1")
    private Integer usuarioModificacion;

    public Integer getDirectorTitularActualId() {
        return usuarioDirectorTitularActual != null ? usuarioDirectorTitularActual : idDirectorTitularActual;
    }
}
