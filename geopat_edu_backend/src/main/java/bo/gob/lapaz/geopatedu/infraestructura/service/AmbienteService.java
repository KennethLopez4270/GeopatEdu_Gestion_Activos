package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO;

import java.util.List;

public interface AmbienteService {

    AmbienteDTO registrarAmbiente(AmbienteCreateDTO dto);

    AmbienteDTO actualizarAmbiente(Integer idAmbiente, AmbienteUpdateDTO dto);

    List<AmbienteDTO> listarTodos();

    List<AmbienteDTO> listarPorInfraestructura(Integer idSieInfraestructura);

    List<AmbienteDTO> listarAmbientesVisiblesPorUnidadEducativa(Integer idSieInfraestructura, Integer idUe);

    List<AmbienteDTO> listarAmbientesVisiblesPorUnidad(Integer idUe);

    List<AmbienteDTO> listarPorInfraestructuraYNivel(Integer idSieInfraestructura, Integer nivelEscolar);

    void darBajaLogicaAmbiente(Integer idAmbiente, Integer usuarioModificacion);
}

