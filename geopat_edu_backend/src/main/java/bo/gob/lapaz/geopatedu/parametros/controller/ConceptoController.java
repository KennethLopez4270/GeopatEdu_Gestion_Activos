package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.service.ConceptoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/parametros/conceptos")
@RequiredArgsConstructor
@Tag(name = "Parámetros - Conceptos", description = "Operaciones de catálogo centralizado para tipos, estados y clasificaciones")
public class ConceptoController {

    private final ConceptoService conceptoService;

    @Operation(summary = "Obtener conceptos por grupo", description = "Retorna la lista de conceptos activos pertenecientes a un grupo_id específico")
    @GetMapping("/grupo/{grupoId}")
    public ResponseEntity<List<ConceptoDTO>> obtenerPorGrupo(
            @Parameter(description = "Identificador del grupo o catálogo", required = true, example = "10")
            @PathVariable Integer grupoId) {
        log.info("REST: Petición GET /api/parametros/conceptos/grupo/{}", grupoId);
        List<ConceptoDTO> conceptos = conceptoService.obtenerPorGrupo(grupoId);
        return ResponseEntity.ok(conceptos);
    }

    @Operation(summary = "Crear nuevo concepto paramétrico", description = "Registra un nuevo concepto en un grupo de catálogo")
    @PostMapping
    public ResponseEntity<ConceptoDTO> crearConcepto(@RequestBody ConceptoDTO dto) {
        log.info("REST: Petición POST /api/parametros/conceptos para grupo: {}", dto.getGrupoId());
        ConceptoDTO creado = conceptoService.crearConcepto(dto, 1);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
