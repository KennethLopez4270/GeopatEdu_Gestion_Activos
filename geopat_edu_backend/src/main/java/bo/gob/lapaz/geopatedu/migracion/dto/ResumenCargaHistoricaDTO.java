package bo.gob.lapaz.geopatedu.migracion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Resumen y métricas de procesamiento de carga masiva histórica (HU-04)")
public class ResumenCargaHistoricaDTO {

    @Schema(description = "ID asignado a la cabecera de custodia histórica", example = "1")
    private Integer idHistoricoCustodio;

    @Schema(description = "Código SIE procesado", example = "80730001")
    private String codigoSie;

    @Schema(description = "Nombre del centro educativo", example = "Colegio Nacional Simón Bolívar")
    private String centroEducativo;

    @Schema(description = "Macrodistrito municipal", example = "San Antonio")
    private String macrodistrito;

    @Schema(description = "Total de registros recibidos en el lote", example = "120")
    private Integer totalRecibidos;

    @Schema(description = "Total de activos insertados exitosamente", example = "115")
    private Integer totalInsertados;

    @Schema(description = "Total de activos extraídos del lote", example = "5")
    private Integer totalActivos;

    @Schema(description = "Total de ítems descartados por anomalías (vacíos o códigos duplicados)", example = "5")
    private Integer totalDescartadosPorAnomalia;

    @Schema(description = "Fecha y hora en que se procesó la carga en el sistema", example = "2026-03-20T16:45:00")
    private LocalDateTime fechaCargaSistema;

    @Schema(description = "Estado del lote en el flujo multipaso (1: En Revisión Director, 3: Pendiente UBM, 4: Homologado)", example = "1")
    private Integer estadoLote;

    @Schema(description = "Nombre del director firmante del inventario", example = "Prof. Juan Pérez")
    private String nombreDirector;

    @Schema(description = "Cédula de identidad del director", example = "3456789 LP")
    private String ciDirector;

    @Schema(description = "Turno escolar", example = "Mañana")
    private String turno;

    @Schema(description = "Lista detallada de ítems pertenecientes al lote")
    private List<RegistroHistoricoActivoDTO> items;
}

