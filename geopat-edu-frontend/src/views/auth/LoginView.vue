<template>
  <div class="min-h-[100dvh] w-full flex flex-col justify-between items-center px-4 py-4 sm:p-6 bg-[#070e1b] relative overflow-x-hidden overflow-y-auto select-none">
    <!-- Fondo Institucional GAMLP: Trama topografica municipal y resplandores Dark Obsidian -->
    <div
      class="absolute inset-0 opacity-[0.035] pointer-events-none"
      style="background-image: radial-gradient(circle at 1px 1px, #ffffff 1px, transparent 0); background-size: 28px 28px;"
    ></div>

    <svg
      class="absolute inset-0 w-full h-full opacity-[0.045] pointer-events-none"
      xmlns="http://www.w3.org/2000/svg"
    >
      <defs>
        <pattern id="topomesh-login" width="120" height="120" patternUnits="userSpaceOnUse">
          <path d="M 0 60 Q 30 30, 60 60 T 120 60" fill="none" stroke="#38bdf8" stroke-width="1" />
          <path d="M 0 30 Q 30 0, 60 30 T 120 30" fill="none" stroke="#38bdf8" stroke-width="0.7" />
          <path d="M 0 90 Q 30 60, 60 90 T 120 90" fill="none" stroke="#38bdf8" stroke-width="0.7" />
          <circle cx="60" cy="60" r="1.5" fill="#38bdf8" />
        </pattern>
      </defs>
      <rect width="100%" height="100%" fill="url(#topomesh-login)" />
    </svg>

    <!-- Resplandores radiales suaves de profundidad visual -->
    <div class="absolute -top-40 -left-40 w-[550px] h-[550px] bg-sky-600/12 rounded-full blur-[130px] pointer-events-none"></div>
    <div class="absolute top-1/2 -right-40 -translate-y-1/2 w-[600px] h-[600px] bg-teal-600/10 rounded-full blur-[140px] pointer-events-none"></div>
    <div class="absolute -bottom-40 left-1/3 w-[500px] h-[500px] bg-indigo-600/12 rounded-full blur-[130px] pointer-events-none"></div>

    <!-- Encabezado Institucional Superior -->
    <header class="relative z-10 text-center pt-2 sm:pt-4">
      <div class="inline-flex items-center gap-2 bg-slate-900/80 backdrop-blur-md px-4 py-1.5 rounded-full border border-slate-700/80 text-xs font-semibold text-sky-200 shadow-xl">
        <span class="w-2 h-2 rounded-full bg-emerald-400 animate-pulse"></span>
        <span>Gobierno Autónomo Municipal de La Paz (GAMLP)</span>
      </div>
    </header>

    <!-- Tarjeta Principal Centrada con Estética Dark Obsidian -->
    <div class="w-full max-w-md my-auto relative z-10 py-4">
      <div class="bg-slate-900/95 backdrop-blur-xl rounded-2xl shadow-2xl p-6 sm:p-8 border border-slate-700/80 relative overflow-hidden">
        <!-- Resplandor decorativo interno -->
        <div class="absolute -top-16 -right-16 w-36 h-36 bg-sky-500/10 rounded-full blur-2xl pointer-events-none"></div>

        <!-- Cabecera de la Tarjeta con Ícono SVG -->
        <div class="text-center mb-6 relative">
          <div class="w-14 h-14 bg-gradient-to-tr from-sky-600 to-sky-400 rounded-xl mx-auto mb-3 flex items-center justify-center shadow-lg shadow-sky-500/20 text-white">
            <Building2 :size="28" stroke-width="2.2" />
          </div>
          <h2 class="text-2xl font-extrabold text-white tracking-tight">Iniciar Sesión</h2>
          <p class="text-xs text-sky-300/80 font-medium mt-1">Plataforma Institucional GEOPAT-EDU (GAMLP)</p>
        </div>

        <!-- Alerta de Error con Ícono SVG -->
        <div
          v-if="errorMessage"
          class="mb-5 p-3 rounded-xl bg-rose-950/60 border border-rose-500/30 text-rose-200 text-xs flex items-start gap-2.5"
        >
          <AlertCircle :size="16" class="text-rose-400 shrink-0 mt-0.5" />
          <span class="leading-relaxed">{{ errorMessage }}</span>
        </div>

        <!-- Formulario de Acceso -->
        <form @submit.prevent="handleSubmit" class="space-y-4">
          <!-- Campo Carnet de Identidad -->
          <div>
            <label for="carnet" class="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5">
              Carnet de Identidad (CI)
            </label>
            <div class="relative">
              <div class="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                <User :size="16" />
              </div>
              <input
                id="carnet"
                v-model.trim="credentials.carnetIdentidad"
                type="text"
                required
                autocomplete="username"
                placeholder="Ej. 1000001"
                class="w-full pl-10 pr-3.5 py-2.5 rounded-xl bg-slate-800/80 border border-slate-700 text-white text-sm placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-sky-500 focus:border-sky-500 transition-all font-mono"
              />
            </div>
          </div>

          <!-- Campo Contraseña -->
          <div>
            <label for="password" class="block text-xs font-semibold text-slate-300 uppercase tracking-wider mb-1.5">
              Contraseña Institucional
            </label>
            <div class="relative">
              <div class="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                <Lock :size="16" />
              </div>
              <input
                id="password"
                v-model="credentials.password"
                :type="showPassword ? 'text' : 'password'"
                required
                autocomplete="current-password"
                placeholder="••••••••"
                class="w-full pl-10 pr-10 py-2.5 rounded-xl bg-slate-800/80 border border-slate-700 text-white text-sm placeholder-slate-500 focus:outline-none focus:ring-2 focus:ring-sky-500 focus:border-sky-500 transition-all font-mono"
              />
              <button
                type="button"
                @click="showPassword = !showPassword"
                class="absolute inset-y-0 right-0 pr-3.5 flex items-center text-slate-400 hover:text-slate-200 transition-colors"
                title="Mostrar / ocultar contraseña"
              >
                <EyeOff v-if="showPassword" :size="16" />
                <Eye v-else :size="16" />
              </button>
            </div>
          </div>

          <!-- Botón de Envío -->
          <div class="pt-2">
            <button
              type="submit"
              :disabled="authStore.loading"
              class="w-full py-2.5 px-4 rounded-xl bg-gradient-to-r from-sky-500 to-sky-600 hover:from-sky-400 hover:to-sky-500 disabled:opacity-60 text-white font-semibold text-sm shadow-md shadow-sky-600/30 focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-offset-slate-900 focus:ring-sky-500 transition-all flex items-center justify-center gap-2 cursor-pointer"
            >
              <span v-if="authStore.loading" class="animate-spin w-4 h-4 border-2 border-white border-t-transparent rounded-full"></span>
              <ShieldCheck v-else :size="17" />
              <span>{{ authStore.loading ? 'Autenticando...' : 'Acceder al Sistema' }}</span>
              <ArrowRight v-if="!authStore.loading" :size="15" />
            </button>
          </div>

          <!-- Enlace y Panel Informativo de Restablecimiento Asistido -->
          <div class="pt-1 text-center">
            <button
              type="button"
              data-testid="btn-olvido-contrasena"
              @click="mostrarAyudaRecuperacion = !mostrarAyudaRecuperacion"
              class="text-xs font-semibold text-sky-400 hover:text-sky-300 underline underline-offset-2 transition-colors cursor-pointer"
            >
              ¿Olvidó su contraseña?
            </button>

            <div
              v-if="mostrarAyudaRecuperacion"
              data-testid="panel-recuperacion-asistida"
              class="mt-3 p-3.5 rounded-xl bg-slate-800/90 border border-sky-500/30 text-left text-[11px] text-slate-300 space-y-1.5 leading-relaxed"
            >
              <p class="font-bold text-sky-300">Restablecimiento asistido institucional:</p>
              <p>&bull; <strong>Secretaría o Conserje:</strong> solicite el restablecimiento al <strong>Director de su Unidad Educativa</strong> o al <strong>Administrador UBM</strong>.</p>
              <p>&bull; <strong>Director de U.E. o Personal UBM:</strong> solicite el restablecimiento al <strong>Administrador UBM</strong>.</p>
              <p>&bull; <strong>Personal DME:</strong> solicite el restablecimiento a la <strong>Dirección Municipal de Educación (DME)</strong> o al <strong>Administrador UBM</strong>.</p>
            </div>
          </div>
        </form>
      </div>
    </div>

    <!-- Pie de Página Institucional Inferior -->
    <footer class="relative z-10 text-center text-xs text-slate-400 py-2 sm:py-3 space-y-1">
      <p class="font-medium text-slate-300">
        GEOPAT-EDU &bull; Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia
      </p>
      <p class="text-[11px] text-slate-500">
        Unidad de Bienes Muebles (UBM) &bull; Secretaría Municipal de Educación y Desarrollo Social &bull; GAMLP
      </p>
    </footer>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import {
  Building2,
  ShieldCheck,
  User,
  Lock,
  Eye,
  EyeOff,
  ArrowRight,
  AlertCircle
} from 'lucide-vue-next'

const router = useRouter()
const authStore = useAuthStore()

const showPassword = ref(false)
const mostrarAyudaRecuperacion = ref(false)

const credentials = reactive({
  carnetIdentidad: '',
  password: ''
})

const errorMessage = ref('')

async function handleSubmit() {
  errorMessage.value = ''
  try {
    await authStore.login({
      carnetIdentidad: credentials.carnetIdentidad,
      password: credentials.password
    })
    router.push('/dashboard')
  } catch (err) {
    if (err.response && err.response.status === 401) {
      errorMessage.value = 'Credenciales incorrectas. Verifique carnet de identidad y contraseña.'
    } else {
      errorMessage.value = authStore.errorMensaje || 'Error al comunicarse con el servidor de autenticación.'
    }
  }
}
</script>
