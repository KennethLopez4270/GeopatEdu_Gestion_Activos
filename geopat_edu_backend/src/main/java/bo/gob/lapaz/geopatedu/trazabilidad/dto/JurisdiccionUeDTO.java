package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Detalle de una Unidad Educativa dentro de la jurisdicción de un Director")
public class JurisdiccionUeDTO {

    @Schema(description = "Identificador de la Unidad Educativa", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre oficial del colegio", example = "U.E. Copacabana 'C' Secundaria")
    private String nombreColegio;

    @Schema(description = "Código SIE académico", example = "80730091")
    private String codigoSieAcademico;

    @Schema(description = "Turno escolar", example = "1")
    private Integer turno;

    @Schema(description = "ID del predio escolar físico", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Nombre del predio escolar", example = "Módulo Educativo Copacabana")
    private String nombreEdificio;

    @Schema(description = "Código SIE de infraestructura", example = "80730099")
    private String codigoSieInfraestructura;

    @Schema(description = "Indica si el director tiene acceso y gestión operativa plena", example = "true")
    private boolean accesoPleno;

    @Schema(description = "Indica si el director se encuentra en modo solo revisión para traspaso", example = "false")
    private boolean soloRevisionYRelevo;

    @Schema(description = "ID del expediente de relevo de custodia asociado (si aplica)", example = "1")
    private Integer idRelevo;

    @Schema(description = "Estado del trámite de relevo de custodia (si aplica)", example = "PENDIENTE_FIRMA")
    private String estadoRelevo;

    @Schema(description = "Cantidad de activos que aún permanecen bajo la custodia de este director", example = "24")
    private Long totalActivosACustodia;
}
