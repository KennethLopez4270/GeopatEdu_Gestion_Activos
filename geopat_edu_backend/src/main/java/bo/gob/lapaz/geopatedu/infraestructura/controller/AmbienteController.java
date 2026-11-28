package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteUpdateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.AmbienteService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/infraestructura/ambientes")
@Tag(name = "Infraestructura - Ambientes Escolares", description = "Gestión de aulas, laboratorios, talleres y espacios pedagógicos de infraestructura")
@RequiredArgsConstructor
public class AmbienteController {

    private final AmbienteService ambienteService;

    @GetMapping
    @Operation(summary = "Listar todos los ambientes activos", description = "Retorna el inventario completo de aulas y dependencias activas del municipio")
    public ResponseEntity<List<AmbienteDTO>> listarTodos() {
        log.info("REST: Solicitud para listar todos los ambientes activos");
        return ResponseEntity.ok(ambienteService.listarTodos());
    }

    @GetMapping({"/unidad-educativa/{idUe}", "/unidad/{idUe}"})
    @Operation(summary = "Listar ambientes visibles por Unidad Educativa", description = "Retorna las aulas compartidas del predio y los ambientes exclusivos de la U.E.")
    public ResponseEntity<List<AmbienteDTO>> listarPorUnidadEducativa(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        log.info("REST: Solicitud de ambientes visibles para UE ID: {}", idUe);
        return ResponseEntity.ok(ambienteService.listarAmbientesVisiblesPorUnidad(idUe));
    }

    @PostMapping
    @Operation(summary = "Registrar nuevo ambiente", description = "Registra un aula o espacio físico con su aforo y clasificación dentro de un edificio escolar (Exclusivo Director Rol 4 titular o Secretaría Rol 5 del predio)")
    public ResponseEntity<AmbienteDTO> registrar(@RequestBody AmbienteCreateDTO dto) {
        dto.setUsuarioCreacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioCreacion()));
        log.info("REST: Solicitud para registrar ambiente '{}' en edificio ID: {}",
                dto.getNombreAmbiente(), dto.getIdSieInfraestructura());
        AmbienteDTO creado = ambienteService.registrarAmbiente(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @GetMapping("/edificio/{idSieInfraestructura}")
    @Operation(summary = "Listar ambientes por edificio", description = "Retorna todos los ambientes pedagógicos y administrativos activos de una infraestructura")
    public ResponseEntity<List<AmbienteDTO>> listarPorEdificio(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud para listar ambientes de edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(ambienteService.listarPorInfraestructura(idSieInfraestructura));
    }

    @GetMapping("/edificio/{idSieInfraestructura}/unidad-educativa/{idUe}")
    @Operation(summary = "Listar ambientes visibles para una Unidad Educativa", description = "Retorna las aulas compartidas del predio y los ambientes exclusivos de la U.E. solicitante")
    public ResponseEntity<List<AmbienteDTO>> listarVisiblesPorUnidadEducativa(
            @Parameter(description = "ID del edificio escolar", example = "1")
            @PathVariable Integer idSieInfraestructura,
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        log.info("REST: Solicitud de ambientes visibles para edificio ID: {} y UE ID: {}", idSieInfraestructura, idUe);
        return ResponseEntity.ok(ambienteService.listarAmbientesVisiblesPorUnidadEducativa(idSieInfraestructura, idUe));
    }

    @GetMapping("/edificio/{idSieInfraestructura}/nivel/{nivelEscolar}")
    @Operation(summary = "Listar ambientes por edificio y nivel escolar", description = "Retorna los ambientes filtrados por nivel pedagógico (Inicial, Primaria, Secundaria)")
    public ResponseEntity<List<AmbienteDTO>> listarPorEdificioYNivel(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura,
            @Parameter(description = "Código de nivel escolar según catálogo", example = "1")
            @PathVariable Integer nivelEscolar) {
        log.info("REST: Solicitud para listar ambientes de edificio ID: {} nivel: {}", idSieInfraestructura, nivelEscolar);
        return ResponseEntity.ok(ambienteService.listarPorInfraestructuraYNivel(idSieInfraestructura, nivelEscolar));
    }

    @PutMapping("/{idAmbiente}")
    @Operation(summary = "Actualizar ambiente escolar", description = "Actualiza nombre, tipo de uso, aforo o U.E. asignada de un ambiente escolar (Exclusivo Director Rol 4 titular o Secretaría Rol 5 del predio)")
    public ResponseEntity<AmbienteDTO> actualizar(
            @Parameter(description = "ID del ambiente escolar", example = "1")
            @PathVariable Integer idAmbiente,
            @RequestBody AmbienteUpdateDTO dto) {
        dto.setUsuarioModificacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioModificacion()));
        log.info("REST: Solicitud para actualizar ambiente ID: {}", idAmbiente);
        AmbienteDTO actualizado = ambienteService.actualizarAmbiente(idAmbiente, dto);
        return ResponseEntity.ok(actualizado);
    }

    @PatchMapping("/{idAmbiente}/baja")
    @Operation(summary = "Dar de baja lógica a un ambiente", description = "Marca como inactivo un ambiente escolar sin activos vigentes registrando la auditoría de usuario (Exclusivo Director Rol 4 titular o Secretaría Rol 5 del predio)")
    public ResponseEntity<Void> darBajaLogica(
            @Parameter(description = "ID del ambiente", example = "10")
            @PathVariable Integer idAmbiente,
            @Parameter(description = "ID del usuario que realiza la baja", example = "1")
            @RequestParam Integer usuarioModificacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioModificacion);
        log.info("REST: Solicitud para dar baja lógica a ambiente ID: {} por usuario: {}", idAmbiente, idOperador);
        ambienteService.darBajaLogicaAmbiente(idAmbiente, idOperador);
        return ResponseEntity.noContent().build();
    }
}

