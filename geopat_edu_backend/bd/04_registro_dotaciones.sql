-- =============================================================================
-- PROYECTO DE GRADO - GEOPAT-EDU
-- Migración: Registro y Trazabilidad Integral de Dotaciones Escolares (HU-14)
-- Archivo: 04_registro_dotaciones.sql
-- =============================================================================

-- 1. Sembrado de Grupo 16 en conceptos (Tipos de Origen de Dotación)
-- Replica el patrón del Grupo 15 (sin cabecera 0, códigos 1 y 2 directos)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
VALUES
(79, 16, 1, 'Solicitud del Director', false, CURRENT_TIMESTAMP, 1),
(80, 16, 2, 'De Oficio (DME)', false, CURRENT_TIMESTAMP, 1)
ON CONFLICT (concepto_id) DO UPDATE SET
    grupo_id = EXCLUDED.grupo_id,
    codigo = EXCLUDED.codigo,
    descripcion = EXCLUDED.descripcion,
    marca_baja = false;

SELECT setval(pg_get_serial_sequence('conceptos', 'concepto_id'), COALESCE((SELECT MAX(concepto_id) FROM conceptos), 80), true);

-- 2. Modificaciones a la tabla solicitudes_dotacion
-- 2.1 Bien del catálogo solicitado
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS id_catalogo integer NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_solicitudes_dotacion_catalogo'
    ) THEN
        ALTER TABLE solicitudes_dotacion
            ADD CONSTRAINT fk_solicitudes_dotacion_catalogo
            FOREIGN KEY (id_catalogo) REFERENCES catalogo_bienes(id_catalogo);
    END IF;
END $$;

-- 2.2 Canal u origen del trámite (1 = Solicitud del Director, 2 = De Oficio DME)
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS tipo_origen integer NOT NULL DEFAULT 1;

-- 2.3 Usuario solicitante que inicia el trámite
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS usuario_solicitante integer NULL;

-- Copiar usuario_director a usuario_solicitante en registros preexistentes
UPDATE solicitudes_dotacion
SET usuario_solicitante = COALESCE(usuario_director, 1)
WHERE usuario_solicitante IS NULL;

ALTER TABLE solicitudes_dotacion
    ALTER COLUMN usuario_solicitante SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_solicitudes_dotacion_usuario_solicitante'
    ) THEN
        ALTER TABLE solicitudes_dotacion
            ADD CONSTRAINT fk_solicitudes_dotacion_usuario_solicitante
            FOREIGN KEY (usuario_solicitante) REFERENCES usuarios(id_usuario);
    END IF;
END $$;

-- 2.4 Justificación técnica o pedido detallado
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS justificacion text NULL;

-- 2.5 Saldo del semáforo al momento de registrar la solicitud
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS saldo_al_solicitar integer NULL;

-- 2.6 Fechas de etapas del flujo
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS fecha_derivacion timestamp NULL;

ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS fecha_dictamen timestamp NULL;

ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS fecha_recepcion timestamp NULL;

-- 2.7 Motivo formal del dictamen o rechazo
ALTER TABLE solicitudes_dotacion
    ADD COLUMN IF NOT EXISTS motivo_dictamen text NULL;

-- 2.8 Claves foráneas a usuarios para directores, educación y UBM
DO $$
BEGIN
    -- Permitir que usuario_director sea nullable para oficios sin director titular histórico
    ALTER TABLE solicitudes_dotacion ALTER COLUMN usuario_director DROP NOT NULL;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_solicitudes_dotacion_usuario_director') THEN
        ALTER TABLE solicitudes_dotacion
            ADD CONSTRAINT fk_solicitudes_dotacion_usuario_director
            FOREIGN KEY (usuario_director) REFERENCES usuarios(id_usuario);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_solicitudes_dotacion_usuario_dir_educacion') THEN
        ALTER TABLE solicitudes_dotacion
            ADD CONSTRAINT fk_solicitudes_dotacion_usuario_dir_educacion
            FOREIGN KEY (usuario_dir_educacion) REFERENCES usuarios(id_usuario);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_solicitudes_dotacion_usuario_ubm') THEN
        ALTER TABLE solicitudes_dotacion
            ADD CONSTRAINT fk_solicitudes_dotacion_usuario_ubm
            FOREIGN KEY (usuario_ubm) REFERENCES usuarios(id_usuario);
    END IF;
END $$;

-- 3. Modificaciones a la tabla activos_fijos
-- Vincular activos creados por dotación para conciliar lo pedido con lo entregado
ALTER TABLE activos_fijos
    ADD COLUMN IF NOT EXISTS id_solicitud_dotacion integer NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_activos_fijos_solicitud_dotacion'
    ) THEN
        ALTER TABLE activos_fijos
            ADD CONSTRAINT fk_activos_fijos_solicitud_dotacion
            FOREIGN KEY (id_solicitud_dotacion) REFERENCES solicitudes_dotacion(id_solicitud_dotacion);
    END IF;
END $$;
