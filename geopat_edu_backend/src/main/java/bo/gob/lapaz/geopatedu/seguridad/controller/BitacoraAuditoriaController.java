package bo.gob.lapaz.geopatedu.seguridad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RestController
@RequestMapping({"/api/seguridad/bitacora", "/api/auditoria/logs", "/api/auditoria"})
@RequiredArgsConstructor
@Tag(name = "Seguridad - Bitácora de Auditoría", description = "Consulta inmutable de logs transaccionales y verificación UUID")
public class BitacoraAuditoriaController {

    private static final String MSG_SOLO_UBM =
            "Acceso denegado: Únicamente el Administrador UBM (Rol 1) puede consultar la Bitácora de Auditoría.";

    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    @Autowired(required = false)
    private JwtService jwtService;

    @Operation(summary = "Listar todos los eventos de auditoría", description = "Retorna el historial completo de eventos del sistema ordenados cronológicamente de forma descendente, con filtro opcional por rango de fechas (YYYY-MM-DD)")
    @GetMapping({"", "/logs"})
    public ResponseEntity<List<BitacoraDTO>> listarTodo(
            @Parameter(description = "Fecha inicial inclusiva (YYYY-MM-DD)", example = "2026-11-01")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaDesde,
            @Parameter(description = "Fecha final inclusiva (YYYY-MM-DD)", example = "2026-11-30")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaHasta,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        OperadorAutenticadoResolver.exigirRolUbmSiAutenticadoEstatico(jwtService, authHeader, MSG_SOLO_UBM);
        log.info("REST: Petición GET /api/auditoria/logs (fechaDesde={}, fechaHasta={})", fechaDesde, fechaHasta);
        List<BitacoraDTO> bitacora = (fechaDesde != null || fechaHasta != null)
                ? bitacoraAuditoriaService.listarTodo(fechaDesde, fechaHasta)
                : bitacoraAuditoriaService.listarTodo();
        return ResponseEntity.ok(bitacora);
    }

    @Operation(summary = "Listar eventos por usuario", description = "Retorna las acciones y eventos realizados por un usuario específico")
    @GetMapping("/usuario/{idUsuario}")
    public ResponseEntity<List<BitacoraDTO>> listarPorUsuario(
            @Parameter(description = "Identificador único del usuario", required = true, example = "1")
            @PathVariable Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        OperadorAutenticadoResolver.exigirRolUbmSiAutenticadoEstatico(jwtService, authHeader, MSG_SOLO_UBM);
        log.info("REST: Petición GET /api/seguridad/bitacora/usuario/{}", idUsuario);
        List<BitacoraDTO> bitacora = bitacoraAuditoriaService.listarPorUsuario(idUsuario);
        return ResponseEntity.ok(bitacora);
    }

    @Operation(summary = "Buscar evento por UUID de respaldo", description = "Permite verificar la autenticidad e inmutabilidad de un documento o transacción a través de su código UUID")
    @GetMapping("/uuid/{uuid}")
    public ResponseEntity<BitacoraDTO> buscarPorUuid(
            @Parameter(description = "Código UUID de respaldo", required = true, example = "550e8400-e29b-41d4-a716-446655440000")
            @PathVariable String uuid,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        OperadorAutenticadoResolver.exigirRolUbmSiAutenticadoEstatico(jwtService, authHeader, MSG_SOLO_UBM);
        log.info("REST: Petición GET /api/seguridad/bitacora/uuid/{}", uuid);
        BitacoraDTO bitacora = bitacoraAuditoriaService.buscarPorUuid(uuid);
        return ResponseEntity.ok(bitacora);
    }
}
