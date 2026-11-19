package bo.gob.lapaz.geopatedu.common.config;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.parametros.repository.ConceptoRepository;
import bo.gob.lapaz.geopatedu.seguridad.entity.Usuario;
import bo.gob.lapaz.geopatedu.seguridad.repository.UsuarioRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DeclaracionJurada;
import bo.gob.lapaz.geopatedu.trazabilidad.entity.DetalleDeclaracionActivo;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DeclaracionJuradaRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.DetalleDeclaracionActivoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.repository.HistorialMovimientoRepository;
import bo.gob.lapaz.geopatedu.trazabilidad.service.GeneradorPdfService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@Profile("!test")
@RequiredArgsConstructor
public class DatabaseSeeder implements CommandLineRunner {

    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final ConceptoRepository conceptoRepository;
    private final UsuarioRepository usuarioRepository;
    private final UnidadEducativaRepository unidadEducativaRepository;
    private final DeclaracionJuradaRepository declaracionJuradaRepository;
    private final DetalleDeclaracionActivoRepository detalleDeclaracionActivoRepository;
    private final HistorialMovimientoRepository historialMovimientoRepository;
    private final ActivoFijoRepository activoFijoRepository;
    private final PasswordEncoder passwordEncoder;
    private final GeneradorPdfService generadorPdfService;

    @Override
    public void run(String... args) {
        log.info("=== INICIANDO VERIFICACIÓN Y POBLADO DE DATOS SEMILLA GEOPAT-EDU ===");

        // 1. Limpieza preventiva y aseguramiento de columnas en el esquema de PostgreSQL
        depurarColumnasObsoletas();
        asegurarColumnasEsquema();

        // 2. Poblado de las 22 tablas si la base de datos está vacía
        long countConceptos = 0;
        try {
            countConceptos = conceptoRepository.count();
        } catch (Exception ex) {
            log.debug("No se pudo contar conceptos en la base de datos: {}", ex.getMessage());
        }

        if (countConceptos == 0) {
            log.info("Base de datos sin conceptos detectada (count=0). Ejecutando poblado completo desde seed-data.sql...");
            try {
                ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
                populator.addScript(new ClassPathResource("seed-data.sql"));
                populator.setContinueOnError(true);
                populator.execute(dataSource);
                log.info("Poblado SQL ejecutado exitosamente para las 22 tablas con secuencias sincronizadas.");
            } catch (Exception e) {
                log.error("Error al ejecutar seed-data.sql: {}", e.getMessage(), e);
            }
        } else {
            log.info("Base de datos contiene {} conceptos registrados.", countConceptos);
        }

        // 3. Sincronización de Edificios Escolares SIE, Unidades Educativas y Notificaciones realistas
        sincronizarEdificiosUnidadesYNotificaciones();

        // 4. Sincronización de llave foránea id_ue en ambientes y configuración de ambientes semilla
        sincronizarEsquemaYAmbientes();

        // 5. Estandarización de roles oficiales en conceptos (Grupo 1)
        estandarizarRolesConceptos();

        // 6. Estandarización de códigos (1..4) por grupo en catálogo, activos y movimientos de trazabilidad
        estandarizarCodigosYMovimientos();

        // 6.1 Asegurar catálogo completo de bienes y padrón con activos vigentes y de baja
        asegurarCatalogoYActivosSemilla();

        // 6.2 Asegurar Lote #1 de migración histórica con 5 ítems reales y códigos heredados
        asegurarLoteHistoricoSemilla();

        // 7. Verificación de tablas finales (Declaraciones Juradas) en caso de cargas parciales previas
        asegurarDeclaracionesJuradasSemilla();

        // 7.1 Asegurar bitácora inmutable de auditoría con al menos 14 registros detallados
        asegurarBitacoraAuditoriaSemilla();

        // 8. Verificación y reparación idempotente de usuarios institucionales y contraseñas BCrypt
        verificarYRepararUsuarios();

        // 9. Generación y actualización de documentos PDF reales en tamaño Carta (OpenPDF)
        generarPdfsRealesParaSemillas();

        log.info("=== DIAGNÓSTICO Y CARGA DE DATOS COMPLETADA CON ÉXITO ===");
    }

    private void depurarColumnasObsoletas() {
        try {
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas DROP COLUMN IF EXISTS url_documento_pdf");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas DROP COLUMN IF EXISTS url_documento_sellado");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_incorporacion DROP COLUMN IF EXISTS url_documento_acta");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos DROP COLUMN IF EXISTS url_documento_respaldo_sellado");
            log.info("Columnas obsoletas depuradas correctamente en PostgreSQL.");
        } catch (Exception e) {
            log.warn("Aviso al depurar columnas obsoletas: {}", e.getMessage());
        }
    }

    private void asegurarColumnasEsquema() {
        try {
            jdbcTemplate.execute("ALTER TABLE ambientes ADD COLUMN IF NOT EXISTS id_ue integer NULL");
            jdbcTemplate.execute("ALTER TABLE solicitudes_incorporacion ADD COLUMN IF NOT EXISTS estado_fisico integer DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE solicitudes_incorporacion ADD COLUMN IF NOT EXISTS costo_estimado numeric(12,2) DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE solicitudes_incorporacion ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE activos_fijos ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE detalle_activos_incorporacion ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS registro_historico_custodio ADD COLUMN IF NOT EXISTS estado_lote integer DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS dictamen_ubm text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_pdf bytea NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_nombre_archivo varchar(255) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_tamano_bytes bigint NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_hash_sha256 varchar(64) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_fecha_subida timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_usuario_subida integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS fecha_observacion_ubm timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS id_ue integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS gestion integer DEFAULT 2026");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS estado_declaracion integer DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS observacion text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS dictamen_ubm text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS total_operativos integer DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS total_no_operativos integer DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS total_bajas integer DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS tabla_afectada varchar(100) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS id_registro_afectado integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS detalle_cambio text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS motivo_rechazo text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS id_ambiente_destino integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS numero_acta_asignacion varchar(50) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS codigos_generados text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS acta_firmada_base64 text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_recepcion_director timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS unidades_educativas ADD COLUMN IF NOT EXISTS usuario_director_titular_actual integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS sie_infraestructura ADD COLUMN IF NOT EXISTS id_ue_responsable integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS tipo_alcance integer NOT NULL DEFAULT 1");
            jdbcTemplate.execute("""
                CREATE TABLE IF NOT EXISTS relevos_custodia (
                    id_relevo SERIAL PRIMARY KEY,
                    id_ue INT NOT NULL REFERENCES unidades_educativas(id_ue),
                    id_director_saliente INT NOT NULL REFERENCES usuarios(id_usuario),
                    id_director_entrante INT NOT NULL REFERENCES usuarios(id_usuario),
                    estado_relevo VARCHAR(50) NOT NULL DEFAULT 'PENDIENTE_FIRMA',
                    tipo_alcance INT NOT NULL DEFAULT 1,
                    fecha_inicio_proceso TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    fecha_limite_estimada TIMESTAMP NULL,
                    fecha_resolucion_aprobacion TIMESTAMP NULL,
                    documento_acta BYTEA NULL
                )
            """);
            jdbcTemplate.execute("ALTER TABLE IF EXISTS relevos_custodia ADD COLUMN IF NOT EXISTS tipo_alcance integer NOT NULL DEFAULT 1");

            // Nuevas columnas para Módulo de Dotaciones Escolares (HU-14)
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS id_catalogo integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS tipo_origen integer NOT NULL DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS usuario_solicitante integer NULL");
            jdbcTemplate.execute("UPDATE solicitudes_dotacion SET usuario_solicitante = COALESCE(usuario_director, 1) WHERE usuario_solicitante IS NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS justificacion text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS saldo_al_solicitar integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_derivacion timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_dictamen timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_recepcion timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS motivo_dictamen text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS activos_fijos ADD COLUMN IF NOT EXISTS id_solicitud_dotacion integer NULL");
        } catch (Exception e) {
            log.warn("Aviso al asegurar columnas del esquema: {}", e.getMessage());
        }
    }

    private void sincronizarEdificiosUnidadesYNotificaciones() {
        try {
            // Asegurar Subalcaldías oficiales de La Paz (Macrodistritos)
            jdbcTemplate.execute("""
                INSERT INTO subalcaldias (id_subalcaldia, nombre_subalcaldia)
                VALUES
                (1, 'Macrodistrito San Antonio'),
                (2, 'Macrodistrito Periférica'),
                (3, 'Macrodistrito Max Paredes'),
                (4, 'Macrodistrito Centro'),
                (5, 'Macrodistrito Cotahuma'),
                (6, 'Macrodistrito Sur'),
                (7, 'Macrodistrito Mallasa')
                ON CONFLICT (id_subalcaldia) DO UPDATE SET
                    nombre_subalcaldia = EXCLUDED.nombre_subalcaldia;
            """);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('subalcaldias', 'id_subalcaldia'), COALESCE((SELECT MAX(id_subalcaldia) FROM subalcaldias), 7), true)");

            // Asegurar Distritos Municipales oficiales para los 5 Macrodistritos (San Antonio, Centro, Cotahuma, Max Paredes, Sur)
            jdbcTemplate.execute("""
                INSERT INTO distritos_municipales (id_distrito, numero_distrito, id_subalcaldia)
                VALUES
                (1, 14, 1),
                (2, 15, 1),
                (3, 11, 2),
                (4, 3, 3),
                (5, 1, 4),
                (6, 7, 5),
                (7, 18, 6)
                ON CONFLICT (id_distrito) DO UPDATE SET
                    numero_distrito = EXCLUDED.numero_distrito,
                    id_subalcaldia = EXCLUDED.id_subalcaldia;
            """);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('distritos_municipales', 'id_distrito'), COALESCE((SELECT MAX(id_distrito) FROM distritos_municipales), 7), true)");

            // 1. Asegurar 5 Edificios Escolares SIE en 5 Macrodistritos de La Paz
            jdbcTemplate.execute("""
                INSERT INTO sie_infraestructura (id_sie_infraestructura, codigo_sie_infraestructura, nombre_edificio, area_poligono_gps, id_distrito, marca_baja, fecha_creacion, usuario_creacion)
                VALUES
                (1, '80730099', 'Módulo Educativo Copacabana', 'POLYGON((-68.1195 -16.4950, -68.1185 -16.4950, -68.1185 -16.4960, -68.1195 -16.4960, -68.1195 -16.4950))', 1, false, CURRENT_TIMESTAMP, 1),
                (2, '80730100', 'Complejo Escolar Simón Bolívar', 'POLYGON((-68.1350 -16.5020, -68.1340 -16.5020, -68.1340 -16.5030, -68.1350 -16.5030, -68.1350 -16.5020))', 5, false, CURRENT_TIMESTAMP, 1),
                (3, '80730101', 'Módulo Educativo República del Perú', 'POLYGON((-68.1450 -16.4880, -68.1440 -16.4880, -68.1440 -16.4890, -68.1450 -16.4890, -68.1450 -16.4880))', 4, false, CURRENT_TIMESTAMP, 1),
                (4, '80730102', 'Unidad Educativa Holanda', 'POLYGON((-68.1600 -16.4900, -68.1590 -16.4900, -68.1590 -16.4910, -68.1600 -16.4910, -68.1600 -16.4900))', 6, false, CURRENT_TIMESTAMP, 1),
                (5, '80730103', 'Módulo Educativo Los Pinos', 'POLYGON((-68.0850 -16.5400, -68.0840 -16.5400, -68.0840 -16.5410, -68.0850 -16.5410, -68.0850 -16.5400))', 7, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_sie_infraestructura) DO UPDATE SET
                    codigo_sie_infraestructura = EXCLUDED.codigo_sie_infraestructura,
                    nombre_edificio = EXCLUDED.nombre_edificio,
                    area_poligono_gps = EXCLUDED.area_poligono_gps,
                    id_distrito = EXCLUDED.id_distrito,
                    marca_baja = false;
            """);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('sie_infraestructura', 'id_sie_infraestructura'), COALESCE((SELECT MAX(id_sie_infraestructura) FROM sie_infraestructura), 5), true)");

            // 2. Asegurar 10 Unidades Educativas co-habitando en turnos mañana, tarde y noche
            jdbcTemplate.execute("""
                INSERT INTO unidades_educativas (id_ue, id_sie_infraestructura, nombre_colegio, codigo_sie_academico, turno, nivel_educativo, cantidad_estudiantes, marca_baja, fecha_creacion, usuario_creacion)
                VALUES
                (1, 1, 'U.E. Copacabana "C" Secundaria', '80730091', 1, 3, 420, false, CURRENT_TIMESTAMP, 1),
                (2, 1, 'U.E. Copacabana Primaria', '80730092', 2, 2, 380, false, CURRENT_TIMESTAMP, 1),
                (3, 1, 'CEA Copacabana Nocturno', '80730093', 3, 5, 190, false, CURRENT_TIMESTAMP, 1),
                (4, 2, 'U.E. Simón Bolívar Mañana', '80730101', 1, 3, 510, false, CURRENT_TIMESTAMP, 1),
                (5, 2, 'U.E. Simón Bolívar Tarde', '80730102', 2, 2, 480, false, CURRENT_TIMESTAMP, 1),
                (6, 3, 'U.E. República del Perú Mañana', '80730105', 1, 4, 340, false, CURRENT_TIMESTAMP, 1),
                (7, 3, 'U.E. República del Perú Tarde', '80730106', 2, 2, 310, false, CURRENT_TIMESTAMP, 1),
                (8, 4, 'U.E. Holanda Max Paredes Mañana', '80730110', 1, 3, 450, false, CURRENT_TIMESTAMP, 1),
                (9, 4, 'U.E. Holanda Max Paredes Tarde', '80730111', 2, 2, 390, false, CURRENT_TIMESTAMP, 1),
                (10, 5, 'U.E. Los Pinos Sur', '80730120', 1, 4, 520, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ue) DO UPDATE SET
                    id_sie_infraestructura = EXCLUDED.id_sie_infraestructura,
                    nombre_colegio = EXCLUDED.nombre_colegio,
                    codigo_sie_academico = EXCLUDED.codigo_sie_academico,
                    turno = EXCLUDED.turno,
                    nivel_educativo = EXCLUDED.nivel_educativo,
                    cantidad_estudiantes = EXCLUDED.cantidad_estudiantes,
                    marca_baja = false;
            """);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('unidades_educativas', 'id_ue'), COALESCE((SELECT MAX(id_ue) FROM unidades_educativas), 10), true)");

            // 2.1 Designar Unidad Educativa responsable de lo compartido por edificio (Turno Mañana por defecto)
            jdbcTemplate.execute("UPDATE sie_infraestructura SET id_ue_responsable = 1 WHERE id_sie_infraestructura = 1");
            jdbcTemplate.execute("UPDATE sie_infraestructura SET id_ue_responsable = 4 WHERE id_sie_infraestructura = 2");
            jdbcTemplate.execute("UPDATE sie_infraestructura SET id_ue_responsable = 6 WHERE id_sie_infraestructura = 3");
            jdbcTemplate.execute("UPDATE sie_infraestructura SET id_ue_responsable = 8 WHERE id_sie_infraestructura = 4");
            jdbcTemplate.execute("UPDATE sie_infraestructura SET id_ue_responsable = 10 WHERE id_sie_infraestructura = 5");

            // 3. Notificaciones descriptivas realistas para los 5 roles
            jdbcTemplate.execute("""
                INSERT INTO notificaciones (id_notificacion, usuario_destino, rol_destino, tipo_notificacion, titulo_alerta, mensaje_alerta, leido, fecha_emision, fecha_leido)
                VALUES
                (1, NULL, 1, 3, '[Solicitud de Incorporación] Donación U.E. Copacabana C', '[Solicitud de Incorporación] La U.E. Copacabana C remitió expediente de donación con acta PDF adjunta para 10 computadoras de escritorio', false, CURRENT_TIMESTAMP - INTERVAL '1 hour', NULL),
                (2, NULL, 1, 1, '[Dictamen Técnico de Baja] Pizarras Acrílicas', '[Baja Aprobada UBM] Solicitud de baja pendiente de resolución definitiva para 2 pizarras acrílicas deterioradas con dictamen técnico favorable', false, CURRENT_TIMESTAMP - INTERVAL '3 hours', NULL),
                (3, NULL, 3, 4, '[Supervisión Territorial DME] Padrón Escolar Copacabana', '[Supervisión Territorial DME] Reporte consolidado de co-habitación y aforo emitido para el Módulo Escolar Copacabana', false, CURRENT_TIMESTAMP - INTERVAL '5 hours', NULL),
                (4, 4, 4, 2, '[Movimiento en Aula Compartida] Traslado de Mobiliario', '[Movimiento en Aula Compartida] Se trasladaron 5 pupitres del Aula 101 al Laboratorio de Computación en el predio escolar', false, CURRENT_TIMESTAMP - INTERVAL '2 hours', NULL),
                (5, 4, 4, 1, '[Resolución de Baja Aprobada] Expediente Concluido UBM', '[Baja Aprobada UBM] Se aprobó la resolución de baja patrimonial para 2 pizarras acrílicas deterioradas con disposición final autorizada', true, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
                (6, 5, 5, 3, '[Incorporación Registrada] Trámite en Proceso', '[Solicitud de Incorporación] Expediente de incorporación por donación registrado con código UBM-INC-2026-001', false, CURRENT_TIMESTAMP - INTERVAL '4 hours', NULL),
                (7, 6, 6, 2, '[Inspección de Mantenimiento] Verificación de Aulas', '[Inspección de Mantenimiento] Programación de verificación de inventario físico y estado de cerraduras en Aula 101', false, CURRENT_TIMESTAMP - INTERVAL '6 hours', NULL)
                ON CONFLICT (id_notificacion) DO UPDATE SET
                    usuario_destino = EXCLUDED.usuario_destino,
                    rol_destino = EXCLUDED.rol_destino,
                    tipo_notificacion = EXCLUDED.tipo_notificacion,
                    titulo_alerta = EXCLUDED.titulo_alerta,
                    mensaje_alerta = EXCLUDED.mensaje_alerta,
                    leido = EXCLUDED.leido;
            """);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('notificaciones', 'id_notificacion'), COALESCE((SELECT MAX(id_notificacion) FROM notificaciones), 7), true)");

            log.info("Edificios, Unidades Educativas y Notificaciones realistas sincronizadas exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al sincronizar edificios, unidades y notificaciones: {}", e.getMessage());
        }
    }

    private void sincronizarEsquemaYAmbientes() {
        try {
            // Asegurar columna id_ue y su foreign key a unidades_educativas
            jdbcTemplate.execute("ALTER TABLE ambientes ADD COLUMN IF NOT EXISTS id_ue integer NULL");
            jdbcTemplate.execute("ALTER TABLE ambientes DROP CONSTRAINT IF EXISTS fk_ambientes_unidades_educativas");
            jdbcTemplate.execute("""
                DO $$
                BEGIN
                    IF NOT EXISTS (
                        SELECT 1 FROM pg_constraint WHERE conname = 'fk_ambientes_unidades_educativas'
                    ) THEN
                        ALTER TABLE ambientes ADD CONSTRAINT fk_ambientes_unidades_educativas
                            FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);
                    END IF;
                END $$;
            """);

            // 1. Dirección y Secretaría - Turno Mañana Secundaria: tipoUso = 1, categoriaEspacio = 2, idUe = 1
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (1, 1, 1, 'Dirección y Secretaría - Turno Mañana Secundaria', 1, 2, 203, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 1,
                    id_ue = 1,
                    nombre_ambiente = 'Dirección y Secretaría - Turno Mañana Secundaria',
                    tipo_uso = 1,
                    categoria_espacio = 2,
                    nivel_escolar = 203,
                    capacidad_alumnos = 10,
                    marca_baja = false;
            """);

            // 2. Aula 101 - Secundaria Productiva: tipoUso = 2, categoriaEspacio = 1, idUe = NULL
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (2, 1, NULL, 'Aula 101 - Secundaria Productiva', 2, 1, 203, 35, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 1,
                    id_ue = NULL,
                    nombre_ambiente = 'Aula 101 - Secundaria Productiva',
                    tipo_uso = 2,
                    categoria_espacio = 1,
                    nivel_escolar = 203,
                    capacidad_alumnos = 35,
                    marca_baja = false;
            """);

            // 3. Aula 102 - Inicial y Primaria Vocacional: tipoUso = 2, categoriaEspacio = 1, idUe = NULL
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (3, 1, NULL, 'Aula 102 - Inicial y Primaria Vocacional', 2, 1, 202, 30, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 1,
                    id_ue = NULL,
                    nombre_ambiente = 'Aula 102 - Inicial y Primaria Vocacional',
                    tipo_uso = 2,
                    categoria_espacio = 1,
                    nivel_escolar = 202,
                    capacidad_alumnos = 30,
                    marca_baja = false;
            """);

            // 4. Laboratorio de Computación: tipoUso = 2, categoriaEspacio = 1, idUe = NULL
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (4, 1, NULL, 'Laboratorio de Computación', 2, 1, 203, 25, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 1,
                    id_ue = NULL,
                    nombre_ambiente = 'Laboratorio de Computación',
                    tipo_uso = 2,
                    categoria_espacio = 1,
                    nivel_escolar = 203,
                    capacidad_alumnos = 25,
                    marca_baja = false;
            """);

            // 5. Depósito Exclusivo Secundaria: tipoUso = 1, categoriaEspacio = 2, idUe = 1
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (5, 1, 1, 'Depósito Exclusivo Secundaria', 1, 2, 203, 15, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 1,
                    id_ue = 1,
                    nombre_ambiente = 'Depósito Exclusivo Secundaria',
                    tipo_uso = 1,
                    categoria_espacio = 2,
                    nivel_escolar = 203,
                    capacidad_alumnos = 15,
                    marca_baja = false;
            """);

            // 6. Dirección y Secretaría - Turno Tarde Primaria: tipoUso = 1, categoriaEspacio = 2, idUe = 2
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (6, 1, 2, 'Dirección y Secretaría - Turno Tarde Primaria', 1, 2, 202, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 1,
                    id_ue = 2,
                    nombre_ambiente = 'Dirección y Secretaría - Turno Tarde Primaria',
                    tipo_uso = 1,
                    categoria_espacio = 2,
                    nivel_escolar = 202,
                    capacidad_alumnos = 10,
                    marca_baja = false
            """);

            // 7. Edificio 2 (Simón Bolívar) - Aula 201 - Secundaria y Primaria (Compartida)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (7, 2, NULL, 'Aula 201 - Multiuso Simón Bolívar', 2, 1, 203, 35, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 2,
                    id_ue = NULL,
                    nombre_ambiente = 'Aula 201 - Multiuso Simón Bolívar',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 8. Edificio 2 (Simón Bolívar) - Laboratorio de Física y Química (Compartido)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (8, 2, NULL, 'Laboratorio de Física y Química Simón Bolívar', 2, 1, 203, 30, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 2,
                    id_ue = NULL,
                    nombre_ambiente = 'Laboratorio de Física y Química Simón Bolívar',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 9. Edificio 2 (Simón Bolívar) - Dirección Mañana (Exclusivo UE 4)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (9, 2, 4, 'Dirección y Secretaría - Simón Bolívar Mañana', 1, 2, 203, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 2,
                    id_ue = 4,
                    nombre_ambiente = 'Dirección y Secretaría - Simón Bolívar Mañana',
                    tipo_uso = 1,
                    marca_baja = false
            """);

            // 10. Edificio 2 (Simón Bolívar) - Dirección Tarde (Exclusivo UE 5)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (10, 2, 5, 'Dirección y Kárdex - Simón Bolívar Tarde', 1, 2, 202, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 2,
                    id_ue = 5,
                    nombre_ambiente = 'Dirección y Kárdex - Simón Bolívar Tarde',
                    tipo_uso = 1,
                    marca_baja = false
            """);

            // 11. Edificio 3 (República del Perú) - Aula 301 (Compartida)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (11, 3, NULL, 'Aula 301 - República del Perú', 2, 1, 202, 30, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 3,
                    id_ue = NULL,
                    nombre_ambiente = 'Aula 301 - República del Perú',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 12. Edificio 3 (República del Perú) - Sala de Cómputo (Compartida)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (12, 3, NULL, 'Sala de Cómputo e Informática Perú', 2, 1, 203, 25, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 3,
                    id_ue = NULL,
                    nombre_ambiente = 'Sala de Cómputo e Informática Perú',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 13. Edificio 3 (República del Perú) - Dirección General (Exclusivo UE 6)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (13, 3, 6, 'Dirección General República del Perú', 1, 2, 202, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 3,
                    id_ue = 6,
                    nombre_ambiente = 'Dirección General República del Perú',
                    tipo_uso = 1,
                    marca_baja = false
            """);

            // 14. Edificio 4 (Holanda Max Paredes) - Aula 401 Multiuso (Compartida)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (14, 4, NULL, 'Aula 401 - Multiuso Holanda', 2, 1, 203, 35, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 4,
                    id_ue = NULL,
                    nombre_ambiente = 'Aula 401 - Multiuso Holanda',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 15. Edificio 4 (Holanda Max Paredes) - Laboratorio de Computación Holanda (Compartido)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (15, 4, NULL, 'Laboratorio de Computación Holanda', 2, 1, 203, 30, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 4,
                    id_ue = NULL,
                    nombre_ambiente = 'Laboratorio de Computación Holanda',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 16. Edificio 4 (Holanda Max Paredes) - Dirección Mañana (Exclusivo UE 8)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (16, 4, 8, 'Dirección y Kárdex - Holanda Mañana', 1, 2, 203, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 4,
                    id_ue = 8,
                    nombre_ambiente = 'Dirección y Kárdex - Holanda Mañana',
                    tipo_uso = 1,
                    marca_baja = false
            """);

            // 17. Edificio 4 (Holanda Max Paredes) - Dirección Tarde (Exclusivo UE 9)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (17, 4, 9, 'Dirección y Secretaría - Holanda Tarde', 1, 2, 202, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 4,
                    id_ue = 9,
                    nombre_ambiente = 'Dirección y Secretaría - Holanda Tarde',
                    tipo_uso = 1,
                    marca_baja = false
            """);

            // 18. Edificio 5 (Los Pinos Sur) - Aula 501 (Compartida)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (18, 5, NULL, 'Aula 501 - Primaria y Secundaria Los Pinos', 2, 1, 203, 40, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 5,
                    id_ue = NULL,
                    nombre_ambiente = 'Aula 501 - Primaria y Secundaria Los Pinos',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 19. Edificio 5 (Los Pinos Sur) - Taller de Robótica y Ciencias (Compartido)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (19, 5, NULL, 'Taller de Robótica y Ciencias Los Pinos', 2, 1, 203, 25, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 5,
                    id_ue = NULL,
                    nombre_ambiente = 'Taller de Robótica y Ciencias Los Pinos',
                    tipo_uso = 2,
                    marca_baja = false
            """);

            // 20. Edificio 5 (Los Pinos Sur) - Dirección General (Exclusivo UE 10)
            jdbcTemplate.execute("""
                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                VALUES (20, 5, 10, 'Dirección General y Administración Los Pinos', 1, 2, 203, 12, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_ambiente) DO UPDATE SET
                    id_sie_infraestructura = 5,
                    id_ue = 10,
                    nombre_ambiente = 'Dirección General y Administración Los Pinos',
                    tipo_uso = 1,
                    marca_baja = false
            """);

            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('ambientes', 'id_ambiente'), COALESCE((SELECT MAX(id_ambiente) FROM ambientes), 20), true)");

            log.info("Relación id_ue en ambientes y los 20 ambientes de los 5 edificios escolares sincronizados exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al sincronizar ambientes en DatabaseSeeder: {}", e.getMessage());
        }
    }

    private void estandarizarRolesConceptos() {
        try {
            // Eliminar concepto Rol 2 Técnico Inspector UBM del Grupo 1
            jdbcTemplate.execute("DELETE FROM conceptos WHERE grupo_id = 1 AND codigo = 2");
            // Desactivar usuario legado 2000002 si existe
            jdbcTemplate.execute("UPDATE usuarios SET marca_baja = true WHERE carnet_identidad = '2000002'");

            // Sincronizar descripciones oficiales de los 5 roles en Grupo 1
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'Administrador UBM' WHERE grupo_id = 1 AND codigo = 1");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'Dirección Municipal de Educación' WHERE grupo_id = 1 AND codigo = 3");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'Director de Unidad Educativa' WHERE grupo_id = 1 AND codigo = 4");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'Secretaría de Unidad Educativa' WHERE grupo_id = 1 AND codigo = 5");
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (6, 1, 6, 'Conserje de Unidad Educativa', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET codigo = 6, descripcion = 'Conserje de Unidad Educativa', marca_baja = false");

            // Sincronizar descripciones oficiales del Grupo 11 (Estados de Trámite)
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'PENDIENTE / EN_REVISION_DIRECTOR' WHERE grupo_id = 11 AND codigo = 1");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'PENDIENTE_FIRMA_ENTRANTE' WHERE grupo_id = 11 AND codigo = 2");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'PENDIENTE_APROBACION_UBM' WHERE grupo_id = 11 AND codigo = 3");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'APROBADO_UBM' WHERE grupo_id = 11 AND codigo = 4");
            jdbcTemplate.execute("UPDATE conceptos SET descripcion = 'OBSERVADO / RECHAZADO' WHERE grupo_id = 11 AND codigo = 5");

            // Sincronizar Grupo 15 (Tipos de Alcance de Acta y Relevo)
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (75, 15, 1, 'Solo Exclusivos', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET grupo_id = 15, codigo = 1, descripcion = 'Solo Exclusivos', marca_baja = false");
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (76, 15, 2, 'Solo Compartidos', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET grupo_id = 15, codigo = 2, descripcion = 'Solo Compartidos', marca_baja = false");
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (77, 15, 3, 'Completa', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET grupo_id = 15, codigo = 3, descripcion = 'Completa', marca_baja = false");

            // Sincronizar Tipo de Movimiento 9 en Grupo 10 (Transferencia por Cambio de Responsable de Edificio)
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (78, 10, 9, 'Transferencia por Cambio de Responsable de Edificio', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET grupo_id = 10, codigo = 9, descripcion = 'Transferencia por Cambio de Responsable de Edificio', marca_baja = false");

            // Sincronizar Grupo 16 (Tipos de Origen de Dotación: 1 = Solicitud del Director, 2 = De Oficio DME)
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (79, 16, 1, 'Solicitud del Director', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET grupo_id = 16, codigo = 1, descripcion = 'Solicitud del Director', marca_baja = false");
            jdbcTemplate.execute("INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES (80, 16, 2, 'De Oficio (DME)', false, CURRENT_TIMESTAMP, 1) ON CONFLICT (concepto_id) DO UPDATE SET grupo_id = 16, codigo = 2, descripcion = 'De Oficio (DME)', marca_baja = false");

            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('conceptos', 'concepto_id'), COALESCE((SELECT MAX(concepto_id) FROM conceptos), 80), true)");

            log.info("Roles oficiales (1, 3, 4, 5, 6), Grupo 11, Grupo 15, Grupo 16 y Grupo 10 código 9 estandarizados exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al estandarizar roles y estados en conceptos: {}", e.getMessage());
        }
    }

    private void estandarizarCodigosYMovimientos() {
        try {
            // 1. Columnas adicionales para Solicitudes de Incorporación y Activos Fijos
            jdbcTemplate.execute("ALTER TABLE solicitudes_incorporacion ADD COLUMN IF NOT EXISTS estado_fisico integer DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE solicitudes_incorporacion ADD COLUMN IF NOT EXISTS costo_estimado numeric(12,2) DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE solicitudes_incorporacion ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE activos_fijos ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE detalle_activos_incorporacion ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS registro_historico_custodio ADD COLUMN IF NOT EXISTS estado_lote integer DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS evidencia_foto text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS dictamen_ubm text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_pdf bytea NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_nombre_archivo varchar(255) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_tamano_bytes bigint NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_hash_sha256 varchar(64) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_fecha_subida timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS expediente_usuario_subida integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS fecha_observacion_ubm timestamp NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS id_ue integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS gestion integer DEFAULT 2026");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS estado_declaracion integer DEFAULT 1");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS observacion text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS dictamen_ubm text NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS total_operativos integer DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS total_no_operativos integer DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas ADD COLUMN IF NOT EXISTS total_bajas integer DEFAULT 0");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS tabla_afectada varchar(100) NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS id_registro_afectado integer NULL");
            jdbcTemplate.execute("ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS detalle_cambio text NULL");

            // 1.5 Asegurar que ningún ítem del catálogo tenga marca_baja en NULL
            jdbcTemplate.execute("UPDATE catalogo_bienes SET marca_baja = false WHERE marca_baja IS NULL");

            // 2. Estandarización de Categoría en catalogo_bienes (1..4)
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 1 WHERE categoria = 501");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 2 WHERE categoria = 502");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 3 WHERE categoria = 503");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 4 WHERE categoria = 504");

            // 3. Estandarización de Estado Físico en activos_fijos (1..4)
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 1 WHERE estado_fisico = 701 OR estado_fisico IS NULL");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 2 WHERE estado_fisico = 702");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 3 WHERE estado_fisico = 703");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 4 WHERE estado_fisico = 704");

            // 4. Estandarización de Estado Legal en activos_fijos (1..3)
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_legal = 1 WHERE estado_legal = 801 OR estado_legal IS NULL");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_legal = 2 WHERE estado_legal = 802");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_legal = 3 WHERE estado_legal = 803");

            // 5. Estandarización de Origen de Adquisición en activos_fijos (1..3)
            jdbcTemplate.execute("UPDATE activos_fijos SET origen_adquisicion = 1 WHERE origen_adquisicion = 601 OR origen_adquisicion IS NULL");
            jdbcTemplate.execute("UPDATE activos_fijos SET origen_adquisicion = 2 WHERE origen_adquisicion = 602");
            jdbcTemplate.execute("UPDATE activos_fijos SET origen_adquisicion = 3 WHERE origen_adquisicion IN (603, 604)");

            // 6. Estandarización de conceptos grupo 6 de forma segura (sin violar uq_conceptos_grupo_codigo)
            try {
                jdbcTemplate.execute("UPDATE conceptos SET codigo = 1 WHERE grupo_id = 6 AND codigo = 501 AND NOT EXISTS (SELECT 1 FROM conceptos c2 WHERE c2.grupo_id = 6 AND c2.codigo = 1)");
                jdbcTemplate.execute("UPDATE conceptos SET codigo = 2 WHERE grupo_id = 6 AND codigo = 502 AND NOT EXISTS (SELECT 1 FROM conceptos c2 WHERE c2.grupo_id = 6 AND c2.codigo = 2)");
                jdbcTemplate.execute("UPDATE conceptos SET codigo = 3 WHERE grupo_id = 6 AND codigo = 503 AND NOT EXISTS (SELECT 1 FROM conceptos c2 WHERE c2.grupo_id = 6 AND c2.codigo = 3)");
                jdbcTemplate.execute("UPDATE conceptos SET codigo = 4 WHERE grupo_id = 6 AND codigo = 504 AND NOT EXISTS (SELECT 1 FROM conceptos c2 WHERE c2.grupo_id = 6 AND c2.codigo = 4)");
            } catch (Exception ex) {
                log.debug("Aviso al homologar códigos de conceptos grupo 6: {}", ex.getMessage());
            }

            // 7. Enriquecimiento de historial_movimientos para activos semilla (Timeline del Ojito, Relevos, Daños y Bajas)
            try {
                jdbcTemplate.execute("""
                    INSERT INTO historial_movimientos (id_movimiento, id_activo, tipo_movimiento, estado_movimiento, usuario_emisor, usuario_receptor, usuario_autorizador, id_ambiente_origen, id_ambiente_destino, fecha_hora_movimiento, fecha_autorizacion, codigo_verificacion_uuid, observaciones, esta_sellado, evidencia_foto, dictamen_ubm, nro_resolucion_respaldo)
                    VALUES
                    (11, 1, 1, 4, 1, 4, 1, NULL, 2, CURRENT_TIMESTAMP - INTERVAL '60 days', CURRENT_TIMESTAMP - INTERVAL '60 days', 'a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d', 'Alta inicial de activo en estado BUENO. Dotación institucional GAMLP', false, NULL, NULL, NULL),
                    (12, 1, 2, 4, 4, 4, 4, 2, 4, CURRENT_TIMESTAMP - INTERVAL '30 days', CURRENT_TIMESTAMP - INTERVAL '30 days', 'b2c3d4e5-f6a7-8b9c-0d1e-2f3a4b5c6d7e', 'Traslado interno autorizado hacia el Laboratorio de Computación para prácticas multigrado', false, NULL, NULL, NULL),
                    (13, 1, 8, 4, 4, NULL, 1, 4, 4, CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '15 days', 'c3d4e5f6-a7b8-9c0d-1e2f-3a4b5c6d7e8f', 'Inspección técnica física in situ: Estado físico constatado BUENO, plenamente operativo', false, NULL, NULL, NULL),
                    (14, 1, 7, 4, 5, NULL, 4, 4, 4, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 'd4e5f6a7-b8c9-0d1e-2f3a-4b5c6d7e8f9a', 'Mantenimiento preventivo escolar y ajuste de estructura metálica. Permanece en servicio', false, NULL, NULL, NULL),
                    (15, 2, 1, 4, 1, 4, 1, NULL, 2, CURRENT_TIMESTAMP - INTERVAL '45 days', CURRENT_TIMESTAMP - INTERVAL '45 days', 'e5f6a7b8-c9d0-1e2f-3a4b-5c6d7e8f9a0b', 'Alta inicial de activo en estado BUENO. Dotación inicial del predio', false, NULL, NULL, NULL),
                    (16, 2, 7, 4, 4, NULL, 4, 2, 2, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 'f6a7b8c9-d0e1-2f3a-4b5c-6d7e8f9a0b1c', 'Constatación de desgaste leve de uso pedagógico. Estado clasificado en REGULAR', false, NULL, NULL, NULL),
                    -- Traslados de aula:
                    (17, 3, 2, 1, 5, NULL, NULL, 2, 4, CURRENT_TIMESTAMP - INTERVAL '4 hours', NULL, '11111111-2222-3333-4444-555555555555', 'Solicitud de traslado de mobiliario pedagógico para refuerzo en laboratorio de computación', false, NULL, NULL, NULL),
                    (18, 4, 2, 4, 4, NULL, 4, 2, 4, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', '22222222-3333-4444-5555-666666666666', 'Reubicación definitiva autorizada por Dirección hacia Laboratorio', false, NULL, NULL, NULL),
                    (19, 5, 2, 4, 4, NULL, 4, 4, 2, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days', '33333333-4444-5555-6666-777777777777', 'Retorno de proyector a Dirección para resguardo de corte de semana', false, NULL, NULL, NULL),
                    -- Trámites de relevo de custodia directiva (tipo 3):
                    -- Relevo 1: Etapa 2 (esperando firma / PDF del director entrante CI 4000007 / ID 7):
                    (20, 1, 3, 2, 4, 7, NULL, 2, 2, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL, 'relevo11-2222-3333-4444-555555555555', 'Corte de gestión directiva y entrega formal de inventario pedagógico. Pendiente firma y sello de Director Entrante.', false, NULL, NULL, NULL),
                    (21, 2, 3, 2, 4, 7, NULL, 2, 2, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL, 'relevo11-2222-3333-4444-555555555555', 'Corte de gestión directiva y entrega formal de inventario pedagógico. Pendiente firma y sello de Director Entrante.', false, NULL, NULL, NULL),
                    -- Relevo 2: Etapa 3 (con PDF firmado simulado listo para evaluación UBM):
                    (22, 4, 3, 3, 4, 7, NULL, 4, 4, CURRENT_TIMESTAMP - INTERVAL '12 hours', NULL, 'relevo22-3333-4444-5555-666666666666', 'Acta formal suscrita y firmada por ambas autoridades escolares. Remitida a la UBM para homologación definitiva.', true, NULL, NULL, NULL),
                    -- Trámites de Daños y Bajas Patrimoniales (tipo 6):
                    -- 31: Paso 1 - Reportado por Conserje (ID 6), Estado 1 (EN_REVISION_DIRECTOR)
                    (31, 6, 6, 1, 6, NULL, NULL, 4, 4, CURRENT_TIMESTAMP - INTERVAL '3 hours', NULL, 'danos-0001-aaaa-bbbb-cccccccccccc', 'Reporte de daño severo: la computadora sufrió una sobretensión eléctrica durante la lluvia. Humo en la fuente y no enciende.', false, 'data:image/svg+xml;utf8,<svg xmlns=''http://www.w3.org/2000/svg'' width=''400'' height=''300'' viewBox=''0 0 400 300''><rect width=''400'' height=''300'' fill=''%231e293b''/><rect x=''80'' y=''60'' width=''240'' height=''150'' rx=''8'' fill=''%23334155'' stroke=''%23ef4444'' stroke-width=''4''/><path d=''M100 80 L180 180 M180 180 L220 120 M220 120 L300 190'' stroke=''%23ef4444'' stroke-width=''3'' stroke-dasharray=''4''/><rect x=''170'' y=''210'' width=''60'' height=''30'' fill=''%23475569''/><rect x=''130'' y=''240'' width=''140'' height=''10'' rx=''4'' fill=''%2364748b''/><text x=''200'' y=''280'' fill=''%23f87171'' font-size=''14'' font-family=''sans-serif'' text-anchor=''middle''>Falla critica en fuente y placa madre</text></svg>', NULL, NULL),
                    -- 32: Paso 2 - Visto Bueno Director (ID 4) remitido a UBM, Estado 3 (PENDIENTE_APROBACION_UBM)
                    (32, 7, 6, 3, 5, NULL, 4, 4, 4, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '18 hours', 'danos-0002-aaaa-bbbb-cccccccccccc', 'Proyector con caída accidental: lente quebrado y lámpara de alta presión estallada. Costo de repuesto supera el 80% del valor residual.', false, 'data:image/svg+xml;utf8,<svg xmlns=''http://www.w3.org/2000/svg'' width=''400'' height=''300'' viewBox=''0 0 400 300''><rect width=''400'' height=''300'' fill=''%231e293b''/><rect x=''70'' y=''90'' width=''260'' height=''100'' rx=''12'' fill=''%23334155'' stroke=''%23f59e0b'' stroke-width=''4''/><circle cx=''140'' cy=''140'' r=''30'' fill=''%230f172a'' stroke=''%23f59e0b'' stroke-width=''3''/><path d=''M130 130 L150 150 M150 130 L130 150'' stroke=''%23ef4444'' stroke-width=''3''/><text x=''200'' y=''250'' fill=''%23fbbf24'' font-size=''14'' font-family=''sans-serif'' text-anchor=''middle''>Lampara quemada y optica quebrada</text></svg>', 'V°B° DIRECTIVO: Se solicita formalmente a la UBM la baja definitiva por daño irreparable e inviabilidad de reparación técnica.', NULL),
                    -- 33: Paso 3 - Baja Aprobada por UBM (ID 1), Estado 4 (BAJA_APROBADA_UBM) con Resolución
                    (33, 9, 6, 4, 4, NULL, 1, 5, 5, CURRENT_TIMESTAMP - INTERVAL '7 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 'danos-0003-aaaa-bbbb-cccccccccccc', 'Pupitre escolar con fractura en largueros y tablero destruido. Sin viabilidad técnica para reciclaje.', false, 'data:image/svg+xml;utf8,<svg xmlns=''http://www.w3.org/2000/svg'' width=''400'' height=''300'' viewBox=''0 0 400 300''><rect width=''400'' height=''300'' fill=''%231e293b''/><rect x=''80'' y=''90'' width=''240'' height=''30'' rx=''4'' fill=''%2378350f''/><line x1=''100'' y1=''120'' x2=''90'' y2=''240'' stroke=''%2394a3b8'' stroke-width=''8''/><line x1=''300'' y1=''120'' x2=''330'' y2=''240'' stroke=''%23ef4444'' stroke-width=''8''/><path d=''M190 90 L210 120'' stroke=''%23ef4444'' stroke-width=''4''/><text x=''200'' y=''270'' fill=''%23ef4444'' font-size=''14'' font-family=''sans-serif'' text-anchor=''middle''>Pupitre colapsado / Estructura partida</text></svg>', 'RESOLUCIÓN ADMINISTRATIVA UBM N° 014/2026: Visto el informe técnico y fotografías presentadas por la Dirección de la UE República de Cuba, se aprueba la BAJA DEFINITIVA del activo 100000000000091 por destrucción total.', 'RES-UBM-BAJA-2026-001'),
                    -- 34: Paso Alternativo - Desestimado / Reparación Interna en Colegio (ID 4), Estado 5 (REPARACION_INTERNA)
                    (34, 3, 6, 5, 6, NULL, 4, 2, 2, CURRENT_TIMESTAMP - INTERVAL '4 days', CURRENT_TIMESTAMP - INTERVAL '3 days', 'danos-0004-aaaa-bbbb-cccccccccccc', 'Silla con soldadura inferior desprendida y pernos sueltos en el respaldo.', false, 'data:image/svg+xml;utf8,<svg xmlns=''http://www.w3.org/2000/svg'' width=''400'' height=''300'' viewBox=''0 0 400 300''><rect width=''400'' height=''300'' fill=''%231e293b''/><rect x=''130'' y=''80'' width=''140'' height=''60'' rx=''6'' fill=''%231e3a8a''/><rect x=''130'' y=''145'' width=''140'' height=''20'' rx=''4'' fill=''%231e3a8a''/><line x1=''145'' y1=''165'' x2=''140'' y2=''240'' stroke=''%2310b981'' stroke-width=''6''/><line x1=''255'' y1=''165'' x2=''260'' y2=''240'' stroke=''%2310b981'' stroke-width=''6''/><text x=''200'' y=''270'' fill=''%2334d399'' font-size=''14'' font-family=''sans-serif'' text-anchor=''middle''>Perno flojo y soldadura desprendida</text></svg>', 'INSTRUCCIÓN DIRECTIVA: Desestimar baja patrimonial. Se instruye la reparación y refuerzo de soldadura con el equipo de mantenimiento de la unidad educativa.', NULL),
                    -- Inspecciones Físicas In Situ Georreferenciadas (tipo 4):
                    (35, 1, 4, 4, 4, NULL, 4, 2, 2, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '1 day', 'insp-gps-0001-aaaa-bbbb-cccccccccccc', 'Inspección física in situ en Aula 101 - Primaria. Total activos verificados: 5. Verificación conforme dentro del predio Copacabana.', false, NULL, NULL, NULL),
                    (36, 4, 4, 4, 5, NULL, 4, 4, 4, CURRENT_TIMESTAMP - INTERVAL '2 days', CURRENT_TIMESTAMP - INTERVAL '2 days', 'insp-gps-0002-aaaa-bbbb-cccccccccccc', 'Inspección física in situ en Laboratorio de Computación. Total activos verificados: 6 (Con novedades: 1). Sobretensión reportada.', false, NULL, NULL, NULL),
                    (37, 8, 4, 4, 6, NULL, 4, 3, 3, CURRENT_TIMESTAMP - INTERVAL '5 days', CURRENT_TIMESTAMP - INTERVAL '5 days', 'insp-gps-0003-aaaa-bbbb-cccccccccccc', 'Inspección física in situ en Dirección. Total activos verificados: 4. Estructura y cerraduras en buen estado.', false, NULL, NULL, NULL)
                    ON CONFLICT (id_movimiento) DO UPDATE SET
                        id_activo = EXCLUDED.id_activo,
                        tipo_movimiento = EXCLUDED.tipo_movimiento,
                        estado_movimiento = EXCLUDED.estado_movimiento,
                        observaciones = EXCLUDED.observaciones,
                        fecha_hora_movimiento = EXCLUDED.fecha_hora_movimiento,
                        evidencia_foto = EXCLUDED.evidencia_foto,
                        dictamen_ubm = EXCLUDED.dictamen_ubm,
                        nro_resolucion_respaldo = EXCLUDED.nro_resolucion_respaldo;
                """);
                jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('historial_movimientos', 'id_movimiento'), COALESCE((SELECT MAX(id_movimiento) FROM historial_movimientos), 37), true)");
            } catch (Exception ex) {
                log.warn("Aviso al sembrar movimientos de prueba: {}", ex.getMessage());
            }

            log.info("Estandarización de códigos (1..4) e historial de movimientos sincronizados con éxito.");
        } catch (Exception e) {
            log.warn("Aviso en estandarización de códigos e historial de movimientos: {}", e.getMessage());
        }
    }

    private void asegurarCatalogoYActivosSemilla() {
        try {
            log.info("Asegurando catálogo completo de bienes (13 ítems oficiales GAMLP en 4 categorías) y 45 activos patrimoniales (15 dígitos Code 128)...");
            
            // Migración automática de códigos antiguos (PAT-, GAMLP-, 2026...) al formato puro de 15 dígitos numéricos (Prefijo 10 + 12 dígitos secuencia + Luhn)
            try {
                jdbcTemplate.execute("""
                    UPDATE activos_fijos
                    SET codigo_patrimonial = CASE id_activo
                        WHEN 1 THEN '100000000000017'
                        WHEN 2 THEN '100000000000025'
                        WHEN 3 THEN '100000000000033'
                        WHEN 4 THEN '100000000000041'
                        WHEN 5 THEN '100000000000059'
                        WHEN 6 THEN '100000000000067'
                        WHEN 7 THEN '100000000000075'
                        WHEN 8 THEN '100000000000083'
                        WHEN 9 THEN '100000000000091'
                        WHEN 10 THEN '100000000000108'
                        WHEN 11 THEN '100000000000116'
                        WHEN 12 THEN '100000000000124'
                        WHEN 13 THEN '100000000000132'
                        WHEN 14 THEN '100000000000140'
                        WHEN 15 THEN '100000000000158'
                        WHEN 16 THEN '100000000000166'
                        WHEN 17 THEN '100000000000174'
                        WHEN 18 THEN '100000000000182'
                        WHEN 19 THEN '100000000000190'
                        WHEN 20 THEN '100000000000207'
                        WHEN 21 THEN '100000000000215'
                        WHEN 22 THEN '100000000000223'
                        WHEN 23 THEN '100000000000231'
                        WHEN 24 THEN '100000000000249'
                        WHEN 25 THEN '100000000000257'
                        WHEN 26 THEN '100000000000265'
                        WHEN 27 THEN '100000000000273'
                        WHEN 28 THEN '100000000000281'
                        WHEN 29 THEN '100000000000299'
                        WHEN 30 THEN '100000000000306'
                        WHEN 31 THEN '100000000000314'
                        WHEN 32 THEN '100000000000322'
                        WHEN 33 THEN '100000000000330'
                        WHEN 34 THEN '100000000000348'
                        WHEN 35 THEN '100000000000356'
                        WHEN 36 THEN '100000000000364'
                        WHEN 37 THEN '100000000000372'
                        WHEN 38 THEN '100000000000380'
                        WHEN 39 THEN '100000000000398'
                        WHEN 40 THEN '100000000000405'
                        WHEN 41 THEN '100000000000413'
                        WHEN 42 THEN '100000000000421'
                        WHEN 43 THEN '100000000000439'
                        WHEN 44 THEN '100000000000447'
                        WHEN 45 THEN '100000000000455'
                        ELSE '10' || LPAD(id_activo::text, 12, '0') || '0'
                    END
                    WHERE codigo_patrimonial LIKE 'PAT-%' 
                       OR codigo_patrimonial LIKE 'GAMLP-%' 
                       OR codigo_patrimonial LIKE '2026%' 
                       OR codigo_patrimonial LIKE '0000%'
                """);
            } catch (Exception ex) {
                log.debug("Aviso en normalización de códigos antiguos: {}", ex.getMessage());
            }

            String sqlCatalogo = """
                INSERT INTO catalogo_bienes (id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                VALUES
                (1, '43110', 'Pupitre Unipersonal Metálico', 1, 203, 'Mobiliario escolar con estructura de tubo de acero y tablero melamínico', false, CURRENT_TIMESTAMP, 1),
                (2, '43111', 'Escritorio Administrativo de Dirección', 1, 203, 'Escritorio de 3 cajones con cerradura y acabado poliuretano', false, CURRENT_TIMESTAMP, 1),
                (3, '43120', 'Silla Escolar Ergonómica', 1, 202, 'Silla escolar apilable con estructura reforzada anatómica', false, CURRENT_TIMESTAMP, 1),
                (4, '43112', 'Mesa Bipersonal de Madera', 1, 202, 'Mesa pedagógica bipersonal de madera para trabajo colaborativo', false, CURRENT_TIMESTAMP, 1),
                (5, '49110', 'Pizarra Acrílica Mural', 1, 203, 'Pizarra magnética blanca para marcador al agua 2.40x1.20m', false, CURRENT_TIMESTAMP, 1),
                (6, '48110', 'Computadora de Escritorio Core i7', 2, 203, 'Equipo de cómputo Core i7 con 16GB RAM y monitor de 22 pulgadas', false, CURRENT_TIMESTAMP, 1),
                (7, '48120', 'Proyector Multimedia Epson', 2, 203, 'Proyector multimedia interactivo alta resolución HDMI', false, CURRENT_TIMESTAMP, 1),
                (8, '48130', 'Impresora Multifuncional Departamental', 2, 203, 'Impresora multifuncional de alta capacidad con escáner dúplex', false, CURRENT_TIMESTAMP, 1),
                (9, '45110', 'Microscopio Binocular Óptico', 3, 203, 'Microscopio biológico profesional 1000x para docencia experimental', false, CURRENT_TIMESTAMP, 1),
                (10, '43130', 'Estante Metálico de Archivo', 4, 203, 'Estante metálico de 5 niveles reforzado para kárdex y archivo institucional', false, CURRENT_TIMESTAMP, 1),
                (11, '48140', 'Pizarra Interactiva Táctil Smart', 2, 203, 'Pantalla interactiva táctil 65 pulgadas 4K con software pedagógico', false, CURRENT_TIMESTAMP, 1),
                (12, '45120', 'Balanza de Precisión Analítica', 3, 203, 'Balanza digital de precisión 0.01g para laboratorio de química', false, CURRENT_TIMESTAMP, 1),
                (13, '43150', 'Torno y Cortadora de Banco', 4, 203, 'Maquinaria de carpintería y enseres para formación técnica tecnológica', false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_catalogo) DO UPDATE SET
                    codigo_clasificador = EXCLUDED.codigo_clasificador,
                    nombre_bien = EXCLUDED.nombre_bien,
                    categoria = EXCLUDED.categoria,
                    nivel_recomendado = EXCLUDED.nivel_recomendado,
                    descripcion = EXCLUDED.descripcion,
                    marca_baja = false;
            """;
            jdbcTemplate.execute(sqlCatalogo);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('catalogo_bienes', 'id_catalogo'), COALESCE((SELECT MAX(id_catalogo) FROM catalogo_bienes), 13), true)");

            String sqlActivos = """
                INSERT INTO activos_fijos (id_activo, codigo_patrimonial, origen_adquisicion, estado_fisico, es_operativo, usuario_custodio, estado_legal, id_ambiente, id_catalogo, marca_baja, fecha_creacion, usuario_creacion)
                VALUES
                -- EDIFICIO 1: Copacabana (San Antonio - Ambientes 1 a 6)
                (1, '100000000000017', 1, 1, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
                (2, '100000000000025', 1, 1, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
                (3, '100000000000033', 1, 2, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
                (4, '100000000000041', 1, 1, true, 4, 1, 2, 2, false, CURRENT_TIMESTAMP, 1),
                (5, '100000000000059', 1, 1, true, 4, 1, 2, 5, false, CURRENT_TIMESTAMP, 1),
                (6, '100000000000067', 2, 1, true, 4, 1, 4, 6, false, CURRENT_TIMESTAMP, 1),
                (7, '100000000000075', 1, 4, false, 4, 3, 4, 7, true, CURRENT_TIMESTAMP, 1),
                (8, '100000000000083', 3, 1, true, 4, 1, 3, 3, false, CURRENT_TIMESTAMP, 1),
                (9, '100000000000091', 1, 1, true, 4, 1, 1, 2, false, CURRENT_TIMESTAMP, 1),
                (10, '100000000000108', 1, 3, false, 4, 1, 5, 10, false, CURRENT_TIMESTAMP, 1),
                (11, '100000000000116', 1, 1, true, 4, 1, 6, 2, false, CURRENT_TIMESTAMP, 1),

                -- EDIFICIO 2: Simón Bolívar (Centro - Ambientes 7 a 10)
                (12, '100000000000124', 1, 1, true, 4, 1, 7, 1, false, CURRENT_TIMESTAMP, 1),
                (13, '100000000000132', 1, 2, true, 4, 1, 7, 5, false, CURRENT_TIMESTAMP, 1),
                (14, '100000000000140', 1, 1, true, 4, 1, 8, 9, false, CURRENT_TIMESTAMP, 1),
                (15, '100000000000158', 1, 3, false, 4, 1, 8, 9, false, CURRENT_TIMESTAMP, 1),
                (16, '100000000000166', 1, 1, true, 4, 1, 9, 2, false, CURRENT_TIMESTAMP, 1),
                (17, '100000000000174', 2, 1, true, 4, 1, 9, 6, false, CURRENT_TIMESTAMP, 1),
                (18, '100000000000182', 1, 1, true, 4, 1, 10, 2, false, CURRENT_TIMESTAMP, 1),
                (19, '100000000000190', 1, 4, false, 4, 3, 10, 10, true, CURRENT_TIMESTAMP, 1),

                -- EDIFICIO 3: República del Perú (Cotahuma - Ambientes 11 a 13)
                (20, '100000000000207', 1, 1, true, 4, 1, 11, 4, false, CURRENT_TIMESTAMP, 1),
                (21, '100000000000215', 1, 2, true, 4, 1, 11, 3, false, CURRENT_TIMESTAMP, 1),
                (22, '100000000000223', 1, 1, true, 4, 1, 12, 6, false, CURRENT_TIMESTAMP, 1),
                (23, '100000000000231', 2, 1, true, 4, 1, 12, 8, false, CURRENT_TIMESTAMP, 1),
                (24, '100000000000249', 1, 1, true, 4, 1, 13, 2, false, CURRENT_TIMESTAMP, 1),
                (25, '100000000000257', 1, 3, false, 4, 1, 13, 10, false, CURRENT_TIMESTAMP, 1),
                (26, '100000000000265', 1, 1, true, 4, 1, 11, 1, false, CURRENT_TIMESTAMP, 1),
                (27, '100000000000273', 1, 4, false, 4, 3, 12, 6, true, CURRENT_TIMESTAMP, 1),

                -- EDIFICIO 4: Holanda (Max Paredes - Ambientes 14 a 17)
                (28, '100000000000281', 1, 1, true, 4, 1, 14, 1, false, CURRENT_TIMESTAMP, 1),
                (29, '100000000000299', 1, 1, true, 4, 1, 14, 5, false, CURRENT_TIMESTAMP, 1),
                (30, '100000000000306', 1, 2, true, 4, 1, 14, 3, false, CURRENT_TIMESTAMP, 1),
                (31, '100000000000314', 2, 1, true, 4, 1, 15, 6, false, CURRENT_TIMESTAMP, 1),
                (32, '100000000000322', 2, 1, true, 4, 1, 15, 7, false, CURRENT_TIMESTAMP, 1),
                (33, '100000000000330', 1, 4, false, 4, 3, 15, 8, true, CURRENT_TIMESTAMP, 1),
                (34, '100000000000348', 1, 1, true, 4, 1, 16, 2, false, CURRENT_TIMESTAMP, 1),
                (35, '100000000000356', 1, 1, true, 4, 1, 16, 10, false, CURRENT_TIMESTAMP, 1),
                (36, '100000000000364', 1, 2, true, 4, 1, 17, 2, false, CURRENT_TIMESTAMP, 1),

                -- EDIFICIO 5: Los Pinos (Sur - Ambientes 18 a 20)
                (37, '100000000000372', 1, 1, true, 4, 1, 18, 1, false, CURRENT_TIMESTAMP, 1),
                (38, '100000000000380', 1, 1, true, 4, 1, 18, 1, false, CURRENT_TIMESTAMP, 1),
                (39, '100000000000398', 1, 1, true, 4, 1, 18, 5, false, CURRENT_TIMESTAMP, 1),
                (40, '100000000000405', 1, 2, true, 4, 1, 18, 4, false, CURRENT_TIMESTAMP, 1),
                (41, '100000000000414', 2, 1, true, 4, 1, 19, 6, false, CURRENT_TIMESTAMP, 1),
                (42, '100000000000421', 2, 1, true, 4, 1, 19, 7, false, CURRENT_TIMESTAMP, 1),
                (43, '100000000000439', 1, 4, false, 4, 3, 19, 9, true, CURRENT_TIMESTAMP, 1),
                (44, '100000000000447', 1, 1, true, 4, 1, 20, 2, false, CURRENT_TIMESTAMP, 1),
                (45, '100000000000455', 1, 1, true, 4, 1, 20, 10, false, CURRENT_TIMESTAMP, 1)
                ON CONFLICT (id_activo) DO UPDATE SET
                    codigo_patrimonial = EXCLUDED.codigo_patrimonial,
                    origen_adquisicion = EXCLUDED.origen_adquisicion,
                    estado_fisico = EXCLUDED.estado_fisico,
                    es_operativo = EXCLUDED.es_operativo,
                    usuario_custodio = EXCLUDED.usuario_custodio,
                    estado_legal = EXCLUDED.estado_legal,
                    id_ambiente = EXCLUDED.id_ambiente,
                    id_catalogo = EXCLUDED.id_catalogo,
                    marca_baja = EXCLUDED.marca_baja;
            """;
            jdbcTemplate.execute(sqlActivos);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('activos_fijos', 'id_activo'), COALESCE((SELECT MAX(id_activo) FROM activos_fijos), 45), true)");
            log.info("Catálogo (13 ítems en 4 categorías) y activos patrimoniales (45 ítems con código 15 dígitos Code 128) asegurados con éxito en los 5 edificios escolares.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar catálogo y activos: {}", e.getMessage());
        }
    }

    private void asegurarLoteHistoricoSemilla() {
        try {
            log.info("Asegurando Lote #1 de migración histórica con 5 ítems reales...");
            String sqlLote = """
                INSERT INTO registro_historico_custodio (id_historico_custodio, usuario_registro, macrodistrito, codigo_sie, centro_educativo, turno, nombre_director, ci_director, fecha_documento_original, fecha_carga_sistema, estado_lote)
                VALUES
                (1, 1, 'San Antonio', '80730091', 'Unidad Educativa Copacabana "C"', 'Mañana', 'Lic. René Gutiérrez Ramos', '2345678 LP', '2018-02-15 08:30:00', CURRENT_TIMESTAMP - INTERVAL '30 days', 3)
                ON CONFLICT (id_historico_custodio) DO UPDATE SET
                    centro_educativo = EXCLUDED.centro_educativo,
                    nombre_director = EXCLUDED.nombre_director,
                    ci_director = EXCLUDED.ci_director,
                    estado_lote = 3;
            """;
            jdbcTemplate.execute(sqlLote);

            String sqlItems = """
                INSERT INTO registro_historico_activo (id_historico_activo, descripcion_original, estado_original, dotacion_original, ubicacion_original, observaciones_excel, id_historico_custodio)
                VALUES
                (1, 'Pupitre escolar unipersonal fierro y madera aglomerada', 'REGULAR', 'GAMLP 2015', 'Aula 1 Bloque Central', 'Etiqueta original con código de barras Berthin legible', 1),
                (2, 'Escritorio pedagógico de madera 3 gavetas con chapa', 'BUENO', 'GAMLP 2017', 'Dirección Administrativa', 'Mobiliario en buen estado de conservación', 1),
                (3, 'Pizarra acrílica blanca mural 2.40x1.20m', 'BUENO', 'Dotación GAMLP 2019', 'Aula 102 - Primaria', 'Superficie magnética de aluminio reforzado', 1),
                (4, 'Computadora de escritorio Core i3 de ensamblaje municipal', 'REGULAR', 'GAMLP 2016', 'Sala de Profesores', 'Equipo de cómputo con monitor de 19 pulgadas', 1),
                (5, 'Estante metálico de archivo 5 niveles color plomo', 'BUENO', 'Dotación GAMLP 2018', 'Secretaría Escolar', 'Estante metálico para kárdex y archivo de notas', 1)
                ON CONFLICT (id_historico_activo) DO UPDATE SET
                    descripcion_original = EXCLUDED.descripcion_original,
                    estado_original = EXCLUDED.estado_original,
                    dotacion_original = EXCLUDED.dotacion_original,
                    ubicacion_original = EXCLUDED.ubicacion_original,
                    observaciones_excel = EXCLUDED.observaciones_excel,
                    id_historico_custodio = EXCLUDED.id_historico_custodio;
            """;
            jdbcTemplate.execute(sqlItems);

            String sqlCodigos = """
                INSERT INTO codigos_antiguos_activo (id_codigo_antiguo, id_historico_activo, tipo_codigo, valor_codigo)
                VALUES
                (1, 1, 1, 'SISPAM-SA-2015-0892'),
                (2, 1, 2, 'BERTHIN-LPZ-44120'),
                (3, 2, 1, 'SISPAM-SA-2017-0104'),
                (4, 3, 2, 'BERTHIN-LPZ-51204'),
                (5, 4, 1, 'SISPAM-SA-2016-0955'),
                (6, 4, 2, 'BERTHIN-LPZ-38291'),
                (7, 5, 3, 'PLACA-GAMLP-8841')
                ON CONFLICT (id_codigo_antiguo) DO UPDATE SET
                    id_historico_activo = EXCLUDED.id_historico_activo,
                    tipo_codigo = EXCLUDED.tipo_codigo,
                    valor_codigo = EXCLUDED.valor_codigo;
            """;
            jdbcTemplate.execute(sqlCodigos);

            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('registro_historico_custodio', 'id_historico_custodio'), COALESCE((SELECT MAX(id_historico_custodio) FROM registro_historico_custodio), 1), true)");
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('registro_historico_activo', 'id_historico_activo'), COALESCE((SELECT MAX(id_historico_activo) FROM registro_historico_activo), 5), true)");
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('codigos_antiguos_activo', 'id_codigo_antiguo'), COALESCE((SELECT MAX(id_codigo_antiguo) FROM codigos_antiguos_activo), 7), true)");
            log.info("Lote #1 de migración histórica con 5 ítems y códigos asegurado con éxito.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar lote histórico semilla: {}", e.getMessage());
        }
    }

    private void asegurarDeclaracionesJuradasSemilla() {
        try {
            log.info("Asegurando declaraciones juradas y detalle de activos semilla para Cierre de Gestión...");
            String sqlDeclaraciones = """
                INSERT INTO declaraciones_juradas (
                    id_declaracion, codigo_verificacion_uuid, tipo_acta, total_activos_validados,
                    fecha_firma_digital, esta_sellado, documento_pdf, documento_sellado, fecha_sellado,
                    id_sie_infraestructura, usuario_director, id_ue, gestion, estado_declaracion,
                    observacion, dictamen_ubm, total_operativos, total_no_operativos, total_bajas
                ) VALUES
                (1, '550e8400-e29b-41d4-a716-446655440001', 1001, 10, CURRENT_TIMESTAMP - INTERVAL '5 days', false,
                 decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), NULL, NULL,
                 1, 4, 1, 2026, 1,
                 'Cierre anual preliminar generado por Dirección. Pendiente de firma y sello físico.', NULL, 8, 2, 1),
                (2, '550e8400-e29b-41d4-a716-446655440002', 1001, 10, CURRENT_TIMESTAMP - INTERVAL '2 days', true,
                 decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'),
                 CURRENT_TIMESTAMP - INTERVAL '1 days',
                 1, 4, 1, 2026, 3,
                 'Acta y declaración jurada firmada y sellada por Dirección de la UE Copacabana. Remitida a la UBM para verificación y consolidación patrimonial.', NULL, 9, 1, 0),
                (3, '550e8400-e29b-41d4-a716-446655440003', 1001, 12, CURRENT_TIMESTAMP - INTERVAL '60 days', true,
                 decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'),
                 CURRENT_TIMESTAMP - INTERVAL '58 days',
                 2, 8, 2, 2025, 4,
                 'Cierre de gestión escolar 2025 debidamente sustentado y verificado.',
                 'APROBADO Y CONSOLIDADO. Inventario físico coincide con registros del padrón municipal de bienes de la UBM.', 11, 1, 0)
                ON CONFLICT (id_declaracion) DO UPDATE SET
                    codigo_verificacion_uuid = EXCLUDED.codigo_verificacion_uuid,
                    tipo_acta = EXCLUDED.tipo_acta,
                    total_activos_validados = EXCLUDED.total_activos_validados,
                    fecha_firma_digital = EXCLUDED.fecha_firma_digital,
                    esta_sellado = EXCLUDED.esta_sellado,
                    documento_pdf = EXCLUDED.documento_pdf,
                    documento_sellado = EXCLUDED.documento_sellado,
                    fecha_sellado = EXCLUDED.fecha_sellado,
                    id_sie_infraestructura = EXCLUDED.id_sie_infraestructura,
                    usuario_director = EXCLUDED.usuario_director,
                    id_ue = EXCLUDED.id_ue,
                    gestion = EXCLUDED.gestion,
                    estado_declaracion = EXCLUDED.estado_declaracion,
                    observacion = EXCLUDED.observacion,
                    dictamen_ubm = EXCLUDED.dictamen_ubm,
                    total_operativos = EXCLUDED.total_operativos,
                    total_no_operativos = EXCLUDED.total_no_operativos,
                    total_bajas = EXCLUDED.total_bajas;
            """;
            jdbcTemplate.execute(sqlDeclaraciones);

            String sqlDetalles = """
                INSERT INTO detalle_declaracion_activos (id_detalle_declaracion, id_declaracion, estado_fisico_al_firmar, es_operativo_al_firmar, id_activo) VALUES
                (1, 1, 1, true, 1),
                (2, 1, 1, true, 2),
                (3, 1, 2, true, 3),
                (4, 1, 1, true, 4),
                (5, 1, 1, true, 5),
                (6, 2, 1, true, 1),
                (7, 2, 1, true, 2),
                (8, 2, 1, true, 4),
                (9, 2, 1, true, 10),
                (10, 3, 1, true, 6),
                (11, 3, 1, true, 7),
                (12, 3, 1, true, 8),
                (13, 3, 1, true, 9)
                ON CONFLICT (id_detalle_declaracion) DO NOTHING;
            """;
            jdbcTemplate.execute(sqlDetalles);

            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('declaraciones_juradas', 'id_declaracion'), COALESCE((SELECT MAX(id_declaracion) FROM declaraciones_juradas), 3), true)");
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('detalle_declaracion_activos', 'id_detalle_declaracion'), COALESCE((SELECT MAX(id_detalle_declaracion) FROM detalle_declaracion_activos), 13), true)");
            log.info("Declaraciones juradas semilla insertadas y secuencias calibradas.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar declaraciones juradas: {}", e.getMessage());
        }
    }

    private void asegurarBitacoraAuditoriaSemilla() {
        try {
            log.info("Asegurando registros representativos en bitácora inmutable de auditoría...");
            String sqlBitacora = """
                INSERT INTO bitacora_auditoria (
                    id_log, id_usuario, accion_realizada, tabla_afectada, id_registro_afectado,
                    detalle_cambio, ip_origen, coordenadas_gps, codigo_uuid_respaldo, fecha_hora
                ) VALUES
                (1, 1, 'AUTENTICACION', 'usuarios', 1,
                 'Inicio de sesión exitoso desde terminal central UBM con credenciales institucionales.',
                 '192.168.1.10', '-16.4955,-68.1330', '550e8400-e29b-41d4-a716-446655440010', CURRENT_TIMESTAMP - INTERVAL '10 days'),
                (2, 3, 'CREACION', 'sie_infraestructura', 1,
                 'Registro de predio escolar Módulo Copacabana (SIE: 80730099) con delimitación poligonal GPS PostGIS.',
                 '192.168.1.25', '-16.4950,-68.1195', '550e8400-e29b-41d4-a716-446655440011', CURRENT_TIMESTAMP - INTERVAL '9 days'),
                (3, 1, 'MIGRACION_EXCEL', 'registro_historico_custodio', 1,
                 'Procesamiento y consolidación de lote de migración Excel #1 con 5 bienes muebles heredados.',
                 '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440012', CURRENT_TIMESTAMP - INTERVAL '8 days'),
                (4, 4, 'CREACION', 'solicitudes_incorporacion', 1,
                 'Declaración jurada de alta por donación de 10 equipos de computación para laboratorio.',
                 '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440013', CURRENT_TIMESTAMP - INTERVAL '7 days'),
                (5, 1, 'RESOLUCION_UBM', 'solicitudes_incorporacion', 1,
                 'Aprobación definitiva de alta y asignación de códigos patrimoniales oficiales PAT-2026-00001 a 00010.',
                 '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440014', CURRENT_TIMESTAMP - INTERVAL '6 days'),
                (6, 5, 'TRASLADO_AULA', 'historial_movimientos', 1,
                 'Solicitud de traslado de 15 pupitres unipersonales desde Aula 101 hacia Laboratorio de Computación.',
                 '192.168.2.18', '-16.4956,-68.1189', '550e8400-e29b-41d4-a716-446655440015', CURRENT_TIMESTAMP - INTERVAL '5 days'),
                (7, 4, 'TRASLADO_AULA', 'historial_movimientos', 1,
                 'Visto Bueno directivo confirmando traslado interno de pupitres; ambiente de uso exclusivo.',
                 '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440016', CURRENT_TIMESTAMP - INTERVAL '4 days'),
                (8, 6, 'SOLICITUD_BAJA', 'historial_movimientos', 3,
                 'Reporte de daño severo en activo PAT-2026-00007 (Mesa de profesor con fractura estructural) con fotografía in situ.',
                 '192.168.2.22', '-16.4957,-68.1191', '550e8400-e29b-41d4-a716-446655440017', CURRENT_TIMESTAMP - INTERVAL '3 days'),
                (9, 4, 'ACTUALIZACION_ESTADO', 'historial_movimientos', 3,
                 'Derivación directiva de reporte de daño a la UBM para trámite formal de baja definitiva.',
                 '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440018', CURRENT_TIMESTAMP - INTERVAL '2 days'),
                (10, 1, 'RESOLUCION_UBM', 'activos_fijos', 7,
                 'Emisión de Resolución Administrativa UBM #084/2026 autorizando baja definitiva de bien irreparable.',
                 '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440019', CURRENT_TIMESTAMP - INTERVAL '36 hours'),
                (11, 4, 'RELEVO_CUSTODIA', 'historial_movimientos', 22,
                 'Generación de Acta Oficial Carta de Relevo de Custodia Directiva hacia el Director Entrante Lic. Ramiro Quispe.',
                 '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440020', CURRENT_TIMESTAMP - INTERVAL '24 hours'),
                (12, 4, 'CIERRE_GESTION', 'declaraciones_juradas', 1,
                 'Emisión de Declaración Jurada Anual de Cierre Fiscal 2026 con balance de 10 activos (8 operativos, 2 mantenimiento).',
                 '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440001', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
                (13, 1, 'CIERRE_GESTION', 'declaraciones_juradas', 3,
                 'Homologación definitiva y archivo formal de cierre anual gestión 2025 UE Simón Bolívar (Dictamen conforme).',
                 '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440003', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
                (14, 6, 'ACTUALIZACION_ESTADO', 'historial_movimientos', 35,
                 'Auditoría física in situ con geocerca perimetral PostGIS Ray-Casting en Aula 101 (Distancia: 8.2m al centroide).',
                 '192.168.2.22', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440021', CURRENT_TIMESTAMP - INTERVAL '1 hour')
                ON CONFLICT (id_log) DO UPDATE SET
                    id_usuario = EXCLUDED.id_usuario,
                    accion_realizada = EXCLUDED.accion_realizada,
                    tabla_afectada = EXCLUDED.tabla_afectada,
                    id_registro_afectado = EXCLUDED.id_registro_afectado,
                    detalle_cambio = EXCLUDED.detalle_cambio,
                    ip_origen = EXCLUDED.ip_origen,
                    coordenadas_gps = EXCLUDED.coordenadas_gps,
                    codigo_uuid_respaldo = EXCLUDED.codigo_uuid_respaldo,
                    fecha_hora = EXCLUDED.fecha_hora;
            """;
            jdbcTemplate.execute(sqlBitacora);
            jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('bitacora_auditoria', 'id_log'), COALESCE((SELECT MAX(id_log) FROM bitacora_auditoria), 14), true)");
            log.info("Registros de bitácora de auditoría sembrados y secuencia sincronizada.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar bitácora de auditoría semilla: {}", e.getMessage());
        }
    }

    private void verificarYRepararUsuarios() {
        // [CI, Nombres, Apellidos, Rol, idUe]
        String[][] seeds = {
            {"1000001", "Gonzalo", "Alarcón Quiroga", "1", null},
            {"3000003", "Miriam", "Flores Salcedo", "3", null},
            {"4000004", "Víctor Hugo", "Morales Mamani", "4", "2"},
            {"5000005", "Sonia", "Quispe Condori", "5", "1"},
            {"6000006", "Raúl", "Choque Huanca", "6", "1"},
            {"4000007", "Ramiro", "Quispe Mamani", "4", "1"},
            {"4000008", "Elena", "Choque Flores", "4", "3"}
        };

        String rawPass = "123456";

        for (String[] seed : seeds) {
            String ci = seed[0];
            String nombres = seed[1];
            String apellidos = seed[2];
            int rol = Integer.parseInt(seed[3]);
            Integer idUe = seed[4] != null ? Integer.parseInt(seed[4]) : null;

            Optional<Usuario> opt = usuarioRepository.findByCarnetIdentidad(ci);
            if (opt.isPresent()) {
                Usuario u = opt.get();
                boolean passValido = u.getContrasenaHash() != null && passwordEncoder.matches(rawPass, u.getContrasenaHash());
                boolean activo = Boolean.FALSE.equals(u.getMarcaBaja());
                boolean rolValido = u.getRol() != null && u.getRol() == rol;

                if (!passValido || !activo || !rolValido) {
                    u.setContrasenaHash(passwordEncoder.encode(rawPass));
                    u.setMarcaBaja(false);
                    u.setRol(rol);
                    if (idUe != null && u.getUnidadEducativa() == null) {
                        unidadEducativaRepository.findById(idUe).ifPresent(u::setUnidadEducativa);
                    }
                    usuarioRepository.save(u);
                    log.info("Usuario CI {} ({}) actualizado (rol: {}, activo: true, hash BCrypt verificado).", ci, nombres, rol);
                } else {
                    log.info("Usuario CI {} ({}) verificado correctamente con rol {} y hash BCrypt válido.", ci, nombres, rol);
                }
            } else {
                Usuario nuevo = new Usuario();
                nuevo.setCarnetIdentidad(ci);
                nuevo.setNombres(nombres);
                nuevo.setApellidos(apellidos);
                nuevo.setRol(rol);
                nuevo.setContrasenaHash(passwordEncoder.encode(rawPass));
                nuevo.setMarcaBaja(false);
                nuevo.setFechaCreacion(LocalDateTime.now());
                nuevo.setUsuarioCreacion(1);

                if (idUe != null) {
                    unidadEducativaRepository.findById(idUe).ifPresent(nuevo::setUnidadEducativa);
                }

                usuarioRepository.save(nuevo);
                log.info("Usuario CI {} ({}) creado exitosamente con rol {} y contraseña '123456'.", ci, nombres, rol);
            }
        }

        try {
            Optional<Usuario> victorHugo = usuarioRepository.findByCarnetIdentidad("4000004");
            Optional<Usuario> ramiro = usuarioRepository.findByCarnetIdentidad("4000007");
            Optional<Usuario> elenaChoque = usuarioRepository.findByCarnetIdentidad("4000008");

            if (ramiro.isPresent()) {
                jdbcTemplate.update("UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 1", ramiro.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 1 WHERE id_usuario = ?", ramiro.get().getIdUsuario());
            }
            if (victorHugo.isPresent()) {
                jdbcTemplate.update("UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 2", victorHugo.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 2 WHERE id_usuario = ?", victorHugo.get().getIdUsuario());
            }
            if (elenaChoque.isPresent()) {
                jdbcTemplate.update("UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 3", elenaChoque.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 3 WHERE id_usuario = ?", elenaChoque.get().getIdUsuario());
            }

            // Asegurar director titular activo para las UEs responsables de los edificios 2, 3, 4 y 5
            if (victorHugo.isPresent()) {
                jdbcTemplate.update("UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue IN (4, 6, 8, 10) AND usuario_director_titular_actual IS NULL", victorHugo.get().getIdUsuario());
            }

            if (victorHugo.isPresent() && ramiro.isPresent()) {
                jdbcTemplate.update("""
                    INSERT INTO relevos_custodia (id_relevo, id_ue, id_director_saliente, id_director_entrante, estado_relevo, fecha_inicio_proceso, fecha_limite_estimada)
                    VALUES (1, 1, ?, ?, 'PENDIENTE_FIRMA', CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP + INTERVAL '12 days')
                    ON CONFLICT (id_relevo) DO UPDATE SET
                        id_ue = EXCLUDED.id_ue,
                        id_director_saliente = EXCLUDED.id_director_saliente,
                        id_director_entrante = EXCLUDED.id_director_entrante,
                        estado_relevo = EXCLUDED.estado_relevo
                """, victorHugo.get().getIdUsuario(), ramiro.get().getIdUsuario());
                jdbcTemplate.execute("SELECT setval(pg_get_serial_sequence('relevos_custodia', 'id_relevo'), COALESCE((SELECT MAX(id_relevo) FROM relevos_custodia), 1), true)");
                log.info("Expediente maestro de Relevo de Custodia semilla asegurado en relevos_custodia (Víctor Hugo saliente en UE 1, entrante/titular en UE 2).");
            }
        } catch (Exception e) {
            log.warn("Aviso al sincronizar directores titulares y expediente de relevo semilla: {}", e.getMessage());
        }
    }

    private void generarPdfsRealesParaSemillas() {
        try {
            // 1. Declaraciones Juradas
            List<DeclaracionJurada> declaraciones = declaracionJuradaRepository.findAll();
            for (DeclaracionJurada dec : declaraciones) {
                try {
                    List<DetalleDeclaracionActivo> detalles = detalleDeclaracionActivoRepository
                            .findByDeclaracionJurada_IdDeclaracion(dec.getIdDeclaracion());

                    byte[] pdfReal = generadorPdfService.generarPdfDeclaracionJurada(dec, detalles);
                    if (pdfReal != null && pdfReal.length > 500) {
                        dec.setDocumentoPdf(pdfReal);
                        if (Boolean.TRUE.equals(dec.getEstaSellado())) {
                            dec.setDocumentoSellado(pdfReal);
                        }
                        declaracionJuradaRepository.save(dec);
                        log.info("Documento PDF oficial en tamaño Carta generado para Declaración Jurada ID: {}", dec.getIdDeclaracion());
                    }
                } catch (Exception ex) {
                    log.warn("No se pudo generar PDF para declaración ID {}: {}", dec.getIdDeclaracion(), ex.getMessage());
                }
            }

            // 2. Historial de Movimientos (Movimiento 4: Resolución de Baja Definitiva)
            historialMovimientoRepository.findById(4).ifPresent(mov -> {
                try {
                    byte[] pdfMov = generadorPdfService.generarPdfActaMovimiento(mov);
                    if (pdfMov != null && pdfMov.length > 500) {
                        mov.setDocumentoRespaldoSellado(pdfMov);
                        mov.setEstaSellado(true);
                        historialMovimientoRepository.save(mov);
                        log.info("Acta oficial PDF de movimiento en tamaño Carta generada para Movimiento ID: 4");
                    }
                } catch (Exception ex) {
                    log.warn("No se pudo generar PDF para movimiento ID 4: {}", ex.getMessage());
                }
            });

            // 3. Relevo de Custodia en Etapa 3 (Movimiento 22 con acta firmada para revisión UBM)
            historialMovimientoRepository.findById(22).ifPresent(mov -> {
                try {
                    Usuario saliente = usuarioRepository.findById(4).orElse(null);
                    Usuario entrante = usuarioRepository.findById(7).orElse(null);
                    UnidadEducativa ue = unidadEducativaRepository.findById(1).orElse(null);
                    List<ActivoFijo> activos = activoFijoRepository.findActivosPorUeOCustodio(1, 4);
                    byte[] pdfRelevo = generadorPdfService.generarPdfActaRelevo(mov, ue, saliente, entrante, activos);
                    if (pdfRelevo != null && pdfRelevo.length > 500) {
                        mov.setDocumentoRespaldoSellado(pdfRelevo);
                        mov.setEstaSellado(true);
                        historialMovimientoRepository.save(mov);
                        log.info("Acta oficial PDF de relevo generada para Movimiento ID: 22");
                    }
                } catch (Exception ex) {
                    log.warn("No se pudo generar PDF para relevo ID 22: {}", ex.getMessage());
                }
            });
        } catch (Exception e) {
            log.warn("Aviso en generación de PDFs para datos semilla: {}", e.getMessage());
        }
    }
}
