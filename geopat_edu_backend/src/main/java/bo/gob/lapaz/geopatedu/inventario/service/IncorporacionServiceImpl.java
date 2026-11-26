package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogacionDetalleDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DetalleIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DetalleIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.DetalleActivoIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.DetalleActivoIncorporacionRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudIncorporacionRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IncorporacionServiceImpl implements IncorporacionService {

    private final SolicitudIncorporacionRepository solicitudIncorporacionRepository;
    private final DetalleActivoIncorporacionRepository detalleActivoIncorporacionRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final AmbienteRepository ambienteRepository;
    private final CatalogoBienRepository catalogoBienRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final NotificacionService notificacionService;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final UsuarioRepository usuarioRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ResolutorCustodioService resolutorCustodioService;
    private final HistorialMovimientoRepository historialMovimientoRepository;

    @Override
    @Transactional
    public SolicitudIncorporacionDTO crearSolicitudIncorporacion(SolicitudIncorporacionCreateDTO dto) {
        log.info("Creando solicitud de incorporación para UE ID: {}, origen: {}", dto.getIdUe(), dto.getOrigenIncorporacion());

        // Restricción de funciones mínimas para Director Saliente en relevo
        if (relevoCustodiaRepository != null && dto.getUsuarioDirector() != null && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                dto.getIdUe(), dto.getUsuarioDirector(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))) {
            throw new IllegalStateException("Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
        }

        // Regla HU-05: Validación de acta de respaldo
        if (dto.getDocumentoActa() == null || dto.getDocumentoActa().length == 0) {
            log.warn("Solicitud de incorporación rechazada: documentoActa nulo o vacío");
            throw new IllegalArgumentException("El documento de acta respaldatoria es obligatorio para tramitar la incorporación");
        }

        // Regla HU-05: Lista de detalles obligatoria
        if (dto.getDetalles() == null || dto.getDetalles().isEmpty()) {
            log.warn("Solicitud de incorporación rechazada: lista de detalles vacía");
            throw new IllegalArgumentException("La solicitud debe incluir al menos un bien para incorporar");
        }

        // Regla HU-05: Fotografía de evidencia física obligatoria en cada ítem
        for (DetalleIncorporacionCreateDTO det : dto.getDetalles()) {
            boolean tieneBytes = det.getFotoEvidencia() != null && det.getFotoEvidencia().length > 0;
            boolean tieneBase64 = det.getEvidenciaFoto() != null && !det.getEvidenciaFoto().isBlank();
            if (!tieneBytes && !tieneBase64) {
                log.warn("Detalle de bien '{}' rechazado: carece de fotoEvidencia", det.getNombreBien());
                throw new IllegalArgumentException("Todos los bienes a incorporar deben contar con fotografía de evidencia física");
            }
        }

        UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + dto.getIdUe()));

        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setUnidadEducativa(ue);
        solicitud.setUsuarioDirector(dto.getUsuarioDirector());
        solicitud.setOrigenIncorporacion(dto.getOrigenIncorporacion());
        solicitud.setDocumentoActa(dto.getDocumentoActa());
        solicitud.setEstadoTramite(1); // 1 = Pendiente UBM
        solicitud.setFechaRegistro(LocalDateTime.now());
        solicitud.setEstadoFisico(dto.getEstadoFisico() != null ? dto.getEstadoFisico() : 1);
        solicitud.setCostoEstimado(dto.getCostoEstimado() != null ? dto.getCostoEstimado() : java.math.BigDecimal.ZERO);
        solicitud.setEvidenciaFoto(dto.getEvidenciaFoto());
        solicitud.setObservacion(dto.getObservacion());

        SolicitudIncorporacion guardada = solicitudIncorporacionRepository.save(solicitud);
        log.info("Solicitud de incorporación registrada con ID: {}", guardada.getIdSolicitudInc());

        List<DetalleActivoIncorporacion> detallesGuardados = new ArrayList<>();
        for (DetalleIncorporacionCreateDTO detDTO : dto.getDetalles()) {
            Ambiente amb = ambienteRepository.findById(detDTO.getIdAmbiente())
                    .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + detDTO.getIdAmbiente()));

            DetalleActivoIncorporacion detalle = new DetalleActivoIncorporacion();
            detalle.setSolicitudIncorporacion(guardada);
            detalle.setAmbiente(amb);

            CatalogoBien catPre = null;
            if (detDTO.getIdCatalogo() != null) {
                catPre = catalogoBienRepository.findById(detDTO.getIdCatalogo()).orElse(null);
            }
            detalle.setCatalogoBien(catPre);
            detalle.setNombreBien(detDTO.getNombreBien().trim());
            detalle.setEstadoFisico(detDTO.getEstadoFisico() != null ? detDTO.getEstadoFisico() : 1);
            detalle.setDescripcionCaracteristicas(detDTO.getDescripcionCaracteristicas().trim());
            detalle.setCostoAdquisicion(detDTO.getCostoAdquisicion() != null ? detDTO.getCostoAdquisicion() : java.math.BigDecimal.ZERO);

            byte[] bytesFoto = detDTO.getFotoEvidencia();
            String strFoto = detDTO.getEvidenciaFoto();
            if ((bytesFoto == null || bytesFoto.length == 0) && strFoto != null && !strFoto.isBlank()) {
                try {
                    String cleanBase64 = strFoto.contains(",") ? strFoto.substring(strFoto.indexOf(",") + 1) : strFoto;
                    bytesFoto = java.util.Base64.getDecoder().decode(cleanBase64.trim());
                } catch (Exception e) {
                    bytesFoto = new byte[0];
                }
            }
            detalle.setFotoEvidencia(bytesFoto != null ? bytesFoto : new byte[0]);
            detalle.setEvidenciaFoto(strFoto != null && !strFoto.isBlank() ? strFoto : (bytesFoto != null && bytesFoto.length > 0 ? "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(bytesFoto) : null));

            detallesGuardados.add(detalleActivoIncorporacionRepository.save(detalle));
        }

        log.info("Se registraron {} bienes en el lote de la solicitud #{}", detallesGuardados.size(), guardada.getIdSolicitudInc());

        // 1. Notificación automática a Administrador UBM (rol = 1)
        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1)
                    .tipoNotificacion(1)
                    .tituloAlerta("Nueva Solicitud de Incorporación")
                    .mensajeAlerta("La U.E. '" + ue.getNombreColegio() + "' envió una solicitud de incorporación (#"
                            + guardada.getIdSolicitudInc() + ") con " + detallesGuardados.size() + " bien(es) para evaluación y codificación.")
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo enviar notificación de incorporación a UBM: {}", e.getMessage());
        }

        // 2. Si la solicitud fue registrada por Secretaría (rol = 5), notificar al Director de su U.E. (rol = 4)
        if (dto.getUsuarioDirector() != null) {
            try {
                usuarioRepository.findById(dto.getUsuarioDirector()).ifPresent(u -> {
                    if (u.getRol() != null && u.getRol() == 5) {
                        Integer idUe = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
                        Integer idDirector = null;
                        if (idUe != null) {
                            List<bo.gob.lapaz.geopatedu.seguridad.entity.Usuario> directores =
                                    usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, idUe);
                            if (!directores.isEmpty()) {
                                idDirector = directores.get(0).getIdUsuario();
                            }
                        }
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .usuarioDestino(idDirector)
                                .rolDestino(idDirector == null ? 4 : null)
                                .tipoNotificacion(1)
                                .tituloAlerta("[NUEVA ALTA REGISTRADA] Solicitud de Incorporación")
                                .mensajeAlerta("[NUEVA ALTA REGISTRADA] La Secretaría registró una solicitud de incorporación (#"
                                        + guardada.getIdSolicitudInc() + ") para su revisión y seguimiento.")
                                .build());
                    }
                });
            } catch (Exception e) {
                log.warn("No se pudo enviar notificación de alta al Director: {}", e.getMessage());
            }
        }

        return mapToDTO(guardada, detallesGuardados);
    }

    @Override
    @Transactional
    public SolicitudIncorporacionDTO evaluarSolicitudUbm(Integer idSolicitudInc, EvaluacionIncorporacionDTO dto) {
        log.info("Evaluando solicitud de incorporación ID: {} por funcionario UBM ID: {}, aprobado: {}",
                idSolicitudInc, dto.getUsuarioEvaluadorUbm(), dto.isAprobado());

        SolicitudIncorporacion solicitud = solicitudIncorporacionRepository.findById(idSolicitudInc)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de incorporación no encontrada con ID: " + idSolicitudInc));

        List<DetalleActivoIncorporacion> detalles = detalleActivoIncorporacionRepository
                .findBySolicitudIncorporacion_IdSolicitudInc(idSolicitudInc);

        if (!dto.isAprobado()) {
            log.info("Solicitud de incorporación #{} OBSERVADA/RECHAZADA", idSolicitudInc);
            solicitud.setEstadoTramite(3); // 3 = Observado
            solicitud.setUsuarioEvaluadorUbm(dto.getUsuarioEvaluadorUbm());
            solicitud.setObservacion(dto.getObservacion() != null ? dto.getObservacion().trim() : "Trámite observado por UBM");
            SolicitudIncorporacion actualizada = solicitudIncorporacionRepository.save(solicitud);

            // Alerta al director solicitante
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(solicitud.getUsuarioDirector())
                    .tipoNotificacion(3)
                    .tituloAlerta("Solicitud de Incorporación Observada")
                    .mensajeAlerta("Su solicitud #" + idSolicitudInc + " fue observada por UBM: " + solicitud.getObservacion())
                    .build());

            return mapToDTO(actualizada, detalles);
        }

        // Caso APROBADO: Regla HU-06
        Map<Integer, CatalogacionDetalleDTO> catalogacionesMap = dto.getCatalogaciones() != null
                ? dto.getCatalogaciones().stream()
                .filter(c -> c.getIdDetalleInc() != null && c.getIdCatalogo() != null)
                .collect(Collectors.toMap(CatalogacionDetalleDTO::getIdDetalleInc, c -> c, (a, b) -> b))
                : Collections.emptyMap();

        for (DetalleActivoIncorporacion det : detalles) {
            CatalogacionDetalleDTO cDet = catalogacionesMap.get(det.getIdDetalleInc());
            if (cDet == null || cDet.getIdCatalogo() == null) {
                log.warn("Detalle ID {} no tiene catálogo asignado en la evaluación", det.getIdDetalleInc());
                throw new IllegalArgumentException("Todos los bienes del lote deben tener un catálogo válido asignado para ser aprobados");
            }

            Integer idCatalogo = cDet.getIdCatalogo();
            CatalogoBien cat = catalogoBienRepository.findById(idCatalogo)
                    .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));

            det.setCatalogoBien(cat);
            detalleActivoIncorporacionRepository.save(det);

            // Generar o asignar ActivoFijo oficial con código estrictamente numérico de 15 dígitos (Code 128)
            String codigoPat;
            if (cDet.getCodigoPatrimonial() != null && !cDet.getCodigoPatrimonial().isBlank() && !cDet.getCodigoPatrimonial().startsWith("PAT-")) {
                codigoPat = cDet.getCodigoPatrimonial().trim();
            } else {
                codigoPat = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator.generarCodigo15Digitos(det.getIdDetalleInc());
            }
            log.info("Creando Activo Fijo oficial con código patrimonial de 15 dígitos: {}", codigoPat);

            ActivoFijo nuevoActivo = new ActivoFijo();
            nuevoActivo.setCodigoPatrimonial(codigoPat);
            nuevoActivo.setOrigenAdquisicion(solicitud.getOrigenIncorporacion());
            Integer estFisico = det.getEstadoFisico() != null ? det.getEstadoFisico() : (solicitud.getEstadoFisico() != null ? solicitud.getEstadoFisico() : 1);
            nuevoActivo.setEstadoFisico(estFisico);
            nuevoActivo.setEsOperativo(estFisico == null || estFisico != 4);
            Integer custodioAsignado = resolutorCustodioService != null
                    ? resolutorCustodioService.resolverCustodioPorAmbiente(det.getAmbiente(), solicitud.getUsuarioDirector())
                    : solicitud.getUsuarioDirector();
            nuevoActivo.setUsuarioCustodio(custodioAsignado);
            nuevoActivo.setEstadoLegal(1); // 1 = Consolidado GAMLP
            nuevoActivo.setAmbiente(det.getAmbiente());
            nuevoActivo.setCatalogoBien(cat);
            nuevoActivo.setUsuarioCreacion(dto.getUsuarioEvaluadorUbm());
            nuevoActivo.setFechaCreacion(LocalDateTime.now());
            nuevoActivo.setMarcaBaja(false);

            String fotoActivo = det.getEvidenciaFoto();
            if ((fotoActivo == null || fotoActivo.isBlank()) && det.getFotoEvidencia() != null && det.getFotoEvidencia().length > 0) {
                fotoActivo = "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(det.getFotoEvidencia());
            } else if (fotoActivo == null || fotoActivo.isBlank()) {
                fotoActivo = solicitud.getEvidenciaFoto();
            }
            nuevoActivo.setEvidenciaFoto(fotoActivo);

            ActivoFijo activoGuardado = activoFijoRepository.save(nuevoActivo);
            if (activoGuardado == null) {
                activoGuardado = nuevoActivo;
            }

            if (historialMovimientoRepository != null) {
                LocalDateTime ahoraAsignacion = LocalDateTime.now();
                String origenDesc = describirOrigenIncorporacion(solicitud.getOrigenIncorporacion());
                HistorialMovimiento movInicial = new HistorialMovimiento();
                movInicial.setActivoFijo(activoGuardado);
                movInicial.setTipoMovimiento(1); // 1 = Asignación Inicial de Custodia
                movInicial.setEstadoMovimiento(4); // 4 = APROBADO_UBM
                movInicial.setUsuarioEmisor(solicitud.getUsuarioDirector());
                movInicial.setUsuarioReceptor(activoGuardado.getUsuarioCustodio());
                movInicial.setUsuarioAutorizador(dto.getUsuarioEvaluadorUbm());
                movInicial.setAmbienteDestino(activoGuardado.getAmbiente());
                movInicial.setFechaHoraMovimiento(ahoraAsignacion);
                movInicial.setFechaAutorizacion(ahoraAsignacion);
                movInicial.setCodigoVerificacionUuid(UUID.randomUUID().toString());
                movInicial.setEstaSellado(true);
                movInicial.setObservaciones("Asignación inicial por " + origenDesc
                        + " — Solicitud de Incorporación #" + idSolicitudInc);
                historialMovimientoRepository.save(movInicial);
            }
        }

        solicitud.setEstadoTramite(2); // 2 = Procesado
        solicitud.setUsuarioEvaluadorUbm(dto.getUsuarioEvaluadorUbm());
        solicitud.setObservacion(dto.getObservacion() != null ? dto.getObservacion().trim() : "Trámite aprobado e incorporado por UBM");
        SolicitudIncorporacion procesada = solicitudIncorporacionRepository.save(solicitud);

        // Registro en bitácora inmutable de auditoría
        String uuidRespaldo = UUID.randomUUID().toString();
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioEvaluadorUbm())
                .accionRealizada("APROBACION_INCORPORACION_SOLICITUD_" + idSolicitudInc)
                .codigoUuidRespaldo(uuidRespaldo)
                .build());

        // Alerta al director solicitante
        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .usuarioDestino(solicitud.getUsuarioDirector())
                .tipoNotificacion(3)
                .tituloAlerta("Solicitud de Incorporación Aprobada")
                .mensajeAlerta("Su solicitud #" + idSolicitudInc + " fue aprobada y los bienes han sido incorporados al padrón de activos.")
                .build());

        log.info("Solicitud #{} aprobada y procesada exitosamente", idSolicitudInc);
        return mapToDTO(procesada, detalles);
    }

    private String describirOrigenIncorporacion(Integer origenIncorporacion) {
        if (origenIncorporacion == null) return "Incorporación Patrimonial";
        return switch (origenIncorporacion) {
            case 1 -> "Compra Directa Institucional";
            case 2 -> "Donación Institucional / ONG";
            case 3 -> "Dotación Ministerio / Aporte Padres";
            default -> "Incorporación Patrimonial";
        };
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudIncorporacionDTO> listarPorEstado(Integer estadoTramite) {
        log.info("Listando solicitudes de incorporación por estado de trámite: {}", estadoTramite);
        return solicitudIncorporacionRepository.findByEstadoTramiteOrderByFechaRegistroAsc(estadoTramite)
                .stream()
                .map(s -> {
                    List<DetalleActivoIncorporacion> dets = detalleActivoIncorporacionRepository
                            .findBySolicitudIncorporacion_IdSolicitudInc(s.getIdSolicitudInc());
                    return mapToDTO(s, dets);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudIncorporacionDTO> listarPorUnidadEducativa(Integer idUe) {
        log.info("Listando solicitudes de incorporación para UE ID: {}", idUe);
        return solicitudIncorporacionRepository.findByUnidadEducativa_IdUeOrderByFechaRegistroDesc(idUe)
                .stream()
                .map(s -> {
                    List<DetalleActivoIncorporacion> dets = detalleActivoIncorporacionRepository
                            .findBySolicitudIncorporacion_IdSolicitudInc(s.getIdSolicitudInc());
                    return mapToDTO(s, dets);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudIncorporacionDTO> listarTodas() {
        log.info("Listando todas las solicitudes de incorporación");
        return solicitudIncorporacionRepository.findAllByOrderByFechaRegistroDesc()
                .stream()
                .map(s -> {
                    List<DetalleActivoIncorporacion> dets = detalleActivoIncorporacionRepository
                            .findBySolicitudIncorporacion_IdSolicitudInc(s.getIdSolicitudInc());
                    return mapToDTO(s, dets);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudIncorporacionDTO> listarPorUsuarioDirector(Integer idUsuario) {
        log.info("Listando solicitudes de incorporación para usuario director ID: {}", idUsuario);
        return solicitudIncorporacionRepository.findByUsuarioDirectorOrderByFechaRegistroDesc(idUsuario)
                .stream()
                .map(s -> {
                    List<DetalleActivoIncorporacion> dets = detalleActivoIncorporacionRepository
                            .findBySolicitudIncorporacion_IdSolicitudInc(s.getIdSolicitudInc());
                    return mapToDTO(s, dets);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerDocumentoRespaldo(Integer idSolicitudInc) {
        log.info("Descargando documento de respaldo para solicitud de incorporación ID: {}", idSolicitudInc);
        SolicitudIncorporacion s = solicitudIncorporacionRepository.findById(idSolicitudInc)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de incorporación no encontrada con ID: " + idSolicitudInc));
        if (s.getDocumentoActa() == null || s.getDocumentoActa().length == 0) {
            throw new IllegalStateException("La solicitud #" + idSolicitudInc + " no cuenta con documento de respaldo adjunto");
        }
        return s.getDocumentoActa();
    }

    public static String formatearNombreEstadoTramite(Integer est) {
        if (est == null) return "Pendiente UBM";
        return switch (est) {
            case 1 -> "Pendiente UBM";
            case 2 -> "Aprobado / Incorporado";
            case 3 -> "Observado";
            default -> "En Trámite";
        };
    }

    private SolicitudIncorporacionDTO mapToDTO(SolicitudIncorporacion s, List<DetalleActivoIncorporacion> detalles) {
        UnidadEducativa ue = s.getUnidadEducativa();

        List<DetalleIncorporacionDTO> detalleDTOs = detalles != null
                ? detalles.stream()
                .map(d -> {
                    Ambiente amb = d.getAmbiente();
                    CatalogoBien cat = d.getCatalogoBien();

                    String fotoStr = d.getEvidenciaFoto();
                    if ((fotoStr == null || fotoStr.isBlank()) && d.getFotoEvidencia() != null && d.getFotoEvidencia().length > 0) {
                        fotoStr = "data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(d.getFotoEvidencia());
                    }

                    return DetalleIncorporacionDTO.builder()
                            .idDetalleInc(d.getIdDetalleInc())
                            .idAmbiente(amb != null ? amb.getIdAmbiente() : null)
                            .nombreAmbiente(amb != null ? amb.getNombreAmbiente() : null)
                            .idCatalogo(cat != null ? cat.getIdCatalogo() : null)
                            .codigoClasificador(cat != null ? cat.getCodigoClasificador() : null)
                            .nombreBienCatalogo(cat != null ? cat.getNombreBien() : null)
                            .nombreBien(d.getNombreBien())
                            .estadoFisico(d.getEstadoFisico())
                            .nombreEstadoFisico(CatalogoActivoServiceImpl.formatearNombreEstadoFisico(d.getEstadoFisico()))
                            .descripcionCaracteristicas(d.getDescripcionCaracteristicas())
                            .costoAdquisicion(d.getCostoAdquisicion())
                            .evidenciaFoto(fotoStr)
                            .build();
                })
                .toList()
                : Collections.emptyList();

        String fotoSolicitud = s.getEvidenciaFoto();
        if ((fotoSolicitud == null || fotoSolicitud.isBlank()) && !detalleDTOs.isEmpty()) {
            fotoSolicitud = detalleDTOs.get(0).getEvidenciaFoto();
        }

        return SolicitudIncorporacionDTO.builder()
                .idSolicitudInc(s.getIdSolicitudInc())
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreColegio(ue != null ? ue.getNombreColegio() : null)
                .usuarioDirector(s.getUsuarioDirector())
                .usuarioEvaluadorUbm(s.getUsuarioEvaluadorUbm())
                .origenIncorporacion(s.getOrigenIncorporacion())
                .nombreOrigen(CatalogoActivoServiceImpl.formatearNombreOrigen(s.getOrigenIncorporacion()))
                .estadoTramite(s.getEstadoTramite())
                .nombreEstadoTramite(formatearNombreEstadoTramite(s.getEstadoTramite()))
                .observacion(s.getObservacion())
                .fechaRegistro(s.getFechaRegistro())
                .estadoFisico(s.getEstadoFisico())
                .nombreEstadoFisico(CatalogoActivoServiceImpl.formatearNombreEstadoFisico(s.getEstadoFisico()))
                .costoEstimado(s.getCostoEstimado())
                .evidenciaFoto(fotoSolicitud)
                .tieneDocumentoActa(s.getDocumentoActa() != null && s.getDocumentoActa().length > 0)
                .detalles(detalleDTOs)
                .build();
    }
}

