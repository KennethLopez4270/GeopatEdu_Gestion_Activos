package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos para el reporte o denuncia ciudadana sobre anomalías en activos fijos escolares (HU-15)")
public class DenunciaPublicaCreateDTO {

    @Schema(description = "Código patrimonial del activo observado o avistado", example = "PAT-2026-00001", requiredMode = Schema.RequiredMode.REQUIRED)
    private String codigoPatrimonial;

    @Schema(description = "Descripción detallada de la anomalía observada (ej. venta no autorizada, abandono, deterioro)", example = "El pupitre está siendo comercializado en feria informal", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcionAnomalia;

    @Schema(description = "Ubicación o referencia donde fue avistado el activo", example = "Calle 16 de Obrajes, frente a plaza distrital", requiredMode = Schema.RequiredMode.REQUIRED)
    private String ubicacionAvistamiento;
}

