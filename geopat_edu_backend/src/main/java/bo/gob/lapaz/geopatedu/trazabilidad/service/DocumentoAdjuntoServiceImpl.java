package bo.gob.lapaz.geopatedu.trazabilidad.service;

import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.SieInfraestructura;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudIncorporacion;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudIncorporacionRepository;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.dto.DocumentoAdjuntoDTO;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DocumentoAdjuntoTramite;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DocumentoAdjuntoTramiteRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentoAdjuntoServiceImpl implements DocumentoAdjuntoService {

    public static final long MAX_BYTES_ADJUNTO = 15L * 1024L * 1024L; // 15 MB
    public static final int MAX_ADJUNTOS_POR_TRAMITE = 10;

    private final DocumentoAdjuntoTramiteRepository adjuntoRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final SolicitudIncorporacionRepository solicitudIncorporacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final BitacoraAuditoriaService bitacoraAuditoriaService;

    // =========================================================================
    // BAJAS / REPORTE DE DAÑOS (historial_movimientos)
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoAdjuntoDTO> listarAdjuntosBaja(Integer idMovimiento, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        HistorialMovimiento mov = buscarMovimiento(idMovimiento);
        validarAccesoLecturaBaja(operador, mov);

        List<DocumentoAdjuntoTramite> activos = adjuntoRepository
                .findByHistorialMovimiento_IdMovimientoAndMarcaBajaFalseOrderByFechaSubidaAsc(idMovimiento);

        if (activos == null || activos.isEmpty()) {
            return List.of();
        }
        return activos.stream().map(this::mapearADto).toList();
    }

    @Override
    @Transactional
    public DocumentoAdjuntoDTO subirAdjuntoBaja(
            Integer idMovimiento,
            byte[] bytes,
            String nombreArchivo,
            String tipoDocumento,
            String descripcion,
            Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        HistorialMovimiento mov = buscarMovimiento(idMovimiento);
        validarAccesoEscrituraBaja(operador, mov);

        long actuales = adjuntoRepository.countByHistorialMovimiento_IdMovimientoAndMarcaBajaFalse(idMovimiento);
        if (actuales >= MAX_ADJUNTOS_POR_TRAMITE) {
            throw new IllegalArgumentException(
                    "Se alcanzó el límite máximo de " + MAX_ADJUNTOS_POR_TRAMITE + " archivos adjuntos activos por trámite.");
        }

        String contentType = validarYDetectarContentType(bytes);
        String sha256 = calcularSha256(bytes);
        String nombreLimpio = limpiarNombreArchivo(nombreArchivo, contentType, "adjunto_baja_" + idMovimiento);
        String tipoLimpio = limpiarTipoDocumento(tipoDocumento, contentType, "OTRO_RESPALDO");
        LocalDateTime ahora = LocalDateTime.now();

        DocumentoAdjuntoTramite adj = DocumentoAdjuntoTramite.builder()
                .historialMovimiento(mov)
                .tipoDocumento(tipoLimpio)
                .descripcion(limpiarDescripcion(descripcion))
                .nombreArchivo(nombreLimpio)
                .contentType(contentType)
                .tamanoBytes((long) bytes.length)
                .hashSha256(sha256)
                .archivoBytes(bytes)
                .usuarioSubida(operador)
                .fechaSubida(ahora)
                .marcaBaja(false)
                .build();

        DocumentoAdjuntoTramite guardado = adjuntoRepository.save(adj);
        registrarBitacoraAdjunto(
                operador.getIdUsuario(),
                "CARGA_ADJUNTO_TRAMITE",
                guardado.getIdAdjunto(),
                String.format("Carga de adjunto '%s' (tipo: %s, %d bytes) en trámite de baja #%d",
                        guardado.getNombreArchivo(), guardado.getTipoDocumento(), guardado.getTamanoBytes(), idMovimiento),
                mov.getCodigoVerificacionUuid());
        return mapearADto(guardado);
    }

    @Override
    @Transactional
    public List<DocumentoAdjuntoDTO> subirAdjuntosBajaLote(
            Integer idMovimiento,
            List<ArchivoEntrada> archivos,
            Integer idUsuarioOperador) {
        if (archivos == null || archivos.isEmpty()) {
            throw new IllegalArgumentException("Debe adjuntar al menos un archivo.");
        }
        List<DocumentoAdjuntoDTO> resultados = new ArrayList<>();
        for (ArchivoEntrada item : archivos) {
            resultados.add(subirAdjuntoBaja(
                    idMovimiento,
                    item.bytes(),
                    item.nombreArchivo(),
                    item.tipoDocumento(),
                    item.descripcion(),
                    idUsuarioOperador));
        }
        return resultados;
    }

    @Override
    @Transactional(readOnly = true)
    public DescargaAdjuntoResult descargarAdjuntoBaja(Integer idMovimiento, Long idAdjunto, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        HistorialMovimiento mov = buscarMovimiento(idMovimiento);
        validarAccesoLecturaBaja(operador, mov);

        DocumentoAdjuntoTramite adj = adjuntoRepository.findById(idAdjunto)
                .filter(a -> !Boolean.TRUE.equals(a.getMarcaBaja()))
                .filter(a -> a.getHistorialMovimiento() != null
                        && Objects.equals(a.getHistorialMovimiento().getIdMovimiento(), idMovimiento))
                .orElseThrow(() -> new IllegalArgumentException("Archivo adjunto no encontrado para el trámite de baja #" + idMovimiento));

        return new DescargaAdjuntoResult(adj.getArchivoBytes(), adj.getNombreArchivo(), adj.getContentType());
    }

    @Override
    @Transactional
    public void eliminarAdjuntoBaja(Integer idMovimiento, Long idAdjunto, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        HistorialMovimiento mov = buscarMovimiento(idMovimiento);
        validarAccesoEscrituraBaja(operador, mov);

        DocumentoAdjuntoTramite adj = adjuntoRepository.findById(idAdjunto)
                .filter(a -> !Boolean.TRUE.equals(a.getMarcaBaja()))
                .filter(a -> a.getHistorialMovimiento() != null
                        && Objects.equals(a.getHistorialMovimiento().getIdMovimiento(), idMovimiento))
                .orElseThrow(() -> new IllegalArgumentException("Archivo adjunto no encontrado para el trámite de baja #" + idMovimiento));

        adj.setMarcaBaja(true);
        adjuntoRepository.save(adj);
        registrarBitacoraAdjunto(
                operador.getIdUsuario(),
                "ELIMINACION_ADJUNTO_TRAMITE",
                adj.getIdAdjunto(),
                String.format("Eliminación lógica de adjunto '%s' (tipo: %s) en trámite de baja #%d",
                        adj.getNombreArchivo(), adj.getTipoDocumento(), idMovimiento),
                mov.getCodigoVerificacionUuid());
    }

    // =========================================================================
    // DONACIONES E INCORPORACIONES (solicitudes_incorporacion)
    // =========================================================================

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoAdjuntoDTO> listarAdjuntosIncorporacion(Integer idSolicitudInc, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        SolicitudIncorporacion sol = buscarSolicitudIncorporacion(idSolicitudInc);
        validarAccesoLecturaIncorporacion(operador, sol);

        List<DocumentoAdjuntoTramite> activos = adjuntoRepository
                .findBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalseOrderByFechaSubidaAsc(idSolicitudInc);

        if (activos != null && !activos.isEmpty()) {
            return activos.stream().map(this::mapearADto).toList();
        }

        // Retrocompatibilidad: si aún tiene 0 filas en documentos_adjuntos_tramite pero tiene documento_acta legado
        List<DocumentoAdjuntoDTO> lista = new ArrayList<>();
        if (sol.getDocumentoActa() != null && sol.getDocumentoActa().length > 0) {
            lista.add(DocumentoAdjuntoDTO.builder()
                    .idAdjunto(null)
                    .idSolicitudInc(idSolicitudInc)
                    .tipoDocumento("Acta / Respaldo Principal")
                    .descripcion("Documento PDF principal registrado en la solicitud de incorporación")
                    .nombreArchivo("documento-respaldo-" + idSolicitudInc + ".pdf")
                    .contentType("application/pdf")
                    .tamanoBytes((long) sol.getDocumentoActa().length)
                    .usuarioSubida(sol.getUsuarioDirector())
                    .nombreUsuarioSubida(resolverNombreUsuario(sol.getUsuarioDirector()))
                    .fechaSubida(sol.getFechaRegistro())
                    .esLegado(true)
                    .build());
        }
        return lista;
    }

    @Override
    @Transactional
    public DocumentoAdjuntoDTO subirAdjuntoIncorporacion(
            Integer idSolicitudInc,
            byte[] bytes,
            String nombreArchivo,
            String tipoDocumento,
            String descripcion,
            Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        SolicitudIncorporacion sol = buscarSolicitudIncorporacion(idSolicitudInc);
        validarAccesoEscrituraIncorporacion(operador, sol);

        long actuales = adjuntoRepository.countBySolicitudIncorporacion_IdSolicitudIncAndMarcaBajaFalse(idSolicitudInc);
        if (actuales >= MAX_ADJUNTOS_POR_TRAMITE) {
            throw new IllegalArgumentException(
                    "Se alcanzó el límite máximo de " + MAX_ADJUNTOS_POR_TRAMITE + " archivos adjuntos activos por trámite.");
        }

        String contentType = validarYDetectarContentType(bytes);
        String sha256 = calcularSha256(bytes);
        String nombreLimpio = limpiarNombreArchivo(nombreArchivo, contentType, "adjunto_incorporacion_" + idSolicitudInc);
        String tipoLimpio = limpiarTipoDocumento(tipoDocumento, contentType, "OTRO_RESPALDO");

        DocumentoAdjuntoTramite adj = DocumentoAdjuntoTramite.builder()
                .solicitudIncorporacion(sol)
                .tipoDocumento(tipoLimpio)
                .descripcion(limpiarDescripcion(descripcion))
                .nombreArchivo(nombreLimpio)
                .contentType(contentType)
                .tamanoBytes((long) bytes.length)
                .hashSha256(sha256)
                .archivoBytes(bytes)
                .usuarioSubida(operador)
                .fechaSubida(LocalDateTime.now())
                .marcaBaja(false)
                .build();

        DocumentoAdjuntoTramite guardado = adjuntoRepository.save(adj);
        registrarBitacoraAdjunto(
                operador.getIdUsuario(),
                "CARGA_ADJUNTO_TRAMITE",
                guardado.getIdAdjunto(),
                String.format("Carga de adjunto '%s' (tipo: %s, %d bytes) en solicitud de incorporación #%d",
                        guardado.getNombreArchivo(), guardado.getTipoDocumento(), guardado.getTamanoBytes(), idSolicitudInc),
                null);
        return mapearADto(guardado);
    }

    @Override
    @Transactional
    public List<DocumentoAdjuntoDTO> subirAdjuntosIncorporacionLote(
            Integer idSolicitudInc,
            List<ArchivoEntrada> archivos,
            Integer idUsuarioOperador) {
        if (archivos == null || archivos.isEmpty()) {
            throw new IllegalArgumentException("Debe adjuntar al menos un archivo.");
        }
        List<DocumentoAdjuntoDTO> resultados = new ArrayList<>();
        for (ArchivoEntrada item : archivos) {
            resultados.add(subirAdjuntoIncorporacion(
                    idSolicitudInc,
                    item.bytes(),
                    item.nombreArchivo(),
                    item.tipoDocumento(),
                    item.descripcion(),
                    idUsuarioOperador));
        }
        return resultados;
    }

    @Override
    @Transactional(readOnly = true)
    public DescargaAdjuntoResult descargarAdjuntoIncorporacion(
            Integer idSolicitudInc, Long idAdjunto, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        SolicitudIncorporacion sol = buscarSolicitudIncorporacion(idSolicitudInc);
        validarAccesoLecturaIncorporacion(operador, sol);

        DocumentoAdjuntoTramite adj = adjuntoRepository.findById(idAdjunto)
                .filter(a -> !Boolean.TRUE.equals(a.getMarcaBaja()))
                .filter(a -> a.getSolicitudIncorporacion() != null
                        && Objects.equals(a.getSolicitudIncorporacion().getIdSolicitudInc(), idSolicitudInc))
                .orElseThrow(() -> new IllegalArgumentException("Archivo adjunto no encontrado para la solicitud #" + idSolicitudInc));

        return new DescargaAdjuntoResult(adj.getArchivoBytes(), adj.getNombreArchivo(), adj.getContentType());
    }

    @Override
    @Transactional
    public void eliminarAdjuntoIncorporacion(Integer idSolicitudInc, Long idAdjunto, Integer idUsuarioOperador) {
        Usuario operador = resolverOperador(idUsuarioOperador);
        SolicitudIncorporacion sol = buscarSolicitudIncorporacion(idSolicitudInc);
        validarAccesoEscrituraIncorporacion(operador, sol);

        DocumentoAdjuntoTramite adj = adjuntoRepository.findById(idAdjunto)
                .filter(a -> !Boolean.TRUE.equals(a.getMarcaBaja()))
                .filter(a -> a.getSolicitudIncorporacion() != null
                        && Objects.equals(a.getSolicitudIncorporacion().getIdSolicitudInc(), idSolicitudInc))
                .orElseThrow(() -> new IllegalArgumentException("Archivo adjunto no encontrado para la solicitud #" + idSolicitudInc));

        adj.setMarcaBaja(true);
        adjuntoRepository.save(adj);
        registrarBitacoraAdjunto(
                operador.getIdUsuario(),
                "ELIMINACION_ADJUNTO_TRAMITE",
                adj.getIdAdjunto(),
                String.format("Eliminación lógica de adjunto '%s' (tipo: %s) en solicitud de incorporación #%d",
                        adj.getNombreArchivo(), adj.getTipoDocumento(), idSolicitudInc),
                null);
    }

    // =========================================================================
    // VALIDACIONES DE ARCHIVO (FIRMA MÁGICA REAL), RBAC Y HELPERS
    // =========================================================================

    public static String validarYDetectarContentType(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("El archivo adjunto está vacío (0 bytes).");
        }
        if (bytes.length > MAX_BYTES_ADJUNTO) {
            throw new IllegalArgumentException("El archivo adjunto excede el tamaño máximo permitido de 15 MB.");
        }
        // PDF: %PDF (25 50 44 46)
        if (bytes.length >= 4
                && bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44 && bytes[3] == 0x46) {
            return "application/pdf";
        }
        // JPEG: FF D8 FF
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        // PNG: 89 50 4E 47
        if (bytes.length >= 4
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return "image/png";
        }
        // WebP: RIFF....WEBP
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        throw new IllegalArgumentException(
                "Formato de archivo no permitido o dañado. Solo se admiten documentos PDF o imágenes JPEG, PNG y WebP válidas.");
    }

    private Usuario resolverOperador(Integer idUsuarioOperador) {
        if (idUsuarioOperador == null) {
            throw new SecurityException("Acceso denegado: usuario operador no identificado.");
        }
        return usuarioRepository.findById(idUsuarioOperador)
                .filter(u -> !Boolean.TRUE.equals(u.getMarcaBaja()))
                .orElseThrow(() -> new SecurityException("Acceso denegado: usuario operador no encontrado o inactivo."));
    }

    private void validarAccesoLecturaBaja(Usuario operador, HistorialMovimiento mov) {
        Integer rol = operador.getRol();
        if (Objects.equals(rol, 1) || Objects.equals(rol, 3)) {
            return;
        }
        if ((Objects.equals(rol, 4) || Objects.equals(rol, 5) || Objects.equals(rol, 6))
                && tieneJurisdiccionBaja(operador, mov)) {
            return;
        }
        throw new SecurityException(
                "Acceso denegado: no tiene jurisdicción sobre los documentos adjuntos de este trámite.");
    }

    private void validarAccesoLecturaIncorporacion(Usuario operador, SolicitudIncorporacion sol) {
        Integer rol = operador.getRol();
        if (Objects.equals(rol, 1) || Objects.equals(rol, 3)) {
            return;
        }
        UnidadEducativa ueSol = sol != null ? sol.getUnidadEducativa() : null;
        Integer idUeSol = ueSol != null ? ueSol.getIdUe() : null;
        Integer idUeOp = operador.getUnidadEducativa() != null ? operador.getUnidadEducativa().getIdUe() : null;
        if (Objects.equals(rol, 4) || Objects.equals(rol, 5)) {
            if (idUeSol != null && Objects.equals(idUeOp, idUeSol)) {
                return;
            }
            if (Objects.equals(rol, 4) && ueSol != null
                    && Objects.equals(ueSol.getUsuarioDirectorTitularActual(), operador.getIdUsuario())) {
                return;
            }
        }
        throw new SecurityException(
                "Acceso denegado: no tiene jurisdicción sobre los documentos adjuntos de este trámite.");
    }

    private boolean tieneJurisdiccionBaja(Usuario operador, HistorialMovimiento mov) {
        // 1. Quien emitió el reporte siempre tiene acceso a su propio trámite
        if (mov.getUsuarioEmisor() != null && Objects.equals(mov.getUsuarioEmisor(), operador.getIdUsuario())) {
            return true;
        }
        // 2. Custodio actual del activo
        ActivoFijo act = mov.getActivoFijo();
        if (act != null && act.getUsuarioCustodio() != null
                && Objects.equals(act.getUsuarioCustodio(), operador.getIdUsuario())) {
            return true;
        }
        UnidadEducativa ueOp = operador.getUnidadEducativa();
        Integer idUeOp = ueOp != null ? ueOp.getIdUe() : null;
        Integer idUeTramite = resolverIdUeMovimiento(mov);
        // 3. Misma U.E. propietaria del ambiente (o Director Titular actual de dicha U.E.)
        if (idUeOp != null && idUeTramite != null && Objects.equals(idUeOp, idUeTramite)) {
            return true;
        }
        Ambiente amb = act != null ? act.getAmbiente() : mov.getAmbienteOrigen();
        if (Objects.equals(operador.getRol(), 4) && amb != null && amb.getUnidadEducativa() != null
                && Objects.equals(amb.getUnidadEducativa().getUsuarioDirectorTitularActual(), operador.getIdUsuario())) {
            return true;
        }
        // 4. Ambiente compartido (unidadEducativa == null) dentro del mismo predio SIE del operador
        if (amb != null && amb.getUnidadEducativa() == null && amb.getSieInfraestructura() != null
                && ueOp != null && ueOp.getSieInfraestructura() != null
                && Objects.equals(amb.getSieInfraestructura().getIdSieInfraestructura(),
                        ueOp.getSieInfraestructura().getIdSieInfraestructura())) {
            return true;
        }
        return false;
    }

    private void validarAccesoEscrituraBaja(Usuario operador, HistorialMovimiento mov) {
        Integer rol = operador.getRol();
        boolean esUbm = Objects.equals(rol, 1);
        boolean personalAutorizado = (Objects.equals(rol, 4) || Objects.equals(rol, 5) || Objects.equals(rol, 6))
                && tieneJurisdiccionBaja(operador, mov);

        if (!esUbm && !personalAutorizado) {
            throw new SecurityException(
                    "Acceso denegado: solo personal autorizado de la Unidad Educativa del trámite o la UBM puede modificar los adjuntos.");
        }

        Integer estado = mov.getEstadoMovimiento();
        boolean cerrado = Objects.equals(estado, 4) || Objects.equals(estado, 6) || Objects.equals(estado, 7);
        if (cerrado && !esUbm) {
            throw new IllegalArgumentException(
                    "El trámite de baja ya fue cerrado y no admite nuevos adjuntos ni eliminaciones.");
        }
    }

    private void registrarBitacoraAdjunto(
            Integer idUsuario, String accion, Long idAdjunto, String detalle, String uuidRespaldo) {
        if (bitacoraAuditoriaService == null) {
            return;
        }
        try {
            bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                    .idUsuario(idUsuario)
                    .accionRealizada(accion)
                    .tablaAfectada("documentos_adjuntos_tramite")
                    .idRegistroAfectado(idAdjunto != null ? idAdjunto.intValue() : null)
                    .detalleCambio(detalle)
                    .codigoUuidRespaldo(uuidRespaldo)
                    .build());
        } catch (Exception ex) {
            log.warn("No se pudo registrar bitácora {} para adjunto {}: {}", accion, idAdjunto, ex.getMessage());
        }
    }

    private void validarAccesoEscrituraIncorporacion(Usuario operador, SolicitudIncorporacion sol) {
        Integer rol = operador.getRol();
        boolean esUbm = Objects.equals(rol, 1);
        Integer idUeSol = sol.getUnidadEducativa() != null ? sol.getUnidadEducativa().getIdUe() : null;
        Integer idUeOp = operador.getUnidadEducativa() != null ? operador.getUnidadEducativa().getIdUe() : null;
        boolean mismaUe = idUeSol != null && Objects.equals(idUeOp, idUeSol)
                && (Objects.equals(rol, 4) || Objects.equals(rol, 5));

        if (!esUbm && !mismaUe) {
            throw new SecurityException(
                    "Acceso denegado: solo el Director/Secretaría de la Unidad Educativa o la UBM puede modificar adjuntos de esta incorporación.");
        }

        Integer estado = sol.getEstadoTramite();
        boolean cerrado = Objects.equals(estado, 2); // 2 = Aprobado / Procesado
        if (cerrado && !esUbm) {
            throw new IllegalArgumentException(
                    "La solicitud de incorporación ya fue aprobada y procesada; no admite nuevos adjuntos ni eliminaciones.");
        }
    }

    private HistorialMovimiento buscarMovimiento(Integer idMovimiento) {
        if (idMovimiento == null) {
            throw new IllegalArgumentException("Debe indicar el identificador del trámite de baja.");
        }
        return historialMovimientoRepository.findById(idMovimiento)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el trámite de baja con ID: " + idMovimiento));
    }

    private SolicitudIncorporacion buscarSolicitudIncorporacion(Integer idSolicitudInc) {
        if (idSolicitudInc == null) {
            throw new IllegalArgumentException("Debe indicar el identificador de la solicitud de incorporación.");
        }
        return solicitudIncorporacionRepository.findById(idSolicitudInc)
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la solicitud de incorporación con ID: " + idSolicitudInc));
    }

    private Integer resolverIdUeMovimiento(HistorialMovimiento mov) {
        ActivoFijo act = mov.getActivoFijo();
        Ambiente amb = act != null ? act.getAmbiente() : mov.getAmbienteOrigen();
        if (amb == null) return null;
        if (amb.getUnidadEducativa() != null) {
            return amb.getUnidadEducativa().getIdUe();
        }
        SieInfraestructura sie = amb.getSieInfraestructura();
        if (sie != null && sie.getUeResponsable() != null) {
            return sie.getUeResponsable().getIdUe();
        }
        return null;
    }

    private DocumentoAdjuntoDTO mapearADto(DocumentoAdjuntoTramite a) {
        return DocumentoAdjuntoDTO.builder()
                .idAdjunto(a.getIdAdjunto())
                .idMovimiento(a.getHistorialMovimiento() != null ? a.getHistorialMovimiento().getIdMovimiento() : null)
                .idSolicitudInc(a.getSolicitudIncorporacion() != null ? a.getSolicitudIncorporacion().getIdSolicitudInc() : null)
                .tipoDocumento(a.getTipoDocumento())
                .descripcion(a.getDescripcion())
                .nombreArchivo(a.getNombreArchivo())
                .contentType(a.getContentType())
                .tamanoBytes(a.getTamanoBytes())
                .hashSha256(a.getHashSha256())
                .usuarioSubida(a.getUsuarioSubida() != null ? a.getUsuarioSubida().getIdUsuario() : null)
                .nombreUsuarioSubida(a.getUsuarioSubida() != null ? formatearNombreUsuario(a.getUsuarioSubida()) : null)
                .fechaSubida(a.getFechaSubida())
                .esLegado(false)
                .build();
    }

    private String resolverNombreUsuario(Integer idUsuario) {
        if (idUsuario == null) return null;
        return usuarioRepository.findById(idUsuario).map(this::formatearNombreUsuario).orElse(null);
    }

    private String formatearNombreUsuario(Usuario u) {
        String nom = ((u.getNombres() != null ? u.getNombres() : "") + " "
                + (u.getApellidos() != null ? u.getApellidos() : "")).trim();
        return nom.isEmpty() ? ("Usuario #" + u.getIdUsuario()) : nom;
    }

    private String calcularSha256(byte[] bytes) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(bytes);
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Error al calcular SHA-256 del archivo adjunto", e);
        }
    }

    private String limpiarNombreArchivo(String nombre, String contentType, String baseFallback) {
        if (nombre != null && !nombre.isBlank()) {
            String limpio = nombre.trim().replaceAll("[\\\\/]+", "_");
            return limpio.length() > 255 ? limpio.substring(0, 255) : limpio;
        }
        String ext = switch (contentType) {
            case "application/pdf" -> ".pdf";
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".bin";
        };
        return baseFallback + ext;
    }

    private String limpiarTipoDocumento(String tipo, String contentType, String fallback) {
        boolean sinCategoriaExplicita = tipo == null || tipo.isBlank()
                || "OTRO_RESPALDO".equalsIgnoreCase(tipo.trim());
        if (sinCategoriaExplicita && contentType != null && contentType.startsWith("image/")) {
            return "Fotografía de Evidencia";
        }
        if (tipo == null || tipo.isBlank()) {
            return fallback;
        }
        String limpio = tipo.trim();
        return limpio.length() > 80 ? limpio.substring(0, 80) : limpio;
    }

    private String limpiarDescripcion(String desc) {
        if (desc == null || desc.isBlank()) return null;
        String limpio = desc.trim();
        return limpio.length() > 255 ? limpio.substring(0, 255) : limpio;
    }
}
