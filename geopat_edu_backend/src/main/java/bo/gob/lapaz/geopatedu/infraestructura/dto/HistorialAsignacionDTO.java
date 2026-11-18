package bo.gob.lapaz.geopatedu.infraestructura.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Registro histórico de una reasignación directiva institucional")
public class HistorialAsignacionDTO {

    private Integer idAsignacion;
    private Integer idUe;
    private String nombreColegio;
    private String codigoSie;
    private Integer idDirectorSaliente;
    private String nombreDirectorSaliente;
    private String ciDirectorSaliente;
    private Integer idDirectorEntrante;
    private String nombreDirectorEntrante;
    private String ciDirectorEntrante;
    private Integer idUsuarioUbm;
    private String nombreUsuarioUbm;
    private LocalDateTime fechaAsignacion;
    private Integer gestion;
    private String tipoAsignacion;
    private Integer idRelevoGenerado;
    private String estadoRelevo;
    private String observaciones;
}
