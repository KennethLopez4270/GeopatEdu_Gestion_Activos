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
@Schema(description = "Solicitud de cambio de contraseña propia para el usuario autenticado")
public class CambioContrasenaDTO {

    @Schema(description = "Contraseña actual del usuario autenticado", requiredMode = Schema.RequiredMode.REQUIRED)
    private String passwordActual;

    @Schema(description = "Nueva contraseña deseada (mínimo 6 caracteres, distinta a la actual y a 123456)", requiredMode = Schema.RequiredMode.REQUIRED)
    private String passwordNueva;

    @Schema(description = "Confirmación de la nueva contraseña", requiredMode = Schema.RequiredMode.REQUIRED)
    private String confirmacionPassword;
}
