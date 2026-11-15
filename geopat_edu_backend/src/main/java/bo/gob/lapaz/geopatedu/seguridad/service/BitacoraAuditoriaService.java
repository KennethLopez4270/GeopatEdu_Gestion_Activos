package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;

import java.util.List;

public interface BitacoraAuditoriaService {

    BitacoraDTO registrarEvento(BitacoraCreateDTO dto);

    List<BitacoraDTO> listarTodo();

    List<BitacoraDTO> listarPorUsuario(Integer idUsuario);

    BitacoraDTO buscarPorUuid(String uuid);
}

