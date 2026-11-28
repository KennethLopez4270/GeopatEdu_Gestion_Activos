package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.migracion.dto.ActivoHistoricoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.CodigoAntiguoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.HomologacionItemDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.RegistroHistoricoActivoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ResumenCargaHistoricaDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.VinculacionHistoricaCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.entity.ActivoHistorico;
import bo.gob.lapaz.geopatedu.migracion.entity.CodigoAntiguoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoActivo;
import bo.gob.lapaz.geopatedu.migracion.entity.RegistroHistoricoCustodio;
import bo.gob.lapaz.geopatedu.migracion.repository.ActivoHistoricoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.CodigoAntiguoActivoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.RegistroHistoricoActivoRepository;
import bo.gob.lapaz.geopatedu.migracion.repository.RegistroHistoricoCustodioRepository;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MigracionHistoricaServiceImpl implements MigracionHistoricaService {

    private static final List<String> ESTADOS_RELEVO_ABIERTO =
            List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");
    private static final int ESTADO_LOTE_RECHAZADO_UBM = 5;
    private static final java.util.regex.Pattern PATRON_CLASIFICADOR_OBS =
            java.util.regex.Pattern.compile("(?i)Clasificador\\s*:\\s*([A-Za-z0-9_-]+(?:\\.[A-Za-z0-9_-]+)*)");

    private final RegistroHistoricoCustodioRepository registroHistoricoCustodioRepository;
    private final RegistroHistoricoActivoRepository registroHistoricoActivoRepository;
    private final CodigoAntiguoActivoRepository codigoAntiguoActivoRepository;
    private final ActivoHistoricoRepository activoHistoricoRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final CatalogoBienRepository catalogoBienRepository;
    private final AmbienteRepository ambienteRepository;
    private final NotificacionService notificacionService;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository usuarioRepository;
    private final bo.gob.lapaz.geopatedu.inventario.service.ResolutorCustodioService resolutorCustodioService;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;

    private Usuario obtenerUsuarioActivo(Integer idOperador, String mensajeSiNulo) {
        Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, idOperador);
        if (idEfectivo == null) {
            throw new SecurityException(mensajeSiNulo);
        }
        Usuario u = usuarioRepository.findById(idEfectivo).orElse(null);
        if (u == null || Boolean.TRUE.equals(u.getMarcaBaja())) {
            throw new SecurityException("Acceso denegado: el usuario operador no existe o se encuentra inactivo.");
        }
        return u;
    }

    private Usuario exigirUbmActivo(Integer idOperador, String accion) {
        Usuario u = obtenerUsuarioActivo(idOperador, "Debe identificarse un Administrador UBM activo para " + accion + ".");
        if (!Integer.valueOf(1).equals(u.getRol())) {
            throw new SecurityException("Acceso denegado: solo un Administrador UBM activo puede " + accion + ".");
        }
        return u;
    }

    private boolean esDirectorSalienteEnUe(Integer idUsuario, Integer idUe) {
        if (idUsuario == null || idUe == null || relevoCustodiaRepository == null) {
            return false;
        }
        return relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                idUe, idUsuario, ESTADOS_RELEVO_ABIERTO);
    }

    private String obtenerCodigoSieUsuario(Usuario u) {
        if (u == null || u.getUnidadEducativa() == null) {
            return null;
        }
        String sie = u.getUnidadEducativa().getCodigoSieAcademico();
        if (sie != null && !sie.isBlank()) {
            return sie.trim();
        }
        Integer idUe = u.getUnidadEducativa().getIdUe();
        if (idUe != null && unidadEducativaRepository != null) {
            return unidadEducativaRepository.findById(idUe)
                    .map(UnidadEducativa::getCodigoSieAcademico)
                    .filter(s -> s != null && !s.isBlank())
                    .map(String::trim)
                    .orElse(null);
        }
        return null;
    }

    private Usuario exigirAccesoOperativoLote(Integer idOperador, String codigoSieObjetivo, String accion) {
        Usuario u = obtenerUsuarioActivo(idOperador, "Debe identificarse un usuario activo para " + accion + ".");
        Integer rol = u.getRol();
        if (Integer.valueOf(1).equals(rol)) {
            return u;
        }
        if (Integer.valueOf(4).equals(rol) || Integer.valueOf(5).equals(rol)) {
            Integer idUeUsuario = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
            if (Integer.valueOf(4).equals(rol) && esDirectorSalienteEnUe(u.getIdUsuario(), idUeUsuario)) {
                throw new SecurityException("Acceso denegado: un Director Saliente con relevo abierto no puede " + accion + ".");
            }
            String siePropio = obtenerCodigoSieUsuario(u);
            String sieObj = codigoSieObjetivo != null ? codigoSieObjetivo.trim() : "";
            boolean coincideSie = siePropio != null && !sieObj.isEmpty() && siePropio.equalsIgnoreCase(sieObj);
            if (!coincideSie && Integer.valueOf(4).equals(rol) && !sieObj.isEmpty() && unidadEducativaRepository != null) {
                Optional<UnidadEducativa> ueObj = unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(sieObj);
                if (ueObj.isEmpty()) {
                    ueObj = unidadEducativaRepository.findByCodigoSieAcademicoIgnoreCaseAndMarcaBajaFalse(sieObj);
                }
                if (ueObj.isPresent()) {
                    if (esDirectorSalienteEnUe(u.getIdUsuario(), ueObj.get().getIdUe())) {
                        throw new SecurityException("Acceso denegado: un Director Saliente con relevo abierto no puede " + accion + ".");
                    }
                    coincideSie = Objects.equals(ueObj.get().getUsuarioDirectorTitularActual(), u.getIdUsuario());
                }
            }
            if (!coincideSie) {
                throw new SecurityException("Acceso denegado: no tiene permisos para " + accion + " de otra Unidad Educativa.");
            }
            return u;
        }
        throw new SecurityException("Acceso denegado: solo personal UBM, Director Titular o Secretaría de la Unidad Educativa puede " + accion + ".");
    }

    private Usuario exigirDirectorTitularDeLote(Integer idOperador, RegistroHistoricoCustodio lote, String accion) {
        Usuario u = obtenerUsuarioActivo(idOperador, "Debe identificarse un Director Titular activo para " + accion + ".");
        if (!Integer.valueOf(4).equals(u.getRol())) {
            throw new SecurityException("Acceso denegado: solo el Director Titular activo de la Unidad Educativa puede " + accion + ".");
        }
        String sieLote = lote.getCodigoSie() != null ? lote.getCodigoSie().trim() : "";
        Integer idUeUsuario = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
        if (esDirectorSalienteEnUe(u.getIdUsuario(), idUeUsuario)) {
            throw new SecurityException("Acceso denegado: un Director Saliente con relevo abierto no puede " + accion + ".");
        }
        if (!sieLote.isEmpty() && unidadEducativaRepository != null) {
            Optional<UnidadEducativa> ueOpt = unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(sieLote);
            if (ueOpt.isEmpty()) {
                ueOpt = unidadEducativaRepository.findByCodigoSieAcademicoIgnoreCaseAndMarcaBajaFalse(sieLote);
            }
            if (ueOpt.isPresent()) {
                UnidadEducativa ue = ueOpt.get();
                if (esDirectorSalienteEnUe(u.getIdUsuario(), ue.getIdUe())) {
                    throw new SecurityException("Acceso denegado: un Director Saliente con relevo abierto no puede " + accion + ".");
                }
                if (ue.getUsuarioDirectorTitularActual() != null
                        && !Objects.equals(ue.getUsuarioDirectorTitularActual(), u.getIdUsuario())) {
                    throw new SecurityException("Acceso denegado: solo el Director Titular vigente de la Unidad Educativa puede " + accion + ".");
                }
                if (idUeUsuario != null && !Objects.equals(idUeUsuario, ue.getIdUe())) {
                    throw new SecurityException("Acceso denegado: no puede " + accion + " de un lote perteneciente a otra Unidad Educativa.");
                }
                return u;
            }
        }
        String siePropio = obtenerCodigoSieUsuario(u);
        if (siePropio == null || sieLote.isEmpty() || !siePropio.equalsIgnoreCase(sieLote)) {
            throw new SecurityException("Acceso denegado: el Director autenticado no pertenece a la Unidad Educativa del lote.");
        }
        return u;
    }

    private boolean esCodigoAntiguoValidoParaUnicidad(CodigoAntiguoDTO cod) {
        if (cod == null || cod.getValorCodigo() == null || cod.getValorCodigo().isBlank()) {
            return false;
        }
        if (Integer.valueOf(4).equals(cod.getTipoCodigo())) {
            return false;
        }
        return !"SIN_CODIGO".equalsIgnoreCase(cod.getValorCodigo().trim());
    }

    private void registrarBitacoraMigracion(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario != null ? idUsuario : 1)
                    .accion(accion)
                    .accionRealizada(accion)
                    .tablaAfectada("registro_historico_custodio")
                    .idRegistroAfectado(idRegistro)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora de migración para lote {}: {}", idRegistro, e.getMessage());
        }
    }

    private void crearHistorialInicialMigracion(ActivoFijo activoGuardado, Integer idLote,
            Integer usuarioEjecutor, String centroEducativo) {
        if (historialMovimientoRepository == null || activoGuardado == null) {
            return;
        }
        LocalDateTime ahora = LocalDateTime.now();
        HistorialMovimiento mov = new HistorialMovimiento();
        mov.setActivoFijo(activoGuardado);
        mov.setTipoMovimiento(1); // 1 = Asignación Inicial
        mov.setEstadoMovimiento(4); // 4 = APROBADO_UBM
        mov.setUsuarioEmisor(usuarioEjecutor != null ? usuarioEjecutor : 1);
        mov.setUsuarioReceptor(activoGuardado.getUsuarioCustodio());
        mov.setUsuarioAutorizador(usuarioEjecutor != null ? usuarioEjecutor : 1);
        mov.setAmbienteDestino(activoGuardado.getAmbiente());
        mov.setFechaHoraMovimiento(ahora);
        mov.setFechaAutorizacion(ahora);
        mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
        mov.setNroResolucionRespaldo("MIGRACION-LOTE-" + (idLote != null ? idLote : activoGuardado.getIdActivo()));
        mov.setEstaSellado(false);
        mov.setObservaciones("Incorporación inicial por Migración Histórica — Lote #"
                + (idLote != null ? idLote : "Individual")
                + (centroEducativo != null && !centroEducativo.isBlank() ? " (" + centroEducativo + ")" : ""));
        historialMovimientoRepository.save(mov);
    }

    private Ambiente resolverAmbienteParaItem(RegistroHistoricoActivo act, UnidadEducativa ue,
            List<Ambiente> ambientesEdificio) {
        String ubic = act.getUbicacionOriginal() != null ? act.getUbicacionOriginal().trim() : "";
        String descItem = act.getDescripcionOriginal() != null ? act.getDescripcionOriginal() : ("Ítem #" + act.getIdHistoricoActivo());
        if (ubic.isBlank() || "SIN ESPECIFICAR".equalsIgnoreCase(ubic)) {
            throw new IllegalArgumentException("El ítem histórico #" + act.getIdHistoricoActivo()
                    + " ('" + descItem + "') requiere un ambiente válido asignado del edificio escolar antes de homologar.");
        }

        List<Ambiente> coincidencias = new ArrayList<>();
        for (Ambiente amb : ambientesEdificio) {
            if (amb == null) continue;
            if (amb.getNombreAmbiente() != null && amb.getNombreAmbiente().trim().equalsIgnoreCase(ubic)) {
                coincidencias.add(amb);
            }
        }

        if (coincidencias.isEmpty()) {
            throw new IllegalArgumentException("El ambiente '" + ubic + "' del ítem histórico #"
                    + act.getIdHistoricoActivo() + " ('" + descItem
                    + "') no corresponde a ningún ambiente activo del edificio de '" + ue.getNombreColegio()
                    + "'. Asigne un ambiente válido antes de homologar.");
        }

        for (Ambiente cand : coincidencias) {
            boolean esCompartido = cand.getTipoUso() != null && cand.getTipoUso() == 2;
            if (esCompartido) {
                return cand;
            }
            if (cand.getUnidadEducativa() != null
                    && java.util.Objects.equals(cand.getUnidadEducativa().getIdUe(), ue.getIdUe())) {
                return cand;
            }
            if (cand.getTipoUso() == null && cand.getUnidadEducativa() == null) {
                return cand;
            }
        }

        throw new IllegalArgumentException("El ambiente '" + ubic + "' asignado al ítem histórico #"
                + act.getIdHistoricoActivo() + " ('" + descItem
                + "') es de uso exclusivo de otra Unidad Educativa y no puede utilizarse para '"
                + ue.getNombreColegio() + "'.");
    }

    private CatalogoBien resolverCatalogoParaItem(RegistroHistoricoActivo act, List<CatalogoBien> catalogoDisponible) {
        if (act == null || catalogoDisponible == null || catalogoDisponible.isEmpty()) {
            return null;
        }
        String obs = act.getObservacionesExcel();
        if (obs != null && !obs.isBlank()) {
            java.util.regex.Matcher m = PATRON_CLASIFICADOR_OBS.matcher(obs);
            if (m.find()) {
                String codObs = m.group(1).trim();
                if (!codObs.isEmpty() && !"-".equals(codObs)) {
                    for (CatalogoBien c : catalogoDisponible) {
                        if (c.getCodigoClasificador() != null
                                && c.getCodigoClasificador().trim().equalsIgnoreCase(codObs)) {
                            return c;
                        }
                    }
                }
            }
        }
        String descLower = act.getDescripcionOriginal() != null ? act.getDescripcionOriginal().toLowerCase() : "";
        for (CatalogoBien c : catalogoDisponible) {
            if ((c.getNombreBien() != null && !c.getNombreBien().isBlank()
                    && descLower.contains(c.getNombreBien().toLowerCase()))
                    || (c.getCodigoClasificador() != null && !c.getCodigoClasificador().isBlank()
                    && descLower.contains(c.getCodigoClasificador().toLowerCase()))) {
                return c;
            }
        }
        return null;
    }

    private void aplicarMapeoCatalogoEnItem(RegistroHistoricoActivo activo, Integer idCatalogoBien) {
        if (activo == null || idCatalogoBien == null) {
            return;
        }
        CatalogoBien cat = catalogoBienRepository.findById(idCatalogoBien)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El bien de catálogo municipal con ID " + idCatalogoBien + " no existe."));
        if (Boolean.TRUE.equals(cat.getMarcaBaja())) {
            throw new IllegalStateException(
                    "El bien de catálogo municipal '" + cat.getNombreBien() + "' se encuentra dado de baja.");
        }
        String codClasif = cat.getCodigoClasificador() != null ? cat.getCodigoClasificador().trim() : "";
        if (!codClasif.isEmpty()) {
            String obsActual = activo.getObservacionesExcel() != null ? activo.getObservacionesExcel().trim() : "";
            String obsLimpia = obsActual.replaceFirst("(?i)^Clasificador\\s*:\\s*[^.\\s]+\\.?\\s*", "").trim();
            activo.setObservacionesExcel(
                    ("Clasificador: " + codClasif + "." + (obsLimpia.isEmpty() ? "" : " " + obsLimpia)).trim());
        }
    }

    private Integer resolverIdDirectorParaNotificacion(RegistroHistoricoCustodio lote) {
        if (lote == null) {
            return null;
        }
        if (lote.getCodigoSie() != null && !lote.getCodigoSie().isBlank() && unidadEducativaRepository != null) {
            Optional<UnidadEducativa> ueOpt = unidadEducativaRepository
                    .findByCodigoSieAcademicoAndMarcaBajaFalse(lote.getCodigoSie().trim());
            if (ueOpt.isEmpty()) {
                ueOpt = unidadEducativaRepository
                        .findByCodigoSieAcademicoIgnoreCaseAndMarcaBajaFalse(lote.getCodigoSie().trim());
            }
            if (ueOpt.isPresent() && ueOpt.get().getUsuarioDirectorTitularActual() != null) {
                return ueOpt.get().getUsuarioDirectorTitularActual();
            }
        }
        if (lote.getCiDirector() != null && !lote.getCiDirector().isBlank() && usuarioRepository != null) {
            return usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(lote.getCiDirector().trim())
                    .map(Usuario::getIdUsuario)
                    .orElse(null);
        }
        return null;
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO procesarLoteHistorico(LoteHistoricoCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Los datos del lote histórico son obligatorios.");
        }
        if (dto.getCodigoSie() == null || dto.getCodigoSie().isBlank()) {
            throw new IllegalArgumentException("El código SIE es obligatorio para registrar un lote histórico.");
        }
        if (dto.getCentroEducativo() == null || dto.getCentroEducativo().isBlank()) {
            throw new IllegalArgumentException("El nombre del centro educativo es obligatorio.");
        }
        if (dto.getMacrodistrito() == null || dto.getMacrodistrito().isBlank()) {
            throw new IllegalArgumentException("El macrodistrito es obligatorio.");
        }
        if (dto.getTurno() == null || dto.getTurno().isBlank()) {
            throw new IllegalArgumentException("El turno escolar es obligatorio.");
        }
        if (dto.getNombreDirector() == null || dto.getNombreDirector().isBlank()) {
            throw new IllegalArgumentException("El nombre del director firmante es obligatorio.");
        }
        if (dto.getCiDirector() == null || dto.getCiDirector().isBlank()) {
            throw new IllegalArgumentException("El CI del director firmante es obligatorio.");
        }
        if (dto.getActivos() == null || dto.getActivos().isEmpty()) {
            throw new IllegalArgumentException("El lote histórico debe incluir al menos un ítem de activo para procesar.");
        }

        Usuario operador = exigirAccesoOperativoLote(
                dto.getUsuarioRegistro(), dto.getCodigoSie().trim(), "cargar un lote de inventario histórico");

        log.info("Procesando lote de inventario histórico para SIE: {}, centro educativo: '{}'",
                dto.getCodigoSie(), dto.getCentroEducativo());

        int totalRecibidos = dto.getActivos().size();
        int totalDescartadosPorAnomalia = 0;
        Set<String> codigosEnLote = new HashSet<>();
        List<ItemHistoricoCreateDTO> itemsValidos = new ArrayList<>();

        for (ItemHistoricoCreateDTO item : dto.getActivos()) {
            if (item == null) {
                totalDescartadosPorAnomalia++;
                log.warn("Ítem nulo descartado en lote SIE: {}", dto.getCodigoSie());
                continue;
            }

            if (item.getDescripcionOriginal() == null || item.getDescripcionOriginal().isBlank()) {
                totalDescartadosPorAnomalia++;
                log.warn("Ítem con descripción vacía descartado en lote SIE: {}", dto.getCodigoSie());
                continue;
            }

            boolean descartarPorCodigoDuplicado = false;
            List<String> codigosValidados = new ArrayList<>();

            if (item.getCodigosAntiguos() != null) {
                for (CodigoAntiguoDTO cod : item.getCodigosAntiguos()) {
                    if (!esCodigoAntiguoValidoParaUnicidad(cod)) {
                        continue;
                    }
                    String valorLimpio = cod.getValorCodigo().trim();
                    String clave = (cod.getTipoCodigo() != null ? cod.getTipoCodigo() : 0)
                            + ":" + valorLimpio.toUpperCase();

                    if (codigosEnLote.contains(clave)) {
                        descartarPorCodigoDuplicado = true;
                        log.warn("Ítem '{}' descartado: código '{}' duplicado en el mismo lote",
                                item.getDescripcionOriginal(), valorLimpio);
                        break;
                    }

                    if (codigoAntiguoActivoRepository
                            .existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
                                    cod.getTipoCodigo(), valorLimpio, ESTADO_LOTE_RECHAZADO_UBM)) {
                        descartarPorCodigoDuplicado = true;
                        log.warn("Ítem '{}' descartado: código '{}' ya registrado en un lote activo o inventario",
                                item.getDescripcionOriginal(), valorLimpio);
                        break;
                    }

                    codigosValidados.add(clave);
                }
            }

            if (descartarPorCodigoDuplicado) {
                totalDescartadosPorAnomalia++;
                continue;
            }

            codigosEnLote.addAll(codigosValidados);
            itemsValidos.add(item);
        }

        if (itemsValidos.isEmpty()) {
            throw new IllegalArgumentException(
                    "No hay activos nuevos para registrar: todos los códigos del archivo ya se encuentran registrados en el inventario o en un lote activo.");
        }

        RegistroHistoricoCustodio custodio = new RegistroHistoricoCustodio();
        custodio.setUsuarioRegistro(operador.getIdUsuario());
        custodio.setMacrodistrito(dto.getMacrodistrito().trim());
        custodio.setCodigoSie(dto.getCodigoSie().trim());
        custodio.setCentroEducativo(dto.getCentroEducativo().trim());
        custodio.setTurno(dto.getTurno().trim());
        custodio.setNombreDirector(dto.getNombreDirector().trim());
        custodio.setCiDirector(dto.getCiDirector().trim());
        custodio.setFechaDocumentoOriginal(dto.getFechaDocumentoOriginal());
        custodio.setFechaCargaSistema(LocalDateTime.now());
        custodio.setEstadoLote(1); // 1 = EN_REVISION_DIRECTOR

        RegistroHistoricoCustodio custodioGuardado = registroHistoricoCustodioRepository.save(custodio);
        log.info("Cabecera de custodia histórica guardada con ID: {}", custodioGuardado.getIdHistoricoCustodio());

        int totalInsertados = 0;
        for (ItemHistoricoCreateDTO item : itemsValidos) {
            RegistroHistoricoActivo activo = new RegistroHistoricoActivo();
            activo.setRegistroHistoricoCustodio(custodioGuardado);
            activo.setDescripcionOriginal(item.getDescripcionOriginal().trim());
            activo.setEstadoOriginal(item.getEstadoOriginal() != null ? item.getEstadoOriginal().trim() : "");
            activo.setDotacionOriginal(item.getDotacionOriginal() != null ? item.getDotacionOriginal().trim() : "");
            activo.setUbicacionOriginal(item.getUbicacionOriginal() != null ? item.getUbicacionOriginal().trim() : "");
            activo.setObservacionesExcel(item.getObservacionesExcel());
            aplicarMapeoCatalogoEnItem(activo, item.getIdCatalogoBien());

            RegistroHistoricoActivo activoGuardado = registroHistoricoActivoRepository.save(activo);

            if (item.getCodigosAntiguos() != null) {
                for (CodigoAntiguoDTO codDTO : item.getCodigosAntiguos()) {
                    if (codDTO != null && codDTO.getValorCodigo() != null && !codDTO.getValorCodigo().isBlank()
                            && !"SIN_CODIGO".equalsIgnoreCase(codDTO.getValorCodigo().trim())) {
                        CodigoAntiguoActivo codEntidad = new CodigoAntiguoActivo();
                        codEntidad.setRegistroHistoricoActivo(activoGuardado);
                        codEntidad.setTipoCodigo(codDTO.getTipoCodigo());
                        codEntidad.setValorCodigo(codDTO.getValorCodigo().trim());
                        codigoAntiguoActivoRepository.save(codEntidad);
                    }
                }
            }

            totalInsertados++;
        }

        // Registrar auditoría legible de la carga masiva
        registrarBitacoraMigracion(
                dto.getUsuarioRegistro(),
                "CARGA_LOTE_MIGRACION",
                custodioGuardado.getIdHistoricoCustodio(),
                "Carga de lote histórico #" + custodioGuardado.getIdHistoricoCustodio()
                        + " para U.E. '" + custodioGuardado.getCentroEducativo()
                        + "' (SIE " + custodioGuardado.getCodigoSie() + "): "
                        + totalInsertados + " ítems insertados, "
                        + totalDescartadosPorAnomalia + " descartados.");

        // Si fue cargado por Secretaría (rol = 5), notificar al Director (rol = 4)
        if (dto.getUsuarioRegistro() != null) {
            try {
                usuarioRepository.findById(dto.getUsuarioRegistro()).ifPresent(u -> {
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
                        if (idDirector == null && dto.getCiDirector() != null && !dto.getCiDirector().isBlank()) {
                            idDirector = usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(dto.getCiDirector().trim())
                                    .map(bo.gob.lapaz.geopatedu.seguridad.entity.Usuario::getIdUsuario)
                                    .orElse(null);
                        }
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .usuarioDestino(idDirector)
                                .rolDestino(idDirector == null ? 4 : null)
                                .tipoNotificacion(1)
                                .tituloAlerta("[NUEVA CARGA DE PLANTILLA] Lote de Inventario")
                                .mensajeAlerta("La Secretaría registró la carga de plantilla histórica para '"
                                        + custodioGuardado.getCentroEducativo() + "' (#" + custodioGuardado.getIdHistoricoCustodio()
                                        + "). Requiere su revisión y Visto Bueno.")
                                .build());
                    }
                });
            } catch (Exception e) {
                log.warn("No se pudo notificar al Director sobre la carga de plantilla: {}", e.getMessage());
            }
        }

        log.info("Lote SIE {} procesado: Recibidos={}, Insertados={}, Descartados={}",
                dto.getCodigoSie(), totalRecibidos, totalInsertados, totalDescartadosPorAnomalia);

        List<RegistroHistoricoActivoDTO> itemsGuardados = listarPorLoteCustodioInterno(custodioGuardado.getIdHistoricoCustodio());

        return ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(custodioGuardado.getIdHistoricoCustodio())
                .codigoSie(custodioGuardado.getCodigoSie())
                .centroEducativo(custodioGuardado.getCentroEducativo())
                .macrodistrito(custodioGuardado.getMacrodistrito())
                .nombreDirector(custodioGuardado.getNombreDirector())
                .ciDirector(custodioGuardado.getCiDirector())
                .turno(custodioGuardado.getTurno())
                .estadoLote(custodioGuardado.getEstadoLote() != null ? custodioGuardado.getEstadoLote() : 1)
                .totalRecibidos(totalRecibidos)
                .totalInsertados(totalInsertados)
                .totalActivos(totalInsertados)
                .totalDescartadosPorAnomalia(totalDescartadosPorAnomalia)
                .fechaCargaSistema(custodioGuardado.getFechaCargaSistema())
                .items(itemsGuardados)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenCargaHistoricaDTO> listarTodosLotes() {
        return listarTodosLotes(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenCargaHistoricaDTO> listarTodosLotes(Integer idOperador) {
        log.info("Listando lotes de inventario histórico");
        Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, idOperador);
        String filtroSie = null;
        if (idEfectivo != null || OperadorAutenticadoResolver.obtenerRequestActual() != null) {
            Usuario u = obtenerUsuarioActivo(idEfectivo, "Debe autenticarse para consultar los lotes de migración histórica.");
            if (Integer.valueOf(1).equals(u.getRol())) {
                // Rol 1 UBM: acceso global
            } else if (Integer.valueOf(4).equals(u.getRol()) || Integer.valueOf(5).equals(u.getRol())) {
                Integer idUeUsuario = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
                if (Integer.valueOf(4).equals(u.getRol()) && esDirectorSalienteEnUe(u.getIdUsuario(), idUeUsuario)) {
                    throw new SecurityException("Acceso denegado: un Director Saliente con relevo abierto no puede consultar los lotes históricos.");
                }
                filtroSie = obtenerCodigoSieUsuario(u);
                if (filtroSie == null || filtroSie.isBlank()) {
                    return List.of();
                }
            } else {
                throw new SecurityException("Acceso denegado: su rol no está autorizado para consultar lotes de migración histórica.");
            }
        }

        final String siePermitido = filtroSie;
        return registroHistoricoCustodioRepository.findAllByOrderByFechaCargaSistemaDesc()
                .stream()
                .filter(c -> siePermitido == null
                        || (c.getCodigoSie() != null && c.getCodigoSie().trim().equalsIgnoreCase(siePermitido)))
                .map(c -> {
                    List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodioInterno(c.getIdHistoricoCustodio());
                    int total = items != null ? items.size() : 0;
                    return ResumenCargaHistoricaDTO.builder()
                            .idHistoricoCustodio(c.getIdHistoricoCustodio())
                            .codigoSie(c.getCodigoSie())
                            .centroEducativo(c.getCentroEducativo())
                            .macrodistrito(c.getMacrodistrito())
                            .nombreDirector(c.getNombreDirector())
                            .ciDirector(c.getCiDirector())
                            .turno(c.getTurno())
                            .estadoLote(c.getEstadoLote() != null ? c.getEstadoLote() : 1)
                            .totalRecibidos(total)
                            .totalInsertados(total)
                            .totalActivos(total)
                            .totalDescartadosPorAnomalia(0)
                            .fechaCargaSistema(c.getFechaCargaSistema())
                            .items(items)
                            .build();
                })
                .toList();
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO darVistoBuenoDirector(Integer idHistoricoCustodio, Integer usuarioDirector) {
        log.info("Director ID: {} otorgando Visto Bueno a lote histórico ID: {}", usuarioDirector, idHistoricoCustodio);
        RegistroHistoricoCustodio c = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        Usuario dirOperador = exigirDirectorTitularDeLote(usuarioDirector, c, "otorgar Visto Bueno al lote histórico");

        Integer estadoActual = c.getEstadoLote() != null ? c.getEstadoLote() : 1;
        if (estadoActual != 1 && estadoActual != 2) {
            throw new IllegalStateException(
                    "Solo se puede otorgar Visto Bueno a lotes en revisión o corregidos (estados 1 o 2). Estado actual: " + estadoActual);
        }

        c.setEstadoLote(3); // 3 = PENDIENTE_APROBACION_UBM
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(c);

        // Notificar a Administrador UBM
        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                .rolDestino(1) // Admin UBM
                .tipoNotificacion(4)
                .tituloAlerta("Lote Histórico con Visto Bueno")
                .mensajeAlerta("El Director de " + c.getCentroEducativo() + " ha emitido su Visto Bueno al lote #"
                        + idHistoricoCustodio + " y lo remitió para revisión y homologación UBM.")
                .build());

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodioInterno(idHistoricoCustodio);
        int count = items != null ? items.size() : 0;

        registrarBitacoraMigracion(
                dirOperador.getIdUsuario(),
                "VISTO_BUENO_DIRECTOR_MIGRACION",
                idHistoricoCustodio,
                "Visto Bueno del Director al lote histórico #" + idHistoricoCustodio + " de '"
                        + c.getCentroEducativo() + "' (SIE " + c.getCodigoSie() + ", " + count
                        + " ítems). Remitido a UBM.");

        return ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(actualizado.getIdHistoricoCustodio())
                .codigoSie(actualizado.getCodigoSie())
                .centroEducativo(actualizado.getCentroEducativo())
                .macrodistrito(actualizado.getMacrodistrito())
                .nombreDirector(actualizado.getNombreDirector())
                .ciDirector(actualizado.getCiDirector())
                .turno(actualizado.getTurno())
                .estadoLote(actualizado.getEstadoLote())
                .totalRecibidos(count)
                .totalInsertados(count)
                .totalActivos(count)
                .totalDescartadosPorAnomalia(0)
                .fechaCargaSistema(actualizado.getFechaCargaSistema())
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public List<RegistroHistoricoActivoDTO> actualizarItemsLote(Integer idHistoricoCustodio, List<RegistroHistoricoActivoDTO> items) {
        return actualizarItemsLote(idHistoricoCustodio, items, null);
    }

    @Override
    @Transactional
    public List<RegistroHistoricoActivoDTO> actualizarItemsLote(
            Integer idHistoricoCustodio, List<RegistroHistoricoActivoDTO> items, Integer idOperador) {
        log.info("Actualizando {} ítems para lote histórico ID: {}", items != null ? items.size() : 0, idHistoricoCustodio);

        RegistroHistoricoCustodio lote = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        Usuario operadorEdicion = exigirAccesoOperativoLote(idOperador, lote.getCodigoSie(), "actualizar los ítems del lote histórico");

        if (Integer.valueOf(4).equals(lote.getEstadoLote())) {
            throw new IllegalStateException("No se pueden editar ítems de un lote ya homologado por UBM.");
        }
        if (Integer.valueOf(ESTADO_LOTE_RECHAZADO_UBM).equals(lote.getEstadoLote())) {
            throw new IllegalStateException("No se pueden editar ítems de un lote rechazado/anulado por UBM.");
        }
        if (Integer.valueOf(3).equals(lote.getEstadoLote()) && !Integer.valueOf(1).equals(operadorEdicion.getRol())) {
            throw new SecurityException("Acceso denegado: solo el Administrador UBM puede editar los ítems de un lote en estado pendiente de aprobación UBM.");
        }

        if (items == null || items.isEmpty()) {
            return listarPorLoteCustodioInterno(idHistoricoCustodio);
        }

        Set<String> codigosEnEdicion = new HashSet<>();
        for (RegistroHistoricoActivoDTO itemDTO : items) {
            if (itemDTO == null || itemDTO.getIdHistoricoActivo() == null) continue;
            RegistroHistoricoActivo activo = registroHistoricoActivoRepository.findById(itemDTO.getIdHistoricoActivo())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Ítem histórico no encontrado con ID: " + itemDTO.getIdHistoricoActivo()));

            Integer idLoteDelItem = activo.getRegistroHistoricoCustodio() != null
                    ? activo.getRegistroHistoricoCustodio().getIdHistoricoCustodio()
                    : null;
            if (!Objects.equals(idLoteDelItem, idHistoricoCustodio)) {
                throw new SecurityException("Acceso denegado: el ítem histórico #" + activo.getIdHistoricoActivo()
                        + " no pertenece al lote #" + idHistoricoCustodio + ".");
            }

            if (itemDTO.getCodigosAntiguos() != null) {
                for (CodigoAntiguoDTO cod : itemDTO.getCodigosAntiguos()) {
                    if (!esCodigoAntiguoValidoParaUnicidad(cod)) continue;
                    int tipoCod = cod.getTipoCodigo() != null ? cod.getTipoCodigo() : 1;
                    String valorLimpio = cod.getValorCodigo().trim();
                    String clave = tipoCod + ":" + valorLimpio.toUpperCase();
                    if (!codigosEnEdicion.add(clave)) {
                        throw new IllegalArgumentException(
                                "El código antiguo '" + valorLimpio + "' está duplicado dentro del mismo lote.");
                    }
                    if (codigoAntiguoActivoRepository
                            .existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_IdHistoricoActivoNotAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
                                    tipoCod, valorLimpio, activo.getIdHistoricoActivo(), ESTADO_LOTE_RECHAZADO_UBM)) {
                        throw new IllegalArgumentException(
                                "El código antiguo '" + valorLimpio + "' ya está registrado en otro ítem histórico activo.");
                    }
                }
            }

            if (itemDTO.getDescripcionOriginal() != null && !itemDTO.getDescripcionOriginal().isBlank()) {
                activo.setDescripcionOriginal(itemDTO.getDescripcionOriginal().trim());
            }
            if (itemDTO.getEstadoOriginal() != null) {
                activo.setEstadoOriginal(itemDTO.getEstadoOriginal().trim());
            }
            if (itemDTO.getUbicacionOriginal() != null) {
                activo.setUbicacionOriginal(itemDTO.getUbicacionOriginal().trim());
            }
            if (itemDTO.getObservacionesExcel() != null) {
                activo.setObservacionesExcel(itemDTO.getObservacionesExcel().trim());
            }
            aplicarMapeoCatalogoEnItem(activo, itemDTO.getIdCatalogoCoincidente());
            registroHistoricoActivoRepository.save(activo);

            if (itemDTO.getCodigosAntiguos() != null) {
                List<CodigoAntiguoActivo> existentes = codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(activo.getIdHistoricoActivo());
                codigoAntiguoActivoRepository.deleteAll(existentes);

                for (CodigoAntiguoDTO cod : itemDTO.getCodigosAntiguos()) {
                    if (cod != null && cod.getValorCodigo() != null && !cod.getValorCodigo().isBlank()
                            && !"SIN_CODIGO".equalsIgnoreCase(cod.getValorCodigo().trim())) {
                        CodigoAntiguoActivo n = new CodigoAntiguoActivo();
                        n.setRegistroHistoricoActivo(activo);
                        n.setTipoCodigo(cod.getTipoCodigo() != null ? cod.getTipoCodigo() : 1);
                        n.setValorCodigo(cod.getValorCodigo().trim());
                        codigoAntiguoActivoRepository.save(n);
                    }
                }
            }
        }

        return listarPorLoteCustodioInterno(idHistoricoCustodio);
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO observarLoteDirector(Integer idHistoricoCustodio, Integer usuarioDirector, String motivoObservacion) {
        log.info("Director ID: {} observando y devolviendo lote {} a Secretaría. Motivo: {}", usuarioDirector, idHistoricoCustodio, motivoObservacion);
        RegistroHistoricoCustodio c = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        Usuario dirOperador = exigirDirectorTitularDeLote(usuarioDirector, c, "observar el lote histórico");

        Integer estadoActual = c.getEstadoLote() != null ? c.getEstadoLote() : 1;
        if (estadoActual != 1 && estadoActual != 2) {
            throw new IllegalStateException(
                    "Solo se puede observar un lote en revisión o corrección (estados 1 o 2). Estado actual: " + estadoActual);
        }

        c.setEstadoLote(2); // 2 = Observado / En Corrección por Secretaría
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(c);
        String motivoLimpio = (motivoObservacion != null && !motivoObservacion.isBlank())
                ? motivoObservacion.trim()
                : "Se requieren ajustes en los ítems.";

        try {
            if (c.getUsuarioRegistro() != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(c.getUsuarioRegistro())
                        .rolDestino(5) // Secretaría
                        .tipoNotificacion(1) // Alerta
                        .tituloAlerta("Lote #" + idHistoricoCustodio + " Observado por Dirección")
                        .mensajeAlerta("El Director ha devuelto la planilla histórica de " + c.getCentroEducativo() +
                                " para correcciones. Motivo: " + motivoLimpio)
                        .build());
            }
        } catch (Exception e) {
            log.warn("Aviso al notificar secretaría sobre lote observado: {}", e.getMessage());
        }

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodioInterno(idHistoricoCustodio);
        int count = items != null ? items.size() : 0;

        registrarBitacoraMigracion(
                dirOperador.getIdUsuario(),
                "OBSERVACION_DIRECTOR_MIGRACION",
                idHistoricoCustodio,
                "Lote histórico #" + idHistoricoCustodio + " de '" + c.getCentroEducativo()
                        + "' (SIE " + c.getCodigoSie() + ", " + count
                        + " ítems) observado por el Director y devuelto para corrección. Motivo: " + motivoLimpio);

        return ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(actualizado.getIdHistoricoCustodio())
                .codigoSie(actualizado.getCodigoSie())
                .centroEducativo(actualizado.getCentroEducativo())
                .macrodistrito(actualizado.getMacrodistrito())
                .nombreDirector(actualizado.getNombreDirector())
                .ciDirector(actualizado.getCiDirector())
                .turno(actualizado.getTurno())
                .estadoLote(actualizado.getEstadoLote())
                .totalRecibidos(count)
                .totalInsertados(count)
                .totalActivos(count)
                .totalDescartadosPorAnomalia(0)
                .fechaCargaSistema(actualizado.getFechaCargaSistema())
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public RegistroHistoricoActivoDTO actualizarItemHistorico(Integer idHistoricoActivo, ItemHistoricoCreateDTO dto) {
        return actualizarItemHistorico(idHistoricoActivo, dto, null);
    }

    @Override
    @Transactional
    public RegistroHistoricoActivoDTO actualizarItemHistorico(
            Integer idHistoricoActivo, ItemHistoricoCreateDTO dto, Integer idOperador) {
        log.info("Actualizando ítem histórico ID: {}", idHistoricoActivo);
        if (dto == null) {
            throw new IllegalArgumentException("Los datos del ítem histórico son obligatorios.");
        }
        RegistroHistoricoActivo activo = registroHistoricoActivoRepository.findById(idHistoricoActivo)
                .orElseThrow(() -> new IllegalArgumentException("Ítem histórico no encontrado con ID: " + idHistoricoActivo));

        String sieLote = activo.getRegistroHistoricoCustodio() != null
                ? activo.getRegistroHistoricoCustodio().getCodigoSie()
                : null;
        Usuario operadorItem = exigirAccesoOperativoLote(idOperador, sieLote, "editar el ítem histórico");

        if (activo.getRegistroHistoricoCustodio() != null) {
            Integer estLote = activo.getRegistroHistoricoCustodio().getEstadoLote();
            if (Integer.valueOf(4).equals(estLote)) {
                throw new IllegalStateException("No se puede editar un ítem perteneciente a un lote ya homologado por UBM.");
            }
            if (Integer.valueOf(ESTADO_LOTE_RECHAZADO_UBM).equals(estLote)) {
                throw new IllegalStateException("No se puede editar un ítem perteneciente a un lote rechazado/anulado por UBM.");
            }
            if (Integer.valueOf(3).equals(estLote) && !Integer.valueOf(1).equals(operadorItem.getRol())) {
                throw new SecurityException("Acceso denegado: solo el Administrador UBM puede editar ítems de un lote pendiente de aprobación UBM.");
            }
        }

        if (dto.getCodigosAntiguos() != null && !dto.getCodigosAntiguos().isEmpty()) {
            Set<String> codigosEnItem = new HashSet<>();
            for (CodigoAntiguoDTO c : dto.getCodigosAntiguos()) {
                if (!esCodigoAntiguoValidoParaUnicidad(c)) continue;
                int tipoCod = c.getTipoCodigo() != null ? c.getTipoCodigo() : 1;
                String valorLimpio = c.getValorCodigo().trim();
                String clave = tipoCod + ":" + valorLimpio.toUpperCase();
                if (!codigosEnItem.add(clave)) {
                    throw new IllegalArgumentException(
                            "El código antiguo '" + valorLimpio + "' está repetido en el mismo ítem.");
                }
                if (codigoAntiguoActivoRepository
                        .existsByTipoCodigoAndValorCodigoIgnoreCaseAndRegistroHistoricoActivo_IdHistoricoActivoNotAndRegistroHistoricoActivo_RegistroHistoricoCustodio_EstadoLoteNot(
                                tipoCod, valorLimpio, idHistoricoActivo, ESTADO_LOTE_RECHAZADO_UBM)) {
                    throw new IllegalArgumentException(
                            "El código antiguo '" + valorLimpio + "' ya está registrado en otro ítem histórico activo.");
                }
            }
        }

        if (dto.getDescripcionOriginal() != null && !dto.getDescripcionOriginal().isBlank()) {
            activo.setDescripcionOriginal(dto.getDescripcionOriginal().trim());
        }
        if (dto.getEstadoOriginal() != null) {
            activo.setEstadoOriginal(dto.getEstadoOriginal().trim());
        }
        if (dto.getDotacionOriginal() != null) {
            activo.setDotacionOriginal(dto.getDotacionOriginal().trim());
        }
        if (dto.getUbicacionOriginal() != null) {
            activo.setUbicacionOriginal(dto.getUbicacionOriginal().trim());
        }
        if (dto.getObservacionesExcel() != null) {
            activo.setObservacionesExcel(dto.getObservacionesExcel().trim());
        }
        aplicarMapeoCatalogoEnItem(activo, dto.getIdCatalogoBien());

        if (dto.getCodigosAntiguos() != null && !dto.getCodigosAntiguos().isEmpty()) {
            List<CodigoAntiguoActivo> existentes = codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(idHistoricoActivo);
            codigoAntiguoActivoRepository.deleteAll(existentes);

            for (CodigoAntiguoDTO c : dto.getCodigosAntiguos()) {
                if (c != null && c.getValorCodigo() != null && !c.getValorCodigo().isBlank()
                        && !"SIN_CODIGO".equalsIgnoreCase(c.getValorCodigo().trim())) {
                    CodigoAntiguoActivo n = new CodigoAntiguoActivo();
                    n.setRegistroHistoricoActivo(activo);
                    n.setTipoCodigo(c.getTipoCodigo());
                    n.setValorCodigo(c.getValorCodigo().trim());
                    codigoAntiguoActivoRepository.save(n);
                }
            }
        }

        RegistroHistoricoActivo guardado = registroHistoricoActivoRepository.save(activo);
        return mapToRegistroHistoricoActivoDTO(guardado);
    }

    @Override
    @Transactional
    public ActivoHistoricoDTO homologarItemHistorico(HomologacionItemDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Los datos de homologación son obligatorios.");
        }
        Usuario ubmOperador = exigirUbmActivo(dto.getUsuarioEjecutor(), "homologar ítems históricos al padrón oficial");

        log.info("Homologando ítem histórico ID: {} hacia catálogo ID: {}", dto.getIdHistoricoActivo(), dto.getIdCatalogo());

        RegistroHistoricoActivo historico = registroHistoricoActivoRepository.findById(dto.getIdHistoricoActivo())
                .orElseThrow(() -> new IllegalArgumentException("Registro histórico no encontrado con ID: " + dto.getIdHistoricoActivo()));

        if (activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(dto.getIdHistoricoActivo())) {
            throw new IllegalArgumentException("El activo histórico ya se encuentra vinculado a un activo oficial");
        }

        CatalogoBien cat = catalogoBienRepository.findById(dto.getIdCatalogo())
                .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + dto.getIdCatalogo()));
        if (Boolean.TRUE.equals(cat.getMarcaBaja())) {
            throw new IllegalStateException("El ítem de catálogo seleccionado se encuentra dado de baja y no puede utilizarse para homologación.");
        }

        Ambiente amb = ambienteRepository.findById(dto.getIdAmbiente())
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + dto.getIdAmbiente()));
        if (Boolean.TRUE.equals(amb.getMarcaBaja())) {
            throw new IllegalStateException("El ambiente destino seleccionado se encuentra dado de baja y no puede utilizarse para homologación.");
        }

        if (historico.getRegistroHistoricoCustodio() != null
                && historico.getRegistroHistoricoCustodio().getCodigoSie() != null
                && !historico.getRegistroHistoricoCustodio().getCodigoSie().isBlank()) {
            String sieLote = historico.getRegistroHistoricoCustodio().getCodigoSie().trim();
            Optional<UnidadEducativa> ueOpt = unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(sieLote);
            if (ueOpt.isEmpty()) {
                ueOpt = unidadEducativaRepository.findByCodigoSieAcademicoIgnoreCaseAndMarcaBajaFalse(sieLote);
            }
            if (ueOpt.isPresent()) {
                UnidadEducativa ue = ueOpt.get();
                if (relevoCustodiaRepository != null && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                        ue.getIdUe(), ESTADOS_RELEVO_ABIERTO)) {
                    throw new IllegalStateException("No se puede homologar el ítem #" + dto.getIdHistoricoActivo()
                            + ": la Unidad Educativa '" + ue.getNombreColegio() + "' tiene un proceso de Relevo de Custodia abierto.");
                }
                if (amb.getSieInfraestructura() != null && ue.getSieInfraestructura() != null
                        && !Objects.equals(amb.getSieInfraestructura().getIdSieInfraestructura(),
                        ue.getSieInfraestructura().getIdSieInfraestructura())) {
                    throw new IllegalArgumentException("El ambiente destino no pertenece al edificio escolar de la Unidad Educativa '"
                            + ue.getNombreColegio() + "'.");
                }
                if (Integer.valueOf(1).equals(amb.getTipoUso()) && amb.getUnidadEducativa() != null
                        && !Objects.equals(amb.getUnidadEducativa().getIdUe(), ue.getIdUe())) {
                    throw new IllegalArgumentException("El ambiente destino es de uso exclusivo de otra Unidad Educativa.");
                }
            }
        }

        String codigoPat = null;
        if (dto.getCodigoPatrimonial() != null && !dto.getCodigoPatrimonial().isBlank()
                && !dto.getCodigoPatrimonial().startsWith("PAT-")
                && !dto.getCodigoPatrimonial().startsWith("GAMLP-HIST-")) {
            codigoPat = dto.getCodigoPatrimonial().trim();
            if (activoFijoRepository.existsByCodigoPatrimonial(codigoPat)) {
                throw new IllegalArgumentException(
                        "Ya existe un activo fijo registrado con el código patrimonial: " + codigoPat);
            }
        } else {
            long baseSecuencia = dto.getIdHistoricoActivo() != null ? dto.getIdHistoricoActivo().longValue() : 1L;
            while (codigoPat == null) {
                String candidato = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator
                        .generarCodigo15Digitos(baseSecuencia);
                if (!activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                    codigoPat = candidato;
                }
                baseSecuencia++;
            }
        }

        ActivoFijo nuevoActivo = new ActivoFijo();
        nuevoActivo.setCodigoPatrimonial(codigoPat);
        nuevoActivo.setOrigenAdquisicion(1); // 1 = Inventario Histórico
        nuevoActivo.setEstadoFisico(dto.getEstadoFisico() != null ? dto.getEstadoFisico() : 1);
        nuevoActivo.setEsOperativo(dto.getEstadoFisico() == null || dto.getEstadoFisico() != 4);
        Integer custodioHomologado = dto.getUsuarioCustodio();
        if (custodioHomologado == null && resolutorCustodioService != null) {
            custodioHomologado = resolutorCustodioService.resolverCustodioPorAmbiente(amb, null);
        }
        nuevoActivo.setUsuarioCustodio(custodioHomologado);
        nuevoActivo.setEstadoLegal(1); // 1 = Activo
        nuevoActivo.setAmbiente(amb);
        nuevoActivo.setCatalogoBien(cat);
        nuevoActivo.setUsuarioCreacion(dto.getUsuarioEjecutor());
        nuevoActivo.setFechaCreacion(LocalDateTime.now());
        nuevoActivo.setMarcaBaja(false);

        ActivoFijo activoGuardado = activoFijoRepository.save(nuevoActivo);

        ActivoHistorico vinculo = new ActivoHistorico();
        vinculo.setRegistroHistoricoActivo(historico);
        vinculo.setActivoFijo(activoGuardado);
        vinculo.setFechaVinculacion(LocalDateTime.now());

        ActivoHistorico guardado = activoHistoricoRepository.save(vinculo);

        Integer idLote = historico.getRegistroHistoricoCustodio() != null
                ? historico.getRegistroHistoricoCustodio().getIdHistoricoCustodio()
                : null;
        String centroEducativo = historico.getRegistroHistoricoCustodio() != null
                ? historico.getRegistroHistoricoCustodio().getCentroEducativo()
                : null;
        String codigoSie = historico.getRegistroHistoricoCustodio() != null
                ? historico.getRegistroHistoricoCustodio().getCodigoSie()
                : "N/D";

        crearHistorialInicialMigracion(activoGuardado, idLote, dto.getUsuarioEjecutor(), centroEducativo);

        if (historico.getRegistroHistoricoCustodio() != null) {
            RegistroHistoricoCustodio cust = historico.getRegistroHistoricoCustodio();
            List<RegistroHistoricoActivo> todosDelLote = registroHistoricoActivoRepository.findByRegistroHistoricoCustodio_IdHistoricoCustodio(cust.getIdHistoricoCustodio());
            boolean todosVinculados = todosDelLote.stream().allMatch(a ->
                    activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(a.getIdHistoricoActivo())
                    || java.util.Objects.equals(a.getIdHistoricoActivo(), historico.getIdHistoricoActivo())
            );
            if (todosVinculados) {
                cust.setEstadoLote(4); // 4 = HOMOLOGADO_UBM
                registroHistoricoCustodioRepository.save(cust);
            }
        }

        registrarBitacoraMigracion(
                dto.getUsuarioEjecutor(),
                "HOMOLOGACION_ITEM_MIGRACION",
                idLote != null ? idLote : dto.getIdHistoricoActivo(),
                "Homologación individual del ítem histórico #" + dto.getIdHistoricoActivo()
                        + " ('" + historico.getDescripcionOriginal() + "') de '"
                        + (centroEducativo != null ? centroEducativo : "U.E.")
                        + "' (SIE " + codigoSie + ") hacia activo oficial "
                        + activoGuardado.getCodigoPatrimonial() + ".");

        return ActivoHistoricoDTO.builder()
                .idActivoHistorico(guardado.getIdActivoHistorico())
                .idHistoricoActivo(historico.getIdHistoricoActivo())
                .descripcionOriginal(historico.getDescripcionOriginal())
                .idActivo(activoGuardado.getIdActivo())
                .codigoPatrimonial(activoGuardado.getCodigoPatrimonial())
                .fechaVinculacion(guardado.getFechaVinculacion())
                .build();
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO darVistoBuenoUbmLote(Integer idHistoricoCustodio, Integer usuarioUbm) {
        Usuario ubmOperador = exigirUbmActivo(usuarioUbm, "aprobar y homologar el lote histórico");
        log.info("UBM {} da visto bueno e incorpora lote histórico {}", ubmOperador.getIdUsuario(), idHistoricoCustodio);
        RegistroHistoricoCustodio custodio = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        if (!Integer.valueOf(3).equals(custodio.getEstadoLote())) {
            throw new IllegalStateException("Solo se puede homologar por UBM un lote que cuente con Visto Bueno del Director (estado 3). Estado actual: "
                    + custodio.getEstadoLote());
        }

        if (custodio.getCodigoSie() == null || custodio.getCodigoSie().isBlank()) {
            throw new IllegalArgumentException(
                    "El lote histórico #" + idHistoricoCustodio + " no tiene código SIE asignado para resolver la Unidad Educativa.");
        }

        UnidadEducativa ue = unidadEducativaRepository
                .findByCodigoSieAcademicoAndMarcaBajaFalse(custodio.getCodigoSie().trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró una Unidad Educativa activa con código SIE '" + custodio.getCodigoSie().trim()
                                + "' para homologar el lote #" + idHistoricoCustodio + "."));

        Integer idDirTitular = ue.getUsuarioDirectorTitularActual();
        if (idDirTitular == null) {
            throw new IllegalStateException("No se puede homologar el lote #" + idHistoricoCustodio
                    + ": la Unidad Educativa '" + ue.getNombreColegio()
                    + "' no cuenta con un Director Titular activo asignado.");
        }
        bo.gob.lapaz.geopatedu.seguridad.entity.Usuario directorTitular = usuarioRepository.findById(idDirTitular).orElse(null);
        if (directorTitular == null || Boolean.TRUE.equals(directorTitular.getMarcaBaja())
                || !Integer.valueOf(4).equals(directorTitular.getRol())) {
            throw new IllegalStateException("No se puede homologar el lote #" + idHistoricoCustodio
                    + ": el Director Titular de '" + ue.getNombreColegio() + "' no existe o se encuentra inactivo.");
        }

        if (relevoCustodiaRepository != null && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                ue.getIdUe(), ESTADOS_RELEVO_ABIERTO)) {
            throw new IllegalStateException("No se puede homologar el lote #" + idHistoricoCustodio
                    + ": la Unidad Educativa '" + ue.getNombreColegio()
                    + "' tiene un proceso de Relevo de Custodia abierto.");
        }

        if (ue.getSieInfraestructura() == null || ue.getSieInfraestructura().getIdSieInfraestructura() == null) {
            throw new IllegalStateException("La Unidad Educativa '" + ue.getNombreColegio()
                    + "' no tiene una infraestructura física (SIE) vinculada.");
        }

        List<Ambiente> ambientesEdificio = ambienteRepository
                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(
                        ue.getSieInfraestructura().getIdSieInfraestructura());
        if (ambientesEdificio == null || ambientesEdificio.isEmpty()) {
            throw new IllegalStateException("La infraestructura de la Unidad Educativa '" + ue.getNombreColegio()
                    + "' no cuenta con ambientes activos registrados para asignar los bienes.");
        }

        List<RegistroHistoricoActivo> activos = registroHistoricoActivoRepository
                .findByRegistroHistoricoCustodio_IdHistoricoCustodio(idHistoricoCustodio);
        if (activos == null || activos.isEmpty()) {
            throw new IllegalStateException("No se puede homologar el lote #" + idHistoricoCustodio
                    + " porque no contiene ítems registrados.");
        }

        List<CatalogoBien> catalogoDisponible = catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc();
        Set<String> codigosGeneradosEnLote = new HashSet<>();

        int homologados = 0;
        for (RegistroHistoricoActivo act : activos) {
            if (!activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(act.getIdHistoricoActivo())) {
                Ambiente ambItem = resolverAmbienteParaItem(act, ue, ambientesEdificio);
                Integer custodioItem = idDirTitular;
                if (custodioItem == null && resolutorCustodioService != null) {
                    custodioItem = resolutorCustodioService.resolverCustodioPorAmbiente(ambItem, null);
                }

                CatalogoBien catSeleccionado = resolverCatalogoParaItem(act, catalogoDisponible);
                if (catSeleccionado == null) {
                    List<CodigoAntiguoActivo> codsItem = codigoAntiguoActivoRepository
                            .findByRegistroHistoricoActivo_IdHistoricoActivo(act.getIdHistoricoActivo());
                    String codsTexto = (codsItem != null && !codsItem.isEmpty())
                            ? " [códigos: " + codsItem.stream()
                                    .map(CodigoAntiguoActivo::getValorCodigo)
                                    .filter(Objects::nonNull)
                                    .collect(java.util.stream.Collectors.joining(", ")) + "]"
                            : "";
                    throw new IllegalArgumentException(
                            "No se encontró un bien activo en el catálogo municipal para el ítem histórico #"
                                    + act.getIdHistoricoActivo() + " ('" + act.getDescripcionOriginal() + "'" + codsTexto
                                    + "). Asigne un bien del catálogo municipal antes de dar el Visto Bueno UBM.");
                }

                long baseSecuencia = 1000L + act.getIdHistoricoActivo();
                String codigoPat = null;
                while (codigoPat == null) {
                    String candidato = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator.generarCodigo15Digitos(baseSecuencia);
                    if (!codigosGeneradosEnLote.contains(candidato) && !activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                        codigoPat = candidato;
                        codigosGeneradosEnLote.add(candidato);
                    }
                    baseSecuencia++;
                }

                int estadoFisico = 1;
                if ("REGULAR".equalsIgnoreCase(act.getEstadoOriginal())) {
                    estadoFisico = 2;
                } else if ("MALO".equalsIgnoreCase(act.getEstadoOriginal())) {
                    estadoFisico = 3;
                } else if ("IRREPARABLE".equalsIgnoreCase(act.getEstadoOriginal())) {
                    estadoFisico = 4;
                }

                ActivoFijo nuevo = new ActivoFijo();
                nuevo.setCodigoPatrimonial(codigoPat);
                nuevo.setOrigenAdquisicion(1); // Inventario Histórico
                nuevo.setEstadoFisico(estadoFisico);
                nuevo.setEsOperativo(estadoFisico != 4);
                nuevo.setUsuarioCustodio(custodioItem);
                nuevo.setEstadoLegal(1); // Consolidado
                nuevo.setAmbiente(ambItem);
                nuevo.setCatalogoBien(catSeleccionado);
                nuevo.setUsuarioCreacion(ubmOperador.getIdUsuario());
                nuevo.setFechaCreacion(LocalDateTime.now());
                nuevo.setMarcaBaja(false);

                ActivoFijo activoGuardado = activoFijoRepository.save(nuevo);

                ActivoHistorico vinculo = new ActivoHistorico();
                vinculo.setRegistroHistoricoActivo(act);
                vinculo.setActivoFijo(activoGuardado);
                vinculo.setFechaVinculacion(LocalDateTime.now());
                activoHistoricoRepository.save(vinculo);

                crearHistorialInicialMigracion(activoGuardado, idHistoricoCustodio, ubmOperador.getIdUsuario(), ue.getNombreColegio());
                homologados++;
            }
        }

        custodio.setEstadoLote(4); // 4 = HOMOLOGADO_UBM
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(custodio);

        registrarBitacoraMigracion(
                ubmOperador.getIdUsuario(),
                "HOMOLOGACION_OFICIAL_UBM_LOTE",
                idHistoricoCustodio,
                "Homologación oficial UBM del lote histórico #" + idHistoricoCustodio
                        + " de '" + ue.getNombreColegio() + "' (SIE " + custodio.getCodigoSie()
                        + "): " + homologados + " activos incorporados al padrón.");

        // Notificación al Director Titular de la U.E.
        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(idDirTitular)
                    .rolDestino(4)
                    .tipoNotificacion(4)
                    .tituloAlerta("Lote Histórico Aprobado y Homologado")
                    .mensajeAlerta("El Administrador UBM ha homologado e incorporado oficialmente al inventario activo el lote #"
                            + idHistoricoCustodio + " para la U.E. '" + actualizado.getCentroEducativo() + "'.")
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo notificar al Director sobre la homologación UBM: {}", e.getMessage());
        }

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodioInterno(idHistoricoCustodio);
        int count = items != null ? items.size() : 0;

        return ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(actualizado.getIdHistoricoCustodio())
                .codigoSie(actualizado.getCodigoSie())
                .centroEducativo(actualizado.getCentroEducativo())
                .macrodistrito(actualizado.getMacrodistrito())
                .nombreDirector(actualizado.getNombreDirector())
                .ciDirector(actualizado.getCiDirector())
                .turno(actualizado.getTurno())
                .estadoLote(actualizado.getEstadoLote())
                .totalRecibidos(count)
                .totalInsertados(count)
                .totalActivos(count)
                .totalDescartadosPorAnomalia(0)
                .fechaCargaSistema(actualizado.getFechaCargaSistema())
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO observarLoteUbm(Integer idHistoricoCustodio, Integer usuarioUbm, String motivoObservacion) {
        Usuario ubmOperador = exigirUbmActivo(usuarioUbm, "observar y devolver el lote histórico");
        if (motivoObservacion == null || motivoObservacion.isBlank()) {
            throw new IllegalArgumentException("El motivo de observación UBM es obligatorio.");
        }
        RegistroHistoricoCustodio custodio = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        if (!Integer.valueOf(3).equals(custodio.getEstadoLote())) {
            throw new IllegalStateException(
                    "Solo se puede observar por UBM un lote en estado pendiente de aprobación UBM (estado 3). Estado actual: "
                            + custodio.getEstadoLote());
        }

        String motivoLimpio = motivoObservacion.trim();
        custodio.setEstadoLote(2); // 2 = Observado / En corrección
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(custodio);

        registrarBitacoraMigracion(
                ubmOperador.getIdUsuario(),
                "OBSERVACION_UBM_LOTE_MIGRACION",
                idHistoricoCustodio,
                "Lote histórico #" + idHistoricoCustodio + " de '" + custodio.getCentroEducativo()
                        + "' (SIE " + custodio.getCodigoSie() + ") observado por UBM y devuelto para corrección. Motivo: " + motivoLimpio);

        try {
            Integer idDirector = resolverIdDirectorParaNotificacion(custodio);
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(idDirector)
                    .rolDestino(idDirector == null ? 4 : null)
                    .tipoNotificacion(1)
                    .tituloAlerta("Lote #" + idHistoricoCustodio + " Observado por UBM")
                    .mensajeAlerta("La UBM devolvió el lote histórico de '" + custodio.getCentroEducativo()
                            + "' para correcciones. Motivo: " + motivoLimpio)
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo notificar al Director sobre la observación UBM del lote {}: {}", idHistoricoCustodio, e.getMessage());
        }

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodioInterno(idHistoricoCustodio);
        int count = items != null ? items.size() : 0;

        return ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(actualizado.getIdHistoricoCustodio())
                .codigoSie(actualizado.getCodigoSie())
                .centroEducativo(actualizado.getCentroEducativo())
                .macrodistrito(actualizado.getMacrodistrito())
                .nombreDirector(actualizado.getNombreDirector())
                .ciDirector(actualizado.getCiDirector())
                .turno(actualizado.getTurno())
                .estadoLote(actualizado.getEstadoLote())
                .totalRecibidos(count)
                .totalInsertados(count)
                .totalActivos(count)
                .totalDescartadosPorAnomalia(0)
                .fechaCargaSistema(actualizado.getFechaCargaSistema())
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO rechazarLoteUbm(Integer idHistoricoCustodio, Integer usuarioUbm, String motivoRechazo) {
        Usuario ubmOperador = exigirUbmActivo(usuarioUbm, "rechazar y anular el lote histórico");
        if (motivoRechazo == null || motivoRechazo.isBlank()) {
            throw new IllegalArgumentException("El motivo de rechazo/anulación del lote es obligatorio.");
        }
        RegistroHistoricoCustodio custodio = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        Integer estadoActual = custodio.getEstadoLote() != null ? custodio.getEstadoLote() : 1;
        if (estadoActual == 4) {
            throw new IllegalStateException("No se puede rechazar/anular un lote ya homologado en el padrón oficial.");
        }
        if (estadoActual == ESTADO_LOTE_RECHAZADO_UBM) {
            throw new IllegalStateException("El lote histórico #" + idHistoricoCustodio + " ya se encuentra rechazado/anulado.");
        }

        String motivoLimpio = motivoRechazo.trim();
        custodio.setEstadoLote(ESTADO_LOTE_RECHAZADO_UBM); // 5 = RECHAZADO / ANULADO (libera códigos antiguos)
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(custodio);

        registrarBitacoraMigracion(
                ubmOperador.getIdUsuario(),
                "RECHAZO_UBM_LOTE_MIGRACION",
                idHistoricoCustodio,
                "Lote histórico #" + idHistoricoCustodio + " de '" + custodio.getCentroEducativo()
                        + "' (SIE " + custodio.getCodigoSie()
                        + ") rechazado/anulado por UBM; códigos antiguos liberados. Motivo: " + motivoLimpio);

        try {
            Integer idDirector = resolverIdDirectorParaNotificacion(custodio);
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(idDirector)
                    .rolDestino(idDirector == null ? 4 : null)
                    .tipoNotificacion(1)
                    .tituloAlerta("Lote #" + idHistoricoCustodio + " Rechazado y Anulado por UBM")
                    .mensajeAlerta("La UBM rechazó/anuló el lote histórico de '" + custodio.getCentroEducativo()
                            + "' y liberó sus códigos antiguos para una nueva carga corregida. Motivo: " + motivoLimpio)
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo notificar al Director sobre el rechazo UBM del lote {}: {}", idHistoricoCustodio, e.getMessage());
        }

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodioInterno(idHistoricoCustodio);
        int count = items != null ? items.size() : 0;

        return ResumenCargaHistoricaDTO.builder()
                .idHistoricoCustodio(actualizado.getIdHistoricoCustodio())
                .codigoSie(actualizado.getCodigoSie())
                .centroEducativo(actualizado.getCentroEducativo())
                .macrodistrito(actualizado.getMacrodistrito())
                .nombreDirector(actualizado.getNombreDirector())
                .ciDirector(actualizado.getCiDirector())
                .turno(actualizado.getTurno())
                .estadoLote(actualizado.getEstadoLote())
                .totalRecibidos(count)
                .totalInsertados(count)
                .totalActivos(count)
                .totalDescartadosPorAnomalia(0)
                .fechaCargaSistema(actualizado.getFechaCargaSistema())
                .items(items)
                .build();
    }

    @Override
    @Transactional
    public ActivoHistoricoDTO vincularConActivoOficial(VinculacionHistoricaCreateDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Los datos de vinculación histórica son obligatorios.");
        }
        Usuario ubmOperador = exigirUbmActivo(dto.getUsuarioEjecutor(), "vincular activos históricos con el padrón oficial");

        log.info("Vinculando activo histórico ID: {} con activo oficial ID: {} por usuario: {}",
                dto.getIdHistoricoActivo(), dto.getIdActivo(), ubmOperador.getIdUsuario());

        RegistroHistoricoActivo historico = registroHistoricoActivoRepository.findById(dto.getIdHistoricoActivo())
                .orElseThrow(() -> new IllegalArgumentException("Registro histórico no encontrado con ID: " + dto.getIdHistoricoActivo()));

        ActivoFijo activoOficial = activoFijoRepository.findById(dto.getIdActivo())
                .orElseThrow(() -> new IllegalArgumentException("Activo fijo oficial no encontrado con ID: " + dto.getIdActivo()));

        if (activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(dto.getIdHistoricoActivo())) {
            log.warn("El activo histórico ID: {} ya fue vinculado previamente", dto.getIdHistoricoActivo());
            throw new IllegalArgumentException("El activo histórico ya se encuentra vinculado a un activo oficial");
        }

        ActivoHistorico vinculo = new ActivoHistorico();
        vinculo.setRegistroHistoricoActivo(historico);
        vinculo.setActivoFijo(activoOficial);
        vinculo.setFechaVinculacion(LocalDateTime.now());

        ActivoHistorico guardado = activoHistoricoRepository.save(vinculo);

        Integer idLote = historico.getRegistroHistoricoCustodio() != null
                ? historico.getRegistroHistoricoCustodio().getIdHistoricoCustodio()
                : null;
        String colegio = historico.getRegistroHistoricoCustodio() != null
                ? historico.getRegistroHistoricoCustodio().getCentroEducativo()
                : "U.E.";
        String sie = historico.getRegistroHistoricoCustodio() != null
                ? historico.getRegistroHistoricoCustodio().getCodigoSie()
                : "N/D";

        registrarBitacoraMigracion(
                dto.getUsuarioEjecutor(),
                "VINCULACION_HISTORICA_MIGRACION",
                idLote != null ? idLote : dto.getIdHistoricoActivo(),
                "Vinculación manual del ítem histórico #" + dto.getIdHistoricoActivo()
                        + " ('" + historico.getDescripcionOriginal() + "') de '" + colegio
                        + "' (SIE " + sie + ") con activo oficial " + activoOficial.getCodigoPatrimonial() + ".");

        log.info("Vinculación creada exitosamente con ID: {}", guardado.getIdActivoHistorico());

        return ActivoHistoricoDTO.builder()
                .idActivoHistorico(guardado.getIdActivoHistorico())
                .idHistoricoActivo(historico.getIdHistoricoActivo())
                .descripcionOriginal(historico.getDescripcionOriginal())
                .idActivo(activoOficial.getIdActivo())
                .codigoPatrimonial(activoOficial.getCodigoPatrimonial())
                .fechaVinculacion(guardado.getFechaVinculacion())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroHistoricoActivoDTO> buscarPorCodigoAntiguo(String valorCodigo) {
        return buscarPorCodigoAntiguo(valorCodigo, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroHistoricoActivoDTO> buscarPorCodigoAntiguo(String valorCodigo, Integer idOperador) {
        if (valorCodigo == null || valorCodigo.isBlank()) {
            throw new IllegalArgumentException("El valor del código antiguo a buscar es obligatorio.");
        }
        Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, idOperador);
        String filtroSie = null;
        if (idEfectivo != null || OperadorAutenticadoResolver.obtenerRequestActual() != null) {
            Usuario u = obtenerUsuarioActivo(idEfectivo, "Debe autenticarse para buscar códigos históricos.");
            if (Integer.valueOf(1).equals(u.getRol())) {
                // Global UBM
            } else if (Integer.valueOf(4).equals(u.getRol()) || Integer.valueOf(5).equals(u.getRol())) {
                Integer idUeUsuario = u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null;
                if (Integer.valueOf(4).equals(u.getRol()) && esDirectorSalienteEnUe(u.getIdUsuario(), idUeUsuario)) {
                    throw new SecurityException("Acceso denegado: un Director Saliente con relevo abierto no puede consultar códigos históricos.");
                }
                filtroSie = obtenerCodigoSieUsuario(u);
                if (filtroSie == null || filtroSie.isBlank()) {
                    return List.of();
                }
            } else {
                throw new SecurityException("Acceso denegado: su rol no está autorizado para buscar códigos históricos.");
            }
        }

        log.info("Buscando activos históricos por código antiguo que contenga: '{}'", valorCodigo);

        List<CodigoAntiguoActivo> codigos = codigoAntiguoActivoRepository
                .findByValorCodigoContainingIgnoreCase(valorCodigo.trim());

        final String siePermitido = filtroSie;
        Map<Integer, RegistroHistoricoActivo> activosUnicos = new LinkedHashMap<>();
        for (CodigoAntiguoActivo c : codigos) {
            RegistroHistoricoActivo act = c.getRegistroHistoricoActivo();
            if (act != null) {
                if (siePermitido != null) {
                    String sieAct = act.getRegistroHistoricoCustodio() != null ? act.getRegistroHistoricoCustodio().getCodigoSie() : null;
                    if (sieAct == null || !sieAct.trim().equalsIgnoreCase(siePermitido)) {
                        continue;
                    }
                }
                activosUnicos.putIfAbsent(act.getIdHistoricoActivo(), act);
            }
        }

        return activosUnicos.values().stream()
                .map(this::mapToRegistroHistoricoActivoDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroHistoricoActivoDTO> listarPorLoteCustodio(Integer idHistoricoCustodio) {
        return listarPorLoteCustodio(idHistoricoCustodio, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistroHistoricoActivoDTO> listarPorLoteCustodio(Integer idHistoricoCustodio, Integer idOperador) {
        Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, idOperador);
        if (idEfectivo != null || OperadorAutenticadoResolver.obtenerRequestActual() != null) {
            RegistroHistoricoCustodio lote = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                    .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));
            exigirAccesoOperativoLote(idEfectivo, lote.getCodigoSie(), "consultar los ítems del lote histórico");
        }
        return listarPorLoteCustodioInterno(idHistoricoCustodio);
    }

    private List<RegistroHistoricoActivoDTO> listarPorLoteCustodioInterno(Integer idHistoricoCustodio) {
        log.info("Listando activos históricos para lote de custodia ID: {}", idHistoricoCustodio);
        List<RegistroHistoricoActivo> activos = registroHistoricoActivoRepository
                .findByRegistroHistoricoCustodio_IdHistoricoCustodio(idHistoricoCustodio);

        // Pre-calcular frecuencias de códigos en el lote para detección de duplicados
        Map<String, Integer> frecuencias = new HashMap<>();
        for (RegistroHistoricoActivo act : activos) {
            List<CodigoAntiguoActivo> cods = codigoAntiguoActivoRepository
                    .findByRegistroHistoricoActivo_IdHistoricoActivo(act.getIdHistoricoActivo());
            for (CodigoAntiguoActivo c : cods) {
                if (c.getValorCodigo() != null && !c.getValorCodigo().isBlank()) {
                    String clave = c.getValorCodigo().trim().toUpperCase();
                    frecuencias.put(clave, frecuencias.getOrDefault(clave, 0) + 1);
                }
            }
        }

        List<CatalogoBien> catalogoDisponible = catalogoBienRepository != null
                ? catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()
                : List.of();

        return activos.stream()
                .map(act -> {
                    RegistroHistoricoActivoDTO dto = mapToRegistroHistoricoActivoDTO(act, catalogoDisponible);
                    boolean duplicado = false;
                    if (dto.getCodigosAntiguos() != null) {
                        for (CodigoAntiguoDTO cod : dto.getCodigosAntiguos()) {
                            if (cod.getValorCodigo() != null && !cod.getValorCodigo().isBlank()) {
                                String clave = cod.getValorCodigo().trim().toUpperCase();
                                if (frecuencias.getOrDefault(clave, 0) > 1) {
                                    duplicado = true;
                                    break;
                                }
                                long activosEnOtrosLotesVigentes = codigoAntiguoActivoRepository
                                        .findByValorCodigoContainingIgnoreCase(cod.getValorCodigo().trim())
                                        .stream()
                                        .filter(c -> c.getValorCodigo() != null
                                                && c.getValorCodigo().trim().equalsIgnoreCase(cod.getValorCodigo().trim()))
                                        .filter(c -> c.getRegistroHistoricoActivo() == null
                                                || c.getRegistroHistoricoActivo().getRegistroHistoricoCustodio() == null
                                                || !Integer.valueOf(ESTADO_LOTE_RECHAZADO_UBM).equals(
                                                        c.getRegistroHistoricoActivo().getRegistroHistoricoCustodio().getEstadoLote()))
                                        .count();
                                if (activosEnOtrosLotesVigentes > 1) {
                                    duplicado = true;
                                    break;
                                }
                            }
                        }
                    }
                    dto.setEsPosibleDuplicado(duplicado);
                    return dto;
                })
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenCargaHistoricaDTO> listarLotesPorCodigoSie(String codigoSie) {
        return listarLotesPorCodigoSie(codigoSie, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenCargaHistoricaDTO> listarLotesPorCodigoSie(String codigoSie, Integer idOperador) {
        if (codigoSie == null || codigoSie.isBlank()) {
            throw new IllegalArgumentException("El código SIE es obligatorio.");
        }
        Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, idOperador);
        if (idEfectivo != null || OperadorAutenticadoResolver.obtenerRequestActual() != null) {
            exigirAccesoOperativoLote(idEfectivo, codigoSie.trim(), "consultar los lotes históricos de la Unidad Educativa");
        }
        log.info("Listando lotes históricos para código SIE: {}", codigoSie);
        return registroHistoricoCustodioRepository
                .findByCodigoSieOrderByFechaCargaSistemaDesc(codigoSie.trim())
                .stream()
                .map(c -> {
                    List<RegistroHistoricoActivo> activos = registroHistoricoActivoRepository
                            .findByRegistroHistoricoCustodio_IdHistoricoCustodio(c.getIdHistoricoCustodio());
                    int totalInsertados = activos != null ? activos.size() : 0;
                    return ResumenCargaHistoricaDTO.builder()
                            .idHistoricoCustodio(c.getIdHistoricoCustodio())
                            .codigoSie(c.getCodigoSie())
                            .centroEducativo(c.getCentroEducativo())
                            .totalRecibidos(totalInsertados)
                            .totalInsertados(totalInsertados)
                            .totalDescartadosPorAnomalia(0)
                            .fechaCargaSistema(c.getFechaCargaSistema())
                            .build();
                })
                .toList();
    }

    private RegistroHistoricoActivoDTO mapToRegistroHistoricoActivoDTO(RegistroHistoricoActivo act) {
        List<CatalogoBien> catalogoDisponible = catalogoBienRepository != null
                ? catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc()
                : List.of();
        return mapToRegistroHistoricoActivoDTO(act, catalogoDisponible);
    }

    private RegistroHistoricoActivoDTO mapToRegistroHistoricoActivoDTO(
            RegistroHistoricoActivo act, List<CatalogoBien> catalogoDisponible) {
        RegistroHistoricoCustodio custodio = act.getRegistroHistoricoCustodio();

        List<CodigoAntiguoDTO> codigosDTO = codigoAntiguoActivoRepository
                .findByRegistroHistoricoActivo_IdHistoricoActivo(act.getIdHistoricoActivo())
                .stream()
                .map(c -> CodigoAntiguoDTO.builder()
                        .idCodigoAntiguo(c.getIdCodigoAntiguo())
                        .tipoCodigo(c.getTipoCodigo())
                        .valorCodigo(c.getValorCodigo())
                        .build())
                .toList();

        Optional<ActivoHistorico> vinculoOpt = activoHistoricoRepository
                .findByRegistroHistoricoActivo_IdHistoricoActivo(act.getIdHistoricoActivo());

        Integer idActivoOficial = null;
        String codigoPatrimonialOficial = null;

        if (vinculoOpt.isPresent() && vinculoOpt.get().getActivoFijo() != null) {
            idActivoOficial = vinculoOpt.get().getActivoFijo().getIdActivo();
            codigoPatrimonialOficial = vinculoOpt.get().getActivoFijo().getCodigoPatrimonial();
        }

        CatalogoBien catMatch = resolverCatalogoParaItem(act, catalogoDisponible);

        return RegistroHistoricoActivoDTO.builder()
                .idHistoricoActivo(act.getIdHistoricoActivo())
                .idHistoricoCustodio(custodio != null ? custodio.getIdHistoricoCustodio() : null)
                .codigoSie(custodio != null ? custodio.getCodigoSie() : null)
                .centroEducativo(custodio != null ? custodio.getCentroEducativo() : null)
                .nombreDirector(custodio != null ? custodio.getNombreDirector() : null)
                .descripcionOriginal(act.getDescripcionOriginal())
                .estadoOriginal(act.getEstadoOriginal())
                .dotacionOriginal(act.getDotacionOriginal())
                .ubicacionOriginal(act.getUbicacionOriginal())
                .observacionesExcel(act.getObservacionesExcel())
                .codigosAntiguos(codigosDTO)
                .idActivoOficialVinculado(idActivoOficial)
                .codigoPatrimonialOficial(codigoPatrimonialOficial)
                .idCatalogoCoincidente(catMatch != null ? catMatch.getIdCatalogo() : null)
                .nombreCatalogoCoincidente(catMatch != null ? catMatch.getNombreBien() : null)
                .codigoClasificadorCoincidente(catMatch != null ? catMatch.getCodigoClasificador() : null)
                .sinCatalogoMatch(catMatch == null)
                .build();
    }
}

