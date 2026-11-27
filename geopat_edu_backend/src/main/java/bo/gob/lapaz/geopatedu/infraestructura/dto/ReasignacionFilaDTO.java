package bo.gob.lapaz.geopatedu.infraestructura.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@Builder
@AllArgsConstructor
@Schema(description = "Detalle de una fila para reasignación de director escolar")
public class ReasignacionFilaDTO {

    @JsonCreator
    public ReasignacionFilaDTO() {
    }

    @Schema(description = "Número de fila original (1-based) cuando proviene de una plantilla CSV/Excel", example = "2")
    private Integer numeroFila;

    @Schema(description = "Código SIE Académico de la Unidad Educativa", example = "80730091")
    private String codigoSie;

    @Schema(description = "Cédula de identidad del nuevo Director", example = "4000004")
    private String ciDirectorNuevo;

    @Schema(description = "ID de la Unidad Educativa", example = "1")
    private Integer idUe;

    @Schema(description = "Nombre oficial de la Unidad Educativa", example = "U.E. Copacabana 'C' Secundaria")
    private String nombreColegio;

    @Schema(description = "Nombre del predio escolar / edificio", example = "Módulo Educativo Copacabana")
    private String nombreEdificio;

    @Schema(description = "Turno escolar (1=Mañana, 2=Tarde, 3=Noche)", example = "1")
    private Integer turno;

    @Schema(description = "ID del Director Saliente / Titular Actual", example = "4")
    private Integer idDirectorActual;

    @Schema(description = "CI del Director Saliente / Titular Actual", example = "4000004")
    private String ciDirectorActual;

    @Schema(description = "Nombre completo del Director Saliente", example = "Víctor Hugo Morales")
    private String nombreDirectorActual;

    @Schema(description = "ID del nuevo Director propuesto", example = "7")
    private Integer idDirectorNuevo;

    @Schema(description = "Nombre completo del nuevo Director propuesto", example = "Carlos Condori Pérez")
    private String nombreDirectorNuevo;

    @Schema(description = "Estado de validación de la fila: VALIDO, SIN_CAMBIO, ERROR", example = "VALIDO")
    private String estadoValidacion;

    @Schema(description = "Mensaje explicativo del error o advertencia", example = "Director no registrado; debe registrarse primero en Gestión de Usuarios")
    private String mensaje;

    @Schema(description = "Indica si el director saliente tiene activos a su nombre que requieran Relevo de Custodia", example = "true")
    private boolean requiereRelevo;

    @Schema(description = "Cantidad de activos asignados al custodio saliente en esta UE", example = "15")
    private long totalActivosCustodioSaliente;

    @Schema(description = "Indica si forma parte de un cambio cruzado o rotación en el lote", example = "false")
    private boolean esCambioCruzado;

    @Schema(description = "Indica si el director propuesto ya es titular en otra UE", example = "false")
    private boolean titularEnOtraUe;

    @Schema(description = "Nombre del colegio donde el nuevo director actualmente es titular (si aplica)", example = "U.E. Simón Bolívar")
    private String colegioTitularActualNuevoDirector;

    @Schema(description = "Indica si la fila presenta duplicidad de director o U.E. dentro del lote o con otra U.E. no liberada", example = "false")
    private boolean duplicadoEnLote;

    @Schema(description = "Listado de Unidades Educativas con las que existe conflicto de duplicidad o titularidad")
    private List<String> colegiosConflicto;

    @Schema(description = "Indica si el CI del director propuesto no existe en la tabla usuarios y puede darse de alta directamente", example = "false")
    private boolean ciNoRegistrado;

    @Schema(description = "Código estructurado del motivo de error (CI_NO_REGISTRADO, DIRECTOR_INACTIVO, ROL_NO_DIRECTOR, UE_NO_ENCONTRADA, etc.)", example = "CI_NO_REGISTRADO")
    private String motivoError;
}
