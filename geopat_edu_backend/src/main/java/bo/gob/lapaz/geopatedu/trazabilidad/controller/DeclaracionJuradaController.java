package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.CierreSelladoDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.DeclaracionJuradaService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/trazabilidad/declaraciones-juradas")
@Tag(name = "Trazabilidad - Declaraciones Juradas y Verificación UUID", description = "Emisión de actas digitales de custodia, sellado físico y verificación pública de autenticidad mediante código UUID (HU-13)")
@RequiredArgsConstructor
public class DeclaracionJuradaController {

    private final DeclaracionJuradaService declaracionJuradaService;

    @PostMapping
    @Operation(summary = "Emitir Declaración Jurada digital con código UUID", description = "Genera un acta certificada de custodia congelando el estado físico y operatividad de los bienes bajo responsabilidad del director (HU-13)")
    public ResponseEntity<DeclaracionJuradaDTO> emitirDeclaracionJurada(@RequestBody DeclaracionJuradaCreateDTO dto) {
        if (dto != null) {
            dto.setUsuarioDirector(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioDirector()));
        }
        log.info("REST: Solicitud para emitir declaración jurada para edificio ID: {}", dto != null ? dto.getIdSieInfraestructura() : null);
        DeclaracionJuradaDTO creada = declaracionJuradaService.emitirDeclaracionJurada(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{idDeclaracion}/sellar")
    @Operation(summary = "Registrar documento sellado de la Declaración Jurada", description = "Adjunta el PDF físico firmado y sellado, consolidando formalmente el cierre de la declaración jurada")
    public ResponseEntity<DeclaracionJuradaDTO> registrarDocumentoSellado(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion,
            @RequestBody CierreSelladoDeclaracionDTO dto) {
        if (dto != null) {
            dto.setUsuarioEjecutor(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioEjecutor()));
        }
        log.info("REST: Solicitud para registrar documento sellado en declaración jurada ID: {}", idDeclaracion);
        DeclaracionJuradaDTO sellada = declaracionJuradaService.registrarDocumentoSellado(idDeclaracion, dto);
        return ResponseEntity.ok(sellada);
    }

    @GetMapping("/verificar/{uuid}")
    @Operation(summary = "Verificar autenticidad de declaración jurada por UUID", description = "Permite a entes de fiscalización o control social validar la autenticidad y el inventario certificado mediante el código UUID del acta (HU-13)")
    public ResponseEntity<DeclaracionJuradaDTO> verificarPorUuid(
            @Parameter(description = "Código UUID de verificación del documento", example = "550e8400-e29b-41d4-a716-446655440000")
            @PathVariable String uuid) {
        log.info("REST: Solicitud de verificación para UUID: {}", uuid);
        return ResponseEntity.ok(declaracionJuradaService.verificarPorUuid(uuid));
    }

    @GetMapping("/edificio/{idSieInfraestructura}")
    @Operation(summary = "Listar declaraciones juradas por edificio escolar", description = "Retorna el histórico de declaraciones y actas digitales emitidas para un establecimiento educativo")
    public ResponseEntity<List<DeclaracionJuradaDTO>> listarPorInfraestructura(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud para listar actas de edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(declaracionJuradaService.listarPorInfraestructura(idSieInfraestructura));
    }

    @GetMapping("/edificio/{idSieInfraestructura}/selladas")
    @Operation(summary = "Listar declaraciones juradas selladas por edificio escolar", description = "Retorna las declaraciones juradas que ya cuentan con sello físico escaneado para la infraestructura")
    public ResponseEntity<List<DeclaracionJuradaDTO>> listarSelladasPorInfraestructura(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud para listar actas selladas de edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(declaracionJuradaService.listarSelladasPorInfraestructura(idSieInfraestructura));
    }

    @GetMapping("/{idDeclaracion}/pdf-original")
    @Operation(summary = "Descargar PDF original de la declaración jurada", description = "Descarga el archivo PDF original generado por el sistema")
    public ResponseEntity<byte[]> obtenerPdfOriginal(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion) {
        log.info("REST: Solicitud de descarga de PDF original para declaración ID: {}", idDeclaracion);
        byte[] pdf = declaracionJuradaService.obtenerPdfOriginal(idDeclaracion);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"declaracion-" + idDeclaracion + "-original.pdf\"")
                .body(pdf);
    }

    @GetMapping("/{idDeclaracion}/pdf-sellado")
    @Operation(summary = "Descargar PDF sellado de la declaración jurada", description = "Descarga el archivo PDF con sellos y firmas físicas escaneadas")
    public ResponseEntity<byte[]> obtenerPdfSellado(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion,
            @RequestParam(value = "idUsuario", required = false) Integer idUsuario,
            @org.springframework.web.bind.annotation.RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, authHeader, idUsuario);
        log.info("REST: Solicitud de descarga de PDF sellado para declaración ID: {} por usuario: {}", idDeclaracion, idOperador);
        byte[] pdf = idOperador != null
                ? declaracionJuradaService.obtenerPdfSellado(idDeclaracion, idOperador)
                : declaracionJuradaService.obtenerPdfSellado(idDeclaracion);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"declaracion-" + idDeclaracion + "-sellado.pdf\"")
                .body(pdf);
    }

    @PostMapping(value = "/{idDeclaracion}/contrafirma-ubm", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Paso 2 Cierre: Contrafirma obligatoria y sellado definitivo UBM (Multipart)", description = "La UBM sube el PDF final contrafirmado y sellado (con ambas firmas) para consolidar el cierre anual")
    public ResponseEntity<DeclaracionJuradaDTO> contrafirmarUbmMultipart(
            @PathVariable Integer idDeclaracion,
            @RequestParam("idUsuarioUbm") Integer idUsuarioUbm,
            @RequestParam(value = "accion", required = false) String accion,
            @RequestParam(value = "aprobado", required = false, defaultValue = "false") boolean aprobado,
            @RequestParam(value = "dictamenUbm", required = false) String dictamenUbm,
            @org.springframework.web.bind.annotation.RequestPart(value = "archivoContrafirmaPdf", required = false) org.springframework.web.multipart.MultipartFile archivoContrafirmaPdf,
            @org.springframework.web.bind.annotation.RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws java.io.IOException {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, authHeader, idUsuarioUbm);
        bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO dto = bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO.builder()
                .idUsuarioUbm(idOperador)
                .aprobado(aprobado)
                .accion(accion)
                .dictamenUbm(dictamenUbm)
                .build();
        byte[] bytes = (archivoContrafirmaPdf != null && !archivoContrafirmaPdf.isEmpty()) ? archivoContrafirmaPdf.getBytes() : null;
        DeclaracionJuradaDTO resultado = declaracionJuradaService.contrafirmarDeclaracionUbm(idDeclaracion, dto, bytes);
        return ResponseEntity.ok(resultado);
    }

    @PostMapping(value = "/{idDeclaracion}/contrafirma-ubm", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Paso 2 Cierre: Contrafirma obligatoria y sellado definitivo UBM (JSON)")
    public ResponseEntity<DeclaracionJuradaDTO> contrafirmarUbmJson(
            @PathVariable Integer idDeclaracion,
            @RequestBody bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO dto,
            @org.springframework.web.bind.annotation.RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setIdUsuarioUbm(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, authHeader, dto.getIdUsuarioUbm()));
        }
        DeclaracionJuradaDTO resultado = declaracionJuradaService.validarCierreUbm(idDeclaracion, dto);
        return ResponseEntity.ok(resultado);
    }

    @PostMapping(value = "/{idDeclaracion}/sellar-archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Registrar documento sellado mediante archivo MultipartFile", description = "Sube el documento escaneado firmado y sellado físicamente para formalizar el cierre de la declaración jurada")
    public ResponseEntity<DeclaracionJuradaDTO> sellarConArchivo(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion,
            @Parameter(description = "ID del usuario ejecutor o funcionario que registra el sellado", example = "1")
            @org.springframework.web.bind.annotation.RequestParam Integer usuarioEjecutor,
            @Parameter(description = "Archivo PDF escaneado con sellos y firmas físicas")
            @org.springframework.web.bind.annotation.RequestPart("archivoSellado") org.springframework.web.multipart.MultipartFile archivoSellado) throws java.io.IOException {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioEjecutor);
        log.info("REST: Subida de archivo sellado para declaración jurada ID: {} por usuario ID: {}", idDeclaracion, idOperador);
        byte[] bytes = (archivoSellado != null && !archivoSellado.isEmpty()) ? archivoSellado.getBytes() : null;
        CierreSelladoDeclaracionDTO dto = CierreSelladoDeclaracionDTO.builder()
                .usuarioEjecutor(idOperador)
                .documentoSellado(bytes)
                .build();
        DeclaracionJuradaDTO sellada = declaracionJuradaService.registrarDocumentoSellado(idDeclaracion, dto);
        return ResponseEntity.ok(sellada);
    }

    @GetMapping("/edificio/{idSie}/cuadre")
    @Operation(summary = "Cuadre de inventario físico vs actas del edificio", description = "Verifica si todos los activos físicos del edificio están amparados en actas anuales de esa gestión sin solapamientos")
    public ResponseEntity<bo.gob.lapaz.geopatedu.trazabilidad.dto.CuadreInventarioEdificioDTO> obtenerCuadre(
            @Parameter(description = "ID del edificio escolar (SIE)", example = "1")
            @PathVariable Integer idSie,
            @Parameter(description = "Gestión fiscal a evaluar (por defecto gestión actual)")
            @RequestParam(required = false) Integer gestion) {
        log.info("REST: Solicitud de cuadre de inventario para edificio ID: {}, gestión: {}", idSie, gestion);
        return ResponseEntity.ok(declaracionJuradaService.obtenerCuadreInventarioEdificio(idSie, gestion));
    }

    @GetMapping("/cumplimiento-gestion")
    @Operation(summary = "Control de cumplimiento de Declaraciones Juradas por Unidad Educativa (UBM / DME)")
    public ResponseEntity<bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenCumplimientoGestionDTO> obtenerCumplimientoPorGestion(
            @RequestParam(required = false) Integer gestion,
            @RequestParam(required = false) Integer idUsuario,
            @org.springframework.web.bind.annotation.RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, authHeader, idUsuario);
        return ResponseEntity.ok(declaracionJuradaService.obtenerCumplimientoPorGestion(gestion, idOperador));
    }

    @PostMapping("/cumplimiento-gestion/{idUe}/recordatorio")
    @Operation(summary = "Enviar recordatorio UBM a Director Titular de U.E. con declaración pendiente")
    public ResponseEntity<bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO> enviarRecordatorioDeclaracion(
            @PathVariable Integer idUe,
            @RequestParam(required = false) Integer gestion,
            @RequestParam(required = false) Integer idUsuarioUbm,
            @org.springframework.web.bind.annotation.RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, authHeader, idUsuarioUbm);
        return ResponseEntity.ok(declaracionJuradaService.enviarRecordatorioDeclaracion(idUe, gestion, idOperador));
    }
}
