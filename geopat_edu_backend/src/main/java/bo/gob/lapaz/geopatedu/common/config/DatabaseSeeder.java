package bo.gob.lapaz.geopatedu.common.config;

import bo.gob.lapaz.geopatedu.infraestructura.entity.UnidadEducativa;
import bo.gob.lapaz.geopatedu.infraestructura.repository.UnidadEducativaRepository;
import bo.gob.lapaz.geopatedu.inventario.entity.ActivoFijo;
import bo.gob.lapaz.geopatedu.inventario.repository.ActivoFijoRepository;
import bo.gob.lapaz.geopatedu.inventario.util.CodigoPatrimonialGenerator;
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
import bo.gob.lapaz.geopatedu.common.security.PoliticaContrasena;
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

        // 1. Limpieza preventiva y aseguramiento de columnas en el esquema de
        // PostgreSQL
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
            log.info(
                    "Base de datos sin conceptos detectada (count=0). Ejecutando poblado completo desde seed-data.sql...");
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

        // 3. Sincronización de Edificios Escolares SIE, Unidades Educativas y
        // Notificaciones realistas
        sincronizarEdificiosUnidadesYNotificaciones();

        // 4. Sincronización de ambientes semilla exclusivos y compartidos
        sincronizarEsquemaYAmbientes();

        // 5. Estandarización de roles oficiales en conceptos (Grupo 1), normalización
        // correlativa 1..N de todos los grupos de conceptos y categorías de bienes
        // (Grupo 6)
        estandarizarRolesConceptos();
        normalizarCodigosConceptosCorrelativos(jdbcTemplate);
        asegurarCategoriasBienesConceptos(jdbcTemplate);
        asegurarTiposBajaConceptos(jdbcTemplate);

        // 6. Verificación y reparación idempotente de usuarios institucionales y
        // titularidad 1-a-1
        verificarYRepararUsuarios();

        // 7. Catálogo completo de bienes (13 ítems) y 52 activos patrimoniales (Luhn 15
        // dígitos)
        asegurarCatalogoYActivosSemilla();
        sincronizarCatalogoMefp2026(jdbcTemplate);

        // 8. Estandarización de códigos y movimientos de trazabilidad
        estandarizarCodigosYMovimientos();

        // 9. Solicitudes de dotación semilla (Director y De Oficio DME)
        asegurarDotacionesSemilla();

        // 10. Lote #1 de migración histórica con 5 ítems reales y códigos heredados
        asegurarLoteHistoricoSemilla();

        // 11. Declaraciones Juradas y Cierre de Gestión
        asegurarDeclaracionesJuradasSemilla();

        // 12. Bitácora inmutable de auditoría con eventos representativos
        asegurarBitacoraAuditoriaSemilla();

        // 13. Generación y actualización de documentos PDF reales en tamaño Carta
        // (OpenPDF)
        generarPdfsRealesParaSemillas();

        // 14. Reconciliación automática y universal de TODAS las secuencias
        // SERIAL/IDENTITY en PostgreSQL
        reconciliarSecuenciasPostgresql();

        log.info("=== DIAGNÓSTICO Y CARGA DE DATOS COMPLETADA CON ÉXITO ===");
    }

    private void depurarColumnasObsoletas() {
        try {
            jdbcTemplate.execute("ALTER TABLE IF EXISTS declaraciones_juradas DROP COLUMN IF EXISTS url_documento_pdf");
            jdbcTemplate
                    .execute("ALTER TABLE IF EXISTS declaraciones_juradas DROP COLUMN IF EXISTS url_documento_sellado");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_incorporacion DROP COLUMN IF EXISTS url_documento_acta");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS historial_movimientos DROP COLUMN IF EXISTS url_documento_respaldo_sellado");
            log.info("Columnas obsoletas depuradas correctamente en PostgreSQL.");
        } catch (Exception e) {
            log.warn("Aviso al depurar columnas obsoletas: {}", e.getMessage());
        }
    }

    private void asegurarColumnasEsquema() {
        try {
            // Ampliar longitud de descripcion en conceptos a 120 caracteres para categorías
            // personalizadas
            try {
                jdbcTemplate.execute("ALTER TABLE conceptos ALTER COLUMN descripcion TYPE VARCHAR(120)");
            } catch (Exception ignored) {
                // Ignorar si ya tiene longitud compatible o motor de pruebas
            }

            // Ampliar columnas de notificaciones para evitar SQLState 22001 en alertas
            // largas
            try {
                jdbcTemplate.execute("ALTER TABLE notificaciones ALTER COLUMN titulo_alerta TYPE VARCHAR(255)");
                jdbcTemplate.execute("ALTER TABLE notificaciones ALTER COLUMN mensaje_alerta TYPE TEXT");
            } catch (Exception ignored) {
                // Ignorar si ya tiene tipo compatible o motor de pruebas
            }

            // Asegurar tabla idempotente verificaciones_perimetrales (Inspección Perimetral
            // GPS)
            try {
                jdbcTemplate.execute(
                        """
                                    CREATE TABLE IF NOT EXISTS verificaciones_perimetrales (
                                        id_verificacion SERIAL PRIMARY KEY,
                                        id_activo INTEGER NOT NULL REFERENCES activos_fijos(id_activo),
                                        id_sie_infraestructura INTEGER NOT NULL REFERENCES sie_infraestructura(id_sie_infraestructura),
                                        id_ue_contexto INTEGER NULL REFERENCES unidades_educativas(id_ue),
                                        id_ambiente_escaneado INTEGER NULL REFERENCES ambientes(id_ambiente),
                                        id_ambiente_registrado INTEGER NULL REFERENCES ambientes(id_ambiente),
                                        usuario_verificador INTEGER NOT NULL REFERENCES usuarios(id_usuario),
                                        modo_escaneo VARCHAR(20) NOT NULL,
                                        latitud DOUBLE PRECISION NULL,
                                        longitud DOUBLE PRECISION NULL,
                                        precision_gps_m DOUBLE PRECISION NULL,
                                        distancia_perimetro_m DOUBLE PRECISION NULL,
                                        dentro_perimetro BOOLEAN NOT NULL DEFAULT false,
                                        coincide_ambiente BOOLEAN NULL,
                                        pertenece_ue BOOLEAN NOT NULL DEFAULT true,
                                        tipo_discrepancia VARCHAR(60) NULL,
                                        lugar_hallazgo TEXT NULL,
                                        observacion VARCHAR(300) NULL,
                                        fecha_verificacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                                    )
                                """);
                jdbcTemplate.execute(
                        "ALTER TABLE verificaciones_perimetrales ADD COLUMN IF NOT EXISTS pertenece_ue BOOLEAN NOT NULL DEFAULT true");
                jdbcTemplate.execute(
                        "ALTER TABLE verificaciones_perimetrales ADD COLUMN IF NOT EXISTS tipo_discrepancia VARCHAR(60) NULL");
                jdbcTemplate.execute(
                        "ALTER TABLE verificaciones_perimetrales ADD COLUMN IF NOT EXISTS lugar_hallazgo TEXT NULL");
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_verif_perim_activo_fecha ON verificaciones_perimetrales (id_activo, fecha_verificacion DESC)");
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_verif_perim_ambiente ON verificaciones_perimetrales (id_ambiente_escaneado, fecha_verificacion DESC)");
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_verif_perim_discrepancia ON verificaciones_perimetrales (pertenece_ue, fecha_verificacion DESC)");
            } catch (Exception ignored) {
                // Ignorar si el esquema aún está en inicialización previa a tablas base
            }

            // Asegurar columna id_ue_responsable en sie_infraestructura
            jdbcTemplate
                    .execute("ALTER TABLE sie_infraestructura ADD COLUMN IF NOT EXISTS id_ue_responsable integer NULL");
            jdbcTemplate.execute("ALTER TABLE sie_infraestructura DROP CONSTRAINT IF EXISTS fk_sie_ue_responsable");
            jdbcTemplate.execute("""
                        DO $$
                        BEGIN
                            IF NOT EXISTS (
                                SELECT 1 FROM pg_constraint WHERE conname = 'fk_sie_ue_responsable'
                            ) THEN
                                ALTER TABLE sie_infraestructura ADD CONSTRAINT fk_sie_ue_responsable
                                    FOREIGN KEY (id_ue_responsable) REFERENCES unidades_educativas(id_ue);
                            END IF;
                        END $$;
                    """);

            // Asegurar columna usuario_director_titular_actual en unidades_educativas
            jdbcTemplate.execute(
                    "ALTER TABLE unidades_educativas ADD COLUMN IF NOT EXISTS usuario_director_titular_actual integer NULL");
            jdbcTemplate.execute("ALTER TABLE unidades_educativas DROP CONSTRAINT IF EXISTS fk_ue_director_titular");
            jdbcTemplate.execute("""
                        DO $$
                        BEGIN
                            IF NOT EXISTS (
                                SELECT 1 FROM pg_constraint WHERE conname = 'fk_ue_director_titular'
                            ) THEN
                                ALTER TABLE unidades_educativas ADD CONSTRAINT fk_ue_director_titular
                                    FOREIGN KEY (usuario_director_titular_actual) REFERENCES usuarios(id_usuario);
                            END IF;
                        END $$;
                    """);

            // Asegurar columnas tipo_baja en activos_fijos y historial_movimientos
            // (referencia a conceptos grupo 17)
            jdbcTemplate.execute("ALTER TABLE IF EXISTS activos_fijos ADD COLUMN IF NOT EXISTS tipo_baja integer NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS tipo_baja integer NULL");

            // Asegurar columna tipo_alcance en relevos_custodia (1: EXCLUSIVO, 2:
            // COMPARTIDO, 3: TOTAL)
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS relevos_custodia ADD COLUMN IF NOT EXISTS tipo_alcance integer NOT NULL DEFAULT 1");

            // Asegurar columnas de auditoría en bitacora_auditoria
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS tabla_afectada varchar(100) NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS id_registro_afectado integer NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS bitacora_auditoria ADD COLUMN IF NOT EXISTS detalle_cambio text NULL");

            // Asegurar columnas de solicitudes_dotacion
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS id_catalogo integer NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS tipo_origen integer NOT NULL DEFAULT 1");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS usuario_solicitante integer NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS justificacion text NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS saldo_al_solicitar integer NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_derivacion timestamp NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_dictamen timestamp NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS fecha_recepcion timestamp NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS motivo_dictamen text NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS motivo_rechazo text NULL");
            jdbcTemplate
                    .execute("ALTER TABLE IF EXISTS solicitudes_dotacion ADD COLUMN IF NOT EXISTS id_ue integer NULL");

            // Asegurar columnas de trazabilidad UBM y transferencias en historial_movimientos
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS fecha_observacion_ubm timestamp NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS dictamen_ubm text NULL");
            jdbcTemplate.execute(
                    "ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS id_transferencia integer NULL");

            // Tabla transferencias_custodia (Transferencias Parciales de Custodia entre U.E.)
            try {
                jdbcTemplate.execute("""
                            CREATE TABLE IF NOT EXISTS transferencias_custodia (
                                id_transferencia SERIAL PRIMARY KEY,
                                codigo_acta VARCHAR(40) NOT NULL UNIQUE,
                                id_ue_origen INTEGER NOT NULL REFERENCES unidades_educativas(id_ue),
                                id_ue_destino INTEGER NOT NULL REFERENCES unidades_educativas(id_ue),
                                id_ambiente_destino INTEGER NOT NULL REFERENCES ambientes(id_ambiente),
                                id_director_origen INTEGER NULL REFERENCES usuarios(id_usuario),
                                id_director_destino INTEGER NOT NULL REFERENCES usuarios(id_usuario),
                                id_usuario_ubm INTEGER NOT NULL REFERENCES usuarios(id_usuario),
                                motivo TEXT NOT NULL,
                                total_activos INTEGER NOT NULL,
                                estado_acta VARCHAR(30) NOT NULL DEFAULT 'PENDIENTE_FIRMA',
                                acta_firmada_pdf BYTEA NULL,
                                nombre_archivo_pdf VARCHAR(255) NULL,
                                id_usuario_subio_acta INTEGER NULL REFERENCES usuarios(id_usuario),
                                fecha_subida_acta TIMESTAMP NULL,
                                fecha_creacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                usuario_creacion INTEGER NULL,
                                fecha_modificacion TIMESTAMP NULL,
                                usuario_modificacion INTEGER NULL,
                                marca_baja BOOLEAN NOT NULL DEFAULT FALSE
                            )
                        """);
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_trf_custodia_origen ON transferencias_custodia (id_ue_origen, fecha_creacion DESC)");
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_trf_custodia_destino ON transferencias_custodia (id_ue_destino, fecha_creacion DESC)");
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_hist_mov_transferencia ON historial_movimientos (id_transferencia)");
            } catch (Exception ignored) {
                // Ignorar si el esquema aún está en inicialización previa a tablas base
            }

            // Tabla documentos_adjuntos_tramite (Múltiples adjuntos 1:N en Bajas e Incorporaciones)
            try {
                jdbcTemplate.execute("""
                            CREATE TABLE IF NOT EXISTS documentos_adjuntos_tramite (
                                id_adjunto BIGSERIAL PRIMARY KEY,
                                id_movimiento INTEGER NULL REFERENCES historial_movimientos(id_movimiento),
                                id_solicitud_inc INTEGER NULL REFERENCES solicitudes_incorporacion(id_solicitud_inc),
                                tipo_documento VARCHAR(80) NOT NULL,
                                descripcion VARCHAR(255) NULL,
                                nombre_archivo VARCHAR(255) NOT NULL,
                                content_type VARCHAR(100) NOT NULL,
                                tamano_bytes BIGINT NOT NULL,
                                hash_sha256 VARCHAR(64) NOT NULL,
                                archivo_bytes BYTEA NOT NULL,
                                usuario_subida INTEGER NULL REFERENCES usuarios(id_usuario),
                                fecha_subida TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                marca_baja BOOLEAN NOT NULL DEFAULT FALSE
                            )
                        """);
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_doc_adj_movimiento ON documentos_adjuntos_tramite (id_movimiento, marca_baja)");
                jdbcTemplate.execute(
                        "CREATE INDEX IF NOT EXISTS idx_doc_adj_solicitud_inc ON documentos_adjuntos_tramite (id_solicitud_inc, marca_baja)");
            } catch (Exception ignored) {
                // Ignorar si el esquema aún está en inicialización previa a tablas base
            }

            // Normalización 27 -> 26 tablas: eliminar tabla legada evidencias_digitales
            // y migrar/eliminar las 6 columnas redundantes expediente_* en historial_movimientos
            try {
                jdbcTemplate.execute("DROP TABLE IF EXISTS evidencias_digitales CASCADE");
                Integer existeColumnaExpedientePdf = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM information_schema.columns "
                                + "WHERE table_schema = 'public' AND table_name = 'historial_movimientos' AND column_name = 'expediente_pdf'",
                        Integer.class);
                if (existeColumnaExpedientePdf != null && existeColumnaExpedientePdf > 0) {
                    jdbcTemplate.execute("""
                                INSERT INTO documentos_adjuntos_tramite (
                                    id_movimiento, id_solicitud_inc, tipo_documento, descripcion,
                                    nombre_archivo, content_type, tamano_bytes, hash_sha256,
                                    archivo_bytes, usuario_subida, fecha_subida, marca_baja
                                )
                                SELECT
                                    hm.id_movimiento,
                                    NULL,
                                    'EXPEDIENTE_PRINCIPAL',
                                    'Expediente PDF migrado desde historial_movimientos',
                                    COALESCE(NULLIF(TRIM(hm.expediente_nombre_archivo), ''), 'expediente_baja_' || hm.id_movimiento || '.pdf'),
                                    'application/pdf',
                                    COALESCE(hm.expediente_tamano_bytes, octet_length(hm.expediente_pdf)::bigint),
                                    COALESCE(NULLIF(TRIM(hm.expediente_hash_sha256), ''), encode(sha256(hm.expediente_pdf), 'hex')),
                                    hm.expediente_pdf,
                                    hm.expediente_usuario_subida,
                                    COALESCE(hm.expediente_fecha_subida, hm.fecha_hora_movimiento, CURRENT_TIMESTAMP),
                                    false
                                FROM historial_movimientos hm
                                WHERE hm.expediente_pdf IS NOT NULL
                                  AND NOT EXISTS (
                                      SELECT 1 FROM documentos_adjuntos_tramite d
                                      WHERE d.id_movimiento = hm.id_movimiento
                                        AND d.marca_baja = false
                                        AND lower(d.content_type) = 'application/pdf'
                                  )
                            """);
                    jdbcTemplate.execute("""
                                ALTER TABLE historial_movimientos
                                    DROP COLUMN IF EXISTS expediente_pdf,
                                    DROP COLUMN IF EXISTS expediente_nombre_archivo,
                                    DROP COLUMN IF EXISTS expediente_tamano_bytes,
                                    DROP COLUMN IF EXISTS expediente_hash_sha256,
                                    DROP COLUMN IF EXISTS expediente_fecha_subida,
                                    DROP COLUMN IF EXISTS expediente_usuario_subida
                            """);
                    log.info("Normalización completada: columnas expediente_* migradas y eliminadas de historial_movimientos.");
                }
            } catch (Exception e) {
                log.warn("Aviso al normalizar evidencias_digitales y columnas expediente_*: {}", e.getMessage());
            }

            // Tabla historial_asignacion_directores
            jdbcTemplate.execute("""
                        CREATE TABLE IF NOT EXISTS historial_asignacion_directores (
                            id_historial_asignacion SERIAL PRIMARY KEY,
                            id_ue INTEGER NOT NULL REFERENCES unidades_educativas(id_ue),
                            id_usuario_director INTEGER NOT NULL REFERENCES usuarios(id_usuario),
                            fecha_asignacion TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            fecha_cese TIMESTAMP NULL,
                            motivo_cambio VARCHAR(255) NULL,
                            id_usuario_registro INTEGER NOT NULL REFERENCES usuarios(id_usuario),
                            id_relevo_asociado INTEGER NULL REFERENCES relevos_custodia(id_relevo)
                        );
                    """);

            log.info("Estructura de columnas del esquema PostgreSQL asegurada exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar columnas del esquema: {}", e.getMessage());
        }
    }

    private void sincronizarEdificiosUnidadesYNotificaciones() {
        try {
            // Asegurar Subalcaldías oficiales de La Paz
            jdbcTemplate.execute("""
                        INSERT INTO subalcaldias (id_subalcaldia, nombre_subalcaldia)
                        VALUES
                        (1, 'Macrodistrito San Antonio'),
                        (2, 'Macrodistrito Centro'),
                        (3, 'Macrodistrito Cotahuma'),
                        (4, 'Macrodistrito Max Paredes'),
                        (5, 'Macrodistrito Periférica'),
                        (6, 'Macrodistrito Sur'),
                        (7, 'Macrodistrito Mallasa')
                        ON CONFLICT (id_subalcaldia) DO UPDATE SET
                            nombre_subalcaldia = EXCLUDED.nombre_subalcaldia;
                    """);

            // Asegurar Distritos Municipales
            jdbcTemplate.execute("""
                        INSERT INTO distritos_municipales (id_distrito, numero_distrito, id_subalcaldia)
                        VALUES
                        (1, 14, 1),
                        (2, 1, 2),
                        (3, 7, 3),
                        (4, 3, 4)
                        ON CONFLICT (id_distrito) DO UPDATE SET
                            numero_distrito = EXCLUDED.numero_distrito,
                            id_subalcaldia = EXCLUDED.id_subalcaldia;
                    """);

            // Exactamente 2 Edificios Escolares SIE en La Paz con polígonos WKT válidos
            // Edificio 1: Módulo Educativo Copacabana (San Antonio)
            // Edificio 2: Complejo Escolar Simón Bolívar (Centro)
            jdbcTemplate.execute(
                    """
                                INSERT INTO sie_infraestructura (id_sie_infraestructura, codigo_sie_infraestructura, nombre_edificio, area_poligono_gps, id_distrito, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES
                                (1, '80730099', 'Módulo Educativo Copacabana', 'POLYGON((-68.1195 -16.4950, -68.1185 -16.4950, -68.1185 -16.4960, -68.1195 -16.4960, -68.1195 -16.4950))', 1, false, CURRENT_TIMESTAMP, 1),
                                (2, '80730100', 'Complejo Escolar Simón Bolívar', 'POLYGON((-68.1350 -16.5020, -68.1340 -16.5020, -68.1340 -16.5030, -68.1350 -16.5030, -68.1350 -16.5020))', 2, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_sie_infraestructura) DO UPDATE SET
                                    codigo_sie_infraestructura = EXCLUDED.codigo_sie_infraestructura,
                                    nombre_edificio = EXCLUDED.nombre_edificio,
                                    area_poligono_gps = EXCLUDED.area_poligono_gps,
                                    id_distrito = EXCLUDED.id_distrito,
                                    marca_baja = false;
                            """);

            // Exactamente 4 Unidades Educativas reales:
            // Edificio 1 (Copacabana): 3 turnos (Secundaria Mañana, Primaria Tarde, CEA
            // Noche)
            // Edificio 2 (Simón Bolívar): Turno Mañana (Matrícula 30 para contraste en
            // semáforo de déficit)
            jdbcTemplate.execute(
                    """
                                INSERT INTO unidades_educativas (id_ue, id_sie_infraestructura, nombre_colegio, codigo_sie_academico, turno, nivel_educativo, cantidad_estudiantes, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES
                                (1, 1, 'U.E. Copacabana "C" Secundaria', '80730091', 1, 3, 420, false, CURRENT_TIMESTAMP, 1),
                                (2, 1, 'U.E. Copacabana Primaria', '80730092', 2, 2, 380, false, CURRENT_TIMESTAMP, 1),
                                (3, 1, 'CEA Copacabana Nocturno', '80730093', 3, 5, 190, false, CURRENT_TIMESTAMP, 1),
                                (4, 2, 'U.E. Simón Bolívar Central', '80730101', 1, 3, 30, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ue) DO UPDATE SET
                                    id_sie_infraestructura = EXCLUDED.id_sie_infraestructura,
                                    nombre_colegio = EXCLUDED.nombre_colegio,
                                    codigo_sie_academico = EXCLUDED.codigo_sie_academico,
                                    turno = EXCLUDED.turno,
                                    nivel_educativo = EXCLUDED.nivel_educativo,
                                    cantidad_estudiantes = EXCLUDED.cantidad_estudiantes,
                                    marca_baja = false;
                            """);

            // Designar Unidad Educativa responsable de lo compartido en cada predio
            jdbcTemplate
                    .execute("UPDATE sie_infraestructura SET id_ue_responsable = 1 WHERE id_sie_infraestructura = 1");
            jdbcTemplate
                    .execute("UPDATE sie_infraestructura SET id_ue_responsable = 4 WHERE id_sie_infraestructura = 2");

            // Depuración de UEs y edificios sobrantes si venían de semillas antiguas
            try {
                jdbcTemplate.execute(
                        "UPDATE sie_infraestructura SET id_ue_responsable = NULL WHERE id_sie_infraestructura > 2");
                jdbcTemplate.execute(
                        "UPDATE ambientes SET id_ue = NULL WHERE id_ambiente > 10 OR id_sie_infraestructura > 2");
                jdbcTemplate.execute("DELETE FROM ambientes WHERE id_ambiente > 10 OR id_sie_infraestructura > 2");
                jdbcTemplate.execute("DELETE FROM unidades_educativas WHERE id_ue > 4");
                jdbcTemplate.execute("DELETE FROM sie_infraestructura WHERE id_sie_infraestructura > 2");
            } catch (Exception ex) {
                log.debug("Aviso al depurar registros heredados mayores a las metas de diseño: {}", ex.getMessage());
            }

            // Notificaciones representativas para los roles del sistema
            jdbcTemplate.execute(
                    """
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

            log.info(
                    "Edificios SIE (2 predios), Unidades Educativas (4 colegios) y Notificaciones sincronizadas exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al sincronizar edificios, unidades y notificaciones: {}", e.getMessage());
        }
    }

    private void sincronizarEsquemaYAmbientes() {
        try {
            // Asegurar columna id_ue y foreign key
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

            // EDIFICIO 1 (Copacabana, id_sie = 1):
            // 1. Dirección Secundaria (Exclusivo UE 1)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (1, 1, 1, 'Dirección y Secretaría Secundaria', 1, 2, 3, 10, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = 1, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 2, nivel_escolar = 3, capacidad_alumnos = 10, marca_baja = false;
                            """);

            // 2. Aula 101 (Compartida, id_ue = NULL)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (2, 1, NULL, 'Aula 101 - Multiuso Secundaria y Primaria', 2, 1, 3, 35, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = NULL, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 2, categoria_espacio = 1, nivel_escolar = 3, capacidad_alumnos = 35, marca_baja = false;
                            """);

            // 3. Aula 102 (Compartida, id_ue = NULL)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (3, 1, NULL, 'Aula 102 - Multiuso Pedagógico', 2, 1, 2, 30, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = NULL, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 2, categoria_espacio = 1, nivel_escolar = 2, capacidad_alumnos = 30, marca_baja = false;
                            """);

            // 4. Laboratorio de Computación (Compartido, id_ue = NULL)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (4, 1, NULL, 'Laboratorio de Computación e Informática', 2, 1, 3, 25, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = NULL, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 2, categoria_espacio = 1, nivel_escolar = 3, capacidad_alumnos = 25, marca_baja = false;
                            """);

            // 5. Depósito Exclusivo Secundaria (Exclusivo UE 1)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (5, 1, 1, 'Depósito Exclusivo Secundaria', 1, 2, 3, 15, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = 1, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 2, nivel_escolar = 3, capacidad_alumnos = 15, marca_baja = false;
                            """);

            // 6. Dirección Primaria (Exclusivo UE 2)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (6, 1, 2, 'Dirección y Secretaría Primaria', 1, 2, 2, 10, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = 2, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 2, nivel_escolar = 2, capacidad_alumnos = 10, marca_baja = false;
                            """);

            // 7. Dirección CEA Nocturno (Exclusivo UE 3)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (7, 1, 3, 'Dirección y Kárdex CEA Nocturno', 1, 2, 3, 10, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 1, id_ue = 3, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 2, nivel_escolar = 3, capacidad_alumnos = 10, marca_baja = false;
                            """);

            // EDIFICIO 2 (Simón Bolívar, id_sie = 2):
            // 8. Dirección Simón Bolívar (Exclusivo UE 4)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (8, 2, 4, 'Dirección y Secretaría Simón Bolívar', 1, 2, 3, 10, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 2, id_ue = 4, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 2, nivel_escolar = 3, capacidad_alumnos = 10, marca_baja = false;
                            """);

            // 9. Aula 201 Simón Bolívar (Exclusivo UE 4)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (9, 2, 4, 'Aula 201 - Simón Bolívar Central', 1, 1, 3, 35, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 2, id_ue = 4, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 1, nivel_escolar = 3, capacidad_alumnos = 35, marca_baja = false;
                            """);

            // 10. Aula 202 Simón Bolívar (Exclusivo UE 4)
            jdbcTemplate.execute(
                    """
                                INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES (10, 2, 4, 'Aula 202 - Simón Bolívar Central', 1, 1, 3, 35, false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (id_ambiente) DO UPDATE SET
                                    id_sie_infraestructura = 2, id_ue = 4, nombre_ambiente = EXCLUDED.nombre_ambiente,
                                    tipo_uso = 1, categoria_espacio = 1, nivel_escolar = 3, capacidad_alumnos = 35, marca_baja = false;
                            """);

            log.info("Ambientes (10 dependencias oficiales en 2 edificios) sincronizados exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al sincronizar ambientes: {}", e.getMessage());
        }
    }

    private void estandarizarRolesConceptos() {
        try {
            jdbcTemplate.execute(
                    """
                                INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                                VALUES
                                (1, 1, 1, 'ADMIN_UBM', false, CURRENT_TIMESTAMP, 1),
                                (2, 1, 2, 'INSPECTOR_GAMLP', false, CURRENT_TIMESTAMP, 1),
                                (3, 1, 3, 'DIRECTOR_DME', false, CURRENT_TIMESTAMP, 1),
                                (4, 1, 4, 'DIRECTOR_UNIDAD_EDUCATIVA', false, CURRENT_TIMESTAMP, 1),
                                (5, 1, 5, 'SECRETARIA', false, CURRENT_TIMESTAMP, 1),
                                (6, 1, 6, 'CONSERJE', false, CURRENT_TIMESTAMP, 1)
                                ON CONFLICT (concepto_id) DO UPDATE SET
                                    grupo_id = EXCLUDED.grupo_id,
                                    codigo = EXCLUDED.codigo,
                                    descripcion = EXCLUDED.descripcion,
                                    marca_baja = false;
                            """);
            log.info("Roles de conceptos estandarizados (1..6).");
        } catch (Exception e) {
            log.warn("Aviso al estandarizar conceptos de roles: {}", e.getMessage());
        }
    }

    static void normalizarCodigosConceptosCorrelativos(JdbcTemplate jdbc) {
        try {
            // a) Eliminar cualquier UNIQUE global solo sobre codigo (si existiera en
            // PostgreSQL)
            // y garantizar UNIQUE(grupo_id, codigo)
            try {
                jdbc.execute("""
                            DO $$
                            DECLARE
                                r RECORD;
                            BEGIN
                                FOR r IN (
                                    SELECT c.conname
                                    FROM pg_constraint c
                                    JOIN pg_class t ON t.oid = c.conrelid
                                    WHERE t.relname = 'conceptos'
                                      AND c.contype = 'u'
                                      AND array_length(c.conkey, 1) = 1
                                      AND EXISTS (
                                          SELECT 1 FROM pg_attribute a
                                          WHERE a.attrelid = t.oid
                                            AND a.attnum = c.conkey[1]
                                            AND a.attname = 'codigo'
                                      )
                                ) LOOP
                                    EXECUTE format('ALTER TABLE conceptos DROP CONSTRAINT IF EXISTS %I', r.conname);
                                END LOOP;
                            END $$;
                        """);
            } catch (Exception ignored) {
                // Motor sin pg_constraint (ej. H2 en pruebas)
            }

            // b) Normalizar todo grupo_id en conceptos que todavía tenga algún codigo >=
            // 100
            List<Integer> gruposConCentenas = jdbc.queryForList(
                    "SELECT DISTINCT grupo_id FROM conceptos WHERE codigo >= 100 ORDER BY grupo_id ASC",
                    Integer.class);

            for (Integer grupoId : gruposConCentenas) {
                List<Integer> conceptoIds = jdbc.queryForList(
                        "SELECT concepto_id FROM conceptos WHERE grupo_id = ? ORDER BY codigo ASC, concepto_id ASC",
                        Integer.class,
                        grupoId);

                // Paso intermedio seguro a códigos negativos para evitar colisiones temporales
                // con UNIQUE(grupo_id, codigo)
                for (Integer cid : conceptoIds) {
                    jdbc.update("UPDATE conceptos SET codigo = ? WHERE concepto_id = ?", -cid - 100000, cid);
                }

                int correlativo = 1;
                for (Integer cid : conceptoIds) {
                    jdbc.update("UPDATE conceptos SET codigo = ? WHERE concepto_id = ?", correlativo, cid);
                    correlativo++;
                }
                log.info("Conceptos Grupo {}: normalizados {} códigos correlativos a 1..{}", grupoId,
                        conceptoIds.size(), conceptoIds.size());
            }

            // Asegurar restricción compuesta UNIQUE(grupo_id, codigo) después de normalizar
            try {
                jdbc.execute(
                        """
                                    DO $$
                                    BEGIN
                                        IF NOT EXISTS (
                                            SELECT 1 FROM pg_constraint
                                            WHERE conrelid = 'conceptos'::regclass
                                              AND conname = 'uq_conceptos_grupo_codigo'
                                        ) THEN
                                            ALTER TABLE conceptos ADD CONSTRAINT uq_conceptos_grupo_codigo UNIQUE (grupo_id, codigo);
                                        END IF;
                                    END $$;
                                """);
            } catch (Exception ignored) {
                try {
                    jdbc.execute(
                            "ALTER TABLE conceptos ADD CONSTRAINT uq_conceptos_grupo_codigo UNIQUE (grupo_id, codigo)");
                } catch (Exception ignoredAgain) {
                    // Ya existe en el esquema
                }
            }

            // c) Migración idempotente de columnas operativas con códigos en
            // centenas/millares
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE catalogo_bienes SET nivel_recomendado = nivel_recomendado - 200 WHERE nivel_recomendado >= 201 AND nivel_recomendado <= 299");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE catalogo_bienes SET categoria = categoria - 500 WHERE categoria >= 501 AND categoria <= 599");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE ambientes SET nivel_escolar = nivel_escolar - 200 WHERE nivel_escolar >= 201 AND nivel_escolar <= 299");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE ambientes SET tipo_uso = tipo_uso - 400 WHERE tipo_uso >= 401 AND tipo_uso <= 499");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE ambientes SET tipo_uso = tipo_uso - 300 WHERE tipo_uso >= 301 AND tipo_uso <= 399");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE ambientes SET categoria_espacio = categoria_espacio - 500 WHERE categoria_espacio >= 501 AND categoria_espacio <= 599");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE ambientes SET categoria_espacio = categoria_espacio - 400 WHERE categoria_espacio >= 401 AND categoria_espacio <= 499");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE unidades_educativas SET nivel_educativo = nivel_educativo - 200 WHERE nivel_educativo >= 201 AND nivel_educativo <= 299");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE unidades_educativas SET turno = turno - 300 WHERE turno >= 301 AND turno <= 399");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE unidades_educativas SET turno = turno - 100 WHERE turno >= 101 AND turno <= 199");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE activos_fijos SET origen_adquisicion = 3 WHERE origen_adquisicion = 604");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE activos_fijos SET origen_adquisicion = origen_adquisicion - 600 WHERE origen_adquisicion >= 601 AND origen_adquisicion <= 699");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE activos_fijos SET estado_fisico = estado_fisico - 700 WHERE estado_fisico >= 701 AND estado_fisico <= 799");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE activos_fijos SET estado_legal = estado_legal - 800 WHERE estado_legal >= 801 AND estado_legal <= 899");
            ejecutarUpdateSeguro(jdbc,
                    "UPDATE declaraciones_juradas SET tipo_acta = tipo_acta - 1000 WHERE tipo_acta >= 1001 AND tipo_acta <= 1099");

            log.info("Normalización correlativa 1..N de conceptos y referencias operativas completada.");
        } catch (Exception e) {
            log.warn("Aviso al normalizar códigos correlativos de conceptos: {}", e.getMessage());
        }
    }

    private static void ejecutarUpdateSeguro(JdbcTemplate jdbc, String sql) {
        try {
            jdbc.update(sql);
        } catch (Exception ignored) {
            // Tabla o columna aún no presente en entornos parciales de prueba
        }
    }

    static void asegurarCategoriasBienesConceptos(JdbcTemplate jdbc) {
        try {
            try {
                jdbc.execute(
                        "SELECT setval(pg_get_serial_sequence('conceptos', 'concepto_id'), COALESCE((SELECT MAX(concepto_id) FROM conceptos), 1), true)");
            } catch (Exception ignored) {
                // Compatible con H2 en entorno de pruebas donde no existe
                // pg_get_serial_sequence
            }

            Object[][] nuevasCategorias = {
                    { 5, "Equipamiento Deportivo y Educación Física" },
                    { 6, "Equipamiento de Educación Musical" },
                    { 7, "Juegos y Material Didáctico" }
            };

            for (Object[] cat : nuevasCategorias) {
                Integer codigo = (Integer) cat[0];
                String descripcion = (String) cat[1];
                Integer count = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM conceptos WHERE grupo_id = 6 AND codigo = ?",
                        Integer.class,
                        codigo);
                if (count == null || count == 0) {
                    jdbc.update(
                            """
                                        INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                                        VALUES (6, ?, ?, false, CURRENT_TIMESTAMP, 1)
                                    """,
                            codigo, descripcion);
                    log.info("Conceptos Grupo 6: registrada categoría {} - {}", codigo, descripcion);
                }
            }
            log.info("Verificación idempotente de categorías de bienes (Grupo 6: 1..7) completada.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar categorías de bienes en conceptos: {}", e.getMessage());
        }
    }

    static void asegurarTiposBajaConceptos(JdbcTemplate jdbc) {
        try {
            try {
                jdbc.execute(
                        "SELECT setval(pg_get_serial_sequence('conceptos', 'concepto_id'), COALESCE((SELECT MAX(concepto_id) FROM conceptos), 1), true)");
            } catch (Exception ignored) {
                // Compatible con H2 en entorno de pruebas
            }

            Object[][] tiposBaja = {
                    { 1, "Deterioro o Desgaste Irreparable" },
                    { 2, "Obsolescencia Tecnológica o Funcional" },
                    { 3, "Robo o Hurto" },
                    { 4, "Extravío o Pérdida" },
                    { 5, "Siniestro o Caso Fortuito" },
                    { 6, "Destrucción Accidental o Vandalismo" }
            };

            for (Object[] tipo : tiposBaja) {
                Integer codigo = (Integer) tipo[0];
                String descripcion = (String) tipo[1];
                Integer count = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM conceptos WHERE grupo_id = 17 AND codigo = ?",
                        Integer.class,
                        codigo);
                if (count == null || count == 0) {
                    jdbc.update(
                            """
                                        INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                                        VALUES (17, ?, ?, false, CURRENT_TIMESTAMP, 1)
                                    """,
                            codigo, descripcion);
                    log.info("Conceptos Grupo 17: registrado tipo de baja {} - {}", codigo, descripcion);
                }
            }
            log.info("Verificación idempotente de tipos de baja patrimonial (Grupo 17: 1..6) completada.");

            // Asegurar concepto Grupo 10 código 9: Transferencia de Custodia entre U.E.
            Integer countTrf = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM conceptos WHERE grupo_id = 10 AND codigo = 9",
                    Integer.class);
            if (countTrf == null || countTrf == 0) {
                jdbc.update(
                        """
                                    INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                                    VALUES (10, 9, 'Transferencia de Custodia entre U.E.', false, CURRENT_TIMESTAMP, 1)
                                """);
                log.info("Conceptos Grupo 10: registrado tipo de movimiento 9 - Transferencia de Custodia entre U.E.");
            }
        } catch (Exception e) {
            log.warn("Aviso al asegurar tipos de baja en conceptos: {}", e.getMessage());
        }
    }

    private void estandarizarCodigosYMovimientos() {
        try {
            // Estandarización de categorías y estados
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 1 WHERE categoria = 501");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 2 WHERE categoria = 502");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 3 WHERE categoria = 503");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 4 WHERE categoria = 504");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 5 WHERE categoria = 505");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 6 WHERE categoria = 506");
            jdbcTemplate.execute("UPDATE catalogo_bienes SET categoria = 7 WHERE categoria = 507");

            jdbcTemplate.execute(
                    "UPDATE activos_fijos SET estado_fisico = 1 WHERE estado_fisico = 701 OR estado_fisico IS NULL");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 2 WHERE estado_fisico = 702");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 3 WHERE estado_fisico = 703");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_fisico = 4 WHERE estado_fisico = 704");

            jdbcTemplate.execute(
                    "UPDATE activos_fijos SET estado_legal = 1 WHERE estado_legal = 801 OR estado_legal IS NULL");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_legal = 2 WHERE estado_legal = 802");
            jdbcTemplate.execute("UPDATE activos_fijos SET estado_legal = 3 WHERE estado_legal = 803");

            jdbcTemplate.execute(
                    "UPDATE activos_fijos SET origen_adquisicion = 1 WHERE origen_adquisicion = 601 OR origen_adquisicion IS NULL");
            jdbcTemplate.execute("UPDATE activos_fijos SET origen_adquisicion = 2 WHERE origen_adquisicion = 602");
            jdbcTemplate
                    .execute("UPDATE activos_fijos SET origen_adquisicion = 3 WHERE origen_adquisicion IN (603, 604)");

            // Historial de movimientos coherente con los activos semilla
            jdbcTemplate.execute(
                    """
                                INSERT INTO historial_movimientos (
                                    id_movimiento, id_activo, tipo_movimiento, estado_movimiento, usuario_emisor, usuario_receptor,
                                    usuario_autorizador, id_ambiente_origen, id_ambiente_destino, fecha_hora_movimiento, fecha_autorizacion,
                                    codigo_verificacion_uuid, observaciones, esta_sellado, evidencia_foto, dictamen_ubm, nro_resolucion_respaldo
                                ) VALUES
                                -- Movimiento 1: Alta inicial activo 1
                                (1, 1, 1, 4, 1, 7, 1, NULL, 1, CURRENT_TIMESTAMP - INTERVAL '60 days', CURRENT_TIMESTAMP - INTERVAL '60 days', 'a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d', 'Alta patrimonial inicial. Dotación municipal GAMLP.', false, NULL, NULL, NULL),
                                -- Movimiento 2: Relevo de custodia en proceso (Activo 4 en Aula 101 compartida)
                                (2, 4, 3, 2, 4, 7, NULL, 2, 2, CURRENT_TIMESTAMP - INTERVAL '2 days', NULL, 'relevo11-2222-3333-4444-555555555555', 'Trámite de relevo de custodia abierto. Entrega de activo compartido por Director Saliente.', false, NULL, NULL, NULL),
                                -- Movimiento 3: Relevo de custodia en proceso (Activo 5 en Aula 101 compartida)
                                (3, 5, 3, 2, 4, 7, NULL, 2, 2, CURRENT_TIMESTAMP - INTERVAL '2 days', NULL, 'relevo11-2222-3333-4444-555555555556', 'Trámite de relevo de custodia abierto. Entrega de activo compartido por Director Saliente.', false, NULL, NULL, NULL),
                                -- Movimiento 4: Trámite de BAJA EN PROCESO (Activo 10 en Depósito, estadoLegal=3, marcaBaja=false)
                                (4, 10, 6, 3, 7, NULL, NULL, 5, 5, CURRENT_TIMESTAMP - INTERVAL '3 days', NULL, 'danos-0001-aaaa-bbbb-cccccccccccc', 'Pizarra acrílica con rajadura severa y marco desprendido. Derivada por Director a UBM para dictamen de baja.', false, NULL, 'V°B° DIRECTIVO: Remitido a UBM para evaluación técnica.', NULL),
                                -- Movimiento 5: Trámite de BAJA DEFINITIVA APROBADA (Activo 11 en Depósito, estadoLegal=3, marcaBaja=true)
                                (5, 11, 6, 4, 4, NULL, 1, 5, 5, CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '12 days', 'danos-0002-aaaa-bbbb-cccccccccccc', 'Estante metálico con corrosión profunda y colapso de bandejas.', true, NULL, 'DICTAMEN UBM FAVORABLE: Bien no apto para uso escolar.', 'RES-UBM-BAJA-2026-001'),
                                -- Movimiento 6: Traslado interno
                                (6, 2, 2, 4, 7, 7, 7, 1, 2, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 'traslado-0001-bbbb-cccc-dddddddddddd', 'Reasignación de silla ergonómica para refuerzo pedagógico en Aula 101.', false, NULL, NULL, NULL)
                                ON CONFLICT (id_movimiento) DO UPDATE SET
                                    id_activo = EXCLUDED.id_activo,
                                    tipo_movimiento = EXCLUDED.tipo_movimiento,
                                    estado_movimiento = EXCLUDED.estado_movimiento,
                                    observaciones = EXCLUDED.observaciones,
                                    fecha_hora_movimiento = EXCLUDED.fecha_hora_movimiento,
                                    dictamen_ubm = EXCLUDED.dictamen_ubm,
                                    nro_resolucion_respaldo = EXCLUDED.nro_resolucion_respaldo;
                            """);

            log.info("Estandarización de códigos e historial de movimientos sincronizados exitosamente.");
        } catch (Exception e) {
            log.warn("Aviso al estandarizar movimientos: {}", e.getMessage());
        }
    }

    private void asegurarCatalogoYActivosSemilla() {
        try {
            log.info(
                    "Asegurando catálogo municipal oficial (13 ítems) y 52 activos patrimoniales (Luhn 15 dígitos)...");

            // 1. Catálogo de Bienes Estandarizado (Categorías 1: Mobiliario, 2: Equipos, 3:
            // Maquinaria, 4: Otros)
            String sqlCatalogo = """
                        INSERT INTO catalogo_bienes (id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                        VALUES
                        (1, '43110-01', 'Pupitre Unipersonal Metálico', 1, 3, 'Mobiliario escolar con estructura de tubo de acero y tablero melamínico', false, CURRENT_TIMESTAMP, 1),
                        (2, '43110-03', 'Escritorio de Docente', 1, 3, 'Escritorio pedagógico de 3 cajones con cerradura y acabado poliuretano', false, CURRENT_TIMESTAMP, 1),
                        (3, '43110-02', 'Silla Escolar Ergonómica', 1, 2, 'Silla escolar apilable con estructura reforzada anatómica', false, CURRENT_TIMESTAMP, 1),
                        (4, '43110-04', 'Mesa Bipersonal Escolar', 1, 2, 'Mesa pedagógica bipersonal escolar para trabajo colaborativo', false, CURRENT_TIMESTAMP, 1),
                        (5, '43110-05', 'Pizarra Acrílica Mural', 1, 3, 'Pizarra magnética blanca para marcador al agua 2.40x1.20m', false, CURRENT_TIMESTAMP, 1),
                        (6, '43120-01', 'Computadora de Escritorio Completa', 2, 3, 'Equipo de cómputo Core i7 con 16GB RAM y monitor de 22 pulgadas', false, CURRENT_TIMESTAMP, 1),
                        (7, '43120-03', 'Proyector Multimedia (Data Show)', 2, 3, 'Proyector multimedia interactivo alta resolución HDMI', false, CURRENT_TIMESTAMP, 1),
                        (8, '43120-04', 'Impresora Multifuncional', 2, 3, 'Impresora multifuncional de alta capacidad con escáner dúplex', false, CURRENT_TIMESTAMP, 1),
                        (9, '43400-01', 'Microscopio Binocular Óptico', 4, 3, 'Microscopio biológico profesional 1000x para docencia experimental', false, CURRENT_TIMESTAMP, 1),
                        (10, '43110-06', 'Estante Metálico de Biblioteca', 1, 3, 'Estante metálico de 5 niveles reforzado para kárdex, biblioteca y archivo institucional', false, CURRENT_TIMESTAMP, 1),
                        (11, '43120-07', 'Pizarra Interactiva Táctil Smart', 2, 3, 'Pantalla interactiva táctil 65 pulgadas 4K con software pedagógico', false, CURRENT_TIMESTAMP, 1),
                        (12, '43400-02', 'Balanza Analítica de Laboratorio', 4, 3, 'Balanza digital de precisión 0.01g para laboratorio de ciencias y química', false, CURRENT_TIMESTAMP, 1),
                        (13, '43700-04', 'Torno y Cortadora de Banco', 3, 3, 'Maquinaria de carpintería y enseres para formación técnica tecnológica', false, CURRENT_TIMESTAMP, 1)
                        ON CONFLICT (id_catalogo) DO UPDATE SET
                            codigo_clasificador = EXCLUDED.codigo_clasificador,
                            nombre_bien = EXCLUDED.nombre_bien,
                            categoria = EXCLUDED.categoria,
                            nivel_recomendado = EXCLUDED.nivel_recomendado,
                            descripcion = EXCLUDED.descripcion,
                            marca_baja = false;
                    """;
            jdbcTemplate.execute(sqlCatalogo);
            asegurarCatalogoBienesDonacion();

            // 2. Activos Fijos con Códigos Luhn de 15 Dígitos
            // EDIFICIO 1 (Copacabana): Activos 1 a 15 (10 operativos de Cat. 1 -> Déficit
            // Crítico con matrícula 420: Saldo = -410)
            // EDIFICIO 2 (Simón Bolívar): Activos 16 a 52 (36 operativos de Cat. 1 ->
            // Equilibrado/Superávit con matrícula 30: Saldo = +6)
            int idRamiro = usuarioRepository.findByCarnetIdentidad("4000007").map(Usuario::getIdUsuario).orElse(7);
            int idVictorHugo = usuarioRepository.findByCarnetIdentidad("4000004").map(Usuario::getIdUsuario).orElse(4);
            int idElenaChoque = usuarioRepository.findByCarnetIdentidad("4000008").map(Usuario::getIdUsuario).orElse(8);
            int idCarlosMendoza = usuarioRepository.findByCarnetIdentidad("4000009").map(Usuario::getIdUsuario)
                    .orElse(9);

            StringBuilder sqlActivos = new StringBuilder();
            sqlActivos.append(
                    "INSERT INTO activos_fijos (id_activo, codigo_patrimonial, origen_adquisicion, estado_fisico, es_operativo, usuario_custodio, estado_legal, id_ambiente, id_catalogo, marca_baja, fecha_creacion, usuario_creacion) VALUES\n");

            // Edificio 1 - Copacabana (Ambientes 1 a 7)
            // Activo 1: Ambiente 1 (Dirección Sec.), Cat 2 (Escritorio), Custodio (Ramiro
            // Quispe, titular)
            sqlActivos.append(String.format("(1, '%s', 1, 1, true, %d, 1, 1, 2, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(1), idRamiro));
            // Activo 2: Ambiente 1 (Dirección Sec.), Cat 3 (Silla), Custodio
            sqlActivos.append(String.format("(2, '%s', 1, 1, true, %d, 1, 1, 3, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(2), idRamiro));
            // Activo 3: Ambiente 1 (Dirección Sec.), Cat 6 (Computadora i7 - Cat 2),
            // Custodio
            sqlActivos.append(String.format("(3, '%s', 1, 1, true, %d, 1, 1, 6, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(3), idRamiro));
            // Activos 4 a 6: Ambiente 2 (Aula 101 compartida), Custodio (Víctor Hugo
            // Morales, saliente en relevo)
            sqlActivos.append(String.format("(4, '%s', 1, 1, true, %d, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(4), idVictorHugo));
            sqlActivos.append(String.format("(5, '%s', 1, 1, true, %d, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(5), idVictorHugo));
            sqlActivos.append(String.format("(6, '%s', 1, 1, true, %d, 1, 2, 5, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(6), idVictorHugo));
            // Activos 7 y 8: Ambiente 3 (Aula 102 compartida), Custodio
            sqlActivos.append(String.format("(7, '%s', 1, 1, true, %d, 1, 3, 1, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(7), idVictorHugo));
            sqlActivos.append(String.format("(8, '%s', 1, 1, true, %d, 1, 3, 1, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(8), idVictorHugo));
            // Activo 9: Ambiente 4 (Lab Computación compartido), Cat 6 (Computadora i7 -
            // Cat 2), Custodio
            sqlActivos.append(String.format("(9, '%s', 1, 1, true, %d, 1, 4, 6, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(9), idVictorHugo));
            // Activo 10: Ambiente 5 (Depósito), Pizarra rajada (Cat 1), estado_legal = 3
            // (Baja en trámite), es_operativo = false, marca_baja = false, Custodio
            sqlActivos.append(String.format("(10, '%s', 1, 3, false, %d, 3, 5, 5, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(10), idRamiro));
            // Activo 11: Ambiente 5 (Depósito), Estante destruido (Cat 4), estado_legal =
            // 3, es_operativo = false, marca_baja = true (Baja definitiva aprobada),
            // Custodio
            sqlActivos.append(String.format("(11, '%s', 1, 4, false, %d, 3, 5, 10, true, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(11), idRamiro));
            // Activos 12 y 13: Ambiente 6 (Dirección Primaria), Custodio (Víctor Hugo
            // Morales, titular UE 2)
            sqlActivos.append(String.format("(12, '%s', 1, 1, true, %d, 1, 6, 2, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(12), idVictorHugo));
            sqlActivos.append(String.format("(13, '%s', 1, 1, true, %d, 1, 6, 3, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(13), idVictorHugo));
            // Activos 14 y 15: Ambiente 7 (Dirección CEA), Custodio (Elena Choque, titular
            // UE 3)
            sqlActivos.append(String.format("(14, '%s', 1, 1, true, %d, 1, 7, 2, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(14), idElenaChoque));
            sqlActivos.append(String.format("(15, '%s', 1, 1, true, %d, 1, 7, 10, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(15), idElenaChoque));

            // Edificio 2 - Simón Bolívar (Ambientes 8 a 10), Custodio (Carlos Mendoza,
            // titular UE 4)
            // Activos 16 al 18: Ambiente 8 (Dirección)
            sqlActivos.append(String.format("(16, '%s', 1, 1, true, %d, 1, 8, 2, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(16), idCarlosMendoza));
            sqlActivos.append(String.format("(17, '%s', 1, 1, true, %d, 1, 8, 3, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(17), idCarlosMendoza));
            sqlActivos.append(String.format("(18, '%s', 1, 1, true, %d, 1, 8, 6, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(18), idCarlosMendoza));

            // Activos 19 al 35 (17 pupitres) y 36 (pizarra) en Ambiente 9 (Aula 201)
            for (int i = 19; i <= 35; i++) {
                sqlActivos.append(String.format("(%d, '%s', 1, 1, true, %d, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),\n",
                        i, CodigoPatrimonialGenerator.generarCodigo15Digitos(i), idCarlosMendoza));
            }
            sqlActivos.append(String.format("(36, '%s', 1, 1, true, %d, 1, 9, 5, false, CURRENT_TIMESTAMP, 1),\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(36), idCarlosMendoza));

            // Activos 37 al 51 (15 pupitres) y 52 (pizarra) en Ambiente 10 (Aula 202)
            for (int i = 37; i <= 51; i++) {
                sqlActivos.append(String.format("(%d, '%s', 1, 1, true, %d, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),\n",
                        i, CodigoPatrimonialGenerator.generarCodigo15Digitos(i), idCarlosMendoza));
            }
            sqlActivos.append(String.format("(52, '%s', 1, 1, true, %d, 1, 10, 5, false, CURRENT_TIMESTAMP, 1)\n",
                    CodigoPatrimonialGenerator.generarCodigo15Digitos(52), idCarlosMendoza));

            sqlActivos.append("""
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
                    """);

            jdbcTemplate.execute(sqlActivos.toString());

            // Sincronización explícita de custodio según directores titulares oficiales
            jdbcTemplate.update("UPDATE activos_fijos SET usuario_custodio = ? WHERE id_activo IN (1, 2, 3, 10, 11)",
                    idRamiro);
            jdbcTemplate.update(
                    "UPDATE activos_fijos SET usuario_custodio = ? WHERE id_activo IN (4, 5, 6, 7, 8, 9, 12, 13)",
                    idVictorHugo);
            jdbcTemplate.update("UPDATE activos_fijos SET usuario_custodio = ? WHERE id_activo IN (14, 15)",
                    idElenaChoque);
            jdbcTemplate.update(
                    "UPDATE activos_fijos SET usuario_custodio = ? WHERE id_activo >= 16 AND id_activo <= 52",
                    idCarlosMendoza);

            // Depuración de activos obsoletos mayores a 52 si venían de cargas anteriores
            try {
                jdbcTemplate.execute("DELETE FROM activo_historico WHERE id_activo > 52");
                jdbcTemplate.execute("DELETE FROM detalle_declaracion_activos WHERE id_activo > 52");
                jdbcTemplate.execute("DELETE FROM historial_movimientos WHERE id_activo > 52");
                jdbcTemplate.execute("DELETE FROM activos_fijos WHERE id_activo > 52");
            } catch (Exception ex) {
                log.debug("Aviso en limpieza de activos heredados: {}", ex.getMessage());
            }

            log.info(
                    "Catálogo oficial y activos patrimoniales (52 ítems con código Luhn de 15 dígitos) asegurados con éxito.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar catálogo y activos: {}", e.getMessage());
        }
    }

    private void asegurarCatalogoBienesDonacion() {
        asegurarCatalogoBienesAmpliado(jdbcTemplate);
    }

    static void asegurarCatalogoBienesAmpliado(JdbcTemplate jdbc) {
        try {
            try {
                jdbc.execute(
                        "SELECT setval(pg_get_serial_sequence('catalogo_bienes', 'id_catalogo'), COALESCE((SELECT MAX(id_catalogo) FROM catalogo_bienes), 1), true)");
            } catch (Exception ignored) {
                // Compatible con H2 en entorno de pruebas donde no existe
                // pg_get_serial_sequence
            }

            // Reclasificación idempotente del ítem musical (45140) de Categoría 3
            // (Laboratorio) a Categoría 6 (Educación Musical)
            int reclasificados = jdbc.update(
                    "UPDATE catalogo_bienes SET categoria = 6 WHERE codigo_clasificador = '45140' AND categoria = 3");
            if (reclasificados > 0) {
                log.info(
                        "Catálogo: reclasificado ítem 45140 (Instrumento Musical de Banda Escolar) de categoría 3 a categoría 6.");
            }

            String[][] bienesAmpliados = {
                    // Ampliación inicial de donaciones (IDs 14 al 25)
                    { "43113", "Mesa para Computadora", "1", "3",
                            "Mesa escolar con estructura metálica y bandeja deslizable para teclado" },
                    { "43114", "Armario Metálico de Dos Puertas", "1", "3",
                            "Armario metálico con cerradura para resguardo de material pedagógico" },
                    { "43115", "Vitrina / Librero Escolar", "1", "3",
                            "Mueble de madera y vidrio para biblioteca y archivo de aula" },
                    { "48111", "Computadora Portátil (Laptop)", "2", "3",
                            "Equipo portátil para apoyo docente y prácticas estudiantiles" },
                    { "48121", "Televisor Smart TV 55 Pulgadas", "2", "3",
                            "Pantalla 4K para apoyo audiovisual en aula" },
                    { "48131", "Fotocopiadora Multifuncional", "2", "3",
                            "Equipo de copiado y escaneo de alto rendimiento para dirección y secretaría" },
                    { "48141", "Sistema de Sonido / Parlante Amplificado", "2", "3",
                            "Parlante portátil amplificado con micrófono para actos cívicos" },
                    { "48150", "Router / Switch de Red Institucional", "2", "3",
                            "Equipo de conectividad y distribución de red para laboratorio o dirección" },
                    { "45130", "Kit Educativo de Robótica y Electrónica", "3", "3",
                            "Kit didáctico con microcontroladores y sensores para formación técnica" },
                    { "45140", "Instrumento Musical de Banda Escolar", "6", "3",
                            "Instrumento de percusión o viento para banda estudiantil" },
                    { "43160", "Casillero Metálico Escolar (Locker)", "4", "3",
                            "Locker metálico de múltiples compartimentos con porta candado" },
                    { "43170", "Calefactor / Estufa Eléctrica de Aula", "4", "3",
                            "Equipo térmico de seguridad para aulas en clima frío" },
                    // Categoría 5: Equipamiento Deportivo y Educación Física (IDs 26 al 30)
                    { "45210", "Set de Balones Deportivos", "5", "3",
                            "Balones reglamentarios de fútbol, básquetbol y voleibol para educación física" },
                    { "45220", "Colchoneta de Gimnasia Escolar", "5", "3",
                            "Colchoneta de espuma de alta densidad con forro impermeable" },
                    { "45230", "Tablero y Aro de Básquetbol", "5", "3",
                            "Tablero acrílico o metálico con aro reglamentario para cancha escolar" },
                    { "45240", "Mesa de Tenis de Mesa (Ping-Pong)", "5", "3",
                            "Mesa plegable reglamentaria con red para prácticas deportivas" },
                    { "45250", "Arco y Red Deportiva Multiuso", "5", "3",
                            "Estructura metálica portátil con red para futsal o voleibol" },
                    // Categoría 6: Equipamiento de Educación Musical (IDs 31 al 33)
                    { "45310", "Teclado / Órgano Electrónico Escolar", "6", "3",
                            "Teclado musical de 61 teclas para enseñanza de educación musical" },
                    { "45320", "Guitarra Acústica Pedagógica", "6", "3",
                            "Guitarra clásica de estudio para clases de música escolar" },
                    { "45330", "Set de Instrumentos Folklóricos", "6", "3",
                            "Conjunto de instrumentos tradicionales (zampoña, quena, bombo) para aula" },
                    // Categoría 7: Juegos y Material Didáctico (IDs 34 al 37)
                    { "45410", "Set de Rompecabezas Educativos", "7", "1",
                            "Colección de rompecabezas pedagógicos para nivel inicial y primaria" },
                    { "45420", "Juego de Bloques Lógicos y Construcción", "7", "1",
                            "Kit didáctico de encaje y geometría para razonamiento lógico" },
                    { "45430", "Tablero y Piezas de Ajedrez Escolar", "7", "2",
                            "Set de ajedrez educativo para desarrollo de pensamiento estratégico" },
                    { "45440", "Ábaco y Kit de Psicomotricidad Inicial", "7", "1",
                            "Material manipulativo de conteo y motricidad fina para aula" }
            };

            for (String[] bien : bienesAmpliados) {
                Integer count = jdbc.queryForObject(
                        "SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = ? OR LOWER(TRIM(nombre_bien)) = LOWER(?)",
                        Integer.class,
                        bien[0], bien[1].trim());
                if (count == null || count == 0) {
                    jdbc.update(
                            """
                                        INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                                        VALUES (?, ?, ?, ?, ?, false, CURRENT_TIMESTAMP, 1)
                                    """,
                            bien[0], bien[1], Integer.parseInt(bien[2]), Integer.parseInt(bien[3]), bien[4]);
                    log.info("Catálogo ampliado: registrado bien clasificador {} - {}", bien[0], bien[1]);
                }
            }
            log.info("Carga idempotente de catálogo ampliado de bienes (37 ítems en categorías 1..7) completada.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar catálogo ampliado de bienes: {}", e.getMessage());
        }
    }

    /**
     * Sincronización oficial del Catálogo de Bienes al Clasificador Presupuestario MEFP 2026.
     * Estándar: Partida-Auxiliar VSIAF (43xxx-yy).
     * Actualiza registros preexistentes preservando sus id_catalogo para integridad con activos_fijos.
     * Inserta los nuevos ítems de forma estrictamente idempotente.
     */
    public static void sincronizarCatalogoMefp2026(JdbcTemplate jdbc) {
        try {
            log.info("Iniciando sincronización oficial del Catálogo de Bienes al Clasificador Presupuestario MEFP 2026...");

            // 1. Asegurar categorías 1..7 en conceptos (Grupo 6)
            asegurarCategoriasBienesConceptos(jdbc);

            // 2. Mapeo y actualización de ítems existentes (1..37) al estándar Partida-Auxiliar VSIAF (43xxx-yy)
            // Preservando estrictamente id_catalogo (1..37) para integridad referencial
            Object[][] itemsExistentesMefp = {
                { 1, "43110-01", "Pupitre Unipersonal Metálico", 1, 3, "Mobiliario escolar con estructura de tubo de acero y tablero melamínico", "43110" },
                { 2, "43110-03", "Escritorio de Docente", 1, 3, "Escritorio pedagógico de 3 cajones con cerradura y acabado poliuretano", "43111" },
                { 3, "43110-02", "Silla Escolar Ergonómica", 1, 2, "Silla escolar apilable con estructura reforzada anatómica", "43120" },
                { 4, "43110-04", "Mesa Bipersonal Escolar", 1, 2, "Mesa pedagógica bipersonal escolar para trabajo colaborativo", "43112" },
                { 5, "43110-05", "Pizarra Acrílica Mural", 1, 3, "Pizarra magnética blanca para marcador al agua 2.40x1.20m", "49110" },
                { 6, "43120-01", "Computadora de Escritorio Completa", 2, 3, "Equipo de cómputo Core i7 con 16GB RAM y monitor de 22 pulgadas", "48110" },
                { 7, "43120-03", "Proyector Multimedia (Data Show)", 2, 3, "Proyector multimedia interactivo alta resolución HDMI", "48120" },
                { 8, "43120-04", "Impresora Multifuncional", 2, 3, "Impresora multifuncional de alta capacidad con escáner dúplex", "48130" },
                { 9, "43400-01", "Microscopio Binocular Óptico", 4, 3, "Microscopio biológico profesional 1000x para docencia experimental", "45110" },
                { 10, "43110-06", "Estante Metálico de Biblioteca", 1, 3, "Estante metálico de 5 niveles reforzado para kárdex, biblioteca y archivo institucional", "43130" },
                { 11, "43120-07", "Pizarra Interactiva Táctil Smart", 2, 3, "Pantalla interactiva táctil 65 pulgadas 4K con software pedagógico", "48140" },
                { 12, "43400-02", "Balanza Analítica de Laboratorio", 4, 3, "Balanza digital de precisión 0.01g para laboratorio de ciencias y química", "45120" },
                { 13, "43700-04", "Torno y Cortadora de Banco", 3, 3, "Maquinaria de carpintería y enseres para formación técnica tecnológica", "43150" },
                { 14, "43110-10", "Mesa para Computadora", 1, 3, "Mesa escolar con estructura metálica y bandeja deslizable para teclado", "43113" },
                { 15, "43110-07", "Armario Metálico de Seguridad", 1, 3, "Armario metálico reforzado con cerradura para resguardo de material pedagógico y seguridad", "43114" },
                { 16, "43110-11", "Vitrina / Librero Escolar", 1, 3, "Mueble de madera y vidrio para biblioteca y archivo de aula", "43115" },
                { 17, "43120-02", "Computadora Portátil (Laptop)", 2, 3, "Equipo portátil para apoyo docente y prácticas estudiantiles", "48111" },
                { 18, "43500-02", "Televisor Institucional LED", 2, 3, "Pantalla 4K para apoyo audiovisual en aula", "48121" },
                { 19, "43120-08", "Fotocopiadora Multifuncional", 2, 3, "Equipo de copiado y escaneo de alto rendimiento para dirección y secretaría", "48131" },
                { 20, "43500-01", "Equipo de Sonido y Amplificación", 2, 3, "Sistema de sonido y parlante amplificado portátil con micrófono para actos cívicos", "48141" },
                { 21, "43120-05", "Switch / Router de Red Institucional", 2, 3, "Equipo de conectividad y distribución de red para laboratorio o dirección", "48150" },
                { 22, "43600-05", "Kit Educativo de Robótica y Electrónica", 3, 3, "Kit didáctico con microcontroladores y sensores para formación técnica", "45130" },
                { 23, "43600-01", "Instrumento Musical de Banda Escolar", 6, 3, "Instrumento de percusión o viento para banda estudiantil", "45140" },
                { 24, "43110-12", "Casillero Metálico Escolar (Locker)", 1, 3, "Locker metálico de múltiples compartimentos con porta candado", "43160" },
                { 25, "43700-05", "Calefactor / Estufa Eléctrica de Aula", 3, 3, "Equipo térmico de seguridad para aulas en clima frío", "43170" },
                { 26, "43600-06", "Set de Balones Deportivos", 5, 3, "Balones reglamentarios de fútbol, básquetbol y voleibol para educación física", "45210" },
                { 27, "43600-07", "Colchoneta de Gimnasia Escolar", 5, 3, "Colchoneta de espuma de alta densidad con forro impermeable", "45220" },
                { 28, "43600-02", "Tablero y Aro de Baloncesto", 5, 3, "Tablero acrílico o metálico con aro reglamentario para cancha escolar", "45230" },
                { 29, "43600-08", "Mesa de Tenis de Mesa (Ping-Pong)", 5, 3, "Mesa plegable reglamentaria con red para prácticas deportivas", "45240" },
                { 30, "43600-03", "Arco Metálico de Futsal / Deporte", 5, 3, "Estructura metálica portátil con red para futsal o voleibol", "45250" },
                { 31, "43600-09", "Teclado / Órgano Electrónico Escolar", 6, 3, "Teclado musical de 61 teclas para enseñanza de educación musical", "45310" },
                { 32, "43600-10", "Guitarra Acústica Pedagógica", 6, 3, "Guitarra clásica de estudio para clases de música escolar", "45320" },
                { 33, "43600-11", "Set de Instrumentos Folklóricos", 6, 3, "Conjunto de instrumentos tradicionales (zampoña, quena, bombo) para aula", "45330" },
                { 34, "43600-12", "Set de Rompecabezas Educativos", 7, 1, "Colección de rompecabezas pedagógicos para nivel inicial y primaria", "45410" },
                { 35, "43600-13", "Juego de Bloques Lógicos y Construcción", 7, 1, "Kit didáctico de encaje y geometría para razonamiento lógico", "45420" },
                { 36, "43600-14", "Tablero y Piezas de Ajedrez Escolar", 7, 2, "Set de ajedrez educativo para desarrollo de pensamiento estratégico", "45430" },
                { 37, "43600-15", "Ábaco y Kit de Psicomotricidad Inicial", 7, 1, "Material manipulativo de conteo y motricidad fina para aula", "45440" }
            };

            for (Object[] row : itemsExistentesMefp) {
                int idCatalogo = (int) row[0];
                String codigoMefp = (String) row[1];
                String nombreBien = (String) row[2];
                int categoria = (int) row[3];
                int nivel = (int) row[4];
                String desc = (String) row[5];
                String codigoPrevio = (String) row[6];

                jdbc.update("""
                    UPDATE catalogo_bienes
                    SET codigo_clasificador = ?,
                        nombre_bien = ?,
                        categoria = ?,
                        nivel_recomendado = ?,
                        descripcion = ?
                    WHERE (id_catalogo = ? OR codigo_clasificador = ?)
                      AND (codigo_clasificador != ? OR categoria != ? OR nombre_bien != ?)
                """, codigoMefp, nombreBien, categoria, nivel, desc, idCatalogo, codigoPrevio, codigoMefp, categoria, nombreBien);
            }

            // 3. Inserción idempotente de nuevos ítems MEFP 2026 (11 ítems)
            Object[][] nuevosItemsMefp = {
                { "43110-08", "Archivador Metálico de 4 Gavetas", 1, 3, "Archivador de oficina metálico de 4 gavetas con cerradura central" },
                { "43110-09", "Silla Giratoria de Oficina", 1, 3, "Silla ejecutiva ergonómica giratoria con regulación de altura neumática" },
                { "43120-06", "Estabilizador / UPS de Respaldo", 2, 3, "Sistema de alimentación ininterrumpida UPS y estabilizador para servidores o cómputo" },
                { "43400-03", "Kit de Laboratorio de Física y Química", 4, 3, "Conjunto instrumental pedagógico para experimentación de física y química" },
                { "43400-04", "Botiquín Metálico de Primeros Auxilios", 4, 3, "Gabinete metálico esmaltado de primeros auxilios con cerradura" },
                { "43500-03", "Sistema de Micrófonos Inalámbricos", 2, 3, "Set de micrófonos inalámbricos VHF/UHF para actos cívicos y auditorios" },
                { "43500-04", "Megáfono Portátil Institucional", 2, 3, "Megáfono recargable de alta potencia con sirena para evacuación y patio escolar" },
                { "43600-04", "Globo Terráqueo y Material Didáctico Permanente", 7, 2, "Globo terráqueo político-físico y material didáctico permanente de geografía" },
                { "43700-01", "Bomba de Agua Eléctrica", 3, 3, "Bomba centrífuga eléctrica para impulsión de agua y sistema hidroneumático de la U.E." },
                { "43700-02", "Equipo de Limpieza / Aspiradora Industrial", 3, 3, "Aspiradora y sopladora industrial para mantenimiento y limpieza profunda de infraestructura" },
                { "43700-03", "Escalera Metálica de Mantenimiento", 3, 3, "Escalera extensible de aluminio reforzada para labores de mantenimiento escolar" }
            };

            for (Object[] row : nuevosItemsMefp) {
                String cod = (String) row[0];
                String nom = (String) row[1];
                int cat = (int) row[2];
                int niv = (int) row[3];
                String desc = (String) row[4];

                Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM catalogo_bienes WHERE codigo_clasificador = ? OR LOWER(TRIM(nombre_bien)) = LOWER(?)",
                    Integer.class, cod, nom.trim()
                );
                if (count == null || count == 0) {
                    jdbc.update("""
                        INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
                        VALUES (?, ?, ?, ?, ?, false, CURRENT_TIMESTAMP, 1)
                    """, cod, nom, cat, niv, desc);
                    log.info("Catálogo MEFP 2026: registrado nuevo bien {} - {}", cod, nom);
                }
            }

            try {
                jdbc.execute(
                    "SELECT setval(pg_get_serial_sequence('catalogo_bienes', 'id_catalogo'), COALESCE((SELECT MAX(id_catalogo) FROM catalogo_bienes), 1), true)");
            } catch (Exception ignored) {
                // Compatible con H2 en entorno de pruebas
            }

            log.info("Sincronización oficial del Catálogo de Bienes al Clasificador Presupuestario MEFP 2026 completada con éxito.");
        } catch (Exception e) {
            log.warn("Aviso al sincronizar catálogo MEFP 2026: {}", e.getMessage());
        }
    }

    private void asegurarDotacionesSemilla() {
        try {
            log.info("Asegurando trámites de dotación escolar semilla coherentes...");
            String sqlDotaciones = """
                        INSERT INTO solicitudes_dotacion (
                            id_solicitud_dotacion, id_ue, id_catalogo, tipo_origen, descripcion_pedido,
                            justificacion, cantidad, saldo_al_solicitar, estado_flujo, fecha_solicitud,
                            fecha_derivacion, usuario_solicitante, usuario_director, usuario_dir_educacion, usuario_ubm
                        ) VALUES
                        -- Dotación 1: Solicitud del Director Ramiro Quispe para UE 1 (Derivada a UBM)
                        (1, 1, 1, 1, 'Dotación de 50 pupitres unipersonales para mitigación de déficit crítico',
                         'Déficit severo por incremento de matrícula en secundaria primer grado',
                         50, -410, 2, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '2 days',
                         7, 7, 3, 1),
                        -- Dotación 2: De Oficio DME por Miriam Flores para UE 2 (Borrador / Solicitado)
                        (2, 2, 2, 2, 'Dotación de oficio por DME: 10 escritorios para aulas pedagógicas',
                         'Asignación programada en el Plan Operativo Anual (POA) de la DME',
                         10, -410, 1, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL,
                         3, 4, 3, NULL)
                        ON CONFLICT (id_solicitud_dotacion) DO UPDATE SET
                            id_ue = EXCLUDED.id_ue,
                            id_catalogo = EXCLUDED.id_catalogo,
                            tipo_origen = EXCLUDED.tipo_origen,
                            descripcion_pedido = EXCLUDED.descripcion_pedido,
                            justificacion = EXCLUDED.justificacion,
                            cantidad = EXCLUDED.cantidad,
                            saldo_al_solicitar = EXCLUDED.saldo_al_solicitar,
                            estado_flujo = EXCLUDED.estado_flujo,
                            fecha_solicitud = EXCLUDED.fecha_solicitud,
                            fecha_derivacion = EXCLUDED.fecha_derivacion,
                            usuario_solicitante = EXCLUDED.usuario_solicitante,
                            usuario_director = EXCLUDED.usuario_director,
                            usuario_dir_educacion = EXCLUDED.usuario_dir_educacion,
                            usuario_ubm = EXCLUDED.usuario_ubm;
                    """;
            jdbcTemplate.execute(sqlDotaciones);
            log.info("Trámites de dotación semilla asegurados exitosamente (1 Solicitud Director, 1 De Oficio DME).");
        } catch (Exception e) {
            log.warn("Aviso al sembrar dotaciones: {}", e.getMessage());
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
                        (1, '550e8400-e29b-41d4-a716-446655440001', 1, 10, CURRENT_TIMESTAMP - INTERVAL '5 days', false,
                         decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), NULL, NULL,
                         1, 7, 1, 2026, 1,
                         'Cierre anual preliminar generado por Dirección. Pendiente de firma y sello físico.', NULL, 8, 2, 1),
                        (2, '550e8400-e29b-41d4-a716-446655440002', 1, 10, CURRENT_TIMESTAMP - INTERVAL '2 days', true,
                         decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'),
                         CURRENT_TIMESTAMP - INTERVAL '1 days',
                         1, 7, 1, 2026, 3,
                         'Acta y declaración jurada firmada y sellada por Dirección de la UE Copacabana C Secundaria. Remitida a la UBM para consolidación patrimonial.', NULL, 9, 1, 0),
                        (3, '550e8400-e29b-41d4-a716-446655440003', 1, 12, CURRENT_TIMESTAMP - INTERVAL '60 days', true,
                         decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'),
                         CURRENT_TIMESTAMP - INTERVAL '58 days',
                         2, 9, 4, 2025, 4,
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
                        (10, 3, 1, true, 16),
                        (11, 3, 1, true, 17),
                        (12, 3, 1, true, 18),
                        (13, 3, 1, true, 19)
                        ON CONFLICT (id_detalle_declaracion) DO NOTHING;
                    """;
            jdbcTemplate.execute(sqlDetalles);

            log.info("Declaraciones juradas semilla aseguradas.");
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
                        (4, 7, 'CREACION', 'solicitudes_dotacion', 1,
                         'Solicitud de dotación escolar por incremento de alumnado remitida a la DME.',
                         '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440013', CURRENT_TIMESTAMP - INTERVAL '7 days'),
                        (5, 3, 'DERIVACION_UBM', 'solicitudes_dotacion', 1,
                         'Derivación formal de solicitud de dotación #1 hacia la Unidad de Bienes Municipales (UBM).',
                         '192.168.1.25', NULL, '550e8400-e29b-41d4-a716-446655440014', CURRENT_TIMESTAMP - INTERVAL '6 days'),
                        (6, 5, 'TRASLADO_AULA', 'historial_movimientos', 6,
                         'Solicitud de traslado de mobiliario pedagógico desde Dirección hacia Aula 101.',
                         '192.168.2.18', '-16.4956,-68.1189', '550e8400-e29b-41d4-a716-446655440015', CURRENT_TIMESTAMP - INTERVAL '5 days'),
                        (7, 7, 'TRASLADO_AULA', 'historial_movimientos', 6,
                         'Visto Bueno directivo confirmando traslado interno de silla ergonómica.',
                         '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440016', CURRENT_TIMESTAMP - INTERVAL '4 days'),
                        (8, 6, 'REPORTE_DANO', 'historial_movimientos', 4,
                         'Reporte de daño severo en pizarra acrílica (rajadura y deformación de marco).',
                         '192.168.2.22', '-16.4957,-68.1191', '550e8400-e29b-41d4-a716-446655440017', CURRENT_TIMESTAMP - INTERVAL '3 days'),
                        (9, 7, 'DERIVACION_BAJA', 'historial_movimientos', 4,
                         'Derivación directiva de solicitud de baja a la UBM para dictamen técnico.',
                         '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440018', CURRENT_TIMESTAMP - INTERVAL '2 days'),
                        (10, 1, 'RESOLUCION_UBM', 'activos_fijos', 11,
                         'Emisión de Resolución Administrativa UBM RES-UBM-BAJA-2026-001 autorizando baja definitiva de estante metálico.',
                         '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440019', CURRENT_TIMESTAMP - INTERVAL '36 hours'),
                        (11, 4, 'INICIO_RELEVO', 'relevos_custodia', 1,
                         'Apertura de proceso de Relevo de Custodia Directiva por cambio de titularidad en UE Copacabana C Secundaria.',
                         '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440020', CURRENT_TIMESTAMP - INTERVAL '24 hours'),
                        (12, 7, 'CIERRE_GESTION', 'declaraciones_juradas', 1,
                         'Emisión de Declaración Jurada Anual de Cierre Fiscal 2026 con balance de 10 activos.',
                         '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440001', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
                        (13, 1, 'HOMOLOGACION_CIERRE', 'declaraciones_juradas', 3,
                         'Homologación definitiva y archivo formal de cierre anual gestión 2025 UE Simón Bolívar Central.',
                         '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440003', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
                        (14, 6, 'INSPECCION_FISICA', 'historial_movimientos', 1,
                         'Auditoría física in situ con geocerca perimetral PostGIS en Aula 101.',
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
            log.info("Bitácora de auditoría sembrada con 14 registros representativos.");
        } catch (Exception e) {
            log.warn("Aviso al asegurar bitácora de auditoría: {}", e.getMessage());
        }
    }

    private void verificarYRepararUsuarios() {
        // [CI, Nombres, Apellidos, Rol, idUe]
        String[][] seeds = {
                { "1000001", "Gonzalo", "Alarcón Quiroga", "1", null },
                { "2000002", "Marcelo", "Vargas Luna", "2", null },
                { "3000003", "Miriam", "Flores Salcedo", "3", null },
                { "4000004", "Víctor Hugo", "Morales Mamani", "4", "2" },
                { "5000005", "Sonia", "Quispe Condori", "5", "1" },
                { "6000006", "Raúl", "Choque Huanca", "6", "1" },
                { "4000007", "Ramiro", "Quispe Mamani", "4", "1" },
                { "4000008", "Elena", "Choque Flores", "4", "3" },
                { "4000009", "Carlos", "Mendoza Aliaga", "4", "4" }
        };

        String rawPass = PoliticaContrasena.CONTRASENA_POR_DEFECTO;

        for (String[] seed : seeds) {
            String ci = seed[0];
            String nombres = seed[1];
            String apellidos = seed[2];
            int rol = Integer.parseInt(seed[3]);
            Integer idUe = seed[4] != null ? Integer.parseInt(seed[4]) : null;

            Optional<Usuario> opt = usuarioRepository.findByCarnetIdentidad(ci);
            if (opt.isPresent()) {
                Usuario u = opt.get();
                boolean passValido = u.getContrasenaHash() != null
                        && passwordEncoder.matches(rawPass, u.getContrasenaHash());
                boolean activo = Boolean.FALSE.equals(u.getMarcaBaja());
                boolean rolValido = u.getRol() != null && u.getRol() == rol;

                if (!passValido || !activo || !rolValido) {
                    u.setContrasenaHash(passwordEncoder.encode(rawPass));
                    u.setMarcaBaja(false);
                    u.setRol(rol);
                    if (idUe != null) {
                        unidadEducativaRepository.findById(idUe).ifPresent(u::setUnidadEducativa);
                    }
                    usuarioRepository.save(u);
                    log.info("Usuario CI {} ({}) actualizado (rol: {}, activo: true, hash BCrypt verificado).", ci,
                            nombres, rol);
                } else {
                    log.info("Usuario CI {} ({}) verificado correctamente con rol {} y hash BCrypt válido.", ci,
                            nombres, rol);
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
                log.info("Usuario CI {} ({}) creado exitosamente con rol {} y contraseña por defecto '{}'.", ci, nombres, rol, rawPass);
            }
        }

        try {
            Optional<Usuario> victorHugo = usuarioRepository.findByCarnetIdentidad("4000004");
            Optional<Usuario> ramiro = usuarioRepository.findByCarnetIdentidad("4000007");
            Optional<Usuario> elenaChoque = usuarioRepository.findByCarnetIdentidad("4000008");
            Optional<Usuario> carlosMendoza = usuarioRepository.findByCarnetIdentidad("4000009");

            // Sincronización estricta 1-a-1 de Titularidad Actual:
            // UE 1 -> Ramiro Quispe (ID 7, entrante y titular)
            // UE 2 -> Víctor Hugo Morales (ID 4, titular UE 2, saliente en UE 1)
            // UE 3 -> Elena Choque (ID 8, titular UE 3)
            // UE 4 -> Carlos Mendoza (ID 9, titular UE 4)
            if (ramiro.isPresent()) {
                jdbcTemplate.update(
                        "UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 1",
                        ramiro.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 1 WHERE id_usuario = ?", ramiro.get().getIdUsuario());
            }
            if (victorHugo.isPresent()) {
                jdbcTemplate.update(
                        "UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 2",
                        victorHugo.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 2 WHERE id_usuario = ?",
                        victorHugo.get().getIdUsuario());
            }
            if (elenaChoque.isPresent()) {
                jdbcTemplate.update(
                        "UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 3",
                        elenaChoque.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 3 WHERE id_usuario = ?",
                        elenaChoque.get().getIdUsuario());
            }
            if (carlosMendoza.isPresent()) {
                jdbcTemplate.update(
                        "UPDATE unidades_educativas SET usuario_director_titular_actual = ? WHERE id_ue = 4",
                        carlosMendoza.get().getIdUsuario());
                jdbcTemplate.update("UPDATE usuarios SET id_ue = 4 WHERE id_usuario = ?",
                        carlosMendoza.get().getIdUsuario());
            }

            // Escenario oficial de Relevo de Custodia Abierto (Doble Jurisdicción)
            // UE 1: Saliente = Víctor Hugo Morales (4), Entrante = Ramiro Quispe (7)
            // Estado: PENDIENTE_FIRMA, Tipo Alcance: 3 (Total Predio, porque UE 1 es
            // responsable de Copacabana)
            if (victorHugo.isPresent() && ramiro.isPresent()) {
                jdbcTemplate.update(
                        """
                                    INSERT INTO relevos_custodia (
                                        id_relevo, id_ue, id_director_saliente, id_director_entrante,
                                        estado_relevo, tipo_alcance, fecha_inicio_proceso, fecha_limite_estimada
                                    ) VALUES (
                                        1, 1, ?, ?,
                                        'PENDIENTE_FIRMA', 3, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP + INTERVAL '87 days'
                                    )
                                    ON CONFLICT (id_relevo) DO UPDATE SET
                                        id_ue = EXCLUDED.id_ue,
                                        id_director_saliente = EXCLUDED.id_director_saliente,
                                        id_director_entrante = EXCLUDED.id_director_entrante,
                                        estado_relevo = EXCLUDED.estado_relevo,
                                        tipo_alcance = EXCLUDED.tipo_alcance,
                                        fecha_inicio_proceso = EXCLUDED.fecha_inicio_proceso,
                                        fecha_limite_estimada = EXCLUDED.fecha_limite_estimada;
                                """,
                        victorHugo.get().getIdUsuario(), ramiro.get().getIdUsuario());
                log.info(
                        "Expediente maestro de Relevo de Custodia semilla asegurado en relevos_custodia (Víctor Hugo saliente en UE 1, Ramiro entrante/titular).");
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
                        log.info("Documento PDF oficial generado para Declaración Jurada ID: {}",
                                dec.getIdDeclaracion());
                    }
                } catch (Exception ex) {
                    log.warn("No se pudo generar PDF para declaración ID {}: {}", dec.getIdDeclaracion(),
                            ex.getMessage());
                }
            }

            // 2. Historial de Movimientos (Movimiento 5: Resolución de Baja Definitiva)
            historialMovimientoRepository.findById(5).ifPresent(mov -> {
                try {
                    byte[] pdfMov = generadorPdfService.generarPdfActaMovimiento(mov);
                    if (pdfMov != null && pdfMov.length > 500) {
                        mov.setDocumentoRespaldoSellado(pdfMov);
                        mov.setEstaSellado(true);
                        historialMovimientoRepository.save(mov);
                        log.info("Acta oficial PDF de movimiento generada para Movimiento ID: 5");
                    }
                } catch (Exception ex) {
                    log.warn("No se pudo generar PDF para movimiento ID 5: {}", ex.getMessage());
                }
            });

            // 3. Relevo de Custodia en Etapa 2
            historialMovimientoRepository.findById(2).ifPresent(mov -> {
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
                        log.info("Acta oficial PDF de relevo generada para Movimiento ID: 2");
                    }
                } catch (Exception ex) {
                    log.warn("No se pudo generar PDF para relevo ID 2: {}", ex.getMessage());
                }
            });
        } catch (Exception e) {
            log.warn("Aviso en generación de PDFs para datos semilla: {}", e.getMessage());
        }
    }

    private void reconciliarSecuenciasPostgresql() {
        try {
            log.info("Reconciliando secuencias SERIAL e IDENTITY de PostgreSQL para todas las tablas...");

            // 1. Reconciliación explícita tabla por tabla para las 24 entidades del sistema
            String[] tablasConPk = {
                    "conceptos:concepto_id",
                    "notificaciones:id_notificacion",
                    "subalcaldias:id_subalcaldia",
                    "distritos_municipales:id_distrito",
                    "sie_infraestructura:id_sie_infraestructura",
                    "unidades_educativas:id_ue",
                    "ambientes:id_ambiente",
                    "usuarios:id_usuario",
                    "bitacora_auditoria:id_log",
                    "catalogo_bienes:id_catalogo",
                    "activos_fijos:id_activo",
                    "solicitudes_dotacion:id_solicitud_dotacion",
                    "solicitudes_incorporacion:id_solicitud_inc",
                    "detalle_activos_incorporacion:id_detalle_inc",
                    "registro_historico_custodio:id_historico_custodio",
                    "registro_historico_activo:id_historico_activo",
                    "codigos_antiguos_activo:id_codigo_antiguo",
                    "activo_historico:id_activo_historico",
                    "historial_movimientos:id_movimiento",
                    "transferencias_custodia:id_transferencia",
                    "documentos_adjuntos_tramite:id_adjunto",
                    "relevos_custodia:id_relevo",
                    "historial_asignacion_directores:id_historial_asignacion",
                    "declaraciones_juradas:id_declaracion",
                    "detalle_declaracion_activos:id_detalle_declaracion"
            };

            for (String par : tablasConPk) {
                String[] partes = par.split(":");
                String tabla = partes[0];
                String columna = partes[1];
                try {
                    String sql = String.format(
                            "SELECT setval(pg_get_serial_sequence('%s', '%s'), COALESCE((SELECT MAX(%s) FROM %s), 1), true)",
                            tabla, columna, columna, tabla);
                    jdbcTemplate.execute(sql);
                } catch (Exception ex) {
                    log.debug("Aviso al calibrar secuencia explícita para {}.{}: {}", tabla, columna, ex.getMessage());
                }
            }

            // 2. Bloque PL/pgSQL dinámico universal para asegurar cualquier secuencia
            // restante en el esquema public
            jdbcTemplate.execute(
                    """
                                DO $$
                                DECLARE
                                    r RECORD;
                                    seq_name TEXT;
                                    max_id BIGINT;
                                BEGIN
                                    FOR r IN (
                                        SELECT table_name, column_name
                                        FROM information_schema.columns
                                        WHERE table_schema = 'public'
                                          AND (column_default LIKE 'nextval(%' OR is_identity = 'YES')
                                    ) LOOP
                                        BEGIN
                                            seq_name := pg_get_serial_sequence(r.table_name, r.column_name);
                                            IF seq_name IS NOT NULL THEN
                                                EXECUTE format('SELECT COALESCE(MAX(%I), 1) FROM %I', r.column_name, r.table_name) INTO max_id;
                                                EXECUTE format('SELECT setval(%L, %s, true)', seq_name, max_id);
                                            END IF;
                                        EXCEPTION WHEN OTHERS THEN
                                            -- Continuar si alguna tabla está bloqueada o en transición
                                        END;
                                    END LOOP;
                                END $$;
                            """);

            log.info("Secuencias de PostgreSQL reconciliadas exitosamente por encima del MAX(id) en todas las tablas.");
        } catch (Exception e) {
            log.warn("Aviso en reconciliación general de secuencias: {}", e.getMessage());
        }
    }
}
