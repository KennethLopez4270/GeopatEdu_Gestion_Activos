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
@Schema(description = "Datos para la actualización de un ambiente o aula dentro de la infraestructura escolar")
public class AmbienteUpdateDTO {

    @Schema(description = "Nombre o denominación del aula/espacio", example = "Aula 101 - Multiuso")
    private String nombreAmbiente;

    @Schema(description = "Código del tipo de uso pedagógico/administrativo (1=Exclusivo, 2=Compartido)", example = "1")
    private Integer tipoUso;

    @Schema(description = "ID de la Unidad Educativa asignada (obligatorio si tipoUso = 1, NULL si tipoUso = 2)", example = "1")
    private Integer idUe;

    @Schema(description = "Código de categoría de espacio pedagógico", example = "1")
    private Integer categoriaEspacio;

    @Schema(description = "Código de nivel escolar preferente", example = "201")
    private Integer nivelEscolar;

    @Schema(description = "Capacidad estándar o aforo de estudiantes del ambiente", example = "35")
    private Integer capacidadAlumnos;

    @Schema(description = "ID del usuario que realiza la modificación (UBM Rol 1 o DME Rol 3)", example = "1")
    private Integer usuarioModificacion;
}
