package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.DistritoMunicipal;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inspeccion.entity.VerificacionPerimetral;
import bo.gob.lapaz.geopatedu.inspeccion.repository.VerificacionPerimetralRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActualizarEstadoActivoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienUpdateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.util.TrasladoActivoValidator;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class CatalogoActivoServiceImpl implements CatalogoActivoService {

    private final CatalogoBienRepository catalogoBienRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final AmbienteRepository ambienteRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final NotificacionService notificacionService;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ResolutorCustodioService resolutorCustodioService;
    private final ConceptoRepository conceptoRepository;
    private final VerificacionPerimetralRepository verificacionPerimetralRepository;

    private void validarOperadorUbmCatalogo(Integer idOperador) {
        if (idOperador == null || usuarioRepository == null) {
            return;
        }
        Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException("El usuario operador no existe o se encuentra inactivo.");
        }
        if (operador.getRol() == null || operador.getRol() != 1) {
            throw new SecurityException("Acceso denegado: solo un Administrador UBM activo puede gestionar el catálogo de bienes.");
        }
    }

    private void registrarBitacoraCatalogo(Integer idUsuario, String accion, Integer idCatalogo, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario != null ? idUsuario : 1)
                    .accion(accion)
                    .accionRealizada(accion)
                    .tablaAfectada("catalogo_bienes")
                    .idRegistroAfectado(idCatalogo)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora de catálogo ID {}: {}", idCatalogo, e.getMessage());
        }
    }

    @Override
    @Transactional
    public CatalogoBienDTO registrarItemCatalogo(CatalogoBienCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Los datos del bien de catálogo son obligatorios.");
        }
        String codigoLimpio = dto.getCodigoClasificador() != null ? dto.getCodigoClasificador().trim() : "";
        String nombreLimpio = dto.getNombreBien() != null ? dto.getNombreBien().trim() : "";
        String descripcionLimpia = dto.getDescripcion() != null ? dto.getDescripcion().trim() : "";

        if (codigoLimpio.isBlank()) {
            throw new IllegalArgumentException("El código clasificador es obligatorio y no puede estar vacío.");
        }
        if (nombreLimpio.isBlank()) {
            throw new IllegalArgumentException("El nombre del bien es obligatorio y no puede estar vacío.");
        }
        if (dto.getCategoria() == null) {
            throw new IllegalArgumentException("La categoría del bien es obligatoria.");
        }
        if (descripcionLimpia.isBlank()) {
            throw new IllegalArgumentException("La descripción técnica del bien es obligatoria y no puede estar vacía.");
        }

        validarOperadorUbmCatalogo(dto.getUsuarioCreacion());

        if (catalogoBienRepository.existsByCodigoClasificadorIgnoreCase(codigoLimpio)
                || catalogoBienRepository.findByCodigoClasificadorIgnoreCase(codigoLimpio).isPresent()) {
            throw new IllegalArgumentException(
                    "Ya existe un ítem registrado en el catálogo con el código clasificador: " + codigoLimpio);
        }

        log.info("Registrando ítem en catálogo con clasificador: '{}' y nombre: '{}'", codigoLimpio, nombreLimpio);

        CatalogoBien bien = new CatalogoBien();
        bien.setCodigoClasificador(codigoLimpio);
        bien.setNombreBien(nombreLimpio);
        bien.setCategoria(dto.getCategoria());
        bien.setNivelRecomendado(dto.getNivelRecomendado());
        bien.setDescripcion(descripcionLimpia);
        bien.setUsuarioCreacion(dto.getUsuarioCreacion());
        bien.setFechaCreacion(LocalDateTime.now());
        bien.setMarcaBaja(false);

        CatalogoBien guardado = catalogoBienRepository.save(bien);
        log.info("Ítem de catálogo registrado con ID: {}", guardado.getIdCatalogo());

        registrarBitacoraCatalogo(
                dto.getUsuarioCreacion(),
                "CREACION_CATALOGO",
                guardado.getIdCatalogo(),
                "Se creó el ítem de catálogo '" + guardado.getNombreBien() + "' (Clasificador: "
                        + guardado.getCodigoClasificador() + ").");

        return mapToCatalogoDTO(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoBienDTO> listarCatalogoActivo() {
        log.info("Listando todos los ítems activos del catálogo de bienes");
        List<CatalogoBien> lista = catalogoBienRepository.findCatalogoActivo();
        if (lista == null || lista.isEmpty()) {
            lista = catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc();
        }
        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        return lista.stream()
                .map(bien -> mapToCatalogoDTO(bien, mapaCategorias))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogoBienDTO> listarCatalogo(boolean incluirInactivos) {
        if (!incluirInactivos) {
            return listarCatalogoActivo();
        }
        log.info("Listando catálogo completo de bienes (incluyendo inactivos)");
        List<CatalogoBien> lista = catalogoBienRepository.findAllByOrderByCodigoClasificadorAsc();
        if (lista == null || lista.isEmpty()) {
            lista = catalogoBienRepository.findAll();
        }
        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        return lista.stream()
                .map(bien -> mapToCatalogoDTO(bien, mapaCategorias))
                .toList();
    }

    @Override
    @Transactional
    public CatalogoBienDTO actualizarItemCatalogo(Integer idCatalogo, CatalogoBienUpdateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Los datos de actualización del catálogo son obligatorios.");
        }
        CatalogoBien bien = catalogoBienRepository.findById(idCatalogo)
                .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

        String codigoLimpio = dto.getCodigoClasificador() != null ? dto.getCodigoClasificador().trim() : "";
        String nombreLimpio = dto.getNombreBien() != null ? dto.getNombreBien().trim() : "";
        String descripcionLimpia = dto.getDescripcion() != null ? dto.getDescripcion().trim() : "";

        if (codigoLimpio.isBlank()) {
            throw new IllegalArgumentException("El código clasificador es obligatorio y no puede estar vacío.");
        }
        if (nombreLimpio.isBlank()) {
            throw new IllegalArgumentException("El nombre del bien es obligatorio y no puede estar vacío.");
        }
        if (dto.getCategoria() == null) {
            throw new IllegalArgumentException("La categoría del bien es obligatoria.");
        }
        if (descripcionLimpia.isBlank()) {
            throw new IllegalArgumentException("La descripción técnica del bien es obligatoria y no puede estar vacía.");
        }

        validarOperadorUbmCatalogo(dto.getUsuarioModificacion());

        if (catalogoBienRepository.existsByCodigoClasificadorIgnoreCaseAndIdCatalogoNot(codigoLimpio, idCatalogo)) {
            throw new IllegalArgumentException(
                    "Ya existe otro ítem registrado en el catálogo con el código clasificador: " + codigoLimpio);
        }

        bien.setCodigoClasificador(codigoLimpio);
        bien.setNombreBien(nombreLimpio);
        bien.setCategoria(dto.getCategoria());
        bien.setNivelRecomendado(dto.getNivelRecomendado());
        bien.setDescripcion(descripcionLimpia);
        bien.setUsuarioModificacion(dto.getUsuarioModificacion());
        bien.setFechaModificacion(LocalDateTime.now());

        CatalogoBien guardado = catalogoBienRepository.save(bien);
        registrarBitacoraCatalogo(
                dto.getUsuarioModificacion(),
                "EDICION_CATALOGO",
                guardado.getIdCatalogo(),
                "Se actualizó el ítem de catálogo '" + guardado.getNombreBien() + "' (Clasificador: "
                        + guardado.getCodigoClasificador() + ").");

        return mapToCatalogoDTO(guardado);
    }

    @Override
    @Transactional
    public CatalogoBienDTO darBajaItemCatalogo(Integer idCatalogo, Integer usuarioModificacion) {
        validarOperadorUbmCatalogo(usuarioModificacion);
        CatalogoBien bien = catalogoBienRepository.findById(idCatalogo)
                .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

        if (Boolean.TRUE.equals(bien.getMarcaBaja())) {
            throw new IllegalStateException("El ítem de catálogo ya se encuentra dado de baja.");
        }

        bien.setMarcaBaja(true);
        bien.setUsuarioModificacion(usuarioModificacion);
        bien.setFechaModificacion(LocalDateTime.now());

        CatalogoBien guardado = catalogoBienRepository.save(bien);
        registrarBitacoraCatalogo(
                usuarioModificacion,
                "BAJA_CATALOGO",
                guardado.getIdCatalogo(),
                "Se dio de baja lógica al ítem de catálogo '" + guardado.getNombreBien() + "' (Clasificador: "
                        + guardado.getCodigoClasificador() + ").");

        return mapToCatalogoDTO(guardado);
    }

    @Override
    @Transactional
    public CatalogoBienDTO reactivarItemCatalogo(Integer idCatalogo, Integer usuarioModificacion) {
        validarOperadorUbmCatalogo(usuarioModificacion);
        CatalogoBien bien = catalogoBienRepository.findById(idCatalogo)
                .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

        if (!Boolean.TRUE.equals(bien.getMarcaBaja())) {
            throw new IllegalStateException("El ítem de catálogo ya se encuentra activo.");
        }

        bien.setMarcaBaja(false);
        bien.setUsuarioModificacion(usuarioModificacion);
        bien.setFechaModificacion(LocalDateTime.now());

        CatalogoBien guardado = catalogoBienRepository.save(bien);
        registrarBitacoraCatalogo(
                usuarioModificacion,
                "REACTIVACION_CATALOGO",
                guardado.getIdCatalogo(),
                "Se reactivó el ítem de catálogo '" + guardado.getNombreBien() + "' (Clasificador: "
                        + guardado.getCodigoClasificador() + ").");

        return mapToCatalogoDTO(guardado);
    }

    @Override
    @Transactional
    public ActivoFijoDTO registrarActivoIndividual(ActivoFijoCreateDTO dto) {
        String codigoPat = (dto.getCodigoPatrimonial() != null && !dto.getCodigoPatrimonial().isBlank())
                ? dto.getCodigoPatrimonial().trim()
                : bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                        .generarCodigo15Digitos(activoFijoRepository.count() + 1);

        log.info("Registrando activo fijo individual con código patrimonial: {}", codigoPat);

        if (activoFijoRepository.existsByCodigoPatrimonial(codigoPat)) {
            log.warn("Código patrimonial duplicado: {}", codigoPat);
            throw new IllegalArgumentException(
                    "Ya existe un activo fijo registrado con el código patrimonial: " + codigoPat);
        }

        Ambiente ambiente = ambienteRepository.findById(dto.getIdAmbiente())
                .orElseThrow(
                        () -> new IllegalArgumentException("Ambiente no encontrado con ID: " + dto.getIdAmbiente()));

        CatalogoBien catalogo = catalogoBienRepository.findById(dto.getIdCatalogo())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ítem de catálogo no encontrado con ID: " + dto.getIdCatalogo()));

        ActivoFijo activo = new ActivoFijo();
        activo.setCodigoPatrimonial(codigoPat);
        activo.setOrigenAdquisicion(dto.getOrigenAdquisicion());
        activo.setEstadoFisico(dto.getEstadoFisico());
        boolean operativo = (dto.getEstadoFisico() != null && dto.getEstadoFisico() == 4) ? false
                : (dto.getEsOperativo() != null ? dto.getEsOperativo() : true);
        activo.setEsOperativo(operativo);
        Integer custodioAsignado = resolutorCustodioService != null
                ? resolutorCustodioService.resolverCustodioPorAmbiente(ambiente, dto.getUsuarioCustodio())
                : dto.getUsuarioCustodio();
        activo.setUsuarioCustodio(custodioAsignado);
        activo.setEstadoLegal(dto.getEstadoLegal());
        activo.setAmbiente(ambiente);
        activo.setCatalogoBien(catalogo);
        activo.setUsuarioCreacion(dto.getUsuarioCreacion());
        activo.setFechaCreacion(LocalDateTime.now());
        activo.setMarcaBaja(false);

        ActivoFijo guardado = activoFijoRepository.save(activo);
        log.info("Activo fijo registrado exitosamente con ID: {}", guardado.getIdActivo());

        return mapToActivoDTO(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarTodosActivos() {
        log.info("Listando todos los activos fijos (activos y dados de baja)");
        List<ActivoFijo> lista = activoFijoRepository.findAllByOrderByFechaCreacionDesc();
        return mapearListaActivosConVerificacion(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarPorAmbiente(Integer idAmbiente) {
        log.info("Listando activos fijos para ambiente ID: {}", idAmbiente);
        List<ActivoFijo> lista = activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente);
        return mapearListaActivosConVerificacion(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Listando activos fijos para edificio de infraestructura ID: {}", idSieInfraestructura);
        List<ActivoFijo> lista = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructura(idSieInfraestructura);
        return mapearListaActivosConVerificacion(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarPorUnidadEducativa(Integer idUe) {
        log.info("Listando y discriminando activos fijos (activos y de baja) para Unidad Educativa ID: {}", idUe);
        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + idUe));

        Integer idSie = ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getIdSieInfraestructura()
                : null;
        if (idSie == null) {
            return java.util.Collections.emptyList();
        }

        List<ActivoFijo> activos = activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructura(idSie);

        // En predios compartidos, incluir activos en ambientes compartidos (tipoUso ==
        // 2)
        // y en ambientes exclusivos asignados directamente a esta Unidad Educativa
        // (ambiente.unidadEducativa.idUe == idUe)
        List<ActivoFijo> filtrados = activos.stream()
                .filter(a -> {
                    Ambiente amb = a.getAmbiente();
                    if (amb == null)
                        return false;
                    boolean esCompartido = amb.getTipoUso() != null && amb.getTipoUso() == 2;
                    if (esCompartido)
                        return true;
                    return amb.getUnidadEducativa() != null && Objects.equals(amb.getUnidadEducativa().getIdUe(), idUe);
                })
                .toList();
        return mapearListaActivosConVerificacion(filtrados);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarActivosParaDirector(Integer idDirector) {
        log.info("Listando activos bajo jurisdicción del Director ID: {}", idDirector);
        if (idDirector == null) {
            return listarTodosActivos();
        }

        Usuario dir = usuarioRepository.findById(idDirector).orElse(null);
        Integer idUeTitular = null;
        if (dir != null) {
            UnidadEducativa ueTit = unidadEducativaRepository
                    .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(idDirector).orElse(null);
            if (ueTit != null) {
                idUeTitular = ueTit.getIdUe();
            } else if (dir.getUnidadEducativa() != null) {
                idUeTitular = dir.getUnidadEducativa().getIdUe();
            }
        }

        List<ActivoFijoDTO> resultado = new ArrayList<>();
        if (idUeTitular != null) {
            resultado.addAll(listarPorUnidadEducativa(idUeTitular));
        }

        List<ActivoFijo> activosCustodio = activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(idDirector);
        Set<Integer> idsExistentes = resultado.stream()
                .map(ActivoFijoDTO::getIdActivo)
                .collect(Collectors.toSet());

        for (ActivoFijo a : activosCustodio) {
            if (a.getIdActivo() != null && !idsExistentes.contains(a.getIdActivo())) {
                resultado.add(mapToActivoDTO(a));
                idsExistentes.add(a.getIdActivo());
            }
        }

        return resultado;
    }

    @Override
    @Transactional
    public ActivoFijoDTO actualizarEstadoFisico(Integer idActivo, Integer nuevoEstadoFisico,
            Integer usuarioModificacion) {
        log.info("Actualizando estado físico del activo ID: {} a {} por usuario: {}", idActivo, nuevoEstadoFisico,
                usuarioModificacion);

        ActivoFijo activo = activoFijoRepository.findById(idActivo)
                .filter(a -> Boolean.FALSE.equals(a.getMarcaBaja()))
                .orElseThrow(
                        () -> new IllegalArgumentException("Activo fijo no encontrado o inactivo con ID: " + idActivo));

        activo.setEstadoFisico(nuevoEstadoFisico);
        if (nuevoEstadoFisico != null && nuevoEstadoFisico == 4) {
            activo.setEsOperativo(false);
        }
        activo.setFechaModificacion(LocalDateTime.now());
        activo.setUsuarioModificacion(usuarioModificacion);

        ActivoFijo actualizado = activoFijoRepository.save(activo);
        log.info("Estado físico actualizado para activo ID: {}", idActivo);

        return mapToActivoDTO(actualizado);
    }

    @Override
    @Transactional
    public ActivoFijoDTO cambiarOperatividad(Integer idActivo, Boolean esOperativo, Integer usuarioModificacion) {
        log.info("Cambiando operatividad del activo ID: {} a {} por usuario: {}", idActivo, esOperativo,
                usuarioModificacion);

        ActivoFijo activo = activoFijoRepository.findById(idActivo)
                .filter(a -> Boolean.FALSE.equals(a.getMarcaBaja()))
                .orElseThrow(
                        () -> new IllegalArgumentException("Activo fijo no encontrado o inactivo con ID: " + idActivo));

        activo.setEsOperativo(esOperativo != null ? esOperativo : false);
        activo.setFechaModificacion(LocalDateTime.now());
        activo.setUsuarioModificacion(usuarioModificacion);

        ActivoFijo actualizado = activoFijoRepository.save(activo);
        log.info("Operatividad actualizada para activo ID: {} -> {}", idActivo, actualizado.getEsOperativo());

        return mapToActivoDTO(actualizado);
    }

    @Override
    @Transactional(readOnly = true)
    public ActivoFijoDTO consultarPublicoPorCodigo(String codigoPatrimonial) {
        log.info("Consulta pública de transparencia para activo patrimonial: {}", codigoPatrimonial);

        ActivoFijo activo = activoFijoRepository.findByCodigoPatrimonialAndMarcaBajaFalse(codigoPatrimonial.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Activo fijo no encontrado con código patrimonial: " + codigoPatrimonial));

        return mapToActivoDTO(activo);
    }

    @Override
    @Transactional
    public void reportarAnomaliaPublica(DenunciaPublicaCreateDTO dto) {
        log.info("Procesando denuncia ciudadana para activo: {} en ubicación: {}",
                dto.getCodigoPatrimonial(), dto.getUbicacionAvistamiento());

        NotificacionCreateDTO alerta = NotificacionCreateDTO.builder()
                .rolDestino(1) // Admin UBM
                .tipoNotificacion(6) // Denuncia Ciudadana
                .tituloAlerta("Denuncia Ciudadana: " + dto.getCodigoPatrimonial().trim())
                .mensajeAlerta("Ubicación: " + dto.getUbicacionAvistamiento().trim() + " - Detalle: "
                        + dto.getDescripcionAnomalia().trim())
                .build();

        notificacionService.crearNotificacion(alerta);
        log.info("Notificación de denuncia ciudadana enviada con éxito a UBM");
    }

    @Override
    @Transactional(readOnly = true)
    public DeficitMobiliarioDTO calcularDeficitPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Calculando balance de déficit y superávit de mobiliario para edificio ID: {}", idSieInfraestructura);

        SieInfraestructura infra = sieInfraestructuraRepository.findById(idSieInfraestructura)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Infraestructura no encontrada con ID: " + idSieInfraestructura));

        List<UnidadEducativa> ues = unidadEducativaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSieInfraestructura);

        int matriculaMaximaTurno = ues.stream()
                .map(UnidadEducativa::getCantidadEstudiantes)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        // Activos mobiliarios operativos, sin marca de baja, consolidados (estadoLegal
        // = 1), de categoría Mobiliario Escolar (1)
        long totalMobiliarioOperativo = activoFijoRepository
                .countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndEstadoLegalAndCatalogoBien_Categoria(
                        idSieInfraestructura, 1, 1);

        long diferencia = totalMobiliarioOperativo - matriculaMaximaTurno;

        String semaforo;
        if (diferencia < 0) {
            semaforo = "DEFICIT_CRITICO";
        } else if (diferencia <= 20) {
            semaforo = "EQUILIBRADO";
        } else {
            semaforo = "SUPERAVIT";
        }

        log.info("Balance para edificio {}: Matrícula Max = {}, Mobiliario = {}, Diferencia = {}, Semáforo = {}",
                infra.getCodigoSieInfraestructura(), matriculaMaximaTurno, totalMobiliarioOperativo, diferencia,
                semaforo);

        return DeficitMobiliarioDTO.builder()
                .idSieInfraestructura(infra.getIdSieInfraestructura())
                .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                .nombreEdificio(infra.getNombreEdificio())
                .matriculaMaximaTurno(matriculaMaximaTurno)
                .totalMobiliarioOperativo(totalMobiliarioOperativo)
                .diferenciaDeficitSuperavit(diferencia)
                .estadoSemaforo(semaforo)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeficitMobiliarioDTO> listarDeficitTodosEdificios() {
        log.info("Calculando semáforo de déficit para todas las infraestructuras escolares registradas");
        return sieInfraestructuraRepository.findAll().stream()
                .map(infra -> calcularDeficitPorInfraestructura(infra.getIdSieInfraestructura()))
                .toList();
    }

    @Override
    @Transactional
    public ActivoFijoDTO gestionarActivoEnAula(Integer idActivo, GestionAulaDTO dto) {
        log.info("Gestionando activo en aula ID: {} por usuario ID: {}", idActivo, dto.getIdUsuario());

        ActivoFijo activo = activoFijoRepository.findById(idActivo)
                .orElseThrow(() -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + idActivo));

        if (Boolean.TRUE.equals(activo.getMarcaBaja())) {
            throw new IllegalArgumentException(
                    "No se puede modificar ni trasladar el activo porque ya cuenta con baja definitiva aprobada (congelado por trámite de baja).");
        }

        validarTipoBajaSiPresente(dto.getTipoBaja());

        Ambiente ambienteAnterior = activo.getAmbiente();

        Usuario usuarioEjecutor = null;
        if (dto.getIdUsuario() != null) {
            usuarioEjecutor = usuarioRepository.findById(dto.getIdUsuario()).orElse(null);
        }

        if (relevoCustodiaRepository != null && usuarioEjecutor != null) {
            if (usuarioEjecutor.getRol() != null && usuarioEjecutor.getRol() == 4) {
                Integer idUeActivo = (ambienteAnterior != null && ambienteAnterior.getUnidadEducativa() != null)
                        ? ambienteAnterior.getUnidadEducativa().getIdUe()
                        : null;
                if (idUeActivo != null && relevoCustodiaRepository
                        .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                idUeActivo, dto.getIdUsuario(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))) {
                    throw new IllegalStateException(
                            "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
                }
            }
        }

        Integer estadoFisicoAnterior = activo.getEstadoFisico();
        Boolean operatividadAnterior = activo.getEsOperativo();

        boolean huboCambioAmbiente = false;
        Ambiente ambienteNuevo = ambienteAnterior;
        Integer nuevoCustodio = activo.getUsuarioCustodio();
        if (dto.getIdAmbiente() != null
                && (ambienteAnterior == null || !dto.getIdAmbiente().equals(ambienteAnterior.getIdAmbiente()))) {
            if (usuarioEjecutor != null && usuarioEjecutor.getRol() != null && usuarioEjecutor.getRol() == 5) {
                throw new IllegalArgumentException(
                        "La Secretaría debe solicitar el traslado de aula desde Movimiento interno; el Director lo aprueba.");
            }
            if (usuarioEjecutor != null && usuarioEjecutor.getRol() != null && usuarioEjecutor.getRol() == 4) {
                if (!Objects.equals(activo.getUsuarioCustodio(), usuarioEjecutor.getIdUsuario())) {
                    throw new SecurityException(
                            "Acceso denegado: Solo el custodio actual del activo puede trasladarlo o transferir su custodia.");
                }
            }
            ambienteNuevo = ambienteRepository.findById(dto.getIdAmbiente())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ambiente destino no encontrado con ID: " + dto.getIdAmbiente()));
            TrasladoActivoValidator.validarTrasladoActivo(activo, ambienteNuevo);
            activo.setAmbiente(ambienteNuevo);
            huboCambioAmbiente = true;

            if (resolutorCustodioService != null) {
                nuevoCustodio = resolutorCustodioService.resolverCustodioPorAmbiente(ambienteNuevo,
                        activo.getUsuarioCustodio());
                activo.setUsuarioCustodio(nuevoCustodio);
            }
        }

        boolean huboCambioEstado = false;
        if (dto.getEstadoFisico() != null && !dto.getEstadoFisico().equals(estadoFisicoAnterior)) {
            activo.setEstadoFisico(dto.getEstadoFisico());
            huboCambioEstado = true;
        }

        boolean huboCambioOperatividad = false;
        if (dto.getEsOperativo() != null && !dto.getEsOperativo().equals(operatividadAnterior)) {
            activo.setEsOperativo(dto.getEsOperativo());
            huboCambioOperatividad = true;
        }

        if (dto.getEvidenciaFoto() != null && !dto.getEvidenciaFoto().isBlank()) {
            activo.setEvidenciaFoto(dto.getEvidenciaFoto().trim());
        }

        boolean pasaAFueraDeUsoBaja = Boolean.FALSE.equals(dto.getEsOperativo());
        if (pasaAFueraDeUsoBaja) {
            activo.setEsOperativo(false);
            activo.setEstadoLegal(3); // 3 = Congelado por Trámite de Baja
            if (dto.getTipoBaja() != null) {
                activo.setTipoBaja(dto.getTipoBaja());
            }
        }

        Integer usuarioMod = dto.getIdUsuario() != null ? dto.getIdUsuario() : 1;
        activo.setUsuarioModificacion(usuarioMod);
        activo.setFechaModificacion(LocalDateTime.now());

        ActivoFijo guardado = activoFijoRepository.save(activo);

        // Si hubo cambio de ambiente, estado físico u operatividad, registrar en
        // historial_movimientos
        if (huboCambioAmbiente || huboCambioEstado || huboCambioOperatividad || pasaAFueraDeUsoBaja) {
            HistorialMovimiento mov = new HistorialMovimiento();
            mov.setActivoFijo(guardado);
            if (pasaAFueraDeUsoBaja) {
                // Habilita el trámite real en Visto Bueno Directivo / Bandeja de Bajas
                mov.setTipoMovimiento(6); // 6 = Solicitud de Baja / Reporte de Daño
                mov.setEstadoMovimiento(1); // 1 = EN_REVISION_DIRECTOR
                mov.setTipoBaja(dto.getTipoBaja());
                mov.setEvidenciaFoto(
                        dto.getEvidenciaFoto() != null ? dto.getEvidenciaFoto().trim() : guardado.getEvidenciaFoto());
            } else {
                mov.setTipoMovimiento(huboCambioAmbiente ? 2 : 7); // 2 = Traslado de Ambiente, 7 = Mantenimiento /
                                                                   // Ajuste Físico
                mov.setEstadoMovimiento(4); // 4 = APROBADO_UBM / Concluido
                mov.setUsuarioAutorizador(usuarioMod);
                mov.setFechaAutorizacion(LocalDateTime.now());
            }
            mov.setUsuarioEmisor(usuarioMod);
            mov.setUsuarioReceptor(nuevoCustodio);
            mov.setAmbienteOrigen(ambienteAnterior);
            mov.setAmbienteDestino(ambienteNuevo);
            mov.setFechaHoraMovimiento(LocalDateTime.now());
            mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
            mov.setEstaSellado(false);

            String obs = dto.getObservacion() != null && !dto.getObservacion().isBlank()
                    ? dto.getObservacion().trim()
                    : (huboCambioAmbiente
                            ? "Traslado interno a "
                                    + (ambienteNuevo != null ? ambienteNuevo.getNombreAmbiente() : "nuevo ambiente")
                            : "Ajuste de estado físico a " + formatearNombreEstadoFisico(guardado.getEstadoFisico()));
            mov.setObservaciones(obs);

            historialMovimientoRepository.save(mov);

            // Si el aula nueva o anterior es compartida, alertar nominalmente a los
            // directores de los turnos cohabitantes
            if (ambienteNuevo != null && ambienteNuevo.getTipoUso() != null && ambienteNuevo.getTipoUso() == 2) {
                try {
                    Integer idSie = ambienteNuevo.getSieInfraestructura() != null
                            ? ambienteNuevo.getSieInfraestructura().getIdSieInfraestructura()
                            : null;
                    if (idSie != null) {
                        List<UnidadEducativa> ues = unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
                        for (UnidadEducativa ueItem : ues) {
                            List<Usuario> directores = usuarioRepository
                                    .findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ueItem.getIdUe());
                            for (Usuario dir : directores) {
                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                        .usuarioDestino(dir.getIdUsuario())
                                        .rolDestino(4)
                                        .tipoNotificacion(2) // Movimiento en aula compartida
                                        .tituloAlerta("Ajuste de Activo en Aula Compartida")
                                        .mensajeAlerta("El activo " + guardado.getCodigoPatrimonial()
                                                + " fue actualizado/trasladado en el ambiente compartido '"
                                                + ambienteNuevo.getNombreAmbiente() + "'. Obs: " + obs)
                                        .build());
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("Aviso al notificar directores de aula compartida: {}", e.getMessage());
                }
            }
        }

        return mapToActivoDTO(guardado);
    }

    @Override
    @Transactional
    public ActivoFijoDTO actualizarEstadoActivo(Integer idActivo, ActualizarEstadoActivoDTO dto) {
        log.info("Actualizando estado físico y condición del activo ID: {} por usuario ID: {}", idActivo,
                dto.getIdUsuario());

        ActivoFijo activo = activoFijoRepository.findById(idActivo)
                .orElseThrow(() -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + idActivo));

        validarTipoBajaSiPresente(dto.getTipoBaja());

        if (dto.getEstadoFisico() != null) {
            activo.setEstadoFisico(dto.getEstadoFisico());
        }
        if (dto.getEsOperativo() != null) {
            activo.setEsOperativo(dto.getEsOperativo());
        } else if (dto.getEstadoFisico() != null && (dto.getEstadoFisico() == 3 || dto.getEstadoFisico() == 4)) {
            activo.setEsOperativo(false);
        }

        if (dto.getEvidenciaFoto() != null && !dto.getEvidenciaFoto().isBlank()) {
            activo.setEvidenciaFoto(dto.getEvidenciaFoto().trim());
        }
        if (dto.getTipoBaja() != null) {
            activo.setTipoBaja(dto.getTipoBaja());
        }

        Integer usuarioMod = dto.getIdUsuario() != null ? dto.getIdUsuario() : 1;
        activo.setUsuarioModificacion(usuarioMod);
        activo.setFechaModificacion(LocalDateTime.now());

        ActivoFijo guardado = activoFijoRepository.save(activo);

        // 1. Registrar en historial_movimientos
        String uuid = UUID.randomUUID().toString();
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setActivoFijo(guardado);
        mov.setTipoMovimiento(8); // 8 = Inspección / Actualización Física
        mov.setEstadoMovimiento(4); // 4 = Concluido / Aprobado
        mov.setUsuarioEmisor(usuarioMod);
        mov.setUsuarioAutorizador(usuarioMod);
        mov.setAmbienteOrigen(guardado.getAmbiente());
        mov.setAmbienteDestino(guardado.getAmbiente());
        mov.setFechaHoraMovimiento(LocalDateTime.now());
        mov.setFechaAutorizacion(LocalDateTime.now());
        mov.setCodigoVerificacionUuid(uuid);
        mov.setEstaSellado(false);

        String estadoTexto = formatearNombreEstadoFisico(guardado.getEstadoFisico());
        String obs = dto.getObservacion() != null && !dto.getObservacion().isBlank()
                ? dto.getObservacion().trim()
                : "Actualización de estado físico a " + estadoTexto + " (Operativo: "
                        + (Boolean.TRUE.equals(guardado.getEsOperativo()) ? "Sí" : "No") + ")";
        mov.setObservaciones(obs);
        historialMovimientoRepository.save(mov);

        // 2. Registrar en bitácora de auditoría
        try {
            bitacoraAuditoriaService.registrarEvento(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.builder()
                    .idUsuario(usuarioMod)
                    .accionRealizada("ACTUALIZAR_ESTADO_ACTIVO_" + guardado.getCodigoPatrimonial())
                    .codigoUuidRespaldo(uuid)
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora para activo {}: {}", idActivo, e.getMessage());
        }

        // 3. Regla: Si la actualización la registra la Secretaría (rol == 5),
        // notificar automáticamente al Director de su Unidad Educativa (rol == 4)
        if (usuarioMod != null) {
            try {
                usuarioRepository.findById(usuarioMod).ifPresent(u -> {
                    if (u.getRol() != null && u.getRol() == 5) {
                        Integer idUe = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
                        Integer idDirector = null;
                        if (idUe != null) {
                            List<bo.gob.lapaz.geopatedu.seguridad.entity.Usuario> directores = usuarioRepository
                                    .findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, idUe);
                            if (!directores.isEmpty()) {
                                idDirector = directores.get(0).getIdUsuario();
                            }
                        }
                        String colegioNombre = u.getUnidadEducativa() != null
                                ? u.getUnidadEducativa().getNombreColegio()
                                : "la Unidad Educativa";
                        boolean esDeterioro = dto.getEstadoFisico() != null
                                && (dto.getEstadoFisico() == 3 || dto.getEstadoFisico() == 4);
                        String titulo = esDeterioro ? "[ALERTA DETERIORO] " + guardado.getCodigoPatrimonial()
                                : "[ACTUALIZACIÓN ESTADO] " + guardado.getCodigoPatrimonial();
                        String msg = esDeterioro
                                ? "La Secretaría de " + colegioNombre + " reportó el activo "
                                        + guardado.getCodigoPatrimonial() + " en estado " + estadoTexto + ". Motivo: "
                                        + obs
                                : "La Secretaría de " + colegioNombre + " actualizó la condición física del activo "
                                        + guardado.getCodigoPatrimonial() + " a " + estadoTexto + ".";
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .rolDestino(idDirector == null ? 4 : null)
                                .usuarioDestino(idDirector)
                                .tipoNotificacion(1)
                                .tituloAlerta(titulo)
                                .mensajeAlerta(msg)
                                .build());
                        log.info("Notificación enviada al director de UE ID {} sobre actualización por secretaría",
                                idUe);
                    }
                });
            } catch (Exception e) {
                log.warn("Aviso al emitir notificación al director: {}", e.getMessage());
            }
        }

        return mapToActivoDTO(guardado);
    }

    public static String formatearNombreCategoria(Integer cat) {
        if (cat == null)
            return "Mobiliario Escolar";
        return switch (cat) {
            case 1 -> "Mobiliario Escolar";
            case 2 -> "Equipamiento Tecnológico y Computación";
            case 3 -> "Equipamiento de Laboratorio";
            case 4 -> "Maquinaria, Herramientas y Enseres";
            case 5 -> "Equipamiento Deportivo y Educación Física";
            case 6 -> "Equipamiento de Educación Musical";
            case 7 -> "Juegos y Material Didáctico";
            default -> "Clasificador General";
        };
    }

    private Map<Integer, String> cargarMapaCategoriasConceptos() {
        if (conceptoRepository == null) {
            return Collections.emptyMap();
        }
        try {
            List<Concepto> conceptos = conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6);
            if (conceptos == null || conceptos.isEmpty()) {
                return Collections.emptyMap();
            }
            Map<Integer, String> mapa = new HashMap<>();
            for (Concepto c : conceptos) {
                if (c.getCodigo() != null && c.getDescripcion() != null && !c.getDescripcion().isBlank()) {
                    mapa.put(c.getCodigo(), c.getDescripcion().trim());
                }
            }
            return mapa;
        } catch (Exception e) {
            log.debug("Fallback estático al resolver categorías desde conceptos: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    private String resolverNombreCategoria(Integer cat, Map<Integer, String> mapaConceptos) {
        if (cat == null) {
            return formatearNombreCategoria(null);
        }
        if (mapaConceptos != null && mapaConceptos.containsKey(cat)) {
            return mapaConceptos.get(cat);
        }
        return formatearNombreCategoria(cat);
    }

    public static String formatearNombreEstadoFisico(Integer est) {
        if (est == null)
            return "BUENO";
        return switch (est) {
            case 1 -> "BUENO";
            case 2 -> "REGULAR";
            case 3 -> "MALO";
            case 4 -> "IRREPARABLE / PARA BAJA";
            default -> "BUENO";
        };
    }

    public static String formatearNombreEstadoLegal(Integer est) {
        if (est == null)
            return "Consolidado GAMLP";
        return switch (est) {
            case 1 -> "Consolidado GAMLP";
            case 2 -> "En Trámite de Homologación";
            case 3 -> "En Trámite de Baja (Congelado)";
            case 4 -> "Baja Definitiva (Desincorporado)";
            default -> "Consolidado GAMLP";
        };
    }

    private void validarTipoBajaSiPresente(Integer tipoBaja) {
        if (tipoBaja == null)
            return;
        if (conceptoRepository != null) {
            boolean existe = conceptoRepository.existsByGrupoIdAndCodigoAndMarcaBajaFalse(17, tipoBaja);
            if (!existe) {
                throw new IllegalArgumentException(
                        "El tipo de baja especificado (código " + tipoBaja
                                + ") no existe o no está activo en el catálogo (grupo 17).");
            }
        }
    }

    private String resolverNombreTipoBaja(Integer tipoBaja) {
        if (tipoBaja == null)
            return null;
        if (conceptoRepository != null) {
            try {
                Optional<Concepto> c = conceptoRepository.findByGrupoIdAndCodigoAndMarcaBajaFalse(17, tipoBaja);
                if (c.isPresent() && c.get().getDescripcion() != null && !c.get().getDescripcion().isBlank()) {
                    return c.get().getDescripcion().trim();
                }
            } catch (Exception ignored) {
                // fallback
            }
        }
        return switch (tipoBaja) {
            case 1 -> "Deterioro o Desgaste Irreparable";
            case 2 -> "Obsolescencia Tecnológica o Funcional";
            case 3 -> "Robo o Hurto";
            case 4 -> "Extravío o Pérdida";
            case 5 -> "Siniestro o Caso Fortuito";
            case 6 -> "Destrucción Accidental o Vandalismo";
            default -> "Motivo #" + tipoBaja;
        };
    }

    public static String formatearNombreOrigen(Integer orig) {
        if (orig == null)
            return "Dotación Municipal GAMLP";
        return switch (orig) {
            case 1 -> "Dotación Municipal GAMLP";
            case 2 -> "Donación (ONG / Junta Escolar / Externa)";
            case 3 -> "Adquisición con Recursos Propios (Con Factura)";
            default -> "Dotación Municipal GAMLP";
        };
    }

    public static String formatearNombreNivelRecomendado(Integer nivel) {
        if (nivel == null)
            return "General / Todos";
        return switch (nivel) {
            case 1 -> "Inicial";
            case 2 -> "Primaria";
            case 3 -> "Secundaria";
            case 4 -> "Educación Especial";
            case 5 -> "Educación Alternativa / Adultos";
            default -> "General / Todos";
        };
    }

    private CatalogoBienDTO mapToCatalogoDTO(CatalogoBien bien) {
        return mapToCatalogoDTO(bien, cargarMapaCategoriasConceptos());
    }

    private CatalogoBienDTO mapToCatalogoDTO(CatalogoBien bien, Map<Integer, String> mapaCategorias) {
        String cod = bien.getCodigoClasificador();
        String desc = bien.getDescripcion();
        Integer nivel = bien.getNivelRecomendado();
        String nombreNivel = formatearNombreNivelRecomendado(nivel);

        return CatalogoBienDTO.builder()
                .idCatalogo(bien.getIdCatalogo())
                .codigoClasificador(cod)
                .codigoCatalogo(cod)
                .nombreBien(bien.getNombreBien())
                .categoria(bien.getCategoria())
                .nombreCategoria(resolverNombreCategoria(bien.getCategoria(), mapaCategorias))
                .nivelRecomendado(nivel)
                .nivelEducativo(nivel)
                .nombreNivelRecomendado(nombreNivel)
                .descripcion(desc)
                .descripcionEstandar(desc)
                .marcaBaja(bien.getMarcaBaja())
                .build();
    }

    public static String formatearTurno(Integer turno) {
        if (turno == null)
            return "Sin Turno";
        return switch (turno) {
            case 1 -> "Mañana";
            case 2 -> "Tarde";
            case 3 -> "Noche";
            case 4 -> "Continuo";
            default -> "Turno " + turno;
        };
    }

    private List<ActivoFijoDTO> mapearListaActivosConVerificacion(List<ActivoFijo> activos) {
        if (activos == null || activos.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        Map<Integer, VerificacionPerimetral> mapaVerif = cargarUltimasVerificacionesPorActivos(activos);
        return activos.stream()
                .map(a -> mapToActivoDTO(a, mapaCategorias, mapaVerif.get(a.getIdActivo())))
                .toList();
    }

    private Map<Integer, VerificacionPerimetral> cargarUltimasVerificacionesPorActivos(List<ActivoFijo> activos) {
        if (verificacionPerimetralRepository == null || activos == null || activos.isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            List<Integer> ids = activos.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull).toList();
            if (ids.isEmpty())
                return Collections.emptyMap();
            List<VerificacionPerimetral> lista = verificacionPerimetralRepository
                    .findByActivo_IdActivoInOrderByFechaVerificacionDesc(ids);
            Map<Integer, VerificacionPerimetral> mapa = new HashMap<>();
            if (lista != null) {
                for (VerificacionPerimetral v : lista) {
                    if (v.getActivo() != null && v.getActivo().getIdActivo() != null) {
                        mapa.putIfAbsent(v.getActivo().getIdActivo(), v);
                    }
                }
            }
            return mapa;
        } catch (Exception e) {
            log.debug("No se pudo consultar última verificación perimetral en bloque: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    private ActivoFijoDTO mapToActivoDTO(ActivoFijo activo) {
        VerificacionPerimetral uv = null;
        if (verificacionPerimetralRepository != null && activo != null && activo.getIdActivo() != null) {
            try {
                uv = verificacionPerimetralRepository
                        .findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(activo.getIdActivo())
                        .orElse(null);
            } catch (Exception ignored) {
                // Opcional informativo
            }
        }
        return mapToActivoDTO(activo, cargarMapaCategoriasConceptos(), uv);
    }

    private ActivoFijoDTO mapToActivoDTO(
            ActivoFijo activo, Map<Integer, String> mapaCategorias, VerificacionPerimetral ultimaVerificacion) {
        Ambiente amb = activo.getAmbiente();
        SieInfraestructura infra = amb != null ? amb.getSieInfraestructura() : null;
        CatalogoBien cat = activo.getCatalogoBien();
        UnidadEducativa ue = amb != null ? amb.getUnidadEducativa() : null;

        Integer tipoUso = amb != null ? amb.getTipoUso() : null;
        boolean esCompartido = tipoUso != null && tipoUso == 2;
        Integer catId = cat != null ? cat.getCategoria() : null;

        String distMun = null;
        if (infra != null && infra.getDistritoMunicipal() != null) {
            DistritoMunicipal dm = infra.getDistritoMunicipal();
            String sub = (dm.getSubalcaldia() != null) ? dm.getSubalcaldia().getNombreSubalcaldia()
                    : "Municipio de La Paz";
            distMun = sub + " • Distrito " + dm.getNumeroDistrito();
        } else if (infra != null) {
            distMun = "Distrito Municipal " + (infra.getIdSieInfraestructura() == 1 ? "14 (San Antonio)"
                    : (infra.getIdSieInfraestructura() == 2 ? "1 (Centro)" : "11 (Periférica)"));
        }

        String nombreCustodio = null;
        String ciCustodio = null;
        String cargoCustodio = null;
        String detalleCustodiaCompartida = null;
        String nombreUeCalculado = ue != null ? ue.getNombreColegio() : null;

        // 1. Resolver custodio legal desde el usuario registrado en activo
        if (usuarioRepository != null && activo.getUsuarioCustodio() != null) {
            Usuario uCust = usuarioRepository.findById(activo.getUsuarioCustodio()).orElse(null);
            if (uCust != null) {
                nombreCustodio = ((uCust.getNombres() != null ? uCust.getNombres() : "") + " "
                        + (uCust.getApellidos() != null ? uCust.getApellidos() : "")).trim();
                ciCustodio = uCust.getCarnetIdentidad();
                cargoCustodio = switch (uCust.getRol()) {
                    case 1 -> "Administrador UBM";
                    case 2 -> "Técnico de Inventarios UBM";
                    case 3 -> "Director Municipal de Educación";
                    case 4 -> "Director de Unidad Educativa";
                    case 5 -> "Secretaría de Colegio";
                    case 6 -> "Personal de Apoyo / Conserje";
                    default -> "Custodio Titular";
                };
            }
        }

        // 2. Si el ambiente es Exclusivo (tipoUso == 1) y tiene Unidad Educativa,
        // verificar el Director titular actual
        if (!esCompartido && ue != null && usuarioRepository != null) {
            List<Usuario> directores = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4,
                    ue.getIdUe());
            if (directores != null && !directores.isEmpty()) {
                Usuario dirTitular = directores.get(0);
                nombreCustodio = ((dirTitular.getNombres() != null ? dirTitular.getNombres() : "") + " "
                        + (dirTitular.getApellidos() != null ? dirTitular.getApellidos() : "")).trim();
                ciCustodio = dirTitular.getCarnetIdentidad();
                cargoCustodio = "Director de Unidad Educativa";
            }
        }

        // 3. Si el ambiente es Compartido (tipoUso == 2), resolver colegios
        // co-habitantes y responsable/directores
        if (esCompartido && infra != null) {
            if (unidadEducativaRepository != null) {
                List<UnidadEducativa> uesCompartidas = unidadEducativaRepository
                        .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(
                                infra.getIdSieInfraestructura());
                if (uesCompartidas != null && !uesCompartidas.isEmpty()) {
                    List<String> nombresTurnos = uesCompartidas.stream()
                            .map(u -> u.getNombreColegio()
                                    + (u.getTurno() != null ? " (" + formatearTurno(u.getTurno()) + ")" : ""))
                            .toList();
                    nombreUeCalculado = "Co-habitación: " + String.join(" / ", nombresTurnos);
                }
            }

            if (infra.getUeResponsable() != null) {
                UnidadEducativa ueResp = infra.getUeResponsable();
                String nomUeResp = ueResp.getNombreColegio();
                String nomDirResp = null;
                Integer idDirResp = ueResp.getUsuarioDirectorTitularActual();
                if (idDirResp == null && usuarioRepository != null && ueResp.getIdUe() != null) {
                    List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4,
                            ueResp.getIdUe());
                    if (dirs != null && !dirs.isEmpty()) {
                        idDirResp = dirs.get(0).getIdUsuario();
                    }
                }
                if (idDirResp != null && usuarioRepository != null) {
                    Usuario dirU = usuarioRepository.findById(idDirResp).orElse(null);
                    if (dirU != null) {
                        nomDirResp = ((dirU.getNombres() != null ? dirU.getNombres() : "") + " "
                                + (dirU.getApellidos() != null ? dirU.getApellidos() : "")).trim();
                    }
                }
                detalleCustodiaCompartida = nomDirResp != null
                        ? "A cargo de: " + nomUeResp + " - " + nomDirResp
                        : "A cargo de: " + nomUeResp;
            } else if (unidadEducativaRepository != null && usuarioRepository != null) {
                List<UnidadEducativa> uesCompartidas = unidadEducativaRepository
                        .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(
                                infra.getIdSieInfraestructura());
                if (uesCompartidas != null && !uesCompartidas.isEmpty()) {
                    List<String> coDirectores = new ArrayList<>();
                    for (UnidadEducativa uComp : uesCompartidas) {
                        List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4,
                                uComp.getIdUe());
                        if (dirs != null && !dirs.isEmpty()) {
                            Usuario d = dirs.get(0);
                            String nom = ((d.getNombres() != null ? d.getNombres() : "") + " "
                                    + (d.getApellidos() != null ? d.getApellidos() : "")).trim();
                            coDirectores.add(
                                    nom + " (" + uComp.getNombreColegio() + ", CI: " + d.getCarnetIdentidad() + ")");
                        }
                    }
                    if (!coDirectores.isEmpty()) {
                        detalleCustodiaCompartida = "Directores Co-responsables: " + String.join(" • ", coDirectores);
                        if (nombreCustodio == null) {
                            nombreCustodio = "Custodia Compartida Multiturno";
                            cargoCustodio = "Dirección Colegiada";
                        }
                    }
                }
            }
        }

        return ActivoFijoDTO.builder()
                .idActivo(activo.getIdActivo())
                .codigoPatrimonial(activo.getCodigoPatrimonial())
                .origenAdquisicion(activo.getOrigenAdquisicion())
                .nombreOrigen(formatearNombreOrigen(activo.getOrigenAdquisicion()))
                .estadoFisico(activo.getEstadoFisico())
                .nombreEstadoFisico(formatearNombreEstadoFisico(activo.getEstadoFisico()))
                .esOperativo(activo.getEsOperativo())
                .usuarioCustodio(activo.getUsuarioCustodio())
                .nombreCustodio(nombreCustodio)
                .ciCustodio(ciCustodio)
                .cargoCustodio(cargoCustodio)
                .detalleCustodiaCompartida(detalleCustodiaCompartida)
                .estadoLegal(activo.getEstadoLegal())
                .nombreEstadoLegal(formatearNombreEstadoLegal(activo.getEstadoLegal()))
                .idAmbiente(amb != null ? amb.getIdAmbiente() : null)
                .nombreAmbiente(amb != null ? amb.getNombreAmbiente() : null)
                .idSieInfraestructura(infra != null ? infra.getIdSieInfraestructura() : null)
                .codigoSieInfraestructura(infra != null ? infra.getCodigoSieInfraestructura() : null)
                .nombreEdificio(infra != null ? infra.getNombreEdificio() : null)
                .distritoMunicipal(distMun)
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreUnidadEducativa(nombreUeCalculado)
                .idCatalogo(cat != null ? cat.getIdCatalogo() : null)
                .codigoClasificador(cat != null ? cat.getCodigoClasificador() : null)
                .nombreBien(cat != null ? cat.getNombreBien() : null)
                .categoria(catId)
                .nombreCategoria(resolverNombreCategoria(catId, mapaCategorias))
                .nivelRecomendado(cat != null ? cat.getNivelRecomendado() : null)
                .tipoUsoAmbiente(tipoUso)
                .esAmbienteCompartido(esCompartido)
                .evidenciaFoto(activo.getEvidenciaFoto())
                .marcaBaja(activo.getMarcaBaja())
                .ultimaFechaVerificacion(ultimaVerificacion != null ? ultimaVerificacion.getFechaVerificacion() : null)
                .ultimoDentroPerimetro(ultimaVerificacion != null ? ultimaVerificacion.getDentroPerimetro() : null)
                .descripcion(cat != null ? cat.getDescripcion() : null)
                .tipoBaja(activo.getTipoBaja())
                .nombreTipoBaja(resolverNombreTipoBaja(activo.getTipoBaja()))
                .build();
    }
}
