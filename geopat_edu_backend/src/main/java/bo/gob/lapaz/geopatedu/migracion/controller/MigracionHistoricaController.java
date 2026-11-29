package bo.gob.lapaz.geopatedu.migracion.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.migracion.dto.ActivoHistoricoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.HomologacionItemDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ItemHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.LoteHistoricoCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.RegistroHistoricoActivoDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.ResumenCargaHistoricaDTO;
import bo.gob.lapaz.geopatedu.migracion.dto.VinculacionHistoricaCreateDTO;
import bo.gob.lapaz.geopatedu.migracion.service.LectorExcelService;
import bo.gob.lapaz.geopatedu.migracion.service.MigracionHistoricaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@RestController
@RequestMapping({"/api/migracion/historico", "/api/migracion"})
@Tag(name = "Migración - Inventarios Históricos y Códigos Heredados", description = "Carga masiva depurada de inventarios heredados en Excel y trazabilidad/vinculación con el padrón moderno (HU-04)")
@RequiredArgsConstructor
public class MigracionHistoricaController {

    private final MigracionHistoricaService migracionHistoricaService;
    private final LectorExcelService lectorExcelService;

    @GetMapping({"/plantilla-excel", "/plantilla"})
    @Operation(summary = "Descargar plantilla Excel oficial para inventario histórico", description = "Descarga el formato .xlsx dinámico de 2 hojas pre-configurado con cabeceras, listas desplegables y catálogo oficial para la carga masiva")
    public ResponseEntity<byte[]> descargarPlantillaExcel(
            @Parameter(description = "ID de la Unidad Educativa para filtrar ambientes válidos")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Solicitud de descarga de plantilla Excel de inventario histórico (idUe param: {})", idUe);

        Integer rol = OperadorAutenticadoResolver.resolverRolEstatico(null, null, null);
        Integer idUeDirector = OperadorAutenticadoResolver.resolverIdUeEstatico(null, null, null);
        Integer idUeEfectivo = idUe;

        if (Integer.valueOf(4).equals(rol) || Integer.valueOf(5).equals(rol)) {
            // Anti-IDOR y salvaguarda para Director/Secretaría: restringir forzosamente a su propia U.E.
            if (idUeDirector != null) {
                idUeEfectivo = idUeDirector;
            }
        }

        if (idUeEfectivo == null) {
            throw new IllegalArgumentException("Debe seleccionar una Unidad Educativa para descargar la plantilla personalizada con sus ambientes válidos.");
        }

        byte[] excelBytes = lectorExcelService.generarPlantillaExcel(idUeEfectivo);
        String nombreArchivo = lectorExcelService.resolverNombreArchivoPlantilla(idUeEfectivo);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombreArchivo + "\"")
                .body(excelBytes);
    }

    @PostMapping(value = "/lotes/excel", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Procesar y cargar lote masivo desde archivo Excel (.xlsx)", description = "Carga y procesa directamente una planilla Excel histórica (HU-04) aplicando depuración de anomalías")
    public ResponseEntity<ResumenCargaHistoricaDTO> procesarLoteExcel(
            @Parameter(description = "Archivo Excel (.xlsx) con el inventario histórico escolar")
            @RequestPart("archivoExcel") MultipartFile archivoExcel,
            @Parameter(description = "ID del usuario digitador", example = "1")
            @RequestParam Integer usuarioRegistro,
            @Parameter(description = "Macrodistrito municipal", example = "San Antonio")
            @RequestParam String macrodistrito,
            @Parameter(description = "Código SIE escolar", example = "80730091")
            @RequestParam String codigoSie,
            @Parameter(description = "Nombre de la unidad educativa", example = "U.E. Copacabana 'C' Secundaria")
            @RequestParam String centroEducativo,
            @Parameter(description = "Turno escolar", example = "Mañana")
            @RequestParam String turno,
            @Parameter(description = "Nombre del director firmante del inventario", example = "Prof. Juan Pérez")
            @RequestParam String nombreDirector,
            @Parameter(description = "Cédula de identidad del director", example = "3456789 LP")
            @RequestParam String ciDirector,
            @Parameter(description = "Fecha de emisión original del documento (opcional)", example = "2020-02-15T09:00:00")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fechaDocumentoOriginal) {

        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioRegistro);
        log.info("REST: Solicitud de carga masiva Excel para SIE: {}, establecimiento: {}", codigoSie, centroEducativo);

        LoteHistoricoCreateDTO loteDTO = lectorExcelService.procesarPlanillaExcel(
                archivoExcel,
                idOperador,
                macrodistrito,
                codigoSie,
                centroEducativo,
                turno,
                nombreDirector,
                ciDirector,
                fechaDocumentoOriginal != null ? fechaDocumentoOriginal : LocalDateTime.now()
        );

        ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(loteDTO);
        return ResponseEntity.status(HttpStatus.CREATED).body(resumen);
    }

    @PostMapping({"/lotes", "/lotes/manual"})
    @Operation(summary = "Procesar y cargar lote masivo de inventario histórico", description = "Carga una planilla histórica con depuración automática de registros nulos y códigos duplicados (HU-04)")
    public ResponseEntity<ResumenCargaHistoricaDTO> procesarLoteHistorico(@RequestBody LoteHistoricoCreateDTO dto) {
        dto.setUsuarioRegistro(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioRegistro()));
        log.info("REST: Solicitud para procesar lote histórico para SIE: {}", dto.getCodigoSie());
        ResumenCargaHistoricaDTO resumen = migracionHistoricaService.procesarLoteHistorico(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resumen);
    }

    @PostMapping("/vincular")
    @Operation(summary = "Vincular activo histórico con activo patrimonial oficial", description = "Establece el enlace de trazabilidad entre un bien heredado y su nuevo código oficial en el padrón moderno")
    public ResponseEntity<ActivoHistoricoDTO> vincularConActivoOficial(@RequestBody VinculacionHistoricaCreateDTO dto) {
        dto.setUsuarioEjecutor(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioEjecutor()));
        log.info("REST: Solicitud para vincular activo histórico ID: {} con oficial ID: {}",
                dto.getIdHistoricoActivo(), dto.getIdActivo());
        ActivoHistoricoDTO vinculacion = migracionHistoricaService.vincularConActivoOficial(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(vinculacion);
    }

    @GetMapping("/buscar-codigo/{valorCodigo}")
    @Operation(summary = "Buscar activo histórico por código antiguo", description = "Permite rastrear activos legados buscando por número de placa o sticker anterior")
    public ResponseEntity<List<RegistroHistoricoActivoDTO>> buscarPorCodigoAntiguo(
            @Parameter(description = "Valor o fragmento del código antiguo buscado", example = "GAMLP-2015-8832")
            @PathVariable String valorCodigo) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud de búsqueda por código antiguo: '{}'", valorCodigo);
        return ResponseEntity.ok(idOperador != null
                ? migracionHistoricaService.buscarPorCodigoAntiguo(valorCodigo, idOperador)
                : migracionHistoricaService.buscarPorCodigoAntiguo(valorCodigo));
    }

    @GetMapping("/lotes/{idHistoricoCustodio}/activos")
    @Operation(summary = "Listar activos históricos por lote de custodia", description = "Retorna todos los bienes registrados en una planilla de custodia con sus códigos y estado de vinculación")
    public ResponseEntity<List<RegistroHistoricoActivoDTO>> listarPorLoteCustodio(
            @Parameter(description = "ID del lote de custodia histórica", example = "1")
            @PathVariable Integer idHistoricoCustodio) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud para listar activos de custodia ID: {}", idHistoricoCustodio);
        return ResponseEntity.ok(idOperador != null
                ? migracionHistoricaService.listarPorLoteCustodio(idHistoricoCustodio, idOperador)
                : migracionHistoricaService.listarPorLoteCustodio(idHistoricoCustodio));
    }

    @GetMapping("/sie/{codigoSie}/lotes")
    @Operation(summary = "Listar lotes históricos por código SIE", description = "Retorna el historial de cargas masivas de inventarios realizadas para una unidad educativa")
    public ResponseEntity<List<ResumenCargaHistoricaDTO>> listarLotesPorCodigoSie(
            @Parameter(description = "Código SIE escolar", example = "80730001")
            @PathVariable String codigoSie) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud para listar lotes de custodia para SIE: {}", codigoSie);
        return ResponseEntity.ok(idOperador != null
                ? migracionHistoricaService.listarLotesPorCodigoSie(codigoSie, idOperador)
                : migracionHistoricaService.listarLotesPorCodigoSie(codigoSie));
    }

    @GetMapping("/lotes")
    @Operation(summary = "Listar todos los lotes de migración histórica", description = "Retorna todos los lotes de custodia histórica con su estado de flujo")
    public ResponseEntity<List<ResumenCargaHistoricaDTO>> listarTodosLotes() {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Solicitud para listar todos los lotes históricos");
        return ResponseEntity.ok(idOperador != null
                ? migracionHistoricaService.listarTodosLotes(idOperador)
                : migracionHistoricaService.listarTodosLotes());
    }

    @PatchMapping("/lotes/{idHistoricoCustodio}/visto-bueno-director")
    @Operation(summary = "Dar Visto Bueno Oficial de Director", description = "El Director aprueba la planilla de inventario histórico y la remite a la UBM")
    public ResponseEntity<ResumenCargaHistoricaDTO> darVistoBuenoDirector(
            @PathVariable Integer idHistoricoCustodio,
            @RequestParam Integer usuarioDirector) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioDirector);
        log.info("REST: Director {} da Visto Bueno a lote {}", idOperador, idHistoricoCustodio);
        return ResponseEntity.ok(migracionHistoricaService.darVistoBuenoDirector(idHistoricoCustodio, idOperador));
    }

    @PutMapping("/lotes/{idHistoricoCustodio}/items")
    @Operation(summary = "Actualizar ítems de un lote en revisión directiva", description = "Permite al Director escolar corregir y guardar los ítems del lote antes de remitir a UBM")
    public ResponseEntity<List<RegistroHistoricoActivoDTO>> actualizarItemsLote(
            @PathVariable Integer idHistoricoCustodio,
            @RequestBody List<RegistroHistoricoActivoDTO> items) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Actualizando ítems de lote histórico {}", idHistoricoCustodio);
        return ResponseEntity.ok(migracionHistoricaService.actualizarItemsLote(idHistoricoCustodio, items, idOperador));
    }

    @PatchMapping("/lotes/{idHistoricoCustodio}/observar-director")
    @Operation(summary = "Observar lote por Director y devolver a Secretaría", description = "El Director observa la planilla y la regresa a estado 1 para que Secretaría aplique correcciones")
    public ResponseEntity<ResumenCargaHistoricaDTO> observarLoteDirector(
            @PathVariable Integer idHistoricoCustodio,
            @RequestParam Integer usuarioDirector,
            @RequestParam(required = false) String motivoObservacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioDirector);
        log.info("REST: Director {} observando lote {}", idOperador, idHistoricoCustodio);
        return ResponseEntity.ok(migracionHistoricaService.observarLoteDirector(idHistoricoCustodio, idOperador, motivoObservacion));
    }

    @PatchMapping("/lotes/{idHistoricoCustodio}/visto-bueno-ubm")
    @Operation(summary = "Dar Visto Bueno Oficial de UBM y homologar lote completo", description = "UBM aprueba y da de alta automáticamente en el padrón todos los ítems del lote que aún no estén vinculados")
    public ResponseEntity<ResumenCargaHistoricaDTO> darVistoBuenoUbmLote(
            @PathVariable Integer idHistoricoCustodio,
            @RequestParam(required = false) Integer usuarioUbm) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioUbm);
        log.info("REST: UBM {} da Visto Bueno a lote {}", idOperador, idHistoricoCustodio);
        return ResponseEntity.ok(migracionHistoricaService.darVistoBuenoUbmLote(idHistoricoCustodio, idOperador));
    }

    @PatchMapping("/lotes/{idHistoricoCustodio}/observar-ubm")
    @Operation(summary = "Observar lote por UBM y devolver a Dirección", description = "UBM (Rol 1) devuelve el lote en estado 3 a estado 2 con motivo obligatorio para corrección")
    public ResponseEntity<ResumenCargaHistoricaDTO> observarLoteUbm(
            @PathVariable Integer idHistoricoCustodio,
            @RequestParam(required = false) Integer usuarioUbm,
            @RequestParam(required = false) String motivo) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioUbm);
        log.info("REST: UBM {} observando lote {}", idOperador, idHistoricoCustodio);
        return ResponseEntity.ok(migracionHistoricaService.observarLoteUbm(idHistoricoCustodio, idOperador, motivo));
    }

    @PatchMapping("/lotes/{idHistoricoCustodio}/rechazar-ubm")
    @Operation(summary = "Rechazar y anular lote por UBM liberando códigos antiguos", description = "UBM (Rol 1) rechaza definitivamente un lote con motivo obligatorio, marcándolo como estado 5 y liberando sus códigos antiguos")
    public ResponseEntity<ResumenCargaHistoricaDTO> rechazarLoteUbm(
            @PathVariable Integer idHistoricoCustodio,
            @RequestParam(required = false) Integer usuarioUbm,
            @RequestParam(required = false) String motivo) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioUbm);
        log.info("REST: UBM {} rechazando/anulando lote {}", idOperador, idHistoricoCustodio);
        return ResponseEntity.ok(migracionHistoricaService.rechazarLoteUbm(idHistoricoCustodio, idOperador, motivo));
    }

    @PutMapping("/activos/{idHistoricoActivo}")
    @Operation(summary = "Actualizar ítem histórico", description = "Permite corregir o enriquecer datos de un ítem histórico antes de homologar")
    public ResponseEntity<RegistroHistoricoActivoDTO> actualizarItemHistorico(
            @PathVariable Integer idHistoricoActivo,
            @RequestBody ItemHistoricoCreateDTO dto) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, null);
        log.info("REST: Actualizando ítem histórico {}", idHistoricoActivo);
        return ResponseEntity.ok(migracionHistoricaService.actualizarItemHistorico(idHistoricoActivo, dto, idOperador));
    }

    @PostMapping("/homologar")
    @Operation(summary = "Homologar ítem histórico e incorporar al padrón oficial", description = "UBM homologa el bien asignándole catálogo y ambiente, creando el Activo Fijo oficial")
    public ResponseEntity<ActivoHistoricoDTO> homologarItemHistorico(@RequestBody HomologacionItemDTO dto) {
        dto.setUsuarioEjecutor(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioEjecutor()));
        log.info("REST: Homologando ítem histórico {} al padrón oficial", dto.getIdHistoricoActivo());
        return ResponseEntity.status(HttpStatus.CREATED).body(migracionHistoricaService.homologarItemHistorico(dto));
    }
}

