package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.HistorialAsignacionDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ReasignacionFilaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadReasignacionInfoDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ReasignacionDirectoresService {

    List<UnidadReasignacionInfoDTO> listarUnidadesParaReasignacion();

    List<UsuarioDTO> listarDirectoresDisponibles();

    byte[] generarPlantillaCsv();

    byte[] generarPlantillaXlsx();

    ValidacionReasignacionResponseDTO parsearYValidarArchivo(MultipartFile archivo);

    ValidacionReasignacionResponseDTO validarMasivo(List<ReasignacionFilaDTO> filas);

    EjecutarReasignacionResponseDTO ejecutarReasignacion(EjecutarReasignacionRequestDTO dto, Integer idUsuarioUbm);

    default EjecutarReasignacionResponseDTO ejecutarReasignacion(
            EjecutarReasignacionRequestDTO dto, Integer idUsuarioUbm, String ipOrigen) {
        return ejecutarReasignacion(dto, idUsuarioUbm);
    }

    List<HistorialAsignacionDTO> listarHistorial();
}
