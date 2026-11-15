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
@Schema(description = "Datos para el registro de un nuevo ambiente o aula dentro de la infraestructura escolar")
public class AmbienteCreateDTO {

    @Schema(description = "ID del edificio de infraestructura escolar", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idSieInfraestructura;

    @Schema(description = "ID de la Unidad Educativa asignada (obligatorio si tipoUso = 1)", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre o denominación del aula/espacio", example = "Aula 301 - Primaria A", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreAmbiente;

    @Schema(description = "Código del tipo de uso pedagógico/administrativo (Concepto catálogo: Aula, Laboratorio, Dirección)", example = "301", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer tipoUso;

    @Schema(description = "Código de categoría de espacio (Concepto catálogo: Pedagógico, Administrativo, Recreativo)", example = "401", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer categoriaEspacio;

    @Schema(description = "Código de nivel escolar preferente (Concepto catálogo: Inicial, Primaria, Secundaria, Compartido)", example = "201", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer nivelEscolar;

    @Schema(description = "Capacidad estándar o aforo de estudiantes del ambiente", example = "35", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer capacidadAlumnos;

    @Schema(description = "ID del usuario que registra el ambiente", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioCreacion;
}

