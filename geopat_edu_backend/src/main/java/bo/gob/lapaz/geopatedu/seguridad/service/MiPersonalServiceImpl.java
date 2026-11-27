package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.RegistrarPersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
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
    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of(
            "PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");

    private final UsuarioRepository usuarioRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final PasswordEncoder passwordEncoder;
    private final RelevoCustodiaRepository relevoCustodiaRepository;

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
    public PersonalApoyoDTO registrarPersonal(Integer idDirectorAutenticado, RegistrarPersonalApoyoDTO dto) {
        UnidadEducativa ueTitular = resolverUeTitularDeDirector(idDirectorAutenticado);

        if (dto == null) {
            throw new IllegalArgumentException("Los datos del nuevo funcionario son obligatorios.");
        }

        String ci = dto.getCarnetIdentidad() != null ? dto.getCarnetIdentidad().trim() : "";
        String nombres = dto.getNombres() != null ? dto.getNombres().trim() : "";
        String apellidos = dto.getApellidos() != null ? dto.getApellidos().trim() : "";
        String password = dto.getPassword() != null ? dto.getPassword() : "";

        if (ci.isBlank() || nombres.isBlank() || apellidos.isBlank()) {
            throw new IllegalArgumentException("Carnet de identidad, nombres y apellidos son obligatorios.");
        }
        if (password.isBlank() || !password.equals(password.trim())) {
            throw new IllegalArgumentException("La contraseña inicial no puede ser solo espacios ni contener espacios al inicio o al final.");
        }
        if (password.length() < 6 || password.length() > 100) {
            throw new IllegalArgumentException("La contraseña inicial debe tener entre 6 y 100 caracteres.");
        }
        if (dto.getRol() == null || !ROLES_APOYO.contains(dto.getRol())) {
            throw new IllegalArgumentException("Solo se puede registrar personal de apoyo con Rol 5 (Secretaría) o Rol 6 (Conserje).");
        }
        if (usuarioRepository.existsByCarnetIdentidad(ci)) {
            throw new IllegalArgumentException("Ya existe un usuario registrado con el carnet de identidad: " + ci);
        }

        // Regla consistente de cupo máximo: 1 Secretaría (Rol 5) y 1 Conserje (Rol 6) activos por U.E.
        validarCupoPuestoEnUe(dto.getRol(), ueTitular.getIdUe());

        Usuario nuevo = new Usuario();
        nuevo.setCarnetIdentidad(ci);
        nuevo.setNombres(nombres);
        nuevo.setApellidos(apellidos);
        nuevo.setContrasenaHash(passwordEncoder.encode(password));
        nuevo.setRol(dto.getRol());
        // Asignación automática y forzada a la U.E. titular del Director autenticado
        nuevo.setUnidadEducativa(ueTitular);
        nuevo.setMarcaBaja(false);
        nuevo.setFechaCreacion(LocalDateTime.now());
        nuevo.setUsuarioCreacion(idDirectorAutenticado);

        Usuario guardado = usuarioRepository.save(nuevo);

        String detalleRegistro = "Registro de personal de apoyo: " + formatearResumenPersonal(guardado, ueTitular) + ".";
        registrarBitacoraSegura(idDirectorAutenticado, "REGISTRO_PERSONAL_APOYO", guardado, detalleRegistro);

        log.info("Director ID {} registró al nuevo funcionario ID {} (CI: {}, Rol {}) en la UE ID {}",
                idDirectorAutenticado, guardado.getIdUsuario(), guardado.getCarnetIdentidad(),
                guardado.getRol(), ueTitular.getIdUe());

        return mapToPersonalDTO(guardado);
    }

    @Override
    @Transactional
    public PersonalApoyoDTO actualizarPersonal(
            Integer idDirectorAutenticado, Integer idUsuarioObjetivo, PersonalApoyoUpdateDTO dto) {
        UnidadEducativa ueTitular = resolverUeTitularDeDirector(idDirectorAutenticado);

        if (idUsuarioObjetivo == null || dto == null) {
            throw new IllegalArgumentException("El ID y los datos del funcionario a editar son obligatorios.");
        }

        Usuario objetivo = usuarioRepository.findById(idUsuarioObjetivo)
                .orElseThrow(() -> new EntityNotFoundException("Funcionario no encontrado con ID: " + idUsuarioObjetivo));

        if (Boolean.TRUE.equals(objetivo.getMarcaBaja())) {
            throw new IllegalStateException(
                    "No se puede editar un funcionario inactivo o dado de baja lógica.");
        }

        if (objetivo.getRol() == null || !ROLES_APOYO.contains(objetivo.getRol())) {
            throw new SecurityException(
                    "Acceso denegado: Solo puede editar personal de apoyo (Secretaría Rol 5 o Conserje Rol 6) de su Unidad Educativa.");
        }

        if (objetivo.getUnidadEducativa() == null
                || !Objects.equals(objetivo.getUnidadEducativa().getIdUe(), ueTitular.getIdUe())) {
            throw new SecurityException(
                    "Acceso denegado: El funcionario no pertenece a su Unidad Educativa titular.");
        }

        String ci = dto.getCarnetIdentidad() != null ? dto.getCarnetIdentidad().trim() : "";
        String nombres = dto.getNombres() != null ? dto.getNombres().trim() : "";
        String apellidos = dto.getApellidos() != null ? dto.getApellidos().trim() : "";

        if (ci.isBlank() || nombres.isBlank() || apellidos.isBlank()) {
            throw new IllegalArgumentException("Carnet de identidad, nombres y apellidos son obligatorios.");
        }

        if (dto.getRol() == null || !ROLES_APOYO.contains(dto.getRol())) {
            throw new IllegalArgumentException(
                    "Solo se permite asignar cargo de Secretaría (Rol 5) o Conserje (Rol 6).");
        }

        if (usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot(ci, idUsuarioObjetivo)) {
            throw new IllegalArgumentException("Ya existe otro usuario registrado con el carnet de identidad: " + ci);
        }

        boolean actualizarPassword = dto.getPassword() != null && !dto.getPassword().isEmpty();
        if (actualizarPassword) {
            String pwd = dto.getPassword();
            if (pwd.isBlank() || !pwd.equals(pwd.trim())) {
                throw new IllegalArgumentException("La contraseña no puede ser solo espacios ni contener espacios al inicio o al final.");
            }
            int len = pwd.length();
            if (len < 6 || len > 100) {
                throw new IllegalArgumentException("La contraseña debe tener entre 6 y 100 caracteres.");
            }
        }

        // Validar cupo máximo del cargo en la U.E. titular excluyendo al propio usuario
        var ocupanteOpt = usuarioRepository
                .findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(
                        dto.getRol(), ueTitular.getIdUe(), idUsuarioObjetivo);
        if (ocupanteOpt.isPresent()) {
            Usuario ocupante = ocupanteOpt.get();
            String nombreCargo = dto.getRol() == 5 ? "Secretaría (Rol 5)" : "Conserje (Rol 6)";
            String nombreOcupante = ((ocupante.getNombres() != null ? ocupante.getNombres() : "") + " "
                    + (ocupante.getApellidos() != null ? ocupante.getApellidos() : "")).trim();
            throw new IllegalArgumentException(
                    "La Unidad Educativa ya cuenta con un(a) " + nombreCargo + " activo(a): "
                            + nombreOcupante + " (CI: " + ocupante.getCarnetIdentidad() + ").");
        }

        String ciAnterior = objetivo.getCarnetIdentidad();
        String nombresAnterior = objetivo.getNombres();
        String apellidosAnterior = objetivo.getApellidos();
        Integer rolAnterior = objetivo.getRol();
        objetivo.setCarnetIdentidad(ci);
        objetivo.setNombres(nombres);
        objetivo.setApellidos(apellidos);
        if (actualizarPassword) {
            objetivo.setContrasenaHash(passwordEncoder.encode(dto.getPassword()));
        }
        objetivo.setRol(dto.getRol());
        // La U.E. nunca cambia en edición por Director: se preserva ueTitular
        objetivo.setUnidadEducativa(ueTitular);
        objetivo.setUsuarioModificacion(idDirectorAutenticado);
        objetivo.setFechaModificacion(LocalDateTime.now());

        Usuario guardado = usuarioRepository.save(objetivo);

        java.util.ArrayList<String> cambios = new java.util.ArrayList<>();
        if (!Objects.equals(ciAnterior, ci)) cambios.add("carnet de identidad");
        if (!Objects.equals(nombresAnterior, nombres)) cambios.add("nombres");
        if (!Objects.equals(apellidosAnterior, apellidos)) cambios.add("apellidos");
        if (actualizarPassword) cambios.add("contraseña actualizada");
        if (!Objects.equals(rolAnterior, dto.getRol())) {
            cambios.add("cargo (de " + nombreRolLegible(rolAnterior) + " a " + nombreRolLegible(dto.getRol()) + ")");
        }
        String resumenCambios = cambios.isEmpty() ? "datos confirmados sin variación" : String.join(", ", cambios);
        String detalleEdicion = "Edición de personal de apoyo: " + formatearResumenPersonal(guardado, ueTitular)
                + ". Cambios: " + resumenCambios + ".";
        registrarBitacoraSegura(idDirectorAutenticado, "EDICION_PERSONAL_APOYO", guardado, detalleEdicion);

        log.info("Director ID {} editó al funcionario ID {} (Rol {} -> {}) en la UE ID {}",
                idDirectorAutenticado, guardado.getIdUsuario(), rolAnterior, guardado.getRol(), ueTitular.getIdUe());

        return mapToPersonalDTO(guardado);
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

        // Regla consistente de cupo máximo: 1 Secretaría (Rol 5) y 1 Conserje (Rol 6) activos por U.E.
        validarCupoPuestoEnUe(objetivo.getRol(), ueTitular.getIdUe());

        objetivo.setUnidadEducativa(ueTitular);
        objetivo.setUsuarioModificacion(idDirectorAutenticado);
        objetivo.setFechaModificacion(LocalDateTime.now());
        Usuario guardado = usuarioRepository.save(objetivo);

        String detalleVinc = "Vinculación de personal de apoyo: " + formatearResumenPersonal(guardado, ueTitular) + ".";
        registrarBitacoraSegura(idDirectorAutenticado, "VINCULACION_PERSONAL_APOYO", guardado, detalleVinc);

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

        String detalleDesv = "Desvinculación de personal de apoyo: " + formatearNombreYRol(guardado)
                + " de " + formatearUeLegible(ueTitular) + " (queda libre sin U.E. asignada).";
        registrarBitacoraSegura(idDirectorAutenticado, "DESVINCULACION_PERSONAL_APOYO", guardado, detalleDesv);

        log.info("Director ID {} desvinculó al funcionario ID {} (Rol {}) de la UE ID {} (marcaBaja permanece false)",
                idDirectorAutenticado, guardado.getIdUsuario(), guardado.getRol(), ueTitular.getIdUe());

        return mapToPersonalDTO(guardado);
    }

    private void validarCupoPuestoEnUe(Integer rol, Integer idUe) {
        if (usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(rol, idUe)) {
            String nombreCargo = rol == 5 ? "Secretaría (Rol 5)" : "Conserje (Rol 6)";
            throw new IllegalArgumentException(
                    "La Unidad Educativa ya cuenta con un(a) " + nombreCargo
                            + " activo(a) (máx. 1 por puesto). Desvincule primero al funcionario actual para registrar o vincular otro.");
        }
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

        if (relevoCustodiaRepository != null
                && relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                        idDirector, ESTADOS_RELEVO_ABIERTO)) {
            throw new SecurityException(
                    "Acceso denegado: Un Director Saliente con relevo de custodia en curso no puede gestionar el personal de apoyo.");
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
                .codigoSieAcademico(ue != null ? ue.getCodigoSieAcademico() : null)
                .marcaBaja(u.getMarcaBaja())
                .build();
    }

    private void registrarBitacoraSegura(Integer idOperador, String accion, Usuario objetivo, String detalleCambio) {
        if (bitacoraAuditoriaService == null) return;
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idOperador)
                    .accionRealizada(accion)
                    .tablaAfectada("usuarios")
                    .idRegistroAfectado(objetivo != null ? objetivo.getIdUsuario() : null)
                    .detalleCambio(detalleCambio)
                    .codigoUuidRespaldo(UUID.randomUUID().toString())
                    .build());
        } catch (Exception ex) {
            log.warn("Aviso al registrar bitácora en MiPersonalServiceImpl: {}", ex.getMessage());
        }
    }

    private String nombreRolLegible(Integer rol) {
        if (rol == null) return "Sin rol";
        return switch (rol) {
            case 5 -> "Secretaría U.E.";
            case 6 -> "Conserje U.E.";
            default -> "Rol " + rol;
        };
    }

    private String formatearUeLegible(UnidadEducativa ue) {
        if (ue == null) return "sin U.E. asignada";
        String sie = ue.getCodigoSieAcademico() != null && !ue.getCodigoSieAcademico().isBlank()
                ? " — SIE: " + ue.getCodigoSieAcademico()
                : "";
        return ue.getNombreColegio() + sie;
    }

    private String formatearNombreYRol(Usuario u) {
        String nombre = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        return nombre + " (CI: " + u.getCarnetIdentidad() + ", Rol: " + nombreRolLegible(u.getRol()) + ")";
    }

    private String formatearResumenPersonal(Usuario u, UnidadEducativa ue) {
        String nombre = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        return nombre + " (CI: " + u.getCarnetIdentidad() + ", Rol: " + nombreRolLegible(u.getRol())
                + ", " + formatearUeLegible(ue) + ")";
    }
}
