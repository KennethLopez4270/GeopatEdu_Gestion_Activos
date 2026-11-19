-- =============================================================================
-- PROYECTO DE GRADO - GEOPAT-EDU
-- Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia
-- Gobierno Autónomo Municipal de La Paz (GAMLP)
--
-- Archivo: 02_datos_semilla_bd_geopat_edu.sql
-- Base de Datos: bd_geopat_edu (PostgreSQL 15+ / PostGIS)
-- Descripción: Inserción de datos semilla realistas para las 22 tablas en orden
--              jerárquico referencial. Incluye reseteo y calibración de secuencias.
-- Caso de Estudio: Edificio Escolar Copacabana "C" (SIE Infraestructura 80730091)
-- =============================================================================

-- =============================================================================
-- 0. COMPATIBILIDAD Y LIMPIEZA DE COLUMNAS OBSOLETAS
-- =============================================================================
ALTER TABLE IF EXISTS declaraciones_juradas DROP COLUMN IF EXISTS url_documento_pdf;
ALTER TABLE IF EXISTS declaraciones_juradas DROP COLUMN IF EXISTS url_documento_sellado;
ALTER TABLE IF EXISTS solicitudes_incorporacion DROP COLUMN IF EXISTS url_documento_acta;
ALTER TABLE IF EXISTS historial_movimientos DROP COLUMN IF EXISTS url_documento_respaldo_sellado;
ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS evidencia_foto text NULL;
ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS dictamen_ubm text NULL;
ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS fecha_observacion_ubm timestamp NULL;

-- =============================================================================
-- 1. MÓDULO PARÁMETROS
-- =============================================================================

-- Tabla: conceptos (Lookup General del Sistema)
-- Grupo 1: Roles de Usuario
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, 1, 'Administrador UBM', false, CURRENT_TIMESTAMP, 1),
(3, 1, 3, 'Dirección Municipal de Educación', false, CURRENT_TIMESTAMP, 1),
(4, 1, 4, 'Director de Unidad Educativa', false, CURRENT_TIMESTAMP, 1),
(5, 1, 5, 'Secretaría de Unidad Educativa', false, CURRENT_TIMESTAMP, 1),
(6, 1, 6, 'Conserje de Unidad Educativa', false, CURRENT_TIMESTAMP, 1);

-- Grupo 2: Niveles Escolares
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(7, 2, 201, 'Educación Inicial en Familia Comunitaria', false, CURRENT_TIMESTAMP, 1),
(8, 2, 202, 'Educación Primaria Comunitaria Vocacional', false, CURRENT_TIMESTAMP, 1),
(9, 2, 203, 'Educación Secundaria Comunitaria Productiva', false, CURRENT_TIMESTAMP, 1),
(10, 2, 204, 'Educación Especial', false, CURRENT_TIMESTAMP, 1),
(11, 2, 205, 'Educación de Personas Jóvenes y Adultas (Alternativa)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 3: Turnos Escolares
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(12, 3, 301, 'Turno Mañana', false, CURRENT_TIMESTAMP, 1),
(13, 3, 302, 'Turno Tarde', false, CURRENT_TIMESTAMP, 1),
(14, 3, 303, 'Turno Noche', false, CURRENT_TIMESTAMP, 1),
(15, 3, 304, 'Turno Continuo', false, CURRENT_TIMESTAMP, 1);

-- Grupo 4: Tipos de Uso de Ambiente
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(16, 4, 401, 'Aula Pedagógica Teórica', false, CURRENT_TIMESTAMP, 1),
(17, 4, 402, 'Dirección y Administración', false, CURRENT_TIMESTAMP, 1),
(18, 4, 403, 'Laboratorio Científico / Computación', false, CURRENT_TIMESTAMP, 1),
(19, 4, 404, 'Biblioteca y Sala de Lectura', false, CURRENT_TIMESTAMP, 1),
(20, 4, 405, 'Depósito / Almacén de Custodia', false, CURRENT_TIMESTAMP, 1),
(21, 4, 406, 'Sala Docente / Reuniones', false, CURRENT_TIMESTAMP, 1),
(22, 4, 407, 'Cancha / Espacio Polideportivo', false, CURRENT_TIMESTAMP, 1);

-- Grupo 5: Categoría de Espacio Físico
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(23, 5, 501, 'Espacio Cerrado Techado', false, CURRENT_TIMESTAMP, 1),
(24, 5, 502, 'Espacio Abierto al Aire Libre', false, CURRENT_TIMESTAMP, 1),
(25, 5, 503, 'Espacio Semicubierto / Tinglado', false, CURRENT_TIMESTAMP, 1);

-- Grupo 6: Categorías de Bienes Clasificador GAMLP
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(26, 6, 501, 'Mobiliario Escolar y de Oficina', false, CURRENT_TIMESTAMP, 1),
(27, 6, 502, 'Equipos de Computación y Comunicación', false, CURRENT_TIMESTAMP, 1),
(28, 6, 503, 'Maquinaria y Equipamiento Pedagógico', false, CURRENT_TIMESTAMP, 1),
(29, 6, 504, 'Instrumental de Laboratorio y Ciencias', false, CURRENT_TIMESTAMP, 1),
(30, 6, 505, 'Material Deportivo y Recreativo', false, CURRENT_TIMESTAMP, 1);

-- Grupo 7: Origen de Adquisición
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(31, 7, 601, 'Compra Directa Institucional GAMLP', false, CURRENT_TIMESTAMP, 1),
(32, 7, 602, 'Donación Institucional / Organismo No Gubernamental', false, CURRENT_TIMESTAMP, 1),
(33, 7, 603, 'Dotación Ministerio de Educación', false, CURRENT_TIMESTAMP, 1),
(34, 7, 604, 'Aporte Junta Escolar / Padres de Familia', false, CURRENT_TIMESTAMP, 1),
(35, 7, 605, 'Transferencia por Reorganización Escolar', false, CURRENT_TIMESTAMP, 1);

-- Grupo 8: Estados Físicos del Activo (Códigos numéricos estándar 1..4 y 701..704)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(36, 8, 1, 'Bueno (Plenamente funcional)', false, CURRENT_TIMESTAMP, 1),
(37, 8, 2, 'Regular (Desgaste menor sin afectar uso)', false, CURRENT_TIMESTAMP, 1),
(38, 8, 3, 'Malo (Requiere reparación o mantenimiento)', false, CURRENT_TIMESTAMP, 1),
(39, 8, 4, 'Daño Grave / Irreparable (Inoperativo)', false, CURRENT_TIMESTAMP, 1),
(40, 8, 701, 'Bueno (Catálogo legado)', false, CURRENT_TIMESTAMP, 1),
(41, 8, 702, 'Regular (Catálogo legado)', false, CURRENT_TIMESTAMP, 1),
(42, 8, 703, 'Malo (Catálogo legado)', false, CURRENT_TIMESTAMP, 1),
(43, 8, 704, 'Irreparable (Catálogo legado)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 9: Estados Legales del Activo
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(44, 9, 1, 'Activo Oficial (En servicio)', false, CURRENT_TIMESTAMP, 1),
(45, 9, 2, 'Custodia Pendiente (En proceso de traspaso)', false, CURRENT_TIMESTAMP, 1),
(46, 9, 3, 'Congelado por Trámite de Baja', false, CURRENT_TIMESTAMP, 1),
(47, 9, 4, 'Baja Definitiva (Desincorporado)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 10: Tipos de Movimiento de Trazabilidad
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(48, 10, 1, 'Asignación Inicial de Custodia', false, CURRENT_TIMESTAMP, 1),
(49, 10, 2, 'Traslado de Ambiente Interno', false, CURRENT_TIMESTAMP, 1),
(50, 10, 3, 'Traspaso de Custodia Personal', false, CURRENT_TIMESTAMP, 1),
(51, 10, 4, 'Traspaso Interinstitucional', false, CURRENT_TIMESTAMP, 1),
(52, 10, 5, 'Reasignación Masiva UBM', false, CURRENT_TIMESTAMP, 1),
(53, 10, 6, 'Solicitud de Baja Definitiva', false, CURRENT_TIMESTAMP, 1),
(54, 10, 7, 'Mantenimiento / Reparación Técnica', false, CURRENT_TIMESTAMP, 1),
(55, 10, 8, 'Inspección Física In Situ Georreferenciada', false, CURRENT_TIMESTAMP, 1);

-- Grupo 11: Estados de Movimiento / Flujo de Trámite
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(56, 11, 1, 'PENDIENTE / EN_REVISION_DIRECTOR', false, CURRENT_TIMESTAMP, 1),
(57, 11, 2, 'PENDIENTE_FIRMA_ENTRANTE', false, CURRENT_TIMESTAMP, 1),
(58, 11, 3, 'PENDIENTE_APROBACION_UBM', false, CURRENT_TIMESTAMP, 1),
(59, 11, 4, 'APROBADO_UBM', false, CURRENT_TIMESTAMP, 1),
(60, 11, 5, 'OBSERVADO / RECHAZADO', false, CURRENT_TIMESTAMP, 1);

-- Grupo 12: Tipos de Código Histórico / Antiguo
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(61, 12, 1, 'Código Sistema SISPAM GAMLP', false, CURRENT_TIMESTAMP, 1),
(62, 12, 2, 'Etiqueta Código de Barras Berthin', false, CURRENT_TIMESTAMP, 1),
(63, 12, 3, 'Placa Metálica Remachada Previa', false, CURRENT_TIMESTAMP, 1),
(64, 12, 4, 'Código de Inventario Físico Escrito', false, CURRENT_TIMESTAMP, 1);

-- Grupo 13: Tipos de Acta Declaración Jurada
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(65, 13, 1001, 'Acta de Inicio de Gestión Escolar', false, CURRENT_TIMESTAMP, 1),
(66, 13, 1002, 'Acta de Medio Término (Receso Invernal)', false, CURRENT_TIMESTAMP, 1),
(67, 13, 1003, 'Acta de Cierre de Gestión Escolar', false, CURRENT_TIMESTAMP, 1),
(68, 13, 1004, 'Acta Extraordinaria por Relevo de Autoridad', false, CURRENT_TIMESTAMP, 1);

-- Grupo 14: Tipos de Notificación del Sistema
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(69, 14, 1, 'Alerta de Baja / Daño Grave de Activo', false, CURRENT_TIMESTAMP, 1),
(70, 14, 2, 'Solicitud de Traslado / Traspaso Pendiente', false, CURRENT_TIMESTAMP, 1),
(71, 14, 3, 'Solicitud de Incorporación Aprobada', false, CURRENT_TIMESTAMP, 1),
(72, 14, 4, 'Despacho de Solicitud de Dotación', false, CURRENT_TIMESTAMP, 1),
(73, 14, 5, 'Discrepancia Geofencing Fuera de Perímetro', false, CURRENT_TIMESTAMP, 1),
(74, 14, 6, 'Denuncia Ciudadana de Transparencia', false, CURRENT_TIMESTAMP, 1);

-- Grupo 15: Tipos de Alcance de Acta y Relevo
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(75, 15, 1, 'Solo Exclusivos', false, CURRENT_TIMESTAMP, 1),
(76, 15, 2, 'Solo Compartidos', false, CURRENT_TIMESTAMP, 1),
(77, 15, 3, 'Completa', false, CURRENT_TIMESTAMP, 1),
(78, 10, 9, 'Transferencia por Cambio de Responsable de Edificio', false, CURRENT_TIMESTAMP, 1);

-- Grupo 16: Tipos de Origen de Dotación
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(79, 16, 1, 'Solicitud del Director', false, CURRENT_TIMESTAMP, 1),
(80, 16, 2, 'De Oficio (DME)', false, CURRENT_TIMESTAMP, 1);

-- Tabla: notificaciones (Notificaciones descriptivas realistas para los 5 roles oficiales)
INSERT INTO notificaciones (id_notificacion, usuario_destino, rol_destino, tipo_notificacion, titulo_alerta, mensaje_alerta, leido, fecha_emision, fecha_leido) VALUES
(1, NULL, 1, 3, '[Solicitud de Incorporación] Donación U.E. Copacabana C', '[Solicitud de Incorporación] La U.E. Copacabana C remitió expediente de donación con acta PDF adjunta para 10 computadoras de escritorio', false, CURRENT_TIMESTAMP - INTERVAL '1 hour', NULL),
(2, NULL, 1, 1, '[Dictamen Técnico de Baja] Pizarras Acrílicas', '[Baja Aprobada UBM] Solicitud de baja pendiente de resolución definitiva para 2 pizarras acrílicas deterioradas con dictamen técnico favorable', false, CURRENT_TIMESTAMP - INTERVAL '3 hours', NULL),
(3, NULL, 3, 4, '[Supervisión Territorial DME] Padrón Escolar Copacabana', '[Supervisión Territorial DME] Reporte consolidado de co-habitación y aforo emitido para el Módulo Escolar Copacabana', false, CURRENT_TIMESTAMP - INTERVAL '5 hours', NULL),
(4, 4, 4, 2, '[Movimiento en Aula Compartida] Traslado de Mobiliario', '[Movimiento en Aula Compartida] Se trasladaron 5 pupitres del Aula 101 al Laboratorio de Computación en el predio escolar', false, CURRENT_TIMESTAMP - INTERVAL '2 hours', NULL),
(5, 4, 4, 1, '[Resolución de Baja Aprobada] Expediente Concluido UBM', '[Baja Aprobada UBM] Se aprobó la resolución de baja patrimonial para 2 pizarras acrílicas con disposición final autorizada', true, CURRENT_TIMESTAMP - INTERVAL '1 day', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
(6, 5, 5, 3, '[Incorporación Registrada] Trámite en Proceso', '[Solicitud de Incorporación] Expediente de incorporación por donación registrado con código UBM-INC-2026-001', false, CURRENT_TIMESTAMP - INTERVAL '4 hours', NULL),
(7, 6, 6, 2, '[Inspección de Mantenimiento] Verificación de Aulas', '[Inspección de Mantenimiento] Programación de verificación de inventario físico y estado de cerraduras en Aula 101', false, CURRENT_TIMESTAMP - INTERVAL '6 hours', NULL);

-- =============================================================================
-- 2. MÓDULO INFRAESTRUCTURA
-- =============================================================================

-- Tabla: subalcaldias (Macrodistritos oficiales del Municipio de La Paz)
INSERT INTO subalcaldias (id_subalcaldia, nombre_subalcaldia) VALUES
(1, 'Macrodistrito San Antonio'),
(2, 'Macrodistrito Periférica'),
(3, 'Macrodistrito Cotahuma'),
(4, 'Macrodistrito Centro'),
(5, 'Macrodistrito Max Paredes'),
(6, 'Macrodistrito Sur');

-- Tabla: distritos_municipales (Subdivisiones distritales)
INSERT INTO distritos_municipales (id_distrito, numero_distrito, id_subalcaldia) VALUES
(1, 14, 1), -- Distrito 14 (San Antonio - Copacabana)
(2, 15, 1), -- Distrito 15 (San Antonio)
(3, 11, 2), -- Distrito 11 (Periférica)
(4, 3, 3),  -- Distrito 3 (Cotahuma)
(5, 1, 4);  -- Distrito 1 (Centro)

-- Tabla: sie_infraestructura (Predios escolares físicos)
INSERT INTO sie_infraestructura (id_sie_infraestructura, codigo_sie_infraestructura, nombre_edificio, area_poligono_gps, id_distrito, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, '80730099', 'Módulo Educativo Copacabana', 'POLYGON((-68.1195 -16.4950, -68.1185 -16.4950, -68.1185 -16.4960, -68.1195 -16.4960, -68.1195 -16.4950))', 1, false, CURRENT_TIMESTAMP, 1),
(2, '80730100', 'Complejo Escolar Simón Bolívar', 'POLYGON((-68.1350 -16.5020, -68.1340 -16.5020, -68.1340 -16.5030, -68.1350 -16.5030, -68.1350 -16.5020))', 5, false, CURRENT_TIMESTAMP, 1),
(3, '80730101', 'Módulo Educativo República del Perú', 'POLYGON((-68.1450 -16.4880, -68.1440 -16.4880, -68.1440 -16.4890, -68.1450 -16.4890, -68.1450 -16.4880))', 3, false, CURRENT_TIMESTAMP, 1);

-- Tabla: unidades_educativas (Colegios que operan en los predios)
INSERT INTO unidades_educativas (id_ue, id_sie_infraestructura, nombre_colegio, codigo_sie_academico, turno, nivel_educativo, cantidad_estudiantes, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, 'U.E. Copacabana "C" Secundaria', '80730091', 1, 3, 420, false, CURRENT_TIMESTAMP, 1),
(2, 1, 'U.E. Copacabana Primaria', '80730092', 2, 2, 380, false, CURRENT_TIMESTAMP, 1),
(3, 1, 'CEA Copacabana Nocturno', '80730093', 3, 5, 190, false, CURRENT_TIMESTAMP, 1),
(4, 2, 'U.E. Simón Bolívar Mañana', '80730101', 1, 3, 510, false, CURRENT_TIMESTAMP, 1),
(5, 2, 'U.E. Simón Bolívar Tarde', '80730102', 2, 2, 480, false, CURRENT_TIMESTAMP, 1),
(6, 3, 'U.E. República del Perú', '80730105', 1, 4, 340, false, CURRENT_TIMESTAMP, 1);

-- Tabla: ambientes (Aulas y dependencias físicas en el edificio Copacabana)
INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, 1, 'Dirección y Secretaría - Turno Mañana Secundaria', 1, 2, 203, 10, false, CURRENT_TIMESTAMP, 1),
(2, 1, NULL, 'Aula 101 - Secundaria Productiva', 2, 1, 203, 35, false, CURRENT_TIMESTAMP, 1),
(3, 1, NULL, 'Aula 102 - Inicial y Primaria Vocacional', 2, 1, 202, 30, false, CURRENT_TIMESTAMP, 1),
(4, 1, NULL, 'Laboratorio de Computación', 2, 1, 203, 30, false, CURRENT_TIMESTAMP, 1),
(5, 1, 1, 'Depósito Exclusivo Secundaria', 1, 2, 203, 0, false, CURRENT_TIMESTAMP, 1),
(6, 1, 2, 'Dirección y Secretaría - Turno Tarde Primaria', 1, 2, 202, 10, false, CURRENT_TIMESTAMP, 1);

-- =============================================================================
-- 3. MÓDULO SEGURIDAD
-- =============================================================================

-- Tabla: usuarios (Contraseña en texto plano: '123456' cifrada con BCrypt real: $2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm)
INSERT INTO usuarios (id_usuario, rol, carnet_identidad, nombres, apellidos, contrasena_hash, id_ue, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, '1000001', 'Gonzalo', 'Alarcón Quiroga', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', NULL, false, CURRENT_TIMESTAMP, 1),
(2, 2, '2000002', 'Marcelo', 'Vargas Luna', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', NULL, true, CURRENT_TIMESTAMP, 1),
(3, 3, '3000003', 'Miriam', 'Flores Salcedo', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', NULL, false, CURRENT_TIMESTAMP, 1),
(4, 4, '4000004', 'Víctor Hugo', 'Morales Mamani', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(5, 5, '5000005', 'Sonia', 'Quispe Condori', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(6, 6, '6000006', 'Raúl', 'Choque Huanca', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(7, 4, '4000007', 'Ramiro', 'Quispe Mamani', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(8, 4, '4000008', 'Elena', 'Choque Flores', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 2, false, CURRENT_TIMESTAMP, 1);

-- Tabla: bitacora_auditoria (Eventos iniciales del sistema)
INSERT INTO bitacora_auditoria (id_log, id_usuario, accion_realizada, ip_origen, coordenadas_gps, codigo_uuid_respaldo, fecha_hora) VALUES
(1, 1, 'INICIALIZACION_SISTEMA_GEOPAT_EDU', '127.0.0.1', NULL, 'e0a12f45-6789-4bcd-8ef0-1234567890ab', CURRENT_TIMESTAMP - INTERVAL '5 days'),
(2, 4, 'INICIO_SESION', '192.168.1.15', NULL, NULL, CURRENT_TIMESTAMP - INTERVAL '1 day'),
(3, 2, 'INSPECCION_CAMPUS_GEOFENCING', '192.168.1.45', '-16.4955,-68.1190', 'b16f2942-83b3-4f9e-8c65-27a3c7e7b681', CURRENT_TIMESTAMP - INTERVAL '4 hours');

-- =============================================================================
-- 4. MÓDULO INVENTARIO
-- =============================================================================

-- Tabla: catalogo_bienes (Catálogo municipal estandarizado)
INSERT INTO catalogo_bienes (id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, '43110', 'Pupitre Unipersonal Escolar Metálico', 1, 203, 'Mobiliario escolar con estructura de tubo de acero y tablero de madera melamínica', false, CURRENT_TIMESTAMP, 1),
(2, '43111', 'Escritorio Docente de Madera con Gavetas', 1, 203, 'Escritorio pedagógico de 3 cajones con cerradura y acabado poliuretano', false, CURRENT_TIMESTAMP, 1),
(3, '43120', 'Silla Apilable Anatómica de Aula', 1, 202, 'Silla escolar apilable con asiento y respaldo de polipropileno de alta resistencia', false, CURRENT_TIMESTAMP, 1),
(4, '48110', 'Computadora de Escritorio Core i5', 2, 203, 'Equipo de escritorio con CPU Core i5, 16GB RAM, SSD 512GB y monitor de 21.5 pulgadas', false, CURRENT_TIMESTAMP, 1),
(5, '48120', 'Proyector Multimedia Data Show', 2, 203, 'Proyector 3600 lúmenes ANSI, resolución WXGA y conectividad HDMI/VGA', false, CURRENT_TIMESTAMP, 1),
(6, '49110', 'Pizarra Acrílica Blanca 2x1.20m', 1, 203, 'Pizarra magnética de marco de aluminio reforzado para marcador al agua', false, CURRENT_TIMESTAMP, 1),
(7, '43130', 'Estante Metálico de Archivo', 4, 203, 'Estante metálico de 5 niveles reforzado para kárdex y archivo', false, CURRENT_TIMESTAMP, 1),
(8, '43112', 'Mesa Bipersonal de Madera', 1, 203, 'Mesa pedagógica bipersonal de madera para trabajo colaborativo', false, CURRENT_TIMESTAMP, 1);

-- Tabla: activos_fijos (Inventario de prueba: operativos, dañado y dado de baja)
INSERT INTO activos_fijos (id_activo, codigo_patrimonial, origen_adquisicion, estado_fisico, es_operativo, usuario_custodio, estado_legal, id_ambiente, id_catalogo, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, '100000000000017', 1, 1, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
(2, '100000000000025', 1, 1, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
(3, '100000000000033', 1, 2, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
(4, '100000000000041', 1, 1, true, 4, 1, 2, 2, false, CURRENT_TIMESTAMP, 1),
(5, '100000000000059', 1, 1, true, 4, 1, 2, 6, false, CURRENT_TIMESTAMP, 1),
(6, '100000000000067', 2, 1, true, 4, 1, 4, 4, false, CURRENT_TIMESTAMP, 1),
(7, '100000000000075', 1, 4, false, 4, 3, 4, 5, false, CURRENT_TIMESTAMP, 1), -- Dañado / congelado baja
(8, '100000000000083', 3, 1, true, 4, 1, 3, 3, false, CURRENT_TIMESTAMP, 1),
(9, '100000000000091', 1, 4, false, 4, 3, 5, 1, true, CURRENT_TIMESTAMP, 1),  -- Dado de baja definitiva
(10, '100000000000108', 1, 1, true, 4, 1, 1, 2, false, CURRENT_TIMESTAMP, 1);

-- Tabla: solicitudes_incorporacion (2 solicitudes con PDF de respaldo)
INSERT INTO solicitudes_incorporacion (id_solicitud_inc, id_ue, usuario_director, usuario_evaluador_ubm, origen_incorporacion, documento_acta, estado_tramite, observacion, fecha_registro, estado_fisico, costo_estimado) VALUES
(1, 1, 4, 1, 2, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 2, 'Donación de equipamiento de computación validada y catalogada por UBM', CURRENT_TIMESTAMP - INTERVAL '15 days', 1, 6350.00),
(2, 2, 5, NULL, 2, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 1, 'Solicitud de registro de 10 sillas aportadas por la Junta Escolar', CURRENT_TIMESTAMP - INTERVAL '2 days', 1, 1200.00);

-- Tabla: detalle_activos_incorporacion (Detalle de bienes con evidencia fotográfica)
INSERT INTO detalle_activos_incorporacion (id_detalle_inc, id_solicitud_inc, id_ambiente, id_catalogo, nombre_bien, estado_fisico, descripcion_caracteristicas, costo_adquisicion, foto_evidencia) VALUES
(1, 1, 4, 4, 'Computadora Core i5 Donada', 1, 'Equipo completo donado por Fundación Viva con monitor 21 pulgadas', 4500.00, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex')),
(2, 1, 1, 4, 'Impresora Multifunción Láser', 1, 'Impresora multifuncional blanco y negro para secretaría escolar', 1850.00, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex')),
(3, 2, 3, 3, 'Silla Plástica Apilable', 1, 'Silla color azul para niños de nivel inicial', 120.00, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'));

-- Tabla: solicitudes_dotacion (Peticiones de dotación)
INSERT INTO solicitudes_dotacion (id_solicitud_dotacion, id_catalogo, tipo_origen, descripcion_pedido, justificacion, cantidad, saldo_al_solicitar, estado_flujo, fecha_solicitud, usuario_solicitante, usuario_director, usuario_dir_educacion, usuario_ubm, id_ue) VALUES
(1, 1, 1, 'Requerimiento de 40 pupitres unipersonales para atender el crecimiento de matrícula en secundaria comunitaria', 'Crecimiento de matrícula en secundaria comunitaria', 40, -40, 4, CURRENT_TIMESTAMP - INTERVAL '20 days', 4, 4, 3, 1, 1),
(2, 2, 1, 'Solicitud de 2 pizarras acrílicas para reemplazo en aulas de primaria comunitaria', 'Reemplazo de pizarras en aulas de primaria comunitaria', 2, -2, 1, CURRENT_TIMESTAMP - INTERVAL '1 day', 5, 5, NULL, NULL, 2);

-- =============================================================================
-- 5. MÓDULO MIGRACIÓN HISTÓRICA
-- =============================================================================

-- Tabla: registro_historico_custodio (Planillas históricas previas)
INSERT INTO registro_historico_custodio (id_historico_custodio, usuario_registro, macrodistrito, codigo_sie, centro_educativo, turno, nombre_director, ci_director, fecha_documento_original, fecha_carga_sistema) VALUES
(1, 1, 'San Antonio', '80730091', 'Unidad Educativa Copacabana "C"', 'Mañana', 'Lic. René Gutiérrez Ramos', '2345678 LP', '2018-02-15 08:30:00', CURRENT_TIMESTAMP - INTERVAL '30 days');

-- Tabla: registro_historico_activo (Detalle de activos históricos extraídos)
INSERT INTO registro_historico_activo (id_historico_activo, descripcion_original, estado_original, dotacion_original, ubicacion_original, observaciones_excel, id_historico_custodio) VALUES
(1, 'Pupitre escolar unipersonal fierro y madera aglomerada', 'REGULAR', 'GAMLP 2015', 'Aula 1 Bloque Central', 'Etiqueta original con código de barras Berthin legible', 1),
(2, 'Escritorio pedagógico de madera 3 gavetas con chapa', 'BUENO', 'GAMLP 2017', 'Dirección Administrativa', 'Mobiliario en buen estado de conservación', 1),
(3, 'Pizarra acrílica blanca mural 2.40x1.20m', 'BUENO', 'Dotación GAMLP 2019', 'Aula 102 - Primaria', 'Superficie magnética de aluminio reforzado', 1),
(4, 'Computadora de escritorio Core i3 de ensamblaje municipal', 'REGULAR', 'GAMLP 2016', 'Sala de Profesores', 'Equipo de cómputo con monitor de 19 pulgadas', 1),
(5, 'Estante metálico de archivo 5 niveles color plomo', 'BUENO', 'Dotación GAMLP 2018', 'Secretaría Escolar', 'Estante metálico para kárdex y archivo de notas', 1);

-- Tabla: codigos_antiguos_activo (Etiquetas previas Berthin y SISPAM)
INSERT INTO codigos_antiguos_activo (id_codigo_antiguo, id_historico_activo, tipo_codigo, valor_codigo) VALUES
(1, 1, 1, 'SISPAM-SA-2015-0892'),
(2, 1, 2, 'BERTHIN-LPZ-44120'),
(3, 2, 1, 'SISPAM-SA-2017-0104'),
(4, 3, 2, 'BERTHIN-LPZ-51204'),
(5, 4, 1, 'SISPAM-SA-2016-0955'),
(6, 4, 2, 'BERTHIN-LPZ-38291'),
(7, 5, 3, 'PLACA-GAMLP-8841');

-- Tabla: activo_historico (Vinculación del padrón nuevo con el histórico)
INSERT INTO activo_historico (id_activo_historico, fecha_vinculacion, id_activo, id_historico_activo) VALUES
(1, CURRENT_TIMESTAMP - INTERVAL '25 days', 1, 1),
(2, CURRENT_TIMESTAMP - INTERVAL '25 days', 4, 2);

-- =============================================================================
-- 6. MÓDULO TRAZABILIDAD
-- =============================================================================

-- Tabla: historial_movimientos (Eventos de alta, inspección, baja y resolución)
INSERT INTO historial_movimientos (id_movimiento, id_activo, tipo_movimiento, estado_movimiento, usuario_emisor, usuario_receptor, usuario_autorizador, coordenadas_gps, observaciones, codigo_verificacion_uuid, fecha_hora_movimiento, id_ambiente_origen, id_ambiente_destino, fecha_autorizacion, nro_resolucion_respaldo, esta_sellado, documento_respaldo_sellado) VALUES
(1, 1, 1, 4, 1, 4, 1, NULL, 'Asignación patrimonial inicial de mobiliario nuevo', 'f47ac10b-58cc-4372-a567-0e02b2c3d479', CURRENT_TIMESTAMP - INTERVAL '60 days', NULL, 2, CURRENT_TIMESTAMP - INTERVAL '60 days', 'RES-ASIG-2026-001', false, NULL),
(2, 3, 8, 4, 2, NULL, 2, '-16.4955,-68.1190', 'Inspección técnica in situ dentro del perímetro escolar validada por Geofencing', 'b16f2942-83b3-4f9e-8c65-27a3c7e7b681', CURRENT_TIMESTAMP - INTERVAL '10 days', 2, 2, CURRENT_TIMESTAMP - INTERVAL '10 days', NULL, false, NULL),
(3, 7, 6, 2, 4, NULL, NULL, NULL, 'Solicitud de baja definitiva por daño grave irreparable en lámpara y placa madre', 'c3a1d904-7123-4e89-9a1b-3f4e5d6c7b8a', CURRENT_TIMESTAMP - INTERVAL '5 days', 4, 5, NULL, NULL, false, NULL),
(4, 9, 6, 4, 4, NULL, 1, NULL, 'Baja definitiva ejecutada conforme a resolución administrativa municipal', 'd5b2e015-8234-4f90-ab2c-4f5e6d7e8c9b', CURRENT_TIMESTAMP - INTERVAL '40 days', 5, NULL, CURRENT_TIMESTAMP - INTERVAL '38 days', 'RES-ADM-UBM-2026-015', true, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'));

-- Tabla: evidencias_digitales (Fotografías vinculadas a los movimientos)
INSERT INTO evidencias_digitales (id_evidencia, id_movimiento, archivo_fotografia, codigo_verificacion_uuid, fecha_subida) VALUES
(1, 2, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 'a1b2c3d4-e5f6-4789-a012-3456789abcde', CURRENT_TIMESTAMP - INTERVAL '10 days'),
(2, 3, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 'e5f6a1b2-c3d4-4789-b012-789abcdef012', CURRENT_TIMESTAMP - INTERVAL '5 days');

-- Tabla: declaraciones_juradas (Cierre de Gestión Anual: 1 en borrador, 2 enviada con PDF firmado, 3 aprobada por UBM)
INSERT INTO declaraciones_juradas (id_declaracion, codigo_verificacion_uuid, tipo_acta, total_activos_validados, fecha_firma_digital, esta_sellado, documento_pdf, documento_sellado, fecha_sellado, id_sie_infraestructura, usuario_director, id_ue, gestion, estado_declaracion, observacion, dictamen_ubm, total_operativos, total_no_operativos, total_bajas) VALUES
(1, '550e8400-e29b-41d4-a716-446655440001', 1001, 10, CURRENT_TIMESTAMP - INTERVAL '5 days', false, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), NULL, NULL, 1, 4, 1, 2026, 1, 'Cierre anual preliminar generado por Dirección. Pendiente de firma y sello físico.', NULL, 8, 2, 1),
(2, '550e8400-e29b-41d4-a716-446655440002', 1001, 10, CURRENT_TIMESTAMP - INTERVAL '2 days', true, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), CURRENT_TIMESTAMP - INTERVAL '1 days', 1, 4, 1, 2026, 3, 'Acta y declaración jurada firmada y sellada por Dirección de la UE Copacabana. Remitida a la UBM para verificación y consolidación patrimonial.', NULL, 9, 1, 0),
(3, '550e8400-e29b-41d4-a716-446655440003', 1001, 12, CURRENT_TIMESTAMP - INTERVAL '60 days', true, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), CURRENT_TIMESTAMP - INTERVAL '58 days', 2, 8, 2, 2025, 4, 'Cierre de gestión escolar 2025 debidamente sustentado y verificado.', 'APROBADO Y CONSOLIDADO. Inventario físico coincide con registros del padrón municipal de bienes de la UBM.', 11, 1, 0);

-- Tabla: detalle_declaracion_activos (Bienes congelados al momento de la firma)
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
(13, 3, 1, true, 9);

-- =============================================================================
-- 7. CALIBRACIÓN Y SINCRONIZACIÓN DE SECUENCIAS AUTOINCREMENTALES (SERIAL)
-- =============================================================================
SELECT setval(pg_get_serial_sequence('conceptos', 'concepto_id'), COALESCE((SELECT MAX(concepto_id) FROM conceptos), 1), true);
SELECT setval(pg_get_serial_sequence('notificaciones', 'id_notificacion'), COALESCE((SELECT MAX(id_notificacion) FROM notificaciones), 1), true);
SELECT setval(pg_get_serial_sequence('subalcaldias', 'id_subalcaldia'), COALESCE((SELECT MAX(id_subalcaldia) FROM subalcaldias), 1), true);
SELECT setval(pg_get_serial_sequence('distritos_municipales', 'id_distrito'), COALESCE((SELECT MAX(id_distrito) FROM distritos_municipales), 1), true);
SELECT setval(pg_get_serial_sequence('sie_infraestructura', 'id_sie_infraestructura'), COALESCE((SELECT MAX(id_sie_infraestructura) FROM sie_infraestructura), 1), true);
SELECT setval(pg_get_serial_sequence('unidades_educativas', 'id_ue'), COALESCE((SELECT MAX(id_ue) FROM unidades_educativas), 1), true);
SELECT setval(pg_get_serial_sequence('ambientes', 'id_ambiente'), COALESCE((SELECT MAX(id_ambiente) FROM ambientes), 1), true);
SELECT setval(pg_get_serial_sequence('usuarios', 'id_usuario'), COALESCE((SELECT MAX(id_usuario) FROM usuarios), 1), true);
SELECT setval(pg_get_serial_sequence('bitacora_auditoria', 'id_log'), COALESCE((SELECT MAX(id_log) FROM bitacora_auditoria), 1), true);
SELECT setval(pg_get_serial_sequence('catalogo_bienes', 'id_catalogo'), COALESCE((SELECT MAX(id_catalogo) FROM catalogo_bienes), 1), true);
SELECT setval(pg_get_serial_sequence('activos_fijos', 'id_activo'), COALESCE((SELECT MAX(id_activo) FROM activos_fijos), 1), true);
SELECT setval(pg_get_serial_sequence('solicitudes_incorporacion', 'id_solicitud_inc'), COALESCE((SELECT MAX(id_solicitud_inc) FROM solicitudes_incorporacion), 1), true);
SELECT setval(pg_get_serial_sequence('detalle_activos_incorporacion', 'id_detalle_inc'), COALESCE((SELECT MAX(id_detalle_inc) FROM detalle_activos_incorporacion), 1), true);
SELECT setval(pg_get_serial_sequence('solicitudes_dotacion', 'id_solicitud_dotacion'), COALESCE((SELECT MAX(id_solicitud_dotacion) FROM solicitudes_dotacion), 1), true);
SELECT setval(pg_get_serial_sequence('registro_historico_custodio', 'id_historico_custodio'), COALESCE((SELECT MAX(id_historico_custodio) FROM registro_historico_custodio), 1), true);
SELECT setval(pg_get_serial_sequence('registro_historico_activo', 'id_historico_activo'), COALESCE((SELECT MAX(id_historico_activo) FROM registro_historico_activo), 1), true);
SELECT setval(pg_get_serial_sequence('codigos_antiguos_activo', 'id_codigo_antiguo'), COALESCE((SELECT MAX(id_codigo_antiguo) FROM codigos_antiguos_activo), 1), true);
SELECT setval(pg_get_serial_sequence('activo_historico', 'id_activo_historico'), COALESCE((SELECT MAX(id_activo_historico) FROM activo_historico), 1), true);
SELECT setval(pg_get_serial_sequence('historial_movimientos', 'id_movimiento'), COALESCE((SELECT MAX(id_movimiento) FROM historial_movimientos), 1), true);
SELECT setval(pg_get_serial_sequence('evidencias_digitales', 'id_evidencia'), COALESCE((SELECT MAX(id_evidencia) FROM evidencias_digitales), 1), true);
SELECT setval(pg_get_serial_sequence('declaraciones_juradas', 'id_declaracion'), COALESCE((SELECT MAX(id_declaracion) FROM declaraciones_juradas), 1), true);
SELECT setval(pg_get_serial_sequence('detalle_declaracion_activos', 'id_detalle_declaracion'), COALESCE((SELECT MAX(id_detalle_declaracion) FROM detalle_declaracion_activos), 1), true);
