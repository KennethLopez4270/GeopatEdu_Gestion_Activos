package bo.gob.lapaz.geopatedu.infraestructura.controller;

import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionRequestDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.EjecutarReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.HistorialAsignacionDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ReasignacionFilaDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.UnidadReasignacionInfoDTO;
import bo.gob.lapaz.geopatedu.infraestructura.dto.ValidacionReasignacionResponseDTO;
import bo.gob.lapaz.geopatedu.infraestructura.service.ReasignacionDirectoresService;
import bo.gob.lapaz.geopatedu.seguridad.dto.UsuarioDTO;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/ubm/reasignacion-directores")
@Tag(name = "UBM - Reasignación Masiva de Directores", description = "Gestión masiva de rotación y asignación de directores escolares por archivo o interfaz")
@RequiredArgsConstructor
public class ReasignacionDirectoresController {

    private final ReasignacionDirectoresService reasignacionDirectoresService;
    private final JwtService jwtService;

    @GetMapping("/unidades")
    @Operation(summary = "Listar Unidades Educativas con directores actuales para reasignación", description = "Retorna el listado de colegios con su director titular actual y estado de relevos")
    public ResponseEntity<List<UnidadReasignacionInfoDTO>> listarUnidades() {
        log.info("REST: Consultando unidades educativas para reasignación");
        return ResponseEntity.ok(reasignacionDirectoresService.listarUnidadesParaReasignacion());
    }

    @GetMapping("/directores-disponibles")
    @Operation(summary = "Listar directores escolares activos disponibles", description = "Retorna los funcionarios con Rol 4 para los selectores de reasignación")
    public ResponseEntity<List<UsuarioDTO>> listarDirectoresDisponibles() {
        log.info("REST: Consultando directores disponibles");
        return ResponseEntity.ok(reasignacionDirectoresService.listarDirectoresDisponibles());
    }

    @GetMapping("/plantilla-csv")
    @Operation(summary = "Descargar plantilla CSV para reasignación masiva", description = "Descarga archivo CSV delimitado con columnas codigo_sie y ci_director_nuevo")
    public ResponseEntity<byte[]> descargarPlantillaCsv() {
        byte[] bytes = reasignacionDirectoresService.generarPlantillaCsv();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"plantilla_reasignacion_directores.csv\"")
                .body(bytes);
    }

    @GetMapping("/plantilla-xlsx")
    @Operation(summary = "Descargar plantilla Excel (XLSX) para reasignación masiva", description = "Descarga libro Excel XLSX con formato oficial GAMLP")
    public ResponseEntity<byte[]> descargarPlantillaXlsx() {
        byte[] bytes = reasignacionDirectoresService.generarPlantillaXlsx();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"plantilla_reasignacion_directores.xlsx\"")
                .body(bytes);
    }

    @PostMapping(value = "/validar-archivo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Cargar y validar archivo CSV o XLSX de reasignación", description = "Analiza el archivo, detecta inconsistencias, cambios cruzados y semáforos")
    public ResponseEntity<ValidacionReasignacionResponseDTO> validarArchivo(
            @Parameter(description = "Archivo .csv o .xlsx con columnas codigo_sie y ci_director_nuevo")
            @RequestPart("archivo") MultipartFile archivo,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Validando archivo de reasignación: {}", archivo.getOriginalFilename());
        validarRolDmeDesdeToken(authHeader);
        ValidacionReasignacionResponseDTO resultado = reasignacionDirectoresService.parsearYValidarArchivo(archivo);
        return ResponseEntity.ok(resultado);
    }

    @PostMapping("/validar")
    @Operation(summary = "Validar lote de reasignaciones desde la interfaz", description = "Valida un listado JSON de filas seleccionadas manualmente en la tabla")
    public ResponseEntity<ValidacionReasignacionResponseDTO> validarLote(
            @RequestBody List<ReasignacionFilaDTO> filas,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Validando lote manual de {} filas", filas != null ? filas.size() : 0);
        validarRolDmeDesdeToken(authHeader);
        ValidacionReasignacionResponseDTO resultado = reasignacionDirectoresService.validarMasivo(filas);
        return ResponseEntity.ok(resultado);
    }

    @PostMapping("/ejecutar")
    @Operation(summary = "Ejecutar la reasignación en lote de forma atómica", description = "Aplica los cambios en PostgreSQL, genera relevos automáticos y bitácora")
    public ResponseEntity<EjecutarReasignacionResponseDTO> ejecutarReasignacion(
            @RequestBody EjecutarReasignacionRequestDTO dto,
            @Parameter(description = "ID del usuario ejecutor (opcional si se envía Bearer token)")
            @RequestParam(required = false) Integer idUsuarioUbm,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        log.info("REST: Ejecutando reasignación en lote");

        Integer idTarget = idUsuarioUbm;
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                var claims = jwtService.extraerClaims(token);
                Integer rol = claims.get("rol", Integer.class);
                if (rol != null && rol != 3) {
                    throw new SecurityException("Operación no autorizada: Solo el Director de Mantenimiento Edilicio - DME (Rol 3) tiene autorización para ejecutar reasignaciones de directores");
                }
                if (idTarget == null) {
                    Object idObj = claims.get("idUsuario");
                    if (idObj instanceof Number num) {
                        idTarget = num.intValue();
                    } else if (idObj != null) {
                        idTarget = Integer.parseInt(idObj.toString());
                    }
                }
            } catch (SecurityException se) {
                throw se;
            } catch (Exception e) {
                log.warn("No se pudo extraer idUsuario del token JWT: {}", e.getMessage());
            }
        }

        if (idTarget == null) {
            idTarget = 3; // Fallback al Director DME principal en dev/test
        }

        EjecutarReasignacionResponseDTO resultado = reasignacionDirectoresService.ejecutarReasignacion(dto, idTarget);
        return ResponseEntity.status(HttpStatus.OK).body(resultado);
    }

    private void validarRolDmeDesdeToken(String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = authHeader.substring(7);
                var claims = jwtService.extraerClaims(token);
                Integer rol = claims.get("rol", Integer.class);
                if (rol != null && rol != 3) {
                    throw new SecurityException("Operación no autorizada: Solo el Director de Mantenimiento Edilicio - DME (Rol 3) tiene autorización para gestionar reasignaciones de directores");
                }
            } catch (SecurityException se) {
                throw se;
            } catch (Exception e) {
                log.warn("No se pudo validar rol desde token JWT: {}", e.getMessage());
            }
        }
    }

    @GetMapping("/historial")
    @Operation(summary = "Listar historial de reasignaciones directivas", description = "Retorna la bitácora histórica de todas las rotaciones directivas realizadas")
    public ResponseEntity<List<HistorialAsignacionDTO>> listarHistorial() {
        log.info("REST: Consultando historial de reasignaciones directivas");
        return ResponseEntity.ok(reasignacionDirectoresService.listarHistorial());
    }
}
