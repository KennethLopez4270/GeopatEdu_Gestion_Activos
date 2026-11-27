<template>
  <Teleport to="body" :disabled="desactivarTeleport">
    <div
      v-if="mostrar"
      class="fixed inset-0 w-screen h-screen z-[9999] flex flex-col bg-[#070e1b] text-white select-none overflow-y-auto"
    >
    <!-- Fondo Institucional Dark Obsidian GAMLP: Topografia + Malla + Resplandores -->
    <div
      class="absolute inset-0 opacity-[0.035] pointer-events-none"
      style="background-image: radial-gradient(circle at 1px 1px, #ffffff 1px, transparent 0); background-size: 28px 28px;"
    ></div>

    <svg
      class="absolute inset-0 w-full h-full opacity-[0.04] pointer-events-none"
      xmlns="http://www.w3.org/2000/svg"
    >
      <defs>
        <pattern id="topomesh-selector" width="120" height="120" patternUnits="userSpaceOnUse">
          <path d="M 0 60 Q 30 30, 60 60 T 120 60" fill="none" stroke="#38bdf8" stroke-width="1" />
          <path d="M 0 30 Q 30 0, 60 30 T 120 30" fill="none" stroke="#38bdf8" stroke-width="0.7" />
          <path d="M 0 90 Q 30 60, 60 90 T 120 90" fill="none" stroke="#38bdf8" stroke-width="0.7" />
          <circle cx="60" cy="60" r="1.5" fill="#38bdf8" />
        </pattern>
      </defs>
      <rect width="100%" height="100%" fill="url(#topomesh-selector)" />
    </svg>

    <!-- Resplandores radiales suaves -->
    <div class="absolute -top-40 -left-40 w-[550px] h-[550px] bg-sky-600/12 rounded-full blur-[130px] pointer-events-none"></div>
    <div class="absolute top-1/2 -right-40 -translate-y-1/2 w-[600px] h-[600px] bg-teal-600/10 rounded-full blur-[140px] pointer-events-none"></div>
    <div class="absolute -bottom-40 left-1/3 w-[500px] h-[500px] bg-indigo-600/12 rounded-full blur-[130px] pointer-events-none"></div>

    <!-- Barra Superior Limpia -->
    <header class="relative z-10 h-16 shrink-0 border-b border-slate-800/80 bg-slate-900/80 backdrop-blur-md px-4 sm:px-8 flex items-center justify-between">
      <div class="flex items-center gap-3">
        <div class="w-10 h-10 rounded-xl bg-gradient-to-tr from-sky-600 to-sky-400 flex items-center justify-center shadow-lg shadow-sky-500/20 text-white">
          <Building2 :size="20" stroke-width="2.2" />
        </div>
        <div>
          <span class="text-sm font-black tracking-tight text-white block">GEOPAT-EDU</span>
          <span class="text-[10px] text-sky-300/80 font-medium hidden sm:block">Gobierno Autónomo Municipal de La Paz</span>
        </div>
      </div>

      <div class="flex items-center gap-3 sm:gap-4">
        <!-- Identidad del Usuario Director -->
        <div class="flex items-center gap-2.5 px-3 py-1.5 rounded-xl bg-slate-800/80 border border-slate-700/80 text-xs">
          <div class="w-6 h-6 rounded-full bg-sky-500/20 text-sky-400 flex items-center justify-center">
            <User :size="13" />
          </div>
          <div class="hidden sm:block text-left">
            <span class="font-bold text-white block leading-tight">
              {{ authStore.usuario?.nombres }} {{ authStore.usuario?.apellidos }}
            </span>
            <span class="text-[10px] text-slate-400 block font-mono">
              CI: {{ authStore.usuario?.carnetIdentidad }}
            </span>
          </div>
          <span class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sky-950 text-sky-300 border border-sky-500/30">
            Director Escolar
          </span>
        </div>

        <!-- Botón Volver al Sistema (Solo si ya había contexto seleccionado previamente) -->
        <button
          v-if="puedeCerrar"
          type="button"
          @click="$emit('cerrar')"
          class="px-3 py-1.5 rounded-xl bg-slate-800 hover:bg-slate-700 text-slate-300 hover:text-white border border-slate-700 text-xs font-semibold flex items-center gap-1.5 transition-colors cursor-pointer"
          title="Regresar a la pantalla anterior"
        >
          <ArrowLeft :size="14" />
          <span class="hidden sm:inline">Volver</span>
        </button>

        <!-- Botón Cerrar Sesión -->
        <button
          type="button"
          @click="handleLogout"
          class="px-3 py-1.5 rounded-xl bg-rose-950/60 hover:bg-rose-900/80 text-rose-200 hover:text-white border border-rose-600/40 text-xs font-semibold flex items-center gap-1.5 transition-colors cursor-pointer shadow-sm"
          title="Cerrar sesión actual"
        >
          <LogOut :size="14" />
          <span class="hidden sm:inline">Cerrar Sesión</span>
        </button>
      </div>
    </header>

    <!-- Contenedor Principal Centrado -->
    <main class="relative z-10 flex-1 flex flex-col justify-center items-center p-4 sm:p-6 max-w-7xl mx-auto w-full min-h-0 overflow-y-auto">
      <!-- Encabezado de Sección -->
      <div class="text-center mb-6 max-w-2xl shrink-0">
        <div class="inline-flex items-center gap-2 px-3 py-1 rounded-full text-xs font-semibold bg-sky-950/80 text-sky-300 border border-sky-500/30 mb-2 shadow-sm">
          <ShieldCheck :size="14" class="text-sky-400" />
          <span>Confirmación de Jurisdicción Directiva</span>
        </div>
        <h2 class="text-2xl sm:text-3xl font-black text-white tracking-tight">
          Seleccione la Unidad Educativa
        </h2>
        <p class="text-xs sm:text-sm text-slate-400 mt-1.5 leading-relaxed">
          Elija la institución educativa para operar en esta sesión de trabajo. Puede cambiar de contexto en cualquier momento desde el conmutador superior.
        </p>
      </div>

      <!-- ESTADO 1: Director SIN institución asignada (Estado vacío explícito) -->
      <div
        v-if="esEstadoVacio"
        class="w-full max-w-md bg-slate-900/95 border border-slate-700/80 rounded-2xl shadow-2xl p-6 sm:p-8 text-center relative overflow-hidden backdrop-blur-xl animate-fadeIn"
      >
        <div class="w-16 h-16 rounded-2xl bg-amber-500/10 border border-amber-500/30 text-amber-400 flex items-center justify-center mx-auto mb-4">
          <AlertTriangle :size="32" />
        </div>
        <h3 class="text-lg sm:text-xl font-bold text-white tracking-tight">
          Sin institución educativa vinculada
        </h3>
        <p class="text-xs sm:text-sm text-slate-300 mt-2.5 leading-relaxed">
          Actualmente no estás relacionado con ninguna institución educativa como Director Titular ni registras activos pendientes bajo tu custodia. Comunícate con la UBM o la DME para regularizar tu asignación.
        </p>
        <div class="mt-6 space-y-2.5">
          <button
            type="button"
            @click="handleLogout"
            class="w-full py-2.5 px-4 rounded-xl bg-slate-800 hover:bg-slate-700 text-white text-xs font-bold border border-slate-700 shadow-md flex items-center justify-center gap-2 transition-all cursor-pointer"
          >
            <LogOut :size="15" />
            <span>Cerrar Sesión</span>
          </button>
          <button
            type="button"
            @click="$emit('reintentar')"
            class="w-full py-2 px-4 text-xs font-semibold text-sky-400 hover:text-sky-300 flex items-center justify-center gap-1.5 transition-colors cursor-pointer"
          >
            <RefreshCw :size="13" />
            <span>Reintentar verificación</span>
          </button>
        </div>
      </div>

      <!-- ESTADO 2: Carrusel Horizontal de Tarjetas (De Izquierda a Derecha) -->
      <div v-else class="w-full flex flex-col items-center min-h-0">
        <!-- Controles de Flecha Lateral para Desplazamiento Horizontal -->
        <div class="w-full flex items-center justify-end gap-2 mb-2 px-2 max-w-5xl">
          <span class="text-xs text-slate-400 font-medium mr-auto">
            {{ totalTarjetas }} {{ totalTarjetas === 1 ? 'institución disponible' : 'instituciones disponibles' }}
          </span>
          <button
            type="button"
            @click="desplazar('izq')"
            class="p-2 rounded-xl bg-slate-800/80 hover:bg-slate-700 text-slate-300 hover:text-white border border-slate-700 transition-colors cursor-pointer"
            title="Desplazar a la izquierda"
          >
            <ChevronLeft :size="18" />
          </button>
          <button
            type="button"
            @click="desplazar('der')"
            class="p-2 rounded-xl bg-slate-800/80 hover:bg-slate-700 text-slate-300 hover:text-white border border-slate-700 transition-colors cursor-pointer"
            title="Desplazar a la derecha"
          >
            <ChevronRight :size="18" />
          </button>
        </div>

        <!-- Contenedor Horizontal con Scroll Suave y Snap -->
        <div
          ref="contenedorCarrusel"
          class="w-full max-w-5xl flex flex-row gap-5 overflow-x-auto scroll-smooth snap-x snap-mandatory py-2 px-2 custom-scrollbar-h"
          :class="{ 'justify-center': totalTarjetas <= 2 }"
        >
          <!-- TARJETA A: Unidad Educativa Titular (Director Titular Activo) -->
          <div
            v-if="unidadTitular"
            class="w-[340px] sm:w-[370px] shrink-0 snap-center rounded-2xl bg-slate-900/90 border-2 border-emerald-500/50 hover:border-emerald-400 p-5 sm:p-6 shadow-2xl shadow-emerald-950/30 flex flex-col justify-between relative overflow-hidden group transition-all duration-300 hover:-translate-y-1"
          >
            <!-- Resplandor sutil esmeralda -->
            <div class="absolute -top-12 -right-12 w-28 h-28 bg-emerald-500/10 rounded-full blur-2xl pointer-events-none"></div>

            <div>
              <!-- Badge de Titularidad -->
              <div class="flex items-center justify-between gap-2">
                <span class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[10px] font-extrabold uppercase tracking-wider bg-emerald-950/90 text-emerald-300 border border-emerald-500/40">
                  <span class="w-1.5 h-1.5 rounded-full bg-emerald-400 animate-pulse"></span>
                  Director Titular • Activo
                </span>
                <span
                  v-if="authStore.isModoTitular && authStore.ueActiva?.idUe === unidadTitular.idUe"
                  class="px-2 py-0.5 rounded-full text-[9px] font-bold bg-emerald-500/20 text-emerald-300 border border-emerald-500/30 font-mono"
                >
                  Seleccionado
                </span>
              </div>

              <!-- Nombre Oficial de la U.E. -->
              <h3 class="text-base sm:text-lg font-bold text-white mt-3 leading-snug group-hover:text-emerald-300 transition-colors line-clamp-2">
                {{ unidadTitular.nombreColegio }}
              </h3>

              <!-- Metadatos de la U.E. con Turno formateado en texto -->
              <div class="mt-2.5 flex flex-wrap items-center gap-2 text-xs text-slate-300">
                <span class="px-2 py-0.5 rounded-md bg-slate-800 border border-slate-700 font-medium">
                  Turno: {{ formatearTurno(unidadTitular.turno) }}
                </span>
                <span class="px-2 py-0.5 rounded-md bg-slate-800 border border-slate-700 font-mono">
                  SIE: {{ unidadTitular.codigoSieAcademico || unidadTitular.idUe }}
                </span>
                <span
                  v-if="unidadTitular.nombreEdificio || unidadTitular.idSieInfraestructura"
                  class="px-2 py-0.5 rounded-md bg-slate-800 border border-slate-700 text-slate-400 truncate max-w-[200px]"
                >
                  {{ unidadTitular.nombreEdificio || `Edificio SIE: ${unidadTitular.idSieInfraestructura}` }}
                </span>
              </div>

              <!-- Bloque Informativo de Operaciones Habilitadas -->
              <div class="mt-4 p-3 rounded-xl bg-slate-800/60 border border-slate-700/60 space-y-1.5 text-xs">
                <span class="text-[10px] font-bold uppercase tracking-wider text-slate-400 block mb-1">
                  Competencias Plenas
                </span>
                <div class="flex items-center gap-2 text-slate-200">
                  <CheckCircle2 :size="14" class="text-emerald-400 shrink-0" />
                  <span>Inventario, catastro y traslados de aula</span>
                </div>
                <div class="flex items-center gap-2 text-slate-200">
                  <CheckCircle2 :size="14" class="text-emerald-400 shrink-0" />
                  <span>Declaración de altas, donaciones y dotaciones</span>
                </div>
                <div class="flex items-center gap-2 text-slate-200">
                  <CheckCircle2 :size="14" class="text-emerald-400 shrink-0" />
                  <span>Firma de Declaración Jurada anual de bienes</span>
                </div>
              </div>
            </div>

            <!-- Botón de Acción Principal -->
            <button
              type="button"
              @click="seleccionarTitular(unidadTitular)"
              class="w-full mt-5 py-3 px-4 rounded-xl bg-gradient-to-r from-emerald-600 to-emerald-500 hover:from-emerald-500 hover:to-emerald-400 text-white font-bold text-xs sm:text-sm shadow-lg shadow-emerald-950/40 flex items-center justify-center gap-2 transition-all cursor-pointer"
            >
              <span>Ingresar a mi Colegio</span>
              <ArrowRight :size="16" />
            </button>
          </div>

          <!-- TARJETAS B..N: Unidades Educativas como Director Saliente (Custodia Pendiente) -->
          <div
            v-for="item in unidadesCustodia"
            :key="item.idUe"
            class="w-[340px] sm:w-[370px] shrink-0 snap-center rounded-2xl bg-slate-900/90 border-2 p-5 sm:p-6 shadow-2xl flex flex-col justify-between relative overflow-hidden group transition-all duration-300 hover:-translate-y-1"
            :class="clasesBordeTarjetaSaliente(item.nivelAlerta)"
          >
            <!-- Resplandor sutil según nivel de alerta -->
            <div
              class="absolute -top-12 -right-12 w-28 h-28 rounded-full blur-2xl pointer-events-none"
              :class="item.nivelAlerta === 'CRITICO' || item.nivelAlerta === 'VENCIDO' ? 'bg-rose-500/10' : 'bg-amber-500/10'"
            ></div>

            <div>
              <!-- Badge de Relevo Saliente -->
              <div class="flex items-center justify-between gap-2">
                <span
                  class="inline-flex items-center gap-1.5 px-3 py-1 rounded-full text-[10px] font-extrabold uppercase tracking-wider border"
                  :class="clasesBadgeSaliente(item.nivelAlerta)"
                >
                  <Clock :size="12" class="shrink-0" />
                  Director Saliente • Entrega de Custodia
                </span>
                <span
                  v-if="authStore.isModoSaliente && authStore.ueActiva?.idUe === item.idUe"
                  class="px-2 py-0.5 rounded-full text-[9px] font-bold bg-amber-500/20 text-amber-300 border border-amber-500/30 font-mono"
                >
                  Seleccionado
                </span>
              </div>

              <!-- Nombre Oficial de la U.E. -->
              <h3 class="text-base sm:text-lg font-bold text-white mt-3 leading-snug group-hover:text-amber-300 transition-colors line-clamp-2">
                {{ item.nombreColegio }}
              </h3>

              <!-- Metadatos de la U.E. con Turno formateado en texto -->
              <div class="mt-2 flex flex-wrap items-center gap-2 text-xs text-slate-300">
                <span class="px-2 py-0.5 rounded-md bg-slate-800 border border-slate-700 font-medium">
                  Turno: {{ formatearTurno(item.turno) }}
                </span>
                <span class="px-2 py-0.5 rounded-md bg-slate-800 border border-slate-700 font-mono">
                  SIE: {{ item.codigoSieAcademico || item.idUe }}
                </span>
              </div>

              <!-- BLOQUE DESTACADO: Conteo de Activos a su Nombre -->
              <div class="mt-3.5 p-3 rounded-xl bg-gradient-to-r from-amber-950/60 to-orange-950/40 border border-amber-500/40 flex items-center gap-3">
                <div class="w-12 h-12 rounded-xl bg-amber-500/20 border border-amber-500/40 flex items-center justify-center shrink-0">
                  <span class="text-xl sm:text-2xl font-black text-amber-300">
                    {{ item.activosPendientes ?? item.totalActivosACustodia ?? 0 }}
                  </span>
                </div>
                <div class="min-w-0">
                  <span class="text-xs font-bold text-amber-200 block leading-tight">
                    {{ item.activosPendientes === 1 ? '1 activo a tu nombre' : `${item.activosPendientes ?? 0} activos a tu nombre` }}
                  </span>
                  <span class="text-[11px] text-amber-300/80 block mt-0.5">
                    Pendientes de entrega formal
                  </span>
                </div>
              </div>

              <!-- BLOQUE: Reloj Legal de 90 Días y Director Entrante -->
              <div class="mt-3 p-3 rounded-xl bg-slate-800/60 border border-slate-700/60 space-y-2 text-xs">
                <div class="flex items-center justify-between">
                  <span class="text-slate-400 text-[11px]">Plazo legal de 90 días:</span>
                  <span
                    class="px-2 py-0.5 rounded-full font-bold text-[10px]"
                    :class="clasesBadgeReloj(item.nivelAlerta)"
                  >
                    {{ item.diasRestantes ?? 0 }}d restantes ({{ item.diasTranscurridos ?? 0 }}/90d)
                  </span>
                </div>

                <!-- Barra de Progreso del Reloj -->
                <div class="w-full bg-slate-700 rounded-full h-1.5 overflow-hidden">
                  <div
                    class="h-full rounded-full transition-all duration-500"
                    :class="clasesBarraProgreso(item.nivelAlerta)"
                    :style="{ width: `${Math.min(100, Math.max(0, ((item.diasTranscurridos || 0) / 90) * 100))}%` }"
                  ></div>
                </div>

                <div class="text-[11px] text-slate-300 pt-0.5">
                  <span class="text-slate-400">Director Entrante: </span>
                  <strong class="text-white">{{ item.nombreDirectorEntrante || 'Por asignar' }}</strong>
                </div>
              </div>

              <!-- Resumen de Competencias en Modo Saliente -->
              <div class="mt-3 text-[11px] text-slate-400 space-y-1">
                <div class="flex items-center gap-1.5">
                  <CheckCircle2 :size="12" class="text-amber-400 shrink-0" />
                  <span>Consulta de bienes asignados a tu custodia</span>
                </div>
                <div class="flex items-center gap-1.5">
                  <CheckCircle2 :size="12" class="text-amber-400 shrink-0" />
                  <span>Traspaso formal y descargo de responsabilidad</span>
                </div>
              </div>
            </div>

            <!-- Botón de Acción Saliente -->
            <button
              type="button"
              @click="seleccionarSaliente(item)"
              class="w-full mt-4 py-3 px-4 rounded-xl bg-gradient-to-r from-amber-600 to-amber-500 hover:from-amber-500 hover:to-amber-400 text-white font-bold text-xs sm:text-sm shadow-lg shadow-amber-950/40 flex items-center justify-center gap-2 transition-all cursor-pointer"
            >
              <span>Gestionar Entrega</span>
              <ArrowRight :size="16" />
            </button>
          </div>
        </div>
      </div>
    </main>

    <!-- Pie Informativo -->
    <footer class="relative z-10 py-3 text-center border-t border-slate-800/80 bg-slate-900/60 backdrop-blur-xs">
      <p class="text-[11px] text-slate-400">
        Plataforma Oficial de Gestión de Activos Fijos y Espacios Escolares &bull; GAMLP {{ anioActual }}
      </p>
    </footer>
  </div>
  </Teleport>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import { formatearTurno } from '@/utils/formatoEducativo'

const anioActual = new Date().getFullYear()
import {
  Building2,
  User,
  ShieldCheck,
  CheckCircle2,
  Clock,
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  ArrowRight,
  ArrowLeft,
  LogOut,
  RefreshCw
} from 'lucide-vue-next'

const props = defineProps({
  mostrar: {
    type: Boolean,
    default: true
  },
  contextoDirectivo: {
    type: Object,
    default: () => null
  },
  puedeCerrar: {
    type: Boolean,
    default: false
  },
  desactivarTeleport: {
    type: Boolean,
    default: () => (typeof process !== 'undefined' && process.env?.NODE_ENV === 'test') || (import.meta.env && import.meta.env.MODE === 'test')
  }
})

const emit = defineEmits([
  'seleccionar-titular',
  'seleccionar-saliente',
  'cerrar',
  'reintentar'
])

const router = useRouter()
const authStore = useAuthStore()
const contenedorCarrusel = ref(null)

const unidadTitular = computed(() => {
  return props.contextoDirectivo?.unidadTitular || null
})

const unidadesCustodia = computed(() => {
  const lista = props.contextoDirectivo?.unidadesCustodiaPendiente
  return Array.isArray(lista) ? lista : []
})

const totalTarjetas = computed(() => {
  let count = 0
  if (unidadTitular.value) count++
  count += unidadesCustodia.value.length
  return count
})

const esEstadoVacio = computed(() => {
  return !unidadTitular.value && unidadesCustodia.value.length === 0
})

function desplazar(direccion) {
  if (!contenedorCarrusel.value) return
  const desplazamiento = 380
  contenedorCarrusel.value.scrollBy({
    left: direccion === 'izq' ? -desplazamiento : desplazamiento,
    behavior: 'smooth'
  })
}

function seleccionarTitular(unidad) {
  emit('seleccionar-titular', unidad)
}

function seleccionarSaliente(item) {
  emit('seleccionar-saliente', item)
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}

function clasesBordeTarjetaSaliente(alerta) {
  switch (alerta) {
    case 'CRITICO':
    case 'VENCIDO':
      return 'border-rose-500/60 hover:border-rose-400 shadow-rose-950/30'
    case 'ADVERTENCIA':
      return 'border-amber-500/60 hover:border-amber-400 shadow-amber-950/30'
    default:
      return 'border-amber-500/40 hover:border-amber-400 shadow-amber-950/20'
  }
}

function clasesBadgeSaliente(alerta) {
  switch (alerta) {
    case 'CRITICO':
    case 'VENCIDO':
      return 'bg-rose-950/90 text-rose-300 border-rose-500/40'
    case 'ADVERTENCIA':
      return 'bg-amber-950/90 text-amber-300 border-amber-500/40'
    default:
      return 'bg-amber-950/90 text-amber-300 border-amber-500/40'
  }
}

function clasesBadgeReloj(alerta) {
  switch (alerta) {
    case 'VENCIDO':
      return 'bg-rose-500 text-white'
    case 'CRITICO':
      return 'bg-rose-950 text-rose-300 border border-rose-500/40'
    case 'ADVERTENCIA':
      return 'bg-amber-950 text-amber-300 border border-amber-500/40'
    default:
      return 'bg-slate-700 text-slate-300'
  }
}

function clasesBarraProgreso(alerta) {
  switch (alerta) {
    case 'VENCIDO':
    case 'CRITICO':
      return 'bg-rose-500'
    case 'ADVERTENCIA':
      return 'bg-amber-400'
    default:
      return 'bg-sky-400'
  }
}
</script>

<style scoped>
.custom-scrollbar-h::-webkit-scrollbar {
  height: 6px;
}
.custom-scrollbar-h::-webkit-scrollbar-track {
  background: rgba(15, 23, 42, 0.6);
  border-radius: 8px;
}
.custom-scrollbar-h::-webkit-scrollbar-thumb {
  background: rgba(56, 189, 248, 0.25);
  border-radius: 8px;
}
.custom-scrollbar-h::-webkit-scrollbar-thumb:hover {
  background: rgba(56, 189, 248, 0.5);
}
</style>
