package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConceptoServiceImpl implements ConceptoService {

    private final ConceptoRepository conceptoRepository;

    @Override
    @Transactional(readOnly = true)
    public List<ConceptoDTO> obtenerPorGrupo(Integer grupoId) {
        log.info("Consultando conceptos activos para el grupo_id: {}", grupoId);
        List<Concepto> conceptos = conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(grupoId);
        log.info("Se encontraron {} conceptos para el grupo_id: {}", conceptos.size(), grupoId);
        return conceptos.stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional
    public ConceptoDTO crearConcepto(ConceptoDTO dto, Integer usuarioCreacion) {
        log.info("Creando nuevo concepto para grupo {}: {}", dto.getGrupoId(), dto.getDescripcion());
        Concepto entity = new Concepto();
        entity.setGrupoId(dto.getGrupoId());
        entity.setCodigo(dto.getCodigo());
        entity.setDescripcion(dto.getDescripcion());
        entity.setMarcaBaja(false);
        entity.setFechaCreacion(LocalDateTime.now());
        entity.setUsuarioCreacion(usuarioCreacion != null ? usuarioCreacion : 1);
        Concepto guardado = conceptoRepository.save(entity);
        return mapToDTO(guardado);
    }

    private ConceptoDTO mapToDTO(Concepto entity) {
        return ConceptoDTO.builder()
                .conceptoId(entity.getConceptoId())
                .grupoId(entity.getGrupoId())
                .codigo(entity.getCodigo())
                .descripcion(entity.getDescripcion())
                .build();
    }
}
