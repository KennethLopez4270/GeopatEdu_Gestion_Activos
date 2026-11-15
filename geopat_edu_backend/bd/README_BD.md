# Base de Datos `bd_geopat_edu` - GEOPAT-EDU (GAMLP)

**Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia de Activos Fijos en Unidades Educativas Fiscales**  
*Gobierno Autónomo Municipal de La Paz (GAMLP) — Secretaría Municipal de Educación y Desarrollo Social (SMEDS) — Unidad de Bienes Municipales (UBM)*

---

## 1. Descripción General

Este directorio contiene los scripts SQL estructurados, ordenados y listos para producción para el aprovisionamiento de la base de datos relacional y espacial **`bd_geopat_edu`** en **PostgreSQL (versión 15 o superior)** con soporte geográfico mediante la extensión **PostGIS**.

### Arquitectura de Datos (22 Tablas Normalizadas en 6 Módulos)

```
bd_geopat_edu
├── 1. Módulo Parámetros (2 tablas)
│   ├── conceptos (Catálogos y dominios funcionales parametrizables)
│   └── notificaciones (Buzón transversal desacoplado de alertas operativas)
├── 2. Módulo Infraestructura (5 tablas)
│   ├── subalcaldias (Macrodistritos municipales de La Paz)
│   ├── distritos_municipales (Subdivisiones distritales)
│   ├── sie_infraestructura (Predios escolares con polígonos geográficos PostGIS)
│   ├── unidades_educativas (Colegios y turnos que funcionan en cada predio)
│   └── ambientes (Aulas, laboratorios y depósitos físicos dentro de cada predio)
├── 3. Módulo Seguridad (2 tablas)
│   ├── usuarios (Cuentas institucionales con hash BCrypt y asignación de rol/UE)
│   └── bitacora_auditoria (Registro inmutable con IP, geolocalización y UUID)
├── 4. Módulo Inventario (5 tablas)
│   ├── catalogo_bienes (Clasificador presupuestario normativo de bienes)
│   ├── activos_fijos (Inventario maestro con RFID/QR, fotos, estado físico y operatividad)
│   ├── solicitudes_incorporacion (Expedientes de donación/compra con PDF adjunto)
│   ├── detalle_activos_incorporacion (Bienes individuales incluidos en la solicitud)
│   └── solicitudes_dotacion (Requerimientos de equipamiento escolar y su estado)
├── 5. Módulo Migración Histórica (4 tablas)
│   ├── registro_historico_custodio (Actas y custodios legados de gestiones anteriores)
│   ├── registro_historico_activo (Bienes históricos documentados en actas pasadas)
│   ├── codigos_antiguos_activo (Homologación de códigos previos: SISPAM, Berthin, etc.)
│   └── activo_historico (Datos técnicos de rezago histórico)
└── 6. Módulo Trazabilidad (4 tablas)
    ├── historial_movimientos (Transferencias, traslados, mantenimientos y bajas)
    ├── evidencias_digitales (Fotografías y actas de inspección in situ)
    ├── declaraciones_juradas (Actas semestrales/anuales con sellado digital y PDF)
    └── detalle_declaracion_activos (Verificación física unitaria con estado operativo)
```

---

## 2. Prerrequisitos

1. **PostgreSQL 15 o superior** instalado y en ejecución en el puerto por defecto (`5432`).
2. **Sin dependencias externas obligatorias:** No requiere extensiones de sistema operativo como PostGIS o uuid-ossp (las columnas geográficas y de trazabilidad operan de forma nativa con VARCHAR y algoritmos Ray-Casting/UUID gestionados por Spring Boot).
3. Cliente de línea de comandos **`psql`** configurado en las variables de entorno (`PATH`).
4. Usuario con privilegios de creación de base de datos (`postgres`).

---

## 3. Guía de Despliegue Paso a Paso

### Opción A: Despliegue Automatizado por Terminal (Recomendado)

Abre una terminal en la raíz del proyecto (`C:\Users\KENNETH\Documents\Universidad\Semestre 10\Proyecto de grado`):

#### En Windows (PowerShell):
```powershell
# 1. Crear la base de datos bd_geopat_edu
psql -U postgres -h localhost -p 5432 -c "CREATE DATABASE bd_geopat_edu ENCODING 'UTF8';"

# 2. Ejecutar el script DDL de Estructura (Tablas, Extensiones y Llaves Foráneas)
psql -U postgres -h localhost -p 5432 -d bd_geopat_edu -f "bd/01_schema_bd_geopat_edu.sql"

# 3. Ejecutar el script DML de Datos Semilla (Catálogos, Geocercas, Usuarios y Pruebas)
psql -U postgres -h localhost -p 5432 -d bd_geopat_edu -f "bd/02_datos_semilla_bd_geopat_edu.sql"
```

#### En Windows (CMD / Símbolo del Sistema):
```cmd
:: 1. Crear la base de datos
psql -U postgres -h localhost -p 5432 -c "CREATE DATABASE bd_geopat_edu ENCODING 'UTF8';"

:: 2. Ejecutar esquema DDL
psql -U postgres -h localhost -p 5432 -d bd_geopat_edu -f "bd\01_schema_bd_geopat_edu.sql"

:: 3. Ejecutar datos semilla
psql -U postgres -h localhost -p 5432 -d bd_geopat_edu -f "bd\02_datos_semilla_bd_geopat_edu.sql"
```

#### En Linux / macOS (Bash):
```bash
# 1. Crear la base de datos
psql -U postgres -h localhost -p 5432 -c "CREATE DATABASE bd_geopat_edu ENCODING 'UTF8';"

# 2. Ejecutar esquema DDL
psql -U postgres -h localhost -p 5432 -d bd_geopat_edu -f "bd/01_schema_bd_geopat_edu.sql"

# 3. Ejecutar datos semilla
psql -U postgres -h localhost -p 5432 -d bd_geopat_edu -f "bd/02_datos_semilla_bd_geopat_edu.sql"
```

---

### Opción B: Despliegue mediante pgAdmin 4 o DBeaver

1. Abre **pgAdmin 4** o **DBeaver** y conéctate a tu servidor local PostgreSQL.
2. Haz clic derecho sobre **Databases** > **Create** > **Database...**, nómbrala **`bd_geopat_edu`** con codificación **`UTF8`**.
3. Selecciona la base de datos **`bd_geopat_edu`** y abre la herramienta de consultas (**Query Tool**).
4. Abre y ejecuta completamente el archivo [`01_schema_bd_geopat_edu.sql`](file:///C:/Users/KENNETH/Documents/Universidad/Semestre%2010/Proyecto%20de%20grado/bd/01_schema_bd_geopat_edu.sql) (F5).
5. Abre y ejecuta completamente el archivo [`02_datos_semilla_bd_geopat_edu.sql`](file:///C:/Users/KENNETH/Documents/Universidad/Semestre%2010/Proyecto%20de%20grado/bd/02_datos_semilla_bd_geopat_edu.sql) (F5).

---

## 4. Verificación de la Base de Datos

Puedes verificar que las 22 tablas y los registros se hayan cargado correctamente ejecutando la siguiente consulta en `psql`:

```sql
SELECT table_name 
FROM information_schema.tables 
WHERE table_schema = 'public' 
  AND table_type = 'BASE TABLE'
ORDER BY table_name;
```

**Resultado esperado:** 22 filas (las 22 tablas del esquema relacional de GEOPAT-EDU).

Verificación rápida de recuento de registros:
```sql
SELECT 'conceptos' AS tabla, count(*) FROM conceptos
UNION ALL SELECT 'usuarios', count(*) FROM usuarios
UNION ALL SELECT 'sie_infraestructura', count(*) FROM sie_infraestructura
UNION ALL SELECT 'unidades_educativas', count(*) FROM unidades_educativas
UNION ALL SELECT 'ambientes', count(*) FROM ambientes
UNION ALL SELECT 'activos_fijos', count(*) FROM activos_fijos
UNION ALL SELECT 'declaraciones_juradas', count(*) FROM declaraciones_juradas;
```

---

## 5. Tabla Maestra de Credenciales para Pruebas

Todos los usuarios del dataset semilla tienen asignada la contraseña por defecto: **`123456`**  
*(Almacenada con hash BCrypt `$2a$10$w8.15t/Z8nK42aD8O5X4Qe3iLg3U9h8V51Q9Pq2p/V/V.h3gK9Z7O`)*.

| CI (Carnet) | Nombre Completo | Rol Institucional | Rol ID | Ámbito / Colegio Asignado | Escenario de Prueba |
| :--- | :--- | :--- | :---: | :--- | :--- |
| **`1000001`** | Gonzalo Alarcón Quiroga | **Administrador General UBM** | `1` | Nivel Central GAMLP | Aprobación de incorporaciones, configuración global de catálogos y monitoreo general. |
| **`2000002`** | Marcelo Vargas Luna | **Técnico Inspector UBM** | `2` | Operativo de Campo GAMLP | Validación técnica in situ, registro de evidencias fotográficas, geocercas y dictámenes de baja. |
| **`3000003`** | Miriam Flores Salcedo | **Dir. Municipal de Educación** | `3` | Nivel Directivo SMEDS | Dictámenes de dotación escolar, reportes ejecutivos de cobertura y consolidado municipal. |
| **`4000004`** | Víctor Hugo Morales Mamani | **Director Escolar Secundaria** | `4` | U.E. Copacabana "C" Sec. (`id_ue: 1`) | Solicitudes de dotación, registro de traspasos internos, firma de Declaración Jurada digital. |
| **`5000005`** | Patricia Fernández Loza | **Directora Escolar Primaria** | `4` | U.E. Copacabana Primaria (`id_ue: 2`) | Gestión patrimonial del nivel primario en el mismo edificio escolar (Copacabana). |
| **`6000006`** | Sonia Quispe Condori | **Secretaria / Custodio Apoyo** | `6` | U.E. Copacabana "C" Sec. (`id_ue: 1`) | Consulta de inventario de aulas, apoyo en toma de inventarios físicos y solicitudes básicas. |

---

## 6. Guía de Autenticación y Pruebas en Swagger UI

### Paso 1: Iniciar el Backend Spring Boot
Desde la terminal en `geopat_edu_backend`:
```powershell
mvn spring-boot:run
```
El servicio estará disponible en: **`http://localhost:8080`**  
La documentación interactiva OpenAPI 3 estará en: **`http://localhost:8080/swagger-ui/index.html`**

---

### Paso 2: Iniciar Sesión y Obtener el Token JWT
1. En Swagger UI, navega al controlador **`Autenticación y Sesión`**.
2. Despliega el endpoint **`POST /api/seguridad/usuarios/login`**.
3. Haz clic en **Try it out** e ingresa las credenciales del Administrador o de cualquier usuario:
```json
{
  "carnetIdentidad": "1000001",
  "password": "123456",
  "ipOrigen": "127.0.0.1"
}
```
4. Haz clic en **Execute**.
5. Recibirás una respuesta exitosa (`200 OK`) con el siguiente esquema:
```json
{
  "idUsuario": 1,
  "carnetIdentidad": "1000001",
  "nombres": "Gonzalo",
  "apellidos": "Alarcón Quiroga",
  "rol": 1,
  "idUe": null,
  "nombreColegio": null,
  "token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxMDAwMDAxIiwiaWRVc3VhcmlvIjoxLCJyb2wiOjEsImlhdCI6MTczMTQ1MjAwMCwiZXhwIjoxNzMxNTM4NDAwfQ.xxxxxxxxxxxx..."
}
```
6. **Copia el valor del campo `token`** (sin comillas).

---

### Paso 3: Autorizar las Peticiones en Swagger UI
1. Dirígete a la parte superior derecha de la interfaz de Swagger UI y haz clic en el botón verde con el candado: **`Authorize`**.
2. En la ventana emergente **`BearerAuthentication (http, Bearer)`**:
   - En el campo **Value**, escribe: `Bearer ` seguido de tu token, o simplemente pega el token (Swagger agregará automáticamente el esquema Bearer).
   - Ejemplo: `eyJhbGciOiJIUzI1NiJ9...`
3. Haz clic en **Authorize** y luego en **Close**.
4. A partir de este momento, todas las solicitudes que ejecutes en Swagger enviarán automáticamente la cabecera HTTP:
   ```http
   Authorization: Bearer <tu_token_jwt>
   ```

---

### Paso 4: Endpoints Clave para Validación Inmediata

| Módulo | Método | Endpoint | Parámetros de Prueba | Propósito |
| :--- | :---: | :--- | :--- | :--- |
| **Parámetros** | `GET` | `/api/parametros/conceptos` | *(ninguno)* | Listar los 74 catálogos paramétricos del sistema. |
| **Parámetros** | `GET` | `/api/parametros/notificaciones/rol/1` | `rolDestino=1` | Buzón de notificaciones del Administrador UBM. |
| **Infraestructura**| `GET` | `/api/infraestructura/sie/1/perimetro` | `id=1` | Polígono WKT y geocerca del Edificio Copacabana. |
| **Infraestructura**| `GET` | `/api/infraestructura/ambientes/sie/1` | `idSie=1` | Aulas y laboratorios del predio Copacabana. |
| **Inventario** | `GET` | `/api/inventario/activos` | *(ninguno)* | Listar los 10 activos cargados (laptops, pizarras, etc.). |
| **Inventario** | `GET` | `/api/inventario/activos/codigo/PAT-2026-00001`| `codigoPatrimonial` | Detalle del Activo #1 con RFID y datos del custodio. |
| **Inventario** | `GET` | `/api/inventario/solicitudes-incorporacion` | *(ninguno)* | Solicitudes de donación registradas en el sistema. |
| **Trazabilidad** | `GET` | `/api/trazabilidad/declaraciones-juradas/ue/1` | `idUe=1` | Declaraciones juradas de la U.E. Copacabana Secundaria. |
| **Trazabilidad** | `GET` | `/api/trazabilidad/historial-movimientos/activo/1` | `idActivo=1` | Línea de tiempo completa del ciclo de vida del activo #1. |
| **Migración** | `GET` | `/api/migracion/custodios/ci/4000004` | `ciCustodio` | Actas históricas legadas previas al sistema GEOPAT-EDU. |
| **Seguridad** | `GET` | `/api/seguridad/bitacora/usuario/1` | `idUsuario=1` | Registro de auditoría de acciones del administrador. |

---

## 7. Notas Técnicas Normativas

1. **Llaves Primarias Autoincrementales (`SERIAL`):**  
   Todas las 22 tablas utilizan secuencias automáticas nativas (`SERIAL NOT NULL PRIMARY KEY`). El script `02_datos_semilla_bd_geopat_edu.sql` incluye al final la calibración de todas las secuencias mediante `SELECT setval(pg_get_serial_sequence(...))` para garantizar que futuras inserciones desde el API REST no generen colisión de llaves primarias (`duplicate key value violates unique constraint`).

2. **Columnas Normativas Especiales:**
   - `activos_fijos.es_operativo` (boolean NOT NULL DEFAULT true): Indicador clave para determinar si el bien está en condiciones funcionales o requiere baja.
   - `solicitudes_incorporacion.documento_pdf` (bytea): Almacenamiento seguro del informe técnico de justificación o acta de donación.
   - `declaraciones_juradas.documento_sellado` (bytea) y `esta_sellado` (boolean): Soporte de firma y resguardo probatorio digital.
   - `detalle_declaracion_activos.es_operativo_al_firmar` (boolean): Estado del bien verificado físicamente al momento de la firma del acta.

3. **Compatibilidad Geográfica y Geocercas (Geofencing):**  
   El campo `area_poligono_gps` de la tabla `sie_infraestructura` almacena geometrías en formato estándar WKT (`POLYGON((-68.1195 -16.4950, ...))`), procesadas de forma nativa en el backend Spring Boot mediante el algoritmo espacial de Ray-Casting (`GeofencingUtil`), eliminando la obligatoriedad de instalar el paquete binario de PostGIS en el motor de base de datos y manteniendo total compatibilidad con visualizadores SIG y herramientas espaciales.
