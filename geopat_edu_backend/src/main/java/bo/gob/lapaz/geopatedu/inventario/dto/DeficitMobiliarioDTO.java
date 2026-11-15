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
@Schema(description = "Balance semafórico de mobiliario y cálculo de déficit o superávit escolar (HU-14)")
public class DeficitMobiliarioDTO {

    @Schema(description = "ID del edificio de infraestructura evaluado", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de infraestructura física", example = "SIE-INF-001")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre del edificio escolar", example = "Módulo Educativo Central")
    private String nombreEdificio;

    @Schema(description = "Matrícula máxima registrada entre los turnos escolares que ocupan el edificio", example = "450")
    private Integer matriculaMaximaTurno;

    @Schema(description = "Total de mobiliario escolar operativo disponible (excluye estado físico irreparable)", example = "430")
    private Long totalMobiliarioOperativo;

    @Schema(description = "Diferencia neta (Mobiliario Operativo - Matrícula Máxima)", example = "-20")
    private Long diferenciaDeficitSuperavit;

    @Schema(description = "Estado semafórico resultante: DEFICIT_CRITICO (<0), EQUILIBRADO (0 a 20), SUPERAVIT (>20)", example = "DEFICIT_CRITICO")
    private String estadoSemaforo;
}

