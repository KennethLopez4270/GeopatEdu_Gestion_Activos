package bo.gob.lapaz.geopatedu.seguridad.dto;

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
@Schema(description = "Resumen de personal de apoyo (Secretarías y Conserjes) asignado a la U.E. titular del Director y disponible sin colegio")
public class MiPersonalResumenDTO {

    private Integer idUe;
    private String nombreColegio;
    private String codigoSieAcademico;
    private Integer turno;
    private List<PersonalApoyoDTO> personalAsignado;
    private List<PersonalApoyoDTO> personalDisponible;
}
