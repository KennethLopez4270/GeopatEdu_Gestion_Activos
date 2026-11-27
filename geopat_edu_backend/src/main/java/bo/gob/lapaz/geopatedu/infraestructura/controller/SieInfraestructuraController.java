package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.infraestructura.dto.AmbienteDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.DistritoMunicipalDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraCreateDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.SubalcaldiaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionGpsResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.AmbienteService;
import bo.gob.lapaz.geopatedu.infraestructura.service.SieInfraestructuraService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/infraestructura/edificios")
@Tag(name = "Infraestructura - Territorio y Edificios SIE", description = "Gestión territorial, subalcaldías, distritos, geocercas y edificios escolares")
@RequiredArgsConstructor
public class SieInfraestructuraController {

    private final SieInfraestructuraService sieInfraestructuraService;
    private final AmbienteService ambienteService;

    @GetMapping("/subalcaldias")
    @Operation(summary = "Listar subalcaldías", description = "Retorna el catálogo completo de subalcaldías del municipio de La Paz")
    public ResponseEntity<List<SubalcaldiaDTO>> listarSubalcaldias() {
        log.info("REST: Solicitud para listar subalcaldías");
        return ResponseEntity.ok(sieInfraestructuraService.listarSubalcaldias());
    }

    @GetMapping("/subalcaldias/{idSubalcaldia}/distritos")
    @Operation(summary = "Listar distritos por subalcaldía", description = "Retorna los distritos municipales pertenecientes a una subalcaldía específica")
    public ResponseEntity<List<DistritoMunicipalDTO>> listarDistritos(
            @Parameter(description = "ID de la subalcaldía", example = "1")
            @PathVariable Integer idSubalcaldia) {
        log.info("REST: Solicitud para listar distritos de subalcaldía ID: {}", idSubalcaldia);
        return ResponseEntity.ok(sieInfraestructuraService.listarDistritosPorSubalcaldia(idSubalcaldia));
    }

    @PostMapping
    @Operation(summary = "Registrar nueva infraestructura física", description = "Crea un nuevo edificio escolar vinculado a un distrito municipal con su polígono georreferenciado (Exclusivo DME Rol 3)")
    public ResponseEntity<SieInfraestructuraDTO> registrar(@RequestBody SieInfraestructuraCreateDTO dto) {
        dto.setUsuarioCreacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioCreacion()));
        log.info("REST: Solicitud para registrar infraestructura con código SIE: {}", dto.getCodigoSieInfraestructura());
        SieInfraestructuraDTO creada = sieInfraestructuraService.registrarInfraestructura(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @GetMapping
    @Operation(summary = "Listar infraestructuras activas", description = "Retorna todos los edificios escolares activos calculando dinámicamente la matrícula máxima por turno (HU-14)")
    public ResponseEntity<List<SieInfraestructuraDTO>> listar() {
        log.info("REST: Solicitud para listar todas las infraestructuras activas");
        return ResponseEntity.ok(sieInfraestructuraService.listarInfraestructurasActivas());
    }

    @PostMapping({"/validar-geofencing", "/{idSieInfraestructura}/validar-ubicacion"})
    @Operation(summary = "Validar geocerca perimetral GPS", description = "Determina mediante algoritmo espacial Ray-Casting si las coordenadas reportadas se encuentran dentro del perímetro de la infraestructura (HU-08)")
    public ResponseEntity<ValidacionGpsResponseDTO> validarGeocerca(
            @Parameter(description = "ID opcional del edificio en path", example = "1")
            @PathVariable(required = false) Integer idSieInfraestructura,
            @RequestBody ValidacionGpsRequestDTO dto) {
        if (idSieInfraestructura != null) {
            dto.setIdSieInfraestructura(idSieInfraestructura);
        }
        log.info("REST: Solicitud para validar geocerca en edificio ID: {}", dto.getIdSieInfraestructura());
        return ResponseEntity.ok(sieInfraestructuraService.validarPerimetroGps(dto));
    }

    @GetMapping("/{idSieInfraestructura}/ambientes/unidad-educativa/{idUe}")
    @Operation(summary = "Listar ambientes visibles por edificio y unidad educativa", description = "Retorna las aulas compartidas y los espacios exclusivos de la unidad educativa")
    public ResponseEntity<List<AmbienteDTO>> listarAmbientesVisiblesPorUnidadEducativa(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura,
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @PathVariable Integer idUe) {
        log.info("REST: Solicitud de ambientes visibles para edificio ID: {} y UE ID: {}", idSieInfraestructura, idUe);
        return ResponseEntity.ok(ambienteService.listarAmbientesVisiblesPorUnidadEducativa(idSieInfraestructura, idUe));
    }

    @PutMapping("/{idSieInfraestructura}/responsable-compartido")
    @Operation(summary = "Designar Unidad Educativa responsable de bienes compartidos", description = "Asigna la UE titular de espacios compartidos y transfiere la custodia de los activos compartidos al nuevo director titular (Exclusivo UBM Rol 1)")
    public ResponseEntity<SieInfraestructuraDTO> designarResponsableCompartido(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura,
            @RequestBody bo.gob.lapaz.geopatedu.infraestructura.dto.DesignarResponsableDTO dto) {
        dto.setUsuarioUbm(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioUbm()));
        log.info("REST: Solicitud para designar responsable de compartidos en edificio ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(sieInfraestructuraService.designarUeResponsable(idSieInfraestructura, dto));
    }

    @PutMapping("/{idSieInfraestructura}")
    @Operation(summary = "Actualizar infraestructura física y predio escolar", description = "Actualiza nombre de edificio, código SIE, distrito y/o polígono geográfico del predio escolar (Exclusivo DME Rol 3)")
    public ResponseEntity<SieInfraestructuraDTO> actualizar(
            @Parameter(description = "ID del edificio de infraestructura", example = "1")
            @PathVariable Integer idSieInfraestructura,
            @RequestBody bo.gob.lapaz.geopatedu.infraestructura.dto.SieInfraestructuraUpdateDTO dto) {
        dto.setUsuarioModificacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioModificacion()));
        log.info("REST: Solicitud para actualizar infraestructura ID: {}", idSieInfraestructura);
        return ResponseEntity.ok(sieInfraestructuraService.actualizarInfraestructura(idSieInfraestructura, dto));
    }
}

