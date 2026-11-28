package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AmbienteServiceImpl implements AmbienteService {

    private final AmbienteRepository ambienteRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    @Autowired(required = false)
    private HistorialMovimientoRepository historialMovimientoRepository;

    @Override
    @Transactional
    public AmbienteDTO registrarAmbiente(AmbienteCreateDTO dto) {
        log.info("Registrando nuevo ambiente pedagógico '{}' para edificio ID: {}",
                dto != null ? dto.getNombreAmbiente() : null, dto != null ? dto.getIdSieInfraestructura() : null);

        if (dto == null) {
            throw new IllegalArgumentException("Los datos del ambiente no pueden ser nulos");
        }

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        validarAutorizacionEscrituraAmbiente(dto.getUsuarioCreacion(), infra, dto.getTipoUso(), dto.getIdUe());

        String nombreLimpio = dto.getNombreAmbiente() != null ? dto.getNombreAmbiente().trim() : "";
        if (nombreLimpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre del ambiente es obligatorio.");
        }
        if (ambienteRepository.existsBySieInfraestructura_IdSieInfraestructuraAndNombreAmbienteIgnoreCaseAndMarcaBajaFalse(
                infra.getIdSieInfraestructura(), nombreLimpio)) {
            throw new IllegalArgumentException(
                    "Ya existe un ambiente activo con el nombre '" + nombreLimpio + "' en este edificio escolar.");
        }

        Ambiente amb = new Ambiente();
        amb.setSieInfraestructura(infra);
        amb.setNombreAmbiente(nombreLimpio);
        amb.setTipoUso(dto.getTipoUso());
        amb.setCategoriaEspacio(dto.getCategoriaEspacio());
        amb.setNivelEscolar(dto.getNivelEscolar());
        amb.setCapacidadAlumnos(dto.getCapacidadAlumnos() != null ? dto.getCapacidadAlumnos() : 0);

        // Regla de Integridad del Modelo para id_ue:
        // Si tipoUso == 1 (Exclusivo), vincular obligatoriamente a la Unidad Educativa
        // Si tipoUso == 2 (Compartido), id_ue debe ser NULL
        if (dto.getTipoUso() != null && dto.getTipoUso() == 1) {
            Integer idUe = dto.getIdUe();
            if (idUe == null && dto.getUsuarioCreacion() != null) {
                Usuario operador = usuarioRepository.findById(dto.getUsuarioCreacion()).orElse(null);
                idUe = obtenerIdUeOperador(operador);
            }
            if (idUe == null) {
                throw new IllegalArgumentException("Para ambientes de Uso Exclusivo (tipoUso = 1), debe especificar la Unidad Educativa (idUe)");
            }
            final Integer finalIdUe = idUe;
            UnidadEducativa ue = unidadEducativaRepository.findById(finalIdUe)
                    .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + finalIdUe));

            if (ue.getSieInfraestructura() != null && !Objects.equals(infra.getIdSieInfraestructura(), ue.getSieInfraestructura().getIdSieInfraestructura())) {
                throw new IllegalArgumentException("La Unidad Educativa seleccionada (" + ue.getNombreColegio()
                        + ") no pertenece a la infraestructura del ambiente (Edificio ID: "
                        + infra.getIdSieInfraestructura() + ")");
            }
            amb.setUnidadEducativa(ue);
        } else {
            amb.setUnidadEducativa(null);
        }

        amb.setUsuarioCreacion(dto.getUsuarioCreacion());
        amb.setFechaCreacion(LocalDateTime.now());
        amb.setMarcaBaja(false);

        Ambiente guardado = ambienteRepository.save(amb);
        log.info("Ambiente creado exitosamente con ID: {}", guardado.getIdAmbiente());

        registrarBitacora(
                dto.getUsuarioCreacion(),
                "CREACION_AMBIENTE",
                guardado.getIdAmbiente(),
                "Creación de ambiente: " + guardado.getNombreAmbiente()
                        + " (" + formatearRegimen(guardado.getTipoUso(), guardado.getUnidadEducativa())
                        + ", Aforo: " + (guardado.getCapacidadAlumnos() != null ? guardado.getCapacidadAlumnos() : 0) + " alumnos"
                        + ", Edificio: " + infra.getNombreEdificio() + ")."
        );

        return mapToDTO(guardado);
    }

    @Override
    @Transactional
    public AmbienteDTO actualizarAmbiente(Integer idAmbiente, AmbienteUpdateDTO dto) {
        log.info("Actualizando ambiente ID: {} por usuario: {}", idAmbiente, dto != null ? dto.getUsuarioModificacion() : null);

        Ambiente amb = ambienteRepository.findById(idAmbiente)
                .filter(a -> Boolean.FALSE.equals(a.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado o inactivo con ID: " + idAmbiente));

        validarAutorizacionEscrituraAmbiente(
                dto != null ? dto.getUsuarioModificacion() : null,
                amb.getSieInfraestructura(),
                amb.getTipoUso(),
                amb.getUnidadEducativa() != null ? amb.getUnidadEducativa().getIdUe() : null
        );

        List<String> cambios = new ArrayList<>();
        if (dto != null) {
            String nombreAnterior = amb.getNombreAmbiente();
            Integer tipoUsoAnterior = amb.getTipoUso();
            Integer idUeAnterior = amb.getUnidadEducativa() != null ? amb.getUnidadEducativa().getIdUe() : null;
            Integer capacidadAnterior = amb.getCapacidadAlumnos();

            Integer nuevoTipoUso = dto.getTipoUso() != null ? dto.getTipoUso() : tipoUsoAnterior;
            Integer idUeDestino = null;
            UnidadEducativa ueDestino = null;

            if (nuevoTipoUso != null && nuevoTipoUso == 1) {
                Usuario operador = usuarioRepository.findById(dto.getUsuarioModificacion()).orElse(null);
                Integer idUeOperador = obtenerIdUeOperador(operador);

                Integer idUe = dto.getIdUe();
                if (idUe == null && amb.getUnidadEducativa() != null) {
                    idUe = amb.getUnidadEducativa().getIdUe();
                }
                if (idUe == null) {
                    idUe = idUeOperador;
                }
                if (idUe == null) {
                    throw new IllegalArgumentException("Para ambientes de Uso Exclusivo (tipoUso = 1), debe especificar la Unidad Educativa (idUe)");
                }
                if (idUeOperador != null && !Objects.equals(idUe, idUeOperador)) {
                    throw new SecurityException("Operación no autorizada: No puede asignar ambientes exclusivos a otra Unidad Educativa");
                }
                idUeDestino = idUe;
            } else if (nuevoTipoUso != null && nuevoTipoUso == 2) {
                idUeDestino = null;
                if (!Objects.equals(tipoUsoAnterior, 2)) {
                    validarAutorizacionEscrituraAmbiente(
                            dto.getUsuarioModificacion(),
                            amb.getSieInfraestructura(),
                            2,
                            null
                    );
                }
            }

            boolean cambiaRegimen = !Objects.equals(tipoUsoAnterior, nuevoTipoUso);
            boolean cambiaUe = !Objects.equals(idUeAnterior, idUeDestino);
            if (cambiaRegimen || cambiaUe) {
                long activosVigentes = activoFijoRepository != null
                        ? activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente)
                        : 0L;
                if (activosVigentes > 0) {
                    throw new IllegalStateException(
                            "No se puede cambiar el régimen de uso ni la Unidad Educativa asignada del ambiente '"
                                    + amb.getNombreAmbiente() + "' porque registra " + activosVigentes
                                    + " activo(s) vigente(s). Traslade primero los activos del aula antes de cambiar su régimen o pertenencia.");
                }
            }

            if (nuevoTipoUso != null && nuevoTipoUso == 1) {
                final Integer targetIdUe = idUeDestino;
                ueDestino = unidadEducativaRepository.findById(targetIdUe)
                        .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + targetIdUe));

                if (amb.getSieInfraestructura() != null && ueDestino.getSieInfraestructura() != null
                        && !Objects.equals(amb.getSieInfraestructura().getIdSieInfraestructura(), ueDestino.getSieInfraestructura().getIdSieInfraestructura())) {
                    throw new IllegalArgumentException("La Unidad Educativa seleccionada (" + ueDestino.getNombreColegio()
                            + ") no pertenece a la infraestructura del ambiente (Edificio ID: "
                            + amb.getSieInfraestructura().getIdSieInfraestructura() + ")");
                }
            }

            if (dto.getNombreAmbiente() != null) {
                String nuevoNombre = dto.getNombreAmbiente().trim();
                if (nuevoNombre.isEmpty()) {
                    throw new IllegalArgumentException("El nombre del ambiente no puede estar vacío.");
                }
                if (amb.getSieInfraestructura() != null
                        && ambienteRepository
                                .existsBySieInfraestructura_IdSieInfraestructuraAndNombreAmbienteIgnoreCaseAndMarcaBajaFalseAndIdAmbienteNot(
                                        amb.getSieInfraestructura().getIdSieInfraestructura(), nuevoNombre, idAmbiente)) {
                    throw new IllegalArgumentException(
                            "Ya existe otro ambiente activo con el nombre '" + nuevoNombre + "' en este edificio escolar.");
                }
                if (!Objects.equals(nombreAnterior, nuevoNombre)) {
                    cambios.add("nombre '" + nombreAnterior + "' → '" + nuevoNombre + "'");
                }
                amb.setNombreAmbiente(nuevoNombre);
            }
            if (dto.getCategoriaEspacio() != null) {
                amb.setCategoriaEspacio(dto.getCategoriaEspacio());
            }
            if (dto.getNivelEscolar() != null) {
                amb.setNivelEscolar(dto.getNivelEscolar());
            }
            if (dto.getCapacidadAlumnos() != null) {
                if (dto.getCapacidadAlumnos() < 0) {
                    throw new IllegalArgumentException("La capacidad de alumnos debe ser un número entero mayor o igual a cero");
                }
                if (!Objects.equals(capacidadAnterior, dto.getCapacidadAlumnos())) {
                    cambios.add("aforo " + capacidadAnterior + " → " + dto.getCapacidadAlumnos() + " alumnos");
                }
                amb.setCapacidadAlumnos(dto.getCapacidadAlumnos());
            }

            if (cambiaRegimen) {
                cambios.add("régimen " + (Objects.equals(tipoUsoAnterior, 2) ? "Compartido" : "Exclusivo")
                        + " → " + (Objects.equals(nuevoTipoUso, 2) ? "Compartido" : "Exclusivo"));
            }
            amb.setTipoUso(nuevoTipoUso);

            if (nuevoTipoUso != null && nuevoTipoUso == 1) {
                amb.setUnidadEducativa(ueDestino);
            } else if (nuevoTipoUso != null && nuevoTipoUso == 2) {
                amb.setUnidadEducativa(null);
            }

            amb.setUsuarioModificacion(dto.getUsuarioModificacion());
            amb.setFechaModificacion(LocalDateTime.now());
        }

        Ambiente actualizado = ambienteRepository.save(amb);
        log.info("Ambiente ID: {} actualizado exitosamente", actualizado.getIdAmbiente());

        String nombreEdificio = actualizado.getSieInfraestructura() != null ? actualizado.getSieInfraestructura().getNombreEdificio() : "N/D";
        String resumenCambios = cambios.isEmpty() ? "actualización de ficha" : String.join("; ", cambios);
        registrarBitacora(
                dto != null ? dto.getUsuarioModificacion() : null,
                "EDICION_AMBIENTE",
                actualizado.getIdAmbiente(),
                "Edición de ambiente: " + actualizado.getNombreAmbiente()
                        + " (" + formatearRegimen(actualizado.getTipoUso(), actualizado.getUnidadEducativa())
                        + ", Edificio: " + nombreEdificio + "). Cambios: " + resumenCambios + "."
        );

        return mapToDTO(actualizado);
    }

    @Override
    @Transactional
    public void darBajaLogicaAmbiente(Integer idAmbiente, Integer usuarioModificacion) {
        log.info("Dando baja lógica al ambiente ID: {} por usuario: {}", idAmbiente, usuarioModificacion);

        Ambiente amb = ambienteRepository.findById(idAmbiente)
                .filter(a -> Boolean.FALSE.equals(a.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado o ya dado de baja con ID: " + idAmbiente));

        validarAutorizacionEscrituraAmbiente(
                usuarioModificacion,
                amb.getSieInfraestructura(),
                amb.getTipoUso(),
                amb.getUnidadEducativa() != null ? amb.getUnidadEducativa().getIdUe() : null
        );

        long activosVigentes = activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente);
        if (activosVigentes > 0) {
            throw new IllegalArgumentException("No se puede dar de baja el ambiente porque tiene " + activosVigentes + " activo(s) vigente(s) asignado(s). Primero traslade o dé de baja los activos de este espacio.");
        }

        if (historialMovimientoRepository != null
                && historialMovimientoRepository.existsTramiteAbiertoPorAmbiente(idAmbiente)) {
            throw new IllegalStateException(
                    "No se puede dar de baja el ambiente '" + amb.getNombreAmbiente()
                            + "' porque existen trámites patrimoniales abiertos que lo referencian como origen o destino.");
        }

        amb.setMarcaBaja(true);
        amb.setUsuarioModificacion(usuarioModificacion);
        amb.setFechaModificacion(LocalDateTime.now());

        ambienteRepository.save(amb);
        log.info("Baja lógica completada para ambiente ID: {}", idAmbiente);

        String nombreEdificio = amb.getSieInfraestructura() != null ? amb.getSieInfraestructura().getNombreEdificio() : "N/D";
        registrarBitacora(
                usuarioModificacion,
                "BAJA_AMBIENTE",
                amb.getIdAmbiente(),
                "Baja lógica de ambiente: " + amb.getNombreAmbiente()
                        + " (" + formatearRegimen(amb.getTipoUso(), amb.getUnidadEducativa())
                        + ", Edificio: " + nombreEdificio + ")."
        );
    }

    private Integer obtenerIdUeOperador(Usuario operador) {
        if (operador == null) {
            return null;
        }
        if (operador.getUnidadEducativa() != null) {
            return operador.getUnidadEducativa().getIdUe();
        }
        if (operador.getRol() != null && operador.getRol() == 4) {
            return unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(operador.getIdUsuario())
                    .map(UnidadEducativa::getIdUe).orElse(null);
        }
        return null;
    }

    private void validarAutorizacionEscrituraAmbiente(Integer idUsuario, SieInfraestructura infra, Integer tipoUso, Integer idUeAmbiente) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación de Director o Secretaría");
        }
        Usuario operador = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new SecurityException("Operación no autorizada: Usuario no encontrado con ID: " + idUsuario));

        if (Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException("Operación no autorizada: El usuario operador se encuentra dado de baja");
        }

        Integer rol = operador.getRol();
        if (rol == null || (rol != 4 && rol != 5)) {
            throw new SecurityException("Operación no autorizada: Solo el Director de Unidad Educativa (Rol 4) o Secretaría (Rol 5) pueden gestionar ambientes escolares");
        }

        UnidadEducativa ue = null;
        if (rol == 4) {
            if (operador.getUnidadEducativa() != null && Objects.equals(operador.getUnidadEducativa().getUsuarioDirectorTitularActual(), operador.getIdUsuario())) {
                ue = operador.getUnidadEducativa();
            } else {
                ue = unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(operador.getIdUsuario()).orElse(null);
            }
            if (ue == null) {
                throw new SecurityException("Operación no autorizada: Director sin Unidad Educativa titular activa (modo director saliente en relevo)");
            }
        } else { // rol == 5
            ue = operador.getUnidadEducativa();
            if (ue == null || Boolean.TRUE.equals(ue.getMarcaBaja())) {
                throw new SecurityException("Operación no autorizada: La Secretaría no tiene una Unidad Educativa activa asignada");
            }
        }

        if (ue.getSieInfraestructura() == null) {
            throw new SecurityException("Operación no autorizada: La Unidad Educativa no tiene infraestructura física asociada");
        }

        Integer idSieInfraestructura = infra != null ? infra.getIdSieInfraestructura() : null;
        if (idSieInfraestructura != null && !Objects.equals(idSieInfraestructura, ue.getSieInfraestructura().getIdSieInfraestructura())) {
            throw new SecurityException("Operación no autorizada: No tiene jurisdicción sobre ambientes de otra infraestructura física");
        }

        if (tipoUso != null && tipoUso == 1 && idUeAmbiente != null && !Objects.equals(idUeAmbiente, ue.getIdUe())) {
            throw new SecurityException("Operación no autorizada: El ambiente es de uso exclusivo de otra Unidad Educativa");
        }

        if (tipoUso != null && tipoUso == 2) {
            SieInfraestructura infraRef = infra != null ? infra : ue.getSieInfraestructura();
            UnidadEducativa ueResponsable = infraRef != null ? infraRef.getUeResponsable() : null;
            if (ueResponsable == null) {
                throw new SecurityException("Operación no autorizada: El edificio aún no tiene una Unidad Educativa responsable de lo compartido. La UBM debe designar primero a la U.E. responsable.");
            }
            if (!Objects.equals(ueResponsable.getIdUe(), ue.getIdUe())) {
                throw new SecurityException("Operación no autorizada: Solo el Director o Secretaría de la Unidad Educativa responsable de lo compartido ("
                        + ueResponsable.getNombreColegio() + ") puede gestionar ambientes compartidos en este predio.");
            }
        }
    }

    private void registrarBitacora(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario != null ? idUsuario : 1)
                    .accionRealizada(accion)
                    .tablaAfectada("ambientes")
                    .idRegistroAfectado(idRegistro)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("Aviso al registrar bitácora ({}) para ambiente ID {}: {}", accion, idRegistro, e.getMessage());
        }
    }

    private String formatearRegimen(Integer tipoUso, UnidadEducativa ue) {
        if (Objects.equals(tipoUso, 2)) {
            return "Uso Compartido";
        }
        return "Uso Exclusivo - " + (ue != null && ue.getNombreColegio() != null ? ue.getNombreColegio() : "U.E.");
    }

    @Override
    @Transactional(readOnly = true)
    public List<AmbienteDTO> listarTodos() {
        log.info("Consultando todos los ambientes activos del municipio");
        return ambienteRepository.findByMarcaBajaFalseOrderByNombreAmbienteAsc()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AmbienteDTO> listarPorInfraestructura(Integer idSieInfraestructura) {
        log.info("Consultando ambientes activos para infraestructura ID: {}", idSieInfraestructura);
        return ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(idSieInfraestructura)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AmbienteDTO> listarAmbientesVisiblesPorUnidadEducativa(Integer idSieInfraestructura, Integer idUe) {
        log.info("Consultando ambientes visibles para SIE Edificio: {} y UE ID: {}", idSieInfraestructura, idUe);
        List<Ambiente> lista = new ArrayList<>(ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(idSieInfraestructura, idUe));

        // Salvaguarda defensiva consistente con CatalogoActivoServiceImpl:
        // Si la U.E. tiene activos vigentes asignados a un ambiente del mismo edificio con tipoUso = 1 y ue IS NULL
        // donde activo.usuarioCustodio == idDirectorTitularUe, incluir también ese ambiente
        // (sin exponer jamás ambientes exclusivos de otra U.E. con ue.idUe != idUe).
        if (idUe != null && idSieInfraestructura != null && unidadEducativaRepository != null && activoFijoRepository != null) {
            UnidadEducativa ue = unidadEducativaRepository.findById(idUe).orElse(null);
            if (ue != null) {
                Integer idDirectorTitular = ue.getUsuarioDirectorTitularActual();
                if (idDirectorTitular == null && usuarioRepository != null) {
                    idDirectorTitular = usuarioRepository.findByUnidadEducativa_IdUeAndMarcaBajaFalse(idUe)
                            .stream()
                            .filter(u -> u.getRol() != null && u.getRol() == 4)
                            .map(Usuario::getIdUsuario)
                            .findFirst()
                            .orElse(null);
                }
                if (idDirectorTitular != null) {
                    Set<Integer> idsActuales = lista.stream().map(Ambiente::getIdAmbiente).collect(Collectors.toSet());
                    List<ActivoFijo> activosDirector = activoFijoRepository.findByUsuarioCustodioAndMarcaBajaFalse(idDirectorTitular);
                    for (ActivoFijo act : activosDirector) {
                        Ambiente ambAct = act.getAmbiente();
                        if (ambAct != null && !Boolean.TRUE.equals(ambAct.getMarcaBaja())
                                && !idsActuales.contains(ambAct.getIdAmbiente())) {
                            Integer idSieAmb = (ambAct.getSieInfraestructura() != null)
                                    ? ambAct.getSieInfraestructura().getIdSieInfraestructura()
                                    : null;
                            if (Objects.equals(idSieAmb, idSieInfraestructura)) {
                                if (Integer.valueOf(1).equals(ambAct.getTipoUso()) && ambAct.getUnidadEducativa() == null) {
                                    lista.add(ambAct);
                                    idsActuales.add(ambAct.getIdAmbiente());
                                }
                            }
                        }
                    }
                }
            }
        }

        lista.sort(Comparator.comparing(Ambiente::getNombreAmbiente, String.CASE_INSENSITIVE_ORDER));
        return lista.stream().map(this::mapToDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AmbienteDTO> listarAmbientesVisiblesPorUnidad(Integer idUe) {
        log.info("Consultando ambientes visibles para la Unidad Educativa ID: {}", idUe);
        if (idUe == null) {
            return List.of();
        }
        UnidadEducativa ue = unidadEducativaRepository.findById(idUe).orElse(null);
        if (ue != null && ue.getSieInfraestructura() != null) {
            Integer idSie = ue.getSieInfraestructura().getIdSieInfraestructura();
            return listarAmbientesVisiblesPorUnidadEducativa(idSie, idUe);
        }
        return ambienteRepository.findAmbientesVisiblesPorUeDirecta(idUe)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AmbienteDTO> listarPorInfraestructuraYNivel(Integer idSieInfraestructura, Integer nivelEscolar) {
        log.info("Consultando ambientes para infraestructura ID: {} filtrados por nivel escolar: {}", idSieInfraestructura, nivelEscolar);
        return ambienteRepository.findBySieInfraestructura_IdSieInfraestructuraAndNivelEscolarAndMarcaBajaFalse(idSieInfraestructura, nivelEscolar)
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    private AmbienteDTO mapToDTO(Ambiente amb) {
        SieInfraestructura infra = amb.getSieInfraestructura();
        UnidadEducativa ue = amb.getUnidadEducativa();
        long totalActivos = (amb.getIdAmbiente() != null && activoFijoRepository != null)
                ? activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(amb.getIdAmbiente())
                : 0L;
        return AmbienteDTO.builder()
                .idAmbiente(amb.getIdAmbiente())
                .idSieInfraestructura(infra != null ? infra.getIdSieInfraestructura() : null)
                .nombreEdificio(infra != null ? infra.getNombreEdificio() : null)
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreUnidadEducativa(ue != null ? ue.getNombreColegio() : null)
                .nombreAmbiente(amb.getNombreAmbiente())
                .tipoUso(amb.getTipoUso())
                .categoriaEspacio(amb.getCategoriaEspacio())
                .nivelEscolar(amb.getNivelEscolar())
                .capacidadAlumnos(amb.getCapacidadAlumnos())
                .marcaBaja(amb.getMarcaBaja())
                .totalActivos(totalActivos)
                .build();
    }
}

