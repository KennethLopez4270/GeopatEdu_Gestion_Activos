package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Información de Unidad Educativa para la pantalla de reasignación de directores")
public class UnidadReasignacionInfoDTO {

    private Integer idUe;
    private String nombreColegio;
    private String codigoSieAcademico;
    private Integer turno;
    private Integer idSieInfraestructura;
    private String nombreEdificio;
    private String codigoSieInfraestructura;
    private Integer idDirectorActual;
    private String nombreDirectorActual;
    private String ciDirectorActual;
    private boolean tieneRelevoAbierto;
    private Integer idRelevoAbierto;
    private String estadoRelevoAbierto;
    private long totalActivosCustodioActual;
}
