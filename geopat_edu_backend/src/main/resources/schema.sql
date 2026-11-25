-- =============================================================================
-- PROYECTO DE GRADO - GEOPAT-EDU
-- Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia
-- Gobierno Autónomo Municipal de La Paz (GAMLP)
--
-- Archivo: 01_schema_bd_geopat_edu.sql
-- Base de Datos: bd_geopat_edu (PostgreSQL 15+ / PostGIS)
-- Descripción: Creación limpia y ordenada de las 22 tablas con llaves primarias
--              SERIAL, columnas normativas actualizadas y llaves foráneas.
-- =============================================================================

-- -----------------------------------------------------------------------------
-- 0. EXTENSIONES POSTGRESQL (Opcionales - Desactivadas para compatibilidad nativa)
-- Las columnas espaciales y de trazabilidad operan como VARCHAR con algoritmos
-- espaciales (Ray-Casting) y UUIDs gestionados de forma nativa por Spring Boot / Java.
-- -----------------------------------------------------------------------------
-- CREATE EXTENSION IF NOT EXISTS postgis;
-- CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- =============================================================================
-- BLOQUE 1: MÓDULO PARÁMETROS
-- =============================================================================

-- 1. Tabla: conceptos (Lookup general de opciones, roles, estados y dominios)
CREATE TABLE IF NOT EXISTS conceptos (
    concepto_id SERIAL NOT NULL,
    grupo_id int NOT NULL,
    codigo int NOT NULL,
    descripcion varchar(120) NOT NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NOT NULL,
    CONSTRAINT conceptos_pk PRIMARY KEY (concepto_id),
    CONSTRAINT uq_conceptos_grupo_codigo UNIQUE (grupo_id, codigo)
);

-- 2. Tabla: notificaciones (Buzón transversal desacoplado de alertas del sistema)
CREATE TABLE IF NOT EXISTS notificaciones (
    id_notificacion SERIAL NOT NULL,
    usuario_destino int NULL,
    rol_destino int NULL,
    tipo_notificacion int NOT NULL,
    titulo_alerta varchar(255) NOT NULL,
    mensaje_alerta TEXT NOT NULL,
    leido boolean NOT NULL DEFAULT false,
    fecha_emision timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_leido timestamp NULL,
    CONSTRAINT notificaciones_pk PRIMARY KEY (id_notificacion)
);

-- =============================================================================
-- BLOQUE 2: MÓDULO INFRAESTRUCTURA
-- =============================================================================

-- 3. Tabla: subalcaldias (Macrodistritos municipales de La Paz)
CREATE TABLE IF NOT EXISTS subalcaldias (
    id_subalcaldia SERIAL NOT NULL,
    nombre_subalcaldia varchar(100) NOT NULL,
    CONSTRAINT subalcaldias_pk PRIMARY KEY (id_subalcaldia)
);

-- 4. Tabla: distritos_municipales (Subdivisiones distritales por macrodistrito)
CREATE TABLE IF NOT EXISTS distritos_municipales (
    id_distrito SERIAL NOT NULL,
    numero_distrito int NOT NULL,
    id_subalcaldia int NOT NULL,
    CONSTRAINT distritos_municipales_pk PRIMARY KEY (id_distrito)
);

-- 5. Tabla: sie_infraestructura (Predios o edificios escolares físicos)
CREATE TABLE IF NOT EXISTS sie_infraestructura (
    id_sie_infraestructura SERIAL NOT NULL,
    codigo_sie_infraestructura varchar(50) NOT NULL,
    nombre_edificio varchar(150) NOT NULL,
    area_poligono_gps varchar(255) NOT NULL,
    id_distrito int NOT NULL,
    id_ue_responsable int NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    CONSTRAINT sie_infraestructura_pk PRIMARY KEY (id_sie_infraestructura),
    CONSTRAINT uq_sie_infraestructura_codigo UNIQUE (codigo_sie_infraestructura)
);

-- 6. Tabla: unidades_educativas (Colegios que funcionan dentro del predio)
CREATE TABLE IF NOT EXISTS unidades_educativas (
    id_ue SERIAL NOT NULL,
    id_sie_infraestructura int NOT NULL,
    nombre_colegio varchar(150) NOT NULL,
    codigo_sie_academico varchar(50) NOT NULL,
    turno int NOT NULL,
    nivel_educativo int NOT NULL,
    cantidad_estudiantes int NOT NULL,
    usuario_director_titular_actual int NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    CONSTRAINT unidades_educativas_pk PRIMARY KEY (id_ue),
    CONSTRAINT uq_unidades_educativas_codigo UNIQUE (codigo_sie_academico)
);

-- 7. Tabla: ambientes (Aulas, laboratorios y dependencias del predio)
CREATE TABLE IF NOT EXISTS ambientes (
    id_ambiente SERIAL NOT NULL,
    id_sie_infraestructura int NOT NULL,
    id_ue int NULL,
    nombre_ambiente varchar(100) NOT NULL,
    tipo_uso int NOT NULL,
    categoria_espacio int NOT NULL,
    nivel_escolar int NOT NULL,
    capacidad_alumnos int NOT NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    CONSTRAINT ambientes_pk PRIMARY KEY (id_ambiente)
);

-- =============================================================================
-- BLOQUE 3: MÓDULO SEGURIDAD
-- =============================================================================

-- 8. Tabla: usuarios (Cuentas del personal administrativo, técnico y escolar)
CREATE TABLE IF NOT EXISTS usuarios (
    id_usuario SERIAL NOT NULL,
    rol int NOT NULL,
    carnet_identidad varchar(50) NOT NULL,
    nombres varchar(100) NOT NULL,
    apellidos varchar(100) NOT NULL,
    contrasena_hash varchar(255) NOT NULL,
    id_ue int NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    CONSTRAINT usuarios_pk PRIMARY KEY (id_usuario),
    CONSTRAINT uq_usuarios_ci UNIQUE (carnet_identidad)
);

-- 9. Tabla: bitacora_auditoria (Registro inmutable de trazabilidad y accesos)
CREATE TABLE IF NOT EXISTS bitacora_auditoria (
    id_log SERIAL NOT NULL,
    id_usuario int NOT NULL,
    accion_realizada varchar(150) NOT NULL,
    ip_origen varchar(50) NOT NULL,
    coordenadas_gps varchar(100) NULL,
    codigo_uuid_respaldo varchar(36) NULL,
    tabla_afectada varchar(100) NULL,
    id_registro_afectado int NULL,
    detalle_cambio text NULL,
    fecha_hora timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT bitacora_auditoria_pk PRIMARY KEY (id_log)
);

-- =============================================================================
-- BLOQUE 4: MÓDULO INVENTARIO
-- =============================================================================

-- 10. Tabla: catalogo_bienes (Catálogo municipal clasificador estandarizado)
CREATE TABLE IF NOT EXISTS catalogo_bienes (
    id_catalogo SERIAL NOT NULL,
    codigo_clasificador varchar(20) NOT NULL,
    nombre_bien varchar(100) NOT NULL,
    categoria int NOT NULL,
    nivel_recomendado int NULL,
    descripcion varchar(255) NOT NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    CONSTRAINT catalogo_bienes_pk PRIMARY KEY (id_catalogo),
    CONSTRAINT uq_catalogo_bienes_codigo UNIQUE (codigo_clasificador)
);

-- 11. Tabla: activos_fijos (Inventario oficial de activos físicos asignados)
CREATE TABLE IF NOT EXISTS activos_fijos (
    id_activo SERIAL NOT NULL,
    codigo_patrimonial varchar(50) NOT NULL,
    origen_adquisicion int NOT NULL,
    estado_fisico int NOT NULL,
    es_operativo boolean NOT NULL DEFAULT true,
    usuario_custodio int NOT NULL,
    estado_legal int NOT NULL,
    id_ambiente int NOT NULL,
    id_catalogo int NOT NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    fecha_creacion timestamp NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    evidencia_foto text NULL,
    id_solicitud_dotacion int NULL,
    tipo_baja int NULL,
    CONSTRAINT activos_fijos_pk PRIMARY KEY (id_activo),
    CONSTRAINT uq_activos_fijos_codigo UNIQUE (codigo_patrimonial)
);

-- 12. Tabla: solicitudes_incorporacion (Cabecera de trámite de donaciones o compras)
CREATE TABLE IF NOT EXISTS solicitudes_incorporacion (
    id_solicitud_inc SERIAL NOT NULL,
    id_ue int NOT NULL,
    usuario_director int NOT NULL,
    usuario_evaluador_ubm int NULL,
    origen_incorporacion int NOT NULL,
    documento_acta bytea NOT NULL,
    estado_tramite int NOT NULL,
    observacion text NULL,
    estado_fisico int NULL DEFAULT 1,
    costo_estimado numeric(12,2) NULL DEFAULT 0,
    evidencia_foto text NULL,
    fecha_registro timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT solicitudes_incorporacion_pk PRIMARY KEY (id_solicitud_inc)
);

-- 13. Tabla: detalle_activos_incorporacion (Bienes solicitados con foto y costo)
CREATE TABLE IF NOT EXISTS detalle_activos_incorporacion (
    id_detalle_inc SERIAL NOT NULL,
    id_solicitud_inc int NOT NULL,
    id_ambiente int NOT NULL,
    id_catalogo int NULL,
    nombre_bien varchar(150) NOT NULL,
    estado_fisico int NOT NULL,
    descripcion_caracteristicas text NOT NULL,
    costo_adquisicion decimal(10,2) NOT NULL,
    foto_evidencia bytea NOT NULL,
    evidencia_foto text NULL,
    CONSTRAINT detalle_activos_incorporacion_pk PRIMARY KEY (id_detalle_inc)
);

-- 14. Tabla: solicitudes_dotacion (Peticiones de dotación de activos escolares)
CREATE TABLE IF NOT EXISTS solicitudes_dotacion (
    id_solicitud_dotacion SERIAL NOT NULL,
    id_catalogo int NULL,
    tipo_origen int NOT NULL DEFAULT 1,
    descripcion_pedido text NOT NULL,
    justificacion text NULL,
    cantidad int NOT NULL,
    saldo_al_solicitar int NULL,
    estado_flujo int NOT NULL,
    fecha_solicitud timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_derivacion timestamp NULL,
    fecha_dictamen timestamp NULL,
    fecha_recepcion timestamp NULL,
    motivo_dictamen text NULL,
    usuario_solicitante int NOT NULL,
    usuario_director int NULL,
    usuario_dir_educacion int NULL,
    usuario_ubm int NULL,
    id_ue int NOT NULL,
    motivo_rechazo text NULL,
    id_ambiente_destino int NULL,
    numero_acta_asignacion varchar(50) NULL,
    codigos_generados text NULL,
    acta_firmada_base64 text NULL,
    fecha_recepcion_director timestamp NULL,
    CONSTRAINT solicitudes_dotacion_pk PRIMARY KEY (id_solicitud_dotacion)
);

-- =============================================================================
-- BLOQUE 5: MÓDULO MIGRACIÓN HISTÓRICA
-- =============================================================================

-- 15. Tabla: registro_historico_custodio (Hojas de custodia cargadas de planillas)
CREATE TABLE IF NOT EXISTS registro_historico_custodio (
    id_historico_custodio SERIAL NOT NULL,
    usuario_registro int NOT NULL,
    macrodistrito varchar(50) NOT NULL,
    codigo_sie varchar(50) NOT NULL,
    centro_educativo varchar(150) NOT NULL,
    turno varchar(50) NOT NULL,
    nombre_director varchar(150) NOT NULL,
    ci_director varchar(50) NOT NULL,
    fecha_documento_original timestamp NOT NULL,
    fecha_carga_sistema timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    estado_lote int NOT NULL DEFAULT 1,
    CONSTRAINT registro_historico_custodio_pk PRIMARY KEY (id_historico_custodio)
);

-- 16. Tabla: registro_historico_activo (Detalle de activos históricos extraídos)
CREATE TABLE IF NOT EXISTS registro_historico_activo (
    id_historico_activo SERIAL NOT NULL,
    descripcion_original varchar(255) NOT NULL,
    estado_original varchar(50) NOT NULL,
    dotacion_original varchar(100) NOT NULL,
    ubicacion_original varchar(150) NOT NULL,
    observaciones_excel text NULL,
    id_historico_custodio int NOT NULL,
    CONSTRAINT registro_historico_activo_pk PRIMARY KEY (id_historico_activo)
);

-- 17. Tabla: codigos_antiguos_activo (Etiquetas previas: SISPAM, Berthin, Placa)
CREATE TABLE IF NOT EXISTS codigos_antiguos_activo (
    id_codigo_antiguo SERIAL NOT NULL,
    id_historico_activo int NOT NULL,
    tipo_codigo int NOT NULL,
    valor_codigo varchar(50) NOT NULL,
    CONSTRAINT codigos_antiguos_activo_pk PRIMARY KEY (id_codigo_antiguo)
);

-- 18. Tabla: activo_historico (Vinculación entre activo oficial y registro previo)
CREATE TABLE IF NOT EXISTS activo_historico (
    id_activo_historico SERIAL NOT NULL,
    fecha_vinculacion timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_activo int NOT NULL,
    id_historico_activo int NOT NULL,
    CONSTRAINT activo_historico_pk PRIMARY KEY (id_activo_historico)
);

-- =============================================================================
-- BLOQUE 6: MÓDULO TRAZABILIDAD
-- =============================================================================

-- 19. Tabla: historial_movimientos (Transferencias, traslados, mantenimientos y bajas)
CREATE TABLE IF NOT EXISTS historial_movimientos (
    id_movimiento SERIAL NOT NULL,
    id_activo int NOT NULL,
    tipo_movimiento int NOT NULL,
    estado_movimiento int NOT NULL,
    usuario_emisor int NOT NULL,
    usuario_receptor int NULL,
    usuario_autorizador int NULL,
    coordenadas_gps varchar(100) NULL,
    observaciones text NULL,
    codigo_verificacion_uuid varchar(36) NOT NULL,
    fecha_hora_movimiento timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    id_ambiente_origen int NULL,
    id_ambiente_destino int NULL,
    fecha_autorizacion timestamp NULL,
    nro_resolucion_respaldo varchar(100) NULL,
    esta_sellado boolean NOT NULL DEFAULT false,
    documento_respaldo_sellado bytea NULL,
    evidencia_foto text NULL,
    dictamen_ubm text NULL,
    expediente_pdf bytea NULL,
    expediente_nombre_archivo varchar(255) NULL,
    expediente_tamano_bytes bigint NULL,
    expediente_hash_sha256 varchar(64) NULL,
    expediente_fecha_subida timestamp NULL,
    expediente_usuario_subida int NULL,
    tipo_baja int NULL,
    fecha_observacion_ubm timestamp NULL,
    id_transferencia int NULL,
    CONSTRAINT historial_movimientos_pk PRIMARY KEY (id_movimiento)
);

-- 19b. Tabla: transferencias_custodia (Cabecera de transferencias parciales entre Unidades Educativas)
CREATE TABLE IF NOT EXISTS transferencias_custodia (
    id_transferencia SERIAL NOT NULL,
    codigo_acta varchar(40) NOT NULL UNIQUE,
    id_ue_origen int NOT NULL,
    id_ue_destino int NOT NULL,
    id_ambiente_destino int NOT NULL,
    id_director_origen int NULL,
    id_director_destino int NOT NULL,
    id_usuario_ubm int NOT NULL,
    motivo text NOT NULL,
    total_activos int NOT NULL,
    estado_acta varchar(30) NOT NULL DEFAULT 'PENDIENTE_FIRMA',
    acta_firmada_pdf bytea NULL,
    nombre_archivo_pdf varchar(255) NULL,
    id_usuario_subio_acta int NULL,
    fecha_subida_acta timestamp NULL,
    fecha_creacion timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    usuario_creacion int NULL,
    fecha_modificacion timestamp NULL,
    usuario_modificacion int NULL,
    marca_baja boolean NOT NULL DEFAULT false,
    CONSTRAINT transferencias_custodia_pk PRIMARY KEY (id_transferencia),
    CONSTRAINT fk_trf_ue_origen FOREIGN KEY (id_ue_origen) REFERENCES unidades_educativas(id_ue),
    CONSTRAINT fk_trf_ue_destino FOREIGN KEY (id_ue_destino) REFERENCES unidades_educativas(id_ue),
    CONSTRAINT fk_trf_ambiente_destino FOREIGN KEY (id_ambiente_destino) REFERENCES ambientes(id_ambiente),
    CONSTRAINT fk_trf_director_origen FOREIGN KEY (id_director_origen) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_trf_director_destino FOREIGN KEY (id_director_destino) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_trf_usuario_ubm FOREIGN KEY (id_usuario_ubm) REFERENCES usuarios(id_usuario),
    CONSTRAINT fk_trf_usuario_subio_acta FOREIGN KEY (id_usuario_subio_acta) REFERENCES usuarios(id_usuario)
);

-- 19c. Tabla: documentos_adjuntos_tramite (Múltiples archivos adjuntos 1:N para Bajas e Incorporaciones)
CREATE TABLE IF NOT EXISTS documentos_adjuntos_tramite (
    id_adjunto BIGSERIAL NOT NULL,
    id_movimiento int NULL,
    id_solicitud_inc int NULL,
    tipo_documento varchar(80) NOT NULL,
    descripcion varchar(255) NULL,
    nombre_archivo varchar(255) NOT NULL,
    content_type varchar(100) NOT NULL,
    tamano_bytes bigint NOT NULL,
    hash_sha256 varchar(64) NOT NULL,
    archivo_bytes bytea NOT NULL,
    usuario_subida int NULL,
    fecha_subida timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    marca_baja boolean NOT NULL DEFAULT false,
    CONSTRAINT documentos_adjuntos_tramite_pk PRIMARY KEY (id_adjunto),
    CONSTRAINT fk_doc_adj_movimiento FOREIGN KEY (id_movimiento) REFERENCES historial_movimientos(id_movimiento),
    CONSTRAINT fk_doc_adj_solicitud_inc FOREIGN KEY (id_solicitud_inc) REFERENCES solicitudes_incorporacion(id_solicitud_inc),
    CONSTRAINT fk_doc_adj_usuario_subida FOREIGN KEY (usuario_subida) REFERENCES usuarios(id_usuario)
);

-- 20. Tabla: evidencias_digitales (Fotografías y respaldos adjuntos a movimientos)
CREATE TABLE IF NOT EXISTS evidencias_digitales (
    id_evidencia SERIAL NOT NULL,
    id_movimiento int NOT NULL,
    archivo_fotografia bytea NOT NULL,
    codigo_verificacion_uuid varchar(36) NOT NULL,
    fecha_subida timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT evidencias_digitales_pk PRIMARY KEY (id_evidencia)
);

-- 21. Tabla: relevos_custodia (Expedientes de Relevo y Transferencia Directiva en 3 Etapas)
CREATE TABLE IF NOT EXISTS relevos_custodia (
    id_relevo SERIAL NOT NULL,
    id_ue int NOT NULL,
    id_director_saliente int NOT NULL,
    id_director_entrante int NOT NULL,
    estado_relevo varchar(50) NOT NULL DEFAULT 'PENDIENTE_FIRMA',
    tipo_alcance int NOT NULL DEFAULT 1,
    fecha_inicio_proceso timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_limite_estimada timestamp NULL,
    fecha_resolucion_aprobacion timestamp NULL,
    documento_acta bytea NULL,
    CONSTRAINT relevos_custodia_pk PRIMARY KEY (id_relevo)
);

-- 20B. Tabla: historial_asignacion_directores (Auditoría de rotación y reasignación directiva escolar)
CREATE TABLE IF NOT EXISTS historial_asignacion_directores (
    id_asignacion SERIAL NOT NULL,
    id_ue int NOT NULL,
    id_director_saliente int NULL,
    id_director_entrante int NOT NULL,
    id_usuario_ubm int NOT NULL,
    fecha_asignacion timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    gestion int NOT NULL DEFAULT 2026,
    tipo_asignacion varchar(50) NOT NULL,
    id_relevo_generado int NULL,
    observaciones text NULL,
    CONSTRAINT historial_asignacion_directores_pk PRIMARY KEY (id_asignacion)
);

-- 21. Tabla: declaraciones_juradas (Actas periódicas y validaciones firmadas)
CREATE TABLE IF NOT EXISTS declaraciones_juradas (
    id_declaracion SERIAL NOT NULL,
    codigo_verificacion_uuid varchar(36) NOT NULL,
    tipo_acta int NOT NULL,
    tipo_alcance int NOT NULL DEFAULT 1,
    total_activos_validados int NOT NULL,
    fecha_firma_digital timestamp NOT NULL DEFAULT CURRENT_TIMESTAMP,
    esta_sellado boolean NOT NULL DEFAULT false,
    documento_pdf bytea NOT NULL,
    documento_sellado bytea NULL,
    fecha_sellado timestamp NULL,
    id_sie_infraestructura int NOT NULL,
    usuario_director int NOT NULL,
    id_ue int NULL,
    gestion int DEFAULT 2026,
    estado_declaracion int DEFAULT 1,
    observacion text NULL,
    dictamen_ubm text NULL,
    total_operativos int DEFAULT 0,
    total_no_operativos int DEFAULT 0,
    total_bajas int DEFAULT 0,
    CONSTRAINT declaraciones_juradas_pk PRIMARY KEY (id_declaracion),
    CONSTRAINT uq_declaraciones_juradas_uuid UNIQUE (codigo_verificacion_uuid)
);

-- 22. Tabla: detalle_declaracion_activos (Inventario cotejado en cada declaración)
CREATE TABLE IF NOT EXISTS detalle_declaracion_activos (
    id_detalle_declaracion SERIAL NOT NULL,
    id_declaracion int NOT NULL,
    estado_fisico_al_firmar int NOT NULL,
    es_operativo_al_firmar boolean NOT NULL DEFAULT true,
    id_activo int NOT NULL,
    CONSTRAINT detalle_declaracion_activos_pk PRIMARY KEY (id_detalle_declaracion)
);

-- =============================================================================
-- RESTRICCIONES DE INTEGRIDAD REFERENCIAL (FOREIGN KEYS)
-- =============================================================================

-- Infraestructura
ALTER TABLE distritos_municipales
    ADD CONSTRAINT fk_distritos_subalcaldias
    FOREIGN KEY (id_subalcaldia) REFERENCES subalcaldias (id_subalcaldia);

ALTER TABLE sie_infraestructura
    ADD CONSTRAINT fk_sie_infraestructura_distritos
    FOREIGN KEY (id_distrito) REFERENCES distritos_municipales (id_distrito);

ALTER TABLE unidades_educativas
    ADD CONSTRAINT fk_unidades_educativas_infraestructura
    FOREIGN KEY (id_sie_infraestructura) REFERENCES sie_infraestructura (id_sie_infraestructura);

ALTER TABLE ambientes
    ADD CONSTRAINT fk_ambientes_infraestructura
    FOREIGN KEY (id_sie_infraestructura) REFERENCES sie_infraestructura (id_sie_infraestructura);

ALTER TABLE ambientes
    ADD CONSTRAINT fk_ambientes_unidades_educativas
    FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);

-- Seguridad
ALTER TABLE usuarios
    ADD CONSTRAINT fk_usuarios_unidades_educativas
    FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);

-- Inventario
ALTER TABLE activos_fijos
    ADD CONSTRAINT fk_activos_fijos_ambientes
    FOREIGN KEY (id_ambiente) REFERENCES ambientes (id_ambiente);

ALTER TABLE activos_fijos
    ADD CONSTRAINT fk_activos_fijos_catalogo_bienes
    FOREIGN KEY (id_catalogo) REFERENCES catalogo_bienes (id_catalogo);

ALTER TABLE solicitudes_incorporacion
    ADD CONSTRAINT fk_solicitudes_inc_unidades_educativas
    FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);

ALTER TABLE detalle_activos_incorporacion
    ADD CONSTRAINT fk_detalle_inc_solicitudes
    FOREIGN KEY (id_solicitud_inc) REFERENCES solicitudes_incorporacion (id_solicitud_inc);

ALTER TABLE detalle_activos_incorporacion
    ADD CONSTRAINT fk_detalle_inc_ambientes
    FOREIGN KEY (id_ambiente) REFERENCES ambientes (id_ambiente);

ALTER TABLE detalle_activos_incorporacion
    ADD CONSTRAINT fk_detalle_inc_catalogo
    FOREIGN KEY (id_catalogo) REFERENCES catalogo_bienes (id_catalogo);

ALTER TABLE solicitudes_dotacion
    ADD CONSTRAINT fk_solicitudes_dotacion_unidades_educativas
    FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);

ALTER TABLE solicitudes_dotacion
    ADD CONSTRAINT fk_solicitudes_dotacion_catalogo
    FOREIGN KEY (id_catalogo) REFERENCES catalogo_bienes (id_catalogo);

ALTER TABLE solicitudes_dotacion
    ADD CONSTRAINT fk_solicitudes_dotacion_usuario_solicitante
    FOREIGN KEY (usuario_solicitante) REFERENCES usuarios (id_usuario);

ALTER TABLE solicitudes_dotacion
    ADD CONSTRAINT fk_solicitudes_dotacion_usuario_director
    FOREIGN KEY (usuario_director) REFERENCES usuarios (id_usuario);

ALTER TABLE solicitudes_dotacion
    ADD CONSTRAINT fk_solicitudes_dotacion_usuario_dir_educacion
    FOREIGN KEY (usuario_dir_educacion) REFERENCES usuarios (id_usuario);

ALTER TABLE solicitudes_dotacion
    ADD CONSTRAINT fk_solicitudes_dotacion_usuario_ubm
    FOREIGN KEY (usuario_ubm) REFERENCES usuarios (id_usuario);

ALTER TABLE activos_fijos
    ADD CONSTRAINT fk_activos_fijos_solicitud_dotacion
    FOREIGN KEY (id_solicitud_dotacion) REFERENCES solicitudes_dotacion (id_solicitud_dotacion);

-- Migración
ALTER TABLE registro_historico_activo
    ADD CONSTRAINT fk_reg_historico_activo_custodio
    FOREIGN KEY (id_historico_custodio) REFERENCES registro_historico_custodio (id_historico_custodio);

ALTER TABLE codigos_antiguos_activo
    ADD CONSTRAINT fk_codigos_antiguos_historico_activo
    FOREIGN KEY (id_historico_activo) REFERENCES registro_historico_activo (id_historico_activo);

ALTER TABLE activo_historico
    ADD CONSTRAINT fk_activo_historico_activos_fijos
    FOREIGN KEY (id_activo) REFERENCES activos_fijos (id_activo);

ALTER TABLE activo_historico
    ADD CONSTRAINT fk_activo_historico_reg_historico_activo
    FOREIGN KEY (id_historico_activo) REFERENCES registro_historico_activo (id_historico_activo);

-- Trazabilidad
ALTER TABLE historial_movimientos
    ADD CONSTRAINT fk_historial_movimientos_activos_fijos
    FOREIGN KEY (id_activo) REFERENCES activos_fijos (id_activo);

ALTER TABLE historial_movimientos
    ADD CONSTRAINT fk_historial_movimientos_ambiente_origen
    FOREIGN KEY (id_ambiente_origen) REFERENCES ambientes (id_ambiente);

ALTER TABLE historial_movimientos
    ADD CONSTRAINT fk_historial_movimientos_ambiente_destino
    FOREIGN KEY (id_ambiente_destino) REFERENCES ambientes (id_ambiente);

ALTER TABLE evidencias_digitales
    ADD CONSTRAINT fk_evidencias_digitales_movimiento
    FOREIGN KEY (id_movimiento) REFERENCES historial_movimientos (id_movimiento);

ALTER TABLE declaraciones_juradas
    ADD CONSTRAINT fk_declaraciones_juradas_infraestructura
    FOREIGN KEY (id_sie_infraestructura) REFERENCES sie_infraestructura (id_sie_infraestructura);

ALTER TABLE detalle_declaracion_activos
    ADD CONSTRAINT fk_detalle_declaracion_declaraciones
    FOREIGN KEY (id_declaracion) REFERENCES declaraciones_juradas (id_declaracion);

ALTER TABLE detalle_declaracion_activos
    ADD CONSTRAINT fk_detalle_declaracion_activos_fijos
    FOREIGN KEY (id_activo) REFERENCES activos_fijos (id_activo);

ALTER TABLE sie_infraestructura
    ADD CONSTRAINT fk_sie_infraestructura_ue_responsable
    FOREIGN KEY (id_ue_responsable) REFERENCES unidades_educativas (id_ue);

-- Relevos de custodia y titularidad directiva
ALTER TABLE unidades_educativas
    ADD CONSTRAINT fk_ue_director_titular
    FOREIGN KEY (usuario_director_titular_actual) REFERENCES usuarios (id_usuario);

ALTER TABLE relevos_custodia
    ADD CONSTRAINT fk_relevo_ue
    FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);

ALTER TABLE relevos_custodia
    ADD CONSTRAINT fk_relevo_saliente
    FOREIGN KEY (id_director_saliente) REFERENCES usuarios (id_usuario);

ALTER TABLE relevos_custodia
    ADD CONSTRAINT fk_relevo_entrante
    FOREIGN KEY (id_director_entrante) REFERENCES usuarios (id_usuario);

ALTER TABLE historial_asignacion_directores
    ADD CONSTRAINT fk_historial_asig_ue
    FOREIGN KEY (id_ue) REFERENCES unidades_educativas (id_ue);

ALTER TABLE historial_asignacion_directores
    ADD CONSTRAINT fk_historial_asig_saliente
    FOREIGN KEY (id_director_saliente) REFERENCES usuarios (id_usuario);

ALTER TABLE historial_asignacion_directores
    ADD CONSTRAINT fk_historial_asig_entrante
    FOREIGN KEY (id_director_entrante) REFERENCES usuarios (id_usuario);

ALTER TABLE historial_asignacion_directores
    ADD CONSTRAINT fk_historial_asig_ubm
    FOREIGN KEY (id_usuario_ubm) REFERENCES usuarios (id_usuario);

ALTER TABLE historial_movimientos
    ADD CONSTRAINT fk_movimiento_expediente_usuario
    FOREIGN KEY (expediente_usuario_subida) REFERENCES usuarios (id_usuario);


-- Tabla: verificaciones_perimetrales (Inspección Perimetral GPS y Control de Discrepancias)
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
);
