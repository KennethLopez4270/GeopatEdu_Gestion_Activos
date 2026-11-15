package bo.gob.lapaz.geopatedu.inventario.dto;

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
@Schema(description = "Datos informativos de una solicitud de dotación de mobiliario escolar")
public class SolicitudDotacionDTO {

    @Schema(description = "ID único de la solicitud de dotación", example = "1")
    private Integer idSolicitudDotacion;

    @Schema(description = "ID de la Unidad Educativa solicitante", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre oficial del colegio", example = "Colegio Nacional Simón Bolívar")
    private String nombreColegio;

    @Schema(description = "Descripción detallada del pedido de dotación", example = "Requerimiento de 50 pupitres")
    private String descripcionPedido;

    @Schema(description = "Cantidad de bienes solicitados", example = "50")
    private Integer cantidad;

    @Schema(description = "Código del estado del flujo (1: Solicitado, 2: Derivado a UBM, 3: Aprobado/Atendido, 4: Rechazado)", example = "1")
    private Integer estadoFlujo;

    @Schema(description = "Fecha y hora de registro de la solicitud", example = "2026-03-10T14:20:00")
    private LocalDateTime fechaSolicitud;

    @Schema(description = "ID del director solicitante", example = "10")
    private Integer usuarioDirector;

    @Schema(description = "ID del usuario de la Dirección de Educación que derivó el trámite", example = "3")
    private Integer usuarioDirEducacion;

    @Schema(description = "ID del funcionario UBM que dictaminó la dotación", example = "5")
    private Integer usuarioUbm;

    @Schema(description = "Motivo u observaciones en caso de rechazo por UBM")
    private String motivoRechazo;

    @Schema(description = "ID del ambiente o aula de destino para los activos dotados")
    private Integer idAmbienteDestino;

    @Schema(description = "Nombre del aula o ambiente destino")
    private String nombreAmbienteDestino;

    @Schema(description = "Número correlativo del Acta de Asignación generada", example = "ACTA-DOT-2026-0001")
    private String numeroActaAsignacion;

    @Schema(description = "Lista de códigos patrimoniales de 15 dígitos generados para esta dotación")
    private String codigosGenerados;

    @Schema(description = "Documento escaneado o foto del acta firmada por el Director")
    private String actaFirmadaBase64;

    @Schema(description = "Fecha de recepción y firma del Director")
    private LocalDateTime fechaRecepcionDirector;
}

