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
@Schema(description = "Datos informativos completos de un Activo Fijo patrimonial")
public class ActivoFijoDTO {

    @Schema(description = "ID único del activo fijo", example = "1")
    private Integer idActivo;

    @Schema(description = "Código patrimonial oficial del activo", example = "PAT-2026-00001")
    private String codigoPatrimonial;

    @Schema(description = "Código del origen de adquisición", example = "1")
    private Integer origenAdquisicion;

    @Schema(description = "Código del estado físico actual", example = "1")
    private Integer estadoFisico;

    @Schema(description = "Indica si el activo se encuentra plenamente operativo para su uso", example = "true")
    private Boolean esOperativo;

    @Schema(description = "ID del usuario custodio legal", example = "10")
    private Integer usuarioCustodio;

    @Schema(description = "Nombre completo del Director o funcionario custodio titular", example = "Lic. Carlos Mamani Choque")
    private String nombreCustodio;

    @Schema(description = "Cédula de Identidad del custodio titular", example = "4892110 LP")
    private String ciCustodio;

    @Schema(description = "Cargo institucional del custodio", example = "Director de Unidad Educativa")
    private String cargoCustodio;

    @Schema(description = "Detalle de directores co-responsables cuando el aula es de uso compartido", example = "Co-custodios: Prof. Mario Conde (Turno Mañana, CI: 3341201 LP) • Prof. Ana Quispe (Turno Tarde, CI: 4452119 LP)")
    private String detalleCustodiaCompartida;

    @Schema(description = "Código del estado legal actual", example = "1")
    private Integer estadoLegal;

    @Schema(description = "ID del ambiente donde se encuentra ubicado", example = "1")
    private Integer idAmbiente;

    @Schema(description = "Nombre del ambiente", example = "Aula 101 - Primaria")
    private String nombreAmbiente;

    @Schema(description = "ID del edificio de infraestructura escolar", example = "1")
    private Integer idSieInfraestructura;

    @Schema(description = "Código SIE de la Infraestructura escolar", example = "80730099")
    private String codigoSieInfraestructura;

    @Schema(description = "Nombre del edificio escolar", example = "Módulo Educativo Copacabana")
    private String nombreEdificio;

    @Schema(description = "Descripción territorial del macrodistrito / distrito municipal", example = "Macrodistrito San Antonio • Distrito 14")
    private String distritoMunicipal;

    @Schema(description = "ID de la Unidad Educativa propietaria cuando el ambiente es exclusivo", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre de la Unidad Educativa asignada al espacio exclusivo", example = "U.E. Copacabana 'C' Secundaria")
    private String nombreUnidadEducativa;

    @Schema(description = "ID del ítem en el Catálogo de Bienes", example = "1")
    private Integer idCatalogo;

    @Schema(description = "Código clasificador del catálogo", example = "43110")
    private String codigoClasificador;

    @Schema(description = "Nombre oficial del bien según catálogo", example = "Pupitre Unipersonal Escolar")
    private String nombreBien;

    @Schema(description = "Código de categoría del bien", example = "1")
    private Integer categoria;

    @Schema(description = "Código de nivel escolar recomendado", example = "1")
    private Integer nivelRecomendado;

    @Schema(description = "Tipo de uso del ambiente donde está ubicado (1 = Exclusivo, 2 = Compartido, etc.)", example = "2")
    private Integer tipoUsoAmbiente;

    @Schema(description = "Indica si el ambiente donde está el activo es compartido entre turnos escolares", example = "true")
    private Boolean esAmbienteCompartido;

    @Schema(description = "Nombre legible de la categoría del bien", example = "Mobiliario Escolar")
    private String nombreCategoria;

    @Schema(description = "Nombre legible del estado físico", example = "BUENO")
    private String nombreEstadoFisico;

    @Schema(description = "Nombre legible del estado legal", example = "Consolidado GAMLP")
    private String nombreEstadoLegal;

    @Schema(description = "Nombre legible del origen de adquisición", example = "Dotación Municipal GAMLP")
    private String nombreOrigen;

    @Schema(description = "Fotografía de evidencia del activo (Base64 o URL)")
    private String evidenciaFoto;

    @Schema(description = "Estado de baja lógica del activo", example = "false")
    private Boolean marcaBaja;

    @Schema(description = "Fecha y hora de la última verificación física perimetral GPS (informativo)")
    private LocalDateTime ultimaFechaVerificacion;

    @Schema(description = "Indica si la última verificación física perimetral GPS ocurrió dentro del perímetro escolar")
    private Boolean ultimoDentroPerimetro;

    @Schema(description = "Descripción técnica o características del bien según el catálogo oficial")
    private String descripcion;

    @Schema(description = "Código del tipo o motivo oficial de baja patrimonial (conceptos grupo_id = 17)", example = "1")
    private Integer tipoBaja;

    @Schema(description = "Nombre legible del tipo o motivo oficial de baja patrimonial", example = "Deterioro o Desgaste Irreparable")
    private String nombreTipoBaja;
}

