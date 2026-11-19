package bo.gob.lapaz.geopatedu.trazabilidad.dto;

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
@Schema(description = "Datos informativos de un trámite de Relevo de Custodia Directiva Escolar en 3 Etapas")
public class RelevoCustodiaDTO {

    @Schema(description = "ID del movimiento de relevo en historial_movimientos", example = "101")
    private Integer idMovimiento;

    @Schema(description = "ID del expediente maestro en relevos_custodia", example = "1")
    private Integer idRelevo;

    @Schema(description = "ID de la Unidad Educativa relevada", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre oficial de la Unidad Educativa", example = "U.E. Copacabana \"C\"")
    private String nombreColegio;

    @Schema(description = "Código SIE Académico oficial", example = "80730001")
    private String codigoSieAcademico;

    @Schema(description = "Turno escolar", example = "Turno Mañana")
    private String turnoDesc;

    @Schema(description = "ID del director saliente", example = "4")
    private Integer idUsuarioSaliente;

    @Schema(description = "Nombre completo del director saliente", example = "Víctor Hugo Morales Mamani")
    private String nombreDirectorSaliente;

    @Schema(description = "Carnet de identidad del director saliente", example = "4000004")
    private String carnetDirectorSaliente;

    @Schema(description = "ID del director entrante", example = "7")
    private Integer idUsuarioEntrante;

    @Schema(description = "Nombre completo del director entrante", example = "Rolando Mendoza Tapia")
    private String nombreDirectorEntrante;

    @Schema(description = "Carnet de identidad del director entrante", example = "4000007")
    private String carnetDirectorEntrante;

    @Schema(description = "Total de activos comprendidos en el relevo", example = "45")
    private Integer totalActivos;

    @Schema(description = "Tipo de alcance del relevo (1 = solo exclusivos, 3 = completa)", example = "1")
    private Integer tipoAlcance;

    @Schema(description = "Nombre legible del alcance del relevo", example = "Solo Bienes Exclusivos")
    private String nombreAlcance;

    @Schema(description = "Lista de IDs de activos incluidos en el inventario del relevo")
    private List<Integer> idsActivos;

    @Schema(description = "Fecha de registro o inicio de entrega", example = "2026-03-25T10:00:00")
    private LocalDateTime fechaRegistro;

    @Schema(description = "Fecha de resolución o cierre UBM", example = "2026-03-26T14:30:00")
    private LocalDateTime fechaAutorizacion;

    @Schema(description = "Código de estado del trámite (2=PENDIENTE_FIRMA_ENTRANTE, 3=PENDIENTE_APROBACION_UBM, 4=APROBADO_UBM, 5=OBSERVADO)", example = "2")
    private Integer estadoTramite;

    @Schema(description = "Descripción legible del estado del trámite", example = "Pendiente Firma Director Entrante")
    private String estadoTramiteDesc;

    @Schema(description = "Código UUID inmutable para verificación del acta", example = "9b1deb4d-3b7d-4bad-9bdd-2b0d7b3dcb6d")
    private String codigoVerificacionUuid;

    @Schema(description = "Observaciones o justificativo del relevo", example = "Corte de gestión y entrega formal de inventario físico")
    private String observaciones;

    @Schema(description = "Número de resolución administrativa de respaldo UBM", example = "RES-UBM-2026-015")
    private String nroResolucionRespaldo;

    @Schema(description = "Indica si el documento firmado y escaneado por ambos directores ya fue subido al sistema", example = "true")
    private Boolean tienePdfFirmado;

    @Schema(description = "Estado textual formal del expediente en relevos_custodia", example = "PENDIENTE_FIRMA")
    private String estadoRelevo;

    @Schema(description = "Fecha de inicio del trámite en relevos_custodia", example = "2026-03-25T10:00:00")
    private LocalDateTime fechaInicioProceso;

    @Schema(description = "Fecha límite estimada para concluir el trámite (15 días)", example = "2026-04-09T10:00:00")
    private LocalDateTime fechaLimiteEstimada;

    @Schema(description = "Fecha formal de resolución o cierre UBM", example = "2026-03-26T14:30:00")
    private LocalDateTime fechaResolucionAprobacion;

    @Schema(description = "Días transcurridos desde el inicio del trámite", example = "3")
    private Long diasTranscurridos;

    @Schema(description = "Días de retraso acumulados si superó la fecha límite", example = "0")
    private Long diasRetraso;

    @Schema(description = "Indica si el trámite superó la fecha límite sin concluir", example = "false")
    private Boolean estaVencido;

    @Schema(description = "Indica si existe el documento acta firmado guardado en relevos_custodia", example = "true")
    private Boolean tieneDocumentoActa;

    @Schema(description = "Total de activos comprendidos en el relevo que se encuentran en trámite de baja (estados 1, 3 o 5)", example = "2")
    private Integer totalActivosEnBaja;

    @Schema(description = "Lista de IDs de activos en trámite preventivo de baja")
    private List<Integer> idsActivosEnBaja;

    @Schema(description = "Desglose informativo de los bienes comprendidos en el padrón del relevo")
    private List<ActivoRelevoResumenDTO> detalleActivos;
}

