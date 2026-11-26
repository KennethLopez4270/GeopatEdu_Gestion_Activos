package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.seguridad.dto.MiPersonalResumenDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.PersonalApoyoUpdateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.RegistrarPersonalApoyoDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.seguridad.service.MiPersonalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/usuarios/mi-personal")
@RequiredArgsConstructor
@Tag(name = "Seguridad - Mi Personal (Director Titular Rol 4)", description = "Vinculación y desvinculación de Secretarías (Rol 5) y Conserjes (Rol 6) por el Director Titular de la U.E.")
public class MiPersonalController {

    private final MiPersonalService miPersonalService;
    private final JwtService jwtService;

    @GetMapping
    @Operation(summary = "Consultar personal asignado y disponible", description = "Retorna el personal de apoyo (Roles 5 y 6) asignado a la U.E. titular del Director y los usuarios libres sin colegio")
    public ResponseEntity<MiPersonalResumenDTO> obtenerMiPersonal(
            @RequestParam(required = false) Integer idDirector,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idDirector);
        log.info("REST: GET /api/usuarios/mi-personal por operador ID: {}", idOperador);
        return ResponseEntity.ok(miPersonalService.obtenerMiPersonal(idOperador));
    }

    @PostMapping("/registrar")
    @Operation(summary = "Registrar nuevo personal de apoyo en la U.E. titular", description = "Permite al Director Titular (Rol 4) crear una nueva Secretaría (Rol 5) o Conserje (Rol 6) vinculado automáticamente a su U.E.")
    public ResponseEntity<PersonalApoyoDTO> registrarPersonal(
            @RequestBody @Valid RegistrarPersonalApoyoDTO dto,
            @RequestParam(required = false) Integer idDirector,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idDirector);
        log.info("REST: POST /api/usuarios/mi-personal/registrar por operador ID: {} (rol objetivo: {})",
                idOperador, dto.getRol());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(miPersonalService.registrarPersonal(idOperador, dto));
    }

    @PutMapping("/{idUsuario}")
    @Operation(summary = "Editar personal de apoyo vinculado a la U.E. titular", description = "Permite al Director Titular (Rol 4) editar datos personales, contraseña opcional y cargo {5,6} de su Secretaría o Conserje sin cambiar de U.E.")
    public ResponseEntity<PersonalApoyoDTO> actualizarPersonal(
            @Parameter(description = "ID del funcionario de apoyo (Rol 5 o 6) de su U.E.", example = "51")
            @PathVariable Integer idUsuario,
            @RequestBody @Valid PersonalApoyoUpdateDTO dto,
            @RequestParam(required = false) Integer idDirector,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idDirector);
        log.info("REST: PUT /api/usuarios/mi-personal/{} por operador ID: {}", idUsuario, idOperador);
        return ResponseEntity.ok(miPersonalService.actualizarPersonal(idOperador, idUsuario, dto));
    }

    @PostMapping("/vincular/{idUsuario}")
    @Operation(summary = "Vincular personal de apoyo a la U.E. titular", description = "Asigna una Secretaría (Rol 5) o Conserje (Rol 6) sin colegio a la U.E. titular del Director")
    public ResponseEntity<PersonalApoyoDTO> vincularPersonal(
            @Parameter(description = "ID del funcionario (Rol 5 o 6) libre", example = "5")
            @PathVariable Integer idUsuario,
            @RequestParam(required = false) Integer idDirector,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idDirector);
        log.info("REST: POST /api/usuarios/mi-personal/vincular/{} por operador ID: {}", idUsuario, idOperador);
        return ResponseEntity.ok(miPersonalService.vincularPersonal(idOperador, idUsuario));
    }

    @DeleteMapping("/desvincular/{idUsuario}")
    @Operation(summary = "Desvincular personal de apoyo de la U.E. titular", description = "Libera (id_ue = NULL, sin baja lógica) a una Secretaría o Conserje perteneciente a la U.E. titular del Director")
    public ResponseEntity<PersonalApoyoDTO> desvincularPersonal(
            @Parameter(description = "ID del funcionario (Rol 5 o 6) asignado a la U.E.", example = "5")
            @PathVariable Integer idUsuario,
            @RequestParam(required = false) Integer idDirector,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idDirector);
        log.info("REST: DELETE /api/usuarios/mi-personal/desvincular/{} por operador ID: {}", idUsuario, idOperador);
        return ResponseEntity.ok(miPersonalService.desvincularPersonal(idOperador, idUsuario));
    }

    private Integer resolverIdUsuario(String authHeader, Integer idParam) {
        if (authHeader != null && authHeader.startsWith("Bearer ") && jwtService != null) {
            try {
                var claims = jwtService.extraerClaims(authHeader.substring(7).trim());
                Object idObj = claims.get("idUsuario");
                if (idObj instanceof Number num) {
                    return num.intValue();
                } else if (idObj != null) {
                    return Integer.valueOf(idObj.toString());
                }
            } catch (Exception ex) {
                log.debug("No se pudo extraer idUsuario del token en MiPersonalController: {}", ex.getMessage());
            }
        }
        return idParam;
    }
}
