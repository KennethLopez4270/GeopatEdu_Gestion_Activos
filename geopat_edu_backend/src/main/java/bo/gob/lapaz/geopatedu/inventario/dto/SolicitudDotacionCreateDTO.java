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
@Schema(description = "Datos para crear una nueva solicitud de dotación de mobiliario escolar (HU-14)")
public class SolicitudDotacionCreateDTO {

    @Schema(description = "ID de la Unidad Educativa solicitante", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer idUe;

    @Schema(description = "ID del director que realiza la solicitud", example = "10", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer usuarioDirector;

    @Schema(description = "Descripción o justificación del requerimiento de dotación", example = "Requerimiento urgente de pupitres unipersonales para aulas de primer grado", requiredMode = Schema.RequiredMode.REQUIRED)
    private String descripcionPedido;

    @Schema(description = "Cantidad de unidades requeridas", example = "50", requiredMode = Schema.RequiredMode.REQUIRED)
    private Integer cantidad;

    @Schema(description = "ID del bien del catálogo solicitado", example = "2")
    private Integer idCatalogo;

    @Schema(description = "ID del usuario solicitante que inicia el trámite", example = "3")
    private Integer usuarioSolicitante;

    @Schema(description = "Justificación técnica complementaria", example = "Déficit crítico por incremento de alumnado")
    private String justificacion;

    @Schema(description = "Tipo de origen (1: Solicitud Director, 2: De Oficio DME)", example = "1")
    private Integer tipoOrigen;
}

