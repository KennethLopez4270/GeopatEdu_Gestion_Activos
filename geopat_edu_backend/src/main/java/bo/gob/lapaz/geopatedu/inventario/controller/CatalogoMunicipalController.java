package bo.gob.lapaz.geopatedu.inventario.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.CatalogoBienDTO;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/inventario/catalogo")
@Tag(name = "Inventario - Catálogo Oficial de Bienes", description = "Ruta directa al clasificador municipal de bienes muebles GAMLP")
@RequiredArgsConstructor
public class CatalogoMunicipalController {

    private final CatalogoActivoService catalogoActivoService;

    @GetMapping
    @Operation(summary = "Listar catálogo oficial de bienes (Ruta Directa)", description = "Retorna la lista completa del clasificador municipal de bienes muebles")
    public ResponseEntity<List<CatalogoBienDTO>> listarCatalogo() {
        log.info("REST: Petición GET /api/inventario/catalogo");
        return ResponseEntity.ok(catalogoActivoService.listarCatalogoActivo());
    }

    @PostMapping
    @Operation(summary = "Registrar nuevo ítem en el clasificador (Ruta Directa)", description = "Crea un ítem en el clasificador institucional GAMLP")
    public ResponseEntity<CatalogoBienDTO> registrarItemCatalogo(@RequestBody CatalogoBienCreateDTO dto) {
        dto.setUsuarioCreacion(OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, dto.getUsuarioCreacion()));
        log.info("REST: Petición POST /api/inventario/catalogo para bien: {}", dto.getNombreBien());
        CatalogoBienDTO creado = catalogoActivoService.registrarItemCatalogo(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}

