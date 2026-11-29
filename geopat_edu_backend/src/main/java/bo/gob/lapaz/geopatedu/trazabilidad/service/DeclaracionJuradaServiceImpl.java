package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.util.TurnoUtil;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.CierreSelladoDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.CuadreInventarioEdificioDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DetalleDeclaracionActivoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.util.DeclaracionHashUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class DeclaracionJuradaServiceImpl implements DeclaracionJuradaService {

    private static final long MAX_TAMANO_PDF_BYTES = 15L * 1024L * 1024L;
    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM");

    private final DeclaracionJuradaRepository declaracionJuradaRepository;
    private final DetalleDeclaracionActivoRepository detalleDeclaracionActivoRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final GeneradorPdfService generadorPdfService;
    private final RelevoCustodiaRepository relevoCustodiaRepository;

    @Autowired(required = false)
    private HistorialMovimientoRepository historialMovimientoRepository;

    @Autowired(required = false)
    private TransferenciaCustodiaRepository transferenciaCustodiaRepository;

    private void validarPdfDeclaracion(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("El documento PDF sellado es obligatorio y no puede estar vacío");
        }
        if (bytes.length > MAX_TAMANO_PDF_BYTES) {
            throw new IllegalArgumentException("El archivo PDF excede el tamaño máximo permitido de 15 MB");
        }
        if (bytes.length < 5
                || bytes[0] != '%'
                || bytes[1] != 'P'
                || bytes[2] != 'D'
                || bytes[3] != 'F'
                || bytes[4] != '-') {
            throw new IllegalArgumentException("El archivo adjunto debe ser un documento PDF válido (cabecera %PDF-)");
        }
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO emitirDeclaracionJurada(DeclaracionJuradaCreateDTO dto) {
        log.info("Emitiendo declaración jurada para edificio ID: {} por director ID: {}",
                dto.getIdSieInfraestructura(), dto.getUsuarioDirector());

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        List<ActivoFijo> activosEdificio = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(dto.getIdSieInfraestructura());

        List<ActivoFijo> activosCustodio = activosEdificio.stream()
                .filter(a -> !esActivoDadoDeBaja(a))
                .filter(a -> Objects.equals(a.getUsuarioCustodio(), dto.getUsuarioDirector()))
                .toList();

        String uuid = UUID.randomUUID().toString();

        DeclaracionJurada declaracion = new DeclaracionJurada();
        declaracion.setSieInfraestructura(infra);
        declaracion.setUsuarioDirector(dto.getUsuarioDirector());
        declaracion.setTipoActa(dto.getTipoActa());
        declaracion.setEstaSellado(false);
        declaracion.setDocumentoSellado(null);
        declaracion.setFechaSellado(null);
        declaracion.setTotalActivosValidados(activosCustodio.size());
        declaracion.setCodigoVerificacionUuid(uuid);
        declaracion.setFechaFirmaDigital(LocalDateTime.now());

        List<DetalleDeclaracionActivo> detallesEnMemoria = new ArrayList<>();
        for (ActivoFijo activo : activosCustodio) {
            DetalleDeclaracionActivo det = new DetalleDeclaracionActivo();
            det.setDeclaracionJurada(declaracion);
            det.setActivoFijo(activo);
            det.setEstadoFisicoAlFirmar(activo.getEstadoFisico());
            det.setEsOperativoAlFirmar(activo.getEsOperativo() != null ? activo.getEsOperativo() : true);
            detallesEnMemoria.add(det);
        }

        byte[] pdf;
        if (dto.getDocumentoPdf() != null && dto.getDocumentoPdf().length > 0) {
            pdf = dto.getDocumentoPdf();
        } else {
            pdf = generadorPdfService.generarPdfDeclaracionJurada(declaracion, detallesEnMemoria);
            if (pdf == null || pdf.length == 0) {
                pdf = ("Declaracion Jurada Oficial GEOPAT-EDU. UUID: " + uuid + " - Fecha: " + LocalDateTime.now())
                        .getBytes(StandardCharsets.UTF_8);
            }
        }
        declaracion.setDocumentoPdf(pdf);

        DeclaracionJurada guardada = declaracionJuradaRepository.save(declaracion);
        log.info("Declaración jurada guardada con ID: {} y UUID: {}", guardada.getIdDeclaracion(), uuid);

        List<DetalleDeclaracionActivo> detallesGuardados = new ArrayList<>();
        for (DetalleDeclaracionActivo det : detallesEnMemoria) {
            det.setDeclaracionJurada(guardada);
            detallesGuardados.add(detalleDeclaracionActivoRepository.save(det));
        }

        // Auditoría inmutable con el mismo UUID
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioDirector())
                .accionRealizada("EMISION_DECLARACION_JURADA_SIE_" + dto.getIdSieInfraestructura())
                .codigoUuidRespaldo(uuid)
                .build());

        log.info("Declaración jurada completada con {} activos certificados bajo custodia", detallesGuardados.size());
        return mapToDTO(guardada, detallesGuardados);
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO registrarDocumentoSellado(Integer idDeclaracion, CierreSelladoDeclaracionDTO dto) {
        log.info("Registrando documento sellado para declaración ID: {} por usuario ID: {}",
                idDeclaracion, dto != null ? dto.getUsuarioEjecutor() : null);

        if (dto == null || dto.getDocumentoSellado() == null || dto.getDocumentoSellado().length == 0) {
            log.warn("Registro sellado fallido: documento sellado vacío o nulo");
            throw new IllegalArgumentException("El documento sellado es obligatorio para cerrar la declaración");
        }
        validarPdfDeclaracion(dto.getDocumentoSellado());

        if (dto.getUsuarioEjecutor() == null) {
            throw new SecurityException("Operación no autorizada: usuario ejecutor no identificado");
        }
        Usuario ejecutor = usuarioRepository.findById(dto.getUsuarioEjecutor()).orElse(null);
        if (ejecutor == null || Boolean.TRUE.equals(ejecutor.getMarcaBaja())) {
            throw new SecurityException(
                    "Operación no autorizada: el usuario ejecutor no existe o se encuentra inactivo");
        }

        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada con ID: " + idDeclaracion));

        Integer estadoActual = declaracion.getEstadoDeclaracion();
        if (estadoActual != null && estadoActual != 1 && estadoActual != 5) {
            throw new IllegalStateException(
                    "No se puede adjuntar PDF sellado en el estado actual de la declaración (" + estadoActual + ")");
        }

        declaracion.setDocumentoSellado(dto.getDocumentoSellado());
        declaracion.setEstaSellado(true);
        declaracion.setFechaSellado(LocalDateTime.now());
        declaracion.setEstadoDeclaracion(3);

        DeclaracionJurada actualizada = declaracionJuradaRepository.save(declaracion);

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioEjecutor())
                .accionRealizada("CARGA_PDF_CIERRE_GESTION")
                .tablaAfectada("declaraciones_juradas")
                .idRegistroAfectado(actualizada.getIdDeclaracion())
                .detalleCambio("Carga de documento sellado en Declaración Jurada #" + idDeclaracion
                        + " (" + dto.getDocumentoSellado().length + " bytes)")
                .codigoUuidRespaldo(declaracion.getCodigoVerificacionUuid())
                .build());

        List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                .findByDeclaracionJurada_IdDeclaracion(idDeclaracion);

        log.info("Declaración jurada ID {} sellada exitosamente", idDeclaracion);
        return mapToDTO(actualizada, detalles);
    }

    @Override
    @Transactional(readOnly = true)
    public DeclaracionJuradaDTO verificarPorUuid(String codigoVerificacionUuid) {
        log.info("Verificando autenticidad de declaración jurada con UUID: {}", codigoVerificacionUuid);

        DeclaracionJurada decl = declaracionJuradaRepository.findByCodigoVerificacionUuid(codigoVerificacionUuid.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada para el código UUID: " + codigoVerificacionUuid));

        List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                .findByDeclaracionJurada_IdDeclaracion(decl.getIdDeclaracion());

        return mapToDTO(decl, detalles);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeclaracionJuradaDTO> listarPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Listando declaraciones juradas para edificio ID: {}", idSieInfraestructura);
        return declaracionJuradaRepository
                .findBySieInfraestructura_IdSieInfraestructuraOrderByFechaFirmaDigitalDesc(idSieInfraestructura)
                .stream()
                .map(d -> {
                    List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                            .findByDeclaracionJurada_IdDeclaracion(d.getIdDeclaracion());
                    return mapToDTO(d, detalles);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeclaracionJuradaDTO> listarSelladasPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Listando declaraciones juradas selladas para edificio ID: {}", idSieInfraestructura);
        return declaracionJuradaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndEstaSelladoTrueOrderByFechaSelladoDesc(
                        idSieInfraestructura)
                .stream()
                .map(d -> {
                    List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                            .findByDeclaracionJurada_IdDeclaracion(d.getIdDeclaracion());
                    return mapToDTO(d, detalles);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerPdfOriginal(Integer idDeclaracion) {
        log.info("Descargando PDF original de declaración jurada ID: {}", idDeclaracion);
        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (declaracion.getDocumentoPdf() == null || declaracion.getDocumentoPdf().length == 0) {
            throw new IllegalArgumentException(
                    "No existe PDF original registrado para la declaración jurada ID: " + idDeclaracion);
        }

        return declaracion.getDocumentoPdf();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerPdfSellado(Integer idDeclaracion) {
        return obtenerPdfSellado(idDeclaracion, null);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerPdfSellado(Integer idDeclaracion, Integer idOperador) {
        log.info("Descargando PDF firmado/sellado de declaración jurada ID: {} por operador ID: {}", idDeclaracion,
                idOperador);
        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (declaracion.getDocumentoSellado() == null || declaracion.getDocumentoSellado().length == 0) {
            throw new IllegalArgumentException(
                    "No existe documento PDF firmado o sellado registrado para la declaración jurada ID: "
                            + idDeclaracion);
        }

        if (idOperador != null) {
            Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
            if (operador != null && !Boolean.TRUE.equals(operador.getMarcaBaja())) {
                Integer rol = operador.getRol();
                boolean esNivelCentral = (rol != null && (rol == 1 || rol == 3));
                if (!esNivelCentral) {
                    UnidadEducativa ueDecl = declaracion.getUnidadEducativa();
                    Integer idUeDecl = ueDecl != null ? ueDecl.getIdUe() : null;
                    Integer idUeOperador = operador.getUnidadEducativa() != null
                            ? operador.getUnidadEducativa().getIdUe()
                            : null;
                    boolean esMismaUe = (idUeDecl != null && Objects.equals(idUeDecl, idUeOperador));
                    boolean esDirectorDecl = Objects.equals(idOperador, declaracion.getUsuarioDirector());
                    if (!esMismaUe && !esDirectorDecl) {
                        throw new SecurityException(
                                "Acceso denegado: no tiene autorización para descargar la declaración jurada de otra Unidad Educativa");
                    }
                }
            }
        }

        return declaracion.getDocumentoSellado();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeclaracionJuradaDTO> listarTodasDeclaraciones(Integer idUe) {
        log.info("Listando declaraciones juradas para UE ID: {}", idUe);
        List<DeclaracionJurada> lista;
        if (idUe != null && idUe > 0) {
            lista = declaracionJuradaRepository.findByUnidadEducativa_IdUeOrderByFechaFirmaDigitalDesc(idUe);
        } else {
            lista = declaracionJuradaRepository.findAllByOrderByFechaFirmaDigitalDesc();
        }
        return lista.stream()
                .map(d -> {
                    List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                            .findByDeclaracionJurada_IdDeclaracion(d.getIdDeclaracion());
                    return mapToDTO(d, detalles);
                })
                .toList();
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO generarCierreGestionAnual(DeclaracionCierreAnualCreateDTO dto) {
        log.info("Generando Cierre de Gestión Anual para UE ID: {} por Director ID: {}",
                dto != null ? dto.getIdUe() : null, dto != null ? dto.getUsuarioDirector() : null);

        if (dto == null || dto.getIdUe() == null) {
            throw new IllegalArgumentException("Debe especificar la Unidad Educativa para generar el cierre anual");
        }
        if (dto.getUsuarioDirector() == null) {
            throw new SecurityException("Acceso denegado: debe especificar el usuario Director Titular (Rol 4)");
        }

        Integer idUe = dto.getIdUe();
        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + idUe));

        Usuario operador = usuarioRepository.findById(dto.getUsuarioDirector()).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException(
                    "Acceso denegado: el emisor debe ser un Director de Unidad Educativa activo (Rol 4) o un Administrador UBM activo (Rol 1).");
        }

        Usuario director;
        Usuario operadorUbm = null;
        boolean esEmisionAsistida = false;
        String motivoAsistida = null;

        if (Objects.equals(operador.getRol(), 4)) {
            if (ue.getUsuarioDirectorTitularActual() == null
                    || !Objects.equals(ue.getUsuarioDirectorTitularActual(), dto.getUsuarioDirector())) {
                throw new SecurityException(
                        "Acceso denegado: Únicamente el Director Titular en ejercicio de la Unidad Educativa puede emitir la Declaración Jurada y Cierre de Gestión Anual.");
            }
            director = operador;
        } else if (Objects.equals(operador.getRol(), 1)) {
            if (!Boolean.TRUE.equals(dto.getEmisionAsistidaUbm())) {
                throw new SecurityException(
                        "Acceso denegado: la emisión por Administrador UBM requiere confirmación expresa de emisión asistida (emisionAsistidaUbm=true).");
            }
            motivoAsistida = dto.getMotivoEmisionAsistida() != null ? dto.getMotivoEmisionAsistida().trim() : "";
            if (motivoAsistida.isEmpty()) {
                throw new IllegalArgumentException("Debe especificar el motivo de emisión asistida por UBM.");
            }
            Integer idTitularActual = ue.getUsuarioDirectorTitularActual();
            Usuario titular = idTitularActual != null ? usuarioRepository.findById(idTitularActual).orElse(null) : null;
            if (titular == null || Boolean.TRUE.equals(titular.getMarcaBaja())
                    || !Objects.equals(titular.getRol(), 4)) {
                throw new IllegalStateException(
                        "No se puede emitir la Declaración Jurada asistida: la Unidad Educativa no cuenta con un Director Titular activo (Rol 4) al cual atribuir la custodia.");
            }
            director = titular;
            operadorUbm = operador;
            esEmisionAsistida = true;
        } else {
            throw new SecurityException(
                    "Acceso denegado: únicamente el Director Titular de la U.E. (Rol 4) o el Administrador UBM en modo asistido (Rol 1) pueden emitir la Declaración Jurada y Cierre de Gestión Anual.");
        }

        if (relevoCustodiaRepository != null
                && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(idUe,
                        ESTADOS_RELEVO_ABIERTO)) {
            throw new IllegalStateException(
                    "No se puede emitir el Cierre de Gestión Anual mientras la Unidad Educativa tenga un proceso de Relevo de Custodia abierto.");
        }

        if (transferenciaCustodiaRepository != null) {
            List<TransferenciaCustodia> transferenciasUe = transferenciaCustodiaRepository
                    .findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(idUe,
                            idUe);
            List<String> pendientes = transferenciasUe == null ? List.of()
                    : transferenciasUe.stream()
                            .filter(t -> t != null && !"RESPALDADA".equalsIgnoreCase(t.getEstadoActa()))
                            .map(t -> t.getCodigoActa() != null ? t.getCodigoActa() : ("#" + t.getIdTransferencia()))
                            .toList();
            if (!pendientes.isEmpty()) {
                throw new IllegalStateException(
                        "No se puede emitir el Cierre de Gestión Anual mientras la Unidad Educativa tenga transferencias entre U.E. pendientes de firma: "
                                + String.join(", ", pendientes) + ".");
            }
        }

        SieInfraestructura infra = ue.getSieInfraestructura();
        if (infra == null) {
            throw new IllegalArgumentException("La Unidad Educativa no tiene asignado un predio escolar");
        }

        int gestion = (dto.getGestion() != null && dto.getGestion() > 0) ? dto.getGestion() : Year.now().getValue();
        int tipoAlcance = (dto.getTipoAlcance() != null && dto.getTipoAlcance() >= 1 && dto.getTipoAlcance() <= 3)
                ? dto.getTipoAlcance()
                : 1;

        // Regla 5: Alcances 2 y 3 SOLO los puede emitir la unidad responsable de lo
        // compartido de ese edificio
        UnidadEducativa ueResp = infra.getUeResponsable();
        if (ueResp == null) {
            List<UnidadEducativa> uesDelEdificio = unidadEducativaRepository
                    .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(
                            infra.getIdSieInfraestructura());
            boolean esUnica = uesDelEdificio.size() <= 1;
            boolean esManana = TurnoUtil.esTurnoManana(ue.getTurno());
            if (esUnica || esManana) {
                infra.setUeResponsable(ue);
                sieInfraestructuraRepository.save(infra);
                ueResp = ue;
            }
        }
        boolean esResponsable = (ueResp != null && Objects.equals(ueResp.getIdUe(), idUe));

        if ((tipoAlcance == 2 || tipoAlcance == 3) && !esResponsable) {
            String colegioResp = (ueResp != null) ? ueResp.getNombreColegio() : "otra Unidad Educativa";
            throw new IllegalArgumentException(
                    "Los alcances 2 (solo compartidos) y 3 (completa) únicamente pueden ser emitidos por la Unidad Educativa designada como responsable de bienes compartidos del edificio ("
                            + colegioResp + ").");
        }

        // Regla 5: Una misma unidad emite o bien 3 (completa), o bien dos actas
        // separadas (1 y 2). Si ya tiene 3, no puede 1 ni 2; si ya emitió 1 o 2, no
        // puede 3.
        List<DeclaracionJurada> actasUeGestion = declaracionJuradaRepository
                .findByUnidadEducativa_IdUeAndGestion(idUe, gestion)
                .stream()
                .filter(d -> d.getEstadoDeclaracion() == null || d.getEstadoDeclaracion() != 5)
                .toList();

        boolean tieneCompleta = actasUeGestion.stream().anyMatch(d -> Integer.valueOf(3).equals(d.getTipoAlcance()));
        if (tieneCompleta) {
            throw new IllegalArgumentException(
                    "La Unidad Educativa ya cuenta con una declaración Completa (Alcance 3) registrada para la gestión "
                            + gestion + "; no se permite emitir actas adicionales.");
        }

        if (tipoAlcance == 3) {
            boolean tieneParciales = actasUeGestion.stream().anyMatch(d -> Integer.valueOf(1).equals(d.getTipoAlcance())
                    || Integer.valueOf(2).equals(d.getTipoAlcance()));
            if (tieneParciales) {
                throw new IllegalArgumentException(
                        "La Unidad Educativa ya cuenta con declaraciones parciales (Alcances 1 o 2) para la gestión "
                                + gestion + "; no puede emitir un Acta Completa (Alcance 3).");
            }
        } else if (tipoAlcance == 1) {
            boolean tieneExclusivos = actasUeGestion.stream()
                    .anyMatch(d -> Integer.valueOf(1).equals(d.getTipoAlcance()));
            if (tieneExclusivos) {
                throw new IllegalArgumentException(
                        "La Unidad Educativa ya emitió un Acta de Bienes Exclusivos (Alcance 1) para la gestión "
                                + gestion + ".");
            }
        } else if (tipoAlcance == 2) {
            boolean tieneCompartidos = actasUeGestion.stream()
                    .anyMatch(d -> Integer.valueOf(2).equals(d.getTipoAlcance()));
            if (tieneCompartidos) {
                throw new IllegalArgumentException(
                        "Ya existe un Acta de Bienes Compartidos (Alcance 2) emitida por esta Unidad Educativa para la gestión "
                                + gestion + ".");
            }
        }

        // Obtención de activos según alcance y custodia titular real (partición
        // estricta por usuario_custodio)
        List<ActivoFijo> activos = resolverActivosPorAlcanceYCustodio(
                ue, infra, tipoAlcance, director.getIdUsuario(), esResponsable);

        if (activos == null || activos.isEmpty()) {
            throw new IllegalStateException(
                    "No se registran activos vigentes en el alcance seleccionado para emitir la Declaración Jurada Anual.");
        }

        // Validaciones patrimoniales previas obligatorias sobre los activos del alcance
        long activosTransitorios = activos.stream()
                .filter(a -> Objects.equals(a.getEstadoLegal(), 2))
                .count();
        if (activosTransitorios > 0) {
            throw new IllegalStateException("No se puede emitir el Cierre de Gestión Anual: existen "
                    + activosTransitorios
                    + " activo(s) en estado legal transitorio (pendientes de consolidación de dotación o incorporación).");
        }

        long activosEnBajaCongelados = activos.stream()
                .filter(a -> Objects.equals(a.getEstadoLegal(), 3))
                .count();
        if (activosEnBajaCongelados > 0) {
            throw new IllegalStateException(
                    "No se puede emitir el Cierre de Gestión Anual: existen " + activosEnBajaCongelados
                            + " activo(s) congelados en trámite de baja patrimonial.");
        }

        if (historialMovimientoRepository != null) {
            List<Integer> idsActivosAlcance = activos.stream()
                    .map(ActivoFijo::getIdActivo)
                    .filter(Objects::nonNull)
                    .toList();
            if (!idsActivosAlcance.isEmpty()) {
                List<Integer> idsConBajaAbierta = historialMovimientoRepository
                        .findIdsActivosConTramiteBajaAbierto(idsActivosAlcance);
                if (idsConBajaAbierta != null && !idsConBajaAbierta.isEmpty()) {
                    throw new IllegalStateException(
                            "No se puede emitir el Cierre de Gestión Anual: existen " + idsConBajaAbierta.size()
                                    + " activo(s) con trámites de baja o reporte de daño abiertos en curso.");
                }
            }
        }

        // Regla 5: NINGÚN activo puede figurar en dos actas para la misma gestión (solo
        // contar actas no rechazadas ni anuladas)
        List<DeclaracionJurada> actasEdificio = declaracionJuradaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndGestion(infra.getIdSieInfraestructura(), gestion)
                .stream()
                .filter(d -> d.getEstadoDeclaracion() == null || d.getEstadoDeclaracion() != 5)
                .toList();

        Set<Integer> activosYaDeclarados = new HashSet<>();
        for (DeclaracionJurada act : actasEdificio) {
            List<DetalleDeclaracionActivo> dets = detalleDeclaracionActivoRepository
                    .findByDeclaracionJurada_IdDeclaracion(act.getIdDeclaracion());
            for (DetalleDeclaracionActivo det : dets) {
                if (det.getActivoFijo() != null) {
                    activosYaDeclarados.add(det.getActivoFijo().getIdActivo());
                }
            }
        }

        List<String> duplicados = new ArrayList<>();
        for (ActivoFijo a : activos) {
            if (activosYaDeclarados.contains(a.getIdActivo())) {
                duplicados.add(a.getCodigoPatrimonial());
            }
        }
        if (!duplicados.isEmpty()) {
            throw new IllegalArgumentException(
                    "Solapamiento de inventario: Los siguientes activos ya figuran en otra declaración activa para la gestión "
                            + gestion + ": " + String.join(", ", duplicados));
        }

        int totalVigentes = activos.size();
        int totalOp = (int) activos.stream().filter(a -> Boolean.TRUE.equals(a.getEsOperativo())).count();
        int totalNoOp = totalVigentes - totalOp;
        long totalBajasCount = contarBajasPorAlcance(idUe, infra.getIdSieInfraestructura(), tipoAlcance);

        String observacionFinal = dto.getObservacion() != null ? dto.getObservacion().trim() : "";
        if (esEmisionAsistida && operadorUbm != null) {
            String nombreUbm = ((operadorUbm.getNombres() != null ? operadorUbm.getNombres() : "") + " "
                    + (operadorUbm.getApellidos() != null ? operadorUbm.getApellidos() : "")).trim();
            String ciUbm = operadorUbm.getCarnetIdentidad() != null ? operadorUbm.getCarnetIdentidad() : "S/N";
            String nombreDir = ((director.getNombres() != null ? director.getNombres() : "") + " "
                    + (director.getApellidos() != null ? director.getApellidos() : "")).trim();
            String constancia = "[EMISIÓN ASISTIDA POR UBM — Operador: " + nombreUbm + " (CI: " + ciUbm
                    + ") con autorización del Director Titular " + nombreDir + " | Motivo: " + motivoAsistida + "]";
            observacionFinal = observacionFinal.isEmpty() ? constancia : constancia + "\n" + observacionFinal;
        }

        String uuid = UUID.randomUUID().toString();
        DeclaracionJurada declaracion = new DeclaracionJurada();
        declaracion.setSieInfraestructura(infra);
        declaracion.setUnidadEducativa(ue);
        declaracion.setUsuarioDirector(director.getIdUsuario());
        declaracion.setTipoActa(1003); // Cierre de Gestión Anual
        declaracion.setTipoAlcance(tipoAlcance);
        declaracion.setEstaSellado(false);
        declaracion.setDocumentoSellado(null);
        declaracion.setFechaSellado(null);
        declaracion.setTotalActivosValidados(totalVigentes);
        declaracion.setCodigoVerificacionUuid(uuid);
        declaracion.setFechaFirmaDigital(LocalDateTime.now());
        declaracion.setGestion(gestion);
        declaracion.setEstadoDeclaracion(1); // GENERADA_PENDIENTE_FIRMA
        declaracion.setObservacion(observacionFinal);
        declaracion.setTotalOperativos(totalOp);
        declaracion.setTotalNoOperativos(totalNoOp);
        declaracion.setTotalBajas((int) totalBajasCount);

        byte[] pdf = generadorPdfService.generarPdfDeclaracionJuradaAnual(declaracion, ue, director, activos);
        declaracion.setDocumentoPdf(pdf);

        DeclaracionJurada guardada = declaracionJuradaRepository.save(declaracion);

        List<DetalleDeclaracionActivo> detallesGuardados = new ArrayList<>();
        for (ActivoFijo activo : activos) {
            DetalleDeclaracionActivo det = new DetalleDeclaracionActivo();
            det.setDeclaracionJurada(guardada);
            det.setActivoFijo(activo);
            det.setEstadoFisicoAlFirmar(activo.getEstadoFisico());
            det.setEsOperativoAlFirmar(activo.getEsOperativo() != null ? activo.getEsOperativo() : true);
            detallesGuardados.add(detalleDeclaracionActivoRepository.save(det));
        }

        if (esEmisionAsistida && operadorUbm != null) {
            String nombreDir = ((director.getNombres() != null ? director.getNombres() : "") + " "
                    + (director.getApellidos() != null ? director.getApellidos() : "")).trim();
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(operadorUbm.getIdUsuario())
                    .accionRealizada("GENERACION_CIERRE_GESTION_ASISTIDA_UBM")
                    .tablaAfectada("declaraciones_juradas")
                    .idRegistroAfectado(guardada.getIdDeclaracion())
                    .detalleCambio("Emisión asistida por UBM del Cierre de Gestión " + guardada.getGestion()
                            + " (Alcance " + tipoAlcance + ") para U.E. " + ue.getNombreColegio()
                            + " (SIE: " + ue.getCodigoSieAcademico() + ") atribuido al Director Titular "
                            + nombreDir + " con " + totalVigentes + " activos. Motivo: " + motivoAsistida)
                    .codigoUuidRespaldo(uuid)
                    .build());

            try {
                if (notificacionService != null) {
                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                            .tituloAlerta("Declaración Jurada Anual " + guardada.getGestion()
                                    + " emitida de forma asistida por UBM")
                            .mensajeAlerta("La Unidad de Bienes Muebles (UBM) generó el borrador de Cierre de Gestión "
                                    + guardada.getGestion() + " (Alcance " + tipoAlcance + ") para "
                                    + ue.getNombreColegio()
                                    + " (UUID: " + uuid + "). Motivo: " + motivoAsistida
                                    + ". Por favor descargue, firme, selle y cargue el PDF oficial en Cierre de Gestión.")
                            .tipoNotificacion(1)
                            .usuarioDestino(director.getIdUsuario())
                            .rolDestino(4)
                            .build());
                }
            } catch (Exception e) {
                log.warn("Aviso al notificar Director Titular sobre emisión asistida UBM: {}", e.getMessage());
            }
        } else {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(director.getIdUsuario())
                    .accionRealizada("GENERACION_CIERRE_GESTION")
                    .tablaAfectada("declaraciones_juradas")
                    .idRegistroAfectado(guardada.getIdDeclaracion())
                    .detalleCambio("Generación de Cierre de Gestión " + guardada.getGestion()
                            + " (Alcance " + tipoAlcance + ") para U.E. " + ue.getNombreColegio()
                            + " (SIE: " + ue.getCodigoSieAcademico() + ") con " + totalVigentes + " activos.")
                    .codigoUuidRespaldo(uuid)
                    .build());
        }

        log.info("Cierre de gestión anual generado exitosamente con ID: {}, Alcance: {} y UUID: {}",
                guardada.getIdDeclaracion(), tipoAlcance, uuid);
        return mapToDTO(guardada, detallesGuardados);
    }

    private long contarBajasPorAlcance(Integer idUe, Integer idSie, int tipoAlcance) {
        Set<Integer> idsBajas = new HashSet<>();
        if (tipoAlcance == 1 || tipoAlcance == 3) {
            List<ActivoFijo> deUe = activoFijoRepository.findActivosParaReporte(idUe);
            if (deUe != null) {
                for (ActivoFijo a : deUe) {
                    if (Boolean.TRUE.equals(a.getMarcaBaja()) && a.getIdActivo() != null) {
                        boolean esExclusivo = a.getAmbiente() == null
                                || !Integer.valueOf(2).equals(a.getAmbiente().getTipoUso());
                        if (esExclusivo) {
                            idsBajas.add(a.getIdActivo());
                        }
                    }
                }
            }
        }
        if ((tipoAlcance == 2 || tipoAlcance == 3) && idSie != null) {
            List<ActivoFijo> delEdificio = activoFijoRepository
                    .findByAmbiente_SieInfraestructura_IdSieInfraestructura(idSie);
            if (delEdificio != null) {
                for (ActivoFijo a : delEdificio) {
                    if (Boolean.TRUE.equals(a.getMarcaBaja()) && a.getIdActivo() != null) {
                        boolean esCompartido = a.getAmbiente() != null
                                && (Integer.valueOf(2).equals(a.getAmbiente().getTipoUso())
                                        || a.getAmbiente().getUnidadEducativa() == null);
                        if (esCompartido) {
                            idsBajas.add(a.getIdActivo());
                        }
                    }
                }
            }
        }
        return idsBajas.size();
    }

    @Override
    @Transactional
    public byte[] descargarPdfCartaCierre(Integer idDeclaracion) {
        log.info("Descargando PDF Carta de Cierre Anual para declaración ID: {}", idDeclaracion);
        DeclaracionJurada decl = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (decl.getDocumentoPdf() != null && decl.getDocumentoPdf().length > 0) {
            return decl.getDocumentoPdf();
        }

        UnidadEducativa ue = decl.getUnidadEducativa();
        Usuario dir = decl.getUsuarioDirector() != null
                ? usuarioRepository.findById(decl.getUsuarioDirector()).orElse(null)
                : null;
        List<DetalleDeclaracionActivo> detallesCongelados = detalleDeclaracionActivoRepository
                .findByDeclaracionJurada_IdDeclaracion(idDeclaracion);
        List<ActivoFijo> activos = detallesCongelados != null && !detallesCongelados.isEmpty()
                ? detallesCongelados.stream().map(DetalleDeclaracionActivo::getActivoFijo)
                        .filter(a -> !esActivoDadoDeBaja(a))
                        .toList()
                : resolverActivosSegunAlcance(decl);

        byte[] pdf = generadorPdfService.generarPdfDeclaracionJuradaAnual(decl, ue, dir, activos);
        decl.setDocumentoPdf(pdf);
        declaracionJuradaRepository.save(decl);
        return pdf;
    }

    private List<ActivoFijo> resolverActivosSegunAlcance(DeclaracionJurada decl) {
        int alcance = decl.getTipoAlcance() != null ? decl.getTipoAlcance() : 1;
        UnidadEducativa ue = decl.getUnidadEducativa();
        SieInfraestructura infra = decl.getSieInfraestructura();
        if (ue == null && infra == null) {
            return List.of();
        }
        UnidadEducativa ueResp = infra != null ? infra.getUeResponsable() : null;
        boolean esResponsable = ueResp != null && ue != null && Objects.equals(ueResp.getIdUe(), ue.getIdUe());
        Integer idDirectorTitular = decl.getUsuarioDirector() != null
                ? decl.getUsuarioDirector()
                : (ue != null ? ue.getUsuarioDirectorTitularActual() : null);
        return resolverActivosPorAlcanceYCustodio(ue, infra, alcance, idDirectorTitular, esResponsable);
    }

    private boolean esActivoDadoDeBaja(ActivoFijo a) {
        return a == null || Boolean.TRUE.equals(a.getMarcaBaja()) || Objects.equals(a.getEstadoLegal(), 4);
    }

    /**
     * Resuelve el padrón exacto de activos vigentes de una Unidad Educativa según
     * el Alcance (1, 2 o 3)
     * y la custodia titular real ({@code usuario_custodio}), garantizando partición
     * estricta sin
     * absorción de bienes entre turnos en ambientes compartidos
     * ({@code tipo_uso = 2, id_ue IS NULL}).
     */
    public List<ActivoFijo> resolverActivosPorAlcanceYCustodio(
            UnidadEducativa ue,
            SieInfraestructura infra,
            int tipoAlcance,
            Integer idDirectorTitular,
            boolean esResponsable) {

        Integer idUe = ue != null ? ue.getIdUe() : null;
        Integer idSie = infra != null ? infra.getIdSieInfraestructura() : null;

        // Identificar directores titulares de otros turnos del mismo edificio para
        // evitar solapamientos
        Set<Integer> idsOtrosDirectores = new HashSet<>();
        if (idSie != null && unidadEducativaRepository != null) {
            List<UnidadEducativa> uesEdificio = unidadEducativaRepository
                    .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
            if (uesEdificio != null) {
                for (UnidadEducativa otraUe : uesEdificio) {
                    if (otraUe == null || Objects.equals(otraUe.getIdUe(), idUe)) {
                        continue;
                    }
                    Integer idOtroDir = otraUe.getUsuarioDirectorTitularActual();
                    if (idOtroDir != null && !Objects.equals(idOtroDir, idDirectorTitular)) {
                        idsOtrosDirectores.add(idOtroDir);
                    }
                }
            }
        }

        List<ActivoFijo> exclusivosPropios = List.of();
        if (idUe != null && (tipoAlcance == 1 || tipoAlcance == 3)) {
            List<ActivoFijo> rawExcl = activoFijoRepository.findActivosExclusivosPorUe(idUe);
            if (rawExcl != null) {
                exclusivosPropios = rawExcl.stream()
                        .filter(a -> !esActivoDadoDeBaja(a))
                        .filter(a -> a.getUsuarioCustodio() == null
                                || !idsOtrosDirectores.contains(a.getUsuarioCustodio()))
                        .toList();
            }
        }

        List<ActivoFijo> compartidosPropios = List.of();
        boolean requiereCompartidos = idSie != null
                && ((esResponsable && (tipoAlcance == 2 || tipoAlcance == 3))
                        || (!esResponsable && tipoAlcance == 1));
        if (requiereCompartidos) {
            List<ActivoFijo> rawComp = activoFijoRepository.findActivosCompartidosPorInfraestructura(idSie);
            if (rawComp != null) {
                if (esResponsable) {
                    // U.E. responsable en Alcance 2/3: solo bienes bajo su propia custodia o sin
                    // custodio asignado;
                    // jamás absorbe bienes cuyo usuarioCustodio sea el director de otro turno
                    // (Tarde/Noche).
                    compartidosPropios = rawComp.stream()
                            .filter(a -> !esActivoDadoDeBaja(a))
                            .filter(a -> {
                                Integer cust = a.getUsuarioCustodio();
                                if (cust == null) {
                                    return true;
                                }
                                if (idDirectorTitular != null) {
                                    return Objects.equals(cust, idDirectorTitular);
                                }
                                return !idsOtrosDirectores.contains(cust);
                            })
                            .toList();
                } else {
                    // U.E. concurrente en Alcance 1: incluye los bienes ubicados en aulas
                    // compartidas
                    // que tienen explícitamente como usuarioCustodio a su propio director titular.
                    compartidosPropios = rawComp.stream()
                            .filter(a -> !esActivoDadoDeBaja(a))
                            .filter(a -> idDirectorTitular != null
                                    && Objects.equals(a.getUsuarioCustodio(), idDirectorTitular))
                            .toList();
                }
            }
        }

        List<ActivoFijo> resultado = new ArrayList<>();
        Set<Integer> idsAgregados = new HashSet<>();
        if (tipoAlcance == 1) {
            for (ActivoFijo a : exclusivosPropios) {
                if (a.getIdActivo() == null || idsAgregados.add(a.getIdActivo())) {
                    resultado.add(a);
                }
            }
            if (!esResponsable) {
                for (ActivoFijo a : compartidosPropios) {
                    if (a.getIdActivo() == null || idsAgregados.add(a.getIdActivo())) {
                        resultado.add(a);
                    }
                }
            }
        } else if (tipoAlcance == 2) {
            for (ActivoFijo a : compartidosPropios) {
                if (a.getIdActivo() == null || idsAgregados.add(a.getIdActivo())) {
                    resultado.add(a);
                }
            }
        } else if (tipoAlcance == 3) {
            for (ActivoFijo a : exclusivosPropios) {
                if (a.getIdActivo() == null || idsAgregados.add(a.getIdActivo())) {
                    resultado.add(a);
                }
            }
            for (ActivoFijo a : compartidosPropios) {
                if (a.getIdActivo() == null || idsAgregados.add(a.getIdActivo())) {
                    resultado.add(a);
                }
            }
        }
        return resultado;
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO subirPdfSelladoCierre(Integer idDeclaracion, byte[] archivoPdf, Integer idUsuario) {
        log.info("Subiendo PDF sellado para declaración ID: {} por usuario ID: {}", idDeclaracion, idUsuario);

        validarPdfDeclaracion(archivoPdf);
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: usuario operador no identificado");
        }
        Usuario operador = usuarioRepository.findById(idUsuario).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException(
                    "Operación no autorizada: el usuario operador no existe o se encuentra inactivo");
        }

        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada con ID: " + idDeclaracion));

        Integer estadoActual = declaracion.getEstadoDeclaracion();
        if (estadoActual != null && estadoActual != 1 && estadoActual != 5) {
            throw new IllegalStateException(
                    "Solo se puede subir el PDF sellado cuando la declaración está generada (1) u observada (5); estado actual: "
                            + estadoActual);
        }

        UnidadEducativa ue = declaracion.getUnidadEducativa();
        Integer titularUe = ue != null ? ue.getUsuarioDirectorTitularActual() : null;
        Integer rolOperador = operador.getRol();
        boolean esUbm = Objects.equals(rolOperador, 1);
        boolean esDirectorTitular = Objects.equals(rolOperador, 4)
                && (Objects.equals(idUsuario, declaracion.getUsuarioDirector())
                        || (titularUe != null && Objects.equals(idUsuario, titularUe)));

        // Protección Anti-IDOR y bloqueo de Modo Saliente
        if (Objects.equals(rolOperador, 4) && (operador.getUnidadEducativa() == null
                || (ue != null && !Objects.equals(operador.getUnidadEducativa().getIdUe(), ue.getIdUe())))) {
            esDirectorTitular = false;
        }

        if (!esUbm && !esDirectorTitular) {
            throw new SecurityException(
                    "Operación no autorizada: solo el Director Titular activo de la U.E. o el Administrador UBM puede remitir la declaración jurada firmada");
        }

        declaracion.setDocumentoSellado(archivoPdf);
        declaracion.setEstaSellado(false); // NO sellada definitiva todavía
        declaracion.setFechaSellado(null);
        declaracion.setEstadoDeclaracion(3); // PENDIENTE_CONTRAFIRMA_UBM

        DeclaracionJurada actualizada = declaracionJuradaRepository.save(declaracion);

        String nombreUe = ue != null ? ue.getNombreColegio() : "Unidad Educativa";
        String sieUe = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico() : "N/A";
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(idUsuario)
                .accionRealizada("DECLARACION_FIRMADA_DIRECTOR")
                .tablaAfectada("declaraciones_juradas")
                .idRegistroAfectado(actualizada.getIdDeclaracion())
                .detalleCambio("Carga de PDF firmado por Director para Cierre de Gestión " + declaracion.getGestion()
                        + " (Alcance " + declaracion.getTipoAlcance() + ") para U.E. " + nombreUe
                        + " (SIE: " + sieUe + ", " + archivoPdf.length + " bytes). PENDIENTE_CONTRAFIRMA_UBM.")
                .codigoUuidRespaldo(declaracion.getCodigoVerificacionUuid())
                .build());

        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .tituloAlerta("Declaración Jurada Anual Remitida - " + nombreUe)
                    .mensajeAlerta("El Director de " + nombreUe
                            + " ha remitido el acta oficial firmada y sellada para la gestión "
                            + declaracion.getGestion() + " (UUID: " + declaracion.getCodigoVerificacionUuid() + ").")
                    .tipoNotificacion(1)
                    .rolDestino(1) // Admin UBM
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al notificar UBM sobre declaración sellada: {}", e.getMessage());
        }

        List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                .findByDeclaracionJurada_IdDeclaracion(idDeclaracion);
        return mapToDTO(actualizada, detalles);
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO validarCierreUbm(Integer idDeclaracion, ValidacionUbmDeclaracionDTO dto) {
        return contrafirmarDeclaracionUbm(idDeclaracion, dto, dto != null ? dto.obtenerBytesPdf() : null);
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO contrafirmarDeclaracionUbm(Integer idDeclaracion, ValidacionUbmDeclaracionDTO dto,
            byte[] archivoContrafirmaPdf) {
        log.info("Procesando Contrafirma UBM para Cierre Anual ID: {}, aprobado/accion: {}",
                idDeclaracion, dto != null ? (dto.getAccion() != null ? dto.getAccion() : dto.isAprobado()) : null);

        if (dto == null || dto.getIdUsuarioUbm() == null) {
            throw new SecurityException(
                    "Operación no autorizada: debe especificar el usuario Administrador UBM (Rol 1)");
        }
        Usuario operador = usuarioRepository.findById(dto.getIdUsuarioUbm()).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja()) || !Objects.equals(operador.getRol(), 1)) {
            throw new SecurityException(
                    "Operación no autorizada: solo un Administrador UBM activo (Rol 1) puede contrafirmar o dictaminar el Cierre de Gestión");
        }

        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (!Objects.equals(declaracion.getEstadoDeclaracion(), 3)) {
            throw new IllegalStateException(
                    "Solo se pueden dictaminar declaraciones en estado PENDIENTE_CONTRAFIRMA_UBM (3); estado actual: "
                            + declaracion.getEstadoDeclaracion());
        }

        if (declaracion.getDocumentoSellado() == null || declaracion.getDocumentoSellado().length == 0) {
            throw new IllegalStateException(
                    "No se puede contrafirmar el cierre sin el documento PDF firmado previamente por el Director");
        }

        boolean esAprobar = dto.esAprobado();
        String dictamenLimpio = dto.getDictamenUbm() != null ? dto.getDictamenUbm().trim() : "";

        if (esAprobar) {
            byte[] pdfFinal = (archivoContrafirmaPdf != null && archivoContrafirmaPdf.length > 0)
                    ? archivoContrafirmaPdf
                    : dto.obtenerBytesPdf();
            if (pdfFinal == null || pdfFinal.length == 0) {
                throw new IllegalArgumentException(
                        "Debe adjuntar el PDF de la Declaración Jurada Anual con ambas firmas (Director y firma/sello oficial UBM) para completar el sellado definitivo.");
            }
            validarPdfDeclaracion(pdfFinal);
            declaracion.setDocumentoSellado(pdfFinal);
            declaracion.setEstaSellado(true);
            declaracion.setFechaSellado(LocalDateTime.now());
            declaracion.setEstadoDeclaracion(4); // SELLADA_UBM / CONSOLIDADA_ARCHIVADA_UBM
            if (dictamenLimpio.isEmpty()) {
                dictamenLimpio = "Contrafirma y sellado oficial UBM conforme a normativa patrimonial.";
            }
        } else {
            // OBSERVAR_ACTA / OBSERVAR
            if (dictamenLimpio.isEmpty()) {
                throw new IllegalArgumentException(
                        "El dictamen u observación técnica es obligatorio para observar y devolver la Declaración Jurada");
            }
            declaracion.setEstaSellado(false);
            declaracion.setEstadoDeclaracion(5); // PENDIENTE_FIRMA_DIRECTOR (Devuelta/Observada)
        }

        declaracion.setDictamenUbm(dictamenLimpio);
        DeclaracionJurada actualizada = declaracionJuradaRepository.save(declaracion);

        UnidadEducativa ue = declaracion.getUnidadEducativa();
        String nombreUe = ue != null ? ue.getNombreColegio() : "Unidad Educativa";
        String sieUe = ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico() : "N/A";

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getIdUsuarioUbm())
                .accionRealizada(esAprobar ? "DECLARACION_SELLADA_UBM" : "OBSERVACION_CIERRE_UBM")
                .tablaAfectada("declaraciones_juradas")
                .idRegistroAfectado(actualizada.getIdDeclaracion())
                .detalleCambio((esAprobar ? "Contrafirma y Sellado Definitivo UBM" : "Observación UBM")
                        + " de Declaración Jurada Anual " + declaracion.getGestion()
                        + " (Alcance " + declaracion.getTipoAlcance() + ") para U.E. " + nombreUe
                        + " (SIE: " + sieUe + "). Dictamen: " + dictamenLimpio)
                .codigoUuidRespaldo(declaracion.getCodigoVerificacionUuid())
                .build());

        try {
            String estadoTexto = esAprobar ? "SELLADO Y CONSOLIDADO DEFINITIVO" : "OBSERVADO Y DEVUELTO";
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .tituloAlerta("Dictamen UBM sobre Declaración Jurada Anual " + declaracion.getGestion() + " - "
                            + estadoTexto)
                    .mensajeAlerta("La Unidad de Bienes Muebles (UBM) ha dictaminado: " + dictamenLimpio)
                    .tipoNotificacion(1)
                    .usuarioDestino(declaracion.getUsuarioDirector())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al notificar Director sobre dictamen UBM: {}", e.getMessage());
        }

        List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                .findByDeclaracionJurada_IdDeclaracion(idDeclaracion);
        return mapToDTO(actualizada, detalles);
    }

    private DeclaracionJuradaDTO mapToDTO(DeclaracionJurada d, List<DetalleDeclaracionActivo> detalles) {
        SieInfraestructura infra = d.getSieInfraestructura();
        UnidadEducativa ue = d.getUnidadEducativa();

        List<DetalleDeclaracionActivoDTO> detalleDTOs = detalles != null
                ? detalles.stream()
                        .map(det -> {
                            ActivoFijo act = det.getActivoFijo();
                            CatalogoBien cat = act != null ? act.getCatalogoBien() : null;
                            return DetalleDeclaracionActivoDTO.builder()
                                    .idDetalleDeclaracion(det.getIdDetalleDeclaracion())
                                    .idActivo(act != null ? act.getIdActivo() : null)
                                    .codigoPatrimonial(act != null ? act.getCodigoPatrimonial() : null)
                                    .nombreBien(cat != null ? cat.getNombreBien() : null)
                                    .estadoFisicoAlFirmar(det.getEstadoFisicoAlFirmar())
                                    .esOperativoAlFirmar(det.getEsOperativoAlFirmar())
                                    .build();
                        })
                        .toList()
                : Collections.emptyList();

        String nombreDir = null;
        if (d.getUsuarioDirector() != null) {
            Usuario u = usuarioRepository.findById(d.getUsuarioDirector()).orElse(null);
            if (u != null) {
                nombreDir = u.getNombres() + " " + u.getApellidos();
            }
        }

        Integer tipoAlc = d.getTipoAlcance() != null ? d.getTipoAlcance() : 1;
        String nomAlc = switch (tipoAlc) {
            case 2 -> "Solo Bienes Compartidos";
            case 3 -> "Completa (Exclusivos y Compartidos)";
            default -> "Solo Bienes Exclusivos";
        };

        String hashSha256 = DeclaracionHashUtil.calcularSha256PadronDesdeDetalles(d, detalles);
        boolean asistidaUbm = DeclaracionHashUtil.esEmisionAsistidaUbm(d.getObservacion());

        return DeclaracionJuradaDTO.builder()
                .idDeclaracion(d.getIdDeclaracion())
                .codigoVerificacionUuid(d.getCodigoVerificacionUuid())
                .hashSha256Padron(hashSha256)
                .emisionAsistidaUbm(asistidaUbm)
                .tipoActa(d.getTipoActa())
                .tipoAlcance(tipoAlc)
                .nombreAlcance(nomAlc)
                .estaSellado(d.getEstaSellado())
                .fechaSellado(d.getFechaSellado())
                .tieneDocumentoPdf(d.getDocumentoPdf() != null && d.getDocumentoPdf().length > 0)
                .tieneDocumentoSellado(d.getDocumentoSellado() != null && d.getDocumentoSellado().length > 0)
                .totalActivosValidados(d.getTotalActivosValidados())
                .fechaFirmaDigital(d.getFechaFirmaDigital())
                .idSieInfraestructura(infra != null ? infra.getIdSieInfraestructura() : null)
                .codigoSieInfraestructura(infra != null ? infra.getCodigoSieInfraestructura() : null)
                .nombreEdificio(infra != null ? infra.getNombreEdificio() : null)
                .usuarioDirector(d.getUsuarioDirector())
                .nombreDirector(nombreDir)
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreColegio(ue != null ? ue.getNombreColegio() : (infra != null ? infra.getNombreEdificio() : null))
                .codigoSieUe(ue != null ? ue.getCodigoSieAcademico() : null)
                .turno(ue != null && ue.getTurno() != null ? switch (ue.getTurno()) {
                    case 1 -> "Mañana";
                    case 2 -> "Tarde";
                    case 3 -> "Noche";
                    case 4 -> "Continuo";
                    default -> "Mañana";
                } : "Mañana")
                .gestion(d.getGestion() != null ? d.getGestion() : Year.now().getValue())
                .estadoDeclaracion(d.getEstadoDeclaracion() != null ? d.getEstadoDeclaracion()
                        : (Boolean.TRUE.equals(d.getEstaSellado()) ? 4 : 1))
                .observacion(d.getObservacion())
                .dictamenUbm(d.getDictamenUbm())
                .totalActivosVigentes(
                        d.getTotalActivosValidados() != null ? d.getTotalActivosValidados() : detalleDTOs.size())
                .totalOperativos(d.getTotalOperativos() != null ? d.getTotalOperativos() : 0)
                .totalNoOperativos(d.getTotalNoOperativos() != null ? d.getTotalNoOperativos() : 0)
                .totalBajas(d.getTotalBajas() != null ? d.getTotalBajas() : 0)
                .tienePdfSellado(d.getDocumentoSellado() != null && d.getDocumentoSellado().length > 0)
                .fechaEmision(d.getFechaFirmaDigital())
                .detalles(detalleDTOs)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CuadreInventarioEdificioDTO obtenerCuadreInventarioEdificio(Integer idSieInfraestructura, Integer gestion) {
        log.info("Obteniendo reporte de cuadre de inventario para edificio ID: {}, gestión: {}", idSieInfraestructura,
                gestion);

        SieInfraestructura infra = sieInfraestructuraRepository.findById(idSieInfraestructura)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Infraestructura no encontrada con ID: " + idSieInfraestructura));

        int gestionEval = (gestion != null && gestion > 0) ? gestion : Year.now().getValue();

        List<ActivoFijo> activosFisicos = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(idSieInfraestructura)
                .stream()
                .filter(a -> !esActivoDadoDeBaja(a))
                .toList();

        Set<Integer> idsFisicos = new HashSet<>();
        Map<Integer, String> codigoPorId = new HashMap<>();
        for (ActivoFijo a : activosFisicos) {
            idsFisicos.add(a.getIdActivo());
            codigoPorId.put(a.getIdActivo(), a.getCodigoPatrimonial());
        }

        List<DeclaracionJurada> actas = declaracionJuradaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndGestion(idSieInfraestructura, gestionEval)
                .stream()
                .filter(d -> d.getEstadoDeclaracion() == null || d.getEstadoDeclaracion() != 5)
                .toList();

        Map<Integer, Integer> frecuencias = new HashMap<>();
        int totalDeclarados = 0;

        for (DeclaracionJurada acta : actas) {
            List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                    .findByDeclaracionJurada_IdDeclaracion(acta.getIdDeclaracion());
            for (DetalleDeclaracionActivo det : detalles) {
                if (det.getActivoFijo() != null) {
                    Integer idA = det.getActivoFijo().getIdActivo();
                    frecuencias.put(idA, frecuencias.getOrDefault(idA, 0) + 1);
                    totalDeclarados++;
                }
            }
        }

        List<String> faltantes = idsFisicos.stream()
                .filter(id -> !frecuencias.containsKey(id))
                .map(id -> codigoPorId.getOrDefault(id, String.valueOf(id)))
                .sorted()
                .toList();

        List<String> sobrantes = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : frecuencias.entrySet()) {
            if (!idsFisicos.contains(entry.getKey())) {
                sobrantes.add(
                        codigoPorId.getOrDefault(entry.getKey(), "ID-" + entry.getKey()) + " (No pertenece al predio)");
            } else if (entry.getValue() > 1) {
                sobrantes.add(codigoPorId.getOrDefault(entry.getKey(), "ID-" + entry.getKey()) + " (Duplicado en "
                        + entry.getValue() + " actas)");
            }
        }

        boolean estaCuadrado = faltantes.isEmpty() && sobrantes.isEmpty() && totalDeclarados == activosFisicos.size();

        return CuadreInventarioEdificioDTO.builder()
                .idSieInfraestructura(infra.getIdSieInfraestructura())
                .codigoSieInfraestructura(infra.getCodigoSieInfraestructura())
                .nombreEdificio(infra.getNombreEdificio())
                .gestion(gestionEval)
                .totalActivosFisicos(activosFisicos.size())
                .totalActivosDeclarados(totalDeclarados)
                .diferencia(activosFisicos.size() - totalDeclarados)
                .estaCuadrado(estaCuadrado)
                .activosFaltantes(faltantes)
                .activosSobrantes(sobrantes)
                .cantidadActas(actas.size())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenCumplimientoGestionDTO obtenerCumplimientoPorGestion(
            Integer gestion, Integer idUsuarioOperador) {
        if (idUsuarioOperador == null) {
            throw new SecurityException(
                    "Acceso denegado: debe autenticarse como UBM (Rol 1) o DME (Rol 3) para consultar el control de cumplimiento.");
        }
        Usuario operador = usuarioRepository.findById(idUsuarioOperador).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())
                || (!Objects.equals(operador.getRol(), 1) && !Objects.equals(operador.getRol(), 3))) {
            throw new SecurityException(
                    "Acceso denegado: solo la UBM (Rol 1) y la DME (Rol 3) pueden consultar el cumplimiento de Declaraciones Juradas por Unidad Educativa.");
        }

        int gestionEfectiva = (gestion != null && gestion > 0) ? gestion : Year.now().getValue();
        log.info("Consultando control de cumplimiento de Declaraciones Juradas para gestión {} por usuario ID {} (Rol {})",
                gestionEfectiva, idUsuarioOperador, operador.getRol());

        List<UnidadEducativa> uesActivasRaw = unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc();
        List<UnidadEducativa> uesActivas = uesActivasRaw == null ? List.of()
                : uesActivasRaw.stream()
                        .filter(u -> u != null && !Boolean.TRUE.equals(u.getMarcaBaja()))
                        .toList();

        List<DeclaracionJurada> declaracionesGestion = declaracionJuradaRepository
                .findByGestionOrderByFechaFirmaDigitalDesc(gestionEfectiva);

        // Cargar todos los directores activos (Rol 4) en una sola consulta para evitar N+1
        List<Usuario> directoresActivos = usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(4);
        Map<Integer, Usuario> directorPorId = new HashMap<>();
        Map<Integer, Usuario> directorPorUe = new HashMap<>();
        if (directoresActivos != null) {
            for (Usuario dir : directoresActivos) {
                if (dir == null || Boolean.TRUE.equals(dir.getMarcaBaja())) {
                    continue;
                }
                if (dir.getIdUsuario() != null) {
                    directorPorId.put(dir.getIdUsuario(), dir);
                }
                if (dir.getUnidadEducativa() != null && dir.getUnidadEducativa().getIdUe() != null) {
                    directorPorUe.putIfAbsent(dir.getUnidadEducativa().getIdUe(), dir);
                }
            }
        }

        // Agrupar declaraciones de la gestión por idUe
        Map<Integer, List<DeclaracionJurada>> declaracionesPorUe = new HashMap<>();
        if (declaracionesGestion != null) {
            for (DeclaracionJurada d : declaracionesGestion) {
                if (d == null) continue;
                Integer idUeDecl = d.getUnidadEducativa() != null ? d.getUnidadEducativa().getIdUe() : null;
                if (idUeDecl == null && d.getUsuarioDirector() != null) {
                    Usuario uDir = directorPorId.get(d.getUsuarioDirector());
                    if (uDir != null && uDir.getUnidadEducativa() != null) {
                        idUeDecl = uDir.getUnidadEducativa().getIdUe();
                    }
                }
                if (idUeDecl != null) {
                    declaracionesPorUe.computeIfAbsent(idUeDecl, k -> new ArrayList<>()).add(d);
                }
            }
        }

        int totalSelladas = 0;
        int totalPendienteContrafirma = 0;
        int totalPendienteFirmaDirector = 0;
        int totalObservadas = 0;
        int totalNoPresentaron = 0;

        List<bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO> items = new ArrayList<>();
        for (UnidadEducativa ue : uesActivas) {
            Usuario directorTitular = resolverDirectorTitularActivo(ue, directorPorId, directorPorUe);
            List<DeclaracionJurada> declsUe = declaracionesPorUe.getOrDefault(ue.getIdUe(), List.of());
            bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO dtoItem =
                    construirItemCumplimientoUe(ue, directorTitular, declsUe, gestionEfectiva);
            items.add(dtoItem);

            switch (dtoItem.getEstadoCumplimiento()) {
                case "SELLADA_UBM" -> totalSelladas++;
                case "ENVIADA_PENDIENTE_UBM" -> totalPendienteContrafirma++;
                case "OBSERVADA_UBM" -> totalObservadas++;
                case "PENDIENTE_FIRMA_DIRECTOR" -> totalPendienteFirmaDirector++;
                default -> totalNoPresentaron++;
            }
        }

        // Ordenar priorizando trazabilidad operativa:
        // 1. ENVIADA_PENDIENTE_UBM -> 2. NO_PRESENTO -> 3. OBSERVADA_UBM -> 4. PENDIENTE_FIRMA_DIRECTOR -> 5. SELLADA_UBM
        items.sort((a, b) -> {
            int pA = prioridadEstadoCumplimiento(a.getEstadoCumplimiento());
            int pB = prioridadEstadoCumplimiento(b.getEstadoCumplimiento());
            if (pA != pB) return Integer.compare(pA, pB);
            String nomA = a.getNombreColegio() != null ? a.getNombreColegio() : "";
            String nomB = b.getNombreColegio() != null ? b.getNombreColegio() : "";
            return nomA.compareToIgnoreCase(nomB);
        });

        int totalUes = items.size();
        double porcentaje = totalUes > 0 ? Math.round((totalSelladas * 1000.0) / totalUes) / 10.0 : 0.0;

        return bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenCumplimientoGestionDTO.builder()
                .gestion(gestionEfectiva)
                .totalUnidadesEducativas(totalUes)
                .totalSelladasUbm(totalSelladas)
                .totalPendienteContrafirma(totalPendienteContrafirma)
                .totalPendienteFirmaDirector(totalPendienteFirmaDirector)
                .totalObservadas(totalObservadas)
                .totalNoPresentaron(totalNoPresentaron)
                .porcentajeCumplimiento(porcentaje)
                .unidades(items)
                .build();
    }

    @Override
    @Transactional
    public bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO enviarRecordatorioDeclaracion(
            Integer idUe, Integer gestion, Integer idUsuarioUbm) {
        if (idUsuarioUbm == null) {
            throw new SecurityException(
                    "Acceso denegado: debe autenticarse como Administrador UBM (Rol 1) para enviar recordatorios.");
        }
        Usuario operador = usuarioRepository.findById(idUsuarioUbm).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja()) || !Objects.equals(operador.getRol(), 1)) {
            throw new SecurityException(
                    "Acceso denegado: únicamente un Administrador UBM activo (Rol 1) puede enviar recordatorios de Declaración Jurada.");
        }
        if (idUe == null) {
            throw new IllegalArgumentException("El ID de la Unidad Educativa es obligatorio.");
        }

        int gestionEfectiva = (gestion != null && gestion > 0) ? gestion : Year.now().getValue();

        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unidad Educativa no encontrada o inactiva con ID: " + idUe));

        // Resolver Director Titular activo
        Usuario directorTitular = null;
        if (ue.getUsuarioDirectorTitularActual() != null) {
            directorTitular = usuarioRepository.findById(ue.getUsuarioDirectorTitularActual())
                    .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()) && Objects.equals(u.getRol(), 4))
                    .orElse(null);
        }
        if (directorTitular == null) {
            List<Usuario> dirsUe = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, idUe);
            if (dirsUe != null && !dirsUe.isEmpty()) {
                directorTitular = dirsUe.get(0);
            }
        }
        if (directorTitular == null) {
            throw new IllegalArgumentException(
                    "La Unidad Educativa " + ue.getNombreColegio()
                            + " no cuenta con un Director Titular activo asignado para recibir recordatorios.");
        }

        List<DeclaracionJurada> declsUe = declaracionJuradaRepository
                .findByUnidadEducativa_IdUeAndGestion(idUe, gestionEfectiva);
        boolean yaSelladaUbm = declsUe != null && declsUe.stream()
                .anyMatch(d -> d != null && (Integer.valueOf(4).equals(d.getEstadoDeclaracion())
                        || Boolean.TRUE.equals(d.getEstaSellado())));
        if (yaSelladaUbm) {
            throw new IllegalArgumentException(
                    "La Unidad Educativa " + ue.getNombreColegio()
                            + " ya cuenta con una Declaración Jurada sellada por UBM para la gestión "
                            + gestionEfectiva + ".");
        }

        String mensaje = "Recordatorio UBM: Tiene pendiente la presentación de la Declaración Jurada Anual de la gestión "
                + gestionEfectiva + " para " + ue.getNombreColegio() + ".";

        if (notificacionService != null) {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(directorTitular.getIdUsuario())
                    .rolDestino(4)
                    .tipoNotificacion(1)
                    .tituloAlerta("Recordatorio UBM: Declaración Jurada Anual " + gestionEfectiva)
                    .mensajeAlerta(mensaje)
                    .build());
        }

        String nombreDir = ((directorTitular.getNombres() != null ? directorTitular.getNombres() : "") + " "
                + (directorTitular.getApellidos() != null ? directorTitular.getApellidos() : "")).trim();
        if (bitacoraAuditoriaService != null) {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuarioUbm)
                    .accionRealizada("RECORDATORIO_DECLARACION_UBM")
                    .tablaAfectada("declaraciones_juradas")
                    .idRegistroAfectado(ue.getIdUe())
                    .detalleCambio("Recordatorio UBM enviado al Director Titular " + nombreDir
                            + " (ID " + directorTitular.getIdUsuario() + ") de la U.E. " + ue.getNombreColegio()
                            + " (SIE: " + ue.getCodigoSieAcademico() + ") para la gestión " + gestionEfectiva + ".")
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        }

        return construirItemCumplimientoUe(ue, directorTitular, declsUe != null ? declsUe : List.of(), gestionEfectiva);
    }

    private Usuario resolverDirectorTitularActivo(
            UnidadEducativa ue,
            Map<Integer, Usuario> directorPorId,
            Map<Integer, Usuario> directorPorUe) {
        if (ue == null) return null;
        if (ue.getUsuarioDirectorTitularActual() != null) {
            Usuario titular = directorPorId.get(ue.getUsuarioDirectorTitularActual());
            if (titular != null) {
                return titular;
            }
        }
        return directorPorUe.get(ue.getIdUe());
    }

    private bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO construirItemCumplimientoUe(
            UnidadEducativa ue,
            Usuario directorTitular,
            List<DeclaracionJurada> declsUe,
            int gestion) {
        SieInfraestructura infra = ue.getSieInfraestructura();
        String macrodistrito = "Sin macrodistrito";
        String nombreEdificio = null;
        if (infra != null) {
            nombreEdificio = infra.getNombreEdificio();
            if (infra.getDistritoMunicipal() != null) {
                if (infra.getDistritoMunicipal().getSubalcaldia() != null
                        && infra.getDistritoMunicipal().getSubalcaldia().getNombreSubalcaldia() != null
                        && !infra.getDistritoMunicipal().getSubalcaldia().getNombreSubalcaldia().isBlank()) {
                    macrodistrito = infra.getDistritoMunicipal().getSubalcaldia().getNombreSubalcaldia().trim();
                } else if (infra.getDistritoMunicipal().getNumeroDistrito() != null) {
                    macrodistrito = "Distrito " + infra.getDistritoMunicipal().getNumeroDistrito();
                }
            } else if (nombreEdificio != null && !nombreEdificio.isBlank()) {
                macrodistrito = nombreEdificio;
            }
        }

        String nombreTurno = switch (ue.getTurno() != null ? ue.getTurno() : 0) {
            case 1 -> "Mañana";
            case 2 -> "Tarde";
            case 3 -> "Noche";
            case 4 -> "Continuo";
            default -> "Sin turno";
        };

        Integer idDir = directorTitular != null ? directorTitular.getIdUsuario() : null;
        String nomDir = directorTitular != null
                ? (((directorTitular.getNombres() != null ? directorTitular.getNombres() : "") + " "
                        + (directorTitular.getApellidos() != null ? directorTitular.getApellidos() : "")).trim())
                : "Sin director titular asignado";
        if (nomDir.isBlank()) {
            nomDir = "Sin director titular asignado";
        }
        String ciDir = directorTitular != null ? directorTitular.getCarnetIdentidad() : null;

        int cantidad = declsUe != null ? declsUe.size() : 0;
        String estadoCumplimiento = "NO_PRESENTO";
        boolean presento = false;
        DeclaracionJurada relevante = null;

        if (cantidad > 0) {
            DeclaracionJurada sellada = declsUe.stream()
                    .filter(d -> d != null && (Integer.valueOf(4).equals(d.getEstadoDeclaracion())
                            || Boolean.TRUE.equals(d.getEstaSellado())))
                    .findFirst()
                    .orElse(null);

            if (sellada != null) {
                estadoCumplimiento = "SELLADA_UBM";
                presento = true;
                relevante = sellada;
            } else {
                DeclaracionJurada enviada = declsUe.stream()
                        .filter(d -> d != null && Integer.valueOf(3).equals(d.getEstadoDeclaracion()))
                        .findFirst()
                        .orElse(null);
                if (enviada != null) {
                    estadoCumplimiento = "ENVIADA_PENDIENTE_UBM";
                    presento = true;
                    relevante = enviada;
                } else {
                    relevante = declsUe.get(0);
                    Integer est = relevante != null ? relevante.getEstadoDeclaracion() : null;
                    if (Integer.valueOf(5).equals(est)) {
                        estadoCumplimiento = "OBSERVADA_UBM";
                    } else {
                        estadoCumplimiento = "PENDIENTE_FIRMA_DIRECTOR";
                    }
                    presento = false;
                }
            }
        }

        Integer alcance = relevante != null ? relevante.getTipoAlcance() : null;
        String nombreAlcance = alcance == null ? null : switch (alcance) {
            case 2 -> "Solo Bienes Compartidos";
            case 3 -> "Completa (Exclusivos y Compartidos)";
            default -> "Solo Bienes Exclusivos";
        };

        return bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO.builder()
                .idUe(ue.getIdUe())
                .codigoSie(ue.getCodigoSieAcademico())
                .nombreColegio(ue.getNombreColegio())
                .turno(ue.getTurno())
                .nombreTurno(nombreTurno)
                .macrodistrito(macrodistrito)
                .nombreEdificio(nombreEdificio)
                .idDirectorTitular(idDir)
                .nombreDirectorTitular(nomDir)
                .ciDirectorTitular(ciDir)
                .gestion(gestion)
                .estadoCumplimiento(estadoCumplimiento)
                .presentoDeclaracion(presento)
                .idDeclaracion(relevante != null ? relevante.getIdDeclaracion() : null)
                .estadoNumerico(relevante != null ? relevante.getEstadoDeclaracion() : null)
                .alcance(alcance)
                .nombreAlcance(nombreAlcance)
                .fechaGeneracion(relevante != null ? relevante.getFechaFirmaDigital() : null)
                .fechaSellado(relevante != null ? relevante.getFechaSellado() : null)
                .totalActivosDeclarados(relevante != null ? relevante.getTotalActivosValidados() : null)
                .dictamenUbm(relevante != null ? relevante.getDictamenUbm() : null)
                .cantidadDeclaracionesGestion(cantidad)
                .build();
    }

    private int prioridadEstadoCumplimiento(String estado) {
        if (estado == null) return 99;
        return switch (estado) {
            case "ENVIADA_PENDIENTE_UBM" -> 1;
            case "NO_PRESENTO" -> 2;
            case "OBSERVADA_UBM" -> 3;
            case "PENDIENTE_FIRMA_DIRECTOR" -> 4;
            case "SELLADA_UBM" -> 5;
            default -> 99;
        };
    }
}
