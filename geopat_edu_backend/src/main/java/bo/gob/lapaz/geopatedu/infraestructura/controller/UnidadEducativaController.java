package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadEducativaUpdateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.UnidadEducativaService;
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
@RequestMapping("/api/infraestructura/unidades-educativas")
@Tag(name = "Infraestructura - Unidades Educativas", description = "Gestión de unidades educativas fiscales, turnos y matrícula estudiantil")
@RequiredArgsConstructor
public class UnidadEducativaController {

    private final UnidadEducativaService unidadEducativaService;

    @PostMapping
    @Operation(summary = "Registrar nueva unidad educativa", description = "Asocia una nueva unidad educativa y turno a un edificio escolar existente")
    public ResponseEntity<UnidadEducativaDTO> registrar(@RequestBody UnidadEducativaCreateDTO dto) {
        dto.setUsuarioCreacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioCreacion()));
        log.info("REST: Solicitud para registrar UE con código SIE académico: {}", dto.getCodigoSieAcademico());
        UnidadEducativaDTO creada = unidadEducativaService.registrarUnidadEducativa(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    @Operation(summary = "Listar todas las unidades educativas", description = "Retorna el catálogo completo de colegios y turnos activos")
    public ResponseEntity<List<UnidadEducativaDTO>> listarTodas() {
        log.info("REST: Solicitud para listar todas las unidades educativas");
        return ResponseEntity.ok(unidadEducativaService.listarTodasActivas());
    }

    @GetMapping("/edificio/{idSieInfraestructura}")
    @Operation(summary = "Listar unidades educativas por edificio escolar", description = "Retorna los colegios y turnos que funcionan en un edificio escolar específico")
    public ResponseEntity<List<UnidadEducativaDTO>> listarPorEdificio(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura) {
        log.info("REST: Solicitud para listar UEs que funcionan en edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(unidadEducativaService.listarPorInfraestructura(idSieInfraestructura));
    }

    @PatchMapping("/{idUe}/matricula")
    @Operation(summary = "Actualizar matrícula estudiantil", description = "Actualiza la cantidad de estudiantes de una unidad educativa (para cálculo de dotación HU-14)")
    public ResponseEntity<UnidadEducativaDTO> actualizarMatricula(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe,
            @Parameter(description = "Nueva cantidad de estudiantes matriculados", example = "520")
            @RequestParam Integer cantidadEstudiantes,
            @Parameter(description = "ID del usuario que realiza la modificación", example = "1")
            @RequestParam Integer usuarioModificacion) {
        Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioModificacion);
        log.info("REST: Solicitud para actualizar matrícula de UE ID: {} a {} alumnos", idUe, cantidadEstudiantes);
        UnidadEducativaDTO actualizada = unidadEducativaService.actualizarMatricula(idUe, cantidadEstudiantes, idOperador);
        return ResponseEntity.ok(actualizada);
    }

    @PutMapping("/{idUe}")
    @Operation(summary = "Actualizar unidad educativa", description = "Actualiza nombre, SIE académico, turno, nivel educativo y/o matrícula (Exclusivo DME Rol 3)")
    public ResponseEntity<UnidadEducativaDTO> actualizar(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe,
            @RequestBody UnidadEducativaUpdateDTO dto) {
        dto.setUsuarioModificacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioModificacion()));
        log.info("REST: Solicitud para actualizar datos de UE ID: {}", idUe);
        UnidadEducativaDTO actualizada = unidadEducativaService.actualizarUnidadEducativa(idUe, dto);
        return ResponseEntity.ok(actualizada);
    }

    @PutMapping("/{idUe}/director-titular")
    @Operation(summary = "Designar o cambiar Director Titular de una Unidad Educativa", description = "Designación manual de Director Titular (Rol 4) exclusiva de Administrador UBM (Rol 1)")
    public ResponseEntity<UnidadEducativaDTO> designarDirectorTitular(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe,
            @RequestBody bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarDirectorTitularDTO dto) {
        dto.setUsuarioUbm(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioUbm()));
        log.info("REST: Solicitud UBM para designar director titular de UE ID: {}", idUe);
        UnidadEducativaDTO actualizada = unidadEducativaService.designarDirectorTitular(idUe, dto);
        return ResponseEntity.ok(actualizada);
    }
}

