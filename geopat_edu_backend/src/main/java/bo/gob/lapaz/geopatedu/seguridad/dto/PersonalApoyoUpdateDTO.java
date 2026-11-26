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
@Schema(description = "DTO para editar Personal de Apoyo escolar (Secretaría Rol 5 / Conserje Rol 6) por UBM o Director Titular")
public class PersonalApoyoUpdateDTO {

    @NotBlank(message = "El carnet de identidad es obligatorio")
    @Size(max = 50, message = "El carnet de identidad no puede exceder 50 caracteres")
    @Schema(description = "Carnet de identidad actualizado del funcionario", example = "510001 LP")
    private String carnetIdentidad;

    @NotBlank(message = "Los nombres son obligatorios")
    @Size(max = 100, message = "Los nombres no pueden exceder 100 caracteres")
    @Schema(description = "Nombres actualizados del funcionario", example = "Ana María")
    private String nombres;

    @NotBlank(message = "Los apellidos son obligatorios")
    @Size(max = 100, message = "Los apellidos no pueden exceder 100 caracteres")
    @Schema(description = "Apellidos actualizados del funcionario", example = "Gómez Flores")
    private String apellidos;

    @Schema(description = "Nueva contraseña opcional en texto plano (dejar nulo o vacío para conservar la actual; si se envía debe tener entre 6 y 100 caracteres)", example = "NuevaClave2026*")
    private String password;

    @NotNull(message = "El cargo (rol) es obligatorio")
    @Schema(description = "Código del cargo permitido estrictamente en {5: Secretaría, 6: Conserje}", example = "5")
    private Integer rol;

    @Schema(description = "ID de la Unidad Educativa destino (solo aplicable en edición por Admin UBM; null desvincula al funcionario)", example = "10")
    private Integer idUe;

    @Schema(description = "ID del usuario operador (respaldo cuando no se envía token JWT)", example = "1")
    private Integer usuarioModificacion;
}
