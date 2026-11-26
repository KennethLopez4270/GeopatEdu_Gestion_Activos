package bo.gob.lapaz.geopatedu.seguridad.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Datos públicos de personal de apoyo escolar (Secretaría Rol 5 / Conserje Rol 6) sin credenciales")
public class PersonalApoyoDTO {

    private Integer idUsuario;
    private String carnetIdentidad;
    private String nombres;
    private String apellidos;
    private String nombreCompleto;
    private Integer rol;
    private String nombreRol;
    private Integer idUe;
    private String nombreColegio;
    private String codigoSieAcademico;
    private Boolean marcaBaja;
}
