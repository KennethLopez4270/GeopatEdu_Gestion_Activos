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
@Schema(description = "DTO de solicitud para la edición de un usuario activo")
public class UsuarioUpdateDTO {

    @NotBlank(message = "El carnet de identidad es obligatorio")
    @Size(max = 50, message = "El carnet de identidad no puede exceder 50 caracteres")
    @Schema(description = "Carnet de identidad actualizado del usuario", example = "7654321LP")
    private String carnetIdentidad;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden exceder 100 caracteres")
    @Schema(description = "Nombres actualizados del usuario", example = "María Elena")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden exceder 100 caracteres")
    @Schema(description = "Apellidos actualizados del usuario", example = "Gómez Flores")
    private String apellidos;

    @Schema(description = "Nueva contraseña opcional en texto plano (dejar nulo o vacío para conservar la actual; si se envía debe tener entre 6 y 100 caracteres)", example = "NuevaClave2026*")
    private String password;

    @NotNull(message = "El rol es obligatorio")
    @Schema(description = "Código del rol (1: Administrador UBM, 3: DME, 4: Director U.E., 5: Secretaría, 6: Conserje)", example = "4")
    private Integer rol;

    @Schema(description = "ID de la Unidad Educativa (opcional si es Director Rol 4 sin U.E. previa; obligatorio para Roles 5 y 6)", example = "10")
    private Integer idUe;

    @Schema(description = "ID del usuario autenticado que ejecuta la modificación", example = "1")
    private Integer usuarioModificacion;
}
