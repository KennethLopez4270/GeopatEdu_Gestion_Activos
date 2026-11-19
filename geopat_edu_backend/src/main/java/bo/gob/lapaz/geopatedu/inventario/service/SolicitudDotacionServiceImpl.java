package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionAprobarRegistrarDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SolicitudDotacionServiceImpl implements SolicitudDotacionService {

    private final SolicitudDotacionRepository solicitudDotacionRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final NotificacionService notificacionService;
    private final UsuarioRepository usuarioRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final CatalogoBienRepository catalogoBienRepository;
    private final AmbienteRepository ambienteRepository;
    private final GeneradorPdfService generadorPdfService;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ResolutorCustodioService resolutorCustodioService;

    @Override
    @Transactional
    public SolicitudDotacionDTO crearSolicitudDotacion(SolicitudDotacionCreateDTO dto) {
        log.info("Creando solicitud de dotación para UE ID: {}, cantidad: {}", dto.getIdUe(), dto.getCantidad());

        if (dto.getCantidad() == null || dto.getCantidad() <= 0) {
            log.warn("Cantidad de dotación inválida: {}", dto.getCantidad());
            throw new IllegalArgumentException("La cantidad de dotación solicitada debe ser mayor a cero");
        }

        // Restricción de funciones mínimas para Director Saliente en relevo
        if (relevoCustodiaRepository != null && dto.getUsuarioDirector() != null && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                dto.getIdUe(), dto.getUsuarioDirector(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))) {
            throw new IllegalStateException("Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
        }

        UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + dto.getIdUe()));

        SolicitudDotacion dotacion = new SolicitudDotacion();
        dotacion.setUnidadEducativa(ue);
        dotacion.setUsuarioDirector(dto.getUsuarioDirector() != null ? dto.getUsuarioDirector() : 1);
        dotacion.setUsuarioSolicitante(dto.getUsuarioSolicitante() != null ? dto.getUsuarioSolicitante() : (dto.getUsuarioDirector() != null ? dto.getUsuarioDirector() : 1));
        dotacion.setTipoOrigen(dto.getTipoOrigen() != null ? dto.getTipoOrigen() : 1);
        dotacion.setJustificacion(dto.getJustificacion() != null ? dto.getJustificacion() : dto.getDescripcionPedido());
        dotacion.setDescripcionPedido(dto.getDescripcionPedido().trim());
        dotacion.setCantidad(dto.getCantidad());
        dotacion.setEstadoFlujo(1); // 1 = Solicitado por Director
        dotacion.setFechaSolicitud(LocalDateTime.now());

        SolicitudDotacion guardada = solicitudDotacionRepository.save(dotacion);
        log.info("Solicitud de dotación registrada con ID: {}", guardada.getIdSolicitudDotacion());

        // Notificar a la Dirección Municipal de Educación (DME institucional)
        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(3) // DME
                    .tipoNotificacion(5) // Dotación
                    .tituloAlerta("Nueva Solicitud de Dotación")
                    .mensajeAlerta("La Unidad Educativa " + ue.getNombreColegio() + " solicita dotación de "
                            + dto.getCantidad() + " bienes (" + dotacion.getDescripcionPedido() + ").")
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al notificar DME sobre nueva solicitud de dotación: {}", e.getMessage());
        }

        return mapToDTO(guardada);
    }

    @Override
    @Transactional
    public SolicitudDotacionDTO derivarAUbm(Integer idSolicitudDotacion, Integer usuarioDirEducacion) {
        log.info("Derivando solicitud de dotación ID: {} a UBM por usuario Dir. Educación: {}",
                idSolicitudDotacion, usuarioDirEducacion);

        SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

        dotacion.setUsuarioDirEducacion(usuarioDirEducacion);
        dotacion.setEstadoFlujo(2); // 2 = Derivado a UBM

        SolicitudDotacion derivada = solicitudDotacionRepository.save(dotacion);
        log.info("Solicitud #{} derivada a UBM exitosamente", idSolicitudDotacion);

        // Notificar a la Unidad de Bienes Municipales (UBM institucional)
        try {
            String colegio = dotacion.getUnidadEducativa() != null ? dotacion.getUnidadEducativa().getNombreColegio() : "U.E.";
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1) // UBM
                    .tipoNotificacion(5) // Dotación
                    .tituloAlerta("Solicitud de Dotación Derivada por DME")
                    .mensajeAlerta("La DME ha derivado a UBM la solicitud de dotación #" + idSolicitudDotacion
                            + " (" + dotacion.getCantidad() + " bienes para " + colegio + ").")
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al notificar UBM sobre derivación de dotación: {}", e.getMessage());
        }

        return mapToDTO(derivada);
    }

    @Override
    @Transactional
    public SolicitudDotacionDTO dictaminarPorUbm(Integer idSolicitudDotacion, Integer usuarioUbm, boolean aprobado) {
        log.info("Dictaminando solicitud de dotación ID: {} por funcionario UBM ID: {}, aprobado: {}",
                idSolicitudDotacion, usuarioUbm, aprobado);

        SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

        int nuevoEstado = aprobado ? 3 : 4; // 3 = Aprobado/Atendido, 4 = Rechazado
        dotacion.setUsuarioUbm(usuarioUbm);
        dotacion.setEstadoFlujo(nuevoEstado);

        SolicitudDotacion dictaminada = solicitudDotacionRepository.save(dotacion);

        // Notificar al director solicitante
        String titulo = aprobado ? "Solicitud de Dotación Aprobada" : "Solicitud de Dotación Rechazada";
        String mensaje = aprobado
                ? "Su solicitud de dotación #" + idSolicitudDotacion + " fue aprobada y programada por UBM."
                : "Su solicitud de dotación #" + idSolicitudDotacion + " fue rechazada por UBM.";

        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .usuarioDestino(dictaminada.getUsuarioDirector())
                .tipoNotificacion(5) // 5 = Dotación
                .tituloAlerta(titulo)
                .mensajeAlerta(mensaje)
                .build());

        log.info("Solicitud #{} dictaminada con estado flujo: {}", idSolicitudDotacion, nuevoEstado);
        return mapToDTO(dictaminada);
    }

    @Override
    @Transactional
    public SolicitudDotacionDTO rechazarSolicitudDotacion(Integer idSolicitudDotacion, DotacionRechazoDTO dto) {
        log.info("Rechazando solicitud de dotación ID: {} por UBM con motivo: {}", idSolicitudDotacion, dto.getMotivoRechazo());

        SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

        if (dto.getMotivoRechazo() == null || dto.getMotivoRechazo().trim().isBlank()) {
            throw new IllegalArgumentException("El motivo u observaciones técnicas de rechazo son obligatorios");
        }

        dotacion.setUsuarioUbm(dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1);
        dotacion.setMotivoRechazo(dto.getMotivoRechazo().trim());
        dotacion.setEstadoFlujo(4); // 4 = Rechazado por UBM

        SolicitudDotacion rechazada = solicitudDotacionRepository.save(dotacion);

        // Notificar a Dirección Municipal de Educación (DME rol 3) y al Director (rol 4)
        String colegio = dotacion.getUnidadEducativa() != null ? dotacion.getUnidadEducativa().getNombreColegio() : "U.E.";
        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(3) // DME
                    .tipoNotificacion(5) // Dotación
                    .tituloAlerta("Dotación Rechazada por UBM #" + idSolicitudDotacion)
                    .mensajeAlerta("La solicitud de dotación para " + colegio + " (" + dotacion.getCantidad() + " unidades) fue rechazada por UBM. Motivo: " + dotacion.getMotivoRechazo())
                    .build());

            if (dotacion.getUsuarioDirector() != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(dotacion.getUsuarioDirector())
                        .rolDestino(4)
                        .tipoNotificacion(5)
                        .tituloAlerta("Solicitud de Dotación #" + idSolicitudDotacion + " Rechazada")
                        .mensajeAlerta("Su solicitud de dotación fue rechazada por la Unidad de Bienes Municipales. Motivo: " + dotacion.getMotivoRechazo())
                        .build());
            }
        } catch (Exception e) {
            log.warn("Aviso al notificar rechazo de dotación: {}", e.getMessage());
        }

        return mapToDTO(rechazada);
    }

    @Override
    @Transactional
    public SolicitudDotacionDTO aprobarYRegistrarDotacion(Integer idSolicitudDotacion, DotacionAprobarRegistrarDTO dto) {
        log.info("Aprobando dotación ID: {} y registrando activos dotados por funcionario UBM ID: {}",
                idSolicitudDotacion, dto.getUsuarioUbm());

        SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

        if (dto.getIdAmbienteDestino() == null) {
            throw new IllegalArgumentException("El aula o ambiente de destino es obligatorio para la asignación");
        }

        Ambiente ambienteDestino = ambienteRepository.findById(dto.getIdAmbienteDestino())
                .orElseThrow(() -> new IllegalArgumentException("Ambiente destino no encontrado con ID: " + dto.getIdAmbienteDestino()));

        CatalogoBien catalogoBien = null;
        if (dto.getIdCatalogo() != null) {
            catalogoBien = catalogoBienRepository.findById(dto.getIdCatalogo()).orElse(null);
        }
        if (catalogoBien == null) {
            List<CatalogoBien> catalogoDisponible = catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc();
            catalogoBien = !catalogoDisponible.isEmpty() ? catalogoDisponible.get(0) : null;
        }

        int cantidad = (dto.getCantidad() != null && dto.getCantidad() > 0) ? dto.getCantidad() : dotacion.getCantidad();
        dotacion.setCantidad(cantidad);

        // Director Custodio de la Unidad Educativa beneficiada
        Integer idDirectorCustodio = dotacion.getUsuarioDirector();
        if (idDirectorCustodio == null && dotacion.getUnidadEducativa() != null) {
            List<Usuario> directores = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, dotacion.getUnidadEducativa().getIdUe());
            if (!directores.isEmpty()) {
                idDirectorCustodio = directores.get(0).getIdUsuario();
            }
        }

        Integer idDirectorCustodioFinal = resolutorCustodioService != null
                ? resolutorCustodioService.resolverCustodioPorAmbiente(ambienteDestino, idDirectorCustodio)
                : idDirectorCustodio;

        List<String> codigosCreados = new ArrayList<>();
        List<ActivoFijo> nuevosActivos = new ArrayList<>();
        long baseSecuencia = activoFijoRepository.count() + 1;

        for (int i = 0; i < cantidad; i++) {
            String codigoPat = null;
            while (codigoPat == null) {
                String candidato = CodigoPatrimonialGenerator.generarCodigo15Digitos(baseSecuencia);
                if (!activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                    codigoPat = candidato;
                }
                baseSecuencia++;
            }

            ActivoFijo activo = new ActivoFijo();
            activo.setCodigoPatrimonial(codigoPat);
            activo.setCatalogoBien(catalogoBien);
            activo.setAmbiente(ambienteDestino);
            activo.setOrigenAdquisicion(3); // 3 = Dotación Municipal
            activo.setEstadoFisico(1); // 1 = Bueno
            activo.setEsOperativo(true);
            activo.setEstadoLegal(1); // 1 = Activo Vigente
            activo.setUsuarioCustodio(idDirectorCustodioFinal);
            activo.setUsuarioCreacion(dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1);
            activo.setFechaCreacion(LocalDateTime.now());
            activo.setMarcaBaja(false);

            ActivoFijo guardado = activoFijoRepository.save(activo);
            nuevosActivos.add(guardado);
            codigosCreados.add(codigoPat);
        }

        String numeroActa = "ACTA-DOT-" + LocalDateTime.now().getYear() + "-" + String.format("%04d", idSolicitudDotacion);
        dotacion.setNumeroActaAsignacion(numeroActa);
        dotacion.setCodigosGenerados(String.join(", ", codigosCreados));
        dotacion.setIdAmbienteDestino(dto.getIdAmbienteDestino());
        dotacion.setUsuarioUbm(dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1);
        dotacion.setEstadoFlujo(3); // 3 = Aceptada por UBM - Activos Registrados y Acta de Asignación Emitida

        SolicitudDotacion actualizada = solicitudDotacionRepository.save(dotacion);

        // Notificar al Director de la Unidad Educativa
        try {
            if (idDirectorCustodio != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(idDirectorCustodio)
                        .rolDestino(4)
                        .tipoNotificacion(5) // Dotación
                        .tituloAlerta("Acta de Asignación Emitida: " + numeroActa)
                        .mensajeAlerta("La UBM ha aprobado y despachado " + cantidad + " unidades de " +
                                (catalogoBien != null ? catalogoBien.getNombreBien() : "bienes") +
                                " asignados a " + ambienteDestino.getNombreAmbiente() +
                                ". Descargue el Acta oficial y confirme la recepción en su colegio.")
                        .build());
            }
        } catch (Exception e) {
            log.warn("Aviso al notificar director sobre acta de dotación: {}", e.getMessage());
        }

        log.info("Dotación #{} aprobada y registrada exitosamente con {} activos y acta {}", idSolicitudDotacion, cantidad, numeroActa);
        return mapToDTO(actualizada);
    }

    @Override
    @Transactional
    public SolicitudDotacionDTO confirmarRecepcionDirector(Integer idSolicitudDotacion, DotacionConfirmarRecepcionDTO dto) {
        log.info("Director confirmando recepción y firma de dotación ID: {}", idSolicitudDotacion);

        SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

        if (dto.getActaFirmadaBase64() == null || dto.getActaFirmadaBase64().trim().isBlank()) {
            throw new IllegalArgumentException("El documento escaneado o fotografía del acta firmada es obligatorio");
        }

        dotacion.setActaFirmadaBase64(dto.getActaFirmadaBase64().trim());
        dotacion.setFechaRecepcionDirector(LocalDateTime.now());
        if (dto.getUsuarioDirector() != null) {
            dotacion.setUsuarioDirector(dto.getUsuarioDirector());
        }
        dotacion.setEstadoFlujo(5); // 5 = Recepcionada y Firmada por el Director en la Unidad Educativa

        SolicitudDotacion confirmada = solicitudDotacionRepository.save(dotacion);

        // Notificar a UBM (rol 1) y a DME (rol 3)
        try {
            String colegio = dotacion.getUnidadEducativa() != null ? dotacion.getUnidadEducativa().getNombreColegio() : "U.E.";
            String nroActa = dotacion.getNumeroActaAsignacion() != null ? dotacion.getNumeroActaAsignacion() : ("#" + idSolicitudDotacion);

            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1) // UBM
                    .tipoNotificacion(5)
                    .tituloAlerta("Acta de Dotación Firmada y Recepcionada")
                    .mensajeAlerta("La Dirección de " + colegio + " ha subido el Acta firmada (" + nroActa + ") confirmando la recepción física de los activos dotados.")
                    .build());

            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(3) // DME
                    .tipoNotificacion(5)
                    .tituloAlerta("Dotación Concluida: " + colegio)
                    .mensajeAlerta("Se ha completado la dotación para " + colegio + ". El Director ha remitido el Acta de Asignación debidamente firmada.")
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al notificar conclusión de dotación: {}", e.getMessage());
        }

        return mapToDTO(confirmada);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarPdfActaDotacion(Integer idSolicitudDotacion) {
        log.info("Generando PDF de Acta de Asignación para dotación ID: {}", idSolicitudDotacion);
        SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

        List<ActivoFijo> activos = new ArrayList<>();
        if (dotacion.getCodigosGenerados() != null && !dotacion.getCodigosGenerados().isBlank()) {
            String[] cods = dotacion.getCodigosGenerados().split(",");
            for (String c : cods) {
                String codLimpio = c.trim();
                if (!codLimpio.isEmpty()) {
                    activoFijoRepository.findByCodigoPatrimonialAndMarcaBajaFalse(codLimpio)
                            .ifPresent(activos::add);
                }
            }
        }

        return generadorPdfService.generarPdfActaDotacion(dotacion, activos);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDotacionDTO> listarPorUnidadEducativa(Integer idUe) {
        log.info("Listando solicitudes de dotación para UE ID: {}", idUe);
        return solicitudDotacionRepository.findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(idUe)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDotacionDTO> listarPorEstado(Integer estadoFlujo) {
        log.info("Listando solicitudes de dotación por estado de flujo: {}", estadoFlujo);
        return solicitudDotacionRepository.findByEstadoFlujoOrderByFechaSolicitudAsc(estadoFlujo)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDotacionDTO> listarTodas() {
        log.info("Listando todas las solicitudes de dotación registradas");
        return solicitudDotacionRepository.findAllByOrderByFechaSolicitudDesc()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional
    public SolicitudDotacionDTO crearDotacionOficio(SolicitudDotacionCreateDTO dto) {
        log.info("Creando dotación de oficio por DME para UE ID: {}, cantidad: {}", dto.getIdUe(), dto.getCantidad());

        if (dto.getCantidad() == null || dto.getCantidad() <= 0) {
            throw new IllegalArgumentException("La cantidad de dotación de oficio debe ser mayor a cero");
        }

        UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + dto.getIdUe()));

        SolicitudDotacion dotacion = new SolicitudDotacion();
        dotacion.setUnidadEducativa(ue);
        dotacion.setTipoOrigen(2);
        dotacion.setUsuarioSolicitante(dto.getUsuarioSolicitante() != null ? dto.getUsuarioSolicitante() : (dto.getUsuarioDirector() != null ? dto.getUsuarioDirector() : 3));
        dotacion.setUsuarioDirector(null); // Dotación de oficio sin pedido inicial del director
        dotacion.setUsuarioDirEducacion(dto.getUsuarioDirector() != null ? dto.getUsuarioDirector() : 3);
        dotacion.setJustificacion(dto.getJustificacion() != null ? dto.getJustificacion() : dto.getDescripcionPedido());
        dotacion.setDescripcionPedido(dto.getDescripcionPedido() != null ? dto.getDescripcionPedido().trim() : "Dotación de Oficio por DME");
        dotacion.setCantidad(dto.getCantidad());
        dotacion.setEstadoFlujo(2); // 2 = Derivado directamente a UBM para despacho
        dotacion.setFechaSolicitud(LocalDateTime.now());

        SolicitudDotacion guardada = solicitudDotacionRepository.save(dotacion);

        // Notificar a Administrador UBM
        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .rolDestino(1) // Admin UBM institucional
                .tipoNotificacion(5) // Dotación
                .tituloAlerta("Dotación de Oficio por DME")
                .mensajeAlerta("La Dirección Municipal de Educación ha dispuesto una dotación de oficio de "
                        + dto.getCantidad() + " unidades para " + ue.getNombreColegio() + " (Solicitud #" + guardada.getIdSolicitudDotacion() + ").")
                .build());

        // Notificar nominalmente al Director de la Unidad Educativa beneficiada
        try {
            List<Usuario> directores = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ue.getIdUe());
            for (Usuario dir : directores) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(dir.getIdUsuario())
                        .rolDestino(4)
                        .tipoNotificacion(5)
                        .tituloAlerta("Dotación de Oficio Asignada por DME")
                        .mensajeAlerta("La Dirección Municipal de Educación ha dispuesto una dotación directa de "
                                + dto.getCantidad() + " unidades para su establecimiento (" + ue.getNombreColegio() + ").")
                        .build());
            }
        } catch (Exception e) {
            log.warn("Aviso al notificar director sobre dotación de oficio: {}", e.getMessage());
        }

        log.info("Dotación de oficio registrada con ID: #{} y derivada directamente a UBM", guardada.getIdSolicitudDotacion());
        return mapToDTO(guardada);
    }

    private SolicitudDotacionDTO mapToDTO(SolicitudDotacion d) {
        UnidadEducativa ue = d.getUnidadEducativa();
        String nombreAmb = null;
        if (d.getIdAmbienteDestino() != null) {
            nombreAmb = ambienteRepository.findById(d.getIdAmbienteDestino())
                    .map(Ambiente::getNombreAmbiente)
                    .orElse(null);
        }

        CatalogoBien cat = d.getCatalogoBien();
        String nombreBien = cat != null ? cat.getNombreBien() : null;
        Integer categoria = cat != null ? cat.getCategoria() : null;
        String nombreCategoria = null;
        if (categoria != null) {
            nombreCategoria = categoria == 1 ? "Mobiliario Escolar" : (categoria == 2 ? "Equipos de Computación" : "Otros Bienes");
        }

        String nombreSolicitante = null;
        if (d.getUsuarioSolicitante() != null) {
            nombreSolicitante = usuarioRepository.findById(d.getUsuarioSolicitante())
                    .map(u -> ((u.getNombres() != null ? u.getNombres() : "") + " " + (u.getApellidos() != null ? u.getApellidos() : "")).trim())
                    .orElse(null);
        }

        String nombreOrigen = d.getTipoOrigen() != null && d.getTipoOrigen() == 2 ? "De Oficio (DME)" : "Solicitud del Director";

        long cantidadEntregada = 0;
        if (d.getIdSolicitudDotacion() != null) {
            cantidadEntregada = activoFijoRepository.countBySolicitudDotacion_IdSolicitudDotacion(d.getIdSolicitudDotacion());
        }

        return SolicitudDotacionDTO.builder()
                .idSolicitudDotacion(d.getIdSolicitudDotacion())
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreColegio(ue != null ? ue.getNombreColegio() : null)
                .descripcionPedido(d.getDescripcionPedido())
                .cantidad(d.getCantidad())
                .cantidadSolicitada(d.getCantidad())
                .cantidadEntregada((int) cantidadEntregada)
                .idCatalogo(cat != null ? cat.getIdCatalogo() : null)
                .nombreBien(nombreBien)
                .categoria(categoria)
                .nombreCategoria(nombreCategoria)
                .tipoOrigen(d.getTipoOrigen() != null ? d.getTipoOrigen() : 1)
                .nombreTipoOrigen(nombreOrigen)
                .usuarioSolicitante(d.getUsuarioSolicitante())
                .nombreUsuarioSolicitante(nombreSolicitante)
                .justificacion(d.getJustificacion())
                .saldoAlSolicitar(d.getSaldoAlSolicitar())
                .fechaDerivacion(d.getFechaDerivacion())
                .fechaDictamen(d.getFechaDictamen())
                .fechaRecepcion(d.getFechaRecepcion())
                .motivoDictamen(d.getMotivoDictamen())
                .estadoFlujo(d.getEstadoFlujo())
                .fechaSolicitud(d.getFechaSolicitud())
                .usuarioDirector(d.getUsuarioDirector())
                .usuarioDirEducacion(d.getUsuarioDirEducacion())
                .usuarioUbm(d.getUsuarioUbm())
                .motivoRechazo(d.getMotivoRechazo())
                .idAmbienteDestino(d.getIdAmbienteDestino())
                .nombreAmbienteDestino(nombreAmb)
                .numeroActaAsignacion(d.getNumeroActaAsignacion())
                .codigosGenerados(d.getCodigosGenerados())
                .actaFirmadaBase64(d.getActaFirmadaBase64())
                .fechaRecepcionDirector(d.getFechaRecepcionDirector())
                .build();
    }
}

