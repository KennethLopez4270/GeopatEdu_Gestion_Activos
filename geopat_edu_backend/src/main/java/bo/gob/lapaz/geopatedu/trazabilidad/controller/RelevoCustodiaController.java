package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ContextoJurisdiccionDirectivaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.IniciarRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.MonitoreoPlazoRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.RelevoCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionRelevoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.MovimientoTrazabilidadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping({"/api/trazabilidad/relevos", "/api/relevos-custodia", "/api/trazabilidad"})
@Tag(name = "Trazabilidad - Relevo de Custodia Directiva en 3 Etapas", description = "Procedimiento multipartito de traspaso de inventario entre Director Saliente, Director Entrante y homologación UBM")
@RequiredArgsConstructor
public class RelevoCustodiaController {

    private final MovimientoTrazabilidadService movimientoTrazabilidadService;
    private final JwtService jwtService;

    @GetMapping({"/mi-contexto-directivo", "/contexto-directivo", "/mi-contexto"})
    @Operation(summary = "Obtener contexto de jurisdicción directiva (Saliente vs. Entrante)", description = "Retorna las Unidades Educativas vinculadas al director autenticado, distinguiendo acceso pleno de solo revisión de traspaso")
    public ResponseEntity<ContextoJurisdiccionDirectivaDTO> obtenerMiContextoDirectivo(
            @Parameter(description = "ID del usuario director (opcional si se envía Bearer token)")
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Consultando contexto directivo para idUsuario: {}", idUsuario);
        Integer idTarget = idUsuario;
        if (idTarget == null && authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                var claims = jwtService.extraerClaims(token);
                Object idObj = claims.get("idUsuario");
                if (idObj instanceof Number num) {
                    idTarget = num.intValue();
                } else if (idObj != null) {
                    idTarget = Integer.parseInt(idObj.toString());
                }
            } catch (Exception e) {
                log.warn("No se pudo extraer idUsuario del token JWT: {}", e.getMessage());
            }
        }

        if (idTarget == null) {
            idTarget = 4;
        }

        ContextoJurisdiccionDirectivaDTO contexto = movimientoTrazabilidadService.obtenerContextoJurisdiccionDirectiva(idTarget);
        return ResponseEntity.ok(contexto);
    }

    @GetMapping("/monitoreo-plazos")
    @Operation(summary = "Control de plazos de relevo de custodia y semáforo de 90 días para monitoreo UBM", description = "Retorna todos los procesos de relevo con semáforo legal de 90 días, días transcurridos y activos pendientes")
    public ResponseEntity<List<MonitoreoPlazoRelevoDTO>> monitorearPlazos() {
        log.info("REST: Consultando tablero de control de plazos de relevo (90 días) para UBM");
        return ResponseEntity.ok(movimientoTrazabilidadService.monitorearPlazosRelevos());
    }

    @GetMapping
    @Operation(summary = "Listar trámites de relevo de custodia directiva escolar", description = "Retorna el historial de expedientes de relevo con estado de trámite, directores y número de bienes")
    public ResponseEntity<List<RelevoCustodiaDTO>> listarRelevos() {
        log.info("REST: Consultando listado de trámites de relevo de custodia");
        return ResponseEntity.ok(movimientoTrazabilidadService.listarRelevosCustodia());
    }

    @PostMapping("/iniciar")
    @Operation(summary = "Etapa 1: Iniciar acta de relevo de custodia directiva", description = "El Director Saliente inicia el traspaso institucional de bienes hacia la nueva autoridad escolar")
    public ResponseEntity<RelevoCustodiaDTO> iniciarRelevo(@RequestBody IniciarRelevoDTO dto) {
        log.info("REST: Iniciando relevo de custodia para UE ID: {}", dto.getIdUe());
        RelevoCustodiaDTO resultado = movimientoTrazabilidadService.iniciarRelevoCustodia(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @GetMapping("/{idMovimiento}/acta-conformidad-pdf")
    @Operation(summary = "Etapa 2A: Descargar acta preliminar oficial de entrega-recepción en PDF", description = "Genera en tiempo real con OpenPDF el acta oficial en tamaño Carta con doble cuadro de firma")
    public ResponseEntity<byte[]> descargarActaPdf(
            @Parameter(description = "ID del movimiento principal del relevo", example = "10")
            @PathVariable Integer idMovimiento) {
        log.info("REST: Generando PDF de acta preliminar para relevo ID: {}", idMovimiento);
        byte[] pdf = movimientoTrazabilidadService.generarActaConformidadPdfRelevo(idMovimiento);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_relevo_custodia_" + idMovimiento + ".pdf\"")
                .body(pdf);
    }

    @PatchMapping(value = "/{idMovimiento}/subir-acta-firmada", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Etapa 2B: Subir acta firmada y sellada por directores", description = "El Director Entrante o Saliente adjunta el documento PDF escaneado con firmas y sellos, pasando el trámite a revisión UBM")
    public ResponseEntity<RelevoCustodiaDTO> subirActaFirmada(
            @Parameter(description = "ID del movimiento o relevo", example = "10")
            @PathVariable Integer idMovimiento,
            @Parameter(description = "Archivo PDF escaneado con sellos y firmas")
            @RequestPart("archivoFirmado") MultipartFile archivoFirmado,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        log.info("REST: Subiendo acta firmada para relevo ID: {}", idMovimiento);
        Integer idOperador = idUsuario;
        if (idOperador == null && authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                var claims = jwtService.extraerClaims(token);
                Object idObj = claims.get("idUsuario");
                if (idObj instanceof Number num) {
                    idOperador = num.intValue();
                } else if (idObj != null) {
                    idOperador = Integer.parseInt(idObj.toString());
                }
            } catch (Exception e) {
                log.warn("No se pudo extraer idUsuario del token JWT en subirActaFirmada: {}", e.getMessage());
            }
        }
        byte[] bytes = (archivoFirmado != null && !archivoFirmado.isEmpty()) ? archivoFirmado.getBytes() : null;
        RelevoCustodiaDTO resultado = movimientoTrazabilidadService.subirActaFirmadaRelevo(idMovimiento, bytes, idOperador);
        return ResponseEntity.ok(resultado);
    }

    @PatchMapping("/{idMovimiento}/resolver-ubm")
    @Operation(summary = "Etapa 3: Dictaminar resolución UBM (Aprobación o Rechazo)", description = "El Administrador UBM emite el dictamen formal, homologando la custodia o devolviendo el trámite con observaciones")
    public ResponseEntity<RelevoCustodiaDTO> resolverUbm(
            @Parameter(description = "ID del movimiento de relevo", example = "10")
            @PathVariable Integer idMovimiento,
            @RequestBody ResolucionRelevoDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Dictaminando relevo ID: {} por UBM, aprobado: {}", idMovimiento, dto != null && dto.isAprobado());
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                var claims = jwtService.extraerClaims(token);
                Integer rol = claims.get("rol", Integer.class);
                if (rol != null && rol != 1) {
                    throw new SecurityException("Operación no autorizada: Solo el Administrador UBM (Rol 1) puede dictaminar resoluciones de relevo de custodia");
                }
            } catch (SecurityException se) {
                throw se;
            } catch (Exception e) {
                log.warn("No se pudo validar rol desde token JWT: {}", e.getMessage());
            }
        }
        RelevoCustodiaDTO resultado = movimientoTrazabilidadService.resolverRelevoUbm(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @GetMapping("/{idMovimiento}/documento-sellado")
    @Operation(summary = "Descargar documento firmado y sellado del relevo", description = "Retorna el PDF escaneado con sellos y firmas adjunto al trámite")
    public ResponseEntity<byte[]> descargarDocumentoSellado(
            @Parameter(description = "ID del movimiento", example = "10")
            @PathVariable Integer idMovimiento) {
        log.info("REST: Descargando PDF sellado de relevo ID: {}", idMovimiento);
        byte[] pdf = movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(idMovimiento);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_relevo_" + idMovimiento + "_sellado.pdf\"")
                .body(pdf);
    }
}

