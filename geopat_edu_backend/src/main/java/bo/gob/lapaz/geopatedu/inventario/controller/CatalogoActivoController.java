package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.ActivoFijoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienUpdateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CustodioReporteDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DeficitMobiliarioDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DenunciaPublicaCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.jsonwebtoken.Claims;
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

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/inventario/activos")
@Tag(name = "Inventario - Catálogo y Padrón de Activos Fijos", description = "Gestión del catálogo de bienes, registro de activos patrimoniales, semáforo de déficit y portal de transparencia ciudadana")
@RequiredArgsConstructor
public class CatalogoActivoController {

    private final CatalogoActivoService catalogoActivoService;

    @Autowired(required = false)
    private JwtService jwtService;

    private Integer resolverIdSolicitante(String authHeader, Integer idUsuarioSolicitanteParam) {
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuarioSolicitanteParam);
    }

    @PostMapping("/catalogo")
    @Operation(summary = "Registrar nuevo ítem en el Catálogo de Bienes", description = "Crea un ítem normalizado en el catálogo institucional para clasificación de activos")
    public ResponseEntity<CatalogoBienDTO> registrarItemCatalogo(@RequestBody CatalogoBienCreateDTO dto) {
        dto.setUsuarioCreacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, dto.getUsuarioCreacion()));
        log.info("REST: Solicitud para registrar ítem en catálogo: {}", dto.getNombreBien());
        CatalogoBienDTO creado = catalogoActivoService.registrarItemCatalogo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/catalogo")
    @Operation(summary = "Listar catálogo de bienes", description = "Retorna el catálogo oficial de bienes (activos o incluyendo inactivos)")
    public ResponseEntity<List<CatalogoBienDTO>> listarCatalogoActivo(
            @RequestParam(defaultValue = "false") boolean incluirInactivos) {
        log.info("REST: Solicitud para listar catálogo de bienes (incluirInactivos={})", incluirInactivos);
        List<CatalogoBienDTO> lista = incluirInactivos
                ? catalogoActivoService.listarCatalogo(true)
                : catalogoActivoService.listarCatalogoActivo();
        return ResponseEntity.ok(lista);
    }

    @org.springframework.web.bind.annotation.PutMapping("/catalogo/{id}")
    @Operation(summary = "Actualizar ítem del Catálogo de Bienes", description = "Modifica datos de un bien del catálogo validando unicidad del código clasificador")
    public ResponseEntity<CatalogoBienDTO> actualizarItemCatalogo(
            @PathVariable Integer id,
            @RequestBody CatalogoBienUpdateDTO dto) {
        dto.setUsuarioModificacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, dto.getUsuarioModificacion()));
        log.info("REST: Solicitud para actualizar ítem de catálogo ID: {}", id);
        return ResponseEntity.ok(catalogoActivoService.actualizarItemCatalogo(id, dto));
    }

    @PatchMapping("/catalogo/{id}/baja")
    @Operation(summary = "Dar de baja lógica un ítem del Catálogo de Bienes", description = "Marca el ítem de catálogo con marca_baja = true")
    public ResponseEntity<CatalogoBienDTO> darBajaItemCatalogo(
            @PathVariable Integer id,
            @RequestParam(required = false) Integer usuarioModificacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, usuarioModificacion);
        log.info("REST: Solicitud para dar de baja ítem de catálogo ID: {}", id);
        return ResponseEntity.ok(catalogoActivoService.darBajaItemCatalogo(id, idOperador));
    }

    @PatchMapping("/catalogo/{id}/reactivar")
    @Operation(summary = "Reactivar un ítem del Catálogo de Bienes", description = "Restaura un ítem de catálogo con marca_baja = false")
    public ResponseEntity<CatalogoBienDTO> reactivarItemCatalogo(
            @PathVariable Integer id,
            @RequestParam(required = false) Integer usuarioModificacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, usuarioModificacion);
        log.info("REST: Solicitud para reactivar ítem de catálogo ID: {}", id);
        return ResponseEntity.ok(catalogoActivoService.reactivarItemCatalogo(id, idOperador));
    }

    @GetMapping
    @Operation(summary = "Listar todos los activos fijos activos", description = "Retorna todos los activos patrimoniales no dados de baja para la vista global de UBM y DME")
    public ResponseEntity<List<ActivoFijoDTO>> listarTodosActivos() {
        log.info("REST: Solicitud para listar todos los activos fijos");
        return ResponseEntity.ok(catalogoActivoService.listarTodosActivos());
    }

    @PostMapping
    @Operation(summary = "Registrar activo fijo individual", description = "Registra un activo fijo con su código patrimonial, ambiente y custodio legal")
    public ResponseEntity<ActivoFijoDTO> registrarActivoIndividual(@RequestBody ActivoFijoCreateDTO dto) {
        dto.setUsuarioCreacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, dto.getUsuarioCreacion()));
        log.info("REST: Solicitud para registrar activo fijo con código patrimonial: {}", dto.getCodigoPatrimonial());
        ActivoFijoDTO creado = catalogoActivoService.registrarActivoIndividual(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/ambiente/{idAmbiente}")
    @Operation(summary = "Listar activos fijos por ambiente", description = "Retorna los activos fijos ubicados físicamente en un aula o espacio pedagógico (HU-07)")
    public ResponseEntity<List<ActivoFijoDTO>> listarPorAmbiente(
            @Parameter(description = "ID del ambiente escolar", example = "1")
            @PathVariable Integer idAmbiente) {
        log.info("REST: Solicitud para listar activos de ambiente ID: {}", idAmbiente);
        return ResponseEntity.ok(catalogoActivoService.listarPorAmbiente(idAmbiente));
    }

    @GetMapping("/edificio/{idSieInfraestructura}")
    @Operation(summary = "Listar activos fijos por infraestructura física", description = "Retorna todos los activos asignados a cualquiera de las aulas del edificio escolar (HU-07)")
    public ResponseEntity<List<ActivoFijoDTO>> listarPorInfraestructura(
            @Parameter(description = "ID de la infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud para listar activos de edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(catalogoActivoService.listarPorInfraestructura(idSieInfraestructura));
    }

    @GetMapping("/unidad-educativa/{idUe}")
    @Operation(summary = "Listar activos discriminados por Unidad Educativa", description = "Filtra los activos correspondientes a una U.E. en predios compartidos distinguiendo ambientes exclusivos y compartidos")
    public ResponseEntity<List<ActivoFijoDTO>> listarPorUnidadEducativa(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        log.info("REST: Solicitud para listar activos discriminados de Unidad Educativa ID: {}", idUe);
        return ResponseEntity.ok(catalogoActivoService.listarPorUnidadEducativa(idUe));
    }

    @GetMapping("/director/{idDirector}")
    @Operation(summary = "Listar activos bajo jurisdicción de un Director", description = "Retorna los bienes de su U.E. titular/entrante y los bienes en custodia previa de su U.E. saliente")
    public ResponseEntity<List<ActivoFijoDTO>> listarPorDirector(
            @Parameter(description = "ID del usuario Director", example = "4")
            @PathVariable Integer idDirector) {
        log.info("REST: Solicitud para listar activos de Director ID: {}", idDirector);
        return ResponseEntity.ok(catalogoActivoService.listarActivosParaDirector(idDirector));
    }

    @PatchMapping("/{idActivo}/estado-fisico")
    @Operation(summary = "Actualizar estado físico del activo", description = "Modifica únicamente el estado físico del activo en toma de inventario sin alterar custodio ni estado legal (HU-07)")
    public ResponseEntity<ActivoFijoDTO> actualizarEstadoFisico(
            @Parameter(description = "ID del activo fijo", example = "1")
            @PathVariable Integer idActivo,
            @Parameter(description = "Código del nuevo estado físico según catálogo (Bueno, Regular, Malo, Irreparable)", example = "2")
            @RequestParam Integer estadoFisico,
            @Parameter(description = "ID del usuario que realiza la modificación", example = "1")
            @RequestParam Integer usuarioModificacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, usuarioModificacion);
        log.info("REST: Solicitud para actualizar estado físico de activo ID: {} a {}", idActivo, estadoFisico);
        ActivoFijoDTO actualizado = catalogoActivoService.actualizarEstadoFisico(idActivo, estadoFisico, idOperador);
        return ResponseEntity.ok(actualizado);
    }

    @PatchMapping("/{idActivo}/operatividad")
    @Operation(summary = "Actualizar operatividad de un activo fijo", description = "Permite habilitar o deshabilitar la operatividad de un bien patrimonial para el cálculo de déficit y uso escolar")
    public ResponseEntity<ActivoFijoDTO> cambiarOperatividad(
            @Parameter(description = "ID del activo fijo", example = "1")
            @PathVariable Integer idActivo,
            @Parameter(description = "Indica si el activo está operativo o inoperativo", example = "true")
            @RequestParam Boolean esOperativo,
            @Parameter(description = "ID del usuario que realiza la modificación", example = "1")
            @RequestParam Integer usuarioModificacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, usuarioModificacion);
        log.info("REST: Solicitud para cambiar operatividad de activo ID: {} a {} por usuario {}", idActivo, esOperativo, idOperador);
        ActivoFijoDTO actualizado = catalogoActivoService.cambiarOperatividad(idActivo, esOperativo, idOperador);
        return ResponseEntity.ok(actualizado);
    }

    @PatchMapping("/{idActivo}/estado")
    @Operation(summary = "Actualizar estado físico y condición del activo con evidencia fotográfica", description = "Actualiza estado físico, operatividad, fotografía y genera trazabilidad y notificación al director si es reportado por secretaría")
    public ResponseEntity<ActivoFijoDTO> actualizarEstadoActivo(
            @Parameter(description = "ID del activo fijo", example = "1")
            @PathVariable Integer idActivo,
            @RequestBody bo.gob.lapaz.geopatedu.inventario.dto.ActualizarEstadoActivoDTO dto) {
        dto.setIdUsuario(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, dto.getIdUsuario()));
        log.info("REST: Solicitud para actualizar estado físico de activo ID: {}", idActivo);
        ActivoFijoDTO actualizado = catalogoActivoService.actualizarEstadoActivo(idActivo, dto);
        return ResponseEntity.ok(actualizado);
    }

    @org.springframework.web.bind.annotation.PutMapping("/{idActivo}/gestion-aula")
    @Operation(summary = "Gestionar activo en aula por director o secretaría", description = "Permite cambiar estado físico, operatividad y ambiente escolar registrando el evento en trazabilidad")
    public ResponseEntity<ActivoFijoDTO> gestionarActivoEnAula(
            @Parameter(description = "ID del activo fijo", example = "1")
            @PathVariable Integer idActivo,
            @RequestBody bo.gob.lapaz.geopatedu.inventario.dto.GestionAulaDTO dto) {
        dto.setIdUsuario(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, null, dto.getIdUsuario()));
        log.info("REST: Solicitud para gestionar activo en aula ID: {}", idActivo);
        ActivoFijoDTO actualizado = catalogoActivoService.gestionarActivoEnAula(idActivo, dto);
        return ResponseEntity.ok(actualizado);
    }

    @GetMapping("/edificio/{idSieInfraestructura}/deficit")
    @Operation(summary = "Calcular semáforo de déficit de mobiliario escolar", description = "Calcula la diferencia neta entre la matrícula máxima por turno y el mobiliario operativo en la infraestructura (HU-14)")
    public ResponseEntity<DeficitMobiliarioDTO> calcularDeficitPorInfraestructura(
            @Parameter(description = "ID de la infraestructura física", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud de semáforo de déficit para edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(catalogoActivoService.calcularDeficitPorInfraestructura(idSieInfraestructura));
    }

    @GetMapping("/edificios/deficit")
    @Operation(summary = "Calcular semáforo de déficit para todas las infraestructuras", description = "Retorna el diagnóstico global consolidado de todas las infraestructuras escolares para DME y UBM")
    public ResponseEntity<List<DeficitMobiliarioDTO>> listarDeficitTodosEdificios() {
        log.info("REST: Solicitud de balance de déficit para todos los edificios escolares");
        return ResponseEntity.ok(catalogoActivoService.listarDeficitTodosEdificios());
    }

    @GetMapping("/edificio/{idSieInfraestructura}/resumen-sig")
    @Operation(summary = "Resumen patrimonial SIG por predio y U.E.", description = "Retorna conteo real de activos vigentes, desglose por categorías MEFP 2026, detalle por tipo de bien y semáforo de operatividad")
    public ResponseEntity<bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO> obtenerResumenInventarioSigPredio(
            @Parameter(description = "ID de la infraestructura física", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud de resumen patrimonial SIG para edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(catalogoActivoService.obtenerResumenInventarioSigPredio(idSieInfraestructura));
    }

    @GetMapping("/edificios/resumen-sig")
    @Operation(summary = "Resumen patrimonial SIG consolidado de todos los predios", description = "Retorna el conteo real de activos y semáforo de operatividad por predio y por U.E. para el Visor Geográfico SIG")
    public ResponseEntity<List<bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO>> listarResumenInventarioSigTodosPredios() {
        log.info("REST: Solicitud de resumen patrimonial SIG para todos los edificios escolares");
        return ResponseEntity.ok(catalogoActivoService.listarResumenInventarioSigTodosPredios());
    }

    @GetMapping("/publico/{codigoPatrimonial}")
    @Operation(summary = "Consulta pública de transparencia ciudadana", description = "Permite a cualquier ciudadano o padre de familia consultar los datos de un activo mediante su código o QR patrimonial (HU-15)")
    public ResponseEntity<ActivoFijoDTO> consultarPublicoPorCodigo(
            @Parameter(description = "Código patrimonial del activo", example = "PAT-2026-00001")
            @PathVariable String codigoPatrimonial) {
        log.info("REST: Solicitud de consulta pública para código patrimonial: {}", codigoPatrimonial);
        return ResponseEntity.ok(catalogoActivoService.consultarPublicoPorCodigo(codigoPatrimonial));
    }

    @PostMapping("/publico/denuncia")
    @Operation(summary = "Reportar anomalía o denuncia ciudadana", description = "Dispara una alerta prioritaria a UBM ante el avistamiento de bienes públicos fuera de recintos autorizados (HU-15)")
    public ResponseEntity<Void> reportarAnomaliaPublica(@RequestBody DenunciaPublicaCreateDTO dto) {
        log.info("REST: Solicitud de denuncia ciudadana para activo: {}", dto.getCodigoPatrimonial());
        catalogoActivoService.reportarAnomaliaPublica(dto);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/custodios-reporte")
    @Operation(summary = "Listar funcionarios custodios elegibles para Reporte PDF", description = "Retorna directores activos (Rol 4) y custodios vigentes para UBM (Rol 1) y DME (Rol 3)")
    public ResponseEntity<List<CustodioReporteDTO>> listarCustodiosReporte(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) Integer idUsuarioSolicitante) {
        Integer idSol = resolverIdSolicitante(authHeader, idUsuarioSolicitante);
        log.info("REST: Listando custodios para reporte oficial (solicitante ID: {})", idSol);
        return ResponseEntity.ok(catalogoActivoService.listarCustodiosParaReporte(idSol));
    }

    @GetMapping("/reporte-funcionario/{idUsuario}/pdf")
    @Operation(summary = "Descargar Reporte Oficial: Asignaciones por Funcionario (Detallado)", description = "Genera el reporte PDF consolidado de bienes vigentes bajo custodia de un funcionario, agrupado por formulario/acta y fecha")
    public ResponseEntity<byte[]> descargarReporteAsignacionesFuncionarioPdf(
            @PathVariable Integer idUsuario,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) Integer idUsuarioSolicitante) {
        Integer idSol = resolverIdSolicitante(authHeader, idUsuarioSolicitante);
        log.info("REST: Generando Reporte de Asignaciones por Funcionario PDF para custodio ID: {} (solicitante ID: {})", idUsuario, idSol);
        byte[] pdfBytes = catalogoActivoService.generarPdfReporteAsignacionesFuncionario(idUsuario, idSol);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte_asignaciones_funcionario_" + idUsuario + ".pdf\"")
                .body(pdfBytes);
    }

    @PostMapping("/etiquetas-a4-pdf")
    @Operation(summary = "Imprimir etiquetas Code 128 en hojas A4", description = "Genera un PDF A4 (formato 3x8 o 2x7) con códigos de barras Code 128 vectoriales para activos vigentes seleccionados y registra el lote en bitacora_auditoria")
    public ResponseEntity<byte[]> generarPdfEtiquetasMasivasA4(
            @RequestBody bo.gob.lapaz.geopatedu.inventario.dto.ImpresionEtiquetasA4RequestDTO request,
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            jakarta.servlet.http.HttpServletRequest httpRequest) {
        Integer idOperador = resolverIdSolicitante(authHeader, null);
        String ipOrigen = extraerIpCliente(httpRequest);
        log.info("REST: Solicitud de impresión masiva A4 de etiquetas por operador ID: {} (IP: {})", idOperador, ipOrigen);

        bo.gob.lapaz.geopatedu.inventario.dto.ResultadoImpresionEtiquetasA4DTO resultado =
                catalogoActivoService.generarPdfEtiquetasMasivasA4(request, idOperador, ipOrigen);

        String fechaArchivo = java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE);
        String nombreArchivo = "Etiquetas_A4_" + fechaArchivo + "_" + resultado.getCantidadActivosUnicos() + "activos.pdf";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                .header("X-Bitacora-Uuid", resultado.getUuidLote())
                .body(resultado.getPdfBytes());
    }

    private String extraerIpCliente(jakarta.servlet.http.HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            String primera = xff.split(",")[0].trim();
            if (!primera.isEmpty()) {
                return primera;
            }
        }
        String realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        String remote = request.getRemoteAddr();
        return (remote != null && !remote.isBlank()) ? remote.trim() : "127.0.0.1";
    }
}

