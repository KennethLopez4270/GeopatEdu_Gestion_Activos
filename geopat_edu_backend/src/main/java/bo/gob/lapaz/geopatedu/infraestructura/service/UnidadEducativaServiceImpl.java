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
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UnidadEducativaServiceImpl implements UnidadEducativaService {

    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of(
            "PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");

    private final UnidadEducativaRepository unidadEducativaRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UsuarioRepository usuarioRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final HistorialAsignacionDirectorRepository historialAsignacionDirectorRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    @Override
    @Transactional
    public UnidadEducativaDTO registrarUnidadEducativa(UnidadEducativaCreateDTO dto) {
        log.info("Registrando nueva Unidad Educativa con código SIE académico: {}", dto.getCodigoSieAcademico());

        validarRolDme(dto.getUsuarioCreacion());

        String codigoSie = dto.getCodigoSieAcademico() != null ? dto.getCodigoSieAcademico().trim() : "";
        if (codigoSie.isEmpty()) {
            throw new IllegalArgumentException("El código SIE académico es obligatorio.");
        }
        if (unidadEducativaRepository.findByCodigoSieAcademico(codigoSie).isPresent()
                || unidadEducativaRepository.findByCodigoSieAcademicoIgnoreCase(codigoSie).isPresent()) {
            log.warn("Intento de registrar SIE académico ya existente: {}", codigoSie);
            throw new IllegalArgumentException("Ya existe una unidad educativa con el código SIE académico: " + codigoSie);
        }
        String nombreColegio = dto.getNombreColegio() != null ? dto.getNombreColegio().trim() : "";
        if (nombreColegio.isEmpty()) {
            throw new IllegalArgumentException("El nombre de la Unidad Educativa es obligatorio.");
        }
        if (dto.getCantidadEstudiantes() != null && dto.getCantidadEstudiantes() < 0) {
            throw new IllegalArgumentException("La cantidad de estudiantes debe ser un número entero mayor o igual a cero");
        }

        if (dto.getIdSieInfraestructura() == null) {
            throw new IllegalArgumentException("Debe seleccionar un edificio o infraestructura física válida.");
        }
        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));
        if (Boolean.TRUE.equals(infra.getMarcaBaja())) {
            throw new IllegalArgumentException("La infraestructura física seleccionada se encuentra inactiva o dada de baja.");
        }

        Integer turnoNormalizado = TurnoUtil.normalizarTurno(dto.getTurno());
        if (turnoNormalizado == null) {
            turnoNormalizado = 1;
        }

        UnidadEducativa ue = new UnidadEducativa();
        ue.setSieInfraestructura(infra);
        ue.setNombreColegio(nombreColegio);
        ue.setCodigoSieAcademico(codigoSie);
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
                            ueRespActual.getIdUe(), ESTADOS_RELEVO_ABIERTO);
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

        registrarBitacora(
                dto.getUsuarioCreacion(),
                "CREACION_UE",
                guardada.getIdUe(),
                "Creación de Unidad Educativa: " + guardada.getNombreColegio()
                        + " (SIE Académico: " + guardada.getCodigoSieAcademico()
                        + ", Turno: " + formatearTurno(guardada.getTurno())
                        + ", Nivel: " + formatearNivel(guardada.getNivelEducativo())
                        + ", Matrícula: " + guardada.getCantidadEstudiantes() + " alumnos"
                        + ", Edificio: " + infra.getNombreEdificio() + ")."
        );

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

        Integer matriculaAnterior = ue.getCantidadEstudiantes();
        ue.setCantidadEstudiantes(cantidadEstudiantes);
        ue.setUsuarioModificacion(usuarioModificacion);
        ue.setFechaModificacion(LocalDateTime.now());

        UnidadEducativa actualizada = unidadEducativaRepository.save(ue);
        log.info("Matrícula de UE ID: {} actualizada exitosamente a {}", idUe, cantidadEstudiantes);

        registrarBitacora(
                usuarioModificacion,
                "ACTUALIZACION_MATRICULA_UE",
                actualizada.getIdUe(),
                "Actualización de matrícula de Unidad Educativa " + actualizada.getNombreColegio()
                        + " (SIE Académico: " + actualizada.getCodigoSieAcademico() + "): de "
                        + (matriculaAnterior != null ? matriculaAnterior : 0) + " a "
                        + cantidadEstudiantes + " alumnos."
        );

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

        String nombreAnterior = ue.getNombreColegio();
        String sieAnterior = ue.getCodigoSieAcademico();
        Integer turnoAnterior = ue.getTurno();
        Integer nivelAnterior = ue.getNivelEducativo();
        Integer matriculaAnterior = ue.getCantidadEstudiantes();
        List<String> cambios = new ArrayList<>();

        if (dto.getNombreColegio() != null && !dto.getNombreColegio().isBlank()) {
            String nuevoNombre = dto.getNombreColegio().trim();
            if (!Objects.equals(nombreAnterior, nuevoNombre)) {
                cambios.add("nombre '" + nombreAnterior + "' → '" + nuevoNombre + "'");
            }
            ue.setNombreColegio(nuevoNombre);
        }

        if (dto.getCodigoSieAcademico() != null && !dto.getCodigoSieAcademico().isBlank()) {
            String nuevoSie = dto.getCodigoSieAcademico().trim();
            if (unidadEducativaRepository.findByCodigoSieAcademicoAndIdUeNot(nuevoSie, idUe).isPresent()
                    || unidadEducativaRepository.findByCodigoSieAcademicoIgnoreCaseAndIdUeNot(nuevoSie, idUe).isPresent()) {
                throw new IllegalArgumentException("Ya existe otra unidad educativa con el código SIE académico: " + nuevoSie);
            }
            if (!Objects.equals(sieAnterior, nuevoSie)) {
                cambios.add("código SIE '" + sieAnterior + "' → '" + nuevoSie + "'");
            }
            ue.setCodigoSieAcademico(nuevoSie);
        }

        if (dto.getTurno() != null) {
            Integer turnoNormalizado = TurnoUtil.normalizarTurno(dto.getTurno());
            if (turnoNormalizado != null) {
                if (!Objects.equals(turnoAnterior, turnoNormalizado)) {
                    cambios.add("turno " + formatearTurno(turnoAnterior) + " → " + formatearTurno(turnoNormalizado));
                }
                ue.setTurno(turnoNormalizado);
            }
        }

        if (dto.getNivelEducativo() != null) {
            if (!Objects.equals(nivelAnterior, dto.getNivelEducativo())) {
                cambios.add("nivel " + formatearNivel(nivelAnterior) + " → " + formatearNivel(dto.getNivelEducativo()));
            }
            ue.setNivelEducativo(dto.getNivelEducativo());
        }

        if (dto.getCantidadEstudiantes() != null) {
            if (dto.getCantidadEstudiantes() < 0) {
                throw new IllegalArgumentException("La cantidad de estudiantes debe ser un número entero mayor o igual a cero");
            }
            if (!Objects.equals(matriculaAnterior, dto.getCantidadEstudiantes())) {
                cambios.add("matrícula " + matriculaAnterior + " → " + dto.getCantidadEstudiantes() + " alumnos");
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
                                ueRespActual.getIdUe(), ESTADOS_RELEVO_ABIERTO);
                if (!tieneRelevoAbierto) {
                    infra.setUeResponsable(guardada);
                    sieInfraestructuraRepository.save(infra);
                    sincronizarCustodiaCompartidaSiCorresponde(infra, guardada, dto.getUsuarioModificacion());
                    log.info("Edición de turno promovió a UE ID: {} como responsable de compartidos del edificio {}",
                            guardada.getIdUe(), infra.getIdSieInfraestructura());
                }
            }
        }

        String resumenCambios = cambios.isEmpty() ? "sin cambios relevantes" : String.join("; ", cambios);
        registrarBitacora(
                dto.getUsuarioModificacion(),
                "EDICION_UE",
                guardada.getIdUe(),
                "Edición de Unidad Educativa: " + guardada.getNombreColegio()
                        + " (SIE Académico: " + guardada.getCodigoSieAcademico()
                        + "). Cambios: " + resumenCambios + "."
        );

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

        if (relevoCustodiaRepository != null && relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                idUe, ESTADOS_RELEVO_ABIERTO)) {
            throw new IllegalStateException("No se puede designar un nuevo Director Titular porque la Unidad Educativa tiene un trámite de Relevo de Custodia abierto. Debe concluir el relevo activo primero.");
        }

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

        Usuario saliente = null;
        RelevoCustodia relevoGuardado = null;
        if (!Objects.equals(nuevoDirectorId, ue.getUsuarioDirectorTitularActual())) {
            Integer salienteId = ue.getUsuarioDirectorTitularActual();
            saliente = salienteId != null ? usuarioRepository.findById(salienteId).orElse(null) : null;

            ue.setUsuarioDirectorTitularActual(nuevoDirector.getIdUsuario());
            nuevoDirector.setUnidadEducativa(ue);
            nuevoDirector.setFechaModificacion(LocalDateTime.now());
            nuevoDirector.setUsuarioModificacion(dto.getUsuarioUbm());
            usuarioRepository.save(nuevoDirector);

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
                } else if (activosSaliente == 0
                        && Objects.equals(saliente.getUnidadEducativa() != null ? saliente.getUnidadEducativa().getIdUe() : null, ue.getIdUe())) {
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

        String nombreEntrante = formatearNombreUsuario(nuevoDirector);
        StringBuilder detalleDir = new StringBuilder();
        detalleDir.append("Designación de Director Titular en ")
                .append(guardada.getNombreColegio())
                .append(" (SIE Académico: ").append(guardada.getCodigoSieAcademico()).append("): ")
                .append(nombreEntrante).append(" (CI: ").append(nuevoDirector.getCarnetIdentidad() != null ? nuevoDirector.getCarnetIdentidad() : "N/D").append(")");
        if (saliente != null) {
            detalleDir.append(" en reemplazo de ").append(formatearNombreUsuario(saliente))
                    .append(" (CI: ").append(saliente.getCarnetIdentidad() != null ? saliente.getCarnetIdentidad() : "N/D").append(")");
        }
        if (relevoGuardado != null) {
            detalleDir.append(". Se abrió Relevo de Custodia #").append(relevoGuardado.getIdRelevo());
        }
        detalleDir.append(".");
        if (dto.getObservaciones() != null && !dto.getObservaciones().isBlank()) {
            detalleDir.append(" Observaciones: ").append(dto.getObservaciones().trim()).append(".");
        }
        registrarBitacora(
                dto.getUsuarioUbm(),
                "DESIGNACION_DIRECTOR_TITULAR",
                guardada.getIdUe(),
                detalleDir.toString()
        );

        return mapToDTO(guardada);
    }

    private void registrarBitacora(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario != null ? idUsuario : 1)
                    .accionRealizada(accion)
                    .tablaAfectada("unidades_educativas")
                    .idRegistroAfectado(idRegistro)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora ({}) para UE ID {}: {}", accion, idRegistro, e.getMessage());
        }
    }

    private String formatearNombreUsuario(Usuario u) {
        if (u == null) return "N/D";
        String n = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        return n.isEmpty() ? ("Usuario #" + u.getIdUsuario()) : n;
    }

    private String formatearTurno(Integer turno) {
        if (turno == null) return "Sin especificar";
        return switch (turno) {
            case 1 -> "Mañana";
            case 2 -> "Tarde";
            case 3 -> "Noche";
            case 4 -> "Continuo";
            default -> "Turno " + turno;
        };
    }

    private String formatearNivel(Integer nivel) {
        if (nivel == null) return "Sin especificar";
        return switch (nivel) {
            case 1 -> "Inicial";
            case 2 -> "Primaria";
            case 3 -> "Secundaria";
            case 4 -> "Educación Especial";
            case 5 -> "Educación Alternativa (CEA)";
            default -> "Nivel " + nivel;
        };
    }

    private void validarRolUbm(Integer idUsuario) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación como Administrador UBM (Rol 1)");
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null || Boolean.TRUE.equals(usuario.getMarcaBaja()) || usuario.getRol() == null || usuario.getRol() != 1) {
            throw new SecurityException("Operación no autorizada: Exclusivo para Administrador UBM (Rol 1) activo");
        }
    }

    private void validarRolDme(Integer idUsuario) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación como Director DME (Rol 3)");
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario == null || Boolean.TRUE.equals(usuario.getMarcaBaja()) || usuario.getRol() == null || usuario.getRol() != 3) {
            throw new SecurityException("Operación no autorizada: Exclusivo para Dirección de Mantenimiento Edilicio - DME (Rol 3) activo");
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
