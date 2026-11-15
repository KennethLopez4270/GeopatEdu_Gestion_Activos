package bo.gob.lapaz.geopatedu.migracion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Solicitud para vincular un bien de inventario histórico con un activo fijo oficial del padrón moderno")
public class VinculacionHistoricaCreateDTO {

    @Schema(description = "ID del activo histórico en registro_historico_activo", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idHistoricoActivo;

    @Schema(description = "ID del activo fijo oficial en activos_fijos", example = "45", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idActivo;

    @Schema(description = "ID del usuario técnico que realiza la homologación/vinculación", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioEjecutor;
}

