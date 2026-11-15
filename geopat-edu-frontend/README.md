# GEOPAT-EDU Frontend

Cliente web oficial desarrollado con **Vue 3 (Composition API)**, **Vite**, **Pinia**, **Vue Router 4**, **Axios** y **Tailwind CSS** para el **Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia de Activos Fijos** del **Gobierno Autónomo Municipal de La Paz (GAMLP)**.

---

## 1. Requisitos Previos

- **Node.js**: v18 o superior (v22 recomendado).
- **Backend Spring Boot**: En ejecución en `http://localhost:8080`.

---

## 2. Instalación y Ejecución

```bash
# 1. Entrar al directorio del frontend
cd geopat-edu-frontend

# 2. Instalar dependencias
npm install

# 3. Iniciar el servidor de desarrollo en Vite (puerto 5173)
npm run dev

# 4. Compilar para producción
npm run build

# 5. Previsualizar la compilación de producción
npm run preview
```

---

## 3. Variables de Entorno (`.env`)

```env
# URL del backend Spring Boot GEOPAT-EDU
VITE_API_BASE_URL=http://localhost:8080/api
```

---

## 4. Estructura de Directorios

```
src/
├── assets/         # Estilos globales y Tailwind CSS (main.css)
├── components/     # Componentes visuales reutilizables
├── layouts/        # Plantillas de diseño base (AuthLayout.vue, MainLayout.vue)
├── router/         # Vue Router con guardianes de navegación por JWT (index.js)
├── services/       # Instancia e interceptores de Axios con Bearer Token (api.js)
├── store/          # Stores de Pinia (authStore.js)
└── views/          # Vistas principales del sistema
    ├── auth/       # Pantallas de autenticación (LoginView.vue)
    ├── dashboard/  # Panel de bienvenida y acceso rápido
    ├── inventario/ # Padrón de activos, solicitudes e incorporaciones
    └── trazabilidad/# Inspección GPS, actas y declaraciones juradas
```

---

## 5. Credenciales Semilla para Pruebas Rápidas

> **Contraseña universal para todas las cuentas semilla:** `123456`

| Carnet (CI) | Nombre Completo | Rol Institucional | Rol ID |
| :--- | :--- | :--- | :---: |
| **`1000001`** | Gonzalo Alarcón Quiroga | Administrador General UBM | `1` |
| **`2000002`** | Marcelo Vargas Luna | Técnico Inspector UBM | `2` |
| **`3000003`** | Miriam Flores Salcedo | Dir. Municipal de Educación | `3` |
| **`4000004`** | Víctor Hugo Morales Mamani | Director Custodio Escolar | `4` |

