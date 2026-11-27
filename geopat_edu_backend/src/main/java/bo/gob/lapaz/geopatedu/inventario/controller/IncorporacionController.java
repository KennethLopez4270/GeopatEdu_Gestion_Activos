package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.inventario.dto.EvaluacionIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudIncorporacionDTO;
import bo.gob.lapaz.geopatedu.inventario.service.IncorporacionService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DocumentoAdjuntoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.DocumentoAdjuntoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/inventario/incorporaciones")
@Tag(name = "Inventario - Incorporaciones y Donaciones", description = "Trámite de donaciones e incorporaciones extraordinarias de bienes con homologación y dictamen UBM (HU-05 y HU-06)")
@RequiredArgsConstructor
public class IncorporacionController {

    private final IncorporacionService incorporacionService;

    @Autowired(required = false)
    private DocumentoAdjuntoService documentoAdjuntoService;

    @Autowired(required = false)
    private JwtService jwtService;

    @PostMapping
    @Operation(summary = "Crear solicitud de incorporación por donación", description = "Registra un nuevo trámite de incorporación con acta notariada y lote de bienes con evidencia fotográfica (HU-05)")
    public ResponseEntity<SolicitudIncorporacionDTO> crearSolicitudIncorporacion(
            @RequestBody SolicitudIncorporacionCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioDirector(resolverIdUsuario(dto.getUsuarioDirector(), authHeader));
        }
        log.info("REST: Solicitud para registrar trámite de incorporación para UE ID: {}", dto != null ? dto.getIdUe() : null);
        SolicitudIncorporacionDTO creada = incorporacionService.crearSolicitudIncorporacion(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PutMapping("/{idSolicitudInc}/evaluar")
    @Operation(summary = "Evaluar y dictaminar solicitud de incorporación", description = "Dictamen técnico de UBM: homologa los bienes al catálogo oficial, genera activos fijos y notifica al director (HU-06)")
    public ResponseEntity<SolicitudIncorporacionDTO> evaluarSolicitudUbm(
            @Parameter(description = "ID de la solicitud de incorporación", example = "1")
            @PathVariable Integer idSolicitudInc,
            @RequestBody EvaluacionIncorporacionDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioEvaluadorUbm(resolverIdUsuario(dto.getUsuarioEvaluadorUbm(), authHeader));
        }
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

    @GetMapping("/{idSolicitudInc}/acta-oficial-pdf")
    @Operation(summary = "Descargar Acta Oficial GAMLP de Incorporación (PDF)", description = "Genera el Formulario I — Acta de Incorporación de Bienes de Uso en PDF oficial GAMLP (disponible solo para solicitudes aprobadas)")
    public ResponseEntity<byte[]> descargarActaOficialPdf(
            @Parameter(description = "ID de la solicitud de incorporación aprobada", example = "1")
            @PathVariable Integer idSolicitudInc) {
        log.info("REST: Solicitud para generar Acta Oficial GAMLP de incorporación ID: {}", idSolicitudInc);
        byte[] pdfBytes = incorporacionService.generarPdfActaOficial(idSolicitudInc);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"acta-incorporacion-" + idSolicitudInc + ".pdf\"")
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

    // =========================================================================
    // MÚLTIPLES DOCUMENTOS ADJUNTOS (1:N) PARA DONACIONES E INCORPORACIONES
    // =========================================================================

    @GetMapping("/{idSolicitudInc}/adjuntos")
    @Operation(summary = "Listar múltiples documentos adjuntos de una solicitud de incorporación (incluye acta legada si aplica)")
    public ResponseEntity<List<DocumentoAdjuntoDTO>> listarAdjuntos(
            @PathVariable Integer idSolicitudInc,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        return ResponseEntity.ok(documentoAdjuntoService.listarAdjuntosIncorporacion(idSolicitudInc, idOperador));
    }

    @PostMapping(value = "/{idSolicitudInc}/adjuntos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir uno o múltiples archivos adjuntos respaldatorios (PDF/JPEG/PNG/WebP, máx 15MB, hasta 10 por solicitud)")
    public ResponseEntity<?> subirAdjunto(
            @PathVariable Integer idSolicitudInc,
            @RequestPart(value = "archivo", required = false) MultipartFile archivo,
            @RequestPart(value = "archivos", required = false) List<MultipartFile> archivos,
            @RequestParam(value = "tipoDocumento", defaultValue = "OTRO_RESPALDO") String tipoDocumento,
            @RequestParam(value = "tiposDocumento", required = false) List<String> tiposDocumento,
            @RequestParam(value = "descripcion", required = false) String descripcion,
            @RequestParam(value = "descripciones", required = false) List<String> descripciones,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        if (archivos != null && !archivos.isEmpty()) {
            List<DocumentoAdjuntoService.ArchivoEntrada> lote = new java.util.ArrayList<>();
            for (int i = 0; i < archivos.size(); i++) {
                MultipartFile f = archivos.get(i);
                if (f == null || f.isEmpty() || f.getSize() == 0) {
                    throw new IllegalArgumentException("Uno de los archivos adjuntos está vacío (0 bytes).");
                }
                String tipo = (tiposDocumento != null && i < tiposDocumento.size() && tiposDocumento.get(i) != null && !tiposDocumento.get(i).isBlank())
                        ? tiposDocumento.get(i) : tipoDocumento;
                String desc = (descripciones != null && i < descripciones.size()) ? descripciones.get(i) : descripcion;
                lote.add(new DocumentoAdjuntoService.ArchivoEntrada(f.getBytes(), f.getOriginalFilename(), tipo, desc));
            }
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(documentoAdjuntoService.subirAdjuntosIncorporacionLote(idSolicitudInc, lote, idOperador));
        }
        if (archivo == null || archivo.isEmpty() || archivo.getSize() == 0) {
            throw new IllegalArgumentException("El archivo adjunto está vacío (0 bytes).");
        }
        DocumentoAdjuntoDTO creado = documentoAdjuntoService.subirAdjuntoIncorporacion(
                idSolicitudInc, archivo.getBytes(), archivo.getOriginalFilename(), tipoDocumento, descripcion, idOperador);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/{idSolicitudInc}/adjuntos/{idAdjunto}/descargar")
    @Operation(summary = "Descargar o visualizar un archivo adjunto específico de una solicitud de incorporación")
    public ResponseEntity<byte[]> descargarAdjunto(
            @PathVariable Integer idSolicitudInc,
            @PathVariable Long idAdjunto,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        DocumentoAdjuntoService.DescargaAdjuntoResult res =
                documentoAdjuntoService.descargarAdjuntoIncorporacion(idSolicitudInc, idAdjunto, idOperador);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(res.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + res.nombreArchivo() + "\"")
                .body(res.bytes());
    }

    @DeleteMapping("/{idSolicitudInc}/adjuntos/{idAdjunto}")
    @Operation(summary = "Eliminar lógicamente un archivo adjunto de una solicitud de incorporación abierta")
    public ResponseEntity<Void> eliminarAdjunto(
            @PathVariable Integer idSolicitudInc,
            @PathVariable Long idAdjunto,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        documentoAdjuntoService.eliminarAdjuntoIncorporacion(idSolicitudInc, idAdjunto, idOperador);
        return ResponseEntity.noContent().build();
    }

    private Integer resolverIdUsuario(Integer idUsuario, String authHeader) {
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuario);
    }
}

