package bo.gob.lapaz.geopatedu.seguridad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Credenciales para inicio de sesión en el sistema")
public class LoginRequestDTO {

    @NotBlank(message = "El carnet de identidad es obligatorio")
    @Schema(description = "Carnet de identidad del usuario", example = "1234567LP")
    private String carnetIdentidad;

    @NotBlank(message = "La contraseña es obligatoria")
    @Schema(description = "Contraseña en texto plano para validación", example = "MiPasswordSeguro123")
    private String password;

    @Schema(description = "Dirección IP de origen (opcional/legado; el servidor obtiene la IP real de la petición HTTP)", example = "192.168.1.100")
    private String ipOrigen;
}
