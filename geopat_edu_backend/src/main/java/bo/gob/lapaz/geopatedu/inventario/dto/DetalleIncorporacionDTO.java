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
@Schema(description = "Datos informativos de un bien individual dentro de una solicitud de incorporación")
public class DetalleIncorporacionDTO {

    @Schema(description = "ID del registro de detalle de incorporación", example = "1")
    private Integer idDetalleInc;

    @Schema(description = "ID del ambiente donde se ubica el bien", example = "1")
    private Integer idAmbiente;

    @Schema(description = "Nombre del ambiente", example = "Aula 101 - Primaria")
    private String nombreAmbiente;

    @Schema(description = "ID del ítem asignado en el catálogo institucional", example = "5")
    private Integer idCatalogo;

    @Schema(description = "Nombre o denominación del bien", example = "Mesa de Roble Donada")
    private String nombreBien;

    @Schema(description = "Código del estado físico del bien", example = "701")
    private Integer estadoFisico;

    @Schema(description = "Descripción de características físicas y técnicas", example = "Madera maciza lustrada, medidas 1.20x0.60m")
    private String descripcionCaracteristicas;

    @Schema(description = "Costo de adquisición o avalúo", example = "850.00")
    private BigDecimal costoAdquisicion;

    @Schema(description = "Fotografía de evidencia en formato Base64 / DataURL")
    private String evidenciaFoto;

    @Schema(description = "Nombre legible del estado físico", example = "BUENO")
    private String nombreEstadoFisico;

    @Schema(description = "Código clasificador del catálogo", example = "43110")
    private String codigoClasificador;

    @Schema(description = "Nombre oficial del bien en catálogo", example = "Computadora de Escritorio Core i7")
    private String nombreBienCatalogo;
}

