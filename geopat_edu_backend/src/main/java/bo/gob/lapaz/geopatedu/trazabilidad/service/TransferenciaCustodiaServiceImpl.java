package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoServiceImpl;
import bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService;
import bo.gob.lapaz.geopatedu.inventario.util.TrasladoActivoValidator;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class TransferenciaCustodiaServiceImpl implements TransferenciaCustodiaService {

    public static final int TIPO_MOVIMIENTO_TRANSFERENCIA_UE = 9;
    public static final int ESTADO_MOVIMIENTO_APROBADO_UBM = 4;
    public static final String ESTADO_PENDIENTE_FIRMA = "PENDIENTE_FIRMA";
    public static final String ESTADO_RESPALDADA = "RESPALDADA";
    public static final long MAX_PDF_BYTES = 15L * 1024L * 1024L;

    private static final Set<Integer> ROLES_CONSULTA = Set.of(1, 3, 4);
    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM");

    private final TransferenciaCustodiaRepository transferenciaRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final AmbienteRepository ambienteRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeneradorPdfService generadorPdfService;
    private final NotificacionService notificacionService;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ResolutorCustodioService resolutorCustodioService;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    @Override
    @Transactional
    public TransferenciaCustodiaDTO crearTransferencia(TransferenciaCustodiaCreateDTO dto, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        if (!Objects.equals(operador.getRol(), 1)) {
            throw new SecurityException("Acceso denegado: solo el Administrador UBM (Rol 1) puede ejecutar transferencias de custodia entre Unidades Educativas.");
        }

        if (dto == null) {
            throw new IllegalArgumentException("Debe proporcionar los datos de la transferencia entre Unidades Educativas.");
        }
        if (dto.getIdUeOrigen() == null || dto.getIdUeDestino() == null) {
            throw new IllegalArgumentException("Debe seleccionar tanto la Unidad Educativa de origen como la de destino.");
        }
        if (Objects.equals(dto.getIdUeOrigen(), dto.getIdUeDestino())) {
            throw new IllegalArgumentException("La Unidad Educativa de origen y la de destino no pueden ser la misma.");
        }
        if (dto.getMotivo() == null || dto.getMotivo().trim().length() < 5) {
            throw new IllegalArgumentException("Debe consignar un motivo o respaldo administrativo de al menos 5 caracteres.");
        }
        if (dto.getActivosIds() == null || dto.getActivosIds().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos un activo fijo para transferir.");
        }
        if (dto.getIdAmbienteDestino() == null) {
            throw new IllegalArgumentException("Debe seleccionar el ambiente destino donde se ubicará el mobiliario.");
        }

        UnidadEducativa ueOrigen = unidadEducativaRepository.findById(dto.getIdUeOrigen())
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("La Unidad Educativa de origen no existe o está dada de baja."));

        UnidadEducativa ueDestino = unidadEducativaRepository.findById(dto.getIdUeDestino())
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("La Unidad Educativa de destino no existe o está dada de baja."));

        if (relevoCustodiaRepository != null) {
            if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(ueOrigen.getIdUe(), ESTADOS_RELEVO_ABIERTO)) {
                throw new IllegalStateException("No se puede ejecutar la transferencia porque la Unidad Educativa de origen ("
                        + ueOrigen.getNombreColegio() + ") tiene un Relevo de Custodia abierto.");
            }
            if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(ueDestino.getIdUe(), ESTADOS_RELEVO_ABIERTO)) {
                throw new IllegalStateException("No se puede ejecutar la transferencia porque la Unidad Educativa de destino ("
                        + ueDestino.getNombreColegio() + ") tiene un Relevo de Custodia abierto.");
            }
        }

        Integer idDirectorDestino = ueDestino.getUsuarioDirectorTitularActual();
        if (idDirectorDestino == null) {
            throw new IllegalArgumentException("La Unidad Educativa de destino (" + ueDestino.getNombreColegio()
                    + ") no tiene un Director Titular asignado para asumir la custodia.");
        }
        Usuario directorDestino = usuarioRepository.findById(idDirectorDestino)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()) && Objects.equals(u.getRol(), 4))
                .orElseThrow(() -> new IllegalArgumentException("El Director Titular de la Unidad Educativa de destino no está activo o no cuenta con rol de Director."));

        Usuario directorOrigen = null;
        if (ueOrigen.getUsuarioDirectorTitularActual() != null) {
            directorOrigen = usuarioRepository.findById(ueOrigen.getUsuarioDirectorTitularActual())
                    .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                    .orElse(null);
        }

        Ambiente ambienteDestino = ambienteRepository.findById(dto.getIdAmbienteDestino())
                .filter(a -> !Boolean.TRUE.equals(a.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("El ambiente destino no existe o está dado de baja."));

        Integer idSieDestino = ueDestino.getSieInfraestructura() != null
                ? ueDestino.getSieInfraestructura().getIdSieInfraestructura() : null;
        Integer idSieAmbiente = ambienteDestino.getSieInfraestructura() != null
                ? ambienteDestino.getSieInfraestructura().getIdSieInfraestructura() : null;
        if (idSieDestino == null || !Objects.equals(idSieDestino, idSieAmbiente)) {
            throw new IllegalArgumentException("El ambiente destino no pertenece al edificio escolar (SIE) de la Unidad Educativa de destino.");
        }
        if (ambienteDestino.getUnidadEducativa() != null
                && !Objects.equals(ambienteDestino.getUnidadEducativa().getIdUe(), ueDestino.getIdUe())) {
            throw new IllegalArgumentException("El ambiente destino es de uso exclusivo de otra Unidad Educativa.");
        }

        Set<Integer> idsUnicos = new LinkedHashSet<>();
        for (Integer id : dto.getActivosIds()) {
            if (id != null) {
                idsUnicos.add(id);
            }
        }
        if (idsUnicos.isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos un activo fijo válido para transferir.");
        }

        List<ActivoFijo> activos = new ArrayList<>();
        for (Integer idActivo : idsUnicos) {
            ActivoFijo activo = activoFijoRepository.findById(idActivo)
                    .orElseThrow(() -> new IllegalArgumentException("No se encontró el activo fijo con ID: " + idActivo));
            if (Boolean.TRUE.equals(activo.getMarcaBaja())) {
                throw new IllegalArgumentException("El activo " + activo.getCodigoPatrimonial()
                        + " se encuentra dado de baja definitiva y no puede ser transferido.");
            }
            Integer estadoLegal = activo.getEstadoLegal();
            if (Objects.equals(estadoLegal, 2)) {
                throw new IllegalArgumentException("El activo " + activo.getCodigoPatrimonial()
                        + " se encuentra en trámite transitorio de dotación/incorporación y no puede ser transferido.");
            }
            if (Objects.equals(estadoLegal, 3) || Objects.equals(estadoLegal, 4)
                    || historialMovimientoRepository.existeTramiteBajaAbierto(activo.getIdActivo())) {
                throw new IllegalArgumentException("El activo " + activo.getCodigoPatrimonial()
                        + " se encuentra congelado en trámite de baja o desincorporado y no puede ser transferido.");
            }
            if (!perteneceActivoAUe(activo, ueOrigen)) {
                throw new IllegalArgumentException("El activo " + activo.getCodigoPatrimonial()
                        + " no pertenece a la Unidad Educativa de origen seleccionada (" + ueOrigen.getNombreColegio() + ").");
            }
            TrasladoActivoValidator.validarTrasladoActivo(activo, ambienteDestino);
            activos.add(activo);
        }

        LocalDateTime ahora = LocalDateTime.now();
        String codigoActa = generarCodigoActaSecuencial();

        TransferenciaCustodia transferencia = new TransferenciaCustodia();
        transferencia.setCodigoActa(codigoActa);
        transferencia.setUeOrigen(ueOrigen);
        transferencia.setUeDestino(ueDestino);
        transferencia.setAmbienteDestino(ambienteDestino);
        transferencia.setDirectorOrigen(directorOrigen);
        transferencia.setDirectorDestino(directorDestino);
        transferencia.setUsuarioUbm(operador);
        transferencia.setMotivo(dto.getMotivo().trim());
        transferencia.setTotalActivos(activos.size());
        transferencia.setEstadoActa(ESTADO_PENDIENTE_FIRMA);
        transferencia.setMarcaBaja(false);
        transferencia.setFechaCreacion(ahora);
        transferencia.setUsuarioCreacion(operador.getIdUsuario());

        TransferenciaCustodia guardada = transferenciaRepository.save(transferencia);

        List<HistorialMovimiento> movimientosGuardados = new ArrayList<>();
        String obsBase = String.format(
                "Transferencia entre U.E. [%s]: %s (Custodio: %s) -> %s / %s (Custodio: %s). Motivo: %s",
                codigoActa,
                ueOrigen.getNombreColegio(),
                directorOrigen != null ? formatearNombreUsuario(directorOrigen) : "Sin Director Titular",
                ueDestino.getNombreColegio(),
                ambienteDestino.getNombreAmbiente(),
                formatearNombreUsuario(directorDestino),
                dto.getMotivo().trim());

        Integer custodioDestino = resolutorCustodioService != null
                ? resolutorCustodioService.resolverCustodioPorAmbiente(ambienteDestino, directorDestino.getIdUsuario())
                : directorDestino.getIdUsuario();
        if (custodioDestino == null || custodioDestino <= 0) {
            custodioDestino = directorDestino.getIdUsuario();
        }

        for (ActivoFijo activo : activos) {
            Ambiente ambienteOrigen = activo.getAmbiente();
            Integer custodioAnterior = activo.getUsuarioCustodio();

            activo.setAmbiente(ambienteDestino);
            activo.setUsuarioCustodio(custodioDestino);
            activo.setUsuarioModificacion(operador.getIdUsuario());
            activo.setFechaModificacion(ahora);
            activoFijoRepository.save(activo);

            HistorialMovimiento mov = new HistorialMovimiento();
            mov.setActivoFijo(activo);
            mov.setTipoMovimiento(TIPO_MOVIMIENTO_TRANSFERENCIA_UE);
            mov.setEstadoMovimiento(ESTADO_MOVIMIENTO_APROBADO_UBM);
            mov.setUsuarioEmisor(directorOrigen != null ? directorOrigen.getIdUsuario()
                    : (custodioAnterior != null ? custodioAnterior : operador.getIdUsuario()));
            mov.setUsuarioReceptor(custodioDestino);
            mov.setUsuarioAutorizador(operador.getIdUsuario());
            mov.setAmbienteOrigen(ambienteOrigen);
            mov.setAmbienteDestino(ambienteDestino);
            mov.setObservaciones(obsBase);
            mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
            mov.setFechaHoraMovimiento(ahora);
            mov.setFechaAutorizacion(ahora);
            mov.setNroResolucionRespaldo(codigoActa);
            mov.setEstaSellado(false);
            mov.setIdTransferencia(guardada.getIdTransferencia());

            movimientosGuardados.add(historialMovimientoRepository.save(mov));
        }

        registrarBitacoraSeguro(
                operador.getIdUsuario(),
                "CREACION_TRANSFERENCIA_UE",
                guardada.getIdTransferencia(),
                String.format("Transferencia entre U.E. %s: %s -> %s (%d bien(es)). Motivo: %s",
                        codigoActa, ueOrigen.getNombreColegio(), ueDestino.getNombreColegio(),
                        activos.size(), dto.getMotivo().trim()));

        // Notificaciones seguras (REQUIRES_NEW dentro de try/catch)
        if (directorOrigen != null) {
            notificarSeguro(
                    directorOrigen.getIdUsuario(),
                    4,
                    "Transferencia de Custodia (Descargo) — " + codigoActa,
                    String.format(
                            "La UBM ejecutó la transferencia %s descargando %d bien(es) de %s hacia %s (%s). "
                                    + "Puede descargar el Acta Oficial PDF y subir el ejemplar firmado en el módulo Relevo de Custodia.",
                            codigoActa, activos.size(), ueOrigen.getNombreColegio(),
                            ueDestino.getNombreColegio(), ambienteDestino.getNombreAmbiente()));
        }

        notificarSeguro(
                directorDestino.getIdUsuario(),
                4,
                "Transferencia de Custodia (Recepción) — " + codigoActa,
                String.format(
                        "La UBM transfirió %d bien(es) desde %s hacia su Unidad Educativa %s (Ambiente: %s) bajo el Acta %s. "
                                + "Descargue el Acta Oficial PDF y cargue el documento firmado por ambas partes en Relevo de Custodia.",
                        activos.size(), ueOrigen.getNombreColegio(), ueDestino.getNombreColegio(),
                        ambienteDestino.getNombreAmbiente(), codigoActa));

        log.info("Transferencia entre U.E. {} creada con éxito: {} activo(s) de UE {} a UE {}",
                codigoActa, activos.size(), ueOrigen.getIdUe(), ueDestino.getIdUe());

        return mapearADto(guardada, movimientosGuardados, null, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TransferenciaCustodiaDTO> listarTransferencias(
            String estadoActa, Integer idUe, String busqueda, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        validarRolConsulta(operador);

        boolean esGlobal = Objects.equals(operador.getRol(), 1) || Objects.equals(operador.getRol(), 3);
        Integer idUeOperador = operador.getUnidadEducativa() != null ? operador.getUnidadEducativa().getIdUe() : null;

        List<TransferenciaCustodia> base;
        if (esGlobal) {
            base = transferenciaRepository.findByMarcaBajaFalseOrderByFechaCreacionDesc();
        } else {
            if (idUeOperador == null) {
                return Collections.emptyList();
            }
            base = transferenciaRepository
                    .findByMarcaBajaFalseAndUeOrigen_IdUeOrMarcaBajaFalseAndUeDestino_IdUeOrderByFechaCreacionDesc(
                            idUeOperador, idUeOperador);
        }

        if (base == null || base.isEmpty()) {
            return Collections.emptyList();
        }

        String estFiltro = estadoActa != null ? estadoActa.trim().toUpperCase() : "";
        String q = busqueda != null ? busqueda.trim().toLowerCase() : "";

        List<TransferenciaCustodiaDTO> resultado = new ArrayList<>();
        for (TransferenciaCustodia t : base) {
            if (!estFiltro.isEmpty() && !estFiltro.equals("TODAS") && !estFiltro.equals(t.getEstadoActa())) {
                continue;
            }
            Integer idOrig = t.getUeOrigen() != null ? t.getUeOrigen().getIdUe() : null;
            Integer idDest = t.getUeDestino() != null ? t.getUeDestino().getIdUe() : null;
            if (idUe != null && !Objects.equals(idOrig, idUe) && !Objects.equals(idDest, idUe)) {
                continue;
            }

            List<HistorialMovimiento> movs = historialMovimientoRepository
                    .findByIdTransferenciaOrderByIdMovimientoAsc(t.getIdTransferencia());

            if (!q.isEmpty()) {
                boolean coincide = contieneTexto(t.getCodigoActa(), q)
                        || (t.getUeOrigen() != null && contieneTexto(t.getUeOrigen().getNombreColegio(), q))
                        || (t.getUeDestino() != null && contieneTexto(t.getUeDestino().getNombreColegio(), q))
                        || contieneTexto(t.getMotivo(), q);
                if (!coincide && movs != null) {
                    for (HistorialMovimiento m : movs) {
                        if (m.getActivoFijo() != null && (contieneTexto(m.getActivoFijo().getCodigoPatrimonial(), q)
                                || (m.getActivoFijo().getCatalogoBien() != null
                                        && contieneTexto(m.getActivoFijo().getCatalogoBien().getNombreBien(), q)))) {
                            coincide = true;
                            break;
                        }
                    }
                }
                if (!coincide) {
                    continue;
                }
            }

            String rolMiUe = null;
            if (!esGlobal && idUeOperador != null) {
                rolMiUe = Objects.equals(idOrig, idUeOperador) ? "ORIGEN" : "DESTINO";
            }

            resultado.add(mapearADto(t, movs, rolMiUe, true));
        }
        return resultado;
    }

    @Override
    @Transactional(readOnly = true)
    public TransferenciaCustodiaDTO obtenerDetalle(Integer idTransferencia, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        validarRolConsulta(operador);

        TransferenciaCustodia t = buscarTransferenciaActiva(idTransferencia);
        String rolMiUe = validarAccesoTransferencia(operador, t);

        List<HistorialMovimiento> movs = historialMovimientoRepository
                .findByIdTransferenciaOrderByIdMovimientoAsc(t.getIdTransferencia());
        return mapearADto(t, movs, rolMiUe, true);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarActaPdf(Integer idTransferencia, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        validarRolConsulta(operador);

        TransferenciaCustodia t = buscarTransferenciaActiva(idTransferencia);
        validarAccesoTransferencia(operador, t);

        List<HistorialMovimiento> movs = historialMovimientoRepository
                .findByIdTransferenciaOrderByIdMovimientoAsc(t.getIdTransferencia());
        List<ActivoFijo> activos = movs == null ? Collections.emptyList()
                : movs.stream().map(HistorialMovimiento::getActivoFijo).filter(Objects::nonNull).toList();

        return generadorPdfService.generarPdfActaTransferenciaEntreUe(t, activos);
    }

    @Override
    @Transactional
    public TransferenciaCustodiaDTO subirActaFirmada(
            Integer idTransferencia, byte[] bytesPdf, String nombreArchivo, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        TransferenciaCustodia t = buscarTransferenciaActiva(idTransferencia);

        boolean esUbm = Objects.equals(operador.getRol(), 1);
        boolean esDirectorInvolucrado = false;
        if (Objects.equals(operador.getRol(), 4)) {
            Integer idUeOp = operador.getUnidadEducativa() != null ? operador.getUnidadEducativa().getIdUe() : null;
            Integer idOrig = t.getUeOrigen() != null ? t.getUeOrigen().getIdUe() : null;
            Integer idDest = t.getUeDestino() != null ? t.getUeDestino().getIdUe() : null;
            boolean esTitularOrig = t.getDirectorOrigen() != null
                    && Objects.equals(t.getDirectorOrigen().getIdUsuario(), operador.getIdUsuario());
            boolean esTitularDest = t.getDirectorDestino() != null
                    && Objects.equals(t.getDirectorDestino().getIdUsuario(), operador.getIdUsuario());
            boolean ueCoincide = idUeOp != null && (Objects.equals(idUeOp, idOrig) || Objects.equals(idUeOp, idDest));
            esDirectorInvolucrado = esTitularOrig || esTitularDest || ueCoincide;
        }

        if (!esUbm && !esDirectorInvolucrado) {
            throw new SecurityException(
                    "Acceso denegado: solo la UBM o los Directores de las Unidades Educativas involucradas pueden subir el acta firmada.");
        }

        if (Objects.equals(operador.getRol(), 4)
                && relevoCustodiaRepository != null
                && relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                        operador.getIdUsuario(), ESTADOS_RELEVO_ABIERTO)) {
            throw new IllegalStateException(
                    "Acceso restringido: en Modo Director Saliente no puede cargar actas de transferencias entre Unidades Educativas.");
        }

        if (ESTADO_RESPALDADA.equals(t.getEstadoActa()) && !esUbm) {
            throw new IllegalArgumentException(
                    "El acta firmada ya fue cargada. Solo la UBM puede reemplazar el documento.");
        }

        validarArchivoPdf(bytesPdf, nombreArchivo);

        LocalDateTime ahora = LocalDateTime.now();
        t.setActaFirmadaPdf(bytesPdf);
        t.setNombreArchivoPdf(nombreArchivo != null && !nombreArchivo.isBlank()
                ? nombreArchivo.trim() : t.getCodigoActa() + "_firmada.pdf");
        t.setUsuarioSubioActa(operador);
        t.setFechaSubidaActa(ahora);
        t.setEstadoActa(ESTADO_RESPALDADA);
        t.setUsuarioModificacion(operador.getIdUsuario());
        t.setFechaModificacion(ahora);

        TransferenciaCustodia actualizada = transferenciaRepository.save(t);

        // Sincronizar respaldo PDF sellado en todos los movimientos del lote en historial_movimientos
        List<HistorialMovimiento> movs = historialMovimientoRepository
                .findByIdTransferenciaOrderByIdMovimientoAsc(actualizada.getIdTransferencia());
        if (movs != null) {
            for (HistorialMovimiento m : movs) {
                m.setEstaSellado(true);
                m.setDocumentoRespaldoSellado(bytesPdf);
                historialMovimientoRepository.save(m);
            }
        }

        registrarBitacoraSeguro(
                operador.getIdUsuario(),
                "CARGA_ACTA_TRANSFERENCIA_UE",
                actualizada.getIdTransferencia(),
                String.format("Carga de acta firmada (%s) para transferencia %s: %s -> %s (%d bien(es))",
                        actualizada.getNombreArchivoPdf(),
                        actualizada.getCodigoActa(),
                        actualizada.getUeOrigen() != null ? actualizada.getUeOrigen().getNombreColegio() : "-",
                        actualizada.getUeDestino() != null ? actualizada.getUeDestino().getNombreColegio() : "-",
                        actualizada.getTotalActivos() != null ? actualizada.getTotalActivos() : 0));

        // Notificar a la otra parte (al otro Director y a la UBM si subió un Director)
        String nombreSubidor = formatearNombreUsuario(operador);
        if (!esUbm) {
            notificarSeguro(
                    null,
                    1,
                    "Acta Firmada Cargada — Transferencia " + t.getCodigoActa(),
                    String.format(
                            "El Director %s cargó el Acta Firmada PDF de la transferencia %s (%s -> %s). Estado: RESPALDADA.",
                            nombreSubidor, t.getCodigoActa(),
                            t.getUeOrigen() != null ? t.getUeOrigen().getNombreColegio() : "-",
                            t.getUeDestino() != null ? t.getUeDestino().getNombreColegio() : "-"));
        }

        if (t.getDirectorOrigen() != null
                && !Objects.equals(t.getDirectorOrigen().getIdUsuario(), operador.getIdUsuario())) {
            notificarSeguro(
                    t.getDirectorOrigen().getIdUsuario(),
                    4,
                    "Acta Firmada Respaldada — Transferencia " + t.getCodigoActa(),
                    String.format(
                            "%s cargó el Acta Firmada PDF de la transferencia %s (%s -> %s). Ya puede consultar el respaldo en Relevo de Custodia.",
                            nombreSubidor, t.getCodigoActa(),
                            t.getUeOrigen() != null ? t.getUeOrigen().getNombreColegio() : "-",
                            t.getUeDestino() != null ? t.getUeDestino().getNombreColegio() : "-"));
        }

        if (t.getDirectorDestino() != null
                && !Objects.equals(t.getDirectorDestino().getIdUsuario(), operador.getIdUsuario())) {
            notificarSeguro(
                    t.getDirectorDestino().getIdUsuario(),
                    4,
                    "Acta Firmada Respaldada — Transferencia " + t.getCodigoActa(),
                    String.format(
                            "%s cargó el Acta Firmada PDF de la transferencia %s (%s -> %s). Ya puede consultar el respaldo en Relevo de Custodia.",
                            nombreSubidor, t.getCodigoActa(),
                            t.getUeOrigen() != null ? t.getUeOrigen().getNombreColegio() : "-",
                            t.getUeDestino() != null ? t.getUeDestino().getNombreColegio() : "-"));
        }

        String rolMiUe = null;
        if (Objects.equals(operador.getRol(), 4) && operador.getUnidadEducativa() != null) {
            rolMiUe = Objects.equals(
                    t.getUeOrigen() != null ? t.getUeOrigen().getIdUe() : null,
                    operador.getUnidadEducativa().getIdUe()) ? "ORIGEN" : "DESTINO";
        }
        return mapearADto(actualizada, movs, rolMiUe, true);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] descargarActaFirmada(Integer idTransferencia, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        validarRolConsulta(operador);

        TransferenciaCustodia t = buscarTransferenciaActiva(idTransferencia);
        validarAccesoTransferencia(operador, t);

        if (!ESTADO_RESPALDADA.equals(t.getEstadoActa()) || t.getActaFirmadaPdf() == null || t.getActaFirmadaPdf().length == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "El acta firmada aún no ha sido cargada para la transferencia " + t.getCodigoActa() + ".");
        }
        return t.getActaFirmadaPdf();
    }

    // =========================================================================
    // HELPERS PRIVADOS
    // =========================================================================

    private Usuario resolverOperador(Integer idUsuarioOperador) {
        if (idUsuarioOperador == null) {
            throw new SecurityException("Acceso denegado: usuario operador no identificado.");
        }
        return usuarioRepository.findById(idUsuarioOperador)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new SecurityException("Acceso denegado: usuario operador no encontrado o inactivo."));
    }

    private void validarRolConsulta(Usuario operador) {
        if (operador.getRol() == null || !ROLES_CONSULTA.contains(operador.getRol())) {
            throw new SecurityException(
                    "Acceso denegado: su rol no está autorizado para acceder a Transferencias de Custodia entre U.E.");
        }
    }

    private TransferenciaCustodia buscarTransferenciaActiva(Integer idTransferencia) {
        if (idTransferencia == null) {
            throw new IllegalArgumentException("Debe indicar el identificador de la transferencia.");
        }
        return transferenciaRepository.findById(idTransferencia)
                .filter(t -> !Boolean.TRUE.equals(t.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la transferencia de custodia con ID: " + idTransferencia));
    }

    private String validarAccesoTransferencia(Usuario operador, TransferenciaCustodia t) {
        if (Objects.equals(operador.getRol(), 1) || Objects.equals(operador.getRol(), 3)) {
            return null;
        }
        Integer idUeOp = operador.getUnidadEducativa() != null ? operador.getUnidadEducativa().getIdUe() : null;
        Integer idOrig = t.getUeOrigen() != null ? t.getUeOrigen().getIdUe() : null;
        Integer idDest = t.getUeDestino() != null ? t.getUeDestino().getIdUe() : null;

        if (idUeOp != null && Objects.equals(idUeOp, idOrig)) {
            return "ORIGEN";
        }
        if (idUeOp != null && Objects.equals(idUeOp, idDest)) {
            return "DESTINO";
        }
        if (t.getDirectorOrigen() != null && Objects.equals(t.getDirectorOrigen().getIdUsuario(), operador.getIdUsuario())) {
            return "ORIGEN";
        }
        if (t.getDirectorDestino() != null && Objects.equals(t.getDirectorDestino().getIdUsuario(), operador.getIdUsuario())) {
            return "DESTINO";
        }
        throw new SecurityException(
                "Acceso denegado: no tiene jurisdicción sobre esta transferencia de custodia.");
    }

    private boolean perteneceActivoAUe(ActivoFijo activo, UnidadEducativa ueOrigen) {
        Ambiente amb = activo.getAmbiente();
        if (amb == null || ueOrigen == null) {
            return false;
        }
        if (amb.getUnidadEducativa() != null) {
            return Objects.equals(amb.getUnidadEducativa().getIdUe(), ueOrigen.getIdUe());
        }
        SieInfraestructura sie = amb.getSieInfraestructura();
        if (sie != null && sie.getUeResponsable() != null) {
            return Objects.equals(sie.getUeResponsable().getIdUe(), ueOrigen.getIdUe());
        }
        if (sie != null && ueOrigen.getSieInfraestructura() != null) {
            return Objects.equals(sie.getIdSieInfraestructura(), ueOrigen.getSieInfraestructura().getIdSieInfraestructura());
        }
        return false;
    }

    private String generarCodigoActaSecuencial() {
        String prefijo = "TRF-" + Year.now().getValue() + "-";
        long seq = transferenciaRepository.countByCodigoActaStartingWith(prefijo) + 1;
        String codigo = String.format("%s%04d", prefijo, seq);
        while (transferenciaRepository.existsByCodigoActa(codigo)) {
            seq++;
            codigo = String.format("%s%04d", prefijo, seq);
        }
        return codigo;
    }

    private void validarArchivoPdf(byte[] bytesPdf, String nombreArchivo) {
        if (bytesPdf == null || bytesPdf.length == 0) {
            throw new IllegalArgumentException("El archivo PDF del acta firmada está vacío (0 bytes).");
        }
        if (bytesPdf.length > MAX_PDF_BYTES) {
            throw new IllegalArgumentException("El archivo PDF supera el límite máximo permitido de 15 MB.");
        }
        if (nombreArchivo == null || !nombreArchivo.trim().toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("El documento debe tener extensión .pdf válida.");
        }
        if (bytesPdf.length < 5
                || bytesPdf[0] != '%'
                || bytesPdf[1] != 'P'
                || bytesPdf[2] != 'D'
                || bytesPdf[3] != 'F'
                || bytesPdf[4] != '-') {
            throw new IllegalArgumentException("El archivo cargado no es un PDF válido (cabecera %PDF- ausente).");
        }
    }

    private void registrarBitacoraSeguro(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario)
                    .accionRealizada(accion)
                    .tablaAfectada("transferencias_custodia")
                    .idRegistroAfectado(idRegistro)
                    .detalleCambio(detalle)
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo registrar evento de bitácora {} para transferencia {}: {}", accion, idRegistro, e.getMessage());
        }
    }

    private void notificarSeguro(Integer usuarioDestino, Integer rolDestino, String titulo, String mensaje) {
        if (notificacionService == null) {
            return;
        }
        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(usuarioDestino)
                    .rolDestino(rolDestino)
                    .tipoNotificacion(3)
                    .tituloAlerta(titulo)
                    .mensajeAlerta(mensaje)
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo emitir notificación secundaria de transferencia ({}): {}", titulo, e.getMessage());
        }
    }

    private TransferenciaCustodiaDTO mapearADto(
            TransferenciaCustodia t, List<HistorialMovimiento> movs, String rolMiUe, boolean incluirActivos) {
        List<TransferenciaCustodiaDTO.ActivoTransferidoDTO> activosDto = new ArrayList<>();
        if (incluirActivos && movs != null) {
            for (HistorialMovimiento m : movs) {
                ActivoFijo a = m.getActivoFijo();
                if (a == null) continue;
                CatalogoBien cat = a.getCatalogoBien();
                activosDto.add(TransferenciaCustodiaDTO.ActivoTransferidoDTO.builder()
                        .idActivo(a.getIdActivo())
                        .codigoPatrimonial(a.getCodigoPatrimonial())
                        .nombreBien(cat != null ? cat.getNombreBien() : "Bien Mueble")
                        .descripcion(cat != null ? cat.getDescripcion() : null)
                        .nombreCategoria(cat != null ? CatalogoActivoServiceImpl.formatearNombreCategoria(cat.getCategoria()) : null)
                        .estadoFisico(a.getEstadoFisico())
                        .nombreEstadoFisico(formatearEstadoFisico(a.getEstadoFisico()))
                        .nombreAmbienteOrigen(m.getAmbienteOrigen() != null ? m.getAmbienteOrigen().getNombreAmbiente() : null)
                        .build());
            }
        }

        return TransferenciaCustodiaDTO.builder()
                .idTransferencia(t.getIdTransferencia())
                .codigoActa(t.getCodigoActa())
                .fechaCreacion(t.getFechaCreacion())
                .idUeOrigen(t.getUeOrigen() != null ? t.getUeOrigen().getIdUe() : null)
                .nombreUeOrigen(t.getUeOrigen() != null ? t.getUeOrigen().getNombreColegio() : "-")
                .idDirectorOrigen(t.getDirectorOrigen() != null ? t.getDirectorOrigen().getIdUsuario() : null)
                .nombreDirectorOrigen(t.getDirectorOrigen() != null ? formatearNombreUsuario(t.getDirectorOrigen()) : "Sin Director Titular")
                .idUeDestino(t.getUeDestino() != null ? t.getUeDestino().getIdUe() : null)
                .nombreUeDestino(t.getUeDestino() != null ? t.getUeDestino().getNombreColegio() : "-")
                .idDirectorDestino(t.getDirectorDestino() != null ? t.getDirectorDestino().getIdUsuario() : null)
                .nombreDirectorDestino(t.getDirectorDestino() != null ? formatearNombreUsuario(t.getDirectorDestino()) : "-")
                .idAmbienteDestino(t.getAmbienteDestino() != null ? t.getAmbienteDestino().getIdAmbiente() : null)
                .nombreAmbienteDestino(t.getAmbienteDestino() != null ? t.getAmbienteDestino().getNombreAmbiente() : "-")
                .idUsuarioUbm(t.getUsuarioUbm() != null ? t.getUsuarioUbm().getIdUsuario() : null)
                .nombreUsuarioUbm(t.getUsuarioUbm() != null ? formatearNombreUsuario(t.getUsuarioUbm()) : "-")
                .motivo(t.getMotivo())
                .totalActivos(t.getTotalActivos())
                .estadoActa(t.getEstadoActa())
                .tieneActaFirmada(ESTADO_RESPALDADA.equals(t.getEstadoActa()) && t.getActaFirmadaPdf() != null && t.getActaFirmadaPdf().length > 0)
                .nombreArchivoPdf(t.getNombreArchivoPdf())
                .idUsuarioSubioActa(t.getUsuarioSubioActa() != null ? t.getUsuarioSubioActa().getIdUsuario() : null)
                .nombreUsuarioSubioActa(t.getUsuarioSubioActa() != null ? formatearNombreUsuario(t.getUsuarioSubioActa()) : null)
                .fechaSubidaActa(t.getFechaSubidaActa())
                .rolMiUe(rolMiUe)
                .activos(activosDto)
                .build();
    }

    private String formatearNombreUsuario(Usuario u) {
        if (u == null) return "-";
        String nom = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        return nom.isEmpty() ? ("Usuario #" + u.getIdUsuario()) : nom;
    }

    private String formatearEstadoFisico(Integer estado) {
        if (estado == null) return "N/A";
        return switch (estado) {
            case 1 -> "Bueno";
            case 2 -> "Regular";
            case 3 -> "Malo";
            case 4 -> "Irreparable";
            default -> "Estado " + estado;
        };
    }

    private boolean contieneTexto(String fuente, String q) {
        return fuente != null && fuente.toLowerCase().contains(q);
    }
}
