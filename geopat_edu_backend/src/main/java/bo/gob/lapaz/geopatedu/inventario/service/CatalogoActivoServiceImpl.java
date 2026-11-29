package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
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
import bo.gob.lapaz.geopatedu.inventario.dto.CustodioReporteDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ReporteAsignacionesFuncionarioDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import bo.gob.lapaz.geopatedu.inventario.util.TrasladoActivoValidator;
import bo.gob.lapaz.geopatedu.migracion.entity.ActivoHistorico;
import bo.gob.lapaz.geopatedu.migracion.entity.CodigoAntiguoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoCustodio;
import bo.gob.lapaz.geopatedu.migracion.repository.ActivoHistoricoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.CodigoAntiguoActivoRepository;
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
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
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
    private final GeneradorPdfService generadorPdfService;
    private final ActivoHistoricoRepository activoHistoricoRepository;
    private final CodigoAntiguoActivoRepository codigoAntiguoActivoRepository;

    @Autowired(required = false)
    private SolicitudDotacionRepository solicitudDotacionRepository;

    @Autowired(required = false)
    private bo.gob.lapaz.geopatedu.seguridad.service.JwtService jwtService;

    private boolean esActivoDadoDeBaja(ActivoFijo activo) {
        return activo != null
                && (Boolean.TRUE.equals(activo.getMarcaBaja()) || Objects.equals(activo.getEstadoLegal(), 4));
    }

    private boolean debeOcultarDadosDeBajaParaOperadorActual() {
        Integer rol = OperadorAutenticadoResolver.resolverRolEstatico(jwtService, null, null);
        if (rol == null && usuarioRepository != null) {
            Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, null);
            if (idOperador != null) {
                Usuario u = usuarioRepository.findById(idOperador).orElse(null);
                if (u != null) {
                    rol = u.getRol();
                }
            }
        }
        // Rol 4 (Director), Rol 5 (Secretaría/Apoyo) y Rol 6 (Conserje/Apoyo): NO ven
        // activos dados de baja.
        // Rol 1 (UBM), Rol 3 (DME) o sin contexto HTTP (consultas internas/tests sin
        // request): SÍ los ven.
        return rol != null && (rol == 4 || rol == 5 || rol == 6);
    }

    private void validarOperadorUbmCatalogo(Integer idOperador) {
        if (usuarioRepository == null) {
            return;
        }
        if (idOperador == null) {
            if (OperadorAutenticadoResolver.obtenerRequestActual() != null) {
                throw new SecurityException(
                        "Acceso denegado: debe autenticarse como Administrador UBM (Rol 1) activo para gestionar el catálogo.");
            }
            return;
        }
        Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException("El usuario operador no existe o se encuentra inactivo.");
        }
        if (operador.getRol() == null || operador.getRol() != 1) {
            throw new SecurityException(
                    "Acceso denegado: solo un Administrador UBM activo puede gestionar el catálogo de bienes.");
        }
    }

    private void validarCategoriaCatalogo(Integer categoria) {
        if (categoria == null || categoria <= 0) {
            throw new IllegalArgumentException(
                    "La categoría del bien debe ser un código numérico positivo válido.");
        }
        if (conceptoRepository != null) {
            List<Concepto> conceptosCat = conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6);
            if (conceptosCat != null && !conceptosCat.isEmpty()) {
                boolean existe = conceptosCat.stream().anyMatch(c -> Objects.equals(c.getCodigo(), categoria));
                if (!existe) {
                    throw new IllegalArgumentException(
                            "La categoría seleccionada (" + categoria
                                    + ") no corresponde a una categoría activa de bienes.");
                }
                return;
            }
        }
        if (categoria > 20) {
            throw new IllegalArgumentException(
                    "La categoría seleccionada (" + categoria + ") no es válida.");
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
        validarCategoriaCatalogo(dto.getCategoria());
        if (descripcionLimpia.isBlank()) {
            throw new IllegalArgumentException(
                    "La descripción técnica del bien es obligatoria y no puede estar vacía.");
        }

        validarOperadorUbmCatalogo(dto.getUsuarioCreacion());

        if (catalogoBienRepository.existsByCodigoClasificadorIgnoreCase(codigoLimpio)
                || catalogoBienRepository.findByCodigoClasificadorIgnoreCase(codigoLimpio).isPresent()) {
            throw new IllegalArgumentException(
                    "Ya existe un ítem registrado en el catálogo con el código clasificador: " + codigoLimpio);
        }
        if (catalogoBienRepository.existsByNombreBienIgnoreCaseAndMarcaBajaFalse(nombreLimpio)) {
            throw new IllegalArgumentException(
                    "Ya existe un ítem activo registrado en el catálogo con el nombre: " + nombreLimpio);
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
                .orElseThrow(
                        () -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

        String codigoLimpio = dto.getCodigoClasificador() != null ? dto.getCodigoClasificador().trim() : "";
        String nombreLimpio = dto.getNombreBien() != null ? dto.getNombreBien().trim() : "";
        String descripcionLimpia = dto.getDescripcion() != null ? dto.getDescripcion().trim() : "";

        if (codigoLimpio.isBlank()) {
            throw new IllegalArgumentException("El código clasificador es obligatorio y no puede estar vacío.");
        }
        if (nombreLimpio.isBlank()) {
            throw new IllegalArgumentException("El nombre del bien es obligatorio y no puede estar vacío.");
        }
        validarCategoriaCatalogo(dto.getCategoria());
        if (descripcionLimpia.isBlank()) {
            throw new IllegalArgumentException(
                    "La descripción técnica del bien es obligatoria y no puede estar vacía.");
        }

        validarOperadorUbmCatalogo(dto.getUsuarioModificacion());

        if (catalogoBienRepository.existsByCodigoClasificadorIgnoreCaseAndIdCatalogoNot(codigoLimpio, idCatalogo)) {
            throw new IllegalArgumentException(
                    "Ya existe otro ítem registrado en el catálogo con el código clasificador: " + codigoLimpio);
        }
        if (catalogoBienRepository.existsByNombreBienIgnoreCaseAndMarcaBajaFalseAndIdCatalogoNot(nombreLimpio,
                idCatalogo)) {
            throw new IllegalArgumentException(
                    "Ya existe otro ítem activo registrado en el catálogo con el nombre: " + nombreLimpio);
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
                .orElseThrow(
                        () -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

        if (Boolean.TRUE.equals(bien.getMarcaBaja())) {
            throw new IllegalStateException("El ítem de catálogo ya se encuentra dado de baja.");
        }

        if (activoFijoRepository != null
                && activoFijoRepository.existsByCatalogoBien_IdCatalogoAndMarcaBajaFalse(idCatalogo)) {
            throw new IllegalStateException(
                    "No se puede dar de baja el ítem de catálogo '" + bien.getNombreBien()
                            + "' porque existen activos fijos vigentes vinculados.");
        }
        if (solicitudDotacionRepository != null
                && solicitudDotacionRepository.existsByCatalogoBien_IdCatalogoAndEstadoFlujoIn(
                        idCatalogo, List.of(1, 2, 3, 5, 6))) {
            throw new IllegalStateException(
                    "No se puede dar de baja el ítem de catálogo '" + bien.getNombreBien()
                            + "' porque existen solicitudes de dotación abiertas que lo referencian.");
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
                .orElseThrow(
                        () -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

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
        String codigoPat;
        if (dto.getCodigoPatrimonial() != null && !dto.getCodigoPatrimonial().isBlank()) {
            codigoPat = dto.getCodigoPatrimonial().trim();
            if (activoFijoRepository.existsByCodigoPatrimonial(codigoPat)) {
                log.warn("Código patrimonial duplicado: {}", codigoPat);
                throw new IllegalArgumentException(
                        "Ya existe un activo fijo registrado con el código patrimonial: " + codigoPat);
            }
        } else {
            long baseSecuencia = activoFijoRepository.count() + 1;
            codigoPat = null;
            while (codigoPat == null) {
                String candidato = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                        .generarCodigo15Digitos(baseSecuencia);
                if (!activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                    codigoPat = candidato;
                }
                baseSecuencia++;
            }
        }

        log.info("Registrando activo fijo individual con código patrimonial: {}", codigoPat);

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
        if (debeOcultarDadosDeBajaParaOperadorActual()) {
            lista = lista.stream().filter(a -> !esActivoDadoDeBaja(a)).toList();
        }
        return mapearListaActivosConVerificacion(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarPorAmbiente(Integer idAmbiente) {
        log.info("Listando activos fijos para ambiente ID: {}", idAmbiente);
        List<ActivoFijo> lista = activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente).stream()
                .filter(a -> !esActivoDadoDeBaja(a))
                .toList();
        return mapearListaActivosConVerificacion(lista);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivoFijoDTO> listarPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Listando activos fijos para edificio de infraestructura ID: {}", idSieInfraestructura);
        List<ActivoFijo> lista = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructura(idSieInfraestructura);
        if (debeOcultarDadosDeBajaParaOperadorActual()) {
            lista = lista.stream().filter(a -> !esActivoDadoDeBaja(a)).toList();
        }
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

        Integer idDirectorTitularUe = ue.getUsuarioDirectorTitularActual();
        if (idDirectorTitularUe == null && usuarioRepository != null) {
            idDirectorTitularUe = usuarioRepository.findByUnidadEducativa_IdUeAndMarcaBajaFalse(idUe)
                    .stream()
                    .filter(u -> u.getRol() != null && u.getRol() == 4)
                    .map(Usuario::getIdUsuario)
                    .findFirst()
                    .orElse(null);
        }

        boolean ocultarDadosDeBaja = debeOcultarDadosDeBajaParaOperadorActual();
        List<ActivoFijo> activos = activoFijoRepository.findActivosPorInfraestructuraConAmbiente(idSie);

        // En predios compartidos, incluir activos en ambientes compartidos (tipoUso ==
        // 2)
        // y en ambientes exclusivos asignados directamente a esta Unidad Educativa
        // (ambiente.unidadEducativa.idUe == idUe).
        // Si un ambiente exclusivo quedó huérfano (unidadEducativa null) pero el activo
        // está en custodia del director titular de la UE,
        // no excluirlo defensivamente para evitar su desaparición patrimonial.
        // Para Directores (Rol 4) y Secretaría/Apoyo (Rol 5/6), excluir completamente
        // activos dados de baja definitiva;
        // para UBM (Rol 1) y DME (Rol 3), conservarlos para auditoría e historial.
        final Integer dirTitularRef = idDirectorTitularUe;
        List<ActivoFijo> filtrados = activos.stream()
                .filter(a -> !ocultarDadosDeBaja || !esActivoDadoDeBaja(a))
                .filter(a -> {
                    Ambiente amb = a.getAmbiente();
                    if (amb == null)
                        return false;
                    boolean esCompartido = amb.getTipoUso() != null && amb.getTipoUso() == 2;
                    if (esCompartido)
                        return true;
                    if (amb.getUnidadEducativa() != null && Objects.equals(amb.getUnidadEducativa().getIdUe(), idUe)) {
                        return true;
                    }
                    if (Integer.valueOf(1).equals(amb.getTipoUso()) && amb.getUnidadEducativa() == null
                            && dirTitularRef != null && Objects.equals(a.getUsuarioCustodio(), dirTitularRef)) {
                        return true;
                    }
                    return false;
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
            // Para el Director, excluir siempre activos dados de baja definitiva
            listarPorUnidadEducativa(idUeTitular).stream()
                    .filter(dto -> !Boolean.TRUE.equals(dto.getMarcaBaja()) && !Objects.equals(dto.getEstadoLegal(), 4))
                    .forEach(resultado::add);
        }

        List<ActivoFijo> activosCustodio = activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(idDirector);
        Set<Integer> idsExistentes = resultado.stream()
                .map(ActivoFijoDTO::getIdActivo)
                .collect(Collectors.toSet());

        for (ActivoFijo a : activosCustodio) {
            if (esActivoDadoDeBaja(a)) {
                continue;
            }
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
    @Transactional(readOnly = true)
    public bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO obtenerResumenInventarioSigPredio(
            Integer idSieInfraestructura) {
        log.info("Calculando resumen patrimonial SIG por categorías MEFP 2026 para predio ID: {}",
                idSieInfraestructura);
        SieInfraestructura infra = sieInfraestructuraRepository.findById(idSieInfraestructura)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Infraestructura no encontrada con ID: " + idSieInfraestructura));

        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        return construirResumenSigPredio(infra, mapaCategorias);
    }

    @Override
    @Transactional(readOnly = true)
    public List<bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO> listarResumenInventarioSigTodosPredios() {
        log.info("Calculando resumen patrimonial SIG por categorías MEFP 2026 para todos los predios activos");
        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        List<SieInfraestructura> predios = sieInfraestructuraRepository.findAll().stream()
                .filter(p -> p != null && !Boolean.TRUE.equals(p.getMarcaBaja()))
                .toList();
        return predios.stream()
                .map(p -> construirResumenSigPredio(p, mapaCategorias))
                .toList();
    }

    private bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO construirResumenSigPredio(
            SieInfraestructura infra,
            Map<Integer, String> mapaCategorias) {
        Integer idSie = infra.getIdSieInfraestructura();
        List<UnidadEducativa> ues = unidadEducativaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
        if (ues == null) {
            ues = List.of();
        }

        List<ActivoFijo> activosPredioRaw = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(idSie);
        List<ActivoFijo> activosVigentesPredio = activosPredioRaw == null ? List.of()
                : activosPredioRaw.stream()
                        .filter(a -> a != null && !esActivoDadoDeBaja(a))
                        .toList();

        // Conteo consolidado del predio (sin duplicar ambientes compartidos entre
        // turnos)
        int totalVigentesPredio = activosVigentesPredio.size();
        int totalOperativosPredio = 0;
        int totalCompartidosPredio = 0;
        int totalExclusivosPredio = 0;
        for (ActivoFijo a : activosVigentesPredio) {
            if (esActivoOperativoSig(a)) {
                totalOperativosPredio++;
            }
            if (esAmbienteCompartidoSig(a)) {
                totalCompartidosPredio++;
            } else {
                totalExclusivosPredio++;
            }
        }
        int totalFueraDeUsoPredio = totalVigentesPredio - totalOperativosPredio;
        double porcentajePredio = calcularPorcentajeOperatividad(totalOperativosPredio, totalVigentesPredio);
        String semaforoPredio = clasificarSemaforoOperatividad(totalVigentesPredio, porcentajePredio);

        List<bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO> categoriasPredio = agruparConteoPorCategoriaSig(
                activosVigentesPredio, mapaCategorias);

        int matriculaMaximaTurno = ues.stream()
                .map(UnidadEducativa::getCantidadEstudiantes)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(0);

        // Construir desglose estricto por cada Unidad Educativa del predio:
        // ambientes compartidos (tipoUso == 2) del edificio + exclusivos (tipoUso == 1)
        // de esa U.E.
        List<bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigUeDTO> resumenesUes = new ArrayList<>();
        for (UnidadEducativa ue : ues) {
            Integer idUe = ue.getIdUe();
            Integer idDirectorTitularUe = ue.getUsuarioDirectorTitularActual();

            List<ActivoFijo> activosUe = activosVigentesPredio.stream()
                    .filter(a -> perteneceActivoAUeEnSig(a, idUe, idDirectorTitularUe))
                    .toList();

            int totUe = activosUe.size();
            int opUe = 0;
            int compUe = 0;
            int exclUe = 0;
            for (ActivoFijo a : activosUe) {
                if (esActivoOperativoSig(a)) {
                    opUe++;
                }
                if (esAmbienteCompartidoSig(a)) {
                    compUe++;
                } else {
                    exclUe++;
                }
            }
            int fueraUe = totUe - opUe;
            double porcUe = calcularPorcentajeOperatividad(opUe, totUe);
            String semUe = clasificarSemaforoOperatividad(totUe, porcUe);

            resumenesUes.add(bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigUeDTO.builder()
                    .idUe(idUe)
                    .codigoSieAcademico(ue.getCodigoSieAcademico())
                    .nombreColegio(ue.getNombreColegio())
                    .turno(ue.getTurno())
                    .nivelEducativo(ue.getNivelEducativo())
                    .matriculaEstudiantes(ue.getCantidadEstudiantes() != null ? ue.getCantidadEstudiantes() : 0)
                    .totalActivosVigentes(totUe)
                    .totalOperativos(opUe)
                    .totalFueraDeUso(fueraUe)
                    .porcentajeOperatividad(porcUe)
                    .totalCompartidos(compUe)
                    .totalExclusivos(exclUe)
                    .estadoOperativoSemaforo(semUe)
                    .conteoPorCategoria(agruparConteoPorCategoriaSig(activosUe, mapaCategorias))
                    .build());
        }

        Integer numeroDistrito = infra.getDistritoMunicipal() != null
                ? infra.getDistritoMunicipal().getNumeroDistrito()
                : null;
        String nombreSubalcaldia = (infra.getDistritoMunicipal() != null
                && infra.getDistritoMunicipal().getSubalcaldia() != null)
                        ? infra.getDistritoMunicipal().getSubalcaldia().getNombreSubalcaldia()
                        : null;

        return bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO.builder()
                .idSieInfraestructura(idSie)
                .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                .nombreEdificio(infra.getNombreEdificio())
                .numeroDistrito(numeroDistrito)
                .nombreSubalcaldia(nombreSubalcaldia)
                .matriculaMaximaTurno(matriculaMaximaTurno)
                .totalActivosVigentes(totalVigentesPredio)
                .totalOperativos(totalOperativosPredio)
                .totalFueraDeUso(totalFueraDeUsoPredio)
                .porcentajeOperatividad(porcentajePredio)
                .totalCompartidos(totalCompartidosPredio)
                .totalExclusivos(totalExclusivosPredio)
                .estadoOperativoSemaforo(semaforoPredio)
                .estadoSemaforo(semaforoPredio)
                .conteoPorCategoria(categoriasPredio)
                .unidadesEducativas(resumenesUes)
                .build();
    }

    private boolean esActivoOperativoSig(ActivoFijo a) {
        return Boolean.TRUE.equals(a.getEsOperativo()) && !Objects.equals(a.getEstadoFisico(), 4);
    }

    private boolean esAmbienteCompartidoSig(ActivoFijo a) {
        return a.getAmbiente() != null && Integer.valueOf(2).equals(a.getAmbiente().getTipoUso());
    }

    private boolean perteneceActivoAUeEnSig(ActivoFijo a, Integer idUe, Integer idDirectorTitularUe) {
        Ambiente amb = a.getAmbiente();
        if (amb == null) {
            return false;
        }
        if (Integer.valueOf(2).equals(amb.getTipoUso())) {
            return true;
        }
        if (amb.getUnidadEducativa() != null && Objects.equals(amb.getUnidadEducativa().getIdUe(), idUe)) {
            return true;
        }
        return amb.getUnidadEducativa() == null
                && idDirectorTitularUe != null
                && Objects.equals(a.getUsuarioCustodio(), idDirectorTitularUe);
    }

    private double calcularPorcentajeOperatividad(int operativos, int totalVigentes) {
        if (totalVigentes <= 0) {
            return 0.0;
        }
        return Math.round((operativos * 1000.0) / totalVigentes) / 10.0;
    }

    private String clasificarSemaforoOperatividad(int totalVigentes, double porcentajeOperatividad) {
        if (totalVigentes <= 0 || porcentajeOperatividad < 60.0) {
            return "CRITICO";
        }
        if (porcentajeOperatividad < 85.0) {
            return "ATENCION";
        }
        return "OPTIMO";
    }

    private List<bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO> agruparConteoPorCategoriaSig(
            List<ActivoFijo> activos,
            Map<Integer, String> mapaCategorias) {
        Map<Integer, List<ActivoFijo>> porCat = new HashMap<>();
        for (ActivoFijo a : activos) {
            Integer catId = (a.getCatalogoBien() != null && a.getCatalogoBien().getCategoria() != null)
                    ? a.getCatalogoBien().getCategoria()
                    : 0;
            porCat.computeIfAbsent(catId, k -> new ArrayList<>()).add(a);
        }

        List<bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO> resultado = new ArrayList<>();
        for (Map.Entry<Integer, List<ActivoFijo>> entry : porCat.entrySet()) {
            Integer catId = entry.getKey();
            List<ActivoFijo> listaCat = entry.getValue();
            int opCat = (int) listaCat.stream().filter(this::esActivoOperativoSig).count();
            int fueraCat = listaCat.size() - opCat;

            // Desglose por tipo de bien (codigoClasificador + nombreBien)
            Map<String, List<ActivoFijo>> porBien = new HashMap<>();
            for (ActivoFijo a : listaCat) {
                CatalogoBien cb = a.getCatalogoBien();
                String cod = (cb != null && cb.getCodigoClasificador() != null) ? cb.getCodigoClasificador().trim()
                        : "S/C";
                String nom = (cb != null && cb.getNombreBien() != null) ? cb.getNombreBien().trim()
                        : "Bien sin clasificar";
                String key = cod + "||" + nom;
                porBien.computeIfAbsent(key, k -> new ArrayList<>()).add(a);
            }

            List<bo.gob.lapaz.geopatedu.inventario.dto.DetalleBienResumenDTO> detalles = porBien.entrySet().stream()
                    .map(e -> {
                        String[] parts = e.getKey().split("\\|\\|", 2);
                        List<ActivoFijo> bienes = e.getValue();
                        int opBien = (int) bienes.stream().filter(this::esActivoOperativoSig).count();
                        return bo.gob.lapaz.geopatedu.inventario.dto.DetalleBienResumenDTO.builder()
                                .codigoClasificador(parts[0])
                                .nombreBien(parts.length > 1 ? parts[1] : "Bien sin clasificar")
                                .cantidad(bienes.size())
                                .operativos(opBien)
                                .fueraDeUso(bienes.size() - opBien)
                                .build();
                    })
                    .sorted((b1, b2) -> {
                        int cmp = Integer.compare(b2.getCantidad(), b1.getCantidad());
                        return cmp != 0 ? cmp : b1.getNombreBien().compareToIgnoreCase(b2.getNombreBien());
                    })
                    .toList();

            resultado.add(bo.gob.lapaz.geopatedu.inventario.dto.ConteoCategoriaSigDTO.builder()
                    .idCategoria(catId)
                    .nombreCategoria(resolverNombreCategoria(catId, mapaCategorias))
                    .totalActivos(listaCat.size())
                    .operativos(opCat)
                    .fueraDeUso(fueraCat)
                    .detalleBienes(detalles)
                    .build());
        }

        resultado.sort((c1, c2) -> {
            int cmp = Integer.compare(c2.getTotalActivos(), c1.getTotalActivos());
            return cmp != 0 ? cmp : Integer.compare(c1.getIdCategoria(), c2.getIdCategoria());
        });
        return resultado;
    }

    @Override
    @Transactional
    public ActivoFijoDTO gestionarActivoEnAula(Integer idActivo, GestionAulaDTO dto) {
        log.info("Gestionando activo en aula ID: {} por usuario ID: {}", idActivo, dto.getIdUsuario());

        ActivoFijo activo = activoFijoRepository.findById(idActivo)
                .orElseThrow(() -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + idActivo));

        if (esActivoDadoDeBaja(activo)) {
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
            if (usuarioEjecutor != null) {
                if (Boolean.TRUE.equals(usuarioEjecutor.getMarcaBaja())) {
                    throw new SecurityException("Acceso denegado: Su cuenta se encuentra inactiva.");
                }
                Integer rolEjecutor = usuarioEjecutor.getRol();
                if (rolEjecutor != null && rolEjecutor == 5) {
                    throw new SecurityException(
                            "Acceso denegado: La Secretaría no está autorizada para reubicar activos entre aulas; debe ejecutarlo un Director Titular de esta infraestructura o el Administrador UBM.");
                }
                if (rolEjecutor == null || (rolEjecutor != 1 && rolEjecutor != 4)) {
                    throw new SecurityException(
                            "Acceso denegado: Su rol no está autorizado para reubicar activos entre aulas.");
                }
            }

            Integer idSieOrigen = (ambienteAnterior != null && ambienteAnterior.getSieInfraestructura() != null)
                    ? ambienteAnterior.getSieInfraestructura().getIdSieInfraestructura()
                    : null;

            if (usuarioEjecutor != null && usuarioEjecutor.getRol() != null && usuarioEjecutor.getRol() == 4) {
                boolean autorizadoDirector = false;
                if (idSieOrigen != null) {
                    if (unidadEducativaRepository != null) {
                        Optional<UnidadEducativa> ueTitOpt = unidadEducativaRepository
                                .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(usuarioEjecutor.getIdUsuario());
                        if (ueTitOpt != null && ueTitOpt.isPresent()) {
                            UnidadEducativa ueTit = ueTitOpt.get();
                            if (ueTit.getSieInfraestructura() != null
                                    && Objects.equals(ueTit.getSieInfraestructura().getIdSieInfraestructura(),
                                            idSieOrigen)) {
                                autorizadoDirector = true;
                            }
                        }
                    }
                    if (!autorizadoDirector
                            && usuarioEjecutor.getUnidadEducativa() != null
                            && !Boolean.TRUE.equals(usuarioEjecutor.getUnidadEducativa().getMarcaBaja())
                            && usuarioEjecutor.getUnidadEducativa().getSieInfraestructura() != null
                            && Objects.equals(
                                    usuarioEjecutor.getUnidadEducativa().getSieInfraestructura()
                                            .getIdSieInfraestructura(),
                                    idSieOrigen)) {
                        Integer titularUe = usuarioEjecutor.getUnidadEducativa().getUsuarioDirectorTitularActual();
                        boolean enRelevoSalienteUe = relevoCustodiaRepository != null
                                && usuarioEjecutor.getUnidadEducativa().getIdUe() != null
                                && relevoCustodiaRepository
                                        .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                usuarioEjecutor.getUnidadEducativa().getIdUe(),
                                                usuarioEjecutor.getIdUsuario(),
                                                List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"));
                        if (!enRelevoSalienteUe
                                && (titularUe == null || Objects.equals(titularUe, usuarioEjecutor.getIdUsuario()))) {
                            autorizadoDirector = true;
                        }
                    }
                } else if (Objects.equals(activo.getUsuarioCustodio(), usuarioEjecutor.getIdUsuario())) {
                    autorizadoDirector = true;
                }
                if (!autorizadoDirector) {
                    throw new SecurityException(
                            "Acceso denegado: Solo el Administrador UBM o un Director Titular activo de esta infraestructura puede reubicar activos entre aulas.");
                }
            }

            ambienteNuevo = ambienteRepository.findById(dto.getIdAmbiente())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ambiente destino no encontrado con ID: " + dto.getIdAmbiente()));
            if (Boolean.TRUE.equals(ambienteNuevo.getMarcaBaja())) {
                throw new IllegalArgumentException("El ambiente destino se encuentra dado de baja o inactivo.");
            }

            Integer idSieDestino = ambienteNuevo.getSieInfraestructura() != null
                    ? ambienteNuevo.getSieInfraestructura().getIdSieInfraestructura()
                    : null;
            if (idSieOrigen != null && idSieDestino != null && !Objects.equals(idSieOrigen, idSieDestino)) {
                throw new IllegalArgumentException(
                        "No se puede reubicar el activo a un ambiente de otra infraestructura educativa (SIE). Use Transferencia entre U.E.");
            }

            if (ambienteNuevo.getTipoUso() != null && ambienteNuevo.getTipoUso() == 1) {
                if (ambienteNuevo.getUnidadEducativa() == null
                        || ambienteNuevo.getUnidadEducativa().getIdUe() == null) {
                    throw new IllegalArgumentException(
                            "El ambiente exclusivo destino no tiene una Unidad Educativa asignada.");
                }
                if (usuarioEjecutor != null && usuarioEjecutor.getRol() != null && usuarioEjecutor.getRol() == 4) {
                    Integer idUeDirector = usuarioEjecutor.getUnidadEducativa() != null
                            ? usuarioEjecutor.getUnidadEducativa().getIdUe()
                            : null;
                    if (idUeDirector == null && unidadEducativaRepository != null) {
                        idUeDirector = unidadEducativaRepository
                                .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(usuarioEjecutor.getIdUsuario())
                                .map(UnidadEducativa::getIdUe).orElse(null);
                    }
                    if (idUeDirector != null
                            && !Objects.equals(ambienteNuevo.getUnidadEducativa().getIdUe(), idUeDirector)) {
                        throw new SecurityException(
                                "Operación no autorizada: No puede reubicar activos a un ambiente exclusivo de otra Unidad Educativa.");
                    }
                }
            }

            TrasladoActivoValidator.validarTrasladoActivo(activo, ambienteNuevo);
            activo.setAmbiente(ambienteNuevo);
            huboCambioAmbiente = true;

            // Conservar fielmente el custodio patrimonial del activo al reubicarlo dentro
            // del mismo edificio;
            // solo resolver por ambiente cuando el activo no tiene custodio asignado.
            if (activo.getUsuarioCustodio() == null && resolutorCustodioService != null) {
                nuevoCustodio = resolutorCustodioService.resolverCustodioPorAmbiente(ambienteNuevo, null);
                activo.setUsuarioCustodio(nuevoCustodio);
            } else {
                nuevoCustodio = activo.getUsuarioCustodio();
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

            String nombreOrigen = ambienteAnterior != null && ambienteAnterior.getNombreAmbiente() != null
                    ? ambienteAnterior.getNombreAmbiente()
                    : "Ambiente anterior";
            String nombreDestino = ambienteNuevo != null && ambienteNuevo.getNombreAmbiente() != null
                    ? ambienteNuevo.getNombreAmbiente()
                    : "nuevo ambiente";
            String obsUsuario = dto.getObservacion() != null ? dto.getObservacion().trim() : "";
            String obs;
            if (huboCambioAmbiente) {
                String baseTraslado = "Traslado interno: [" + nombreOrigen + "] -> [" + nombreDestino + "]";
                obs = obsUsuario.isEmpty() ? baseTraslado : baseTraslado + " | " + obsUsuario;
            } else {
                obs = !obsUsuario.isEmpty()
                        ? obsUsuario
                        : "Ajuste de estado físico a " + formatearNombreEstadoFisico(guardado.getEstadoFisico());
            }
            mov.setObservaciones(obs);

            historialMovimientoRepository.save(mov);

            if (huboCambioAmbiente && bitacoraAuditoriaService != null) {
                try {
                    bitacoraAuditoriaService
                            .registrarEvento(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.builder()
                                    .idUsuario(usuarioMod)
                                    .accion("TRASLADO_AMBIENTE")
                                    .accionRealizada("TRASLADO_AMBIENTE_" + guardado.getCodigoPatrimonial())
                                    .tablaAfectada("activo_fijo")
                                    .idRegistroAfectado(guardado.getIdActivo())
                                    .codigoUuidRespaldo(mov.getCodigoVerificacionUuid())
                                    .detalleCambio(obs)
                                    .build());
                } catch (Exception e) {
                    log.warn("Aviso al registrar bitácora de traslado interno: {}", e.getMessage());
                }
            }

            // Notificar a los demás Directores Titulares activos de la misma
            // infraestructura educativa
            if (huboCambioAmbiente && notificacionService != null && unidadEducativaRepository != null) {
                try {
                    Integer idSie = (ambienteNuevo != null && ambienteNuevo.getSieInfraestructura() != null)
                            ? ambienteNuevo.getSieInfraestructura().getIdSieInfraestructura()
                            : (ambienteAnterior != null && ambienteAnterior.getSieInfraestructura() != null
                                    ? ambienteAnterior.getSieInfraestructura().getIdSieInfraestructura()
                                    : null);
                    if (idSie != null) {
                        String nombreEjecutor = usuarioEjecutor != null
                                ? (((usuarioEjecutor.getNombres() != null ? usuarioEjecutor.getNombres() : "") + " "
                                        + (usuarioEjecutor.getApellidos() != null ? usuarioEjecutor.getApellidos()
                                                : ""))
                                        .trim())
                                : "Operador";
                        if (nombreEjecutor.isEmpty()) {
                            nombreEjecutor = "Operador";
                        }
                        List<UnidadEducativa> ues = unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
                        java.util.Set<Integer> notificados = new java.util.HashSet<>();
                        if (ues != null) {
                            for (UnidadEducativa ueItem : ues) {
                                if (ueItem == null || Boolean.TRUE.equals(ueItem.getMarcaBaja())) {
                                    continue;
                                }
                                Integer idTitular = ueItem.getUsuarioDirectorTitularActual();
                                if (idTitular != null && !Objects.equals(idTitular, usuarioMod)
                                        && notificados.add(idTitular)) {
                                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                            .usuarioDestino(idTitular)
                                            .rolDestino(4)
                                            .tipoNotificacion(2)
                                            .tituloAlerta("Movimiento interno entre aulas")
                                            .mensajeAlerta("El bien " + guardado.getCodigoPatrimonial()
                                                    + " fue trasladado de '" + nombreOrigen + "' a '" + nombreDestino
                                                    + "' por " + nombreEjecutor + ". " + obs)
                                            .build());
                                }
                                if (usuarioRepository != null && ueItem.getIdUe() != null) {
                                    List<Usuario> directores = usuarioRepository
                                            .findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ueItem.getIdUe());
                                    if (directores != null) {
                                        for (Usuario dir : directores) {
                                            if (dir != null && dir.getIdUsuario() != null
                                                    && !Objects.equals(dir.getIdUsuario(), usuarioMod)
                                                    && notificados.add(dir.getIdUsuario())) {
                                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                        .usuarioDestino(dir.getIdUsuario())
                                                        .rolDestino(4)
                                                        .tipoNotificacion(2)
                                                        .tituloAlerta("Movimiento interno entre aulas")
                                                        .mensajeAlerta("El bien " + guardado.getCodigoPatrimonial()
                                                                + " fue trasladado de '" + nombreOrigen + "' a '"
                                                                + nombreDestino + "' por " + nombreEjecutor + ". "
                                                                + obs)
                                                        .build());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    log.warn("Aviso al notificar directores de la infraestructura por traslado interno: {}",
                            e.getMessage());
                }
            } else if (!huboCambioAmbiente && ambienteNuevo != null && ambienteNuevo.getTipoUso() != null
                    && ambienteNuevo.getTipoUso() == 2 && notificacionService != null) {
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
        String nombreUeCustodio = null;
        String detalleCustodiaCompartida = null;
        String nombreUeCalculado = ue != null ? ue.getNombreColegio() : null;
        boolean dadoDeBaja = esActivoDadoDeBaja(activo);

        if (dadoDeBaja) {
            // Activo desincorporado definitivamente: desvincular visual y nominalmente de
            // cualquier Director custodio
            // conservando únicamente la trazabilidad histórica del ambiente y unidad
            // educativa / edificio.
            nombreCustodio = "Sin custodio (Dado de Baja)";
            ciCustodio = null;
            cargoCustodio = "Bien Desincorporado (UBM)";
            detalleCustodiaCompartida = null;
            if (esCompartido && infra != null && unidadEducativaRepository != null) {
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
        } else {
            // 1. Resolver custodio legal desde el usuario registrado en activo
            if (usuarioRepository != null && activo.getUsuarioCustodio() != null) {
                Usuario uCust = usuarioRepository.findById(activo.getUsuarioCustodio()).orElse(null);
                if (uCust != null) {
                    nombreCustodio = ((uCust.getNombres() != null ? uCust.getNombres() : "") + " "
                            + (uCust.getApellidos() != null ? uCust.getApellidos() : "")).trim();
                    ciCustodio = uCust.getCarnetIdentidad();
                    if (uCust.getUnidadEducativa() != null && uCust.getUnidadEducativa().getNombreColegio() != null) {
                        nombreUeCustodio = uCust.getUnidadEducativa().getNombreColegio();
                    } else if (unidadEducativaRepository != null && uCust.getIdUsuario() != null) {
                        nombreUeCustodio = unidadEducativaRepository
                                .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(uCust.getIdUsuario())
                                .map(UnidadEducativa::getNombreColegio)
                                .orElse(null);
                    }
                    int rolCust = uCust.getRol() != null ? uCust.getRol() : 0;
                    cargoCustodio = switch (rolCust) {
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

                // Priorizar SIEMPRE el usuario_custodio real del activo cuando existe;
                // usar ueResponsable o co-responsabilidad del edificio únicamente como fallback
                // si usuario_custodio == null.
                if (activo.getUsuarioCustodio() != null && nombreCustodio != null && !nombreCustodio.isBlank()) {
                    List<String> metadatos = new ArrayList<>();
                    if (nombreUeCustodio != null && !nombreUeCustodio.isBlank()) {
                        metadatos.add(nombreUeCustodio);
                    }
                    if (ciCustodio != null && !ciCustodio.isBlank()) {
                        metadatos.add("CI: " + ciCustodio);
                    }
                    detalleCustodiaCompartida = metadatos.isEmpty()
                            ? "Custodio titular: " + nombreCustodio
                            : "Custodio titular: " + nombreCustodio + " (" + String.join(" • ", metadatos) + ")";
                } else if (infra.getUeResponsable() != null) {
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
                                        nom + " (" + uComp.getNombreColegio() + ", CI: " + d.getCarnetIdentidad()
                                                + ")");
                            }
                        }
                        if (!coDirectores.isEmpty()) {
                            detalleCustodiaCompartida = "Directores Co-responsables: "
                                    + String.join(" • ", coDirectores);
                            if (nombreCustodio == null) {
                                nombreCustodio = "Custodia Compartida Multiturno";
                                cargoCustodio = "Dirección Colegiada";
                            }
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

    @Override
    @Transactional(readOnly = true)
    public List<CustodioReporteDTO> listarCustodiosParaReporte(Integer idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null) {
            throw new SecurityException("Debe identificarse un usuario UBM o DME activo para listar custodios.");
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante).orElse(null);
        if (solicitante == null || Boolean.TRUE.equals(solicitante.getMarcaBaja())
                || (!Integer.valueOf(1).equals(solicitante.getRol())
                        && !Integer.valueOf(3).equals(solicitante.getRol()))) {
            throw new SecurityException(
                    "Acceso denegado: solo UBM (Rol 1) y DME (Rol 3) pueden listar custodios para reporte.");
        }

        Map<Integer, Long> conteoPorCustodio = new HashMap<>();
        List<Object[]> conteos = activoFijoRepository.contarActivosVigentesAgrupadosPorCustodio();
        if (conteos != null) {
            for (Object[] fila : conteos) {
                if (fila != null && fila.length >= 2 && fila[0] instanceof Number idNum
                        && fila[1] instanceof Number cntNum) {
                    conteoPorCustodio.put(idNum.intValue(), cntNum.longValue());
                }
            }
        }

        Map<Integer, Usuario> usuariosElegibles = new java.util.LinkedHashMap<>();
        List<Usuario> directoresActivos = usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(4);
        if (directoresActivos != null) {
            for (Usuario u : directoresActivos) {
                if (u != null && u.getIdUsuario() != null) {
                    usuariosElegibles.put(u.getIdUsuario(), u);
                }
            }
        }

        List<Integer> idsFaltantes = conteoPorCustodio.keySet().stream()
                .filter(id -> !usuariosElegibles.containsKey(id))
                .toList();
        if (!idsFaltantes.isEmpty()) {
            for (Usuario u : usuarioRepository.findAllById(idsFaltantes)) {
                if (u != null && u.getIdUsuario() != null) {
                    usuariosElegibles.put(u.getIdUsuario(), u);
                }
            }
        }

        Map<Integer, UnidadEducativa> uePorDirector = new HashMap<>();
        List<UnidadEducativa> todasUes = unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc();
        if (todasUes != null) {
            for (UnidadEducativa ue : todasUes) {
                if (ue.getUsuarioDirectorTitularActual() != null) {
                    uePorDirector.putIfAbsent(ue.getUsuarioDirectorTitularActual(), ue);
                }
            }
        }

        return usuariosElegibles.values().stream()
                .map(u -> {
                    UnidadEducativa ue = uePorDirector.getOrDefault(u.getIdUsuario(), u.getUnidadEducativa());
                    return CustodioReporteDTO.builder()
                            .idUsuario(u.getIdUsuario())
                            .carnetIdentidad(u.getCarnetIdentidad())
                            .nombres(u.getNombres())
                            .apellidos(u.getApellidos())
                            .rol(u.getRol())
                            .nombreColegio(ue != null ? ue.getNombreColegio() : "Sin U.E. asignada")
                            .codigoSieAcademico(ue != null ? ue.getCodigoSieAcademico() : null)
                            .totalActivosCustodia(conteoPorCustodio.getOrDefault(u.getIdUsuario(), 0L))
                            .build();
                })
                .sorted((a, b) -> {
                    String apA = a.getApellidos() != null ? a.getApellidos() : "";
                    String apB = b.getApellidos() != null ? b.getApellidos() : "";
                    int cmp = apA.compareToIgnoreCase(apB);
                    if (cmp != 0)
                        return cmp;
                    String nomA = a.getNombres() != null ? a.getNombres() : "";
                    String nomB = b.getNombres() != null ? b.getNombres() : "";
                    return nomA.compareToIgnoreCase(nomB);
                })
                .toList();
    }

    @Override
    @Transactional
    public byte[] generarPdfReporteAsignacionesFuncionario(Integer idUsuarioCustodio, Integer idUsuarioSolicitante) {
        if (idUsuarioCustodio == null) {
            throw new IllegalArgumentException("El ID del funcionario custodio es obligatorio.");
        }
        if (idUsuarioSolicitante == null) {
            throw new SecurityException("Debe identificarse un usuario activo para emitir el reporte oficial.");
        }

        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante).orElse(null);
        if (solicitante == null || Boolean.TRUE.equals(solicitante.getMarcaBaja())) {
            throw new SecurityException("El usuario solicitante no existe o se encuentra inactivo.");
        }

        Integer rolSol = solicitante.getRol();
        if (Integer.valueOf(1).equals(rolSol) || Integer.valueOf(3).equals(rolSol)) {
            // UBM y DME pueden consultar cualquier funcionario custodio
        } else if (Integer.valueOf(4).equals(rolSol)) {
            if (!Objects.equals(idUsuarioSolicitante, idUsuarioCustodio)) {
                throw new SecurityException(
                        "Acceso denegado: un Director solo puede descargar el reporte consolidado de sus propias asignaciones.");
            }
        } else if (Integer.valueOf(5).equals(rolSol) || Integer.valueOf(6).equals(rolSol)) {
            UnidadEducativa ueSol = solicitante.getUnidadEducativa();
            if (ueSol == null || ueSol.getIdUe() == null) {
                throw new SecurityException("Acceso denegado: su cuenta no tiene una Unidad Educativa vinculada.");
            }
            UnidadEducativa ueFresca = unidadEducativaRepository.findById(ueSol.getIdUe()).orElse(ueSol);
            Integer idDirTitular = ueFresca.getUsuarioDirectorTitularActual();
            if (idDirTitular == null || !Objects.equals(idDirTitular, idUsuarioCustodio)) {
                throw new SecurityException(
                        "Acceso denegado: el personal de apoyo solo puede descargar el reporte del Director Titular de su propia Unidad Educativa.");
            }
        } else {
            throw new SecurityException("Acceso denegado para emitir el reporte de asignaciones por funcionario.");
        }

        Usuario custodio = usuarioRepository.findById(idUsuarioCustodio)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Funcionario custodio no encontrado con ID: " + idUsuarioCustodio));

        UnidadEducativa ue = unidadEducativaRepository
                .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(idUsuarioCustodio)
                .orElse(custodio.getUnidadEducativa());

        List<ActivoFijo> activos = activoFijoRepository.findActivosVigentesPorCustodioConDetalle(idUsuarioCustodio);
        if (activos == null || activos.isEmpty()) {
            List<ActivoFijo> fallback = activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(idUsuarioCustodio);
            activos = fallback != null ? fallback : Collections.emptyList();
        }
        activos = activos.stream().filter(a -> !esActivoDadoDeBaja(a)).toList();

        // Resolver subalcaldía / macrodistrito desde la UE del funcionario o del primer
        // activo
        String nombreSubalcaldia = resolverSubalcaldiaDesdeUe(ue);
        if ((nombreSubalcaldia == null || nombreSubalcaldia.isBlank()) && !activos.isEmpty()) {
            for (ActivoFijo a : activos) {
                if (a.getAmbiente() != null && a.getAmbiente().getSieInfraestructura() != null
                        && a.getAmbiente().getSieInfraestructura().getDistritoMunicipal() != null
                        && a.getAmbiente().getSieInfraestructura().getDistritoMunicipal().getSubalcaldia() != null) {
                    nombreSubalcaldia = a.getAmbiente().getSieInfraestructura().getDistritoMunicipal()
                            .getSubalcaldia().getNombreSubalcaldia();
                    break;
                }
            }
        }
        if (nombreSubalcaldia == null || nombreSubalcaldia.isBlank()) {
            nombreSubalcaldia = "Municipio de La Paz";
        }
        String nombreColegio = ue != null && ue.getNombreColegio() != null
                ? ue.getNombreColegio()
                : "Sin Unidad Educativa Titular";
        String codigoSie = ue != null && ue.getCodigoSieAcademico() != null
                ? ue.getCodigoSieAcademico()
                : "N/A";

        // Consultas batch (0 N+1) para códigos antiguos e historial de asignación
        Map<Integer, ActivoHistorico> historicoPorActivo = new HashMap<>();
        Map<Integer, String> codigoAnteriorPorHistorico = new HashMap<>();
        Map<Integer, HistorialMovimiento> ultimoMovPorActivo = new HashMap<>();

        if (!activos.isEmpty()) {
            List<Integer> idsActivos = activos.stream()
                    .map(ActivoFijo::getIdActivo)
                    .filter(Objects::nonNull)
                    .toList();

            if (!idsActivos.isEmpty() && activoHistoricoRepository != null) {
                List<ActivoHistorico> enlaces = activoHistoricoRepository
                        .findByActivoFijo_IdActivoInConDetalle(idsActivos);
                if (enlaces != null && !enlaces.isEmpty()) {
                    List<Integer> idsHist = new ArrayList<>();
                    for (ActivoHistorico ah : enlaces) {
                        if (ah.getActivoFijo() != null && ah.getActivoFijo().getIdActivo() != null) {
                            historicoPorActivo.putIfAbsent(ah.getActivoFijo().getIdActivo(), ah);
                        }
                        if (ah.getRegistroHistoricoActivo() != null
                                && ah.getRegistroHistoricoActivo().getIdHistoricoActivo() != null) {
                            idsHist.add(ah.getRegistroHistoricoActivo().getIdHistoricoActivo());
                        }
                    }
                    if (!idsHist.isEmpty() && codigoAntiguoActivoRepository != null) {
                        List<CodigoAntiguoActivo> cods = codigoAntiguoActivoRepository
                                .findByRegistroHistoricoActivo_IdHistoricoActivoIn(idsHist);
                        if (cods != null) {
                            for (CodigoAntiguoActivo c : cods) {
                                if (c.getRegistroHistoricoActivo() == null || c.getValorCodigo() == null
                                        || c.getValorCodigo().isBlank()) {
                                    continue;
                                }
                                if ("SIN_CODIGO".equalsIgnoreCase(c.getValorCodigo().trim())) {
                                    continue;
                                }
                                Integer idH = c.getRegistroHistoricoActivo().getIdHistoricoActivo();
                                codigoAnteriorPorHistorico.merge(idH, c.getValorCodigo().trim(),
                                        (prev, cur) -> prev + " / " + cur);
                            }
                        }
                    }
                }
            }

            if (!idsActivos.isEmpty() && historialMovimientoRepository != null) {
                List<HistorialMovimiento> movs = historialMovimientoRepository
                        .findByActivoFijo_IdActivoInAndTipoMovimientoInOrderByFechaHoraMovimientoDesc(
                                idsActivos, List.of(1, 3, 4, 5));
                if (movs != null) {
                    for (HistorialMovimiento m : movs) {
                        if (m.getActivoFijo() == null || m.getActivoFijo().getIdActivo() == null)
                            continue;
                        Integer idA = m.getActivoFijo().getIdActivo();
                        if (!ultimoMovPorActivo.containsKey(idA)
                                && m.getNroResolucionRespaldo() != null && !m.getNroResolucionRespaldo().isBlank()) {
                            ultimoMovPorActivo.put(idA, m);
                        }
                    }
                }
            }
        }

        // Agrupar activos por bloque (Formulario / Acta + Fecha Asignación)
        Map<String, ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO> mapaBloques = new java.util.LinkedHashMap<>();

        for (ActivoFijo a : activos) {
            SolicitudDotacion dot = a.getSolicitudDotacion();
            ActivoHistorico ah = historicoPorActivo.get(a.getIdActivo());
            HistorialMovimiento movRespaldo = ultimoMovPorActivo.get(a.getIdActivo());

            String formularioRespaldo;
            LocalDateTime fechaAsignacion;
            String origenEtiqueta;

            if (dot != null) {
                formularioRespaldo = (dot.getNumeroActaAsignacion() != null && !dot.getNumeroActaAsignacion().isBlank())
                        ? dot.getNumeroActaAsignacion().trim()
                        : ("ACTA-DOT-" + dot.getIdSolicitudDotacion());
                fechaAsignacion = dot.getFechaDictamen() != null ? dot.getFechaDictamen()
                        : (dot.getFechaSolicitud() != null ? dot.getFechaSolicitud() : a.getFechaCreacion());
                origenEtiqueta = "Dotación Escolar GAMLP";
            } else if (ah != null && ah.getRegistroHistoricoActivo() != null) {
                RegistroHistoricoActivo rha = ah.getRegistroHistoricoActivo();
                RegistroHistoricoCustodio rhc = rha.getRegistroHistoricoCustodio();
                formularioRespaldo = rhc != null && rhc.getIdHistoricoCustodio() != null
                        ? ("MIGRACION-LOTE-" + rhc.getIdHistoricoCustodio())
                        : ("MIGRACION-ITEM-" + rha.getIdHistoricoActivo());
                fechaAsignacion = ah.getFechaVinculacion() != null ? ah.getFechaVinculacion() : a.getFechaCreacion();
                origenEtiqueta = "Migración de Inventario Histórico";
            } else if (movRespaldo != null && movRespaldo.getNroResolucionRespaldo() != null
                    && !movRespaldo.getNroResolucionRespaldo().isBlank()) {
                formularioRespaldo = movRespaldo.getNroResolucionRespaldo().trim();
                fechaAsignacion = movRespaldo.getFechaAutorizacion() != null
                        ? movRespaldo.getFechaAutorizacion()
                        : (movRespaldo.getFechaHoraMovimiento() != null ? movRespaldo.getFechaHoraMovimiento()
                                : a.getFechaCreacion());
                origenEtiqueta = Integer.valueOf(4).equals(movRespaldo.getTipoMovimiento())
                        ? "Transferencia entre U.E."
                        : (Integer.valueOf(3).equals(movRespaldo.getTipoMovimiento()) ? "Relevo de Custodia"
                                : "Incorporación / Asignación Oficial");
            } else {
                formularioRespaldo = Integer.valueOf(2).equals(a.getOrigenAdquisicion())
                        ? "DONACION-INCORPORACION"
                        : (Integer.valueOf(3).equals(a.getOrigenAdquisicion()) ? "ADQUISICION-RECURSOS-PROPIOS"
                                : "ASIGNACION-INICIAL-GAMLP");
                fechaAsignacion = a.getFechaCreacion();
                origenEtiqueta = formatearNombreOrigen(a.getOrigenAdquisicion());
            }

            String claveFecha = fechaAsignacion != null
                    ? fechaAsignacion.toLocalDate().toString()
                    : "SIN-FECHA";
            String claveBloque = formularioRespaldo + "|" + claveFecha;

            ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO bloque = mapaBloques.computeIfAbsent(claveBloque,
                    k -> ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO.builder()
                            .formularioRespaldo(formularioRespaldo)
                            .fechaAsignacion(fechaAsignacion)
                            .origenEtiqueta(origenEtiqueta)
                            .items(new ArrayList<>())
                            .build());

            String codigoAnterior = "-";
            if (ah != null && ah.getRegistroHistoricoActivo() != null) {
                String codAnt = codigoAnteriorPorHistorico.get(ah.getRegistroHistoricoActivo().getIdHistoricoActivo());
                if (codAnt != null && !codAnt.isBlank()) {
                    codigoAnterior = codAnt;
                }
            }

            String nombreAmb = a.getAmbiente() != null && a.getAmbiente().getNombreAmbiente() != null
                    ? a.getAmbiente().getNombreAmbiente()
                    : "Sin ambiente";
            String estadoStr = formatearNombreEstadoFisico(a.getEstadoFisico());
            String descBien = a.getCatalogoBien() != null
                    ? ((a.getCatalogoBien().getNombreBien() != null ? a.getCatalogoBien().getNombreBien()
                            : "Bien Mueble")
                            + (a.getCatalogoBien().getDescripcion() != null
                                    && !a.getCatalogoBien().getDescripcion().isBlank()
                                            ? " — " + a.getCatalogoBien().getDescripcion()
                                            : ""))
                    : "Bien Mueble";

            bloque.getItems().add(ReporteAsignacionesFuncionarioDTO.ItemAsignacionDTO.builder()
                    .codigoPatrimonial(a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial() : "S/C")
                    .codigoAnterior(codigoAnterior)
                    .ambienteEstado(nombreAmb + " (" + estadoStr + ")")
                    .descripcion(descBien)
                    .actaRespaldo(formularioRespaldo)
                    .build());
        }

        List<ReporteAsignacionesFuncionarioDTO.BloqueAsignacionDTO> bloquesOrdenados = new ArrayList<>(
                mapaBloques.values());
        bloquesOrdenados.sort((b1, b2) -> {
            LocalDateTime f1 = b1.getFechaAsignacion() != null ? b1.getFechaAsignacion() : LocalDateTime.MIN;
            LocalDateTime f2 = b2.getFechaAsignacion() != null ? b2.getFechaAsignacion() : LocalDateTime.MIN;
            int cmp = f1.compareTo(f2);
            if (cmp != 0)
                return cmp;
            return String.valueOf(b1.getFormularioRespaldo())
                    .compareToIgnoreCase(String.valueOf(b2.getFormularioRespaldo()));
        });

        String nombreSolicitante = ((solicitante.getNombres() != null ? solicitante.getNombres() : "") + " "
                + (solicitante.getApellidos() != null ? solicitante.getApellidos() : "")).trim();
        String cargoTexto = Integer.valueOf(4).equals(custodio.getRol())
                ? "Director(a) de Unidad Educativa · SIE " + codigoSie
                : "Funcionario Custodio · SIE " + codigoSie;

        ReporteAsignacionesFuncionarioDTO reporte = ReporteAsignacionesFuncionarioDTO.builder()
                .idUsuario(custodio.getIdUsuario())
                .carnetIdentidad(custodio.getCarnetIdentidad() != null ? custodio.getCarnetIdentidad() : "N/D")
                .apellidos(custodio.getApellidos() != null ? custodio.getApellidos() : "")
                .nombres(custodio.getNombres() != null ? custodio.getNombres() : "")
                .cargoSie(cargoTexto)
                .subalcaldia(nombreSubalcaldia)
                .nombreColegio(nombreColegio)
                .codigoSieAcademico(codigoSie)
                .ubicacionCompleta("EDUCACIÓN / " + nombreSubalcaldia + " / " + nombreColegio)
                .elaboradoPor(nombreSolicitante.isBlank() ? "Usuario #" + idUsuarioSolicitante : nombreSolicitante)
                .fechaEmision(LocalDateTime.now())
                .totalActivos(activos.size())
                .bloques(bloquesOrdenados)
                .build();

        byte[] pdfBytes = generadorPdfService.generarPdfReporteAsignacionesFuncionario(reporte);

        if (bitacoraAuditoriaService != null) {
            try {
                String nomCustodio = ((custodio.getNombres() != null ? custodio.getNombres() : "") + " "
                        + (custodio.getApellidos() != null ? custodio.getApellidos() : "")).trim();
                bitacoraAuditoriaService.registrarEvento(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO
                        .builder()
                        .idUsuario(idUsuarioSolicitante)
                        .accion("REPORTE_ASIGNACIONES_FUNCIONARIO")
                        .accionRealizada("REPORTE_ASIGNACIONES_FUNCIONARIO")
                        .tablaAfectada("activos_fijos")
                        .idRegistroAfectado(idUsuarioCustodio)
                        .detalleCambio("Emisión de Reporte Oficial de Asignaciones por Funcionario (PDF) para "
                                + nomCustodio + " (CI: " + reporte.getCarnetIdentidad() + ", U.E.: " + nombreColegio
                                + "): " + activos.size() + " activo(s) vigente(s) en " + bloquesOrdenados.size()
                                + " bloque(s).")
                        .codigoUuidRespaldo(UUID.randomUUID().toString())
                        .build());
            } catch (Exception e) {
                log.warn("Aviso al registrar bitácora de reporte por funcionario ID {}: {}", idUsuarioCustodio,
                        e.getMessage());
            }
        }

        return pdfBytes;
    }

    private String resolverSubalcaldiaDesdeUe(UnidadEducativa ue) {
        if (ue == null || ue.getSieInfraestructura() == null)
            return null;
        DistritoMunicipal dm = ue.getSieInfraestructura().getDistritoMunicipal();
        if (dm != null && dm.getSubalcaldia() != null) {
            return dm.getSubalcaldia().getNombreSubalcaldia();
        }
        return null;
    }

    @Override
    @Transactional
    public bo.gob.lapaz.geopatedu.inventario.dto.ResultadoImpresionEtiquetasA4DTO generarPdfEtiquetasMasivasA4(
            bo.gob.lapaz.geopatedu.inventario.dto.ImpresionEtiquetasA4RequestDTO request,
            Integer idUsuarioOperador,
            String ipOrigen) {
        // 1. Validar operador autenticado (RBAC estricto: solo Rol 1 UBM o Rol 4 Director Titular activos)
        if (idUsuarioOperador == null) {
            throw new SecurityException("Acceso denegado: debe autenticarse para imprimir etiquetas patrimoniales.");
        }
        Usuario operador = usuarioRepository.findById(idUsuarioOperador).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException("Acceso denegado: el usuario operador no existe o se encuentra inactivo.");
        }
        Integer rol = operador.getRol();
        if (!Objects.equals(rol, 1) && !Objects.equals(rol, 4)) {
            throw new SecurityException(
                    "Acceso denegado: solo el Administrador UBM (Rol 1) o el Director Titular (Rol 4) pueden imprimir etiquetas A4.");
        }

        // 2. Validar parámetros de solicitud
        if (request == null || request.getIdsActivos() == null || request.getIdsActivos().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos un activo fijo vigente para imprimir etiquetas.");
        }

        java.util.LinkedHashSet<Integer> idsUnicosSet = new java.util.LinkedHashSet<>();
        for (Integer id : request.getIdsActivos()) {
            if (id != null && id > 0) {
                idsUnicosSet.add(id);
            }
        }
        if (idsUnicosSet.isEmpty()) {
            throw new IllegalArgumentException("Debe proporcionar al menos un identificador de activo válido.");
        }
        if (idsUnicosSet.size() > 1000) {
            throw new IllegalArgumentException("El lote máximo permitido por impresión es de 1.000 activos.");
        }
        List<Integer> idsUnicos = new ArrayList<>(idsUnicosSet);

        String formatoRaw = request.getFormatoGrilla() != null ? request.getFormatoGrilla().trim().toLowerCase() : "3x8";
        if (formatoRaw.isEmpty()) {
            formatoRaw = "3x8";
        }
        if (!"3x8".equals(formatoRaw) && !"2x7".equals(formatoRaw)) {
            throw new IllegalArgumentException("Formato de grilla A4 no soportado: '" + request.getFormatoGrilla()
                    + "'. Valores permitidos: '3x8' o '2x7'.");
        }

        int copias = request.getCopiasPorActivo() != null ? request.getCopiasPorActivo() : 1;
        if (copias < 1 || copias > 5) {
            throw new IllegalArgumentException("La cantidad de copias por activo debe estar entre 1 y 5.");
        }

        String motivoLimpio = request.getMotivo() != null ? request.getMotivo().trim() : "";
        if (motivoLimpio.length() > 200) {
            throw new IllegalArgumentException("El motivo de impresión no puede superar los 200 caracteres.");
        }

        // 3. Recuperar activos y verificar existencia completa
        List<ActivoFijo> encontrados = activoFijoRepository.findAllById(idsUnicos);
        Map<Integer, ActivoFijo> porId = new HashMap<>();
        if (encontrados != null) {
            for (ActivoFijo a : encontrados) {
                if (a != null && a.getIdActivo() != null) {
                    porId.put(a.getIdActivo(), a);
                }
            }
        }
        List<Integer> faltantes = new ArrayList<>();
        List<ActivoFijo> activosOrdenados = new ArrayList<>(idsUnicos.size());
        for (Integer id : idsUnicos) {
            ActivoFijo a = porId.get(id);
            if (a == null) {
                faltantes.add(id);
            } else {
                activosOrdenados.add(a);
            }
        }
        if (!faltantes.isEmpty()) {
            throw new IllegalArgumentException("No se encontraron los siguientes activos solicitados: " + faltantes);
        }

        // 4. Rechazar activos dados de baja (para Director y UBM)
        for (ActivoFijo a : activosOrdenados) {
            if (esActivoDadoDeBaja(a)) {
                throw new IllegalArgumentException("No se pueden imprimir etiquetas de activos dados de baja.");
            }
        }

        // 5. Anti-IDOR para Director (Rol 4): cada activo debe pertenecer a su U.E.
        UnidadEducativa ueDirector = null;
        if (Objects.equals(rol, 4)) {
            ueDirector = unidadEducativaRepository
                    .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(operador.getIdUsuario())
                    .orElse(operador.getUnidadEducativa());
            if (ueDirector == null || ueDirector.getIdUe() == null) {
                throw new SecurityException(
                        "Acceso denegado: el Director no cuenta con una Unidad Educativa titular asignada.");
            }
            Integer idUeDir = ueDirector.getIdUe();
            Integer idSieDir = ueDirector.getSieInfraestructura() != null
                    ? ueDirector.getSieInfraestructura().getIdSieInfraestructura()
                    : null;

            for (ActivoFijo a : activosOrdenados) {
                if (!perteneceActivoADirectorParaEtiquetas(a, idUeDir, idSieDir, operador.getIdUsuario())) {
                    throw new SecurityException(
                            "Acceso denegado: el activo " + (a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial() : "#" + a.getIdActivo())
                                    + " pertenece a otra Unidad Educativa.");
                }
            }
        }

        // 6. Preparar metadatos de trazabilidad y generar PDF A4
        String uuidLote = UUID.randomUUID().toString();
        String nombreOperador = ((operador.getNombres() != null ? operador.getNombres() : "") + " "
                + (operador.getApellidos() != null ? operador.getApellidos() : "")).trim();
        if (nombreOperador.isEmpty()) {
            nombreOperador = "Usuario #" + operador.getIdUsuario();
        }
        String nombreUeResumen = resolverResumenUeEtiquetas(ueDirector, activosOrdenados);

        byte[] pdfBytes = generadorPdfService.generarPdfEtiquetasMasivasA4(
                activosOrdenados,
                formatoRaw,
                copias,
                uuidLote,
                nombreOperador,
                nombreUeResumen);

        // 7. Registro obligatorio e inmutable en bitacora_auditoria
        int totalEtiquetas = activosOrdenados.size() * copias;
        String muestraCodigos = construirMuestraCodigosPatrimoniales(activosOrdenados);
        StringBuilder detalle = new StringBuilder();
        detalle.append("Impresión masiva A4 de etiquetas Code 128: ")
                .append(activosOrdenados.size()).append(" activo(s) único(s) × ")
                .append(copias).append(" copia(s) = ")
                .append(totalEtiquetas).append(" etiqueta(s) | Formato: ").append(formatoRaw)
                .append(" | U.E.: ").append(nombreUeResumen);
        if (!motivoLimpio.isEmpty()) {
            detalle.append(" | Motivo: ").append(motivoLimpio);
        }
        detalle.append(" | Códigos: ").append(muestraCodigos);

        String ipLimpia = (ipOrigen != null && !ipOrigen.isBlank()) ? ipOrigen.trim() : "127.0.0.1";
        if (ipLimpia.length() > 50) {
            ipLimpia = ipLimpia.substring(0, 50);
        }

        if (bitacoraAuditoriaService != null) {
            bitacoraAuditoriaService.registrarEvento(bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO.builder()
                    .idUsuario(operador.getIdUsuario())
                    .accion("IMPRESION_ETIQUETAS_A4")
                    .accionRealizada("IMPRESION_ETIQUETAS_A4")
                    .tablaAfectada("activos_fijos")
                    .idRegistroAfectado(activosOrdenados.get(0).getIdActivo())
                    .ipOrigen(ipLimpia)
                    .codigoUuidRespaldo(uuidLote)
                    .detalleCambio(detalle.toString())
                    .build());
        }

        return bo.gob.lapaz.geopatedu.inventario.dto.ResultadoImpresionEtiquetasA4DTO.builder()
                .pdfBytes(pdfBytes)
                .uuidLote(uuidLote)
                .cantidadActivosUnicos(activosOrdenados.size())
                .copiasPorActivo(copias)
                .totalEtiquetas(totalEtiquetas)
                .formatoGrilla(formatoRaw)
                .build();
    }

    private boolean perteneceActivoADirectorParaEtiquetas(
            ActivoFijo a,
            Integer idUeDirector,
            Integer idSieDirector,
            Integer idDirector) {
        Ambiente amb = a.getAmbiente();
        if (amb == null) {
            return false;
        }
        // 1. Ambiente compartido (tipoUso == 2) dentro de la infraestructura de su U.E.
        if (Integer.valueOf(2).equals(amb.getTipoUso())) {
            Integer idSieAmb = amb.getSieInfraestructura() != null
                    ? amb.getSieInfraestructura().getIdSieInfraestructura()
                    : null;
            return idSieDirector != null && Objects.equals(idSieDirector, idSieAmb);
        }
        // 2. Ambiente exclusivo asignado directamente a la U.E. del Director
        if (amb.getUnidadEducativa() != null) {
            return Objects.equals(amb.getUnidadEducativa().getIdUe(), idUeDirector);
        }
        // 3. Ambiente exclusivo huérfano (unidadEducativa null) bajo custodia directa del Director
        if (Integer.valueOf(1).equals(amb.getTipoUso()) && Objects.equals(a.getUsuarioCustodio(), idDirector)) {
            if (idSieDirector == null || amb.getSieInfraestructura() == null) {
                return true;
            }
            return Objects.equals(idSieDirector, amb.getSieInfraestructura().getIdSieInfraestructura());
        }
        return false;
    }

    private String resolverResumenUeEtiquetas(UnidadEducativa ueDirector, List<ActivoFijo> activos) {
        if (ueDirector != null && ueDirector.getNombreColegio() != null && !ueDirector.getNombreColegio().isBlank()) {
            return ueDirector.getNombreColegio().trim();
        }
        java.util.LinkedHashSet<String> ues = new java.util.LinkedHashSet<>();
        for (ActivoFijo a : activos) {
            if (a.getAmbiente() != null && a.getAmbiente().getUnidadEducativa() != null
                    && a.getAmbiente().getUnidadEducativa().getNombreColegio() != null
                    && !a.getAmbiente().getUnidadEducativa().getNombreColegio().isBlank()) {
                ues.add(a.getAmbiente().getUnidadEducativa().getNombreColegio().trim());
            } else if (a.getAmbiente() != null && a.getAmbiente().getSieInfraestructura() != null
                    && a.getAmbiente().getSieInfraestructura().getNombreEdificio() != null
                    && !a.getAmbiente().getSieInfraestructura().getNombreEdificio().isBlank()) {
                ues.add(a.getAmbiente().getSieInfraestructura().getNombreEdificio().trim());
            }
        }
        if (ues.isEmpty()) {
            return "Nivel Central GAMLP";
        }
        if (ues.size() == 1) {
            return ues.iterator().next();
        }
        return "Múltiples U.E. (" + ues.size() + ")";
    }

    private String construirMuestraCodigosPatrimoniales(List<ActivoFijo> activos) {
        int limite = Math.min(10, activos.size());
        List<String> muestra = new ArrayList<>(limite);
        for (int i = 0; i < limite; i++) {
            ActivoFijo a = activos.get(i);
            muestra.add(a.getCodigoPatrimonial() != null ? a.getCodigoPatrimonial().trim() : ("#" + a.getIdActivo()));
        }
        String joined = String.join(", ", muestra);
        if (activos.size() > 10) {
            joined += "... (+" + (activos.size() - 10) + " más)";
        }
        return joined;
    }
}
