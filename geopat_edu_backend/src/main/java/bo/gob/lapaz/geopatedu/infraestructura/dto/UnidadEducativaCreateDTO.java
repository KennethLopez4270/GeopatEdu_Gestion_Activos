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
@Schema(description = "Datos para el registro de una nueva Unidad Educativa (colegio/turno) en una infraestructura")
public class UnidadEducativaCreateDTO {

    @Schema(description = "ID del edificio escolar (SieInfraestructura) donde funciona", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idSieInfraestructura;

    @Schema(description = "Nombre formal del colegio o unidad educativa", example = "Colegio Nacional Simón Bolívar", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreColegio;

    @Schema(description = "Código SIE académico oficial asignado por el Ministerio de Educación", example = "80730001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String codigoSieAcademico;

    @Schema(description = "Código del turno (Concepto catálogo: Mañana, Tarde, Noche)", example = "101", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer turno;

    @Schema(description = "Código del nivel educativo (Concepto catálogo: Inicial, Primaria, Secundaria)", example = "201", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nivelEducativo;

    @Schema(description = "Cantidad de estudiantes matriculados en este turno", example = "450", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer cantidadEstudiantes;

    @Schema(description = "ID del usuario que registra la unidad educativa", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioCreacion;
}

