package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.RegistrarPersonalApoyoDTO;

public interface MiPersonalService {

    MiPersonalResumenDTO obtenerMiPersonal(Integer idDirectorAutenticado);

    PersonalApoyoDTO registrarPersonal(Integer idDirectorAutenticado, RegistrarPersonalApoyoDTO dto);

    PersonalApoyoDTO actualizarPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo, PersonalApoyoUpdateDTO dto);

    PersonalApoyoDTO vincularPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo);

    PersonalApoyoDTO desvincularPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo);
}
