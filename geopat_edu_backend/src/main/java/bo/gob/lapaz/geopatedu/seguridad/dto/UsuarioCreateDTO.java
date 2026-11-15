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
@Schema(description = "DTO de solicitud para el registro de un nuevo usuario")
public class UsuarioCreateDTO {

    @Schema(description = "Carnet de identidad del nuevo usuario", example = "7654321LP")
    private String carnetIdentidad;

    @Schema(description = "Nombres del usuario", example = "María Elena")
    private String nombres;

    @Schema(description = "Apellidos del usuario", example = "Gómez Flores")
    private String apellidos;

    @Schema(description = "Contraseña inicial en texto plano (será cifrada con BCrypt)", example = "Clave2026*")
    private String password;

    @Schema(description = "Código del rol (1: Admin, 2: Técnico UBM, 3: Gestor DDE, 4: Director, 5: Secretaría)", example = "4")
    private Integer rol;

    @Schema(description = "ID de la Unidad Educativa (obligatorio para Director y Secretaría)", example = "10")
    private Integer idUe;

    @Schema(description = "ID del usuario que realiza el registro", example = "1")
    private Integer usuarioCreacion;
}
