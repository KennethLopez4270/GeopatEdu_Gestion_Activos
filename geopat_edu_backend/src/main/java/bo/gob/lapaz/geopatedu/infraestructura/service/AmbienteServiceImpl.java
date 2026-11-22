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

    @Override
    @Transactional
    public AmbienteDTO registrarAmbiente(AmbienteCreateDTO dto) {
        log.info("Registrando nuevo ambiente pedagógico '{}' para edificio ID: {}",
                dto.getNombreAmbiente(), dto.getIdSieInfraestructura());

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        Ambiente amb = new Ambiente();
        amb.setSieInfraestructura(infra);
        amb.setNombreAmbiente(dto.getNombreAmbiente().trim());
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
                idUe = usuarioRepository.findById(dto.getUsuarioCreacion())
                        .map(u -> u.getUnidadEducativa() != null ? u.getUnidadEducativa().getIdUe() : null)
                        .orElse(null);
            }
            if (idUe == null) {
                throw new IllegalArgumentException("Para ambientes de Uso Exclusivo (tipoUso = 1), debe especificar la Unidad Educativa (idUe)");
            }
            final Integer finalIdUe = idUe;
            UnidadEducativa ue = unidadEducativaRepository.findById(finalIdUe)
                    .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + finalIdUe));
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

        validarRolOperadorDmeOUbm(dto != null ? dto.getUsuarioModificacion() : null);

        Ambiente amb = ambienteRepository.findById(idAmbiente)
                .filter(a -> Boolean.FALSE.equals(a.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado o inactivo con ID: " + idAmbiente));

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
                Integer idUe = dto.getIdUe();
                if (idUe == null && amb.getUnidadEducativa() != null) {
                    idUe = amb.getUnidadEducativa().getIdUe();
                }
                if (idUe == null) {
                    throw new IllegalArgumentException("Para ambientes de Uso Exclusivo (tipoUso = 1), debe especificar la Unidad Educativa (idUe)");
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

    private void validarRolOperadorDmeOUbm(Integer idUsuario) {
        if (idUsuario == null || usuarioRepository == null) {
            return;
        }
        Usuario usuario = usuarioRepository.findById(idUsuario).orElse(null);
        if (usuario != null && usuario.getRol() != null) {
            int rol = usuario.getRol();
            if (rol != 1 && rol != 3) {
                throw new SecurityException("Operación no autorizada: Se requiere rol UBM (Rol 1) o DME (Rol 3) para modificar el ambiente");
            }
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

    @Override
    @Transactional
    public void darBajaLogicaAmbiente(Integer idAmbiente, Integer usuarioModificacion) {
        log.info("Dando baja lógica al ambiente ID: {} por usuario: {}", idAmbiente, usuarioModificacion);

        Ambiente amb = ambienteRepository.findById(idAmbiente)
                .filter(a -> Boolean.FALSE.equals(a.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado o ya dado de baja con ID: " + idAmbiente));

        amb.setMarcaBaja(true);
        amb.setUsuarioModificacion(usuarioModificacion);
        amb.setFechaModificacion(LocalDateTime.now());

        ambienteRepository.save(amb);
        log.info("Baja lógica completada para ambiente ID: {}", idAmbiente);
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

