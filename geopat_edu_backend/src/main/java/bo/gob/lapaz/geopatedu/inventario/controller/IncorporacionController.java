package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.service.IncorporacionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/inventario/incorporaciones")
@Tag(name = "Inventario - Incorporaciones y Donaciones", description = "Trámite de donaciones e incorporaciones extraordinarias de bienes con homologación y dictamen UBM (HU-05 y HU-06)")
@RequiredArgsConstructor
public class IncorporacionController {

    private final IncorporacionService incorporacionService;

    @PostMapping
    @Operation(summary = "Crear solicitud de incorporación por donación", description = "Registra un nuevo trámite de incorporación con acta notariada y lote de bienes con evidencia fotográfica (HU-05)")
    public ResponseEntity<SolicitudIncorporacionDTO> crearSolicitudIncorporacion(@RequestBody SolicitudIncorporacionCreateDTO dto) {
        log.info("REST: Solicitud para registrar trámite de incorporación para UE ID: {}", dto.getIdUe());
        SolicitudIncorporacionDTO creada = incorporacionService.crearSolicitudIncorporacion(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{idSolicitudInc}/evaluar")
    @Operation(summary = "Evaluar y dictaminar solicitud de incorporación", description = "Dictamen técnico de UBM: homologa los bienes al catálogo oficial, genera activos fijos y notifica al director (HU-06)")
    public ResponseEntity<SolicitudIncorporacionDTO> evaluarSolicitudUbm(
            @Parameter(description = "ID de la solicitud de incorporación", example = "1")
            @PathVariable Integer idSolicitudInc,
            @RequestBody EvaluacionIncorporacionDTO dto) {
        log.info("REST: Solicitud para dictaminar trámite de incorporación ID: {}", idSolicitudInc);
        SolicitudIncorporacionDTO evaluada = incorporacionService.evaluarSolicitudUbm(idSolicitudInc, dto);
        return ResponseEntity.ok(evaluada);
    }

    @GetMapping
    @Operation(summary = "Listar todas las solicitudes de incorporación", description = "Retorna el historial completo de solicitudes de incorporación para la bandeja de supervisión UBM")
    public ResponseEntity<List<SolicitudIncorporacionDTO>> listarTodas() {
        log.info("REST: Solicitud para listar todas las incorporaciones");
        return ResponseEntity.ok(incorporacionService.listarTodas());
    }

    @GetMapping("/usuario/{idUsuario}")
    @Operation(summary = "Listar solicitudes de incorporación por usuario director", description = "Retorna las solicitudes creadas por un usuario director específico")
    public ResponseEntity<List<SolicitudIncorporacionDTO>> listarPorUsuarioDirector(
            @Parameter(description = "ID del usuario director", example = "4")
            @PathVariable Integer idUsuario) {
        log.info("REST: Solicitud para listar incorporaciones del usuario director: {}", idUsuario);
        return ResponseEntity.ok(incorporacionService.listarPorUsuarioDirector(idUsuario));
    }

    @GetMapping("/{idSolicitudInc}/documento-respaldo")
    @Operation(summary = "Descargar documento de respaldo en PDF", description = "Descarga el acta de donación o factura en formato PDF adjunta a la solicitud")
    public ResponseEntity<byte[]> descargarDocumentoRespaldo(
            @Parameter(description = "ID de la solicitud de incorporación", example = "1")
            @PathVariable Integer idSolicitudInc) {
        log.info("REST: Solicitud para descargar documento de respaldo de incorporación ID: {}", idSolicitudInc);
        byte[] pdfBytes = incorporacionService.obtenerDocumentoRespaldo(idSolicitudInc);
        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"documento-respaldo-" + idSolicitudInc + ".pdf\"")
                .body(pdfBytes);
    }

    @GetMapping("/estado/{estadoTramite}")
    @Operation(summary = "Listar solicitudes por estado de trámite", description = "Retorna solicitudes filtradas por su estado (1: Pendiente UBM, 2: Procesado, 3: Observado)")
    public ResponseEntity<List<SolicitudIncorporacionDTO>> listarPorEstado(
            @Parameter(description = "Código del estado del trámite", example = "1")
            @PathVariable Integer estadoTramite) {
        log.info("REST: Solicitud para listar incorporaciones por estado: {}", estadoTramite);
        return ResponseEntity.ok(incorporacionService.listarPorEstado(estadoTramite));
    }

    @GetMapping("/unidad-educativa/{idUe}")
    @Operation(summary = "Listar solicitudes por unidad educativa", description = "Retorna el historial de solicitudes de incorporación presentadas por una unidad educativa")
    public ResponseEntity<List<SolicitudIncorporacionDTO>> listarPorUnidadEducativa(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        log.info("REST: Solicitud para listar incorporaciones de UE ID: {}", idUe);
        return ResponseEntity.ok(incorporacionService.listarPorUnidadEducativa(idUe));
    }
}

