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
@Schema(description = "Datos para rechazar una solicitud de dotación escolar")
public class DotacionRechazoDTO {

    @Schema(description = "ID del funcionario UBM que rechaza", example = "1")
    private Integer usuarioUbm;

    @Schema(description = "Motivo u observaciones técnicas obligatorias de rechazo", example = "Falta de stock presupuestario para la partida en gestión actual.")
    private String motivoRechazo;
}

