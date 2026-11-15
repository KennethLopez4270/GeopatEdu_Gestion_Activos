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
@Schema(description = "Certificado de autenticidad criptográfica documental por código UUID")
public class VerificacionUuidDTO {

    @Schema(description = "Indica si el documento fue autenticado en la base de datos oficial", example = "true")
    private boolean valido;

    @Schema(description = "Código UUID verificado", example = "550e8400-e29b-41d4-a716-446655440001")
    private String uuid;

    @Schema(description = "Tipo de documento oficial", example = "DECLARACIÓN JURADA ANUAL DE INVENTARIO")
    private String tipoDocumento;

    @Schema(description = "Nombre de la Unidad Educativa asociada", example = "Módulo Educativo Copacabana")
    private String unidadEducativa;

    @Schema(description = "Código SIE de la infraestructura o colegio", example = "80730099")
    private String codigoSie;

    @Schema(description = "Nombre completo de la autoridad o funcionario firmante", example = "Víctor Hugo Morales Mamani")
    private String responsableFirmante;

    @Schema(description = "Rol institucional del firmante", example = "Director Unidad Educativa")
    private String rolFirmante;

    @Schema(description = "Fecha y hora exacta de emisión o registro digital")
    private LocalDateTime fechaHoraEmision;

    @Schema(description = "Estado oficial del trámite en la municipalidad", example = "Consolidada y Archivada (UBM)")
    private String estadoOficial;

    @Schema(description = "Resumen del contenido certificado o bienes auditados")
    private String resumenContenido;

    @Schema(description = "Hash criptográfico de integridad SHA-256", example = "SHA256:7f83b1657ff1fc53b92dc18148a1d65dfc2d4b1fa3d677284addd200126d9069")
    private String hashIntegridad;

    @Schema(description = "Mensaje explicativo en caso de resultado negativo o informativo")
    private String mensaje;
}

