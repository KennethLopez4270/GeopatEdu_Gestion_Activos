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
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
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

    private final DeclaracionJuradaRepository declaracionJuradaRepository;
    private final DetalleDeclaracionActivoRepository detalleDeclaracionActivoRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final UsuarioRepository usuarioRepository;
    private final NotificacionService notificacionService;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final GeneradorPdfService generadorPdfService;

    @Override
    @Transactional
    public DeclaracionJuradaDTO emitirDeclaracionJurada(DeclaracionJuradaCreateDTO dto) {
        log.info("Emitiendo declaración jurada para edificio ID: {} por director ID: {}",
                dto.getIdSieInfraestructura(), dto.getUsuarioDirector());

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        List<ActivoFijo> activosEdificio = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(dto.getIdSieInfraestructura());

        List<ActivoFijo> activosCustodio = activosEdificio.stream()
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
                pdf = ("Declaracion Jurada Oficial GEOPAT-EDU. UUID: " + uuid + " - Fecha: " + LocalDateTime.now()).getBytes(StandardCharsets.UTF_8);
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
                idDeclaracion, dto.getUsuarioEjecutor());

        if (dto.getDocumentoSellado() == null || dto.getDocumentoSellado().length == 0) {
            log.warn("Registro sellado fallido: documento sellado vacío o nulo");
            throw new IllegalArgumentException("El documento sellado es obligatorio para cerrar la declaración");
        }

        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada con ID: " + idDeclaracion));

        declaracion.setDocumentoSellado(dto.getDocumentoSellado());
        declaracion.setEstaSellado(true);
        declaracion.setFechaSellado(LocalDateTime.now());

        DeclaracionJurada actualizada = declaracionJuradaRepository.save(declaracion);

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioEjecutor())
                .accionRealizada("SELLADO_DECLARACION_JURADA_" + idDeclaracion)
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
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada para el código UUID: " + codigoVerificacionUuid));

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
                .findBySieInfraestructura_IdSieInfraestructuraAndEstaSelladoTrueOrderByFechaSelladoDesc(idSieInfraestructura)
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
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (declaracion.getDocumentoPdf() == null || declaracion.getDocumentoPdf().length == 0) {
            throw new IllegalArgumentException("No existe PDF original registrado para la declaración jurada ID: " + idDeclaracion);
        }

        return declaracion.getDocumentoPdf();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerPdfSellado(Integer idDeclaracion) {
        log.info("Descargando PDF sellado de declaración jurada ID: {}", idDeclaracion);
        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (!Boolean.TRUE.equals(declaracion.getEstaSellado()) || declaracion.getDocumentoSellado() == null || declaracion.getDocumentoSellado().length == 0) {
            throw new IllegalArgumentException("No existe PDF sellado registrado para la declaración jurada ID: " + idDeclaracion);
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
            if (lista.isEmpty()) {
                lista = declaracionJuradaRepository.findAllByOrderByFechaFirmaDigitalDesc();
            }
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
                dto.getIdUe(), dto.getUsuarioDirector());

        Integer idUe = dto.getIdUe();
        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + idUe));

        if (dto.getUsuarioDirector() != null && ue.getUsuarioDirectorTitularActual() != null
                && !Objects.equals(ue.getUsuarioDirectorTitularActual(), dto.getUsuarioDirector())) {
            throw new SecurityException("Acceso denegado: Únicamente el Director Titular en ejercicio de la Unidad Educativa puede emitir la Declaración Jurada y Cierre de Gestión Anual.");
        }

        SieInfraestructura infra = ue.getSieInfraestructura();
        if (infra == null) {
            throw new IllegalArgumentException("La Unidad Educativa no tiene asignado un predio escolar");
        }

        int gestion = (dto.getGestion() != null && dto.getGestion() > 0) ? dto.getGestion() : 2026;
        int tipoAlcance = (dto.getTipoAlcance() != null && dto.getTipoAlcance() >= 1 && dto.getTipoAlcance() <= 3) ? dto.getTipoAlcance() : 1;

        // Regla 5: Alcances 2 y 3 SOLO los puede emitir la unidad responsable de lo compartido de ese edificio
        UnidadEducativa ueResp = infra.getUeResponsable();
        if (ueResp == null) {
            List<UnidadEducativa> uesDelEdificio = unidadEducativaRepository
                    .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(infra.getIdSieInfraestructura());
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
            throw new IllegalArgumentException("Los alcances 2 (solo compartidos) y 3 (completa) únicamente pueden ser emitidos por la Unidad Educativa designada como responsable de bienes compartidos del edificio (" + colegioResp + ").");
        }

        // Regla 5: Una misma unidad emite o bien 3 (completa), o bien dos actas separadas (1 y 2). Si ya tiene 3, no puede 1 ni 2; si ya emitió 1 o 2, no puede 3.
        List<DeclaracionJurada> actasUeGestion = declaracionJuradaRepository.findByUnidadEducativa_IdUeAndGestion(idUe, gestion)
                .stream()
                .filter(d -> d.getEstadoDeclaracion() == null || d.getEstadoDeclaracion() != 5)
                .toList();

        boolean tieneCompleta = actasUeGestion.stream().anyMatch(d -> Integer.valueOf(3).equals(d.getTipoAlcance()));
        if (tieneCompleta) {
            throw new IllegalArgumentException("La Unidad Educativa ya cuenta con una declaración Completa (Alcance 3) registrada para la gestión " + gestion + "; no se permite emitir actas adicionales.");
        }

        if (tipoAlcance == 3) {
            boolean tieneParciales = actasUeGestion.stream().anyMatch(d -> Integer.valueOf(1).equals(d.getTipoAlcance()) || Integer.valueOf(2).equals(d.getTipoAlcance()));
            if (tieneParciales) {
                throw new IllegalArgumentException("La Unidad Educativa ya cuenta con declaraciones parciales (Alcances 1 o 2) para la gestión " + gestion + "; no puede emitir un Acta Completa (Alcance 3).");
            }
        } else if (tipoAlcance == 1) {
            boolean tieneExclusivos = actasUeGestion.stream().anyMatch(d -> Integer.valueOf(1).equals(d.getTipoAlcance()));
            if (tieneExclusivos) {
                throw new IllegalArgumentException("La Unidad Educativa ya emitió un Acta de Bienes Exclusivos (Alcance 1) para la gestión " + gestion + ".");
            }
        } else if (tipoAlcance == 2) {
            boolean tieneCompartidos = actasUeGestion.stream().anyMatch(d -> Integer.valueOf(2).equals(d.getTipoAlcance()));
            if (tieneCompartidos) {
                throw new IllegalArgumentException("Ya existe un Acta de Bienes Compartidos (Alcance 2) emitida por esta Unidad Educativa para la gestión " + gestion + ".");
            }
        }

        // Obtención de activos según alcance (SIN fallback a todos los activos del edificio)
        List<ActivoFijo> activos = new ArrayList<>();
        if (tipoAlcance == 1) {
            activos = activoFijoRepository.findActivosExclusivosPorUe(idUe);
        } else if (tipoAlcance == 2) {
            activos = activoFijoRepository.findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura());
        } else if (tipoAlcance == 3) {
            List<ActivoFijo> excl = activoFijoRepository.findActivosExclusivosPorUe(idUe);
            List<ActivoFijo> comp = activoFijoRepository.findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura());
            Set<Integer> ids = new HashSet<>();
            for (ActivoFijo a : excl) {
                if (ids.add(a.getIdActivo())) {
                    activos.add(a);
                }
            }
            for (ActivoFijo a : comp) {
                if (ids.add(a.getIdActivo())) {
                    activos.add(a);
                }
            }
        }

        // Regla 5: NINGÚN activo puede figurar en dos actas para la misma gestión (solo contar actas no rechazadas ni anuladas)
        List<DeclaracionJurada> actasEdificio = declaracionJuradaRepository.findBySieInfraestructura_IdSieInfraestructuraAndGestion(infra.getIdSieInfraestructura(), gestion)
                .stream()
                .filter(d -> d.getEstadoDeclaracion() == null || d.getEstadoDeclaracion() != 5)
                .toList();

        Set<Integer> activosYaDeclarados = new HashSet<>();
        for (DeclaracionJurada act : actasEdificio) {
            List<DetalleDeclaracionActivo> dets = detalleDeclaracionActivoRepository.findByDeclaracionJurada_IdDeclaracion(act.getIdDeclaracion());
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
            throw new IllegalArgumentException("Solapamiento de inventario: Los siguientes activos ya figuran en otra declaración activa para la gestión " + gestion + ": " + String.join(", ", duplicados));
        }

        Usuario director = usuarioRepository.findById(dto.getUsuarioDirector()).orElse(null);

        int totalVigentes = activos.size();
        int totalOp = (int) activos.stream().filter(a -> Boolean.TRUE.equals(a.getEsOperativo())).count();
        int totalNoOp = totalVigentes - totalOp;
        long totalBajasCount = activoFijoRepository.countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaTrue(infra.getIdSieInfraestructura());

        String uuid = UUID.randomUUID().toString();
        DeclaracionJurada declaracion = new DeclaracionJurada();
        declaracion.setSieInfraestructura(infra);
        declaracion.setUnidadEducativa(ue);
        declaracion.setUsuarioDirector(dto.getUsuarioDirector());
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
        declaracion.setObservacion(dto.getObservacion());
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

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioDirector())
                .accionRealizada("GENERACION_DECLARACION_CIERRE_GESTION_" + guardada.getGestion() + "_ALCANCE_" + tipoAlcance)
                .codigoUuidRespaldo(uuid)
                .build());

        log.info("Cierre de gestión anual generado exitosamente con ID: {}, Alcance: {} y UUID: {}",
                guardada.getIdDeclaracion(), tipoAlcance, uuid);
        return mapToDTO(guardada, detallesGuardados);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] descargarPdfCartaCierre(Integer idDeclaracion) {
        log.info("Descargando PDF Carta de Cierre Anual para declaración ID: {}", idDeclaracion);
        DeclaracionJurada decl = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada con ID: " + idDeclaracion));

        if (decl.getDocumentoPdf() != null && decl.getDocumentoPdf().length > 0) {
            return decl.getDocumentoPdf();
        }

        UnidadEducativa ue = decl.getUnidadEducativa();
        Usuario dir = decl.getUsuarioDirector() != null ? usuarioRepository.findById(decl.getUsuarioDirector()).orElse(null) : null;
        List<ActivoFijo> activos = ue != null
                ? activoFijoRepository.findActivosPorUeOCustodio(ue.getIdUe(), decl.getUsuarioDirector())
                : activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(decl.getSieInfraestructura().getIdSieInfraestructura());

        byte[] pdf = generadorPdfService.generarPdfDeclaracionJuradaAnual(decl, ue, dir, activos);
        decl.setDocumentoPdf(pdf);
        declaracionJuradaRepository.save(decl);
        return pdf;
    }

    @Override
    @Transactional
    public DeclaracionJuradaDTO subirPdfSelladoCierre(Integer idDeclaracion, byte[] archivoPdf, Integer idUsuario) {
        log.info("Subiendo PDF sellado para declaración ID: {} por usuario ID: {}", idDeclaracion, idUsuario);

        if (archivoPdf == null || archivoPdf.length == 0) {
            throw new IllegalArgumentException("El archivo PDF sellado no puede estar vacío");
        }

        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada con ID: " + idDeclaracion));

        declaracion.setDocumentoSellado(archivoPdf);
        declaracion.setEstaSellado(true);
        declaracion.setFechaSellado(LocalDateTime.now());
        declaracion.setEstadoDeclaracion(3); // ENVIADA_PENDIENTE_UBM

        DeclaracionJurada actualizada = declaracionJuradaRepository.save(declaracion);

        try {
            String nombreUe = declaracion.getUnidadEducativa() != null ? declaracion.getUnidadEducativa().getNombreColegio() : "Unidad Educativa";
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .tituloAlerta("Declaración Jurada Anual Remitida - " + nombreUe)
                    .mensajeAlerta("El Director de " + nombreUe + " ha remitido el acta oficial firmada y sellada para la gestión " + declaracion.getGestion() + " (UUID: " + declaracion.getCodigoVerificacionUuid() + ").")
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
        log.info("Validando Cierre Anual ID: {} por UBM, aprobado: {}", idDeclaracion, dto.isAprobado());

        DeclaracionJurada declaracion = declaracionJuradaRepository.findById(idDeclaracion)
                .orElseThrow(() -> new IllegalArgumentException("Declaración jurada no encontrada con ID: " + idDeclaracion));

        declaracion.setDictamenUbm(dto.getDictamenUbm());
        if (dto.isAprobado()) {
            declaracion.setEstadoDeclaracion(4); // CONSOLIDADA_ARCHIVADA_UBM
        } else {
            declaracion.setEstadoDeclaracion(5); // OBSERVADA_POR_UBM
        }

        DeclaracionJurada actualizada = declaracionJuradaRepository.save(declaracion);

        try {
            String estadoTexto = dto.isAprobado() ? "APROBADO Y CONSOLIDADO" : "OBSERVADO";
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .tituloAlerta("Dictamen UBM sobre Cierre Anual " + declaracion.getGestion() + " - " + estadoTexto)
                    .mensajeAlerta("La Unidad de Bienes Municipales ha dictaminado: " + dto.getDictamenUbm())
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

        return DeclaracionJuradaDTO.builder()
                .idDeclaracion(d.getIdDeclaracion())
                .codigoVerificacionUuid(d.getCodigoVerificacionUuid())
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
                .turno(ue != null ? (ue.getTurno() != null ? (ue.getTurno() == 1 ? "Mañana" : (ue.getTurno() == 2 ? "Tarde" : "Noche")) : "Mañana") : "Mañana")
                .gestion(d.getGestion() != null ? d.getGestion() : 2026)
                .estadoDeclaracion(d.getEstadoDeclaracion() != null ? d.getEstadoDeclaracion() : (Boolean.TRUE.equals(d.getEstaSellado()) ? 4 : 1))
                .observacion(d.getObservacion())
                .dictamenUbm(d.getDictamenUbm())
                .totalActivosVigentes(d.getTotalActivosValidados() != null ? d.getTotalActivosValidados() : detalleDTOs.size())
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
        log.info("Obteniendo reporte de cuadre de inventario para edificio ID: {}, gestión: {}", idSieInfraestructura, gestion);

        SieInfraestructura infra = sieInfraestructuraRepository.findById(idSieInfraestructura)
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + idSieInfraestructura));

        int gestionEval = (gestion != null && gestion > 0) ? gestion : 2026;

        List<ActivoFijo> activosFisicos = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(idSieInfraestructura);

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
                sobrantes.add(codigoPorId.getOrDefault(entry.getKey(), "ID-" + entry.getKey()) + " (No pertenece al predio)");
            } else if (entry.getValue() > 1) {
                sobrantes.add(codigoPorId.getOrDefault(entry.getKey(), "ID-" + entry.getKey()) + " (Duplicado en " + entry.getValue() + " actas)");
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
}
