package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.inventario.dto.DotacionActaFirmadaArchivoDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudIncorporacionRepository;
import bo.gob.lapaz.geopatedu.inventario.service.IncorporacionService;
import bo.gob.lapaz.geopatedu.inventario.service.SolicitudDotacionService;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ActaDocumentalDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ArchivoActaPdfDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.ResumenArchivoActasDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.TransferenciaCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.TransferenciaCustodiaRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArchivoActasServiceImpl implements ArchivoActasService {

    public static final String TIPO_DOTACION = "DOTACION";
    public static final String TIPO_RELEVO = "RELEVO_CUSTODIA";
    public static final String TIPO_TRANSFERENCIA = "TRANSFERENCIA_UE";
    public static final String TIPO_BAJA = "BAJA_PATRIMONIAL";
    public static final String TIPO_DECLARACION = "DECLARACION_JURADA";
    public static final String TIPO_INCORPORACION = "INCORPORACION";

    public static final String ESTADO_SELLADA = "SELLADA_RESPALDADA";
    public static final String ESTADO_PENDIENTE = "PENDIENTE_FIRMA_REVISION";
    public static final String ESTADO_OBSERVADA = "OBSERVADA";

    private static final Pattern PATRON_ACTA_INC = Pattern.compile("ACTA-INC-\\d{4}-\\d+");

    private final UsuarioRepository usuarioRepository;
    private final SolicitudDotacionRepository solicitudDotacionRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final TransferenciaCustodiaRepository transferenciaCustodiaRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final DeclaracionJuradaRepository declaracionJuradaRepository;
    private final SolicitudIncorporacionRepository solicitudIncorporacionRepository;

    private final SolicitudDotacionService solicitudDotacionService;
    private final MovimientoTrazabilidadService movimientoTrazabilidadService;
    private final TransferenciaCustodiaService transferenciaCustodiaService;
    private final DeclaracionJuradaService declaracionJuradaService;
    private final IncorporacionService incorporacionService;

    @Override
    @Transactional(readOnly = true)
    public ResumenArchivoActasDTO listarArchivoActas(
            String tipoActo,
            String estadoDocumental,
            Integer idUe,
            Integer gestion,
            String q,
            Integer idUsuarioOperador) {
        validarAccesoArchivoActas(idUsuarioOperador);

        List<SolicitudDotacionRepository.ActaDotacionResumen> dotaciones =
                solicitudDotacionRepository.findResumenesActasDotacion();
        List<RelevoCustodiaRepository.ActaRelevoResumen> relevos =
                relevoCustodiaRepository.findResumenesActasRelevo();
        List<TransferenciaCustodiaRepository.ActaTransferenciaResumen> transferencias =
                transferenciaCustodiaRepository.findResumenesActasTransferencia();
        List<HistorialMovimientoRepository.ActaBajaResumen> bajas =
                historialMovimientoRepository.findResumenesActasBaja();
        List<DeclaracionJuradaRepository.ActaDeclaracionResumen> declaraciones =
                declaracionJuradaRepository.findResumenesActasDeclaracion();
        List<SolicitudIncorporacionRepository.ActaIncorporacionResumen> incorporaciones =
                solicitudIncorporacionRepository.findResumenesActasIncorporacion();

        // Recolectar IDs de usuarios para resolver nombres en 1 sola consulta (sin N+1)
        Set<Integer> idsUsuarios = new HashSet<>();
        if (dotaciones != null) {
            dotaciones.forEach(d -> {
                if (d.getUsuarioDirector() != null) idsUsuarios.add(d.getUsuarioDirector());
                if (d.getUsuarioSolicitante() != null) idsUsuarios.add(d.getUsuarioSolicitante());
            });
        }
        if (bajas != null) {
            bajas.forEach(b -> {
                if (b.getUsuarioEmisor() != null) idsUsuarios.add(b.getUsuarioEmisor());
                if (b.getUsuarioAutorizador() != null) idsUsuarios.add(b.getUsuarioAutorizador());
            });
        }
        if (declaraciones != null) {
            declaraciones.forEach(d -> {
                if (d.getUsuarioDirector() != null) idsUsuarios.add(d.getUsuarioDirector());
            });
        }
        if (incorporaciones != null) {
            incorporaciones.forEach(i -> {
                if (i.getUsuarioDirector() != null) idsUsuarios.add(i.getUsuarioDirector());
            });
        }

        Map<Integer, String> nombresUsuarios = new HashMap<>();
        if (!idsUsuarios.isEmpty()) {
            usuarioRepository.findAllById(idsUsuarios).forEach(u -> {
                if (u != null && u.getIdUsuario() != null) {
                    nombresUsuarios.put(u.getIdUsuario(), formatearNombre(u.getNombres(), u.getApellidos()));
                }
            });
        }

        List<ActaDocumentalDTO> consolidadas = new ArrayList<>();

        if (dotaciones != null) {
            for (SolicitudDotacionRepository.ActaDotacionResumen d : dotaciones) {
                consolidadas.add(mapearDotacion(d, nombresUsuarios));
            }
        }
        if (relevos != null) {
            for (RelevoCustodiaRepository.ActaRelevoResumen r : relevos) {
                consolidadas.add(mapearRelevo(r));
            }
        }
        if (transferencias != null) {
            for (TransferenciaCustodiaRepository.ActaTransferenciaResumen t : transferencias) {
                consolidadas.add(mapearTransferencia(t));
            }
        }
        if (bajas != null) {
            for (HistorialMovimientoRepository.ActaBajaResumen b : bajas) {
                consolidadas.add(mapearBaja(b, nombresUsuarios));
            }
        }
        if (declaraciones != null) {
            for (DeclaracionJuradaRepository.ActaDeclaracionResumen d : declaraciones) {
                consolidadas.add(mapearDeclaracion(d, nombresUsuarios));
            }
        }
        if (incorporaciones != null) {
            for (SolicitudIncorporacionRepository.ActaIncorporacionResumen i : incorporaciones) {
                consolidadas.add(mapearIncorporacion(i, nombresUsuarios));
            }
        }

        // Aplicar filtros opcionales
        String tipoFiltro = normalizarFiltro(tipoActo);
        String estadoFiltro = normalizarFiltro(estadoDocumental);
        String textoFiltro = q != null ? q.trim().toLowerCase(Locale.ROOT) : "";

        List<ActaDocumentalDTO> filtradas = consolidadas.stream()
                .filter(a -> tipoFiltro.isEmpty() || "TODOS".equals(tipoFiltro) || tipoFiltro.equals(a.getTipoActo()))
                .filter(a -> estadoFiltro.isEmpty() || "TODOS".equals(estadoFiltro)
                        || estadoFiltro.equals(a.getEstadoDocumental()))
                .filter(a -> idUe == null
                        || Objects.equals(a.getIdUe(), idUe)
                        || Objects.equals(a.getIdUeOrigen(), idUe)
                        || Objects.equals(a.getIdUeDestino(), idUe))
                .filter(a -> gestion == null || Objects.equals(a.getGestion(), gestion))
                .filter(a -> textoFiltro.isEmpty() || coincideBusqueda(a, textoFiltro))
                .sorted(Comparator
                        .comparing(ActaDocumentalDTO::getFechaActo, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(ActaDocumentalDTO::getIdRegistro, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        int totalSelladas = 0;
        int totalPendientes = 0;
        int totalObservadas = 0;
        Map<String, Integer> conteoPorTipo = new LinkedHashMap<>();
        conteoPorTipo.put(TIPO_DOTACION, 0);
        conteoPorTipo.put(TIPO_RELEVO, 0);
        conteoPorTipo.put(TIPO_TRANSFERENCIA, 0);
        conteoPorTipo.put(TIPO_BAJA, 0);
        conteoPorTipo.put(TIPO_DECLARACION, 0);
        conteoPorTipo.put(TIPO_INCORPORACION, 0);

        for (ActaDocumentalDTO acta : filtradas) {
            conteoPorTipo.merge(acta.getTipoActo(), 1, Integer::sum);
            if (ESTADO_SELLADA.equals(acta.getEstadoDocumental())) {
                totalSelladas++;
            } else if (ESTADO_OBSERVADA.equals(acta.getEstadoDocumental())) {
                totalObservadas++;
            } else {
                totalPendientes++;
            }
        }

        return ResumenArchivoActasDTO.builder()
                .totalActas(filtradas.size())
                .totalSelladasRespaldadas(totalSelladas)
                .totalPendientesFirmaRevision(totalPendientes)
                .totalObservadas(totalObservadas)
                .conteoPorTipo(conteoPorTipo)
                .actas(filtradas)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ArchivoActaPdfDTO obtenerPdfActa(
            String tipoActo,
            Integer idRegistro,
            String variante,
            Integer idUsuarioOperador) {
        validarAccesoArchivoActas(idUsuarioOperador);

        if (tipoActo == null || tipoActo.isBlank() || idRegistro == null) {
            throw new IllegalArgumentException("Debe especificar el tipo de acto y el ID de registro.");
        }

        String tipoNorm = tipoActo.trim().toUpperCase(Locale.ROOT);
        String varianteNorm = (variante == null || variante.isBlank())
                ? "FIRMADO"
                : variante.trim().toUpperCase(Locale.ROOT);
        if (!"FIRMADO".equals(varianteNorm) && !"OFICIAL".equals(varianteNorm)) {
            throw new IllegalArgumentException("Variante de PDF no válida: " + variante + ". Use FIRMADO u OFICIAL.");
        }

        return switch (tipoNorm) {
            case TIPO_DOTACION -> obtenerPdfDotacion(idRegistro, varianteNorm, idUsuarioOperador);
            case TIPO_RELEVO -> obtenerPdfRelevo(idRegistro, varianteNorm);
            case TIPO_TRANSFERENCIA -> obtenerPdfTransferencia(idRegistro, varianteNorm, idUsuarioOperador);
            case TIPO_BAJA -> obtenerPdfBaja(idRegistro, varianteNorm);
            case TIPO_DECLARACION -> obtenerPdfDeclaracion(idRegistro, varianteNorm);
            case TIPO_INCORPORACION -> obtenerPdfIncorporacion(idRegistro, varianteNorm);
            default -> throw new IllegalArgumentException("Tipo de acto documental no soportado: " + tipoActo);
        };
    }

    private void validarAccesoArchivoActas(Integer idUsuarioOperador) {
        if (idUsuarioOperador == null) {
            throw new SecurityException(
                    "Acceso denegado: debe autenticarse como Administrador UBM (Rol 1) o Técnico DME (Rol 3).");
        }
        Usuario operador = usuarioRepository.findById(idUsuarioOperador).orElse(null);
        if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException("Acceso denegado: operador no encontrado o inactivo.");
        }
        Integer rol = operador.getRol();
        if (!Objects.equals(rol, 1) && !Objects.equals(rol, 3)) {
            throw new SecurityException(
                    "Acceso denegado: el Archivo Central de Actas es exclusivo para UBM (Rol 1) y DME (Rol 3).");
        }
    }

    private ArchivoActaPdfDTO obtenerPdfDotacion(Integer idRegistro, String variante, Integer idOperador) {
        SolicitudDotacion dot = solicitudDotacionRepository.findById(idRegistro)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Dotación no encontrada con ID: " + idRegistro));
        String codigo = resolverCodigoDotacion(dot.getNumeroActaAsignacion(), dot.getIdSolicitudDotacion(),
                dot.getFechaDictamen() != null ? dot.getFechaDictamen() : dot.getFechaSolicitud());

        if ("FIRMADO".equals(variante)) {
            DotacionActaFirmadaArchivoDTO archivo = solicitudDotacionService.obtenerActaFirmada(idRegistro, idOperador);
            if (archivo == null || archivo.getContenido() == null || archivo.getContenido().length == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un PDF firmado cargado para la dotación " + codigo + ".");
            }
            return ArchivoActaPdfDTO.builder()
                    .bytes(archivo.getContenido())
                    .nombreArchivo(sanitizarNombreArchivo(codigo + "-firmado.pdf"))
                    .contentType(archivo.getContentType() != null ? archivo.getContentType() : "application/pdf")
                    .build();
        }

        byte[] pdf = solicitudDotacionService.generarPdfActaDotacion(idRegistro, idOperador);
        return construirRespuestaPdf(pdf, codigo + ".pdf");
    }

    private ArchivoActaPdfDTO obtenerPdfRelevo(Integer idRegistro, String variante) {
        RelevoCustodia relevo = relevoCustodiaRepository.findById(idRegistro)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Relevo de custodia no encontrado con ID: " + idRegistro));
        int gestion = resolverGestion(relevo.getFechaResolucionAprobacion() != null
                ? relevo.getFechaResolucionAprobacion()
                : relevo.getFechaInicioProceso());
        String codigo = String.format("ACTA-REL-%d-%04d", gestion, relevo.getIdRelevo());

        if ("FIRMADO".equals(variante)) {
            byte[] pdfFirmado = relevo.getDocumentoActa();
            if (pdfFirmado == null || pdfFirmado.length == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un PDF firmado cargado para el relevo " + codigo + ".");
            }
            return construirRespuestaPdf(pdfFirmado, codigo + "-firmado.pdf");
        }

        byte[] pdfOficial = movimientoTrazabilidadService.generarActaConformidadPdfRelevo(idRegistro);
        return construirRespuestaPdf(pdfOficial, codigo + ".pdf");
    }

    private ArchivoActaPdfDTO obtenerPdfTransferencia(Integer idRegistro, String variante, Integer idOperador) {
        TransferenciaCustodia trf = transferenciaCustodiaRepository.findById(idRegistro)
                .filter(t -> !Boolean.TRUE.equals(t.getMarcaBaja()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Transferencia entre U.E. no encontrada con ID: " + idRegistro));
        String codigo = trf.getCodigoActa() != null && !trf.getCodigoActa().isBlank()
                ? trf.getCodigoActa()
                : "TRF-" + idRegistro;

        if ("FIRMADO".equals(variante)) {
            byte[] pdfFirmado = transferenciaCustodiaService.descargarActaFirmada(idRegistro, idOperador);
            if (pdfFirmado == null || pdfFirmado.length == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un PDF firmado cargado para la transferencia " + codigo + ".");
            }
            return construirRespuestaPdf(pdfFirmado, codigo + "-firmado.pdf");
        }

        byte[] pdfOficial = transferenciaCustodiaService.generarActaPdf(idRegistro, idOperador);
        return construirRespuestaPdf(pdfOficial, codigo + ".pdf");
    }

    private ArchivoActaPdfDTO obtenerPdfBaja(Integer idRegistro, String variante) {
        HistorialMovimiento mov = historialMovimientoRepository.findById(idRegistro)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Registro de baja patrimonial no encontrado con ID: " + idRegistro));
        String codigo = resolverCodigoBaja(mov.getNroResolucionRespaldo(), mov.getIdMovimiento(),
                mov.getFechaAutorizacion() != null ? mov.getFechaAutorizacion() : mov.getFechaHoraMovimiento());

        if ("FIRMADO".equals(variante)) {
            byte[] pdfFirmado = mov.getDocumentoRespaldoSellado();
            if (pdfFirmado == null || pdfFirmado.length == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un PDF firmado cargado para la baja " + codigo + ".");
            }
            return construirRespuestaPdf(pdfFirmado, codigo + "-firmado.pdf");
        }

        byte[] pdfOficial = movimientoTrazabilidadService.generarActaOficialBajaPdf(idRegistro);
        return construirRespuestaPdf(pdfOficial, codigo + ".pdf");
    }

    private ArchivoActaPdfDTO obtenerPdfDeclaracion(Integer idRegistro, String variante) {
        DeclaracionJurada decl = declaracionJuradaRepository.findById(idRegistro)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Declaración jurada no encontrada con ID: " + idRegistro));
        String sie = decl.getUnidadEducativa() != null ? decl.getUnidadEducativa().getCodigoSieAcademico() : null;
        String codigo = resolverCodigoDeclaracion(decl.getGestion(), sie, decl.getIdDeclaracion());

        if ("FIRMADO".equals(variante)) {
            byte[] pdfFirmado = decl.getDocumentoSellado();
            if (pdfFirmado == null || pdfFirmado.length == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un PDF firmado/sellado cargado para la declaración " + codigo + ".");
            }
            return construirRespuestaPdf(pdfFirmado, codigo + "-firmado.pdf");
        }

        byte[] pdfOficial = declaracionJuradaService.descargarPdfCartaCierre(idRegistro);
        return construirRespuestaPdf(pdfOficial, codigo + ".pdf");
    }

    private ArchivoActaPdfDTO obtenerPdfIncorporacion(Integer idRegistro, String variante) {
        SolicitudIncorporacion inc = solicitudIncorporacionRepository.findById(idRegistro)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Solicitud de incorporación no encontrada con ID: " + idRegistro));
        String codigo = resolverCodigoIncorporacion(inc.getObservacion(), inc.getIdSolicitudInc(), inc.getFechaRegistro());

        if ("FIRMADO".equals(variante)) {
            byte[] pdfRespaldo = incorporacionService.obtenerDocumentoRespaldo(idRegistro);
            if (pdfRespaldo == null || pdfRespaldo.length == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "No existe un PDF de respaldo cargado para la incorporación " + codigo + ".");
            }
            return construirRespuestaPdf(pdfRespaldo, codigo + "-respaldo.pdf");
        }

        byte[] pdfOficial = incorporacionService.generarPdfActaOficial(idRegistro);
        return construirRespuestaPdf(pdfOficial, codigo + ".pdf");
    }

    private ArchivoActaPdfDTO construirRespuestaPdf(byte[] bytes, String nombreArchivo) {
        if (bytes == null || bytes.length == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El documento PDF solicitado está vacío.");
        }
        return ArchivoActaPdfDTO.builder()
                .bytes(bytes)
                .nombreArchivo(sanitizarNombreArchivo(nombreArchivo))
                .contentType("application/pdf")
                .build();
    }

    private ActaDocumentalDTO mapearDotacion(
            SolicitudDotacionRepository.ActaDotacionResumen d,
            Map<Integer, String> nombresUsuarios) {
        LocalDateTime fecha = d.getFechaRecepcionDirector() != null ? d.getFechaRecepcionDirector()
                : (d.getFechaDictamen() != null ? d.getFechaDictamen() : d.getFechaSolicitud());
        Integer estadoFlujo = d.getEstadoFlujo();
        String estadoDoc;
        String estadoDetalle;
        if (Objects.equals(estadoFlujo, 7)) {
            estadoDoc = ESTADO_SELLADA;
            estadoDetalle = "Concluida y Consolidada por UBM";
        } else if (Objects.equals(estadoFlujo, 6)) {
            estadoDoc = ESTADO_OBSERVADA;
            estadoDetalle = "Acta Observada por UBM";
        } else if (Objects.equals(estadoFlujo, 5)) {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Acta Firmada en Validación UBM";
        } else {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Acta Emitida — Pendiente Firma Director";
        }

        String responsable = resolverNombreUsuario(
                d.getUsuarioDirector() != null ? d.getUsuarioDirector() : d.getUsuarioSolicitante(),
                nombresUsuarios);
        String codigo = resolverCodigoDotacion(d.getNumeroActaAsignacion(), d.getIdSolicitudDotacion(), fecha);
        boolean tieneFirmado = d.getTienePdfFirmado();
        boolean tieneOficial = true;

        return ActaDocumentalDTO.builder()
                .idRegistro(d.getIdSolicitudDotacion())
                .tipoActo(TIPO_DOTACION)
                .tipoActoEtiqueta("Dotación Escolar")
                .codigoActa(codigo)
                .fechaActo(fecha)
                .gestion(resolverGestion(fecha))
                .idUe(d.getIdUe())
                .nombreUnidadEducativa(d.getNombreColegio() != null ? d.getNombreColegio() : "Sin U.E.")
                .responsableResumen(responsable)
                .cantidadActivos(d.getCantidad() != null ? d.getCantidad() : 0)
                .estadoDocumental(estadoDoc)
                .estadoDetalleEtiqueta(estadoDetalle)
                .tienePdfFirmado(tieneFirmado)
                .tienePdfOficial(tieneOficial)
                .urlPdfFirmado(tieneFirmado ? construirUrlPdf(TIPO_DOTACION, d.getIdSolicitudDotacion(), "FIRMADO") : null)
                .urlPdfOficial(construirUrlPdf(TIPO_DOTACION, d.getIdSolicitudDotacion(), "OFICIAL"))
                .build();
    }

    private ActaDocumentalDTO mapearRelevo(RelevoCustodiaRepository.ActaRelevoResumen r) {
        LocalDateTime fecha = r.getFechaResolucionAprobacion() != null
                ? r.getFechaResolucionAprobacion()
                : r.getFechaInicioProceso();
        int gestion = resolverGestion(fecha);
        String est = r.getEstadoRelevo() != null ? r.getEstadoRelevo().trim().toUpperCase(Locale.ROOT) : "";
        String estadoDoc;
        String estadoDetalle;
        if ("APROBADO_FINAL".equals(est)) {
            estadoDoc = ESTADO_SELLADA;
            estadoDetalle = "Relevo Aprobado y Sellado por UBM";
        } else if ("OBSERVADO_RECHAZADO".equals(est)) {
            estadoDoc = ESTADO_OBSERVADA;
            estadoDetalle = "Relevo Observado por UBM";
        } else if ("EN_VALIDACION_UBM".equals(est)) {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Acta Remitida — En Validación UBM";
        } else {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Pendiente Firma de Directores";
        }

        String sal = formatearNombre(r.getSalienteNombres(), r.getSalienteApellidos());
        String ent = formatearNombre(r.getEntranteNombres(), r.getEntranteApellidos());
        String responsable = (!sal.isEmpty() && !ent.isEmpty())
                ? sal + " → " + ent
                : (!ent.isEmpty() ? ent : (!sal.isEmpty() ? sal : "Sin responsable"));
        String codigo = String.format("ACTA-REL-%d-%04d", gestion, r.getIdRelevo());
        boolean tieneFirmado = r.getTienePdfFirmado();

        return ActaDocumentalDTO.builder()
                .idRegistro(r.getIdRelevo())
                .tipoActo(TIPO_RELEVO)
                .tipoActoEtiqueta("Relevo de Custodia")
                .codigoActa(codigo)
                .fechaActo(fecha)
                .gestion(gestion)
                .idUe(r.getIdUe())
                .nombreUnidadEducativa(r.getNombreColegio() != null ? r.getNombreColegio() : "Sin U.E.")
                .responsableResumen(responsable)
                .cantidadActivos(null)
                .estadoDocumental(estadoDoc)
                .estadoDetalleEtiqueta(estadoDetalle)
                .tienePdfFirmado(tieneFirmado)
                .tienePdfOficial(true)
                .urlPdfFirmado(tieneFirmado ? construirUrlPdf(TIPO_RELEVO, r.getIdRelevo(), "FIRMADO") : null)
                .urlPdfOficial(construirUrlPdf(TIPO_RELEVO, r.getIdRelevo(), "OFICIAL"))
                .build();
    }

    private ActaDocumentalDTO mapearTransferencia(TransferenciaCustodiaRepository.ActaTransferenciaResumen t) {
        LocalDateTime fecha = t.getFechaSubidaActa() != null ? t.getFechaSubidaActa() : t.getFechaCreacion();
        String est = t.getEstadoActa() != null ? t.getEstadoActa().trim().toUpperCase(Locale.ROOT) : "";
        String estadoDoc;
        String estadoDetalle;
        if ("RESPALDADA".equals(est)) {
            estadoDoc = ESTADO_SELLADA;
            estadoDetalle = "Respaldada y Validada por UBM";
        } else if ("OBSERVADA_UBM".equals(est)) {
            estadoDoc = ESTADO_OBSERVADA;
            estadoDetalle = "Observada por UBM";
        } else if ("PENDIENTE_REVISION_UBM".equals(est)) {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Pendiente Revisión UBM";
        } else {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Pendiente Firma de Directores";
        }

        String ueOrig = t.getNombreUeOrigen() != null ? t.getNombreUeOrigen() : "U.E. Origen";
        String ueDest = t.getNombreUeDestino() != null ? t.getNombreUeDestino() : "U.E. Destino";
        String dOrig = formatearNombre(t.getDirectorOrigenNombres(), t.getDirectorOrigenApellidos());
        String dDest = formatearNombre(t.getDirectorDestinoNombres(), t.getDirectorDestinoApellidos());
        String responsable = (!dOrig.isEmpty() && !dDest.isEmpty())
                ? dOrig + " → " + dDest
                : (!dDest.isEmpty() ? dDest : (!dOrig.isEmpty() ? dOrig : "Sin responsable"));
        boolean tieneFirmado = t.getTienePdfFirmado();

        return ActaDocumentalDTO.builder()
                .idRegistro(t.getIdTransferencia())
                .tipoActo(TIPO_TRANSFERENCIA)
                .tipoActoEtiqueta("Transferencia entre U.E.")
                .codigoActa(t.getCodigoActa() != null ? t.getCodigoActa() : "TRF-" + t.getIdTransferencia())
                .fechaActo(fecha)
                .gestion(resolverGestion(fecha))
                .idUe(t.getIdUeOrigen())
                .idUeOrigen(t.getIdUeOrigen())
                .idUeDestino(t.getIdUeDestino())
                .nombreUnidadEducativa(ueOrig + " → " + ueDest)
                .responsableResumen(responsable)
                .cantidadActivos(t.getTotalActivos() != null ? t.getTotalActivos() : 0)
                .estadoDocumental(estadoDoc)
                .estadoDetalleEtiqueta(estadoDetalle)
                .tienePdfFirmado(tieneFirmado)
                .tienePdfOficial(true)
                .urlPdfFirmado(tieneFirmado ? construirUrlPdf(TIPO_TRANSFERENCIA, t.getIdTransferencia(), "FIRMADO") : null)
                .urlPdfOficial(construirUrlPdf(TIPO_TRANSFERENCIA, t.getIdTransferencia(), "OFICIAL"))
                .build();
    }

    private ActaDocumentalDTO mapearBaja(
            HistorialMovimientoRepository.ActaBajaResumen b,
            Map<Integer, String> nombresUsuarios) {
        LocalDateTime fecha = b.getFechaAutorizacion() != null ? b.getFechaAutorizacion() : b.getFechaHoraMovimiento();
        Integer est = b.getEstadoMovimiento();
        String estadoDoc;
        String estadoDetalle;
        if (Objects.equals(est, 4) || Boolean.TRUE.equals(b.getEstaSellado())) {
            estadoDoc = ESTADO_SELLADA;
            estadoDetalle = "Baja Ejecutada y Sellada por UBM";
        } else if (Objects.equals(est, 5)) {
            estadoDoc = ESTADO_OBSERVADA;
            estadoDetalle = "Baja Observada por UBM";
        } else if (Objects.equals(est, 9)) {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Pendiente Contrafirma UBM";
        } else {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Pendiente Firma Director";
        }

        Integer idUe = b.getIdUeActivo() != null ? b.getIdUeActivo() : b.getIdUeOrigen();
        String nombreUe = b.getNombreUeActivo() != null ? b.getNombreUeActivo()
                : (b.getNombreUeOrigen() != null ? b.getNombreUeOrigen() : "Sin U.E.");
        String responsable = resolverNombreUsuario(
                b.getUsuarioEmisor() != null ? b.getUsuarioEmisor() : b.getUsuarioAutorizador(),
                nombresUsuarios);
        String codigo = resolverCodigoBaja(b.getNroResolucionRespaldo(), b.getIdMovimiento(), fecha);
        boolean tieneFirmado = b.getTienePdfFirmado();
        boolean tieneOficial = Objects.equals(est, 4) || Objects.equals(est, 8) || Objects.equals(est, 9);

        return ActaDocumentalDTO.builder()
                .idRegistro(b.getIdMovimiento())
                .tipoActo(TIPO_BAJA)
                .tipoActoEtiqueta("Baja Patrimonial")
                .codigoActa(codigo)
                .fechaActo(fecha)
                .gestion(resolverGestion(fecha))
                .idUe(idUe)
                .nombreUnidadEducativa(nombreUe)
                .responsableResumen(responsable)
                .cantidadActivos(1)
                .estadoDocumental(estadoDoc)
                .estadoDetalleEtiqueta(estadoDetalle)
                .tienePdfFirmado(tieneFirmado)
                .tienePdfOficial(tieneOficial)
                .urlPdfFirmado(tieneFirmado ? construirUrlPdf(TIPO_BAJA, b.getIdMovimiento(), "FIRMADO") : null)
                .urlPdfOficial(tieneOficial ? construirUrlPdf(TIPO_BAJA, b.getIdMovimiento(), "OFICIAL") : null)
                .build();
    }

    private ActaDocumentalDTO mapearDeclaracion(
            DeclaracionJuradaRepository.ActaDeclaracionResumen d,
            Map<Integer, String> nombresUsuarios) {
        LocalDateTime fecha = d.getFechaSellado() != null ? d.getFechaSellado() : d.getFechaFirmaDigital();
        Integer est = d.getEstadoDeclaracion();
        String estadoDoc;
        String estadoDetalle;
        if (Objects.equals(est, 4) || Boolean.TRUE.equals(d.getEstaSellado())) {
            estadoDoc = ESTADO_SELLADA;
            estadoDetalle = "Sellada Definitiva por UBM";
        } else if (Objects.equals(est, 5)) {
            estadoDoc = ESTADO_OBSERVADA;
            estadoDetalle = "Observada por UBM";
        } else if (Objects.equals(est, 3)) {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Enviada — Pendiente Contrafirma UBM";
        } else {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Borrador — Pendiente Firma Director";
        }

        String codigo = resolverCodigoDeclaracion(d.getGestion(), d.getCodigoSie(), d.getIdDeclaracion());
        String responsable = resolverNombreUsuario(d.getUsuarioDirector(), nombresUsuarios);
        boolean tieneFirmado = d.getTienePdfFirmado();

        return ActaDocumentalDTO.builder()
                .idRegistro(d.getIdDeclaracion())
                .tipoActo(TIPO_DECLARACION)
                .tipoActoEtiqueta("Declaración Jurada Anual")
                .codigoActa(codigo)
                .fechaActo(fecha)
                .gestion(d.getGestion() != null ? d.getGestion() : resolverGestion(fecha))
                .idUe(d.getIdUe())
                .nombreUnidadEducativa(d.getNombreColegio() != null ? d.getNombreColegio() : "Sin U.E.")
                .responsableResumen(responsable)
                .cantidadActivos(d.getTotalActivosValidados() != null ? d.getTotalActivosValidados() : 0)
                .estadoDocumental(estadoDoc)
                .estadoDetalleEtiqueta(estadoDetalle)
                .tienePdfFirmado(tieneFirmado)
                .tienePdfOficial(true)
                .urlPdfFirmado(tieneFirmado ? construirUrlPdf(TIPO_DECLARACION, d.getIdDeclaracion(), "FIRMADO") : null)
                .urlPdfOficial(construirUrlPdf(TIPO_DECLARACION, d.getIdDeclaracion(), "OFICIAL"))
                .build();
    }

    private ActaDocumentalDTO mapearIncorporacion(
            SolicitudIncorporacionRepository.ActaIncorporacionResumen i,
            Map<Integer, String> nombresUsuarios) {
        LocalDateTime fecha = i.getFechaRegistro();
        Integer est = i.getEstadoTramite();
        String estadoDoc;
        String estadoDetalle;
        if (Objects.equals(est, 2)) {
            estadoDoc = ESTADO_SELLADA;
            estadoDetalle = "Aprobada e Incorporada por UBM";
        } else if (Objects.equals(est, 3)) {
            estadoDoc = ESTADO_OBSERVADA;
            estadoDetalle = "Observada por UBM";
        } else {
            estadoDoc = ESTADO_PENDIENTE;
            estadoDetalle = "Pendiente Revisión y Codificación UBM";
        }

        String codigo = resolverCodigoIncorporacion(i.getObservacion(), i.getIdSolicitudInc(), fecha);
        String responsable = resolverNombreUsuario(i.getUsuarioDirector(), nombresUsuarios);
        boolean tieneFirmado = i.getTienePdfFirmado();
        boolean tieneOficial = Objects.equals(est, 2);

        return ActaDocumentalDTO.builder()
                .idRegistro(i.getIdSolicitudInc())
                .tipoActo(TIPO_INCORPORACION)
                .tipoActoEtiqueta("Incorporación")
                .codigoActa(codigo)
                .fechaActo(fecha)
                .gestion(resolverGestion(fecha))
                .idUe(i.getIdUe())
                .nombreUnidadEducativa(i.getNombreColegio() != null ? i.getNombreColegio() : "Sin U.E.")
                .responsableResumen(responsable)
                .cantidadActivos(i.getCantidadActivos() != null ? i.getCantidadActivos().intValue() : 0)
                .estadoDocumental(estadoDoc)
                .estadoDetalleEtiqueta(estadoDetalle)
                .tienePdfFirmado(tieneFirmado)
                .tienePdfOficial(tieneOficial)
                .urlPdfFirmado(tieneFirmado ? construirUrlPdf(TIPO_INCORPORACION, i.getIdSolicitudInc(), "FIRMADO") : null)
                .urlPdfOficial(tieneOficial ? construirUrlPdf(TIPO_INCORPORACION, i.getIdSolicitudInc(), "OFICIAL") : null)
                .build();
    }

    private boolean coincideBusqueda(ActaDocumentalDTO acta, String q) {
        return contiene(acta.getCodigoActa(), q)
                || contiene(acta.getNombreUnidadEducativa(), q)
                || contiene(acta.getResponsableResumen(), q)
                || contiene(acta.getTipoActoEtiqueta(), q)
                || contiene(acta.getEstadoDetalleEtiqueta(), q);
    }

    private boolean contiene(String campo, String q) {
        return campo != null && campo.toLowerCase(Locale.ROOT).contains(q);
    }

    private String normalizarFiltro(String valor) {
        return valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
    }

    private int resolverGestion(LocalDateTime fecha) {
        return fecha != null ? fecha.getYear() : Year.now().getValue();
    }

    private String construirUrlPdf(String tipoActo, Integer idRegistro, String variante) {
        return "/api/archivo-actas/" + tipoActo + "/" + idRegistro + "/pdf?variante=" + variante;
    }

    private String resolverNombreUsuario(Integer idUsuario, Map<Integer, String> nombresUsuarios) {
        if (idUsuario == null) {
            return "Sin responsable";
        }
        String nombre = nombresUsuarios.get(idUsuario);
        return (nombre != null && !nombre.isBlank()) ? nombre : "Usuario #" + idUsuario;
    }

    private String formatearNombre(String nombres, String apellidos) {
        String n = nombres != null ? nombres.trim() : "";
        String a = apellidos != null ? apellidos.trim() : "";
        return (n + " " + a).trim();
    }

    private String resolverCodigoDotacion(String numeroActa, Integer id, LocalDateTime fecha) {
        if (numeroActa != null && !numeroActa.isBlank()) {
            return numeroActa.trim();
        }
        return String.format("ACTA-DOT-%d-%05d", resolverGestion(fecha), id != null ? id : 0);
    }

    private String resolverCodigoBaja(String nroResolucion, Integer id, LocalDateTime fecha) {
        if (nroResolucion != null && !nroResolucion.isBlank()) {
            return nroResolucion.trim();
        }
        return String.format("ACTA-BAJ-%d-%05d", resolverGestion(fecha), id != null ? id : 0);
    }

    private String resolverCodigoDeclaracion(Integer gestion, String sie, Integer id) {
        int anio = gestion != null ? gestion : Year.now().getValue();
        String sieLimpio = (sie != null && !sie.isBlank()) ? sie.trim() : "ID" + id;
        return "DJ-" + anio + "-" + sieLimpio + "-" + id;
    }

    private String resolverCodigoIncorporacion(String observacion, Integer id, LocalDateTime fecha) {
        if (observacion != null && !observacion.isBlank()) {
            Matcher m = PATRON_ACTA_INC.matcher(observacion);
            if (m.find()) {
                return m.group();
            }
        }
        return String.format("ACTA-INC-%d-%05d", resolverGestion(fecha), id != null ? id : 0);
    }

    private String sanitizarNombreArchivo(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return "acta-documental.pdf";
        }
        return nombre.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
