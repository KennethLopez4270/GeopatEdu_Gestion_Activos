package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionAulaRequestDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.InspeccionGpsCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReasignacionMasivaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.SolicitudBajaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TrasladoAmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TraspasoCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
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
@RequestMapping("/api/trazabilidad/movimientos")
@Tag(name = "Trazabilidad - Movimientos, Inspección GPS, Custodia y Bajas", description = "Control georreferenciado in situ, traspasos, reasignaciones masivas, congelamiento por bajas y línea de tiempo")
@RequiredArgsConstructor
public class MovimientoTrazabilidadController {

    private final MovimientoTrazabilidadService movimientoTrazabilidadService;
    private final GeneradorPdfService generadorPdfService;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final bo.gob.lapaz.geopatedu.seguridad.service.JwtService jwtService;

    @PostMapping("/inspeccion-gps")
    @Operation(summary = "Registrar inspección física in situ con Geofencing GPS", description = "Valida que el técnico se encuentre dentro de la geocerca perimetral escolar (HU-08) y actualiza el estado físico")
    public ResponseEntity<HistorialMovimientoDTO> registrarInspeccionInSitu(
            @RequestBody InspeccionGpsCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioInspector(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getUsuarioInspector()));
        }
        log.info("REST: Solicitud de inspección in situ para activo ID: {}", dto != null ? dto.getIdActivo() : null);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.registrarInspeccionInSitu(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @PostMapping("/inspecciones")
    @Operation(summary = "Registrar inspección física de aula in situ con geocerca GPS", description = "Valida Ray-Casting perimetral y actualiza estado de los activos")
    public ResponseEntity<HistorialMovimientoDTO> registrarInspeccionAula(
            @RequestBody InspeccionAulaRequestDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setIdUsuario(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getIdUsuario()));
        }
        log.info("REST: Solicitud de inspección de aula ID: {}", dto != null ? dto.getIdAmbiente() : null);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.registrarInspeccionAula(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @GetMapping("/inspecciones")
    @Operation(summary = "Listar inspecciones físicas georreferenciadas", description = "Retorna el historial de inspecciones GPS realizadas en ambientes escolares")
    public ResponseEntity<List<HistorialMovimientoDTO>> listarInspecciones(
            @Parameter(description = "ID opcional de Unidad Educativa para filtrar", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Consultando listado de inspecciones físicas para UE ID: {}", idUe);
        return ResponseEntity.ok(movimientoTrazabilidadService.listarInspecciones(idUe));
    }

    @PostMapping({"/traslado", "/traslado-ambiente"})
    @Operation(summary = "Solicitar o ejecutar traslado entre ambientes", description = "Valida incompatibilidad de niveles escolares y regla de congelamiento por baja (HU-10)")
    public ResponseEntity<HistorialMovimientoDTO> solicitarTrasladoAmbiente(
            @RequestBody TrasladoAmbienteCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioSolicitante(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getUsuarioSolicitante()));
        }
        log.info("REST: Solicitud de traslado de ambiente");
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.solicitarTrasladoAmbiente(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @GetMapping("/unidad-educativa/{idUe}")
    @Operation(summary = "Listar movimientos de traslado de una unidad educativa", description = "Retorna el historial de movimientos internos y solicitudes pendientes de un colegio")
    public ResponseEntity<List<HistorialMovimientoDTO>> listarMovimientosPorUnidadEducativa(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        log.info("REST: Consultando movimientos para UE ID: {}", idUe);
        return ResponseEntity.ok(movimientoTrazabilidadService.listarMovimientosPorUnidadEducativa(idUe));
    }

    @PostMapping("/traspaso-custodia")
    @Operation(summary = "Iniciar traspaso de custodia", description = "Pone los activos en estado 'Custodia Pendiente' y notifica al usuario receptor (HU-11)")
    public ResponseEntity<List<HistorialMovimientoDTO>> iniciarTraspasoCustodia(
            @RequestBody TraspasoCustodiaCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioEmisor(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getUsuarioEmisor()));
        }
        log.info("REST: Solicitud de traspaso de custodia para {} activos", dto != null && dto.getIdsActivos() != null ? dto.getIdsActivos().size() : 0);
        List<HistorialMovimientoDTO> resultado = movimientoTrazabilidadService.iniciarTraspasoCustodia(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @PostMapping("/reasignacion-masiva")
    @Operation(summary = "Ejecutar reasignación masiva de custodia UBM", description = "Reasigna institucionalmente todos los bienes de un director saliente a una nueva autoridad mediante resolución (HU-11)")
    public ResponseEntity<Integer> ejecutarReasignacionMasivaUbm(
            @RequestBody ReasignacionMasivaUbmDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioAutorizadorUbm(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getUsuarioAutorizadorUbm()));
        }
        log.info("REST: Solicitud de reasignación masiva para edificio ID: {}", dto != null ? dto.getIdSieInfraestructura() : null);
        int totalReasignados = movimientoTrazabilidadService.ejecutarReasignacionMasivaUbm(dto);
        return ResponseEntity.ok(totalReasignados);
    }

    @PostMapping("/solicitud-baja")
    @Operation(summary = "Solicitar baja definitiva de activo", description = "Congela el activo en estado 'Pendiente Baja' con fotografía técnica obligatoria y dispara alerta a UBM (HU-12)")
    public ResponseEntity<HistorialMovimientoDTO> solicitarBajaActivo(
            @RequestBody SolicitudBajaCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioEmisor(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getUsuarioEmisor()));
        }
        log.info("REST: Solicitud de baja para activo ID: {}", dto != null ? dto.getIdActivo() : null);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.solicitarBajaActivo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @PatchMapping("/{idMovimiento}/autorizar")
    @Operation(summary = "Procesar resolución o dictamen de movimiento", description = "Aprueba o rechaza traslados, traspasos o bajas definitivas aplicando los cambios en el padrón oficial (HU-10, HU-11, HU-12)")
    public ResponseEntity<HistorialMovimientoDTO> procesarAutorizacionMovimiento(
            @Parameter(description = "ID del movimiento a resolver", example = "10")
            @PathVariable Integer idMovimiento,
            @RequestBody ResolucionMovimientoDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioAutorizador(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, dto.getUsuarioAutorizador()));
        }
        log.info("REST: Solicitud de dictamen para movimiento ID: {}", idMovimiento);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.procesarAutorizacionMovimiento(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @GetMapping("/activo/{idActivo}/historial")
    @Operation(summary = "Obtener línea de tiempo cronológica del activo", description = "Retorna el historial completo de eventos, traslados, custodias e inspecciones de un activo (HU-09)")
    public ResponseEntity<List<HistorialMovimientoDTO>> obtenerLineaTiempoActivo(
            @Parameter(description = "ID del activo fijo", example = "1")
            @PathVariable Integer idActivo) {
        log.info("REST: Solicitud de línea de tiempo para activo ID: {}", idActivo);
        return ResponseEntity.ok(movimientoTrazabilidadService.obtenerLineaTiempoActivo(idActivo));
    }

    @GetMapping("/{idMovimiento}/documento-sellado")
    @Operation(summary = "Descargar documento de respaldo sellado del movimiento", description = "Retorna el archivo binario PDF del documento administrativo sellado de respaldo")
    public ResponseEntity<byte[]> obtenerDocumentoSelladoMovimiento(
            @Parameter(description = "ID del movimiento", example = "10")
            @PathVariable Integer idMovimiento) {
        log.info("REST: Solicitud de descarga de documento sellado para movimiento ID: {}", idMovimiento);
        byte[] pdf = movimientoTrazabilidadService.obtenerDocumentoSelladoMovimiento(idMovimiento);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"movimiento-" + idMovimiento + "-sellado.pdf\"")
                .body(pdf);
    }

    @GetMapping("/{idMovimiento}/expediente-pdf")
    @Operation(summary = "Descargar expediente PDF escaneado del movimiento de baja o siniestro", description = "Descarga autorizada solo para el reportante, el Director de la UE del activo y la UBM")
    public ResponseEntity<byte[]> descargarExpedientePdf(
            @Parameter(description = "ID del movimiento", example = "10")
            @PathVariable Integer idMovimiento,
            @Parameter(description = "ID del usuario solicitante (opcional si se envía Bearer token)")
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Solicitud de descarga de expediente PDF para movimiento ID: {}", idMovimiento);
        Integer idTarget = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuario);

        byte[] pdf = movimientoTrazabilidadService.descargarExpedientePdf(idMovimiento, idTarget);
        String nombreResuelto = movimientoTrazabilidadService.obtenerNombreExpedientePdf(idMovimiento);
        String filename = (nombreResuelto != null && !nombreResuelto.isBlank())
                ? nombreResuelto : "expediente_baja_" + idMovimiento + ".pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdf);
    }

    @GetMapping("/{idMovimiento}/acta-pdf-borrador")
    @Operation(summary = "Generar y descargar acta borrador en PDF tamaño Carta", description = "Genera el documento imprimible oficial de respaldo de un movimiento en tamaño Carta previo a su firma")
    public ResponseEntity<byte[]> generarActaPdfBorrador(
            @Parameter(description = "ID del movimiento", example = "10")
            @PathVariable Integer idMovimiento) {
        log.info("REST: Solicitud de generación de acta PDF borrador para movimiento ID: {}", idMovimiento);
        HistorialMovimiento movimiento = historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento no encontrado con ID: " + idMovimiento));
        byte[] pdf = generadorPdfService.generarPdfActaMovimiento(movimiento);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_movimiento_" + idMovimiento + ".pdf\"")
                .body(pdf);
    }

    @PostMapping(value = "/{idMovimiento}/autorizar-con-archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Procesar autorización de movimiento con archivo sellado adjunto", description = "Registra la resolución y almacena el documento administrativo PDF sellado firmado")
    public ResponseEntity<HistorialMovimientoDTO> autorizarConArchivo(
            @Parameter(description = "ID del movimiento a autorizar", example = "10")
            @PathVariable Integer idMovimiento,
            @Parameter(description = "ID del usuario autorizador", example = "1")
            @RequestParam Integer usuarioAutorizador,
            @Parameter(description = "Indica si el movimiento es aprobado o rechazado", example = "true")
            @RequestParam boolean aprobado,
            @Parameter(description = "Nuevo estado opcional del movimiento", example = "4")
            @RequestParam(required = false) Integer nuevoEstadoMovimiento,
            @Parameter(description = "Número o código de resolución de respaldo", example = "RES-UBM-2026-042")
            @RequestParam(required = false) String nroResolucionRespaldo,
            @Parameter(description = "Observaciones adicionales de la autoridad")
            @RequestParam(required = false) String observaciones,
            @Parameter(description = "Archivo PDF escaneado con sellos y firmas físicas")
            @RequestPart("archivoSellado") MultipartFile archivoSellado,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        log.info("REST: Solicitud de autorización con archivo sellado para movimiento ID: {}", idMovimiento);
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, usuarioAutorizador);
        byte[] bytesSellado = (archivoSellado != null && !archivoSellado.isEmpty()) ? archivoSellado.getBytes() : null;

        ResolucionMovimientoDTO dto = ResolucionMovimientoDTO.builder()
                .usuarioAutorizador(idOperador)
                .aprobado(aprobado)
                .nuevoEstadoMovimiento(nuevoEstadoMovimiento)
                .nroResolucionRespaldo(nroResolucionRespaldo)
                .observaciones(observaciones)
                .documentoRespaldoSellado(bytesSellado)
                .build();

        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.procesarAutorizacionMovimiento(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @GetMapping("/verificar-uuid/{uuid}")
    @Operation(summary = "Verificar autenticidad criptográfica de cualquier documento oficial por UUID", description = "Valida en tiempo real actas de movimiento, relevo, inspecciones y declaraciones juradas")
    public ResponseEntity<bo.gob.lapaz.geopatedu.trazabilidad.dto.VerificacionUuidDTO> verificarUuid(
            @Parameter(description = "Código UUID a verificar", example = "550e8400-e29b-41d4-a716-446655440001")
            @PathVariable String uuid) {
        log.info("REST: Verificación criptográfica para UUID: {}", uuid);
        return ResponseEntity.ok(movimientoTrazabilidadService.verificarUuidCriptografico(uuid));
    }

    @GetMapping("/uuids-recientes")
    @Operation(summary = "Listar UUIDs recientes emitidos para pruebas rápidas en verificador", description = "Retorna los últimos UUIDs oficiales registrados en la base de datos")
    public ResponseEntity<List<bo.gob.lapaz.geopatedu.trazabilidad.dto.UuidRecienteDTO>> listarUuidsRecientes() {
        log.info("REST: Listando UUIDs recientes para pruebas rápidas");
        return ResponseEntity.ok(movimientoTrazabilidadService.listarUuidsRecientes());
    }
}

