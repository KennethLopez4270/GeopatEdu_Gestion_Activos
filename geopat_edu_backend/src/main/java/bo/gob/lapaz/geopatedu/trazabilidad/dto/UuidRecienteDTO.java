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
@Schema(description = "Resumen de código UUID emitido recientemente para pruebas rápidas")
public class UuidRecienteDTO {

    @Schema(description = "Código UUID", example = "550e8400-e29b-41d4-a716-446655440001")
    private String uuid;

    @Schema(description = "Tipo de documento", example = "DECLARACIÓN JURADA ANUAL")
    private String tipoDocumento;

    @Schema(description = "Unidad Educativa", example = "Copacabana")
    private String unidadEducativa;

    @Schema(description = "Código SIE", example = "80730099")
    private String codigoSie;

    @Schema(description = "Fecha de emisión")
    private LocalDateTime fechaHora;

    @Schema(description = "Estado oficial", example = "Consolidada y Archivada")
    private String estadoOficial;
}

