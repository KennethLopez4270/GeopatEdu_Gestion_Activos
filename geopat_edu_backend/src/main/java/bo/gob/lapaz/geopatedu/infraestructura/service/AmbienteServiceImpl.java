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
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AmbienteServiceImpl implements AmbienteService {

    private final AmbienteRepository ambienteRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final ActivoFijoRepository activoFijoRepository;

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

        validarAutorizacionEscrituraAmbiente(dto.getUsuarioCreacion(), dto.getIdSieInfraestructura(), dto.getTipoUso(), dto.getIdUe());

        Ambiente amb = new Ambiente();
        amb.setSieInfraestructura(infra);
        amb.setNombreAmbiente(dto.getNombreAmbiente() != null ? dto.getNombreAmbiente().trim() : "");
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
                amb.getSieInfraestructura() != null ? amb.getSieInfraestructura().getIdSieInfraestructura() : null,
                amb.getTipoUso(),
                amb.getUnidadEducativa() != null ? amb.getUnidadEducativa().getIdUe() : null
        );

        if (dto != null) {
            if (dto.getNombreAmbiente() != null && !dto.getNombreAmbiente().isBlank()) {
                amb.setNombreAmbiente(dto.getNombreAmbiente().trim());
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
                amb.setCapacidadAlumnos(dto.getCapacidadAlumnos());
            }

            Integer nuevoTipoUso = dto.getTipoUso() != null ? dto.getTipoUso() : amb.getTipoUso();
            amb.setTipoUso(nuevoTipoUso);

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

                final Integer targetIdUe = idUe;
                UnidadEducativa ue = unidadEducativaRepository.findById(targetIdUe)
                        .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + targetIdUe));

                if (amb.getSieInfraestructura() != null && ue.getSieInfraestructura() != null
                        && !Objects.equals(amb.getSieInfraestructura().getIdSieInfraestructura(), ue.getSieInfraestructura().getIdSieInfraestructura())) {
                    throw new IllegalArgumentException("La Unidad Educativa seleccionada (" + ue.getNombreColegio()
                            + ") no pertenece a la infraestructura del ambiente (Edificio ID: "
                            + amb.getSieInfraestructura().getIdSieInfraestructura() + ")");
                }
                amb.setUnidadEducativa(ue);
            } else if (nuevoTipoUso != null && nuevoTipoUso == 2) {
                amb.setUnidadEducativa(null);
            }

            amb.setUsuarioModificacion(dto.getUsuarioModificacion());
            amb.setFechaModificacion(LocalDateTime.now());
        }

        Ambiente actualizado = ambienteRepository.save(amb);
        log.info("Ambiente ID: {} actualizado exitosamente", actualizado.getIdAmbiente());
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
                amb.getSieInfraestructura() != null ? amb.getSieInfraestructura().getIdSieInfraestructura() : null,
                amb.getTipoUso(),
                amb.getUnidadEducativa() != null ? amb.getUnidadEducativa().getIdUe() : null
        );

        long activosVigentes = activoFijoRepository.countByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente);
        if (activosVigentes > 0) {
            throw new IllegalArgumentException("No se puede dar de baja el ambiente porque tiene " + activosVigentes + " activo(s) vigente(s) asignado(s). Primero traslade o dé de baja los activos de este espacio.");
        }

        amb.setMarcaBaja(true);
        amb.setUsuarioModificacion(usuarioModificacion);
        amb.setFechaModificacion(LocalDateTime.now());

        ambienteRepository.save(amb);
        log.info("Baja lógica completada para ambiente ID: {}", idAmbiente);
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

    private void validarAutorizacionEscrituraAmbiente(Integer idUsuario, Integer idSieInfraestructura, Integer tipoUso, Integer idUeAmbiente) {
        if (idUsuario == null) {
            throw new SecurityException("Operación no autorizada: Se requiere autenticación de Director o Secretaría");
        }
        Usuario operador = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new SecurityException("Operación no autorizada: Usuario no encontrado con ID: " + idUsuario));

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

        if (idSieInfraestructura != null && !Objects.equals(idSieInfraestructura, ue.getSieInfraestructura().getIdSieInfraestructura())) {
            throw new SecurityException("Operación no autorizada: No tiene jurisdicción sobre ambientes de otra infraestructura física");
        }

        if (tipoUso != null && tipoUso == 1 && idUeAmbiente != null && !Objects.equals(idUeAmbiente, ue.getIdUe())) {
            throw new SecurityException("Operación no autorizada: El ambiente es de uso exclusivo de otra Unidad Educativa");
        }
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
        return ambienteRepository.findAmbientesVisiblesPorUnidadEducativa(idSieInfraestructura, idUe)
                .stream()
                .map(this::mapToDTO)
                .toList();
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
            List<AmbienteDTO> resultado = listarAmbientesVisiblesPorUnidadEducativa(idSie, idUe);
            if (!resultado.isEmpty()) {
                return resultado;
            }
        }
        List<AmbienteDTO> resDirecta = ambienteRepository.findAmbientesVisiblesPorUeDirecta(idUe)
                .stream()
                .map(this::mapToDTO)
                .toList();
        if (!resDirecta.isEmpty()) {
            return resDirecta;
        }
        if (ue != null && ue.getSieInfraestructura() != null) {
            return listarPorInfraestructura(ue.getSieInfraestructura().getIdSieInfraestructura());
        }
        return List.of();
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
                .build();
    }
}

