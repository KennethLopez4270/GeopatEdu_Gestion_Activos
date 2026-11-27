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
@Schema(description = "Declaración Jurada o Acta de Recepción Digital completa con respaldo UUID (HU-13)")
public class DeclaracionJuradaDTO {

    @Schema(description = "ID único de la declaración jurada", example = "1")
    private Integer idDeclaracion;

    @Schema(description = "Código de verificación UUID inmutable para autenticación y control social", example = "550e8400-e29b-41d4-a716-446655440000")
    private String codigoVerificacionUuid;

    @Schema(description = "Huella digital criptográfica SHA-256 determinística del padrón congelado en la declaración", example = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
    private String hashSha256Padron;

    @Schema(description = "Indica si la declaración jurada fue emitida de forma asistida por la Unidad de Bienes Muebles (UBM)", example = "false")
    private Boolean emisionAsistidaUbm;

    @Schema(description = "Código del tipo de acta", example = "1001")
    private Integer tipoActa;

    @Schema(description = "Tipo de alcance del acta (1 = solo exclusivos, 2 = solo compartidos, 3 = completa)", example = "1")
    private Integer tipoAlcance;

    @Schema(description = "Nombre descriptivo del alcance del acta", example = "Solo Bienes Exclusivos")
    private String nombreAlcance;

    @Schema(description = "Indica si la declaración ya cuenta con documento físico sellado", example = "false")
    private Boolean estaSellado;

    @Schema(description = "Fecha y hora en que se registró el documento sellado", example = "2026-03-26T10:00:00")
    private LocalDateTime fechaSellado;

    @Schema(description = "Indica si el sistema almacena el PDF original generado", example = "true")
    private Boolean tieneDocumentoPdf;

    @Schema(description = "Indica si el sistema almacena el PDF sellado escaneado", example = "false")
    private Boolean tieneDocumentoSellado;

    @Schema(description = "Cantidad total de activos fijos certificados bajo custodia en el acta", example = "350")
    private Integer totalActivosValidados;

    @Schema(description = "Fecha y hora exacta de emisión y firma digital", example = "2026-03-25T16:00:00")
    private LocalDateTime fechaFirmaDigital;

    @Schema(description = "ID de la infraestructura física escolar", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de infraestructura escolar", example = "SIE-INF-001")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre del edificio escolar", example = "Módulo Educativo Central")
    private String nombreEdificio;

    @Schema(description = "ID del director que suscribió la declaración", example = "10")
    private Integer usuarioDirector;

    @Schema(description = "Nombre y apellido del Director declarante")
    private String nombreDirector;

    @Schema(description = "ID de la Unidad Educativa asociada")
    private Integer idUe;

    @Schema(description = "Nombre oficial de la Unidad Educativa")
    private String nombreColegio;

    @Schema(description = "Código SIE de la Unidad Educativa")
    private String codigoSieUe;

    @Schema(description = "Turno escolar de la Unidad Educativa")
    private String turno;

    @Schema(description = "Gestión fiscal y escolar del cierre", example = "2026")
    private Integer gestion;

    @Schema(description = "Estado de la declaración jurada (1: Pendiente firma, 3: Enviada UBM, 4: Consolidada/Archivada, 5: Observada)", example = "1")
    private Integer estadoDeclaracion;

    @Schema(description = "Observación o glosa general del director escolar")
    private String observacion;

    @Schema(description = "Dictamen técnico o fundamentación de la UBM")
    private String dictamenUbm;

    @Schema(description = "Total de activos vigentes en la unidad educativa")
    private Integer totalActivosVigentes;

    @Schema(description = "Total de activos operativos en aula")
    private Integer totalOperativos;

    @Schema(description = "Total de activos no operativos / en reparación")
    private Integer totalNoOperativos;

    @Schema(description = "Total de activos dados de baja en la gestión")
    private Integer totalBajas;

    @Schema(description = "Indica si ya se subió el PDF firmado y sellado físicamente")
    private Boolean tienePdfSellado;

    @Schema(description = "Fecha de emisión de la declaración jurada")
    private LocalDateTime fechaEmision;

    @Schema(description = "Lista detallada de activos fijos amparados en la declaración")
    private List<DetalleDeclaracionActivoDTO> detalles;
}

