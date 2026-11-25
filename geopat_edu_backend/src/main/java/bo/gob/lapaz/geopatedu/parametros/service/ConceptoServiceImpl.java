package bo.gob.lapaz.geopatedu.parametros.service;

import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.CategoriaBienDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.TipoBajaDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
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

    public static final int GRUPO_CATEGORIAS_BIENES = 6;
    public static final int GRUPO_TIPOS_BAJA = 17;

    private final ConceptoRepository conceptoRepository;
    private final CatalogoBienRepository catalogoBienRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final UsuarioRepository usuarioRepository;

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

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaBienDTO> listarCategoriasBienes() {
        log.info("Listando categorías activas de bienes (conceptos grupo_id = {})", GRUPO_CATEGORIAS_BIENES);
        List<Concepto> conceptos = conceptoRepository
                .findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(GRUPO_CATEGORIAS_BIENES);
        return conceptos.stream()
                .map(this::mapToCategoriaDTO)
                .toList();
    }

    @Override
    @Transactional
    public CategoriaBienDTO crearCategoriaBien(String descripcion, Integer idUsuarioOperador) {
        validarRolAdminUbm(idUsuarioOperador, "crear categorías de bienes");
        String descLimpia = validarDescripcionCategoria(descripcion);

        if (conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(
                GRUPO_CATEGORIAS_BIENES, descLimpia)) {
            throw new IllegalArgumentException(
                    "Ya existe una categoría de bienes registrada con la descripción: '" + descLimpia + "'.");
        }

        Integer maxCodigo = conceptoRepository.findMaxCodigoByGrupoId(GRUPO_CATEGORIAS_BIENES);
        int nuevoCodigo = (maxCodigo != null ? maxCodigo : 0) + 1;

        Concepto entity = new Concepto();
        entity.setGrupoId(GRUPO_CATEGORIAS_BIENES);
        entity.setCodigo(nuevoCodigo);
        entity.setDescripcion(descLimpia);
        entity.setMarcaBaja(false);
        entity.setFechaCreacion(LocalDateTime.now());
        entity.setUsuarioCreacion(idUsuarioOperador);

        Concepto guardado = conceptoRepository.save(entity);
        log.info("Categoría de bienes creada: conceptoId={}, codigo={}, descripcion='{}' por usuario={}",
                guardado.getConceptoId(), guardado.getCodigo(), guardado.getDescripcion(), idUsuarioOperador);

        return mapToCategoriaDTO(guardado);
    }

    @Override
    @Transactional
    public CategoriaBienDTO actualizarCategoriaBien(Integer conceptoId, String descripcion, Integer idUsuarioOperador) {
        validarRolAdminUbm(idUsuarioOperador, "modificar categorías de bienes");
        String descLimpia = validarDescripcionCategoria(descripcion);

        Concepto entity = conceptoRepository.findById(conceptoId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Categoría de bienes no encontrada con ID: " + conceptoId));

        if (!Integer.valueOf(GRUPO_CATEGORIAS_BIENES).equals(entity.getGrupoId())
                || Boolean.TRUE.equals(entity.getMarcaBaja())) {
            throw new IllegalArgumentException(
                    "El registro indicado no corresponde a una categoría de bienes activa (grupo_id = 6).");
        }

        if (conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndConceptoIdNotAndMarcaBajaFalse(
                GRUPO_CATEGORIAS_BIENES, descLimpia, conceptoId)) {
            throw new IllegalArgumentException(
                    "Ya existe otra categoría de bienes registrada con la descripción: '" + descLimpia + "'.");
        }

        // Solo se modifica la descripción; codigo y grupoId permanecen inmutables
        entity.setDescripcion(descLimpia);
        Concepto actualizado = conceptoRepository.save(entity);
        log.info("Categoría de bienes actualizada: conceptoId={}, codigo={}, nuevaDescripcion='{}' por usuario={}",
                actualizado.getConceptoId(), actualizado.getCodigo(), actualizado.getDescripcion(), idUsuarioOperador);

        return mapToCategoriaDTO(actualizado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TipoBajaDTO> listarTiposBaja() {
        log.info("Listando tipos de baja patrimonial activos (conceptos grupo_id = {})", GRUPO_TIPOS_BAJA);
        List<Concepto> conceptos = conceptoRepository
                .findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(GRUPO_TIPOS_BAJA);
        return conceptos.stream()
                .map(this::mapToTipoBajaDTO)
                .toList();
    }

    @Override
    @Transactional
    public TipoBajaDTO crearTipoBaja(String descripcion, Integer idUsuarioOperador) {
        validarRolAdminUbm(idUsuarioOperador, "crear tipos de baja patrimonial");
        String descLimpia = validarDescripcionConcepto(descripcion, "tipo de baja patrimonial");

        if (conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndMarcaBajaFalse(
                GRUPO_TIPOS_BAJA, descLimpia)) {
            throw new IllegalArgumentException(
                    "Ya existe un tipo de baja patrimonial registrado con la descripción: '" + descLimpia + "'.");
        }

        Integer maxCodigo = conceptoRepository.findMaxCodigoByGrupoId(GRUPO_TIPOS_BAJA);
        int nuevoCodigo = (maxCodigo != null ? maxCodigo : 0) + 1;

        Concepto entity = new Concepto();
        entity.setGrupoId(GRUPO_TIPOS_BAJA);
        entity.setCodigo(nuevoCodigo);
        entity.setDescripcion(descLimpia);
        entity.setMarcaBaja(false);
        entity.setFechaCreacion(LocalDateTime.now());
        entity.setUsuarioCreacion(idUsuarioOperador);

        Concepto guardado = conceptoRepository.save(entity);
        log.info("Tipo de baja patrimonial creado: conceptoId={}, codigo={}, descripcion='{}' por usuario={}",
                guardado.getConceptoId(), guardado.getCodigo(), guardado.getDescripcion(), idUsuarioOperador);

        return mapToTipoBajaDTO(guardado);
    }

    @Override
    @Transactional
    public TipoBajaDTO actualizarTipoBaja(Integer conceptoId, String descripcion, Integer idUsuarioOperador) {
        validarRolAdminUbm(idUsuarioOperador, "modificar tipos de baja patrimonial");
        String descLimpia = validarDescripcionConcepto(descripcion, "tipo de baja patrimonial");

        Concepto entity = conceptoRepository.findById(conceptoId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Tipo de baja patrimonial no encontrado con ID: " + conceptoId));

        if (!Integer.valueOf(GRUPO_TIPOS_BAJA).equals(entity.getGrupoId())
                || Boolean.TRUE.equals(entity.getMarcaBaja())) {
            throw new IllegalArgumentException(
                    "El registro indicado no corresponde a un tipo de baja patrimonial activo (grupo_id = 17).");
        }

        if (conceptoRepository.existsByGrupoIdAndDescripcionIgnoreCaseAndConceptoIdNotAndMarcaBajaFalse(
                GRUPO_TIPOS_BAJA, descLimpia, conceptoId)) {
            throw new IllegalArgumentException(
                    "Ya existe otro tipo de baja patrimonial registrado con la descripción: '" + descLimpia + "'.");
        }

        entity.setDescripcion(descLimpia);
        Concepto actualizado = conceptoRepository.save(entity);
        log.info("Tipo de baja patrimonial actualizado: conceptoId={}, codigo={}, nuevaDescripcion='{}' por usuario={}",
                actualizado.getConceptoId(), actualizado.getCodigo(), actualizado.getDescripcion(), idUsuarioOperador);

        return mapToTipoBajaDTO(actualizado);
    }

    private void validarRolAdminUbm(Integer idUsuarioOperador, String operacion) {
        if (idUsuarioOperador == null) {
            throw new SecurityException(
                    "Acceso denegado: solo el Administrador UBM (Rol 1) tiene autorización para " + operacion + ".");
        }
        Usuario operador = usuarioRepository != null
                ? usuarioRepository.findById(idUsuarioOperador).orElse(null)
                : null;
        if (operador == null || operador.getRol() == null || operador.getRol() != 1) {
            throw new SecurityException(
                    "Acceso denegado: solo el Administrador UBM (Rol 1) tiene autorización para " + operacion + ".");
        }
    }

    private String validarDescripcionCategoria(String descripcion) {
        return validarDescripcionConcepto(descripcion, "categoría");
    }

    private String validarDescripcionConcepto(String descripcion, String entidadLabel) {
        if (descripcion == null || descripcion.trim().isEmpty()) {
            throw new IllegalArgumentException("La descripción de " + entidadLabel + " es obligatoria.");
        }
        String limpia = descripcion.trim();
        if (limpia.length() < 3 || limpia.length() > 120) {
            throw new IllegalArgumentException(
                    "La descripción de " + entidadLabel + " debe tener entre 3 y 120 caracteres.");
        }
        return limpia;
    }

    private TipoBajaDTO mapToTipoBajaDTO(Concepto entity) {
        long totalActivos = (activoFijoRepository != null && entity.getCodigo() != null)
                ? activoFijoRepository.countByTipoBaja(entity.getCodigo())
                : 0L;

        return TipoBajaDTO.builder()
                .conceptoId(entity.getConceptoId())
                .codigo(entity.getCodigo())
                .descripcion(entity.getDescripcion())
                .totalActivosConTipoBaja(totalActivos)
                .build();
    }

    private CategoriaBienDTO mapToCategoriaDTO(Concepto entity) {
        long totalBienes = (catalogoBienRepository != null && entity.getCodigo() != null)
                ? catalogoBienRepository.countByCategoriaAndMarcaBajaFalse(entity.getCodigo())
                : 0L;

        return CategoriaBienDTO.builder()
                .conceptoId(entity.getConceptoId())
                .codigo(entity.getCodigo())
                .descripcion(entity.getDescripcion())
                .totalBienesCatalogo(totalBienes)
                .esCategoriaProtegida(Integer.valueOf(1).equals(entity.getCodigo()))
                .build();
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
