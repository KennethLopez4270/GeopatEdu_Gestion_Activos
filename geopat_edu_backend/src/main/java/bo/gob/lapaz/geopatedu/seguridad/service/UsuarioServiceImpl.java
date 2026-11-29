package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.common.security.PoliticaContrasena;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.AuthResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.CambioContrasenaDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.TokenValidacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDemostracionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import io.jsonwebtoken.Claims;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of(
            "PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");

    private final UsuarioRepository usuarioRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ActivoFijoRepository activoFijoRepository;

    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponseDTO autenticar(LoginRequestDTO dto) {
        return autenticar(dto, "127.0.0.1");
    }

    @Override
    @Transactional(noRollbackFor = ResponseStatusException.class)
    public AuthResponseDTO autenticar(LoginRequestDTO dto, String ipCliente) {
        // Ignorar el campo ipOrigen provisto por el cliente para evitar spoofing; tomar
        // la IP real de la petición HTTP.
        String ipRegistro = (ipCliente != null && !ipCliente.isBlank()) ? ipCliente : "127.0.0.1";
        String ciIngresado = dto.getCarnetIdentidad() != null ? dto.getCarnetIdentidad().trim() : "";
        log.info("Intento de inicio de sesión para CI: {} desde IP real: {}", ciIngresado, ipRegistro);
        Usuario usuario = usuarioRepository.findByCarnetIdentidadAndMarcaBajaFalse(ciIngresado)
                .orElse(null);

        if (usuario == null) {
            log.warn("Autenticación fallida: usuario no encontrado o inactivo para CI: {}", ciIngresado);
            registrarIntentoLoginFallido(null, ciIngresado, ipRegistro, "usuario inexistente o inactivo");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }

        if (!passwordEncoder.matches(dto.getPassword(), usuario.getContrasenaHash())) {
            log.warn("Autenticación fallida: contraseña incorrecta para CI: {}", ciIngresado);
            registrarIntentoLoginFallido(usuario, ciIngresado, ipRegistro, "contraseña incorrecta");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
        }

        if (bitacoraAuditoriaService != null) {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(usuario.getIdUsuario())
                    .accionRealizada("INICIO_SESION")
                    .tablaAfectada("usuarios")
                    .idRegistroAfectado(usuario.getIdUsuario())
                    .detalleCambio("Inicio de sesión exitoso: " + formatearNombreCiRol(usuario) + ".")
                    .ipOrigen(ipRegistro)
                    .build());
        }

        String token = jwtService.generarToken(usuario);
        boolean requiereCambioPassword = "123456".equals(dto.getPassword())
                || PoliticaContrasena.CONTRASENA_POR_DEFECTO.equals(dto.getPassword());
        log.info("Inicio de sesión exitoso para usuario ID: {} (rol: {}) con JWT generado", usuario.getIdUsuario(),
                usuario.getRol());

        return AuthResponseDTO.builder()
                .idUsuario(usuario.getIdUsuario())
                .carnetIdentidad(usuario.getCarnetIdentidad())
                .nombres(usuario.getNombres())
                .apellidos(usuario.getApellidos())
                .rol(usuario.getRol())
                .idUe(usuario.getUnidadEducativa() != null ? usuario.getUnidadEducativa().getIdUe() : null)
                .nombreColegio(
                        usuario.getUnidadEducativa() != null ? usuario.getUnidadEducativa().getNombreColegio() : null)
                .token(token)
                .requiereCambioPassword(requiereCambioPassword)
                .build();
    }

    @Override
    @Transactional
    public void cambiarMiContrasena(Integer idUsuarioAutenticado, CambioContrasenaDTO dto) {
        if (idUsuarioAutenticado == null) {
            throw new SecurityException("Acceso denegado: operador autenticado requerido para cambiar la contraseña.");
        }
        if (dto == null) {
            throw new IllegalArgumentException("Debe proporcionar la contraseña actual, la nueva contraseña y su confirmación.");
        }

        Usuario usuario = usuarioRepository.findById(idUsuarioAutenticado)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuarioAutenticado));
        if (Boolean.TRUE.equals(usuario.getMarcaBaja())) {
            throw new SecurityException("La cuenta de usuario se encuentra inactiva y no puede modificar su contraseña.");
        }

        String actual = dto.getPasswordActual();
        String nueva = dto.getPasswordNueva();
        String confirmacion = dto.getConfirmacionPassword();

        if (actual == null || actual.isBlank() || !passwordEncoder.matches(actual, usuario.getContrasenaHash())) {
            throw new IllegalArgumentException("La contraseña actual es incorrecta");
        }
        PoliticaContrasena.validar(nueva);
        if (confirmacion == null || confirmacion.isBlank() || !nueva.equals(confirmacion)) {
            throw new IllegalArgumentException("La confirmación de contraseña no coincide con la nueva contraseña.");
        }
        if (nueva.equals(actual)) {
            throw new IllegalArgumentException("La nueva contraseña debe ser distinta a la contraseña actual.");
        }
        if ("123456".equals(nueva) || PoliticaContrasena.CONTRASENA_POR_DEFECTO.equals(nueva)) {
            throw new IllegalArgumentException(
                    "La nueva contraseña no puede ser la clave por defecto (" + PoliticaContrasena.CONTRASENA_POR_DEFECTO + ").");
        }

        usuario.setContrasenaHash(passwordEncoder.encode(nueva));
        usuario.setFechaModificacion(LocalDateTime.now());
        usuario.setUsuarioModificacion(idUsuarioAutenticado);
        usuarioRepository.save(usuario);

        if (bitacoraAuditoriaService != null) {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(usuario.getIdUsuario())
                    .accionRealizada("CAMBIO_CONTRASENA_PROPIA")
                    .tablaAfectada("usuarios")
                    .idRegistroAfectado(usuario.getIdUsuario())
                    .detalleCambio("Cambio de contraseña propia realizado por " + formatearNombreCiRol(usuario) + ".")
                    .build());
        }
        log.info("Cambio de contraseña propia completado para usuario ID: {}", usuario.getIdUsuario());
    }

    @Override
    @Transactional
    public void restablecerContrasena(Integer idUsuarioObjetivo, Integer idOperador) {
        if (idOperador == null) {
            throw new SecurityException("Acceso denegado: operador autenticado requerido para restablecer contraseñas.");
        }
        Usuario operador = usuarioRepository.findById(idOperador)
                .orElseThrow(() -> new SecurityException("Operador autenticado no encontrado."));
        if (Boolean.TRUE.equals(operador.getMarcaBaja()) || operador.getRol() == null || operador.getRol() != 1) {
            throw new SecurityException(
                    "Acceso denegado: únicamente el Administrador UBM (Rol 1) puede restablecer contraseñas.");
        }
        if (idUsuarioObjetivo == null) {
            throw new IllegalArgumentException("El ID del usuario objetivo es obligatorio.");
        }
        Usuario objetivo = usuarioRepository.findById(idUsuarioObjetivo)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuarioObjetivo));
        if (Boolean.TRUE.equals(objetivo.getMarcaBaja())) {
            throw new IllegalStateException("No se puede restablecer la contraseña de un usuario inactivo o dado de baja.");
        }

        objetivo.setContrasenaHash(passwordEncoder.encode(PoliticaContrasena.CONTRASENA_POR_DEFECTO));
        objetivo.setFechaModificacion(LocalDateTime.now());
        objetivo.setUsuarioModificacion(idOperador);
        usuarioRepository.save(objetivo);

        registrarBitacoraUsuario(idOperador, "RESTABLECIMIENTO_CONTRASENA", objetivo,
                "Restablecimiento de contraseña a clave institucional por defecto para " + formatearResumenUsuario(objetivo) + ".");
        log.info("Administrador UBM ID {} restableció la contraseña del usuario ID {}", idOperador, idUsuarioObjetivo);
    }

    private void registrarIntentoLoginFallido(Usuario usuario, String ci, String ipRegistro, String motivo) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        String detalle = usuario != null
                ? "Intento de inicio de sesión fallido para " + formatearNombreCiRol(usuario) + " (" + motivo + ")."
                : "Intento de inicio de sesión fallido para CI: " + ci + " (" + motivo + ").";
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(usuario != null ? usuario.getIdUsuario() : null)
                .accionRealizada("INTENTO_LOGIN_FALLIDO")
                .tablaAfectada("usuarios")
                .idRegistroAfectado(usuario != null ? usuario.getIdUsuario() : null)
                .detalleCambio(detalle)
                .ipOrigen(ipRegistro)
                .build());
    }

    @Override
    @Transactional
    public UsuarioDTO registrarUsuario(UsuarioCreateDTO dto) {
        String ci = dto.getCarnetIdentidad() != null ? dto.getCarnetIdentidad().trim() : "";
        String nombres = dto.getNombres() != null ? dto.getNombres().trim() : "";
        String apellidos = dto.getApellidos() != null ? dto.getApellidos().trim() : "";
        if (ci.isEmpty()) {
            throw new IllegalArgumentException("El carnet de identidad es obligatorio.");
        }
        String passwordFinal = PoliticaContrasena.resolverOValidar(dto.getPassword());

        log.info("Registrando nuevo usuario con CI: {}, rol: {}", ci, dto.getRol());
        if (usuarioRepository.existsByCarnetIdentidad(ci)) {
            log.warn("Registro rechazado: carnet de identidad ya existente: {}", ci);
            throw new IllegalArgumentException(
                    "Ya existe un usuario con el carnet de identidad: " + ci);
        }

        // Validación estricta de jurisdicción según el rol del creador
        if (dto.getUsuarioCreacion() != null) {
            Usuario creador = usuarioRepository.findById(dto.getUsuarioCreacion()).orElse(null);
            if (creador != null && creador.getRol() != null) {
                Integer rolCreador = creador.getRol();
                if (rolCreador == 1) { // Admin UBM: solo rol 1 y rol 4
                    if (dto.getRol() != null && dto.getRol() != 1 && dto.getRol() != 4) {
                        log.warn("Jurisdicción violada: Admin UBM intentó registrar usuario con rol {}", dto.getRol());
                        throw new IllegalArgumentException(
                                "El Administrador UBM solo puede registrar Administradores UBM (Rol 1) y Directores de Unidad Educativa (Rol 4).");
                    }
                } else if (rolCreador == 3) { // DME: solo rol 3
                    if (dto.getRol() != null && dto.getRol() != 3) {
                        log.warn("Jurisdicción violada: DME intentó registrar usuario con rol {}", dto.getRol());
                        throw new IllegalArgumentException(
                                "La Dirección Municipal de Educación (DME) solo puede registrar personal de su propia área (Rol 3).");
                    }
                } else if (rolCreador == 4) { // Director titular (no saliente): solo rol 5 y rol 6 en su misma UE
                    if (dto.getRol() != null && dto.getRol() != 5 && dto.getRol() != 6) {
                        log.warn("Jurisdicción violada: Director intentó registrar usuario con rol {}", dto.getRol());
                        throw new IllegalArgumentException(
                                "El Director solo puede registrar Secretaría (Rol 5) y Conserje (Rol 6) para su establecimiento.");
                    }
                    validarDirectorTitularNoSalienteParaGestionPersonal(creador.getIdUsuario(), dto.getIdUe());
                } else {
                    log.warn("Jurisdicción violada: rol {} intentó registrar un usuario", rolCreador);
                    throw new SecurityException("No tiene permisos para gestionar usuarios.");
                }
            }
        }

        UnidadEducativa ue = null;
        Usuario directorAnterior = null;
        if (dto.getRol() != null && dto.getRol() == 4) {
            // Regla de Directores (Rol 4):
            // La fuente de verdad de la cabeza activa es
            // unidades_educativas.usuario_director_titular_actual.
            if (dto.getIdUe() == null) {
                if (Boolean.TRUE.equals(dto.getPermitirSinUe())) {
                    log.info(
                            "Registrando Director (Rol 4) disponible en catálogo sin U.E. inicial (permitirSinUe=true) para CI: {}",
                            dto.getCarnetIdentidad());
                } else {
                    log.warn("Validación fallida: rol Director (4) sin idUe");
                    throw new IllegalArgumentException(
                            "El rol 4 requiere asociar una Unidad Educativa obligatoriamente.");
                }
            } else {
                ue = unidadEducativaRepository.findById(dto.getIdUe())
                        .orElseThrow(() -> {
                            log.warn("Unidad Educativa no encontrada con ID: {}", dto.getIdUe());
                            return new EntityNotFoundException(
                                    "Unidad Educativa no encontrada con ID: " + dto.getIdUe());
                        });

                Integer idTitularActual = ue.getUsuarioDirectorTitularActual();
                if (idTitularActual != null) {
                    directorAnterior = usuarioRepository.findById(idTitularActual).orElse(null);
                    if (directorAnterior != null && !Boolean.TRUE.equals(directorAnterior.getMarcaBaja())) {
                        if (!Boolean.TRUE.equals(dto.getConfirmarCambioDirector())) {
                            String nombreAnterior = ((directorAnterior.getNombres() != null
                                    ? directorAnterior.getNombres()
                                    : "") + " "
                                    + (directorAnterior.getApellidos() != null ? directorAnterior.getApellidos() : ""))
                                    .trim();
                            log.warn("Registro de director requiere confirmación: U.E. {} ya tiene titular {}",
                                    ue.getNombreColegio(), nombreAnterior);
                            throw new IllegalArgumentException("La Unidad Educativa " + ue.getNombreColegio()
                                    + " actualmente tiene como director titular activo a: " + nombreAnterior
                                    + ". Debe confirmar explícitamente el cambio de director para continuar.");
                        }

                        // Si confirmó el cambio: verificar si la UE tiene un relevo de custodia abierto
                        boolean tieneRelevoAbierto = relevoCustodiaRepository != null &&
                                relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                        ue.getIdUe(), ESTADOS_RELEVO_ABIERTO);
                        if (tieneRelevoAbierto) {
                            log.warn("Cambio de director bloqueado: U.E. {} tiene relevo en curso",
                                    ue.getNombreColegio());
                            throw new IllegalStateException("La Unidad Educativa " + ue.getNombreColegio()
                                    + " tiene un proceso de Relevo de Custodia en curso que debe resolverse antes de cambiar de director.");
                        }
                    } else {
                        directorAnterior = null;
                    }
                }
            }
        } else if (dto.getRol() != null && (dto.getRol() == 5 || dto.getRol() == 6)) {
            if (dto.getIdUe() == null) {
                log.warn("Validación HU-02 fallida: rol escolar {} sin idUe", dto.getRol());
                throw new IllegalArgumentException(
                        "El rol " + dto.getRol() + " requiere asociar una Unidad Educativa obligatoriamente.");
            }
            if (usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(dto.getRol(), dto.getIdUe())) {
                log.warn("Validación de cupo fallida: rol {} ya cuenta con funcionario activo en U.E. {}", dto.getRol(),
                        dto.getIdUe());
                throw new IllegalArgumentException(
                        "La Unidad Educativa ya cuenta con un funcionario activo en este cargo. Primero debe dar de baja lógica al funcionario saliente");
            }
            ue = unidadEducativaRepository.findById(dto.getIdUe())
                    .orElseThrow(() -> {
                        log.warn("Unidad Educativa no encontrada con ID: {}", dto.getIdUe());
                        return new EntityNotFoundException("Unidad Educativa no encontrada con ID: " + dto.getIdUe());
                    });
        } else if (dto.getIdUe() != null) {
            ue = unidadEducativaRepository.findById(dto.getIdUe())
                    .orElseThrow(() -> {
                        log.warn("Unidad Educativa no encontrada con ID: {}", dto.getIdUe());
                        return new EntityNotFoundException("Unidad Educativa no encontrada con ID: " + dto.getIdUe());
                    });
        }

        Usuario usuario = new Usuario();
        usuario.setCarnetIdentidad(ci);
        usuario.setNombres(nombres);
        usuario.setApellidos(apellidos);
        usuario.setContrasenaHash(passwordEncoder.encode(passwordFinal));
        usuario.setRol(dto.getRol());
        usuario.setUnidadEducativa(ue);
        usuario.setMarcaBaja(false);
        usuario.setFechaCreacion(LocalDateTime.now());
        usuario.setUsuarioCreacion(dto.getUsuarioCreacion());

        Usuario guardado = usuarioRepository.save(usuario);

        // Si es Director (Rol 4) y la UE está asignada
        if (guardado.getRol() != null && guardado.getRol() == 4 && ue != null) {
            LocalDateTime ahora = LocalDateTime.now();
            if (directorAnterior == null) {
                // a) Si la U.E. NO tiene usuario_director_titular_actual (o no estaba activo):
                if (unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndIdUeNotAndMarcaBajaFalse(
                        guardado.getIdUsuario(), ue.getIdUe())) {
                    throw new IllegalArgumentException(
                            "Un director no puede ser titular activo en dos unidades educativas simultáneamente.");
                }
                ue.setUsuarioDirectorTitularActual(guardado.getIdUsuario());
                ue.setFechaModificacion(ahora);
                ue.setUsuarioModificacion(dto.getUsuarioCreacion());
                unidadEducativaRepository.save(ue);
            } else {
                // b) Si la U.E. YA tenía director titular activo y el cambio fue confirmado:
                long totalActivos = activoFijoRepository != null
                        ? activoFijoRepository.contarActivosCustodioEnUe(directorAnterior.getIdUsuario(), ue.getIdUe())
                        : 0L;

                if (totalActivos == 0) {
                    // Reasignación directa sin relevo: actualiza titular y desvincula al director
                    // anterior
                    ue.setUsuarioDirectorTitularActual(guardado.getIdUsuario());
                    ue.setFechaModificacion(ahora);
                    ue.setUsuarioModificacion(dto.getUsuarioCreacion());
                    unidadEducativaRepository.save(ue);

                    if (directorAnterior.getUnidadEducativa() != null
                            && Objects.equals(directorAnterior.getUnidadEducativa().getIdUe(), ue.getIdUe())) {
                        directorAnterior.setUnidadEducativa(null);
                        directorAnterior.setFechaModificacion(ahora);
                        directorAnterior.setUsuarioModificacion(dto.getUsuarioCreacion());
                        usuarioRepository.save(directorAnterior);
                    }
                } else {
                    // Relevo automático condicional: apertura formal de RelevoCustodia
                    SieInfraestructura infra = ue.getSieInfraestructura();
                    boolean esResp = (infra != null && infra.getUeResponsable() != null
                            && Objects.equals(infra.getUeResponsable().getIdUe(), ue.getIdUe()));
                    int tipoAlcance = esResp ? 3 : 1;

                    RelevoCustodia relevo = RelevoCustodia.builder()
                            .unidadEducativa(ue)
                            .directorSaliente(directorAnterior)
                            .directorEntrante(guardado)
                            .estadoRelevo("PENDIENTE_FIRMA")
                            .tipoAlcance(tipoAlcance)
                            .fechaInicioProceso(ahora)
                            .fechaLimiteEstimada(ahora.plusDays(90))
                            .build();

                    if (relevoCustodiaRepository != null) {
                        relevoCustodiaRepository.save(relevo);
                    }

                    ue.setUsuarioDirectorTitularActual(guardado.getIdUsuario());
                    ue.setFechaModificacion(ahora);
                    ue.setUsuarioModificacion(dto.getUsuarioCreacion());
                    unidadEducativaRepository.save(ue);
                }
            }
            guardado.setUnidadEducativa(ue);
        }
        String detalleCreacion = "Creación de usuario: " + formatearResumenUsuario(guardado)
                + (directorAnterior != null
                        ? ". Sustituye al director anterior " + formatearNombreCompleto(directorAnterior) + "."
                        : ".");
        registrarBitacoraUsuario(dto.getUsuarioCreacion(), "CREACION_USUARIO", guardado, detalleCreacion);

        log.info("Usuario registrado exitosamente con ID: {}", guardado.getIdUsuario());
        return mapToDTO(guardado);
    }

    @Override
    @Transactional
    public UsuarioDTO actualizarUsuario(Integer idUsuario, UsuarioUpdateDTO dto) {
        log.info("Actualizando usuario ID: {} por usuarioModificacion: {}", idUsuario, dto.getUsuarioModificacion());
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> {
                    log.warn("Actualización fallida: Usuario no encontrado con ID: {}", idUsuario);
                    return new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuario);
                });

        if (Boolean.TRUE.equals(usuario.getMarcaBaja())) {
            log.warn("Actualización rechazada: usuario ID {} se encuentra inactivo/dado de baja", idUsuario);
            throw new IllegalStateException(
                    "No se puede editar un usuario inactivo o dado de baja lógica. Reactive primero la cuenta antes de editarla.");
        }

        String ci = dto.getCarnetIdentidad() != null ? dto.getCarnetIdentidad().trim() : "";
        String nombres = dto.getNombres() != null ? dto.getNombres().trim() : "";
        String apellidos = dto.getApellidos() != null ? dto.getApellidos().trim() : "";

        if (ci.isEmpty()) {
            throw new IllegalArgumentException("El carnet de identidad es obligatorio.");
        }
        if (nombres.isEmpty()) {
            throw new IllegalArgumentException("Los nombres son obligatorios.");
        }
        if (apellidos.isEmpty()) {
            throw new IllegalArgumentException("Los apellidos son obligatorios.");
        }

        if (usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot(ci, idUsuario)) {
            log.warn("Actualización rechazada: carnet de identidad {} ya pertenece a otro usuario", ci);
            throw new IllegalArgumentException("Ya existe otro usuario registrado con el carnet de identidad: " + ci);
        }

        boolean actualizarPassword = dto.getPassword() != null && !dto.getPassword().isEmpty();
        if (actualizarPassword) {
            validarPasswordSinEspaciosBordes(dto.getPassword());
        }

        Integer idModificador = dto.getUsuarioModificacion();
        Integer rolActual = usuario.getRol();
        Integer rolNuevo = dto.getRol();
        Integer ueActualId = usuario.getUnidadEducativa() != null ? usuario.getUnidadEducativa().getIdUe() : null;
        Integer ueNuevaId = (rolNuevo != null && (rolNuevo == 4 || rolNuevo == 5 || rolNuevo == 6))
                ? dto.getIdUe()
                : null;

        boolean esAutoEdicion = idModificador != null && Objects.equals(idModificador, idUsuario);
        boolean cambiaRol = !Objects.equals(rolActual, rolNuevo);
        boolean cambiaUe = !Objects.equals(ueActualId, ueNuevaId);

        if (esAutoEdicion && cambiaRol) {
            log.warn("Auto-edición bloqueada: usuario ID {} intentó cambiar su propio rol de {} a {}",
                    idUsuario, rolActual, rolNuevo);
            throw new IllegalArgumentException("No puede modificar su propio rol institucional.");
        }

        if (esAutoEdicion && rolActual != null && (rolActual == 4 || rolActual == 5 || rolActual == 6) && cambiaUe) {
            log.warn("Auto-edición bloqueada: usuario ID {} intentó cambiar su propia U.E.", idUsuario);
            throw new IllegalArgumentException("No puede modificar su propia Unidad Educativa asignada.");
        }

        // Validación estricta de jurisdicción RBAC cuando edita a otro usuario
        if (idModificador != null && !esAutoEdicion) {
            Usuario modificador = usuarioRepository.findById(idModificador).orElse(null);
            if (modificador != null && modificador.getRol() != null) {
                Integer rolMod = modificador.getRol();
                if (rolMod == 1) { // Admin UBM: solo rol 1 y rol 4
                    boolean targetValido = rolActual != null && (rolActual == 1 || rolActual == 4);
                    boolean destinoValido = rolNuevo != null && (rolNuevo == 1 || rolNuevo == 4);
                    if (!targetValido || !destinoValido) {
                        log.warn("Jurisdicción violada: Admin UBM intentó editar rol {} -> {}", rolActual, rolNuevo);
                        throw new IllegalArgumentException(
                                "El Administrador UBM solo puede editar Administradores UBM (Rol 1) y Directores de Unidad Educativa (Rol 4).");
                    }
                } else if (rolMod == 3) { // DME: solo rol 3
                    if (!Objects.equals(rolActual, 3) || !Objects.equals(rolNuevo, 3)) {
                        log.warn("Jurisdicción violada: DME intentó editar rol {} -> {}", rolActual, rolNuevo);
                        throw new IllegalArgumentException(
                                "La Dirección Municipal de Educación (DME) solo puede editar personal de su propia área (Rol 3).");
                    }
                } else if (rolMod == 4) { // Director titular (no saliente): solo rol 5 y 6 de su misma UE
                    boolean targetValido = rolActual != null && (rolActual == 5 || rolActual == 6);
                    boolean destinoValido = rolNuevo != null && (rolNuevo == 5 || rolNuevo == 6);
                    if (!targetValido || !destinoValido) {
                        log.warn("Jurisdicción violada: Director intentó editar rol {} -> {}", rolActual, rolNuevo);
                        throw new IllegalArgumentException(
                                "El Director solo puede editar a la Secretaría (Rol 5) y al Conserje (Rol 6) de su establecimiento.");
                    }
                    validarDirectorTitularNoSalienteParaGestionPersonal(idModificador, ueActualId);
                    if (ueNuevaId != null && !Objects.equals(ueActualId, ueNuevaId)) {
                        throw new IllegalArgumentException(
                                "El Director solo puede editar funcionarios pertenecientes a su propia Unidad Educativa.");
                    }
                } else {
                    log.warn("Jurisdicción violada: rol {} intentó editar al usuario {}", rolMod, idUsuario);
                    throw new SecurityException("No tiene permisos para gestionar usuarios.");
                }
            }
        }

        // Protección de integridad patrimonial para Directores (Rol 4) al intentar
        // cambiar rol o U.E.
        if (rolActual != null && rolActual == 4 && (cambiaRol || cambiaUe)) {
            boolean esTitular = unidadEducativaRepository != null
                    && unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(idUsuario);
            if (esTitular) {
                log.warn("Edición bloqueada: usuario ID {} es Director Titular activo", idUsuario);
                throw new IllegalStateException(
                        "No se puede cambiar el rol ni la Unidad Educativa de un Director Titular activo desde edición. Utilice Reasignación de Directores o Relevo de Custodia.");
            }

            boolean tieneActivos = activoFijoRepository != null
                    && activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(idUsuario);
            if (tieneActivos) {
                log.warn("Edición bloqueada: usuario ID {} tiene activos fijos bajo custodia", idUsuario);
                throw new IllegalStateException(
                        "No se puede cambiar el rol ni la Unidad Educativa porque el Director mantiene activos bajo su custodia vigente. Utilice Relevo de Custodia.");
            }

            boolean tieneRelevoAbierto = relevoCustodiaRepository != null && (relevoCustodiaRepository
                    .existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(idUsuario, ESTADOS_RELEVO_ABIERTO)
                    || relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(idUsuario,
                            ESTADOS_RELEVO_ABIERTO));
            if (tieneRelevoAbierto) {
                log.warn("Edición bloqueada: usuario ID {} participa en un relevo de custodia abierto", idUsuario);
                throw new IllegalStateException(
                        "No se puede cambiar el rol ni la Unidad Educativa porque el Director participa en un proceso de Relevo de Custodia abierto.");
            }
        }

        // Validación de U.E. destino según rolNuevo
        UnidadEducativa ueDestino = null;
        if (rolNuevo != null && rolNuevo == 4) {
            if (ueNuevaId == null) {
                if (!Objects.equals(rolActual, 4)) {
                    throw new IllegalArgumentException(
                            "El rol 4 requiere asociar una Unidad Educativa acéfala al asignar el perfil de Director.");
                }
                // Si ya era Rol 4 (por ejemplo creado sin U.E. en alta rápida), se permite
                // conservar idUe = null
            } else {
                ueDestino = unidadEducativaRepository.findById(ueNuevaId)
                        .orElseThrow(() -> {
                            log.warn("Unidad Educativa no encontrada con ID: {}", ueNuevaId);
                            return new EntityNotFoundException("Unidad Educativa no encontrada con ID: " + ueNuevaId);
                        });

                if (cambiaRol || cambiaUe) {
                    Integer idTitularDestino = ueDestino.getUsuarioDirectorTitularActual();
                    if (idTitularDestino != null && !Objects.equals(idTitularDestino, idUsuario)) {
                        Usuario titularExistente = usuarioRepository.findById(idTitularDestino).orElse(null);
                        if (titularExistente != null && !Boolean.TRUE.equals(titularExistente.getMarcaBaja())) {
                            throw new IllegalStateException("La Unidad Educativa " + ueDestino.getNombreColegio()
                                    + " ya cuenta con un director titular activo. Utilice Reasignación de Directores para realizar el cambio.");
                        }
                    }
                    if (unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndIdUeNotAndMarcaBajaFalse(
                            idUsuario, ueDestino.getIdUe())) {
                        throw new IllegalStateException(
                                "Un director no puede ser titular activo en dos unidades educativas simultáneamente.");
                    }
                }
            }
        } else if (rolNuevo != null && (rolNuevo == 5 || rolNuevo == 6)) {
            if (ueNuevaId == null) {
                throw new IllegalArgumentException(
                        "El rol " + rolNuevo + " requiere asociar una Unidad Educativa obligatoriamente.");
            }
            if (usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(
                    rolNuevo, ueNuevaId, idUsuario)) {
                throw new IllegalArgumentException(
                        "La Unidad Educativa ya cuenta con un funcionario activo en este cargo.");
            }
            ueDestino = unidadEducativaRepository.findById(ueNuevaId)
                    .orElseThrow(() -> {
                        log.warn("Unidad Educativa no encontrada con ID: {}", ueNuevaId);
                        return new EntityNotFoundException("Unidad Educativa no encontrada con ID: " + ueNuevaId);
                    });
        }

        String ciAnterior = usuario.getCarnetIdentidad();
        String nombresAnterior = usuario.getNombres();
        String apellidosAnterior = usuario.getApellidos();
        UnidadEducativa ueAnterior = usuario.getUnidadEducativa();

        LocalDateTime ahora = LocalDateTime.now();
        usuario.setCarnetIdentidad(ci);
        usuario.setNombres(nombres);
        usuario.setApellidos(apellidos);
        if (actualizarPassword) {
            usuario.setContrasenaHash(passwordEncoder.encode(dto.getPassword()));
        }
        usuario.setRol(rolNuevo);
        usuario.setUnidadEducativa(ueDestino);
        usuario.setFechaModificacion(ahora);
        usuario.setUsuarioModificacion(idModificador);

        Usuario actualizado = usuarioRepository.save(usuario);

        if (rolNuevo != null && rolNuevo == 4 && ueDestino != null && (cambiaRol || cambiaUe)) {
            if (!Objects.equals(ueDestino.getUsuarioDirectorTitularActual(), idUsuario)) {
                ueDestino.setUsuarioDirectorTitularActual(idUsuario);
                ueDestino.setFechaModificacion(ahora);
                ueDestino.setUsuarioModificacion(idModificador);
                unidadEducativaRepository.save(ueDestino);
            }
            actualizado.setUnidadEducativa(ueDestino);
        }

        java.util.ArrayList<String> cambios = new java.util.ArrayList<>();
        if (!Objects.equals(ciAnterior, ci))
            cambios.add("carnet de identidad");
        if (!Objects.equals(nombresAnterior, nombres))
            cambios.add("nombres");
        if (!Objects.equals(apellidosAnterior, apellidos))
            cambios.add("apellidos");
        if (actualizarPassword)
            cambios.add("contraseña actualizada");
        if (cambiaRol)
            cambios.add("rol (de " + nombreRolLegible(rolActual) + " a " + nombreRolLegible(rolNuevo) + ")");
        if (cambiaUe)
            cambios.add("Unidad Educativa (de " + formatearUeLegible(ueAnterior) + " a " + formatearUeLegible(ueDestino)
                    + ")");
        String resumenCambios = cambios.isEmpty() ? "datos confirmados sin variación" : String.join(", ", cambios);
        String detalleEdicion = "Edición de usuario: " + formatearResumenUsuario(actualizado)
                + ". Cambios: " + resumenCambios + ".";
        registrarBitacoraUsuario(idModificador, "EDICION_USUARIO", actualizado, detalleEdicion);

        log.info("Usuario ID {} actualizado exitosamente", idUsuario);
        return mapToDTO(actualizado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PersonalApoyoDTO> listarPersonalApoyoParaUbm(Integer idUsuarioSolicitante) {
        validarOperadorAdminUbm(idUsuarioSolicitante);
        log.info("UBM ID {} consultando listado dedicado de Personal de Apoyo (Roles 5 y 6)", idUsuarioSolicitante);
        return usuarioRepository.findByRolInOrderByApellidosAsc(List.of(5, 6))
                .stream()
                .map(this::mapToPersonalApoyoDTO)
                .toList();
    }

    @Override
    @Transactional
    public PersonalApoyoDTO actualizarPersonalApoyoParaUbm(
            Integer idUsuario, PersonalApoyoUpdateDTO dto, Integer idUsuarioSolicitante) {
        Integer idOperador = idUsuarioSolicitante != null
                ? idUsuarioSolicitante
                : (dto != null ? dto.getUsuarioModificacion() : null);
        validarOperadorAdminUbm(idOperador);

        if (dto == null) {
            throw new IllegalArgumentException("Los datos de actualización son obligatorios.");
        }

        Usuario objetivo = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuario));

        if (Boolean.TRUE.equals(objetivo.getMarcaBaja())) {
            throw new IllegalStateException(
                    "No se puede editar un funcionario de apoyo inactivo o dado de baja lógica. Reactive primero la cuenta antes de editarla.");
        }

        Integer rolActual = objetivo.getRol();
        if (rolActual == null || (rolActual != 5 && rolActual != 6)) {
            throw new IllegalArgumentException(
                    "Este apartado es exclusivo para editar Personal de Apoyo (Secretaría Rol 5 o Conserje Rol 6).");
        }

        String ci = dto.getCarnetIdentidad() != null ? dto.getCarnetIdentidad().trim() : "";
        String nombres = dto.getNombres() != null ? dto.getNombres().trim() : "";
        String apellidos = dto.getApellidos() != null ? dto.getApellidos().trim() : "";

        if (ci.isEmpty() || nombres.isEmpty() || apellidos.isEmpty()) {
            throw new IllegalArgumentException("Carnet de identidad, nombres y apellidos son obligatorios.");
        }

        Integer rolNuevo = dto.getRol();
        if (rolNuevo == null || (rolNuevo != 5 && rolNuevo != 6)) {
            throw new IllegalArgumentException(
                    "El cargo del personal de apoyo solo puede ser Secretaría (Rol 5) o Conserje (Rol 6).");
        }

        if (usuarioRepository.existsByCarnetIdentidadAndIdUsuarioNot(ci, idUsuario)) {
            throw new IllegalArgumentException("Ya existe otro usuario registrado con el carnet de identidad: " + ci);
        }

        boolean actualizarPassword = dto.getPassword() != null && !dto.getPassword().isEmpty();
        if (actualizarPassword) {
            validarPasswordSinEspaciosBordes(dto.getPassword());
        }

        Integer ueAnteriorId = objetivo.getUnidadEducativa() != null ? objetivo.getUnidadEducativa().getIdUe() : null;
        Integer ueDestinoId = dto.getIdUe();
        UnidadEducativa ueDestino = null;

        if (ueDestinoId != null) {
            ueDestino = unidadEducativaRepository.findById(ueDestinoId)
                    .orElseThrow(
                            () -> new EntityNotFoundException("Unidad Educativa no encontrada con ID: " + ueDestinoId));

            if (Boolean.TRUE.equals(ueDestino.getMarcaBaja())) {
                throw new IllegalArgumentException(
                        "La Unidad Educativa seleccionada (" + ueDestino.getNombreColegio()
                                + ") se encuentra inactiva.");
            }

            var ocupanteOpt = usuarioRepository
                    .findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(rolNuevo, ueDestinoId,
                            idUsuario);
            if (ocupanteOpt.isPresent()) {
                Usuario ocupante = ocupanteOpt.get();
                String nombreCargo = rolNuevo == 5 ? "Secretaría (Rol 5)" : "Conserje (Rol 6)";
                String nombreOcupante = ((ocupante.getNombres() != null ? ocupante.getNombres() : "") + " "
                        + (ocupante.getApellidos() != null ? ocupante.getApellidos() : "")).trim();
                throw new IllegalArgumentException(
                        "La Unidad Educativa " + ueDestino.getNombreColegio() + " ya cuenta con un(a) " + nombreCargo
                                + " activo(a): " + nombreOcupante + " (CI: " + ocupante.getCarnetIdentidad() + ").");
            }
        }

        String ciAnterior = objetivo.getCarnetIdentidad();
        String nombresAnterior = objetivo.getNombres();
        String apellidosAnterior = objetivo.getApellidos();
        UnidadEducativa ueAnterior = objetivo.getUnidadEducativa();

        objetivo.setCarnetIdentidad(ci);
        objetivo.setNombres(nombres);
        objetivo.setApellidos(apellidos);
        if (actualizarPassword) {
            objetivo.setContrasenaHash(passwordEncoder.encode(dto.getPassword()));
        }
        objetivo.setRol(rolNuevo);
        objetivo.setUnidadEducativa(ueDestino);
        objetivo.setFechaModificacion(LocalDateTime.now());
        objetivo.setUsuarioModificacion(idOperador);

        Usuario guardado = usuarioRepository.save(objetivo);

        java.util.ArrayList<String> cambios = new java.util.ArrayList<>();
        if (!Objects.equals(ciAnterior, ci))
            cambios.add("carnet de identidad");
        if (!Objects.equals(nombresAnterior, nombres))
            cambios.add("nombres");
        if (!Objects.equals(apellidosAnterior, apellidos))
            cambios.add("apellidos");
        if (actualizarPassword)
            cambios.add("contraseña actualizada");
        if (!Objects.equals(rolActual, rolNuevo)) {
            cambios.add("cargo (de " + nombreRolLegible(rolActual) + " a " + nombreRolLegible(rolNuevo) + ")");
        }

        String accion;
        String detalleCambio;
        if (!Objects.equals(ueAnteriorId, ueDestinoId)) {
            if (ueAnteriorId == null && ueDestinoId != null) {
                accion = "TRASLADO_PERSONAL_APOYO";
                detalleCambio = "Asignación de personal de apoyo: " + formatearNombreCiRol(guardado)
                        + " a " + formatearUeLegible(ueDestino)
                        + (cambios.isEmpty() ? "." : ". Otros cambios: " + String.join(", ", cambios) + ".");
            } else if (ueAnteriorId != null && ueDestinoId == null) {
                accion = "DESVINCULACION_PERSONAL_APOYO";
                detalleCambio = "Desvinculación de personal de apoyo: " + formatearNombreCiRol(guardado)
                        + " de " + formatearUeLegible(ueAnterior) + " (queda libre sin U.E. asignada)"
                        + (cambios.isEmpty() ? "." : ". Otros cambios: " + String.join(", ", cambios) + ".");
            } else {
                accion = "TRASLADO_PERSONAL_APOYO";
                detalleCambio = "Traslado de personal de apoyo: " + formatearNombreCiRol(guardado)
                        + " de " + formatearUeLegible(ueAnterior) + " a " + formatearUeLegible(ueDestino)
                        + (cambios.isEmpty() ? "." : ". Otros cambios: " + String.join(", ", cambios) + ".");
            }
        } else {
            accion = "EDICION_PERSONAL_APOYO";
            String resumenCambios = cambios.isEmpty() ? "datos confirmados sin variación" : String.join(", ", cambios);
            detalleCambio = "Edición de personal de apoyo: " + formatearResumenUsuario(guardado)
                    + ". Cambios: " + resumenCambios + ".";
        }

        registrarBitacoraUsuario(idOperador, accion, guardado, detalleCambio);

        log.info("UBM ID {} actualizó Personal de Apoyo ID {} (rol {} -> {}, ue {} -> {})",
                idOperador, idUsuario, rolActual, rolNuevo, ueAnteriorId, ueDestinoId);
        return mapToPersonalApoyoDTO(guardado);
    }

    @Override
    @Transactional
    public void darBajaPersonalApoyoParaUbm(Integer idUsuario, Integer idUsuarioSolicitante) {
        validarOperadorAdminUbm(idUsuarioSolicitante);
        Usuario objetivo = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuario));

        if (objetivo.getRol() == null || (objetivo.getRol() != 5 && objetivo.getRol() != 6)) {
            throw new IllegalArgumentException(
                    "Este endpoint es exclusivo para Personal de Apoyo (Secretaría Rol 5 o Conserje Rol 6).");
        }

        objetivo.setMarcaBaja(true);
        objetivo.setFechaModificacion(LocalDateTime.now());
        objetivo.setUsuarioModificacion(idUsuarioSolicitante);
        usuarioRepository.save(objetivo);

        registrarBitacoraUsuario(idUsuarioSolicitante, "BAJA_PERSONAL_APOYO", objetivo,
                "Baja lógica de personal de apoyo: " + formatearResumenUsuario(objetivo) + ".");
        log.info("UBM ID {} aplicó baja lógica al Personal de Apoyo ID {}", idUsuarioSolicitante, idUsuario);
    }

    @Override
    @Transactional
    public void reactivarPersonalApoyoParaUbm(Integer idUsuario, Integer idUsuarioSolicitante) {
        validarOperadorAdminUbm(idUsuarioSolicitante);
        Usuario objetivo = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuario));

        if (objetivo.getRol() == null || (objetivo.getRol() != 5 && objetivo.getRol() != 6)) {
            throw new IllegalArgumentException(
                    "Este endpoint es exclusivo para Personal de Apoyo (Secretaría Rol 5 o Conserje Rol 6).");
        }

        UnidadEducativa ue = objetivo.getUnidadEducativa();
        if (ue != null) {
            var ocupanteOpt = usuarioRepository
                    .findFirstByRolAndUnidadEducativa_IdUeAndMarcaBajaFalseAndIdUsuarioNot(
                            objetivo.getRol(), ue.getIdUe(), idUsuario);
            if (ocupanteOpt.isPresent()) {
                Usuario ocupante = ocupanteOpt.get();
                throw new IllegalArgumentException(
                        "No se puede reactivar: la Unidad Educativa " + ue.getNombreColegio()
                                + " ya cuenta con un(a) " + nombreRolLegible(objetivo.getRol())
                                + " activo(a): " + formatearNombreCompleto(ocupante)
                                + " (CI: " + ocupante.getCarnetIdentidad() + ").");
            }
        }

        objetivo.setMarcaBaja(false);
        objetivo.setFechaModificacion(LocalDateTime.now());
        objetivo.setUsuarioModificacion(idUsuarioSolicitante);
        usuarioRepository.save(objetivo);

        registrarBitacoraUsuario(idUsuarioSolicitante, "REACTIVACION_PERSONAL_APOYO", objetivo,
                "Reactivación de personal de apoyo: " + formatearResumenUsuario(objetivo) + ".");
        log.info("UBM ID {} reactivó al Personal de Apoyo ID {}", idUsuarioSolicitante, idUsuario);
    }

    private void validarOperadorAdminUbm(Integer idOperador) {
        if (idOperador == null) {
            throw new SecurityException(
                    "Acceso denegado: Se requiere autenticación como Administrador UBM (Rol 1).");
        }
        Usuario operador = usuarioRepository.findById(idOperador)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new SecurityException(
                        "Acceso denegado: Operador no encontrado o inactivo."));
        if (operador.getRol() == null || operador.getRol() != 1) {
            throw new SecurityException(
                    "Acceso denegado: El apartado de Personal de Apoyo es exclusivo para el Administrador UBM (Rol 1).");
        }
    }

    private PersonalApoyoDTO mapToPersonalApoyoDTO(Usuario u) {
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

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarUsuariosActivos() {
        log.info("Listando todos los usuarios activos");
        List<UsuarioDTO> usuarios = usuarioRepository.findByMarcaBajaFalseOrderByApellidosAsc()
                .stream()
                .map(this::mapToDTO)
                .toList();
        log.info("Se encontraron {} usuarios activos", usuarios.size());
        return usuarios;
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarTodosUsuarios() {
        log.info("Listando todos los usuarios (activos e inactivos)");
        return usuarioRepository.findAllByOrderByApellidosAsc()
                .stream()
                .map(this::mapToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarUsuariosPorJurisdiccion(Integer idUsuarioSolicitante, Integer rolSolicitante,
            Integer idUeSolicitante) {
        return listarUsuariosPorJurisdiccion(idUsuarioSolicitante, rolSolicitante, idUeSolicitante, false);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarUsuariosPorJurisdiccion(Integer idUsuarioSolicitante, Integer rolSolicitante,
            Integer idUeSolicitante, boolean incluirInactivos) {
        log.info("Listando usuarios por jurisdicción: solicitante={}, rol={}, idUe={}, incluirInactivos={}",
                idUsuarioSolicitante, rolSolicitante, idUeSolicitante, incluirInactivos);

        if (rolSolicitante == null) {
            return incluirInactivos ? listarTodosUsuarios() : listarUsuariosActivos();
        }

        List<Usuario> list;
        switch (rolSolicitante) {
            case 1 -> // Admin UBM: Solo ve Administradores UBM (rol 1) y Directores (rol 4)
                list = incluirInactivos
                        ? usuarioRepository.findByRolInOrderByApellidosAsc(List.of(1, 4))
                        : usuarioRepository.findByRolInAndMarcaBajaFalseOrderByApellidosAsc(List.of(1, 4));
            case 3 -> // DME: Solo ve Personal DME (rol 3)
                list = incluirInactivos
                        ? usuarioRepository.findByRolOrderByApellidosAsc(3)
                        : usuarioRepository.findByRolAndMarcaBajaFalseOrderByApellidosAsc(3);
            case 4 -> { // Director: Solo ve Secretaría (5) y Conserje (6) de su misma UE
                if (idUeSolicitante != null && idUeSolicitante > 0) {
                    list = incluirInactivos
                            ? usuarioRepository.findByRolInAndUnidadEducativa_IdUeOrderByApellidosAsc(
                                    List.of(5, 6), idUeSolicitante)
                            : usuarioRepository.findByRolInAndUnidadEducativa_IdUeAndMarcaBajaFalseOrderByApellidosAsc(
                                    List.of(5, 6), idUeSolicitante);
                } else {
                    list = Collections.emptyList();
                }
            }
            default -> list = Collections.emptyList();
        }

        return list.stream().map(this::mapToDTO).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDTO> listarPorUnidadEducativa(Integer idUe) {
        log.info("Listando usuarios activos para la Unidad Educativa ID: {}", idUe);
        List<UsuarioDTO> usuarios = usuarioRepository.findByUnidadEducativa_IdUeAndMarcaBajaFalse(idUe)
                .stream()
                .map(this::mapToDTO)
                .toList();
        log.info("Se encontraron {} usuarios para la Unidad Educativa ID: {}", usuarios.size(), idUe);
        return usuarios;
    }

    @Override
    @Transactional
    public void darBajaLogica(Integer idUsuario, Integer usuarioModificacion) {
        log.info("Ejecutando baja lógica para usuario ID: {} por usuarioModificacion: {}", idUsuario,
                usuarioModificacion);
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> {
                    log.warn("Baja lógica fallida: Usuario no encontrado con ID: {}", idUsuario);
                    return new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuario);
                });

        // Bloqueo de auto-baja lógica
        if (usuarioModificacion != null && Objects.equals(idUsuario, usuarioModificacion)) {
            log.warn("Auto-baja bloqueada para usuario ID: {}", idUsuario);
            throw new IllegalArgumentException("No puede dar de baja su propia cuenta de usuario.");
        }

        // Validación estricta de jurisdicción para baja lógica
        if (usuarioModificacion != null) {
            Usuario modificador = usuarioRepository.findById(usuarioModificacion).orElse(null);
            if (modificador != null && modificador.getRol() != null) {
                Integer rolMod = modificador.getRol();
                Integer rolTarget = usuario.getRol();
                if (rolMod == 1) { // Admin UBM solo puede dar baja a rol 1 y rol 4
                    if (rolTarget != null && rolTarget != 1 && rolTarget != 4) {
                        log.warn("Violación de jurisdicción: Admin UBM no puede dar de baja a rol {}", rolTarget);
                        throw new IllegalArgumentException(
                                "El Administrador UBM solo puede gestionar la baja lógica de Administradores UBM (Rol 1) y Directores de Unidad Educativa (Rol 4).");
                    }
                } else if (rolMod == 3) { // DME solo puede dar baja a rol 3
                    if (rolTarget != null && rolTarget != 3) {
                        log.warn("Violación de jurisdicción: DME no puede dar de baja a rol {}", rolTarget);
                        throw new IllegalArgumentException(
                                "La Dirección Municipal de Educación solo puede dar de baja lógica a personal de su propia área (Rol 3).");
                    }
                } else if (rolMod == 4) { // Director solo puede dar baja a rol 5 y 6 de su UE titular (no saliente)
                    if (rolTarget != null && rolTarget != 5 && rolTarget != 6) {
                        log.warn("Violación de jurisdicción: Director no puede dar de baja a rol {}", rolTarget);
                        throw new IllegalArgumentException(
                                "El Director solo puede dar de baja a la Secretaría (Rol 5) y al Conserje (Rol 6) de su establecimiento.");
                    }
                    validarDirectorTitularNoSalienteParaGestionPersonal(usuarioModificacion,
                            usuario.getUnidadEducativa() != null ? usuario.getUnidadEducativa().getIdUe() : null);
                } else {
                    log.warn("Violación de jurisdicción: rol {} intentó dar de baja al usuario {}", rolMod, idUsuario);
                    throw new SecurityException("No tiene permisos para gestionar usuarios.");
                }
            }
        }

        // Integridad patrimonial para Director (Rol 4): no permitir baja si es titular,
        // tiene activos o relevo abierto
        if (usuario.getRol() != null && usuario.getRol() == 4) {
            boolean esTitular = unidadEducativaRepository != null
                    && unidadEducativaRepository.existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(idUsuario);
            if (esTitular) {
                log.warn("Baja lógica bloqueada: usuario ID {} es Director Titular activo", idUsuario);
                throw new IllegalStateException(
                        "No se puede dar de baja lógica a un Director Titular activo. Realice primero la Reasignación de Directores o un Relevo de Custodia.");
            }

            boolean tieneActivos = activoFijoRepository != null
                    && activoFijoRepository.existsByUsuarioCustodioAndMarcaBajaFalse(idUsuario);
            if (tieneActivos) {
                log.warn("Baja lógica bloqueada: usuario ID {} mantiene activos en custodia", idUsuario);
                throw new IllegalStateException(
                        "No se puede dar de baja lógica al Director porque mantiene activos fijos bajo su custodia vigente. Ejecute primero un Relevo de Custodia.");
            }

            boolean tieneRelevoAbierto = relevoCustodiaRepository != null && (relevoCustodiaRepository
                    .existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(idUsuario, ESTADOS_RELEVO_ABIERTO)
                    || relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(idUsuario,
                            ESTADOS_RELEVO_ABIERTO));
            if (tieneRelevoAbierto) {
                log.warn("Baja lógica bloqueada: usuario ID {} participa en relevo abierto", idUsuario);
                throw new IllegalStateException(
                        "No se puede dar de baja lógica al Director porque participa en un proceso de Relevo de Custodia abierto.");
            }
        }

        usuario.setMarcaBaja(true);
        usuario.setFechaModificacion(LocalDateTime.now());
        usuario.setUsuarioModificacion(usuarioModificacion);
        usuarioRepository.save(usuario);

        registrarBitacoraUsuario(usuarioModificacion, "BAJA_USUARIO", usuario,
                "Baja lógica de usuario: " + formatearResumenUsuario(usuario) + ".");

        log.info("Baja lógica aplicada con éxito para el usuario ID: {}", idUsuario);
    }

    @Override
    @Transactional
    public void reactivarUsuario(Integer idUsuario, Integer usuarioModificacion) {
        log.info("Ejecutando reactivación para usuario ID: {} por usuarioModificacion: {}", idUsuario,
                usuarioModificacion);
        Usuario usuario = usuarioRepository.findById(idUsuario)
                .orElseThrow(() -> {
                    log.warn("Reactivación fallida: Usuario no encontrado con ID: {}", idUsuario);
                    return new EntityNotFoundException("Usuario no encontrado con ID: " + idUsuario);
                });

        // Validación estricta de jurisdicción para reactivación
        if (usuarioModificacion != null) {
            Usuario modificador = usuarioRepository.findById(usuarioModificacion).orElse(null);
            if (modificador != null && modificador.getRol() != null) {
                Integer rolMod = modificador.getRol();
                Integer rolTarget = usuario.getRol();
                if (rolMod == 1) { // Admin UBM solo puede reactivar rol 1 y rol 4
                    if (rolTarget != null && rolTarget != 1 && rolTarget != 4) {
                        log.warn("Violación de jurisdicción: Admin UBM no puede reactivar a rol {}", rolTarget);
                        throw new IllegalArgumentException(
                                "El Administrador UBM solo puede gestionar la reactivación de Administradores UBM (Rol 1) y Directores de Unidad Educativa (Rol 4).");
                    }
                } else if (rolMod == 3) { // DME solo puede reactivar rol 3
                    if (rolTarget != null && rolTarget != 3) {
                        log.warn("Violación de jurisdicción: DME no puede reactivar a rol {}", rolTarget);
                        throw new IllegalArgumentException(
                                "La Dirección Municipal de Educación solo puede reactivar a personal de su propia área (Rol 3).");
                    }
                } else if (rolMod == 4) { // Director solo puede reactivar rol 5 y 6 de su UE titular (no saliente)
                    if (rolTarget != null && rolTarget != 5 && rolTarget != 6) {
                        log.warn("Violación de jurisdicción: Director no puede reactivar a rol {}", rolTarget);
                        throw new IllegalArgumentException(
                                "El Director solo puede reactivar a la Secretaría (Rol 5) y al Conserje (Rol 6) de su establecimiento.");
                    }
                    validarDirectorTitularNoSalienteParaGestionPersonal(usuarioModificacion,
                            usuario.getUnidadEducativa() != null ? usuario.getUnidadEducativa().getIdUe() : null);
                } else {
                    log.warn("Violación de jurisdicción: rol {} intentó dar de baja al usuario {}", rolMod, idUsuario);
                    throw new SecurityException("No tiene permisos para gestionar usuarios.");
                }
            }
        }

        // Control de cupos por Unidad Educativa para roles 4, 5 y 6
        Integer rol = usuario.getRol();
        if (rol != null && (rol == 4 || rol == 5 || rol == 6)) {
            Integer idUe = (usuario.getUnidadEducativa() != null) ? usuario.getUnidadEducativa().getIdUe() : null;
            if (idUe != null && usuarioRepository.existsByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(rol, idUe)) {
                String nombreRol = switch (rol) {
                    case 4 -> "Director";
                    case 5 -> "Secretaría";
                    case 6 -> "Conserje";
                    default -> "Rol " + rol;
                };
                log.warn("Reactivación rechazada: Ya existe un funcionario activo con el rol de {} en U.E. {}",
                        nombreRol, idUe);
                throw new IllegalArgumentException(
                        "Ya existe un funcionario activo con el rol de " + nombreRol + " en esta Unidad Educativa");
            }
        }

        usuario.setMarcaBaja(false);
        usuario.setFechaModificacion(LocalDateTime.now());
        usuario.setUsuarioModificacion(usuarioModificacion);
        usuarioRepository.save(usuario);

        if (usuario.getRol() != null && usuario.getRol() == 4 && usuario.getUnidadEducativa() != null) {
            UnidadEducativa ue = usuario.getUnidadEducativa();
            if (ue.getUsuarioDirectorTitularActual() == null) {
                ue.setUsuarioDirectorTitularActual(idUsuario);
                unidadEducativaRepository.save(ue);
            }
        }

        registrarBitacoraUsuario(usuarioModificacion, "REACTIVACION_USUARIO", usuario,
                "Reactivación de usuario: " + formatearResumenUsuario(usuario) + ".");

        log.info("Reactivación aplicada con éxito para el usuario ID: {}", idUsuario);
    }

    private void validarDirectorTitularNoSalienteParaGestionPersonal(Integer idDirector, Integer idUeObjetivo) {
        if (relevoCustodiaRepository != null
                && relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                        idDirector, ESTADOS_RELEVO_ABIERTO)) {
            throw new SecurityException(
                    "Acceso denegado: Un Director Saliente con relevo de custodia en curso no puede gestionar personal de apoyo.");
        }
        UnidadEducativa ueTitular = unidadEducativaRepository != null
                ? unidadEducativaRepository.findByUsuarioDirectorTitularActualAndMarcaBajaFalse(idDirector).orElse(null)
                : null;
        if (ueTitular == null) {
            throw new SecurityException(
                    "Acceso denegado: Solo un Director Titular vigente puede gestionar el personal de su Unidad Educativa.");
        }
        if (idUeObjetivo == null || !Objects.equals(ueTitular.getIdUe(), idUeObjetivo)) {
            throw new IllegalArgumentException(
                    "El Director solo puede gestionar funcionarios pertenecientes a su propia Unidad Educativa titular.");
        }
    }

    private void validarPasswordSinEspaciosBordes(String password) {
        PoliticaContrasena.validar(password);
    }

    private void registrarBitacoraUsuario(Integer idOperador, String accionRealizada, Usuario objetivo,
            String detalleCambio) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                .idUsuario(idOperador != null ? idOperador : (objetivo != null ? objetivo.getIdUsuario() : null))
                .accionRealizada(accionRealizada)
                .tablaAfectada("usuarios")
                .idRegistroAfectado(objetivo != null ? objetivo.getIdUsuario() : null)
                .detalleCambio(detalleCambio)
                .ipOrigen("INTERNAL")
                .build());
    }

    private String nombreRolLegible(Integer rol) {
        if (rol == null)
            return "Sin rol";
        return switch (rol) {
            case 1 -> "Administrador UBM";
            case 3 -> "DME";
            case 4 -> "Director de U.E.";
            case 5 -> "Secretaría U.E.";
            case 6 -> "Conserje U.E.";
            default -> "Rol " + rol;
        };
    }

    private String formatearNombreCompleto(Usuario u) {
        if (u == null)
            return "";
        return ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
    }

    private String formatearUeLegible(UnidadEducativa ue) {
        if (ue == null)
            return "sin U.E. asignada";
        String sie = ue.getCodigoSieAcademico() != null && !ue.getCodigoSieAcademico().isBlank()
                ? " — SIE: " + ue.getCodigoSieAcademico()
                : "";
        return ue.getNombreColegio() + sie;
    }

    private String formatearNombreCiRol(Usuario u) {
        return formatearNombreCompleto(u) + " (CI: " + u.getCarnetIdentidad()
                + ", Rol: " + nombreRolLegible(u.getRol()) + ")";
    }

    private String formatearResumenUsuario(Usuario u) {
        StringBuilder sb = new StringBuilder();
        sb.append(formatearNombreCompleto(u))
                .append(" (CI: ").append(u.getCarnetIdentidad())
                .append(", Rol: ").append(nombreRolLegible(u.getRol()));
        if (u.getUnidadEducativa() != null) {
            sb.append(", ").append(formatearUeLegible(u.getUnidadEducativa()));
        } else if (u.getRol() != null && (u.getRol() == 4 || u.getRol() == 5 || u.getRol() == 6)) {
            sb.append(", sin U.E. asignada");
        }
        sb.append(")");
        return sb.toString();
    }

    @Override
    public TokenValidacionDTO validarToken(String token) {
        log.info("Validando token JWT recibido");
        boolean valido = jwtService.validarToken(token);
        if (!valido) {
            log.warn("El token proporcionado no es válido o ha expirado");
            return TokenValidacionDTO.builder()
                    .valido(false)
                    .mensaje("Token inválido, expirado o con firma corrupta")
                    .build();
        }

        Claims claims = jwtService.extraerClaims(token);
        Integer idUsuario = claims.get("idUsuario", Integer.class);
        Usuario usuarioActivo = null;
        if (idUsuario != null && usuarioRepository != null) {
            usuarioActivo = usuarioRepository.findById(idUsuario).orElse(null);
            if (usuarioActivo == null || Boolean.TRUE.equals(usuarioActivo.getMarcaBaja())) {
                log.warn("Token rechazado en validarToken: usuario ID {} inexistente o con baja lógica", idUsuario);
                return TokenValidacionDTO.builder()
                        .valido(false)
                        .mensaje("La cuenta asociada al token se encuentra inactiva o dada de baja")
                        .build();
            }
        }
        Integer rolActual = (usuarioActivo != null && usuarioActivo.getRol() != null)
                ? usuarioActivo.getRol()
                : claims.get("rol", Integer.class);
        Integer idUeActual = usuarioActivo != null
                ? (usuarioActivo.getUnidadEducativa() != null ? usuarioActivo.getUnidadEducativa().getIdUe() : null)
                : claims.get("idUe", Integer.class);
        String nombresActual = (usuarioActivo != null && usuarioActivo.getNombres() != null)
                ? usuarioActivo.getNombres()
                : claims.get("nombres", String.class);
        String apellidosActual = (usuarioActivo != null && usuarioActivo.getApellidos() != null)
                ? usuarioActivo.getApellidos()
                : claims.get("apellidos", String.class);
        String ciActual = (usuarioActivo != null && usuarioActivo.getCarnetIdentidad() != null)
                ? usuarioActivo.getCarnetIdentidad()
                : claims.getSubject();

        return TokenValidacionDTO.builder()
                .valido(true)
                .carnetIdentidad(ciActual)
                .idUsuario(idUsuario)
                .rol(rolActual)
                .nombres(nombresActual)
                .apellidos(apellidosActual)
                .idUe(idUeActual)
                .mensaje("Token válido y activo")
                .build();
    }

    @Override
    public String generarHashPassword(String password) {
        log.info("Generando hash BCrypt utilitario");
        return passwordEncoder.encode(password);
    }

    @Override
    @Transactional(readOnly = true)
    public List<UsuarioDemostracionDTO> listarUsuariosDemostracion() {
        log.info("Listando usuarios activos para acceso de demostración");
        return usuarioRepository.findByMarcaBajaFalseOrderByApellidosAsc()
                .stream()
                .sorted(Comparator.comparing(
                        (Usuario u) -> u.getRol() != null ? u.getRol() : Integer.MAX_VALUE).thenComparing(
                                u -> u.getUnidadEducativa() != null && u.getUnidadEducativa().getNombreColegio() != null
                                        ? u.getUnidadEducativa().getNombreColegio()
                                        : "",
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(
                                u -> u.getApellidos() != null ? u.getApellidos() : "",
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(
                                u -> u.getNombres() != null ? u.getNombres() : "",
                                String.CASE_INSENSITIVE_ORDER))
                .map(this::mapToDemostracionDTO)
                .toList();
    }

    private UsuarioDemostracionDTO mapToDemostracionDTO(Usuario u) {
        String nombreColegio = null;
        String turnoDesc = null;
        if (u.getUnidadEducativa() != null) {
            nombreColegio = u.getUnidadEducativa().getNombreColegio();
            turnoDesc = formatearTurnoDemostracion(u.getUnidadEducativa().getTurno());
        }
        return UsuarioDemostracionDTO.builder()
                .idUsuario(u.getIdUsuario())
                .rol(u.getRol())
                .nombres(u.getNombres())
                .apellidos(u.getApellidos())
                .carnetIdentidad(u.getCarnetIdentidad())
                .nombreColegio(nombreColegio)
                .turno(turnoDesc)
                .build();
    }

    private String formatearTurnoDemostracion(Integer turno) {
        if (turno == null)
            return null;
        return switch (turno) {
            case 1 -> "Mañana";
            case 2 -> "Tarde";
            case 3 -> "Noche";
            case 4 -> "Continuo";
            default -> "Turno " + turno;
        };
    }

    private UsuarioDTO mapToDTO(Usuario entity) {
        Boolean esTitularActual = null;
        Boolean esSalienteEnRelevo = null;
        Boolean esEntranteEnRelevo = Boolean.FALSE;
        Boolean tieneActivosEnCustodia = Boolean.FALSE;

        if (entity.getRol() != null && entity.getRol() == 4) {
            if (entity.getUnidadEducativa() != null) {
                Integer idTitular = entity.getUnidadEducativa().getUsuarioDirectorTitularActual();
                esTitularActual = Objects.equals(idTitular, entity.getIdUsuario());
            } else if (unidadEducativaRepository != null) {
                esTitularActual = unidadEducativaRepository
                        .existsByUsuarioDirectorTitularActualAndMarcaBajaFalse(entity.getIdUsuario());
            }

            if (relevoCustodiaRepository != null) {
                esSalienteEnRelevo = relevoCustodiaRepository.existsByDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                        entity.getIdUsuario(), ESTADOS_RELEVO_ABIERTO);
                esEntranteEnRelevo = relevoCustodiaRepository.existsByDirectorEntrante_IdUsuarioAndEstadoRelevoIn(
                        entity.getIdUsuario(), ESTADOS_RELEVO_ABIERTO);
            }

            if (activoFijoRepository != null) {
                tieneActivosEnCustodia = activoFijoRepository
                        .existsByUsuarioCustodioAndMarcaBajaFalse(entity.getIdUsuario());
            }
        }

        return UsuarioDTO.builder()
                .idUsuario(entity.getIdUsuario())
                .carnetIdentidad(entity.getCarnetIdentidad())
                .nombres(entity.getNombres())
                .apellidos(entity.getApellidos())
                .rol(entity.getRol())
                .idUe(entity.getUnidadEducativa() != null ? entity.getUnidadEducativa().getIdUe() : null)
                .nombreColegio(
                        entity.getUnidadEducativa() != null ? entity.getUnidadEducativa().getNombreColegio() : null)
                .marcaBaja(entity.getMarcaBaja())
                .esTitularActual(esTitularActual)
                .esSalienteEnRelevo(esSalienteEnRelevo)
                .esEntranteEnRelevo(esEntranteEnRelevo)
                .tieneActivosEnCustodia(tieneActivosEnCustodia)
                .build();
    }
}
