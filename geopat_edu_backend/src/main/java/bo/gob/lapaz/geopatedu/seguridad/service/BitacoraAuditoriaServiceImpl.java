package bo.gob.lapaz.geopatedu.seguridad.service;

import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraCreateDTO;
import bo.gob.lapaz.geopatedu.seguridad.dto.BitacoraDTO;
import bo.gob.lapaz.geopatedu.seguridad.entity.BitacoraAuditoria;
import bo.gob.lapaz.geopatedu.seguridad.repository.BitacoraAuditoriaRepository;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class BitacoraAuditoriaServiceImpl implements BitacoraAuditoriaService {

    private static final int MAX_REINTENTOS_UUID = 20;

    private final BitacoraAuditoriaRepository bitacoraAuditoriaRepository;
    private final UsuarioRepository usuarioRepository;

    private String generarUuidUnicoRespaldo() {
        for (int intento = 0; intento < MAX_REINTENTOS_UUID; intento++) {
            String candidato = UUID.randomUUID().toString();
            if (!bitacoraAuditoriaRepository.existsByCodigoUuidRespaldo(candidato)) {
                return candidato;
            }
            log.warn("Colisión detectada al generar UUID de bitácora (intento {}): {}", intento + 1, candidato);
        }
        throw new IllegalStateException("No se pudo generar un código UUID único de respaldo para la bitácora de auditoría.");
    }

    @Override
    @Transactional
    public BitacoraDTO registrarEvento(BitacoraCreateDTO dto) {
        log.info("Registrando evento en bitácora: usuario={}, accion='{}', ip='{}'",
                dto.getIdUsuario(), dto.getAccionRealizada(), dto.getIpOrigen());
        BitacoraAuditoria logEntity = new BitacoraAuditoria();
        logEntity.setIdUsuario(dto.getIdUsuario());
        logEntity.setAccionRealizada(dto.getAccionRealizada() != null ? dto.getAccionRealizada() : (dto.getAccion() != null ? dto.getAccion() : "OPERACION_SISTEMA"));
        logEntity.setTablaAfectada(dto.getTablaAfectada());
        logEntity.setIdRegistroAfectado(dto.getIdRegistroAfectado());
        logEntity.setDetalleCambio(dto.getDetalleCambio());
        logEntity.setIpOrigen(dto.getIpOrigen() != null ? dto.getIpOrigen() : "127.0.0.1");
        logEntity.setCoordenadasGps(dto.getCoordenadasGps());

        String uuidExterno = dto.getCodigoUuidRespaldo() != null ? dto.getCodigoUuidRespaldo().trim() : "";
        String uuidFinal = (!uuidExterno.isEmpty() && !bitacoraAuditoriaRepository.existsByCodigoUuidRespaldo(uuidExterno))
                ? uuidExterno
                : generarUuidUnicoRespaldo();
        logEntity.setCodigoUuidRespaldo(uuidFinal);
        logEntity.setFechaHora(LocalDateTime.now());

        BitacoraAuditoria guardado = bitacoraAuditoriaRepository.save(logEntity);
        log.info("Evento de auditoría registrado exitosamente con ID: {}", guardado.getIdLog());
        return mapToDTO(guardado);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BitacoraDTO> listarTodo() {
        return listarTodo(null, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BitacoraDTO> listarTodo(LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde != null && fechaHasta != null && fechaDesde.isAfter(fechaHasta)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la fecha final.");
        }

        List<BitacoraAuditoria> registros;
        if (fechaDesde != null && fechaHasta != null) {
            LocalDateTime inicio = fechaDesde.atStartOfDay();
            LocalDateTime fin = fechaHasta.atTime(LocalTime.MAX);
            log.info("Consultando eventos de bitácora entre {} y {}", inicio, fin);
            registros = bitacoraAuditoriaRepository.findByFechaHoraBetweenOrderByFechaHoraDesc(inicio, fin);
        } else if (fechaDesde != null) {
            LocalDateTime inicio = fechaDesde.atStartOfDay();
            log.info("Consultando eventos de bitácora desde {}", inicio);
            registros = bitacoraAuditoriaRepository.findByFechaHoraGreaterThanEqualOrderByFechaHoraDesc(inicio);
        } else if (fechaHasta != null) {
            LocalDateTime fin = fechaHasta.atTime(LocalTime.MAX);
            log.info("Consultando eventos de bitácora hasta {}", fin);
            registros = bitacoraAuditoriaRepository.findByFechaHoraLessThanEqualOrderByFechaHoraDesc(fin);
        } else {
            log.info("Consultando todos los eventos de bitácora ordenados descendentemente");
            registros = bitacoraAuditoriaRepository.findAllByOrderByFechaHoraDesc();
        }

        List<BitacoraDTO> eventos = registros.stream()
                .map(this::mapToDTO)
                .toList();
        log.info("Se recuperaron {} eventos de bitácora", eventos.size());
        return eventos;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BitacoraDTO> listarPorUsuario(Integer idUsuario) {
        log.info("Consultando eventos de bitácora para idUsuario: {}", idUsuario);
        List<BitacoraDTO> eventos = bitacoraAuditoriaRepository.findByIdUsuarioOrderByFechaHoraDesc(idUsuario)
                .stream()
                .map(this::mapToDTO)
                .toList();
        log.info("Se recuperaron {} eventos para el idUsuario: {}", eventos.size(), idUsuario);
        return eventos;
    }

    @Override
    @Transactional(readOnly = true)
    public BitacoraDTO buscarPorUuid(String uuid) {
        log.info("Buscando evento de bitácora con UUID de respaldo: {}", uuid);
        return bitacoraAuditoriaRepository.findByCodigoUuidRespaldo(uuid)
                .map(entity -> {
                    log.info("Evento encontrado con ID log: {}", entity.getIdLog());
                    return mapToDTO(entity);
                })
                .orElseThrow(() -> {
                    log.warn("Registro de bitácora no encontrado para UUID: {}", uuid);
                    return new EntityNotFoundException("Registro de bitácora no encontrado para UUID: " + uuid);
                });
    }

    private BitacoraDTO mapToDTO(BitacoraAuditoria entity) {
        String nombreUsuario = entity.getIdUsuario() != null
                ? "Usuario #" + entity.getIdUsuario()
                : "Acceso No Identificado";
        Integer rol = null;
        String rolDesc = entity.getIdUsuario() != null ? "Funcionario Municipal" : "Externo / No Autenticado";

        if (usuarioRepository != null && entity.getIdUsuario() != null) {
            try {
                var userOpt = usuarioRepository.findById(entity.getIdUsuario());
                if (userOpt.isPresent()) {
                    var u = userOpt.get();
                    nombreUsuario = u.getNombres() + " " + u.getApellidos();
                    rol = u.getRol();
                    rolDesc = switch (u.getRol() != null ? u.getRol() : 0) {
                        case 1 -> "Administrador UBM";
                        case 2 -> "Rol 2 (histórico, inactivo)";
                        case 3 -> "Dirección Municipal de Educación (DME)";
                        case 4 -> "Director de Unidad Educativa";
                        case 5 -> "Secretaría";
                        case 6 -> "Conserje";
                        default -> "Usuario";
                    };
                }
            } catch (Exception ex) {
                log.debug("Aviso al obtener usuario para bitácora: {}", ex.getMessage());
            }
        }

        String accionNormalizada = entity.getAccionRealizada();
        if (accionNormalizada != null) {
            String actUpper = accionNormalizada.toUpperCase();
            if (actUpper.contains("PERSONAL_APOYO")
                    || actUpper.contains("_USUARIO")
                    || actUpper.endsWith("_EDIFICIO")
                    || actUpper.endsWith("_UE")
                    || actUpper.endsWith("_AMBIENTE")
                    || actUpper.equals("DESIGNACION_UE_RESPONSABLE")
                    || actUpper.equals("DESIGNACION_DIRECTOR_TITULAR")
                    || actUpper.endsWith("_CATALOGO")
                    || actUpper.endsWith("_MIGRACION")
                    || actUpper.equals("HOMOLOGACION_OFICIAL_UBM_LOTE")
                    || actUpper.startsWith("HOMOLOGACION_OFICIAL_UBM_LOTE_")
                    || actUpper.equals("DERIVAR_DOTACION_UBM")
                    || actUpper.contains("_DOTACION")
                    || actUpper.endsWith("_INCORPORACION")
                    || actUpper.equals("REPORTE_ASIGNACIONES_FUNCIONARIO")
                    || actUpper.equals("TRASLADO_INTERNO_EJECUTADO")
                    || actUpper.endsWith("_TRASLADO_INTERNO")
                    || actUpper.endsWith("_TRANSFERENCIA_UE")
                    || actUpper.startsWith("TRANSFERENCIA_")
                    || actUpper.equals("REPORTE_DANO_ACTIVO")
                    || actUpper.equals("VOBO_DIRECTOR_BAJA")
                    || actUpper.equals("REPARACION_INTERNA_ACTIVO")
                    || actUpper.equals("APROBACION_BAJA_UBM")
                    || actUpper.equals("OBSERVACION_BAJA_UBM")
                    || actUpper.equals("RECHAZO_BAJA_UBM")
                    || actUpper.equals("CARGA_ADJUNTO_TRAMITE")
                    || actUpper.equals("ELIMINACION_ADJUNTO_TRAMITE")
                    || actUpper.startsWith("SUBIDA_EXPEDIENTE_PDF")
                    || actUpper.equals("REEMPLAZO_EXPEDIENTE_PDF")
                    || actUpper.equals("INICIO_RELEVO_CUSTODIA")
                    || actUpper.equals("CARGA_ACTA_RELEVO")
                    || actUpper.equals("APROBACION_RELEVO_UBM")
                    || actUpper.equals("OBSERVACION_RELEVO_UBM")
                    || actUpper.equals("REASIGNACION_MASIVA_DIRECTORES")
                    || actUpper.equals("INSPECCION_PERIMETRAL_AMBIENTE")
                    || actUpper.equals("INSPECCION_HALLAZGO_OTRA_UE")
                    || actUpper.equals("INSPECCION_HALLAZGO_BAJA")
                    || actUpper.equals("GENERACION_CIERRE_GESTION")
                    || actUpper.equals("GENERACION_CIERRE_GESTION_ASISTIDA_UBM")
                    || actUpper.equals("CARGA_PDF_CIERRE_GESTION")
                    || actUpper.equals("APROBACION_CIERRE_UBM")
                    || actUpper.equals("OBSERVACION_CIERRE_UBM")
                    || actUpper.equals("DECLARACION_FIRMADA_DIRECTOR")
                    || actUpper.equals("DECLARACION_SELLADA_UBM")
                    || actUpper.equals("RECORDATORIO_DECLARACION_UBM")
                    || actUpper.equals("CAMBIO_CONTRASENA_PROPIA")
                    || actUpper.equals("RESTABLECIMIENTO_CONTRASENA")
                    || actUpper.equals("INTENTO_LOGIN_FALLIDO")
                    || actUpper.equals("IMPRESION_ETIQUETAS_A4")) {
                // Conservar la acción descriptiva de usuarios, personal de apoyo, infraestructura, catálogo, migración y dotaciones
                accionNormalizada = actUpper;
            } else if (actUpper.contains("CREAC") || actUpper.contains("ALTA") || actUpper.contains("REGISTRO")) accionNormalizada = "CREACION";
            else if (actUpper.contains("ESTADO") || actUpper.contains("ACTUALIZA") || actUpper.contains("MODIFICAC")) accionNormalizada = "ACTUALIZACION_ESTADO";
            else if (actUpper.contains("TRASLADO")) accionNormalizada = "TRASLADO_AULA";
            else if (actUpper.contains("RELEVO")) accionNormalizada = "RELEVO_CUSTODIA";
            else if (actUpper.contains("BAJA") && !actUpper.contains("RESOLUCION")) accionNormalizada = "SOLICITUD_BAJA";
            else if (actUpper.contains("RESOLUCION") || actUpper.contains("UBM") || actUpper.contains("AUTORIZ")) accionNormalizada = "RESOLUCION_UBM";
            else if (actUpper.contains("EXCEL") || actUpper.contains("MIGRAC") || actUpper.contains("PLANTILLA")) accionNormalizada = "MIGRACION_EXCEL";
            else if (actUpper.contains("CIERRE") || actUpper.contains("DECLARACION")) accionNormalizada = "CIERRE_GESTION";
            else if (actUpper.contains("SESION") || actUpper.contains("LOGIN") || actUpper.contains("AUTH")) accionNormalizada = "AUTENTICACION";
        }

        return BitacoraDTO.builder()
                .idLog(entity.getIdLog())
                .idUsuario(entity.getIdUsuario())
                .nombreUsuario(nombreUsuario)
                .rolUsuario(rol)
                .rolDescripcion(rolDesc)
                .accion(accionNormalizada)
                .accionRealizada(entity.getAccionRealizada())
                .tablaAfectada(entity.getTablaAfectada() != null ? entity.getTablaAfectada() : "sistema")
                .idRegistroAfectado(entity.getIdRegistroAfectado())
                .detalleCambio(entity.getDetalleCambio() != null ? entity.getDetalleCambio() : entity.getAccionRealizada())
                .ipOrigen(entity.getIpOrigen())
                .coordenadasGps(entity.getCoordenadasGps())
                .codigoUuidRespaldo(entity.getCodigoUuidRespaldo())
                .fechaHora(entity.getFechaHora())
                .build();
    }
}
