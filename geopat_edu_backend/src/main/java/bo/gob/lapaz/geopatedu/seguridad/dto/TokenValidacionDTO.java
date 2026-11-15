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
@Schema(description = "Resultado de la validación y decodificación de un token JWT (HU-01)")
public class TokenValidacionDTO {

    @Schema(description = "Indica si el token es auténtico y no ha expirado", example = "true")
    private boolean valido;

    @Schema(description = "Carnet de identidad del titular del token (subject)", example = "8492019")
    private String carnetIdentidad;

    @Schema(description = "ID del usuario en la base de datos", example = "1")
    private Integer idUsuario;

    @Schema(description = "Código del rol asignado", example = "1")
    private Integer rol;

    @Schema(description = "Nombres del usuario", example = "Carlos")
    private String nombres;

    @Schema(description = "Apellidos del usuario", example = "Mamani Choque")
    private String apellidos;

    @Schema(description = "ID de la Unidad Educativa si corresponde", example = "5")
    private Integer idUe;

    @Schema(description = "Mensaje descriptivo del resultado de validación", example = "Token válido y activo")
    private String mensaje;
}

