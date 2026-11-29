package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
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
import bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class IncorporacionServiceImpl implements IncorporacionService {

    public static final long MAX_BYTES_PDF = 15L * 1024L * 1024L;
    public static final long MAX_BYTES_FOTO = 5L * 1024L * 1024L;
    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM");
    private static final java.util.regex.Pattern PATRON_CORRELATIVO_INC =
            java.util.regex.Pattern.compile("ACTA-INC-(\\d{4})-(\\d{1,5})");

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

    @Autowired(required = false)
    private GeneradorPdfService generadorPdfService;

    @Autowired(required = false)
    private DocumentoAdjuntoTramiteRepository documentoAdjuntoTramiteRepository;

    @Override
    @Transactional
    public SolicitudIncorporacionDTO crearSolicitudIncorporacion(SolicitudIncorporacionCreateDTO dto) {
        log.info("Creando solicitud de incorporación para UE ID: {}, origen: {}",
                dto != null ? dto.getIdUe() : null, dto != null ? dto.getOrigenIncorporacion() : null);

        if (dto == null || dto.getIdUe() == null) {
            throw new IllegalArgumentException("La Unidad Educativa es obligatoria para tramitar la incorporación.");
        }

        // Restricción de funciones mínimas para Director Saliente en relevo
        if (relevoCustodiaRepository != null && dto.getUsuarioDirector() != null
                && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                        dto.getIdUe(), dto.getUsuarioDirector(), ESTADOS_RELEVO_ABIERTO)) {
            throw new IllegalStateException("Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
        }

        // 1. Validación RBAC activa del solicitante (Rol 4 o 5, activo y perteneciente a la U.E.)
        Usuario solicitante = validarSolicitanteIncorporacion(dto.getUsuarioDirector(), dto.getIdUe());

        // 2. Regla HU-05: Validación de acta PDF respaldatoria (%PDF y <= 15 MB)
        validarPdfRespaldo(dto.getDocumentoActa());

        // 3. Regla HU-05: Lista de detalles obligatoria
        if (dto.getDetalles() == null || dto.getDetalles().isEmpty()) {
            log.warn("Solicitud de incorporación rechazada: lista de detalles vacía");
            throw new IllegalArgumentException("La solicitud debe incluir al menos un bien para incorporar");
        }

        // 4. Regla HU-05: Fotografía de evidencia física obligatoria y <= 5 MB en cada ítem
        List<byte[]> fotosDecodificadas = new ArrayList<>();
        for (DetalleIncorporacionCreateDTO det : dto.getDetalles()) {
            if (det.getNombreBien() == null || det.getNombreBien().isBlank()) {
                throw new IllegalArgumentException("Todos los bienes a incorporar deben indicar una denominación válida.");
            }
            byte[] bytesFoto = decodificarYValidarFoto(det);
            fotosDecodificadas.add(bytesFoto);
        }

        // 5. Validar U.E. activa, ausencia de relevo abierto en la U.E. y existencia de Director Titular activo
        UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + dto.getIdUe()));
        if (Boolean.TRUE.equals(ue.getMarcaBaja())) {
            throw new IllegalStateException("La Unidad Educativa '" + ue.getNombreColegio() + "' se encuentra inactiva.");
        }

        validarSinRelevoAbiertoUe(ue, "registrar la solicitud de incorporación");
        resolverDirectorTitularActivo(ue);

        // 6. Prevalidar todos los ambientes antes de persistir cabecera
        List<Ambiente> ambientesResueltos = new ArrayList<>();
        for (DetalleIncorporacionCreateDTO detDTO : dto.getDetalles()) {
            if (detDTO.getIdAmbiente() == null) {
                throw new IllegalArgumentException("Todos los bienes deben tener un ambiente de destino asignado.");
            }
            Ambiente amb = ambienteRepository.findById(detDTO.getIdAmbiente())
                    .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + detDTO.getIdAmbiente()));
            validarAmbienteParaUe(amb, ue);
            ambientesResueltos.add(amb);
        }

        SolicitudIncorporacion solicitud = new SolicitudIncorporacion();
        solicitud.setUnidadEducativa(ue);
        solicitud.setUsuarioDirector(solicitante.getIdUsuario());
        solicitud.setOrigenIncorporacion(dto.getOrigenIncorporacion() != null ? dto.getOrigenIncorporacion() : 2);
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
        for (int i = 0; i < dto.getDetalles().size(); i++) {
            DetalleIncorporacionCreateDTO detDTO = dto.getDetalles().get(i);
            Ambiente amb = ambientesResueltos.get(i);
            byte[] bytesFoto = fotosDecodificadas.get(i);

            DetalleActivoIncorporacion detalle = new DetalleActivoIncorporacion();
            detalle.setSolicitudIncorporacion(guardada);
            detalle.setAmbiente(amb);

            CatalogoBien catPre = null;
            if (detDTO.getIdCatalogo() != null) {
                catPre = catalogoBienRepository.findById(detDTO.getIdCatalogo())
                        .filter(c -> !Boolean.TRUE.equals(c.getMarcaBaja()))
                        .orElse(null);
            }
            detalle.setCatalogoBien(catPre);
            detalle.setNombreBien(detDTO.getNombreBien().trim());
            detalle.setEstadoFisico(detDTO.getEstadoFisico() != null ? detDTO.getEstadoFisico() : 1);
            String descCaract = detDTO.getDescripcionCaracteristicas() != null && !detDTO.getDescripcionCaracteristicas().isBlank()
                    ? detDTO.getDescripcionCaracteristicas().trim()
                    : detDTO.getNombreBien().trim();
            detalle.setDescripcionCaracteristicas(descCaract);
            detalle.setCostoAdquisicion(detDTO.getCostoAdquisicion() != null ? detDTO.getCostoAdquisicion() : java.math.BigDecimal.ZERO);

            String strFoto = detDTO.getEvidenciaFoto();
            detalle.setFotoEvidencia(bytesFoto);
            detalle.setEvidenciaFoto(strFoto != null && !strFoto.isBlank()
                    ? strFoto
                    : ("data:image/jpeg;base64," + java.util.Base64.getEncoder().encodeToString(bytesFoto)));

            detallesGuardados.add(detalleActivoIncorporacionRepository.save(detalle));
        }

        log.info("Se registraron {} bienes en el lote de la solicitud #{}", detallesGuardados.size(), guardada.getIdSolicitudInc());

        // Bitácora legible de creación
        registrarEventoBitacora(
                solicitante.getIdUsuario(),
                "CREACION_INCORPORACION",
                guardada.getIdSolicitudInc(),
                "Registro de solicitud de incorporación #" + guardada.getIdSolicitudInc()
                        + " (" + describirOrigenIncorporacion(guardada.getOrigenIncorporacion()) + ") para "
                        + formatearUeConSie(ue) + " con " + detallesGuardados.size() + " bien(es)."
        );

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

        // 2. Si la solicitud fue registrada por Secretaría (rol = 5), notificar al Director Titular de su U.E.
        if (Integer.valueOf(5).equals(solicitante.getRol())) {
            try {
                Usuario dirTitular = resolverDirectorTitularActivo(ue);
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(dirTitular.getIdUsuario())
                        .rolDestino(null)
                        .tipoNotificacion(1)
                        .tituloAlerta("[NUEVA ALTA REGISTRADA] Solicitud de Incorporación")
                        .mensajeAlerta("[NUEVA ALTA REGISTRADA] La Secretaría registró una solicitud de incorporación (#"
                                + guardada.getIdSolicitudInc() + ") para su revisión y seguimiento.")
                        .build());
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
                idSolicitudInc, dto != null ? dto.getUsuarioEvaluadorUbm() : null, dto != null && dto.isAprobado());

        if (dto == null) {
            throw new IllegalArgumentException("Los datos de evaluación son obligatorios.");
        }

        // 1. Validación RBAC activa: evaluador debe existir, estar activo y ser Rol 1 (UBM)
        Usuario evaluadorUbm = validarEvaluadorUbm(dto.getUsuarioEvaluadorUbm());

        SolicitudIncorporacion solicitud = solicitudIncorporacionRepository.findById(idSolicitudInc)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de incorporación no encontrada con ID: " + idSolicitudInc));

        // 2. Validación estricta de estado previo (anti doble aprobación o mutación post-dictamen)
        if (!Integer.valueOf(1).equals(solicitud.getEstadoTramite())) {
            throw new IllegalStateException("La solicitud de incorporación #" + idSolicitudInc
                    + " ya fue dictaminada (estado actual: " + formatearNombreEstadoTramite(solicitud.getEstadoTramite())
                    + ") y no puede volver a evaluarse.");
        }

        List<DetalleActivoIncorporacion> detalles = detalleActivoIncorporacionRepository
                .findBySolicitudIncorporacion_IdSolicitudInc(idSolicitudInc);

        UnidadEducativa ue = solicitud.getUnidadEducativa();

        if (!dto.isAprobado()) {
            String motivo = dto.getObservacion() != null ? dto.getObservacion().trim() : "";
            if (motivo.isEmpty()) {
                throw new IllegalArgumentException("El motivo u observación técnica es obligatorio para observar o rechazar la solicitud de incorporación.");
            }

            log.info("Solicitud de incorporación #{} OBSERVADA/RECHAZADA", idSolicitudInc);
            solicitud.setEstadoTramite(3); // 3 = Observado
            solicitud.setUsuarioEvaluadorUbm(evaluadorUbm.getIdUsuario());
            solicitud.setObservacion(motivo);
            SolicitudIncorporacion actualizada = solicitudIncorporacionRepository.save(solicitud);

            registrarEventoBitacora(
                    evaluadorUbm.getIdUsuario(),
                    "RECHAZO_INCORPORACION",
                    idSolicitudInc,
                    "Observación/rechazo de solicitud de incorporación #" + idSolicitudInc
                            + " (" + describirOrigenIncorporacion(solicitud.getOrigenIncorporacion()) + ") de "
                            + formatearUeConSie(ue) + " (" + detalles.size() + " bien(es)). Motivo: " + motivo
            );

            Usuario dirTitularOpt = buscarDirectorTitularActivoOpcional(ue);
            notificarSolicitanteYDirector(
                    solicitud,
                    dirTitularOpt,
                    "Solicitud de Incorporación Observada",
                    "La solicitud de incorporación #" + idSolicitudInc + " fue observada por UBM: " + motivo
            );

            return mapToDTO(actualizada, detalles);
        }

        // Caso APROBADO: Validar U.E. activa, sin relevo abierto y con Director Titular activo
        if (ue == null || Boolean.TRUE.equals(ue.getMarcaBaja())) {
            throw new IllegalStateException("La Unidad Educativa asociada a la solicitud #" + idSolicitudInc + " no existe o se encuentra inactiva.");
        }
        validarSinRelevoAbiertoUe(ue, "aprobar la solicitud de incorporación");
        Usuario directorTitular = resolverDirectorTitularActivo(ue);

        Map<Integer, CatalogacionDetalleDTO> catalogacionesMap = dto.getCatalogaciones() != null
                ? dto.getCatalogaciones().stream()
                .filter(c -> c.getIdDetalleInc() != null && c.getIdCatalogo() != null)
                .collect(Collectors.toMap(CatalogacionDetalleDTO::getIdDetalleInc, c -> c, (a, b) -> b))
                : Collections.emptyMap();

        String nroActaInc = generarCorrelativoActaIncorporacionAnual(Year.now().getValue());
        byte[] respaldoActa = solicitud.getDocumentoActa();
        boolean tieneRespaldoActa = respaldoActa != null && respaldoActa.length > 0;
        Set<String> codigosUsadosLote = new HashSet<>();
        long secuenciaBase = Math.max(1L, activoFijoRepository.count() + 1L);

        for (DetalleActivoIncorporacion det : detalles) {
            CatalogacionDetalleDTO cDet = catalogacionesMap.get(det.getIdDetalleInc());
            if (cDet == null || cDet.getIdCatalogo() == null) {
                log.warn("Detalle ID {} no tiene catálogo asignado en la evaluación", det.getIdDetalleInc());
                throw new IllegalArgumentException("Todos los bienes del lote deben tener un catálogo válido asignado para ser aprobados");
            }

            Integer idCatalogo = cDet.getIdCatalogo();
            CatalogoBien cat = catalogoBienRepository.findById(idCatalogo)
                    .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + idCatalogo));
            if (Boolean.TRUE.equals(cat.getMarcaBaja())) {
                throw new IllegalArgumentException("El clasificador '" + cat.getNombreBien()
                        + "' (ID " + idCatalogo + ") se encuentra dado de baja y no puede asignarse a nuevas incorporaciones.");
            }

            det.setCatalogoBien(cat);
            detalleActivoIncorporacionRepository.save(det);

            // Generar o validar código patrimonial Code 128 de 15 dígitos sin colisiones
            String codigoPat;
            if (cDet.getCodigoPatrimonial() != null && !cDet.getCodigoPatrimonial().isBlank()
                    && !cDet.getCodigoPatrimonial().trim().startsWith("PAT-")) {
                codigoPat = cDet.getCodigoPatrimonial().trim();
                if (!codigoPat.matches("\\d{15}")) {
                    throw new IllegalArgumentException("El código patrimonial '" + codigoPat
                            + "' debe tener exactamente 15 dígitos numéricos (Code 128).");
                }
                if (codigosUsadosLote.contains(codigoPat) || activoFijoRepository.existsByCodigoPatrimonial(codigoPat)) {
                    throw new IllegalArgumentException("El código patrimonial '" + codigoPat
                            + "' ya se encuentra registrado en el padrón o duplicado dentro del lote.");
                }
            } else {
                long seq = Math.max(secuenciaBase, det.getIdDetalleInc() != null ? det.getIdDetalleInc().longValue() : secuenciaBase);
                String candidato = CodigoPatrimonialGenerator.generarCodigo15Digitos(seq);
                while (codigosUsadosLote.contains(candidato) || activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                    seq++;
                    candidato = CodigoPatrimonialGenerator.generarCodigo15Digitos(seq);
                }
                codigoPat = candidato;
                secuenciaBase = seq + 1;
            }
            codigosUsadosLote.add(codigoPat);
            log.info("Creando Activo Fijo oficial con código patrimonial de 15 dígitos: {}", codigoPat);

            ActivoFijo nuevoActivo = new ActivoFijo();
            nuevoActivo.setCodigoPatrimonial(codigoPat);
            nuevoActivo.setOrigenAdquisicion(solicitud.getOrigenIncorporacion());
            Integer estFisico = det.getEstadoFisico() != null ? det.getEstadoFisico() : (solicitud.getEstadoFisico() != null ? solicitud.getEstadoFisico() : 1);
            nuevoActivo.setEstadoFisico(estFisico);
            nuevoActivo.setEsOperativo(estFisico == null || estFisico != 4);
            // Custodio fiel al Director Titular de la U.E. que solicita/recibe la incorporación
            // (solo usa resolverCustodioPorAmbiente como fallback si no existe titular explícito)
            Integer custodioAsignado = directorTitular != null ? directorTitular.getIdUsuario() : null;
            if (custodioAsignado == null && resolutorCustodioService != null) {
                custodioAsignado = resolutorCustodioService.resolverCustodioPorAmbiente(det.getAmbiente(), null);
            }
            nuevoActivo.setUsuarioCustodio(custodioAsignado);
            nuevoActivo.setEstadoLegal(1); // 1 = Consolidado GAMLP
            nuevoActivo.setAmbiente(det.getAmbiente());
            nuevoActivo.setCatalogoBien(cat);
            nuevoActivo.setUsuarioCreacion(evaluadorUbm.getIdUsuario());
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
                movInicial.setUsuarioAutorizador(evaluadorUbm.getIdUsuario());
                movInicial.setAmbienteDestino(activoGuardado.getAmbiente());
                movInicial.setFechaHoraMovimiento(ahoraAsignacion);
                movInicial.setFechaAutorizacion(ahoraAsignacion);
                movInicial.setCodigoVerificacionUuid(UUID.randomUUID().toString());
                movInicial.setNroResolucionRespaldo(nroActaInc);
                movInicial.setDocumentoRespaldoSellado(tieneRespaldoActa ? respaldoActa : null);
                movInicial.setEstaSellado(tieneRespaldoActa);
                movInicial.setObservaciones("Asignación inicial por " + origenDesc
                        + " — Acta " + nroActaInc + " (Solicitud #" + idSolicitudInc + ")");
                historialMovimientoRepository.save(movInicial);
            }
        }

        solicitud.setEstadoTramite(2); // 2 = Procesado / Aprobado
        solicitud.setUsuarioEvaluadorUbm(evaluadorUbm.getIdUsuario());
        String obsActual = dto.getObservacion() != null && !dto.getObservacion().isBlank()
                ? dto.getObservacion().trim() : "Trámite aprobado e incorporado por UBM";
        if (!obsActual.contains(nroActaInc)) {
            obsActual += " [" + nroActaInc + "]";
        }
        solicitud.setObservacion(obsActual);
        SolicitudIncorporacion procesada = solicitudIncorporacionRepository.save(solicitud);

        // Registro en bitácora legible
        registrarEventoBitacora(
                evaluadorUbm.getIdUsuario(),
                "APROBACION_INCORPORACION",
                idSolicitudInc,
                "Aprobación e incorporación oficial (" + nroActaInc + ", "
                        + describirOrigenIncorporacion(solicitud.getOrigenIncorporacion()) + ") para "
                        + formatearUeConSie(ue) + ": " + detalles.size() + " bien(es) incorporados al padrón."
        );

        // Alerta a quien registró (y también al Director Titular si fue registrada por Secretaría)
        notificarSolicitanteYDirector(
                solicitud,
                directorTitular,
                "Solicitud de Incorporación Aprobada",
                "La solicitud #" + idSolicitudInc + " (" + nroActaInc + ") fue aprobada y los "
                        + detalles.size() + " bien(es) han sido incorporados al padrón oficial de activos."
        );

        log.info("Solicitud #{} aprobada y procesada exitosamente ({})", idSolicitudInc, nroActaInc);
        return mapToDTO(procesada, detalles);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarPdfActaOficial(Integer idSolicitudInc) {
        log.info("Generando Acta Oficial GAMLP (PDF) para solicitud de incorporación ID: {}", idSolicitudInc);
        SolicitudIncorporacion solicitud = solicitudIncorporacionRepository.findById(idSolicitudInc)
                .orElseThrow(() -> new IllegalArgumentException("Solicitud de incorporación no encontrada con ID: " + idSolicitudInc));

        if (!Integer.valueOf(2).equals(solicitud.getEstadoTramite())) {
            throw new IllegalStateException("El Acta Oficial de Incorporación solo está disponible para solicitudes aprobadas.");
        }
        if (generadorPdfService == null) {
            throw new IllegalStateException("El servicio de generación de PDF no se encuentra disponible.");
        }

        List<DetalleActivoIncorporacion> detalles = detalleActivoIncorporacionRepository
                .findBySolicitudIncorporacion_IdSolicitudInc(idSolicitudInc);

        List<ActivoFijo> activos = new ArrayList<>();
        if (historialMovimientoRepository != null) {
            String sufijo5 = "-" + String.format("%05d", idSolicitudInc);
            String sufijo4 = "-" + String.format("%04d", idSolicitudInc);
            List<HistorialMovimiento> movs = historialMovimientoRepository
                    .findByTipoMovimientoAndNroResolucionRespaldoEndingWithOrderByIdMovimientoAsc(1, sufijo5);
            if (movs == null || movs.isEmpty()) {
                movs = historialMovimientoRepository
                        .findByTipoMovimientoAndNroResolucionRespaldoEndingWithOrderByIdMovimientoAsc(1, sufijo4);
            }
            if ((movs == null || movs.isEmpty()) && solicitud.getObservacion() != null) {
                java.util.regex.Matcher m = PATRON_CORRELATIVO_INC.matcher(solicitud.getObservacion());
                if (m.find()) {
                    String actaCodigo = m.group(0);
                    List<HistorialMovimiento> todos = historialMovimientoRepository
                            .findByTipoMovimientoOrderByFechaHoraMovimientoDesc(1);
                    if (todos != null) {
                        movs = todos.stream()
                                .filter(mv -> actaCodigo.equals(mv.getNroResolucionRespaldo()))
                                .toList();
                    }
                }
            }
            if (movs != null) {
                for (HistorialMovimiento m : movs) {
                    if (m.getNroResolucionRespaldo() != null
                            && m.getNroResolucionRespaldo().startsWith("ACTA-INC-")
                            && m.getActivoFijo() != null) {
                        activos.add(m.getActivoFijo());
                    }
                }
            }
        }

        Usuario directorTitular = buscarDirectorTitularActivoOpcional(solicitud.getUnidadEducativa());
        if (directorTitular == null && solicitud.getUsuarioDirector() != null && usuarioRepository != null) {
            directorTitular = usuarioRepository.findById(solicitud.getUsuarioDirector()).orElse(null);
        }
        Usuario evaluadorUbm = (solicitud.getUsuarioEvaluadorUbm() != null && usuarioRepository != null)
                ? usuarioRepository.findById(solicitud.getUsuarioEvaluadorUbm()).orElse(null)
                : null;

        return generadorPdfService.generarPdfActaIncorporacion(solicitud, detalles, activos, directorTitular, evaluadorUbm);
    }

    @Override
    public String generarCorrelativoActaIncorporacionAnual(int anio) {
        String prefijo = "ACTA-INC-" + anio + "-";
        int maxCorrelativo = 0;
        if (historialMovimientoRepository != null) {
            List<String> existentes = historialMovimientoRepository.findNrosResolucionConPrefijo(prefijo);
            if (existentes != null) {
                for (String ref : existentes) {
                    if (ref == null) continue;
                    String trimmed = ref.trim();
                    java.util.regex.Matcher matcher = PATRON_CORRELATIVO_INC.matcher(trimmed);
                    if (matcher.find()) {
                        int anioEncontrado = Integer.parseInt(matcher.group(1));
                        if (anioEncontrado == anio) {
                            try {
                                int val = Integer.parseInt(matcher.group(2));
                                if (val > maxCorrelativo) {
                                    maxCorrelativo = val;
                                }
                            } catch (NumberFormatException ignored) {
                            }
                        }
                    } else if (trimmed.startsWith(prefijo)) {
                        String resto = trimmed.substring(prefijo.length()).trim();
                        if (resto.contains("|")) resto = resto.substring(0, resto.indexOf('|')).trim();
                        if (resto.contains(" ")) resto = resto.substring(0, resto.indexOf(' ')).trim();
                        try {
                            int val = Integer.parseInt(resto);
                            if (val > maxCorrelativo) {
                                maxCorrelativo = val;
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                }
            }
        }
        int siguiente = maxCorrelativo + 1;
        if (siguiente > 99999) {
            throw new IllegalStateException("Se alcanzó el límite máximo anual de 99999 actas de incorporación para la gestión " + anio + ".");
        }
        return String.format("%s%05d", prefijo, siguiente);
    }

    public static String describirOrigenIncorporacion(Integer origenIncorporacion) {
        if (origenIncorporacion == null) return "Incorporación Patrimonial";
        return switch (origenIncorporacion) {
            case 2 -> "Donación Externa / ONG";
            case 3 -> "Recursos Propios / Junta Escolar";
            default -> "Incorporación Patrimonial";
        };
    }

    // =========================================================================
    // VALIDACIONES DE INTEGRIDAD, RBAC, RELEVO, AMBIENTES Y BITÁCORA
    // =========================================================================

    private Usuario validarSolicitanteIncorporacion(Integer idUsuario, Integer idUe) {
        if (idUsuario == null) {
            throw new SecurityException("Debe identificarse un usuario activo (Director o Secretaría) para registrar la incorporación.");
        }
        Usuario u = usuarioRepository.findById(idUsuario).orElse(null);
        if (u == null || Boolean.TRUE.equals(u.getMarcaBaja())) {
            throw new SecurityException("El usuario solicitante no existe o se encuentra inactivo.");
        }
        Integer rol = u.getRol();
        if (!Integer.valueOf(4).equals(rol) && !Integer.valueOf(5).equals(rol)) {
            throw new SecurityException("Acceso denegado: solo el Director (Rol 4) o Secretaría (Rol 5) de la Unidad Educativa pueden registrar incorporaciones.");
        }
        Integer idUeUsuario = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
        if (idUeUsuario == null || !Objects.equals(idUeUsuario, idUe)) {
            throw new SecurityException("Acceso denegado: el usuario solicitante no pertenece a la Unidad Educativa indicada.");
        }
        return u;
    }

    private Usuario validarEvaluadorUbm(Integer idEvaluador) {
        if (idEvaluador == null) {
            throw new SecurityException("Debe identificarse un funcionario Administrador UBM activo para evaluar la solicitud.");
        }
        Usuario evaluador = usuarioRepository.findById(idEvaluador).orElse(null);
        if (evaluador == null || Boolean.TRUE.equals(evaluador.getMarcaBaja()) || !Integer.valueOf(1).equals(evaluador.getRol())) {
            throw new SecurityException("Acceso denegado: solo un Administrador UBM activo (Rol 1) puede dictaminar incorporaciones.");
        }
        return evaluador;
    }

    private void validarSinRelevoAbiertoUe(UnidadEducativa ue, String accion) {
        if (relevoCustodiaRepository != null && ue != null && ue.getIdUe() != null
                && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(ue.getIdUe(), ESTADOS_RELEVO_ABIERTO)) {
            throw new IllegalStateException("No se puede " + accion + ": la Unidad Educativa '"
                    + ue.getNombreColegio() + "' tiene un proceso de Relevo de Custodia abierto.");
        }
    }

    private Usuario resolverDirectorTitularActivo(UnidadEducativa ue) {
        Usuario dir = buscarDirectorTitularActivoOpcional(ue);
        if (dir == null) {
            throw new IllegalStateException("La Unidad Educativa '"
                    + (ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio() : "seleccionada")
                    + "' no cuenta con un Director Titular activo (Rol 4) para asumir la custodia de los bienes.");
        }
        return dir;
    }

    private Usuario buscarDirectorTitularActivoOpcional(UnidadEducativa ue) {
        if (ue == null || usuarioRepository == null) return null;
        if (ue.getUsuarioDirectorTitularActual() != null) {
            Usuario titular = usuarioRepository.findById(ue.getUsuarioDirectorTitularActual()).orElse(null);
            if (titular != null && !Boolean.TRUE.equals(titular.getMarcaBaja()) && Integer.valueOf(4).equals(titular.getRol())) {
                return titular;
            }
        }
        if (ue.getIdUe() != null) {
            List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ue.getIdUe());
            if (dirs != null && !dirs.isEmpty()) {
                return dirs.get(0);
            }
        }
        return null;
    }

    private void validarAmbienteParaUe(Ambiente amb, UnidadEducativa ue) {
        if (Boolean.TRUE.equals(amb.getMarcaBaja())) {
            throw new IllegalArgumentException("El ambiente '" + amb.getNombreAmbiente() + "' se encuentra dado de baja.");
        }
        SieInfraestructura sieUe = ue.getSieInfraestructura();
        SieInfraestructura sieAmb = amb.getSieInfraestructura();
        if (sieUe != null && sieUe.getIdSieInfraestructura() != null) {
            if (sieAmb == null || !Objects.equals(sieUe.getIdSieInfraestructura(), sieAmb.getIdSieInfraestructura())) {
                throw new IllegalArgumentException("El ambiente '" + amb.getNombreAmbiente()
                        + "' no pertenece al edificio escolar de la Unidad Educativa '" + ue.getNombreColegio() + "'.");
            }
        }
        boolean esExclusivo = Integer.valueOf(1).equals(amb.getTipoUso())
                || (amb.getTipoUso() == null && amb.getUnidadEducativa() != null);
        if (esExclusivo && amb.getUnidadEducativa() != null
                && !Objects.equals(amb.getUnidadEducativa().getIdUe(), ue.getIdUe())) {
            throw new IllegalArgumentException("El ambiente '" + amb.getNombreAmbiente()
                    + "' es de uso exclusivo de otra Unidad Educativa.");
        }
    }

    private void validarPdfRespaldo(byte[] documentoActa) {
        if (documentoActa == null || documentoActa.length == 0) {
            log.warn("Solicitud de incorporación rechazada: documentoActa nulo o vacío");
            throw new IllegalArgumentException("El documento de acta respaldatoria es obligatorio para tramitar la incorporación");
        }
        if (documentoActa.length > MAX_BYTES_PDF) {
            throw new IllegalArgumentException("El documento PDF de respaldo excede el tamaño máximo permitido de 15 MB.");
        }
        boolean esPdf = documentoActa.length >= 4
                && documentoActa[0] == 0x25
                && documentoActa[1] == 0x50
                && documentoActa[2] == 0x44
                && documentoActa[3] == 0x46;
        if (!esPdf) {
            throw new IllegalArgumentException("El documento de acta respaldatoria debe ser un archivo PDF válido (cabecera %PDF).");
        }
    }

    private byte[] decodificarYValidarFoto(DetalleIncorporacionCreateDTO det) {
        byte[] bytesFoto = det.getFotoEvidencia();
        String strFoto = det.getEvidenciaFoto();
        if ((bytesFoto == null || bytesFoto.length == 0) && strFoto != null && !strFoto.isBlank()) {
            try {
                String cleanBase64 = strFoto.contains(",") ? strFoto.substring(strFoto.indexOf(",") + 1) : strFoto;
                bytesFoto = java.util.Base64.getDecoder().decode(cleanBase64.trim());
            } catch (Exception e) {
                throw new IllegalArgumentException("La fotografía de evidencia del bien '" + det.getNombreBien() + "' tiene formato inválido.");
            }
        }
        if (bytesFoto == null || bytesFoto.length == 0) {
            log.warn("Detalle de bien '{}' rechazado: carece de fotoEvidencia", det.getNombreBien());
            throw new IllegalArgumentException("Todos los bienes a incorporar deben contar con fotografía de evidencia física");
        }
        if (bytesFoto.length > MAX_BYTES_FOTO) {
            throw new IllegalArgumentException("La fotografía de evidencia del bien '" + det.getNombreBien()
                    + "' excede el tamaño máximo permitido de 5 MB.");
        }
        return bytesFoto;
    }

    private void notificarSolicitanteYDirector(
            SolicitudIncorporacion solicitud, Usuario directorTitular, String titulo, String mensaje) {
        if (notificacionService == null) return;
        try {
            if (solicitud.getUsuarioDirector() != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(solicitud.getUsuarioDirector())
                        .tipoNotificacion(3)
                        .tituloAlerta(titulo)
                        .mensajeAlerta(mensaje)
                        .build());
            }
            if (directorTitular != null && directorTitular.getIdUsuario() != null
                    && !Objects.equals(directorTitular.getIdUsuario(), solicitud.getUsuarioDirector())) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(directorTitular.getIdUsuario())
                        .tipoNotificacion(3)
                        .tituloAlerta(titulo)
                        .mensajeAlerta(mensaje)
                        .build());
            }
        } catch (Exception e) {
            log.warn("Aviso al notificar dictamen de incorporación #{}: {}", solicitud.getIdSolicitudInc(), e.getMessage());
        }
    }

    private void registrarEventoBitacora(Integer idUsuario, String accion, Integer idSolicitudInc, String detalleCambio) {
        if (bitacoraAuditoriaService == null) return;
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario)
                    .accion(accion)
                    .accionRealizada(accion)
                    .tablaAfectada("solicitudes_incorporacion")
                    .idRegistroAfectado(idSolicitudInc)
                    .detalleCambio(detalleCambio)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora {} para solicitud #{}: {}", accion, idSolicitudInc, e.getMessage());
        }
    }

    private String formatearUeConSie(UnidadEducativa ue) {
        if (ue == null) return "Unidad Educativa";
        String nom = ue.getNombreColegio() != null ? ue.getNombreColegio() : "Unidad Educativa";
        String sie = ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico() : "S/SIE";
        return nom + " (SIE: " + sie + ")";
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

        boolean tieneActaLegada = s.getDocumentoActa() != null && s.getDocumentoActa().length > 0;
        int totalAdjuntos = 0;
        if (documentoAdjuntoTramiteRepository != null && s.getIdSolicitudInc() != null) {
            long conteo = documentoAdjuntoTramiteRepository
                    .countBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalse(s.getIdSolicitudInc());
            totalAdjuntos = (int) conteo;
        }
        if (totalAdjuntos == 0 && tieneActaLegada) {
            totalAdjuntos = 1;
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
                .tieneDocumentoActa(tieneActaLegada)
                .totalDocumentosAdjuntos(totalAdjuntos)
                .detalles(detalleDTOs)
                .build();
    }
}
