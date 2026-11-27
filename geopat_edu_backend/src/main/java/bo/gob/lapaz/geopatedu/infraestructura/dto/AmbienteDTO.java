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
@Schema(description = "Datos informativos de un ambiente o espacio escolar registrado")
public class AmbienteDTO {

    @Schema(description = "ID único del ambiente", example = "10")
    private Integer idAmbiente;

    @Schema(description = "ID del edificio escolar al que pertenece", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Nombre del edificio escolar", example = "Módulo Educativo Central")
    private String nombreEdificio;

    @Schema(description = "ID de la Unidad Educativa si es de uso exclusivo", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre de la Unidad Educativa si es de uso exclusivo", example = "U.E. Copacabana 'C' Secundaria")
    private String nombreUnidadEducativa;

    @Schema(description = "Nombre o denominación del aula/espacio", example = "Aula 301 - Primaria A")
    private String nombreAmbiente;

    @Schema(description = "Código del tipo de uso pedagógico", example = "1")
    private Integer tipoUso;

    @Schema(description = "Código de categoría de espacio", example = "1")
    private Integer categoriaEspacio;

    @Schema(description = "Código de nivel escolar preferente", example = "1")
    private Integer nivelEscolar;

    @Schema(description = "Capacidad estándar o aforo de estudiantes", example = "35")
    private Integer capacidadAlumnos;

    @Schema(description = "Estado de baja lógica del ambiente", example = "false")
    private Boolean marcaBaja;

    @Schema(description = "Cantidad de activos fijos vigentes asignados a este ambiente", example = "12")
    private Long totalActivos;
}

