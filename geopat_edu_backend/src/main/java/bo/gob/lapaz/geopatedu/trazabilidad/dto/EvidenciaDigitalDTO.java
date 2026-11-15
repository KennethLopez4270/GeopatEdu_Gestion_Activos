package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos informativos de la evidencia fotográfica digital asociada a un movimiento")
public class EvidenciaDigitalDTO {

    @Schema(description = "ID único de la evidencia digital", example = "1")
    private Integer idEvidencia;

    @Schema(description = "ID del movimiento asociado", example = "10")
    private Integer idMovimiento;

    @Schema(description = "Código UUID de verificación inmutable", example = "550e8400-e29b-41d4-a716-446655440000")
    private String codigoVerificacionUuid;

    @Schema(description = "Fecha y hora de subida de la evidencia", example = "2026-03-25T14:30:00")
    private LocalDateTime fechaSubida;
}

