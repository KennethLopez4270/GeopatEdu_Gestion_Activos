package bo.gob.lapaz.geopatedu.inventario.service;

import bo.gob.lapaz.geopatedu.common.security.OperadorAutenticadoResolver;
import bo.gob.lapaz.geopatedu.infraestructura.entity.Ambiente;
import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.AmbienteRepository;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionActaFirmadaArchivoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionAprobarRegistrarDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionConfirmarRecepcionDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionRechazoDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.DotacionValidarActaDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionCreateDTO;
import bo.gob.lapaz.geopatedu.inventario.dto.SolicitudDotacionDTO;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.entity.CatalogoBien;
import bo.gob.lapaz.geopatedu.inventario.entity.SolicitudDotacion;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.CatalogoBienRepository;
import bo.gob.lapaz.geopatedu.inventario.repository.SolicitudDotacionRepository;
import bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator;
import bo.gob.lapaz.geopatedu.parametros.dto.NotificacionCreateDTO;
import bo.gob.lapaz.geopatedu.parametros.entity.Concepto;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.parametros.service.NotificacionService;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.seguridad.service.BitacoraAuditoriaService;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.HistorialMovimiento;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.RelevoCustodiaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SolicitudDotacionServiceImpl implements SolicitudDotacionService {

        private static final List<String> ESTADOS_RELEVO_ABIERTO = List.of("PENDIENTE_FIRMA", "EN_VALIDACION_UBM",
                        "OBSERVADO_RECHAZADO");
        private static final int MAX_CANTIDAD_DOTACION = 5000;
        private static final int MAX_BYTES_ACTA_FIRMADA = 15 * 1024 * 1024;

        private final SolicitudDotacionRepository solicitudDotacionRepository;
        private final UnidadEducativaRepository unidadEducativaRepository;
        private final NotificacionService notificacionService;
        private final UsuarioRepository usuarioRepository;
        private final ActivoFijoRepository activoFijoRepository;
        private final CatalogoBienRepository catalogoBienRepository;
        private final AmbienteRepository ambienteRepository;
        private final GeneradorPdfService generadorPdfService;
        private final RelevoCustodiaRepository relevoCustodiaRepository;
        private final ResolutorCustodioService resolutorCustodioService;
        private final BitacoraAuditoriaService bitacoraAuditoriaService;
        private final HistorialMovimientoRepository historialMovimientoRepository;
        private final ConceptoRepository conceptoRepository;

        private void validarRelevoAbiertoUe(UnidadEducativa ue, String accion) {
                if (ue == null || ue.getIdUe() == null || relevoCustodiaRepository == null) {
                        return;
                }
                if (relevoCustodiaRepository.existsByUnidadEducativa_IdUeAndEstadoRelevoIn(
                                ue.getIdUe(), ESTADOS_RELEVO_ABIERTO)) {
                        String colegio = ue.getNombreColegio() != null ? ue.getNombreColegio() : "la Unidad Educativa";
                        throw new IllegalStateException("No se puede " + accion + ": la Unidad Educativa '" + colegio
                                        + "' tiene un proceso de Relevo de Custodia abierto.");
                }
        }

        private void validarCantidadDotacion(Integer cantidad, String contexto) {
                if (cantidad == null || cantidad <= 0) {
                        throw new IllegalArgumentException("La cantidad de " + contexto + " debe ser mayor a cero");
                }
                if (cantidad > MAX_CANTIDAD_DOTACION) {
                        throw new IllegalArgumentException("La cantidad de " + contexto
                                        + " no puede exceder el límite máximo de " + MAX_CANTIDAD_DOTACION
                                        + " unidades por solicitud.");
                }
        }

        String generarNumeroActaDotacionAnual(int anio) {
                String prefijo = "ACTA-DOT-" + anio + "-";
                List<SolicitudDotacion> existentes = solicitudDotacionRepository
                                .findByNumeroActaAsignacionStartingWith(prefijo);
                int maxCorrelativo = 0;
                if (existentes != null) {
                        for (SolicitudDotacion s : existentes) {
                                String nro = s != null ? s.getNumeroActaAsignacion() : null;
                                if (nro != null && nro.startsWith(prefijo)) {
                                        String sufijo = nro.substring(prefijo.length()).trim();
                                        try {
                                                int val = Integer.parseInt(sufijo);
                                                if (val > maxCorrelativo) {
                                                        maxCorrelativo = val;
                                                }
                                        } catch (NumberFormatException ignored) {
                                                // Ignorar formatos heredados no numéricos
                                        }
                                }
                        }
                }
                int siguiente = maxCorrelativo + 1;
                while (siguiente <= 99999) {
                        String candidato = String.format("%s%05d", prefijo, siguiente);
                        if (!solicitudDotacionRepository.existsByNumeroActaAsignacion(candidato)) {
                                return candidato;
                        }
                        siguiente++;
                }
                throw new IllegalStateException(
                                "Se alcanzó el límite máximo anual de 99999 actas de dotación para la gestión " + anio
                                                + ".");
        }

        private byte[] validarPdfContrafirmadoUbm(String base64) {
                final String mensajeObligatorio = "Debe adjuntar el Acta de Dotación PDF con ambas firmas (Director y sello/firma oficial UBM) para finalizar la dotación.";
                if (base64 == null || base64.trim().isBlank()) {
                        throw new IllegalArgumentException(mensajeObligatorio);
                }
                String raw = base64.trim();
                if (raw.startsWith("data:") && raw.contains(";base64,")) {
                        raw = raw.substring(raw.indexOf(";base64,") + 8);
                }
                byte[] bytes;
                try {
                        bytes = java.util.Base64.getDecoder().decode(raw);
                } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException(mensajeObligatorio);
                }
                if (bytes.length == 0) {
                        throw new IllegalArgumentException(mensajeObligatorio);
                }
                if (bytes.length > MAX_BYTES_ACTA_FIRMADA) {
                        throw new IllegalArgumentException(
                                        "El Acta de Dotación contrafirmada excede el tamaño máximo permitido de 15 MB.");
                }
                boolean esPdf = bytes.length >= 5
                                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F'
                                && bytes[4] == '-';
                if (!esPdf) {
                        throw new IllegalArgumentException(mensajeObligatorio);
                }
                return bytes;
        }

        private byte[] validarActaFirmadaBase64(String base64) {
                if (base64 == null || base64.trim().isBlank()) {
                        throw new IllegalArgumentException(
                                        "El documento escaneado o fotografía del acta firmada es obligatorio");
                }
                String raw = base64.trim();
                if (raw.startsWith("data:") && raw.contains(";base64,")) {
                        raw = raw.substring(raw.indexOf(";base64,") + 8);
                }
                byte[] bytes;
                try {
                        bytes = java.util.Base64.getDecoder().decode(raw);
                } catch (IllegalArgumentException e) {
                        throw new IllegalArgumentException(
                                        "El archivo del acta firmada no contiene un formato Base64 válido.");
                }
                if (bytes.length == 0) {
                        throw new IllegalArgumentException("El archivo del acta firmada está vacío.");
                }
                if (bytes.length > MAX_BYTES_ACTA_FIRMADA) {
                        throw new IllegalArgumentException(
                                        "El archivo del acta firmada excede el tamaño máximo permitido de 15 MB.");
                }
                boolean esPdf = bytes.length >= 5
                                && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F'
                                && bytes[4] == '-';
                boolean esPng = bytes.length >= 8
                                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A;
                boolean esJpeg = bytes.length >= 3
                                && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
                if (!esPdf && !esPng && !esJpeg) {
                        throw new IllegalArgumentException(
                                        "Formato de archivo no válido para el acta firmada. Solo se admiten documentos PDF, PNG o JPEG legítimos.");
                }
                return bytes;
        }

        private Usuario obtenerOperadorActivoOpcionalEnLectura(Integer idOperador) {
                Integer idEfectivo = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, idOperador);
                if (idEfectivo == null && OperadorAutenticadoResolver.obtenerRequestActual() == null) {
                        return null;
                }
                if (idEfectivo == null) {
                        throw new SecurityException("Debe autenticarse para acceder a los registros de dotación.");
                }
                Usuario operador = usuarioRepository.findById(idEfectivo).orElse(null);
                if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
                        throw new SecurityException(
                                        "Acceso denegado: el usuario operador no existe o se encuentra inactivo.");
                }
                return operador;
        }

        private void validarAccesoLecturaGlobal(Integer idOperador, String recurso) {
                Usuario operador = obtenerOperadorActivoOpcionalEnLectura(idOperador);
                if (operador == null) {
                        return;
                }
                if (!Integer.valueOf(1).equals(operador.getRol()) && !Integer.valueOf(3).equals(operador.getRol())) {
                        throw new SecurityException("Acceso denegado: solo funcionarios de UBM o DME pueden consultar "
                                        + recurso + ".");
                }
        }

        private void validarAccesoLecturaUe(Integer idUeObjetivo, Integer idOperador, String recurso) {
                Usuario operador = obtenerOperadorActivoOpcionalEnLectura(idOperador);
                if (operador == null) {
                        return;
                }
                Integer rol = operador.getRol();
                if (Integer.valueOf(1).equals(rol) || Integer.valueOf(3).equals(rol)) {
                        return;
                }
                if (Integer.valueOf(4).equals(rol) || Integer.valueOf(5).equals(rol)
                                || Integer.valueOf(6).equals(rol)) {
                        if (idUeObjetivo != null && operador.getUnidadEducativa() != null
                                        && Objects.equals(operador.getUnidadEducativa().getIdUe(), idUeObjetivo)) {
                                return;
                        }
                        if (Integer.valueOf(4).equals(rol) && idUeObjetivo != null) {
                                boolean esTitular = unidadEducativaRepository.findById(idUeObjetivo)
                                                .map(ue -> Objects.equals(ue.getUsuarioDirectorTitularActual(),
                                                                operador.getIdUsuario()))
                                                .orElse(false);
                                if (esTitular) {
                                        return;
                                }
                                if (relevoCustodiaRepository != null
                                                && relevoCustodiaRepository
                                                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                                                idUeObjetivo, operador.getIdUsuario(),
                                                                                ESTADOS_RELEVO_ABIERTO)) {
                                        return;
                                }
                        }
                        throw new SecurityException("Acceso denegado: no tiene permisos para acceder a " + recurso
                                        + " de otra Unidad Educativa.");
                }
                throw new SecurityException(
                                "Acceso denegado: su rol no está autorizado para acceder a " + recurso + ".");
        }

        private Usuario validarOperadorActivoConRol(Integer idOperador, int rolEsperado, String nombreRol) {
                if (idOperador == null) {
                        throw new SecurityException("Debe identificarse un funcionario " + nombreRol
                                        + " activo para ejecutar esta acción.");
                }
                Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
                if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
                        throw new SecurityException(
                                        "El funcionario " + nombreRol + " no existe o se encuentra inactivo.");
                }
                if (operador.getRol() == null || operador.getRol() != rolEsperado) {
                        throw new SecurityException("Acceso denegado: solo un usuario con rol " + nombreRol
                                        + " activo puede ejecutar esta operación.");
                }
                return operador;
        }

        private byte[] decodificarBase64Seguro(String base64) {
                if (base64 == null || base64.isBlank()) {
                        return null;
                }
                String raw = base64.trim();
                if (raw.startsWith("data:") && raw.contains(";base64,")) {
                        raw = raw.substring(raw.indexOf(";base64,") + 8);
                }
                try {
                        byte[] bytes = java.util.Base64.getDecoder().decode(raw);
                        return bytes.length > 0 ? bytes : null;
                } catch (IllegalArgumentException e) {
                        log.warn("Aviso: actaFirmadaBase64 no pudo decodificarse como Base64 al sellar movimiento inicial: {}",
                                        e.getMessage());
                        return null;
                }
        }

        private String resolverNombreCategoriaDotacion(Integer categoria) {
                if (categoria == null) {
                        return null;
                }
                if (conceptoRepository != null) {
                        try {
                                java.util.Optional<Concepto> c = conceptoRepository
                                                .findByGrupoIdAndCodigoAndMarcaBajaFalse(6, categoria);
                                if (c.isPresent() && c.get().getDescripcion() != null
                                                && !c.get().getDescripcion().isBlank()) {
                                        return c.get().getDescripcion().trim();
                                }
                        } catch (Exception ignored) {
                                // fallback
                        }
                }
                return switch (categoria) {
                        case 1 -> "Mobiliario Escolar";
                        case 2 -> "Equipos de Computación";
                        case 3 -> "Equipamiento de Laboratorio y Talleres";
                        case 4 -> "Material Didáctico y Audiovisual";
                        case 5 -> "Equipamiento Deportivo y Educación Física";
                        case 6 -> "Equipamiento de Educación Musical";
                        case 7 -> "Juegos y Material Didáctico";
                        default -> "Otros Bienes";
                };
        }

        private Integer calcularSaldoDeficit(UnidadEducativa ue) {
                if (ue == null || ue.getSieInfraestructura() == null) {
                        return null;
                }
                Integer idSie = ue.getSieInfraestructura().getIdSieInfraestructura();
                List<UnidadEducativa> ues = unidadEducativaRepository
                                .findBySieInfraestructura_IdSieInfraestructuraAndMarcaBajaFalseOrderByTurnoAsc(idSie);
                int matriculaMaximaTurno = ues.stream()
                                .map(UnidadEducativa::getCantidadEstudiantes)
                                .filter(Objects::nonNull)
                                .max(Integer::compareTo)
                                .orElse(0);
                long totalMobiliarioOperativo = activoFijoRepository
                                .countByAmbiente_SieInfraestructura_IdSieInfraestructuraAndEsOperativoTrueAndMarcaBajaFalseAndEstadoLegalAndCatalogoBien_Categoria(
                                                idSie, 1, 1);
                return (int) (totalMobiliarioOperativo - matriculaMaximaTurno);
        }

        private Usuario validarDirectorTitularActivoUe(UnidadEducativa ue) {
                if (ue == null) {
                        throw new IllegalStateException(
                                        "No se puede aprobar la dotación: la Unidad Educativa beneficiaria no está definida.");
                }
                UnidadEducativa ueFresca = ue.getIdUe() != null
                                ? unidadEducativaRepository.findById(ue.getIdUe()).orElse(ue)
                                : ue;
                String nombreColegio = ueFresca.getNombreColegio() != null ? ueFresca.getNombreColegio()
                                : "la Unidad Educativa";
                Integer idTitular = ueFresca.getUsuarioDirectorTitularActual();
                if (idTitular == null) {
                        throw new IllegalStateException("No se puede aprobar la dotación para " + nombreColegio
                                        + ": la Unidad Educativa debe tener un Director Titular activo vinculado para recibir los bienes y firmar el acta.");
                }
                Usuario director = usuarioRepository.findById(idTitular).orElse(null);
                if (director == null || Boolean.TRUE.equals(director.getMarcaBaja()) || director.getRol() == null
                                || director.getRol() != 4) {
                        throw new IllegalStateException("No se puede aprobar la dotación para " + nombreColegio
                                        + ": la Unidad Educativa debe tener un Director Titular activo vinculado para recibir los bienes y firmar el acta.");
                }
                return director;
        }

        private void validarAmbienteDestinoUe(Ambiente ambienteDestino, UnidadEducativa ue) {
                if (ambienteDestino == null) {
                        throw new IllegalArgumentException(
                                        "El aula o ambiente de destino es obligatorio para la asignación");
                }
                if (ue == null) {
                        throw new IllegalStateException(
                                        "No se puede aprobar la dotación: la Unidad Educativa beneficiaria no está definida.");
                }
                UnidadEducativa ueFresca = ue.getIdUe() != null
                                ? unidadEducativaRepository.findById(ue.getIdUe()).orElse(ue)
                                : ue;

                // a) Pertenezca estrictamente al mismo edificio escolar (SieInfraestructura)
                // que la U.E. beneficiaria
                Integer idSieAmbiente = (ambienteDestino.getSieInfraestructura() != null)
                                ? ambienteDestino.getSieInfraestructura().getIdSieInfraestructura()
                                : null;
                Integer idSieUe = (ueFresca.getSieInfraestructura() != null)
                                ? ueFresca.getSieInfraestructura().getIdSieInfraestructura()
                                : null;

                if (idSieAmbiente == null || idSieUe == null || !Objects.equals(idSieAmbiente, idSieUe)) {
                        String nomAmb = ambienteDestino.getNombreAmbiente() != null
                                        ? ambienteDestino.getNombreAmbiente()
                                        : "Ambiente #" + ambienteDestino.getIdAmbiente();
                        String nomColegio = ueFresca.getNombreColegio() != null ? ueFresca.getNombreColegio()
                                        : "la Unidad Educativa";
                        throw new IllegalArgumentException("El ambiente destino (" + nomAmb
                                        + ") no pertenece a la infraestructura de la Unidad Educativa beneficiaria ("
                                        + nomColegio + ").");
                }

                // b) Si el ambiente es exclusivo (tipo_uso == 1), pertenezca a la misma Unidad
                // Educativa beneficiaria
                Integer tipoUso = ambienteDestino.getTipoUso();
                if (tipoUso != null && tipoUso == 1) {
                        Integer idUeAmbiente = (ambienteDestino.getUnidadEducativa() != null)
                                        ? ambienteDestino.getUnidadEducativa().getIdUe()
                                        : null;
                        if (!Objects.equals(idUeAmbiente, ueFresca.getIdUe())) {
                                String nomAmb = ambienteDestino.getNombreAmbiente() != null
                                                ? ambienteDestino.getNombreAmbiente()
                                                : "Ambiente #" + ambienteDestino.getIdAmbiente();
                                String nomColegio = ueFresca.getNombreColegio() != null ? ueFresca.getNombreColegio()
                                                : "la Unidad Educativa";
                                throw new IllegalArgumentException("El ambiente destino (" + nomAmb
                                                + ") es de uso exclusivo de otra Unidad Educativa y no puede ser seleccionado para "
                                                + nomColegio + ".");
                        }
                } else if (tipoUso != null && tipoUso == 2) {
                        // c) Ambientes compartidos del mismo edificio escolar (tipo_uso == 2 y mismo
                        // id_sie_infraestructura): válidos
                } else {
                        Integer idUeAmbiente = (ambienteDestino.getUnidadEducativa() != null)
                                        ? ambienteDestino.getUnidadEducativa().getIdUe()
                                        : null;
                        if (idUeAmbiente != null && !Objects.equals(idUeAmbiente, ueFresca.getIdUe())) {
                                String nomAmb = ambienteDestino.getNombreAmbiente() != null
                                                ? ambienteDestino.getNombreAmbiente()
                                                : "Ambiente #" + ambienteDestino.getIdAmbiente();
                                String nomColegio = ueFresca.getNombreColegio() != null ? ueFresca.getNombreColegio()
                                                : "la Unidad Educativa";
                                throw new IllegalArgumentException("El ambiente destino (" + nomAmb
                                                + ") no está asignado a la Unidad Educativa beneficiaria (" + nomColegio
                                                + ").");
                        }
                }
        }

        private void registrarEventoBitacora(Integer idUsuario, String accion, Integer idRegistro, String detalle) {
                if (bitacoraAuditoriaService == null)
                        return;
                try {
                        bitacoraAuditoriaService.registrarEvento(BitacoraCreateDTO.builder()
                                        .idUsuario(idUsuario != null ? idUsuario : 1)
                                        .accion(accion)
                                        .accionRealizada(accion)
                                        .tablaAfectada("solicitudes_dotacion")
                                        .idRegistroAfectado(idRegistro)
                                        .detalleCambio(detalle)
                                        .build());
                } catch (Exception e) {
                        log.warn("Aviso al registrar evento en bitácora para dotación ID {}: {}", idRegistro,
                                        e.getMessage());
                }
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO crearSolicitudDotacion(SolicitudDotacionCreateDTO dto) {
                if (dto == null) {
                        throw new IllegalArgumentException("Los datos de la solicitud de dotación son obligatorios");
                }
                log.info("Creando solicitud de dotación para UE ID: {}, cantidad: {}", dto.getIdUe(),
                                dto.getCantidad());

                validarCantidadDotacion(dto.getCantidad(), "dotación solicitada");

                if (dto.getIdCatalogo() == null) {
                        throw new IllegalArgumentException(
                                        "Debe seleccionar un bien del catálogo municipal para la dotación");
                }

                if (dto.getIdUe() == null) {
                        throw new IllegalArgumentException("La Unidad Educativa beneficiaria es obligatoria");
                }

                CatalogoBien catalogoBien = catalogoBienRepository.findById(dto.getIdCatalogo())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Bien del catálogo no encontrado con ID: " + dto.getIdCatalogo()));
                if (Boolean.TRUE.equals(catalogoBien.getMarcaBaja())) {
                        throw new IllegalStateException(
                                        "El bien del catálogo seleccionado se encuentra dado de baja y no puede solicitarse en dotación.");
                }

                UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                                .orElseThrow(
                                                () -> new IllegalArgumentException(
                                                                "Unidad Educativa no encontrada con ID: "
                                                                                + dto.getIdUe()));
                if (Boolean.TRUE.equals(ue.getMarcaBaja())) {
                        throw new IllegalStateException(
                                        "La Unidad Educativa '" + ue.getNombreColegio()
                                                        + "' se encuentra dada de baja.");
                }

                // Decisión 2: El director de la solicitud lo resuelve el servidor desde la
                // unidad (usuario_director_titular_actual), nunca el cliente
                Integer idDirectorTitular = ue.getUsuarioDirectorTitularActual();
                if (idDirectorTitular == null) {
                        throw new IllegalStateException(
                                        "La Unidad Educativa " + ue.getNombreColegio()
                                                        + " no cuenta con un Director Titular asignado");
                }

                // Validación RBAC estricta del operador (Director Titular de la UE o
                // Administrador UBM activo)
                Integer fallbackOp = dto.getUsuarioSolicitante() != null ? dto.getUsuarioSolicitante()
                                : dto.getUsuarioDirector();
                Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, fallbackOp);
                if (idOperador == null) {
                        throw new SecurityException(
                                        "Debe identificarse el Director Titular activo o Administrador UBM para registrar una solicitud de dotación.");
                }
                Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
                if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
                        throw new SecurityException("El funcionario operador no existe o se encuentra inactivo.");
                }
                boolean esUbm = Integer.valueOf(1).equals(operador.getRol());
                boolean esDirector = Integer.valueOf(4).equals(operador.getRol());
                if (!esUbm && !esDirector) {
                        throw new SecurityException(
                                        "Acceso denegado: solo el Director Titular de la Unidad Educativa o un Administrador UBM activo puede crear una solicitud de dotación.");
                }
                if (esDirector) {
                        if (relevoCustodiaRepository != null
                                        && relevoCustodiaRepository
                                                        .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                                        dto.getIdUe(), operador.getIdUsuario(),
                                                                        ESTADOS_RELEVO_ABIERTO)) {
                                throw new IllegalStateException(
                                                "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
                        }
                        if (!Objects.equals(operador.getIdUsuario(), idDirectorTitular)) {
                                throw new SecurityException(
                                                "Acceso denegado: solo el Director Titular vigente de la Unidad Educativa puede crear solicitudes de dotación para este establecimiento.");
                        }
                }

                // Restricción de funciones mínimas para Director Saliente en relevo
                if (relevoCustodiaRepository != null
                                && relevoCustodiaRepository
                                                .existsByUnidadEducativa_IdUeAndDirectorSaliente_IdUsuarioAndEstadoRelevoIn(
                                                                dto.getIdUe(), idDirectorTitular,
                                                                ESTADOS_RELEVO_ABIERTO)) {
                        throw new IllegalStateException(
                                        "Usted se encuentra en proceso de Relevo de Custodia como Director Saliente en esta Unidad Educativa; únicamente tiene habilitadas las funciones mínimas de entrega de inventario y carga del acta firmada.");
                }

                // Bloqueo general si existe cualquier relevo abierto en la U.E.
                validarRelevoAbiertoUe(ue, "crear una solicitud de dotación");

                Integer saldoAlSolicitar = calcularSaldoDeficit(ue);

                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setUnidadEducativa(ue);
                dotacion.setUsuarioDirector(idDirectorTitular);
                dotacion.setUsuarioSolicitante(operador.getIdUsuario());
                dotacion.setTipoOrigen(1); // 1 = Solicitud del Director
                dotacion.setCatalogoBien(catalogoBien);
                dotacion.setDescripcionPedido(
                                dto.getDescripcionPedido() != null ? dto.getDescripcionPedido().trim()
                                                : catalogoBien.getNombreBien());
                dotacion.setJustificacion(
                                dto.getJustificacion() != null ? dto.getJustificacion().trim()
                                                : dotacion.getDescripcionPedido());
                dotacion.setCantidad(dto.getCantidad());
                dotacion.setSaldoAlSolicitar(saldoAlSolicitar);
                dotacion.setEstadoFlujo(1); // 1 = Solicitado por Director
                dotacion.setFechaSolicitud(LocalDateTime.now());

                SolicitudDotacion guardada = solicitudDotacionRepository.save(dotacion);
                log.info("Solicitud de dotación registrada con ID: {}", guardada.getIdSolicitudDotacion());

                // Bitácora de Auditoría
                registrarEventoBitacora(guardada.getUsuarioSolicitante(), "CREAR_SOLICITUD_DOTACION",
                                guardada.getIdSolicitudDotacion(),
                                "Solicitud de dotación creada: " + guardada.getCantidad() + " unidades de "
                                                + catalogoBien.getNombreBien() + " para " + ue.getNombreColegio());

                // Notificar a la Dirección Municipal de Educación (DME institucional)
                try {
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                        .rolDestino(3) // DME
                                        .tipoNotificacion(5) // Dotación
                                        .tituloAlerta("Nueva Solicitud de Dotación")
                                        .mensajeAlerta("La Unidad Educativa " + ue.getNombreColegio()
                                                        + " solicita dotación de "
                                                        + dto.getCantidad() + " bienes ("
                                                        + dotacion.getDescripcionPedido() + ").")
                                        .build());
                } catch (Exception e) {
                        log.warn("Aviso al notificar DME sobre nueva solicitud de dotación: {}", e.getMessage());
                }

                return mapToDTO(guardada);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO derivarAUbm(Integer idSolicitudDotacion, Integer usuarioDirEducacion) {
                log.info("Derivando solicitud de dotación ID: {} a UBM por usuario Dir. Educación: {}",
                                idSolicitudDotacion, usuarioDirEducacion);

                validarOperadorActivoConRol(usuarioDirEducacion, 3, "Dirección Municipal de Educación (DME)");

                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                if (!Integer.valueOf(1).equals(dotacion.getEstadoFlujo())) {
                        throw new IllegalStateException(
                                        "Solo se pueden derivar a UBM solicitudes pendientes de revisión DME (estado 1). Estado actual: "
                                                        + dotacion.getEstadoFlujo());
                }

                dotacion.setUsuarioDirEducacion(usuarioDirEducacion);
                dotacion.setFechaDerivacion(LocalDateTime.now());
                dotacion.setEstadoFlujo(2); // 2 = Derivado a UBM

                SolicitudDotacion derivada = solicitudDotacionRepository.save(dotacion);
                log.info("Solicitud #{} derivada a UBM exitosamente", idSolicitudDotacion);

                // Bitácora de Auditoría
                registrarEventoBitacora(usuarioDirEducacion, "DERIVAR_DOTACION_UBM", idSolicitudDotacion,
                                "Solicitud de dotación #" + idSolicitudDotacion
                                                + " derivada a UBM por funcionario DME ID: "
                                                + usuarioDirEducacion);

                // Notificar a la Unidad de Bienes Municipales (UBM institucional)
                try {
                        String colegio = dotacion.getUnidadEducativa() != null
                                        ? dotacion.getUnidadEducativa().getNombreColegio()
                                        : "U.E.";
                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                        .rolDestino(1) // UBM
                                        .tipoNotificacion(5) // Dotación
                                        .tituloAlerta("Solicitud de Dotación Derivada por DME")
                                        .mensajeAlerta("La DME ha derivado a UBM la solicitud de dotación #"
                                                        + idSolicitudDotacion
                                                        + " (" + dotacion.getCantidad() + " bienes para " + colegio
                                                        + ").")
                                        .build());
                } catch (Exception e) {
                        log.warn("Aviso al notificar UBM sobre derivación de dotación: {}", e.getMessage());
                }

                return mapToDTO(derivada);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO dictaminarPorUbm(Integer idSolicitudDotacion, Integer usuarioUbm,
                        boolean aprobado) {
                Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, usuarioUbm);
                log.info("Dictaminando solicitud de dotación ID: {} por funcionario UBM ID: {}, aprobado: {}",
                                idSolicitudDotacion, idOperador, aprobado);

                validarOperadorActivoConRol(idOperador, 1, "Administrador UBM");

                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                if (!Integer.valueOf(2).equals(dotacion.getEstadoFlujo())) {
                        throw new IllegalStateException(
                                        "Solo se pueden dictaminar por UBM solicitudes derivadas a UBM (estado 2). Estado actual: "
                                                        + dotacion.getEstadoFlujo());
                }

                int nuevoEstado = aprobado ? 3 : 4; // 3 = Aprobado/Atendido, 4 = Rechazado
                dotacion.setUsuarioUbm(idOperador);
                dotacion.setFechaDictamen(LocalDateTime.now());
                dotacion.setMotivoDictamen(aprobado ? "Dictamen técnico favorable emitido por UBM"
                                : "Dictamen técnico desfavorable emitido por UBM");
                dotacion.setEstadoFlujo(nuevoEstado);

                SolicitudDotacion dictaminada = solicitudDotacionRepository.save(dotacion);

                // Bitácora de Auditoría
                registrarEventoBitacora(idOperador,
                                aprobado ? "DICTAMINAR_APROBAR_DOTACION" : "DICTAMINAR_RECHAZAR_DOTACION",
                                idSolicitudDotacion,
                                "Dictamen UBM para dotación #" + idSolicitudDotacion + ": "
                                                + (aprobado ? "APROBADO" : "RECHAZADO"));

                // Notificar al director solicitante
                String titulo = aprobado ? "Solicitud de Dotación Aprobada" : "Solicitud de Dotación Rechazada";
                String mensaje = aprobado
                                ? "Su solicitud de dotación #" + idSolicitudDotacion
                                                + " fue aprobada y programada por UBM."
                                : "Su solicitud de dotación #" + idSolicitudDotacion + " fue rechazada por UBM.";

                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .usuarioDestino(dictaminada.getUsuarioDirector())
                                .tipoNotificacion(5) // 5 = Dotación
                                .tituloAlerta(titulo)
                                .mensajeAlerta(mensaje)
                                .build());

                log.info("Solicitud #{} dictaminada con estado flujo: {}", idSolicitudDotacion, nuevoEstado);
                return mapToDTO(dictaminada);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO rechazarSolicitudDotacion(Integer idSolicitudDotacion, DotacionRechazoDTO dto) {
                log.info("Rechazando solicitud de dotación ID: {} con motivo: {}", idSolicitudDotacion,
                                dto != null ? dto.getMotivoRechazo() : null);

                if (dto == null || dto.getMotivoRechazo() == null || dto.getMotivoRechazo().trim().isBlank()) {
                        throw new IllegalArgumentException(
                                        "El motivo u observaciones técnicas de rechazo son obligatorios");
                }

                Integer idOperador = dto.getUsuarioOperador() != null ? dto.getUsuarioOperador() : dto.getUsuarioUbm();
                if (idOperador == null) {
                        throw new SecurityException(
                                        "Debe identificarse el funcionario activo (DME o UBM) que rechaza la solicitud.");
                }
                Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
                if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
                        throw new SecurityException("El funcionario operador no existe o se encuentra inactivo.");
                }

                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                boolean esDme = Integer.valueOf(3).equals(operador.getRol());
                boolean esUbm = Integer.valueOf(1).equals(operador.getRol());

                if (esDme) {
                        if (!Integer.valueOf(1).equals(dotacion.getEstadoFlujo())) {
                                throw new IllegalStateException(
                                                "La DME solo puede rechazar solicitudes en estado Pendiente de DME (estado 1). Estado actual: "
                                                                + dotacion.getEstadoFlujo());
                        }
                        dotacion.setUsuarioDirEducacion(idOperador);
                } else if (esUbm) {
                        if (!Integer.valueOf(2).equals(dotacion.getEstadoFlujo())) {
                                throw new IllegalStateException(
                                                "La UBM solo puede rechazar solicitudes derivadas a UBM (estado 2). Estado actual: "
                                                                + dotacion.getEstadoFlujo());
                        }
                        dotacion.setUsuarioUbm(idOperador);
                } else {
                        throw new SecurityException(
                                        "Acceso denegado: solo un funcionario activo de DME (estado 1) o UBM (estado 2) puede rechazar una solicitud de dotación.");
                }

                dotacion.setFechaDictamen(LocalDateTime.now());
                dotacion.setMotivoRechazo(dto.getMotivoRechazo().trim());
                dotacion.setMotivoDictamen(dto.getMotivoRechazo().trim());
                dotacion.setEstadoFlujo(4); // 4 = Rechazado

                SolicitudDotacion rechazada = solicitudDotacionRepository.save(dotacion);

                String entidadRechazo = esDme ? "DME" : "UBM";
                String accionBitacora = esDme ? "RECHAZAR_SOLICITUD_DOTACION_DME" : "RECHAZAR_SOLICITUD_DOTACION";
                registrarEventoBitacora(idOperador, accionBitacora, idSolicitudDotacion,
                                "Solicitud de dotación #" + idSolicitudDotacion + " rechazada por " + entidadRechazo
                                                + ". Motivo: " + dotacion.getMotivoRechazo());

                String colegio = dotacion.getUnidadEducativa() != null
                                ? dotacion.getUnidadEducativa().getNombreColegio()
                                : "U.E.";
                try {
                        if (esUbm) {
                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                .rolDestino(3) // DME
                                                .tipoNotificacion(5) // Dotación
                                                .tituloAlerta("Dotación Rechazada por UBM #" + idSolicitudDotacion)
                                                .mensajeAlerta("La solicitud de dotación para " + colegio + " ("
                                                                + dotacion.getCantidad()
                                                                + " unidades) fue rechazada por UBM. Motivo: "
                                                                + dotacion.getMotivoRechazo())
                                                .build());
                        }

                        if (dotacion.getUsuarioDirector() != null) {
                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                .usuarioDestino(dotacion.getUsuarioDirector())
                                                .rolDestino(4)
                                                .tipoNotificacion(5)
                                                .tituloAlerta("Solicitud de Dotación #" + idSolicitudDotacion
                                                                + " Rechazada")
                                                .mensajeAlerta("Su solicitud de dotación fue rechazada por "
                                                                + (esDme ? "la Dirección Municipal de Educación (DME)"
                                                                                : "la Unidad de Bienes Municipales (UBM)")
                                                                + ". Motivo: " + dotacion.getMotivoRechazo())
                                                .build());
                        }
                } catch (Exception e) {
                        log.warn("Aviso al notificar rechazo de dotación: {}", e.getMessage());
                }

                return mapToDTO(rechazada);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO aprobarYRegistrarDotacion(Integer idSolicitudDotacion,
                        DotacionAprobarRegistrarDTO dto) {
                log.info("Aprobando dotación ID: {} y registrando activos dotados por funcionario UBM ID: {}",
                                idSolicitudDotacion, dto.getUsuarioUbm());

                validarOperadorActivoConRol(dto.getUsuarioUbm(), 1, "Administrador UBM");

                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                if (!Integer.valueOf(2).equals(dotacion.getEstadoFlujo())) {
                        throw new IllegalStateException(
                                        "Solo se pueden aprobar y despachar solicitudes en estado Derivado a UBM (estado 2). Estado actual: "
                                                        + dotacion.getEstadoFlujo());
                }

                validarRelevoAbiertoUe(dotacion.getUnidadEducativa(), "aprobar y despachar la dotación");

                if (dotacion.getUnidadEducativa() != null
                                && Boolean.TRUE.equals(dotacion.getUnidadEducativa().getMarcaBaja())) {
                        throw new IllegalStateException("La Unidad Educativa beneficiaria se encuentra dada de baja.");
                }

                if (dto.getIdAmbienteDestino() == null) {
                        throw new IllegalArgumentException(
                                        "El aula o ambiente de destino es obligatorio para la asignación");
                }

                Ambiente ambienteDestino = ambienteRepository.findById(dto.getIdAmbienteDestino())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Ambiente destino no encontrado con ID: "
                                                                + dto.getIdAmbienteDestino()));
                if (Boolean.TRUE.equals(ambienteDestino.getMarcaBaja())) {
                        throw new IllegalStateException("El ambiente destino seleccionado se encuentra dado de baja.");
                }

                CatalogoBien catalogoBien = null;
                if (dto.getIdCatalogo() != null) {
                        catalogoBien = catalogoBienRepository.findById(dto.getIdCatalogo()).orElse(null);
                }
                if (catalogoBien == null && dotacion.getCatalogoBien() != null) {
                        catalogoBien = dotacion.getCatalogoBien();
                }
                if (catalogoBien == null) {
                        log.warn(
                                        "Solicitud de dotación ID: {} no tiene ítem de catálogo asignado; usando primer bien disponible por compatibilidad histórica",
                                        idSolicitudDotacion);
                        List<CatalogoBien> catalogoDisponible = catalogoBienRepository
                                        .findByMarcaBajaFalseOrderByNombreBienAsc();
                        catalogoBien = !catalogoDisponible.isEmpty() ? catalogoDisponible.get(0) : null;
                }
                if (catalogoBien != null && Boolean.TRUE.equals(catalogoBien.getMarcaBaja())) {
                        throw new IllegalStateException(
                                        "El bien del catálogo seleccionado se encuentra dado de baja y no puede ser despachado.");
                }

                Integer cantidadEfectiva = dto.getCantidad() != null ? dto.getCantidad() : dotacion.getCantidad();
                validarCantidadDotacion(cantidadEfectiva, "dotación a aprobar");
                int cantidad = cantidadEfectiva;

                // Validar obligatoriamente que la U.E. beneficiaria tenga Director Titular
                // activo vinculado
                Usuario directorTitularActivo = validarDirectorTitularActivoUe(dotacion.getUnidadEducativa());
                Integer idDirectorTitularUe = directorTitularActivo.getIdUsuario();
                dotacion.setUsuarioDirector(idDirectorTitularUe);

                // Validar pertenencia física y de uso del ambiente de destino respecto a la
                // U.E. beneficiaria
                validarAmbienteDestinoUe(ambienteDestino, dotacion.getUnidadEducativa());

                if (catalogoBien == null) {
                        throw new IllegalStateException(
                                        "No existe un bien de catálogo activo disponible para registrar la dotación.");
                }
                dotacion.setCantidad(cantidad);
                if (dotacion.getCatalogoBien() == null) {
                        dotacion.setCatalogoBien(catalogoBien);
                }

                // El custodio patrimonial en una dotación es siempre fiel al Director Titular
                // de la U.E. solicitante/beneficiaria (incluso si el aula destino es compartida).
                Integer idDirectorCustodioFinal = idDirectorTitularUe;
                if (idDirectorCustodioFinal == null && resolutorCustodioService != null) {
                        idDirectorCustodioFinal = resolutorCustodioService.resolverCustodioPorAmbiente(ambienteDestino,
                                        null);
                }

                String colegio = dotacion.getUnidadEducativa() != null
                                ? dotacion.getUnidadEducativa().getNombreColegio()
                                : "la Unidad Educativa";

                if (idDirectorCustodioFinal == null) {
                        throw new IllegalStateException("No se puede registrar activos fijos para " + colegio
                                        + ": la Unidad Educativa debe tener un Director Titular asignado antes de que la UBM registre y despache los bienes.");
                }

                Usuario custodioFinal = usuarioRepository.findById(idDirectorCustodioFinal).orElse(null);
                if (custodioFinal == null || Boolean.TRUE.equals(custodioFinal.getMarcaBaja())) {
                        throw new IllegalStateException("No se puede registrar activos fijos para " + colegio
                                        + ": el custodio asignado al ambiente no es un usuario activo.");
                }

                List<String> codigosCreados = new ArrayList<>();
                Set<String> codigosGeneradosEnLote = new HashSet<>();
                List<ActivoFijo> nuevosActivos = new ArrayList<>();
                long baseSecuencia = activoFijoRepository.count() + 1;

                for (int i = 0; i < cantidad; i++) {
                        String codigoPat = null;
                        while (codigoPat == null) {
                                String candidato = CodigoPatrimonialGenerator.generarCodigo15Digitos(baseSecuencia);
                                if (!codigosGeneradosEnLote.contains(candidato)
                                                && !activoFijoRepository.existsByCodigoPatrimonial(candidato)) {
                                        codigoPat = candidato;
                                        codigosGeneradosEnLote.add(candidato);
                                }
                                baseSecuencia++;
                        }

                        ActivoFijo activo = new ActivoFijo();
                        activo.setCodigoPatrimonial(codigoPat);
                        activo.setCatalogoBien(catalogoBien);
                        activo.setAmbiente(ambienteDestino);
                        activo.setOrigenAdquisicion(3); // 3 = Dotación Municipal
                        activo.setEstadoFisico(1); // 1 = Bueno
                        activo.setEsOperativo(true);
                        activo.setEstadoLegal(2); // 2 = En Trámite de Homologación / Dotación Transitoria
                        activo.setUsuarioCustodio(idDirectorCustodioFinal);
                        activo.setSolicitudDotacion(dotacion); // Decisión 4: vinculado a la dotación
                        activo.setUsuarioCreacion(dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1);
                        activo.setFechaCreacion(LocalDateTime.now());
                        activo.setMarcaBaja(false);

                        ActivoFijo guardado = activoFijoRepository.save(activo);
                        nuevosActivos.add(guardado);
                        codigosCreados.add(codigoPat);
                }

                String numeroActa = generarNumeroActaDotacionAnual(LocalDateTime.now().getYear());
                dotacion.setNumeroActaAsignacion(numeroActa);
                dotacion.setCodigosGenerados(String.join(", ", codigosCreados));
                dotacion.setIdAmbienteDestino(dto.getIdAmbienteDestino());
                dotacion.setUsuarioUbm(dto.getUsuarioUbm() != null ? dto.getUsuarioUbm() : 1);
                dotacion.setFechaDictamen(LocalDateTime.now());
                dotacion.setMotivoDictamen("Dotación aprobada y activos patrimoniales generados.");
                dotacion.setEstadoFlujo(3); // 3 = Aceptada por UBM - Activos Registrados y Acta de Asignación Emitida

                SolicitudDotacion actualizada = solicitudDotacionRepository.save(dotacion);

                // Bitácora de Auditoría
                registrarEventoBitacora(actualizada.getUsuarioUbm(), "APROBAR_REGISTRAR_DOTACION", idSolicitudDotacion,
                                "Dotación #" + idSolicitudDotacion + " aprobada: se generaron " + cantidad
                                                + " activos vinculados.");

                // Notificar al Director de la Unidad Educativa
                try {
                        if (idDirectorTitularUe != null) {
                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                .usuarioDestino(idDirectorTitularUe)
                                                .rolDestino(4)
                                                .tipoNotificacion(5) // Dotación
                                                .tituloAlerta("Acta de Asignación Emitida: " + numeroActa)
                                                .mensajeAlerta("La UBM ha aprobado y despachado " + cantidad
                                                                + " unidades de " +
                                                                (catalogoBien != null ? catalogoBien.getNombreBien()
                                                                                : "bienes")
                                                                +
                                                                " asignados a " + ambienteDestino.getNombreAmbiente() +
                                                                ". Descargue el Acta oficial y confirme la recepción en su colegio.")
                                                .build());
                        }
                } catch (Exception e) {
                        log.warn("Aviso al notificar director sobre acta de dotación: {}", e.getMessage());
                }

                log.info("Dotación #{} aprobada y registrada exitosamente con {} activos y acta {}",
                                idSolicitudDotacion,
                                cantidad, numeroActa);
                return mapToDTO(actualizada);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO confirmarRecepcionDirector(Integer idSolicitudDotacion,
                        DotacionConfirmarRecepcionDTO dto) {
                log.info("Director confirmando recepción y firma de dotación ID: {}", idSolicitudDotacion);

                if (dto == null) {
                        throw new IllegalArgumentException("Los datos de confirmación de recepción son obligatorios");
                }

                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                if (dotacion.getEstadoFlujo() == null
                                || (dotacion.getEstadoFlujo() != 3 && dotacion.getEstadoFlujo() != 6)) {
                        throw new IllegalStateException(
                                        "Solo se puede remitir el acta firmada en dotaciones con bienes despachados (estado 3) o con acta observada (estado 6)");
                }

                Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null,
                                dto.getUsuarioDirector());
                if (idOperador == null) {
                        throw new SecurityException(
                                        "Debe identificarse el Director Titular activo o Administrador UBM para confirmar la recepción del acta.");
                }
                Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
                if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())) {
                        throw new SecurityException("El funcionario operador no existe o se encuentra inactivo.");
                }
                boolean esUbm = Integer.valueOf(1).equals(operador.getRol());
                boolean esDirector = Integer.valueOf(4).equals(operador.getRol());
                if (!esUbm && !esDirector) {
                        throw new SecurityException(
                                        "Acceso denegado: solo el Director Titular de la Unidad Educativa o un Administrador UBM activo puede confirmar la recepción y subir el acta firmada.");
                }

                validarRelevoAbiertoUe(dotacion.getUnidadEducativa(),
                                "confirmar la recepción y cargar el acta firmada");

                if (dotacion.getUnidadEducativa() != null) {
                        Usuario directorTitular = validarDirectorTitularActivoUe(dotacion.getUnidadEducativa());
                        if (esDirector && !Objects.equals(operador.getIdUsuario(), directorTitular.getIdUsuario())) {
                                throw new SecurityException(
                                                "Acceso denegado: solo el Director Titular vigente de la Unidad Educativa beneficiaria puede confirmar la recepción.");
                        }
                } else if (esDirector && dotacion.getUsuarioDirector() != null
                                && !Objects.equals(operador.getIdUsuario(), dotacion.getUsuarioDirector())) {
                        throw new SecurityException(
                                        "Acceso denegado: solo el Director asignado a la dotación puede confirmar la recepción.");
                }

                validarActaFirmadaBase64(dto.getActaFirmadaBase64());

                dotacion.setActaFirmadaBase64(dto.getActaFirmadaBase64().trim());
                dotacion.setFechaRecepcion(LocalDateTime.now());
                dotacion.setFechaRecepcionDirector(LocalDateTime.now());
                if (esDirector) {
                        dotacion.setUsuarioDirector(operador.getIdUsuario());
                } else if (dto.getUsuarioDirector() != null && dotacion.getUsuarioDirector() == null) {
                        dotacion.setUsuarioDirector(dto.getUsuarioDirector());
                }
                dotacion.setEstadoFlujo(5); // 5 = Acta Firmada en Validación UBM (remitida para revisión de la UBM)

                SolicitudDotacion confirmada = solicitudDotacionRepository.save(dotacion);

                // Bitácora de Auditoría
                registrarEventoBitacora(confirmada.getUsuarioDirector(), "RECEPCIONAR_DOTACION_DIRECTOR",
                                idSolicitudDotacion,
                                "Acta firmada subida y remitida a validación UBM para dotación #"
                                                + idSolicitudDotacion);

                // Notificar a UBM (rol 1) para su validación final
                try {
                        String colegio = dotacion.getUnidadEducativa() != null
                                        ? dotacion.getUnidadEducativa().getNombreColegio()
                                        : "U.E.";
                        String nroActa = dotacion.getNumeroActaAsignacion() != null ? dotacion.getNumeroActaAsignacion()
                                        : ("#" + idSolicitudDotacion);

                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                        .rolDestino(1) // UBM
                                        .tipoNotificacion(5)
                                        .tituloAlerta("Acta de Dotación en Validación UBM: " + nroActa)
                                        .mensajeAlerta("La Dirección de " + colegio + " ha subido el Acta firmada ("
                                                        + nroActa
                                                        + "). Proceda con la revisión y validación técnica del documento.")
                                        .build());
                } catch (Exception e) {
                        log.warn("Aviso al notificar carga de acta para validación UBM: {}", e.getMessage());
                }

                return mapToDTO(confirmada);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO validarActaUbm(Integer idSolicitudDotacion, DotacionValidarActaDTO dto) {
                log.info("UBM validando acta de dotación ID: {} con decisión: {}", idSolicitudDotacion,
                                dto != null ? dto.getDecision() : null);

                if (dto == null || dto.getDecision() == null || dto.getDecision().trim().isBlank()) {
                        throw new IllegalArgumentException(
                                        "La decisión de validación es obligatoria (APROBAR, OBSERVAR, RECHAZAR)");
                }

                Integer idOpUbm = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null,
                                dto.getUsuarioUbm());
                validarOperadorActivoConRol(idOpUbm, 1, "Administrador UBM");

                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                if (dotacion.getEstadoFlujo() == null || dotacion.getEstadoFlujo() != 5) {
                        throw new IllegalStateException(
                                        "Solo se puede validar el acta en dotaciones con acta cargada en espera de validación (estado 5)");
                }

                if (dotacion.getActaFirmadaBase64() == null || dotacion.getActaFirmadaBase64().trim().isBlank()) {
                        throw new IllegalStateException("No se puede validar una dotación sin acta firmada cargada");
                }

                String decision = dto.getDecision().trim().toUpperCase();
                Integer usuarioUbm = idOpUbm;
                String motivo = dto.getMotivo() != null ? dto.getMotivo().trim() : "";

                String colegio = dotacion.getUnidadEducativa() != null
                                ? dotacion.getUnidadEducativa().getNombreColegio()
                                : "la Unidad Educativa";
                String nroActa = dotacion.getNumeroActaAsignacion() != null ? dotacion.getNumeroActaAsignacion()
                                : ("#" + idSolicitudDotacion);

                switch (decision) {
                        case "APROBAR" -> {
                                // Contrafirma obligatoria de UBM: PDF válido <= 15 MB con ambas firmas
                                // (Director + UBM)
                                String actaContrafirmadaRaw = dto.obtenerActaContrafirmadaBase64();
                                byte[] respaldoActaBytes = validarPdfContrafirmadoUbm(actaContrafirmadaRaw);

                                // Verificar que no exista relevo abierto en la U.E.
                                validarRelevoAbiertoUe(dotacion.getUnidadEducativa(),
                                                "aprobar el acta y consolidar la dotación");

                                // Re-verificar obligatoriamente que la U.E. beneficiaria siga teniendo director
                                // titular activo
                                Usuario directorTitularActivo = validarDirectorTitularActivoUe(
                                                dotacion.getUnidadEducativa());
                                dotacion.setUsuarioDirector(directorTitularActivo.getIdUsuario());

                                List<ActivoFijo> activos = activoFijoRepository
                                                .findBySolicitudDotacion_IdSolicitudDotacion(idSolicitudDotacion);

                                // Re-confirmar custodio fiel al Director Titular activo de la U.E. solicitante
                                // (sin sobrescribir por ue_responsable cuando el ambiente destino es compartido)
                                Ambiente ambienteDestino = null;
                                if (dotacion.getIdAmbienteDestino() != null) {
                                        ambienteDestino = ambienteRepository.findById(dotacion.getIdAmbienteDestino())
                                                        .orElse(null);
                                }
                                Integer custodioReconfirmado = directorTitularActivo.getIdUsuario();
                                if (custodioReconfirmado == null && ambienteDestino != null
                                                && resolutorCustodioService != null) {
                                        custodioReconfirmado = resolutorCustodioService.resolverCustodioPorAmbiente(
                                                        ambienteDestino,
                                                        null);
                                }
                                if (custodioReconfirmado == null) {
                                        throw new IllegalStateException("No se puede aprobar la dotación para "
                                                        + colegio
                                                        + ": la Unidad Educativa debe tener un Director Titular activo vinculado para recibir los bienes y firmar el acta.");
                                }
                                Usuario custodioFinal = usuarioRepository.findById(custodioReconfirmado).orElse(null);
                                if (custodioFinal == null || Boolean.TRUE.equals(custodioFinal.getMarcaBaja())) {
                                        throw new IllegalStateException("No se puede aprobar la dotación para "
                                                        + colegio
                                                        + ": la Unidad Educativa debe tener un Director Titular activo vinculado para recibir los bienes y firmar el acta.");
                                }

                                // Sobrescribir el acta almacenada con el PDF final contrafirmado (ambas firmas:
                                // Director + UBM)
                                dotacion.setActaFirmadaBase64(actaContrafirmadaRaw.trim());
                                boolean tieneRespaldoActa = respaldoActaBytes != null && respaldoActaBytes.length > 0;

                                LocalDateTime ahoraConsolidacion = LocalDateTime.now();
                                for (ActivoFijo a : activos) {
                                        a.setEstadoLegal(1); // 1 = Consolidado GAMLP / Vigente
                                        a.setEsOperativo(true);
                                        a.setUsuarioCustodio(custodioReconfirmado);
                                        a.setFechaModificacion(ahoraConsolidacion);
                                        a.setUsuarioModificacion(usuarioUbm);
                                        activoFijoRepository.save(a);

                                        if (historialMovimientoRepository != null) {
                                                HistorialMovimiento movInicial = new HistorialMovimiento();
                                                movInicial.setActivoFijo(a);
                                                movInicial.setTipoMovimiento(1); // 1 = Asignación Inicial de Custodia
                                                movInicial.setEstadoMovimiento(4); // 4 = APROBADO_UBM
                                                movInicial.setUsuarioEmisor(usuarioUbm);
                                                movInicial.setUsuarioReceptor(a.getUsuarioCustodio());
                                                movInicial.setUsuarioAutorizador(usuarioUbm);
                                                movInicial.setAmbienteDestino(a.getAmbiente() != null ? a.getAmbiente()
                                                                : ambienteDestino);
                                                movInicial.setFechaHoraMovimiento(ahoraConsolidacion);
                                                movInicial.setFechaAutorizacion(ahoraConsolidacion);
                                                movInicial.setCodigoVerificacionUuid(
                                                                java.util.UUID.randomUUID().toString());
                                                movInicial.setNroResolucionRespaldo(dotacion.getNumeroActaAsignacion());
                                                movInicial.setDocumentoRespaldoSellado(
                                                                tieneRespaldoActa ? respaldoActaBytes : null);
                                                movInicial.setEstaSellado(tieneRespaldoActa);
                                                movInicial.setObservaciones(
                                                                "Asignación inicial por Dotación Escolar — Acta "
                                                                                + nroActa
                                                                                + " (" + colegio + ")");
                                                historialMovimientoRepository.save(movInicial);
                                        }
                                }

                                dotacion.setEstadoFlujo(7); // 7 = Concluida / Consolidada por UBM
                                dotacion.setFechaDictamen(LocalDateTime.now());
                                dotacion.setUsuarioUbm(usuarioUbm);
                                dotacion.setMotivoDictamen(!motivo.isBlank() ? motivo
                                                : "Acta firmada aprobada y activos fijos consolidados en el padrón municipal.");

                                SolicitudDotacion aprobada = solicitudDotacionRepository.save(dotacion);

                                registrarEventoBitacora(usuarioUbm, "VALIDAR_ACTA_DOTACION_APROBAR",
                                                idSolicitudDotacion,
                                                "Acta firmada aprobada para dotación #" + idSolicitudDotacion
                                                                + ". Se consolidaron "
                                                                + activos.size() + " activos en padrón oficial.");

                                try {
                                        if (dotacion.getUsuarioDirector() != null) {
                                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                                .usuarioDestino(dotacion.getUsuarioDirector())
                                                                .rolDestino(4)
                                                                .tipoNotificacion(5)
                                                                .tituloAlerta("Dotación Concluida y Consolidada: "
                                                                                + nroActa)
                                                                .mensajeAlerta(
                                                                                "La UBM ha validado y aprobado el Acta firmada. Los bienes han quedado formalmente incorporados y consolidados en su padrón de inventario.")
                                                                .build());
                                        }
                                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                        .rolDestino(3) // DME
                                                        .tipoNotificacion(5)
                                                        .tituloAlerta("Dotación Concluida: " + colegio)
                                                        .mensajeAlerta("El trámite de dotación para " + colegio + " ("
                                                                        + nroActa
                                                                        + ") ha sido concluido y consolidado por la UBM.")
                                                        .build());
                                } catch (Exception e) {
                                        log.warn("Aviso al notificar aprobación final de dotación: {}", e.getMessage());
                                }

                                return mapToDTO(aprobada);
                        }
                        case "OBSERVAR" -> {
                                if (motivo.isBlank()) {
                                        throw new IllegalArgumentException(
                                                        "El motivo de observación del acta es obligatorio");
                                }

                                dotacion.setEstadoFlujo(6); // 6 = Acta Observada por UBM
                                dotacion.setFechaDictamen(LocalDateTime.now());
                                dotacion.setUsuarioUbm(usuarioUbm);
                                dotacion.setMotivoDictamen(motivo);

                                SolicitudDotacion observada = solicitudDotacionRepository.save(dotacion);

                                registrarEventoBitacora(usuarioUbm, "VALIDAR_ACTA_DOTACION_OBSERVAR",
                                                idSolicitudDotacion,
                                                "Acta observada por UBM para dotación #" + idSolicitudDotacion
                                                                + ". Motivo: " + motivo);

                                try {
                                        if (dotacion.getUsuarioDirector() != null) {
                                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                                .usuarioDestino(dotacion.getUsuarioDirector())
                                                                .rolDestino(4)
                                                                .tipoNotificacion(5)
                                                                .tituloAlerta("Acta de Dotación Observada por UBM")
                                                                .mensajeAlerta("La UBM ha observado el acta de dotación ("
                                                                                + nroActa + "). Motivo: "
                                                                                + motivo
                                                                                + ". Por favor subsane la observación y vuelva a subir el documento firmado.")
                                                                .build());
                                        }
                                } catch (Exception e) {
                                        log.warn("Aviso al notificar observación de acta: {}", e.getMessage());
                                }

                                return mapToDTO(observada);
                        }
                        case "RECHAZAR" -> {
                                if (motivo.isBlank()) {
                                        throw new IllegalArgumentException(
                                                        "El motivo de rechazo definitivo de la dotación es obligatorio");
                                }

                                dotacion.setEstadoFlujo(4); // 4 = Rechazado por UBM
                                dotacion.setFechaDictamen(LocalDateTime.now());
                                dotacion.setUsuarioUbm(usuarioUbm);
                                dotacion.setMotivoRechazo(motivo);
                                dotacion.setMotivoDictamen(motivo);

                                // Eliminar o anular activos transitorios vinculados para que no figuren en
                                // inventario ni semáforo
                                List<ActivoFijo> activos = activoFijoRepository
                                                .findBySolicitudDotacion_IdSolicitudDotacion(idSolicitudDotacion);
                                try {
                                        activoFijoRepository.deleteAll(activos);
                                } catch (Exception e) {
                                        for (ActivoFijo a : activos) {
                                                a.setMarcaBaja(true);
                                                a.setEsOperativo(false);
                                                a.setEstadoLegal(4);
                                                activoFijoRepository.save(a);
                                        }
                                }

                                SolicitudDotacion rechazada = solicitudDotacionRepository.save(dotacion);

                                registrarEventoBitacora(usuarioUbm, "VALIDAR_ACTA_DOTACION_RECHAZAR",
                                                idSolicitudDotacion,
                                                "Dotación rechazada definitivamente por UBM #" + idSolicitudDotacion
                                                                + ". Motivo: " + motivo);

                                try {
                                        if (dotacion.getUsuarioDirector() != null) {
                                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                                .usuarioDestino(dotacion.getUsuarioDirector())
                                                                .rolDestino(4)
                                                                .tipoNotificacion(5)
                                                                .tituloAlerta("Dotación Rechazada por UBM")
                                                                .mensajeAlerta("La UBM ha rechazado formalmente la dotación ("
                                                                                + nroActa + "). Motivo: "
                                                                                + motivo)
                                                                .build());
                                        }
                                        notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                        .rolDestino(3) // DME
                                                        .tipoNotificacion(5)
                                                        .tituloAlerta("Dotación Rechazada por UBM: " + colegio)
                                                        .mensajeAlerta("El trámite de dotación para " + colegio + " ("
                                                                        + nroActa
                                                                        + ") ha sido rechazado por UBM. Motivo: "
                                                                        + motivo)
                                                        .build());
                                } catch (Exception e) {
                                        log.warn("Aviso al notificar rechazo de dotación: {}", e.getMessage());
                                }

                                return mapToDTO(rechazada);
                        }
                        default -> throw new IllegalArgumentException(
                                        "Decisión de validación no válida: " + dto.getDecision()
                                                        + ". Debe ser APROBAR, OBSERVAR o RECHAZAR.");
                }
        }

        @Override
        @Transactional(readOnly = true)
        public DotacionActaFirmadaArchivoDTO obtenerActaFirmada(Integer idSolicitudDotacion) {
                return obtenerActaFirmada(idSolicitudDotacion, null);
        }

        @Override
        @Transactional(readOnly = true)
        public DotacionActaFirmadaArchivoDTO obtenerActaFirmada(Integer idSolicitudDotacion, Integer idOperador) {
                log.info("Obteniendo documento del acta firmada para dotación ID: {}", idSolicitudDotacion);
                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                                                org.springframework.http.HttpStatus.NOT_FOUND,
                                                "Dotación no encontrada con ID: " + idSolicitudDotacion));

                Integer idUeObj = dotacion.getUnidadEducativa() != null ? dotacion.getUnidadEducativa().getIdUe()
                                : null;
                validarAccesoLecturaUe(idUeObj, idOperador, "el acta firmada de la dotación #" + idSolicitudDotacion);

                String base64 = dotacion.getActaFirmadaBase64();
                if (base64 == null || base64.trim().isBlank()) {
                        throw new org.springframework.web.server.ResponseStatusException(
                                        org.springframework.http.HttpStatus.NOT_FOUND,
                                        "No existe acta firmada cargada para la dotación #" + idSolicitudDotacion);
                }

                String raw = base64.trim();
                String contentType = "application/pdf";
                String ext = "pdf";

                if (raw.startsWith("data:") && raw.contains(";base64,")) {
                        int headerEnd = raw.indexOf(";base64,");
                        contentType = raw.substring(5, headerEnd);
                        raw = raw.substring(headerEnd + 8);
                        if (contentType.toLowerCase().contains("png")) {
                                ext = "png";
                        } else if (contentType.toLowerCase().contains("jpeg")
                                        || contentType.toLowerCase().contains("jpg")) {
                                ext = "jpg";
                        }
                }

                byte[] bytes;
                try {
                        bytes = java.util.Base64.getDecoder().decode(raw);
                } catch (IllegalArgumentException e) {
                        throw new org.springframework.web.server.ResponseStatusException(
                                        org.springframework.http.HttpStatus.BAD_REQUEST,
                                        "El archivo del acta firmada no tiene un formato Base64 válido");
                }

                return DotacionActaFirmadaArchivoDTO.builder()
                                .contenido(bytes)
                                .contentType(contentType)
                                .nombreArchivo("acta_firmada_dotacion_" + idSolicitudDotacion + "." + ext)
                                .build();
        }

        @Override
        @Transactional(readOnly = true)
        public byte[] generarPdfActaDotacion(Integer idSolicitudDotacion) {
                return generarPdfActaDotacion(idSolicitudDotacion, null);
        }

        @Override
        @Transactional(readOnly = true)
        public byte[] generarPdfActaDotacion(Integer idSolicitudDotacion, Integer idOperador) {
                log.info("Generando PDF de Acta de Asignación para dotación ID: {}", idSolicitudDotacion);
                SolicitudDotacion dotacion = solicitudDotacionRepository.findById(idSolicitudDotacion)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Solicitud de dotación no encontrada con ID: " + idSolicitudDotacion));

                Integer idUeObj = dotacion.getUnidadEducativa() != null ? dotacion.getUnidadEducativa().getIdUe()
                                : null;
                validarAccesoLecturaUe(idUeObj, idOperador, "el PDF del acta de dotación #" + idSolicitudDotacion);

                List<ActivoFijo> activos = new ArrayList<>();
                if (dotacion.getCodigosGenerados() != null && !dotacion.getCodigosGenerados().isBlank()) {
                        String[] cods = dotacion.getCodigosGenerados().split(",");
                        for (String c : cods) {
                                String codLimpio = c.trim();
                                if (!codLimpio.isEmpty()) {
                                        activoFijoRepository.findByCodigoPatrimonialAndMarcaBajaFalse(codLimpio)
                                                        .ifPresent(activos::add);
                                }
                        }
                }

                Usuario directorTitular = null;
                if (dotacion.getUsuarioDirector() != null) {
                        directorTitular = usuarioRepository.findById(dotacion.getUsuarioDirector()).orElse(null);
                }
                if (directorTitular == null && dotacion.getUnidadEducativa() != null
                                && dotacion.getUnidadEducativa().getUsuarioDirectorTitularActual() != null) {
                        directorTitular = usuarioRepository
                                        .findById(dotacion.getUnidadEducativa().getUsuarioDirectorTitularActual())
                                        .orElse(null);
                }
                Usuario operadorUbm = dotacion.getUsuarioUbm() != null
                                ? usuarioRepository.findById(dotacion.getUsuarioUbm()).orElse(null)
                                : null;
                String nombreAmbienteDestino = null;
                if (dotacion.getIdAmbienteDestino() != null) {
                        nombreAmbienteDestino = ambienteRepository.findById(dotacion.getIdAmbienteDestino())
                                        .map(Ambiente::getNombreAmbiente)
                                        .orElse(null);
                }

                return generadorPdfService.generarPdfActaDotacion(
                                dotacion, activos, directorTitular, operadorUbm, nombreAmbienteDestino);
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarPorUnidadEducativa(Integer idUe) {
                return listarPorUnidadEducativa(idUe, null);
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarPorUnidadEducativa(Integer idUe, Integer idOperador) {
                validarAccesoLecturaUe(idUe, idOperador, "las solicitudes de dotación");
                log.info("Listando solicitudes de dotación para UE ID: {}", idUe);
                return solicitudDotacionRepository.findByUnidadEducativa_IdUeOrderByFechaSolicitudDesc(idUe)
                                .stream()
                                .map(this::mapToDTO)
                                .toList();
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarPorEstado(Integer estadoFlujo) {
                return listarPorEstado(estadoFlujo, null);
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarPorEstado(Integer estadoFlujo, Integer idOperador) {
                validarAccesoLecturaGlobal(idOperador, "solicitudes de dotación por estado");
                log.info("Listando solicitudes de dotación por estado de flujo: {}", estadoFlujo);
                return solicitudDotacionRepository.findByEstadoFlujoOrderByFechaSolicitudAsc(estadoFlujo)
                                .stream()
                                .map(this::mapToDTO)
                                .toList();
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarConFiltros(Integer usuarioSolicitante, Integer tipoOrigen,
                        Integer estado,
                        Integer idUe, Integer idSie, LocalDateTime desde, LocalDateTime hasta) {
                return listarConFiltros(usuarioSolicitante, tipoOrigen, estado, idUe, idSie, desde, hasta, null);
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarConFiltros(Integer usuarioSolicitante, Integer tipoOrigen,
                        Integer estado,
                        Integer idUe, Integer idSie, LocalDateTime desde, LocalDateTime hasta, Integer idOperador) {
                validarAccesoLecturaGlobal(idOperador, "el listado global de solicitudes de dotación");
                return solicitudDotacionRepository.findAll().stream()
                                .filter(d -> usuarioSolicitante == null
                                                || Objects.equals(d.getUsuarioSolicitante(), usuarioSolicitante))
                                .filter(d -> tipoOrigen == null || Objects.equals(d.getTipoOrigen(), tipoOrigen))
                                .filter(d -> estado == null || Objects.equals(d.getEstadoFlujo(), estado))
                                .filter(d -> idUe == null
                                                || (d.getUnidadEducativa() != null && Objects
                                                                .equals(d.getUnidadEducativa().getIdUe(), idUe)))
                                .filter(d -> idSie == null || (d.getUnidadEducativa() != null
                                                && d.getUnidadEducativa().getSieInfraestructura() != null
                                                && Objects.equals(
                                                                d.getUnidadEducativa().getSieInfraestructura()
                                                                                .getIdSieInfraestructura(),
                                                                idSie)))
                                .filter(d -> desde == null || (d.getFechaSolicitud() != null
                                                && !d.getFechaSolicitud().isBefore(desde)))
                                .filter(d -> hasta == null || (d.getFechaSolicitud() != null
                                                && !d.getFechaSolicitud().isAfter(hasta)))
                                .sorted((a, b) -> {
                                        LocalDateTime fa = a.getFechaSolicitud() != null ? a.getFechaSolicitud()
                                                        : LocalDateTime.MIN;
                                        LocalDateTime fb = b.getFechaSolicitud() != null ? b.getFechaSolicitud()
                                                        : LocalDateTime.MIN;
                                        return fb.compareTo(fa);
                                })
                                .map(this::mapToDTO)
                                .toList();
        }

        @Override
        @Transactional(readOnly = true)
        public List<SolicitudDotacionDTO> listarTodas() {
                log.info("Listando todas las solicitudes de dotación registradas");
                return listarConFiltros(null, null, null, null, null, null, null);
        }

        @Override
        @Transactional
        public SolicitudDotacionDTO crearDotacionOficio(SolicitudDotacionCreateDTO dto) {
                if (dto == null) {
                        throw new IllegalArgumentException("Los datos de la dotación de oficio son obligatorios");
                }
                log.info("Creando dotación de oficio por DME para UE ID: {}, cantidad: {}", dto.getIdUe(),
                                dto.getCantidad());

                validarCantidadDotacion(dto.getCantidad(), "dotación de oficio");

                if (dto.getIdCatalogo() == null) {
                        throw new IllegalArgumentException(
                                        "Debe seleccionar un bien del catálogo municipal para la dotación de oficio");
                }
                if (dto.getIdUe() == null) {
                        throw new IllegalArgumentException(
                                        "La Unidad Educativa beneficiaria es obligatoria para la dotación de oficio");
                }

                Integer fallbackOp = dto.getUsuarioSolicitante() != null ? dto.getUsuarioSolicitante()
                                : dto.getUsuarioDirector();
                Integer idOperador = OperadorAutenticadoResolver.resolverIdUsuarioEstatico(null, null, fallbackOp);
                if (idOperador == null) {
                        throw new SecurityException(
                                        "Debe identificarse un funcionario activo de DME o UBM para registrar una dotación de oficio.");
                }
                Usuario operador = usuarioRepository.findById(idOperador).orElse(null);
                if (operador == null || Boolean.TRUE.equals(operador.getMarcaBaja())
                                || (!Integer.valueOf(1).equals(operador.getRol())
                                                && !Integer.valueOf(3).equals(operador.getRol()))) {
                        throw new SecurityException(
                                        "Acceso denegado: solo un funcionario activo de DME o UBM puede registrar una dotación de oficio.");
                }

                CatalogoBien catalogoBien = catalogoBienRepository.findById(dto.getIdCatalogo())
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "Bien del catálogo no encontrado con ID: " + dto.getIdCatalogo()));
                if (Boolean.TRUE.equals(catalogoBien.getMarcaBaja())) {
                        throw new IllegalStateException(
                                        "El bien del catálogo seleccionado se encuentra dado de baja y no puede asignarse en dotación de oficio.");
                }

                UnidadEducativa ue = unidadEducativaRepository.findById(dto.getIdUe())
                                .orElseThrow(
                                                () -> new IllegalArgumentException(
                                                                "Unidad Educativa no encontrada con ID: "
                                                                                + dto.getIdUe()));
                if (Boolean.TRUE.equals(ue.getMarcaBaja())) {
                        throw new IllegalStateException(
                                        "La Unidad Educativa '" + ue.getNombreColegio()
                                                        + "' se encuentra dada de baja.");
                }

                // Decisión 2 / Ajuste U.E. Acéfala: si la U.E. cuenta con Director Titular, se
                // resuelve desde la unidad;
                // si la U.E. se encuentra acéfala (idDirectorTitular == null), se permite
                // registrar y derivar a UBM
                // guardando usuarioDirector = null (a diferencia de crearSolicitudDotacion que
                // bloquea al solicitante).
                Integer idDirectorTitular = ue.getUsuarioDirectorTitularActual();

                Integer saldoAlSolicitar = calcularSaldoDeficit(ue);

                SolicitudDotacion dotacion = new SolicitudDotacion();
                dotacion.setUnidadEducativa(ue);
                dotacion.setTipoOrigen(2); // 2 = De Oficio (DME)
                dotacion.setUsuarioSolicitante(operador.getIdUsuario());
                dotacion.setUsuarioDirector(idDirectorTitular); // Resuelto desde la unidad (o null si acéfala)
                dotacion.setUsuarioDirEducacion(operador.getIdUsuario());
                dotacion.setCatalogoBien(catalogoBien);
                dotacion.setDescripcionPedido(dto.getDescripcionPedido() != null ? dto.getDescripcionPedido().trim()
                                : ("Dotación de Oficio por DME: " + catalogoBien.getNombreBien()));
                dotacion.setJustificacion(
                                dto.getJustificacion() != null ? dto.getJustificacion().trim()
                                                : dotacion.getDescripcionPedido());
                dotacion.setCantidad(dto.getCantidad());
                dotacion.setSaldoAlSolicitar(saldoAlSolicitar);
                dotacion.setEstadoFlujo(2); // 2 = Derivado directamente a UBM para despacho
                dotacion.setFechaSolicitud(LocalDateTime.now());
                dotacion.setFechaDerivacion(LocalDateTime.now());

                SolicitudDotacion guardada = solicitudDotacionRepository.save(dotacion);

                // Bitácora de Auditoría
                registrarEventoBitacora(guardada.getUsuarioSolicitante(), "CREAR_DOTACION_OFICIO",
                                guardada.getIdSolicitudDotacion(),
                                "Dotación de oficio por DME creada: " + guardada.getCantidad() + " unidades de "
                                                + catalogoBien.getNombreBien() + " para " + ue.getNombreColegio());

                // Notificar a Administrador UBM
                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                .rolDestino(1) // Admin UBM institucional
                                .tipoNotificacion(5) // Dotación
                                .tituloAlerta("Dotación de Oficio por DME")
                                .mensajeAlerta("La Dirección Municipal de Educación ha dispuesto una dotación de oficio de "
                                                + dto.getCantidad() + " unidades para " + ue.getNombreColegio()
                                                + " (Solicitud #"
                                                + guardada.getIdSolicitudDotacion() + ").")
                                .build());

                // Notificar nominalmente al Director Titular de la Unidad Educativa beneficiada
                // (si existe)
                if (idDirectorTitular != null) {
                        try {
                                notificacionService.crearNotificacion(NotificacionCreateDTO.builder()
                                                .usuarioDestino(idDirectorTitular)
                                                .rolDestino(4)
                                                .tipoNotificacion(5)
                                                .tituloAlerta("Dotación de Oficio Asignada por DME")
                                                .mensajeAlerta("La Dirección Municipal de Educación ha dispuesto una dotación directa de "
                                                                + dto.getCantidad()
                                                                + " unidades para su establecimiento ("
                                                                + ue.getNombreColegio()
                                                                + ").")
                                                .build());
                        } catch (Exception e) {
                                log.warn("Aviso al notificar director sobre dotación de oficio: {}", e.getMessage());
                        }
                }

                log.info("Dotación de oficio registrada con ID: #{} y derivada directamente a UBM",
                                guardada.getIdSolicitudDotacion());
                return mapToDTO(guardada);
        }

        private SolicitudDotacionDTO mapToDTO(SolicitudDotacion d) {
                UnidadEducativa ue = d.getUnidadEducativa();
                String nombreAmb = null;
                if (d.getIdAmbienteDestino() != null) {
                        nombreAmb = ambienteRepository.findById(d.getIdAmbienteDestino())
                                        .map(Ambiente::getNombreAmbiente)
                                        .orElse(null);
                }

                CatalogoBien cat = d.getCatalogoBien();
                String nombreBien = cat != null ? cat.getNombreBien() : null;
                Integer categoria = cat != null ? cat.getCategoria() : null;
                String nombreCategoria = resolverNombreCategoriaDotacion(categoria);

                String nombreSolicitante = null;
                if (d.getUsuarioSolicitante() != null) {
                        nombreSolicitante = usuarioRepository.findById(d.getUsuarioSolicitante())
                                        .map(u -> ((u.getNombres() != null ? u.getNombres() : "") + " "
                                                        + (u.getApellidos() != null ? u.getApellidos() : "")).trim())
                                        .orElse(null);
                }

                boolean tieneDirectorTitularActivo = false;
                String nombreDirectorTitularActual = null;
                Integer idDirectorTitularActual = null;

                if (ue != null) {
                        UnidadEducativa ueFresca = ue.getIdUe() != null
                                        ? unidadEducativaRepository.findById(ue.getIdUe()).orElse(ue)
                                        : ue;
                        Integer idTitular = ueFresca.getUsuarioDirectorTitularActual();
                        if (idTitular != null) {
                                Usuario titular = usuarioRepository.findById(idTitular).orElse(null);
                                if (titular != null && !Boolean.TRUE.equals(titular.getMarcaBaja())
                                                && titular.getRol() != null
                                                && titular.getRol() == 4) {
                                        tieneDirectorTitularActivo = true;
                                        idDirectorTitularActual = titular.getIdUsuario();
                                        nombreDirectorTitularActual = ((titular.getNombres() != null
                                                        ? titular.getNombres()
                                                        : "") + " "
                                                        + (titular.getApellidos() != null ? titular.getApellidos()
                                                                        : ""))
                                                        .trim();
                                }
                        }
                }

                Integer usuarioDirectorFinal = d.getUsuarioDirector();
                String nombreDirector = null;
                if (usuarioDirectorFinal != null) {
                        nombreDirector = usuarioRepository.findById(usuarioDirectorFinal)
                                        .map(u -> ((u.getNombres() != null ? u.getNombres() : "") + " "
                                                        + (u.getApellidos() != null ? u.getApellidos() : "")).trim())
                                        .orElse(null);
                }

                // Si la dotación nació acéfala y d.getUsuarioDirector() era null, reflejar
                // titular actual activo:
                if (nombreDirector == null && nombreDirectorTitularActual != null) {
                        nombreDirector = nombreDirectorTitularActual;
                }
                if (usuarioDirectorFinal == null && idDirectorTitularActual != null) {
                        usuarioDirectorFinal = idDirectorTitularActual;
                }

                String nombreOrigen = d.getTipoOrigen() != null && d.getTipoOrigen() == 2 ? "De Oficio (DME)"
                                : "Solicitud del Director";

                boolean tieneActa = d.getActaFirmadaBase64() != null && !d.getActaFirmadaBase64().isBlank();
                String codigoSie = null;
                String turnoStr = null;
                if (ue != null) {
                        codigoSie = ue.getCodigoSieAcademico() != null && !ue.getCodigoSieAcademico().isBlank()
                                        ? ue.getCodigoSieAcademico()
                                        : (ue.getSieInfraestructura() != null
                                                        ? ue.getSieInfraestructura().getCodigoSieInfraestructura()
                                                        : null);
                        if (ue.getTurno() != null) {
                                turnoStr = switch (ue.getTurno()) {
                                        case 1, 101, 301 -> "Mañana";
                                        case 2, 102, 302 -> "Tarde";
                                        case 3, 103, 303 -> "Noche";
                                        case 4, 104, 304 -> "Continuo";
                                        default -> "Regular";
                                };
                        }
                }

                long cantidadEntregada = 0;
                if (d.getIdSolicitudDotacion() != null) {
                        cantidadEntregada = activoFijoRepository
                                        .countBySolicitudDotacion_IdSolicitudDotacionAndMarcaBajaFalse(
                                                        d.getIdSolicitudDotacion());
                }

                return SolicitudDotacionDTO.builder()
                                .idSolicitudDotacion(d.getIdSolicitudDotacion())
                                .idUe(ue != null ? ue.getIdUe() : null)
                                .nombreColegio(ue != null ? ue.getNombreColegio() : null)
                                .codigoSie(codigoSie)
                                .turno(turnoStr)
                                .tieneActaFirmada(tieneActa)
                                .descripcionPedido(d.getDescripcionPedido())
                                .cantidad(d.getCantidad())
                                .cantidadSolicitada(d.getCantidad())
                                .cantidadEntregada((int) cantidadEntregada)
                                .idCatalogo(cat != null ? cat.getIdCatalogo() : null)
                                .nombreBien(nombreBien)
                                .categoria(categoria)
                                .nombreCategoria(nombreCategoria)
                                .tipoOrigen(d.getTipoOrigen() != null ? d.getTipoOrigen() : 1)
                                .nombreTipoOrigen(nombreOrigen)
                                .usuarioSolicitante(d.getUsuarioSolicitante())
                                .nombreUsuarioSolicitante(nombreSolicitante)
                                .justificacion(d.getJustificacion())
                                .saldoAlSolicitar(d.getSaldoAlSolicitar())
                                .fechaDerivacion(d.getFechaDerivacion())
                                .fechaDictamen(d.getFechaDictamen())
                                .fechaRecepcion(d.getFechaRecepcion())
                                .motivoDictamen(d.getMotivoDictamen())
                                .estadoFlujo(d.getEstadoFlujo())
                                .fechaSolicitud(d.getFechaSolicitud())
                                .usuarioDirector(usuarioDirectorFinal)
                                .nombreUsuarioDirector(nombreDirector)
                                .tieneDirectorTitularActivo(tieneDirectorTitularActivo)
                                .usuarioDirEducacion(d.getUsuarioDirEducacion())
                                .usuarioUbm(d.getUsuarioUbm())
                                .motivoRechazo(d.getMotivoRechazo())
                                .idAmbienteDestino(d.getIdAmbienteDestino())
                                .nombreAmbienteDestino(nombreAmb)
                                .numeroActaAsignacion(d.getNumeroActaAsignacion())
                                .codigosGenerados(d.getCodigosGenerados())
                                .actaFirmadaBase64(d.getActaFirmadaBase64())
                                .fechaRecepcionDirector(d.getFechaRecepcionDirector())
                                .build();
        }
}
