package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.HistorialAsignacionDirector;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.HistorialAsignacionDirectorRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.infraestructura.util.TurnoUtil;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UnidadEducativaServiceImpl implements UnidadEducativaService {

    private final UnidadEducativaRepository unidadEducativaRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UsuarioRepository usuarioRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final HistorialAsignacionDirectorRepository historialAsignacionDirectorRepository;

    @Override
    @Transactional
    public UnidadEducativaDTO registrarUnidadEducativa(UnidadEducativaCreateDTO dto) {
        log.info("Registrando nueva Unidad Educativa con código SIE académico: {}", dto.getCodigoSieAcademico());

        validarRolDme(dto.getUsuarioCreacion());

        if (unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(dto.getCodigoSieAcademico()).isPresent()) {
            log.warn("Intento de registrar SIE académico ya existente: {}", dto.getCodigoSieAcademico());
            throw new IllegalArgumentException("Ya existe una unidad educativa con el código SIE académico: " + dto.getCodigoSieAcademico());
        }

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        Integer turnoNormalizado = TurnoUtil.normalizarTurno(dto.getTurno());
        if (turnoNormalizado == null) {
            turnoNormalizado = 1;
        }

        UnidadEducativa ue = new UnidadEducativa();
        ue.setSieInfraestructura(infra);
        ue.setNombreColegio(dto.getNombreColegio().trim());
        ue.setCodigoSieAcademico(dto.getCodigoSieAcademico().trim());
        ue.setTurno(turnoNormalizado);
        ue.setNivelEducativo(dto.getNivelEducativo());
        ue.setCantidadEstudiantes(dto.getCantidadEstudiantes() != null ? dto.getCantidadEstudiantes() : 0);
        ue.setUsuarioCreacion(dto.getUsuarioCreacion());
        ue.setFechaCreacion(LocalDateTime.now());
        ue.setMarcaBaja(false);

        UnidadEducativa guardada = unidadEducativaRepository.save(ue);
        log.info("Unidad Educativa creada con éxito, ID: {}", guardada.getIdUe());

        // Regla (A): Asignación automática de id_ue_responsable priorizando turno Mañana al registrar U.E.
        UnidadEducativa ueRespActual = infra.getUeResponsable();
        boolean debeSerResponsable = false;

        if (ueRespActual == null) {
            debeSerResponsable = true;
            log.info("Edificio {} no tenía UE responsable asignada; se asigna automáticamente la primera UE registrada ID: {}",
                    infra.getIdSieInfraestructura(), guardada.getIdUe());
        } else if (TurnoUtil.esTurnoManana(guardada.getTurno()) && !TurnoUtil.esTurnoManana(ueRespActual.getTurno())) {
            boolean tieneRelevoAbierto = relevoCustodiaRepository != null &&
                    relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                            ueRespActual.getIdUe(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"));
            if (!tieneRelevoAbierto) {
                debeSerResponsable = true;
                log.info("Nueva UE ID: {} es turno Mañana y desplaza a la anterior UE responsable ID: {} (turno no-mañana)",
                        guardada.getIdUe(), ueRespActual.getIdUe());
            } else {
                log.warn("La UE responsable actual ID: {} tiene un relevo de custodia abierto; no se sustituye automáticamente",
                        ueRespActual.getIdUe());
            }
        }

        if (debeSerResponsable) {
            infra.setUeResponsable(guardada);
            sieInfraestructuraRepository.save(infra);
            sincronizarCustodiaCompartidaSiCorresponde(infra, guardada, dto.getUsuarioCreacion());
        }

        return mapToDTO(guardada);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UnidadEducativaDTO> listarTodasActivas() {
        log.info("Listando todas las unidades educativas activas");
        return unidadEducativaRepository.findByMarcaBajaFalseOrderByNombreColegioAsc()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UnidadEducativaDTO> listarPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Listando unidades educativas para la infraestructura física ID: {}", idSieInfraestructura);
        return unidadEducativaRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSieInfraestructura)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional
    public UnidadEducativaDTO actualizarMatricula(Integer idUe, Integer cantidadEstudiantes, Integer usuarioModificacion) {
        log.info("Actualizando matrícula estudiantil de UE ID: {} a {} estudiantes por usuario: {}",
                idUe, cantidadEstudiantes, usuarioModificacion);

        if (cantidadEstudiantes == null || cantidadEstudiantes < 0) {
            log.warn("Cantidad de estudiantes inválida: {}", cantidadEstudiantes);
            throw new IllegalArgumentException("La cantidad de estudiantes debe ser un número entero mayor o igual a cero");
        }

        validarRolDme(usuarioModificacion);

        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .filter(u -> Boolean.FALSE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada o inactiva con ID: " + idUe));

        ue.setCantidadEstudiantes(cantidadEstudiantes);
        ue.setUsuarioModificacion(usuarioModificacion);
        ue.setFechaModificacion(LocalDateTime.now());

        UnidadEducativa actualizada = unidadEducativaRepository.save(ue);
        log.info("Matrícula de UE ID: {} actualizada exitosamente a {}", idUe, cantidadEstudiantes);

        return mapToDTO(actualizada);
    }

    @Override
    @Transactional
    public UnidadEducativaDTO actualizarUnidadEducativa(Integer idUe, UnidadEducativaUpdateDTO dto) {
        log.info("Actualizando datos de Unidad Educativa ID: {} por usuario: {}", idUe, dto.getUsuarioModificacion());

        validarRolDme(dto != null ? dto.getUsuarioModificacion() : null);

        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .filter(u -> Boolean.FALSE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada o inactiva con ID: " + idUe));

        if (dto.getNombreColegio() != null && !dto.getNombreColegio().isBlank()) {
            ue.setNombreColegio(dto.getNombreColegio().trim());
        }

        if (dto.getCodigoSieAcademico() != null && !dto.getCodigoSieAcademico().isBlank()) {
            String nuevoSie = dto.getCodigoSieAcademico().trim();
            if (unidadEducativaRepository.findByCodigoSieAcademicoAndIdUeNotAndMarcaBajaFalse(nuevoSie, idUe).isPresent()) {
                throw new IllegalArgumentException("Ya existe otra unidad educativa con el código SIE académico: " + nuevoSie);
            }
            ue.setCodigoSieAcademico(nuevoSie);
        }

        if (dto.getTurno() != null) {
            Integer turnoNormalizado = TurnoUtil.normalizarTurno(dto.getTurno());
            if (turnoNormalizado != null) {
                ue.setTurno(turnoNormalizado);
            }
        }

        if (dto.getNivelEducativo() != null) {
            ue.setNivelEducativo(dto.getNivelEducativo());
        }

        if (dto.getCantidadEstudiantes() != null) {
            if (dto.getCantidadEstudiantes() < 0) {
                throw new IllegalArgumentException("La cantidad de estudiantes debe ser un número entero mayor o igual a cero");
            }
            ue.setCantidadEstudiantes(dto.getCantidadEstudiantes());
        }

        Integer nuevoDirectorId = dto.getDirectorTitularActualId();
        if (nuevoDirectorId != null && !Objects.equals(nuevoDirectorId, ue.getUsuarioDirectorTitularActual())) {
            throw new SecurityException("Operación no autorizada: La designación o cambio de Director Titular corresponde exclusivamente a la Unidad de Bienes Municipales - UBM (Rol 1).");
        }

        ue.setUsuarioModificacion(dto.getUsuarioModificacion());
        ue.setFechaModificacion(LocalDateTime.now());

        UnidadEducativa guardada = unidadEducativaRepository.save(ue);

        // Regla (A): Si el turno es Mañana y el edificio no tiene responsable o la actual no es Mañana, promover
        SieInfraestructura infra = ue.getSieInfraestructura();
        if (infra != null) {
            UnidadEducativa ueRespActual = infra.getUeResponsable();
            if (ueRespActual == null) {
                infra.setUeResponsable(guardada);
                sieInfraestructuraRepository.save(infra);
                sincronizarCustodiaCompartidaSiCorresponde(infra, guardada, dto.getUsuarioModificacion());
            } else if (!Objects.equals(ueRespActual.getIdUe(), guardada.getIdUe())
                    && TurnoUtil.esTurnoManana(guardada.getTurno())
                    && !TurnoUtil.esTurnoManana(ueRespActual.getTurno())) {
                boolean tieneRelevoAbierto = relevoCustodiaRepository != null &&
                        relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                ueRespActual.getIdUe(), List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM"));
                if (!tieneRelevoAbierto) {
                    infra.setUeResponsable(guardada);
                    sieInfraestructuraRepository.save(infra);
                    sincronizarCustodiaCompartidaSiCorresponde(infra, guardada, dto.getUsuarioModificacion());
                    log.info("Edición de turno promovió a UE ID: {} como responsable de compartidos del edificio {}",
                            guardada.getIdUe(), infra.getIdSieInfraestructura());
                }
            }
        }

        return mapToDTO(guardada);
    }

    @Override
    @Transactional
    public UnidadEducativaDTO designarDirectorTitular(Integer idUe, bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO dto) {
        log.info("Designando Director Titular para UE ID: {} por operador UBM: {}",
                idUe, dto != null ? dto.getUsuarioUbm() : null);

        validarRolUbm(dto != null ? dto.getUsuarioUbm() : null);

        if (dto.getIdDirectorTitular() == null) {
            throw new IllegalArgumentException("Debe especificar el ID del Director Titular (Rol 4) a designar.");
        }

        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .filter(u -> Boolean.FALSE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada o inactiva con ID: " + idUe));

        Integer nuevoDirectorId = dto.getIdDirectorTitular();
        Usuario nuevoDirector = usuarioRepository.findById(nuevoDirectorId)
                .orElseThrow(() -> new IllegalArgumentException("Director titular no encontrado con ID: " + nuevoDirectorId));

        if (Boolean.TRUE.equals(nuevoDirector.getMarcaBaja())) {
            throw new IllegalArgumentException("El director seleccionado se encuentra dado de baja.");
        }

        if (nuevoDirector.getRol() == null || nuevoDirector.getRol() != 4) {
            throw new IllegalArgumentException("El usuario seleccionado (CI: " + nuevoDirector.getCarnetIdentidad()
                    + ") no tiene asignado el rol normativo de Director de Unidad Educativa (Rol 4).");
        }

        Optional<UnidadEducativa> ueOtra = unidadEducativaRepository
                .findByUsuarioDirectorTitularActualAndMarcaBajaFalse(nuevoDirectorId);
        if (ueOtra.isPresent() && !Objects.equals(ueOtra.get().getIdUe(), ue.getIdUe())) {
            throw new IllegalArgumentException("El director seleccionado ya es titular de otra Unidad Educativa: "
                    + ueOtra.get().getNombreColegio() + " (SIE: " + ueOtra.get().getCodigoSieAcademico() + ")");
        }

        if (!Objects.equals(nuevoDirectorId, ue.getUsuarioDirectorTitularActual())) {
            Integer salienteId = ue.getUsuarioDirectorTitularActual();
            Usuario saliente = salienteId != null ? usuarioRepository.findById(salienteId).orElse(null) : null;

            ue.setUsuarioDirectorTitularActual(nuevoDirector.getIdUsuario());
            nuevoDirector.setUnidadEducativa(ue);
            nuevoDirector.setFechaModificacion(LocalDateTime.now());
            nuevoDirector.setUsuarioModificacion(dto.getUsuarioUbm());
            usuarioRepository.save(nuevoDirector);

            RelevoCustodia relevoGuardado = null;
            if (saliente != null) {
                long activosSaliente = activoFijoRepository != null
                        ? activoFijoRepository.contarActivosCustodioEnUe(saliente.getIdUsuario(), ue.getIdUe())
                        : 0L;

                if (activosSaliente > 0 && relevoCustodiaRepository != null) {
                    SieInfraestructura infraUe = ue.getSieInfraestructura();
                    boolean esResp = (infraUe != null && infraUe.getUeResponsable() != null
                            && Objects.equals(infraUe.getUeResponsable().getIdUe(), ue.getIdUe()));
                    int tipoAlcance = esResp ? 3 : 1;

                    LocalDateTime ahora = LocalDateTime.now();
                    RelevoCustodia relevo = RelevoCustodia.builder()
                            .unidadEducativa(ue)
                            .directorSaliente(saliente)
                            .directorEntrante(nuevoDirector)
                            .estadoRelevo("PENDIENTE_FIRMA")
                            .tipoAlcance(tipoAlcance)
                            .fechaInicioProceso(ahora)
                            .fechaLimiteEstimada(ahora.plusDays(90))
                            .build();

                    relevoGuardado = relevoCustodiaRepository.save(relevo);
                    log.info("Relevo de custodia #{} generado automáticamente por designación UBM de director en UE ID: {}",
                            relevoGuardado.getIdRelevo(), ue.getIdUe());
                }

                if (Objects.equals(saliente.getUnidadEducativa() != null ? saliente.getUnidadEducativa().getIdUe() : null, ue.getIdUe())) {
                    saliente.setUnidadEducativa(null);
                    saliente.setFechaModificacion(LocalDateTime.now());
                    saliente.setUsuarioModificacion(dto.getUsuarioUbm());
                    usuarioRepository.save(saliente);
                }
            }

            if (historialAsignacionDirectorRepository != null) {
                Usuario operadorUsuario = usuarioRepository.findById(dto.getUsuarioUbm()).orElse(null);
                HistorialAsignacionDirector hist = HistorialAsignacionDirector.builder()
                        .unidadEducativa(ue)
                        .directorSaliente(saliente)
                        .directorEntrante(nuevoDirector)
                        .usuarioUbm(operadorUsuario)
                        .fechaAsignacion(LocalDateTime.now())
                        .gestion(LocalDateTime.now().getYear())
                        .tipoAsignacion("DESIGNACION_MANUAL_UBM")
                        .relevoGenerado(relevoGuardado)
                        .observaciones(dto.getObservaciones() != null && !dto.getObservaciones().isBlank()
                                ? dto.getObservaciones().trim()
                                : "Designación manual de Director Titular por UBM.")
                        .build();
                historialAsignacionDirectorRepository.save(hist);
            }
        }

        ue.setUsuarioModificacion(dto.getUsuarioUbm());
        ue.setFechaModificacion(LocalDateTime.now());
        UnidadEducativa guardada = unidadEducativaRepository.save(ue);
        return mapToDTO(guardada);
    }

    private void validarRolUbm(Integer idUsuario) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación como Administrador UBM (Rol 1)");
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null || usuario.getRol() == null || usuario.getRol() != 1) {
            throw new SecurityException("Operación no autorizada: Exclusivo para Administrador UBM (Rol 1)");
        }
    }

    private void validarRolDme(Integer idUsuario) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación como Director DME (Rol 3)");
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null || usuario.getRol() == null || usuario.getRol() != 3) {
            throw new SecurityException("Operación no autorizada: Exclusivo para Dirección de Mantenimiento Edilicio - DME (Rol 3)");
        }
    }

    private void sincronizarCustodiaCompartidaSiCorresponde(SieInfraestructura infra, UnidadEducativa ue, Integer idOperador) {
        if (infra == null || ue == null || activoFijoRepository == null || historialMovimientoRepository == null) {
            return;
        }
        Integer idDirectorTitular = ue.getUsuarioDirectorTitularActual();
        if (idDirectorTitular == null && usuarioRepository != null && ue.getIdUe() != null) {
            List<Usuario> dirs = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ue.getIdUe());
            if (dirs != null && !dirs.isEmpty()) {
                idDirectorTitular = dirs.get(0).getIdUsuario();
            }
        }
        if (idDirectorTitular == null) {
            log.info("UE ID: {} designada como responsable aún no tiene director titular activo asignado; no se realiza transferencia inmediata", ue.getIdUe());
            return;
        }

        List<ActivoFijo> activosCompartidos = activoFijoRepository.findActivosCompartidosPorInfraestructura(infra.getIdSieInfraestructura());
        if (activosCompartidos == null || activosCompartidos.isEmpty()) {
            return;
        }

        log.info("Sincronizando custodia de {} activos compartidos para la UE responsable ID: {} hacia el director titular ID: {}",
                activosCompartidos.size(), ue.getIdUe(), idDirectorTitular);

        Integer operador = (idOperador != null) ? idOperador : 1;
        for (ActivoFijo activo : activosCompartidos) {
            Integer custodioAnterior = activo.getUsuarioCustodio();
            if (Objects.equals(custodioAnterior, idDirectorTitular)) {
                continue;
            }
            activo.setUsuarioCustodio(idDirectorTitular);
            activo.setFechaModificacion(LocalDateTime.now());
            activo.setUsuarioModificacion(operador);
            activoFijoRepository.save(activo);

            HistorialMovimiento mov = new HistorialMovimiento();
            mov.setActivoFijo(activo);
            mov.setTipoMovimiento(9); // 9 = Transferencia por Cambio de Responsable de Edificio
            mov.setEstadoMovimiento(4); // 4 = APROBADO_EJECUTADO
            mov.setAmbienteOrigen(activo.getAmbiente());
            mov.setAmbienteDestino(activo.getAmbiente());
            mov.setUsuarioEmisor(custodioAnterior != null ? custodioAnterior : operador);
            mov.setUsuarioReceptor(idDirectorTitular);
            mov.setUsuarioAutorizador(operador);
            mov.setObservaciones("Transferencia automática por asignación de UE responsable de compartidos: " + ue.getNombreColegio());
            mov.setCodigoVerificacionUuid(UUID.randomUUID().toString());
            mov.setFechaHoraMovimiento(LocalDateTime.now());
            mov.setFechaAutorizacion(LocalDateTime.now());
            mov.setEstaSellado(false);
            historialMovimientoRepository.save(mov);
        }
    }

    private UnidadEducativaDTO mapToDTO(UnidadEducativa ue) {
        SieInfraestructura infra = ue.getSieInfraestructura();
        Integer idTitular = ue.getUsuarioDirectorTitularActual();
        String nombreTitular = null;
        if (idTitular != null && usuarioRepository != null) {
            nombreTitular = usuarioRepository.findById(idTitular)
                    .map(u -> ((u.getNombres() != null ? u.getNombres() : "") + " "
                            + (u.getApellidos() != null ? u.getApellidos() : "")).trim())
                    .orElse(null);
        }

        return UnidadEducativaDTO.builder()
                .idUe(ue.getIdUe())
                .idSieInfraestructura(infra != null ? infra.getIdSieInfraestructura() : null)
                .codigoSieInfraestructura(infra != null ? infra.getCodigoSieInfraestructura() : null)
                .nombreEdificio(infra != null ? infra.getNombreEdificio() : null)
                .nombreColegio(ue.getNombreColegio())
                .codigoSieAcademico(ue.getCodigoSieAcademico())
                .turno(ue.getTurno())
                .nivelEducativo(ue.getNivelEducativo())
                .cantidadEstudiantes(ue.getCantidadEstudiantes())
                .marcaBaja(ue.getMarcaBaja())
                .usuarioDirectorTitularActual(idTitular)
                .nombreDirectorTitularActual(nombreTitular)
                .build();
    }
}
