package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.dto.AuthResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.CambioContrasenaDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.TokenValidacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.seguridad.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/seguridad/usuarios")
@RequiredArgsConstructor
@Tag(name = "Seguridad - Usuarios", description = "Autenticación y administración de personal custodio y municipal")
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final ObjectProvider<JwtService> jwtServiceProvider;

    @Operation(summary = "Inicio de sesión", description = "Autentica al usuario por carnet y contraseña, generando un token y registrando el evento en bitácora")
    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> login(@RequestBody @Valid LoginRequestDTO dto, HttpServletRequest request) {
        log.info("REST: Petición POST /api/seguridad/usuarios/login para CI: {}", dto.getCarnetIdentidad());
        // Obtener la IP real de la conexión remota desde HttpServletRequest ignorando
        // ipOrigen del cliente
        // Nota técnica: Detrás de un proxy / reverse proxy se requeriría configurar el
        // header X-Forwarded-For.
        String ipRemota = (request != null && request.getRemoteAddr() != null) ? request.getRemoteAddr() : "127.0.0.1";
        AuthResponseDTO response = usuarioService.autenticar(dto, ipRemota);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Registrar nuevo usuario", description = "Crea un nuevo usuario en el sistema aplicando las reglas de vinculación a Unidad Educativa según el rol (HU-02)")
    @PostMapping
    public ResponseEntity<UsuarioDTO> registrar(
            @RequestBody @Valid UsuarioCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, dto.getUsuarioCreacion());
        dto.setUsuarioCreacion(idOperador);
        log.info("REST: Petición POST /api/seguridad/usuarios para CI: {}, rol: {}", dto.getCarnetIdentidad(),
                dto.getRol());
        UsuarioDTO creado = usuarioService.registrarUsuario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(summary = "Actualizar usuario", description = "Actualiza datos personales, contraseña opcional y asignación de rol/U.E. de un usuario activo validando RBAC e integridad patrimonial")
    @PutMapping("/{idUsuario}")
    public ResponseEntity<UsuarioDTO> actualizar(
            @Parameter(description = "ID del usuario a actualizar", required = true, example = "2") @PathVariable Integer idUsuario,
            @RequestBody @Valid UsuarioUpdateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, dto.getUsuarioModificacion());
        dto.setUsuarioModificacion(idOperador);
        log.info("REST: Petición PUT /api/seguridad/usuarios/{} para CI: {}, rol: {}", idUsuario,
                dto.getCarnetIdentidad(), dto.getRol());
        UsuarioDTO actualizado = usuarioService.actualizarUsuario(idUsuario, dto);
        return ResponseEntity.ok(actualizado);
    }

    @Operation(summary = "Listar Personal de Apoyo U.E. (Exclusivo Admin UBM)", description = "Retorna todas las Secretarías (Rol 5) y Conserjes (Rol 6), vinculados o libres, sin mezclarlos con el listado principal de Administradores y Directores")
    @GetMapping("/personal-apoyo")
    public ResponseEntity<List<PersonalApoyoDTO>> listarPersonalApoyo(
            @Parameter(description = "ID del operador Admin UBM (respaldo si no se envía Bearer JWT)") @RequestParam(required = false) Integer idUsuarioSolicitante,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, idUsuarioSolicitante);
        log.info("REST: Petición GET /api/seguridad/usuarios/personal-apoyo por operador ID: {}", idOperador);
        return ResponseEntity.ok(usuarioService.listarPersonalApoyoParaUbm(idOperador));
    }

    @Operation(summary = "Actualizar Personal de Apoyo U.E. (Exclusivo Admin UBM)", description = "Permite al Administrador UBM editar datos personales, contraseña opcional, cargo {5,6} y asignar/trasladar/desvincular U.E. validando cupos")
    @PutMapping("/personal-apoyo/{idUsuario}")
    public ResponseEntity<PersonalApoyoDTO> actualizarPersonalApoyo(
            @Parameter(description = "ID del funcionario de apoyo (Rol 5 o 6) a editar", required = true, example = "51") @PathVariable Integer idUsuario,
            @RequestBody @Valid PersonalApoyoUpdateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, dto.getUsuarioModificacion());
        log.info("REST: Petición PUT /api/seguridad/usuarios/personal-apoyo/{} por operador ID: {}", idUsuario,
                idOperador);
        return ResponseEntity.ok(usuarioService.actualizarPersonalApoyoParaUbm(idUsuario, dto, idOperador));
    }

    @Operation(summary = "Baja lógica de Personal de Apoyo U.E. (Exclusivo Admin UBM)", description = "Aplica baja lógica a una Secretaría (Rol 5) o Conserje (Rol 6) registrando bitácora")
    @PatchMapping("/personal-apoyo/{idUsuario}/baja")
    public ResponseEntity<Void> darBajaPersonalApoyo(
            @Parameter(description = "ID del funcionario de apoyo (Rol 5 o 6)", required = true, example = "51") @PathVariable Integer idUsuario,
            @RequestParam(required = false) Integer usuarioModificacion,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, usuarioModificacion);
        log.info("REST: Petición PATCH /api/seguridad/usuarios/personal-apoyo/{}/baja por operador ID: {}", idUsuario,
                idOperador);
        usuarioService.darBajaPersonalApoyoParaUbm(idUsuario, idOperador);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Reactivar Personal de Apoyo U.E. (Exclusivo Admin UBM)", description = "Reactiva a una Secretaría (Rol 5) o Conserje (Rol 6) validando cupo si tiene U.E. asignada")
    @PatchMapping("/personal-apoyo/{idUsuario}/reactivar")
    public ResponseEntity<Void> reactivarPersonalApoyo(
            @Parameter(description = "ID del funcionario de apoyo (Rol 5 o 6)", required = true, example = "51") @PathVariable Integer idUsuario,
            @RequestParam(required = false) Integer usuarioModificacion,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, usuarioModificacion);
        log.info("REST: Petición PATCH /api/seguridad/usuarios/personal-apoyo/{}/reactivar por operador ID: {}",
                idUsuario, idOperador);
        usuarioService.reactivarPersonalApoyoParaUbm(idUsuario, idOperador);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Listar usuarios con filtro de jurisdicción", description = "Retorna la lista de usuarios según las competencias del rol solicitante; por defecto solo activos salvo incluirInactivos=true")
    @GetMapping
    public ResponseEntity<List<UsuarioDTO>> listarActivos(
            @Parameter(description = "ID del usuario que realiza la consulta") @RequestParam(required = false) Integer idUsuarioSolicitante,
            @Parameter(description = "Rol del usuario que realiza la consulta") @RequestParam(required = false) Integer rolSolicitante,
            @Parameter(description = "ID de la Unidad Educativa del solicitante (si aplica)") @RequestParam(required = false) Integer idUeSolicitante,
            @Parameter(description = "Incluir también usuarios dados de baja lógica (default false)") @RequestParam(required = false, defaultValue = "false") boolean incluirInactivos,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtService jwt = jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null;
        Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwt, authHeader,
                idUsuarioSolicitante);
        Integer rolEfectivo = OperadorAutenticadoResolver.resolverRolEstatico(jwt, authHeader, rolSolicitante);
        Integer ueEfectiva = OperadorAutenticadoResolver.resolverIdUeEstatico(jwt, authHeader, idUeSolicitante);
        log.info("REST: Petición GET /api/seguridad/usuarios con rolSolicitante={}, incluirInactivos={}",
                rolEfectivo, incluirInactivos);
        if (rolEfectivo != null) {
            return ResponseEntity.ok(usuarioService.listarUsuariosPorJurisdiccion(idEfectivo, rolEfectivo,
                    ueEfectiva, incluirInactivos));
        }
        List<UsuarioDTO> usuarios = incluirInactivos
                ? usuarioService.listarTodosUsuarios()
                : usuarioService.listarUsuariosActivos();
        return ResponseEntity.ok(usuarios);
    }

    @Operation(summary = "Listar usuarios por Unidad Educativa", description = "Retorna la lista de usuarios activos asignados a una Unidad Educativa específica")
    @GetMapping("/unidad-educativa/{idUe}")
    public ResponseEntity<List<UsuarioDTO>> listarPorUnidadEducativa(
            @Parameter(description = "Identificador de la Unidad Educativa", required = true, example = "10") @PathVariable Integer idUe) {
        log.info("REST: Petición GET /api/seguridad/usuarios/unidad-educativa/{}", idUe);
        List<UsuarioDTO> usuarios = usuarioService.listarPorUnidadEducativa(idUe);
        return ResponseEntity.ok(usuarios);
    }

    @Operation(summary = "Baja lógica de usuario", description = "Marca a un usuario como inactivo o lo reactiva registrando fecha y usuario responsable en la bitácora de auditoría")
    @PatchMapping("/{idUsuario}/baja")
    public ResponseEntity<Void> darBajaLogica(
            @Parameter(description = "ID del usuario a dar de baja", required = true, example = "2") @PathVariable Integer idUsuario,
            @Parameter(description = "ID del usuario administrador que ejecuta la acción", required = true, example = "1") @RequestParam Integer usuarioModificacion,
            @Parameter(description = "Estado lógico deseado (true: baja lógica, false: reactivar)", example = "true") @RequestParam(required = false, defaultValue = "true") Boolean marcaBaja,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, usuarioModificacion);
        log.info("REST: Petición PATCH /api/seguridad/usuarios/{}/baja con marcaBaja: {} por usuarioModificacion: {}",
                idUsuario, marcaBaja, idOperador);
        if (Boolean.FALSE.equals(marcaBaja)) {
            usuarioService.reactivarUsuario(idUsuario, idOperador);
        } else {
            usuarioService.darBajaLogica(idUsuario, idOperador);
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Reactivar usuario", description = "Reactiva a un usuario previamente dado de baja lógica validando cupos por Unidad Educativa")
    @PatchMapping("/{idUsuario}/reactivar")
    public ResponseEntity<Void> reactivarUsuario(
            @Parameter(description = "ID del usuario a reactivar", required = true, example = "2") @PathVariable Integer idUsuario,
            @Parameter(description = "ID del usuario administrador que ejecuta la reactivación", required = true, example = "1") @RequestParam Integer usuarioModificacion,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, usuarioModificacion);
        log.info("REST: Petición PATCH /api/seguridad/usuarios/{}/reactivar por usuarioModificacion: {}", idUsuario,
                idOperador);
        usuarioService.reactivarUsuario(idUsuario, idOperador);
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Validar token JWT y extraer claims", description = "Verifica la autenticidad y vigencia de un token JWT retornando los claims del usuario autenticado (HU-01)")
    @GetMapping("/validar-token")
    public ResponseEntity<TokenValidacionDTO> validarToken(
            @Parameter(description = "Token JWT a validar", required = true, example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...") @RequestParam String token) {
        log.info("REST: Petición GET /api/seguridad/usuarios/validar-token");
        TokenValidacionDTO respuesta = usuarioService.validarToken(token);
        return ResponseEntity.ok(respuesta);
    }

    @Operation(summary = "Cambiar mi contraseña", description = "Permite al funcionario autenticado actualizar su propia contraseña validando la actual")
    @PatchMapping("/mi-contrasena")
    public ResponseEntity<Map<String, String>> cambiarMiContrasena(
            @RequestBody CambioContrasenaDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtService jwt = jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null;
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwt, authHeader, null);
        if (idOperador == null) {
            throw new SecurityException(
                    "Acceso denegado: debe autenticarse con un token JWT válido para cambiar su contraseña.");
        }
        log.info("REST: Petición PATCH /api/seguridad/usuarios/mi-contrasena por usuario ID: {}", idOperador);
        usuarioService.cambiarMiContrasena(idOperador, dto);
        return ResponseEntity.ok(Map.of("mensaje", "Contraseña actualizada exitosamente."));
    }

    @Operation(summary = "Restablecer contraseña a clave por defecto (exclusivo Admin UBM)", description = "Restablece la contraseña de un usuario activo a Password123! y registra el evento en bitácora")
    @PatchMapping("/{idUsuario}/restablecer-contrasena")
    public ResponseEntity<Map<String, String>> restablecerContrasena(
            @Parameter(description = "ID del usuario a restablecer", required = true, example = "2") @PathVariable Integer idUsuario,
            @RequestParam(required = false) Integer usuarioModificacion,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuarioDesdeToken(authHeader, usuarioModificacion);
        log.info("REST: Petición PATCH /api/seguridad/usuarios/{}/restablecer-contrasena por operador ID: {}",
                idUsuario, idOperador);
        usuarioService.restablecerContrasena(idUsuario, idOperador);
        return ResponseEntity.ok(Map.of(
                "mensaje", "Contraseña restablecida exitosamente a la clave por defecto (Password123!)."));
    }

    @Operation(summary = "Generar hash BCrypt (exclusivo Admin UBM)", description = "Genera el hash BCrypt de una contraseña únicamente para Administrador UBM (Rol 1) sin devolver el texto plano")
    @GetMapping("/generar-hash")
    public ResponseEntity<Map<String, String>> generarHash(
            @Parameter(description = "Contraseña a cifrar", required = true) @RequestParam String password,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        JwtService jwt = jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null;
        Integer rol = OperadorAutenticadoResolver.resolverRolEstatico(jwt, authHeader, null);
        if (rol == null || rol != 1) {
            throw new SecurityException(
                    "Acceso denegado: Únicamente el Administrador UBM (Rol 1) puede generar hashes BCrypt.");
        }
        log.info("REST: Petición GET /api/seguridad/usuarios/generar-hash autorizada para Rol 1");
        String hash = usuarioService.generarHashPassword(password);
        return ResponseEntity.ok(Map.of("hash", hash));
    }

    private Integer resolverIdUsuarioDesdeToken(String authHeader, Integer idFallback) {
        JwtService jwtService = jwtServiceProvider != null ? jwtServiceProvider.getIfAvailable() : null;
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idFallback);
    }
}
