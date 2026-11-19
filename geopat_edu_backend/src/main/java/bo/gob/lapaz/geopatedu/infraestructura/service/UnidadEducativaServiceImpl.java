package bo.gob.lapaz.geopatedu.infraestructura.service;

import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class UnidadEducativaServiceImpl implements UnidadEducativaService {

    private final UnidadEducativaRepository unidadEducativaRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UsuarioRepository usuarioRepository;

    @Override
    @Transactional
    public UnidadEducativaDTO registrarUnidadEducativa(UnidadEducativaCreateDTO dto) {
        log.info("Registrando nueva Unidad Educativa con código SIE académico: {}", dto.getCodigoSieAcademico());

        if (unidadEducativaRepository.findByCodigoSieAcademicoAndMarcaBajaFalse(dto.getCodigoSieAcademico()).isPresent()) {
            log.warn("Intento de registrar SIE académico ya existente: {}", dto.getCodigoSieAcademico());
            throw new IllegalArgumentException("Ya existe una unidad educativa con el código SIE académico: " + dto.getCodigoSieAcademico());
        }

        SieInfraestructura infra = sieInfraestructuraRepository.findById(dto.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException("Infraestructura no encontrada con ID: " + dto.getIdSieInfraestructura()));

        UnidadEducativa ue = new UnidadEducativa();
        ue.setSieInfraestructura(infra);
        ue.setNombreColegio(dto.getNombreColegio().trim());
        ue.setCodigoSieAcademico(dto.getCodigoSieAcademico().trim());
        ue.setTurno(dto.getTurno());
        ue.setNivelEducativo(dto.getNivelEducativo());
        ue.setCantidadEstudiantes(dto.getCantidadEstudiantes() != null ? dto.getCantidadEstudiantes() : 0);
        ue.setUsuarioCreacion(dto.getUsuarioCreacion());
        ue.setFechaCreacion(LocalDateTime.now());
        ue.setMarcaBaja(false);

        UnidadEducativa guardada = unidadEducativaRepository.save(ue);
        log.info("Unidad Educativa creada con éxito, ID: {}", guardada.getIdUe());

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

