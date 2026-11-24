package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MiPersonalServiceImpl implements MiPersonalService {

    private static final List<Integer> ROLES_APOYO = List.of(5, 6);

    private final UsuarioRepository usuarioRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    @Override
    @Transactional(readOnly = true)
    public MiPersonalResumenDTO obtenerMiPersonal(Integer idDirectorAutenticado) {
        UnidadEducativa ueTitular = resolverUeTitularDeDirector(idDirectorAutenticado);

        List<PersonalApoyoDTO> asignado = usuarioRepository
                .findByRolInAndUnidadEducativa_IdUeAndMarcaBajaFalseOrderByApellidosAsc(ROLES_APOYO, ueTitular.getIdUe())
                .stream()
                .map(this::mapToPersonalDTO)
                .toList();

        List<PersonalApoyoDTO> disponible = usuarioRepository
                .findByRolInAndUnidadEducativaIsNullAndMarcaBajaFalseOrderByApellidosAsc(ROLES_APOYO)
                .stream()
                .map(this::mapToPersonalDTO)
                .toList();

        return MiPersonalResumenDTO.builder()
                .idUe(ueTitular.getIdUe())
                .nombreColegio(ueTitular.getNombreColegio())
                .codigoSieAcademico(ueTitular.getCodigoSieAcademico())
                .turno(ueTitular.getTurno())
                .personalAsignado(asignado)
                .personalDisponible(disponible)
                .build();
    }

    @Override
    @Transactional
    public PersonalApoyoDTO vincularPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo) {
        UnidadEducativa ueTitular = resolverUeTitularDeDirector(idDirectorAutenticado);

        if (idUsuarioObjetivo == null) {
            throw new IllegalArgumentException("Debe especificar el ID del funcionario a vincular.");
        }

        Usuario objetivo = usuarioRepository.findById(idUsuarioObjetivo)
                .filter(u -> Boolean.FALSE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Funcionario no encontrado o inactivo con ID: " + idUsuarioObjetivo));

        if (objetivo.getRol() == null || !ROLES_APOYO.contains(objetivo.getRol())) {
            throw new IllegalArgumentException("Solo se puede vincular personal de apoyo con Rol 5 (Secretaría) o Rol 6 (Conserje).");
        }

        if (objetivo.getUnidadEducativa() != null) {
            throw new IllegalArgumentException("El funcionario ya se encuentra vinculado a otra Unidad Educativa.");
        }

        objetivo.setUnidadEducativa(ueTitular);
        objetivo.setUsuarioModificacion(idDirectorAutenticado);
        objetivo.setFechaModificacion(LocalDateTime.now());
        Usuario guardado = usuarioRepository.save(objetivo);

        registrarBitacoraSegura(idDirectorAutenticado,
                "VINCULAR_PERSONAL_APOYO_UE_" + ueTitular.getIdUe() + "_USUARIO_" + guardado.getIdUsuario());

        log.info("Director ID {} vinculó al funcionario ID {} (Rol {}) a la UE ID {}",
                idDirectorAutenticado, guardado.getIdUsuario(), guardado.getRol(), ueTitular.getIdUe());

        return mapToPersonalDTO(guardado);
    }

    @Override
    @Transactional
    public PersonalApoyoDTO desvincularPersonal(Integer idDirectorAutenticado, Integer idUsuarioObjetivo) {
        UnidadEducativa ueTitular = resolverUeTitularDeDirector(idDirectorAutenticado);

        if (idUsuarioObjetivo == null) {
            throw new IllegalArgumentException("Debe especificar el ID del funcionario a desvincular.");
        }

        Usuario objetivo = usuarioRepository.findById(idUsuarioObjetivo)
                .filter(u -> Boolean.FALSE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new IllegalArgumentException("Funcionario no encontrado o inactivo con ID: " + idUsuarioObjetivo));

        if (objetivo.getRol() == null || !ROLES_APOYO.contains(objetivo.getRol())) {
            throw new SecurityException("Acceso denegado: Solo puede desvincular personal de apoyo (Secretaría o Conserje) de su Unidad Educativa.");
        }

        if (objetivo.getUnidadEducativa() == null
                || !Objects.equals(objetivo.getUnidadEducativa().getIdUe(), ueTitular.getIdUe())) {
            throw new SecurityException("Acceso denegado: El funcionario no pertenece a su Unidad Educativa titular.");
        }

        // Desvinculación limpia: id_ue = NULL sin alterar marca_baja (cuenta activa y libre preservando historial)
        objetivo.setUnidadEducativa(null);
        objetivo.setUsuarioModificacion(idDirectorAutenticado);
        objetivo.setFechaModificacion(LocalDateTime.now());
        Usuario guardado = usuarioRepository.save(objetivo);

        registrarBitacoraSegura(idDirectorAutenticado,
                "DESVINCULAR_PERSONAL_APOYO_UE_" + ueTitular.getIdUe() + "_USUARIO_" + guardado.getIdUsuario());

        log.info("Director ID {} desvinculó al funcionario ID {} (Rol {}) de la UE ID {} (marcaBaja permanece false)",
                idDirectorAutenticado, guardado.getIdUsuario(), guardado.getRol(), ueTitular.getIdUe());

        return mapToPersonalDTO(guardado);
    }

    private UnidadEducativa resolverUeTitularDeDirector(Integer idDirector) {
        if (idDirector == null) {
            throw new SecurityException("Acceso denegado: Se requiere autenticación como Director Titular de Unidad Educativa (Rol 4).");
        }
        Usuario director = usuarioRepository.findById(idDirector)
                .filter(u -> Boolean.FALSE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new SecurityException("Acceso denegado: Usuario director no encontrado o inactivo."));

        if (director.getRol() == null || director.getRol() != 4) {
            throw new SecurityException("Acceso denegado: El módulo 'Mi Personal' es exclusivo para Directores de Unidad Educativa (Rol 4).");
        }

        return unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(idDirector)
                .orElseThrow(() -> new SecurityException(
                        "Acceso denegado: Solo un Director Titular en ejercicio con Unidad Educativa vigente puede gestionar su personal de apoyo."));
    }

    private PersonalApoyoDTO mapToPersonalDTO(Usuario u) {
        String nombreCompleto = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        String nombreRol = switch (u.getRol() != null ? u.getRol() : 0) {
            case 5 -> "Secretaría de Unidad Educativa";
            case 6 -> "Conserje de Unidad Educativa";
            default -> "Personal";
        };
        UnidadEducativa ue = u.getUnidadEducativa();
        return PersonalApoyoDTO.builder()
                .idUsuario(u.getIdUsuario())
                .carnetIdentidad(u.getCarnetIdentidad())
                .nombres(u.getNombres())
                .apellidos(u.getApellidos())
                .nombreCompleto(nombreCompleto)
                .rol(u.getRol())
                .nombreRol(nombreRol)
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreColegio(ue != null ? ue.getNombreColegio() : null)
                .build();
    }

    private void registrarBitacoraSegura(Integer idUsuario, String accion) {
        if (bitacoraAuditoriaService == null) return;
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario)
                    .accionRealizada(accion)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception ex) {
            log.warn("Aviso al registrar bitácora en MiPersonalServiceImpl: {}", ex.getMessage());
        }
    }
}
