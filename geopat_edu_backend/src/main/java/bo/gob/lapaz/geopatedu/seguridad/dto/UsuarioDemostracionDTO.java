package bo.gob.lapaz.geopatedu.seguridad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos reducidos de usuario para acceso de demostración en inicio de sesión")
public class UsuarioDemostracionDTO {

    @Schema(description = "Identificador único del usuario", example = "4")
    private Integer idUsuario;

    @Schema(description = "Código del rol asignado", example = "4")
    private Integer rol;

    @Schema(description = "Nombres del usuario", example = "Víctor Hugo")
    private String nombres;

    @Schema(description = "Apellidos del usuario", example = "Morales Mamani")
    private String apellidos;

    @Schema(description = "Carnet de identidad del usuario", example = "4000004")
    private String carnetIdentidad;

    @Schema(description = "Nombre oficial de la Unidad Educativa asociada", example = "U.E. Copacabana 'C' Secundaria")
    private String nombreColegio;

    @Schema(description = "Etiqueta del turno escolar", example = "Mañana")
    private String turno;
}
