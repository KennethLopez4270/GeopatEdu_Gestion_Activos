package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;

import java.util.List;

public interface ConceptoService {

    List<ConceptoDTO> obtenerPorGrupo(Integer grupoId);

    ConceptoDTO crearConcepto(ConceptoDTO dto, Integer usuarioCreacion);
}

