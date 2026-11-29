package bo.gob.lapaz.geopatedu.trazabilidad.controller;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/reportes")
@Tag(name = "Reportes Oficiales - Centro de Descargas en Tamaño Carta", description = "Generación y descarga de documentos oficiales en formato PDF Carta para gobernanza y fiscalización")
@RequiredArgsConstructor
public class ReporteController {

    private final GeneradorPdfService generadorPdfService;
    private final ActivoFijoRepository activoFijoRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoService catalogoActivoService;

    @GetMapping("/padron-activos-pdf")
    @Operation(summary = "Descargar Padrón Oficial de Activos Fijos en PDF Carta", description = "Genera el padrón consolidado de bienes muebles escolares")
    public ResponseEntity<byte[]> descargarPadronActivosPdf(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Descargando Padrón Oficial de Activos Fijos en PDF para UE: {}", idUe);
        UnidadEducativa ue = (idUe != null && idUe > 0) ? unidadEducativaRepository.findById(idUe).orElse(null) : null;
        List<ActivoFijo> activos = activoFijoRepository.findActivosParaReporte((idUe != null && idUe > 0) ? idUe : null)
                .stream()
                .filter(a -> a != null && !Boolean.TRUE.equals(a.getMarcaBaja()) && !Integer.valueOf(4).equals(a.getEstadoLegal()))
                .toList();
        byte[] pdf = generadorPdfService.generarPdfPadronActivos(ue, activos);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"padron_activos_" + (ue != null ? ue.getCodigoSieAcademico() : "general") + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/acta-custodia-pdf")
    @Operation(summary = "Descargar Acta Oficial de Custodia Patrimonial en PDF Carta", description = "Genera el acta formal de custodia y conformidad directiva")
    public ResponseEntity<byte[]> descargarActaCustodiaPdf(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Descargando Acta Oficial de Custodia en PDF para UE: {}", idUe);
        UnidadEducativa ue = (idUe != null && idUe > 0) ? unidadEducativaRepository.findById(idUe).orElse(null) : null;
        Usuario director = null;
        if (ue != null) {
            List<Usuario> directores = usuarioRepository.findByRolAndUnidadEducativa_IdUeAndMarcaBajaFalse(4, ue.getIdUe());
            if (!directores.isEmpty()) {
                director = directores.get(0);
            }
        }
        List<ActivoFijo> activos = activoFijoRepository.findActivosParaReporte((idUe != null && idUe > 0) ? idUe : null)
                .stream()
                .filter(a -> a != null && !Boolean.TRUE.equals(a.getMarcaBaja()) && !Integer.valueOf(4).equals(a.getEstadoLegal()))
                .toList();
        byte[] pdf = generadorPdfService.generarPdfActaCustodia(ue, director, activos);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"acta_custodia_" + (ue != null ? ue.getCodigoSieAcademico() : "general") + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/bajas-deterioro-pdf")
    @Operation(summary = "Descargar Informe Técnico de Mobiliario en Deterioro y Bajas en PDF Carta", description = "Genera el informe de bienes irreparables, en mal estado o dados de baja")
    public ResponseEntity<byte[]> descargarBajasDeterioroPdf(
            @Parameter(description = "ID de la Unidad Educativa", example = "1")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Descargando Informe Técnico de Bajas y Deterioro en PDF para UE: {}", idUe);
        UnidadEducativa ue = (idUe != null && idUe > 0) ? unidadEducativaRepository.findById(idUe).orElse(null) : null;
        List<ActivoFijo> todos = activoFijoRepository.findActivosParaReporte((idUe != null && idUe > 0) ? idUe : null);
        List<ActivoFijo> deterioradosOBajas = todos.stream()
                .filter(a -> Boolean.TRUE.equals(a.getMarcaBaja())
                        || (a.getEstadoLegal() != null && a.getEstadoLegal() == 3)
                        || (a.getEstadoFisico() != null && a.getEstadoFisico() >= 2)
                        || Boolean.FALSE.equals(a.getEsOperativo()))
                .toList();
        byte[] pdf = generadorPdfService.generarPdfInformeBajasDeterioro(ue, deterioradosOBajas);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"informe_bajas_deterioro_" + (ue != null ? ue.getCodigoSieAcademico() : "general") + ".pdf\"")
                .body(pdf);
    }

    @GetMapping("/infraestructura-sig-pdf/{idSieInfraestructura}")
    @Operation(summary = "Descargar Reporte Técnico SIG de Infraestructura o Unidad Educativa en PDF Carta", description = "Genera el reporte patrimonial por categorías MEFP 2026 y estado operativo del predio o de la U.E. seleccionada")
    public ResponseEntity<byte[]> descargarReporteInfraestructuraSigPdf(
            @Parameter(description = "ID de la infraestructura física (predio)", example = "1")
            @org.springframework.web.bind.annotation.PathVariable Integer idSieInfraestructura,
            @Parameter(description = "ID opcional de la Unidad Educativa seleccionada dentro del predio")
            @RequestParam(required = false) Integer idUe) {
        log.info("REST: Generando Reporte Técnico SIG en PDF para predio ID: {}, idUe: {}", idSieInfraestructura, idUe);
        bo.gob.lapaz.geopatedu.inventario.dto.ResumenInventarioSigPredioDTO resumen =
                catalogoActivoService.obtenerResumenInventarioSigPredio(idSieInfraestructura);
        byte[] pdf = generadorPdfService.generarPdfReporteInfraestructuraSig(resumen, idUe);
        String sufijo = idUe != null ? ("ue_" + idUe) : ("predio_" + resumen.getCodigoSieInfraestructura());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"reporte_sig_" + sufijo + ".pdf\"")
                .body(pdf);
    }
}

