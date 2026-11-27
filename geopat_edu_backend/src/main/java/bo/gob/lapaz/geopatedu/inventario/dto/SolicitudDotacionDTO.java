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

    @Schema(description = "Alias para cantidad de bienes solicitados", example = "50")
    private Integer cantidadSolicitada;

    @Schema(description = "Cantidad efectiva de bienes generados y entregados", example = "50")
    private Integer cantidadEntregada;

    @Schema(description = "ID del bien en el catálogo oficial municipal", example = "1")
    private Integer idCatalogo;

    @Schema(description = "Nombre oficial del bien catalogado", example = "Pupitre Unipersonal de Madera")
    private String nombreBien;

    @Schema(description = "Código de categoría del bien (1 = Mobiliario)", example = "1")
    private Integer categoria;

    @Schema(description = "Nombre descriptivo de la categoría del bien", example = "Mobiliario Escolar")
    private String nombreCategoria;

    @Schema(description = "Origen o canal del trámite (1 = Solicitud del Director, 2 = De Oficio DME)", example = "1")
    private Integer tipoOrigen;

    @Schema(description = "Descripción legible del origen del trámite", example = "Solicitud del Director")
    private String nombreTipoOrigen;

    @Schema(description = "ID del usuario que inició formalmente el trámite", example = "4")
    private Integer usuarioSolicitante;

    @Schema(description = "Nombre y apellido del usuario solicitante", example = "Prof. René Gutiérrez")
    private String nombreUsuarioSolicitante;

    @Schema(description = "Justificación técnica o pedido detallado", example = "Crecimiento de matrícula escolar")
    private String justificacion;

    @Schema(description = "Saldo del déficit de mobiliario al momento de solicitar", example = "-50")
    private Integer saldoAlSolicitar;

    @Schema(description = "Fecha de derivación por parte de la Dirección Municipal de Educación")
    private LocalDateTime fechaDerivacion;

    @Schema(description = "Fecha en que la UBM emite el dictamen de aprobación o rechazo")
    private LocalDateTime fechaDictamen;

    @Schema(description = "Fecha de recepción física oficial de los bienes en la Unidad Educativa")
    private LocalDateTime fechaRecepcion;

    @Schema(description = "Motivo formal registrado durante el dictamen técnico o rechazo")
    private String motivoDictamen;

    @Schema(description = "Código del estado del flujo (1: Solicitado, 2: Derivado a UBM, 3: Aprobado/Atendido, 4: Rechazado, 5: Recepcionado)", example = "1")
    private Integer estadoFlujo;

    @Schema(description = "Fecha y hora de registro de la solicitud", example = "2026-03-10T14:20:00")
    private LocalDateTime fechaSolicitud;

    @Schema(description = "ID del director solicitante", example = "10")
    private Integer usuarioDirector;

    @Schema(description = "Nombre y apellido del director titular/custodio", example = "Prof. René Gutiérrez")
    private String nombreUsuarioDirector;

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

    @Schema(description = "Número correlativo anual de 5 dígitos del Acta de Asignación generada", example = "ACTA-DOT-2026-00001")
    private String numeroActaAsignacion;

    @Schema(description = "Lista de códigos patrimoniales de 15 dígitos generados para esta dotación")
    private String codigosGenerados;

    @Schema(description = "Documento escaneado o foto del acta firmada por el Director")
    private String actaFirmadaBase64;

    @Schema(description = "Fecha de recepción y firma del Director")
    private LocalDateTime fechaRecepcionDirector;

    @Schema(description = "Indica si la dotación cuenta con acta firmada cargada en el sistema")
    private Boolean tieneActaFirmada;

    @Schema(description = "Código SIE de la Unidad Educativa o predio escolar", example = "80730091")
    private String codigoSie;

    @Schema(description = "Turno escolar de la Unidad Educativa beneficiada", example = "Mañana")
    private String turno;

    @Schema(description = "Indica si la Unidad Educativa beneficiaria cuenta con un Director Titular activo vinculado")
    private Boolean tieneDirectorTitularActivo;
}

