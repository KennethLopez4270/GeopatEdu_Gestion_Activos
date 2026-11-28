package bo.gob.lapaz.geopatedu.inventario.dto;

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
@Schema(description = "Datos informativos de un trámite de solicitud de incorporación de bienes")
public class SolicitudIncorporacionDTO {

    @Schema(description = "ID único de la solicitud de incorporación", example = "1")
    private Integer idSolicitudInc;

    @Schema(description = "ID de la Unidad Educativa solicitante", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre oficial del colegio", example = "Colegio Nacional Simón Bolívar")
    private String nombreColegio;

    @Schema(description = "ID del usuario director solicitante", example = "10")
    private Integer usuarioDirector;

    @Schema(description = "ID del evaluador técnico UBM asignado", example = "5")
    private Integer usuarioEvaluadorUbm;

    @Schema(description = "Código del origen de incorporación", example = "2")
    private Integer origenIncorporacion;

    @Schema(description = "Código del estado del trámite (1: Pendiente UBM, 2: Procesado/Aprobado, 3: Observado)", example = "1")
    private Integer estadoTramite;

    @Schema(description = "Observaciones emitidas durante la evaluación técnica", example = "Aprobado sin observaciones")
    private String observacion;

    @Schema(description = "Fecha y hora del registro de la solicitud", example = "2026-03-15T09:30:00")
    private LocalDateTime fechaRegistro;

    @Schema(description = "Código del estado físico constatado (1=Bueno, 2=Regular, 3=Malo)", example = "1")
    private Integer estadoFisico;

    @Schema(description = "Nombre legible del estado físico", example = "BUENO")
    private String nombreEstadoFisico;

    @Schema(description = "Costo estimado o facturado en Bs.", example = "850.00")
    private java.math.BigDecimal costoEstimado;

    @Schema(description = "Fotografía de evidencia del activo (Base64/DataURL)")
    private String evidenciaFoto;

    @Schema(description = "Nombre legible del origen de incorporación", example = "Donación (ONG / Junta Escolar / Externa)")
    private String nombreOrigen;

    @Schema(description = "Nombre legible del estado del trámite", example = "Pendiente de Homologación UBM")
    private String nombreEstadoTramite;

    @Schema(description = "Indica si tiene documento de acta adjunto")
    private Boolean tieneDocumentoActa;

    @Schema(description = "Cantidad total de documentos y evidencias adjuntas activas (incluye respaldo legado si aplica)", example = "2")
    private Integer totalDocumentosAdjuntos;

    @Schema(description = "Lista de bienes incorporados o propuestos en el trámite")
    private List<DetalleIncorporacionDTO> detalles;
}

