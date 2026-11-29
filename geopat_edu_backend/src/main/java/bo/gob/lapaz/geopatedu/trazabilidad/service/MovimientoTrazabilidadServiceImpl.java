package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.util.TrasladoActivoValidator;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ActivoRelevoResumenDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionAulaRequestDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionGpsCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ItemActivoInspeccionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.JurisdiccionUeDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.MonitoreoPlazoRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReasignacionMasivaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.RelevoCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TraspasoCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.UuidRecienteDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VerificacionUuidDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VistoBuenoDirectorDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DocumentoAdjuntoTramite;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MovimientoTrazabilidadServiceImpl implements MovimientoTrazabilidadService {

    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final DocumentoAdjuntoTramiteRepository documentoAdjuntoTramiteRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final AmbienteRepository ambienteRepository;
    private final SieInfraestructuraService sieInfraestructuraService;
    private final NotificacionService notificacionService;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final GeneradorPdfService generadorPdfService;
    private final DeclaracionJuradaRepository declaracionJuradaRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService resolutorCustodioService;
    private final ConceptoRepository conceptoRepository;
    private final TransferenciaCustodiaRepository transferenciaCustodiaRepository;

    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM",
            "OBSERVADO_RECHAZADO");

    public static final int ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR = 8;
    public static final int ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM = 9;
    private static final long MAX_PDF_BAJA_BYTES = 15L * 1024L * 1024L;
    private static final java.util.regex.Pattern PATRON_CORRELATIVO_BAJA = java.util.regex.Pattern
            .compile("^ACTA-BAJ-(\\d{4})-(\\d{5})");

    private Usuario validarOperadorTrasladoInterno(Integer idUsuario, boolean soloDirector) {
        if (idUsuario == null) {
            throw new SecurityException("Acceso denegado: debe especificar un usuario operador válido.");
        }
        Usuario operador = usuarioRepository.findById(idUsuario)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(
                        () -> new SecurityException("Acceso denegado: usuario operador no encontrado o inactivo."));
        Integer rol = operador.getRol();
        if (soloDirector) {
            if (!Objects.equals(rol, 4) && !Objects.equals(rol, 1)) {
                throw new SecurityException(
                        "Acceso denegado: solo el Director Titular (Rol 4) o el Administrador UBM (Rol 1) pueden autorizar o gestionar traslados internos.");
            }
        } else {
            if (!Objects.equals(rol, 4) && !Objects.equals(rol, 1)) {
                throw new SecurityException(
                        "Acceso denegado: únicamente un Director Titular de la infraestructura (Rol 4) o el Administrador UBM (Rol 1) pueden mover activos entre aulas.");
            }
        }
        return operador;
    }

    private UnidadEducativa resolverUeTitularDirector(Usuario director) {
        if (director == null || !Objects.equals(director.getRol(), 4)) {
            return null;
        }
        if (unidadEducativaRepository != null) {
            Optional<UnidadEducativa> ueTitular = unidadEducativaRepository
                    .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(director.getIdUsuario());
            if (ueTitular.isPresent()) {
                return ueTitular.get();
            }
        }
        UnidadEducativa ueUsuario = director.getUnidadEducativa();
        if (ueUsuario != null) {
            // Si la U.E. ya tiene otro director titular asignado, este usuario está en Modo
            // Saliente (no es titular)
            if (ueUsuario.getUsuarioDirectorTitularActual() != null
                    && !Objects.equals(ueUsuario.getUsuarioDirectorTitularActual(), director.getIdUsuario())) {
                return null;
            }
            return ueUsuario;
        }
        return null;
    }

    private void validarJurisdiccionInfraestructuraTraslado(Usuario operador, Ambiente origen, Ambiente destino) {
        if (operador == null || Objects.equals(operador.getRol(), 1)) {
            return; // Rol 1 (Admin UBM activo) habilitado en cualquier infraestructura
        }
        Integer idSieOrigen = resolverIdSieAmbiente(origen);
        Integer idSieDestino = resolverIdSieAmbiente(destino);
        Integer idSieTarget = idSieOrigen != null ? idSieOrigen : idSieDestino;

        UnidadEducativa ueTitular = resolverUeTitularDirector(operador);
        if (idSieTarget != null) {
            if (ueTitular == null) {
                throw new SecurityException(
                        "Acceso denegado: el Director no cuenta con titularidad activa en esta infraestructura escolar (Modo Saliente o sin asignación).");
            }
            Integer idSieDirector = (ueTitular.getSieInfraestructura() != null)
                    ? ueTitular.getSieInfraestructura().getIdSieInfraestructura()
                    : null;
            if (idSieDirector == null || !Objects.equals(idSieDirector, idSieTarget)) {
                throw new SecurityException(
                        "Acceso denegado: solo un Director Titular perteneciente a la misma infraestructura escolar (edificio) puede mover activos entre aulas.");
            }
        } else if (ueTitular == null && operador.getUnidadEducativa() != null
                && operador.getUnidadEducativa().getUsuarioDirectorTitularActual() != null
                && !Objects.equals(operador.getUnidadEducativa().getUsuarioDirectorTitularActual(),
                        operador.getIdUsuario())) {
            throw new SecurityException(
                    "Acceso denegado: el Director no cuenta con titularidad activa en esta Unidad Educativa (Modo Saliente).");
        }
    }

    private void validarSinRelevoAbiertoTrasladoInterno(Usuario operador, Ambiente origen, Ambiente destino) {
        if (relevoCustodiaRepository == null) {
            return;
        }
        java.util.LinkedHashSet<Integer> uesAfectadas = new java.util.LinkedHashSet<>();
        if (destino != null && destino.getUnidadEducativa() != null && destino.getUnidadEducativa().getIdUe() != null) {
            uesAfectadas.add(destino.getUnidadEducativa().getIdUe());
        }
        if (origen != null && origen.getUnidadEducativa() != null && origen.getUnidadEducativa().getIdUe() != null) {
            uesAfectadas.add(origen.getUnidadEducativa().getIdUe());
        }
        if (origen != null && origen.getSieInfraestructura() != null
                && origen.getSieInfraestructura().getUeResponsable() != null
                && origen.getSieInfraestructura().getUeResponsable().getIdUe() != null) {
            uesAfectadas.add(origen.getSieInfraestructura().getUeResponsable().getIdUe());
        }
        if (destino != null && destino.getSieInfraestructura() != null
                && destino.getSieInfraestructura().getUeResponsable() != null
                && destino.getSieInfraestructura().getUeResponsable().getIdUe() != null) {
            uesAfectadas.add(destino.getSieInfraestructura().getUeResponsable().getIdUe());
        }
        if (operador != null && operador.getUnidadEducativa() != null
                && operador.getUnidadEducativa().getIdUe() != null) {
            uesAfectadas.add(operador.getUnidadEducativa().getIdUe());
        }

        if (operador != null && Objects.equals(operador.getRol(), 4)) {
            for (Integer idUe : uesAfectadas) {
                if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                        idUe, operador.getIdUsuario(), ESTADOS_RELEVO_ABIERTO)) {
                    throw new IllegalStateException(
                            "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
                }
            }
        }

        for (Integer idUe : uesAfectadas) {
            if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(idUe, ESTADOS_RELEVO_ABIERTO)) {
                throw new IllegalStateException(
                        "Operación bloqueada: la Unidad Educativa tiene un proceso de Relevo de Custodia abierto y no se permiten traslados internos hasta su conclusión.");
            }
        }
    }

    private void validarAmbienteDestinoTrasladoInterno(Ambiente origen, Ambiente destino, Usuario operador) {
        if (destino == null || Boolean.TRUE.equals(destino.getMarcaBaja())) {
            throw new IllegalArgumentException("El ambiente de destino no existe o está dado de baja.");
        }
        if (origen != null && origen.getIdAmbiente() != null
                && Objects.equals(origen.getIdAmbiente(), destino.getIdAmbiente())) {
            throw new IllegalArgumentException(
                    "El ambiente de destino debe ser distinto al ambiente origen actual del activo.");
        }

        Integer idSieOrigen = resolverIdSieAmbiente(origen);
        Integer idSieDestino = resolverIdSieAmbiente(destino);
        if (idSieOrigen != null && idSieDestino != null && !Objects.equals(idSieOrigen, idSieDestino)) {
            throw new IllegalArgumentException(
                    "El ambiente de destino pertenece a otro edificio escolar (SIE). Para trasladar bienes entre predios utilice Transferencias entre U.E.");
        }

        if (destino.getTipoUso() != null && destino.getTipoUso() == 1) {
            if (destino.getUnidadEducativa() == null || destino.getUnidadEducativa().getIdUe() == null) {
                throw new IllegalArgumentException(
                        "El ambiente exclusivo destino no tiene una Unidad Educativa asignada.");
            }
            if (operador != null && operador.getRol() != null && (operador.getRol() == 4 || operador.getRol() == 5)) {
                Integer idUeOperador = operador.getUnidadEducativa() != null ? operador.getUnidadEducativa().getIdUe()
                        : null;
                if (idUeOperador == null && unidadEducativaRepository != null) {
                    idUeOperador = unidadEducativaRepository
                            .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(operador.getIdUsuario())
                            .map(UnidadEducativa::getIdUe).orElse(null);
                }
                if (idUeOperador != null && !Objects.equals(destino.getUnidadEducativa().getIdUe(), idUeOperador)) {
                    throw new SecurityException(
                            "Operación no autorizada: No puede trasladar activos a un ambiente exclusivo de otra Unidad Educativa.");
                }
            }
        }
    }

    private Integer resolverIdSieAmbiente(Ambiente amb) {
        if (amb == null)
            return null;
        if (amb.getSieInfraestructura() != null && amb.getSieInfraestructura().getIdSieInfraestructura() != null) {
            return amb.getSieInfraestructura().getIdSieInfraestructura();
        }
        if (amb.getUnidadEducativa() != null && amb.getUnidadEducativa().getSieInfraestructura() != null) {
            return amb.getUnidadEducativa().getSieInfraestructura().getIdSieInfraestructura();
        }
        return null;
    }

    private void registrarBitacoraTrasladoInterno(
            Integer idUsuario, String accion, HistorialMovimiento mov, ActivoFijo activo,
            Ambiente origen, Ambiente destino, String detalleExtra) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        String codPat = (activo != null && activo.getCodigoPatrimonial() != null)
                ? activo.getCodigoPatrimonial()
                : (activo != null ? "ID#" + activo.getIdActivo() : "N/A");
        String nomBien = (activo != null && activo.getCatalogoBien() != null
                && activo.getCatalogoBien().getNombreBien() != null)
                        ? activo.getCatalogoBien().getNombreBien()
                        : "Bien patrimonial";
        String nomOrig = (origen != null && origen.getNombreAmbiente() != null) ? origen.getNombreAmbiente()
                : "Sin origen";
        String nomDest = (destino != null && destino.getNombreAmbiente() != null) ? destino.getNombreAmbiente()
                : "Sin destino";
        String extra = (detalleExtra != null && !detalleExtra.isBlank()) ? " (" + detalleExtra.trim() + ")" : "";
        String detalle = String.format("%s — Bien %s (%s): %s -> %s%s", accion, codPat, nomBien, nomOrig, nomDest,
                extra);
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario)
                    .accionRealizada(accion)
                    .tablaAfectada("historial_movimientos")
                    .idRegistroAfectado(mov != null ? mov.getIdMovimiento() : null)
                    .detalleCambio(detalle)
                    .coordenadasGps(mov != null ? mov.getCoordenadasGps() : null)
                    .codigoUuidRespaldo(mov != null ? mov.getCodigoVerificacionUuid() : null)
                    .build());
        } catch (Exception ex) {
            log.warn("No se pudo registrar evento de bitácora {} para movimiento {}: {}",
                    accion, mov != null ? mov.getIdMovimiento() : null, ex.getMessage());
        }
    }

    private void notificarOtrosDirectoresInfraestructura(
            SieInfraestructura infra, Ambiente origen, Ambiente destino, ActivoFijo activo, Usuario ejecutor) {
        if (notificacionService == null || unidadEducativaRepository == null) {
            return;
        }
        Integer idSie = (infra != null && infra.getIdSieInfraestructura() != null)
                ? infra.getIdSieInfraestructura()
                : (resolverIdSieAmbiente(destino) != null ? resolverIdSieAmbiente(destino)
                        : resolverIdSieAmbiente(origen));
        if (idSie == null) {
            return;
        }

        List<UnidadEducativa> ues = unidadEducativaRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
        if (ues == null || ues.isEmpty()) {
            return;
        }

        Integer idEjecutor = ejecutor != null ? ejecutor.getIdUsuario() : null;
        String nombreEjecutor = ejecutor != null
                ? ((ejecutor.getNombres() != null ? ejecutor.getNombres() : "") + " " +
                        (ejecutor.getApellidos() != null ? ejecutor.getApellidos() : "")).trim()
                : "Autoridad Escolar";
        if (nombreEjecutor.isBlank()) {
            nombreEjecutor = "Usuario #" + idEjecutor;
        }

        String descBien = (activo != null)
                ? (activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial()
                        : ("ID#" + activo.getIdActivo()))
                        + (activo.getCatalogoBien() != null && activo.getCatalogoBien().getNombreBien() != null
                                ? " - " + activo.getCatalogoBien().getNombreBien()
                                : "")
                : "Bien patrimonial";
        String nomOrigen = (origen != null && origen.getNombreAmbiente() != null) ? origen.getNombreAmbiente()
                : "Sin aula origen";
        String nomDestino = (destino != null && destino.getNombreAmbiente() != null) ? destino.getNombreAmbiente()
                : "Aula destino";
        String nombreEdificio = (infra != null && infra.getNombreEdificio() != null
                && !infra.getNombreEdificio().isBlank())
                        ? infra.getNombreEdificio()
                        : ("Infraestructura SIE #" + idSie);

        Set<Integer> idsNotificados = new java.util.LinkedHashSet<>();
        for (UnidadEducativa ue : ues) {
            if (ue == null || Boolean.TRUE.equals(ue.getMarcaBaja())) {
                continue;
            }
            Integer idTitular = ue.getUsuarioDirectorTitularActual();
            if (idTitular != null && !Objects.equals(idTitular, idEjecutor)) {
                Usuario dirTitular = usuarioRepository != null ? usuarioRepository.findById(idTitular).orElse(null)
                        : null;
                boolean valido = dirTitular == null
                        || (!Boolean.TRUE.equals(dirTitular.getMarcaBaja()) && Objects.equals(dirTitular.getRol(), 4));
                if (valido) {
                    idsNotificados.add(idTitular);
                }
            }
            if (idTitular == null && usuarioRepository != null) {
                List<Usuario> directoresUe = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4,
                        ue.getIdUe());
                if (directoresUe != null) {
                    for (Usuario d : directoresUe) {
                        if (d != null && d.getIdUsuario() != null && !Objects.equals(d.getIdUsuario(), idEjecutor)) {
                            idsNotificados.add(d.getIdUsuario());
                        }
                    }
                }
            }
        }

        for (Integer idDestinoDir : idsNotificados) {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(idDestinoDir)
                    .tipoNotificacion(2)
                    .tituloAlerta("Movimiento entre Aulas en su Infraestructura")
                    .mensajeAlerta("[MOVIMIENTO ENTRE AULAS] " + nombreEjecutor + " movió el bien " + descBien
                            + " (" + nomOrigen + " → " + nomDestino + ") en " + nombreEdificio + ".")
                    .build());
        }
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO registrarInspeccionInSitu(InspeccionGpsCreateDTO dto) {
        log.info("Registrando inspección in situ para activo ID: {} por inspector ID: {}",
                dto.getIdActivo(), dto.getUsuarioInspector());

        ActivoFijo activo = activoFijoRepository.findById(dto.getIdActivo())
                .orElseThrow(
                        () -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + dto.getIdActivo()));

        Ambiente ambienteActual = activo.getAmbiente();
        SieInfraestructura infra = ambienteActual != null ? ambienteActual.getSieInfraestructura() : null;

        if (infra == null) {
            log.warn("El activo ID: {} no tiene edificio de infraestructura asociado", activo.getIdActivo());
            throw new IllegalStateException("El activo no tiene un edificio de infraestructura asignado");
        }

        // Validación Geofencing perimetral (HU-08)
        ValidacionGpsRequestDTO gpsReq = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(infra.getIdSieInfraestructura())
                .latitud(dto.getLatitud())
                .longitud(dto.getLongitud())
                .build();

        ValidacionGpsResponseDTO gpsResp = sieInfraestructuraService.validarPerimetroGps(gpsReq);
        if (!Boolean.TRUE.equals(gpsResp.getDentroDelPerimetro())) {
            log.warn(
                    "Discrepancia Geofencing: Inspector reportó coordenadas fuera del perímetro escolar ({}, {}) para activo {}",
                    dto.getLatitud(), dto.getLongitud(), activo.getCodigoPatrimonial());

            // Alerta transversal
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1) // Admin UBM
                    .tipoNotificacion(5) // Discrepancia Geofencing
                    .tituloAlerta("Discrepancia Geofencing en Inspección")
                    .mensajeAlerta("El activo " + activo.getCodigoPatrimonial()
                            + " reportó coordenadas fuera del perímetro escolar (" + dto.getLatitud() + ", "
                            + dto.getLongitud() + ")")
                    .build());

            throw new IllegalStateException("Coordenadas fuera del perímetro escolar autorizado");
        }

        // Regla: si el nuevo estado es 4 (Irreparable), fotografía obligatoria
        if (dto.getNuevoEstadoFisico() != null && dto.getNuevoEstadoFisico() == 4) {
            if (dto.getArchivoFotografia() == null || dto.getArchivoFotografia().length == 0) {
                log.warn("Inspección rechazada: se dictamina estado irreparable sin fotografía de respaldo");
                throw new IllegalArgumentException(
                        "La fotografía de respaldo es obligatoria cuando se dictamina estado físico irreparable");
            }
        }

        activo.setEstadoFisico(dto.getNuevoEstadoFisico());
        if (dto.getNuevoEstadoFisico() != null && dto.getNuevoEstadoFisico() == 4) {
            activo.setEsOperativo(false);
        } else if (dto.getEsOperativo() != null) {
            activo.setEsOperativo(dto.getEsOperativo());
        }
        activo.setFechaModificacion(LocalDateTime.now());
        activo.setUsuarioModificacion(dto.getUsuarioInspector());
        activoFijoRepository.save(activo);

        String uuid = UUID.randomUUID().toString();
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(8); // 8 = Inspección Física In Situ
        mov.setEstadoMovimiento(4); // 4 = Aprobado / Concluido
        mov.setUsuarioEmisor(dto.getUsuarioInspector());
        mov.setUsuarioAutorizador(dto.getUsuarioInspector());
        mov.setFechaAutorizacion(LocalDateTime.now());
        mov.setAmbienteOrigen(ambienteActual);
        mov.setAmbienteDestino(ambienteActual);
        mov.setCoordenadasGps(dto.getLatitud() + "," + dto.getLongitud());
        mov.setObservaciones(dto.getObservaciones());
        mov.setCodigoVerificacionUuid(uuid);
        mov.setFechaHoraMovimiento(LocalDateTime.now());

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

        boolean tieneFoto = (guardado.getEvidenciaFoto() != null && !guardado.getEvidenciaFoto().isBlank())
                || (dto.getArchivoFotografia() != null && dto.getArchivoFotografia().length > 0);

        // Bitácora inmutable
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioInspector())
                .accionRealizada("INSPECCION_GPS_ACTIVO_" + activo.getIdActivo())
                .codigoUuidRespaldo(uuid)
                .coordenadasGps(dto.getLatitud() + "," + dto.getLongitud())
                .build());

        log.info("Inspección in situ registrada exitosamente con UUID: {}", uuid);
        return mapToDTO(guardado, tieneFoto);
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO solicitarTrasladoAmbiente(TrasladoAmbienteCreateDTO dto) {
        log.info("Solicitando traslado de ambiente hacia ambiente ID: {}", dto.getIdAmbienteDestino());

        Usuario solicitante = validarOperadorTrasladoInterno(dto.getUsuarioSolicitante(), false);

        Ambiente destino = ambienteRepository.findById(dto.getIdAmbienteDestino())
                .filter(a -> !Boolean.TRUE.equals(a.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException(
                        "Ambiente de destino no encontrado o dado de baja con ID: " + dto.getIdAmbienteDestino()));

        List<Integer> ids = new ArrayList<>();
        if (dto.getIdsActivos() != null && !dto.getIdsActivos().isEmpty()) {
            ids.addAll(dto.getIdsActivos());
        } else if (dto.getIdActivo() != null) {
            ids.add(dto.getIdActivo());
        } else {
            throw new IllegalArgumentException("Debe especificar al menos un activo para el traslado");
        }

        validarSinRelevoAbiertoTrasladoInterno(solicitante, null, destino);

        HistorialMovimientoDTO ultimoDto = null;

        for (Integer idAct : ids) {
            ActivoFijo activo = activoFijoRepository.findById(idAct)
                    .orElseThrow(() -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + idAct));

            if (Boolean.TRUE.equals(activo.getMarcaBaja()) || Objects.equals(activo.getEstadoLegal(), 4)) {
                throw new IllegalArgumentException("No se puede mover un activo dado de baja (ID: " + idAct + ").");
            }

            Ambiente origen = activo.getAmbiente();
            validarSinRelevoAbiertoTrasladoInterno(solicitante, origen, destino);
            validarAmbienteDestinoTrasladoInterno(origen, destino, solicitante);
            validarJurisdiccionInfraestructuraTraslado(solicitante, origen, destino);

            // Regla HU-10: Congelamiento por baja y compatibilidad de nivel pedagogico
            TrasladoActivoValidator.validarTrasladoActivo(activo, destino, true);

            LocalDateTime ahora = LocalDateTime.now();
            String uuid = UUID.randomUUID().toString();
            String nomOrigen = (origen != null && origen.getNombreAmbiente() != null
                    && !origen.getNombreAmbiente().isBlank())
                            ? origen.getNombreAmbiente()
                            : "Sin ambiente origen";
            String nomDestino = (destino.getNombreAmbiente() != null && !destino.getNombreAmbiente().isBlank())
                    ? destino.getNombreAmbiente()
                    : "Ambiente destino";
            String rutaTexto = "Traslado interno: " + nomOrigen + " -> " + nomDestino;
            String obsUsuario = dto.getObservaciones() != null ? dto.getObservaciones().trim() : "";
            String obsFinal = obsUsuario.isEmpty()
                    ? rutaTexto
                    : (obsUsuario.contains("->") ? obsUsuario : rutaTexto + " | Motivo: " + obsUsuario);

            // Ejecución directa e inmediata (sin solicitud pendiente ni acta PDF)
            activo.setAmbiente(destino);
            Integer nuevoCustodio = resolutorCustodioService != null
                    ? resolutorCustodioService.resolverCustodioPorAmbiente(destino, activo.getUsuarioCustodio())
                    : activo.getUsuarioCustodio();
            if (nuevoCustodio != null && !Objects.equals(nuevoCustodio, activo.getUsuarioCustodio())) {
                activo.setUsuarioCustodio(nuevoCustodio);
            }
            activo.setFechaModificacion(ahora);
            activo.setUsuarioModificacion(solicitante.getIdUsuario());
            activoFijoRepository.save(activo);

            HistorialMovimiento mov = new HistorialMovimiento();
            mov.setActivoFijo(activo);
            mov.setTipoMovimiento(2); // 2 = Movimiento entre Aulas / Traslado de Ambiente
            mov.setEstadoMovimiento(4); // 4 = APROBADO_EJECUTADO (directo, sin flujo de permiso)
            mov.setAmbienteOrigen(origen);
            mov.setAmbienteDestino(destino);
            mov.setUsuarioEmisor(solicitante.getIdUsuario());
            if (nuevoCustodio != null && !Objects.equals(nuevoCustodio, solicitante.getIdUsuario())) {
                mov.setUsuarioReceptor(nuevoCustodio);
            }
            mov.setUsuarioAutorizador(solicitante.getIdUsuario());
            mov.setFechaHoraMovimiento(ahora);
            mov.setFechaAutorizacion(ahora);
            mov.setCoordenadasGps(dto.getCoordenadasGps());
            mov.setObservaciones(obsFinal);
            mov.setCodigoVerificacionUuid(uuid);
            mov.setEstaSellado(false);
            mov.setDocumentoRespaldoSellado(null);
            mov.setNroResolucionRespaldo(null);

            HistorialMovimiento guardado = historialMovimientoRepository.save(mov);
            log.info("Movimiento entre aulas ejecutado inmediatamente: {} -> {} por usuario ID {}",
                    nomOrigen, nomDestino, solicitante.getIdUsuario());

            // Notificar automáticamente a todos los demás Directores Titulares de la misma
            // infraestructura
            SieInfraestructura infraTarget = destino.getSieInfraestructura() != null
                    ? destino.getSieInfraestructura()
                    : (origen != null ? origen.getSieInfraestructura() : null);
            notificarOtrosDirectoresInfraestructura(infraTarget, origen, destino, activo, solicitante);

            registrarBitacoraTrasladoInterno(
                    solicitante.getIdUsuario(),
                    "TRASLADO_INTERNO_EJECUTADO",
                    guardado,
                    activo,
                    origen,
                    destino,
                    obsUsuario.isEmpty() ? null : obsUsuario);
            ultimoDto = mapToDTO(guardado, false);
        }

        return ultimoDto;
    }

    @Override
    @Transactional
    public List<HistorialMovimientoDTO> iniciarTraspasoCustodia(TraspasoCustodiaCreateDTO dto) {
        log.info("Iniciando traspaso de custodia para {} activos de usuario {} a usuario {}",
                dto.getIdsActivos() != null ? dto.getIdsActivos().size() : 0, dto.getUsuarioEmisor(),
                dto.getUsuarioReceptor());

        if (dto.getIdsActivos() == null || dto.getIdsActivos().isEmpty()) {
            throw new IllegalArgumentException("Debe seleccionar al menos un activo para el traspaso");
        }

        Usuario emisor = (dto.getUsuarioEmisor() != null)
                ? usuarioRepository.findById(dto.getUsuarioEmisor()).orElse(null)
                : null;

        List<HistorialMovimientoDTO> movimientosGenerados = new ArrayList<>();

        for (Integer idActivo : dto.getIdsActivos()) {
            ActivoFijo activo = activoFijoRepository.findById(idActivo)
                    .orElseThrow(() -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + idActivo));

            if (Boolean.TRUE.equals(activo.getMarcaBaja()) || Objects.equals(activo.getEstadoLegal(), 4)) {
                throw new IllegalArgumentException(
                        "El activo " + activo.getCodigoPatrimonial()
                                + " ya fue dado de baja definitiva y no puede incluirse en un traspaso de custodia.");
            }

            // Si el emisor es Rol 4 (Director), exigir estrictamente que sea el custodio
            // actual del bien
            if (emisor != null && emisor.getRol() != null && emisor.getRol() == 4) {
                if (!Objects.equals(activo.getUsuarioCustodio(), emisor.getIdUsuario())) {
                    throw new SecurityException(
                            "Acceso denegado: Solo el custodio actual del activo puede trasladarlo o transferir su custodia.");
                }
            }

            activo.setEstadoLegal(2); // 2 = Custodia Pendiente
            activo.setFechaModificacion(LocalDateTime.now());
            activo.setUsuarioModificacion(dto.getUsuarioEmisor());
            activoFijoRepository.save(activo);

            HistorialMovimiento mov = new HistorialMovimiento();
            mov.setActivoFijo(activo);
            mov.setTipoMovimiento(3); // 3 = Traspaso de Custodia
            mov.setEstadoMovimiento(1); // 1 = Pendiente de Aceptación
            mov.setUsuarioEmisor(dto.getUsuarioEmisor());
            mov.setUsuarioReceptor(dto.getUsuarioReceptor());
            mov.setAmbienteOrigen(activo.getAmbiente());
            mov.setCoordenadasGps(dto.getCoordenadasGps());
            mov.setObservaciones(dto.getObservaciones());
            mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
            mov.setFechaHoraMovimiento(LocalDateTime.now());

            HistorialMovimiento guardado = historialMovimientoRepository.save(mov);
            movimientosGenerados.add(mapToDTO(guardado, false));
        }

        // Notificar al receptor
        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .usuarioDestino(dto.getUsuarioReceptor())
                .tipoNotificacion(2)
                .tituloAlerta("Solicitud de Traspaso de Custodia")
                .mensajeAlerta("Ha recibido una solicitud de traspaso para " + dto.getIdsActivos().size()
                        + " bienes de inventario.")
                .build());

        log.info("Se generaron {} solicitudes de traspaso de custodia", movimientosGenerados.size());
        return movimientosGenerados;
    }

    @Override
    @Transactional
    public int ejecutarReasignacionMasivaUbm(ReasignacionMasivaUbmDTO dto) {
        log.info("Ejecutando reasignación masiva UBM en edificio ID: {} del usuario {} al usuario {}",
                dto.getIdSieInfraestructura(), dto.getUsuarioAnterior(), dto.getNuevoUsuarioCustodio());

        if (dto.getNroResolucionRespaldo() == null || dto.getNroResolucionRespaldo().isBlank()) {
            log.warn("Reasignación masiva denegada: falta número de resolución");
            throw new IllegalArgumentException(
                    "El número de resolución de respaldo es obligatorio para la reasignación masiva");
        }

        List<ActivoFijo> activosEdificio = activoFijoRepository
                .findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(dto.getIdSieInfraestructura());

        int reasignados = 0;
        for (ActivoFijo activo : activosEdificio) {
            if (Boolean.TRUE.equals(activo.getMarcaBaja()) || Objects.equals(activo.getEstadoLegal(), 4)) {
                continue;
            }
            if (Objects.equals(activo.getUsuarioCustodio(), dto.getUsuarioAnterior())) {
                activo.setUsuarioCustodio(dto.getNuevoUsuarioCustodio());
                activo.setEstadoLegal(1); // 1 = Activo
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(dto.getUsuarioAutorizadorUbm());
                activoFijoRepository.save(activo);

                HistorialMovimiento mov = new HistorialMovimiento();
                mov.setActivoFijo(activo);
                mov.setTipoMovimiento(5); // 5 = Reasignación Masiva UBM
                mov.setEstadoMovimiento(4); // 4 = Aprobado / Ejecutado
                mov.setUsuarioEmisor(dto.getUsuarioAnterior());
                mov.setUsuarioReceptor(dto.getNuevoUsuarioCustodio());
                mov.setUsuarioAutorizador(dto.getUsuarioAutorizadorUbm());
                mov.setNroResolucionRespaldo(dto.getNroResolucionRespaldo().trim());
                mov.setObservaciones(dto.getObservaciones());
                mov.setAmbienteOrigen(activo.getAmbiente());
                mov.setAmbienteDestino(activo.getAmbiente());
                mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
                mov.setFechaHoraMovimiento(LocalDateTime.now());
                mov.setFechaAutorizacion(LocalDateTime.now());
                if (dto.getDocumentoRespaldoSellado() != null && dto.getDocumentoRespaldoSellado().length > 0) {
                    mov.setDocumentoRespaldoSellado(dto.getDocumentoRespaldoSellado());
                    mov.setEstaSellado(true);
                } else {
                    mov.setEstaSellado(false);
                }
                historialMovimientoRepository.save(mov);

                reasignados++;
            }
        }

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioAutorizadorUbm())
                .accionRealizada("REASIGNACION_MASIVA_SIE_" + dto.getIdSieInfraestructura())
                .codigoUuidRespaldo(UUID.randomUUID().toString())
                .build());

        log.info("Reasignación masiva concluida. Total de bienes reasignados: {}", reasignados);
        return reasignados;
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO solicitarBajaActivo(SolicitudBajaCreateDTO dto) {
        log.info("Solicitando trámite de baja para activo ID: {} por usuario ID: {}",
                dto.getIdActivo(), dto.getUsuarioEmisor());

        if (dto.getArchivoFotografia() == null || dto.getArchivoFotografia().length == 0) {
            log.warn("Solicitud de baja rechazada: falta fotografía de respaldo técnico");
            throw new IllegalArgumentException(
                    "La fotografía de respaldo técnico es obligatoria para tramitar la baja del activo");
        }

        validarTipoBajaSiPresente(dto.getTipoBaja());

        ActivoFijo activo = activoFijoRepository.findById(dto.getIdActivo())
                .orElseThrow(
                        () -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + dto.getIdActivo()));

        if (activo.getEstadoLegal() != null && activo.getEstadoLegal() == 2) {
            String cod = activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial()
                    : String.valueOf(activo.getIdActivo());
            log.warn("Baja denegada: Activo {} en trámite transitorio de dotación/incorporación", cod);
            throw new IllegalStateException("No se puede solicitar baja: El activo " + cod
                    + " se encuentra en trámite transitorio de dotación/incorporación pendiente de validación final");
        }

        activo.setEstadoFisico(4); // 4 = Daño Grave / Irreparable
        activo.setEsOperativo(false);
        activo.setEstadoLegal(3); // 3 = Congelado por Pendiente Baja
        activo.setFechaModificacion(LocalDateTime.now());
        activo.setUsuarioModificacion(dto.getUsuarioEmisor());
        activoFijoRepository.save(activo);

        boolean esCustodioReal = Objects.equals(activo.getUsuarioCustodio(), dto.getUsuarioEmisor());
        int estadoMov = (esCustodioReal && dto.isEsDirectorCustodio()) ? 2 : 1; // 2 = VoBo Director, 1 = Pendiente
        String uuid = UUID.randomUUID().toString();

        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(6); // 6 = Solicitud de Baja
        mov.setEstadoMovimiento(estadoMov);
        mov.setUsuarioEmisor(dto.getUsuarioEmisor());
        mov.setAmbienteOrigen(activo.getAmbiente());
        mov.setCoordenadasGps(dto.getCoordenadasGps());
        mov.setObservaciones(dto.getObservaciones());
        mov.setTipoBaja(dto.getTipoBaja());
        mov.setCodigoVerificacionUuid(uuid);
        mov.setFechaHoraMovimiento(LocalDateTime.now());

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .rolDestino(1) // Admin UBM
                .tipoNotificacion(1) // Alerta de Baja / Daño
                .tituloAlerta("Solicitud de Baja por Daño Grave")
                .mensajeAlerta("Activo " + activo.getCodigoPatrimonial() + " reportado como irreparable.")
                .build());

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioEmisor())
                .accionRealizada("SOLICITUD_BAJA_ACTIVO_" + activo.getIdActivo())
                .codigoUuidRespaldo(uuid)
                .build());

        log.info("Solicitud de baja registrada con UUID: {}", uuid);
        return mapToDTO(guardado, true);
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO procesarAutorizacionMovimiento(Integer idMovimiento, ResolucionMovimientoDTO dto) {
        log.info("Procesando resolución para movimiento ID: {} por usuario ID: {}, aprobado: {}",
                idMovimiento, dto.getUsuarioAutorizador(), dto.isAprobado());

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento));

        ActivoFijo activo = mov.getActivoFijo();

        if (Objects.equals(mov.getTipoMovimiento(), 2)) {
            if (!Objects.equals(mov.getEstadoMovimiento(), 1)) {
                throw new IllegalStateException("El traslado interno ID " + idMovimiento
                        + " ya fue resuelto previamente y no puede volver a procesarse.");
            }
            Usuario autorizador = validarOperadorTrasladoInterno(dto.getUsuarioAutorizador(), true);
            Ambiente ambOrigenRef = (activo != null && activo.getAmbiente() != null)
                    ? activo.getAmbiente()
                    : mov.getAmbienteOrigen();
            Integer idUeActivo = (ambOrigenRef != null && ambOrigenRef.getUnidadEducativa() != null)
                    ? ambOrigenRef.getUnidadEducativa().getIdUe()
                    : null;
            boolean esCustodio = activo != null
                    && Objects.equals(activo.getUsuarioCustodio(), autorizador.getIdUsuario());
            boolean esTitularUe = esDirectorTitularDeLaUe(autorizador, idUeActivo,
                    ambOrigenRef != null ? ambOrigenRef.getUnidadEducativa() : null);
            if (!esCustodio && !esTitularUe) {
                throw new SecurityException(
                        "Acceso denegado: Solo el custodio actual del activo puede trasladarlo o transferir su custodia.");
            }
            validarSinRelevoAbiertoTrasladoInterno(autorizador, ambOrigenRef, mov.getAmbienteDestino());
            if (dto.isAprobado()) {
                validarAmbienteDestinoTrasladoInterno(ambOrigenRef, mov.getAmbienteDestino(), autorizador);
                TrasladoActivoValidator.validarTrasladoActivo(activo, mov.getAmbienteDestino(), true);
            }
        }

        mov.setUsuarioAutorizador(dto.getUsuarioAutorizador());
        mov.setFechaAutorizacion(LocalDateTime.now());
        mov.setNroResolucionRespaldo(dto.getNroResolucionRespaldo());
        mov.setObservaciones(dto.getObservaciones());

        if (dto.getDocumentoRespaldoSellado() != null && dto.getDocumentoRespaldoSellado().length > 0) {
            mov.setDocumentoRespaldoSellado(dto.getDocumentoRespaldoSellado());
            mov.setEstaSellado(true);
        }

        if (!dto.isAprobado()) {
            mov.setEstadoMovimiento(5); // 5 = Rechazado

            // Si estaba congelado o con custodia pendiente, restaurar a estado legal activo
            // (1)
            if (activo != null
                    && (Objects.equals(activo.getEstadoLegal(), 2) || Objects.equals(activo.getEstadoLegal(), 3))) {
                activo.setEstadoLegal(1);
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(dto.getUsuarioAutorizador());
                activoFijoRepository.save(activo);
            }
        } else {
            // APROBADO
            if (mov.getTipoMovimiento() == 2) {
                // Traslado de Ambiente (validaciones de rol, custodia, relevo, destino y estado
                // ya ejecutadas)
                if (activo != null) {
                    activo.setAmbiente(mov.getAmbienteDestino());
                    Integer nuevoCustodio = resolutorCustodioService != null
                            ? resolutorCustodioService.resolverCustodioPorAmbiente(mov.getAmbienteDestino(),
                                    activo.getUsuarioCustodio())
                            : activo.getUsuarioCustodio();
                    if (nuevoCustodio != null && !Objects.equals(nuevoCustodio, activo.getUsuarioCustodio())) {
                        activo.setUsuarioCustodio(nuevoCustodio);
                        mov.setUsuarioReceptor(nuevoCustodio);
                    }
                    activo.setFechaModificacion(LocalDateTime.now());
                    activo.setUsuarioModificacion(dto.getUsuarioAutorizador());
                    activoFijoRepository.save(activo);
                }
                mov.setEstadoMovimiento(4); // 4 = Aprobado / Ejecutado

                // Si es ambiente compartido (tipoUso == 2), notificar a directores
                // co-habitantes del predio escolar
                Ambiente dest = mov.getAmbienteDestino();
                Ambiente orig = mov.getAmbienteOrigen();
                SieInfraestructura infraAut = (dest != null && dest.getSieInfraestructura() != null)
                        ? dest.getSieInfraestructura()
                        : (orig != null ? orig.getSieInfraestructura() : null);
                Usuario ejecutorAut = (usuarioRepository != null && dto.getUsuarioAutorizador() != null)
                        ? usuarioRepository.findById(dto.getUsuarioAutorizador()).orElse(null)
                        : null;
                notificarOtrosDirectoresInfraestructura(infraAut, orig, dest, activo, ejecutorAut);
            } else if (mov.getTipoMovimiento() == 3 || mov.getTipoMovimiento() == 4) {
                // Traspaso de Custodia
                if (activo != null) {
                    activo.setUsuarioCustodio(mov.getUsuarioReceptor());
                    activo.setEstadoLegal(1); // 1 = Activo
                    activo.setFechaModificacion(LocalDateTime.now());
                    activo.setUsuarioModificacion(dto.getUsuarioAutorizador());
                    activoFijoRepository.save(activo);
                }
                mov.setEstadoMovimiento(4);
            } else if (mov.getTipoMovimiento() == 6) {
                // Baja
                if (dto.getNuevoEstadoMovimiento() != null && dto.getNuevoEstadoMovimiento() == 4) {
                    // Aprobación definitiva UBM
                    if (dto.getNroResolucionRespaldo() == null || dto.getNroResolucionRespaldo().isBlank()) {
                        log.warn("Resolución de baja denegada: falta número de resolución");
                        throw new IllegalArgumentException(
                                "El número de resolución de respaldo es obligatorio para dictaminar la baja definitiva");
                    }
                    if (activo != null) {
                        activo.setEstadoLegal(4); // 4 = Baja Definitiva
                        activo.setEstadoFisico(4); // 4 = Irreparable
                        activo.setEsOperativo(false);
                        activo.setMarcaBaja(true);
                        if (dto.getUsuarioAutorizador() != null) {
                            // Desvincular Director custodio respetando restricción NOT NULL en usuario_custodio
                            activo.setUsuarioCustodio(dto.getUsuarioAutorizador());
                        }
                        if (mov.getTipoBaja() != null) {
                            activo.setTipoBaja(mov.getTipoBaja());
                        }
                        activo.setFechaModificacion(LocalDateTime.now());
                        activo.setUsuarioModificacion(dto.getUsuarioAutorizador());
                        activoFijoRepository.save(activo);
                    }
                    mov.setEstadoMovimiento(4);
                } else if (dto.getNuevoEstadoMovimiento() != null) {
                    mov.setEstadoMovimiento(dto.getNuevoEstadoMovimiento());
                }
            } else {
                mov.setEstadoMovimiento(dto.getNuevoEstadoMovimiento() != null ? dto.getNuevoEstadoMovimiento() : 4);
            }
        }

        HistorialMovimiento actualizado = historialMovimientoRepository.save(mov);
        ResumenAdjuntosMovimiento resumen = cargarResumenAdjuntos(idMovimiento);
        boolean tieneFoto = tieneEvidenciaFotografica(actualizado, resumen);
        log.info("Movimiento ID {} actualizado con nuevo estado: {}", idMovimiento, actualizado.getEstadoMovimiento());

        // Bitácora y notificación automática a Secretaría en Traslados Internos
        // (tipoMovimiento == 2)
        if (Objects.equals(mov.getTipoMovimiento(), 2)) {
            String extraDetalle = (!dto.isAprobado() && dto.getObservaciones() != null
                    && !dto.getObservaciones().isBlank())
                            ? "Motivo: " + dto.getObservaciones().trim()
                            : null;
            registrarBitacoraTrasladoInterno(
                    dto.getUsuarioAutorizador(),
                    dto.isAprobado() ? "APROBACION_TRASLADO_INTERNO" : "RECHAZO_TRASLADO_INTERNO",
                    actualizado,
                    activo,
                    mov.getAmbienteOrigen(),
                    mov.getAmbienteDestino(),
                    extraDetalle);

            if (notificacionService != null && mov.getUsuarioEmisor() != null
                    && !Objects.equals(mov.getUsuarioEmisor(), dto.getUsuarioAutorizador())) {
                String decision = dto.isAprobado() ? "aprobada y ejecutada" : "rechazada";
                String motivoTxt = (!dto.isAprobado() && dto.getObservaciones() != null
                        && !dto.getObservaciones().isBlank())
                                ? " Motivo: " + dto.getObservaciones().trim()
                                : "";
                String nomOrig = mov.getAmbienteOrigen() != null ? mov.getAmbienteOrigen().getNombreAmbiente()
                        : "Origen";
                String nomDest = mov.getAmbienteDestino() != null ? mov.getAmbienteDestino().getNombreAmbiente()
                        : "Destino";
                try {
                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                            .usuarioDestino(mov.getUsuarioEmisor())
                            .tipoNotificacion(dto.isAprobado() ? 2 : 1)
                            .tituloAlerta(dto.isAprobado() ? "Traslado Interno Aprobado" : "Traslado Interno Rechazado")
                            .mensajeAlerta("Su solicitud de traslado interno del activo "
                                    + (activo != null && activo.getCodigoPatrimonial() != null
                                            ? activo.getCodigoPatrimonial()
                                            : "#" + mov.getIdMovimiento())
                                    + " (" + nomOrig + " -> " + nomDest + ") fue " + decision + " por el Director."
                                    + motivoTxt)
                            .build());
                } catch (Exception ex) {
                    log.warn("No se pudo enviar notificación a Secretaría sobre traslado interno: {}", ex.getMessage());
                }
            }
        }

        // Notificación automática al Director solicitante sobre la resolución de la UBM
        if (mov.getTipoMovimiento() != null
                && (mov.getTipoMovimiento() == 6 || mov.getTipoMovimiento() == 3 || mov.getTipoMovimiento() == 4)) {
            Integer solicitante = mov.getUsuarioEmisor();
            if (solicitante != null) {
                String tipoStr = mov.getTipoMovimiento() == 6 ? "baja definitiva" : "traspaso de custodia";
                String estadoStr = dto.isAprobado() ? "aprobada" : "observada/rechazada";
                String obs = (dto.getObservaciones() != null && !dto.getObservaciones().isBlank())
                        ? " Obs: " + dto.getObservaciones()
                        : "";
                try {
                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                            .usuarioDestino(solicitante)
                            .tipoNotificacion(dto.isAprobado() ? 3 : 1)
                            .tituloAlerta("Resolución UBM: Solicitud " + estadoStr)
                            .mensajeAlerta("Su solicitud de " + tipoStr + " para el activo " +
                                    (activo != null ? activo.getCodigoPatrimonial() : "") + " fue " + estadoStr
                                    + " por la UBM." + obs)
                            .build());
                } catch (Exception ex) {
                    log.warn("No se pudo enviar notificación de resolución UBM: {}", ex.getMessage());
                }
            }
        }

        return mapToDTO(actualizado, tieneFoto, resumen);
    }

    private byte[] decodificarActaDotacionBase64(HistorialMovimiento mov) {
        if (mov == null || !Objects.equals(mov.getTipoMovimiento(), 1)) {
            return null;
        }
        ActivoFijo act = mov.getActivoFijo();
        if (act == null || act.getSolicitudDotacion() == null) {
            return null;
        }
        String base64 = act.getSolicitudDotacion().getActaFirmadaBase64();
        if (base64 == null || base64.isBlank()) {
            return null;
        }
        String raw = base64.trim();
        if (raw.startsWith("data:") && raw.contains(";base64,")) {
            raw = raw.substring(raw.indexOf(";base64,") + 8);
        }
        try {
            byte[] decoded = java.util.Base64.getDecoder().decode(raw);
            return decoded.length > 0 ? decoded : null;
        } catch (IllegalArgumentException e) {
            log.warn("No se pudo decodificar actaFirmadaBase64 de la dotación vinculada al movimiento {}: {}",
                    mov.getIdMovimiento(), e.getMessage());
            return null;
        }
    }

    private boolean tieneActaDotacionFallback(HistorialMovimiento mov) {
        if (mov == null || !Objects.equals(mov.getTipoMovimiento(), 1)) {
            return false;
        }
        ActivoFijo act = mov.getActivoFijo();
        if (act == null || act.getSolicitudDotacion() == null) {
            return false;
        }
        String base64 = act.getSolicitudDotacion().getActaFirmadaBase64();
        return base64 != null && !base64.isBlank();
    }

    private boolean tieneActaTransferenciaFallback(HistorialMovimiento mov) {
        byte[] pdf = obtenerActaTransferenciaFallback(mov);
        return pdf != null && pdf.length > 0;
    }

    private byte[] obtenerActaTransferenciaFallback(HistorialMovimiento mov) {
        if (mov == null || !Objects.equals(mov.getTipoMovimiento(), 9)
                || mov.getIdTransferencia() == null
                || transferenciaCustodiaRepository == null) {
            return null;
        }
        return transferenciaCustodiaRepository.findById(mov.getIdTransferencia())
                .filter(t -> !Boolean.TRUE.equals(t.getMarcaBaja()))
                .map(TransferenciaCustodia::getActaFirmadaPdf)
                .filter(bytes -> bytes != null && bytes.length > 0)
                .orElse(null);
    }

    private static final long MAX_TAMANO_ACTA_RELEVO_BYTES = 15L * 1024L * 1024L;

    private Optional<HistorialMovimiento> buscarMovimientoRelevoSeguro(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return historialMovimientoRepository.findById(id)
                .filter(m -> Objects.equals(m.getTipoMovimiento(), 3));
    }

    private void validarPdfActaRelevo(byte[] bytesFirmados) {
        if (bytesFirmados == null || bytesFirmados.length == 0) {
            throw new IllegalArgumentException("El archivo PDF firmado y sellado es obligatorio");
        }
        if (bytesFirmados.length > MAX_TAMANO_ACTA_RELEVO_BYTES) {
            throw new IllegalArgumentException("El archivo PDF excede el tamaño máximo permitido de 15 MB");
        }
        if (bytesFirmados.length < 5
                || bytesFirmados[0] != '%'
                || bytesFirmados[1] != 'P'
                || bytesFirmados[2] != 'D'
                || bytesFirmados[3] != 'F'
                || bytesFirmados[4] != '-') {
            throw new IllegalArgumentException("El archivo adjunto debe ser un documento PDF válido (cabecera %PDF-)");
        }
    }

    private byte[] normalizarBytesPdf(byte[] raw) {
        if (raw == null || raw.length == 0) {
            return null;
        }
        if (raw.length >= 5
                && raw[0] == '%'
                && raw[1] == 'P'
                && raw[2] == 'D'
                && raw[3] == 'F'
                && raw[4] == '-') {
            return raw;
        }
        try {
            String texto = new String(raw, java.nio.charset.StandardCharsets.UTF_8).trim();
            int commaIdx = texto.indexOf(',');
            if (texto.startsWith("data:") && commaIdx >= 0) {
                texto = texto.substring(commaIdx + 1);
            }
            String limpio = texto.replaceAll("\\s+", "");
            if (!limpio.isEmpty()) {
                byte[] dec = java.util.Base64.getDecoder().decode(limpio);
                if (dec.length >= 5 && dec[0] == '%' && dec[1] == 'P' && dec[2] == 'D' && dec[3] == 'F'
                        && dec[4] == '-') {
                    return dec;
                }
            }
        } catch (Exception ignored) {
            // Devolver los bytes originales para que la validación mágica informe el error
        }
        return raw;
    }

    private byte[] decodificarPdfBase64Obligatorio(String base64, String mensajeFaltante) {
        if (base64 == null || base64.isBlank()) {
            throw new IllegalArgumentException(mensajeFaltante);
        }
        String limpio = base64.trim();
        int commaIdx = limpio.indexOf(',');
        if (limpio.startsWith("data:") && commaIdx >= 0) {
            limpio = limpio.substring(commaIdx + 1);
        }
        limpio = limpio.replaceAll("\\s+", "");
        byte[] bytes;
        try {
            bytes = java.util.Base64.getDecoder().decode(limpio);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El archivo PDF contrafirmado no tiene un formato Base64 válido.");
        }
        validarPdfActaRelevo(bytes);
        return bytes;
    }

    private List<ActivoFijo> resolverActivosParaRelevo(RelevoCustodia rel) {
        if (rel == null || rel.getUnidadEducativa() == null) {
            return List.of();
        }
        UnidadEducativa ue = rel.getUnidadEducativa();
        SieInfraestructura infra = ue.getSieInfraestructura();
        int tipoAlcance = rel.getTipoAlcance() != null ? rel.getTipoAlcance() : 1;
        Integer salienteId = rel.getDirectorSaliente() != null ? rel.getDirectorSaliente().getIdUsuario() : null;

        Integer entranteId = rel.getDirectorEntrante() != null ? rel.getDirectorEntrante().getIdUsuario() : null;
        boolean esAprobadoFinal = "APROBADO_FINAL".equalsIgnoreCase(rel.getEstadoRelevo());

        List<ActivoFijo> candidatos = new ArrayList<>();
        if (tipoAlcance == 2) {
            if (infra != null) {
                List<ActivoFijo> comp = activoFijoRepository
                        .findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura());
                if (comp != null)
                    candidatos.addAll(comp);
            }
        } else {
            List<ActivoFijo> excl = activoFijoRepository.findActivosExclusivosPorUe(ue.getIdUe());
            if (excl != null)
                candidatos.addAll(excl);
            if (infra != null) {
                List<ActivoFijo> comp = activoFijoRepository
                        .findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura());
                if (comp != null) {
                    Integer custodioReferencia = esAprobadoFinal ? entranteId : salienteId;
                    for (ActivoFijo a : comp) {
                        if (a == null)
                            continue;
                        if (tipoAlcance == 3) {
                            // Para UE responsable: incluir bienes compartidos sin custodio o bajo custodia
                            // de su director
                            // (sin absorber bienes de otros turnos cuyo custodio explícito sea otro
                            // director)
                            if (custodioReferencia == null
                                    || a.getUsuarioCustodio() == null
                                    || Objects.equals(a.getUsuarioCustodio(), custodioReferencia)) {
                                candidatos.add(a);
                            }
                        } else if (custodioReferencia != null
                                && Objects.equals(a.getUsuarioCustodio(), custodioReferencia)) {
                            // Para UE concurrente (ej. Turno Tarde): incluir sus bienes dotados en aulas
                            // compartidas
                            candidatos.add(a);
                        }
                    }
                }
            }
        }

        // Respaldo adicional si los activos exclusivos de la UE están vinculados al
        // ambiente de la UE bajo custodia del saliente
        if (candidatos.isEmpty() && salienteId != null && activoFijoRepository != null) {
            List<ActivoFijo> porCustodio = activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(salienteId);
            if (porCustodio != null) {
                for (ActivoFijo a : porCustodio) {
                    if (a != null && a.getAmbiente() != null && a.getAmbiente().getUnidadEducativa() != null
                            && Objects.equals(a.getAmbiente().getUnidadEducativa().getIdUe(), ue.getIdUe())) {
                        candidatos.add(a);
                    }
                }
            }
        }

        Set<Integer> idsVistos = new HashSet<>();
        List<ActivoFijo> activosVigentesAlcance = new ArrayList<>();
        for (ActivoFijo a : candidatos) {
            if (a == null || Boolean.TRUE.equals(a.getMarcaBaja()) || Objects.equals(a.getEstadoLegal(), 4)) {
                continue;
            }
            if (a.getIdActivo() == null || idsVistos.add(a.getIdActivo())) {
                activosVigentesAlcance.add(a);
            }
        }

        boolean incluirSinFiltroCustodio = "APROBADO_FINAL".equalsIgnoreCase(rel.getEstadoRelevo());
        if (incluirSinFiltroCustodio || salienteId == null) {
            return activosVigentesAlcance;
        }

        List<ActivoFijo> filtradosPorSaliente = new ArrayList<>();
        for (ActivoFijo a : activosVigentesAlcance) {
            if (a.getUsuarioCustodio() == null || Objects.equals(a.getUsuarioCustodio(), salienteId)) {
                filtradosPorSaliente.add(a);
            }
        }
        // Evitar conteo erróneo "0 BIENES" cuando la UE posee activos vigentes en su
        // alcance pero el custodio fue migrado o difiere
        return filtradosPorSaliente.isEmpty() ? activosVigentesAlcance : filtradosPorSaliente;
    }

    private boolean coincidenDirectores(HistorialMovimiento mov, RelevoCustodia rel) {
        if (mov == null || rel == null) {
            return false;
        }
        Integer salRel = rel.getDirectorSaliente() != null ? rel.getDirectorSaliente().getIdUsuario() : null;
        Integer entRel = rel.getDirectorEntrante() != null ? rel.getDirectorEntrante().getIdUsuario() : null;
        boolean salOk = mov.getUsuarioEmisor() == null || Objects.equals(mov.getUsuarioEmisor(), salRel);
        boolean entOk = mov.getUsuarioReceptor() == null || Objects.equals(mov.getUsuarioReceptor(), entRel);
        return salOk && entOk;
    }

    private boolean esParticipanteEnRelevo(Integer idUsuarioOperador, RelevoCustodia rel) {
        if (idUsuarioOperador == null || rel == null) {
            return false;
        }
        Integer salId = rel.getDirectorSaliente() != null ? rel.getDirectorSaliente().getIdUsuario() : null;
        Integer entId = rel.getDirectorEntrante() != null ? rel.getDirectorEntrante().getIdUsuario() : null;
        Integer titId = rel.getUnidadEducativa() != null ? rel.getUnidadEducativa().getUsuarioDirectorTitularActual()
                : null;
        return Objects.equals(idUsuarioOperador, salId)
                || Objects.equals(idUsuarioOperador, entId)
                || (titId != null && Objects.equals(idUsuarioOperador, titId));
    }

    private Optional<RelevoCustodia> buscarRelevoAsociado(Integer idMovimiento, HistorialMovimiento cabecera,
            List<String> estados) {
        if (cabecera == null) {
            return relevoCustodiaRepository.findById(idMovimiento);
        }
        Optional<RelevoCustodia> porId = relevoCustodiaRepository.findById(idMovimiento)
                .filter(rel -> coincidenDirectores(cabecera, rel));
        if (porId.isPresent()) {
            return porId;
        }
        UnidadEducativa ueRel = null;
        if (cabecera.getActivoFijo() != null && cabecera.getActivoFijo().getAmbiente() != null) {
            ueRel = cabecera.getActivoFijo().getAmbiente().getUnidadEducativa();
        }
        if (ueRel != null) {
            Optional<RelevoCustodia> porUe = relevoCustodiaRepository
                    .findFirstByUnidadEducativa_IdUeAndEstadoRelevoInOrderByFechaInicioProcesoDesc(ueRel.getIdUe(),
                            estados);
            if (porUe.isPresent()) {
                return porUe;
            }
        }
        if (cabecera.getUsuarioEmisor() != null) {
            return relevoCustodiaRepository.findFirstByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                    cabecera.getUsuarioEmisor(), estados);
        }
        return Optional.empty();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerActaFirmadaRelevo(Integer idRelevoOMovimiento, Integer idUsuarioSolicitante) {
        log.info("Descargando acta firmada/sellada de relevo ID: {} (solicitante: {})", idRelevoOMovimiento,
                idUsuarioSolicitante);
        if (idRelevoOMovimiento == null) {
            throw new IllegalArgumentException("El ID del relevo es obligatorio.");
        }

        Optional<RelevoCustodia> relevoPorId = relevoCustodiaRepository != null
                ? relevoCustodiaRepository.findById(idRelevoOMovimiento)
                : Optional.empty();
        Optional<HistorialMovimiento> movOpt = buscarMovimientoRelevoSeguro(idRelevoOMovimiento);

        RelevoCustodia relevo = null;
        HistorialMovimiento cabecera = null;

        // Priorizar siempre relevos_custodia cuando existe ese ID para evitar colisión
        // con historial_movimientos ajenos
        if (relevoPorId.isPresent()) {
            relevo = relevoPorId.get();
            if (movOpt.isPresent() && coincidenDirectores(movOpt.get(), relevo)) {
                cabecera = movOpt.get();
            }
        } else if (movOpt.isPresent()) {
            cabecera = movOpt.get();
            relevo = buscarRelevoAsociado(
                    idRelevoOMovimiento,
                    cabecera,
                    List.of("EN_VALIDACION_UBM", "APROBADO_FINAL", "OBSERVADO_RECHAZADO", "PENDIENTE_FIRMA"))
                    .orElse(null);
        }

        if (relevo == null && cabecera == null) {
            throw new IllegalArgumentException(
                    "Expediente de relevo de custodia no encontrado con ID: " + idRelevoOMovimiento);
        }

        // Validación RBAC: solo Administrador UBM (Rol 1) o directores participantes
        // del relevo (Saliente, Entrante o Titular de la U.E.)
        if (idUsuarioSolicitante != null && usuarioRepository != null) {
            Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante).orElse(null);
            if (solicitante == null || Boolean.TRUE.equals(solicitante.getMarcaBaja())) {
                throw new SecurityException("Acceso denegado: usuario no autorizado o inactivo.");
            }
            boolean esAdminUbm = Objects.equals(solicitante.getRol(), 1);
            boolean esParticipante = (relevo != null && esParticipanteEnRelevo(idUsuarioSolicitante, relevo))
                    || (cabecera != null && (Objects.equals(idUsuarioSolicitante, cabecera.getUsuarioEmisor())
                            || Objects.equals(idUsuarioSolicitante, cabecera.getUsuarioReceptor())));
            if (!esAdminUbm && !esParticipante) {
                throw new SecurityException(
                        "Acceso denegado: solo el Administrador UBM o los directores participantes pueden descargar el acta sellada del relevo.");
            }
        }

        // 1. Leer primero desde relevos_custodia.documento_acta
        if (relevo != null && relevo.getDocumentoActa() != null && relevo.getDocumentoActa().length > 0) {
            byte[] norm = normalizarBytesPdf(relevo.getDocumentoActa());
            if (norm != null && norm.length > 0) {
                return norm;
            }
        }

        // 2. Respaldo desde historial_movimientos asociado al relevo
        if (cabecera != null) {
            if (cabecera.getDocumentoRespaldoSellado() != null && cabecera.getDocumentoRespaldoSellado().length > 0) {
                byte[] norm = normalizarBytesPdf(cabecera.getDocumentoRespaldoSellado());
                if (norm != null && norm.length > 0) {
                    return norm;
                }
            }
            if (cabecera.getCodigoVerificacionUuid() != null) {
                List<HistorialMovimiento> grupo = historialMovimientoRepository
                        .findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc(
                                cabecera.getCodigoVerificacionUuid());
                if (grupo != null) {
                    for (HistorialMovimiento m : grupo) {
                        if (m.getDocumentoRespaldoSellado() != null && m.getDocumentoRespaldoSellado().length > 0) {
                            byte[] norm = normalizarBytesPdf(m.getDocumentoRespaldoSellado());
                            if (norm != null && norm.length > 0) {
                                return norm;
                            }
                        }
                    }
                }
            }
        }

        throw new IllegalArgumentException("El expediente de relevo no cuenta con un acta firmada cargada todavía.");
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] obtenerDocumentoSelladoMovimiento(Integer idMovimiento) {
        log.info("Descargando documento de respaldo sellado para movimiento ID: {}", idMovimiento);
        Optional<HistorialMovimiento> movOpt = historialMovimientoRepository.findById(idMovimiento);

        if (movOpt.isPresent()) {
            HistorialMovimiento mov = movOpt.get();

            if (Boolean.TRUE.equals(mov.getEstaSellado())
                    && mov.getDocumentoRespaldoSellado() != null
                    && mov.getDocumentoRespaldoSellado().length > 0) {
                return mov.getDocumentoRespaldoSellado();
            }

            byte[] actaDotacionFallback = decodificarActaDotacionBase64(mov);
            if (actaDotacionFallback != null && actaDotacionFallback.length > 0) {
                return actaDotacionFallback;
            }

            byte[] actaTransferenciaFallback = obtenerActaTransferenciaFallback(mov);
            if (actaTransferenciaFallback != null && actaTransferenciaFallback.length > 0) {
                return actaTransferenciaFallback;
            }

            if (Objects.equals(mov.getTipoMovimiento(), 3)) {
                Optional<RelevoCustodia> relAsociado = buscarRelevoAsociado(
                        idMovimiento, mov,
                        List.of("EN_VALIDACION_UBM", "APROBADO_FINAL", "OBSERVADO_RECHAZADO", "PENDIENTE_FIRMA"));
                if (relAsociado.isPresent()
                        && relAsociado.get().getDocumentoActa() != null
                        && relAsociado.get().getDocumentoActa().length > 0) {
                    return relAsociado.get().getDocumentoActa();
                }
            } else if (relevoCustodiaRepository != null) {
                Optional<RelevoCustodia> relFallback = relevoCustodiaRepository.findById(idMovimiento);
                if (relFallback.isPresent()
                        && relFallback.get().getDocumentoActa() != null
                        && relFallback.get().getDocumentoActa().length > 0) {
                    return relFallback.get().getDocumentoActa();
                }
            }

            log.warn("Movimiento ID {} no tiene documento de respaldo sellado", idMovimiento);
            throw new IllegalArgumentException("El movimiento no cuenta con documento de respaldo sellado");
        }

        if (relevoCustodiaRepository != null) {
            Optional<RelevoCustodia> relOpt = relevoCustodiaRepository.findById(idMovimiento);
            if (relOpt.isPresent()) {
                byte[] acta = relOpt.get().getDocumentoActa();
                if (acta != null && acta.length > 0) {
                    return acta;
                }
                throw new IllegalArgumentException("El relevo de custodia no cuenta con documento de respaldo sellado");
            }
        }

        throw new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialMovimientoDTO> obtenerLineaTiempoActivo(Integer idActivo) {
        log.info("Consultando cronología de trazabilidad para activo ID: {}", idActivo);
        List<HistorialMovimiento> movimientos = historialMovimientoRepository
                .findByActivoFijo_IdActivoOrderByFechaHoraMovimientoDesc(idActivo);
        Map<Integer, ResumenAdjuntosMovimiento> resumenes = cargarResumenesAdjuntosEnLote(movimientos);
        return movimientos.stream()
                .map(m -> {
                    ResumenAdjuntosMovimiento resumen = resumenes.getOrDefault(m.getIdMovimiento(),
                            ResumenAdjuntosMovimiento.VACIO);
                    boolean tieneFoto = tieneEvidenciaFotografica(m, resumen);
                    return mapToDTO(m, tieneFoto, resumen);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialMovimientoDTO> listarMovimientosPorUnidadEducativa(Integer idUe) {
        log.info("Consultando historial de traslados de ambiente para UE ID: {}", idUe);
        List<HistorialMovimiento> movimientos;
        if (idUe != null && idUe > 0) {
            movimientos = historialMovimientoRepository.findTrasladosPorUnidadEducativa(idUe);
        } else {
            movimientos = historialMovimientoRepository.findByTipoMovimientoOrderByFechaHoraMovimientoDesc(2);
        }

        Map<Integer, ResumenAdjuntosMovimiento> resumenes = cargarResumenesAdjuntosEnLote(movimientos);
        return movimientos.stream()
                .map(m -> {
                    ResumenAdjuntosMovimiento resumen = resumenes.getOrDefault(m.getIdMovimiento(),
                            ResumenAdjuntosMovimiento.VACIO);
                    boolean tieneFoto = tieneEvidenciaFotografica(m, resumen);
                    return mapToDTO(m, tieneFoto, resumen);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RelevoCustodiaDTO> listarRelevosCustodia() {
        log.info("Listando trámites de relevo de custodia directiva escolar");
        List<HistorialMovimiento> relevosMov = historialMovimientoRepository
                .findByTipoMovimientoOrderByFechaHoraMovimientoDesc(3);

        Map<String, List<HistorialMovimiento>> gruposMov = new LinkedHashMap<>();
        for (HistorialMovimiento m : relevosMov) {
            String uuid = m.getCodigoVerificacionUuid() != null ? m.getCodigoVerificacionUuid()
                    : ("ID_" + m.getIdMovimiento());
            gruposMov.computeIfAbsent(uuid, k -> new ArrayList<>()).add(m);
        }

        List<RelevoCustodia> expedientes = relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc();
        List<RelevoCustodiaDTO> resultado = new ArrayList<>();
        java.util.Set<String> uuidsProcesados = new java.util.HashSet<>();

        for (RelevoCustodia rel : expedientes) {
            UnidadEducativa ue = rel.getUnidadEducativa();
            Usuario saliente = rel.getDirectorSaliente();
            Usuario entrante = rel.getDirectorEntrante();

            LocalDateTime inicio = rel.getFechaInicioProceso() != null ? rel.getFechaInicioProceso()
                    : LocalDateTime.now();
            LocalDateTime limite = rel.getFechaLimiteEstimada() != null ? rel.getFechaLimiteEstimada()
                    : inicio.plusDays(90);
            LocalDateTime cierre = rel.getFechaResolucionAprobacion();

            LocalDateTime finCalculo = cierre != null ? cierre : LocalDateTime.now();
            long diasTranscurridos = java.time.temporal.ChronoUnit.DAYS.between(inicio.toLocalDate(),
                    finCalculo.toLocalDate());
            if (diasTranscurridos < 0)
                diasTranscurridos = 0;

            boolean estaPendiente = "PENDIENTE_FIRMA".equalsIgnoreCase(rel.getEstadoRelevo())
                    || "EN_VALIDACION_UBM".equalsIgnoreCase(rel.getEstadoRelevo());
            long diasRetraso = 0L;
            boolean estaVencido = false;
            if (estaPendiente) {
                long diffLimite = java.time.temporal.ChronoUnit.DAYS.between(limite.toLocalDate(),
                        java.time.LocalDate.now());
                if (diffLimite > 0) {
                    diasRetraso = diffLimite;
                    estaVencido = true;
                }
            }

            boolean tieneDocActa = rel.getDocumentoActa() != null && rel.getDocumentoActa().length > 0;

            Map.Entry<String, List<HistorialMovimiento>> matchedEntry = null;
            for (Map.Entry<String, List<HistorialMovimiento>> entry : gruposMov.entrySet()) {
                if (uuidsProcesados.contains(entry.getKey()))
                    continue;
                HistorialMovimiento first = entry.getValue().get(0);
                boolean salienteCoincide = saliente != null
                        && Objects.equals(first.getUsuarioEmisor(), saliente.getIdUsuario());
                boolean entranteCoincide = entrante != null
                        && Objects.equals(first.getUsuarioReceptor(), entrante.getIdUsuario());
                Integer idUeMov = (first.getActivoFijo() != null && first.getActivoFijo().getAmbiente() != null
                        && first.getActivoFijo().getAmbiente().getUnidadEducativa() != null)
                                ? first.getActivoFijo().getAmbiente().getUnidadEducativa().getIdUe()
                                : null;
                boolean ueCoincide = (ue == null || idUeMov == null || Objects.equals(ue.getIdUe(), idUeMov));
                if (salienteCoincide && entranteCoincide && ueCoincide) {
                    matchedEntry = entry;
                    break;
                }
            }

            Integer idMov = rel.getIdRelevo();
            int totalActivos = 0;
            List<Integer> idsActivos = new ArrayList<>();
            String uuid = "RELEVO_EXP_" + rel.getIdRelevo();
            String obs = "Expediente formal de relevo de custodia directiva";
            String nroRes = null;
            Integer estadoTramite = switch (rel.getEstadoRelevo() != null ? rel.getEstadoRelevo() : "PENDIENTE_FIRMA") {
                case "PENDIENTE_FIRMA" -> 2;
                case "EN_VALIDACION_UBM" -> 3;
                case "APROBADO_FINAL" -> 4;
                case "OBSERVADO_RECHAZADO" -> 5;
                default -> 2;
            };

            boolean tienePdf = tieneDocActa;

            List<ActivoFijo> activosRelevoSinMov = (matchedEntry == null && ue != null)
                    ? resolverActivosParaRelevo(rel)
                    : List.of();

            if (matchedEntry != null) {
                uuidsProcesados.add(matchedEntry.getKey());
                List<HistorialMovimiento> items = matchedEntry.getValue();
                HistorialMovimiento cabecera = items.get(0);
                idMov = cabecera.getIdMovimiento();
                uuid = cabecera.getCodigoVerificacionUuid();
                totalActivos = items.size();
                idsActivos = items.stream().map(m -> m.getActivoFijo() != null ? m.getActivoFijo().getIdActivo() : null)
                        .filter(Objects::nonNull).toList();
                if (cabecera.getObservaciones() != null)
                    obs = cabecera.getObservaciones();
                if (cabecera.getNroResolucionRespaldo() != null)
                    nroRes = cabecera.getNroResolucionRespaldo();
                if (Boolean.TRUE.equals(cabecera.getEstaSellado()) || (cabecera.getDocumentoRespaldoSellado() != null
                        && cabecera.getDocumentoRespaldoSellado().length > 0)) {
                    tienePdf = true;
                }
            } else if (ue != null) {
                totalActivos = activosRelevoSinMov.size();
                idsActivos = activosRelevoSinMov.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull)
                        .toList();
            }

            String estadoDesc = switch (estadoTramite) {
                case 1 -> "1. Padrón Generado";
                case 2 -> "2. Pendiente Firma Director Entrante";
                case 3 -> "3. Pendiente Aprobación UBM";
                case 4 -> "4. Homologado / Aprobado UBM";
                case 5 -> "5. Observado / Rechazado";
                default -> "Estado #" + estadoTramite;
            };

            int alc = rel.getTipoAlcance() != null ? rel.getTipoAlcance() : 1;
            String nomAlc = (alc == 3) ? "Completa (Exclusivos y Compartidos)"
                    : ((alc == 2) ? "Solo Bienes Compartidos" : "Solo Bienes Exclusivos");

            List<ActivoFijo> listaActivosEntidad = (matchedEntry != null)
                    ? matchedEntry.getValue().stream().map(HistorialMovimiento::getActivoFijo).filter(Objects::nonNull)
                            .toList()
                    : activosRelevoSinMov;

            List<Integer> idsParaBaja = (idsActivos != null && !idsActivos.isEmpty())
                    ? idsActivos
                    : listaActivosEntidad.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull).toList();

            List<Integer> idsEnBajaList = obtenerIdsActivosConBajaAbierta(idsParaBaja);
            Set<Integer> idsEnBajaSet = new HashSet<>(idsEnBajaList);
            List<ActivoRelevoResumenDTO> detalleActivosDto = mapearDetalleActivosRelevo(listaActivosEntidad,
                    idsEnBajaSet);

            resultado.add(RelevoCustodiaDTO.builder()
                    .idMovimiento(idMov)
                    .idRelevo(rel.getIdRelevo())
                    .idUe(ue != null ? ue.getIdUe() : null)
                    .nombreColegio(ue != null ? ue.getNombreColegio() : "Unidad Educativa")
                    .codigoSieAcademico(ue != null ? ue.getCodigoSieAcademico() : "80730001")
                    .turnoDesc(ue != null ? formatearTurnoUe(ue.getTurno()) : "Turno Mañana")
                    .idUsuarioSaliente(saliente != null ? saliente.getIdUsuario() : null)
                    .nombreDirectorSaliente(saliente != null ? saliente.getNombres() + " " + saliente.getApellidos()
                            : "Director Saliente")
                    .carnetDirectorSaliente(saliente != null ? saliente.getCarnetIdentidad() : "N/A")
                    .idUsuarioEntrante(entrante != null ? entrante.getIdUsuario() : null)
                    .nombreDirectorEntrante(entrante != null ? entrante.getNombres() + " " + entrante.getApellidos()
                            : "Director Entrante")
                    .carnetDirectorEntrante(entrante != null ? entrante.getCarnetIdentidad() : "N/A")
                    .totalActivos(totalActivos)
                    .idsActivos(idsActivos)
                    .totalActivosEnBaja(idsEnBajaSet.size())
                    .idsActivosEnBaja(new ArrayList<>(idsEnBajaSet))
                    .detalleActivos(detalleActivosDto)
                    .tipoAlcance(alc)
                    .nombreAlcance(nomAlc)
                    .fechaRegistro(inicio)
                    .fechaAutorizacion(cierre)
                    .estadoTramite(estadoTramite)
                    .estadoTramiteDesc(estadoDesc)
                    .codigoVerificacionUuid(uuid)
                    .observaciones(obs)
                    .nroResolucionRespaldo(nroRes)
                    .tienePdfFirmado(tienePdf)
                    .estadoRelevo(rel.getEstadoRelevo())
                    .fechaInicioProceso(inicio)
                    .fechaLimiteEstimada(limite)
                    .fechaResolucionAprobacion(cierre)
                    .diasTranscurridos(diasTranscurridos)
                    .diasRetraso(diasRetraso)
                    .estaVencido(estaVencido)
                    .tieneDocumentoActa(tieneDocActa)
                    .build());
        }

        for (Map.Entry<String, List<HistorialMovimiento>> entry : gruposMov.entrySet()) {
            if (uuidsProcesados.contains(entry.getKey()))
                continue;
            List<HistorialMovimiento> items = entry.getValue();
            HistorialMovimiento cabecera = items.get(0);

            Usuario saliente = cabecera.getUsuarioEmisor() != null
                    ? usuarioRepository.findById(cabecera.getUsuarioEmisor()).orElse(null)
                    : null;
            Usuario entrante = cabecera.getUsuarioReceptor() != null
                    ? usuarioRepository.findById(cabecera.getUsuarioReceptor()).orElse(null)
                    : null;
            UnidadEducativa ue = null;
            if (saliente != null && saliente.getUnidadEducativa() != null) {
                ue = saliente.getUnidadEducativa();
            } else if (entrante != null && entrante.getUnidadEducativa() != null) {
                ue = entrante.getUnidadEducativa();
            } else if (cabecera.getActivoFijo() != null && cabecera.getActivoFijo().getAmbiente() != null) {
                ue = cabecera.getActivoFijo().getAmbiente().getUnidadEducativa();
            }

            Integer estadoTramite = cabecera.getEstadoMovimiento();
            String estadoDesc = switch (estadoTramite) {
                case 1 -> "1. Padrón Generado";
                case 2 -> "2. Pendiente Firma Director Entrante";
                case 3 -> "3. Pendiente Aprobación UBM";
                case 4 -> "4. Homologado / Aprobado UBM";
                case 5 -> "5. Observado / Rechazado";
                default -> "Estado #" + estadoTramite;
            };

            String estadoRelevo = switch (estadoTramite) {
                case 1, 2 -> "PENDIENTE_FIRMA";
                case 3 -> "EN_VALIDACION_UBM";
                case 4 -> "APROBADO_FINAL";
                case 5 -> "OBSERVADO_RECHAZADO";
                default -> "PENDIENTE_FIRMA";
            };

            LocalDateTime inicio = cabecera.getFechaHoraMovimiento() != null ? cabecera.getFechaHoraMovimiento()
                    : LocalDateTime.now();
            LocalDateTime limite = inicio.plusDays(90);
            LocalDateTime cierre = cabecera.getFechaAutorizacion();
            LocalDateTime finCalculo = cierre != null ? cierre : LocalDateTime.now();
            long diasTranscurridos = java.time.temporal.ChronoUnit.DAYS.between(inicio.toLocalDate(),
                    finCalculo.toLocalDate());
            if (diasTranscurridos < 0)
                diasTranscurridos = 0;

            boolean estaPendiente = estadoTramite == 1 || estadoTramite == 2 || estadoTramite == 3;
            long diasRetraso = 0L;
            boolean estaVencido = false;
            if (estaPendiente) {
                long diffLimite = java.time.temporal.ChronoUnit.DAYS.between(limite.toLocalDate(),
                        java.time.LocalDate.now());
                if (diffLimite > 0) {
                    diasRetraso = diffLimite;
                    estaVencido = true;
                }
            }

            boolean tienePdf = (cabecera.getDocumentoRespaldoSellado() != null
                    && cabecera.getDocumentoRespaldoSellado().length > 0)
                    || Boolean.TRUE.equals(cabecera.getEstaSellado());
            List<Integer> idsActivos = items.stream()
                    .map(m -> m.getActivoFijo() != null ? m.getActivoFijo().getIdActivo() : null)
                    .filter(Objects::nonNull).toList();

            int alcMov = 1;
            if (ue != null && ue.getSieInfraestructura() != null
                    && ue.getSieInfraestructura().getUeResponsable() != null
                    && Objects.equals(ue.getSieInfraestructura().getUeResponsable().getIdUe(), ue.getIdUe())) {
                alcMov = 3;
            }

            List<ActivoFijo> listaActivosGrupo = items.stream().map(HistorialMovimiento::getActivoFijo)
                    .filter(Objects::nonNull).toList();
            List<Integer> idsItems = listaActivosGrupo.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull)
                    .toList();
            List<Integer> idsEnBajaItems = obtenerIdsActivosConBajaAbierta(idsItems);
            Set<Integer> idsEnBajaItemsSet = new HashSet<>(idsEnBajaItems);
            List<ActivoRelevoResumenDTO> detalleActivosItems = mapearDetalleActivosRelevo(listaActivosGrupo,
                    idsEnBajaItemsSet);

            resultado.add(RelevoCustodiaDTO.builder()
                    .idMovimiento(cabecera.getIdMovimiento())
                    .idRelevo(null)
                    .idUe(ue != null ? ue.getIdUe() : null)
                    .nombreColegio(ue != null ? ue.getNombreColegio() : "Unidad Educativa Copacabana")
                    .codigoSieAcademico(ue != null ? ue.getCodigoSieAcademico() : "80730001")
                    .turnoDesc(ue != null ? formatearTurnoUe(ue.getTurno()) : "Turno Mañana")
                    .idUsuarioSaliente(saliente != null ? saliente.getIdUsuario() : cabecera.getUsuarioEmisor())
                    .nombreDirectorSaliente(saliente != null ? saliente.getNombres() + " " + saliente.getApellidos()
                            : "Director Saliente")
                    .carnetDirectorSaliente(saliente != null ? saliente.getCarnetIdentidad() : "N/A")
                    .idUsuarioEntrante(entrante != null ? entrante.getIdUsuario() : cabecera.getUsuarioReceptor())
                    .nombreDirectorEntrante(entrante != null ? entrante.getNombres() + " " + entrante.getApellidos()
                            : "Director Entrante")
                    .carnetDirectorEntrante(entrante != null ? entrante.getCarnetIdentidad() : "N/A")
                    .totalActivos(items.size())
                    .idsActivos(idsActivos)
                    .totalActivosEnBaja(idsEnBajaItemsSet.size())
                    .idsActivosEnBaja(new ArrayList<>(idsEnBajaItemsSet))
                    .detalleActivos(detalleActivosItems)
                    .tipoAlcance(alcMov)
                    .nombreAlcance(alcMov == 3 ? "Completa (Exclusivos y Compartidos)" : "Solo Bienes Exclusivos")
                    .fechaRegistro(inicio)
                    .fechaAutorizacion(cierre)
                    .estadoTramite(estadoTramite)
                    .estadoTramiteDesc(estadoDesc)
                    .codigoVerificacionUuid(cabecera.getCodigoVerificacionUuid())
                    .observaciones(cabecera.getObservaciones())
                    .nroResolucionRespaldo(cabecera.getNroResolucionRespaldo())
                    .tienePdfFirmado(tienePdf)
                    .estadoRelevo(estadoRelevo)
                    .fechaInicioProceso(inicio)
                    .fechaLimiteEstimada(limite)
                    .fechaResolucionAprobacion(cierre)
                    .diasTranscurridos(diasTranscurridos)
                    .diasRetraso(diasRetraso)
                    .estaVencido(estaVencido)
                    .tieneDocumentoActa(tienePdf)
                    .build());
        }

        return resultado;
    }

    @Override
    @Transactional
    public RelevoCustodiaDTO iniciarRelevoCustodia(IniciarRelevoDTO dto) {
        log.info("Iniciando relevo de custodia para UE ID: {}, Saliente ID: {}, Entrante ID: {}",
                dto.getIdUe(), dto.getUsuarioSaliente(), dto.getIdUsuarioEntrante());

        if (Objects.equals(dto.getUsuarioSaliente(), dto.getIdUsuarioEntrante())) {
            throw new IllegalArgumentException(
                    "El director saliente y el director entrante no pueden ser el mismo usuario");
        }

        UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                .orElseThrow(
                        () -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + dto.getIdUe()));

        Usuario saliente = usuarioRepository.findById(dto.getUsuarioSaliente())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario Director Saliente no encontrado con ID: " + dto.getUsuarioSaliente()));

        Usuario entrante = usuarioRepository.findById(dto.getIdUsuarioEntrante())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Usuario Director Entrante no encontrado con ID: " + dto.getIdUsuarioEntrante()));

        if (Boolean.TRUE.equals(saliente.getMarcaBaja()) || !Objects.equals(saliente.getRol(), 4)) {
            throw new SecurityException("El Director Saliente debe ser un usuario activo con rol de Director (Rol 4)");
        }
        if (Boolean.TRUE.equals(entrante.getMarcaBaja()) || !Objects.equals(entrante.getRol(), 4)) {
            throw new SecurityException("El Director Entrante debe ser un usuario activo con rol de Director (Rol 4)");
        }

        // Validar que la UE no tenga relevo activo en curso
        if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(ue.getIdUe(),
                List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))) {
            throw new IllegalStateException("La Unidad Educativa ya tiene un proceso de relevo de custodia en curso");
        }

        // Validar que el director entrante no esté ya designado en otro relevo activo
        if (relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(entrante.getIdUsuario(),
                List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"))) {
            throw new IllegalStateException(
                    "El Director Entrante ya se encuentra designado en otro proceso de relevo activo");
        }

        // Si el entrante es titular activo en otra UE, debe haber iniciado entrega como
        // saliente en dicha UE
        if (entrante.getUnidadEducativa() != null
                && !Objects.equals(entrante.getUnidadEducativa().getIdUe(), ue.getIdUe())) {
            Integer idUeOtra = entrante.getUnidadEducativa().getIdUe();
            boolean esTitularOtra = unidadEducativaRepository.findById(idUeOtra)
                    .map(u -> Objects.equals(u.getUsuarioDirectorTitularActual(), entrante.getIdUsuario()))
                    .orElse(false);
            if (esTitularOtra) {
                boolean iniciadoEntrega = relevoCustodiaRepository
                        .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                idUeOtra, entrante.getIdUsuario(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"));
                if (!iniciadoEntrega) {
                    throw new IllegalStateException(
                            "El director entrante figura actualmente como titular activo en la U.E. " +
                                    entrante.getUnidadEducativa().getNombreColegio()
                                    + ". Debe iniciarse primero la entrega de custodia saliente en dicha institución.");
                }
            }
        }

        SieInfraestructura infra = ue.getSieInfraestructura();
        boolean esResponsable = (infra != null && infra.getUeResponsable() != null
                && Objects.equals(infra.getUeResponsable().getIdUe(), ue.getIdUe()));
        int tipoAlcance = esResponsable ? 3 : 1;

        List<ActivoFijo> excl = activoFijoRepository.findActivosExclusivosPorUe(ue.getIdUe());
        List<ActivoFijo> comp = (infra != null)
                ? activoFijoRepository.findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura())
                : Collections.emptyList();
        Set<Integer> ids = new HashSet<>();
        List<ActivoFijo> activos = new ArrayList<>();
        if (excl != null) {
            for (ActivoFijo a : excl) {
                if (a != null
                        && !Boolean.TRUE.equals(a.getMarcaBaja())
                        && !Objects.equals(a.getEstadoLegal(), 4)
                        && (a.getIdActivo() == null || ids.add(a.getIdActivo()))) {
                    activos.add(a);
                }
            }
        }
        if (comp != null) {
            Integer salienteIdInit = saliente.getIdUsuario();
            for (ActivoFijo a : comp) {
                if (a == null || Boolean.TRUE.equals(a.getMarcaBaja()) || Objects.equals(a.getEstadoLegal(), 4))
                    continue;
                boolean perteneceAlSaliente = tipoAlcance == 3
                        ? (a.getUsuarioCustodio() == null || Objects.equals(a.getUsuarioCustodio(), salienteIdInit))
                        : Objects.equals(a.getUsuarioCustodio(), salienteIdInit);
                if (perteneceAlSaliente && (a.getIdActivo() == null || ids.add(a.getIdActivo()))) {
                    activos.add(a);
                }
            }
        }

        if (activos.isEmpty()) {
            throw new IllegalStateException(
                    "No se encontraron activos registrados para la Unidad Educativa " + ue.getNombreColegio());
        }

        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime fechaLimite = ahora.plusDays(90);

        // Guardar expediente maestro en relevos_custodia
        RelevoCustodia nuevoRelevo = RelevoCustodia.builder()
                .unidadEducativa(ue)
                .directorSaliente(saliente)
                .directorEntrante(entrante)
                .estadoRelevo("PENDIENTE_FIRMA")
                .tipoAlcance(tipoAlcance)
                .fechaInicioProceso(ahora)
                .fechaLimiteEstimada(fechaLimite)
                .build();
        nuevoRelevo = relevoCustodiaRepository.save(nuevoRelevo);

        String uuidRelevo = UUID.randomUUID().toString();
        List<HistorialMovimiento> movimientosGuardados = new ArrayList<>();

        for (ActivoFijo a : activos) {
            boolean enBaja = tieneTramiteBajaAbierto(a.getIdActivo()) || Objects.equals(a.getEstadoLegal(), 3);
            if (!enBaja) {
                a.setEstadoLegal(2); // 2 = Custodia Pendiente (solo activos regulares)
            }
            a.setFechaModificacion(ahora);
            a.setUsuarioModificacion(saliente.getIdUsuario());
            activoFijoRepository.save(a);

            HistorialMovimiento mov = new HistorialMovimiento();
            mov.setActivoFijo(a);
            mov.setTipoMovimiento(3); // 3 = Traspaso de Custodia Personal / Relevo Directivo
            mov.setEstadoMovimiento(2); // 2 = PENDIENTE_FIRMA_ENTRANTE
            mov.setUsuarioEmisor(saliente.getIdUsuario());
            mov.setUsuarioReceptor(entrante.getIdUsuario());
            mov.setAmbienteOrigen(a.getAmbiente());
            mov.setAmbienteDestino(a.getAmbiente());
            mov.setCodigoVerificacionUuid(uuidRelevo);
            mov.setObservaciones(dto.getObservaciones());
            mov.setFechaHoraMovimiento(ahora);

            movimientosGuardados.add(historialMovimientoRepository.save(mov));
        }

        // Notificar al Director Entrante
        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .usuarioDestino(entrante.getIdUsuario())
                .tipoNotificacion(2)
                .tituloAlerta("Acta de Relevo de Custodia Pendiente")
                .mensajeAlerta("[RELEVO DE CUSTODIA] El Director Saliente " + saliente.getNombres() + " "
                        + saliente.getApellidos() +
                        " ha iniciado el relevo para la U.E. " + ue.getNombreColegio()
                        + ". Descargue el acta preliminar y cargue el documento firmado.")
                .build());

        // Bitácora
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(saliente.getIdUsuario())
                .accionRealizada("INICIO_RELEVO_CUSTODIA")
                .tablaAfectada("relevos_custodia")
                .idRegistroAfectado(nuevoRelevo.getIdRelevo())
                .detalleCambio("Inicio de relevo de custodia en U.E. " + ue.getNombreColegio()
                        + " (SIE " + ue.getCodigoSieAcademico() + "), saliente ID " + saliente.getIdUsuario()
                        + " -> entrante ID " + entrante.getIdUsuario()
                        + ", total activos: " + movimientosGuardados.size())
                .codigoUuidRespaldo(uuidRelevo)
                .build());

        HistorialMovimiento cabecera = movimientosGuardados.get(0);
        return RelevoCustodiaDTO.builder()
                .idMovimiento(cabecera.getIdMovimiento())
                .idRelevo(nuevoRelevo.getIdRelevo())
                .idUe(ue.getIdUe())
                .nombreColegio(ue.getNombreColegio())
                .codigoSieAcademico(ue.getCodigoSieAcademico())
                .turnoDesc(formatearTurnoUe(ue.getTurno()))
                .idUsuarioSaliente(saliente.getIdUsuario())
                .nombreDirectorSaliente(saliente.getNombres() + " " + saliente.getApellidos())
                .carnetDirectorSaliente(saliente.getCarnetIdentidad())
                .idUsuarioEntrante(entrante.getIdUsuario())
                .nombreDirectorEntrante(entrante.getNombres() + " " + entrante.getApellidos())
                .carnetDirectorEntrante(entrante.getCarnetIdentidad())
                .totalActivos(movimientosGuardados.size())
                .tipoAlcance(tipoAlcance)
                .nombreAlcance(tipoAlcance == 3 ? "Completa (Exclusivos y Compartidos)" : "Solo Bienes Exclusivos")
                .fechaRegistro(cabecera.getFechaHoraMovimiento())
                .estadoTramite(2)
                .estadoTramiteDesc("2. Pendiente Firma Director Entrante")
                .codigoVerificacionUuid(uuidRelevo)
                .observaciones(dto.getObservaciones())
                .tienePdfFirmado(false)
                .estadoRelevo("PENDIENTE_FIRMA")
                .fechaInicioProceso(ahora)
                .fechaLimiteEstimada(fechaLimite)
                .diasTranscurridos(0L)
                .diasRetraso(0L)
                .estaVencido(false)
                .tieneDocumentoActa(false)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarActaConformidadPdfRelevo(Integer idMovimiento) {
        log.info("Generando PDF de acta preliminar para relevo de movimiento ID: {}", idMovimiento);
        Optional<HistorialMovimiento> movOpt = buscarMovimientoRelevoSeguro(idMovimiento);
        Optional<RelevoCustodia> relevoPorId = relevoCustodiaRepository != null
                ? relevoCustodiaRepository.findById(idMovimiento)
                : Optional.empty();

        // Evitar colisión de ID entre relevos_custodia (relevos creados por
        // Reasignación sin historial_movimientos)
        // y un historial_movimientos previo con el mismo ID numérico pero distintos
        // directores.
        boolean usarMovimiento = movOpt.isPresent()
                && (relevoPorId.isEmpty() || coincidenDirectores(movOpt.get(), relevoPorId.get()));

        if (usarMovimiento) {
            HistorialMovimiento cabecera = movOpt.get();
            List<HistorialMovimiento> grupo = historialMovimientoRepository
                    .findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc(
                            cabecera.getCodigoVerificacionUuid());

            List<ActivoFijo> activos = (grupo != null && !grupo.isEmpty())
                    ? grupo.stream().map(HistorialMovimiento::getActivoFijo).filter(Objects::nonNull).toList()
                    : List.of(cabecera.getActivoFijo());

            Usuario saliente = cabecera.getUsuarioEmisor() != null
                    ? usuarioRepository.findById(cabecera.getUsuarioEmisor()).orElse(null)
                    : null;
            Usuario entrante = cabecera.getUsuarioReceptor() != null
                    ? usuarioRepository.findById(cabecera.getUsuarioReceptor()).orElse(null)
                    : null;

            UnidadEducativa ue = null;
            if (saliente != null && saliente.getUnidadEducativa() != null) {
                ue = saliente.getUnidadEducativa();
            } else if (entrante != null && entrante.getUnidadEducativa() != null) {
                ue = entrante.getUnidadEducativa();
            } else if (cabecera.getActivoFijo() != null && cabecera.getActivoFijo().getAmbiente() != null) {
                ue = cabecera.getActivoFijo().getAmbiente().getUnidadEducativa();
            }

            List<Integer> ids = activos.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull).toList();
            Set<Integer> idsActivosEnBaja = new HashSet<>(obtenerIdsActivosConBajaAbierta(ids));
            return generadorPdfService.generarPdfActaRelevo(cabecera, ue, saliente, entrante, activos,
                    idsActivosEnBaja);
        }

        // Si no se encuentra en historial_movimientos (tipo_movimiento = 3), verificar
        // en relevos_custodia
        RelevoCustodia rel = relevoCustodiaRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Movimiento o expediente de relevo no encontrado con ID: " + idMovimiento));

        UnidadEducativa ue = rel.getUnidadEducativa();
        Usuario saliente = rel.getDirectorSaliente();
        Usuario entrante = rel.getDirectorEntrante();
        List<ActivoFijo> activos = resolverActivosParaRelevo(rel);

        HistorialMovimiento cabeceraSim = new HistorialMovimiento();
        cabeceraSim.setIdMovimiento(rel.getIdRelevo());
        cabeceraSim.setFechaHoraMovimiento(rel.getFechaInicioProceso());
        cabeceraSim.setCodigoVerificacionUuid("RELEVO_EXP_" + rel.getIdRelevo());
        cabeceraSim.setObservaciones("Expediente formal de relevo de custodia directiva");

        List<Integer> ids = activos.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull).toList();
        Set<Integer> idsActivosEnBaja = new HashSet<>(obtenerIdsActivosConBajaAbierta(ids));
        return generadorPdfService.generarPdfActaRelevo(cabeceraSim, ue, saliente, entrante, activos, idsActivosEnBaja);
    }

    @Override
    @Transactional
    public RelevoCustodiaDTO subirActaFirmadaRelevo(Integer idMovimiento, byte[] bytesFirmados) {
        return subirActaFirmadaRelevo(idMovimiento, bytesFirmados, null);
    }

    @Override
    @Transactional
    public RelevoCustodiaDTO subirActaFirmadaRelevo(Integer idMovimiento, byte[] bytesFirmados,
            Integer idUsuarioOperador) {
        log.info("Subiendo acta firmada para relevo con movimiento ID: {} (tamaño: {} bytes, operador: {})",
                idMovimiento, bytesFirmados != null ? bytesFirmados.length : 0, idUsuarioOperador);

        bytesFirmados = normalizarBytesPdf(bytesFirmados);
        validarPdfActaRelevo(bytesFirmados);

        Optional<HistorialMovimiento> movOpt = buscarMovimientoRelevoSeguro(idMovimiento);
        Optional<RelevoCustodia> relevoPorId = relevoCustodiaRepository != null
                ? relevoCustodiaRepository.findById(idMovimiento)
                : Optional.empty();

        HistorialMovimiento cabecera;
        Optional<RelevoCustodia> relevoOpt;

        if (relevoPorId.isPresent() && movOpt.isPresent()) {
            if (coincidenDirectores(movOpt.get(), relevoPorId.get())) {
                cabecera = movOpt.get();
                relevoOpt = relevoPorId;
            } else {
                // Colisión de ID numérico entre relevos_custodia (ej. creado por Reasignación
                // Masiva)
                // y un registro ajeno en historial_movimientos: priorizar relevos_custodia si
                // es editable o del operador.
                RelevoCustodia relCand = relevoPorId.get();
                boolean relEditable = "PENDIENTE_FIRMA".equalsIgnoreCase(relCand.getEstadoRelevo())
                        || "OBSERVADO_RECHAZADO".equalsIgnoreCase(relCand.getEstadoRelevo());
                if (relEditable || esParticipanteEnRelevo(idUsuarioOperador, relCand)) {
                    cabecera = null;
                    relevoOpt = relevoPorId;
                } else {
                    cabecera = movOpt.get();
                    relevoOpt = buscarRelevoAsociado(
                            idMovimiento,
                            cabecera,
                            List.of("PENDIENTE_FIRMA", "OBSERVADO_RECHAZADO", "EN_VALIDACION_UBM", "APROBADO_FINAL"));
                }
            }
        } else if (relevoPorId.isPresent()) {
            cabecera = null;
            relevoOpt = relevoPorId;
        } else {
            cabecera = movOpt.orElse(null);
            relevoOpt = buscarRelevoAsociado(
                    idMovimiento,
                    cabecera,
                    List.of("PENDIENTE_FIRMA", "OBSERVADO_RECHAZADO", "EN_VALIDACION_UBM", "APROBADO_FINAL"));
        }

        if (cabecera == null && relevoOpt.isEmpty()) {
            throw new IllegalArgumentException(
                    "Movimiento o expediente de relevo no encontrado con ID: " + idMovimiento);
        }

        // Validación estricta de estado previo: solo PENDIENTE_FIRMA o
        // OBSERVADO_RECHAZADO
        if (relevoOpt.isPresent()) {
            String estadoActual = relevoOpt.get().getEstadoRelevo();
            if (!"PENDIENTE_FIRMA".equalsIgnoreCase(estadoActual)
                    && !"OBSERVADO_RECHAZADO".equalsIgnoreCase(estadoActual)) {
                throw new IllegalStateException(
                        "No se puede cargar el acta firmada porque el relevo se encuentra en estado: " + estadoActual);
            }
        } else {
            Integer estMov = cabecera.getEstadoMovimiento();
            if (estMov != null && estMov != 1 && estMov != 2 && estMov != 5) {
                throw new IllegalStateException(
                        "No se puede cargar el acta firmada en el estado actual del trámite (" + estMov + ")");
            }
        }

        // Validación RBAC estricta cuando se informa operador autenticado
        if (idUsuarioOperador != null && usuarioRepository != null) {
            Usuario operador = usuarioRepository.findById(idUsuarioOperador).orElse(null);
            if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
                throw new SecurityException(
                        "Operación no autorizada: el usuario operador no existe o se encuentra inactivo");
            }
            Integer salienteId = relevoOpt
                    .map(r -> r.getDirectorSaliente() != null ? r.getDirectorSaliente().getIdUsuario() : null)
                    .orElse(cabecera != null ? cabecera.getUsuarioEmisor() : null);
            Integer entranteId = relevoOpt
                    .map(r -> r.getDirectorEntrante() != null ? r.getDirectorEntrante().getIdUsuario() : null)
                    .orElse(cabecera != null ? cabecera.getUsuarioReceptor() : null);
            Integer titularActualUeId = relevoOpt.map(r -> r.getUnidadEducativa() != null
                    ? r.getUnidadEducativa().getUsuarioDirectorTitularActual()
                    : null)
                    .orElse(null);

            boolean esAdminUbm = Objects.equals(operador.getRol(), 1);
            boolean esDirectorParticipante = Objects.equals(operador.getRol(), 4)
                    && (Objects.equals(idUsuarioOperador, salienteId)
                            || Objects.equals(idUsuarioOperador, entranteId)
                            || (titularActualUeId != null && Objects.equals(idUsuarioOperador, titularActualUeId)));
            boolean autorizado = esAdminUbm || esDirectorParticipante;
            if (!autorizado) {
                throw new SecurityException(
                        "Operación no autorizada: solo el Administrador UBM o los directores participantes pueden cargar el acta firmada");
            }
        }

        String uuidRelevo = cabecera != null ? cabecera.getCodigoVerificacionUuid() : null;
        if (cabecera != null) {
            List<HistorialMovimiento> grupo = historialMovimientoRepository
                    .findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc(
                            cabecera.getCodigoVerificacionUuid());
            if (grupo == null || grupo.isEmpty()) {
                grupo = List.of(cabecera);
            }

            for (HistorialMovimiento m : grupo) {
                m.setDocumentoRespaldoSellado(bytesFirmados);
                m.setEstaSellado(true);
                m.setEstadoMovimiento(3); // 3 = PENDIENTE_APROBACION_UBM
                historialMovimientoRepository.save(m);
            }
        }

        if (relevoOpt.isPresent()) {
            RelevoCustodia rel = relevoOpt.get();
            rel.setDocumentoActa(bytesFirmados);
            rel.setEstadoRelevo("EN_VALIDACION_UBM");
            relevoCustodiaRepository.save(rel);
        }

        // Notificar a Admin UBM (rol = 1)
        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .rolDestino(1)
                .tipoNotificacion(3)
                .tituloAlerta("Acta de Relevo Firmada")
                .mensajeAlerta(
                        "[RELEVO DE CUSTODIA] El acta de relevo ha sido firmada y adjuntada. Trámite listo para dictamen UBM.")
                .build());

        // Bitácora
        Integer autorId = idUsuarioOperador != null
                ? idUsuarioOperador
                : (cabecera != null && cabecera.getUsuarioReceptor() != null
                        ? cabecera.getUsuarioReceptor()
                        : relevoOpt.map(
                                r -> r.getDirectorEntrante() != null ? r.getDirectorEntrante().getIdUsuario() : null)
                                .orElse(1));
        Integer idRegistroBitacora = relevoOpt.map(RelevoCustodia::getIdRelevo).orElse(idMovimiento);
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(autorId)
                .accionRealizada("CARGA_ACTA_RELEVO")
                .tablaAfectada("relevos_custodia")
                .idRegistroAfectado(idRegistroBitacora)
                .detalleCambio("Carga de acta firmada de relevo de custodia (" + bytesFirmados.length
                        + " bytes); estado actualizado a EN_VALIDACION_UBM")
                .codigoUuidRespaldo(uuidRelevo)
                .build());

        final Integer finalIdRelevo = relevoOpt.map(RelevoCustodia::getIdRelevo).orElse(null);
        final String finalUuid = uuidRelevo;
        return listarRelevosCustodia().stream()
                .filter(r -> (finalIdRelevo != null && Objects.equals(r.getIdRelevo(), finalIdRelevo))
                        || (finalUuid != null && Objects.equals(r.getCodigoVerificacionUuid(), finalUuid))
                        || Objects.equals(r.getIdMovimiento(), idMovimiento)
                        || Objects.equals(r.getIdRelevo(), idMovimiento))
                .findFirst()
                .orElse(null);
    }

    @Override
    @Transactional
    public RelevoCustodiaDTO resolverRelevoUbm(Integer idMovimiento, ResolucionRelevoDTO dto) {
        log.info("Resolviendo dictamen UBM para relevo ID: {}, aprobado: {}", idMovimiento,
                dto != null && dto.isAprobado());

        if (dto == null || dto.getUsuarioAutorizador() == null) {
            throw new SecurityException(
                    "Operación no autorizada: debe especificar el Administrador UBM (Rol 1) que dictamina el relevo");
        }

        Integer idAutorizador = dto.getUsuarioAutorizador();
        Usuario operador = usuarioRepository.findById(idAutorizador).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja()) || !Objects.equals(operador.getRol(), 1)) {
            throw new SecurityException(
                    "Operación no autorizada: Solo un Administrador UBM activo (Rol 1) puede dictaminar resoluciones de relevo de custodia");
        }

        Optional<HistorialMovimiento> movOpt = buscarMovimientoRelevoSeguro(idMovimiento);
        Optional<RelevoCustodia> relevoPorId = relevoCustodiaRepository != null
                ? relevoCustodiaRepository.findById(idMovimiento)
                : Optional.empty();

        HistorialMovimiento cabecera;
        Optional<RelevoCustodia> relevoOpt;

        if (relevoPorId.isPresent() && movOpt.isPresent()) {
            if (coincidenDirectores(movOpt.get(), relevoPorId.get())) {
                cabecera = movOpt.get();
                relevoOpt = relevoPorId;
            } else if ("EN_VALIDACION_UBM".equalsIgnoreCase(relevoPorId.get().getEstadoRelevo())) {
                cabecera = null;
                relevoOpt = relevoPorId;
            } else {
                cabecera = movOpt.get();
                relevoOpt = buscarRelevoAsociado(
                        idMovimiento,
                        cabecera,
                        List.of("EN_VALIDACION_UBM", "PENDIENTE_FIRMA", "OBSERVADO_RECHAZADO", "APROBADO_FINAL"));
            }
        } else if (relevoPorId.isPresent()) {
            cabecera = null;
            relevoOpt = relevoPorId;
        } else {
            cabecera = movOpt.orElse(null);
            relevoOpt = buscarRelevoAsociado(
                    idMovimiento,
                    cabecera,
                    List.of("EN_VALIDACION_UBM", "PENDIENTE_FIRMA", "OBSERVADO_RECHAZADO", "APROBADO_FINAL"));
        }

        if (cabecera == null && relevoOpt.isEmpty()) {
            throw new IllegalArgumentException(
                    "Movimiento o expediente de relevo no encontrado con ID: " + idMovimiento);
        }

        // Guard estricto de estado previo: solo EN_VALIDACION_UBM / estado 3
        if (relevoOpt.isPresent()) {
            String estadoRel = relevoOpt.get().getEstadoRelevo();
            if (!"EN_VALIDACION_UBM".equalsIgnoreCase(estadoRel)) {
                throw new IllegalStateException(
                        "Solo se pueden dictaminar relevos en estado EN_VALIDACION_UBM (estado actual: " + estadoRel
                                + ")");
            }
        } else if (!Objects.equals(cabecera.getEstadoMovimiento(), 3)) {
            throw new IllegalStateException(
                    "Solo se pueden dictaminar relevos en estado pendiente de aprobación UBM (estado actual: "
                            + cabecera.getEstadoMovimiento() + ")");
        }

        byte[] bytesContrafirmados = null;
        if (dto.isAprobado()) {
            if (dto.getNroResolucionRespaldo() == null || dto.getNroResolucionRespaldo().isBlank()) {
                throw new IllegalArgumentException(
                        "El número de resolución de respaldo es obligatorio para aprobar el relevo de custodia");
            }
            boolean tieneActaRelevo = relevoOpt
                    .map(r -> r.getDocumentoActa() != null && r.getDocumentoActa().length > 0).orElse(false);
            boolean tieneActaMov = cabecera != null
                    && Boolean.TRUE.equals(cabecera.getEstaSellado())
                    && cabecera.getDocumentoRespaldoSellado() != null
                    && cabecera.getDocumentoRespaldoSellado().length > 0;
            if (!tieneActaRelevo && !tieneActaMov) {
                throw new IllegalStateException(
                        "No se puede aprobar el relevo sin un acta firmada en formato PDF previamente cargada");
            }
            bytesContrafirmados = decodificarPdfBase64Obligatorio(
                    dto.obtenerActaContrafirmadaBase64(),
                    "Debe adjuntar el Acta de Relevo PDF con las tres firmas completas (Director Saliente, Director Entrante y firma/sello oficial UBM) para aprobar el traspaso de custodia.");
        } else {
            if (dto.getObservaciones() == null || dto.getObservaciones().isBlank()) {
                throw new IllegalArgumentException(
                        "Las observaciones son obligatorias para observar un relevo de custodia");
            }
        }

        String uuidRelevo = cabecera != null ? cabecera.getCodigoVerificacionUuid() : null;
        int nuevoEstado = dto.isAprobado() ? 4 : 5; // 4 = APROBADO_UBM, 5 = OBSERVADO
        LocalDateTime ahora = LocalDateTime.now();

        if (cabecera != null) {
            List<HistorialMovimiento> grupo = historialMovimientoRepository
                    .findByCodigoVerificacionUuidOrderByFechaHoraMovimientoDesc(
                            cabecera.getCodigoVerificacionUuid());
            if (grupo == null || grupo.isEmpty()) {
                grupo = List.of(cabecera);
            }

            for (HistorialMovimiento m : grupo) {
                m.setEstadoMovimiento(nuevoEstado);
                m.setUsuarioAutorizador(idAutorizador);
                m.setFechaAutorizacion(ahora);
                m.setNroResolucionRespaldo(
                        dto.getNroResolucionRespaldo() != null ? dto.getNroResolucionRespaldo().trim() : null);
                m.setObservaciones(dto.getObservaciones());
                if (dto.isAprobado() && bytesContrafirmados != null) {
                    m.setDocumentoRespaldoSellado(bytesContrafirmados);
                    m.setEstaSellado(true);
                }
                historialMovimientoRepository.save(m);

                ActivoFijo activo = m.getActivoFijo();
                if (activo != null
                        && !Boolean.TRUE.equals(activo.getMarcaBaja())
                        && !Objects.equals(activo.getEstadoLegal(), 4)) {
                    boolean enBaja = tieneTramiteBajaAbierto(activo.getIdActivo())
                            || Objects.equals(activo.getEstadoLegal(), 3);
                    if (dto.isAprobado()) {
                        activo.setUsuarioCustodio(m.getUsuarioReceptor());
                        if (!enBaja) {
                            activo.setEstadoLegal(1); // 1 = Activo
                        }
                    } else if (!enBaja) {
                        activo.setEstadoLegal(1);
                    }
                    activo.setFechaModificacion(ahora);
                    activo.setUsuarioModificacion(idAutorizador);
                    activoFijoRepository.save(activo);
                }
            }
        }

        UnidadEducativa ueRelevo = null;
        if (cabecera != null && cabecera.getActivoFijo() != null && cabecera.getActivoFijo().getAmbiente() != null) {
            ueRelevo = cabecera.getActivoFijo().getAmbiente().getUnidadEducativa();
        }

        if (relevoOpt.isPresent()) {
            RelevoCustodia rel = relevoOpt.get();
            if (ueRelevo == null) {
                ueRelevo = rel.getUnidadEducativa();
            }

            if (dto.isAprobado() && bytesContrafirmados != null) {
                rel.setDocumentoActa(bytesContrafirmados);
            }

            // Relevo originado por Reasignación (sin filas previas en
            // historial_movimientos):
            // Resolver activos exactos por tipoAlcance (sin tocar otras U.E.) y generar
            // trazabilidad histórica al aprobar
            if (cabecera == null && rel.getUnidadEducativa() != null) {
                Integer salienteId = rel.getDirectorSaliente() != null ? rel.getDirectorSaliente().getIdUsuario()
                        : null;
                Integer entranteId = rel.getDirectorEntrante() != null ? rel.getDirectorEntrante().getIdUsuario()
                        : null;
                List<ActivoFijo> activos = resolverActivosParaRelevo(rel);
                byte[] actaBytes = (dto.isAprobado() && bytesContrafirmados != null)
                        ? bytesContrafirmados
                        : rel.getDocumentoActa();
                boolean actaSellada = actaBytes != null && actaBytes.length > 0;

                if (dto.isAprobado() && entranteId != null) {
                    uuidRelevo = UUID.randomUUID().toString();
                    for (ActivoFijo a : activos) {
                        if (a == null || Boolean.TRUE.equals(a.getMarcaBaja()) || Objects.equals(a.getEstadoLegal(), 4)) {
                            continue;
                        }
                        boolean enBaja = tieneTramiteBajaAbierto(a.getIdActivo())
                                || Objects.equals(a.getEstadoLegal(), 3);
                        a.setUsuarioCustodio(entranteId);
                        if (!enBaja) {
                            a.setEstadoLegal(1);
                        }
                        a.setFechaModificacion(ahora);
                        a.setUsuarioModificacion(idAutorizador);
                        activoFijoRepository.save(a);

                        HistorialMovimiento mov = new HistorialMovimiento();
                        mov.setActivoFijo(a);
                        mov.setTipoMovimiento(3); // 3 = Traspaso / Relevo de Custodia
                        mov.setEstadoMovimiento(4); // 4 = APROBADO_UBM
                        mov.setUsuarioEmisor(salienteId);
                        mov.setUsuarioReceptor(entranteId);
                        mov.setUsuarioAutorizador(idAutorizador);
                        mov.setAmbienteOrigen(a.getAmbiente());
                        mov.setAmbienteDestino(a.getAmbiente());
                        mov.setCodigoVerificacionUuid(uuidRelevo);
                        mov.setFechaHoraMovimiento(ahora);
                        mov.setFechaAutorizacion(ahora);
                        mov.setNroResolucionRespaldo(dto.getNroResolucionRespaldo().trim());
                        mov.setObservaciones(dto.getObservaciones());
                        mov.setDocumentoRespaldoSellado(actaBytes);
                        mov.setEstaSellado(actaSellada);
                        historialMovimientoRepository.save(mov);
                    }
                } else {
                    for (ActivoFijo a : activos) {
                        if (a == null || Boolean.TRUE.equals(a.getMarcaBaja()) || Objects.equals(a.getEstadoLegal(), 4)) {
                            continue;
                        }
                        boolean enBaja = tieneTramiteBajaAbierto(a.getIdActivo())
                                || Objects.equals(a.getEstadoLegal(), 3);
                        if (!enBaja) {
                            a.setEstadoLegal(1);
                        }
                        a.setFechaModificacion(ahora);
                        a.setUsuarioModificacion(idAutorizador);
                        activoFijoRepository.save(a);
                    }
                }
            }

            if (dto.isAprobado()) {
                rel.setEstadoRelevo("APROBADO_FINAL");
                rel.setFechaResolucionAprobacion(ahora);
            } else {
                rel.setEstadoRelevo("OBSERVADO_RECHAZADO");
            }
            relevoCustodiaRepository.save(rel);
        }

        Integer emisorId = cabecera != null
                ? cabecera.getUsuarioEmisor()
                : relevoOpt.map(r -> r.getDirectorSaliente() != null ? r.getDirectorSaliente().getIdUsuario() : null)
                        .orElse(null);
        Integer receptorId = cabecera != null
                ? cabecera.getUsuarioReceptor()
                : relevoOpt.map(r -> r.getDirectorEntrante() != null ? r.getDirectorEntrante().getIdUsuario() : null)
                        .orElse(null);

        // Efectos colaterales al aprobar: titularidad y desvinculación
        if (dto.isAprobado()) {
            if (ueRelevo != null && receptorId != null) {
                ueRelevo.setUsuarioDirectorTitularActual(receptorId);
                unidadEducativaRepository.save(ueRelevo);
            }
            if (receptorId != null && ueRelevo != null) {
                Usuario entranteUser = usuarioRepository.findById(receptorId).orElse(null);
                if (entranteUser != null) {
                    entranteUser.setUnidadEducativa(ueRelevo);
                    usuarioRepository.save(entranteUser);
                }
            }
            if (emisorId != null && ueRelevo != null) {
                Usuario salienteUser = usuarioRepository.findById(emisorId).orElse(null);
                if (salienteUser != null && salienteUser.getUnidadEducativa() != null
                        && Objects.equals(salienteUser.getUnidadEducativa().getIdUe(), ueRelevo.getIdUe())) {
                    salienteUser.setUnidadEducativa(null);
                    usuarioRepository.save(salienteUser);
                }
            }
        }

        // Notificar a directores
        String msg = dto.isAprobado()
                ? "[RELEVO APROBADO] La UBM aprobó la entrega-recepción de custodia patrimonial mediante Resolución "
                        + dto.getNroResolucionRespaldo().trim()
                : "[RELEVO OBSERVADO] La UBM observó el trámite de relevo. Motivo: " + dto.getObservaciones().trim();

        if (emisorId != null) {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(emisorId)
                    .tipoNotificacion(dto.isAprobado() ? 3 : 1)
                    .tituloAlerta(dto.isAprobado() ? "Relevo Aprobado UBM" : "Relevo Observado UBM")
                    .mensajeAlerta(msg)
                    .build());
        }
        if (receptorId != null) {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(receptorId)
                    .tipoNotificacion(dto.isAprobado() ? 3 : 1)
                    .tituloAlerta(dto.isAprobado() ? "Relevo Aprobado UBM" : "Relevo Observado UBM")
                    .mensajeAlerta(msg)
                    .build());
        }

        // Bitácora
        Integer idRegistroBitacora = relevoOpt.map(RelevoCustodia::getIdRelevo).orElse(idMovimiento);
        String accionBitacora = dto.isAprobado() ? "APROBACION_RELEVO_UBM" : "OBSERVACION_RELEVO_UBM";
        String detalleBitacora = dto.isAprobado()
                ? "Homologación UBM de relevo de custodia. Resolución: " + dto.getNroResolucionRespaldo().trim()
                        + (ueRelevo != null ? " | U.E.: " + ueRelevo.getNombreColegio() : "")
                : "Observación UBM de relevo de custodia. Motivo: " + dto.getObservaciones().trim()
                        + (ueRelevo != null ? " | U.E.: " + ueRelevo.getNombreColegio() : "");
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(idAutorizador)
                .accionRealizada(accionBitacora)
                .tablaAfectada("relevos_custodia")
                .idRegistroAfectado(idRegistroBitacora)
                .detalleCambio(detalleBitacora)
                .codigoUuidRespaldo(uuidRelevo)
                .build());

        final Integer finalIdRelevo = relevoOpt.map(RelevoCustodia::getIdRelevo).orElse(null);
        final String finalUuid = uuidRelevo;
        return listarRelevosCustodia().stream()
                .filter(r -> (finalIdRelevo != null && Objects.equals(r.getIdRelevo(), finalIdRelevo))
                        || (finalUuid != null && Objects.equals(r.getCodigoVerificacionUuid(), finalUuid))
                        || Objects.equals(r.getIdMovimiento(), idMovimiento)
                        || Objects.equals(r.getIdRelevo(), idMovimiento))
                .findFirst()
                .orElse(null);
    }

    private String formatearTurnoUe(Integer turno) {
        if (turno == null)
            return "Turno Mañana";
        return switch (turno) {
            case 1 -> "Turno Mañana";
            case 2 -> "Turno Tarde";
            case 3 -> "Turno Noche";
            case 4 -> "Turno Continuo";
            default -> "Turno #" + turno;
        };
    }

    private record ResumenAdjuntosMovimiento(
            int cantidadAdjuntos,
            boolean tieneImagenActiva,
            DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen primerPdf) {
        static final ResumenAdjuntosMovimiento VACIO = new ResumenAdjuntosMovimiento(0, false, null);
    }

    private record ResumenAdjuntoSimple(
            Long idAdjunto,
            Integer idMovimiento,
            String nombreArchivo,
            String contentType,
            Long tamanoBytes,
            String hashSha256,
            LocalDateTime fechaSubida,
            Integer usuarioSubidaId) implements DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen {
        @Override
        public Long getIdAdjunto() {
            return idAdjunto;
        }

        @Override
        public Integer getIdMovimiento() {
            return idMovimiento;
        }

        @Override
        public String getNombreArchivo() {
            return nombreArchivo;
        }

        @Override
        public String getContentType() {
            return contentType;
        }

        @Override
        public Long getTamanoBytes() {
            return tamanoBytes;
        }

        @Override
        public String getHashSha256() {
            return hashSha256;
        }

        @Override
        public LocalDateTime getFechaSubida() {
            return fechaSubida;
        }

        @Override
        public Integer getUsuarioSubidaId() {
            return usuarioSubidaId;
        }
    }

    private Map<Integer, ResumenAdjuntosMovimiento> cargarResumenesAdjuntosEnLote(
            List<HistorialMovimiento> movimientos) {
        if (movimientos == null || movimientos.isEmpty() || documentoAdjuntoTramiteRepository == null) {
            return Collections.emptyMap();
        }
        List<Integer> ids = movimientos.stream()
                .map(HistorialMovimiento::getIdMovimiento)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return Collections.emptyMap();
        }
        List<DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen> filas = documentoAdjuntoTramiteRepository
                .findResumenesActivosByMovimientoIds(ids);
        if (filas == null || filas.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<Integer, Integer> conteos = new HashMap<>();
        Map<Integer, Boolean> tieneImagen = new HashMap<>();
        Map<Integer, DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen> primerPdf = new HashMap<>();

        for (DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen fila : filas) {
            Integer idMov = fila.getIdMovimiento();
            if (idMov == null)
                continue;
            conteos.merge(idMov, 1, Integer::sum);
            String ct = fila.getContentType();
            if (ct != null) {
                if (ct.toLowerCase().startsWith("image/")) {
                    tieneImagen.put(idMov, true);
                }
                if ("application/pdf".equalsIgnoreCase(ct) && !primerPdf.containsKey(idMov)) {
                    primerPdf.put(idMov, fila);
                }
            }
        }

        Map<Integer, ResumenAdjuntosMovimiento> resultado = new HashMap<>();
        for (Integer idMov : conteos.keySet()) {
            resultado.put(idMov, new ResumenAdjuntosMovimiento(
                    conteos.getOrDefault(idMov, 0),
                    Boolean.TRUE.equals(tieneImagen.get(idMov)),
                    primerPdf.get(idMov)));
        }
        return resultado;
    }

    private ResumenAdjuntosMovimiento cargarResumenAdjuntos(Integer idMovimiento) {
        if (idMovimiento == null || documentoAdjuntoTramiteRepository == null) {
            return ResumenAdjuntosMovimiento.VACIO;
        }
        List<DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen> filas = documentoAdjuntoTramiteRepository
                .findResumenesActivosByMovimientoIds(List.of(idMovimiento));
        if (filas == null || filas.isEmpty()) {
            return ResumenAdjuntosMovimiento.VACIO;
        }
        boolean tieneImagen = false;
        DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen primerPdf = null;
        for (DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen fila : filas) {
            String ct = fila.getContentType();
            if (ct != null) {
                if (ct.toLowerCase().startsWith("image/")) {
                    tieneImagen = true;
                }
                if ("application/pdf".equalsIgnoreCase(ct) && primerPdf == null) {
                    primerPdf = fila;
                }
            }
        }
        return new ResumenAdjuntosMovimiento(filas.size(), tieneImagen, primerPdf);
    }

    private ResumenAdjuntosMovimiento resumenDesdeAdjuntoPdf(DocumentoAdjuntoTramite adj, int cantidadFallback) {
        if (adj == null) {
            return ResumenAdjuntosMovimiento.VACIO;
        }
        Integer idMov = adj.getHistorialMovimiento() != null ? adj.getHistorialMovimiento().getIdMovimiento() : null;
        Integer idUsuarioSub = adj.getUsuarioSubida() != null ? adj.getUsuarioSubida().getIdUsuario() : null;
        ResumenAdjuntoSimple simple = new ResumenAdjuntoSimple(
                adj.getIdAdjunto(),
                idMov,
                adj.getNombreArchivo(),
                adj.getContentType(),
                adj.getTamanoBytes(),
                adj.getHashSha256(),
                adj.getFechaSubida(),
                idUsuarioSub);
        return new ResumenAdjuntosMovimiento(Math.max(1, cantidadFallback), false, simple);
    }

    private boolean tieneEvidenciaFotografica(HistorialMovimiento m, ResumenAdjuntosMovimiento resumen) {
        boolean enColumna = m != null && m.getEvidenciaFoto() != null && !m.getEvidenciaFoto().isBlank();
        boolean enAdjuntos = resumen != null && resumen.tieneImagenActiva();
        return enColumna || enAdjuntos;
    }

    private HistorialMovimientoDTO mapToDTO(HistorialMovimiento m, boolean tieneFoto) {
        ResumenAdjuntosMovimiento resumen = cargarResumenAdjuntos(m != null ? m.getIdMovimiento() : null);
        return mapToDTO(m, tieneFoto || resumen.tieneImagenActiva(), resumen);
    }

    private HistorialMovimientoDTO mapToDTO(HistorialMovimiento m, boolean tieneFoto,
            ResumenAdjuntosMovimiento resumen) {
        ResumenAdjuntosMovimiento res = resumen != null ? resumen : ResumenAdjuntosMovimiento.VACIO;
        ActivoFijo act = m.getActivoFijo();
        CatalogoBien cat = act != null ? act.getCatalogoBien() : null;
        Ambiente orig = m.getAmbienteOrigen();
        Ambiente dest = m.getAmbienteDestino();

        String nombreEmisor = null;
        Integer rolEmisor = null;
        if (m.getUsuarioEmisor() != null) {
            Usuario uEmisor = usuarioRepository.findById(m.getUsuarioEmisor()).orElse(null);
            if (uEmisor != null) {
                nombreEmisor = uEmisor.getNombres() + " " + uEmisor.getApellidos();
                rolEmisor = uEmisor.getRol();
            }
        }

        String nombreReceptor = null;
        if (m.getUsuarioReceptor() != null) {
            Usuario uReceptor = usuarioRepository.findById(m.getUsuarioReceptor()).orElse(null);
            if (uReceptor != null) {
                nombreReceptor = uReceptor.getNombres() + " " + uReceptor.getApellidos();
            }
        }

        String nombreAutorizador = null;
        if (m.getUsuarioAutorizador() != null) {
            Usuario uAutorizador = usuarioRepository.findById(m.getUsuarioAutorizador()).orElse(null);
            if (uAutorizador != null) {
                nombreAutorizador = uAutorizador.getNombres() + " " + uAutorizador.getApellidos();
            }
        }

        Integer idUe = null;
        String nombreColegio = null;
        if (dest != null && dest.getUnidadEducativa() != null) {
            idUe = dest.getUnidadEducativa().getIdUe();
            nombreColegio = dest.getUnidadEducativa().getNombreColegio();
        } else if (orig != null && orig.getUnidadEducativa() != null) {
            idUe = orig.getUnidadEducativa().getIdUe();
            nombreColegio = orig.getUnidadEducativa().getNombreColegio();
        } else if (act != null && act.getAmbiente() != null && act.getAmbiente().getUnidadEducativa() != null) {
            idUe = act.getAmbiente().getUnidadEducativa().getIdUe();
            nombreColegio = act.getAmbiente().getUnidadEducativa().getNombreColegio();
        }

        if (idUe == null || nombreColegio == null) {
            Ambiente ambRef = (dest != null) ? dest
                    : ((orig != null) ? orig : (act != null ? act.getAmbiente() : null));
            if (ambRef != null) {
                SieInfraestructura sie = ambRef.getSieInfraestructura();
                if (sie != null && sie.getUeResponsable() != null) {
                    if (idUe == null)
                        idUe = sie.getUeResponsable().getIdUe();
                    if (nombreColegio == null)
                        nombreColegio = sie.getUeResponsable().getNombreColegio();
                }
                if (idUe == null && act != null && act.getUsuarioCustodio() != null) {
                    Usuario uCustodio = usuarioRepository.findById(act.getUsuarioCustodio()).orElse(null);
                    if (uCustodio != null && uCustodio.getUnidadEducativa() != null) {
                        idUe = uCustodio.getUnidadEducativa().getIdUe();
                        if (nombreColegio == null)
                            nombreColegio = uCustodio.getUnidadEducativa().getNombreColegio();
                    }
                }
                if (nombreColegio == null && sie != null && sie.getNombreEdificio() != null) {
                    nombreColegio = "Compartido - " + sie.getNombreEdificio();
                }
            } else if (act != null && act.getUsuarioCustodio() != null) {
                Usuario uCustodio = usuarioRepository.findById(act.getUsuarioCustodio()).orElse(null);
                if (uCustodio != null && uCustodio.getUnidadEducativa() != null) {
                    if (idUe == null)
                        idUe = uCustodio.getUnidadEducativa().getIdUe();
                    if (nombreColegio == null)
                        nombreColegio = uCustodio.getUnidadEducativa().getNombreColegio();
                }
            }
            if (nombreColegio == null) {
                nombreColegio = "Ambiente Compartido";
            }
        }

        DocumentoAdjuntoTramiteRepository.DocumentoAdjuntoResumen primerPdf = res.primerPdf();
        Integer idUsuarioSubidaPdf = primerPdf != null ? primerPdf.getUsuarioSubidaId() : null;
        String nombreSubioExp = null;
        if (idUsuarioSubidaPdf != null) {
            Usuario uSub = usuarioRepository.findById(idUsuarioSubidaPdf).orElse(null);
            if (uSub != null) {
                nombreSubioExp = ((uSub.getNombres() != null ? uSub.getNombres() : "") + " "
                        + (uSub.getApellidos() != null ? uSub.getApellidos() : "")).trim();
            }
        }

        Integer idCustodio = act != null ? act.getUsuarioCustodio() : null;
        String nombreCustodio = null;
        boolean esActivoBajaDefinitiva = act != null
                && (Boolean.TRUE.equals(act.getMarcaBaja()) || Objects.equals(act.getEstadoLegal(), 4));
        if (esActivoBajaDefinitiva) {
            nombreCustodio = "Sin custodio (Dado de Baja)";
        } else if (idCustodio != null) {
            Usuario uCustodio = usuarioRepository.findById(idCustodio).orElse(null);
            if (uCustodio != null) {
                nombreCustodio = ((uCustodio.getNombres() != null ? uCustodio.getNombres() : "") + " "
                        + (uCustodio.getApellidos() != null ? uCustodio.getApellidos() : "")).trim();
            }
        }

        int cantidadTablaAdjuntos = res.cantidadAdjuntos();
        int totalDocsAdjuntos = cantidadTablaAdjuntos;
        if (totalDocsAdjuntos == 0) {
            // Fallback legado únicamente cuando el expediente histórico tiene 0 registros
            // en documentos_adjuntos_tramite
            if (primerPdf != null) {
                totalDocsAdjuntos++;
            }
            if (m.getEvidenciaFoto() != null && !m.getEvidenciaFoto().isBlank()) {
                totalDocsAdjuntos++;
            }
        }

        return HistorialMovimientoDTO.builder()
                .idMovimiento(m.getIdMovimiento())
                .idActivo(act != null ? act.getIdActivo() : null)
                .codigoPatrimonial(act != null ? act.getCodigoPatrimonial() : null)
                .nombreBien(cat != null ? cat.getNombreBien() : null)
                .tipoMovimiento(m.getTipoMovimiento())
                .nombreTipoMovimiento(resolverNombreTipoMovimiento(m.getTipoMovimiento()))
                .estadoMovimiento(m.getEstadoMovimiento())
                .estadoTramite(m.getEstadoMovimiento())
                .usuarioEmisor(m.getUsuarioEmisor())
                .nombreUsuarioEmisor(nombreEmisor)
                .rolUsuarioEmisor(rolEmisor)
                .usuarioReceptor(m.getUsuarioReceptor())
                .nombreUsuarioReceptor(nombreReceptor)
                .usuarioAutorizador(m.getUsuarioAutorizador())
                .nombreUsuarioAutorizador(nombreAutorizador)
                .idAmbienteOrigen(orig != null ? orig.getIdAmbiente() : null)
                .nombreAmbienteOrigen(orig != null ? orig.getNombreAmbiente() : null)
                .tipoUsoAmbienteOrigen(orig != null ? orig.getTipoUso() : null)
                .idAmbienteDestino(dest != null ? dest.getIdAmbiente() : null)
                .nombreAmbienteDestino(dest != null ? dest.getNombreAmbiente() : null)
                .tipoUsoAmbienteDestino(dest != null ? dest.getTipoUso() : null)
                .idUe(idUe)
                .nombreColegio(nombreColegio)
                .coordenadasGps(m.getCoordenadasGps())
                .observaciones(m.getObservaciones())
                .nroResolucionRespaldo(m.getNroResolucionRespaldo())
                .codigoVerificacionUuid(m.getCodigoVerificacionUuid())
                .fechaHoraMovimiento(m.getFechaHoraMovimiento())
                .fechaAutorizacion(m.getFechaAutorizacion())
                .tieneEvidenciaFotografica(tieneFoto)
                .estaSellado(m.getEstaSellado())
                .tieneDocumentoSellado(
                        (m.getDocumentoRespaldoSellado() != null && m.getDocumentoRespaldoSellado().length > 0)
                                || tieneActaDotacionFallback(m)
                                || tieneActaTransferenciaFallback(m))
                .evidenciaFoto(m.getEvidenciaFoto() != null ? m.getEvidenciaFoto()
                        : (act != null ? act.getEvidenciaFoto() : null))
                .dictamenUbm(m.getDictamenUbm())
                .fechaObservacionUbm(m.getFechaObservacionUbm())
                .estadoFisico(act != null ? act.getEstadoFisico() : null)
                .esOperativo(act != null ? act.getEsOperativo() : null)
                .tieneExpedientePdf(primerPdf != null)
                .expedienteNombreArchivo(primerPdf != null ? primerPdf.getNombreArchivo() : null)
                .expedienteTamanoBytes(primerPdf != null ? primerPdf.getTamanoBytes() : null)
                .expedienteHashSha256(primerPdf != null ? primerPdf.getHashSha256() : null)
                .expedienteFechaSubida(primerPdf != null ? primerPdf.getFechaSubida() : null)
                .expedienteUsuarioSubida(idUsuarioSubidaPdf)
                .expedienteNombreUsuarioSubida(nombreSubioExp)
                .cantidadAdjuntos(cantidadTablaAdjuntos)
                .totalDocumentosAdjuntos(totalDocsAdjuntos)
                .usuarioCustodio(idCustodio)
                .nombreUsuarioCustodio(nombreCustodio)
                .descripcionActivo(cat != null ? cat.getDescripcion() : null)
                .nombreCategoria(cat != null ? resolverNombreCategoriaSeguro(cat.getCategoria()) : null)
                .tipoBaja(m.getTipoBaja() != null ? m.getTipoBaja() : (act != null ? act.getTipoBaja() : null))
                .nombreTipoBaja(resolverNombreTipoBaja(
                        m.getTipoBaja() != null ? m.getTipoBaja() : (act != null ? act.getTipoBaja() : null)))
                .build();
    }

    private String resolverNombreTipoMovimiento(Integer tipoMovimiento) {
        if (tipoMovimiento == null)
            return "Movimiento Patrimonial";
        return switch (tipoMovimiento) {
            case 1 -> "Asignación Inicial";
            case 2 -> "Traslado de Ambiente Interno";
            case 3 -> "Relevo de Custodia Directiva";
            case 4 -> "Traspaso Interinstitucional";
            case 5 -> "Reasignación Masiva UBM";
            case 6 -> "Solicitud de Baja Definitiva";
            case 7 -> "Mantenimiento / Reparación Técnica";
            case 8 -> "Inspección Física In Situ";
            case 9 -> "Transferencia de Custodia entre U.E.";
            default -> "Movimiento Patrimonial";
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

    private String resolverNombreCategoriaSeguro(Integer cat) {
        if (cat == null)
            return null;
        if (conceptoRepository != null) {
            try {
                Optional<Concepto> c = conceptoRepository.findByGrupoIdAndCodigoAndMarcaBajaFalse(6, cat);
                if (c.isPresent() && c.get().getDescripcion() != null && !c.get().getDescripcion().isBlank()) {
                    return c.get().getDescripcion().trim();
                }
            } catch (Exception ignored) {
                // fallback
            }
        }
        return bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoServiceImpl.formatearNombreCategoria(cat);
    }

    private void validarArchivoPdf(byte[] bytes, String nombreArchivo) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("El archivo PDF del expediente está vacío (0 bytes)");
        }
        if (bytes.length < 4) {
            throw new IllegalArgumentException(
                    "El archivo debe ser un documento PDF válido (cabecera %PDF no encontrada)");
        }
        long maxBytes = 15L * 1024 * 1024; // 15 MB
        if (bytes.length > maxBytes) {
            throw new IllegalArgumentException("El archivo excede el tamaño máximo permitido de 15 MB");
        }
        // Verificar firma mágica %PDF- (hex: 25 50 44 46)
        if (bytes[0] != 0x25 || bytes[1] != 0x50 || bytes[2] != 0x44 || bytes[3] != 0x46) {
            throw new IllegalArgumentException(
                    "El archivo debe ser un documento PDF válido (cabecera %PDF no encontrada)");
        }
    }

    private String calcularSha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(bytes);
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                    hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error al calcular hash SHA-256 del documento PDF", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialMovimientoDTO> listarTramitesBajas(Integer idUe) {
        log.info("Listando trámites de daño y bajas para UE ID: {}", idUe);
        List<HistorialMovimiento> movimientos;
        if (idUe != null && idUe > 0) {
            movimientos = historialMovimientoRepository.findBajasPorUnidadEducativa(idUe);
        } else {
            movimientos = historialMovimientoRepository.findBajasYReportesDano();
        }

        Map<Integer, ResumenAdjuntosMovimiento> resumenes = cargarResumenesAdjuntosEnLote(movimientos);
        return movimientos.stream()
                .map(m -> {
                    ResumenAdjuntosMovimiento resumen = resumenes.getOrDefault(m.getIdMovimiento(),
                            ResumenAdjuntosMovimiento.VACIO);
                    boolean tieneFoto = tieneEvidenciaFotografica(m, resumen);
                    return mapToDTO(m, tieneFoto, resumen);
                })
                .toList();
    }

    private void validarSinRelevoAbiertoBaja(ActivoFijo activo, Ambiente ambienteFallback, Usuario operador) {
        if (relevoCustodiaRepository == null) {
            return;
        }
        java.util.LinkedHashSet<Integer> uesAfectadas = new java.util.LinkedHashSet<>();
        Ambiente amb = (activo != null && activo.getAmbiente() != null) ? activo.getAmbiente() : ambienteFallback;
        if (amb != null && amb.getUnidadEducativa() != null && amb.getUnidadEducativa().getIdUe() != null) {
            uesAfectadas.add(amb.getUnidadEducativa().getIdUe());
        }
        if (amb != null && amb.getSieInfraestructura() != null && amb.getSieInfraestructura().getUeResponsable() != null
                && amb.getSieInfraestructura().getUeResponsable().getIdUe() != null) {
            uesAfectadas.add(amb.getSieInfraestructura().getUeResponsable().getIdUe());
        }
        if (operador != null && operador.getUnidadEducativa() != null
                && operador.getUnidadEducativa().getIdUe() != null) {
            uesAfectadas.add(operador.getUnidadEducativa().getIdUe());
        }
        for (Integer idUe : uesAfectadas) {
            if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(idUe, ESTADOS_RELEVO_ABIERTO)) {
                throw new IllegalStateException(
                        "Operación bloqueada: la Unidad Educativa tiene un Relevo de Custodia abierto (PENDIENTE_FIRMA / EN_VALIDACION_UBM) y no se pueden registrar ni dictaminar bajas hasta concluir el relevo.");
            }
        }
    }

    private void validarPertenenciaReportanteBaja(Usuario informante, ActivoFijo activo) {
        if (informante == null || activo == null)
            return;
        // Si es el custodio nominal del bien, siempre tiene jurisdicción
        if (activo.getUsuarioCustodio() != null
                && Objects.equals(activo.getUsuarioCustodio(), informante.getIdUsuario())) {
            return;
        }
        Ambiente amb = activo.getAmbiente();
        UnidadEducativa ueOp = informante.getUnidadEducativa();
        if (amb == null || ueOp == null) {
            return;
        }
        Integer idUeAmb = amb.getUnidadEducativa() != null ? amb.getUnidadEducativa().getIdUe() : null;
        if (idUeAmb != null && Objects.equals(idUeAmb, ueOp.getIdUe())) {
            return;
        }
        if (Objects.equals(informante.getRol(), 4) && idUeAmb != null
                && esDirectorTitularDeLaUe(informante, idUeAmb, amb.getUnidadEducativa())) {
            return;
        }
        // Si es ambiente compartido (o sin UE exclusiva), permitir a personal del mismo
        // edificio SIE
        Integer idSieAmb = resolverIdSieAmbiente(amb);
        Integer idSieOp = ueOp.getSieInfraestructura() != null ? ueOp.getSieInfraestructura().getIdSieInfraestructura()
                : null;
        boolean ambCompartido = Objects.equals(amb.getTipoUso(), 2) || idUeAmb == null;
        if (ambCompartido && idSieAmb != null && idSieOp != null && Objects.equals(idSieAmb, idSieOp)) {
            return;
        }
        if (idUeAmb != null && !Objects.equals(idUeAmb, ueOp.getIdUe())) {
            throw new SecurityException(
                    "Acceso denegado: no puede reportar daños de un activo perteneciente a otra Unidad Educativa.");
        }
    }

    private byte[] resolverBytesPdfResolucionUbm(ResolucionBajaUbmDTO dto) {
        if (dto == null)
            return null;
        if (dto.getArchivoResolucionPdf() != null && dto.getArchivoResolucionPdf().length > 0) {
            validarArchivoPdf(dto.getArchivoResolucionPdf(), "resolucion_baja_ubm.pdf");
            return dto.getArchivoResolucionPdf();
        }
        if (dto.getArchivoResolucionPdfBase64() != null && !dto.getArchivoResolucionPdfBase64().isBlank()) {
            String raw = dto.getArchivoResolucionPdfBase64().trim();
            if (raw.startsWith("data:") && raw.contains(";base64,")) {
                raw = raw.substring(raw.indexOf(";base64,") + 8);
            }
            byte[] decoded;
            try {
                decoded = java.util.Base64.getDecoder().decode(raw);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "El PDF de la Resolución Administrativa en Base64 está corrupto o inválido.");
            }
            validarArchivoPdf(decoded, "resolucion_baja_ubm.pdf");
            return decoded;
        }
        return null;
    }

    private String resolverNombreColegioBaja(ActivoFijo activo, Ambiente ambFallback, Usuario dirFallback) {
        Ambiente amb = (activo != null && activo.getAmbiente() != null) ? activo.getAmbiente() : ambFallback;
        if (amb != null && amb.getUnidadEducativa() != null && amb.getUnidadEducativa().getNombreColegio() != null) {
            return amb.getUnidadEducativa().getNombreColegio();
        }
        if (amb != null && amb.getSieInfraestructura() != null && amb.getSieInfraestructura().getUeResponsable() != null
                && amb.getSieInfraestructura().getUeResponsable().getNombreColegio() != null) {
            return amb.getSieInfraestructura().getUeResponsable().getNombreColegio();
        }
        if (dirFallback != null && dirFallback.getUnidadEducativa() != null
                && dirFallback.getUnidadEducativa().getNombreColegio() != null) {
            return dirFallback.getUnidadEducativa().getNombreColegio();
        }
        return "Unidad Educativa";
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO reportarDanoActivo(ReporteDanoCreateDTO dto) {
        log.info("Reportando daño de activo ID: {} por usuario ID: {}", dto.getIdActivo(), dto.getUsuarioReporto());

        if (dto.getEvidenciaFoto() == null || dto.getEvidenciaFoto().isBlank()) {
            throw new IllegalArgumentException("La evidencia fotográfica del daño o deterioro es obligatoria");
        }

        String sha256Inicial = null;
        String nombreArchivoInicial = null;
        if (dto.getArchivoExpedientePdf() != null) {
            validarArchivoPdf(dto.getArchivoExpedientePdf(), dto.getNombreArchivoExpedientePdf());
            sha256Inicial = calcularSha256(dto.getArchivoExpedientePdf());
            nombreArchivoInicial = (dto.getNombreArchivoExpedientePdf() != null
                    && !dto.getNombreArchivoExpedientePdf().isBlank())
                            ? dto.getNombreArchivoExpedientePdf()
                            : "expediente_reporte_dano.pdf";
        }

        validarTipoBajaSiPresente(dto.getTipoBaja());

        if (dto.getUsuarioReporto() == null) {
            throw new SecurityException("Acceso denegado: debe especificar un usuario reportante válido.");
        }
        Usuario informante = usuarioRepository.findById(dto.getUsuarioReporto())
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(
                        () -> new SecurityException("Acceso denegado: usuario reportante no encontrado o inactivo."));
        Integer rolInformanteObj = informante.getRol();
        if (!Objects.equals(rolInformanteObj, 4) && !Objects.equals(rolInformanteObj, 5)
                && !Objects.equals(rolInformanteObj, 6)) {
            throw new SecurityException(
                    "Acceso denegado: únicamente Director (Rol 4), Secretaría (Rol 5) o Conserje (Rol 6) pueden reportar daños en aula.");
        }
        int rolInformante = rolInformanteObj;

        ActivoFijo activo = activoFijoRepository.findById(dto.getIdActivo())
                .orElseThrow(
                        () -> new IllegalArgumentException("Activo fijo no encontrado con ID: " + dto.getIdActivo()));

        if (Boolean.TRUE.equals(activo.getMarcaBaja()) || Objects.equals(activo.getEstadoLegal(), 4)) {
            throw new IllegalStateException(
                    "No se puede reportar daño: el activo ya se encuentra dado de baja definitiva.");
        }
        if (Objects.equals(activo.getEstadoLegal(), 2)) {
            throw new IllegalStateException(
                    "No se puede reportar daño: el activo se encuentra en trámite transitorio de dotación/incorporación.");
        }
        if (tieneTramiteBajaAbierto(activo.getIdActivo())) {
            throw new IllegalStateException(
                    "No se puede registrar un nuevo reporte: el activo ya cuenta con un trámite de daño/baja abierto.");
        }

        validarPertenenciaReportanteBaja(informante, activo);
        validarSinRelevoAbiertoBaja(activo, activo.getAmbiente(), informante);

        activo.setEstadoFisico(dto.getNuevoEstadoFisico());
        activo.setEsOperativo(dto.getEsOperativo() != null ? dto.getEsOperativo() : false);
        activo.setEvidenciaFoto(dto.getEvidenciaFoto());
        activo.setFechaModificacion(LocalDateTime.now());
        activo.setUsuarioModificacion(dto.getUsuarioReporto());

        if (dto.getNuevoEstadoFisico() != null && dto.getNuevoEstadoFisico() == 4) {
            activo.setEsOperativo(false);
            activo.setEstadoLegal(3); // 3 = Congelado por trámite de baja
        }
        activoFijoRepository.save(activo);

        String uuid = UUID.randomUUID().toString();
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setActivoFijo(activo);
        mov.setTipoMovimiento(6); // 6 = Solicitud de Baja / Reporte de Daño
        mov.setEstadoMovimiento(1); // 1 = EN_REVISION_DIRECTOR
        mov.setUsuarioEmisor(dto.getUsuarioReporto());
        mov.setAmbienteOrigen(activo.getAmbiente());
        mov.setAmbienteDestino(activo.getAmbiente());
        mov.setObservaciones(dto.getObservacion());
        mov.setEvidenciaFoto(dto.getEvidenciaFoto());
        if (dto.getTipoBaja() != null) {
            mov.setTipoBaja(dto.getTipoBaja());
        }
        mov.setCodigoVerificacionUuid(uuid);
        mov.setFechaHoraMovimiento(LocalDateTime.now());

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

        DocumentoAdjuntoTramite adjuntoInicialGuardado = null;
        if (dto.getArchivoExpedientePdf() != null) {
            LocalDateTime fechaSubidaPdf = LocalDateTime.now();
            DocumentoAdjuntoTramite adj = DocumentoAdjuntoTramite.builder()
                    .historialMovimiento(guardado)
                    .tipoDocumento("EXPEDIENTE_PRINCIPAL")
                    .descripcion("Expediente PDF adjuntado en reporte inicial de daño")
                    .nombreArchivo(nombreArchivoInicial)
                    .contentType("application/pdf")
                    .tamanoBytes((long) dto.getArchivoExpedientePdf().length)
                    .hashSha256(sha256Inicial)
                    .archivoBytes(dto.getArchivoExpedientePdf())
                    .usuarioSubida(informante)
                    .fechaSubida(fechaSubidaPdf)
                    .marcaBaja(false)
                    .build();
            adjuntoInicialGuardado = documentoAdjuntoTramiteRepository.save(adj);
            if (adjuntoInicialGuardado == null) {
                adjuntoInicialGuardado = adj;
            }
        }

        // Notificación inteligente al Director (Exclusivo vs Compartido)
        Ambiente amb = activo.getAmbiente();
        String rolTexto = (rolInformante == 6) ? "Conserjería"
                : (rolInformante == 5 ? "Secretaría" : "Personal escolar");
        String nombreBien = (activo.getCatalogoBien() != null) ? activo.getCatalogoBien().getNombreBien()
                : "Activo escolar";
        String codPatrimonial = activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial() : "";
        String nombreAmbiente = amb != null ? amb.getNombreAmbiente() : "Aula";

        if (amb != null && amb.getTipoUso() != null && amb.getTipoUso() == 2) {
            // CASO B — Ambiente de Uso Compartido (tipo_uso = 2)
            // Notificar nominalmente a TODOS los directores de las UEs que cohabitan esa
            // infraestructura
            Integer idSie = amb.getSieInfraestructura() != null ? amb.getSieInfraestructura().getIdSieInfraestructura()
                    : null;
            if (idSie != null) {
                List<UnidadEducativa> uesCompartidas = unidadEducativaRepository
                        .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
                for (UnidadEducativa ueItem : uesCompartidas) {
                    List<Usuario> directores = usuarioRepository
                            .findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ueItem.getIdUe());
                    for (Usuario dir : directores) {
                        try {
                            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                    .usuarioDestino(dir.getIdUsuario())
                                    .rolDestino(4)
                                    .tipoNotificacion(1) // Alerta de daño
                                    .tituloAlerta("Daño Reportado en Ambiente Compartido: " + nombreAmbiente)
                                    .mensajeAlerta("[REPORTE DE DAÑO EN ESPACIO COMPARTIDO] " + rolTexto
                                            + " reportó deterioro en el activo " +
                                            codPatrimonial + " (" + nombreBien + ") ubicado en " + nombreAmbiente +
                                            " (Edificio "
                                            + (amb.getSieInfraestructura() != null
                                                    ? amb.getSieInfraestructura().getNombreEdificio()
                                                    : "")
                                            +
                                            "). Requiere evaluación y visto bueno directivo.")
                                    .build());
                        } catch (Exception ex) {
                            log.warn("Aviso al notificar director de predio compartido: {}", ex.getMessage());
                        }
                    }
                }
            }
        } else {
            // CASO A — Ambiente de Uso Exclusivo (tipo_uso = 1 o nulo)
            Integer idUe = (amb != null && amb.getUnidadEducativa() != null)
                    ? amb.getUnidadEducativa().getIdUe()
                    : (informante != null && informante.getUnidadEducativa() != null
                            ? informante.getUnidadEducativa().getIdUe()
                            : null);

            List<Usuario> directores = (idUe != null)
                    ? usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, idUe)
                    : List.of();

            if (!directores.isEmpty()) {
                for (Usuario dir : directores) {
                    try {
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .usuarioDestino(dir.getIdUsuario())
                                .rolDestino(4)
                                .tipoNotificacion(1) // Alerta de daño
                                .tituloAlerta("Nuevo Reporte de Daño en Aula: " + nombreAmbiente)
                                .mensajeAlerta("[REPORTE DE DAÑO] " + rolTexto + " reportó deterioro en el activo " +
                                        codPatrimonial + " (" + nombreBien + ") en " + nombreAmbiente
                                        + ". Requiere su visto bueno directivo.")
                                .build());
                    } catch (Exception ex) {
                        log.warn("Aviso al notificar director de ambiente exclusivo: {}", ex.getMessage());
                    }
                }
            } else if (activo.getUsuarioCustodio() != null) {
                try {
                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                            .usuarioDestino(activo.getUsuarioCustodio())
                            .tipoNotificacion(1)
                            .tituloAlerta("Nuevo Reporte de Daño en Aula: " + nombreAmbiente)
                            .mensajeAlerta("[REPORTE DE DAÑO] " + rolTexto + " reportó deterioro en el activo " +
                                    codPatrimonial + " (" + nombreBien + "). Requiere su visto bueno.")
                            .build());
                } catch (Exception ex) {
                    log.warn("Aviso al notificar custodio: {}", ex.getMessage());
                }
            }
        }

        String nombreColegioRep = resolverNombreColegioBaja(activo, amb, informante);
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioReporto())
                .accionRealizada("REPORTE_DANO_ACTIVO")
                .tablaAfectada("historial_movimientos")
                .idRegistroAfectado(guardado.getIdMovimiento())
                .detalleCambio(String.format("Reporte de daño del activo %s (%s) en %s — %s. Motivo/Obs: %s",
                        codPatrimonial, nombreBien, nombreColegioRep, nombreAmbiente,
                        dto.getObservacion() != null ? dto.getObservacion().trim() : "-"))
                .codigoUuidRespaldo(uuid)
                .build());

        if (adjuntoInicialGuardado != null) {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(dto.getUsuarioReporto())
                    .accionRealizada("SUBIDA_EXPEDIENTE_PDF_INICIAL")
                    .tablaAfectada("documentos_adjuntos_tramite")
                    .idRegistroAfectado(guardado.getIdMovimiento())
                    .detalleCambio(
                            "Expediente PDF adjuntado en reporte inicial por usuario ID " + dto.getUsuarioReporto() +
                                    ". Archivo: " + adjuntoInicialGuardado.getNombreArchivo() + " ("
                                    + adjuntoInicialGuardado.getTamanoBytes() + " bytes, SHA256: "
                                    + adjuntoInicialGuardado.getHashSha256() + ")")
                    .codigoUuidRespaldo(uuid)
                    .build());
        }

        log.info("Reporte de daño registrado con éxito con UUID: {}", uuid);
        ResumenAdjuntosMovimiento resumenInicial = adjuntoInicialGuardado != null
                ? resumenDesdeAdjuntoPdf(adjuntoInicialGuardado, 1)
                : ResumenAdjuntosMovimiento.VACIO;
        return mapToDTO(guardado, true, resumenInicial);
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO procesarVistoBuenoDirector(Integer idMovimiento, VistoBuenoDirectorDTO dto) {
        log.info("Procesando visto bueno directivo para movimiento ID: {}, acción: {}", idMovimiento, dto.getAccion());

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento));

        if (mov.getEstadoMovimiento() != null) {
            if (mov.getEstadoMovimiento() == 3) {
                throw new IllegalStateException(
                        "No es posible procesar el visto bueno: el trámite ya fue enviado y se encuentra en proceso de dictamen por la UBM");
            }
            if (mov.getEstadoMovimiento() == 4) {
                throw new IllegalStateException(
                        "No es posible procesar el visto bueno: la baja patrimonial ya fue aprobada definitivamente por la UBM");
            }
            if (mov.getEstadoMovimiento() == 6) {
                throw new IllegalStateException(
                        "No es posible procesar el visto bueno: el trámite de baja fue rechazado definitivamente y se encuentra cerrado.");
            }
            if (mov.getEstadoMovimiento() == 7) {
                throw new IllegalStateException(
                        "No es posible procesar el visto bueno: el trámite ya fue cerrado para reparación interna en el colegio.");
            }
            if (mov.getEstadoMovimiento() != 1 && mov.getEstadoMovimiento() != 5) {
                throw new IllegalStateException(
                        "No es posible procesar el visto bueno en el estado actual del trámite ("
                                + mov.getEstadoMovimiento() + ").");
            }
        }

        if (dto.getIdUsuarioDirector() == null) {
            throw new SecurityException(
                    "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.");
        }

        Usuario director = usuarioRepository.findById(dto.getIdUsuarioDirector())
                .orElseThrow(() -> new SecurityException(
                        "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja."));

        ActivoFijo activo = mov.getActivoFijo();
        UnidadEducativa ueJurisdiccion = validarJurisdiccionDirectivaActivo(director, activo, mov.getAmbienteOrigen());
        validarSinRelevoAbiertoBaja(activo, mov.getAmbienteOrigen(), director);

        boolean esReenvioTrasObservacion = mov.getEstadoMovimiento() != null && mov.getEstadoMovimiento() == 5;
        if (esReenvioTrasObservacion) {
            if (mov.getFechaObservacionUbm() == null) {
                mov.setFechaObservacionUbm(
                        mov.getFechaAutorizacion() != null ? mov.getFechaAutorizacion() : LocalDateTime.now());
            }
            mov.setNroResolucionRespaldo(null);
        }

        mov.setUsuarioAutorizador(dto.getIdUsuarioDirector());
        mov.setFechaAutorizacion(LocalDateTime.now());

        String obsExistente = mov.getObservaciones() != null ? mov.getObservaciones() : "";
        String obsDirectiva = (dto.getObservacionesDirectivas() != null && !dto.getObservacionesDirectivas().isBlank())
                ? " | [VoBo Director]: " + dto.getObservacionesDirectivas().trim()
                : "";
        mov.setObservaciones(obsExistente + obsDirectiva);

        String nombreBien = (activo != null && activo.getCatalogoBien() != null)
                ? activo.getCatalogoBien().getNombreBien()
                : "Activo escolar";
        String codPatrimonial = (activo != null) ? activo.getCodigoPatrimonial() : "";
        DocumentoAdjuntoTramite adjuntoSubidoEnVoBo = null;

        String estadoFisicoReparacionTexto = null;
        if ("REPARAR_EN_COLEGIO".equalsIgnoreCase(dto.getAccion())) {
            Integer estadoFisicoResultante = dto.getNuevoEstadoFisico() != null ? dto.getNuevoEstadoFisico() : 2; // 2 = REGULAR por defecto
            if (!Objects.equals(estadoFisicoResultante, 1)
                    && !Objects.equals(estadoFisicoResultante, 2)
                    && !Objects.equals(estadoFisicoResultante, 3)) {
                throw new IllegalArgumentException(
                        "Un activo rehabilitado por reparación debe quedar en estado físico Bueno, Regular o Malo (no Irreparable).");
            }
            estadoFisicoReparacionTexto = bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoServiceImpl
                    .formatearNombreEstadoFisico(estadoFisicoResultante);

            mov.setEstadoMovimiento(7); // 7 = CERRADO_REPARACION_INTERNA (separado de 5 = OBSERVADO_UBM)
            if (activo != null) {
                activo.setEstadoLegal(1); // Restaura a estado patrimonial de alta / vigente
                activo.setMarcaBaja(false); // Mantiene el bien vigente
                activo.setEsOperativo(true); // Rehabilita a OPERATIVO (EN USO)
                activo.setEstadoFisico(estadoFisicoResultante); // 1=BUENO, 2=REGULAR, 3=MALO
                activo.setTipoBaja(null); // Limpia causal de baja al ser rehabilitado
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(dto.getIdUsuarioDirector());
                activoFijoRepository.save(activo);
            }

            String mensajeReparacion = "[DISPOSICIÓN DIRECTIVA - REHABILITADO EN USO] El activo "
                    + codPatrimonial + " (" + nombreBien
                    + ") fue derivado a reparación interna y rehabilitado a OPERATIVO (EN USO) con estado físico "
                    + estadoFisicoReparacionTexto + ". Instrucción: "
                    + (dto.getObservacionesDirectivas() != null && !dto.getObservacionesDirectivas().isBlank()
                            ? dto.getObservacionesDirectivas().trim()
                            : "Coordinar arreglo interno.");

            // Notifica al usuario que reportó el daño (Conserje o Secretaría)
            if (notificacionService != null && mov.getUsuarioEmisor() != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(mov.getUsuarioEmisor())
                        .tipoNotificacion(3)
                        .tituloAlerta("Disposición Directiva: Reparación en Colegio (" + estadoFisicoReparacionTexto + ")")
                        .mensajeAlerta(mensajeReparacion)
                        .build());
            }
            // Notifica también al Director indicando estado físico resultante y retorno a En Uso
            if (notificacionService != null && dto.getIdUsuarioDirector() != null
                    && !Objects.equals(dto.getIdUsuarioDirector(), mov.getUsuarioEmisor())) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(dto.getIdUsuarioDirector())
                        .tipoNotificacion(3)
                        .tituloAlerta("Activo Rehabilitado a En Uso (" + estadoFisicoReparacionTexto + ")")
                        .mensajeAlerta(mensajeReparacion)
                        .build());
            }
        } else if ("SOLICITAR_BAJA_UBM".equalsIgnoreCase(dto.getAccion())) {
            validarTipoBajaSiPresente(dto.getTipoBaja());
            if (dto.getTipoBaja() != null) {
                mov.setTipoBaja(dto.getTipoBaja());
            }
            // Regla: Para solicitar la baja a UBM, al menos un documento PDF activo en
            // documentos_adjuntos_tramite es OBLIGATORIO
            if (dto.getArchivoExpedientePdf() != null && dto.getArchivoExpedientePdf().length > 0) {
                validarArchivoPdf(dto.getArchivoExpedientePdf(), dto.getNombreArchivoExpedientePdf());
                String sha256 = calcularSha256(dto.getArchivoExpedientePdf());
                String nombreNuevo = (dto.getNombreArchivoExpedientePdf() != null
                        && !dto.getNombreArchivoExpedientePdf().isBlank())
                                ? dto.getNombreArchivoExpedientePdf()
                                : "expediente_baja.pdf";

                Optional<DocumentoAdjuntoTramite> pdfPrevioOpt = documentoAdjuntoTramiteRepository
                        .findFirstByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCaseOrderByFechaSubidaAscIdAdjuntoAsc(
                                idMovimiento, "application/pdf");
                boolean esReemplazo = pdfPrevioOpt.isPresent();
                String detalleBitacora;
                if (esReemplazo) {
                    DocumentoAdjuntoTramite previo = pdfPrevioOpt.get();
                    detalleBitacora = String.format(
                            "Expediente PDF reemplazado por Director ID %d. Archivo previo: %s (%d bytes, SHA256: %s) -> Nuevo archivo: %s (%d bytes, SHA256: %s)",
                            dto.getIdUsuarioDirector(),
                            previo.getNombreArchivo(),
                            previo.getTamanoBytes(),
                            previo.getHashSha256(),
                            nombreNuevo,
                            dto.getArchivoExpedientePdf().length,
                            sha256);
                    previo.setMarcaBaja(true);
                    documentoAdjuntoTramiteRepository.save(previo);
                } else {
                    detalleBitacora = String.format(
                            "Expediente PDF adjuntado en Visto Bueno por Director ID %d. Archivo: %s (%d bytes, SHA256: %s)",
                            dto.getIdUsuarioDirector(),
                            nombreNuevo,
                            dto.getArchivoExpedientePdf().length,
                            sha256);
                }

                DocumentoAdjuntoTramite nuevoAdjunto = DocumentoAdjuntoTramite.builder()
                        .historialMovimiento(mov)
                        .tipoDocumento("EXPEDIENTE_PRINCIPAL")
                        .descripcion("Expediente PDF adjuntado en Visto Bueno del Director")
                        .nombreArchivo(nombreNuevo)
                        .contentType("application/pdf")
                        .tamanoBytes((long) dto.getArchivoExpedientePdf().length)
                        .hashSha256(sha256)
                        .archivoBytes(dto.getArchivoExpedientePdf())
                        .usuarioSubida(director)
                        .fechaSubida(LocalDateTime.now())
                        .marcaBaja(false)
                        .build();
                adjuntoSubidoEnVoBo = documentoAdjuntoTramiteRepository.save(nuevoAdjunto);
                if (adjuntoSubidoEnVoBo == null) {
                    adjuntoSubidoEnVoBo = nuevoAdjunto;
                }

                bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                        .idUsuario(dto.getIdUsuarioDirector())
                        .accionRealizada(esReemplazo ? "REEMPLAZO_EXPEDIENTE_PDF" : "SUBIDA_EXPEDIENTE_PDF")
                        .tablaAfectada("documentos_adjuntos_tramite")
                        .idRegistroAfectado(mov.getIdMovimiento())
                        .detalleCambio(detalleBitacora)
                        .codigoUuidRespaldo(mov.getCodigoVerificacionUuid())
                        .build());
            } else {
                boolean tienePdfActivo = documentoAdjuntoTramiteRepository
                        .existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(
                                idMovimiento, "application/pdf");
                if (!tienePdfActivo) {
                    throw new IllegalArgumentException(
                            "El expediente PDF escaneado es obligatorio para solicitar la baja patrimonial ante la UBM. Debe adjuntar el documento de respaldo.");
                }
            }

            mov.setEstadoMovimiento(3); // 3 = PENDIENTE_APROBACION_UBM
            if (activo != null) {
                activo.setEstadoLegal(3); // Congelado por trámite de baja
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(dto.getIdUsuarioDirector());
                activoFijoRepository.save(activo);
            }

            // Notificación directa a Administrador UBM (rol = 1) - SIN DME
            String nombreColegio = (ueJurisdiccion != null && ueJurisdiccion.getNombreColegio() != null)
                    ? ueJurisdiccion.getNombreColegio()
                    : ((activo != null && activo.getAmbiente() != null
                            && activo.getAmbiente().getUnidadEducativa() != null)
                                    ? activo.getAmbiente().getUnidadEducativa().getNombreColegio()
                                    : "Unidad Educativa");

            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1) // Admin UBM
                    .tipoNotificacion(1) // Alerta de baja
                    .tituloAlerta("Solicitud de Baja Directa UBM")
                    .mensajeAlerta("[SOLICITUD DE BAJA] El Director de la " + nombreColegio
                            + " solicita dictamen de baja definitiva para el activo " +
                            codPatrimonial + " (" + nombreBien + "). Justificativo: "
                            + (dto.getObservacionesDirectivas() != null ? dto.getObservacionesDirectivas()
                                    : "Inoperable e irreparable."))
                    .build());
        } else {
            throw new IllegalArgumentException("Acción directiva no reconocida: " + dto.getAccion());
        }

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);
        boolean esReparacion = "REPARAR_EN_COLEGIO".equalsIgnoreCase(dto.getAccion());
        String nombreColegioVoBo = resolverNombreColegioBaja(activo, mov.getAmbienteOrigen(), director);
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getIdUsuarioDirector())
                .accionRealizada(esReparacion ? "REPARACION_INTERNA_ACTIVO" : "VOBO_DIRECTOR_BAJA")
                .tablaAfectada("historial_movimientos")
                .idRegistroAfectado(guardado.getIdMovimiento())
                .detalleCambio(String.format("%s para activo %s (%s) en %s.%s %s",
                        esReparacion ? "Disposición de reparación interna en colegio"
                                : "Visto Bueno directivo y remisión de baja a UBM",
                        codPatrimonial, nombreBien, nombreColegioVoBo,
                        esReparacion && estadoFisicoReparacionTexto != null
                                ? " Rehabilitado a OPERATIVO (EN USO) con estado físico " + estadoFisicoReparacionTexto + "."
                                : "",
                        dto.getObservacionesDirectivas() != null && !dto.getObservacionesDirectivas().isBlank()
                                ? "Obs: " + dto.getObservacionesDirectivas().trim()
                                : ""))
                .codigoUuidRespaldo(mov.getCodigoVerificacionUuid())
                .build());

        ResumenAdjuntosMovimiento resumen = adjuntoSubidoEnVoBo != null
                ? resumenDesdeAdjuntoPdf(adjuntoSubidoEnVoBo, 1)
                : cargarResumenAdjuntos(guardado.getIdMovimiento());
        return mapToDTO(guardado, tieneEvidenciaFotografica(guardado, resumen), resumen);
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO adjuntarOReemplazarExpedientePdf(Integer idMovimiento, Integer idUsuario,
            byte[] bytesPdf, String nombreArchivo) {
        log.info("Adjuntando o reemplazando expediente PDF para movimiento ID: {} por usuario ID: {}", idMovimiento,
                idUsuario);

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento));

        if (mov.getEstadoMovimiento() != null) {
            if (mov.getEstadoMovimiento() == 3) {
                throw new IllegalStateException(
                        "No es posible modificar ni reemplazar el expediente PDF: el trámite ya fue enviado y se encuentra en proceso de dictamen por la UBM");
            }
            if (mov.getEstadoMovimiento() == 4) {
                throw new IllegalStateException(
                        "No es posible modificar ni reemplazar el expediente PDF: la baja patrimonial ya fue aprobada definitivamente por la UBM");
            }
            if (mov.getEstadoMovimiento() == 6) {
                throw new IllegalStateException(
                        "No es posible modificar ni reemplazar el expediente PDF: la baja patrimonial fue rechazada definitivamente y el trámite se encuentra cerrado.");
            }
            if (mov.getEstadoMovimiento() == 7) {
                throw new IllegalStateException(
                        "No es posible modificar ni reemplazar el expediente PDF: el trámite fue cerrado para reparación interna en el colegio.");
            }
        }

        if (idUsuario == null) {
            throw new SecurityException(
                    "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new SecurityException(
                        "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja."));

        Optional<DocumentoAdjuntoTramite> pdfPrevioOpt = documentoAdjuntoTramiteRepository
                .findFirstByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCaseOrderByFechaSubidaAscIdAdjuntoAsc(
                        idMovimiento, "application/pdf");

        ActivoFijo activo = mov.getActivoFijo();
        Integer idCustodio = activo != null ? activo.getUsuarioCustodio() : null;
        boolean esCustodioNominal = usuario.getRol() != null && usuario.getRol() == 4
                && !Boolean.TRUE.equals(usuario.getMarcaBaja())
                && Objects.equals(idCustodio, idUsuario);
        boolean esReportanteInicial = mov.getEstadoMovimiento() != null && mov.getEstadoMovimiento() == 1
                && Objects.equals(mov.getUsuarioEmisor(), idUsuario)
                && pdfPrevioOpt.isEmpty();

        if (!esCustodioNominal && !esReportanteInicial) {
            throw new SecurityException(
                    "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.");
        }

        if (esCustodioNominal) {
            validarJurisdiccionDirectivaActivo(usuario, activo, mov.getAmbienteOrigen(), true);
        }

        validarArchivoPdf(bytesPdf, nombreArchivo);
        String sha256 = calcularSha256(bytesPdf);
        String nombreLimpio = (nombreArchivo != null && !nombreArchivo.isBlank()) ? nombreArchivo
                : "expediente_baja.pdf";

        boolean esReemplazo = pdfPrevioOpt.isPresent();
        String detalleBitacora;
        if (esReemplazo) {
            DocumentoAdjuntoTramite previo = pdfPrevioOpt.get();
            detalleBitacora = String.format(
                    "Expediente PDF reemplazado por Usuario ID %d. Archivo previo: %s (%d bytes, SHA256: %s) -> Nuevo archivo: %s (%d bytes, SHA256: %s)",
                    idUsuario,
                    previo.getNombreArchivo(),
                    previo.getTamanoBytes(),
                    previo.getHashSha256(),
                    nombreLimpio,
                    bytesPdf.length,
                    sha256);
            previo.setMarcaBaja(true);
            documentoAdjuntoTramiteRepository.save(previo);
        } else {
            detalleBitacora = String.format(
                    "Expediente PDF subido por Usuario ID %d. Archivo: %s (%d bytes, SHA256: %s)",
                    idUsuario,
                    nombreLimpio,
                    bytesPdf.length,
                    sha256);
        }

        DocumentoAdjuntoTramite nuevoAdjunto = DocumentoAdjuntoTramite.builder()
                .historialMovimiento(mov)
                .tipoDocumento("EXPEDIENTE_PRINCIPAL")
                .descripcion("Expediente PDF oficial del trámite de baja")
                .nombreArchivo(nombreLimpio)
                .contentType("application/pdf")
                .tamanoBytes((long) bytesPdf.length)
                .hashSha256(sha256)
                .archivoBytes(bytesPdf)
                .usuarioSubida(usuario)
                .fechaSubida(LocalDateTime.now())
                .marcaBaja(false)
                .build();
        DocumentoAdjuntoTramite adjuntoGuardado = documentoAdjuntoTramiteRepository.save(nuevoAdjunto);
        if (adjuntoGuardado == null) {
            adjuntoGuardado = nuevoAdjunto;
        }

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(idUsuario)
                .accionRealizada(esReemplazo ? "REEMPLAZO_EXPEDIENTE_PDF" : "SUBIDA_EXPEDIENTE_PDF")
                .tablaAfectada("documentos_adjuntos_tramite")
                .idRegistroAfectado(mov.getIdMovimiento())
                .detalleCambio(detalleBitacora)
                .codigoUuidRespaldo(mov.getCodigoVerificacionUuid())
                .build());

        ResumenAdjuntosMovimiento resumen = resumenDesdeAdjuntoPdf(adjuntoGuardado, 1);
        return mapToDTO(mov, tieneEvidenciaFotografica(mov, resumen), resumen);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] descargarExpedientePdf(Integer idMovimiento, Integer idUsuarioSolicitante) {
        log.info("Descargando expediente PDF para movimiento ID: {} por usuario ID: {}", idMovimiento,
                idUsuarioSolicitante);

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento));

        DocumentoAdjuntoTramite pdfAdjunto = documentoAdjuntoTramiteRepository
                .findFirstByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCaseOrderByFechaSubidaAscIdAdjuntoAsc(
                        idMovimiento, "application/pdf")
                .filter(a -> a.getArchivoBytes() != null && a.getArchivoBytes().length > 0)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "El trámite no cuenta con expediente PDF escaneado adjunto"));

        if (idUsuarioSolicitante == null) {
            throw new SecurityException("No se pudo identificar al usuario que solicita la descarga del expediente");
        }

        Usuario usuario = usuarioRepository.findById(idUsuarioSolicitante)
                .orElseThrow(() -> new SecurityException(
                        "Usuario solicitante no encontrado con ID: " + idUsuarioSolicitante));

        boolean esUbm = usuario.getRol() != null && usuario.getRol() == 1;
        boolean esReportante = mov.getUsuarioEmisor() != null && mov.getUsuarioEmisor().equals(idUsuarioSolicitante);

        boolean esDirectorConJurisdiccion = false;
        if (usuario.getRol() != null && usuario.getRol() == 4) {
            try {
                validarJurisdiccionDirectivaActivo(usuario, mov.getActivoFijo(), mov.getAmbienteOrigen(), false);
                esDirectorConJurisdiccion = true;
            } catch (SecurityException ignored) {
                esDirectorConJurisdiccion = false;
            }
        }

        if (!esUbm && !esReportante && !esDirectorConJurisdiccion) {
            throw new SecurityException(
                    "Acceso denegado: Solo el reportante, el Director custodio del bien o la UBM pueden descargar este expediente");
        }

        return pdfAdjunto.getArchivoBytes();
    }

    @Override
    @Transactional(readOnly = true)
    public String obtenerNombreExpedientePdf(Integer idMovimiento) {
        ResumenAdjuntosMovimiento resumen = cargarResumenAdjuntos(idMovimiento);
        if (resumen.primerPdf() != null
                && resumen.primerPdf().getNombreArchivo() != null
                && !resumen.primerPdf().getNombreArchivo().isBlank()) {
            return resumen.primerPdf().getNombreArchivo();
        }
        return "expediente_baja_" + idMovimiento + ".pdf";
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarActaOficialBajaPdf(Integer idMovimiento) {
        log.info("Generando Acta Oficial de Baja Definitiva en PDF para movimiento ID: {}", idMovimiento);
        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(
                        () -> new IllegalArgumentException("Movimiento de baja no encontrado con ID: " + idMovimiento));

        if (!Objects.equals(mov.getEstadoMovimiento(), 4)
                && !Objects.equals(mov.getEstadoMovimiento(), ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR)
                && !Objects.equals(mov.getEstadoMovimiento(), ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM)) {
            throw new IllegalStateException(
                    "El Acta Oficial de Baja solo puede emitirse para trámites pre-aprobados o aprobados por la UBM (estados 8, 9 o 4).");
        }

        ActivoFijo activo = mov.getActivoFijo();
        Usuario directorCustodio = null;
        Integer idCustodio = null;
        if (activo != null && !Boolean.TRUE.equals(activo.getMarcaBaja()) && !Objects.equals(activo.getEstadoLegal(), 4)
                && activo.getUsuarioCustodio() != null) {
            idCustodio = activo.getUsuarioCustodio();
        } else {
            UnidadEducativa ueBajaPdf = resolverUeDelMovimientoBaja(mov);
            if (ueBajaPdf != null && ueBajaPdf.getUsuarioDirectorTitularActual() != null) {
                idCustodio = ueBajaPdf.getUsuarioDirectorTitularActual();
            } else {
                idCustodio = mov.getUsuarioEmisor();
            }
        }
        if (idCustodio != null && usuarioRepository != null) {
            directorCustodio = usuarioRepository.findById(idCustodio).orElse(null);
        }
        Usuario evaluadorUbm = mov.getUsuarioAutorizador() != null
                ? usuarioRepository.findById(mov.getUsuarioAutorizador()).orElse(null)
                : null;

        return generadorPdfService.generarPdfActaBajaDefinitiva(mov, directorCustodio, evaluadorUbm);
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO resolverBajaUbm(Integer idMovimiento, ResolucionBajaUbmDTO dto) {
        log.info("Resolviendo solicitud de baja ID: {} por UBM, accion: {}, aprobado: {}, rechazoDefinitivo: {}",
                idMovimiento, dto.getAccion(), dto.isAprobado(), dto.getRechazoDefinitivo());

        if (dto.getIdUsuarioUbm() == null) {
            throw new SecurityException(
                    "Acceso denegado: debe identificar al funcionario Administrador UBM (Rol 1) que emite el dictamen.");
        }
        Usuario usuarioUbm = usuarioRepository.findById(dto.getIdUsuarioUbm())
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()) && Objects.equals(u.getRol(), 1))
                .orElseThrow(() -> new SecurityException(
                        "Acceso denegado: solo un Administrador UBM (Rol 1) activo puede dictaminar solicitudes de baja."));

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento));

        if (mov.getEstadoMovimiento() != null) {
            if (mov.getEstadoMovimiento() == 4) {
                throw new IllegalStateException(
                        "No es posible dictaminar la baja: el trámite ya fue aprobado definitivamente y se encuentra cerrado.");
            }
            if (mov.getEstadoMovimiento() == 6) {
                throw new IllegalStateException(
                        "No es posible dictaminar la baja: el trámite ya fue rechazado definitivamente y se encuentra cerrado. No puede ser reabierto, observado ni modificado.");
            }
            if (mov.getEstadoMovimiento() == 7) {
                throw new IllegalStateException(
                        "No es posible dictaminar la baja: el trámite fue cerrado para reparación interna en el colegio.");
            }
            if (mov.getEstadoMovimiento() != 3) {
                throw new IllegalStateException(
                        "No es posible dictaminar la baja: el trámite debe estar en estado 3 (Remitido a UBM con Visto Bueno del Director). Estado actual: "
                                + mov.getEstadoMovimiento());
            }
        } else {
            throw new IllegalStateException(
                    "No es posible dictaminar la baja: el trámite no tiene estado válido (se requiere estado 3).");
        }

        ActivoFijo activo = mov.getActivoFijo();
        validarSinRelevoAbiertoBaja(activo, mov.getAmbienteOrigen(), null);

        if (dto.esRechazoDefinitivo()) {
            if (dto.getDictamenUbm() == null || dto.getDictamenUbm().trim().length() < 10) {
                throw new IllegalArgumentException(
                        "La fundamentación técnica o legal del dictamen es obligatoria para rechazar definitivamente la baja (mínimo 10 caracteres).");
            }
        } else if (dto.esObservado()) {
            if (dto.getDictamenUbm() == null || dto.getDictamenUbm().trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El dictamen u observación técnica de la UBM es obligatorio para devolver el trámite a subsanación.");
            }
        } else if (dto.esAprobado()) {
            if (dto.getNroResolucion() == null || dto.getNroResolucion().trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "El número de Resolución Administrativa es obligatorio para aprobar la baja definitiva.");
            }
        }

        String nroResolucionLimpio = dto.getNroResolucion() != null ? dto.getNroResolucion().trim() : null;
        String dictamenLimpio = dto.getDictamenUbm() != null ? dto.getDictamenUbm().trim() : null;

        mov.setUsuarioAutorizador(usuarioUbm.getIdUsuario());
        mov.setFechaAutorizacion(LocalDateTime.now());
        mov.setNroResolucionRespaldo(dto.esAprobado() ? nroResolucionLimpio : null);
        mov.setDictamenUbm(dictamenLimpio);

        if (dictamenLimpio != null && !dictamenLimpio.isBlank()) {
            String obsExistente = mov.getObservaciones() != null ? mov.getObservaciones() : "";
            String prefijo = dto.esAprobado() ? " | [Resolución UBM Aprobada]: "
                    : (dto.esObservado() ? " | [Observación UBM]: " : " | [Rechazo Definitivo UBM]: ");
            mov.setObservaciones((obsExistente + prefijo + dictamenLimpio).trim());
        }

        String codPatrimonial = (activo != null && activo.getCodigoPatrimonial() != null)
                ? activo.getCodigoPatrimonial()
                : "";
        String nombreBien = (activo != null && activo.getCatalogoBien() != null
                && activo.getCatalogoBien().getNombreBien() != null)
                        ? activo.getCatalogoBien().getNombreBien()
                        : "Activo escolar";
        String nombreColegio = resolverNombreColegioBaja(activo, mov.getAmbienteOrigen(), null);
        Integer directorNotificar = (activo != null && activo.getUsuarioCustodio() != null)
                ? activo.getUsuarioCustodio()
                : mov.getUsuarioEmisor();

        String accionBitacora;
        String detalleBitacora;

        if (dto.esAprobado()) {
            validarTipoBajaSiPresente(dto.getTipoBaja());
            if (documentoAdjuntoTramiteRepository != null) {
                boolean tienePdfActivo = documentoAdjuntoTramiteRepository
                        .existsByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseAndContentTypeIgnoreCase(
                                idMovimiento, "application/pdf");
                if (!tienePdfActivo) {
                    throw new IllegalArgumentException(
                            "No es posible pre-aprobar la baja: el trámite no cuenta con ningún documento PDF activo adjunto.");
                }
            }
            if (dto.getTipoBaja() != null) {
                mov.setTipoBaja(dto.getTipoBaja());
            }

            // Generar correlativo anual ACTA-BAJ-YYYY-00001 (5 dígitos, reinicia cada año)
            String codigoActaBaja = generarCorrelativoActaBajaAnual(LocalDateTime.now().getYear());
            String refCombinada = construirReferenciaActaBaja(codigoActaBaja, nroResolucionLimpio);
            mov.setNroResolucionRespaldo(refCombinada);

            // Paso de pre-aprobación: pasa a PENDIENTE_FIRMA_ACTA_DIRECTOR (8) y MANTIENE
            // el bien congelado
            // (marcaBaja = false, estadoLegal = 3) hasta completar las 2 firmas físicas
            // (Director + UBM).
            mov.setEstadoMovimiento(ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR);
            mov.setEstaSellado(false);
            mov.setDocumentoRespaldoSellado(null);

            if (activo != null) {
                activo.setMarcaBaja(false);
                activo.setEstadoLegal(3); // 3 = En Trámite de Baja (congelado hasta contrafirma UBM)
                Integer tipoBajaFinal = mov.getTipoBaja() != null ? mov.getTipoBaja() : dto.getTipoBaja();
                if (tipoBajaFinal != null) {
                    activo.setTipoBaja(tipoBajaFinal);
                }
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(usuarioUbm.getIdUsuario());
                activoFijoRepository.save(activo);
            }

            // Notificación directa al Director Titular para descargar, firmar y remitir el
            // Acta Oficial de Baja
            if (directorNotificar != null && notificacionService != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(directorNotificar)
                        .tipoNotificacion(3)
                        .tituloAlerta("Acta Oficial de Baja Emitida — Pendiente Firma Directoral")
                        .mensajeAlerta("[ACTA DE BAJA EMITIDA - " + codigoActaBaja
                                + "] La UBM pre-aprobó la baja del activo " + codPatrimonial
                                + ". Descargue el Acta Oficial de Baja, fírmela físicamente y súbala en PDF para contrafirma UBM.")
                        .build());
            }

            accionBitacora = "BAJA_PREAPROBADA_ACTA_EMITIDA";
            detalleBitacora = String.format(
                    "Baja pre-aprobada por UBM con acta %s para bien %s (%s) de %s. Pendiente firma del Director (activo congelado). Dictamen: %s",
                    refCombinada, codPatrimonial, nombreBien, nombreColegio,
                    dictamenLimpio != null ? dictamenLimpio : "-");
        } else if (dto.esObservado()) {
            mov.setEstadoMovimiento(5); // 5 = OBSERVADO_POR_UBM
            mov.setFechaObservacionUbm(LocalDateTime.now());
            if (activo != null) {
                // El activo SIGUE congelado (estadoLegal = 3) mientras el Director subsana. No
                // lo vuelvas a 1.
                activo.setEstadoLegal(3);
                activo.setMarcaBaja(false);
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(usuarioUbm.getIdUsuario());
                activoFijoRepository.save(activo);
            }

            // Notificación directa al Director solicitante con observación
            if (directorNotificar != null && notificacionService != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(directorNotificar)
                        .tipoNotificacion(1)
                        .tituloAlerta("Resolución UBM: Solicitud de Baja Observada")
                        .mensajeAlerta(
                                "[RESOLUCIÓN UBM - SOLICITUD OBSERVADA] La UBM observó la solicitud de baja para el activo "
                                        +
                                        codPatrimonial + ". Motivo: " + dictamenLimpio)
                        .build());
            }

            accionBitacora = "OBSERVACION_BAJA_UBM";
            detalleBitacora = String.format(
                    "Solicitud de baja observada por UBM para bien %s (%s) de %s. Observación: %s",
                    codPatrimonial, nombreBien, nombreColegio, dictamenLimpio);
        } else {
            // Rechazo definitivo (estado 6)
            mov.setEstadoMovimiento(6); // 6 = BAJA_RECHAZADA_DEFINITIVA_UBM
            if (activo != null) {
                // Activo vuelve a estar operativo; si estaba marcado como Irreparable (4), se
                // restaura a 3 (operable/malo)
                activo.setEstadoLegal(1); // 1 = Activo Operativo
                activo.setEsOperativo(true);
                activo.setMarcaBaja(false);
                if (Objects.equals(activo.getEstadoFisico(), 4)) {
                    activo.setEstadoFisico(3);
                }
                activo.setFechaModificacion(LocalDateTime.now());
                activo.setUsuarioModificacion(usuarioUbm.getIdUsuario());
                activoFijoRepository.save(activo);
            }

            // Notificación directa al Director solicitante con rechazo definitivo
            if (directorNotificar != null && notificacionService != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(directorNotificar)
                        .tipoNotificacion(1)
                        .tituloAlerta("Resolución UBM: Baja Rechazada Definitivamente")
                        .mensajeAlerta(
                                "[RESOLUCIÓN UBM - BAJA RECHAZADA DEFINITIVAMENTE] La UBM rechazó definitivamente la solicitud de baja para el activo "
                                        +
                                        codPatrimonial + ". El activo retorna a estado operativo. Fundamentación: "
                                        + dictamenLimpio)
                        .build());
            }

            accionBitacora = "RECHAZO_BAJA_UBM";
            detalleBitacora = String.format(
                    "Solicitud de baja rechazada definitivamente por UBM para bien %s (%s) de %s. Fundamentación: %s",
                    codPatrimonial, nombreBien, nombreColegio, dictamenLimpio);
        }

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(usuarioUbm.getIdUsuario())
                .accionRealizada(accionBitacora)
                .tablaAfectada("historial_movimientos")
                .idRegistroAfectado(mov.getIdMovimiento())
                .detalleCambio(detalleBitacora)
                .codigoUuidRespaldo(mov.getCodigoVerificacionUuid())
                .build());

        return mapToDTO(guardado, guardado.getEvidenciaFoto() != null);
    }

    String generarCorrelativoActaBajaAnual(int anio) {
        String prefijo = "ACTA-BAJ-" + anio + "-";
        List<String> existentes = historialMovimientoRepository.findNrosResolucionConPrefijo(prefijo);
        int maxSec = 0;
        Set<String> codigosExistentes = new HashSet<>();
        if (existentes != null) {
            for (String ref : existentes) {
                if (ref == null)
                    continue;
                String trimmed = ref.trim();
                java.util.regex.Matcher matcher = PATRON_CORRELATIVO_BAJA.matcher(trimmed);
                if (matcher.find()) {
                    String cod = matcher.group(0);
                    codigosExistentes.add(cod);
                    try {
                        int num = Integer.parseInt(matcher.group(2));
                        if (num > maxSec) {
                            maxSec = num;
                        }
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        int siguiente = maxSec + 1;
        String candidato = String.format("ACTA-BAJ-%d-%05d", anio, siguiente);
        while (codigosExistentes.contains(candidato)) {
            siguiente++;
            candidato = String.format("ACTA-BAJ-%d-%05d", anio, siguiente);
        }
        return candidato;
    }

    private String construirReferenciaActaBaja(String codigoActaBaja, String nroResolucionLimpio) {
        if (nroResolucionLimpio == null || nroResolucionLimpio.isBlank()
                || nroResolucionLimpio.startsWith("ACTA-BAJ-")) {
            return codigoActaBaja;
        }
        String combinada = codigoActaBaja + " | " + nroResolucionLimpio.trim();
        return combinada.length() > 100 ? combinada.substring(0, 100) : combinada;
    }

    private void validarPdfActaBajaObligatorio(byte[] bytes, String mensajeFaltante) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException(mensajeFaltante);
        }
        if (bytes.length > MAX_PDF_BAJA_BYTES) {
            throw new IllegalArgumentException(
                    "El archivo PDF del Acta de Baja excede el tamaño máximo permitido de 15 MB.");
        }
        if (bytes.length < 5
                || bytes[0] != '%'
                || bytes[1] != 'P'
                || bytes[2] != 'D'
                || bytes[3] != 'F'
                || bytes[4] != '-') {
            throw new IllegalArgumentException(
                    "El archivo adjunto no es un documento PDF válido (se requiere cabecera %PDF-).");
        }
    }

    private UnidadEducativa resolverUeDelMovimientoBaja(HistorialMovimiento mov) {
        if (mov == null)
            return null;
        if (mov.getAmbienteOrigen() != null && mov.getAmbienteOrigen().getUnidadEducativa() != null) {
            return mov.getAmbienteOrigen().getUnidadEducativa();
        }
        ActivoFijo activo = mov.getActivoFijo();
        if (activo != null && activo.getAmbiente() != null && activo.getAmbiente().getUnidadEducativa() != null) {
            return activo.getAmbiente().getUnidadEducativa();
        }
        Integer idCust = (activo != null && activo.getUsuarioCustodio() != null)
                ? activo.getUsuarioCustodio()
                : mov.getUsuarioEmisor();
        if (idCust != null && usuarioRepository != null) {
            Usuario u = usuarioRepository.findById(idCust).orElse(null);
            if (u != null && u.getUnidadEducativa() != null) {
                return u.getUnidadEducativa();
            }
            if (unidadEducativaRepository != null) {
                return unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(idCust)
                        .orElse(null);
            }
        }
        return null;
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO subirActaBajaDirector(Integer idMovimiento, Integer idUsuarioOperador,
            byte[] archivoPdf) {
        log.info(
                "Paso Adicional 1 (Bajas): Subiendo Acta Oficial de Baja firmada por Director para movimiento ID: {}, operador: {}",
                idMovimiento, idUsuarioOperador);

        if (idUsuarioOperador == null) {
            throw new SecurityException("Acceso denegado: debe identificar al usuario operador.");
        }
        Usuario operador = usuarioRepository.findById(idUsuarioOperador)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(
                        () -> new SecurityException("Acceso denegado: usuario operador no encontrado o inactivo."));

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(
                        () -> new IllegalArgumentException("Movimiento de baja no encontrado con ID: " + idMovimiento));

        UnidadEducativa ueBaja = resolverUeDelMovimientoBaja(mov);
        boolean esUbm = Objects.equals(operador.getRol(), 1);
        boolean esDirectorTitularPropio = false;
        if (Objects.equals(operador.getRol(), 4)) {
            UnidadEducativa ueTitular = resolverUeTitularDirector(operador);
            if (ueBaja != null && ueBaja.getUsuarioDirectorTitularActual() != null) {
                esDirectorTitularPropio = Objects.equals(ueBaja.getUsuarioDirectorTitularActual(),
                        operador.getIdUsuario());
            } else if (ueBaja != null && ueTitular != null) {
                esDirectorTitularPropio = Objects.equals(ueTitular.getIdUe(), ueBaja.getIdUe());
            } else if (ueBaja == null && mov.getActivoFijo() != null) {
                esDirectorTitularPropio = Objects.equals(mov.getActivoFijo().getUsuarioCustodio(),
                        operador.getIdUsuario());
            }
        }
        if (!esUbm && !esDirectorTitularPropio) {
            throw new SecurityException(
                    "Acceso denegado: únicamente el Director Titular activo de la Unidad Educativa del activo (o UBM) puede subir el Acta de Baja firmada.");
        }

        if (!Objects.equals(mov.getEstadoMovimiento(), ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR)) {
            throw new IllegalArgumentException(
                    "El expediente debe encontrarse en estado PENDIENTE_FIRMA_ACTA_DIRECTOR (8) para cargar el acta firmada por el Director. Estado actual: "
                            + mov.getEstadoMovimiento());
        }

        validarPdfActaBajaObligatorio(archivoPdf,
                "Debe adjuntar el documento PDF del Acta Oficial de Baja firmada por el Director.");

        mov.setDocumentoRespaldoSellado(archivoPdf);
        mov.setEstaSellado(false);
        mov.setEstadoMovimiento(ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM);

        ActivoFijo activo = mov.getActivoFijo();
        if (activo != null) {
            activo.setMarcaBaja(false);
            activo.setEstadoLegal(3);
            activoFijoRepository.save(activo);
        }

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

        String codPat = activo != null && activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial() : "S/C";
        String nroActa = mov.getNroResolucionRespaldo() != null ? mov.getNroResolucionRespaldo() : ("#" + idMovimiento);
        if (notificacionService != null) {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1)
                    .tipoNotificacion(3)
                    .tituloAlerta("Acta de Baja Firmada por Director — Pendiente Contrafirma UBM")
                    .mensajeAlerta("El Director remitió el Acta Oficial de Baja firmada (" + nroActa
                            + ") para el activo " + codPat
                            + ". Requiere contrafirma y sello oficial UBM para ejecutar la baja definitiva.")
                    .build());
        }

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(operador.getIdUsuario())
                .accionRealizada("BAJA_ACTA_FIRMADA_DIRECTOR")
                .tablaAfectada("historial_movimientos")
                .idRegistroAfectado(guardado.getIdMovimiento())
                .detalleCambio("Carga de Acta de Baja firmada por Director (" + nroActa + ", " + archivoPdf.length
                        + " bytes) para activo " + codPat + ". Pasa a PENDIENTE_CONTRAFIRMA_ACTA_UBM (estado 9).")
                .codigoUuidRespaldo(guardado.getCodigoVerificacionUuid())
                .build());

        return mapToDTO(guardado, guardado.getEvidenciaFoto() != null);
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO finalizarBajaContrafirmaUbm(
            Integer idMovimiento, Integer idUsuarioUbm, String accion, String motivoObservacion,
            byte[] archivoPdfContrafirmado) {
        log.info("Paso Adicional 2 (Bajas): Contrafirma UBM para movimiento ID: {}, operador: {}, accion: {}",
                idMovimiento, idUsuarioUbm, accion);

        if (idUsuarioUbm == null) {
            throw new SecurityException("Acceso denegado: debe identificar al Administrador UBM (Rol 1).");
        }
        Usuario usuarioUbm = usuarioRepository.findById(idUsuarioUbm)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()) && Objects.equals(u.getRol(), 1))
                .orElseThrow(() -> new SecurityException(
                        "Acceso denegado: solo un Administrador UBM (Rol 1) activo puede contrafirmar o cerrar bajas definitivas."));

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(
                        () -> new IllegalArgumentException("Movimiento de baja no encontrado con ID: " + idMovimiento));

        if (!Objects.equals(mov.getEstadoMovimiento(), ESTADO_BAJA_PENDIENTE_CONTRAFIRMA_UBM)) {
            throw new IllegalArgumentException(
                    "El expediente debe encontrarse en estado PENDIENTE_CONTRAFIRMA_ACTA_UBM (9) para ejecutar la contrafirma UBM. Estado actual: "
                            + mov.getEstadoMovimiento());
        }

        ActivoFijo activo = mov.getActivoFijo();
        String codPat = activo != null && activo.getCodigoPatrimonial() != null ? activo.getCodigoPatrimonial() : "S/C";
        String nroActa = mov.getNroResolucionRespaldo() != null ? mov.getNroResolucionRespaldo() : ("#" + idMovimiento);
        Integer directorNotificar = (activo != null && activo.getUsuarioCustodio() != null)
                ? activo.getUsuarioCustodio()
                : mov.getUsuarioEmisor();

        String accionNorm = accion != null ? accion.trim().toUpperCase(java.util.Locale.ROOT) : "APROBAR";

        if ("OBSERVAR_ACTA".equals(accionNorm) || "OBSERVAR".equals(accionNorm)) {
            String motivoLimpio = motivoObservacion != null ? motivoObservacion.trim() : "";
            if (motivoLimpio.isEmpty()) {
                throw new IllegalArgumentException(
                        "El motivo de observación es obligatorio para devolver el Acta de Baja al Director.");
            }
            mov.setEstadoMovimiento(ESTADO_BAJA_PENDIENTE_FIRMA_DIRECTOR);
            mov.setEstaSellado(false);
            mov.setFechaObservacionUbm(LocalDateTime.now());
            mov.setDictamenUbm(motivoLimpio);
            String obsPrev = mov.getObservaciones() != null ? mov.getObservaciones() : "";
            mov.setObservaciones((obsPrev + " | [Acta Baja Observada UBM]: " + motivoLimpio).trim());

            if (activo != null) {
                activo.setMarcaBaja(false);
                activo.setEstadoLegal(3);
                activoFijoRepository.save(activo);
            }

            HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

            if (directorNotificar != null && notificacionService != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(directorNotificar)
                        .tipoNotificacion(1)
                        .tituloAlerta("Acta de Baja Observada por UBM — Requiere Nueva Firma")
                        .mensajeAlerta("La UBM observó el Acta de Baja (" + nroActa + ") del activo " + codPat
                                + ". Motivo: " + motivoLimpio + ". Por favor subsane y vuelva a subir el PDF firmado.")
                        .build());
            }

            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(usuarioUbm.getIdUsuario())
                    .accionRealizada("BAJA_ACTA_OBSERVADA_UBM")
                    .tablaAfectada("historial_movimientos")
                    .idRegistroAfectado(guardado.getIdMovimiento())
                    .detalleCambio("Acta de Baja observada por UBM (" + nroActa + ") para activo " + codPat
                            + ". Devuelta a PENDIENTE_FIRMA_ACTA_DIRECTOR (estado 8). Motivo: " + motivoLimpio)
                    .codigoUuidRespaldo(guardado.getCodigoVerificacionUuid())
                    .build());

            return mapToDTO(guardado, guardado.getEvidenciaFoto() != null);
        }

        if (!"APROBAR".equals(accionNorm)) {
            throw new IllegalArgumentException("Acción no válida para contrafirma UBM: '" + accion
                    + "'. Use 'APROBAR' o 'OBSERVAR_ACTA'.");
        }

        validarPdfActaBajaObligatorio(archivoPdfContrafirmado,
                "Debe adjuntar el Acta Oficial de Baja PDF con ambas firmas (Director y firma/sello oficial UBM) para ejecutar la baja definitiva.");

        mov.setDocumentoRespaldoSellado(archivoPdfContrafirmado);
        mov.setEstaSellado(true);
        mov.setEstadoMovimiento(4); // 4 = BAJA_DEFINITIVA_CONSOLIDADA
        mov.setUsuarioAutorizador(usuarioUbm.getIdUsuario());
        mov.setFechaAutorizacion(LocalDateTime.now());

        if (activo != null) {
            activo.setMarcaBaja(true);
            activo.setEstadoLegal(4); // 4 = Baja Definitiva (Desincorporado)
            activo.setEstadoFisico(4); // 4 = Irreparable
            activo.setEsOperativo(false);
            // Desvincular al Director custodio: activos_fijos.usuario_custodio es NOT NULL en schema.sql,
            // por lo que se reasigna al Administrador UBM que ejecuta la baja definitiva,
            // preservando ambiente/unidadEducativa para trazabilidad histórica de UBM y DME.
            activo.setUsuarioCustodio(usuarioUbm.getIdUsuario());
            if (mov.getTipoBaja() != null) {
                activo.setTipoBaja(mov.getTipoBaja());
            }
            activo.setFechaModificacion(LocalDateTime.now());
            activo.setUsuarioModificacion(usuarioUbm.getIdUsuario());
            activoFijoRepository.save(activo);
        }

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

        if (directorNotificar != null && notificacionService != null) {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(directorNotificar)
                    .tipoNotificacion(3)
                    .tituloAlerta("Baja Definitiva Consolidada y Sellada — " + nroActa)
                    .mensajeAlerta("La UBM contrafirmó y selló el Acta Oficial de Baja (" + nroActa
                            + ") para el activo " + codPat
                            + ". El bien ha sido desincorporado definitivamente del padrón y desvinculado de su custodia.")
                    .build());
        }

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(usuarioUbm.getIdUsuario())
                .accionRealizada("BAJA_DEFINITIVA_CONSOLIDADA")
                .tablaAfectada("historial_movimientos")
                .idRegistroAfectado(guardado.getIdMovimiento())
                .detalleCambio("Baja definitiva consolidada tras contrafirma obligatoria UBM (" + nroActa
                        + ", " + archivoPdfContrafirmado.length + " bytes) para activo " + codPat
                        + ". Activo marcado con marca_baja=true, estado_legal=4 y desvinculado del Director custodio (reasignado a resguardo histórico UBM ID "
                        + usuarioUbm.getIdUsuario() + ").")
                .codigoUuidRespaldo(guardado.getCodigoVerificacionUuid())
                .build());

        return mapToDTO(guardado, guardado.getEvidenciaFoto() != null);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] descargarActaSelladaBaja(Integer idMovimiento, Integer idUsuarioSolicitante) {
        if (idUsuarioSolicitante == null) {
            throw new SecurityException("Acceso denegado: debe identificar al usuario solicitante.");
        }
        Usuario solicitante = usuarioRepository.findById(idUsuarioSolicitante)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(
                        () -> new SecurityException("Acceso denegado: usuario solicitante no encontrado o inactivo."));

        HistorialMovimiento mov = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(
                        () -> new IllegalArgumentException("Movimiento de baja no encontrado con ID: " + idMovimiento));

        Integer rol = solicitante.getRol();
        boolean autorizado = Objects.equals(rol, 1) || Objects.equals(rol, 3);
        if (!autorizado && (Objects.equals(rol, 4) || Objects.equals(rol, 5) || Objects.equals(rol, 6))) {
            UnidadEducativa ueBaja = resolverUeDelMovimientoBaja(mov);
            UnidadEducativa ueSol = Objects.equals(rol, 4)
                    ? resolverUeTitularDirector(solicitante)
                    : solicitante.getUnidadEducativa();
            if (ueSol == null) {
                ueSol = solicitante.getUnidadEducativa();
            }
            if (ueBaja != null && ueSol != null && Objects.equals(ueBaja.getIdUe(), ueSol.getIdUe())) {
                autorizado = true;
            } else if (mov.getActivoFijo() != null
                    && Objects.equals(mov.getActivoFijo().getUsuarioCustodio(), solicitante.getIdUsuario())) {
                autorizado = true;
            }
        }
        if (!autorizado) {
            throw new SecurityException(
                    "Acceso denegado: no tiene jurisdicción para descargar el Acta de Baja de otra Unidad Educativa.");
        }

        byte[] pdf = mov.getDocumentoRespaldoSellado();
        if (pdf == null || pdf.length == 0) {
            throw new IllegalArgumentException(
                    "Este expediente de baja aún no cuenta con un Acta Oficial PDF firmada o sellada.");
        }
        return pdf;
    }

    @Override
    @Transactional
    public HistorialMovimientoDTO registrarInspeccionAula(InspeccionAulaRequestDTO dto) {
        log.info("Registrando inspección física de aula ID: {} por usuario ID: {} en ({}, {})",
                dto.getIdAmbiente(), dto.getIdUsuario(), dto.getLatitud(), dto.getLongitud());

        Ambiente ambiente = ambienteRepository.findById(dto.getIdAmbiente())
                .orElseThrow(
                        () -> new IllegalArgumentException("Ambiente no encontrado con ID: " + dto.getIdAmbiente()));

        SieInfraestructura infra = ambiente.getSieInfraestructura();
        if (infra == null) {
            throw new IllegalStateException("El ambiente no tiene un predio escolar asociado");
        }

        // 1. Validación de Geocerca Perimetral (Ray-Casting PostGIS)
        ValidacionGpsRequestDTO gpsReq = ValidacionGpsRequestDTO.builder()
                .idSieInfraestructura(infra.getIdSieInfraestructura())
                .latitud(dto.getLatitud())
                .longitud(dto.getLongitud())
                .build();

        ValidacionGpsResponseDTO gpsResp = sieInfraestructuraService.validarPerimetroGps(gpsReq);
        if (!Boolean.TRUE.equals(gpsResp.getDentroDelPerimetro())) {
            log.warn("Discrepancia Geofencing: Inspector fuera de predio escolar ({}, {}) para ambiente {}",
                    dto.getLatitud(), dto.getLongitud(), ambiente.getNombreAmbiente());
            throw new IllegalStateException("Discrepancia de Geocerca GPS: Las coordenadas reportadas (" +
                    dto.getLatitud() + ", " + dto.getLongitud()
                    + ") se encuentran fuera del perímetro del edificio escolar.");
        }

        // 2. Procesar activos verificados
        int totalVerificados = 0;
        int totalDeteriorados = 0;
        ActivoFijo activoReferencia = null;

        if (dto.getActivos() != null && !dto.getActivos().isEmpty()) {
            for (ItemActivoInspeccionDTO item : dto.getActivos()) {
                if (item.getIdActivo() == null)
                    continue;
                ActivoFijo act = activoFijoRepository.findById(item.getIdActivo()).orElse(null);
                if (act != null) {
                    if (activoReferencia == null)
                        activoReferencia = act;
                    totalVerificados++;

                    boolean modificado = false;
                    if (item.getEstadoFisico() != null) {
                        act.setEstadoFisico(item.getEstadoFisico());
                        modificado = true;
                        if (item.getEstadoFisico() >= 2) {
                            totalDeteriorados++;
                        }
                    }
                    if (item.getEsOperativo() != null) {
                        act.setEsOperativo(item.getEsOperativo());
                        modificado = true;
                    }
                    if (modificado) {
                        act.setFechaModificacion(LocalDateTime.now());
                        act.setUsuarioModificacion(dto.getIdUsuario());
                        activoFijoRepository.save(act);
                    }
                }
            }
        }

        if (activoReferencia == null) {
            List<ActivoFijo> activosAula = activoFijoRepository
                    .findByAmbiente_IdAmbienteAndMarcaBajaFalse(dto.getIdAmbiente());
            if (!activosAula.isEmpty()) {
                activoReferencia = activosAula.get(0);
                totalVerificados = activosAula.size();
            } else {
                activoReferencia = activoFijoRepository.findAll().stream().findFirst().orElse(null);
            }
        }

        String uuid = UUID.randomUUID().toString();
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setActivoFijo(activoReferencia);
        mov.setTipoMovimiento(4); // 4 = Inspección GPS in situ
        mov.setEstadoMovimiento(4); // 4 = Ejecutada / Concluida
        mov.setUsuarioEmisor(dto.getIdUsuario());
        mov.setUsuarioAutorizador(dto.getIdUsuario());
        mov.setFechaAutorizacion(LocalDateTime.now());
        mov.setAmbienteOrigen(ambiente);
        mov.setAmbienteDestino(ambiente);
        mov.setCoordenadasGps(dto.getLatitud() + "," + dto.getLongitud());
        String obsFinal = "Inspección física in situ en " + ambiente.getNombreAmbiente() +
                ". Activos verificados: " + totalVerificados
                + (totalDeteriorados > 0 ? " (Con novedades: " + totalDeteriorados + ")" : "") +
                ". " + (dto.getObservaciones() != null ? dto.getObservaciones() : "Verificación ordinaria");
        mov.setObservaciones(obsFinal);
        mov.setCodigoVerificacionUuid(uuid);
        mov.setFechaHoraMovimiento(LocalDateTime.now());

        HistorialMovimiento guardado = historialMovimientoRepository.save(mov);

        // Notificación nominal al Director si fue realizada por Secretaría (rol 5) o
        // Conserje (rol 6) o si hay novedades
        Usuario inspector = usuarioRepository.findById(dto.getIdUsuario()).orElse(null);
        if (inspector != null && (inspector.getRol() == 5 || inspector.getRol() == 6 || totalDeteriorados > 0)) {
            try {
                UnidadEducativa ue = ambiente.getUnidadEducativa();
                if (ue != null) {
                    List<Usuario> directores = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4,
                            ue.getIdUe());
                    for (Usuario dir : directores) {
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .usuarioDestino(dir.getIdUsuario())
                                .rolDestino(4) // Director titular
                                .tipoNotificacion(4)
                                .tituloAlerta("Inspección Física In Situ - " + ambiente.getNombreAmbiente())
                                .mensajeAlerta(
                                        "El funcionario " + inspector.getNombres() + " " + inspector.getApellidos() +
                                                " completó la inspección física en " + ambiente.getNombreAmbiente() +
                                                " dentro del perímetro escolar con " + totalVerificados
                                                + " activos constatados.")
                                .build());
                    }
                }
            } catch (Exception e) {
                log.warn("Aviso al notificar Director sobre inspección: {}", e.getMessage());
            }
        }

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getIdUsuario())
                .accionRealizada("INSPECCION_AULA_GPS_" + dto.getIdAmbiente())
                .codigoUuidRespaldo(uuid)
                .build());

        return mapToDTO(guardado, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistorialMovimientoDTO> listarInspecciones(Integer idUe) {
        log.info("Listando inspecciones físicas georreferenciadas para UE ID: {}", idUe);
        List<HistorialMovimiento> lista = historialMovimientoRepository
                .findByTipoMovimientoInOrderByFechaHoraMovimientoDesc(List.of(4, 8));
        List<HistorialMovimiento> filtradas = lista.stream()
                .filter(m -> {
                    if (idUe == null || idUe <= 0)
                        return true;
                    Ambiente amb = m.getAmbienteDestino() != null ? m.getAmbienteDestino() : m.getAmbienteOrigen();
                    if (amb != null && amb.getUnidadEducativa() != null) {
                        return Objects.equals(amb.getUnidadEducativa().getIdUe(), idUe);
                    }
                    if (m.getActivoFijo() != null && m.getActivoFijo().getAmbiente() != null
                            && m.getActivoFijo().getAmbiente().getUnidadEducativa() != null) {
                        return Objects.equals(m.getActivoFijo().getAmbiente().getUnidadEducativa().getIdUe(), idUe);
                    }
                    return true;
                })
                .toList();
        Map<Integer, ResumenAdjuntosMovimiento> resumenes = cargarResumenesAdjuntosEnLote(filtradas);
        return filtradas.stream()
                .map(m -> {
                    ResumenAdjuntosMovimiento resumen = resumenes.getOrDefault(m.getIdMovimiento(),
                            ResumenAdjuntosMovimiento.VACIO);
                    return mapToDTO(m, tieneEvidenciaFotografica(m, resumen), resumen);
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public VerificacionUuidDTO verificarUuidCriptografico(String uuid) {
        log.info("Verificando autenticidad criptográfica para UUID: {}", uuid);
        if (uuid == null || uuid.trim().isEmpty()) {
            return VerificacionUuidDTO.builder()
                    .valido(false)
                    .uuid(uuid)
                    .tipoDocumento("DESCONOCIDO")
                    .mensaje("El código UUID proporcionado es nulo o vacío.")
                    .build();
        }

        String uuidLimpio = uuid.trim();

        // 1. Buscar en Declaración Jurada
        Optional<DeclaracionJurada> decOpt = declaracionJuradaRepository.findByCodigoVerificacionUuid(uuidLimpio);
        if (decOpt.isPresent()) {
            DeclaracionJurada dec = decOpt.get();
            String nombreColegio = dec.getUnidadEducativa() != null ? dec.getUnidadEducativa().getNombreColegio()
                    : "Unidad Educativa";
            String codigoSie = dec.getSieInfraestructura() != null
                    ? dec.getSieInfraestructura().getCodigoSieInfraestructura()
                    : (dec.getUnidadEducativa() != null ? dec.getUnidadEducativa().getCodigoSieAcademico()
                            : "80730000");

            String nombreFirmante = "Director(a) de Unidad Educativa";
            if (dec.getUsuarioDirector() != null) {
                Usuario dir = usuarioRepository.findById(dec.getUsuarioDirector()).orElse(null);
                if (dir != null) {
                    nombreFirmante = dir.getNombres() + " " + dir.getApellidos();
                }
            }

            String estado = Boolean.TRUE.equals(dec.getEstaSellado()) ? "Consolidada y Archivada (UBM)"
                    : "Emitida Digitalmente (Pendiente Carga Física)";
            String resumen = "Gestión " + (dec.getGestion() != null ? dec.getGestion() : 2026) + " - " +
                    (dec.getTotalActivosValidados() != null ? dec.getTotalActivosValidados() : 0)
                    + " activos validados (" +
                    (dec.getTotalOperativos() != null ? dec.getTotalOperativos() : 0) + " operativos, " +
                    (dec.getTotalNoOperativos() != null ? dec.getTotalNoOperativos() : 0) + " no operativos, " +
                    (dec.getTotalBajas() != null ? dec.getTotalBajas() : 0) + " bajas).";

            String hash = calcularSha256(uuidLimpio + "|" + codigoSie + "|" + dec.getFechaFirmaDigital());

            return VerificacionUuidDTO.builder()
                    .valido(true)
                    .uuid(uuidLimpio)
                    .tipoDocumento("DECLARACIÓN JURADA ANUAL DE INVENTARIO")
                    .unidadEducativa(nombreColegio)
                    .codigoSie(codigoSie)
                    .responsableFirmante(nombreFirmante)
                    .rolFirmante("Director Unidad Educativa")
                    .fechaHoraEmision(
                            dec.getFechaFirmaDigital() != null ? dec.getFechaFirmaDigital() : LocalDateTime.now())
                    .estadoOficial(estado)
                    .resumenContenido(resumen)
                    .hashIntegridad(hash)
                    .mensaje("Certificado digital válido registrado en el Padrón Oficial GAMLP")
                    .build();
        }

        // 2. Buscar en Historial de Movimientos
        Optional<HistorialMovimiento> movOpt = historialMovimientoRepository.findByCodigoVerificacionUuid(uuidLimpio);
        if (movOpt.isPresent()) {
            HistorialMovimiento mov = movOpt.get();

            String tipoDoc;
            int tipoMov = mov.getTipoMovimiento() != null ? mov.getTipoMovimiento() : 0;
            switch (tipoMov) {
                case 1 -> tipoDoc = "ACTA DE TRASPASO DE CUSTODIA INDIVIDUAL";
                case 2 -> tipoDoc = "ACTA DE TRASLADO DE AMBIENTE / AULA";
                case 3 -> tipoDoc = "ACTA OFICIAL DE RELEVO DE CUSTODIA DIRECTIVA";
                case 4 -> tipoDoc = "INSPECCIÓN FÍSICA IN SITU GEORREFERENCIADA";
                case 6 -> tipoDoc = "INFORME TÉCNICO DE BAJA PATRIMONIAL";
                case 8 -> tipoDoc = "ACTA DE INSPECCIÓN FÍSICA DE AULA (GPS)";
                default -> tipoDoc = "MOVIMIENTO PATRIMONIAL OFICIAL GAMLP";
            }

            Ambiente amb = mov.getAmbienteDestino() != null ? mov.getAmbienteDestino() : mov.getAmbienteOrigen();
            if (amb == null && mov.getActivoFijo() != null) {
                amb = mov.getActivoFijo().getAmbiente();
            }

            String colegio = "Dirección Municipal de Educación / UBM";
            String sie = "80730000";
            if (amb != null) {
                if (amb.getUnidadEducativa() != null) {
                    colegio = amb.getUnidadEducativa().getNombreColegio();
                    sie = amb.getUnidadEducativa().getCodigoSieAcademico() != null
                            ? amb.getUnidadEducativa().getCodigoSieAcademico()
                            : sie;
                }
                if (amb.getSieInfraestructura() != null && sie.equals("80730000")) {
                    sie = amb.getSieInfraestructura().getCodigoSieInfraestructura();
                }
            }

            Integer idFirmante = mov.getUsuarioAutorizador() != null ? mov.getUsuarioAutorizador()
                    : mov.getUsuarioEmisor();
            String nombreFirmante = "Autoridad Municipal / Funcionario";
            String rolFirmante = "Servidor Público GAMLP";
            if (idFirmante != null) {
                Usuario f = usuarioRepository.findById(idFirmante).orElse(null);
                if (f != null) {
                    nombreFirmante = f.getNombres() + " " + f.getApellidos();
                    rolFirmante = switch (f.getRol()) {
                        case 1 -> "Administrador UBM";
                        case 2 -> "Técnico de Inventarios UBM";
                        case 3 -> "Director Municipal de Educación (DME)";
                        case 4 -> "Director de Unidad Educativa";
                        case 5 -> "Secretaría de Colegio";
                        case 6 -> "Personal de Apoyo / Conserje";
                        default -> "Funcionario GAMLP";
                    };
                }
            }

            String estado;
            int estMov = mov.getEstadoMovimiento() != null ? mov.getEstadoMovimiento() : 0;
            switch (estMov) {
                case 1 -> estado = "Pendiente de Autorización";
                case 2 -> estado = "Aprobado por Director (En Trámite)";
                case 3 -> estado = "En Proceso de Firma / Inspección";
                case 4 -> estado = "Autorizado / Concluido Oficialmente";
                case 5 -> estado = "Observado / Rechazado";
                default -> estado = "Registrado en Sistema de Trazabilidad";
            }

            String activoStr = (mov.getActivoFijo() != null) ? "Activo: " + mov.getActivoFijo().getCodigoPatrimonial()
                    : "Bienes varios";
            String obs = mov.getObservaciones() != null ? mov.getObservaciones() : "Sin observaciones";
            String resumen = activoStr + ". " + obs;

            String hash = calcularSha256(uuidLimpio + "|" + sie + "|" + mov.getFechaHoraMovimiento());

            return VerificacionUuidDTO.builder()
                    .valido(true)
                    .uuid(uuidLimpio)
                    .tipoDocumento(tipoDoc)
                    .unidadEducativa(colegio)
                    .codigoSie(sie)
                    .responsableFirmante(nombreFirmante)
                    .rolFirmante(rolFirmante)
                    .fechaHoraEmision(
                            mov.getFechaHoraMovimiento() != null ? mov.getFechaHoraMovimiento() : LocalDateTime.now())
                    .estadoOficial(estado)
                    .resumenContenido(resumen)
                    .hashIntegridad(hash)
                    .mensaje("Documento oficial autenticado en el Sistema de Trazabilidad Geopat-Edu GAMLP")
                    .build();
        }

        // 3. No encontrado
        return VerificacionUuidDTO.builder()
                .valido(false)
                .uuid(uuidLimpio)
                .tipoDocumento("DOCUMENTO NO LOCALIZADO")
                .mensaje("El código UUID '" + uuidLimpio
                        + "' no corresponde a ningún acta, informe o declaración jurada oficial registrada en la base de datos municipal.")
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UuidRecienteDTO> listarUuidsRecientes() {
        log.info("Obteniendo lista de UUIDs recientes para pruebas rápidas del verificador");
        List<UuidRecienteDTO> resultado = new ArrayList<>();

        // 1. Declaraciones Juradas recientes
        List<DeclaracionJurada> decs = declaracionJuradaRepository.findAllByOrderByFechaFirmaDigitalDesc();
        for (DeclaracionJurada d : decs) {
            if (d.getCodigoVerificacionUuid() != null && !d.getCodigoVerificacionUuid().trim().isEmpty()) {
                String colegio = d.getUnidadEducativa() != null ? d.getUnidadEducativa().getNombreColegio()
                        : "Unidad Educativa";
                String sie = d.getSieInfraestructura() != null ? d.getSieInfraestructura().getCodigoSieInfraestructura()
                        : (d.getUnidadEducativa() != null ? d.getUnidadEducativa().getCodigoSieAcademico()
                                : "80730000");
                String estado = Boolean.TRUE.equals(d.getEstaSellado()) ? "Consolidada y Archivada"
                        : "Emitida Digitalmente";

                resultado.add(UuidRecienteDTO.builder()
                        .uuid(d.getCodigoVerificacionUuid())
                        .tipoDocumento(
                                "DECLARACIÓN JURADA ANUAL (" + (d.getGestion() != null ? d.getGestion() : 2026) + ")")
                        .unidadEducativa(colegio)
                        .codigoSie(sie)
                        .fechaHora(d.getFechaFirmaDigital())
                        .estadoOficial(estado)
                        .build());
                if (resultado.size() >= 3)
                    break;
            }
        }

        // 2. Movimientos recientes con UUID
        List<HistorialMovimiento> movs = historialMovimientoRepository
                .findByTipoMovimientoInOrderByFechaHoraMovimientoDesc(List.of(1, 2, 3, 4, 6, 8));
        for (HistorialMovimiento m : movs) {
            if (m.getCodigoVerificacionUuid() != null && !m.getCodigoVerificacionUuid().trim().isEmpty()) {
                Ambiente amb = m.getAmbienteDestino() != null ? m.getAmbienteDestino() : m.getAmbienteOrigen();
                if (amb == null && m.getActivoFijo() != null) {
                    amb = m.getActivoFijo().getAmbiente();
                }
                String colegio = (amb != null && amb.getUnidadEducativa() != null)
                        ? amb.getUnidadEducativa().getNombreColegio()
                        : "La Paz - Central";
                String sie = (amb != null && amb.getUnidadEducativa() != null
                        && amb.getUnidadEducativa().getCodigoSieAcademico() != null)
                                ? amb.getUnidadEducativa().getCodigoSieAcademico()
                                : "80730000";

                String tipo;
                switch (m.getTipoMovimiento() != null ? m.getTipoMovimiento() : 0) {
                    case 1 -> tipo = "ACTA TRASPASO CUSTODIA";
                    case 2 -> tipo = "ACTA TRASLADO AMBIENTE";
                    case 3 -> tipo = "ACTA RELEVO DIRECTIVO";
                    case 4, 8 -> tipo = "INSPECCIÓN FÍSICA GPS";
                    case 6 -> tipo = "INFORME TÉCNICO DE BAJA";
                    default -> tipo = "ACTA MOVIMIENTO OFICIAL";
                }

                resultado.add(UuidRecienteDTO.builder()
                        .uuid(m.getCodigoVerificacionUuid())
                        .tipoDocumento(tipo)
                        .unidadEducativa(colegio)
                        .codigoSie(sie)
                        .fechaHora(m.getFechaHoraMovimiento())
                        .estadoOficial(m.getEstadoMovimiento() != null && m.getEstadoMovimiento() == 4
                                ? "Concluido / Autorizado"
                                : "En Trámite")
                        .build());
                if (resultado.size() >= 6)
                    break;
            }
        }

        return resultado;
    }

    private String calcularSha256(String input) {
        if (input == null)
            return "SHA256:0000000000000000";
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(input.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1)
                    hexString.append('0');
                hexString.append(hex);
            }
            return "SHA256:" + hexString.toString();
        } catch (Exception e) {
            return "SHA256:" + Integer.toHexString(input.hashCode());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ContextoJurisdiccionDirectivaDTO obtenerContextoJurisdiccionDirectiva(Integer idUsuario) {
        log.info("Consultando contexto de jurisdicción directiva para usuario ID: {}", idUsuario);
        if (idUsuario == null) {
            throw new IllegalArgumentException("El ID del usuario es requerido para consultar la jurisdicción");
        }

        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado con ID: " + idUsuario));

        String nombreCompleto = ((usuario.getNombres() != null ? usuario.getNombres() : "") + " " +
                (usuario.getApellidos() != null ? usuario.getApellidos() : "")).trim();

        // 1. Identificar UE Entrante / Titular Actual (con acceso pleno)
        JurisdiccionUeDTO unidadTitular = null;
        UnidadEducativa ueTitular = unidadEducativaRepository
                .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(idUsuario).orElse(null);
        if (ueTitular == null && relevoCustodiaRepository != null) {
            Optional<RelevoCustodia> relevoEntrante = relevoCustodiaRepository
                    .findFirstByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(idUsuario, ESTADOS_RELEVO_ABIERTO);
            if (relevoEntrante.isPresent()) {
                ueTitular = relevoEntrante.get().getUnidadEducativa();
            }
        }
        if (ueTitular == null && usuario.getUnidadEducativa() != null) {
            UnidadEducativa ueUsuario = usuario.getUnidadEducativa();
            boolean tieneOtroTitular = ueUsuario.getUsuarioDirectorTitularActual() != null
                    && !Objects.equals(ueUsuario.getUsuarioDirectorTitularActual(), idUsuario);
            boolean esSalienteEnUe = relevoCustodiaRepository != null
                    && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(ueUsuario.getIdUe(),
                            ESTADOS_RELEVO_ABIERTO);
            if (!tieneOtroTitular && !esSalienteEnUe) {
                ueTitular = ueUsuario;
            }
        }

        if (ueTitular != null) {
            long totalCustodiaTitular = activoFijoRepository != null
                    ? activoFijoRepository.contarActivosCustodioEnUe(idUsuario, ueTitular.getIdUe())
                    : 0L;
            unidadTitular = mapearJurisdiccionUe(
                    ueTitular, true, false, null, null, totalCustodiaTitular,
                    "TITULAR", null, null, null, null,
                    0L, 90L, "NORMAL", totalCustodiaTitular);
        }

        // 2. Identificar Unidades Educativas donde mantiene activos bajo custodia para
        // entrega (Modo Saliente)
        List<JurisdiccionUeDTO> unidadesCustodiaPendiente = new ArrayList<>();
        Set<Integer> uesProcesadas = new HashSet<>();
        if (unidadTitular != null && unidadTitular.getIdUe() != null) {
            uesProcesadas.add(unidadTitular.getIdUe());
        }

        // 2A. A partir de Relevos de Custodia abiertos
        if (relevoCustodiaRepository != null) {
            List<RelevoCustodia> relevosSaliente = new ArrayList<>();
            try {
                List<RelevoCustodia> participantes = relevoCustodiaRepository.findByUsuarioParticipante(idUsuario);
                if (participantes != null) {
                    relevosSaliente.addAll(participantes.stream()
                            .filter(r -> r.getDirectorSaliente() != null
                                    && Objects.equals(r.getDirectorSaliente().getIdUsuario(), idUsuario))
                            .filter(r -> r.getEstadoRelevo() != null
                                    && ESTADOS_RELEVO_ABIERTO.contains(r.getEstadoRelevo().toUpperCase()))
                            .toList());
                }
            } catch (Exception ignored) {
            }

            if (relevosSaliente.isEmpty()) {
                try {
                    relevoCustodiaRepository
                            .findFirstByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(idUsuario, ESTADOS_RELEVO_ABIERTO)
                            .ifPresent(relevosSaliente::add);
                } catch (Exception ignored) {
                }
            }

            for (RelevoCustodia rel : relevosSaliente) {
                UnidadEducativa ueRel = rel.getUnidadEducativa();
                if (ueRel != null && !uesProcesadas.contains(ueRel.getIdUe())) {
                    Usuario entrante = rel.getDirectorEntrante();
                    if (entrante == null && ueRel.getUsuarioDirectorTitularActual() != null) {
                        entrante = usuarioRepository.findById(ueRel.getUsuarioDirectorTitularActual()).orElse(null);
                    }
                    Integer idEntrante = entrante != null ? entrante.getIdUsuario() : null;
                    String nomEntrante = entrante != null
                            ? (entrante.getNombres() + " "
                                    + (entrante.getApellidos() != null ? entrante.getApellidos() : "")).trim()
                            : "Director Entrante";

                    LocalDateTime fechaCambio = rel.getFechaInicioProceso() != null ? rel.getFechaInicioProceso()
                            : LocalDateTime.now();
                    LocalDateTime fechaLimite = rel.getFechaLimiteEstimada() != null ? rel.getFechaLimiteEstimada()
                            : fechaCambio.plusDays(90);
                    long diasTrans = calcularDiasTranscurridos(fechaCambio);
                    long diasRest = 90L - diasTrans;

                    long activosPendientes = activoFijoRepository != null
                            ? activoFijoRepository.contarActivosCustodioEnUe(idUsuario, ueRel.getIdUe())
                            : 0L;
                    if (activosPendientes == 0 && activoFijoRepository != null) {
                        List<ActivoFijo> custList = activoFijoRepository
                                .findByUsuarioCustodioAndMarcaBajaFalse(idUsuario);
                        if (custList != null) {
                            long conUe = custList.stream()
                                    .filter(a -> a.getAmbiente() != null && a.getAmbiente().getUnidadEducativa() != null
                                            && Objects.equals(a.getAmbiente().getUnidadEducativa().getIdUe(),
                                                    ueRel.getIdUe()))
                                    .count();
                            activosPendientes = conUe > 0 ? conUe : custList.size();
                        }
                    }

                    String nivelAlerta = calcularNivelAlerta(diasTrans, activosPendientes, rel.getEstadoRelevo());

                    JurisdiccionUeDTO ueSalienteDTO = mapearJurisdiccionUe(
                            ueRel, false, true, rel.getIdRelevo(), rel.getEstadoRelevo(), activosPendientes,
                            "SALIENTE", idEntrante, nomEntrante, fechaCambio, fechaLimite,
                            diasTrans, diasRest, nivelAlerta, activosPendientes);
                    unidadesCustodiaPendiente.add(ueSalienteDTO);
                    uesProcesadas.add(ueRel.getIdUe());
                }
            }
        }

        // 2B. A partir de activos bajo su custodia en otras UEs sin expediente previo
        if (activoFijoRepository != null) {
            List<ActivoFijo> activosCustodio = activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(idUsuario);
            Map<Integer, List<ActivoFijo>> porUe = new HashMap<>();
            for (ActivoFijo a : activosCustodio) {
                if (a.getAmbiente() != null && a.getAmbiente().getUnidadEducativa() != null) {
                    Integer ueId = a.getAmbiente().getUnidadEducativa().getIdUe();
                    if (!uesProcesadas.contains(ueId)) {
                        porUe.computeIfAbsent(ueId, k -> new ArrayList<>()).add(a);
                    }
                }
            }

            for (Map.Entry<Integer, List<ActivoFijo>> entry : porUe.entrySet()) {
                Integer idUeOtra = entry.getKey();
                UnidadEducativa ueOtra = unidadEducativaRepository.findById(idUeOtra).orElse(null);
                if (ueOtra != null) {
                    Usuario entrante = null;
                    if (ueOtra.getUsuarioDirectorTitularActual() != null) {
                        entrante = usuarioRepository.findById(ueOtra.getUsuarioDirectorTitularActual()).orElse(null);
                    }
                    Integer idEntrante = entrante != null ? entrante.getIdUsuario() : null;
                    String nomEntrante = entrante != null
                            ? (entrante.getNombres() + " "
                                    + (entrante.getApellidos() != null ? entrante.getApellidos() : "")).trim()
                            : "Director Titular Actual";

                    LocalDateTime fechaCambio = ueOtra.getFechaModificacion() != null ? ueOtra.getFechaModificacion()
                            : LocalDateTime.now();
                    LocalDateTime fechaLimite = fechaCambio.plusDays(90);
                    long diasTrans = calcularDiasTranscurridos(fechaCambio);
                    long diasRest = 90L - diasTrans;
                    long activosPendientes = entry.getValue().size();
                    String nivelAlerta = calcularNivelAlerta(diasTrans, activosPendientes, "PENDIENTE_INICIO");

                    JurisdiccionUeDTO ueSalienteDTO = mapearJurisdiccionUe(
                            ueOtra, false, true, null, "PENDIENTE_INICIO", activosPendientes,
                            "SALIENTE", idEntrante, nomEntrante, fechaCambio, fechaLimite,
                            diasTrans, diasRest, nivelAlerta, activosPendientes);
                    unidadesCustodiaPendiente.add(ueSalienteDTO);
                    uesProcesadas.add(idUeOtra);
                }
            }
        }

        boolean dobleJurisdiccion = (unidadTitular != null && !unidadesCustodiaPendiente.isEmpty());

        return ContextoJurisdiccionDirectivaDTO.builder()
                .idUsuario(idUsuario)
                .nombreDirector(nombreCompleto)
                .tieneDobleJurisdiccion(dobleJurisdiccion)
                .unidadTitular(unidadTitular)
                .ueEntranteTitular(unidadTitular)
                .ueSalienteEnRelevo(!unidadesCustodiaPendiente.isEmpty() ? unidadesCustodiaPendiente.get(0) : null)
                .unidadesCustodiaPendiente(unidadesCustodiaPendiente)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MonitoreoPlazoRelevoDTO> monitorearPlazosRelevos() {
        log.info("Consultando tablero de monitoreo de plazos de relevos de custodia directiva (UBM)");
        if (relevoCustodiaRepository == null) {
            return Collections.emptyList();
        }

        List<RelevoCustodia> expedientes = relevoCustodiaRepository.findAllByOrderByFechaInicioProcesoDesc();
        List<MonitoreoPlazoRelevoDTO> resultado = new ArrayList<>();

        for (RelevoCustodia rel : expedientes) {
            UnidadEducativa ue = rel.getUnidadEducativa();
            Usuario saliente = rel.getDirectorSaliente();
            Usuario entrante = rel.getDirectorEntrante();

            LocalDateTime fechaInicio = rel.getFechaInicioProceso() != null ? rel.getFechaInicioProceso()
                    : LocalDateTime.now();
            LocalDateTime fechaLimite = rel.getFechaLimiteEstimada() != null ? rel.getFechaLimiteEstimada()
                    : fechaInicio.plusDays(90);

            long diasTrans = calcularDiasTranscurridos(fechaInicio);
            long diasRest = 90L - diasTrans;

            long activosPendientes = 0L;
            if (activoFijoRepository != null && saliente != null && ue != null) {
                activosPendientes = activoFijoRepository.contarActivosCustodioEnUe(saliente.getIdUsuario(),
                        ue.getIdUe());
                if (activosPendientes == 0) {
                    activosPendientes = activoFijoRepository
                            .findByUsuarioCustodioAndMarcaBajaFalse(saliente.getIdUsuario()).stream()
                            .filter(a -> a.getAmbiente() != null && a.getAmbiente().getUnidadEducativa() != null
                                    && Objects.equals(a.getAmbiente().getUnidadEducativa().getIdUe(), ue.getIdUe()))
                            .count();
                }
            }

            String nivelAlerta = calcularNivelAlerta(diasTrans, activosPendientes, rel.getEstadoRelevo());

            String nombreSaliente = saliente != null
                    ? (saliente.getNombres() + " " + (saliente.getApellidos() != null ? saliente.getApellidos() : ""))
                            .trim()
                    : "Director Saliente";
            String carnetSaliente = saliente != null ? saliente.getCarnetIdentidad() : "N/A";
            String nombreEntrante = entrante != null
                    ? (entrante.getNombres() + " " + (entrante.getApellidos() != null ? entrante.getApellidos() : ""))
                            .trim()
                    : "Director Entrante";
            String carnetEntrante = entrante != null ? entrante.getCarnetIdentidad() : "N/A";

            MonitoreoPlazoRelevoDTO item = MonitoreoPlazoRelevoDTO.builder()
                    .idRelevo(rel.getIdRelevo())
                    .idUe(ue != null ? ue.getIdUe() : null)
                    .nombreColegio(ue != null ? ue.getNombreColegio() : "N/A")
                    .codigoSie(ue != null ? ue.getCodigoSieAcademico() : "N/A")
                    .idDirectorSaliente(saliente != null ? saliente.getIdUsuario() : null)
                    .nombreDirectorSaliente(nombreSaliente)
                    .carnetDirectorSaliente(carnetSaliente)
                    .idDirectorEntrante(entrante != null ? entrante.getIdUsuario() : null)
                    .nombreDirectorEntrante(nombreEntrante)
                    .carnetDirectorEntrante(carnetEntrante)
                    .fechaCambioDirector(fechaInicio)
                    .fechaLimite(fechaLimite)
                    .diasTranscurridos(diasTrans)
                    .diasRestantes(diasRest)
                    .nivelAlerta(nivelAlerta)
                    .activosPendientesCustodia(activosPendientes)
                    .estadoRelevo(rel.getEstadoRelevo())
                    .build();

            resultado.add(item);
        }

        // Ordenar por urgencia:
        // 1. Relevos no completados primero
        // 2. Mayor número de días transcurridos primero (vencidos >90d y críticos >80d
        // en la cima)
        // 3. Completados al final
        resultado.sort((a, b) -> {
            boolean aComp = "COMPLETADO".equals(a.getNivelAlerta());
            boolean bComp = "COMPLETADO".equals(b.getNivelAlerta());
            if (aComp != bComp) {
                return aComp ? 1 : -1;
            }
            return Long.compare(b.getDiasTranscurridos() != null ? b.getDiasTranscurridos() : 0L,
                    a.getDiasTranscurridos() != null ? a.getDiasTranscurridos() : 0L);
        });

        return resultado;
    }

    public static long calcularDiasTranscurridos(LocalDateTime fechaInicio) {
        if (fechaInicio == null)
            return 0L;
        long dias = java.time.temporal.ChronoUnit.DAYS.between(fechaInicio.toLocalDate(), java.time.LocalDate.now());
        return Math.max(0L, dias);
    }

    public static String calcularNivelAlerta(long diasTranscurridos, long activosPendientes, String estadoRelevo) {
        if ("APROBADO_FINAL".equalsIgnoreCase(estadoRelevo) || activosPendientes == 0) {
            return "COMPLETADO";
        }
        if (diasTranscurridos > 90) {
            return "VENCIDO";
        }
        if (diasTranscurridos >= 81) {
            return "CRITICO";
        }
        if (diasTranscurridos >= 61) {
            return "ADVERTENCIA";
        }
        return "NORMAL";
    }

    private JurisdiccionUeDTO mapearJurisdiccionUe(
            UnidadEducativa ue, boolean accesoPleno, boolean soloRevision,
            Integer idRelevo, String estadoRelevo, Long totalCustodia,
            String modo, Integer idDirectorEntrante, String nombreDirectorEntrante,
            LocalDateTime fechaCambioDirector, LocalDateTime fechaLimite,
            Long diasTranscurridos, Long diasRestantes, String nivelAlerta, Long activosPendientes) {
        Integer idSie = ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getIdSieInfraestructura()
                : null;
        String nomEd = ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getNombreEdificio() : null;
        String codSie = ue.getSieInfraestructura() != null ? ue.getSieInfraestructura().getCodigoSieInfraestructura()
                : null;

        return JurisdiccionUeDTO.builder()
                .idUe(ue.getIdUe())
                .nombreColegio(ue.getNombreColegio())
                .codigoSieAcademico(ue.getCodigoSieAcademico())
                .turno(ue.getTurno())
                .idSieInfraestructura(idSie)
                .nombreEdificio(nomEd)
                .codigoSieInfraestructura(codSie)
                .accesoPleno(accesoPleno)
                .soloRevisionYRelevo(soloRevision)
                .idRelevo(idRelevo)
                .estadoRelevo(estadoRelevo)
                .totalActivosACustodia(totalCustodia != null ? totalCustodia : 0L)
                .modo(modo)
                .idDirectorEntrante(idDirectorEntrante)
                .nombreDirectorEntrante(nombreDirectorEntrante)
                .fechaCambioDirector(fechaCambioDirector)
                .fechaLimite(fechaLimite)
                .diasTranscurridos(diasTranscurridos)
                .diasRestantes(diasRestantes)
                .nivelAlerta(nivelAlerta)
                .activosPendientes(activosPendientes != null ? activosPendientes : totalCustodia)
                .build();
    }

    private boolean tieneTramiteBajaAbierto(Integer idActivo) {
        if (idActivo == null)
            return false;
        return historialMovimientoRepository.existeTramiteBajaAbierto(idActivo);
    }

    private List<Integer> obtenerIdsActivosConBajaAbierta(List<Integer> idsActivos) {
        if (idsActivos == null || idsActivos.isEmpty()) {
            return Collections.emptyList();
        }
        return historialMovimientoRepository.findIdsActivosConTramiteBajaAbierto(idsActivos);
    }

    private List<ActivoRelevoResumenDTO> mapearDetalleActivosRelevo(List<ActivoFijo> activos,
            Set<Integer> idsEnBajaSet) {
        if (activos == null || activos.isEmpty()) {
            return Collections.emptyList();
        }
        return activos.stream().map(a -> {
            boolean enBaja = idsEnBajaSet != null && idsEnBajaSet.contains(a.getIdActivo());
            String aula = (a.getAmbiente() != null && a.getAmbiente().getNombreAmbiente() != null)
                    ? a.getAmbiente().getNombreAmbiente()
                    : "Sin asignar";
            return ActivoRelevoResumenDTO.builder()
                    .idActivo(a.getIdActivo())
                    .codigoPatrimonial(a.getCodigoPatrimonial())
                    .nombreBien(a.getCatalogoBien() != null ? a.getCatalogoBien().getNombreBien() : "Bien patrimonial")
                    .nombreAmbiente(aula)
                    .estadoFisico(a.getEstadoFisico())
                    .estadoFisicoDesc(formatearEstadoFisico(a.getEstadoFisico()))
                    .estadoLegal(a.getEstadoLegal())
                    .enTramiteBaja(enBaja)
                    .build();
        }).toList();
    }

    private String formatearEstadoFisico(Integer estadoFisico) {
        if (estadoFisico == null)
            return "No registrado";
        return switch (estadoFisico) {
            case 1 -> "Bueno";
            case 2 -> "Regular";
            case 3 -> "Malo";
            case 4 -> "Irreparable";
            default -> "Estado " + estadoFisico;
        };
    }

    /**
     * Valida la autorización directiva sobre un activo para trámites de baja
     * patrimonial.
     * Regla principal: el usuario debe ser un Director activo (rol == 4 y
     * !marcaBaja) y
     * coincidir exactamente con el custodio del bien
     * (activos_fijos.usuario_custodio).
     * Si es mutación (VoBo o reemplazo PDF), bloquea a directores salientes en
     * proceso de relevo.
     *
     * @param director       Usuario Director que procesa la acción
     * @param activo         Activo fijo sobre el que recae el trámite
     * @param ambienteOrigen Ambiente origen o registrado en el movimiento
     * @return UnidadEducativa con jurisdicción sobre el trámite
     * @throws SecurityException si el usuario no tiene la autorización requerida
     */
    private UnidadEducativa validarJurisdiccionDirectivaActivo(Usuario director, ActivoFijo activo,
            Ambiente ambienteOrigen) {
        return validarJurisdiccionDirectivaActivo(director, activo, ambienteOrigen, true);
    }

    private UnidadEducativa validarJurisdiccionDirectivaActivo(Usuario director, ActivoFijo activo,
            Ambiente ambienteOrigen, boolean esModificacion) {
        if (director == null || director.getIdUsuario() == null || director.getRol() == null || director.getRol() != 4
                || Boolean.TRUE.equals(director.getMarcaBaja())) {
            throw new SecurityException(
                    "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.");
        }

        Integer idCustodio = activo != null ? activo.getUsuarioCustodio() : null;
        if (!Objects.equals(idCustodio, director.getIdUsuario())) {
            throw new SecurityException(
                    "Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.");
        }

        UnidadEducativa ue = director.getUnidadEducativa();
        if (ue == null && activo != null && activo.getAmbiente() != null) {
            ue = activo.getAmbiente().getUnidadEducativa();
        }
        if (ue == null && ambienteOrigen != null) {
            ue = ambienteOrigen.getUnidadEducativa();
        }

        return ue;
    }

    private boolean esDirectorTitularDeLaUe(Usuario director, Integer idUeActivo, UnidadEducativa ueActivo) {
        if (director == null || director.getIdUsuario() == null || director.getRol() == null
                || director.getRol() != 4) {
            return false;
        }
        if (idUeActivo == null) {
            return false;
        }

        UnidadEducativa ue = ueActivo;
        if (ue == null) {
            ue = unidadEducativaRepository.findById(idUeActivo).orElse(null);
        }
        if (ue == null || ue.getUsuarioDirectorTitularActual() == null) {
            return false;
        }

        return director.getIdUsuario().equals(ue.getUsuarioDirectorTitularActual());
    }
}
