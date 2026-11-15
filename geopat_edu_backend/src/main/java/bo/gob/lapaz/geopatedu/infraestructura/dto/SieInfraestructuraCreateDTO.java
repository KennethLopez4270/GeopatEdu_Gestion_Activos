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
@Schema(description = "DTO de solicitud para registro de un predio o edificio de infraestructura educativa")
public class SieInfraestructuraCreateDTO {

    @Schema(description = "Código SIE único de la infraestructura", example = "INFRA-8073001")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre o denominación del edificio escolar", example = "Complejo Educativo Simón Bolívar")
    private String nombreEdificio;

    @Schema(description = "Polígono WKT o definición perimetral GPS", example = "POLYGON((-68.135 -16.495, -68.134 -16.495, -68.134 -16.496, -68.135 -16.496, -68.135 -16.495))")
    private String areaPoligonoGps;

    @Schema(description = "ID del distrito municipal donde se ubica el edificio", example = "1")
    private Integer idDistrito;

    @Schema(description = "ID del usuario que registra la infraestructura", example = "1")
    private Integer usuarioCreacion;
}

