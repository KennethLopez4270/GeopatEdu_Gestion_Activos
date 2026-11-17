package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Resumen de cuadre de inventario físico vs declarado en un edificio para una gestión")
public class CuadreInventarioEdificioDTO {

    @Schema(description = "ID del edificio escolar (SIE)", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de infraestructura", example = "80730099")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre del edificio escolar", example = "Módulo Educativo Copacabana")
    private String nombreEdificio;

    @Schema(description = "Gestión fiscal analizada", example = "2026")
    private Integer gestion;

    @Schema(description = "Total de activos físicos activos registrados en el edificio", example = "45")
    private Integer totalActivosFisicos;

    @Schema(description = "Suma de activos incluidos en las actas vigentes de esa gestión", example = "45")
    private Integer totalActivosDeclarados;

    @Schema(description = "Diferencia neta (físicos - declarados)", example = "0")
    private Integer diferencia;

    @Schema(description = "Indica si el edificio está perfectamente cuadrado sin faltantes ni solapamientos", example = "true")
    private Boolean estaCuadrado;

    @Schema(description = "Lista de códigos patrimoniales de activos físicos que faltan por declarar")
    private List<String> activosFaltantes;

    @Schema(description = "Lista de códigos patrimoniales de activos que sobran o están duplicados/solapados")
    private List<String> activosSobrantes;

    @Schema(description = "Cantidad de actas activas evaluadas en la gestión")
    private Integer cantidadActas;
}
