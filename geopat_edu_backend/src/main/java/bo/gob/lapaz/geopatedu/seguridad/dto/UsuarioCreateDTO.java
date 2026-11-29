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
@Schema(description = "DTO de solicitud para el registro de un nuevo usuario")
public class UsuarioCreateDTO {

    @NotBlank(message = "El carnet de identidad es obligatorio")
    @Size(max = 50, message = "El carnet de identidad no puede exceder 50 caracteres")
    @Schema(description = "Carnet de identidad del nuevo usuario", example = "7654321LP")
    private String carnetIdentidad;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden exceder 100 caracteres")
    @Schema(description = "Nombres del usuario", example = "María Elena")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden exceder 100 caracteres")
    @Schema(description = "Apellidos del usuario", example = "Gómez Flores")
    private String apellidos;

    @Size(max = 100, message = "La contraseña no puede exceder 100 caracteres")
    @Schema(description = "Contraseña inicial en texto plano (opcional; si se omite se asigna Password123!, caso contrario debe cumplir la política de seguridad)", example = "Password123!")
    private String password;

    @NotNull(message = "El rol es obligatorio")
    @Schema(description = "Código del rol (1: Administrador UBM, 3: Dirección Municipal de Educación (DME), 4: Director de Unidad Educativa, 5: Secretaría, 6: Conserje)", example = "4")
    private Integer rol;

    @Schema(description = "ID de la Unidad Educativa (obligatorio para Director y Secretaría)", example = "10")
    private Integer idUe;

    @Schema(description = "ID del usuario que realiza el registro", example = "1")
    private Integer usuarioCreacion;

    @Schema(description = "Bandera de confirmación explícita requerida cuando la Unidad Educativa ya cuenta con un director titular activo", example = "true")
    private Boolean confirmarCambioDirector;

    @Schema(description = "Bandera opcional para registrar un Director (Rol 4) disponible en catálogo sin Unidad Educativa inicial (usado en reasignación masiva)", example = "false")
    private Boolean permitirSinUe;
}
