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
@Schema(description = "Datos informativos de una Unidad Educativa registrada")
public class UnidadEducativaDTO {

    @Schema(description = "ID único de la Unidad Educativa", example = "1")
    private Integer idUe;

    @Schema(description = "ID del edificio de infraestructura escolar asignado", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de la infraestructura física", example = "SIE-INF-001")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre del edificio escolar", example = "Módulo Educativo Central")
    private String nombreEdificio;

    @Schema(description = "Nombre oficial de la Unidad Educativa", example = "Colegio Nacional Simón Bolívar")
    private String nombreColegio;

    @Schema(description = "Código SIE académico oficial", example = "80730001")
    private String codigoSieAcademico;

    @Schema(description = "Código de turno escolar", example = "101")
    private Integer turno;

    @Schema(description = "Código de nivel escolar", example = "201")
    private Integer nivelEducativo;

    @Schema(description = "Matrícula o cantidad de estudiantes en este turno", example = "450")
    private Integer cantidadEstudiantes;

    @Schema(description = "Estado de baja lógica del registro", example = "false")
    private Boolean marcaBaja;

    @Schema(description = "ID del usuario que ejerce como Director Titular Actual de la Unidad Educativa", example = "4")
    private Integer usuarioDirectorTitularActual;

    @Schema(description = "Nombre completo del Director Titular Actual", example = "Víctor Hugo Morales Mamani")
    private String nombreDirectorTitularActual;
}

