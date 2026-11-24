package bo.gob.lapaz.geopatedu.seguridad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "DTO para que un Director Titular (Rol 4) registre una nueva Secretaría (Rol 5) o Conserje (Rol 6) en su propia U.E.")
public class RegistrarPersonalApoyoDTO {

    @NotBlank(message = "El carnet de identidad es obligatorio")
    @Size(max = 50, message = "El carnet de identidad no puede exceder 50 caracteres")
    @Schema(description = "Carnet de identidad único del funcionario", example = "7654321")
    private String carnetIdentidad;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden exceder 100 caracteres")
    @Schema(description = "Nombres del funcionario", example = "Sonia")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden exceder 100 caracteres")
    @Schema(description = "Apellidos del funcionario", example = "Quispe Condori")
    private String apellidos;

    @NotBlank(message = "La contraseña inicial es obligatoria")
    @Size(min = 6, max = 100, message = "La contraseña debe tener entre 6 y 100 caracteres")
    @Schema(description = "Contraseña inicial en texto plano (será cifrada con BCrypt)", example = "Clave2026*")
    private String password;

    @NotNull(message = "El cargo (rol) es obligatorio")
    @Schema(description = "Código del rol permitido (5: Secretaría, 6: Conserje)", example = "5")
    private Integer rol;
}
