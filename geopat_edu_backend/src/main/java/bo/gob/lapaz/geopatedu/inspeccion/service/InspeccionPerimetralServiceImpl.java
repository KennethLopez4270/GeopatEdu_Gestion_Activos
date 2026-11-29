package bo.gob.lapaz.geopatedu.inspeccion.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.SieInfraestructuraRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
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
import bo.gob.lapaz.geopatedu.inspeccion.entity.VerificacionPerimetral;
import jakarta.persistence.EntityNotFoundException;
import bo.gob.lapaz.geopatedu.inspeccion.repository.VerificacionPerimetralRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.service.CatalogoActivoServiceImpl;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.NotificacionRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.RelevoCustodia;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.sql.DataSource;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InspeccionPerimetralServiceImpl implements InspeccionPerimetralService {

    public static final double TOLERANCIA_PERIMETRO_METROS = 25.0;
    private static final double RADIO_TIERRA_METROS = 6371000.0;
    private static final Set<Integer> ROLES_ESCANEO = Set.of(1, 4, 5, 6);
    private static final Set<Integer> ROLES_CONSULTA = Set.of(1, 3, 4, 5, 6);
    private static final Set<Integer> ROLES_GLOBALES = Set.of(1, 3);
    private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of(
            "PENDIENTE_FIRMA", "EN_VALIDACION_UBM", "OBSERVADO_RECHAZADO");
    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    static final String TITULO_ALERTA_UBICACION = "Alerta de Ubicación: Activo hallado fuera de su U.E.";
    static final String TITULO_ALERTA_UBM_UBICACION = "Alerta UBM: Activo hallado fuera de su U.E.";
    static final String TIPO_DISC_OTRA_UE_EDIFICIO = "OTRA_UE_EDIFICIO";
    static final String TIPO_DISC_AMBIENTE_OTRA_UE = "AMBIENTE_EXCLUSIVO_OTRA_UE";
    static final String TIPO_DISC_FUERA_PERIMETRO = "FUERA_PERIMETRO_GPS";
    public static final String METODO_VERIFICACION_OPTICO = "ESCANEO_OPTICO_CAMARA";
    public static final String LEYENDA_PDF_METODO_OPTICO = "Escaneo óptico de código de barras (cámara) — sin ingreso manual";
    private static final int VENTANA_ANTISPAM_MINUTOS = 10;

    private final VerificacionPerimetralRepository verificacionRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final AmbienteRepository ambienteRepository;
    private final SieInfraestructuraRepository sieInfraestructuraRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final RelevoCustodiaRepository relevoCustodiaRepository;
    private final ConceptoRepository conceptoRepository;
    private final NotificacionService notificacionService;
    private final NotificacionRepository notificacionRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    @Autowired(required = false)
    private DataSource dataSource;

    private volatile Boolean postGisDisponible;

    void setPostGisDisponibleForTest(Boolean disponible) {
        this.postGisDisponible = disponible;
    }

    boolean esPostGisDisponible() {
        Boolean cached = this.postGisDisponible;
        if (cached != null) {
            return cached;
        }
        boolean detectado = false;
        if (this.dataSource != null) {
            try (Connection conn = this.dataSource.getConnection();
                    Statement st = conn.createStatement();
                    ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM pg_extension WHERE extname = 'postgis'")) {
                if (rs.next()) {
                    detectado = rs.getInt(1) > 0;
                }
            } catch (Exception ex) {
                log.debug("Detección PostGIS: extensión no disponible en este motor ({}).", ex.getMessage());
                detectado = false;
            }
        }
        this.postGisDisponible = detectado;
        log.info("Inspección Perimetral GPS: modo espacial activo = {}",
                detectado ? "PostGIS nativo (ST_DWithin/ST_Distance ::geography)"
                        : "Evaluador geométrico Java (Ray-Casting + Haversine al borde)");
        return detectado;
    }

    @Override
    @Transactional(readOnly = true)
    public ValidarUbicacionResponseDTO validarUbicacion(ValidarUbicacionRequestDTO request, Integer idUsuarioOperador) {
        if (request == null || request.getIdSieInfraestructura() == null) {
            throw new IllegalArgumentException("El ID del predio escolar (idSieInfraestructura) es obligatorio.");
        }
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, false);
        SieInfraestructura predio = sieInfraestructuraRepository.findById(request.getIdSieInfraestructura())
                .orElseThrow(() -> new IllegalArgumentException(
                        "Predio escolar no encontrado con ID: " + request.getIdSieInfraestructura()));
        validarAlcanceTerritorial(operador, predio.getIdSieInfraestructura(), null);

        return evaluarUbicacionContraPredio(predio, request.getLatitud(), request.getLongitud(),
                request.getPrecisionGpsM());
    }

    @Override
    @Transactional
    public EscaneoLibreResponseDTO escaneoLibre(EscaneoLibreRequestDTO request, Integer idUsuarioOperador) {
        if (request == null || request.getCodigoPatrimonial() == null || request.getCodigoPatrimonial().isBlank()) {
            throw new IllegalArgumentException("El código patrimonial es obligatorio para el escaneo libre.");
        }
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, true);
        String codigo = request.getCodigoPatrimonial().trim();

        ActivoFijo activo = activoFijoRepository.findByCodigoPatrimonial(codigo)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró ningún activo registrado con el código patrimonial: " + codigo));

        Ambiente amb = activo.getAmbiente();
        SieInfraestructura predio = amb != null ? amb.getSieInfraestructura() : null;
        UnidadEducativa ue = amb != null ? amb.getUnidadEducativa() : null;
        CatalogoBien cat = activo.getCatalogoBien();

        // Validar alcance territorial sobre la U.E., ambiente o edificio desde el que se realiza la inspección,
        // permitiendo detectar bienes de otra U.E./edificio sin hacer rollback.
        Ambiente ambienteInspeccion = null;
        if (request.getIdAmbienteInspeccion() != null) {
            ambienteInspeccion = ambienteRepository.findById(request.getIdAmbienteInspeccion()).orElse(null);
            if (ambienteInspeccion != null && ambienteInspeccion.getSieInfraestructura() != null) {
                boolean esAmbExcl = ambienteInspeccion.getUnidadEducativa() != null
                        && !Objects.equals(ambienteInspeccion.getTipoUso(), 2);
                validarAlcanceTerritorial(
                        operador,
                        ambienteInspeccion.getSieInfraestructura().getIdSieInfraestructura(),
                        ambienteInspeccion.getUnidadEducativa() != null
                                ? ambienteInspeccion.getUnidadEducativa().getIdUe()
                                : null,
                        esAmbExcl);
            }
        }

        UnidadEducativa ueInspeccion = null;
        if (request.getIdUeInspeccion() != null) {
            ueInspeccion = unidadEducativaRepository.findById(request.getIdUeInspeccion())
                    .orElseThrow(() -> new IllegalArgumentException(
                            "Unidad Educativa de inspección no encontrada con ID: " + request.getIdUeInspeccion()));
            Integer idSieUeInsp = ueInspeccion.getSieInfraestructura() != null
                    ? ueInspeccion.getSieInfraestructura().getIdSieInfraestructura()
                    : null;
            validarAlcanceTerritorial(operador, idSieUeInsp, ueInspeccion.getIdUe(), true);
        } else if (ambienteInspeccion != null && ambienteInspeccion.getUnidadEducativa() != null) {
            ueInspeccion = ambienteInspeccion.getUnidadEducativa();
        } else if (operador.getUnidadEducativa() != null) {
            ueInspeccion = operador.getUnidadEducativa();
        }

        SieInfraestructura predioInspeccion = null;
        if (request.getIdSieInfraestructuraInspeccion() != null) {
            predioInspeccion = sieInfraestructuraRepository
                    .findById(request.getIdSieInfraestructuraInspeccion())
                    .orElse(null);
            if (predioInspeccion != null) {
                validarAlcanceTerritorial(operador, predioInspeccion.getIdSieInfraestructura(), null, false);
            }
        } else if (ambienteInspeccion != null && ambienteInspeccion.getSieInfraestructura() != null) {
            predioInspeccion = ambienteInspeccion.getSieInfraestructura();
        } else if (ueInspeccion != null && ueInspeccion.getSieInfraestructura() != null) {
            predioInspeccion = ueInspeccion.getSieInfraestructura();
        } else if (operador.getUnidadEducativa() != null) {
            predioInspeccion = operador.getUnidadEducativa().getSieInfraestructura();
        }

        ValidarUbicacionResponseDTO gps = predio != null
                ? evaluarUbicacionContraPredio(predio, request.getLatitud(), request.getLongitud(),
                        request.getPrecisionGpsM())
                : ValidarUbicacionResponseDTO.builder()
                        .poligonoDisponible(false)
                        .dentroPerimetro(false)
                        .toleranciaMetros(TOLERANCIA_PERIMETRO_METROS)
                        .mensaje("El activo no está vinculado a un predio con polígono registrado.")
                        .build();

        VerificacionPerimetral ultimaPrev = verificacionRepository
                .findFirstByActivo_IdActivoOrderByFechaVerificacionDesc(activo.getIdActivo())
                .orElse(null);

        boolean activoDadoDeBaja = Boolean.TRUE.equals(activo.getMarcaBaja()) || Objects.equals(activo.getEstadoLegal(), 4);
        EvaluacionDiscrepancia evalLibre = evaluarDiscrepanciaUbicacion(
                activo, predioInspeccion, ambienteInspeccion, request.getLatitud(), request.getLongitud(), gps);

        // Determinar U.E. propietaria real del activo y clasificación exacta del hallazgo
        String nombreUePropietaria = ue != null ? ue.getNombreColegio()
                : (predio != null && predio.getUeResponsable() != null
                        ? predio.getUeResponsable().getNombreColegio()
                        : "Ambiente Compartido");
        String sieUePropietaria = ue != null && ue.getCodigoSieAcademico() != null
                ? ue.getCodigoSieAcademico()
                : (predio != null && predio.getCodigoSieInfraestructura() != null
                        ? predio.getCodigoSieInfraestructura()
                        : "S/SIE");
        String nombreUeInspeccionada = ueInspeccion != null ? ueInspeccion.getNombreColegio()
                : (predioInspeccion != null ? predioInspeccion.getNombreEdificio() : "Unidad Educativa inspeccionada");

        boolean esActivoOtraUe = false;
        if (!activoDadoDeBaja) {
            if (ue != null && ueInspeccion != null && !Objects.equals(ue.getIdUe(), ueInspeccion.getIdUe())) {
                esActivoOtraUe = true;
            } else if (!evalLibre.perteneceUe()
                    && ("OTRA_UE_EDIFICIO".equals(evalLibre.tipoDiscrepancia())
                            || "AMBIENTE_EXCLUSIVO_OTRA_UE".equals(evalLibre.tipoDiscrepancia()))) {
                esActivoOtraUe = true;
            }
        }

        boolean esOtroAmbienteMismaUe = !activoDadoDeBaja && !esActivoOtraUe
                && ambienteInspeccion != null && amb != null
                && !Objects.equals(ambienteInspeccion.getIdAmbiente(), amb.getIdAmbiente());

        String tipoHallazgo;
        if (activoDadoDeBaja) {
            tipoHallazgo = "ACTIVO_DADO_DE_BAJA";
        } else if (esActivoOtraUe) {
            tipoHallazgo = "ACTIVO_OTRA_UE";
        } else if (esOtroAmbienteMismaUe) {
            tipoHallazgo = "OTRO_AMBIENTE_MISMA_UE";
        } else {
            tipoHallazgo = "CONFORME";
        }

        // Persistencia automática inmediata por defecto (salvo solicitud explícita registrarVerificacion = false)
        SieInfraestructura predioDestino = predioInspeccion != null ? predioInspeccion : predio;
        boolean debePersistir = !Boolean.FALSE.equals(request.getRegistrarVerificacion()) && predioDestino != null;

        VerificacionPerimetral registrada = null;
        boolean duplicadoReciente = false;
        LocalDateTime ahoraLibre = LocalDateTime.now();
        boolean alertaUbmExtra = false;

        if (debePersistir) {
            java.util.Optional<VerificacionPerimetral> recienteOpt = verificacionRepository
                    .findFirstByActivo_IdActivoAndUsuarioVerificador_IdUsuarioAndSieInfraestructura_IdSieInfraestructuraAndFechaVerificacionAfterOrderByFechaVerificacionDesc(
                            activo.getIdActivo(),
                            operador.getIdUsuario(),
                            predioDestino.getIdSieInfraestructura(),
                            ahoraLibre.minusSeconds(30));

            if (recienteOpt != null && recienteOpt.isPresent()) {
                registrada = recienteOpt.get();
                duplicadoReciente = true;
            } else {
                String observacionAuto = construirObservacionHallazgo(
                        tipoHallazgo, request.getObservacion(), activo.getCodigoPatrimonial(),
                        nombreUePropietaria, sieUePropietaria, nombreUeInspeccionada, amb, ambienteInspeccion);
                boolean perteneceUeFinal = !esActivoOtraUe && evalLibre.perteneceUe();
                String tipoDiscrepanciaFinal = activoDadoDeBaja
                        ? "ACTIVO_DADO_DE_BAJA"
                        : (esActivoOtraUe
                                ? (evalLibre.tipoDiscrepancia() != null ? evalLibre.tipoDiscrepancia() : "OTRA_UE_EDIFICIO")
                                : evalLibre.tipoDiscrepancia());
                Boolean coincideAmbienteFinal = ambienteInspeccion != null
                        ? (!esOtroAmbienteMismaUe && !esActivoOtraUe && !activoDadoDeBaja)
                        : null;
                String lugarHallazgoFinal = (evalLibre.lugarHallazgo() != null && !evalLibre.lugarHallazgo().isBlank())
                        ? evalLibre.lugarHallazgo()
                        : nombreUeInspeccionada;

                VerificacionPerimetral nueva = VerificacionPerimetral.builder()
                        .activo(activo)
                        .sieInfraestructura(predioDestino)
                        .unidadEducativaContexto(ueInspeccion != null ? ueInspeccion : (ue != null ? ue : operador.getUnidadEducativa()))
                        .ambienteEscaneado(ambienteInspeccion)
                        .ambienteRegistrado(amb)
                        .usuarioVerificador(operador)
                        .modoEscaneo(ambienteInspeccion != null ? "AMBIENTE" : "LIBRE")
                        .latitud(request.getLatitud())
                        .longitud(request.getLongitud())
                        .precisionGpsM(request.getPrecisionGpsM())
                        .distanciaPerimetroM(gps.getDistanciaMetros())
                        .dentroPerimetro(Boolean.TRUE.equals(gps.getDentroPerimetro()))
                        .coincideAmbiente(coincideAmbienteFinal)
                        .perteneceUe(perteneceUeFinal)
                        .tipoDiscrepancia(tipoDiscrepanciaFinal)
                        .lugarHallazgo(lugarHallazgoFinal)
                        .observacion(limitarObservacion(observacionAuto))
                        .fechaVerificacion(ahoraLibre)
                        .build();
                registrada = verificacionRepository.save(nueva);

                // Bitácora para hallazgos críticos (otra U.E. o dado de baja)
                if ("ACTIVO_OTRA_UE".equals(tipoHallazgo)) {
                    registrarBitacoraHallazgoInspeccion(
                            operador.getIdUsuario(),
                            "INSPECCION_HALLAZGO_OTRA_UE",
                            registrada != null ? registrada.getIdVerificacion() : activo.getIdActivo(),
                            observacionAuto);
                } else if ("ACTIVO_DADO_DE_BAJA".equals(tipoHallazgo)) {
                    registrarBitacoraHallazgoInspeccion(
                            operador.getIdUsuario(),
                            "INSPECCION_HALLAZGO_BAJA",
                            registrada != null ? registrada.getIdVerificacion() : activo.getIdActivo(),
                            observacionAuto);
                }
            }
        }

        ResultadoAlertaUbicacion alertaUbicacion = (registrada != null && !duplicadoReciente && !"ACTIVO_DADO_DE_BAJA".equals(tipoHallazgo))
                ? emitirAlertasDiscrepancia(activo, evalLibre, operador, ahoraLibre)
                : ResultadoAlertaUbicacion.sinAlerta(evalLibre);

        // Garantizar notificación a UBM sin duplicar si emitirAlertasDiscrepancia ya notificó a Rol 1
        if (registrada != null && !duplicadoReciente && !Boolean.TRUE.equals(alertaUbicacion.alertaUbmEnviada())) {
            String obsNotif = registrada.getObservacion() != null ? registrada.getObservacion() : nombreUeInspeccionada;
            if ("ACTIVO_OTRA_UE".equals(tipoHallazgo)) {
                alertaUbmExtra = notificarUbmHallazgoInspeccion(
                        "Hallazgo de Activo de Otra U.E. — " + activo.getCodigoPatrimonial(),
                        obsNotif + " | Operador: " + formatearNombreUsuario(operador));
            } else if ("ACTIVO_DADO_DE_BAJA".equals(tipoHallazgo)) {
                alertaUbmExtra = notificarUbmHallazgoInspeccion(
                        "Hallazgo Físico de Activo Dado de Baja — " + activo.getCodigoPatrimonial(),
                        obsNotif + " | Operador: " + formatearNombreUsuario(operador));
            }
        }

        boolean alertaUbmFinal = Boolean.TRUE.equals(alertaUbicacion.alertaUbmEnviada()) || alertaUbmExtra;
        String alertaMensaje = construirAlertaMensajeHallazgo(
                tipoHallazgo, duplicadoReciente, nombreUePropietaria, sieUePropietaria, nombreUeInspeccionada, amb);

        VerificacionPerimetral refVerif = registrada != null ? registrada : ultimaPrev;
        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        String nombreCustodio = activoDadoDeBaja
                ? "Sin custodio (Dado de Baja)"
                : resolverNombreUsuario(activo.getUsuarioCustodio());

        return EscaneoLibreResponseDTO.builder()
                .idActivo(activo.getIdActivo())
                .codigoPatrimonial(activo.getCodigoPatrimonial())
                .nombreBien(cat != null ? cat.getNombreBien() : "Bien Mueble")
                .categoria(cat != null ? cat.getCategoria() : null)
                .nombreCategoria(resolverNombreCategoria(cat != null ? cat.getCategoria() : null, mapaCategorias))
                .estadoFisico(activo.getEstadoFisico())
                .nombreEstadoFisico(CatalogoActivoServiceImpl.formatearNombreEstadoFisico(activo.getEstadoFisico()))
                .esOperativo(activo.getEsOperativo())
                .estadoLegal(activo.getEstadoLegal())
                .nombreEstadoLegal(CatalogoActivoServiceImpl.formatearNombreEstadoLegal(activo.getEstadoLegal()))
                .marcaBaja(Boolean.TRUE.equals(activo.getMarcaBaja()))
                .idAmbiente(amb != null ? amb.getIdAmbiente() : null)
                .nombreAmbiente(amb != null ? amb.getNombreAmbiente() : null)
                .tipoUsoAmbiente(amb != null ? amb.getTipoUso() : null)
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreUe(nombreUePropietaria)
                .idSieInfraestructura(predio != null ? predio.getIdSieInfraestructura() : null)
                .nombrePredio(predio != null ? predio.getNombreEdificio() : null)
                .nombreCustodio(nombreCustodio)
                .ultimaFechaVerificacion(refVerif != null ? refVerif.getFechaVerificacion() : null)
                .ultimoDentroPerimetro(refVerif != null ? refVerif.getDentroPerimetro() : null)
                .nombreUltimoVerificador(refVerif != null && refVerif.getUsuarioVerificador() != null
                        ? formatearNombreUsuario(refVerif.getUsuarioVerificador())
                        : null)
                .verificacionRegistrada(registrada != null)
                .idVerificacionRegistrada(registrada != null ? registrada.getIdVerificacion() : null)
                .resultadoGps(gps)
                .perteneceUe(!esActivoOtraUe && evalLibre.perteneceUe())
                .tipoDiscrepancia(activoDadoDeBaja ? "ACTIVO_DADO_DE_BAJA"
                        : (esActivoOtraUe ? (evalLibre.tipoDiscrepancia() != null ? evalLibre.tipoDiscrepancia() : "OTRA_UE_EDIFICIO")
                                : evalLibre.tipoDiscrepancia()))
                .lugarHallazgo(evalLibre.lugarHallazgo() != null ? evalLibre.lugarHallazgo() : nombreUeInspeccionada)
                .alertaUbicacionEnviada(alertaUbicacion.alertaDirectorEnviada())
                .alertaUbmEnviada(alertaUbmFinal)
                .destinatarioAlerta(alertaUbicacion.destinatario())
                .lugarHallazgoResumen(evalLibre.lugarHallazgo() != null ? evalLibre.lugarHallazgo() : nombreUeInspeccionada)
                .tipoHallazgo(tipoHallazgo)
                .esActivoOtraUe(esActivoOtraUe)
                .nombreUePropietaria(nombreUePropietaria)
                .alertaMensaje(alertaMensaje)
                .duplicadoReciente(duplicadoReciente)
                .build();
    }

    private String construirObservacionHallazgo(
            String tipoHallazgo,
            String observacionUsuario,
            String codigoPatrimonial,
            String nombreUePropietaria,
            String sieUePropietaria,
            String nombreUeInspeccionada,
            Ambiente ambRegistrado,
            Ambiente ambEscaneado) {
        String obsBase;
        if ("ACTIVO_OTRA_UE".equals(tipoHallazgo)) {
            obsBase = "HALLAZGO FORÁNEO: Activo perteneciente a " + nombreUePropietaria
                    + " (SIE " + sieUePropietaria + "), detectado en " + nombreUeInspeccionada;
        } else if ("ACTIVO_DADO_DE_BAJA".equals(tipoHallazgo)) {
            obsBase = "HALLAZGO DE BIEN DADO DE BAJA: Activo " + codigoPatrimonial
                    + " detectado físicamente en " + nombreUeInspeccionada;
        } else if ("OTRO_AMBIENTE_MISMA_UE".equals(tipoHallazgo)) {
            String esp = ambRegistrado != null ? ambRegistrado.getNombreAmbiente() : "Ambiente registrado";
            String hall = ambEscaneado != null ? ambEscaneado.getNombreAmbiente() : "Ambiente escaneado";
            obsBase = "Hallazgo en otro ambiente de la misma U.E.: esperado en " + esp + ", hallado en " + hall;
        } else {
            obsBase = "Verificación física conforme en " + nombreUeInspeccionada;
        }
        if (observacionUsuario != null && !observacionUsuario.isBlank()) {
            return obsBase + " | " + observacionUsuario.trim();
        }
        return obsBase;
    }

    private String construirAlertaMensajeHallazgo(
            String tipoHallazgo,
            boolean duplicadoReciente,
            String nombreUePropietaria,
            String sieUePropietaria,
            String nombreUeInspeccionada,
            Ambiente ambRegistrado) {
        if (duplicadoReciente) {
            return "Lectura reciente detectada (últimos 30s): se conserva el registro ya asentado en el historial.";
        }
        return switch (tipoHallazgo) {
            case "ACTIVO_OTRA_UE" -> "HALLAZGO FORÁNEO: Activo perteneciente a " + nombreUePropietaria
                    + " (SIE " + sieUePropietaria + "), detectado en " + nombreUeInspeccionada
                    + ". Este hallazgo ya fue registrado automáticamente en el historial y notificado a la UBM.";
            case "ACTIVO_DADO_DE_BAJA" -> "ALERTA DE BIEN DADO DE BAJA: Este activo figura dado de baja definitiva, pero fue escaneado físicamente. El hallazgo ya quedó registrado automáticamente en el historial y notificado a la UBM.";
            case "OTRO_AMBIENTE_MISMA_UE" -> "Activo de la misma U.E. hallado fuera de su ambiente oficial ("
                    + (ambRegistrado != null ? ambRegistrado.getNombreAmbiente() : "Sin ambiente")
                    + "). Constancia registrada automáticamente en el historial.";
            default -> "Activo verificado y registrado automáticamente en el historial de inspecciones.";
        };
    }

    private void registrarBitacoraHallazgoInspeccion(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario)
                    .accionRealizada(accion)
                    .tablaAfectada("verificaciones_perimetrales")
                    .idRegistroAfectado(idRegistro)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(java.util.UUID.randomUUID().toString())
                    .build());
        } catch (Exception e) {
            log.warn("No se pudo registrar evento {} en bitácora: {}", accion, e.getMessage());
        }
    }

    private boolean notificarUbmHallazgoInspeccion(String titulo, String mensaje) {
        if (notificacionService == null) {
            return false;
        }
        try {
            notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                    .rolDestino(1)
                    .tipoNotificacion(1)
                    .tituloAlerta(titulo)
                    .mensajeAlerta(mensaje)
                    .build());
            return true;
        } catch (Exception e) {
            log.warn("No se pudo notificar a UBM sobre hallazgo en inspección: {}", e.getMessage());
            return false;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public PadronAmbienteInspeccionDTO obtenerPadronAmbiente(Integer idAmbiente, Integer idUsuarioOperador) {
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, false);
        Ambiente ambiente = ambienteRepository.findById(idAmbiente)
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + idAmbiente));
        SieInfraestructura predio = ambiente.getSieInfraestructura();
        UnidadEducativa ue = ambiente.getUnidadEducativa();

        if (predio != null) {
            boolean esExclusivo = ue != null && !Objects.equals(ambiente.getTipoUso(), 2);
            validarAlcanceTerritorial(operador, predio.getIdSieInfraestructura(), ue != null ? ue.getIdUe() : null, esExclusivo);
        }

        List<ActivoFijo> activos = activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente).stream()
                .filter(a -> a != null && !Boolean.TRUE.equals(a.getMarcaBaja()) && !Objects.equals(a.getEstadoLegal(), 4))
                .toList();
        Map<Integer, VerificacionPerimetral> ultimasPorActivo = cargarUltimasVerificaciones(activos);
        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();

        List<PadronAmbienteInspeccionDTO.ActivoPadronInspeccionDTO> items = activos.stream().map(a -> {
            CatalogoBien cat = a.getCatalogoBien();
            VerificacionPerimetral uv = ultimasPorActivo.get(a.getIdActivo());
            return PadronAmbienteInspeccionDTO.ActivoPadronInspeccionDTO.builder()
                    .idActivo(a.getIdActivo())
                    .codigoPatrimonial(a.getCodigoPatrimonial())
                    .nombreBien(cat != null ? cat.getNombreBien() : "Bien Mueble")
                    .categoria(cat != null ? cat.getCategoria() : null)
                    .nombreCategoria(resolverNombreCategoria(cat != null ? cat.getCategoria() : null, mapaCategorias))
                    .estadoFisico(a.getEstadoFisico())
                    .nombreEstadoFisico(CatalogoActivoServiceImpl.formatearNombreEstadoFisico(a.getEstadoFisico()))
                    .esOperativo(a.getEsOperativo())
                    .nombreCustodio(resolverNombreUsuario(a.getUsuarioCustodio()))
                    .ultimaFechaVerificacion(uv != null ? uv.getFechaVerificacion() : null)
                    .ultimoDentroPerimetro(uv != null ? uv.getDentroPerimetro() : null)
                    .nombreUltimoVerificador(uv != null && uv.getUsuarioVerificador() != null
                            ? formatearNombreUsuario(uv.getUsuarioVerificador())
                            : null)
                    .build();
        }).toList();

        return PadronAmbienteInspeccionDTO.builder()
                .idAmbiente(ambiente.getIdAmbiente())
                .nombreAmbiente(ambiente.getNombreAmbiente())
                .tipoUso(ambiente.getTipoUso())
                .idSieInfraestructura(predio != null ? predio.getIdSieInfraestructura() : null)
                .nombrePredio(predio != null ? predio.getNombreEdificio() : null)
                .poligonoWkt(predio != null ? predio.getAreaPoligonoGps() : null)
                .idUe(ue != null ? ue.getIdUe() : null)
                .nombreUe(ue != null ? ue.getNombreColegio() : "Ambiente Compartido")
                .totalActivosEsperados(items.size())
                .activos(items)
                .build();
    }

    @Override
    @Transactional
    public ResultadoInspeccionAmbienteDTO registrarInspeccionAmbiente(
            Integer idAmbiente, RegistrarInspeccionAmbienteRequestDTO request, Integer idUsuarioOperador) {
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, true);
        Ambiente ambiente = ambienteRepository.findById(idAmbiente)
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + idAmbiente));
        SieInfraestructura predio = ambiente.getSieInfraestructura();
        if (predio == null) {
            throw new IllegalArgumentException("El ambiente no está asociado a un predio escolar válido.");
        }
        UnidadEducativa ue = ambiente.getUnidadEducativa();
        boolean esAmbienteExclusivo = ue != null && !Objects.equals(ambiente.getTipoUso(), 2);
        validarAlcanceTerritorial(operador, predio.getIdSieInfraestructura(), ue != null ? ue.getIdUe() : null, esAmbienteExclusivo);

        Double lat = request != null ? request.getLatitud() : null;
        Double lon = request != null ? request.getLongitud() : null;
        Double prec = request != null ? request.getPrecisionGpsM() : null;
        String obs = request != null ? limitarObservacion(request.getObservacion()) : null;

        ValidarUbicacionResponseDTO gps = evaluarUbicacionContraPredio(predio, lat, lon, prec);
        LocalDateTime ahora = LocalDateTime.now();

        List<ActivoFijo> esperados = activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente).stream()
                .filter(a -> a != null && !Boolean.TRUE.equals(a.getMarcaBaja()) && !Objects.equals(a.getEstadoLegal(), 4))
                .toList();
        Map<String, ActivoFijo> mapaEsperados = new LinkedHashMap<>();
        for (ActivoFijo a : esperados) {
            if (a.getCodigoPatrimonial() != null) {
                mapaEsperados.put(a.getCodigoPatrimonial().trim(), a);
            }
        }

        Set<String> codigosUnicos = new LinkedHashSet<>();
        if (request != null && request.getCodigosEscaneados() != null) {
            for (String cod : request.getCodigosEscaneados()) {
                if (cod != null && !cod.isBlank()) {
                    codigosUnicos.add(cod.trim());
                }
            }
        }

        // BLINDAJE ANTI-FRAUDE: validar atómicamente antes de persistir que todos los códigos
        // existan, estén vigentes (marcaBaja == false) y pertenezcan exactamente a idAmbiente.
        for (String cod : codigosUnicos) {
            if (!mapaEsperados.containsKey(cod)) {
                ActivoFijo encontrado = activoFijoRepository.findByCodigoPatrimonial(cod).orElse(null);
                if (encontrado == null) {
                    throw new IllegalArgumentException(
                            "El código patrimonial '" + cod + "' no existe en el padrón oficial y no puede registrarse en el ambiente "
                                    + ambiente.getNombreAmbiente() + ".");
                }
                if (Boolean.TRUE.equals(encontrado.getMarcaBaja())) {
                    throw new IllegalArgumentException(
                            "El código patrimonial '" + cod + "' corresponde a un activo dado de baja y no puede verificarse en el ambiente "
                                    + ambiente.getNombreAmbiente() + ".");
                }
                String ambRegistrado = encontrado.getAmbiente() != null
                        ? encontrado.getAmbiente().getNombreAmbiente()
                        : "sin ambiente asignado";
                throw new IllegalArgumentException(
                        "El código patrimonial '" + cod + "' no pertenece al ambiente inspeccionado ("
                                + ambiente.getNombreAmbiente() + "); figura registrado en: " + ambRegistrado + ".");
            }
        }

        String obsVerificacion = obs != null
                ? limitarObservacion("[" + METODO_VERIFICACION_OPTICO + "] " + obs)
                : "[" + METODO_VERIFICACION_OPTICO + "]";

        Map<Integer, String> mapaCategorias = cargarMapaCategoriasConceptos();
        List<ResultadoInspeccionAmbienteDTO.ItemResultadoDTO> verificadosEnAula = new ArrayList<>();
        List<ResultadoInspeccionAmbienteDTO.ItemResultadoDTO> deOtroAmbiente = new ArrayList<>();
        List<String> noEncontrados = new ArrayList<>();
        Set<Integer> idsVerificadosEnAula = new HashSet<>();
        Map<String, Long> detallePorCategoria = new LinkedHashMap<>();
        List<String> alertasUbicacionResumen = new ArrayList<>();
        ResultadoAlertaUbicacion primeraAlerta = ResultadoAlertaUbicacion.conforme();
        Integer primerIdVerif = null;
        int totalDiscrepancias = 0;

        for (String cod : codigosUnicos) {
            ActivoFijo activo = mapaEsperados.get(cod);
            boolean enAula = true;

            EvaluacionDiscrepancia evalItem = evaluarDiscrepanciaUbicacion(
                    activo, predio, ambiente, lat, lon, gps);

            // REGLA CRÍTICA: Jamás modificar activos_fijos; solo registrar verificación
            // informativa
            VerificacionPerimetral verif = VerificacionPerimetral.builder()
                    .activo(activo)
                    .sieInfraestructura(predio)
                    .unidadEducativaContexto(ue != null ? ue : operador.getUnidadEducativa())
                    .ambienteEscaneado(ambiente)
                    .ambienteRegistrado(activo.getAmbiente())
                    .usuarioVerificador(operador)
                    .modoEscaneo("AMBIENTE")
                    .latitud(lat)
                    .longitud(lon)
                    .precisionGpsM(prec)
                    .distanciaPerimetroM(gps.getDistanciaMetros())
                    .dentroPerimetro(Boolean.TRUE.equals(gps.getDentroPerimetro()))
                    .coincideAmbiente(enAula)
                    .perteneceUe(evalItem.perteneceUe())
                    .tipoDiscrepancia(evalItem.tipoDiscrepancia())
                    .lugarHallazgo(evalItem.lugarHallazgo())
                    .observacion(obsVerificacion)
                    .fechaVerificacion(ahora)
                    .build();
            VerificacionPerimetral verifGuardada = verificacionRepository.save(verif);
            if (primerIdVerif == null && verifGuardada != null) {
                primerIdVerif = verifGuardada.getIdVerificacion();
            }

            ResultadoAlertaUbicacion alertaItem = emitirAlertasDiscrepancia(activo, evalItem, operador, ahora);
            if (!evalItem.perteneceUe()) {
                totalDiscrepancias++;
                if (primeraAlerta.perteneceUe()) {
                    primeraAlerta = alertaItem;
                }
                if (alertaItem.alertaDirectorEnviada() || alertaItem.alertaUbmEnviada()) {
                    String destTxt = alertaItem.destinatario() != null ? alertaItem.destinatario() : "Custodio";
                    alertasUbicacionResumen.add(
                            "Activo fuera de su U.E. — Alerta enviada al Director Custodio (" + destTxt
                                    + ") y registrada en el control global UBM: " + evalItem.lugarHallazgo());
                }
            }

            CatalogoBien cat = activo.getCatalogoBien();
            String nomCat = resolverNombreCategoria(cat != null ? cat.getCategoria() : null, mapaCategorias);
            Ambiente ambReg = activo.getAmbiente();
            SieInfraestructura predioReg = ambReg != null ? ambReg.getSieInfraestructura() : null;

            ResultadoInspeccionAmbienteDTO.ItemResultadoDTO itemDto = ResultadoInspeccionAmbienteDTO.ItemResultadoDTO
                    .builder()
                    .idActivo(activo.getIdActivo())
                    .codigoPatrimonial(activo.getCodigoPatrimonial())
                    .nombreBien(cat != null ? cat.getNombreBien() : "Bien Mueble")
                    .nombreCategoria(nomCat)
                    .idAmbienteRegistrado(ambReg != null ? ambReg.getIdAmbiente() : null)
                    .nombreAmbienteRegistrado(ambReg != null ? ambReg.getNombreAmbiente() : "Sin ambiente")
                    .nombrePredioRegistrado(predioReg != null ? predioReg.getNombreEdificio() : null)
                    .coincideAmbiente(enAula)
                    .perteneceUe(evalItem.perteneceUe())
                    .tipoDiscrepancia(evalItem.tipoDiscrepancia())
                    .lugarHallazgo(evalItem.lugarHallazgo())
                    .alertaUbicacionEnviada(alertaItem.alertaDirectorEnviada())
                    .alertaUbmEnviada(alertaItem.alertaUbmEnviada())
                    .destinatarioAlerta(alertaItem.destinatario())
                    .lugarHallazgoResumen(evalItem.lugarHallazgo())
                    .build();

            if (enAula) {
                verificadosEnAula.add(itemDto);
                idsVerificadosEnAula.add(activo.getIdActivo());
                detallePorCategoria.merge(nomCat, 1L, Long::sum);
            } else {
                deOtroAmbiente.add(itemDto);
            }
        }

        List<ResultadoInspeccionAmbienteDTO.ItemResultadoDTO> faltantes = new ArrayList<>();
        for (ActivoFijo a : esperados) {
            if (!idsVerificadosEnAula.contains(a.getIdActivo())) {
                CatalogoBien cat = a.getCatalogoBien();
                faltantes.add(ResultadoInspeccionAmbienteDTO.ItemResultadoDTO.builder()
                        .idActivo(a.getIdActivo())
                        .codigoPatrimonial(a.getCodigoPatrimonial())
                        .nombreBien(cat != null ? cat.getNombreBien() : "Bien Mueble")
                        .nombreCategoria(
                                resolverNombreCategoria(cat != null ? cat.getCategoria() : null, mapaCategorias))
                        .idAmbienteRegistrado(ambiente.getIdAmbiente())
                        .nombreAmbienteRegistrado(ambiente.getNombreAmbiente())
                        .nombrePredioRegistrado(predio.getNombreEdificio())
                        .coincideAmbiente(false)
                        .build());
            }
        }

        int totalEsperados = esperados.size();
        int totalVerif = verificadosEnAula.size();
        double porcentaje = totalEsperados > 0
                ? Math.round((totalVerif * 10000.0) / totalEsperados) / 100.0
                : 100.0;

        if (bitacoraAuditoriaService != null) {
            try {
                bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                        .idUsuario(operador.getIdUsuario())
                        .accionRealizada("INSPECCION_PERIMETRAL_AMBIENTE")
                        .tablaAfectada("verificaciones_perimetrales")
                        .idRegistroAfectado(primerIdVerif != null ? primerIdVerif : ambiente.getIdAmbiente())
                        .coordenadasGps(lat != null && lon != null ? String.format(Locale.US, "%.6f,%.6f", lat, lon) : null)
                        .detalleCambio("Inspección perimetral en " + (ue != null ? ue.getNombreColegio() : predio.getNombreEdificio())
                                + " — Ambiente: " + ambiente.getNombreAmbiente()
                                + " | Método: " + METODO_VERIFICACION_OPTICO
                                + " | Verificados: " + totalVerif + "/" + totalEsperados
                                + ", Otro ambiente: " + deOtroAmbiente.size()
                                + ", Faltantes: " + faltantes.size()
                                + ", Discrepancias U.E./GPS: " + totalDiscrepancias)
                        .build());
            } catch (Exception exBit) {
                log.warn("Aviso al registrar bitácora de inspección perimetral: {}", exBit.getMessage());
            }
        }

        return ResultadoInspeccionAmbienteDTO.builder()
                .idAmbiente(ambiente.getIdAmbiente())
                .nombreAmbiente(ambiente.getNombreAmbiente())
                .idSieInfraestructura(predio.getIdSieInfraestructura())
                .nombrePredio(predio.getNombreEdificio())
                .totalEsperados(totalEsperados)
                .totalVerificadosEnAula(totalVerif)
                .totalDeOtroAmbiente(deOtroAmbiente.size())
                .totalFaltantes(faltantes.size())
                .porcentajeVerificado(porcentaje)
                .dentroPerimetro(Boolean.TRUE.equals(gps.getDentroPerimetro()))
                .distanciaMetros(gps.getDistanciaMetros())
                .poligonoDisponible(Boolean.TRUE.equals(gps.getPoligonoDisponible()))
                .fechaVerificacion(ahora)
                .nombreVerificador(formatearNombreUsuario(operador))
                .noEncontrados(noEncontrados)
                .verificadosEnAula(verificadosEnAula)
                .deOtroAmbiente(deOtroAmbiente)
                .faltantes(faltantes)
                .detallePorCategoria(detallePorCategoria)
                .perteneceUe(primeraAlerta.perteneceUe())
                .tipoDiscrepancia(primeraAlerta.tipoDiscrepancia())
                .lugarHallazgo(primeraAlerta.lugarHallazgo())
                .alertaUbicacionEnviada(primeraAlerta.alertaDirectorEnviada())
                .alertaUbmEnviada(primeraAlerta.alertaUbmEnviada())
                .destinatarioAlerta(primeraAlerta.destinatario())
                .lugarHallazgoResumen(primeraAlerta.lugarHallazgo())
                .alertasUbicacionResumen(alertasUbicacionResumen)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenInspeccionUeDTO obtenerResumenUe(Integer idUe, Integer idUsuarioOperador) {
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, false);
        UnidadEducativa ue = unidadEducativaRepository.findById(idUe)
                .orElseThrow(() -> new IllegalArgumentException("Unidad Educativa no encontrada con ID: " + idUe));
        SieInfraestructura predio = ue.getSieInfraestructura();
        Integer idSie = predio != null ? predio.getIdSieInfraestructura() : null;

        validarAlcanceTerritorial(operador, idSie, idUe);

        List<Ambiente> ambientesPredio = idSie != null
                ? ambienteRepository
                        .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByNombreAmbienteAsc(idSie)
                : Collections.emptyList();

        List<Ambiente> ambientesVisibles = ambientesPredio.stream()
                .filter(a -> a.getUnidadEducativa() == null
                        || Objects.equals(a.getUnidadEducativa().getIdUe(), idUe))
                .toList();

        List<ActivoFijo> activosPredio = idSie != null
                ? activoFijoRepository.findByAmbiente_SieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalse(idSie)
                : Collections.emptyList();

        Set<Integer> idsAmbientesVisibles = ambientesVisibles.stream()
                .map(Ambiente::getIdAmbiente)
                .collect(Collectors.toSet());

        List<ActivoFijo> activosVisibles = activosPredio.stream()
                .filter(a -> a != null && !Boolean.TRUE.equals(a.getMarcaBaja()) && !Objects.equals(a.getEstadoLegal(), 4))
                .filter(a -> a.getAmbiente() != null && idsAmbientesVisibles.contains(a.getAmbiente().getIdAmbiente()))
                .toList();

        Map<Integer, VerificacionPerimetral> ultimasPorActivo = cargarUltimasVerificaciones(activosVisibles);

        List<ResumenInspeccionUeDTO.ResumenAmbienteDTO> desgloseAmbientes = new ArrayList<>();
        int totalActivosVerificados = 0;

        for (Ambiente amb : ambientesVisibles) {
            List<ActivoFijo> delAmbiente = activosVisibles.stream()
                    .filter(a -> a.getAmbiente() != null
                            && Objects.equals(a.getAmbiente().getIdAmbiente(), amb.getIdAmbiente()))
                    .toList();
            int verifAmb = 0;
            VerificacionPerimetral ultimaAmb = null;

            for (ActivoFijo a : delAmbiente) {
                VerificacionPerimetral uv = ultimasPorActivo.get(a.getIdActivo());
                if (uv != null) {
                    verifAmb++;
                    if (ultimaAmb == null || uv.getFechaVerificacion().isAfter(ultimaAmb.getFechaVerificacion())) {
                        ultimaAmb = uv;
                    }
                }
            }
            totalActivosVerificados += verifAmb;
            double pctAmb = !delAmbiente.isEmpty()
                    ? Math.round((verifAmb * 10000.0) / delAmbiente.size()) / 100.0
                    : 0.0;

            desgloseAmbientes.add(ResumenInspeccionUeDTO.ResumenAmbienteDTO.builder()
                    .idAmbiente(amb.getIdAmbiente())
                    .nombreAmbiente(amb.getNombreAmbiente())
                    .tipoUso(amb.getTipoUso())
                    .totalActivos(delAmbiente.size())
                    .activosVerificados(verifAmb)
                    .porcentajeVerificado(pctAmb)
                    .ultimaFechaVerificacion(ultimaAmb != null ? ultimaAmb.getFechaVerificacion() : null)
                    .ultimoDentroPerimetro(ultimaAmb != null ? ultimaAmb.getDentroPerimetro() : null)
                    .build());
        }

        List<VerificacionPerimetral> historialPredio = idSie != null
                ? verificacionRepository
                        .findTop50BySieInfraestructura_IdSieInfraestructuraOrderByFechaVerificacionDesc(idSie)
                : Collections.emptyList();

        List<VerificacionPerimetral> historial = historialPredio == null
                ? Collections.emptyList()
                : historialPredio.stream()
                        .filter(v -> (v.getUnidadEducativaContexto() != null
                                        && Objects.equals(v.getUnidadEducativaContexto().getIdUe(), idUe))
                                || (v.getAmbienteEscaneado() != null
                                        && idsAmbientesVisibles.contains(v.getAmbienteEscaneado().getIdAmbiente()))
                                || (v.getAmbienteRegistrado() != null
                                        && idsAmbientesVisibles.contains(v.getAmbienteRegistrado().getIdAmbiente())))
                        .toList();

        VerificacionPerimetral ultimaGlobal = !historial.isEmpty() ? historial.get(0) : null;

        List<ResumenInspeccionUeDTO.HistorialVerificacionDTO> historialDto = historial.stream()
                .map(v -> {
                    boolean esBaja = "ACTIVO_DADO_DE_BAJA".equals(v.getTipoDiscrepancia())
                            || (v.getActivo() != null && (Boolean.TRUE.equals(v.getActivo().getMarcaBaja())
                                    || Objects.equals(v.getActivo().getEstadoLegal(), 4)));
                    boolean esOtraUe = !esBaja && (Boolean.FALSE.equals(v.getPerteneceUe())
                            || "OTRA_UE_EDIFICIO".equals(v.getTipoDiscrepancia())
                            || "AMBIENTE_EXCLUSIVO_OTRA_UE".equals(v.getTipoDiscrepancia()));
                    String tipoH = esBaja ? "ACTIVO_DADO_DE_BAJA"
                            : (esOtraUe ? "ACTIVO_OTRA_UE"
                                    : (Boolean.FALSE.equals(v.getCoincideAmbiente())
                                            ? "OTRO_AMBIENTE_MISMA_UE"
                                            : "CONFORME"));
                    String nomUeProp = (v.getAmbienteRegistrado() != null
                            && v.getAmbienteRegistrado().getUnidadEducativa() != null)
                                    ? v.getAmbienteRegistrado().getUnidadEducativa().getNombreColegio()
                                    : (v.getActivo() != null && v.getActivo().getAmbiente() != null
                                            && v.getActivo().getAmbiente().getUnidadEducativa() != null
                                                    ? v.getActivo().getAmbiente().getUnidadEducativa().getNombreColegio()
                                                    : null);
                    return ResumenInspeccionUeDTO.HistorialVerificacionDTO.builder()
                            .idVerificacion(v.getIdVerificacion())
                            .fechaVerificacion(v.getFechaVerificacion())
                            .modoEscaneo(v.getModoEscaneo())
                            .codigoPatrimonial(v.getActivo() != null ? v.getActivo().getCodigoPatrimonial() : null)
                            .nombreBien(v.getActivo() != null && v.getActivo().getCatalogoBien() != null
                                    ? v.getActivo().getCatalogoBien().getNombreBien()
                                    : "Bien Mueble")
                            .nombreAmbienteEscaneado(v.getAmbienteEscaneado() != null
                                    ? v.getAmbienteEscaneado().getNombreAmbiente()
                                    : "Escaneo Libre")
                            .nombreAmbienteRegistrado(v.getAmbienteRegistrado() != null
                                    ? v.getAmbienteRegistrado().getNombreAmbiente()
                                    : null)
                            .coincideAmbiente(v.getCoincideAmbiente())
                            .perteneceUe(v.getPerteneceUe() != null ? v.getPerteneceUe() : true)
                            .tipoDiscrepancia(v.getTipoDiscrepancia())
                            .lugarHallazgo(v.getLugarHallazgo())
                            .dentroPerimetro(v.getDentroPerimetro())
                            .distanciaPerimetroM(v.getDistanciaPerimetroM())
                            .nombreVerificador(v.getUsuarioVerificador() != null
                                    ? formatearNombreUsuario(v.getUsuarioVerificador())
                                    : null)
                            .observacion(v.getObservacion())
                            .tipoHallazgo(tipoH)
                            .esActivoOtraUe(esOtraUe)
                            .nombreUePropietaria(nomUeProp)
                            .latitud(v.getLatitud())
                            .longitud(v.getLongitud())
                            .build();
                })
                .toList();

        int totalVigentes = activosVisibles.size();
        double porcentajeCobertura = totalVigentes > 0
                ? Math.round((totalActivosVerificados * 10000.0) / totalVigentes) / 100.0
                : 0.0;

        return ResumenInspeccionUeDTO.builder()
                .idUe(ue.getIdUe())
                .nombreColegio(ue.getNombreColegio())
                .idSieInfraestructura(idSie)
                .nombrePredio(predio != null ? predio.getNombreEdificio() : null)
                .ultimaFechaInspeccion(ultimaGlobal != null ? ultimaGlobal.getFechaVerificacion() : null)
                .nombreUltimoVerificador(ultimaGlobal != null && ultimaGlobal.getUsuarioVerificador() != null
                        ? formatearNombreUsuario(ultimaGlobal.getUsuarioVerificador())
                        : null)
                .ultimoDentroPerimetro(ultimaGlobal != null ? ultimaGlobal.getDentroPerimetro() : null)
                .totalActivosVigentes(totalVigentes)
                .totalActivosVerificados(totalActivosVerificados)
                .porcentajeCobertura(porcentajeCobertura)
                .desgloseAmbientes(desgloseAmbientes)
                .historialReciente(historialDto)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generarConstanciaPdfAmbiente(Integer idAmbiente, Integer idUsuarioOperador) {
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, false);
        Ambiente ambiente = ambienteRepository.findById(idAmbiente)
                .orElseThrow(() -> new IllegalArgumentException("Ambiente no encontrado con ID: " + idAmbiente));
        SieInfraestructura predio = ambiente.getSieInfraestructura();
        UnidadEducativa ue = ambiente.getUnidadEducativa();

        if (predio != null) {
            boolean esExclusivo = ue != null && !Objects.equals(ambiente.getTipoUso(), 2);
            validarAlcanceTerritorial(operador, predio.getIdSieInfraestructura(), ue != null ? ue.getIdUe() : null, esExclusivo);
        }

        List<ActivoFijo> activosEsperados = activoFijoRepository.findByAmbiente_IdAmbienteAndMarcaBajaFalse(idAmbiente).stream()
                .filter(a -> a != null && !Boolean.TRUE.equals(a.getMarcaBaja()) && !Objects.equals(a.getEstadoLegal(), 4))
                .toList();
        List<VerificacionPerimetral> historialAmbiente = verificacionRepository
                .findTop50ByAmbienteEscaneado_IdAmbienteOrderByFechaVerificacionDesc(idAmbiente);

        VerificacionPerimetral ultimaSesion = !historialAmbiente.isEmpty() ? historialAmbiente.get(0) : null;
        Map<Integer, VerificacionPerimetral> ultimasPorActivo = cargarUltimasVerificaciones(activosEsperados);

        List<VerificacionPerimetral> otrosAmbientes = historialAmbiente.stream()
                .filter(v -> Boolean.FALSE.equals(v.getCoincideAmbiente()))
                .limit(20)
                .toList();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.LETTER, 36, 36, 36, 54);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            String nomVerif = ultimaSesion != null && ultimaSesion.getUsuarioVerificador() != null
                    ? formatearNombreUsuario(ultimaSesion.getUsuarioVerificador())
                    : formatearNombreUsuario(operador);
            writer.setPageEvent(new bo.gob.lapaz.geopatedu.trazabilidad.util.PiePaginaOficialPdfEvent(
                    nomVerif, "INSP-AMB-" + idAmbiente));
            doc.open();

            Font fontTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(15, 23, 42));
            Font fontSub = FontFactory.getFont(FontFactory.HELVETICA, 9, new Color(71, 85, 105));
            Font fontSeccion = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, new Color(3, 105, 161));
            Font fontNormal = FontFactory.getFont(FontFactory.HELVETICA, 8.5f, new Color(30, 41, 59));
            Font fontBold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 8.5f, new Color(15, 23, 42));

            doc.add(bo.gob.lapaz.geopatedu.trazabilidad.util.EncabezadoOficialPdfHelper.crearEncabezadoInstitucional(
                    "UNIDAD DE BIENES MUEBLES (UBM) — DIRECCIÓN DE ADMINISTRACIÓN GENERAL",
                    "CONSTANCIA DE INSPECCIÓN PERIMETRAL GEORREFERENCIADA"));

            // Sello de estado GPS
            boolean dentro = ultimaSesion != null && Boolean.TRUE.equals(ultimaSesion.getDentroPerimetro());
            String textoSello = ultimaSesion == null
                    ? "SIN REGISTRO GPS RECIENTE EN ESTE AMBIENTE"
                    : (dentro ? "DENTRO DEL PERÍMETRO (<= 25 m)" : "OBSERVADO: FUERA DE PERÍMETRO");
            Color colorSello = ultimaSesion == null
                    ? new Color(100, 116, 139)
                    : (dentro ? new Color(21, 128, 61) : new Color(185, 28, 28));
            Font fontSello = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9.5f, Color.WHITE);

            PdfPTable tablaSello = new PdfPTable(1);
            tablaSello.setWidthPercentage(100);
            tablaSello.setSpacingAfter(10f);
            PdfPCell celdaSello = new PdfPCell(new Phrase(textoSello, fontSello));
            celdaSello.setBackgroundColor(colorSello);
            celdaSello.setHorizontalAlignment(Element.ALIGN_CENTER);
            celdaSello.setPadding(6f);
            tablaSello.addCell(celdaSello);
            doc.add(tablaSello);

            // Datos generales
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.setWidths(new float[] { 34f, 66f });
            meta.setSpacingAfter(10f);
            agregarFilaMeta(meta, "Predio / Infraestructura:", predio != null ? predio.getNombreEdificio() : "-",
                    fontBold, fontNormal);
            agregarFilaMeta(meta, "Código SIE Infraestructura:",
                    predio != null && predio.getCodigoSieInfraestructura() != null ? predio.getCodigoSieInfraestructura() : "N/A",
                    fontBold, fontNormal);
            agregarFilaMeta(meta, "Unidad Educativa:", ue != null ? ue.getNombreColegio() : "Ambiente Compartido",
                    fontBold, fontNormal);
            agregarFilaMeta(meta, "Código SIE Académico:",
                    ue != null && ue.getCodigoSieAcademico() != null ? ue.getCodigoSieAcademico() : "N/A",
                    fontBold, fontNormal);
            agregarFilaMeta(meta, "Ambiente Inspeccionado:", ambiente.getNombreAmbiente(), fontBold, fontNormal);
            agregarFilaMeta(meta, "Método de verificación:", LEYENDA_PDF_METODO_OPTICO, fontBold, fontNormal);
            Usuario usuarioFirma = ultimaSesion != null && ultimaSesion.getUsuarioVerificador() != null
                    ? ultimaSesion.getUsuarioVerificador()
                    : operador;
            agregarFilaMeta(meta, "Verificador:", formatearNombreUsuario(usuarioFirma), fontBold, fontNormal);
            agregarFilaMeta(meta, "Fecha y Hora:", ultimaSesion != null
                    ? ultimaSesion.getFechaVerificacion().format(FMT_FECHA)
                    : LocalDateTime.now().format(FMT_FECHA), fontBold, fontNormal);
            agregarFilaMeta(meta, "Coordenadas GPS:", ultimaSesion != null && ultimaSesion.getLatitud() != null
                    ? String.format(Locale.US, "%.6f, %.6f (Precisión: %s m)", ultimaSesion.getLatitud(),
                            ultimaSesion.getLongitud(),
                            ultimaSesion.getPrecisionGpsM() != null
                                    ? String.format(Locale.US, "%.1f", ultimaSesion.getPrecisionGpsM())
                                    : "N/D")
                    : "Sin señal GPS", fontBold, fontNormal);
            agregarFilaMeta(meta, "Distancia al Perímetro:",
                    ultimaSesion != null && ultimaSesion.getDistanciaPerimetroM() != null
                            ? String.format(Locale.US, "%.1f metros (Tolerancia: 25.0 m)", ultimaSesion.getDistanciaPerimetroM())
                            : "No calculada",
                    fontBold, fontNormal);
            doc.add(meta);

            // 1. Bienes verificados en el ambiente
            List<ActivoFijo> verificados = activosEsperados.stream()
                    .filter(a -> ultimasPorActivo.containsKey(a.getIdActivo()))
                    .toList();
            List<ActivoFijo> pendientes = activosEsperados.stream()
                    .filter(a -> !ultimasPorActivo.containsKey(a.getIdActivo()))
                    .toList();

            Paragraph sec1 = new Paragraph("1. Bienes Verificados del Ambiente (" + verificados.size() + " de "
                    + activosEsperados.size() + ")", fontSeccion);
            sec1.setSpacingBefore(4f);
            sec1.setSpacingAfter(4f);
            doc.add(sec1);

            PdfPTable tVerif = crearTablaBienes(
                    new String[] { "Código Patrimonial", "Descripción del Bien", "Última Verificación", "Estado GPS" },
                    fontBold);
            if (verificados.isEmpty()) {
                agregarFilaVacia(tVerif, 4, "No existen bienes verificados en este ambiente.", fontNormal);
            } else {
                for (ActivoFijo a : verificados) {
                    VerificacionPerimetral uv = ultimasPorActivo.get(a.getIdActivo());
                    tVerif.addCell(celda(a.getCodigoPatrimonial(), fontNormal));
                    tVerif.addCell(celda(a.getCatalogoBien() != null ? a.getCatalogoBien().getNombreBien() : "Bien",
                            fontNormal));
                    tVerif.addCell(celda(uv != null ? uv.getFechaVerificacion().format(FMT_FECHA) : "-", fontNormal));
                    tVerif.addCell(celda(uv != null && Boolean.TRUE.equals(uv.getDentroPerimetro()) ? "Dentro (<=25m)"
                            : "Fuera de perímetro", fontNormal));
                }
            }
            doc.add(tVerif);

            // 2. Bienes detectados de otro ambiente
            Paragraph sec2 = new Paragraph("2. Bienes Detectados de Otro Ambiente (" + otrosAmbientes.size() + ")",
                    fontSeccion);
            sec2.setSpacingBefore(8f);
            sec2.setSpacingAfter(4f);
            doc.add(sec2);

            PdfPTable tOtros = crearTablaBienes(
                    new String[] { "Código Patrimonial", "Bien", "Ambiente Oficial Registrado", "Fecha Detección" },
                    fontBold);
            if (otrosAmbientes.isEmpty()) {
                agregarFilaVacia(tOtros, 4, "No se detectaron bienes pertenecientes a otras aulas.", fontNormal);
            } else {
                for (VerificacionPerimetral v : otrosAmbientes) {
                    tOtros.addCell(
                            celda(v.getActivo() != null ? v.getActivo().getCodigoPatrimonial() : "-", fontNormal));
                    tOtros.addCell(celda(v.getActivo() != null && v.getActivo().getCatalogoBien() != null
                            ? v.getActivo().getCatalogoBien().getNombreBien()
                            : "Bien", fontNormal));
                    tOtros.addCell(celda(
                            v.getAmbienteRegistrado() != null ? v.getAmbienteRegistrado().getNombreAmbiente() : "-",
                            fontNormal));
                    tOtros.addCell(celda(v.getFechaVerificacion().format(FMT_FECHA), fontNormal));
                }
            }
            doc.add(tOtros);

            // 3. Bienes pendientes de verificación
            Paragraph sec3 = new Paragraph("3. Bienes Pendientes de Escaneo (" + pendientes.size() + ")", fontSeccion);
            sec3.setSpacingBefore(8f);
            sec3.setSpacingAfter(4f);
            doc.add(sec3);

            PdfPTable tPend = crearTablaBienes(
                    new String[] { "Código Patrimonial", "Descripción del Bien", "Estado Físico", "Observación" },
                    fontBold);
            if (pendientes.isEmpty()) {
                agregarFilaVacia(tPend, 4, "Cobertura completa: todos los activos del ambiente fueron verificados.",
                        fontNormal);
            } else {
                for (ActivoFijo a : pendientes) {
                    tPend.addCell(celda(a.getCodigoPatrimonial(), fontNormal));
                    tPend.addCell(celda(a.getCatalogoBien() != null ? a.getCatalogoBien().getNombreBien() : "Bien",
                            fontNormal));
                    tPend.addCell(celda(CatalogoActivoServiceImpl.formatearNombreEstadoFisico(a.getEstadoFisico()),
                            fontNormal));
                    tPend.addCell(celda("Pendiente de verificación física", fontNormal));
                }
            }
            doc.add(tPend);

            Paragraph pie = new Paragraph(
                    "MARCO NORMATIVO Y NOTA INFORMATIVA: Emitida en el marco de verificación y control físico de activos "
                            + "fijos conforme al Decreto Supremo N° 0181 (NB-SABS) y la Ley N° 1178 (SAFCO). Esta constancia "
                            + "certifica únicamente la verificación física georreferenciada de bienes muebles en la fecha "
                            + "indicada y tiene carácter estrictamente informativo; no modifica asignaciones de ambiente, "
                            + "custodia nominal ni estados patrimoniales en el sistema GEOPAT-EDU.",
                    fontSub);
            pie.setSpacingBefore(10f);
            pie.setSpacingAfter(14f);
            doc.add(pie);

            // Bloque de firmas (Verificador + V°B° Director)
            PdfPTable firmas = new PdfPTable(2);
            firmas.setWidthPercentage(100);
            firmas.setWidths(new float[] { 50f, 50f });
            String ciVerif = usuarioFirma != null && usuarioFirma.getCarnetIdentidad() != null
                    ? usuarioFirma.getCarnetIdentidad()
                    : "N/A";
            PdfPCell cVerif = new PdfPCell(new Phrase(
                    "\n\n_____________________________\nVERIFICADOR / RESPONSABLE DE INSPECCIÓN\n"
                            + formatearNombreUsuario(usuarioFirma) + "\nCI: " + ciVerif,
                    fontBold));
            cVerif.setBorder(PdfPCell.NO_BORDER);
            cVerif.setHorizontalAlignment(Element.ALIGN_CENTER);
            firmas.addCell(cVerif);

            PdfPCell cDir = new PdfPCell(new Phrase(
                    "\n\n_____________________________\nV°B° DIRECTOR(A) UNIDAD EDUCATIVA\n"
                            + (ue != null ? ue.getNombreColegio() : (predio != null ? predio.getNombreEdificio() : "Predio Escolar"))
                            + "\nSello y Firma",
                    fontBold));
            cDir.setBorder(PdfPCell.NO_BORDER);
            cDir.setHorizontalAlignment(Element.ALIGN_CENTER);
            firmas.addCell(cDir);
            doc.add(firmas);

            doc.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("Error generando Constancia PDF de inspección perimetral: {}", e.getMessage(), e);
            throw new IllegalStateException("Error al generar la Constancia PDF de Inspección Perimetral.", e);
        }
    }

    // =========================================================================
    // EVALUACIÓN ESPACIAL POSTGIS + RESPALDO GEODÉSICO HAVERSINE (25 METROS)
    // =========================================================================

    ValidarUbicacionResponseDTO evaluarUbicacionContraPredio(
            SieInfraestructura predio, Double latitud, Double longitud, Double precisionGpsM) {
        String wkt = predio.getAreaPoligonoGps();
        boolean tienePoligono = wkt != null && !wkt.isBlank() && !parsearPoligonoWkt(wkt).isEmpty();

        if (!tienePoligono) {
            return ValidarUbicacionResponseDTO.builder()
                    .idSieInfraestructura(predio.getIdSieInfraestructura())
                    .nombrePredio(predio.getNombreEdificio())
                    .poligonoDisponible(false)
                    .dentroPerimetro(false)
                    .distanciaMetros(null)
                    .toleranciaMetros(TOLERANCIA_PERIMETRO_METROS)
                    .precisionGpsM(precisionGpsM)
                    .poligonoWkt(null)
                    .mensaje("El predio escolar aún no tiene un polígono perimetral registrado.")
                    .build();
        }

        if (latitud == null || longitud == null) {
            return ValidarUbicacionResponseDTO.builder()
                    .idSieInfraestructura(predio.getIdSieInfraestructura())
                    .nombrePredio(predio.getNombreEdificio())
                    .poligonoDisponible(true)
                    .dentroPerimetro(false)
                    .distanciaMetros(null)
                    .toleranciaMetros(TOLERANCIA_PERIMETRO_METROS)
                    .precisionGpsM(precisionGpsM)
                    .poligonoWkt(wkt)
                    .mensaje("Sin señal GPS disponible para validar el perímetro.")
                    .build();
        }

        // 1. Evaluación nativa en PostGIS únicamente si la extensión está instalada
        // (evita SQLSTATE 25P02 en @Transactional)
        if (esPostGisDisponible()) {
            List<Object[]> rows = verificacionRepository.evaluarPerimetroPostGis(
                    predio.getIdSieInfraestructura(), longitud, latitud);
            if (rows != null && !rows.isEmpty() && rows.get(0) != null && rows.get(0).length >= 2) {
                Object[] row = rows.get(0);
                boolean dentro = Boolean.TRUE.equals(row[0]);
                double dist = row[1] instanceof Number num ? Math.round(num.doubleValue() * 100.0) / 100.0 : 0.0;
                return construirRespuestaGps(predio, wkt, dentro, dist, precisionGpsM);
            }
        }

        // 2. Evaluador geométrico exacto en Java: punto-en-polígono (Ray-Casting) +
        // distancia Haversine al borde (<= 25 m)
        List<double[]> vertices = parsearPoligonoWkt(wkt);
        double distancia = calcularDistanciaPoligonoMetros(latitud, longitud, vertices);
        double distRedondeada = Math.round(distancia * 100.0) / 100.0;
        boolean dentro = distRedondeada <= TOLERANCIA_PERIMETRO_METROS;

        return construirRespuestaGps(predio, wkt, dentro, distRedondeada, precisionGpsM);
    }

    private ValidarUbicacionResponseDTO construirRespuestaGps(
            SieInfraestructura predio, String wkt, boolean dentro, double distanciaMetros, Double precisionGpsM) {
        String msg = dentro
                ? String.format("Dentro del perímetro escolar (distancia %.1f m <= %.0f m).", distanciaMetros,
                        TOLERANCIA_PERIMETRO_METROS)
                : String.format("Fuera del perímetro escolar a %.1f m (tolerancia %.0f m).", distanciaMetros,
                        TOLERANCIA_PERIMETRO_METROS);

        return ValidarUbicacionResponseDTO.builder()
                .idSieInfraestructura(predio.getIdSieInfraestructura())
                .nombrePredio(predio.getNombreEdificio())
                .poligonoDisponible(true)
                .dentroPerimetro(dentro)
                .distanciaMetros(distanciaMetros)
                .toleranciaMetros(TOLERANCIA_PERIMETRO_METROS)
                .precisionGpsM(precisionGpsM)
                .poligonoWkt(wkt)
                .mensaje(msg)
                .build();
    }

    static List<double[]> parsearPoligonoWkt(String wkt) {
        List<double[]> puntos = new ArrayList<>();
        if (wkt == null || wkt.isBlank())
            return puntos;
        Matcher m = Pattern.compile("\\(\\s*\\(([^()]+)\\)\\s*\\)").matcher(wkt);
        if (!m.find())
            return puntos;
        String[] pares = m.group(1).split(",");
        for (String par : pares) {
            String[] coords = par.trim().split("\\s+");
            if (coords.length >= 2) {
                try {
                    double v0 = Double.parseDouble(coords[0]);
                    double v1 = Double.parseDouble(coords[1]);
                    // WKT estándar: lon lat (en La Paz |lon| ~ 68 > |lat| ~ 16)
                    double lon = Math.abs(v0) > Math.abs(v1) ? v0 : v1;
                    double lat = Math.abs(v0) > Math.abs(v1) ? v1 : v0;
                    puntos.add(new double[] { lat, lon });
                } catch (NumberFormatException ignored) {
                    // Omitir par malformado
                }
            }
        }
        return puntos;
    }

    static double calcularDistanciaPoligonoMetros(double lat, double lon, List<double[]> polygon) {
        if (polygon.size() < 3)
            return Double.MAX_VALUE;
        if (puntoEnPoligono(lat, lon, polygon)) {
            return 0.0;
        }
        double minDist = Double.MAX_VALUE;
        for (int i = 0; i < polygon.size(); i++) {
            double[] a = polygon.get(i);
            double[] b = polygon.get((i + 1) % polygon.size());
            double d = distanciaPuntoASegmentoMetros(lat, lon, a[0], a[1], b[0], b[1]);
            if (d < minDist) {
                minDist = d;
            }
        }
        return minDist;
    }

    private static boolean puntoEnPoligono(double lat, double lon, List<double[]> polygon) {
        boolean inside = false;
        int n = polygon.size();
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double yi = polygon.get(i)[0], xi = polygon.get(i)[1];
            double yj = polygon.get(j)[0], xj = polygon.get(j)[1];
            boolean intersect = ((yi > lat) != (yj > lat))
                    && (lon < (xj - xi) * (lat - yi) / (yj - yi) + xi);
            if (intersect)
                inside = !inside;
        }
        return inside;
    }

    private static double distanciaPuntoASegmentoMetros(
            double pLat, double pLon, double aLat, double aLon, double bLat, double bLon) {
        double cosLat = Math.cos(Math.toRadians(pLat));
        double ax = (aLon - pLon) * cosLat;
        double ay = aLat - pLat;
        double bx = (bLon - pLon) * cosLat;
        double by = bLat - pLat;
        double dx = bx - ax;
        double dy = by - ay;
        double lenSq = dx * dx + dy * dy;
        double t = lenSq == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, -(ax * dx + ay * dy) / lenSq));
        double projLat = aLat + t * (bLat - aLat);
        double projLon = aLon + t * (bLon - aLon);
        return haversineMetros(pLat, pLon, projLat, projLon);
    }

    private static double haversineMetros(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                        * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RADIO_TIERRA_METROS * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // =========================================================================
    // AUTORIZACIÓN RBAC Y ALCANCE TERRITORIAL
    // =========================================================================

    private Usuario resolverYValidarOperador(Integer idUsuarioOperador, boolean requiereEscaneo) {
        if (idUsuarioOperador == null) {
            throw new SecurityException("Acceso denegado: usuario operador no identificado.");
        }
        Usuario operador = usuarioRepository.findById(idUsuarioOperador)
                .orElseThrow(() -> new SecurityException("Acceso denegado: usuario operador no encontrado."));
        if (Boolean.TRUE.equals(operador.getMarcaBaja())) {
            throw new SecurityException("Acceso denegado: el usuario operador se encuentra inactivo.");
        }
        Integer rol = operador.getRol();
        if (rol == null) {
            throw new SecurityException("Acceso denegado: el usuario no tiene un rol asignado.");
        }
        if (requiereEscaneo && !ROLES_ESCANEO.contains(rol)) {
            throw new SecurityException(
                    "Acceso denegado: su rol (" + rol + ") solo tiene permiso de consulta en Inspección Perimetral.");
        }
        if (!requiereEscaneo && !ROLES_CONSULTA.contains(rol)) {
            throw new SecurityException("Acceso denegado: rol no autorizado para Inspección Perimetral.");
        }
        return operador;
    }

    private void validarAlcanceTerritorial(Usuario operador, Integer idSieObjetivo, Integer idUeObjetivo) {
        validarAlcanceTerritorial(operador, idSieObjetivo, idUeObjetivo, false);
    }

    private void validarAlcanceTerritorial(
            Usuario operador, Integer idSieObjetivo, Integer idUeObjetivo, boolean esAmbienteExclusivo) {
        if (ROLES_GLOBALES.contains(operador.getRol())) {
            return;
        }
        UnidadEducativa ueOperador = operador.getUnidadEducativa();
        Integer idUeOp = ueOperador != null ? ueOperador.getIdUe() : null;
        Integer idSieOp = (ueOperador != null && ueOperador.getSieInfraestructura() != null)
                ? ueOperador.getSieInfraestructura().getIdSieInfraestructura()
                : null;

        if (idUeObjetivo != null && Objects.equals(idUeOp, idUeObjetivo)) {
            return;
        }
        // Solo conceder acceso por edificio SIE cuando NO se trata de un aula exclusiva de otra U.E.
        if (!(esAmbienteExclusivo && idUeObjetivo != null)
                && idSieObjetivo != null && Objects.equals(idSieOp, idSieObjetivo)) {
            return;
        }

        // Permitir a Director Saliente (Rol 4) verificar bienes de su U.E. en relevo abierto
        if (operador.getRol() == 4 && relevoCustodiaRepository != null) {
            List<RelevoCustodia> relevosParticipante = relevoCustodiaRepository
                    .findByUsuarioParticipante(operador.getIdUsuario());
            if (relevosParticipante != null) {
                for (RelevoCustodia rel : relevosParticipante) {
                    boolean esSaliente = rel.getDirectorSaliente() != null
                            && Objects.equals(rel.getDirectorSaliente().getIdUsuario(), operador.getIdUsuario());
                    boolean estaAbierto = rel.getEstadoRelevo() != null
                            && ESTADOS_RELEVO_ABIERTO.contains(rel.getEstadoRelevo());
                    if (!esSaliente || !estaAbierto)
                        continue;
                    UnidadEducativa ueRel = rel.getUnidadEducativa();
                    if (ueRel == null)
                        continue;
                    if (idUeObjetivo != null && Objects.equals(ueRel.getIdUe(), idUeObjetivo)) {
                        return;
                    }
                    if (!(esAmbienteExclusivo && idUeObjetivo != null)
                            && idSieObjetivo != null && ueRel.getSieInfraestructura() != null
                            && Objects.equals(ueRel.getSieInfraestructura().getIdSieInfraestructura(), idSieObjetivo)) {
                        return;
                    }
                }
            }
        }

        throw new SecurityException(
                "Acceso denegado: no tiene jurisdicción territorial sobre el predio o unidad educativa solicitada.");
    }

    // =========================================================================
    // HISTORIAL DE VERIFICACIONES PERIMETRALES POR ACTIVO (SIN N+1 + ANTI-IDOR)
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public List<VerificacionPerimetralHistorialDTO> listarHistorialPorActivo(
            Integer idActivo, Integer idUsuarioOperador) {
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, false);
        if (idActivo == null) {
            throw new EntityNotFoundException("Activo fijo no encontrado.");
        }
        ActivoFijo activo = activoFijoRepository.findById(idActivo)
                .orElseThrow(() -> new EntityNotFoundException("Activo fijo no encontrado con ID: " + idActivo));

        boolean esGlobal = ROLES_GLOBALES.contains(operador.getRol());
        boolean esCustodioDirecto = activo.getUsuarioCustodio() != null
                && Objects.equals(operador.getIdUsuario(), activo.getUsuarioCustodio());

        if (!esGlobal && !esCustodioDirecto) {
            Ambiente ambiente = activo.getAmbiente();
            SieInfraestructura predio = ambiente != null ? ambiente.getSieInfraestructura() : null;
            UnidadEducativa ue = ambiente != null ? ambiente.getUnidadEducativa() : null;
            Integer idSieObjetivo = predio != null
                    ? predio.getIdSieInfraestructura()
                    : (ue != null && ue.getSieInfraestructura() != null
                            ? ue.getSieInfraestructura().getIdSieInfraestructura()
                            : null);
            Integer idUeObjetivo = ue != null ? ue.getIdUe() : null;
            boolean esExclusivo = ue != null && ambiente != null && !Objects.equals(ambiente.getTipoUso(), 2);
            validarAlcanceTerritorial(operador, idSieObjetivo, idUeObjetivo, esExclusivo);
        }

        List<VerificacionPerimetral> verificaciones = verificacionRepository.findHistorialCompletoByActivoId(idActivo);
        if (verificaciones == null || verificaciones.isEmpty()) {
            return Collections.emptyList();
        }

        return verificaciones.stream().map(v -> VerificacionPerimetralHistorialDTO.builder()
                .idVerificacion(v.getIdVerificacion())
                .fechaVerificacion(v.getFechaVerificacion())
                .modoEscaneo(v.getModoEscaneo())
                .idUsuarioVerificador(v.getUsuarioVerificador() != null
                        ? v.getUsuarioVerificador().getIdUsuario()
                        : null)
                .nombreVerificador(v.getUsuarioVerificador() != null
                        ? formatearNombreUsuario(v.getUsuarioVerificador())
                        : null)
                .dentroPerimetro(v.getDentroPerimetro())
                .distanciaPerimetroM(v.getDistanciaPerimetroM())
                .precisionGpsM(v.getPrecisionGpsM())
                .latitud(v.getLatitud())
                .longitud(v.getLongitud())
                .coincideAmbiente(v.getCoincideAmbiente())
                .perteneceUe(v.getPerteneceUe())
                .tipoDiscrepancia(v.getTipoDiscrepancia())
                .lugarHallazgo(v.getLugarHallazgo())
                .ambienteEscaneado(v.getAmbienteEscaneado() != null
                        ? v.getAmbienteEscaneado().getNombreAmbiente()
                        : null)
                .ambienteRegistrado(v.getAmbienteRegistrado() != null
                        ? v.getAmbienteRegistrado().getNombreAmbiente()
                        : null)
                .edificioSie(v.getSieInfraestructura() != null
                        ? v.getSieInfraestructura().getNombreEdificio()
                        : null)
                .unidadEducativaContexto(v.getUnidadEducativaContexto() != null
                        ? v.getUnidadEducativaContexto().getNombreColegio()
                        : null)
                .observacion(v.getObservacion())
                .build()).toList();
    }

    // =========================================================================
    // CONSULTA GLOBAL DE DISCREPANCIAS DE UBICACIÓN (UBM GLOBAL / COLEGIO UE)
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public DiscrepanciasUbicacionResponseDTO listarDiscrepanciasUbicacion(
            Integer idUePropietaria,
            Integer idEdificioHallazgo,
            String tipoDiscrepancia,
            String busqueda,
            Integer idUsuarioOperador) {
        Usuario operador = resolverYValidarOperador(idUsuarioOperador, false);
        boolean esGlobal = ROLES_GLOBALES.contains(operador.getRol());

        UnidadEducativa ueOp = operador.getUnidadEducativa();
        Integer idUeOperador = ueOp != null ? ueOp.getIdUe() : null;
        Integer idSieOperador = (ueOp != null && ueOp.getSieInfraestructura() != null)
                ? ueOp.getSieInfraestructura().getIdSieInfraestructura()
                : null;

        List<VerificacionPerimetral> base = verificacionRepository.findByPerteneceUeFalseOrderByFechaVerificacionDesc();
        if (base == null) {
            base = Collections.emptyList();
        }

        String q = busqueda != null ? busqueda.trim().toLowerCase() : "";
        String tipoFiltro = tipoDiscrepancia != null ? tipoDiscrepancia.trim().toUpperCase() : "";

        List<DiscrepanciasUbicacionResponseDTO.DiscrepanciaUbicacionItemDTO> items = new ArrayList<>();
        long porOtraUe = 0;
        long porAmbienteAjeno = 0;
        long porFueraPerimetro = 0;

        for (VerificacionPerimetral v : base) {
            ActivoFijo act = v.getActivo();
            Ambiente ambReg = v.getAmbienteRegistrado() != null ? v.getAmbienteRegistrado()
                    : (act != null ? act.getAmbiente() : null);
            SieInfraestructura predioReg = ambReg != null ? ambReg.getSieInfraestructura() : null;
            UnidadEducativa ueProp = ambReg != null ? ambReg.getUnidadEducativa() : null;
            if (ueProp == null && predioReg != null) {
                ueProp = predioReg.getUeResponsable();
            }

            Integer idUeProp = ueProp != null ? ueProp.getIdUe() : null;
            Integer idSieHallazgo = v.getSieInfraestructura() != null
                    ? v.getSieInfraestructura().getIdSieInfraestructura()
                    : null;
            Integer idUeCtx = v.getUnidadEducativaContexto() != null ? v.getUnidadEducativaContexto().getIdUe() : null;

            // Control de alcance territorial: Roles 4, 5, 6 solo ven discrepancias
            // vinculadas a su propia U.E. / predio
            if (!esGlobal) {
                boolean vinculadaAMiUe = (idUeOperador != null
                        && (Objects.equals(idUeProp, idUeOperador) || Objects.equals(idUeCtx, idUeOperador)))
                        || (idSieOperador != null && Objects.equals(idSieHallazgo, idSieOperador));
                if (!vinculadaAMiUe) {
                    continue;
                }
            }

            // Contadores sobre el universo autorizado antes de filtros de UI (o filtrados
            // por U.E./edificio)
            if (idUePropietaria != null && !Objects.equals(idUeProp, idUePropietaria)) {
                continue;
            }
            if (idEdificioHallazgo != null && !Objects.equals(idSieHallazgo, idEdificioHallazgo)) {
                continue;
            }

            String tipo = v.getTipoDiscrepancia() != null ? v.getTipoDiscrepancia() : TIPO_DISC_FUERA_PERIMETRO;
            if (TIPO_DISC_OTRA_UE_EDIFICIO.equals(tipo))
                porOtraUe++;
            else if (TIPO_DISC_AMBIENTE_OTRA_UE.equals(tipo))
                porAmbienteAjeno++;
            else
                porFueraPerimetro++;

            if (!tipoFiltro.isEmpty() && !tipoFiltro.equals("TODOS") && !tipoFiltro.equals(tipo)) {
                continue;
            }

            String codigo = act != null && act.getCodigoPatrimonial() != null ? act.getCodigoPatrimonial() : "";
            String nombreBien = act != null && act.getCatalogoBien() != null
                    && act.getCatalogoBien().getNombreBien() != null
                            ? act.getCatalogoBien().getNombreBien()
                            : "Bien Mueble";
            if (!q.isEmpty() && !codigo.toLowerCase().contains(q) && !nombreBien.toLowerCase().contains(q)) {
                continue;
            }

            Usuario dirCustodio = resolverDirectorCustodioActivo(ueProp, act);
            String nomDirector = dirCustodio != null ? formatearNombreUsuario(dirCustodio)
                    : (act != null ? resolverNombreUsuario(act.getUsuarioCustodio()) : null);

            items.add(DiscrepanciasUbicacionResponseDTO.DiscrepanciaUbicacionItemDTO.builder()
                    .idVerificacion(v.getIdVerificacion())
                    .idActivo(act != null ? act.getIdActivo() : null)
                    .fechaVerificacion(v.getFechaVerificacion())
                    .codigoPatrimonial(codigo)
                    .nombreBien(nombreBien)
                    .idUePropietaria(idUeProp)
                    .nombreUePropietaria(ueProp != null ? ueProp.getNombreColegio() : "Sin U.E. asignada")
                    .nombreDirectorCustodio(nomDirector != null ? nomDirector : "Sin custodio")
                    .idEdificioHallazgo(idSieHallazgo)
                    .nombreEdificioHallazgo(
                            v.getSieInfraestructura() != null ? v.getSieInfraestructura().getNombreEdificio() : "-")
                    .nombreAmbienteHallazgo(
                            v.getAmbienteEscaneado() != null ? v.getAmbienteEscaneado().getNombreAmbiente()
                                    : "Escaneo Libre")
                    .perteneceUe(false)
                    .tipoDiscrepancia(tipo)
                    .lugarHallazgo(v.getLugarHallazgo())
                    .distanciaMetros(v.getDistanciaPerimetroM())
                    .dentroPerimetro(v.getDentroPerimetro())
                    .latitud(v.getLatitud())
                    .longitud(v.getLongitud())
                    .nombreInspector(
                            v.getUsuarioVerificador() != null ? formatearNombreUsuario(v.getUsuarioVerificador()) : "-")
                    .build());
        }

        return DiscrepanciasUbicacionResponseDTO.builder()
                .totalDiscrepancias(porOtraUe + porAmbienteAjeno + porFueraPerimetro)
                .porOtraUe(porOtraUe)
                .porAmbienteAjeno(porAmbienteAjeno)
                .porFueraPerimetro(porFueraPerimetro)
                .esVistaGlobal(esGlobal)
                .discrepancias(items)
                .build();
    }

    // =========================================================================
    // DETECCIÓN DE HALLAZGO FUERA DE U.E. / PERÍMETRO Y DOBLE NOTIFICACIÓN
    // =========================================================================

    private record EvaluacionDiscrepancia(
            boolean perteneceUe,
            String tipoDiscrepancia,
            String lugarHallazgo,
            UnidadEducativa ueOficial,
            SieInfraestructura predioOficial) {
        static EvaluacionDiscrepancia conforme(UnidadEducativa ueOficial, SieInfraestructura predioOficial) {
            return new EvaluacionDiscrepancia(true, null, null, ueOficial, predioOficial);
        }
    }

    private record ResultadoAlertaUbicacion(
            boolean perteneceUe,
            String tipoDiscrepancia,
            String lugarHallazgo,
            boolean alertaDirectorEnviada,
            boolean alertaUbmEnviada,
            String destinatario) {
        static ResultadoAlertaUbicacion conforme() {
            return new ResultadoAlertaUbicacion(true, null, null, false, false, null);
        }

        static ResultadoAlertaUbicacion sinAlerta(EvaluacionDiscrepancia eval) {
            return new ResultadoAlertaUbicacion(
                    eval.perteneceUe(), eval.tipoDiscrepancia(), eval.lugarHallazgo(), false, false, null);
        }
    }

    private EvaluacionDiscrepancia evaluarDiscrepanciaUbicacion(
            ActivoFijo activo,
            SieInfraestructura predioInspeccion,
            Ambiente ambienteInspeccion,
            Double lat,
            Double lon,
            ValidarUbicacionResponseDTO gpsContraPredio) {
        if (activo == null || Boolean.TRUE.equals(activo.getMarcaBaja())) {
            return EvaluacionDiscrepancia.conforme(null, null);
        }

        Ambiente ambOficial = activo.getAmbiente();
        SieInfraestructura predioOficial = ambOficial != null ? ambOficial.getSieInfraestructura() : null;
        UnidadEducativa ueOficial = ambOficial != null ? ambOficial.getUnidadEducativa() : null;
        if (ueOficial == null && predioOficial != null) {
            ueOficial = predioOficial.getUeResponsable();
        }

        boolean otroPredio = predioInspeccion != null && predioOficial != null
                && !Objects.equals(predioInspeccion.getIdSieInfraestructura(), predioOficial.getIdSieInfraestructura());
        boolean ambienteExclusivoOtraUe = ambienteInspeccion != null
                && ambienteInspeccion.getUnidadEducativa() != null
                && ueOficial != null
                && !Objects.equals(ambienteInspeccion.getUnidadEducativa().getIdUe(), ueOficial.getIdUe());
        boolean fueraDePerimetro = gpsContraPredio != null
                && Boolean.TRUE.equals(gpsContraPredio.getPoligonoDisponible())
                && lat != null && lon != null
                && !Boolean.TRUE.equals(gpsContraPredio.getDentroPerimetro());

        if (!otroPredio && !ambienteExclusivoOtraUe && !fueraDePerimetro) {
            return EvaluacionDiscrepancia.conforme(ueOficial, predioOficial);
        }

        String tipoDiscrepancia = otroPredio
                ? TIPO_DISC_OTRA_UE_EDIFICIO
                : (ambienteExclusivoOtraUe ? TIPO_DISC_AMBIENTE_OTRA_UE : TIPO_DISC_FUERA_PERIMETRO);

        String lugarHallazgo = resolverLugarHallazgo(
                predioOficial, predioInspeccion, ambienteInspeccion,
                otroPredio, ambienteExclusivoOtraUe, fueraDePerimetro,
                lat, lon, gpsContraPredio);

        return new EvaluacionDiscrepancia(false, tipoDiscrepancia, lugarHallazgo, ueOficial, predioOficial);
    }

    private ResultadoAlertaUbicacion emitirAlertasDiscrepancia(
            ActivoFijo activo,
            EvaluacionDiscrepancia eval,
            Usuario operador,
            LocalDateTime fechaHora) {
        if (eval.perteneceUe() || activo == null) {
            return ResultadoAlertaUbicacion.conforme();
        }

        UnidadEducativa ueOficial = eval.ueOficial();
        SieInfraestructura predioOficial = eval.predioOficial();
        Usuario destinatario = resolverDirectorCustodioActivo(ueOficial, activo);

        String nombreUeOficial = ueOficial != null && ueOficial.getNombreColegio() != null
                ? ueOficial.getNombreColegio()
                : (predioOficial != null ? predioOficial.getNombreEdificio() : "Unidad Educativa asignada");
        String nombreDirector = destinatario != null ? formatearNombreUsuario(destinatario) : "Director Custodio";
        String etiquetaDestinatario = destinatario != null ? (nombreDirector + " — " + nombreUeOficial) : null;

        String nombreBien = activo.getCatalogoBien() != null && activo.getCatalogoBien().getNombreBien() != null
                ? activo.getCatalogoBien().getNombreBien()
                : "Bien Mueble";
        String nombreVerificador = formatearNombreUsuario(operador);
        String rolVerificador = formatearNombreRol(operador != null ? operador.getRol() : null);

        boolean alertaDirectorEnviada = false;
        boolean alertaUbmEnviada = false;

        if (notificacionService == null) {
            return new ResultadoAlertaUbicacion(false, eval.tipoDiscrepancia(), eval.lugarHallazgo(), false, false,
                    etiquetaDestinatario);
        }

        // 1. Notificación al Director Custodio (Rol 4)
        if (destinatario != null) {
            boolean yaNotificadoDir = false;
            if (notificacionRepository != null && activo.getCodigoPatrimonial() != null) {
                try {
                    yaNotificadoDir = notificacionRepository
                            .existsByUsuarioDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
                                    destinatario.getIdUsuario(),
                                    TITULO_ALERTA_UBICACION,
                                    activo.getCodigoPatrimonial(),
                                    fechaHora.minusMinutes(VENTANA_ANTISPAM_MINUTOS));
                } catch (Exception ex) {
                    log.debug("Aviso anti-spam Director: {}", ex.getMessage());
                }
            }
            if (!yaNotificadoDir) {
                String mensajeDirector = "Activo " + activo.getCodigoPatrimonial() + " (" + nombreBien
                        + ") perteneciente a "
                        + nombreUeOficial + " fue detectado fuera de su ubicación oficial. "
                        + eval.lugarHallazgo() + ". "
                        + "Inspección realizada por: " + nombreVerificador + " (" + rolVerificador + ") el "
                        + fechaHora.format(FMT_FECHA) + ".";
                try {
                    notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                            .usuarioDestino(destinatario.getIdUsuario())
                            .rolDestino(destinatario.getRol() != null ? destinatario.getRol() : 4)
                            .tipoNotificacion(1)
                            .tituloAlerta(TITULO_ALERTA_UBICACION)
                            .mensajeAlerta(mensajeDirector)
                            .build());
                    alertaDirectorEnviada = true;
                } catch (Exception ex) {
                    log.warn("No se pudo emitir la notificación al Director Custodio para activo {}: {}",
                            activo.getCodigoPatrimonial(), ex.getMessage());
                }
            }
        }

        // 2. Notificación transversal a ADMIN_UBM (Rol 1, usuarioDestino = null)
        boolean yaNotificadoUbm = false;
        if (notificacionRepository != null && activo.getCodigoPatrimonial() != null) {
            try {
                yaNotificadoUbm = notificacionRepository
                        .existsByUsuarioDestinoIsNullAndRolDestinoAndTituloAlertaAndMensajeAlertaContainingAndFechaEmisionAfter(
                                1,
                                TITULO_ALERTA_UBM_UBICACION,
                                activo.getCodigoPatrimonial(),
                                fechaHora.minusMinutes(VENTANA_ANTISPAM_MINUTOS));
            } catch (Exception ex) {
                log.debug("Aviso anti-spam UBM: {}", ex.getMessage());
            }
        }
        if (!yaNotificadoUbm) {
            String mensajeUbm = "[CONTROL GLOBAL UBM] Activo " + activo.getCodigoPatrimonial() + " (" + nombreBien
                    + ") de " + nombreUeOficial + " (Director Custodio: " + nombreDirector
                    + ") fue hallado fuera de su U.E. "
                    + eval.lugarHallazgo() + ". Tipo: " + eval.tipoDiscrepancia()
                    + ". Inspector: " + nombreVerificador + " (" + rolVerificador + ") el "
                    + fechaHora.format(FMT_FECHA) + ".";
            try {
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                        .usuarioDestino(null)
                        .rolDestino(1)
                        .tipoNotificacion(5)
                        .tituloAlerta(TITULO_ALERTA_UBM_UBICACION)
                        .mensajeAlerta(mensajeUbm)
                        .build());
                alertaUbmEnviada = true;
            } catch (Exception ex) {
                log.warn("No se pudo emitir la notificación a UBM para activo {}: {}",
                        activo.getCodigoPatrimonial(), ex.getMessage());
            }
        }

        return new ResultadoAlertaUbicacion(
                false, eval.tipoDiscrepancia(), eval.lugarHallazgo(),
                alertaDirectorEnviada, alertaUbmEnviada, etiquetaDestinatario);
    }

    private String resolverLugarHallazgo(
            SieInfraestructura predioOficial,
            SieInfraestructura predioInspeccion,
            Ambiente ambienteInspeccion,
            boolean otroPredio,
            boolean ambienteExclusivoOtraUe,
            boolean fueraDePerimetro,
            Double lat,
            Double lon,
            ValidarUbicacionResponseDTO gps) {
        StringBuilder sb = new StringBuilder();

        if (otroPredio || ambienteExclusivoOtraUe) {
            sb.append("Hallado en ");
            if (predioInspeccion != null && predioInspeccion.getNombreEdificio() != null) {
                sb.append("Edificio SIE \"").append(predioInspeccion.getNombreEdificio()).append("\"");
            }
            UnidadEducativa ueHallazgo = ambienteInspeccion != null && ambienteInspeccion.getUnidadEducativa() != null
                    ? ambienteInspeccion.getUnidadEducativa()
                    : (predioInspeccion != null ? predioInspeccion.getUeResponsable() : null);
            if (ueHallazgo != null && ueHallazgo.getNombreColegio() != null) {
                if (sb.length() > 11)
                    sb.append(" / ");
                sb.append("U.E. \"").append(ueHallazgo.getNombreColegio()).append("\"");
            }
            if (ambienteInspeccion != null && ambienteInspeccion.getNombreAmbiente() != null) {
                sb.append(", Ambiente \"").append(ambienteInspeccion.getNombreAmbiente()).append("\"");
            }
            if (fueraDePerimetro && lat != null && lon != null) {
                sb.append(String.format(Locale.US, " (GPS: %.6f, %.6f)", lat, lon));
            }
            return sb.toString();
        }

        // Fuera de perímetro GPS: buscar si las coordenadas coinciden con otro edificio
        // SIE con WKT válido
        if (lat != null && lon != null) {
            SieInfraestructura otroPredioCoincidente = buscarOtroPredioPorCoordenadas(predioOficial, lat, lon);
            if (otroPredioCoincidente != null) {
                String uesTexto = obtenerListadoUesDePredio(otroPredioCoincidente);
                sb.append("Hallado dentro del predio de otro establecimiento: ")
                        .append(otroPredioCoincidente.getNombreEdificio());
                if (!uesTexto.isEmpty()) {
                    sb.append(" (U.E.: ").append(uesTexto).append(")");
                }
                sb.append(String.format(Locale.US, " (GPS: %.6f, %.6f)", lat, lon));
                return sb.toString();
            }
        }

        String distTexto = gps != null && gps.getDistanciaMetros() != null
                ? String.format(Locale.US, "%.1f", gps.getDistanciaMetros())
                : "N/D";
        sb.append("Hallado fuera del perímetro de su U.E. oficial a ").append(distTexto).append(" m");
        if (lat != null && lon != null) {
            sb.append(String.format(Locale.US, " (GPS: %.6f, %.6f)", lat, lon));
        }
        return sb.toString();
    }

    private SieInfraestructura buscarOtroPredioPorCoordenadas(SieInfraestructura predioOficial, double lat,
            double lon) {
        if (sieInfraestructuraRepository == null)
            return null;
        try {
            List<SieInfraestructura> predios = sieInfraestructuraRepository.findAll();
            if (predios == null || predios.isEmpty())
                return null;

            SieInfraestructura mejorCoincidencia = null;
            double menorDistancia = Double.MAX_VALUE;
            Integer idOficial = predioOficial != null ? predioOficial.getIdSieInfraestructura() : null;

            for (SieInfraestructura p : predios) {
                if (p == null || Boolean.TRUE.equals(p.getMarcaBaja()))
                    continue;
                if (idOficial != null && Objects.equals(idOficial, p.getIdSieInfraestructura()))
                    continue;
                List<double[]> vertices = parsearPoligonoWkt(p.getAreaPoligonoGps());
                if (vertices.isEmpty())
                    continue;
                double dist = calcularDistanciaPoligonoMetros(lat, lon, vertices);
                if (dist <= TOLERANCIA_PERIMETRO_METROS && dist < menorDistancia) {
                    menorDistancia = dist;
                    mejorCoincidencia = p;
                }
            }
            return mejorCoincidencia;
        } catch (Exception ex) {
            log.debug("Aviso al resolver predio por coordenadas: {}", ex.getMessage());
            return null;
        }
    }

    private String obtenerListadoUesDePredio(SieInfraestructura predio) {
        if (predio == null || predio.getIdSieInfraestructura() == null || unidadEducativaRepository == null) {
            return "";
        }
        try {
            List<UnidadEducativa> ues = unidadEducativaRepository
                    .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(
                            predio.getIdSieInfraestructura());
            if (ues == null || ues.isEmpty()) {
                return predio.getUeResponsable() != null && predio.getUeResponsable().getNombreColegio() != null
                        ? predio.getUeResponsable().getNombreColegio()
                        : "";
            }
            return ues.stream()
                    .map(UnidadEducativa::getNombreColegio)
                    .filter(Objects::nonNull)
                    .collect(Collectors.joining(", "));
        } catch (Exception ex) {
            return "";
        }
    }

    private Usuario resolverDirectorCustodioActivo(UnidadEducativa ueOficial, ActivoFijo activo) {
        if (usuarioRepository == null)
            return null;
        Integer idTitular = ueOficial != null ? ueOficial.getUsuarioDirectorTitularActual() : null;
        if (idTitular != null) {
            Usuario titular = usuarioRepository.findById(idTitular).orElse(null);
            if (titular != null && !Boolean.TRUE.equals(titular.getMarcaBaja())) {
                return titular;
            }
        }
        Integer idCustodio = activo != null ? activo.getUsuarioCustodio() : null;
        if (idCustodio != null && !Objects.equals(idCustodio, idTitular)) {
            Usuario custodio = usuarioRepository.findById(idCustodio).orElse(null);
            if (custodio != null && !Boolean.TRUE.equals(custodio.getMarcaBaja())) {
                return custodio;
            }
        }
        return null;
    }

    private String formatearNombreRol(Integer rol) {
        if (rol == null)
            return "Personal";
        return switch (rol) {
            case 1 -> "Admin UBM";
            case 2 -> "Inspector Patrimonial";
            case 3 -> "DME";
            case 4 -> "Director U.E.";
            case 5 -> "Secretaría";
            case 6 -> "Conserje";
            default -> "Rol " + rol;
        };
    }

    // =========================================================================
    // HELPERS AUXILIARES
    // =========================================================================

    private Map<Integer, VerificacionPerimetral> cargarUltimasVerificaciones(List<ActivoFijo> activos) {
        if (activos == null || activos.isEmpty()) {
            return Collections.emptyMap();
        }
        List<Integer> ids = activos.stream().map(ActivoFijo::getIdActivo).filter(Objects::nonNull).toList();
        if (ids.isEmpty())
            return Collections.emptyMap();

        List<VerificacionPerimetral> lista = verificacionRepository
                .findByActivo_IdActivoInOrderByFechaVerificacionDesc(ids);
        Map<Integer, VerificacionPerimetral> ultimas = new HashMap<>();
        if (lista != null) {
            for (VerificacionPerimetral v : lista) {
                if (v.getActivo() != null && v.getActivo().getIdActivo() != null) {
                    ultimas.putIfAbsent(v.getActivo().getIdActivo(), v);
                }
            }
        }
        return ultimas;
    }

    private Map<Integer, String> cargarMapaCategoriasConceptos() {
        if (conceptoRepository == null)
            return Collections.emptyMap();
        try {
            List<Concepto> conceptos = conceptoRepository.findByGrupoIdAndMarcaBajaFalseOrderByCodigoAsc(6);
            Map<Integer, String> mapa = new HashMap<>();
            if (conceptos != null) {
                for (Concepto c : conceptos) {
                    if (c.getCodigo() != null && c.getDescripcion() != null && !c.getDescripcion().isBlank()) {
                        mapa.put(c.getCodigo(), c.getDescripcion().trim());
                    }
                }
            }
            return mapa;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    private String resolverNombreCategoria(Integer cat, Map<Integer, String> mapaConceptos) {
        if (cat == null)
            return CatalogoActivoServiceImpl.formatearNombreCategoria(null);
        if (mapaConceptos != null && mapaConceptos.containsKey(cat)) {
            return mapaConceptos.get(cat);
        }
        return CatalogoActivoServiceImpl.formatearNombreCategoria(cat);
    }

    private String resolverNombreUsuario(Integer idUsuario) {
        if (idUsuario == null || usuarioRepository == null)
            return null;
        return usuarioRepository.findById(idUsuario)
                .map(this::formatearNombreUsuario)
                .orElse(null);
    }

    private String formatearNombreUsuario(Usuario u) {
        if (u == null)
            return "-";
        String nom = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        return nom.isEmpty() ? ("Usuario #" + u.getIdUsuario()) : nom;
    }

    private String limitarObservacion(String obs) {
        if (obs == null)
            return null;
        String trimmed = obs.trim();
        if (trimmed.isEmpty())
            return null;
        return trimmed.length() > 300 ? trimmed.substring(0, 300) : trimmed;
    }

    private void agregarFilaMeta(PdfPTable table, String label, String valor, Font fLabel, Font fVal) {
        PdfPCell c1 = new PdfPCell(new Phrase(label, fLabel));
        c1.setBorderColor(new Color(226, 232, 240));
        c1.setBackgroundColor(new Color(248, 250, 252));
        c1.setPadding(4f);
        PdfPCell c2 = new PdfPCell(new Phrase(valor != null ? valor : "-", fVal));
        c2.setBorderColor(new Color(226, 232, 240));
        c2.setPadding(4f);
        table.addCell(c1);
        table.addCell(c2);
    }

    private PdfPTable crearTablaBienes(String[] columnas, Font fontHeader) {
        PdfPTable table = new PdfPTable(columnas.length);
        table.setWidthPercentage(100);
        if (columnas.length == 4) {
            try {
                table.setWidths(new float[] { 24f, 34f, 21f, 21f });
            } catch (Exception ignored) {
                // Fallback a distribución equitativa si OpenPDF rechaza anchos
            }
        }
        table.setHeaderRows(1);
        for (String col : columnas) {
            PdfPCell cell = new PdfPCell(new Phrase(col, fontHeader));
            cell.setBackgroundColor(new Color(241, 245, 249));
            cell.setBorderColor(new Color(203, 213, 225));
            cell.setPadding(4f);
            table.addCell(cell);
        }
        return table;
    }

    private PdfPCell celda(String texto, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(texto != null ? texto : "-", font));
        cell.setBorderColor(new Color(226, 232, 240));
        cell.setPadding(3.5f);
        return cell;
    }

    private void agregarFilaVacia(PdfPTable table, int colspan, String msg, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(msg, font));
        cell.setColspan(colspan);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(6f);
        cell.setBorderColor(new Color(226, 232, 240));
        table.addCell(cell);
    }
}
