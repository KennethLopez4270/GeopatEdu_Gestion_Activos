package bo.gob.lapaz.geopatedu.trazabilidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Control de plazos de relevo de custodia y semáforo de 90 días para monitoreo UBM")
public class MonitoreoPlazoRelevoDTO {

    @Schema(description = "ID del relevo de custodia", example = "1")
    private Integer idRelevo;

    @Schema(description = "ID de la Unidad Educativa", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre oficial de la Unidad Educativa", example = "U.E. Copacabana 'C' Secundaria")
    private String nombreColegio;

    @Schema(description = "Código SIE académico", example = "80730091")
    private String codigoSie;

    @Schema(description = "ID del Director Saliente", example = "4")
    private Integer idDirectorSaliente;

    @Schema(description = "Nombre completo del Director Saliente", example = "Víctor Hugo Morales Mamani")
    private String nombreDirectorSaliente;

    @Schema(description = "Carnet de identidad del Director Saliente", example = "4321098")
    private String carnetDirectorSaliente;

    @Schema(description = "ID del Director Entrante", example = "7")
    private Integer idDirectorEntrante;

    @Schema(description = "Nombre completo del Director Entrante", example = "Ramiro Paz")
    private String nombreDirectorEntrante;

    @Schema(description = "Carnet de identidad del Director Entrante", example = "5678901")
    private String carnetDirectorEntrante;

    @Schema(description = "Fecha de cambio de director / inicio del relevo", example = "2026-11-01T08:00:00")
    private LocalDateTime fechaCambioDirector;

    @Schema(description = "Fecha límite legal de 90 días", example = "2027-01-30T08:00:00")
    private LocalDateTime fechaLimite;

    @Schema(description = "Días transcurridos desde el cambio", example = "25")
    private Long diasTranscurridos;

    @Schema(description = "Días restantes de los 90 días", example = "65")
    private Long diasRestantes;

    @Schema(description = "Nivel de alerta del semáforo: NORMAL (<=60), ADVERTENCIA (61-80), CRITICO (81-90), VENCIDO (>90), COMPLETADO", example = "NORMAL")
    private String nivelAlerta;

    @Schema(description = "Cantidad de activos que aún permanecen bajo la custodia del saliente", example = "5")
    private Long activosPendientesCustodia;

    @Schema(description = "Estado del trámite de relevo", example = "PENDIENTE_FIRMA")
    private String estadoRelevo;
}
