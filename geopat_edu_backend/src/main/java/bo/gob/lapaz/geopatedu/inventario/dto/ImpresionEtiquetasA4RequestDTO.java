package bo.gob.lapaz.geopatedu.inventario.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ImpresionEtiquetasA4RequestDTO {

    /**
     * Lista de IDs de activos fijos vigentes a imprimir (obligatorio, no vacío, máx. 1000).
     */
    private List<Integer> idsActivos;

    /**
     * Formato de grilla en hoja A4: "3x8" (24 etiquetas/hoja, por defecto) o "2x7" (14 etiquetas/hoja).
     */
    @Builder.Default
    private String formatoGrilla = "3x8";

    /**
     * Cantidad de copias por cada activo (rango permitido 1..5, por defecto 1).
     */
    @Builder.Default
    private Integer copiasPorActivo = 1;

    /**
     * Motivo opcional de la impresión (máx. 200 caracteres).
     */
    private String motivo;
}
