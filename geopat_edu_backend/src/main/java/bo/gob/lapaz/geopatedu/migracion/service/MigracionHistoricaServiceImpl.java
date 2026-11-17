package bo.gob.lapaz.geopatedu.migracion.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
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
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MigracionHistoricaServiceImpl implements MigracionHistoricaService {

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

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO procesarLoteHistorico(LoteHistoricoCreateDTO dto) {
        log.info("Procesando lote de inventario histórico para SIE: {}, centro educativo: '{}'",
                dto.getCodigoSie(), dto.getCentroEducativo());

        RegistroHistoricoCustodio custodio = new RegistroHistoricoCustodio();
        custodio.setUsuarioRegistro(dto.getUsuarioRegistro());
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

        int totalRecibidos = dto.getActivos() != null ? dto.getActivos().size() : 0;
        int totalInsertados = 0;
        int totalDescartadosPorAnomalia = 0;

        Set<String> codigosEnLote = new HashSet<>();

        if (dto.getActivos() != null) {
            for (ItemHistoricoCreateDTO item : dto.getActivos()) {
                // Validación 1: Ítem nulo
                if (item == null) {
                    totalDescartadosPorAnomalia++;
                    log.warn("Ítem nulo descartado en lote SIE: {}", dto.getCodigoSie());
                    continue;
                }

                // Validación 2: Descripción vacía o en blanco
                if (item.getDescripcionOriginal() == null || item.getDescripcionOriginal().isBlank()) {
                    totalDescartadosPorAnomalia++;
                    log.warn("Ítem con descripción vacía descartado en lote SIE: {}", dto.getCodigoSie());
                    continue;
                }

                // Validación 3: Códigos antiguos duplicados en BD o dentro del mismo lote
                boolean descartarPorCodigoDuplicado = false;
                List<String> codigosValidados = new ArrayList<>();

                if (item.getCodigosAntiguos() != null) {
                    for (CodigoAntiguoDTO cod : item.getCodigosAntiguos()) {
                        if (cod == null || cod.getValorCodigo() == null || cod.getValorCodigo().isBlank()) {
                            continue;
                        }
                        String clave = (cod.getTipoCodigo() != null ? cod.getTipoCodigo() : 0)
                                + ":" + cod.getValorCodigo().trim().toUpperCase();

                        // Verificar si está repetido dentro del mismo lote
                        if (codigosEnLote.contains(clave)) {
                            descartarPorCodigoDuplicado = true;
                            log.warn("Ítem '{}' descartado: código '{}' duplicado en el mismo lote",
                                    item.getDescripcionOriginal(), cod.getValorCodigo());
                            break;
                        }

                        // Verificar si ya existe en la base de datos
                        if (codigoAntiguoActivoRepository.existsByTipoCodigoAndValorCodigoIgnoreCase(
                                cod.getTipoCodigo(), cod.getValorCodigo().trim())) {
                            descartarPorCodigoDuplicado = true;
                            log.warn("Ítem '{}' descartado: código '{}' ya registrado en base de datos",
                                    item.getDescripcionOriginal(), cod.getValorCodigo());
                            break;
                        }

                        codigosValidados.add(clave);
                    }
                }

                if (descartarPorCodigoDuplicado) {
                    totalDescartadosPorAnomalia++;
                    continue;
                }

                // Registrar códigos válidos en el conjunto del lote
                codigosEnLote.addAll(codigosValidados);

                // Guardar RegistroHistoricoActivo
                RegistroHistoricoActivo activo = new RegistroHistoricoActivo();
                activo.setRegistroHistoricoCustodio(custodioGuardado);
                activo.setDescripcionOriginal(item.getDescripcionOriginal().trim());
                activo.setEstadoOriginal(item.getEstadoOriginal() != null ? item.getEstadoOriginal().trim() : "");
                activo.setDotacionOriginal(item.getDotacionOriginal() != null ? item.getDotacionOriginal().trim() : "");
                activo.setUbicacionOriginal(item.getUbicacionOriginal() != null ? item.getUbicacionOriginal().trim() : "");
                activo.setObservacionesExcel(item.getObservacionesExcel());

                RegistroHistoricoActivo activoGuardado = registroHistoricoActivoRepository.save(activo);

                // Guardar Códigos Antiguos asociados
                if (item.getCodigosAntiguos() != null) {
                    for (CodigoAntiguoDTO codDTO : item.getCodigosAntiguos()) {
                        if (codDTO != null && codDTO.getValorCodigo() != null && !codDTO.getValorCodigo().isBlank()) {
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
        }

        // Registrar auditoría de la carga masiva
        String uuidRespaldo = UUID.randomUUID().toString();
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioRegistro())
                .accionRealizada("CARGA_MASIVA_HISTORICA_SIE_" + dto.getCodigoSie().trim())
                .codigoUuidRespaldo(uuidRespaldo)
                .build());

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

        List<RegistroHistoricoActivoDTO> itemsGuardados = listarPorLoteCustodio(custodioGuardado.getIdHistoricoCustodio());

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
        log.info("Listando todos los lotes de inventario histórico");
        return registroHistoricoCustodioRepository.findAllByOrderByFechaCargaSistemaDesc()
                .stream()
                .map(c -> {
                    List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodio(c.getIdHistoricoCustodio());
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

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodio(idHistoricoCustodio);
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
    public List<RegistroHistoricoActivoDTO> actualizarItemsLote(Integer idHistoricoCustodio, List<RegistroHistoricoActivoDTO> items) {
        log.info("Actualizando {} ítems para lote histórico ID: {}", items != null ? items.size() : 0, idHistoricoCustodio);
        if (items == null || items.isEmpty()) {
            return listarPorLoteCustodio(idHistoricoCustodio);
        }

        for (RegistroHistoricoActivoDTO itemDTO : items) {
            if (itemDTO.getIdHistoricoActivo() == null) continue;
            registroHistoricoActivoRepository.findById(itemDTO.getIdHistoricoActivo()).ifPresent(activo -> {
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
                registroHistoricoActivoRepository.save(activo);

                if (itemDTO.getCodigosAntiguos() != null) {
                    List<CodigoAntiguoActivo> existentes = codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(activo.getIdHistoricoActivo());
                    codigoAntiguoActivoRepository.deleteAll(existentes);

                    for (CodigoAntiguoDTO cod : itemDTO.getCodigosAntiguos()) {
                        if (cod != null && cod.getValorCodigo() != null && !cod.getValorCodigo().isBlank()) {
                            CodigoAntiguoActivo n = new CodigoAntiguoActivo();
                            n.setRegistroHistoricoActivo(activo);
                            n.setTipoCodigo(cod.getTipoCodigo() != null ? cod.getTipoCodigo() : 1);
                            n.setValorCodigo(cod.getValorCodigo().trim());
                            codigoAntiguoActivoRepository.save(n);
                        }
                    }
                }
            });
        }

        return listarPorLoteCustodio(idHistoricoCustodio);
    }

    @Override
    @Transactional
    public ResumenCargaHistoricaDTO observarLoteDirector(Integer idHistoricoCustodio, Integer usuarioDirector, String motivoObservacion) {
        log.info("Director ID: {} observando y devolviendo lote {} a Secretaría. Motivo: {}", usuarioDirector, idHistoricoCustodio, motivoObservacion);
        RegistroHistoricoCustodio c = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        c.setEstadoLote(1); // 1 = En Staging / Corrección por Secretaría
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(c);

        try {
            if (c.getUsuarioRegistro() != null) {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(c.getUsuarioRegistro())
                        .rolDestino(5) // Secretaría
                        .tipoNotificacion(1) // Alerta
                        .tituloAlerta("Lote #" + idHistoricoCustodio + " Observado por Dirección")
                        .mensajeAlerta("El Director ha devuelto la planilla histórica de " + c.getCentroEducativo() +
                                " para correcciones. Motivo: " +
                                (motivoObservacion != null && !motivoObservacion.isBlank() ? motivoObservacion : "Se requieren ajustes en los ítems."))
                        .build());
            }
        } catch (Exception e) {
            log.warn("Aviso al notificar secretaría sobre lote observado: {}", e.getMessage());
        }

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodio(idHistoricoCustodio);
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
    public RegistroHistoricoActivoDTO actualizarItemHistorico(Integer idHistoricoActivo, ItemHistoricoCreateDTO dto) {
        log.info("Actualizando ítem histórico ID: {}", idHistoricoActivo);
        RegistroHistoricoActivo activo = registroHistoricoActivoRepository.findById(idHistoricoActivo)
                .orElseThrow(() -> new IllegalArgumentException("Ítem histórico no encontrado con ID: " + idHistoricoActivo));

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

        if (dto.getCodigosAntiguos() != null && !dto.getCodigosAntiguos().isEmpty()) {
            List<CodigoAntiguoActivo> existentes = codigoAntiguoActivoRepository.findByRegistroHistoricoActivo_IdHistoricoActivo(idHistoricoActivo);
            codigoAntiguoActivoRepository.deleteAll(existentes);

            for (CodigoAntiguoDTO c : dto.getCodigosAntiguos()) {
                if (c != null && c.getValorCodigo() != null && !c.getValorCodigo().isBlank()) {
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
        log.info("Homologando ítem histórico ID: {} hacia catálogo ID: {}", dto.getIdHistoricoActivo(), dto.getIdCatalogo());

        RegistroHistoricoActivo historico = registroHistoricoActivoRepository.findById(dto.getIdHistoricoActivo())
                .orElseThrow(() -> new IllegalArgumentException("Registro histórico no encontrado con ID: " + dto.getIdHistoricoActivo()));

        if (activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(dto.getIdHistoricoActivo())) {
            throw new IllegalArgumentException("El activo histórico ya se encuentra vinculado a un activo oficial");
        }

        CatalogoBien cat = catalogoBienRepository.findById(dto.getIdCatalogo())
                .orElseThrow(() -> new IllegalArgumentException("Ítem de catálogo no encontrado con ID: " + dto.getIdCatalogo()));

        Ambiente amb = ambienteRepository.findById(dto.getIdAmbiente())
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + dto.getIdAmbiente()));

        String codigoPat;
        if (dto.getCodigoPatrimonial() != null && !dto.getCodigoPatrimonial().isBlank()
                && !dto.getCodigoPatrimonial().startsWith("PAT-")
                && !dto.getCodigoPatrimonial().startsWith("GAMLP-HIST-")) {
            codigoPat = dto.getCodigoPatrimonial().trim();
        } else {
            codigoPat = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator.generarCodigo15Digitos(dto.getIdHistoricoActivo());
        }

        ActivoFijo nuevoActivo = new ActivoFijo();
        nuevoActivo.setCodigoPatrimonial(codigoPat);
        nuevoActivo.setOrigenAdquisicion(1); // 1 = Inventario Histórico
        nuevoActivo.setEstadoFisico(dto.getEstadoFisico() != null ? dto.getEstadoFisico() : 701);
        nuevoActivo.setEsOperativo(dto.getEstadoFisico() == null || dto.getEstadoFisico() != 4);
        Integer custodioHomologado = resolutorCustodioService != null
                ? resolutorCustodioService.resolverCustodioPorAmbiente(amb, dto.getUsuarioCustodio())
                : dto.getUsuarioCustodio();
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

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioEjecutor())
                .accionRealizada("HOMOLOGACION_HISTORICA_" + dto.getIdHistoricoActivo() + "_HACIA_ACTIVO_" + activoGuardado.getIdActivo())
                .codigoUuidRespaldo(UUID.randomUUID().toString())
                .build());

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
        log.info("UBM {} da visto bueno e incorpora lote histórico {}", usuarioUbm, idHistoricoCustodio);
        RegistroHistoricoCustodio custodio = registroHistoricoCustodioRepository.findById(idHistoricoCustodio)
                .orElseThrow(() -> new IllegalArgumentException("Lote histórico no encontrado con ID: " + idHistoricoCustodio));

        List<RegistroHistoricoActivo> activos = registroHistoricoActivoRepository
                .findByRegistroHistoricoCustodio_IdHistoricoCustodio(idHistoricoCustodio);

        List<CatalogoBien> catalogoDisponible = catalogoBienRepository.findByMarcaBajaFalseOrderByNombreBienAsc();
        CatalogoBien catDefault = !catalogoDisponible.isEmpty() ? catalogoDisponible.get(0) : null;

        List<Ambiente> ambientesDisponibles = ambienteRepository.findAll();
        Ambiente ambDefault = !ambientesDisponibles.isEmpty() ? ambientesDisponibles.get(0) : null;

        Integer idDirFallback = null;
        if (custodio.getCiDirector() != null && !custodio.getCiDirector().isBlank()) {
            idDirFallback = usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(custodio.getCiDirector().trim())
                    .map(bo.gob.lapaz.geopatedu.seguridad.entity.Usuario::getIdUsuario)
                    .orElse(null);
        }
        if (idDirFallback == null && custodio.getUsuarioRegistro() != null) {
            var uReg = usuarioRepository.findById(custodio.getUsuarioRegistro()).orElse(null);
            if (uReg != null && uReg.getRol() != null && uReg.getRol() == 4) {
                idDirFallback = uReg.getIdUsuario();
            }
        }
        if (idDirFallback == null) {
            idDirFallback = 4;
        }
        Integer custodioLote = resolutorCustodioService != null
                ? resolutorCustodioService.resolverCustodioPorAmbiente(ambDefault, idDirFallback)
                : idDirFallback;

        int anio = LocalDateTime.now().getYear();

        for (RegistroHistoricoActivo act : activos) {
            if (!activoHistoricoRepository.existsByRegistroHistoricoActivo_IdHistoricoActivo(act.getIdHistoricoActivo())) {
                CatalogoBien catSeleccionado = catDefault;
                String descLower = act.getDescripcionOriginal() != null ? act.getDescripcionOriginal().toLowerCase() : "";
                for (CatalogoBien c : catalogoDisponible) {
                    if (descLower.contains(c.getNombreBien().toLowerCase())
                            || (c.getCodigoClasificador() != null && descLower.contains(c.getCodigoClasificador().toLowerCase()))) {
                        catSeleccionado = c;
                        break;
                    }
                }

                long baseSecuencia = 1000L + act.getIdHistoricoActivo();
                String codigoPat = null;
                while (codigoPat == null) {
                    String candidato = bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator.generarCodigo15Digitos(baseSecuencia);
                    if (!activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                        codigoPat = candidato;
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
                nuevo.setUsuarioCustodio(custodioLote);
                nuevo.setEstadoLegal(1); // Consolidado
                nuevo.setAmbiente(ambDefault);
                nuevo.setCatalogoBien(catSeleccionado);
                nuevo.setUsuarioCreacion(usuarioUbm);
                nuevo.setFechaCreacion(LocalDateTime.now());
                nuevo.setMarcaBaja(false);

                ActivoFijo activoGuardado = activoFijoRepository.save(nuevo);

                ActivoHistorico vinculo = new ActivoHistorico();
                vinculo.setRegistroHistoricoActivo(act);
                vinculo.setActivoFijo(activoGuardado);
                vinculo.setFechaVinculacion(LocalDateTime.now());
                activoHistoricoRepository.save(vinculo);
            }
        }

        custodio.setEstadoLote(4); // 4 = HOMOLOGADO_UBM
        RegistroHistoricoCustodio actualizado = registroHistoricoCustodioRepository.save(custodio);

        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(usuarioUbm)
                .accionRealizada("HOMOLOGACION_OFICIAL_UBM_LOTE_" + idHistoricoCustodio)
                .codigoUuidRespaldo(UUID.randomUUID().toString())
                .build());

        // Notificación al Director de la U.E.
        try {
            Integer idDirector = null;
            if (custodio.getCiDirector() != null && !custodio.getCiDirector().isBlank()) {
                idDirector = usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(custodio.getCiDirector().trim())
                        .map(bo.gob.lapaz.geopatedu.seguridad.entity.Usuario::getIdUsuario)
                        .orElse(null);
            }
            if (idDirector == null && custodio.getUsuarioRegistro() != null) {
                var uReg = usuarioRepository.findById(custodio.getUsuarioRegistro()).orElse(null);
                if (uReg != null && uReg.getRol() != null && uReg.getRol() == 4) {
                    idDirector = uReg.getIdUsuario();
                }
            }
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .usuarioDestino(idDirector)
                    .rolDestino(idDirector == null ? 4 : null)
                    .tipoNotificacion(4)
                    .tituloAlerta("Lote Histórico Aprobado y Homologado")
                    .mensajeAlerta("El Administrador UBM ha homologado e incorporado oficialmente al inventario activo el lote #"
                            + idHistoricoCustodio + " para la U.E. '" + actualizado.getCentroEducativo() + "'.")
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo notificar al Director sobre la homologación UBM: {}", e.getMessage());
        }

        List<RegistroHistoricoActivoDTO> items = listarPorLoteCustodio(idHistoricoCustodio);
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
        log.info("Vinculando activo histórico ID: {} con activo oficial ID: {} por usuario: {}",
                dto.getIdHistoricoActivo(), dto.getIdActivo(), dto.getUsuarioEjecutor());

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

        // Registro en bitácora de auditoría
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(dto.getUsuarioEjecutor())
                .accionRealizada("VINCULACION_ACTIVO_HISTORICO_" + dto.getIdHistoricoActivo() + "_CON_OFICIAL_" + dto.getIdActivo())
                .codigoUuidRespaldo(UUID.randomUUID().toString())
                .build());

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
        log.info("Buscando activos históricos por código antiguo que contenga: '{}'", valorCodigo);

        List<CodigoAntiguoActivo> codigos = codigoAntiguoActivoRepository
                .findByValorCodigoContainingIgnoreCase(valorCodigo.trim());

        Map<Integer, RegistroHistoricoActivo> activosUnicos = new LinkedHashMap<>();
        for (CodigoAntiguoActivo c : codigos) {
            RegistroHistoricoActivo act = c.getRegistroHistoricoActivo();
            if (act != null) {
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

        return activos.stream()
                .map(act -> {
                    RegistroHistoricoActivoDTO dto = mapToRegistroHistoricoActivoDTO(act);
                    boolean duplicado = false;
                    if (dto.getCodigosAntiguos() != null) {
                        for (CodigoAntiguoDTO cod : dto.getCodigosAntiguos()) {
                            if (cod.getValorCodigo() != null && !cod.getValorCodigo().isBlank()) {
                                String clave = cod.getValorCodigo().trim().toUpperCase();
                                if (frecuencias.getOrDefault(clave, 0) > 1) {
                                    duplicado = true;
                                    break;
                                }
                                if (codigoAntiguoActivoRepository.findByValorCodigoContainingIgnoreCase(cod.getValorCodigo().trim()).size() > 1) {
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
                .build();
    }
}

