package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.TransferenciaCustodiaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ValidarRespaldoTransferenciaDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.TransferenciaCustodiaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/transferencias-custodia")
@Tag(name = "Trazabilidad - Transferencias Parciales de Custodia entre U.E.", description = "Ejecución directa UBM de transferencias parciales entre Unidades Educativas, generación de Acta PDF oficial y respaldo de Acta Firmada")
@RequiredArgsConstructor
public class TransferenciaCustodiaController {

    private final TransferenciaCustodiaService transferenciaCustodiaService;
    private final TransferenciaCustodiaRepository transferenciaCustodiaRepository;
    private final JwtService jwtService;

    @PostMapping
    @Operation(summary = "Ejecutar transferencia parcial de custodia entre U.E. (Exclusivo Rol 1 UBM)")
    public ResponseEntity<TransferenciaCustodiaDTO> crearTransferencia(
            @RequestBody TransferenciaCustodiaCreateDTO dto,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        TransferenciaCustodiaDTO creada = transferenciaCustodiaService.crearTransferencia(dto, idOperador);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    @Operation(summary = "Listar transferencias de custodia entre U.E. (UBM/Inspector global, Director solo su U.E.)")
    public ResponseEntity<List<TransferenciaCustodiaDTO>> listarTransferencias(
            @RequestParam(required = false) String estadoActa,
            @RequestParam(required = false) Integer idUe,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        return ResponseEntity.ok(transferenciaCustodiaService.listarTransferencias(estadoActa, idUe, busqueda, idOperador));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtener detalle completo de una transferencia con sus activos transferidos")
    public ResponseEntity<TransferenciaCustodiaDTO> obtenerDetalle(
            @PathVariable Integer id,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        return ResponseEntity.ok(transferenciaCustodiaService.obtenerDetalle(id, idOperador));
    }

    @GetMapping("/{id}/acta-pdf")
    @Operation(summary = "Descargar Acta Oficial PDF para firmas de la transferencia entre U.E.")
    public ResponseEntity<byte[]> descargarActaPdf(
            @PathVariable Integer id,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        byte[] pdf = transferenciaCustodiaService.generarActaPdf(id, idOperador);
        TransferenciaCustodia t = transferenciaCustodiaRepository.findById(id).orElse(null);
        String filename = (t != null && t.getCodigoActa() != null)
                ? "Acta_Transferencia_" + t.getCodigoActa() + ".pdf"
                : "Acta_Transferencia_" + id + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .body(pdf);
    }

    @PostMapping(value = "/{id}/acta-firmada", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Subir Acta Firmada PDF (Director Origen, Director Destino o UBM; solo UBM puede reemplazar)")
    public ResponseEntity<TransferenciaCustodiaDTO> subirActaFirmada(
            @PathVariable Integer id,
            @RequestPart("archivo") MultipartFile archivo,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) throws IOException {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        if (archivo == null || archivo.isEmpty() || archivo.getSize() == 0) {
            throw new IllegalArgumentException("El archivo PDF del acta firmada está vacío (0 bytes).");
        }
        TransferenciaCustodiaDTO actualizada = transferenciaCustodiaService.subirActaFirmada(
                id, archivo.getBytes(), archivo.getOriginalFilename(), idOperador);
        return ResponseEntity.ok(actualizada);
    }

    @GetMapping("/{id}/acta-firmada")
    @Operation(summary = "Descargar o visualizar Acta Firmada PDF respaldada")
    public ResponseEntity<byte[]> descargarActaFirmada(
            @PathVariable Integer id,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        byte[] pdf = transferenciaCustodiaService.descargarActaFirmada(id, idOperador);
        TransferenciaCustodia t = transferenciaCustodiaRepository.findById(id).orElse(null);
        String filename = (t != null && t.getNombreArchivoPdf() != null && !t.getNombreArchivoPdf().isBlank())
                ? t.getNombreArchivoPdf()
                : "Acta_Firmada_" + id + ".pdf";
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filename + "\"")
                .body(pdf);
    }

    @PostMapping("/{id}/validar-respaldo-ubm")
    @Operation(summary = "Revisión y validación UBM del acta firmada de transferencia entre U.E. (Exclusivo Rol 1 UBM)")
    public ResponseEntity<TransferenciaCustodiaDTO> validarRespaldoUbm(
            @PathVariable Integer id,
            @RequestBody ValidarRespaldoTransferenciaDTO dto,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(idUsuario, authHeader);
        TransferenciaCustodiaDTO resultado = transferenciaCustodiaService.validarRespaldoUbm(id, dto, idOperador);
        return ResponseEntity.ok(resultado);
    }

    private Integer resolverIdUsuario(Integer idUsuario, String authHeader) {
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuario);
    }
}
