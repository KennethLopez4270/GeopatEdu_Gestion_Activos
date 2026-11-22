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
            <!-- Selector / Conmutador Rápido de Contexto Directivo -->
            <div v-if="authStore.isDirector && (tieneMultiplesContextos || authStore.isModoSaliente)" class="flex items-center">
              <button
                v-if="authStore.isModoTitular"
                type="button"
                @click="abrirModalContexto"
                class="flex items-center gap-1.5 px-3 py-1.5 rounded-full border border-emerald-300 bg-emerald-50 text-emerald-800 text-xs font-semibold hover:bg-emerald-100 transition-colors shadow-2xs"
                title="Haga clic para cambiar de Unidad Educativa o pasar a entrega de custodia"
              >
                <span class="w-2 h-2 rounded-full bg-emerald-500 animate-pulse"></span>
                <span class="truncate max-w-[150px] sm:max-w-[200px]">Titular: {{ authStore.ueActiva?.nombreColegio || authStore.usuario?.nombreColegio }}</span>
                <ArrowLeftRight :size="13" class="text-emerald-600 shrink-0" />
              </button>

              <button
                v-else
                type="button"
                @click="abrirModalContexto"
                class="flex items-center gap-1.5 px-3 py-1.5 rounded-full border text-xs font-semibold transition-colors shadow-2xs"
                :class="claseBotonContextoSaliente"
                title="Haga clic para alternar entre unidades educativas o volver a gestión titular"
              >
                <span class="w-2 h-2 rounded-full" :class="clasePuntoAlerta"></span>
                <span class="truncate max-w-[150px] sm:max-w-[200px]">Saliente: {{ authStore.ueActiva?.nombreColegio }}</span>
                <span class="font-bold">({{ authStore.relevoDiasRestantes }}d)</span>
                <ArrowLeftRight :size="13" class="shrink-0" />
              </button>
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

      <!-- Banner Persistente de Reloj Legal de 90 Días en Modo Saliente -->
      <div
        v-if="authStore.isModoSaliente"
        class="border-b px-6 py-3 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3 shadow-xs"
        :class="bannerClasses.bg"
      >
        <div class="flex items-center gap-3">
          <div class="p-2 rounded-xl shrink-0" :class="bannerClasses.iconBox">
            <Clock :size="20" />
          </div>
          <div>
            <div class="flex items-center gap-2 flex-wrap">
              <span class="text-xs font-black uppercase tracking-wider" :class="bannerClasses.title">
                Modo Director Saliente &bull; Reloj Legal de 90 Días
              </span>
              <span class="px-2 py-0.5 rounded-full text-[10px] font-bold" :class="bannerClasses.badge">
                {{ etiquetaNivelAlerta }}
              </span>
            </div>
            <p class="text-xs mt-0.5" :class="bannerClasses.text">
              U.E. <strong>{{ authStore.ueActiva?.nombreColegio || 'Anterior' }}</strong>:
              Han transcurrido <strong>{{ authStore.resumenRelevoActivo?.diasTranscurridos ?? 0 }}</strong> días desde el relevo
              <span v-if="authStore.resumenRelevoActivo?.fechaCambioDirector">({{ authStore.resumenRelevoActivo.fechaCambioDirector }})</span>.
              Te quedan <strong>{{ authStore.relevoDiasRestantes }}</strong> de 90 días para regularizar
              <strong>{{ authStore.resumenRelevoActivo?.activosPendientes ?? 0 }}</strong> activos bajo tu custodia nominal hacia el Director Entrante.
            </p>
          </div>
        </div>

        <div class="flex items-center gap-2 shrink-0">
          <router-link
            to="/relevo-custodia"
            class="px-3 py-1.5 rounded-lg text-xs font-bold text-white shadow-xs transition-colors"
            :class="bannerClasses.btnPrimary"
          >
            Traspasar en Relevo
          </router-link>
          <button
            type="button"
            @click="abrirModalContexto"
            class="px-3 py-1.5 rounded-lg text-xs font-semibold bg-white/80 hover:bg-white text-slate-700 border border-slate-300 shadow-2xs transition-colors"
          >
            Cambiar U.E.
          </button>
        </div>
      </div>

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

    <!-- Modal Selector de Contexto Directivo Post-Login o Bajo Demanda -->
    <div
      v-if="mostrarModalSelector"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/60 backdrop-blur-xs animate-fadeIn"
    >
      <div class="bg-white rounded-2xl shadow-2xl border border-slate-200 max-w-2xl w-full p-6 overflow-hidden">
        <div class="flex items-start justify-between pb-4 border-b border-slate-200">
          <div class="flex items-center gap-3">
            <div class="w-10 h-10 rounded-xl bg-sky-100 text-sky-700 flex items-center justify-center">
              <School :size="22" />
            </div>
            <div>
              <h3 class="text-lg font-bold text-slate-900 leading-tight">
                Seleccione el Contexto de Operación
              </h3>
              <p class="text-xs text-slate-500 mt-0.5">
                Usted posee funciones directivas titulares o custodia de bienes pendiente de entrega
              </p>
            </div>
          </div>
          <button
            v-if="sessionStorageValido"
            type="button"
            @click="mostrarModalSelector = false"
            class="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100"
            title="Cerrar modal"
          >
            <X :size="18" />
          </button>
        </div>

        <div class="py-5 space-y-4 max-h-[65vh] overflow-y-auto pr-1">
          <!-- Opción 1: Unidad Educativa Actual (Director Titular) -->
          <div
            v-if="contextoDirectivo?.unidadTitular"
            @click="elegirContextoTitular"
            class="group p-4 rounded-xl border-2 transition-all cursor-pointer flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4"
            :class="authStore.isModoTitular && authStore.ueActiva?.idUe === contextoDirectivo.unidadTitular.idUe
              ? 'border-emerald-500 bg-emerald-50/60 shadow-xs'
              : 'border-slate-200 hover:border-emerald-400 hover:bg-slate-50'"
          >
            <div class="flex items-start gap-3">
              <div class="w-9 h-9 rounded-lg bg-emerald-100 text-emerald-700 flex items-center justify-center shrink-0 mt-0.5">
                <CheckCircle2 :size="20" />
              </div>
              <div>
                <div class="flex items-center gap-2">
                  <span class="text-xs font-black uppercase tracking-wider text-emerald-800">
                    Director Titular (Gestión Plena)
                  </span>
                  <span
                    v-if="authStore.isModoTitular"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-200 text-emerald-900"
                  >
                    Activo
                  </span>
                </div>
                <h4 class="text-sm font-bold text-slate-900 mt-1">
                  {{ contextoDirectivo.unidadTitular.nombreColegio }}
                </h4>
                <p class="text-xs text-slate-500 mt-0.5">
                  Turno: {{ contextoDirectivo.unidadTitular.turno || 'Regular' }} &bull; Edificio SIE: {{ contextoDirectivo.unidadTitular.idSieInfraestructura || 'N/A' }}
                </p>
                <p class="text-[11px] text-emerald-700 mt-1 font-medium">
                  Operaciones habilitadas: altas, inventario pleno, traslados internos y firma de Declaración Jurada anual.
                </p>
              </div>
            </div>

            <button
              type="button"
              class="px-4 py-2 rounded-lg text-xs font-bold shrink-0 transition-colors"
              :class="authStore.isModoTitular
                ? 'bg-emerald-600 text-white'
                : 'bg-emerald-100 text-emerald-800 group-hover:bg-emerald-600 group-hover:text-white'"
            >
              Seleccionar Titular
            </button>
          </div>

          <!-- Opción 2: Unidades Educativas Anteriores con Activos a su Cargo (Director Saliente) -->
          <div
            v-for="item in (contextoDirectivo?.unidadesCustodiaPendiente || [])"
            :key="item.idUe"
            @click="elegirContextoSaliente(item)"
            class="group p-4 rounded-xl border-2 transition-all cursor-pointer flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4"
            :class="authStore.isModoSaliente && authStore.ueActiva?.idUe === item.idUe
              ? 'border-amber-500 bg-amber-50/60 shadow-xs'
              : 'border-slate-200 hover:border-amber-400 hover:bg-slate-50'"
          >
            <div class="flex items-start gap-3">
              <div class="w-9 h-9 rounded-lg bg-amber-100 text-amber-700 flex items-center justify-center shrink-0 mt-0.5">
                <Clock :size="20" />
              </div>
              <div>
                <div class="flex items-center gap-2 flex-wrap">
                  <span class="text-xs font-black uppercase tracking-wider text-amber-800">
                    Director Saliente (Entrega de Custodia)
                  </span>
                  <span
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold"
                    :class="obtenerClaseBadgeAlertaModal(item.nivelAlerta)"
                  >
                    {{ item.nivelAlerta }} &bull; {{ item.diasRestantes }}d restantes
                  </span>
                </div>
                <h4 class="text-sm font-bold text-slate-900 mt-1">
                  {{ item.nombreColegio }}
                </h4>
                <p class="text-xs text-slate-500 mt-0.5">
                  Director Entrante: <strong>{{ item.nombreDirectorEntrante || 'Por asignar' }}</strong> &bull;
                  Activos pendientes de entrega: <strong class="text-amber-800">{{ item.activosPendientes }}</strong>
                </p>
                <p class="text-[11px] text-slate-500 mt-1">
                  Plazo legal de 90 días: {{ item.diasTranscurridos }} días transcurridos desde el {{ item.fechaCambioDirector || 'relevo' }}.
                </p>
              </div>
            </div>

            <button
              type="button"
              class="px-4 py-2 rounded-lg text-xs font-bold shrink-0 transition-colors"
              :class="authStore.isModoSaliente && authStore.ueActiva?.idUe === item.idUe
                ? 'bg-amber-600 text-white'
                : 'bg-amber-100 text-amber-800 group-hover:bg-amber-600 group-hover:text-white'"
            >
              Regularizar Custodia
            </button>
          </div>
        </div>

        <div class="pt-4 border-t border-slate-200 text-right">
          <p class="text-[11px] text-slate-400">
            Podrá cambiar de contexto en cualquier momento desde el selector superior de la cabecera.
          </p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import AppSidebar from '@/components/layout/AppSidebar.vue'
import { Bell, ArrowLeftRight, Clock, School, CheckCircle2, X } from 'lucide-vue-next'
import trazabilidadService from '@/services/trazabilidadService'
import { toast } from '@/utils/notify'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const contextoDirectivo = ref(null)
const mostrarModalSelector = ref(false)
const sessionStorageValido = computed(() => sessionStorage.getItem('contextoSeleccionado') === 'true')

async function cargarContextoDirectivo() {
  if (authStore.userRole === 4 && authStore.usuario?.idUsuario) {
    try {
      const ctx = await trazabilidadService.obtenerMiContextoDirectivo(authStore.usuario.idUsuario)
      contextoDirectivo.value = ctx
      authStore.setContextoDirectivo(ctx)

      // Evaluar apertura del modal selector post-login si hay múltiples opciones
      const pendientes = ctx?.unidadesCustodiaPendiente || []
      const tieneVariasOpciones = (ctx?.unidadTitular && pendientes.length > 0) || pendientes.length > 1
      if (tieneVariasOpciones && !sessionStorage.getItem('contextoSeleccionado')) {
        mostrarModalSelector.value = true
      }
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

const tieneMultiplesContextos = computed(() => {
  const pendientes = contextoDirectivo.value?.unidadesCustodiaPendiente || []
  return (contextoDirectivo.value?.unidadTitular && pendientes.length > 0) || pendientes.length > 1
})

function abrirModalContexto() {
  mostrarModalSelector.value = true
}

function elegirContextoTitular() {
  if (!contextoDirectivo.value?.unidadTitular) return
  authStore.seleccionarContexto('TITULAR', contextoDirectivo.value.unidadTitular, null)
  mostrarModalSelector.value = false
  toast(`Contexto activo: Director Titular — ${contextoDirectivo.value.unidadTitular.nombreColegio}`, 'success')
}

function elegirContextoSaliente(item) {
  if (!item) return
  authStore.seleccionarContexto('SALIENTE', item.unidadEducativa, item)
  mostrarModalSelector.value = false
  toast(`Contexto activo: Director Saliente — ${item.nombreColegio}`, 'info')

  const rutasBloqueadas = [
    '/cierre-gestion',
    '/declaraciones',
    '/resumen-directivo',
    '/altas',
    '/carga-plantillas',
    '/movimiento-interno',
    '/gestion-ambientes',
    '/usuarios',
    '/auditoria'
  ]
  if (rutasBloqueadas.some((r) => route.path.startsWith(r))) {
    router.push({ name: 'inventario' })
  }
}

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

const nivelAlerta = computed(() => authStore.relevoNivelAlerta)

const etiquetaNivelAlerta = computed(() => {
  switch (nivelAlerta.value) {
    case 'COMPLETADO': return 'Completado (0 pendientes)'
    case 'NORMAL': return `Plazo Regular (${authStore.relevoDiasRestantes}d restantes)`
    case 'ADVERTENCIA': return `Advertencia (${authStore.relevoDiasRestantes}d restantes)`
    case 'CRITICO': return `Crítico (${authStore.relevoDiasRestantes}d restantes)`
    case 'VENCIDO': return 'Plazo Vencido (> 90 días)'
    default: return `${authStore.relevoDiasRestantes}d restantes`
  }
})

const bannerClasses = computed(() => {
  switch (nivelAlerta.value) {
    case 'COMPLETADO':
      return {
        bg: 'bg-emerald-50 border-emerald-200',
        iconBox: 'bg-emerald-100 text-emerald-700',
        title: 'text-emerald-950',
        text: 'text-emerald-800',
        badge: 'bg-emerald-100 text-emerald-800 border border-emerald-300',
        btnPrimary: 'bg-emerald-600 hover:bg-emerald-700'
      }
    case 'ADVERTENCIA':
      return {
        bg: 'bg-amber-50 border-amber-300',
        iconBox: 'bg-amber-100 text-amber-700',
        title: 'text-amber-950',
        text: 'text-amber-900',
        badge: 'bg-amber-100 text-amber-800 border border-amber-300',
        btnPrimary: 'bg-amber-600 hover:bg-amber-700'
      }
    case 'CRITICO':
      return {
        bg: 'bg-orange-50 border-orange-300',
        iconBox: 'bg-orange-100 text-orange-700 animate-pulse',
        title: 'text-orange-950',
        text: 'text-orange-900',
        badge: 'bg-orange-100 text-orange-800 border border-orange-300 animate-pulse',
        btnPrimary: 'bg-orange-600 hover:bg-orange-700'
      }
    case 'VENCIDO':
      return {
        bg: 'bg-rose-50 border-rose-300',
        iconBox: 'bg-rose-100 text-rose-700 animate-pulse',
        title: 'text-rose-950',
        text: 'text-rose-900',
        badge: 'bg-rose-100 text-rose-800 border border-rose-300 animate-pulse',
        btnPrimary: 'bg-rose-600 hover:bg-rose-700'
      }
    case 'NORMAL':
    default:
      return {
        bg: 'bg-sky-50 border-sky-200',
        iconBox: 'bg-sky-100 text-sky-700',
        title: 'text-sky-950',
        text: 'text-sky-800',
        badge: 'bg-sky-100 text-sky-800 border border-sky-300',
        btnPrimary: 'bg-sky-600 hover:bg-sky-700'
      }
  }
})

const claseBotonContextoSaliente = computed(() => {
  switch (nivelAlerta.value) {
    case 'COMPLETADO': return 'bg-emerald-50 border-emerald-300 text-emerald-800 hover:bg-emerald-100'
    case 'ADVERTENCIA': return 'bg-amber-50 border-amber-300 text-amber-800 hover:bg-amber-100'
    case 'CRITICO': return 'bg-orange-50 border-orange-300 text-orange-800 hover:bg-orange-100 animate-pulse'
    case 'VENCIDO': return 'bg-rose-50 border-rose-300 text-rose-800 hover:bg-rose-100 animate-pulse'
    case 'NORMAL':
    default: return 'bg-sky-50 border-sky-300 text-sky-800 hover:bg-sky-100'
  }
})

const clasePuntoAlerta = computed(() => {
  switch (nivelAlerta.value) {
    case 'COMPLETADO': return 'bg-emerald-500'
    case 'ADVERTENCIA': return 'bg-amber-500'
    case 'CRITICO': return 'bg-orange-500'
    case 'VENCIDO': return 'bg-rose-500'
    case 'NORMAL':
    default: return 'bg-sky-500'
  }
})

function obtenerClaseBadgeAlertaModal(nivel) {
  switch (nivel) {
    case 'COMPLETADO': return 'bg-emerald-100 text-emerald-800 border border-emerald-300'
    case 'ADVERTENCIA': return 'bg-amber-100 text-amber-800 border border-amber-300'
    case 'CRITICO': return 'bg-orange-100 text-orange-800 border border-orange-300'
    case 'VENCIDO': return 'bg-rose-100 text-rose-800 border border-rose-300'
    case 'NORMAL':
    default: return 'bg-sky-100 text-sky-800 border border-sky-300'
  }
}
</script>
