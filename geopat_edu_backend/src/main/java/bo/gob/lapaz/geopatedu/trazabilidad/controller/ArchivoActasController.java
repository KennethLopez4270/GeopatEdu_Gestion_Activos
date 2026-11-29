package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ArchivoActaPdfDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenArchivoActasDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.ArchivoActasService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/archivo-actas")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Archivo Central de Actas", description = "Repositorio consolidado de actas oficiales y respaldos firmados PDF (exclusivo UBM y DME)")
public class ArchivoActasController {

    private final ArchivoActasService archivoActasService;
    private final OperadorAutenticadoResolver operadorAutenticadoResolver;

    @GetMapping
    @Operation(summary = "Listar Archivo Central de Actas", description = "Consolida actas de dotaciones, relevos, transferencias entre U.E., bajas, declaraciones juradas e incorporaciones (solo UBM y DME)")
    public ResponseEntity<ResumenArchivoActasDTO> listarArchivoActas(
            @RequestParam(required = false) String tipoActo,
            @RequestParam(required = false) String estadoDocumental,
            @RequestParam(required = false) Integer idUe,
            @RequestParam(required = false) Integer gestion,
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = operadorAutenticadoResolver.resolverIdUsuario(authHeader, idUsuario);
        log.info("REST: Consultando Archivo Central de Actas (tipo={}, estado={}, ue={}, gestion={}) por operador ID: {}",
                tipoActo, estadoDocumental, idUe, gestion, idOperador);
        return ResponseEntity.ok(
                archivoActasService.listarArchivoActas(tipoActo, estadoDocumental, idUe, gestion, q, idOperador));
    }

    @GetMapping("/{tipoActo}/{idRegistro}/pdf")
    @Operation(summary = "Visualizar o descargar PDF de un acta", description = "Retorna el PDF firmado/respaldado o el acta oficial del sistema con Content-Disposition inline para visor integrado")
    public ResponseEntity<byte[]> obtenerPdfActa(
            @PathVariable String tipoActo,
            @PathVariable Integer idRegistro,
            @RequestParam(defaultValue = "FIRMADO") String variante,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = operadorAutenticadoResolver.resolverIdUsuario(authHeader, idUsuario);
        log.info("REST: Solicitando PDF de acta {}/{} (variante={}) por operador ID: {}",
                tipoActo, idRegistro, variante, idOperador);
        ArchivoActaPdfDTO archivo = archivoActasService.obtenerPdfActa(tipoActo, idRegistro, variante, idOperador);
        MediaType mediaType = MediaType.APPLICATION_PDF;
        if (archivo.getContentType() != null && !archivo.getContentType().isBlank()) {
            try {
                mediaType = MediaType.parseMediaType(archivo.getContentType());
            } catch (Exception ignored) {
                mediaType = MediaType.APPLICATION_PDF;
            }
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + archivo.getNombreArchivo() + "\"")
                .body(archivo.getBytes());
    }
}
