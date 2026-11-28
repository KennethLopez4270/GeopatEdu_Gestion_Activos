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
@Schema(description = "Línea de tiempo cronológica y registro de trazabilidad de un activo fijo (HU-09)")
public class HistorialMovimientoDTO {

    @Schema(description = "ID único del registro de movimiento", example = "10")
    private Integer idMovimiento;

    @Schema(description = "ID del activo fijo", example = "1")
    private Integer idActivo;

    @Schema(description = "Código patrimonial oficial del activo", example = "PAT-2026-00001")
    private String codigoPatrimonial;

    @Schema(description = "Nombre oficial del bien según catálogo", example = "Pupitre Unipersonal Escolar")
    private String nombreBien;

    @Schema(description = "Código del tipo de movimiento (Asignación, Traslado, Traspaso, Baja, Inspección, etc.)", example = "2")
    private Integer tipoMovimiento;

    @Schema(description = "Nombre legible del tipo de movimiento", example = "Asignación Inicial")
    private String nombreTipoMovimiento;

    @Schema(description = "Código del estado del movimiento (Pendiente, VoBo, Aprobado, Rechazado)", example = "4")
    private Integer estadoMovimiento;

    @Schema(description = "ID del usuario emisor o solicitante", example = "10")
    private Integer usuarioEmisor;

    @Schema(description = "ID del usuario receptor de custodia (si aplica)", example = "12")
    private Integer usuarioReceptor;

    @Schema(description = "ID del usuario que autorizó el movimiento", example = "2")
    private Integer usuarioAutorizador;

    @Schema(description = "ID del ambiente origen", example = "1")
    private Integer idAmbienteOrigen;

    @Schema(description = "Nombre del ambiente origen", example = "Aula 101 - Primaria")
    private String nombreAmbienteOrigen;

    @Schema(description = "ID del ambiente destino", example = "3")
    private Integer idAmbienteDestino;

    @Schema(description = "Nombre del ambiente destino", example = "Aula 201 - Secundaria")
    private String nombreAmbienteDestino;

    @Schema(description = "Tipo de uso del ambiente origen (1=Exclusivo, 2=Compartido)", example = "1")
    private Integer tipoUsoAmbienteOrigen;

    @Schema(description = "Tipo de uso del ambiente destino (1=Exclusivo, 2=Compartido)", example = "2")
    private Integer tipoUsoAmbienteDestino;

    @Schema(description = "Nombre y apellido del usuario solicitante/emisor", example = "Sonia Quispe Condori")
    private String nombreUsuarioEmisor;

    @Schema(description = "Rol del usuario solicitante/emisor (4=Director, 5=Secretaría)", example = "5")
    private Integer rolUsuarioEmisor;

    @Schema(description = "Nombre y apellido del usuario receptor", example = "Rolando Mendoza")
    private String nombreUsuarioReceptor;

    @Schema(description = "Nombre y apellido del usuario autorizador", example = "Víctor Hugo Morales")
    private String nombreUsuarioAutorizador;

    @Schema(description = "ID de la Unidad Educativa asociada", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre de la Unidad Educativa", example = "U.E. Copacabana \"C\"")
    private String nombreColegio;

    @Schema(description = "Alias para estado del movimiento (1=PENDIENTE, 4=APROBADO, 5=RECHAZADO)", example = "4")
    private Integer estadoTramite;

    @Schema(description = "Coordenadas GPS de captura o ejecución", example = "-16.500210,-68.132450")
    private String coordenadasGps;

    @Schema(description = "Observaciones o justificativo del movimiento", example = "Reubicación autorizada")
    private String observaciones;

    @Schema(description = "Número de resolución administrativa o documento de respaldo", example = "RES-ADM-2026-012")
    private String nroResolucionRespaldo;

    @Schema(description = "Código de verificación UUID inmutable para auditoría y trazabilidad", example = "550e8400-e29b-41d4-a716-446655440000")
    private String codigoVerificacionUuid;

    @Schema(description = "Fecha y hora en que ocurrió o se solicitó el movimiento", example = "2026-03-25T14:30:00")
    private LocalDateTime fechaHoraMovimiento;

    @Schema(description = "Fecha y hora en que se autorizó formalmente el movimiento", example = "2026-03-25T15:00:00")
    private LocalDateTime fechaAutorizacion;

    @Schema(description = "Indica si el movimiento cuenta con respaldo fotográfico digital", example = "true")
    private Boolean tieneEvidenciaFotografica;

    @Schema(description = "Indica si el movimiento cuenta con documento sellado digitalizado", example = "true")
    private Boolean estaSellado;

    @Schema(description = "Indica si existe archivo digital de documento de respaldo sellado", example = "true")
    private Boolean tieneDocumentoSellado;

    @Schema(description = "Fotografía o evidencia en DataURL/Base64 adjunta al reporte de daño o baja")
    private String evidenciaFoto;

    @Schema(description = "Dictamen técnico o fundamentación de la UBM al resolver el trámite")
    private String dictamenUbm;

    @Schema(description = "Estado físico del activo (1=Bueno, 2=Regular, 3=Malo, 4=Irreparable)", example = "3")
    private Integer estadoFisico;

    @Schema(description = "Indica si el activo sigue operativo en aula", example = "false")
    private Boolean esOperativo;

    @Schema(description = "Indica si el trámite cuenta con expediente PDF escaneado adjunto", example = "true")
    private Boolean tieneExpedientePdf;

    @Schema(description = "Nombre original del archivo PDF del expediente escaneado", example = "expediente_siniestro_aula101.pdf")
    private String expedienteNombreArchivo;

    @Schema(description = "Tamaño en bytes del archivo PDF del expediente escaneado", example = "2048500")
    private Long expedienteTamanoBytes;

    @Schema(description = "Hash criptográfico SHA-256 del archivo PDF para auditoría forense", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    private String expedienteHashSha256;

    @Schema(description = "Fecha y hora en que se subió o reemplazó el expediente PDF", example = "2026-11-18T16:00:00")
    private LocalDateTime expedienteFechaSubida;

    @Schema(description = "ID del usuario que subió o reemplazó el expediente PDF", example = "4")
    private Integer expedienteUsuarioSubida;

    @Schema(description = "Nombre del usuario que subió o reemplazó el expediente PDF", example = "Prof. Kenneth Director")
    private String expedienteNombreUsuarioSubida;

    @Schema(description = "Cantidad total de documentos adjuntos activos registrados en documentos_adjuntos_tramite", example = "3")
    private Integer cantidadAdjuntos;

    @Schema(description = "Total de documentos y evidencias adjuntas del expediente (con fallback legado cuando hay 0 filas en tabla multi-adjuntos)", example = "3")
    private Integer totalDocumentosAdjuntos;

    @Schema(description = "Fecha de la observación previa emitida por la UBM si el trámite fue observado")
    private LocalDateTime fechaObservacionUbm;

    @Schema(description = "ID del usuario custodio asignado al activo", example = "4")
    private Integer usuarioCustodio;

    @Schema(description = "Nombre y apellido del usuario custodio asignado al activo", example = "Víctor Hugo Morales")
    private String nombreUsuarioCustodio;

    @Schema(description = "Descripción técnica / características del bien patrimonial")
    private String descripcionActivo;

    @Schema(description = "Nombre legible de la categoría del bien patrimonial", example = "Mobiliario Escolar y de Oficina")
    private String nombreCategoria;

    @Schema(description = "Código del tipo o motivo oficial de baja patrimonial (conceptos grupo_id = 17)", example = "1")
    private Integer tipoBaja;

    @Schema(description = "Nombre legible del tipo o motivo oficial de baja patrimonial", example = "Deterioro o Desgaste Irreparable")
    private String nombreTipoBaja;
}

