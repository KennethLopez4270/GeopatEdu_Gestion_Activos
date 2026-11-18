<template>
  <div class="min-h-screen bg-slate-100 flex font-sans antialiased">
    <!-- 1. Barra Lateral Inteligente Colapsable (Tema Dark Obsidian) -->
    <AppSidebar />

    <!-- 2. Shell Principal de Contenido -->
    <div class="main-wrapper">
      <!-- Barra Superior / Topbar del Shell -->
      <header class="bg-white border-b border-slate-200/80 sticky top-0 z-30 shadow-xs">
        <div class="px-6 h-16 flex items-center justify-between">
          <!-- Título Dinámico del Módulo Actual -->
          <div class="flex items-center gap-3">
            <div>
              <h1 class="text-base font-bold text-slate-800 tracking-tight leading-tight">
                {{ route.meta.title || 'Panel de Control' }}
              </h1>
              <p class="text-[11px] text-slate-400 font-medium">
                Gobierno Autónomo Municipal de La Paz &bull; Sistema GEOPAT-EDU
              </p>
            </div>
          </div>

          <!-- Controles de Estado, Permisos y Alertas -->
          <div class="flex items-center gap-3">
            <!-- Indicador de Doble Jurisdicción Directiva (Saliente vs Entrante) -->
            <div
              v-if="contextoDirectivo?.tieneDobleJurisdiccion"
              class="hidden lg:flex items-center gap-2"
            >
              <span
                class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-sky-50 border border-sky-300 text-[11px] font-semibold text-sky-800"
                :title="'Gestión Plena en: ' + (contextoDirectivo.ueEntranteTitular?.nombreColegio || 'U.E. Entrante')"
              >
                <span class="w-2 h-2 rounded-full bg-sky-500"></span>
                <span>Entrante — Gestión plena ({{ contextoDirectivo.ueEntranteTitular?.nombreColegio }})</span>
              </span>
              <span
                class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-amber-50 border border-amber-300 text-[11px] font-semibold text-amber-800"
                :title="'Pendiente de Entrega en: ' + (contextoDirectivo.ueSalienteEnRelevo?.nombreColegio || 'U.E. Saliente')"
              >
                <span class="w-2 h-2 rounded-full bg-amber-500"></span>
                <span>Saliente — Pendiente de entrega ({{ contextoDirectivo.ueSalienteEnRelevo?.nombreColegio }})</span>
              </span>
            </div>

            <!-- Indicador de Nivel de Acceso y Permisos -->
            <div class="hidden sm:flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-slate-100 border border-slate-200 text-[11px] font-semibold text-slate-700">
              <span class="w-2 h-2 rounded-full" :class="permisoDotColor"></span>
              <span>{{ permisoEtiqueta }}</span>
            </div>

            <!-- Botón de Notificaciones con Contador SVG -->
            <router-link
              to="/notificaciones"
              class="relative p-2 rounded-lg text-slate-500 hover:text-slate-800 hover:bg-slate-100 transition-colors"
              title="Buzón de notificaciones del sistema"
            >
              <Bell :size="18" stroke-width="2" />
              <span class="absolute top-1.5 right-1.5 w-2 h-2 bg-sky-500 rounded-full ring-2 ring-white"></span>
            </router-link>

            <!-- Separador -->
            <div class="h-6 w-px bg-slate-200"></div>

            <!-- Identidad de Sesión Compacta -->
            <div class="flex items-center gap-2">
              <div class="w-8 h-8 rounded-full bg-slate-800 text-sky-300 font-bold text-xs flex items-center justify-center shadow-xs">
                {{ avatarInitials }}
              </div>
              <div class="hidden md:block text-left text-xs">
                <p class="font-bold text-slate-800 leading-none">{{ authStore.nombreCompleto || 'Usuario' }}</p>
                <p class="text-[10px] text-slate-400 mt-0.5">{{ authStore.usuario?.nombreColegio || 'Sede Central' }}</p>
              </div>
            </div>
          </div>
        </div>
      </header>

      <!-- 3. Contenedor de la Vista Activa -->
      <main class="flex-1 p-6 md:p-8 max-w-7xl mx-auto w-full">
        <router-view />
      </main>

      <!-- 4. Pie de Página del Sistema -->
      <footer class="bg-white border-t border-slate-200/80 py-3.5 px-6 text-xs text-slate-400 text-center flex flex-col sm:flex-row items-center justify-between gap-2">
        <p>Gobierno Autónomo Municipal de La Paz &bull; Secretaría Municipal de Educación</p>
        <p class="font-mono text-[11px]">GEOPAT-EDU v1.0 &bull; Dark Obsidian UI</p>
      </footer>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import { Bell } from 'lucide-vue-next'
import trazabilidadService from '@/services/trazabilidadService'

const route = useRoute()
const authStore = useAuthStore()

const contextoDirectivo = ref(null)

async function cargarContextoDirectivo() {
  if (authStore.userRole === 4 && authStore.usuario?.idUsuario) {
    try {
      const ctx = await trazabilidadService.obtenerMiContextoDirectivo(authStore.usuario.idUsuario)
      contextoDirectivo.value = ctx
    } catch (err) {
      contextoDirectivo.value = null
    }
  } else {
    contextoDirectivo.value = null
  }
}

onMounted(() => {
  cargarContextoDirectivo()
})

watch(
  () => authStore.usuario?.idUsuario,
  () => {
    cargarContextoDirectivo()
  }
)

const avatarInitials = computed(() => {
  const name = authStore.nombreCompleto || 'U'
  const parts = name.trim().split(/\s+/)
  if (parts.length >= 2) {
    return (parts[0][0] + parts[1][0]).toUpperCase()
  }
  return parts[0].substring(0, 2).toUpperCase()
})

const permisoEtiqueta = computed(() => {
  switch (authStore.userRole) {
    case 1: return 'Control Total / Administrador UBM'
    case 3: return 'Dictamen Directivo / Dirección Municipal DME'
    case 4: return 'Custodio Titular / Director U.E.'
    case 5: return 'Custodia Auxiliar / Secretaría U.E.'
    case 6: return 'Auxiliar / Conserje U.E.'
    default: return 'Acceso Institucional'
  }
})

const permisoDotColor = computed(() => {
  switch (authStore.userRole) {
    case 1: return 'bg-purple-500'
    case 3: return 'bg-amber-500'
    case 4: return 'bg-emerald-500'
    case 5: return 'bg-teal-400'
    case 6: return 'bg-sky-400'
    default: return 'bg-slate-400'
  }
})
</script>
