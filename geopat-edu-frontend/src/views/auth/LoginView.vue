<template>
  <div class="min-h-screen w-full flex flex-col justify-between items-center p-4 sm:p-6 bg-gradient-to-br from-[#0b1120] via-[#0f172a] to-[#1e293b] relative overflow-hidden select-none">
    <!-- Patrón geométrico sutil y resplandor radial de fondo Dark Obsidian -->
    <div class="absolute inset-0 bg-[linear-gradient(to_right,#1e293b18_1px,transparent_1px),linear-gradient(to_bottom,#1e293b18_1px,transparent_1px)] bg-[size:32px_32px] pointer-events-none"></div>
    <div class="absolute -top-32 -left-32 w-80 h-80 bg-sky-500/10 rounded-full blur-3xl pointer-events-none"></div>
    <div class="absolute -bottom-32 -right-32 w-80 h-80 bg-purple-500/10 rounded-full blur-3xl pointer-events-none"></div>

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
        </form>

        <!-- SECCIÓN: LISTA VERTICAL ESCALABLE CON BUSCADOR PARA USUARIOS DE PRUEBA -->
        <div v-if="mostrarUsuariosPrueba" class="mt-6 pt-5 border-t border-slate-800 text-[11px] text-slate-400">
          <div class="flex items-center justify-between mb-2">
            <span class="font-semibold text-slate-300 flex items-center gap-1.5">
              <ShieldCheck :size="13" class="text-sky-400" />
              <span>Acceso Rápido de Prueba (Contraseña: 123456)</span>
            </span>
            <span class="text-[10px] text-slate-400">
              {{ usuariosFiltrados.length }} disponibles
            </span>
          </div>

          <!-- Input Buscador de Usuarios de Prueba -->
          <div class="relative mb-2">
            <input
              v-model.trim="busquedaUsuario"
              type="text"
              placeholder="Filtrar usuario de prueba por nombre, CI o rol..."
              class="w-full pl-8 pr-3 py-1.5 rounded-lg bg-slate-800/90 border border-slate-700 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500 transition-all"
            />
            <Search :size="13" class="text-slate-400 absolute left-2.5 top-2.5" />
          </div>

          <!-- Lista Vertical Compacta con Scroll Interno Inmutable -->
          <div class="max-h-[210px] overflow-y-auto space-y-2 pr-1 custom-scrollbar">
            <button
              v-for="u in usuariosFiltrados"
              :key="u.ci"
              type="button"
              @click="rellenar(u.ci, '123456')"
              class="w-full p-2.5 rounded-xl bg-slate-800/70 hover:bg-slate-700/80 text-left text-slate-200 transition-all border border-slate-700/60 hover:border-sky-500/50 flex items-center justify-between gap-3 group"
            >
              <div class="flex items-center gap-2.5 min-w-0">
                <div class="w-8 h-8 rounded-lg bg-slate-700/60 flex items-center justify-center shrink-0 text-slate-300 group-hover:text-sky-400 transition-colors">
                  <component :is="u.icono" :size="16" />
                </div>
                <div class="min-w-0">
                  <div class="flex items-center gap-1.5 flex-wrap">
                    <span class="font-bold text-xs truncate text-white group-hover:text-sky-300 transition-colors">
                      {{ u.nombre }}
                    </span>
                    <span class="text-[10px] px-1.5 py-0.2 rounded font-semibold border" :class="u.badgeClase">
                      {{ u.rolNombre }}
                    </span>
                  </div>
                  <p class="text-[10px] text-slate-400 truncate mt-0.5">
                    <span class="font-mono text-slate-300 font-semibold">CI: {{ u.ci }}</span> &bull; {{ u.colegio }}
                  </p>
                </div>
              </div>

              <span class="text-[10px] text-sky-400 font-mono px-2 py-1 rounded bg-slate-700/40 shrink-0 group-hover:bg-sky-500/20 transition-colors">
                123456
              </span>
            </button>

            <!-- Mensaje cuando la búsqueda no coincide -->
            <div v-if="usuariosFiltrados.length === 0" class="py-4 text-center text-slate-500 text-xs">
              No se encontró ningún usuario con ese criterio de búsqueda.
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Pie de Página Institucional Inferior -->
    <footer class="relative z-10 text-center text-xs text-slate-400 py-2 sm:py-3 space-y-1">
      <p class="font-medium text-slate-300">
        GEOPAT-EDU &bull; Sistema Web Geolocalizado de Gestión Patrimonial y Control de Custodia
      </p>
      <p class="text-[11px] text-slate-500">
        Unidad de Bienes Municipales (UBM) &bull; Secretaría Municipal de Educación y Desarrollo Social &bull; GAMLP
      </p>
    </footer>
  </div>
</template>

<script setup>
import { reactive, ref, computed } from 'vue'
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
  AlertCircle,
  School,
  ClipboardList,
  Wrench,
  Search
} from 'lucide-vue-next'

const router = useRouter()
const authStore = useAuthStore()

const showPassword = ref(false)
const busquedaUsuario = ref('')

const mostrarUsuariosPrueba = computed(() => {
  return import.meta.env.DEV === true || import.meta.env.VITE_MOSTRAR_USUARIOS_PRUEBA === 'true'
})

const credentials = reactive({
  carnetIdentidad: '',
  password: ''
})

const errorMessage = ref('')

// Lista oficial de usuarios institucionales de prueba
const usuariosPrueba = [
  {
    ci: '1000001',
    nombre: 'Gonzalo Alarcón Quiroga',
    rolNumero: 1,
    rolNombre: 'Rol 1 • Administrador UBM',
    colegio: 'Nivel Central UBM',
    badgeClase: 'text-purple-300 bg-purple-900/40 border-purple-700/50',
    icono: ShieldCheck
  },
  {
    ci: '3000003',
    nombre: 'Miriam Flores Salcedo',
    rolNumero: 3,
    rolNombre: 'Rol 3 • Dirección Municipal de Educación (DME)',
    colegio: 'Nivel Central DME',
    badgeClase: 'text-amber-300 bg-amber-900/40 border-amber-700/50',
    icono: Building2
  },
  {
    ci: '4000004',
    nombre: 'Víctor Hugo Morales Mamani',
    rolNumero: 4,
    rolNombre: 'Rol 4 • Director de Unidad Educativa (Saliente)',
    colegio: 'U.E. Copacabana "C" Secundaria',
    badgeClase: 'text-emerald-300 bg-emerald-900/40 border-emerald-700/50',
    icono: School
  },
  {
    ci: '4000007',
    nombre: 'Ramiro Quispe Mamani',
    rolNumero: 4,
    rolNombre: 'Rol 4 • Director de Unidad Educativa (Entrante)',
    colegio: 'U.E. Copacabana "C" Secundaria',
    badgeClase: 'text-emerald-300 bg-emerald-900/40 border-emerald-700/50',
    icono: School
  },
  {
    ci: '5000005',
    nombre: 'Sonia Quispe Condori',
    rolNumero: 5,
    rolNombre: 'Rol 5 • Secretaría',
    colegio: 'U.E. Copacabana "C" Secundaria',
    badgeClase: 'text-teal-300 bg-teal-900/40 border-teal-700/50',
    icono: ClipboardList
  },
  {
    ci: '6000006',
    nombre: 'Raúl Choque Huanca',
    rolNumero: 6,
    rolNombre: 'Rol 6 • Conserje',
    colegio: 'U.E. Copacabana "C" Secundaria',
    badgeClase: 'text-sky-300 bg-sky-900/40 border-sky-700/50',
    icono: Wrench
  }
]

const usuariosFiltrados = computed(() => {
  if (!busquedaUsuario.value) return usuariosPrueba
  const q = busquedaUsuario.value.toLowerCase()
  return usuariosPrueba.filter(u =>
    u.ci.toLowerCase().includes(q) ||
    u.nombre.toLowerCase().includes(q) ||
    u.rolNombre.toLowerCase().includes(q) ||
    u.colegio.toLowerCase().includes(q)
  )
})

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

function rellenar(ci, pass) {
  credentials.carnetIdentidad = ci
  credentials.password = pass
}
</script>

<style scoped>
.custom-scrollbar::-webkit-scrollbar {
  width: 5px;
}
.custom-scrollbar::-webkit-scrollbar-track {
  background: rgba(30, 41, 59, 0.5);
  border-radius: 8px;
}
.custom-scrollbar::-webkit-scrollbar-thumb {
  background: rgba(100, 116, 139, 0.5);
  border-radius: 8px;
}
.custom-scrollbar::-webkit-scrollbar-thumb:hover {
  background: rgba(148, 163, 184, 0.8);
}
</style>
