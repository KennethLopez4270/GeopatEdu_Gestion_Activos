-- =============================================================================
-- PROYECTO DE GRADO - GEOPAT-EDU
-- Migración: Responsable de Bienes Compartidos y Actas por Alcance
-- Archivo: 03_migracion_responsable_compartidos.sql
-- =============================================================================

-- 1. Agregar columna id_ue_responsable en sie_infraestructura
ALTER TABLE sie_infraestructura
    ADD COLUMN IF NOT EXISTS id_ue_responsable integer NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'fk_sie_infraestructura_ue_responsable'
    ) THEN
        ALTER TABLE sie_infraestructura
            ADD CONSTRAINT fk_sie_infraestructura_ue_responsable
            FOREIGN KEY (id_ue_responsable) REFERENCES unidades_educativas(id_ue);
    END IF;
END $$;

-- 2. Agregar columna tipo_alcance en declaraciones_juradas y relevos_custodia
-- Valores de tipo_alcance: 1 = Solo Exclusivos, 2 = Solo Compartidos, 3 = Completa
ALTER TABLE declaraciones_juradas
    ADD COLUMN IF NOT EXISTS tipo_alcance integer NOT NULL DEFAULT 1;

ALTER TABLE relevos_custodia
    ADD COLUMN IF NOT EXISTS tipo_alcance integer NOT NULL DEFAULT 1;

-- 3. Sembrado de grupo 15 en conceptos (Tipos de Alcance de Acta y Relevo)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
VALUES
(75, 15, 1, 'Solo Exclusivos', false, CURRENT_TIMESTAMP, 1),
(76, 15, 2, 'Solo Compartidos', false, CURRENT_TIMESTAMP, 1),
(77, 15, 3, 'Completa', false, CURRENT_TIMESTAMP, 1)
ON CONFLICT (concepto_id) DO UPDATE SET
    grupo_id = EXCLUDED.grupo_id,
    codigo = EXCLUDED.codigo,
    descripcion = EXCLUDED.descripcion,
    marca_baja = false;

-- 4. Sembrado de código 9 en Grupo 10 (Tipos de Movimiento de Trazabilidad)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
VALUES
(78, 10, 9, 'Transferencia por Cambio de Responsable de Edificio', false, CURRENT_TIMESTAMP, 1)
ON CONFLICT (concepto_id) DO UPDATE SET
    grupo_id = EXCLUDED.grupo_id,
    codigo = EXCLUDED.codigo,
    descripcion = EXCLUDED.descripcion,
    marca_baja = false;

SELECT setval(pg_get_serial_sequence('conceptos', 'concepto_id'), COALESCE((SELECT MAX(concepto_id) FROM conceptos), 78), true);
