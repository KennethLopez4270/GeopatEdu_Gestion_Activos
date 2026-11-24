package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.CategoriaBienDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;

import java.util.List;

public interface ConceptoService {

    List<ConceptoDTO> obtenerPorGrupo(Integer grupoId);

    ConceptoDTO crearConcepto(ConceptoDTO dto, Integer usuarioCreacion);

    List<CategoriaBienDTO> listarCategoriasBienes();

    CategoriaBienDTO crearCategoriaBien(String descripcion, Integer idUsuarioOperador);

    CategoriaBienDTO actualizarCategoriaBien(Integer conceptoId, String descripcion, Integer idUsuarioOperador);
}
