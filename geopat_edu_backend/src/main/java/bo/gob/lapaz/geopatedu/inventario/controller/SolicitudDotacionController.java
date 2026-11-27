package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionActaFirmadaArchivoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionAprobarRegistrarDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionValidarActaDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;
import bo.gob.lapaz.geopatedu.inventario.service.SolicitudDotacionService;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/inventario/dotaciones")
@Tag(name = "Inventario - Solicitudes de Dotación", description = "Flujo de solicitudes y provisión de dotación de mobiliario escolar (HU-14)")
@RequiredArgsConstructor
public class SolicitudDotacionController {

    private final SolicitudDotacionService solicitudDotacionService;

    @PostMapping
    @Operation(summary = "Crear solicitud de dotación de mobiliario", description = "Registra una nueva petición de dotación de mobiliario escolar emitida por el director (HU-14)")
    public ResponseEntity<SolicitudDotacionDTO> crearSolicitudDotacion(@RequestBody SolicitudDotacionCreateDTO dto) {
        Integer fallbackOp = dto.getUsuarioDirector() != null ? dto.getUsuarioDirector() : dto.getUsuarioSolicitante();
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, fallbackOp);
        if (idOperador != null) {
            dto.setUsuarioDirector(idOperador);
            dto.setUsuarioSolicitante(idOperador);
        }
        log.info("REST: Solicitud para registrar petición de dotación para UE ID: {}", dto.getIdUe());
        SolicitudDotacionDTO creada = solicitudDotacionService.crearSolicitudDotacion(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @PatchMapping("/{idSolicitudDotacion}/derivar-ubm")
    @Operation(summary = "Derivar solicitud a UBM", description = "La Dirección de Educación evalúa la pertinencia y deriva la solicitud a la Unidad de Bienes Municipales")
    public ResponseEntity<SolicitudDotacionDTO> derivarAUbm(
            @Parameter(description = "ID de la solicitud de dotación", example = "1")
            @PathVariable Integer idSolicitudDotacion,
            @Parameter(description = "ID del funcionario de la Dirección de Educación que deriva el trámite", example = "3")
            @RequestParam Integer usuarioDirEducacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioDirEducacion);
        log.info("REST: Solicitud para derivar dotación ID: {} a UBM", idSolicitudDotacion);
        SolicitudDotacionDTO derivada = solicitudDotacionService.derivarAUbm(idSolicitudDotacion, idOperador);
        return ResponseEntity.ok(derivada);
    }

    @PatchMapping("/{idSolicitudDotacion}/dictaminar")
    @Operation(summary = "Dictaminar solicitud por UBM", description = "UBM aprueba o rechaza la solicitud de dotación y notifica automáticamente al director solicitante")
    public ResponseEntity<SolicitudDotacionDTO> dictaminarPorUbm(
            @Parameter(description = "ID de la solicitud de dotación", example = "1")
            @PathVariable Integer idSolicitudDotacion,
            @Parameter(description = "ID del funcionario UBM", example = "5")
            @RequestParam Integer usuarioUbm,
            @Parameter(description = "Indica si se aprueba (true) o rechaza (false)", example = "true")
            @RequestParam boolean aprobado) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioUbm);
        log.info("REST: Solicitud para dictaminar dotación ID: {} (aprobado: {})", idSolicitudDotacion, aprobado);
        SolicitudDotacionDTO dictaminada = solicitudDotacionService.dictaminarPorUbm(idSolicitudDotacion, idOperador, aprobado);
        return ResponseEntity.ok(dictaminada);
    }

    @PatchMapping("/{idSolicitudDotacion}/rechazar")
    @Operation(summary = "Rechazar solicitud de dotación con motivo obligatorio", description = "Permite a la UBM rechazar la solicitud registrando formalmente el justificativo técnico en PostgreSQL")
    public ResponseEntity<SolicitudDotacionDTO> rechazarSolicitudDotacion(
            @PathVariable Integer idSolicitudDotacion,
            @RequestBody DotacionRechazoDTO dto) {
        Integer fallbackOp = dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : dto.getUsuarioOperador();
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, fallbackOp);
        if (idOperador != null) {
            dto.setUsuarioUbm(idOperador);
            dto.setUsuarioOperador(idOperador);
        }
        log.info("REST: Solicitud para rechazar dotación ID: {}", idSolicitudDotacion);
        SolicitudDotacionDTO rechazada = solicitudDotacionService.rechazarSolicitudDotacion(idSolicitudDotacion, dto);
        return ResponseEntity.ok(rechazada);
    }

    @PostMapping("/{idSolicitudDotacion}/aprobar-y-registrar")
    @Operation(summary = "Aprobar dotación y registrar activos", description = "UBM aprueba la dotación, genera los códigos de 15 dígitos en activos_fijos y emite el Acta de Asignación")
    public ResponseEntity<SolicitudDotacionDTO> aprobarYRegistrarDotacion(
            @PathVariable Integer idSolicitudDotacion,
            @RequestBody DotacionAprobarRegistrarDTO dto) {
        dto.setUsuarioUbm(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioUbm()));
        log.info("REST: Solicitud para aprobar dotación ID: {} y registrar activos dotados", idSolicitudDotacion);
        SolicitudDotacionDTO aprobada = solicitudDotacionService.aprobarYRegistrarDotacion(idSolicitudDotacion, dto);
        return ResponseEntity.ok(aprobada);
    }

    @PatchMapping("/{idSolicitudDotacion}/confirmar-recepcion-director")
    @Operation(summary = "Confirmar recepción física y subir acta firmada", description = "El Director escolar sube la copia firmada del acta y confirma los bienes recibidos en su colegio")
    public ResponseEntity<SolicitudDotacionDTO> confirmarRecepcionDirector(
            @PathVariable Integer idSolicitudDotacion,
            @RequestBody DotacionConfirmarRecepcionDTO dto) {
        dto.setUsuarioDirector(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioDirector()));
        log.info("REST: Director confirmando recepción de dotación ID: {}", idSolicitudDotacion);
        SolicitudDotacionDTO confirmada = solicitudDotacionService.confirmarRecepcionDirector(idSolicitudDotacion, dto);
        return ResponseEntity.ok(confirmada);
    }

    @PatchMapping("/{idSolicitudDotacion}/validar-acta-ubm")
    @Operation(summary = "Validar acta firmada por UBM (Aprobar, Observar o Rechazar)", description = "La UBM dictamina la aprobación final, observación para corrección o rechazo definitivo del acta firmada")
    public ResponseEntity<SolicitudDotacionDTO> validarActaUbm(
            @PathVariable Integer idSolicitudDotacion,
            @RequestBody DotacionValidarActaDTO dto) {
        if (dto != null) {
            dto.setUsuarioUbm(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioUbm()));
        }
        log.info("REST: UBM validando acta de dotación ID: {} con decisión: {}", idSolicitudDotacion, dto != null ? dto.getDecision() : null);
        SolicitudDotacionDTO validada = solicitudDotacionService.validarActaUbm(idSolicitudDotacion, dto);
        return ResponseEntity.ok(validada);
    }

    @GetMapping("/{idSolicitudDotacion}/acta-firmada")
    @Operation(summary = "Ver o descargar el acta firmada subida por el Director", description = "Retorna el archivo binario (PDF o imagen) del acta escaneada por la Dirección")
    public ResponseEntity<byte[]> descargarActaFirmada(@PathVariable Integer idSolicitudDotacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Descargando acta firmada para dotación ID: {}", idSolicitudDotacion);
        DotacionActaFirmadaArchivoDTO archivo = idOperador != null
                ? solicitudDotacionService.obtenerActaFirmada(idSolicitudDotacion, idOperador)
                : solicitudDotacionService.obtenerActaFirmada(idSolicitudDotacion);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(archivo.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + archivo.getNombreArchivo() + "\"")
                .body(archivo.getContenido());
    }

    @GetMapping("/{idSolicitudDotacion}/acta-pdf")
    @Operation(summary = "Descargar Acta de Asignación de Dotación en PDF", description = "Genera el documento oficial en formato Carta con los códigos de 15 dígitos y bloques de firma")
    public ResponseEntity<byte[]> descargarActaDotacionPdf(@PathVariable Integer idSolicitudDotacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Descargando PDF del Acta de Dotación ID: {}", idSolicitudDotacion);
        byte[] pdfBytes = idOperador != null
                ? solicitudDotacionService.generarPdfActaDotacion(idSolicitudDotacion, idOperador)
                : solicitudDotacionService.generarPdfActaDotacion(idSolicitudDotacion);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_dotacion_" + idSolicitudDotacion + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping
    @Operation(summary = "Listar todas las solicitudes de dotación con filtros opcionales", description = "Retorna el historial completo de solicitudes filtrado por solicitante, origen, estado, UE, SIE y rango de fechas")
    public ResponseEntity<List<SolicitudDotacionDTO>> listarTodas(
            @RequestParam(required = false) Integer usuarioSolicitante,
            @RequestParam(required = false) Integer tipoOrigen,
            @RequestParam(required = false) Integer estado,
            @RequestParam(required = false) Integer idUe,
            @RequestParam(required = false) Integer idSie,
            @RequestParam(required = false) String desde,
            @RequestParam(required = false) String hasta
    ) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud para listar dotaciones con filtros: solicitante={}, origen={}, estado={}, idUe={}, idSie={}, desde={}, hasta={}",
                usuarioSolicitante, tipoOrigen, estado, idUe, idSie, desde, hasta);
        LocalDateTime fDesde = parsearFechaFlexible(desde, false);
        LocalDateTime fHasta = parsearFechaFlexible(hasta, true);
        List<SolicitudDotacionDTO> resultado = idOperador != null
                ? solicitudDotacionService.listarConFiltros(usuarioSolicitante, tipoOrigen, estado, idUe, idSie, fDesde, fHasta, idOperador)
                : solicitudDotacionService.listarConFiltros(usuarioSolicitante, tipoOrigen, estado, idUe, idSie, fDesde, fHasta);
        return ResponseEntity.ok(resultado);
    }

    private LocalDateTime parsearFechaFlexible(String fechaStr, boolean esFinalDelDia) {
        if (fechaStr == null || fechaStr.isBlank()) return null;
        try {
            if (fechaStr.length() == 10) {
                LocalDate date = LocalDate.parse(fechaStr);
                return esFinalDelDia ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
            }
            return LocalDateTime.parse(fechaStr);
        } catch (Exception e) {
            log.warn("Formato de fecha no reconocido: {}", fechaStr);
            return null;
        }
    }

    @PostMapping("/oficio")
    @Operation(summary = "Crear dotación de oficio por DME", description = "Permite a la Dirección Municipal de Educación asignar mobiliario directamente sin pedido previo del Director, derivándolo de inmediato a UBM")
    public ResponseEntity<SolicitudDotacionDTO> crearDotacionOficio(@RequestBody SolicitudDotacionCreateDTO dto) {
        Integer fallbackOp = dto.getUsuarioSolicitante() != null ? dto.getUsuarioSolicitante() : dto.getUsuarioDirector();
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, fallbackOp);
        if (idOperador != null) {
            dto.setUsuarioSolicitante(idOperador);
        }
        log.info("REST: Solicitud de dotación de oficio por DME para UE ID: {}", dto.getIdUe());
        SolicitudDotacionDTO creada = solicitudDotacionService.crearDotacionOficio(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping("/unidad-educativa/{idUe}")
    @Operation(summary = "Listar solicitudes de dotación por unidad educativa", description = "Retorna las solicitudes de dotación efectuadas por un colegio específico")
    public ResponseEntity<List<SolicitudDotacionDTO>> listarPorUnidadEducativa(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud para listar dotaciones de UE ID: {}", idUe);
        return ResponseEntity.ok(idOperador != null
                ? solicitudDotacionService.listarPorUnidadEducativa(idUe, idOperador)
                : solicitudDotacionService.listarPorUnidadEducativa(idUe));
    }

    @GetMapping("/estado/{estadoFlujo}")
    @Operation(summary = "Listar solicitudes de dotación por estado de flujo", description = "Retorna solicitudes filtradas por su estado (1: Solicitado, 2: Derivado UBM, 3: Aprobado, 4: Rechazado)")
    public ResponseEntity<List<SolicitudDotacionDTO>> listarPorEstado(
            @Parameter(description = "Código del estado del flujo", example = "1")
            @PathVariable Integer estadoFlujo) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud para listar dotaciones por estado de flujo: {}", estadoFlujo);
        return ResponseEntity.ok(idOperador != null
                ? solicitudDotacionService.listarPorEstado(estadoFlujo, idOperador)
                : solicitudDotacionService.listarPorEstado(estadoFlujo));
    }
}

