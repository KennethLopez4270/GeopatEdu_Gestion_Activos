-- =============================================================================
-- PROYECTO DE GRADO - GEOPAT-EDU
-- Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia
-- Gobierno Autónomo Municipal de La Paz (GAMLP)
--
-- Archivo: seed-data.sql
-- Base de Datos: bd_geopat_edu (PostgreSQL 15+ / PostGIS)
-- Descripción: Inserción de datos semilla realistas para las 24 tablas en orden
--              jerárquico referencial. Incluye reseteo y calibración de secuencias.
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
ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS tipo_baja integer NULL;
ALTER TABLE IF EXISTS historial_movimientos ADD COLUMN IF NOT EXISTS id_transferencia integer NULL;
ALTER TABLE IF EXISTS activos_fijos ADD COLUMN IF NOT EXISTS tipo_baja integer NULL;

-- =============================================================================
-- 1. MÓDULO PARÁMETROS
-- =============================================================================

-- Tabla: conceptos (Lookup General del Sistema)
-- Grupo 1: Roles de Usuario
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, 1, 'Administrador UBM', false, CURRENT_TIMESTAMP, 1),
(2, 1, 2, 'Inspector GAMLP', false, CURRENT_TIMESTAMP, 1),
(3, 1, 3, 'Dirección Municipal de Educación', false, CURRENT_TIMESTAMP, 1),
(4, 1, 4, 'Director de Unidad Educativa', false, CURRENT_TIMESTAMP, 1),
(5, 1, 5, 'Secretaría de Unidad Educativa', false, CURRENT_TIMESTAMP, 1),
(6, 1, 6, 'Conserje de Unidad Educativa', false, CURRENT_TIMESTAMP, 1);

-- Grupo 2: Niveles Escolares (1..5)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(7, 2, 1, 'Educación Inicial en Familia Comunitaria', false, CURRENT_TIMESTAMP, 1),
(8, 2, 2, 'Educación Primaria Comunitaria Vocacional', false, CURRENT_TIMESTAMP, 1),
(9, 2, 3, 'Educación Secundaria Comunitaria Productiva', false, CURRENT_TIMESTAMP, 1),
(10, 2, 4, 'Educación Especial', false, CURRENT_TIMESTAMP, 1),
(11, 2, 5, 'Educación de Personas Jóvenes y Adultas (Alternativa)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 3: Turnos Escolares (1..4)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(12, 3, 1, 'Turno Mañana', false, CURRENT_TIMESTAMP, 1),
(13, 3, 2, 'Turno Tarde', false, CURRENT_TIMESTAMP, 1),
(14, 3, 3, 'Turno Noche', false, CURRENT_TIMESTAMP, 1),
(15, 3, 4, 'Turno Continuo', false, CURRENT_TIMESTAMP, 1);

-- Grupo 4: Tipos de Uso de Ambiente (1..7)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(16, 4, 1, 'Aula Pedagógica Teórica', false, CURRENT_TIMESTAMP, 1),
(17, 4, 2, 'Dirección y Administración', false, CURRENT_TIMESTAMP, 1),
(18, 4, 3, 'Laboratorio Científico / Computación', false, CURRENT_TIMESTAMP, 1),
(19, 4, 4, 'Biblioteca y Sala de Lectura', false, CURRENT_TIMESTAMP, 1),
(20, 4, 5, 'Depósito / Almacén de Custodia', false, CURRENT_TIMESTAMP, 1),
(21, 4, 6, 'Sala Docente / Reuniones', false, CURRENT_TIMESTAMP, 1),
(22, 4, 7, 'Cancha / Espacio Polideportivo', false, CURRENT_TIMESTAMP, 1);

-- Grupo 5: Categoría de Espacio Físico (1..3)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(23, 5, 1, 'Espacio Cerrado Techado', false, CURRENT_TIMESTAMP, 1),
(24, 5, 2, 'Espacio Abierto al Aire Libre', false, CURRENT_TIMESTAMP, 1),
(25, 5, 3, 'Espacio Semicubierto / Tinglado', false, CURRENT_TIMESTAMP, 1);

-- Grupo 6: Categorías de Bienes Clasificador GAMLP (1..7)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(26, 6, 1, 'Mobiliario Escolar y de Oficina', false, CURRENT_TIMESTAMP, 1),
(27, 6, 2, 'Equipos de Computación y Comunicación', false, CURRENT_TIMESTAMP, 1),
(28, 6, 3, 'Maquinaria y Equipamiento Pedagógico', false, CURRENT_TIMESTAMP, 1),
(29, 6, 4, 'Instrumental de Laboratorio y Otros', false, CURRENT_TIMESTAMP, 1),
(81, 6, 5, 'Equipamiento Deportivo y Educación Física', false, CURRENT_TIMESTAMP, 1),
(82, 6, 6, 'Equipamiento de Educación Musical', false, CURRENT_TIMESTAMP, 1),
(83, 6, 7, 'Juegos y Material Didáctico', false, CURRENT_TIMESTAMP, 1);

-- Grupo 7: Origen de Adquisición
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(31, 7, 1, 'Compra Directa Institucional GAMLP', false, CURRENT_TIMESTAMP, 1),
(32, 7, 2, 'Donación Institucional / ONG', false, CURRENT_TIMESTAMP, 1),
(33, 7, 3, 'Dotación Ministerio / Aporte Padres', false, CURRENT_TIMESTAMP, 1);

-- Grupo 8: Estados Físicos del Activo (1..4)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(36, 8, 1, 'Bueno (Plenamente funcional)', false, CURRENT_TIMESTAMP, 1),
(37, 8, 2, 'Regular (Desgaste menor sin afectar uso)', false, CURRENT_TIMESTAMP, 1),
(38, 8, 3, 'Malo (Requiere reparación o mantenimiento)', false, CURRENT_TIMESTAMP, 1),
(39, 8, 4, 'Daño Grave / Irreparable (Inoperativo)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 9: Estados Legales del Activo (1..4)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(44, 9, 1, 'Activo Oficial (En servicio)', false, CURRENT_TIMESTAMP, 1),
(45, 9, 2, 'Custodia Pendiente (En proceso de traspaso)', false, CURRENT_TIMESTAMP, 1),
(46, 9, 3, 'Congelado por Trámite de Baja', false, CURRENT_TIMESTAMP, 1),
(47, 9, 4, 'Baja Definitiva (Desincorporado)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 10: Tipos de Movimiento de Trazabilidad
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(48, 10, 1, 'Asignación Inicial de Custodia', false, CURRENT_TIMESTAMP, 1),
(49, 10, 2, 'Traslado de Ambiente Interno', false, CURRENT_TIMESTAMP, 1),
(50, 10, 3, 'Traspaso de Custodia Personal (Relevo)', false, CURRENT_TIMESTAMP, 1),
(51, 10, 4, 'Traspaso Interinstitucional', false, CURRENT_TIMESTAMP, 1),
(52, 10, 5, 'Reasignación Masiva UBM', false, CURRENT_TIMESTAMP, 1),
(53, 10, 6, 'Solicitud de Baja Definitiva', false, CURRENT_TIMESTAMP, 1),
(54, 10, 7, 'Mantenimiento / Reparación Técnica', false, CURRENT_TIMESTAMP, 1),
(55, 10, 8, 'Inspección Física In Situ Georreferenciada', false, CURRENT_TIMESTAMP, 1),
(95, 10, 9, 'Transferencia de Custodia entre U.E.', false, CURRENT_TIMESTAMP, 1);

-- Grupo 11: Estados de Movimiento / Flujo de Trámite
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(56, 11, 1, 'PENDIENTE / EN_REVISION_DIRECTOR', false, CURRENT_TIMESTAMP, 1),
(57, 11, 2, 'PENDIENTE_FIRMA_ENTRANTE', false, CURRENT_TIMESTAMP, 1),
(58, 11, 3, 'PENDIENTE_APROBACION_UBM', false, CURRENT_TIMESTAMP, 1),
(59, 11, 4, 'APROBADO_UBM', false, CURRENT_TIMESTAMP, 1),
(60, 11, 5, 'OBSERVADO / RECHAZADO', false, CURRENT_TIMESTAMP, 1),
(61, 11, 6, 'RECHAZADO_DEFINITIVO', false, CURRENT_TIMESTAMP, 1);

-- Grupo 12: Tipos de Código Histórico / Antiguo
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(62, 12, 1, 'Código Sistema SISPAM GAMLP', false, CURRENT_TIMESTAMP, 1),
(63, 12, 2, 'Etiqueta Código de Barras Berthin', false, CURRENT_TIMESTAMP, 1),
(64, 12, 3, 'Placa Metálica Remachada Previa', false, CURRENT_TIMESTAMP, 1),
(65, 12, 4, 'Código de Inventario Físico Escrito', false, CURRENT_TIMESTAMP, 1);

-- Grupo 13: Tipos de Acta Declaración Jurada (1..4)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(66, 13, 1, 'Acta de Inicio de Gestión Escolar', false, CURRENT_TIMESTAMP, 1),
(67, 13, 2, 'Acta de Medio Término (Receso Invernal)', false, CURRENT_TIMESTAMP, 1),
(68, 13, 3, 'Acta de Cierre de Gestión Escolar', false, CURRENT_TIMESTAMP, 1),
(69, 13, 4, 'Acta Extraordinaria por Relevo de Autoridad', false, CURRENT_TIMESTAMP, 1);

-- Grupo 14: Tipos de Notificación del Sistema
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(70, 14, 1, 'Alerta de Baja / Daño Grave de Activo', false, CURRENT_TIMESTAMP, 1),
(71, 14, 2, 'Solicitud de Traslado / Traspaso Pendiente', false, CURRENT_TIMESTAMP, 1),
(72, 14, 3, 'Solicitud de Incorporación Aprobada', false, CURRENT_TIMESTAMP, 1),
(73, 14, 4, 'Despacho de Solicitud de Dotación', false, CURRENT_TIMESTAMP, 1),
(74, 14, 5, 'Discrepancia Geofencing Fuera de Perímetro', false, CURRENT_TIMESTAMP, 1),
(75, 14, 6, 'Denuncia Ciudadana de Transparencia', false, CURRENT_TIMESTAMP, 1);

-- Grupo 15: Tipos de Alcance de Acta y Relevo
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(76, 15, 1, 'Solo Exclusivos', false, CURRENT_TIMESTAMP, 1),
(77, 15, 2, 'Solo Compartidos', false, CURRENT_TIMESTAMP, 1),
(78, 15, 3, 'Completa (Total Predio)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 16: Tipos de Origen de Dotación
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(79, 16, 1, 'Solicitud del Director', false, CURRENT_TIMESTAMP, 1),
(80, 16, 2, 'De Oficio (DME)', false, CURRENT_TIMESTAMP, 1);

-- Grupo 17: Tipos de Baja Patrimonial (1..6)
INSERT INTO conceptos (concepto_id, grupo_id, codigo, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(84, 17, 1, 'Deterioro o Desgaste Irreparable', false, CURRENT_TIMESTAMP, 1),
(85, 17, 2, 'Obsolescencia Tecnológica o Funcional', false, CURRENT_TIMESTAMP, 1),
(86, 17, 3, 'Robo o Hurto', false, CURRENT_TIMESTAMP, 1),
(87, 17, 4, 'Extravío o Pérdida', false, CURRENT_TIMESTAMP, 1),
(88, 17, 5, 'Siniestro o Caso Fortuito', false, CURRENT_TIMESTAMP, 1),
(89, 17, 6, 'Destrucción Accidental o Vandalismo', false, CURRENT_TIMESTAMP, 1);

-- Tabla: notificaciones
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

-- Tabla: subalcaldias (Macrodistritos oficiales de La Paz)
INSERT INTO subalcaldias (id_subalcaldia, nombre_subalcaldia) VALUES
(1, 'Macrodistrito San Antonio'),
(2, 'Macrodistrito Centro'),
(3, 'Macrodistrito Cotahuma'),
(4, 'Macrodistrito Max Paredes'),
(5, 'Macrodistrito Periférica'),
(6, 'Macrodistrito Sur'),
(7, 'Macrodistrito Mallasa');

-- Tabla: distritos_municipales
INSERT INTO distritos_municipales (id_distrito, numero_distrito, id_subalcaldia) VALUES
(1, 14, 1),
(2, 1, 2),
(3, 7, 3),
(4, 3, 4);

-- Tabla: sie_infraestructura (Exactamente 2 Predios Físicos Escolares en La Paz con polígonos WKT válidos)
INSERT INTO sie_infraestructura (id_sie_infraestructura, codigo_sie_infraestructura, nombre_edificio, area_poligono_gps, id_distrito, id_ue_responsable, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, '80730099', 'Módulo Educativo Copacabana', 'POLYGON((-68.1195 -16.4950, -68.1185 -16.4950, -68.1185 -16.4960, -68.1195 -16.4960, -68.1195 -16.4950))', 1, 1, false, CURRENT_TIMESTAMP, 1),
(2, '80730100', 'Complejo Escolar Simón Bolívar', 'POLYGON((-68.1350 -16.5020, -68.1340 -16.5020, -68.1340 -16.5030, -68.1350 -16.5030, -68.1350 -16.5020))', 2, 4, false, CURRENT_TIMESTAMP, 1);

-- Tabla: unidades_educativas (Exactamente 4 Colegios con Directores Titulares sincronizados 1-a-1)
INSERT INTO unidades_educativas (id_ue, id_sie_infraestructura, nombre_colegio, codigo_sie_academico, turno, nivel_educativo, cantidad_estudiantes, usuario_director_titular_actual, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, 'U.E. Copacabana "C" Secundaria', '80730091', 1, 3, 420, 7, false, CURRENT_TIMESTAMP, 1),
(2, 1, 'U.E. Copacabana Primaria', '80730092', 2, 2, 380, 4, false, CURRENT_TIMESTAMP, 1),
(3, 1, 'CEA Copacabana Nocturno', '80730093', 3, 5, 190, 8, false, CURRENT_TIMESTAMP, 1),
(4, 2, 'U.E. Simón Bolívar Central', '80730101', 1, 3, 30, 9, false, CURRENT_TIMESTAMP, 1);

-- Tabla: ambientes (10 Dependencias oficiales en 2 predios)
INSERT INTO ambientes (id_ambiente, id_sie_infraestructura, id_ue, nombre_ambiente, tipo_uso, categoria_espacio, nivel_escolar, capacidad_alumnos, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, 1, 'Dirección y Secretaría Secundaria', 1, 2, 3, 10, false, CURRENT_TIMESTAMP, 1),
(2, 1, NULL, 'Aula 101 - Multiuso Secundaria y Primaria', 2, 1, 3, 35, false, CURRENT_TIMESTAMP, 1),
(3, 1, NULL, 'Aula 102 - Multiuso Pedagógico', 2, 1, 2, 30, false, CURRENT_TIMESTAMP, 1),
(4, 1, NULL, 'Laboratorio de Computación e Informática', 2, 1, 3, 25, false, CURRENT_TIMESTAMP, 1),
(5, 1, 1, 'Depósito Exclusivo Secundaria', 1, 2, 3, 15, false, CURRENT_TIMESTAMP, 1),
(6, 1, 2, 'Dirección y Secretaría Primaria', 1, 2, 2, 10, false, CURRENT_TIMESTAMP, 1),
(7, 1, 3, 'Dirección y Kárdex CEA Nocturno', 1, 2, 3, 10, false, CURRENT_TIMESTAMP, 1),
(8, 2, 4, 'Dirección y Secretaría Simón Bolívar', 1, 2, 3, 10, false, CURRENT_TIMESTAMP, 1),
(9, 2, 4, 'Aula 201 - Simón Bolívar Central', 1, 1, 3, 35, false, CURRENT_TIMESTAMP, 1),
(10, 2, 4, 'Aula 202 - Simón Bolívar Central', 1, 1, 3, 35, false, CURRENT_TIMESTAMP, 1);

-- =============================================================================
-- 3. MÓDULO SEGURIDAD
-- =============================================================================

-- Tabla: usuarios (Contraseña en texto plano '123456' cifrada con BCrypt: $2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm)
INSERT INTO usuarios (id_usuario, rol, carnet_identidad, nombres, apellidos, contrasena_hash, id_ue, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, 1, '1000001', 'Gonzalo', 'Alarcón Quiroga', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', NULL, false, CURRENT_TIMESTAMP, 1),
(2, 2, '2000002', 'Marcelo', 'Vargas Luna', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', NULL, false, CURRENT_TIMESTAMP, 1),
(3, 3, '3000003', 'Miriam', 'Flores Salcedo', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', NULL, false, CURRENT_TIMESTAMP, 1),
(4, 4, '4000004', 'Víctor Hugo', 'Morales Mamani', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 2, false, CURRENT_TIMESTAMP, 1),
(5, 5, '5000005', 'Sonia', 'Quispe Condori', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(6, 6, '6000006', 'Raúl', 'Choque Huanca', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(7, 4, '4000007', 'Ramiro', 'Quispe Mamani', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 1, false, CURRENT_TIMESTAMP, 1),
(8, 4, '4000008', 'Elena', 'Choque Flores', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 3, false, CURRENT_TIMESTAMP, 1),
(9, 4, '4000009', 'Carlos', 'Mendoza Aliaga', '$2a$10$LVEU8m/lJJKRG0cjMj6WPe6u.feE/n8Q2DrgKNg0tK9/2S1Rwc.Bm', 4, false, CURRENT_TIMESTAMP, 1);

-- Tabla: bitacora_auditoria (Eventos representativos del sistema)
INSERT INTO bitacora_auditoria (id_log, id_usuario, accion_realizada, tabla_afectada, id_registro_afectado, detalle_cambio, ip_origen, coordenadas_gps, codigo_uuid_respaldo, fecha_hora) VALUES
(1, 1, 'AUTENTICACION', 'usuarios', 1, 'Inicio de sesión exitoso desde terminal central UBM.', '192.168.1.10', '-16.4955,-68.1330', '550e8400-e29b-41d4-a716-446655440010', CURRENT_TIMESTAMP - INTERVAL '10 days'),
(2, 3, 'CREACION', 'sie_infraestructura', 1, 'Registro de predio escolar Módulo Copacabana (SIE: 80730099) con delimitación poligonal GPS.', '192.168.1.25', '-16.4950,-68.1195', '550e8400-e29b-41d4-a716-446655440011', CURRENT_TIMESTAMP - INTERVAL '9 days'),
(3, 1, 'MIGRACION_EXCEL', 'registro_historico_custodio', 1, 'Procesamiento y consolidación de lote de migración Excel #1 con 5 bienes muebles heredados.', '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440012', CURRENT_TIMESTAMP - INTERVAL '8 days'),
(4, 7, 'CREACION', 'solicitudes_dotacion', 1, 'Solicitud de dotación escolar por incremento de alumnado remitida a la DME.', '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440013', CURRENT_TIMESTAMP - INTERVAL '7 days'),
(5, 3, 'DERIVACION_UBM', 'solicitudes_dotacion', 1, 'Derivación formal de solicitud de dotación #1 hacia la UBM.', '192.168.1.25', NULL, '550e8400-e29b-41d4-a716-446655440014', CURRENT_TIMESTAMP - INTERVAL '6 days'),
(6, 5, 'TRASLADO_AULA', 'historial_movimientos', 6, 'Solicitud de traslado de mobiliario pedagógico desde Dirección hacia Aula 101.', '192.168.2.18', '-16.4956,-68.1189', '550e8400-e29b-41d4-a716-446655440015', CURRENT_TIMESTAMP - INTERVAL '5 days'),
(7, 7, 'TRASLADO_AULA', 'historial_movimientos', 6, 'Visto Bueno directivo confirmando traslado interno de silla ergonómica.', '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440016', CURRENT_TIMESTAMP - INTERVAL '4 days'),
(8, 6, 'REPORTE_DANO', 'historial_movimientos', 4, 'Reporte de daño severo en pizarra acrílica (rajadura y deformación de marco).', '192.168.2.22', '-16.4957,-68.1191', '550e8400-e29b-41d4-a716-446655440017', CURRENT_TIMESTAMP - INTERVAL '3 days'),
(9, 7, 'DERIVACION_BAJA', 'historial_movimientos', 4, 'Derivación directiva de solicitud de baja a la UBM para dictamen técnico.', '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440018', CURRENT_TIMESTAMP - INTERVAL '2 days'),
(10, 1, 'RESOLUCION_UBM', 'activos_fijos', 11, 'Emisión de Resolución Administrativa UBM RES-UBM-BAJA-2026-001 autorizando baja definitiva de estante metálico.', '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440019', CURRENT_TIMESTAMP - INTERVAL '36 hours'),
(11, 4, 'INICIO_RELEVO', 'relevos_custodia', 1, 'Apertura de proceso de Relevo de Custodia Directiva por cambio de titularidad en UE Copacabana C Secundaria.', '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440020', CURRENT_TIMESTAMP - INTERVAL '24 hours'),
(12, 7, 'CIERRE_GESTION', 'declaraciones_juradas', 1, 'Emisión de Declaración Jurada Anual de Cierre Fiscal 2026 con balance de 10 activos.', '192.168.2.14', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440001', CURRENT_TIMESTAMP - INTERVAL '18 hours'),
(13, 1, 'HOMOLOGACION_CIERRE', 'declaraciones_juradas', 3, 'Homologación definitiva y archivo formal de cierre anual gestión 2025 UE Simón Bolívar Central.', '192.168.1.10', NULL, '550e8400-e29b-41d4-a716-446655440003', CURRENT_TIMESTAMP - INTERVAL '6 hours'),
(14, 6, 'INSPECCION_FISICA', 'historial_movimientos', 1, 'Auditoría física in situ con geocerca perimetral PostGIS en Aula 101.', '192.168.2.22', '-16.4955,-68.1190', '550e8400-e29b-41d4-a716-446655440021', CURRENT_TIMESTAMP - INTERVAL '1 hour');

-- =============================================================================
-- 4. MÓDULO INVENTARIO
-- =============================================================================

-- Tabla: catalogo_bienes (Catálogo municipal estandarizado)
INSERT INTO catalogo_bienes (id_catalogo, codigo_clasificador, nombre_bien, categoria, nivel_recomendado, descripcion, marca_baja, fecha_creacion, usuario_creacion) VALUES
(1, '43110', 'Pupitre Unipersonal Metálico', 1, 3, 'Mobiliario escolar con estructura de tubo de acero y tablero melamínico', false, CURRENT_TIMESTAMP, 1),
(2, '43111', 'Escritorio Administrativo de Dirección', 1, 3, 'Escritorio de 3 cajones con cerradura y acabado poliuretano', false, CURRENT_TIMESTAMP, 1),
(3, '43120', 'Silla Escolar Ergonómica', 1, 2, 'Silla escolar apilable con estructura reforzada anatómica', false, CURRENT_TIMESTAMP, 1),
(4, '43112', 'Mesa Bipersonal de Madera', 1, 2, 'Mesa pedagógica bipersonal de madera para trabajo colaborativo', false, CURRENT_TIMESTAMP, 1),
(5, '49110', 'Pizarra Acrílica Mural', 1, 3, 'Pizarra magnética blanca para marcador al agua 2.40x1.20m', false, CURRENT_TIMESTAMP, 1),
(6, '48110', 'Computadora de Escritorio Core i7', 2, 3, 'Equipo de cómputo Core i7 con 16GB RAM y monitor de 22 pulgadas', false, CURRENT_TIMESTAMP, 1),
(7, '48120', 'Proyector Multimedia Epson', 2, 3, 'Proyector multimedia interactivo alta resolución HDMI', false, CURRENT_TIMESTAMP, 1),
(8, '48130', 'Impresora Multifuncional Departamental', 2, 3, 'Impresora multifuncional de alta capacidad con escáner dúplex', false, CURRENT_TIMESTAMP, 1),
(9, '45110', 'Microscopio Binocular Óptico', 3, 3, 'Microscopio biológico profesional 1000x para docencia experimental', false, CURRENT_TIMESTAMP, 1),
(10, '43130', 'Estante Metálico de Archivo', 4, 3, 'Estante metálico de 5 niveles reforzado para kárdex y archivo institucional', false, CURRENT_TIMESTAMP, 1),
(11, '48140', 'Pizarra Interactiva Táctil Smart', 2, 3, 'Pantalla interactiva táctil 65 pulgadas 4K con software pedagógico', false, CURRENT_TIMESTAMP, 1),
(12, '45120', 'Balanza de Precisión Analítica', 3, 3, 'Balanza digital de precisión 0.01g para laboratorio de química', false, CURRENT_TIMESTAMP, 1),
(13, '43150', 'Torno y Cortadora de Banco', 4, 3, 'Maquinaria de carpintería y enseres para formación técnica tecnológica', false, CURRENT_TIMESTAMP, 1),
(14, '43113', 'Mesa para Computadora', 1, 3, 'Mesa escolar con estructura metálica y bandeja deslizable para teclado', false, CURRENT_TIMESTAMP, 1),
(15, '43114', 'Armario Metálico de Dos Puertas', 1, 3, 'Armario metálico con cerradura para resguardo de material pedagógico', false, CURRENT_TIMESTAMP, 1),
(16, '43115', 'Vitrina / Librero Escolar', 1, 3, 'Mueble de madera y vidrio para biblioteca y archivo de aula', false, CURRENT_TIMESTAMP, 1),
(17, '48111', 'Computadora Portátil (Laptop)', 2, 3, 'Equipo portátil para apoyo docente y prácticas estudiantiles', false, CURRENT_TIMESTAMP, 1),
(18, '48121', 'Televisor Smart TV 55 Pulgadas', 2, 3, 'Pantalla 4K para apoyo audiovisual en aula', false, CURRENT_TIMESTAMP, 1),
(19, '48131', 'Fotocopiadora Multifuncional', 2, 3, 'Equipo de copiado y escaneo de alto rendimiento para dirección y secretaría', false, CURRENT_TIMESTAMP, 1),
(20, '48141', 'Sistema de Sonido / Parlante Amplificado', 2, 3, 'Parlante portátil amplificado con micrófono para actos cívicos', false, CURRENT_TIMESTAMP, 1),
(21, '48150', 'Router / Switch de Red Institucional', 2, 3, 'Equipo de conectividad y distribución de red para laboratorio o dirección', false, CURRENT_TIMESTAMP, 1),
(22, '45130', 'Kit Educativo de Robótica y Electrónica', 3, 3, 'Kit didáctico con microcontroladores y sensores para formación técnica', false, CURRENT_TIMESTAMP, 1),
(23, '45140', 'Instrumento Musical de Banda Escolar', 6, 3, 'Instrumento de percusión o viento para banda estudiantil', false, CURRENT_TIMESTAMP, 1),
(24, '43160', 'Casillero Metálico Escolar (Locker)', 4, 3, 'Locker metálico de múltiples compartimentos con porta candado', false, CURRENT_TIMESTAMP, 1),
(25, '43170', 'Calefactor / Estufa Eléctrica de Aula', 4, 3, 'Equipo térmico de seguridad para aulas en clima frío', false, CURRENT_TIMESTAMP, 1),
(26, '45210', 'Set de Balones Deportivos', 5, 3, 'Balones reglamentarios de fútbol, básquetbol y voleibol para educación física', false, CURRENT_TIMESTAMP, 1),
(27, '45220', 'Colchoneta de Gimnasia Escolar', 5, 3, 'Colchoneta de espuma de alta densidad con forro impermeable', false, CURRENT_TIMESTAMP, 1),
(28, '45230', 'Tablero y Aro de Básquetbol', 5, 3, 'Tablero acrílico o metálico con aro reglamentario para cancha escolar', false, CURRENT_TIMESTAMP, 1),
(29, '45240', 'Mesa de Tenis de Mesa (Ping-Pong)', 5, 3, 'Mesa plegable reglamentaria con red para prácticas deportivas', false, CURRENT_TIMESTAMP, 1),
(30, '45250', 'Arco y Red Deportiva Multiuso', 5, 3, 'Estructura metálica portátil con red para futsal o voleibol', false, CURRENT_TIMESTAMP, 1),
(31, '45310', 'Teclado / Órgano Electrónico Escolar', 6, 3, 'Teclado musical de 61 teclas para enseñanza de educación musical', false, CURRENT_TIMESTAMP, 1),
(32, '45320', 'Guitarra Acústica Pedagógica', 6, 3, 'Guitarra clásica de estudio para clases de música escolar', false, CURRENT_TIMESTAMP, 1),
(33, '45330', 'Set de Instrumentos Folklóricos', 6, 3, 'Conjunto de instrumentos tradicionales (zampoña, quena, bombo) para aula', false, CURRENT_TIMESTAMP, 1),
(34, '45410', 'Set de Rompecabezas Educativos', 7, 1, 'Colección de rompecabezas pedagógicos para nivel inicial y primaria', false, CURRENT_TIMESTAMP, 1),
(35, '45420', 'Juego de Bloques Lógicos y Construcción', 7, 1, 'Kit didáctico de encaje y geometría para razonamiento lógico', false, CURRENT_TIMESTAMP, 1),
(36, '45430', 'Tablero y Piezas de Ajedrez Escolar', 7, 2, 'Set de ajedrez educativo para desarrollo de pensamiento estratégico', false, CURRENT_TIMESTAMP, 1),
(37, '45440', 'Ábaco y Kit de Psicomotricidad Inicial', 7, 1, 'Material manipulativo de conteo y motricidad fina para aula', false, CURRENT_TIMESTAMP, 1);

-- Tabla: activos_fijos (52 activos patrimoniales con códigos Luhn de 15 dígitos)
INSERT INTO activos_fijos (id_activo, codigo_patrimonial, origen_adquisicion, estado_fisico, es_operativo, usuario_custodio, estado_legal, id_ambiente, id_catalogo, marca_baja, fecha_creacion, usuario_creacion) VALUES
-- EDIFICIO 1 (Copacabana): 15 activos (10 operativos Cat 1 -> Déficit Crítico con matrícula 420: Saldo = -410)
(1, '100000000000017', 1, 1, true, 7, 1, 1, 2, false, CURRENT_TIMESTAMP, 1),
(2, '100000000000025', 1, 1, true, 7, 1, 1, 3, false, CURRENT_TIMESTAMP, 1),
(3, '100000000000033', 1, 1, true, 7, 1, 1, 6, false, CURRENT_TIMESTAMP, 1),
(4, '100000000000041', 1, 1, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
(5, '100000000000059', 1, 1, true, 4, 1, 2, 1, false, CURRENT_TIMESTAMP, 1),
(6, '100000000000067', 1, 1, true, 4, 1, 2, 5, false, CURRENT_TIMESTAMP, 1),
(7, '100000000000075', 1, 1, true, 4, 1, 3, 1, false, CURRENT_TIMESTAMP, 1),
(8, '100000000000083', 1, 1, true, 4, 1, 3, 1, false, CURRENT_TIMESTAMP, 1),
(9, '100000000000091', 1, 1, true, 4, 1, 4, 6, false, CURRENT_TIMESTAMP, 1),
(10, '100000000000108', 1, 3, false, 7, 3, 5, 5, false, CURRENT_TIMESTAMP, 1), -- Dañado / Baja en trámite
(11, '100000000000116', 1, 4, false, 7, 3, 5, 10, true, CURRENT_TIMESTAMP, 1), -- Baja aprobada con resolución
(12, '100000000000124', 1, 1, true, 4, 1, 6, 2, false, CURRENT_TIMESTAMP, 1),
(13, '100000000000132', 1, 1, true, 4, 1, 6, 3, false, CURRENT_TIMESTAMP, 1),
(14, '100000000000140', 1, 1, true, 8, 1, 7, 2, false, CURRENT_TIMESTAMP, 1),
(15, '100000000000158', 1, 1, true, 8, 1, 7, 10, false, CURRENT_TIMESTAMP, 1),
-- EDIFICIO 2 (Simón Bolívar): 37 activos (36 operativos Cat 1 -> Equilibrado/Superávit con matrícula 30: Saldo = +6)
(16, '100000000000166', 1, 1, true, 9, 1, 8, 2, false, CURRENT_TIMESTAMP, 1),
(17, '100000000000174', 1, 1, true, 9, 1, 8, 3, false, CURRENT_TIMESTAMP, 1),
(18, '100000000000182', 1, 1, true, 9, 1, 8, 6, false, CURRENT_TIMESTAMP, 1),
(19, '100000000000190', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(20, '100000000000207', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(21, '100000000000215', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(22, '100000000000223', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(23, '100000000000231', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(24, '100000000000249', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(25, '100000000000257', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(26, '100000000000265', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(27, '100000000000273', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(28, '100000000000281', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(29, '100000000000299', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(30, '100000000000306', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(31, '100000000000314', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(32, '100000000000322', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(33, '100000000000330', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(34, '100000000000348', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(35, '100000000000356', 1, 1, true, 9, 1, 9, 1, false, CURRENT_TIMESTAMP, 1),
(36, '100000000000364', 1, 1, true, 9, 1, 9, 5, false, CURRENT_TIMESTAMP, 1),
(37, '100000000000372', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(38, '100000000000380', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(39, '100000000000398', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(40, '100000000000405', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(41, '100000000000413', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(42, '100000000000421', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(43, '100000000000439', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(44, '100000000000447', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(45, '100000000000455', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(46, '100000000000463', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(47, '100000000000471', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(48, '100000000000489', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(49, '100000000000497', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(50, '100000000000504', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(51, '100000000000512', 1, 1, true, 9, 1, 10, 1, false, CURRENT_TIMESTAMP, 1),
(52, '100000000000520', 1, 1, true, 9, 1, 10, 5, false, CURRENT_TIMESTAMP, 1);

-- Tabla: solicitudes_incorporacion (Expediente de donación)
INSERT INTO solicitudes_incorporacion (id_solicitud_inc, id_ue, usuario_director, usuario_evaluador_ubm, origen_incorporacion, documento_acta, estado_tramite, observacion, fecha_registro, estado_fisico, costo_estimado) VALUES
(1, 1, 7, 1, 2, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 2, 'Donación de equipamiento de computación validada y catalogada por UBM', CURRENT_TIMESTAMP - INTERVAL '15 days', 1, 6350.00);

-- Tabla: detalle_activos_incorporacion
INSERT INTO detalle_activos_incorporacion (id_detalle_inc, id_solicitud_inc, id_ambiente, id_catalogo, nombre_bien, estado_fisico, descripcion_caracteristicas, costo_adquisicion, foto_evidencia) VALUES
(1, 1, 4, 6, 'Computadora Core i7 Donada', 1, 'Equipo completo donado por Fundación Viva con monitor 22 pulgadas', 4500.00, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'));

-- Tabla: solicitudes_dotacion (1 Solicitud Director, 1 De Oficio DME)
INSERT INTO solicitudes_dotacion (id_solicitud_dotacion, id_ue, id_catalogo, tipo_origen, descripcion_pedido, justificacion, cantidad, saldo_al_solicitar, estado_flujo, fecha_solicitud, fecha_derivacion, usuario_solicitante, usuario_director, usuario_dir_educacion, usuario_ubm) VALUES
(1, 1, 1, 1, 'Dotación de 50 pupitres unipersonales para mitigación de déficit crítico', 'Déficit severo por incremento de matrícula en secundaria primer grado', 50, -410, 2, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP - INTERVAL '2 days', 7, 7, 3, 1),
(2, 2, 2, 2, 'Dotación de oficio por DME: 10 escritorios para aulas pedagógicas', 'Asignación programada en el Plan Operativo Anual (POA) de la DME', 10, -410, 1, CURRENT_TIMESTAMP - INTERVAL '1 day', NULL, 3, 4, 3, NULL);

-- =============================================================================
-- 5. MÓDULO MIGRACIÓN HISTÓRICA
-- =============================================================================

-- Tabla: registro_historico_custodio
INSERT INTO registro_historico_custodio (id_historico_custodio, usuario_registro, macrodistrito, codigo_sie, centro_educativo, turno, nombre_director, ci_director, fecha_documento_original, fecha_carga_sistema, estado_lote) VALUES
(1, 1, 'San Antonio', '80730091', 'Unidad Educativa Copacabana "C"', 'Mañana', 'Lic. René Gutiérrez Ramos', '2345678 LP', '2018-02-15 08:30:00', CURRENT_TIMESTAMP - INTERVAL '30 days', 3);

-- Tabla: registro_historico_activo
INSERT INTO registro_historico_activo (id_historico_activo, descripcion_original, estado_original, dotacion_original, ubicacion_original, observaciones_excel, id_historico_custodio) VALUES
(1, 'Pupitre escolar unipersonal fierro y madera aglomerada', 'REGULAR', 'GAMLP 2015', 'Aula 1 Bloque Central', 'Etiqueta original con código de barras Berthin legible', 1),
(2, 'Escritorio pedagógico de madera 3 gavetas con chapa', 'BUENO', 'GAMLP 2017', 'Dirección Administrativa', 'Mobiliario en buen estado de conservación', 1),
(3, 'Pizarra acrílica blanca mural 2.40x1.20m', 'BUENO', 'Dotación GAMLP 2019', 'Aula 102 - Primaria', 'Superficie magnética de aluminio reforzado', 1),
(4, 'Computadora de escritorio Core i3 de ensamblaje municipal', 'REGULAR', 'GAMLP 2016', 'Sala de Profesores', 'Equipo de cómputo con monitor de 19 pulgadas', 1),
(5, 'Estante metálico de archivo 5 niveles color plomo', 'BUENO', 'Dotación GAMLP 2018', 'Secretaría Escolar', 'Estante metálico para kárdex y archivo de notas', 1);

-- Tabla: codigos_antiguos_activo
INSERT INTO codigos_antiguos_activo (id_codigo_antiguo, id_historico_activo, tipo_codigo, valor_codigo) VALUES
(1, 1, 1, 'SISPAM-SA-2015-0892'),
(2, 1, 2, 'BERTHIN-LPZ-44120'),
(3, 2, 1, 'SISPAM-SA-2017-0104'),
(4, 3, 2, 'BERTHIN-LPZ-51204'),
(5, 4, 1, 'SISPAM-SA-2016-0955'),
(6, 4, 2, 'BERTHIN-LPZ-38291'),
(7, 5, 3, 'PLACA-GAMLP-8841');

-- Tabla: activo_historico
INSERT INTO activo_historico (id_activo_historico, fecha_vinculacion, id_activo, id_historico_activo) VALUES
(1, CURRENT_TIMESTAMP - INTERVAL '25 days', 1, 1),
(2, CURRENT_TIMESTAMP - INTERVAL '25 days', 4, 2);

-- =============================================================================
-- 6. MÓDULO TRAZABILIDAD
-- =============================================================================

-- Tabla: historial_movimientos
INSERT INTO historial_movimientos (id_movimiento, id_activo, tipo_movimiento, estado_movimiento, usuario_emisor, usuario_receptor, usuario_autorizador, id_ambiente_origen, id_ambiente_destino, fecha_hora_movimiento, fecha_autorizacion, codigo_verificacion_uuid, observaciones, esta_sellado, evidencia_foto, dictamen_ubm, nro_resolucion_respaldo) VALUES
(1, 1, 1, 4, 1, 7, 1, NULL, 1, CURRENT_TIMESTAMP - INTERVAL '60 days', CURRENT_TIMESTAMP - INTERVAL '60 days', 'a1b2c3d4-e5f6-7a8b-9c0d-1e2f3a4b5c6d', 'Alta patrimonial inicial. Dotación municipal GAMLP.', false, NULL, NULL, NULL),
(2, 4, 3, 2, 4, 7, NULL, 2, 2, CURRENT_TIMESTAMP - INTERVAL '2 days', NULL, 'relevo11-2222-3333-4444-555555555555', 'Trámite de relevo de custodia abierto. Entrega de activo compartido por Director Saliente.', false, NULL, NULL, NULL),
(3, 5, 3, 2, 4, 7, NULL, 2, 2, CURRENT_TIMESTAMP - INTERVAL '2 days', NULL, 'relevo11-2222-3333-4444-555555555556', 'Trámite de relevo de custodia abierto. Entrega de activo compartido por Director Saliente.', false, NULL, NULL, NULL),
(4, 10, 6, 3, 7, NULL, NULL, 5, 5, CURRENT_TIMESTAMP - INTERVAL '3 days', NULL, 'danos-0001-aaaa-bbbb-cccccccccccc', 'Pizarra acrílica con rajadura severa y marco desprendido. Derivada por Director a UBM para dictamen de baja.', false, NULL, 'V°B° DIRECTIVO: Remitido a UBM para evaluación técnica.', NULL),
(5, 11, 6, 4, 4, NULL, 1, 5, 5, CURRENT_TIMESTAMP - INTERVAL '15 days', CURRENT_TIMESTAMP - INTERVAL '12 days', 'danos-0002-aaaa-bbbb-cccccccccccc', 'Estante metálico con corrosión profunda y colapso de bandejas.', true, NULL, 'DICTAMEN UBM FAVORABLE: Bien no apto para uso escolar.', 'RES-UBM-BAJA-2026-001'),
(6, 2, 2, 4, 7, 7, 7, 1, 2, CURRENT_TIMESTAMP - INTERVAL '10 days', CURRENT_TIMESTAMP - INTERVAL '10 days', 'traslado-0001-bbbb-cccc-dddddddddddd', 'Reasignación de silla ergonómica para refuerzo pedagógico en Aula 101.', false, NULL, NULL, NULL);

-- Tabla: evidencias_digitales
INSERT INTO evidencias_digitales (id_evidencia, id_movimiento, archivo_fotografia, codigo_verificacion_uuid, fecha_subida) VALUES
(1, 4, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 'a1b2c3d4-e5f6-4789-a012-3456789abcde', CURRENT_TIMESTAMP - INTERVAL '3 days'),
(2, 5, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), 'e5f6a1b2-c3d4-4789-b012-789abcdef012', CURRENT_TIMESTAMP - INTERVAL '15 days');

-- Tabla: relevos_custodia (1 expediente oficial de relevo abierto / Doble Jurisdicción)
INSERT INTO relevos_custodia (id_relevo, id_ue, id_director_saliente, id_director_entrante, estado_relevo, tipo_alcance, fecha_inicio_proceso, fecha_limite_estimada) VALUES
(1, 1, 4, 7, 'PENDIENTE_FIRMA', 3, CURRENT_TIMESTAMP - INTERVAL '3 days', CURRENT_TIMESTAMP + INTERVAL '12 days');

-- Tabla: declaraciones_juradas (Cierre de Gestión)
INSERT INTO declaraciones_juradas (id_declaracion, codigo_verificacion_uuid, tipo_acta, total_activos_validados, fecha_firma_digital, esta_sellado, documento_pdf, documento_sellado, fecha_sellado, id_sie_infraestructura, usuario_director, id_ue, gestion, estado_declaracion, observacion, dictamen_ubm, total_operativos, total_no_operativos, total_bajas) VALUES
(1, '550e8400-e29b-41d4-a716-446655440001', 1, 10, CURRENT_TIMESTAMP - INTERVAL '5 days', false, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), NULL, NULL, 1, 7, 1, 2026, 1, 'Cierre anual preliminar generado por Dirección. Pendiente de firma y sello físico.', NULL, 8, 2, 1),
(2, '550e8400-e29b-41d4-a716-446655440002', 1, 10, CURRENT_TIMESTAMP - INTERVAL '2 days', true, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), CURRENT_TIMESTAMP - INTERVAL '1 days', 1, 7, 1, 2026, 3, 'Acta y declaración jurada firmada y sellada por Dirección de la UE Copacabana C Secundaria. Remitida a la UBM para consolidación patrimonial.', NULL, 9, 1, 0),
(3, '550e8400-e29b-41d4-a716-446655440003', 1, 12, CURRENT_TIMESTAMP - INTERVAL '60 days', true, decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), decode('255044462d312e340a25c3a4c3bcc3b6c39f0a', 'hex'), CURRENT_TIMESTAMP - INTERVAL '58 days', 2, 9, 4, 2025, 4, 'Cierre de gestión escolar 2025 debidamente sustentado y verificado.', 'APROBADO Y CONSOLIDADO. Inventario físico coincide con registros del padrón municipal de bienes de la UBM.', 11, 1, 0);

-- Tabla: detalle_declaracion_activos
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
(13, 3, 1, true, 19);

-- =============================================================================
-- 7. CALIBRACIÓN Y SINCRONIZACIÓN DE TODAS LAS SECUENCIAS (24 TABLAS)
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
SELECT setval(pg_get_serial_sequence('relevos_custodia', 'id_relevo'), COALESCE((SELECT MAX(id_relevo) FROM relevos_custodia), 1), true);
SELECT setval(pg_get_serial_sequence('declaraciones_juradas', 'id_declaracion'), COALESCE((SELECT MAX(id_declaracion) FROM declaraciones_juradas), 1), true);
SELECT setval(pg_get_serial_sequence('detalle_declaracion_activos', 'id_detalle_declaracion'), COALESCE((SELECT MAX(id_detalle_declaracion) FROM detalle_declaracion_activos), 1), true);
