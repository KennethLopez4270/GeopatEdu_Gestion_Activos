package bo.gob.lapaz.geopatedu.migracion.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos completos de un activo histórico y su estado de vinculación oficial")
public class RegistroHistoricoActivoDTO {

    @Schema(description = "ID del activo histórico", example = "10")
    private Integer idHistoricoActivo;

    @Schema(description = "ID de la cabecera de custodia histórica", example = "1")
    private Integer idHistoricoCustodio;

    @Schema(description = "Código SIE escolar", example = "80730001")
    private String codigoSie;

    @Schema(description = "Nombre del centro educativo", example = "Colegio Nacional Simón Bolívar")
    private String centroEducativo;

    @Schema(description = "Nombre del director que firmó la custodia", example = "Prof. Juan Carlos Pérez")
    private String nombreDirector;

    @Schema(description = "Descripción original del bien", example = "Pupitre bipersonal de madera cedro")
    private String descripcionOriginal;

    @Schema(description = "Estado físico original", example = "Regular")
    private String estadoOriginal;

    @Schema(description = "Dotación original reportada", example = "Donación Directa 2018")
    private String dotacionOriginal;

    @Schema(description = "Ubicación original dentro del establecimiento", example = "Aula 3 - Piso 2")
    private String ubicacionOriginal;

    @Schema(description = "Observaciones registradas en Excel", example = "Presenta raspaduras en el tablero")
    private String observacionesExcel;

    @Schema(description = "Lista de códigos antiguos o heredados asociados al bien")
    private List<CodigoAntiguoDTO> codigosAntiguos;

    @Schema(description = "ID del activo fijo oficial vinculado (si ya fue homologado)", example = "45")
    private Integer idActivoOficialVinculado;

    @Schema(description = "Código patrimonial oficial asignado en el padrón moderno", example = "PAT-2026-00045")
    private String codigoPatrimonialOficial;

    @Schema(description = "Indica si el activo histórico presenta un código antiguo posiblemente duplicado en BD o en el lote", example = "false")
    private Boolean esPosibleDuplicado;

    @Schema(description = "ID del bien del catálogo municipal coincidente o asignado por UBM antes de homologar", example = "12")
    private Integer idCatalogoCoincidente;

    @Schema(description = "Nombre del bien del catálogo municipal coincidente", example = "Pupitre Unipersonal Escolar")
    private String nombreCatalogoCoincidente;

    @Schema(description = "Código clasificador del catálogo municipal coincidente", example = "43110")
    private String codigoClasificadorCoincidente;

    @Schema(description = "Indica si el ítem NO tiene coincidencia activa en el catálogo municipal", example = "false")
    private Boolean sinCatalogoMatch;
}

