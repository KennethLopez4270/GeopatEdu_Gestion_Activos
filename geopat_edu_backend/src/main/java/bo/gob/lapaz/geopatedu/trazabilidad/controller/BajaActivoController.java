package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.trazabilidad.dto.HistorialMovimientoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ReporteDanoCreateDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResolucionBajaUbmDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.VistoBuenoDirectorDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.service.MovimientoTrazabilidadService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/trazabilidad")
@Tag(name = "Trazabilidad - Daños, Visto Bueno y Bajas UBM", description = "Cadena directa: Reporte de daño en aula -> Visto Bueno del Director -> Dictamen final UBM")
@RequiredArgsConstructor
public class BajaActivoController {

    private final MovimientoTrazabilidadService movimientoTrazabilidadService;

    @GetMapping("/bajas")
    @Operation(summary = "Listar trámites de daño y bajas patrimoniales", description = "Retorna todos los expedientes de reporte de daño y baja con evidencia fotográfica y estado de flujo")
    public ResponseEntity<List<HistorialMovimientoDTO>> listarBajas(
            @Parameter(description = "ID opcional de Unidad Educativa para filtrar", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Consultando listado de trámites de bajas para UE ID: {}", idUe);
        return ResponseEntity.ok(movimientoTrazabilidadService.listarTramitesBajas(idUe));
    }

    @PostMapping("/danos/reportar")
    @Operation(summary = "Paso 1: Registrar reporte de daño en aula con evidencia fotográfica", description = "Permite a Conserje, Secretaría o Director reportar deterioro, actualizando estado físico y notificando al Director")
    public ResponseEntity<HistorialMovimientoDTO> reportarDano(@RequestBody ReporteDanoCreateDTO dto) {
        log.info("REST: Solicitud de reporte de daño para activo ID: {}", dto.getIdActivo());
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.reportarDanoActivo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(resultado);
    }

    @PatchMapping("/bajas/{idMovimiento}/visto-bueno-director")
    @Operation(summary = "Paso 2: Dictamen o visto bueno del Director Escolar", description = "El Director determina reparación interna o solicita formalmente la baja directa a la UBM (sin pasar por DME)")
    public ResponseEntity<HistorialMovimientoDTO> vistoBuenoDirector(
            @Parameter(description = "ID del movimiento de daño/baja", example = "10")
            @PathVariable Integer idMovimiento,
            @RequestBody VistoBuenoDirectorDTO dto) {
        log.info("REST: Procesando visto bueno directivo para movimiento ID: {}", idMovimiento);
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.procesarVistoBuenoDirector(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }

    @PatchMapping("/bajas/{idMovimiento}/resolver-ubm")
    @Operation(summary = "Paso 3: Dictamen final de la Unidad de Bienes Municipales (UBM)", description = "El Administrador UBM admite y ejecuta la baja definitiva (marcaBaja=true) o la observa, notificando al Director")
    public ResponseEntity<HistorialMovimientoDTO> resolverBajaUbm(
            @Parameter(description = "ID del movimiento de daño/baja", example = "10")
            @PathVariable Integer idMovimiento,
            @RequestBody ResolucionBajaUbmDTO dto) {
        log.info("REST: Dictaminando baja ID: {} por UBM, aprobado: {}", idMovimiento, dto.isAprobado());
        HistorialMovimientoDTO resultado = movimientoTrazabilidadService.resolverBajaUbm(idMovimiento, dto);
        return ResponseEntity.ok(resultado);
    }
}

