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
@Schema(description = "Respuesta de autenticación exitosa con datos de perfil y token de sesión")
public class AuthResponseDTO {

    @Schema(description = "Identificador único del usuario", example = "1")
    private Integer idUsuario;

    @Schema(description = "Carnet de identidad del usuario", example = "1234567LP")
    private String carnetIdentidad;

    @Schema(description = "Nombres del usuario", example = "Juan Carlos")
    private String nombres;

    @Schema(description = "Apellidos del usuario", example = "Pérez Rodríguez")
    private String apellidos;

    @Schema(description = "Código del rol asignado según catálogo", example = "4")
    private Integer rol;

    @Schema(description = "ID de la Unidad Educativa asociada (si aplica)", example = "15")
    private Integer idUe;

    @Schema(description = "Nombre oficial de la Unidad Educativa asociada", example = "U.E. Simón Bolívar")
    private String nombreColegio;

    @Schema(description = "Token de sesión generado", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private String token;

    @Schema(description = "Indica si el usuario ingresó con la contraseña por defecto (123456) y se recomienda cambiarla", example = "true")
    private Boolean requiereCambioPassword;
}
