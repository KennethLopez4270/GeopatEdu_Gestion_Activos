package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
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
import java.util.List;
import java.util.Objects;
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

        SieInfraestructura infra = ue.getSieInfraestructura();
        if (infra == null) {
            throw new IllegalArgumentException("La Unidad Educativa no tiene asignado un predio escolar");
        }

        Usuario director = usuarioRepository.findById(dto.getUsuarioDirector()).orElse(null);

        // Activos pertenecientes al colegio
        List<ActivoFijo> activos = activoFijoRepository.findActivosPorUeOCustodio(idUe, dto.getUsuarioDirector());
        if (activos.isEmpty()) {
            activos = activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(infra.getIdSieInfraestructura());
        }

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
        declaracion.setEstaSellado(false);
        declaracion.setDocumentoSellado(null);
        declaracion.setFechaSellado(null);
        declaracion.setTotalActivosValidados(totalVigentes);
        declaracion.setCodigoVerificacionUuid(uuid);
        declaracion.setFechaFirmaDigital(LocalDateTime.now());
        declaracion.setGestion(dto.getGestion() != null ? dto.getGestion() : 2026);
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
                .accionRealizada("GENERACION_DECLARACION_CIERRE_GESTION_" + guardada.getGestion())
                .codigoUuidRespaldo(uuid)
                .build());

        log.info("Cierre de gestión anual generado exitosamente con ID: {} y UUID: {}", guardada.getIdDeclaracion(), uuid);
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

        return DeclaracionJuradaDTO.builder()
                .idDeclaracion(d.getIdDeclaracion())
                .codigoVerificacionUuid(d.getCodigoVerificacionUuid())
                .tipoActa(d.getTipoActa())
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
}
