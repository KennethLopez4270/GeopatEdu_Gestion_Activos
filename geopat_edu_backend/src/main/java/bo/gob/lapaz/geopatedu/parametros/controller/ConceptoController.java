package bo.gob.lapaz.geopatedu.parametros.controller;

import bo.gob.lapaz.geopatedu.parametros.dto.CategoriaBienDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.CategoriaBienRequestDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.ConceptoDTO;
import bo.gob.lapaz.geopatedu.parametros.dto.TipoBajaDTO;
import bo.gob.lapaz.geopatedu.parametros.service.ConceptoService;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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
    private final JwtService jwtService;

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

    @Operation(summary = "Listar categorías de bienes (grupo 6)", description = "Retorna categorías activas de bienes con conteo de ítems en catálogo y marca de categoría protegida")
    @GetMapping("/categorias-bienes")
    public ResponseEntity<List<CategoriaBienDTO>> listarCategoriasBienes() {
        log.info("REST: Petición GET /api/parametros/conceptos/categorias-bienes");
        return ResponseEntity.ok(conceptoService.listarCategoriasBienes());
    }

    @Operation(summary = "Crear categoría de bienes (solo ADMIN_UBM)", description = "Registra una nueva categoría en conceptos (grupo_id = 6) con código correlativo automático")
    @PostMapping("/categorias-bienes")
    public ResponseEntity<CategoriaBienDTO> crearCategoriaBien(
            @RequestBody CategoriaBienRequestDTO request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = validarYResolverOperadorUbm(authHeader, request != null ? request.getUsuarioOperador() : null);
        log.info("REST: Petición POST /api/parametros/conceptos/categorias-bienes por operador {}", idOperador);
        String desc = request != null ? request.getDescripcion() : null;
        CategoriaBienDTO creada = conceptoService.crearCategoriaBien(desc, idOperador);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    @Operation(summary = "Actualizar descripción de categoría de bienes (solo ADMIN_UBM)", description = "Actualiza únicamente la descripción de una categoría existente del grupo 6")
    @PutMapping("/categorias-bienes/{conceptoId}")
    public ResponseEntity<CategoriaBienDTO> actualizarCategoriaBien(
            @Parameter(description = "ID del concepto a actualizar", required = true, example = "66")
            @PathVariable Integer conceptoId,
            @RequestBody CategoriaBienRequestDTO request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = validarYResolverOperadorUbm(authHeader, request != null ? request.getUsuarioOperador() : null);
        log.info("REST: Petición PUT /api/parametros/conceptos/categorias-bienes/{} por operador {}", conceptoId, idOperador);
        String desc = request != null ? request.getDescripcion() : null;
        CategoriaBienDTO actualizada = conceptoService.actualizarCategoriaBien(conceptoId, desc, idOperador);
        return ResponseEntity.ok(actualizada);
    }

    @Operation(summary = "Listar tipos de baja patrimonial (grupo 17)", description = "Retorna motivos oficiales de baja activos con conteo de activos asociados")
    @GetMapping("/tipos-baja")
    public ResponseEntity<List<TipoBajaDTO>> listarTiposBaja() {
        log.info("REST: Petición GET /api/parametros/conceptos/tipos-baja");
        return ResponseEntity.ok(conceptoService.listarTiposBaja());
    }

    @Operation(summary = "Crear tipo de baja patrimonial (solo ADMIN_UBM)", description = "Registra un nuevo motivo de baja en conceptos (grupo_id = 17) con código correlativo automático")
    @PostMapping("/tipos-baja")
    public ResponseEntity<TipoBajaDTO> crearTipoBaja(
            @RequestBody CategoriaBienRequestDTO request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = validarYResolverOperadorUbm(authHeader, request != null ? request.getUsuarioOperador() : null);
        log.info("REST: Petición POST /api/parametros/conceptos/tipos-baja por operador {}", idOperador);
        String desc = request != null ? request.getDescripcion() : null;
        TipoBajaDTO creado = conceptoService.crearTipoBaja(desc, idOperador);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }

    @Operation(summary = "Actualizar descripción de tipo de baja patrimonial (solo ADMIN_UBM)", description = "Actualiza únicamente la descripción de un tipo de baja existente del grupo 17")
    @PutMapping("/tipos-baja/{conceptoId}")
    public ResponseEntity<TipoBajaDTO> actualizarTipoBaja(
            @Parameter(description = "ID del concepto de tipo de baja a actualizar", required = true, example = "84")
            @PathVariable Integer conceptoId,
            @RequestBody CategoriaBienRequestDTO request,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = validarYResolverOperadorUbm(authHeader, request != null ? request.getUsuarioOperador() : null);
        log.info("REST: Petición PUT /api/parametros/conceptos/tipos-baja/{} por operador {}", conceptoId, idOperador);
        String desc = request != null ? request.getDescripcion() : null;
        TipoBajaDTO actualizado = conceptoService.actualizarTipoBaja(conceptoId, desc, idOperador);
        return ResponseEntity.ok(actualizado);
    }

    private Integer validarYResolverOperadorUbm(String authHeader, Integer idUsuarioFallback) {
        Integer idTarget = idUsuarioFallback;
        if (authHeader != null && authHeader.startsWith("Bearer ") && jwtService != null) {
            String token = authHeader.substring(7).trim();
            try {
                var claims = jwtService.extraerClaims(token);
                Integer rol = claims.get("rol", Integer.class);
                if (rol != null && rol != 1) {
                    throw new SecurityException(
                            "Acceso denegado: solo el Administrador UBM (Rol 1) puede administrar categorías de bienes.");
                }
                Object idObj = claims.get("idUsuario");
                if (idObj instanceof Number num) {
                    idTarget = num.intValue();
                } else if (idObj != null) {
                    idTarget = Integer.valueOf(idObj.toString());
                }
            } catch (SecurityException se) {
                throw se;
            } catch (Exception ex) {
                log.warn("No se pudo extraer claims JWT en ConceptoController: {}", ex.getMessage());
            }
        }
        return idTarget;
    }
}
