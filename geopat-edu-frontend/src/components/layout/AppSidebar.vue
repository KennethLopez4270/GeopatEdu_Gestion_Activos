<template>
  <!-- Backdrop oscuro para Drawer Móvil (< 1024px) -->
  <div
    v-if="mobileOpen"
    data-testid="sidebar-mobile-backdrop"
    class="sidebar-mobile-backdrop lg:hidden"
    @click="emit('close-mobile')"
  ></div>

  <aside
    data-testid="app-sidebar"
    class="app-sidebar"
    :class="{ 'is-expanded': isExpanded, 'is-mobile-open': mobileOpen }"
    @mouseenter="handleMouseEnter"
    @mouseleave="handleMouseLeave"
  >
    <!-- ====================================================================
         A. CABECERA (Header / Logotipo de Marca)
         ==================================================================== -->
    <div class="sidebar-header">
      <!-- Monograma Institucional con Ícono SVG -->
      <div class="brand-monogram" @click="togglePin" title="GEOPAT-EDU GAMLP">
        <Building2 :size="22" stroke-width="2.2" />
      </div>

      <!-- Texto de Marca (visible al expandir) -->
      <div v-show="isExpanded" class="brand-info">
        <span class="brand-title">GEOPAT-EDU</span>
        <span class="brand-subtitle">GESTIÓN PATRIMONIAL GAMLP</span>
      </div>

      <!-- Botón Cerrar Drawer en Móvil/Tablet (< 1024px) -->
      <button
        v-if="mobileOpen"
        type="button"
        data-testid="btn-cerrar-sidebar-movil"
        aria-label="Cerrar menú"
        @click="emit('close-mobile')"
        class="btn-pin lg:hidden"
        title="Cerrar menú"
      >
        <X :size="18" />
      </button>

      <!-- Botón de Fijar/Anclar Sidebar (Solo Escritorio) -->
      <button
        v-if="isExpanded && !mobileOpen"
        type="button"
        @click="togglePin"
        class="btn-pin hidden lg:inline-flex"
        :class="{ 'is-pinned': isPinned }"
        :title="isPinned ? 'Desanclar barra lateral' : 'Fijar barra lateral abierta'"
      >
        <Pin v-if="!isPinned" :size="16" />
        <PinOff v-else :size="16" />
      </button>
    </div>

    <!-- ====================================================================
         B. CUERPO CENTRAL (Acordeón de Módulos con RBAC)
         ==================================================================== -->
    <div class="sidebar-body">
      <div
        v-for="mod in visibleModules"
        :key="mod.id"
        class="module-group"
      >
        <!-- Botón del Módulo Principal -->
        <button
          type="button"
          class="module-btn"
          :class="{
            'is-active': isModuleActive(mod),
            'has-open-sub': isModuleOpen(mod.id)
          }"
          @click="handleModuleClick(mod)"
          :title="!isExpanded ? mod.label : undefined"
        >
          <div class="module-icon-box">
            <component :is="mod.icon" :size="19" stroke-width="2" />
          </div>

          <span v-show="isExpanded" class="module-label">
            {{ mod.label }}
          </span>

          <ChevronDown
            v-if="isExpanded && mod.subItems && mod.subItems.length > 0"
            :size="15"
            class="module-chevron"
            :class="{ 'is-open': isModuleOpen(mod.id) }"
          />
        </button>

        <!-- Submenú Acordeón Desplegable -->
        <transition name="submenu">
          <div
            v-if="isExpanded && mod.subItems && isModuleOpen(mod.id)"
            class="submenu-list"
          >
            <router-link
              v-for="sub in mod.subItems"
              :key="sub.path"
              :to="sub.path"
              class="submenu-link"
              :class="{ 'is-link-active': isSubActive(sub.path) }"
              @click="emit('close-mobile')"
            >
              <span class="sub-bullet"></span>
              <span>{{ sub.title }}</span>
            </router-link>
          </div>
        </transition>
      </div>
    </div>

    <!-- ====================================================================
         C. PIE DE BARRA (Footer de Usuario y Cierre de Sesión)
         ==================================================================== -->
    <div class="sidebar-footer">
      <!-- Modo Colapsado -->
      <div v-if="!isExpanded" class="footer-collapsed">
        <div class="user-avatar" :title="authStore.nombreCompleto">
          {{ avatarInitials }}
        </div>
        <button
          type="button"
          @click="handleLogout"
          class="btn-logout"
          title="Cerrar Sesión Segura"
        >
          <LogOut :size="18" stroke-width="2" />
        </button>
      </div>

      <!-- Modo Expandido -->
      <div v-else class="footer-expanded">
        <div class="user-row">
          <div class="user-identity">
            <div class="user-avatar">
              {{ avatarInitials }}
            </div>
            <div class="user-details">
              <span class="user-name" :title="authStore.nombreCompleto">
                {{ authStore.nombreCompleto || 'Usuario Conectado' }}
              </span>
              <span class="user-ci">
                @CI-{{ authStore.usuario?.carnetIdentidad || '000000' }}
              </span>
            </div>
          </div>

          <button
            type="button"
            @click="handleLogout"
            class="btn-logout"
            title="Cerrar sesión"
          >
            <LogOut :size="17" stroke-width="2" />
          </button>
        </div>

        <div class="meta-row">
          <span class="role-badge" :class="roleBadgeClass">
            {{ roleBadgeLabel }}
          </span>
          <span class="ue-scope" :title="currentUeTitle">
            {{ currentUeTitle }}
          </span>
        </div>
      </div>
    </div>
  </aside>
</template>

<script setup>
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import {
  Building2,
  Pin,
  PinOff,
  LayoutDashboard,
  Bell,
  School,
  Map,
  Package,
  BarChart3,
  PlusCircle,
  Inbox,
  FileSpreadsheet,
  ArrowLeftRight,
  UserCheck,
  AlertTriangle,
  FileCheck,
  Trash2,
  ShieldCheck,
  History,
  FileText,
  Download,
  Users,
  ScrollText,
  ChevronDown,
  LogOut,
  X
} from 'lucide-vue-next'

const props = defineProps({
  mobileOpen: {
    type: Boolean,
    default: false
  }
})

const emit = defineEmits(['close-mobile'])

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

// 1. Estado reactivo del Sidebar (Hover, Pin y Drawer Móvil)
const isHovered = ref(false)
const isPinned = ref(false)
const isExpanded = computed(() => props.mobileOpen || isHovered.value || isPinned.value)

function handleMouseEnter() {
  isHovered.value = true
}

function handleMouseLeave() {
  isHovered.value = false
}

function togglePin() {
  isPinned.value = !isPinned.value
}

// 2. Módulos declarativos y RBAC para los 5 Roles Oficiales
const navModules = [
  {
    id: 'inicio',
    label: 'Inicio y Alertas',
    icon: LayoutDashboard,
    basePath: '/dashboard',
    roles: [1, 3, 4, 5, 6],
    subItems: [
      { title: 'Panel Principal', path: '/dashboard', roles: [1, 3, 4, 5, 6] },
      { title: 'Centro de Notificaciones', path: '/notificaciones', roles: [1, 3, 4, 5, 6] }
    ]
  },
  {
    id: 'infraestructura',
    label: 'Infraestructura y Espacios',
    icon: School,
    basePath: '/infraestructura-catastro',
    roles: [1, 3, 4, 5],
    subItems: [
      { title: 'Catastro de Infraestructura', path: '/infraestructura-catastro', roles: [1, 3] },
      { title: 'Colegios y Ambientes', path: '/gestion-ambientes', roles: [4, 5] },
      { title: 'Visor Geográfico SIG', path: '/visor', roles: [1, 3, 4, 5] }
    ]
  },
  {
    id: 'inventario',
    label: 'Inventario y Dotaciones',
    icon: Package,
    basePath: '/inventario',
    roles: [1, 3, 4, 5, 6],
    subItems: [
      { title: 'Padrón de Inventario', path: '/inventario', roles: [1, 3, 4, 5, 6] },
      { title: 'Dotaciones Escolares', path: '/resumen-directivo', roles: [1, 3, 4] }
    ]
  },
  {
    id: 'incorporaciones',
    label: 'Incorporaciones y Migración',
    icon: PlusCircle,
    basePath: '/altas',
    roles: [1, 4, 5],
    subItems: [
      { title: 'Declaración de Altas', path: '/altas', roles: [4, 5] },
      { title: 'Bandeja de Codificación UBM', path: '/bandeja-incorporaciones', roles: [1] },
      { title: 'Migración Inventario Antiguo', path: '/carga-plantillas', roles: [1, 4, 5] }
    ]
  },
  {
    id: 'movimientos',
    label: 'Movimientos y Custodia',
    icon: ArrowLeftRight,
    basePath: '/movimiento-interno',
    roles: [1, 3, 4, 5],
    subItems: [
      { title: 'Traslados entre Aulas', path: '/movimiento-interno', roles: [4, 5] },
      { title: 'Relevo Custodia Directiva', path: '/relevo-custodia', roles: [1, 3, 4] }
    ]
  },
  {
    id: 'bajas',
    label: 'Daños y Bajas',
    icon: AlertTriangle,
    basePath: '/reporte-danos',
    roles: [1, 4, 5, 6],
    subItems: [
      { title: 'Reporte de Daños en Aula', path: '/reporte-danos', roles: [4, 5, 6] },
      { title: 'Visto Bueno Solicitud Baja', path: '/visto-bueno', roles: [4] },
      { title: 'Bandeja de Bajas UBM', path: '/bajas', roles: [1] }
    ]
  },
  {
    id: 'auditoria',
    label: 'Auditoría, Cierre y Reportes',
    icon: ShieldCheck,
    basePath: '/inspeccion-perimetral',
    roles: [1, 3, 4, 5, 6],
    subItems: [
      { title: 'Inspección Perimetral GPS', path: '/inspeccion-perimetral', roles: [1, 3, 4, 5, 6] },
      { title: 'Declaración Jurada Anual', path: '/cierre-gestion', roles: [1, 3, 4] },
      { title: 'Archivo de Actas', path: '/archivo-actas', roles: [1, 3] }
    ]
  },
  {
    id: 'seguridad',
    label: 'Administración y Usuarios',
    icon: Users,
    basePath: '/usuarios',
    roles: [1, 3, 4],
    subItems: [
      { title: 'Gestión de Usuarios', path: '/usuarios', roles: [1, 3] },
      { title: 'Mi Personal', path: '/mi-personal', roles: [4] },
      { title: 'Reasignación de Directores', path: '/reasignacion-directores', roles: [1] },
      { title: 'Bitácora de Auditoría', path: '/logs', roles: [1] }
    ]
  }
]

// Filtrar según el rol actual del usuario autenticado (módulos y sub-ítems RBAC)
const visibleModules = computed(() => {
  const rol = authStore.userRole || 0
  const esSaliente = authStore.isModoSaliente

  return navModules
    .filter(m => {
      if (esSaliente) {
        // En Modo Director Saliente solo se permiten módulos específicos (incluyendo Inspección Perimetral)
        const modulosPermitidosSaliente = ['inicio', 'inventario', 'movimientos', 'auditoria']
        if (!modulosPermitidosSaliente.includes(m.id)) return false
      }
      return m.roles.includes(rol)
    })
    .map(m => {
      let allowedSubs = m.subItems ? m.subItems.filter(s => !s.roles || s.roles.includes(rol)) : []
      if (esSaliente) {
        // En Modo Director Saliente se ocultan Dotaciones, Altas, Traslados de aula, Ambientes, Daños/Bajas, Cierre y Usuarios
        const rutasProhibidasSaliente = [
          '/resumen-directivo',
          '/movimiento-interno',
          '/altas',
          '/carga-plantillas',
          '/gestion-ambientes',
          '/reporte-danos',
          '/visto-bueno',
          '/cierre-gestion',
          '/usuarios',
          '/mi-personal'
        ]
        allowedSubs = allowedSubs.filter(s => !rutasProhibidasSaliente.includes(s.path))
      }
      const resolvedBasePath = allowedSubs.length > 0 ? allowedSubs[0].path : m.basePath
      return {
        ...m,
        basePath: resolvedBasePath,
        subItems: allowedSubs
      }
    })
    .filter(m => m.subItems && m.subItems.length > 0)
})

// Control del acordeón abierto
const openModules = ref(new Set(['inicio']))

function isModuleOpen(id) {
  return openModules.value.has(id)
}

function handleModuleClick(mod) {
  if (!isExpanded.value) {
    isHovered.value = true
  }

  if (openModules.value.has(mod.id)) {
    openModules.value.delete(mod.id)
  } else {
    openModules.value.add(mod.id)
  }

  // Navegar a la ruta base si no tiene sub-ítems o como acción primaria
  if (mod.subItems && mod.subItems.length === 1) {
    router.push(mod.subItems[0].path)
  }
}

function isModuleActive(mod) {
  if (route.path.startsWith(mod.basePath)) return true
  if (mod.subItems && mod.subItems.some(sub => route.path === sub.path.split('?')[0])) return true
  return false
}

function isSubActive(path) {
  const currentFull = route.fullPath
  return currentFull === path || (route.path === path && !route.query.tab)
}

// Sincronizar acordeón con la ruta actual
watch(
  () => route.path,
  (newPath) => {
    for (const mod of navModules) {
      if (newPath.startsWith(mod.basePath) || (mod.subItems && mod.subItems.some(s => newPath === s.path.split('?')[0]))) {
        openModules.value.add(mod.id)
        break
      }
    }
  },
  { immediate: true }
)

// 3. Helpers de Usuario
const avatarInitials = computed(() => {
  const name = authStore.nombreCompleto || 'U'
  const parts = name.trim().split(/\s+/)
  if (parts.length >= 2) {
    return (parts[0][0] + parts[1][0]).toUpperCase()
  }
  return parts[0].substring(0, 2).toUpperCase()
})

const currentUeTitle = computed(() => {
  if (authStore.isModoSaliente && authStore.ueActiva?.nombreColegio) {
    return `Saliente: ${authStore.ueActiva.nombreColegio}`
  }
  return authStore.ueActiva?.nombreColegio || authStore.usuario?.nombreColegio || 'Nivel Central GAMLP'
})

const roleBadgeLabel = computed(() => {
  if (authStore.userRole === 4 && authStore.isModoSaliente) {
    return 'Dir. Saliente'
  }
  switch (authStore.userRole) {
    case 1: return 'Admin UBM'
    case 3: return 'Dir. Educación'
    case 4: return 'Director U.E.'
    case 5: return 'Secretaría U.E.'
    case 6: return 'Conserje U.E.'
    default: return 'Institucional'
  }
})

const roleBadgeClass = computed(() => {
  switch (authStore.userRole) {
    case 1: return 'role-admin'
    case 3: return 'role-educacion'
    case 4: return 'role-director'
    case 5: return 'role-secretaria'
    case 6: return 'role-conserje'
    default: return 'role-secretaria'
  }
})

function handleLogout() {
  authStore.logout()
  router.push('/login')
}
</script>

