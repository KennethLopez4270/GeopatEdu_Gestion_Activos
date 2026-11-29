package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DocumentoAdjuntoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VistoBuenoDirectorDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.DocumentoAdjuntoService;
import bo.gob.lapaz.geopatedu.trazabilidad.service.MovimientoTrazabilidadService;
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
@RequestMapping("/api/trazabilidad")
@Tag(name = "Trazabilidad - Daños, Visto Bueno y Bajas UBM", description = "Cadena directa: Reporte de daño en aula -> Visto Bueno del Director -> Dictamen final UBM con expediente PDF escaneado")
@RequiredArgsConstructor
public class BajaActivoController {

    private final MovimientoTrazabilidadService movimientoTrazabilidadService;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final JwtService jwtService;

    @Autowired(required = false)
    private DocumentoAdjuntoService documentoAdjuntoService;

    @GetMapping("/bajas")
    @Operation(summary = "Listar trámites de daño y bajas patrimoniales", description = "Retorna todos los expedientes de reporte de daño y baja con evidencia fotográfica y estado de flujo")
    public ResponseEntity<List<HistorialMovimientoDTO>> listarBajas(
            @Parameter(description = "ID opcional de Unidad Educativa para filtrar", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Consultando listado de trámites de bajas para UE ID: {}", idUe);
        return ResponseEntity.ok(movimientoTrazabilidadService.listarTramitesBajas(idUe));
    }

    @PostMapping(value = "/danos/reportar", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Paso 1: Registrar reporte de daño en aula con evidencia fotográfica (JSON)", description = "Permite a Conserje, Secretaría o Director reportar deterioro, actualizando estado físico y notificando al Director")
    public ResponseEntity<HistorialMovimientoDTO> reportarDano(
            @RequestBody ReporteDanoCreateDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setUsuarioReporto(resolverIdUsuario(dto.getUsuarioReporto(), authHeader));
        }
        log.info("REST: Solicitud JSON de reporte de daño para activo ID: {}", dto != null ? dto.getIdActivo() : null);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.reportarDanoActivo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @PostMapping(value = "/danos/reportar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Paso 1 (Multipart): Registrar reporte de daño en aula con foto y expediente PDF opcional", description = "Permite a Conserje, Secretaría o Director reportar deterioro adjuntando foto y opcionalmente el PDF escaneado (máx 15MB)")
    public ResponseEntity<HistorialMovimientoDTO> reportarDanoMultipart(
            @Parameter(description = "ID del activo fijo dañado", example = "1")
            @RequestParam("idActivo") Integer idActivo,
            @Parameter(description = "ID del usuario que reporta", example = "6")
            @RequestParam("usuarioReporto") Integer usuarioReporto,
            @Parameter(description = "Nuevo estado físico constatado (2=Regular, 3=Malo, 4=Irreparable)", example = "4")
            @RequestParam("nuevoEstadoFisico") Integer nuevoEstadoFisico,
            @Parameter(description = "Indica si el activo sigue operativo en aula", example = "false")
            @RequestParam("esOperativo") Boolean esOperativo,
            @Parameter(description = "Descripción detallada del daño", example = "Estructura metálica fracturada")
            @RequestParam("observacion") String observacion,
            @Parameter(description = "Evidencia fotográfica en DataURL o Base64", example = "data:image/jpeg;base64,...")
            @RequestParam(value = "evidenciaFoto", required = false) String evidenciaFoto,
            @Parameter(description = "Indica si el usuario que reporta es el custodio nominal del bien", example = "false")
            @RequestParam(value = "esDirectorCustodio", required = false) Boolean esDirectorCustodio,
            @Parameter(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17)", example = "1")
            @RequestParam(value = "tipoBaja", required = false) Integer tipoBaja,
            @Parameter(description = "Archivo PDF escaneado con antecedentes o informe técnico (máx 15MB)")
            @RequestPart(value = "archivoExpedientePdf", required = false) MultipartFile archivoExpedientePdf,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        log.info("REST: Solicitud multipart de reporte de daño para activo ID: {}", idActivo);
        Integer idOperador = resolverIdUsuario(usuarioReporto, authHeader);
        byte[] bytesPdf = null;
        String nombrePdf = null;
        if (archivoExpedientePdf != null) {
            if (archivoExpedientePdf.isEmpty() || archivoExpedientePdf.getSize() == 0) {
                throw new IllegalArgumentException("El archivo PDF del expediente está vacío (0 bytes)");
            }
            bytesPdf = archivoExpedientePdf.getBytes();
            nombrePdf = archivoExpedientePdf.getOriginalFilename();
        }

        ReporteDanoCreateDTO dto = ReporteDanoCreateDTO.builder()
                .idActivo(idActivo)
                .usuarioReporto(idOperador)
                .nuevoEstadoFisico(nuevoEstadoFisico)
                .esOperativo(esOperativo)
                .observacion(observacion)
                .evidenciaFoto(evidenciaFoto)
                .esDirectorCustodio(esDirectorCustodio)
                .tipoBaja(tipoBaja)
                .archivoExpedientePdf(bytesPdf)
                .nombreArchivoExpedientePdf(nombrePdf)
                .build();

        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.reportarDanoActivo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @PatchMapping(value = "/bajas/{idMovimiento}/visto-bueno-director", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Paso 2 (JSON): Dictamen o visto bueno del Director Escolar", description = "El Director determina reparación interna o solicita formalmente la baja directa a la UBM (sin pasar por DME)")
    public ResponseEntity<HistorialMovimientoDTO> vistoBuenoDirector(
            @Parameter(description = "ID del movimiento de daño/baja", example = "10")
            @PathVariable Integer idMovimiento,
            @RequestBody VistoBuenoDirectorDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setIdUsuarioDirector(resolverIdUsuario(dto.getIdUsuarioDirector(), authHeader));
        }
        log.info("REST: Procesando visto bueno directivo JSON para movimiento ID: {}", idMovimiento);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.procesarVistoBuenoDirector(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @PatchMapping(value = "/bajas/{idMovimiento}/visto-bueno-director", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Paso 2 (Multipart): Dictamen del Director con expediente PDF adjunto o de reemplazo", description = "Para SOLICITAR_BAJA_UBM es obligatorio adjuntar o contar con un expediente PDF escaneado")
    public ResponseEntity<HistorialMovimientoDTO> vistoBuenoDirectorMultipart(
            @Parameter(description = "ID del movimiento de daño/baja", example = "10")
            @PathVariable Integer idMovimiento,
            @Parameter(description = "ID del Director que evalúa", example = "4")
            @RequestParam("idUsuarioDirector") Integer idUsuarioDirector,
            @Parameter(description = "Acción: 'SOLICITAR_BAJA_UBM' o 'REPARAR_EN_COLEGIO'", example = "SOLICITAR_BAJA_UBM")
            @RequestParam("accion") String accion,
            @Parameter(description = "Observaciones o justificativo técnico directivo")
            @RequestParam(value = "observacionesDirectivas", required = false) String observacionesDirectivas,
            @Parameter(description = "Código del tipo o motivo de baja patrimonial (conceptos grupo_id = 17)", example = "1")
            @RequestParam(value = "tipoBaja", required = false) Integer tipoBaja,
            @Parameter(description = "Nuevo estado físico tras reparación (1=Bueno, 2=Regular, 3=Malo)", example = "2")
            @RequestParam(value = "nuevoEstadoFisico", required = false) Integer nuevoEstadoFisico,
            @Parameter(description = "Archivo PDF escaneado del expediente (máx 15MB, obligatorio si no fue subido antes)")
            @RequestPart(value = "archivoExpedientePdf", required = false) MultipartFile archivoExpedientePdf,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        log.info("REST: Visto bueno directivo multipart para movimiento ID: {}, acción: {}", idMovimiento, accion);
        Integer idOperador = resolverIdUsuario(idUsuarioDirector, authHeader);
        byte[] bytesPdf = null;
        String nombrePdf = null;
        if (archivoExpedientePdf != null) {
            if (archivoExpedientePdf.isEmpty() || archivoExpedientePdf.getSize() == 0) {
                throw new IllegalArgumentException("El archivo PDF del expediente está vacío (0 bytes)");
            }
            bytesPdf = archivoExpedientePdf.getBytes();
            nombrePdf = archivoExpedientePdf.getOriginalFilename();
        }

        VistoBuenoDirectorDTO dto = VistoBuenoDirectorDTO.builder()
                .idUsuarioDirector(idOperador)
                .accion(accion)
                .observacionesDirectivas(observacionesDirectivas)
                .tipoBaja(tipoBaja)
                .nuevoEstadoFisico(nuevoEstadoFisico)
                .archivoExpedientePdf(bytesPdf)
                .nombreArchivoExpedientePdf(nombrePdf)
                .build();

        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.procesarVistoBuenoDirector(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @PostMapping(value = "/bajas/{idMovimiento}/expediente-pdf", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir o reemplazar expediente PDF escaneado de respaldo", description = "Permite al Director o reportante adjuntar o actualizar el archivo PDF antes de enviar a UBM")
    public ResponseEntity<HistorialMovimientoDTO> subirOReemplazarExpedientePdf(
            @PathVariable Integer idMovimiento,
            @RequestParam Integer idUsuario,
            @RequestPart("archivo") MultipartFile archivo,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        log.info("REST: Subiendo o reemplazando expediente PDF para movimiento ID: {} por usuario ID: {}", idMovimiento, idOperador);
        if (archivo == null || archivo.isEmpty() || archivo.getSize() == 0) {
            throw new IllegalArgumentException("El archivo PDF del expediente está vacío (0 bytes)");
        }
        byte[] bytes = archivo.getBytes();
        String nombre = archivo.getOriginalFilename();
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.adjuntarOReemplazarExpedientePdf(idMovimiento, idOperador, bytes, nombre);
        return ResponseEntity.ok(resultado);
    }

    @GetMapping("/bajas/{idMovimiento}/expediente-pdf")
    @Operation(summary = "Descargar expediente PDF escaneado del trámite de baja", description = "Descarga autorizada solo para el reportante, el Director de la UE del activo y la UBM")
    public ResponseEntity<byte[]> descargarExpedientePdf(
            @PathVariable Integer idMovimiento,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Solicitud de descarga de expediente PDF para movimiento ID: {}", idMovimiento);
        Integer idTarget = resolverIdUsuario(idUsuario, authHeader);
        byte[] pdf = movimientoTrazabilidadService.descargarExpedientePdf(idMovimiento, idTarget);

        String nombreResuelto = movimientoTrazabilidadService.obtenerNombreExpedientePdf(idMovimiento);
        String filename = (nombreResuelto != null && !nombreResuelto.isBlank())
                ? nombreResuelto : "expediente_baja_" + idMovimiento + ".pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdf);
    }

    @PatchMapping(value = "/bajas/{idMovimiento}/resolver-ubm", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Paso 3 (JSON): Dictamen final de la Unidad de Bienes Muebles (UBM)", description = "El Administrador UBM admite la baja definitiva (marcaBaja=true), la observa para subsanación (estado 5, activo congelado en estado 3) o la rechaza definitivamente (estado 6, activo restaurado a estado legal 1)")
    public ResponseEntity<HistorialMovimientoDTO> resolverBajaUbm(
            @Parameter(description = "ID del movimiento de daño/baja", example = "10")
            @PathVariable Integer idMovimiento,
            @RequestBody ResolucionBajaUbmDTO dto,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        if (dto != null) {
            dto.setIdUsuarioUbm(resolverIdUsuario(dto.getIdUsuarioUbm(), authHeader));
        }
        log.info("REST: Dictaminando baja ID: {} por UBM, aprobado: {}, rechazoDefinitivo: {}, accion: {}",
                idMovimiento, dto != null && dto.isAprobado(), dto != null ? dto.getRechazoDefinitivo() : null, dto != null ? dto.getAccion() : null);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.resolverBajaUbm(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @PatchMapping(value = "/bajas/{idMovimiento}/resolver-ubm", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Paso 3 (Multipart): Dictamen final UBM con PDF opcional de Resolución Administrativa firmada")
    public ResponseEntity<HistorialMovimientoDTO> resolverBajaUbmMultipart(
            @PathVariable Integer idMovimiento,
            @RequestParam("idUsuarioUbm") Integer idUsuarioUbm,
            @RequestParam("accion") String accion,
            @RequestParam(value = "aprobado", required = false, defaultValue = "false") boolean aprobado,
            @RequestParam(value = "rechazoDefinitivo", required = false) Boolean rechazoDefinitivo,
            @RequestParam(value = "nroResolucion", required = false) String nroResolucion,
            @RequestParam(value = "dictamenUbm", required = false) String dictamenUbm,
            @RequestParam(value = "tipoBaja", required = false) Integer tipoBaja,
            @RequestPart(value = "archivoResolucionPdf", required = false) MultipartFile archivoResolucionPdf,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(idUsuarioUbm, authHeader);
        log.info("REST: Dictaminando baja multipart ID: {} por UBM, accion: {}", idMovimiento, accion);
        byte[] bytesPdf = null;
        if (archivoResolucionPdf != null) {
            if (archivoResolucionPdf.isEmpty() || archivoResolucionPdf.getSize() == 0) {
                throw new IllegalArgumentException("El archivo PDF de la Resolución Administrativa está vacío (0 bytes).");
            }
            bytesPdf = archivoResolucionPdf.getBytes();
        }
        ResolucionBajaUbmDTO dto = ResolucionBajaUbmDTO.builder()
                .idUsuarioUbm(idOperador)
                .aprobado(aprobado)
                .rechazoDefinitivo(rechazoDefinitivo)
                .accion(accion)
                .nroResolucion(nroResolucion)
                .dictamenUbm(dictamenUbm)
                .tipoBaja(tipoBaja)
                .archivoResolucionPdf(bytesPdf)
                .build();
        return ResponseEntity.ok(movimientoTrazabilidadService.resolverBajaUbm(idMovimiento, dto));
    }

    @GetMapping("/bajas/{idMovimiento}/acta-oficial-pdf")
    @Operation(summary = "Descargar Acta / Resolución Oficial de Baja en PDF (disponible desde pre-aprobación UBM)")
    public ResponseEntity<byte[]> descargarActaOficialBajaPdf(@PathVariable Integer idMovimiento) {
        log.info("REST: Generando Acta Oficial de Baja PDF para movimiento ID: {}", idMovimiento);
        byte[] pdf = movimientoTrazabilidadService.generarActaOficialBajaPdf(idMovimiento);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_oficial_baja_" + idMovimiento + ".pdf\"")
                .body(pdf);
    }

    @PostMapping(value = "/bajas/{idMovimiento}/acta-firmada-director", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Paso Adicional 1: Subir Acta Oficial de Baja firmada por el Director Titular")
    public ResponseEntity<HistorialMovimientoDTO> subirActaBajaDirector(
            @PathVariable Integer idMovimiento,
            @RequestParam(required = false) Integer idUsuario,
            @RequestPart(value = "archivo", required = false) MultipartFile archivo,
            @RequestPart(value = "archivoActaFirmada", required = false) MultipartFile archivoActaFirmada,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        MultipartFile file = archivo != null ? archivo : archivoActaFirmada;
        byte[] bytes = (file != null && !file.isEmpty()) ? file.getBytes() : null;
        return ResponseEntity.ok(movimientoTrazabilidadService.subirActaBajaDirector(idMovimiento, idOperador, bytes));
    }

    @PostMapping(value = "/bajas/{idMovimiento}/contrafirma-ubm", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Paso Adicional 2: Contrafirma obligatoria UBM con PDF final (ambas firmas) para ejecutar baja definitiva, u observar acta")
    public ResponseEntity<HistorialMovimientoDTO> finalizarBajaContrafirmaUbm(
            @PathVariable Integer idMovimiento,
            @RequestParam(required = false) Integer idUsuarioUbm,
            @RequestParam(defaultValue = "APROBAR") String accion,
            @RequestParam(required = false) String motivoObservacion,
            @RequestPart(value = "archivo", required = false) MultipartFile archivo,
            @RequestPart(value = "archivoActaSellada", required = false) MultipartFile archivoActaSellada,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(idUsuarioUbm, authHeader);
        MultipartFile file = archivo != null ? archivo : archivoActaSellada;
        byte[] bytes = (file != null && !file.isEmpty()) ? file.getBytes() : null;
        return ResponseEntity.ok(movimientoTrazabilidadService.finalizarBajaContrafirmaUbm(
                idMovimiento, idOperador, accion, motivoObservacion, bytes));
    }

    @GetMapping("/bajas/{idMovimiento}/acta-sellada")
    @Operation(summary = "Descargar Acta Oficial de Baja firmada por Director o sellada final con ambas firmas (RBAC)")
    public ResponseEntity<byte[]> descargarActaSelladaBaja(
            @PathVariable Integer idMovimiento,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        byte[] pdf = movimientoTrazabilidadService.descargarActaSelladaBaja(idMovimiento, idOperador);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_baja_sellada_" + idMovimiento + ".pdf\"")
                .body(pdf);
    }

    // =========================================================================
    // MÚLTIPLES DOCUMENTOS ADJUNTOS (1:N) PARA BAJAS / REPORTE DE DAÑOS
    // =========================================================================

    @GetMapping("/bajas/{idMovimiento}/adjuntos")
    @Operation(summary = "Listar múltiples documentos adjuntos de un trámite de baja (incluye respaldo legado si aplica)")
    public ResponseEntity<List<DocumentoAdjuntoDTO>> listarAdjuntosBaja(
            @PathVariable Integer idMovimiento,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        return ResponseEntity.ok(documentoAdjuntoService.listarAdjuntosBaja(idMovimiento, idOperador));
    }

    @PostMapping(value = "/bajas/{idMovimiento}/adjuntos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir uno o múltiples archivos adjuntos respaldatorios (PDF/JPEG/PNG/WebP, máx 15MB, hasta 10 por trámite)")
    public ResponseEntity<?> subirAdjuntoBaja(
            @PathVariable Integer idMovimiento,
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
                    .body(documentoAdjuntoService.subirAdjuntosBajaLote(idMovimiento, lote, idOperador));
        }
        if (archivo == null || archivo.isEmpty() || archivo.getSize() == 0) {
            throw new IllegalArgumentException("El archivo adjunto está vacío (0 bytes).");
        }
        DocumentoAdjuntoDTO creado = documentoAdjuntoService.subirAdjuntoBaja(
                idMovimiento, archivo.getBytes(), archivo.getOriginalFilename(), tipoDocumento, descripcion, idOperador);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/bajas/{idMovimiento}/adjuntos/{idAdjunto}/descargar")
    @Operation(summary = "Descargar o visualizar un archivo adjunto específico de un trámite de baja")
    public ResponseEntity<byte[]> descargarAdjuntoBaja(
            @PathVariable Integer idMovimiento,
            @PathVariable Long idAdjunto,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        DocumentoAdjuntoService.DescargaAdjuntoResult res =
                documentoAdjuntoService.descargarAdjuntoBaja(idMovimiento, idAdjunto, idOperador);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(res.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + res.nombreArchivo() + "\"")
                .body(res.bytes());
    }

    @DeleteMapping("/bajas/{idMovimiento}/adjuntos/{idAdjunto}")
    @Operation(summary = "Eliminar lógicamente un archivo adjunto de un trámite de baja abierto")
    public ResponseEntity<Void> eliminarAdjuntoBaja(
            @PathVariable Integer idMovimiento,
            @PathVariable Long idAdjunto,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        documentoAdjuntoService.eliminarAdjuntoBaja(idMovimiento, idAdjunto, idOperador);
        return ResponseEntity.noContent().build();
    }

    private Integer resolverIdUsuario(Integer idUsuario, String authHeader) {
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuario);
    }
}

