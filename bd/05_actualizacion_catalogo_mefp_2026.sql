-- =============================================================================
-- PROYECTO DE GRADO - GEOPAT-EDU
-- Migración: Actualización del Catálogo de Bienes al Clasificador Presupuestario MEFP 2026
-- Estándar: Partida-Auxiliar VSIAF (43xxx-yy)
-- Archivo: 05_actualizacion_catalogo_mefp_2026.sql
-- =============================================================================

BEGIN;

-- -----------------------------------------------------------------------------
-- PASO A: Asegurar Categorías de Bienes en 'conceptos' (Grupo 6: 1..7)
-- -----------------------------------------------------------------------------
INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 1, 'Mobiliario Escolar y de Oficina', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 1);

INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 2, 'Equipos de Computación y Comunicación', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 2);

INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 3, 'Maquinaria y Equipamiento Pedagógico', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 3);

INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 4, 'Instrumental de Laboratorio y Ciencias', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 4);

INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 5, 'Equipamiento Deportivo y Educación Física', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 5);

INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 6, 'Equipamiento de Educación Musical', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 6);

INSERT INTO conceptos (grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT 6, 7, 'Juegos y Material Didáctico', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM conceptos WHERE grupo_id = 6 AND codigo = 7);

-- -----------------------------------------------------------------------------
-- PASO B: Actualizar Ítems Existentes al Clasificador Presupuestario MEFP 2026
-- Preservando estrictamente id_catalogo (1..37) para integridad con activos_fijos
-- -----------------------------------------------------------------------------

-- 43110 — Equipo de Oficina y Muebles (Cat 1)
UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-01',
    nombre_bien = 'Pupitre Unipersonal Metálico',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Mobiliario escolar con estructura de tubo de acero y tablero melamínico'
WHERE id_catalogo = 1 OR (codigo_clasificador = '43110' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-01'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-02',
    nombre_bien = 'Silla Escolar Ergonómica',
    categoria = 1,
    nivel_recomendado = 2,
    descripcion = 'Silla escolar apilable con estructura reforzada anatómica'
WHERE id_catalogo = 3 OR (codigo_clasificador = '43120' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-02'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-03',
    nombre_bien = 'Escritorio de Docente',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Escritorio pedagógico de 3 cajones con cerradura y acabado poliuretano'
WHERE id_catalogo = 2 OR (codigo_clasificador = '43111' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-03'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-04',
    nombre_bien = 'Mesa Bipersonal Escolar',
    categoria = 1,
    nivel_recomendado = 2,
    descripcion = 'Mesa pedagógica bipersonal escolar para trabajo colaborativo'
WHERE id_catalogo = 4 OR (codigo_clasificador = '43112' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-04'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-05',
    nombre_bien = 'Pizarra Acrílica Mural',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Pizarra magnética blanca para marcador al agua 2.40x1.20m'
WHERE id_catalogo = 5 OR (codigo_clasificador = '49110' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-05'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-06',
    nombre_bien = 'Estante Metálico de Biblioteca',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Estante metálico de 5 niveles reforzado para kárdex, biblioteca y archivo institucional'
WHERE id_catalogo = 10 OR (codigo_clasificador = '43130' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-06'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-07',
    nombre_bien = 'Armario Metálico de Seguridad',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Armario metálico reforzado con cerradura para resguardo de material pedagógico y seguridad'
WHERE id_catalogo = 15 OR (codigo_clasificador = '43114' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-07'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-10',
    nombre_bien = 'Mesa para Computadora',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Mesa escolar con estructura metálica y bandeja deslizable para teclado'
WHERE id_catalogo = 14 OR (codigo_clasificador = '43113' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-10'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-11',
    nombre_bien = 'Vitrina / Librero Escolar',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Mueble de madera y vidrio para biblioteca y archivo de aula'
WHERE id_catalogo = 16 OR (codigo_clasificador = '43115' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-11'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43110-12',
    nombre_bien = 'Casillero Metálico Escolar (Locker)',
    categoria = 1,
    nivel_recomendado = 3,
    descripcion = 'Locker metálico de múltiples compartimentos con porta candado'
WHERE id_catalogo = 24 OR (codigo_clasificador = '43160' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43110-12'));

-- 43120 — Equipo de Computación (Cat 2)
UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-01',
    nombre_bien = 'Computadora de Escritorio Completa',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Equipo de cómputo Core i7 con 16GB RAM y monitor de 22 pulgadas'
WHERE id_catalogo = 6 OR (codigo_clasificador = '48110' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-01'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-02',
    nombre_bien = 'Computadora Portátil (Laptop)',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Equipo portátil para apoyo docente y prácticas estudiantiles'
WHERE id_catalogo = 17 OR (codigo_clasificador = '48111' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-02'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-03',
    nombre_bien = 'Proyector Multimedia (Data Show)',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Proyector multimedia interactivo alta resolución HDMI'
WHERE id_catalogo = 7 OR (codigo_clasificador = '48120' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-03'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-04',
    nombre_bien = 'Impresora Multifuncional',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Impresora multifuncional de alta capacidad con escáner dúplex'
WHERE id_catalogo = 8 OR (codigo_clasificador = '48130' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-04'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-05',
    nombre_bien = 'Switch / Router de Red Institucional',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Equipo de conectividad y distribución de red para laboratorio o dirección'
WHERE id_catalogo = 21 OR (codigo_clasificador = '48150' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-05'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-07',
    nombre_bien = 'Pizarra Interactiva Táctil Smart',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Pantalla interactiva táctil 65 pulgadas 4K con software pedagógico'
WHERE id_catalogo = 11 OR (codigo_clasificador = '48140' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-07'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43120-08',
    nombre_bien = 'Fotocopiadora Multifuncional',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Equipo de copiado y escaneo de alto rendimiento para dirección y secretaría'
WHERE id_catalogo = 19 OR (codigo_clasificador = '48131' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43120-08'));

-- 43400 — Equipo Médico y de Laboratorio (Cat 4)
UPDATE catalogo_bienes SET
    codigo_clasificador = '43400-01',
    nombre_bien = 'Microscopio Binocular Óptico',
    categoria = 4,
    nivel_recomendado = 3,
    descripcion = 'Microscopio biológico profesional 1000x para docencia experimental'
WHERE id_catalogo = 9 OR (codigo_clasificador = '45110' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43400-01'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43400-02',
    nombre_bien = 'Balanza Analítica de Laboratorio',
    categoria = 4,
    nivel_recomendado = 3,
    descripcion = 'Balanza digital de precisión 0.01g para laboratorio de ciencias y química'
WHERE id_catalogo = 12 OR (codigo_clasificador = '45120' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43400-02'));

-- 43500 — Equipo de Comunicación (Cat 2)
UPDATE catalogo_bienes SET
    codigo_clasificador = '43500-01',
    nombre_bien = 'Equipo de Sonido y Amplificación',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Sistema de sonido y parlante amplificado portátil con micrófono para actos cívicos'
WHERE id_catalogo = 20 OR (codigo_clasificador = '48141' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43500-01'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43500-02',
    nombre_bien = 'Televisor Institucional LED',
    categoria = 2,
    nivel_recomendado = 3,
    descripcion = 'Pantalla 4K para apoyo audiovisual en aula'
WHERE id_catalogo = 18 OR (codigo_clasificador = '48121' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43500-02'));

-- 43600 — Equipo Educacional y Recreativo (Cat 3, 5, 6, 7)
UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-01',
    nombre_bien = 'Instrumento Musical de Banda Escolar',
    categoria = 6,
    nivel_recomendado = 3,
    descripcion = 'Instrumento de percusión o viento para banda estudiantil'
WHERE id_catalogo = 23 OR (codigo_clasificador = '45140' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-01'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-02',
    nombre_bien = 'Tablero y Aro de Baloncesto',
    categoria = 5,
    nivel_recomendado = 3,
    descripcion = 'Tablero acrílico o metálico con aro reglamentario para cancha escolar'
WHERE id_catalogo = 28 OR (codigo_clasificador = '45230' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-02'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-03',
    nombre_bien = 'Arco Metálico de Futsal / Deporte',
    categoria = 5,
    nivel_recomendado = 3,
    descripcion = 'Estructura metálica portátil con red para futsal o voleibol'
WHERE id_catalogo = 30 OR (codigo_clasificador = '45250' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-03'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-05',
    nombre_bien = 'Kit Educativo de Robótica y Electrónica',
    categoria = 3,
    nivel_recomendado = 3,
    descripcion = 'Kit didáctico con microcontroladores y sensores para formación técnica'
WHERE id_catalogo = 22 OR (codigo_clasificador = '45130' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-05'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-06',
    nombre_bien = 'Set de Balones Deportivos',
    categoria = 5,
    nivel_recomendado = 3,
    descripcion = 'Balones reglamentarios de fútbol, básquetbol y voleibol para educación física'
WHERE id_catalogo = 26 OR (codigo_clasificador = '45210' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-06'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-07',
    nombre_bien = 'Colchoneta de Gimnasia Escolar',
    categoria = 5,
    nivel_recomendado = 3,
    descripcion = 'Colchoneta de espuma de alta densidad con forro impermeable'
WHERE id_catalogo = 27 OR (codigo_clasificador = '45220' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-07'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-08',
    nombre_bien = 'Mesa de Tenis de Mesa (Ping-Pong)',
    categoria = 5,
    nivel_recomendado = 3,
    descripcion = 'Mesa plegable reglamentaria con red para prácticas deportivas'
WHERE id_catalogo = 29 OR (codigo_clasificador = '45240' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-08'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-09',
    nombre_bien = 'Teclado / Órgano Electrónico Escolar',
    categoria = 6,
    nivel_recomendado = 3,
    descripcion = 'Teclado musical de 61 teclas para enseñanza de educación musical'
WHERE id_catalogo = 31 OR (codigo_clasificador = '45310' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-09'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-10',
    nombre_bien = 'Guitarra Acústica Pedagógica',
    categoria = 6,
    nivel_recomendado = 3,
    descripcion = 'Guitarra clásica de estudio para clases de música escolar'
WHERE id_catalogo = 32 OR (codigo_clasificador = '45320' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-10'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-11',
    nombre_bien = 'Set de Instrumentos Folklóricos',
    categoria = 6,
    nivel_recomendado = 3,
    descripcion = 'Conjunto de instrumentos tradicionales (zampoña, quena, bombo) para aula'
WHERE id_catalogo = 33 OR (codigo_clasificador = '45330' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-11'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-12',
    nombre_bien = 'Set de Rompecabezas Educativos',
    categoria = 7,
    nivel_recomendado = 1,
    descripcion = 'Colección de rompecabezas pedagógicos para nivel inicial y primaria'
WHERE id_catalogo = 34 OR (codigo_clasificador = '45410' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-12'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-13',
    nombre_bien = 'Juego de Bloques Lógicos y Construcción',
    categoria = 7,
    nivel_recomendado = 1,
    descripcion = 'Kit didáctico de encaje y geometría para razonamiento lógico'
WHERE id_catalogo = 35 OR (codigo_clasificador = '45420' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-13'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-14',
    nombre_bien = 'Tablero y Piezas de Ajedrez Escolar',
    categoria = 7,
    nivel_recomendado = 2,
    descripcion = 'Set de ajedrez educativo para desarrollo de pensamiento estratégico'
WHERE id_catalogo = 36 OR (codigo_clasificador = '45430' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-14'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43600-15',
    nombre_bien = 'Ábaco y Kit de Psicomotricidad Inicial',
    categoria = 7,
    nivel_recomendado = 1,
    descripcion = 'Material manipulativo de conteo y motricidad fina para aula'
WHERE id_catalogo = 37 OR (codigo_clasificador = '45440' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43600-15'));

-- 43700 — Otra Maquinaria y Equipo (Cat 3)
UPDATE catalogo_bienes SET
    codigo_clasificador = '43700-04',
    nombre_bien = 'Torno y Cortadora de Banco',
    categoria = 3,
    nivel_recomendado = 3,
    descripcion = 'Maquinaria de carpintería y enseres para formación técnica tecnológica'
WHERE id_catalogo = 13 OR (codigo_clasificador = '43150' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43700-04'));

UPDATE catalogo_bienes SET
    codigo_clasificador = '43700-05',
    nombre_bien = 'Calefactor / Estufa Eléctrica de Aula',
    categoria = 3,
    nivel_recomendado = 3,
    descripcion = 'Equipo térmico de seguridad para aulas en clima frío'
WHERE id_catalogo = 25 OR (codigo_clasificador = '43170' AND id_catalogo NOT IN (SELECT id_catalogo FROM catalogo_bienes WHERE codigo_clasificador = '43700-05'));

-- -----------------------------------------------------------------------------
-- PASO C: Inserción de Nuevos Ítems Oficiales MEFP 2026
-- Inserción idempotente condicionada a no existencia por código clasificador
-- -----------------------------------------------------------------------------

-- 43110: Archivador Metálico de 4 Gavetas
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43110-08', 'Archivador Metálico de 4 Gavetas', 1, 3, 'Archivador de oficina metálico de 4 gavetas con cerradura central', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43110-08');

-- 43110: Silla Giratoria de Oficina
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43110-09', 'Silla Giratoria de Oficina', 1, 3, 'Silla ejecutiva ergonómica giratoria con regulación de altura neumática', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43110-09');

-- 43120: Estabilizador / UPS de Respaldo
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43120-06', 'Estabilizador / UPS de Respaldo', 2, 3, 'Sistema de alimentación ininterrumpida UPS y estabilizador para servidores o cómputo', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43120-06');

-- 43400: Kit de Laboratorio de Física y Química
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43400-03', 'Kit de Laboratorio de Física y Química', 4, 3, 'Conjunto instrumental pedagógico para experimentación de física y química', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43400-03');

-- 43400: Botiquín Metálico de Primeros Auxilios
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43400-04', 'Botiquín Metálico de Primeros Auxilios', 4, 3, 'Gabinete metálico esmaltado de primeros auxilios con cerradura', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43400-04');

-- 43500: Sistema de Micrófonos Inalámbricos
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43500-03', 'Sistema de Micrófonos Inalámbricos', 2, 3, 'Set de micrófonos inalámbricos VHF/UHF para actos cívicos y auditorios', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43500-03');

-- 43500: Megáfono Portátil Institucional
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43500-04', 'Megáfono Portátil Institucional', 2, 3, 'Megáfono recargable de alta potencia con sirena para evacuación y patio escolar', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43500-04');

-- 43600: Globo Terráqueo y Material Didáctico Permanente
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43600-04', 'Globo Terráqueo y Material Didáctico Permanente', 7, 2, 'Globo terráqueo político-físico y material didáctico permanente de geografía', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43600-04');

-- 43700: Bomba de Agua Eléctrica
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43700-01', 'Bomba de Agua Eléctrica', 3, 3, 'Bomba centrífuga eléctrica para impulsión de agua y sistema hidroneumático de la U.E.', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43700-01');

-- 43700: Equipo de Limpieza / Aspiradora Industrial
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43700-02', 'Equipo de Limpieza / Aspiradora Industrial', 3, 3, 'Aspiradora y sopladora industrial para mantenimiento y limpieza profunda de infraestructura', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43700-02');

-- 43700: Escalera Metálica de Mantenimiento
INSERT INTO catalogo_bienes (codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion)
SELECT '43700-03', 'Escalera Metálica de Mantenimiento', 3, 3, 'Escalera extensible de aluminio reforzada para labores de mantenimiento escolar', false, CURRENT_TIMESTAMP, 1
WHERE NOT EXISTS (SELECT 1 FROM catalogo_bienes WHERE codigo_clasificador = '43700-03');

-- -----------------------------------------------------------------------------
-- PASO D: Sincronización de Secuencia id_catalogo
-- -----------------------------------------------------------------------------
SELECT setval(pg_get_serial_sequence('catalogo_bienes', 'id_catalogo'), COALESCE((SELECT MAX(id_catalogo) FROM catalogo_bienes), 1), true);

COMMIT;

-- -----------------------------------------------------------------------------
-- PASO E: Verificación de Catálogo Oficial MEFP 2026
-- -----------------------------------------------------------------------------
SELECT id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado
FROM catalogo_bienes
ORDER BY codigo_clasificador;
