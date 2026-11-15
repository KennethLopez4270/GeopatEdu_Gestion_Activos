package bo.gob.lapaz.geopatedu.inventario.dto;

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
@Schema(description = "Datos de aprobación y facilitador de registro de activos dotados por UBM")
public class DotacionAprobarRegistrarDTO {

    @Schema(description = "ID del funcionario UBM", example = "1")
    private Integer usuarioUbm;

    @Schema(description = "ID del ambiente o aula de destino en la Unidad Educativa", example = "10")
    private Integer idAmbienteDestino;

    @Schema(description = "ID del bien en el catálogo oficial municipal", example = "1")
    private Integer idCatalogo;

    @Schema(description = "Cantidad de activos a generar y registrar", example = "30")
    private Integer cantidad;

    @Schema(description = "Marca comercial sugerida", example = "GAMLP Estándar")
    private String marca;

    @Schema(description = "Modelo del bien", example = "Pedagógico 2026")
    private String modelo;

    @Schema(description = "Color predominante", example = "Azul / Madera")
    private String color;

    @Schema(description = "Observaciones técnicas", example = "Dotación anual conforme POA")
    private String observaciones;

    @Schema(description = "Lista opcional de ítems específicos si se cargaron vía Excel o facilitador detallado")
    private List<DotacionItemDetalleDTO> items;
}

