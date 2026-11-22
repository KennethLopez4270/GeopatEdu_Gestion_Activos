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
@Schema(description = "DTO de solicitud para actualización de un predio o edificio de infraestructura educativa")
public class SieInfraestructuraUpdateDTO {

    @Schema(description = "Código SIE único de la infraestructura", example = "INFRA-8073001")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre o denominación del edificio escolar", example = "Complejo Educativo Simón Bolívar")
    private String nombreEdificio;

    @Schema(description = "Polígono WKT o definición perimetral GPS", example = "POLYGON((-68.135 -16.495, -68.134 -16.495, -68.134 -16.496, -68.135 -16.496, -68.135 -16.495))")
    private String areaPoligonoGps;

    @Schema(description = "ID del distrito municipal donde se ubica el edificio", example = "1")
    private Integer idDistrito;

    @Schema(description = "ID de la Unidad Educativa responsable de los ambientes compartidos", example = "1")
    private Integer idUeResponsable;

    @Schema(description = "ID del usuario que realiza la modificación (UBM Rol 1 o DME Rol 3)", example = "1")
    private Integer usuarioModificacion;

    @Schema(description = "Observaciones o justificación del cambio", example = "Actualización técnica de datos prediales y custodia compartida")
    private String observaciones;
}
