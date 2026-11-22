package bo.gob.lapaz.geopatedu.inventario.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos de un bien individual a incorporar mediante donación o compra interna")
public class DetalleIncorporacionCreateDTO {

    @Schema(description = "ID del ambiente donde se ubica provisional o definitivamente el bien", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idAmbiente;

    @Schema(description = "ID del ítem preseleccionado del catálogo municipal (opcional)", example = "6")
    private Integer idCatalogo;

    @Schema(description = "Nombre o denominación descriptiva del bien donado/adquirido", example = "Mesa de Roble Donada", requiredMode = Schema.RequiredMode.REQUIRED)
    private String nombreBien;

    @Schema(description = "Código del estado físico del bien", example = "701", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer estadoFisico;

    @Schema(description = "Descripción detallada de sus características técnicas y físicas", example = "Madera maciza lustrada, medidas 1.20x0.60m", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcionCaracteristicas;

    @Schema(description = "Costo de adquisición o valor estimado de la donación en Bs.", example = "850.00", requiredMode = Schema.RequiredMode.REQUIRED)
    private BigDecimal costoAdquisicion;

    @Schema(description = "Fotografía de evidencia física del bien (en bytes)")
    private byte[] fotoEvidencia;

    @Schema(description = "Fotografía de evidencia en formato Base64 / DataURL")
    private String evidenciaFoto;
}

