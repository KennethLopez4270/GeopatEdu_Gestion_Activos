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
@Schema(description = "Información pública y de perfil de un usuario del sistema")
public class UsuarioDTO {

    @Schema(description = "Identificador único del usuario", example = "2")
    private Integer idUsuario;

    @Schema(description = "Carnet de identidad", example = "7654321LP")
    private String carnetIdentidad;

    @Schema(description = "Nombres", example = "María Elena")
    private String nombres;

    @Schema(description = "Apellidos", example = "Gómez Flores")
    private String apellidos;

    @Schema(description = "Código del rol (1: Administrador UBM, 3: Dirección Municipal de Educación (DME), 4: Director de Unidad Educativa, 5: Secretaría, 6: Conserje)", example = "4")
    private Integer rol;

    @Schema(description = "ID de la Unidad Educativa vinculada", example = "10")
    private Integer idUe;

    @Schema(description = "Nombre oficial de la Unidad Educativa vinculada", example = "U.E. Simón Bolívar")
    private String nombreColegio;

    @Schema(description = "Marca de baja lógica (false: activo, true: inactivo)", example = "false")
    private Boolean marcaBaja;

    @Schema(description = "Indica si el usuario es el director titular actual de su Unidad Educativa", example = "true")
    private Boolean esTitularActual;

    @Schema(description = "Indica si el usuario es director saliente en un proceso de Relevo de Custodia en curso", example = "false")
    private Boolean esSalienteEnRelevo;

    @Schema(description = "Indica si el usuario es director entrante en un proceso de Relevo de Custodia en curso", example = "false")
    private Boolean esEntranteEnRelevo;

    @Schema(description = "Indica si el usuario mantiene activos fijos vigentes bajo su custodia nominal", example = "false")
    private Boolean tieneActivosEnCustodia;
}
