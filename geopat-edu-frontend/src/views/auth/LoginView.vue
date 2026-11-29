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

        <!-- SECCIÓN: LISTA VERTICAL ESCALABLE CON BUSCADOR PARA USUARIOS DE PRUEBA -->
        <div v-if="mostrarUsuariosPrueba" class="mt-6 pt-5 border-t border-slate-800 text-[11px] text-slate-400">
          <div class="flex items-center justify-between mb-2">
            <span class="font-semibold text-slate-300 flex items-center gap-1.5">
              <ShieldCheck :size="13" class="text-sky-400" />
              <span>Acceso Rápido de Prueba (Contraseña: Password123!)</span>
            </span>
            <span class="text-[10px] text-slate-400 font-mono">
              {{ usuariosFiltrados.length }} disponibles
            </span>
          </div>

          <!-- Input Buscador de Usuarios de Prueba -->
          <div class="relative mb-2">
            <input
              v-model.trim="busquedaUsuario"
              type="text"
              placeholder="Filtrar por nombre, carnet o colegio..."
              class="w-full pl-8 pr-3 py-1.5 rounded-lg bg-slate-800/90 border border-slate-700 text-xs text-white placeholder-slate-500 focus:outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500 transition-all"
            />
            <Search :size="13" class="text-slate-400 absolute left-2.5 top-2.5" />
          </div>

          <!-- Lista Vertical Agrupada por Rol con Scroll Interno -->
          <div class="max-h-[220px] overflow-y-auto space-y-3 pr-1 custom-scrollbar">
            <div v-for="grupo in gruposUsuarios" :key="grupo.rol" class="space-y-1.5">
              <!-- Encabezado Oficial del Rol -->
              <div class="flex items-center gap-2 pt-1 pb-0.5 px-1 sticky top-0 bg-slate-900/95 backdrop-blur-sm z-10">
                <component :is="grupo.icono" :size="13" class="text-sky-400" />
                <span class="text-[10px] font-bold uppercase tracking-wider text-slate-300">
                  {{ grupo.nombre }}
                </span>
                <span class="text-[9px] px-1.5 py-0.2 rounded font-mono font-bold bg-slate-800 text-slate-400 border border-slate-700">
                  {{ grupo.usuarios.length }}
                </span>
              </div>

              <!-- Filas de Usuarios -->
              <div class="space-y-1.5">
                <button
                  v-for="u in grupo.usuarios"
                  :key="u.idUsuario || u.carnetIdentidad"
                  type="button"
                  @click="rellenar(u.carnetIdentidad, 'Password123!')"
                  class="w-full p-2.5 rounded-xl bg-slate-800/70 hover:bg-slate-700/80 text-left text-slate-200 transition-all border border-slate-700/60 hover:border-sky-500/50 flex items-center justify-between gap-3 group"
                >
                  <div class="flex items-center gap-2.5 min-w-0">
                    <div class="w-8 h-8 rounded-lg bg-slate-700/60 flex items-center justify-center shrink-0 text-slate-300 group-hover:text-sky-400 transition-colors">
                      <component :is="grupo.icono" :size="16" />
                    </div>
                    <div class="min-w-0">
                      <div class="flex items-center gap-1.5 flex-wrap">
                        <span class="font-bold text-xs truncate text-white group-hover:text-sky-300 transition-colors">
                          {{ u.nombres }} {{ u.apellidos }}
                        </span>
                      </div>
                      <p class="text-[10px] text-slate-400 truncate mt-0.5">
                        <span class="font-mono text-slate-300 font-semibold">CI: {{ u.carnetIdentidad }}</span>
                        &bull; {{ u.nombreColegio || 'Nivel Central' }}
                        <template v-if="u.turno">
                          &bull; Turno {{ u.turno }}
                        </template>
                      </p>
                    </div>
                  </div>

                  <div class="flex items-center gap-1.5 shrink-0">
                    <span class="text-[10px] text-sky-400 font-mono px-2 py-0.5 rounded bg-slate-700/40 group-hover:bg-sky-500/20 transition-colors">
                      Password123!
                    </span>
                    <button
                      type="button"
                      @click.stop="iniciarSesionDirecta(u.carnetIdentidad, 'Password123!')"
                      class="text-[10px] font-bold px-2 py-1 rounded bg-sky-600 hover:bg-sky-500 text-white transition-all shadow-sm flex items-center gap-1"
                      title="Iniciar sesión inmediatamente con este usuario"
                    >
                      <span>Entrar</span>
                      <ArrowRight :size="11" />
                    </button>
                  </div>
                </button>
              </div>
            </div>

            <!-- Mensaje cuando la búsqueda no coincide -->
            <div v-if="usuariosFiltrados.length === 0" class="py-4 text-center text-slate-500 text-xs">
              No se encontró ningún usuario con ese criterio de búsqueda.
            </div>
          </div>

          <!-- Texto de Ayuda -->
          <p class="text-[10px] text-slate-400 mt-2 italic border-t border-slate-800/80 pt-2">
            Contraseña por defecto de los usuarios de prueba: Password123! (un usuario con otra contraseña no ingresará con el autocompletado)
          </p>
        </div>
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
import { reactive, ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import { seguridadService } from '@/services/seguridadService'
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
const mostrarAyudaRecuperacion = ref(false)
const busquedaUsuario = ref('')

// Usuarios institucionales de prueba por defecto (disponibles inmediatamente en pantalla)
const USUARIOS_DEMO_DEFAULT = [
  {
    idUsuario: 2,
    rol: 1,
    nombres: 'Gonzalo',
    apellidos: 'Alarcón Quiroga',
    carnetIdentidad: '1000001',
    nombreColegio: 'Nivel Central UBM',
    turno: null
  },
  {
    idUsuario: 4,
    rol: 3,
    nombres: 'Miriam',
    apellidos: 'Flores Salcedo',
    carnetIdentidad: '3000003',
    nombreColegio: 'Nivel Central DME',
    turno: null
  },
  {
    idUsuario: 8,
    rol: 4,
    nombres: 'Ramiro',
    apellidos: 'Quispe Mamani',
    carnetIdentidad: '4000007',
    nombreColegio: 'U.E. Copacabana "C" Secundaria',
    turno: 'Mañana'
  },
  {
    idUsuario: 5,
    rol: 4,
    nombres: 'Víctor Hugo',
    apellidos: 'Morales Mamani',
    carnetIdentidad: '4000004',
    nombreColegio: 'U.E. Copacabana Primaria',
    turno: 'Tarde'
  },
  {
    idUsuario: 9,
    rol: 4,
    nombres: 'Elena',
    apellidos: 'Choque Flores',
    carnetIdentidad: '4000008',
    nombreColegio: 'CEA Copacabana Nocturno',
    turno: 'Noche'
  },
  {
    idUsuario: 10,
    rol: 4,
    nombres: 'Carlos',
    apellidos: 'Mendoza Aliaga',
    carnetIdentidad: '4000009',
    nombreColegio: 'U.E. Simón Bolívar Central',
    turno: 'Mañana'
  },
  {
    idUsuario: 6,
    rol: 5,
    nombres: 'Sonia',
    apellidos: 'Quispe Condori',
    carnetIdentidad: '5000005',
    nombreColegio: 'U.E. Copacabana "C" Secundaria',
    turno: 'Mañana'
  },
  {
    idUsuario: 7,
    rol: 6,
    nombres: 'Raúl',
    apellidos: 'Choque Huanca',
    carnetIdentidad: '6000006',
    nombreColegio: 'U.E. Copacabana "C" Secundaria',
    turno: 'Mañana'
  }
]

const usuariosDemostracion = ref([...USUARIOS_DEMO_DEFAULT])

const esAmbienteDemo = computed(() => {
  return import.meta.env.DEV === true || import.meta.env.VITE_MOSTRAR_USUARIOS_PRUEBA === 'true'
})

const mostrarUsuariosPrueba = computed(() => {
  if (import.meta.env.VITE_MOSTRAR_USUARIOS_PRUEBA === 'false') return false
  return esAmbienteDemo.value && usuariosDemostracion.value.length > 0
})

const credentials = reactive({
  carnetIdentidad: '',
  password: ''
})

const errorMessage = ref('')

const ROLES_OFICIALES = [
  {
    rol: 1,
    nombre: '1 Administrador UBM',
    icono: ShieldCheck
  },
  {
    rol: 3,
    nombre: '3 Dirección Municipal de Educación (DME)',
    icono: Building2
  },
  {
    rol: 4,
    nombre: '4 Director de Unidad Educativa',
    icono: School
  },
  {
    rol: 5,
    nombre: '5 Secretaría',
    icono: ClipboardList
  },
  {
    rol: 6,
    nombre: '6 Conserje',
    icono: Wrench
  }
]

const usuariosFiltrados = computed(() => {
  if (!busquedaUsuario.value) return usuariosDemostracion.value
  const q = busquedaUsuario.value.toLowerCase()
  return usuariosDemostracion.value.filter(u => {
    const nombreCompleto = `${u.nombres || ''} ${u.apellidos || ''}`.toLowerCase()
    const ci = (u.carnetIdentidad || '').toLowerCase()
    const colegio = (u.nombreColegio || '').toLowerCase()
    return nombreCompleto.includes(q) || ci.includes(q) || colegio.includes(q)
  })
})

const gruposUsuarios = computed(() => {
  const filtrados = usuariosFiltrados.value
  const grupos = []
  for (const r of ROLES_OFICIALES) {
    const enRol = filtrados.filter(u => u.rol === r.rol)
    if (enRol.length > 0) {
      grupos.push({
        ...r,
        usuarios: enRol
      })
    }
  }
  return grupos
})

async function cargarUsuariosDemostracion() {
  if (!esAmbienteDemo.value) return
  try {
    const res = await seguridadService.obtenerUsuariosDemostracion()
    if (Array.isArray(res) && res.length > 0) {
      usuariosDemostracion.value = res
    } else {
      usuariosDemostracion.value = []
    }
  } catch (err) {
    // Si el endpoint responde 404 o falla, el panel se oculta sin mostrar error
    usuariosDemostracion.value = []
  }
}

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

async function iniciarSesionDirecta(ci, pass) {
  rellenar(ci, pass)
  await handleSubmit()
}

onMounted(() => {
  cargarUsuariosDemostracion()
})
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
