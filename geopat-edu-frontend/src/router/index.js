import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import { jwtDecode } from 'jwt-decode'
import { toast } from '@/utils/notify'

import AuthLayout from '@/layouts/AuthLayout.vue'
import MainLayout from '@/layouts/MainLayout.vue'

// Vistas de Autenticación
import LoginView from '@/views/auth/LoginView.vue'

// Vistas Principales y Bloque 1
import DashboardView from '@/views/dashboard/DashboardView.vue'
import NotificacionesView from '@/views/notificaciones/NotificacionesView.vue'
import GestionUsuariosView from '@/views/usuarios/GestionUsuariosView.vue'

// Vistas de Infraestructura y Espacios
import GestionAmbientesView from '@/views/infraestructura/GestionAmbientesView.vue'
import VisorSigView from '@/views/infraestructura/VisorSigView.vue'
import InfraestructuraView from '@/views/infraestructura/InfraestructuraView.vue'

// Vistas de Inventario y Dotaciones
import InventarioView from '@/views/inventario/InventarioView.vue'
import ResumenDirectivoView from '@/views/inventario/ResumenDirectivoView.vue'
import DeclaracionAltasView from '@/views/inventario/DeclaracionAltasView.vue'
import BandejaIncorporacionesView from '@/views/inventario/BandejaIncorporacionesView.vue'

// Vistas de Migración
import CargaPlantillasView from '@/views/migracion/CargaPlantillasView.vue'

// Vistas de Trazabilidad, Custodia y Bajas
import MovimientoInternoView from '@/views/trazabilidad/MovimientoInternoView.vue'
import RelevoCustodiaView from '@/views/trazabilidad/RelevoCustodiaView.vue'
import ReporteDanosView from '@/views/trazabilidad/ReporteDanosView.vue'
import VistoBuenoBajasView from '@/views/trazabilidad/VistoBuenoBajasView.vue'
import BandejaBajasView from '@/views/trazabilidad/BandejaBajasView.vue'
import InspeccionPerimetralView from '@/views/trazabilidad/InspeccionPerimetralView.vue'

// Vistas de Declaraciones Juradas y Seguridad
import CierreGestionView from '@/views/declaraciones/CierreGestionView.vue'
import ArchivoActasView from '@/views/trazabilidad/ArchivoActasView.vue'
import BitacoraLogsView from '@/views/seguridad/BitacoraLogsView.vue'
import ReasignacionDirectoresView from '@/views/ubm/ReasignacionDirectoresView.vue'
import MiPersonalView from '@/views/usuarios/MiPersonalView.vue'

const routes = [
  {
    path: '/auth',
    component: AuthLayout,
    children: [
      {
        path: 'login',
        name: 'login-auth',
        component: LoginView,
        meta: { requiresAuth: false, title: 'Iniciar Sesión' }
      }
    ]
  },
  {
    path: '/login',
    name: 'login',
    component: LoginView,
    meta: { requiresAuth: false, title: 'Iniciar Sesión' }
  },
  {
    path: '/',
    component: MainLayout,
    meta: { requiresAuth: true },
    children: [
      {
        path: '',
        redirect: '/dashboard'
      },
      // 1. Inicio y Alertas
      {
        path: 'dashboard',
        name: 'dashboard',
        component: DashboardView,
        meta: { requiresAuth: true, title: 'Panel Principal y Alertas', rolesPermitidos: [1, 3, 4, 5, 6] }
      },
      {
        path: 'notificaciones',
        name: 'notificaciones',
        component: NotificacionesView,
        meta: { requiresAuth: true, title: 'Centro de Notificaciones', rolesPermitidos: [1, 3, 4, 5, 6] }
      },

      // 2. Infraestructura y Espacios
      {
        path: 'gestion-ambientes',
        name: 'gestion-ambientes',
        component: GestionAmbientesView,
        meta: { requiresAuth: true, title: 'Colegios y Ambientes', rolesPermitidos: [1, 3, 4, 5] }
      },
      {
        path: 'infraestructura',
        redirect: () => {
          const authStore = useAuthStore()
          if ([1, 3].includes(authStore.userRole)) {
            return '/infraestructura-catastro'
          }
          if ([4, 5].includes(authStore.userRole)) {
            return '/gestion-ambientes'
          }
          return '/visor'
        }
      },
      {
        path: 'infraestructura-catastro',
        name: 'infraestructura-catastro',
        component: InfraestructuraView,
        meta: { requiresAuth: true, title: 'Catastro de Infraestructura', rolesPermitidos: [1, 3] }
      },
      {
        path: 'visor',
        name: 'visor',
        component: VisorSigView,
        meta: { requiresAuth: true, title: 'Visor Geográfico SIG', rolesPermitidos: [1, 3, 4, 5] }
      },

      // 3. Inventario y Dotaciones
      {
        path: 'inventario',
        name: 'inventario',
        component: InventarioView,
        meta: { requiresAuth: true, title: 'Padrón de Inventario', rolesPermitidos: [1, 3, 4, 5, 6] }
      },
      {
        path: 'resumen-directivo',
        name: 'resumen-directivo',
        component: ResumenDirectivoView,
        meta: { requiresAuth: true, title: 'Déficit y Dotaciones', rolesPermitidos: [1, 3, 4] }
      },

      // 4. Incorporaciones y Migración
      {
        path: 'altas',
        name: 'altas',
        component: DeclaracionAltasView,
        meta: { requiresAuth: true, title: 'Declaración de Altas', rolesPermitidos: [4, 5] }
      },
      {
        path: 'bandeja-incorporaciones',
        name: 'bandeja-incorporaciones',
        component: BandejaIncorporacionesView,
        meta: { requiresAuth: true, title: 'Bandeja de Codificación UBM', rolesPermitidos: [1] }
      },
      {
        path: 'carga-plantillas',
        name: 'carga-plantillas',
        component: CargaPlantillasView,
        meta: { requiresAuth: true, title: 'Migración Inventario Antiguo', rolesPermitidos: [1, 4, 5] }
      },
      {
        path: 'migracion',
        redirect: '/carga-plantillas'
      },

      // 5. Movimientos y Custodia
      {
        path: 'movimiento-interno',
        name: 'movimiento-interno',
        component: MovimientoInternoView,
        meta: { requiresAuth: true, title: 'Traslados entre Aulas', rolesPermitidos: [4, 5] }
      },
      {
        path: 'relevo-custodia',
        name: 'relevo-custodia',
        component: RelevoCustodiaView,
        meta: { requiresAuth: true, title: 'Relevo Custodia Directiva', rolesPermitidos: [1, 3, 4] }
      },

      // 6. Daños y Bajas
      {
        path: 'reporte-danos',
        name: 'reporte-danos',
        component: ReporteDanosView,
        meta: { requiresAuth: true, title: 'Reporte de Daños en Aula', rolesPermitidos: [4, 5, 6] }
      },
      {
        path: 'visto-bueno',
        name: 'visto-bueno',
        component: VistoBuenoBajasView,
        meta: { requiresAuth: true, title: 'Visto Bueno Solicitud Baja', rolesPermitidos: [4] }
      },
      {
        path: 'bajas',
        name: 'bajas',
        component: BandejaBajasView,
        meta: { requiresAuth: true, title: 'Bandeja de Bajas UBM', rolesPermitidos: [1] }
      },

      // 7. Auditoría, Cierre y Reportes
      {
        path: 'inspeccion-perimetral',
        alias: 'auditoria',
        name: 'inspeccion-perimetral',
        component: InspeccionPerimetralView,
        meta: { requiresAuth: true, title: 'Inspección Perimetral GPS', rolesPermitidos: [1, 3, 4, 5, 6] }
      },
      {
        path: 'cierre-gestion',
        name: 'cierre-gestion',
        component: CierreGestionView,
        meta: { requiresAuth: true, title: 'Declaración Jurada Anual', rolesPermitidos: [1, 3, 4] }
      },
      {
        path: 'declaraciones',
        redirect: '/cierre-gestion'
      },
      {
        path: 'archivo-actas',
        name: 'archivo-actas',
        component: ArchivoActasView,
        meta: { requiresAuth: true, title: 'Archivo Central de Actas', rolesPermitidos: [1, 3] }
      },

      // 8. Administración y Usuarios
      {
        path: 'usuarios',
        name: 'usuarios',
        component: GestionUsuariosView,
        meta: { requiresAuth: true, title: 'Gestión de Usuarios', rolesPermitidos: [1, 3] }
      },
      {
        path: 'mi-personal',
        name: 'mi-personal',
        component: MiPersonalView,
        meta: { requiresAuth: true, title: 'Mi Personal', rolesPermitidos: [4] }
      },
      {
        path: 'reasignacion-directores',
        name: 'reasignacion-directores',
        component: ReasignacionDirectoresView,
        meta: { requiresAuth: true, title: 'Reasignación de Directores', rolesPermitidos: [1] }
      },
      {
        path: 'seguridad',
        redirect: '/usuarios'
      },
      {
        path: 'logs',
        name: 'logs',
        component: BitacoraLogsView,
        meta: { requiresAuth: true, title: 'Bitácora de Auditoría', rolesPermitidos: [1] }
      }
    ]
  },
  // Redirección para cualquier ruta desconocida
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes
})

// Navigation Guard (Guardián de Navegación con RBAC estricto y verificación de expiración JWT)
router.beforeEach((to, from, next) => {
  const authStore = useAuthStore()
  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)

  // 1. Verificación de expiración y formato del token JWT en el cliente
  if (authStore.token) {
    let esValido = true
    try {
      const decoded = jwtDecode(authStore.token)
      if (decoded && decoded.exp !== undefined && decoded.exp !== null) {
        if (decoded.exp * 1000 <= Date.now()) {
          esValido = false
        }
      }
      // Un token sin claim exp se trata como vigente
    } catch (err) {
      // Un token que no se puede decodificar se trata como inválido
      esValido = false
    }

    if (!esValido) {
      authStore.logout()
      toast('Su sesión expiró. Ingrese nuevamente.', 'warning')
      return next({ name: 'login', query: { redirect: to.fullPath } })
    }
  }

  // 2. Control de acceso por autenticación y roles
  const ROLES_OPERATIVOS = [1, 3, 4, 5, 6]

  if (requiresAuth && !authStore.isAuthenticated) {
    next({ name: 'login', query: { redirect: to.fullPath } })
  } else if ((to.name === 'login' || to.name === 'login-auth') && authStore.isAuthenticated) {
    if (!ROLES_OPERATIVOS.includes(authStore.userRole)) {
      authStore.logout()
      return next()
    }
    next({ name: 'dashboard' })
  } else {
    if (to.meta.rolesPermitidos && authStore.userRole) {
      if (!to.meta.rolesPermitidos.includes(authStore.userRole)) {
        console.warn('Acceso denegado a ruta por restricción de rol:', to.path)
        if (to.name === 'dashboard' || !ROLES_OPERATIVOS.includes(authStore.userRole)) {
          authStore.logout()
          toast('Su cuenta no cuenta con un rol operativo habilitado. Inicie sesión con una cuenta vigente.', 'error')
          return next({ name: 'login' })
        }
        return next({ name: 'dashboard' })
      }
    }

    // 3. Restricción específica en Modo Director Saliente (solo lectura inventario y entrega de custodia en relevo)
    if (authStore.isDirector && authStore.isModoSaliente) {
      const rutasBloqueadasSaliente = [
        '/cierre-gestion',
        '/declaraciones',
        '/resumen-directivo',
        '/altas',
        '/carga-plantillas',
        '/movimiento-interno',
        '/gestion-ambientes',
        '/visor',
        '/reporte-danos',
        '/visto-bueno',
        '/usuarios',
        '/mi-personal'
      ]
      if (rutasBloqueadasSaliente.some((r) => to.path.startsWith(r))) {
        toast(
          'Acceso restringido: En Modo Director Saliente solo puede consultar inventario y entregar custodia en relevo.',
          'warning'
        )
        return next({ name: 'inventario' })
      }
    }

    next()
  }
})

export default router
