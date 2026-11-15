# GEOPAT-EDU — Backend

Backend desarrollado con **Spring Boot 3 / 4**, **Java 21**, **Spring Data JPA** y **PostgreSQL** para el sistema **GEOPAT-EDU** (Proyecto de Grado).

---

## 🏗️ Arquitectura Modular (Fase 1)

Paquete raíz: `bo.gob.lapaz.geopatedu`

### 📦 Módulos Funcionales (22 Entidades y 22 Repositorios JPA)

1. **`parametros`**
   - **Entidades:** `Concepto` (catálogo central lookup), `Notificacion` (buzón transversal desacoplado).
   - **Repositorios:** `ConceptoRepository`, `NotificacionRepository`.
   - **Estructura:** `entity`, `repository`, `dto`, `service`, `controller`.

2. **`seguridad`**
   - **Entidades:** `Usuario` (vinculado a `UnidadEducativa`), `BitacoraAuditoria` (registro de operaciones y trazabilidad de acceso).
   - **Repositorios:** `UsuarioRepository`, `BitacoraAuditoriaRepository`.
   - **Estructura:** `entity`, `repository`, `dto`, `service`, `controller`.

3. **`infraestructura`**
   - **Entidades:** `Subalcaldia`, `DistritoMunicipal`, `SieInfraestructura` (auditable), `UnidadEducativa` (auditable), `Ambiente` (auditable).
   - **Repositorios:** `SubalcaldiaRepository`, `DistritoMunicipalRepository`, `SieInfraestructuraRepository`, `UnidadEducativaRepository`, `AmbienteRepository`.
   - **Estructura:** `entity`, `repository`, `dto`, `service`, `controller`.

4. **`inventario`**
   - **Entidades:** `CatalogoBien` (auditable), `ActivoFijo` (auditable), `SolicitudIncorporacion` (documento acta `bytea`), `DetalleActivoIncorporacion` (evidencia `bytea`, costo `BigDecimal`), `SolicitudDotacion`.
   - **Repositorios:** `CatalogoBienRepository`, `ActivoFijoRepository`, `SolicitudIncorporacionRepository`, `DetalleActivoIncorporacionRepository`, `SolicitudDotacionRepository`.
   - **Estructura:** `entity`, `repository`, `dto`, `service`, `controller`.

5. **`migracion`**
   - **Entidades:** `RegistroHistoricoCustodio`, `RegistroHistoricoActivo`, `CodigoAntiguoActivo`, `ActivoHistorico`.
   - **Repositorios:** `RegistroHistoricoCustodioRepository`, `RegistroHistoricoActivoRepository`, `CodigoAntiguoActivoRepository`, `ActivoHistoricoRepository`.
   - **Estructura:** `entity`, `repository`, `dto`, `service`, `controller`.

6. **`trazabilidad`**
   - **Entidades:** `HistorialMovimiento`, `EvidenciaDigital` (fotografía `bytea`), `DeclaracionJurada`, `DetalleDeclaracionActivo`.
   - **Repositorios:** `HistorialMovimientoRepository`, `EvidenciaDigitalRepository`, `DeclaracionJuradaRepository`, `DetalleDeclaracionActivoRepository`.
   - **Estructura:** `entity`, `repository`, `dto`, `service`, `controller`.

7. **`common`**
   - `audit`: `AuditoriaBaseEntity` (`@MappedSuperclass` con `marca_baja`, `fecha_creacion`, `usuario_creacion`, `fecha_modificacion`, `usuario_modificacion`).
   - `config`: `CorsConfig` para integración con el frontend.
   - `controller`: `HealthController` (`/api/v1/health`).

---

## ⚙️ Configuración de Base de Datos

En [`src/main/resources/application.properties`](src/main/resources/application.properties):
- URL: `jdbc:postgresql://localhost:5432/bd_geopat_edu`
- DDL Mode: `spring.jpa.hibernate.ddl-auto=validate`
- Driver: `org.postgresql.Driver`
- Variables de entorno opcionales: `DB_USERNAME`, `DB_PASSWORD` (por defecto `postgres`).

---

## 🧪 Ejecución y Pruebas

```bash
# Compilar proyecto y verificar mappings
mvn clean compile

# Ejecutar suite de pruebas unitarias y de validación JPA
mvn test
```
