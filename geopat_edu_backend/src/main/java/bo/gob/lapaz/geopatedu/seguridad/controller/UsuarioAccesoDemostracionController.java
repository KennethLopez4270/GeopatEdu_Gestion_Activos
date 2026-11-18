package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDemostracionDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/seguridad/usuarios")
@RequiredArgsConstructor
@ConditionalOnProperty(name = "geopatedu.demo.listado-usuarios-login", havingValue = "true")
@Tag(name = "Seguridad - Demostración", description = "Listado de usuarios para entorno de demostración en inicio de sesión")
public class UsuarioAccesoDemostracionController {

    private final UsuarioService usuarioService;

    @Operation(summary = "Listado de usuarios para acceso de demostración",
               description = "Devuelve usuarios activos reducidos para el autocompletado en desarrollo/demostración")
    @GetMapping("/acceso-demostracion")
    public ResponseEntity<List<UsuarioDemostracionDTO>> obtenerUsuariosDemostracion() {
        log.info("REST: Solicitud GET /api/seguridad/usuarios/acceso-demostracion");
        return ResponseEntity.ok(usuarioService.listarUsuariosDemostracion());
    }
}
