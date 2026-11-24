package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;

public interface MiPersonalService {

    MiPersonalResumenDTO obtenerMiPersonal(Integer idDirectorAutenticado);

    PersonalApoyoDTO vincularPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo);

    PersonalApoyoDTO desvincularPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo);
}
