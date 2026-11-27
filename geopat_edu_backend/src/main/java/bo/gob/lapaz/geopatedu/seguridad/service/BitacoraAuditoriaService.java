package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;

import java.time.LocalDate;
import java.util.List;

public interface BitacoraAuditoriaService {

    BitacoraDTO registrarEvento(BitacoraCreateDTO dto);

    List<BitacoraDTO> listarTodo();

    default List<BitacoraDTO> listarTodo(LocalDate fechaDesde, LocalDate fechaHasta) {
        return listarTodo();
    }

    List<BitacoraDTO> listarPorUsuario(Integer idUsuario);

    BitacoraDTO buscarPorUuid(String uuid);
}

