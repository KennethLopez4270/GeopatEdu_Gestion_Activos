package bo.gob.lapaz.geopatedu.inspeccion.controller;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.inspeccion.dto.DiscrepanciasUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.EscaneoLibreResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.PadronAmbienteInspeccionDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.RegistrarInspeccionAmbienteRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResultadoInspeccionAmbienteDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ResumenInspeccionUeDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionRequestDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.ValidarUbicacionResponseDTO;
import bo.gob.lapaz.geopatedu.inspeccion.dto.VerificacionPerimetralHistorialDTO;
import bo.gob.lapaz.geopatedu.inspeccion.service.InspeccionPerimetralService;

import java.util.List;
import bo.gob.lapaz.geopatedu.seguridad.service.JwtService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/inspeccion-perimetral")
@RequiredArgsConstructor
@Tag(name = "Inspección Perimetral GPS", description = "Verificación física georreferenciada con PostGIS sin modificar registros de activos_fijos")
public class InspeccionPerimetralController {

    private final InspeccionPerimetralService inspeccionPerimetralService;
    private final JwtService jwtService;

    @PostMapping("/validar-ubicacion")
    @Operation(summary = "Validar coordenadas GPS contra el polígono del predio escolar (tolerancia 25 m)")
    public ResponseEntity<ValidarUbicacionResponseDTO> validarUbicacion(
            @RequestBody ValidarUbicacionRequestDTO request,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.validarUbicacion(request, idOperador));
    }

    @PostMapping("/escaneo-libre")
    @Operation(summary = "Escaneo libre informativo de bien mueble con verificación perimetral GPS opcional")
    public ResponseEntity<EscaneoLibreResponseDTO> escaneoLibre(
            @RequestBody EscaneoLibreRequestDTO request,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.escaneoLibre(request, idOperador));
    }

    @GetMapping("/ambiente/{idAmbiente}/padron")
    @Operation(summary = "Obtener padrón vigente de activos de un ambiente enriquecido con última verificación GPS")
    public ResponseEntity<PadronAmbienteInspeccionDTO> obtenerPadronAmbiente(
            @PathVariable Integer idAmbiente,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.obtenerPadronAmbiente(idAmbiente, idOperador));
    }

    @PostMapping("/ambiente/{idAmbiente}/registrar-inspeccion")
    @Operation(summary = "Registrar sesión de inspección física por ambiente con detección de bienes desubicados")
    public ResponseEntity<ResultadoInspeccionAmbienteDTO> registrarInspeccionAmbiente(
            @PathVariable Integer idAmbiente,
            @RequestBody RegistrarInspeccionAmbienteRequestDTO request,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.registrarInspeccionAmbiente(idAmbiente, request, idOperador));
    }

    @GetMapping("/resumen-ue/{idUe}")
    @Operation(summary = "Resumen de cobertura y última verificación perimetral para una Unidad Educativa")
    public ResponseEntity<ResumenInspeccionUeDTO> obtenerResumenUe(
            @PathVariable Integer idUe,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.obtenerResumenUe(idUe, idOperador));
    }

    @GetMapping("/discrepancias")
    @Operation(summary = "Registro global de activos hallados fuera de su U.E. o perímetro GPS (UBM global / Colegio acotado)")
    public ResponseEntity<DiscrepanciasUbicacionResponseDTO> listarDiscrepanciasUbicacion(
            @RequestParam(required = false) Integer idUePropietaria,
            @RequestParam(required = false) Integer idEdificioHallazgo,
            @RequestParam(required = false) String tipoDiscrepancia,
            @RequestParam(required = false) String busqueda,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.listarDiscrepanciasUbicacion(
                idUePropietaria, idEdificioHallazgo, tipoDiscrepancia, busqueda, idOperador));
    }

    @GetMapping("/activo/{idActivo}/historial")
    @Operation(summary = "Historial cronológico de verificaciones perimetrales GPS de un activo fijo")
    public ResponseEntity<List<VerificacionPerimetralHistorialDTO>> listarHistorialPorActivo(
            @PathVariable Integer idActivo,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        return ResponseEntity.ok(inspeccionPerimetralService.listarHistorialPorActivo(idActivo, idOperador));
    }

    @GetMapping("/ambiente/{idAmbiente}/constancia-pdf")
    @Operation(summary = "Descargar Constancia de Inspección Perimetral Georreferenciada en PDF (OpenPDF)")
    public ResponseEntity<byte[]> descargarConstanciaPdf(
            @PathVariable Integer idAmbiente,
            @RequestParam(required = false) Integer idUsuario,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader) {
        Integer idOperador = resolverIdUsuario(authHeader, idUsuario);
        byte[] pdf = inspeccionPerimetralService.generarConstanciaPdfAmbiente(idAmbiente, idOperador);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"constancia_inspeccion_ambiente_" + idAmbiente + ".pdf\"")
                .body(pdf);
    }

    private Integer resolverIdUsuario(String authHeader, Integer idUsuarioParam) {
        return OperadorAutenticadoResolver.resolverIdUsuarioEstatico(jwtService, authHeader, idUsuarioParam);
    }
}
