package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionCierreAnualCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DeclaracionJuradaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidacionUbmDeclaracionDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.DeclaracionJuradaService;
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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/declaraciones")
@Tag(name = "Cierre de Gestión - Declaraciones Juradas Anuales en 3 Etapas", description = "Balance anual de inventario escolar, emisión de PDF Carta, carga de acta firmada y validación formal UBM")
@RequiredArgsConstructor
public class CierreGestionController {

    private final DeclaracionJuradaService declaracionJuradaService;

    @Autowired(required = false)
    private JwtService jwtService;

    @GetMapping
    @Operation(summary = "Listar declaraciones juradas anuales", description = "Retorna el histórico de declaraciones enriquecidas con balances de activos y estados de aprobación")
    public ResponseEntity<List<DeclaracionJuradaDTO>> listarDeclaraciones(
            @Parameter(description = "ID opcional de Unidad Educativa para filtrar", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Listando declaraciones de cierre anual para UE ID: {}", idUe);
        return ResponseEntity.ok(declaracionJuradaService.listarTodasDeclaraciones(idUe));
    }

    @PostMapping("/generar")
    @Operation(summary = "Etapa 1: Generar Declaración Jurada Anual de Cierre", description = "El Director calcula el balance patrimonial de su UE, congela el inventario y genera el código UUID con PDF Carta preliminar")
    public ResponseEntity<DeclaracionJuradaDTO> generarDeclaracionAnual(
            @RequestBody DeclaracionCierreAnualCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioDirector(resolverIdUsuario(authHeader, dto.getUsuarioDirector()));
        }
        log.info("REST: Generando cierre de gestión para UE ID: {} por director ID: {}", dto != null ? dto.getIdUe() : null, dto != null ? dto.getUsuarioDirector() : null);
        DeclaracionJuradaDTO creada = declaracionJuradaService.generarCierreGestionAnual(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping("/{idDeclaracion}/pdf-carta")
    @Operation(summary = "Etapa 2A: Descargar Declaración Jurada oficial en Tamaño Carta", description = "Genera y descarga el documento oficial con membrete GAMLP, cuadro estadístico, tabla de bienes y recuadros de firma")
    public ResponseEntity<byte[]> descargarPdfCarta(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion) {
        log.info("REST: Descargando PDF Carta oficial para declaración ID: {}", idDeclaracion);
        byte[] pdf = declaracionJuradaService.descargarPdfCartaCierre(idDeclaracion);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"declaracion-cierre-" + idDeclaracion + ".pdf\"")
                .body(pdf);
    }

    @PatchMapping(value = "/{idDeclaracion}/subir-pdf-sellado", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Etapa 2B: Subir documento PDF firmado y sellado físicamente", description = "El Director sube el acta escaneada con sellos institucionales, pasando a estado ENVIADA_PENDIENTE_UBM y notificando a la UBM")
    public ResponseEntity<DeclaracionJuradaDTO> subirPdfSellado(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion,
            @RequestParam("archivoSellado") MultipartFile archivoSellado,
            @RequestParam(value = "idUsuario", required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        log.info("REST: Subiendo PDF sellado para declaración ID: {}", idDeclaracion);
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        DeclaracionJuradaDTO actualizada = declaracionJuradaService.subirPdfSelladoCierre(
                idDeclaracion,
                archivoSellado != null ? archivoSellado.getBytes() : null,
                idOperador
        );
        return ResponseEntity.ok(actualizada);
    }

    @GetMapping("/{idDeclaracion}/documento-sellado")
    @Operation(summary = "Etapa 3A: Descargar documento PDF sellado y firmado", description = "Descarga el acta firmada por el director escolar remitida para homologación de la UBM")
    public ResponseEntity<byte[]> obtenerDocumentoSellado(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion,
            @RequestParam(value = "idUsuario", required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        log.info("REST: Descargando documento sellado para declaración ID: {} por usuario ID: {}", idDeclaracion, idOperador);
        byte[] pdf = idOperador != null
                ? declaracionJuradaService.obtenerPdfSellado(idDeclaracion, idOperador)
                : declaracionJuradaService.obtenerPdfSellado(idDeclaracion);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"declaracion-cierre-" + idDeclaracion + "-firmada.pdf\"")
                .body(pdf);
    }

    @PatchMapping(value = "/{idDeclaracion}/validar-ubm", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Etapa 3B (JSON): Dictamen de validación o devolución UBM", description = "El Administrador UBM consolida y archiva oficialmente el cierre anual o lo observa, notificando al Director")
    public ResponseEntity<DeclaracionJuradaDTO> validarUbm(
            @Parameter(description = "ID de la declaración jurada", example = "1")
            @PathVariable Integer idDeclaracion,
            @RequestBody ValidacionUbmDeclaracionDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setIdUsuarioUbm(resolverIdUsuario(authHeader, dto.getIdUsuarioUbm()));
        }
        log.info("REST: Validando cierre anual ID: {} por UBM, aprobado/accion: {}", idDeclaracion, dto != null ? (dto.getAccion() != null ? dto.getAccion() : dto.isAprobado()) : null);
        DeclaracionJuradaDTO resultado = declaracionJuradaService.validarCierreUbm(idDeclaracion, dto);
        return ResponseEntity.ok(resultado);
    }

    @PostMapping(value = {"/{idDeclaracion}/contrafirma-ubm", "/{idDeclaracion}/validar-ubm"}, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Etapa 3B (Multipart): Contrafirma y Sellado Definitivo UBM con archivo PDF con ambas firmas")
    public ResponseEntity<DeclaracionJuradaDTO> contrafirmarUbmMultipart(
            @PathVariable Integer idDeclaracion,
            @RequestParam("idUsuarioUbm") Integer idUsuarioUbm,
            @RequestParam(value = "accion", required = false) String accion,
            @RequestParam(value = "aprobado", required = false, defaultValue = "false") boolean aprobado,
            @RequestParam(value = "dictamenUbm", required = false) String dictamenUbm,
            @org.springframework.web.bind.annotation.RequestPart(value = "archivoContrafirmaPdf", required = false) MultipartFile archivoContrafirmaPdf,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuarioUbm);
        ValidacionUbmDeclaracionDTO dto = ValidacionUbmDeclaracionDTO.builder()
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
    @Operation(summary = "Etapa 3B (JSON): Contrafirma UBM mediante endpoint dedicado")
    public ResponseEntity<DeclaracionJuradaDTO> contrafirmarUbmJson(
            @PathVariable Integer idDeclaracion,
            @RequestBody ValidacionUbmDeclaracionDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        return validarUbm(idDeclaracion, dto, authHeader);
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
    @Operation(summary = "Control de cumplimiento de Declaraciones Juradas por Unidad Educativa (UBM / DME)", description = "Cruza todas las Unidades Educativas activas contra las declaraciones juradas de la gestión indicada")
    public ResponseEntity<bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenCumplimientoGestionDTO> obtenerCumplimientoPorGestion(
            @Parameter(description = "Gestión fiscal (año). Si se omite, usa el año actual", example = "2026")
            @RequestParam(required = false) Integer gestion,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        log.info("REST: Control de cumplimiento de Declaraciones Juradas gestión {} solicitado por usuario ID: {}", gestion, idOperador);
        return ResponseEntity.ok(declaracionJuradaService.obtenerCumplimientoPorGestion(gestion, idOperador));
    }

    @PostMapping("/cumplimiento-gestion/{idUe}/recordatorio")
    @Operation(summary = "Enviar recordatorio UBM a Director Titular de U.E. con declaración pendiente", description = "Exclusivo para Administrador UBM (Rol 1): emite notificación institucional y registra evento en bitácora")
    public ResponseEntity<bo.gob.lapaz.geopatedu.trazabilidad.dto.CumplimientoDeclaracionUeDTO> enviarRecordatorioDeclaracion(
            @PathVariable Integer idUe,
            @RequestParam(required = false) Integer gestion,
            @RequestParam(required = false) Integer idUsuarioUbm,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuarioUbm);
        log.info("REST: Enviando recordatorio de Declaración Jurada a UE ID: {} gestión {} por UBM ID: {}", idUe, gestion, idOperador);
        return ResponseEntity.ok(declaracionJuradaService.enviarRecordatorioDeclaracion(idUe, gestion, idOperador));
    }

    private Integer resolverIdUsuario(String authHeader, Integer idUsuarioParam) {
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuarioParam);
    }
}

