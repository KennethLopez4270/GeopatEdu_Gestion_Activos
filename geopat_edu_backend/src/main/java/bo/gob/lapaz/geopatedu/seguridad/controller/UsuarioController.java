package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.seguridad.dto.AuthResponseDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.LoginRequestDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.TokenValidacionDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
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
    public ResponseEntity<UsuarioDTO> registrar(@RequestBody @Valid UsuarioCreateDTO dto) {
        log.info("REST: Petición POST /api/seguridad/usuarios para CI: {}, rol: {}", dto.getCarnetIdentidad(),
                dto.getRol());
        UsuarioDTO creado = usuarioService.registrarUsuario(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(summary = "Actualizar usuario", description = "Actualiza datos personales, contraseña opcional y asignación de rol/U.E. de un usuario activo validando RBAC e integridad patrimonial")
    @PutMapping("/{idUsuario}")
    public ResponseEntity<UsuarioDTO> actualizar(
            @Parameter(description = "ID del usuario a actualizar", required = true, example = "2")
            @PathVariable Integer idUsuario,
            @RequestBody @Valid UsuarioUpdateDTO dto) {
        log.info("REST: Petición PUT /api/seguridad/usuarios/{} para CI: {}, rol: {}", idUsuario, dto.getCarnetIdentidad(), dto.getRol());
        UsuarioDTO actualizado = usuarioService.actualizarUsuario(idUsuario, dto);
        return ResponseEntity.ok(actualizado);
    }

    @Operation(summary = "Listar usuarios activos con filtro de jurisdicción", description = "Retorna la lista de usuarios según las competencias del rol solicitante")
    @GetMapping
    public ResponseEntity<List<UsuarioDTO>> listarActivos(
            @Parameter(description = "ID del usuario que realiza la consulta") @RequestParam(required = false) Integer idUsuarioSolicitante,
            @Parameter(description = "Rol del usuario que realiza la consulta") @RequestParam(required = false) Integer rolSolicitante,
            @Parameter(description = "ID de la Unidad Educativa del solicitante (si aplica)") @RequestParam(required = false) Integer idUeSolicitante) {
        log.info("REST: Petición GET /api/seguridad/usuarios con rolSolicitante={}", rolSolicitante);
        if (rolSolicitante != null) {
            return ResponseEntity.ok(usuarioService.listarUsuariosPorJurisdiccion(idUsuarioSolicitante, rolSolicitante,
                    idUeSolicitante));
        }
        List<UsuarioDTO> usuarios = usuarioService.listarUsuariosActivos();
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
            @Parameter(description = "Estado lógico deseado (true: baja lógica, false: reactivar)", example = "true") @RequestParam(required = false, defaultValue = "true") Boolean marcaBaja) {
        log.info("REST: Petición PATCH /api/seguridad/usuarios/{}/baja con marcaBaja: {} por usuarioModificacion: {}",
                idUsuario, marcaBaja, usuarioModificacion);
        if (Boolean.FALSE.equals(marcaBaja)) {
            usuarioService.reactivarUsuario(idUsuario, usuarioModificacion);
        } else {
            usuarioService.darBajaLogica(idUsuario, usuarioModificacion);
        }
        return ResponseEntity.ok().build();
    }

    @Operation(summary = "Reactivar usuario", description = "Reactiva a un usuario previamente dado de baja lógica validando cupos por Unidad Educativa")
    @PatchMapping("/{idUsuario}/reactivar")
    public ResponseEntity<Void> reactivarUsuario(
            @Parameter(description = "ID del usuario a reactivar", required = true, example = "2") @PathVariable Integer idUsuario,
            @Parameter(description = "ID del usuario administrador que ejecuta la reactivación", required = true, example = "1") @RequestParam Integer usuarioModificacion) {
        log.info("REST: Petición PATCH /api/seguridad/usuarios/{}/reactivar por usuarioModificacion: {}", idUsuario,
                usuarioModificacion);
        usuarioService.reactivarUsuario(idUsuario, usuarioModificacion);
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

    @Operation(summary = "Generar hash BCrypt (utilitario)", description = "Genera el hash BCrypt de una contraseña en texto plano para desarrollo o inicialización")
    @GetMapping("/generar-hash")
    public ResponseEntity<Map<String, String>> generarHash(
            @Parameter(description = "Contraseña en texto plano a cifrar", required = true, example = "admin123") @RequestParam String password) {
        log.info("REST: Petición GET /api/seguridad/usuarios/generar-hash");
        String hash = usuarioService.generarHashPassword(password);
        return ResponseEntity.ok(Map.of("password", password, "hash", hash));
    }
}
