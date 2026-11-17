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
@Schema(description = "Información detallada de un edificio o infraestructura escolar")
public class SieInfraestructuraDTO {

    @Schema(description = "Identificador único de la infraestructura", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de infraestructura", example = "INFRA-8073001")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre o denominación del edificio", example = "Complejo Educativo Simón Bolívar")
    private String nombreEdificio;

    @Schema(description = "Polígono GPS o coordenadas perimetrales", example = "POLYGON((-68.135 -16.495, -68.134 -16.495, -68.134 -16.496, -68.135 -16.496, -68.135 -16.495))")
    private String areaPoligonoGps;

    @Schema(description = "ID del distrito municipal", example = "1")
    private Integer idDistrito;

    @Schema(description = "Número de distrito municipal", example = "1")
    private Integer numeroDistrito;

    @Schema(description = "Nombre de la subalcaldía", example = "Subalcaldía Centro")
    private String nombreSubalcaldia;

    @Schema(description = "Matrícula máxima por turno (Regla HU-14: mayor matrícula entre colegios que comparten el predio)", example = "850")
    private Integer matriculaMaximaTurno;

    @Schema(description = "Marca de baja lógica", example = "false")
    private Boolean marcaBaja;

    @Schema(description = "ID de la Unidad Educativa responsable de bienes compartidos", example = "1")
    private Integer idUeResponsable;

    @Schema(description = "Nombre de la Unidad Educativa responsable de bienes compartidos", example = "U.E. Copacabana \"C\" Secundaria")
    private String nombreUeResponsable;

    @Schema(description = "Nombre del director titular responsable de bienes compartidos", example = "Lic. René Gutiérrez Ramos")
    private String nombreDirectorResponsable;
}

