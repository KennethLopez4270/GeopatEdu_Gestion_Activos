<template>
  <div class="gp-page">
    <!-- Cabecera de Página -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2">
          <h2 class="gp-title">Gestión de Usuarios y Personal Escolar</h2>
          <span v-if="authStore.isAdmin" class="gp-badge gp-badge-danger">
            Admin UBM &bull; Control Global
          </span>
          <span v-else-if="authStore.isDme" class="gp-badge gp-badge-warning">
            DME &bull; Nivel Central Municipal
          </span>
        </div>
        <p class="gp-subtitle">
          Administración de accesos institucionales de nivel central y directores titulares de Unidades Educativas.
        </p>
      </div>

      <div class="flex items-center gap-2.5">
        <button
          type="button"
          @click="cargarDatos"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary"
          title="Recargar listado"
        >
          <RefreshCw :size="15" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <button
          v-if="puedeCrearDirecto"
          type="button"
          @click="abrirModalNuevoUsuario()"
          class="gp-btn gp-btn-primary"
        >
          <UserPlus :size="15" />
          <span>{{ textoBotonCrear }}</span>
        </button>
      </div>
    </div>

    <!-- BARRA DE BÚSQUEDA Y FILTROS RÁPIDOS -->
    <div class="gp-card p-4 space-y-3">
      <div class="grid grid-cols-1 sm:grid-cols-12 gap-3 items-end">
        <!-- Búsqueda por texto -->
        <div :class="authStore.isAdmin ? 'sm:col-span-6' : 'sm:col-span-8'">
          <label class="gp-label">Buscar Funcionario</label>
          <div class="relative">
            <input
              v-model.trim="busqueda"
              type="text"
              placeholder="Buscar por carnet de identidad, nombres o apellidos..."
              class="gp-input pl-9"
            />
            <Search :size="15" class="text-slate-400 absolute left-3 top-3" />
          </div>
        </div>

        <!-- Filtro por Rol (visible para Admin UBM: Solo Roles 1 y 4 bajo su jurisdicción) -->
        <div v-if="authStore.isAdmin" class="sm:col-span-3">
          <label class="gp-label">Filtrar por Perfil</label>
          <select v-model.number="filtroRol" class="gp-select">
            <option :value="0">Todos los Perfiles (1 y 4)</option>
            <option :value="1">Rol 1 &bull; Administrador UBM</option>
            <option :value="4">Rol 4 &bull; Director de Unidad Educativa</option>
          </select>
        </div>

        <!-- Filtro por Estado (Activo / Baja) -->
        <div :class="authStore.isAdmin ? 'sm:col-span-3' : 'sm:col-span-4'">
          <label class="gp-label">Estado de Cuenta</label>
          <select v-model="filtroEstado" class="gp-select">
            <option value="todos">Todos los Estados</option>
            <option value="activos">Solo Funcionarios Activos</option>
            <option value="bajas">Solo Bajas / Inactivos</option>
          </select>
        </div>
      </div>
    </div>

    <!-- TABLA DE USUARIOS / PERSONAL -->
    <div class="gp-card p-0 overflow-hidden">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between">
        <div>
          <h3 class="font-bold text-slate-800 text-sm">Directorio de Funcionarios</h3>
          <p class="text-xs text-slate-500">{{ usuariosFiltrados.length }} funcionarios registrados en este alcance</p>
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table">
          <thead>
            <tr>
              <th>Carnet de Identidad</th>
              <th>Nombres y Apellidos</th>
              <th>Rol / Perfil Oficial</th>
              <th>Unidad Educativa Asignada</th>
              <th>Estado</th>
              <th class="text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="6" class="text-center py-8 text-slate-400">
                <Loader2 :size="24" class="animate-spin mx-auto text-sky-500 mb-2" />
                <span>Cargando directorio de funcionarios...</span>
              </td>
            </tr>

            <tr v-else-if="usuariosFiltrados.length === 0">
              <td colspan="6" class="text-center py-8 text-slate-400">
                <Users :size="28" class="mx-auto text-slate-300 mb-2" />
                <p class="font-semibold text-slate-600">No se encontraron funcionarios</p>
                <p class="text-xs text-slate-400 mt-0.5">Pruebe ajustando los filtros de búsqueda</p>
              </td>
            </tr>

            <tr v-for="u in usuariosPaginados" :key="u.idUsuario">
              <td class="font-mono font-bold text-slate-800">
                {{ u.carnetIdentidad }}
              </td>
              <td class="font-semibold text-slate-800">
                {{ u.nombres }} {{ u.apellidos }}
              </td>
              <td>
                <div class="flex flex-col gap-1 items-start">
                  <span class="gp-badge" :class="claseBadgeRol(u.rol)">
                    {{ formatearRol(u.rol) }}
                  </span>
                  <template v-if="u.rol === 4">
                    <span v-if="u.esTitularActual" class="gp-badge gp-badge-success text-[10px] py-0.5 px-2">
                      Titular
                    </span>
                    <span v-else-if="u.esSalienteEnRelevo" class="gp-badge gp-badge-warning text-[10px] py-0.5 px-2">
                      Saliente en Relevo
                    </span>
                  </template>
                </div>
              </td>
              <td>
                <div class="text-xs text-slate-700 font-medium">
                  {{ u.nombreColegio || 'Nivel Central GAMLP' }}
                </div>
              </td>
              <td>
                <span v-if="!u.marcaBaja" class="gp-badge gp-badge-success flex items-center gap-1 w-fit">
                  <CheckCircle2 :size="12" /> Activo
                </span>
                <span v-else class="gp-badge gp-badge-neutral flex items-center gap-1 w-fit">
                  <XCircle :size="12" /> Inactivo / Baja
                </span>
              </td>
              <td class="text-right">
                <button
                  v-if="puedeGestionarEstado(u)"
                  type="button"
                  @click="toggleEstadoUsuario(u)"
                  class="gp-btn text-xs py-1 px-2.5"
                  :class="u.marcaBaja ? 'gp-btn-primary' : 'gp-btn-danger'"
                >
                  {{ u.marcaBaja ? 'Reactivar' : 'Baja Lógica' }}
                </button>
                <span v-else class="text-xs text-slate-400 font-mono">Solo lectura</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaUsuarios"
        :total-pages="totalPaginasUsuarios"
        :total-items="totalUsuariosPaginados"
        :page-size="tamanoPaginaUsuarios"
        item-label="funcionarios"
        @update:current-page="irAPaginaUsuarios"
        @update:page-size="cambiarTamanoUsuarios"
      />
    </div>

    <!-- MODAL DE REGISTRO DE FUNCIONARIO INSTITUCIONAL -->
    <div v-if="mostrarModal" class="gp-modal-backdrop" @click.self="cerrarModal">
      <div class="gp-modal max-w-lg">
        <div class="gp-modal-header">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-sky-50 text-sky-600 flex items-center justify-center">
              <UserPlus :size="18" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-800">Dar de Alta a Nuevo Funcionario</h3>
              <p class="text-xs text-slate-500">Validación de cupo y asignación estricta de rol</p>
            </div>
          </div>
          <button type="button" @click="cerrarModal" class="text-slate-400 hover:text-slate-600 text-lg font-bold">
            &times;
          </button>
        </div>

        <form @submit.prevent="guardarNuevoUsuario" class="space-y-4">
          <div class="gp-modal-body space-y-3.5">
            <!-- Alerta de Error en Modal -->
            <div v-if="errorModal" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2">
              <AlertCircle :size="15" class="shrink-0 mt-0.5" />
              <span>{{ errorModal }}</span>
            </div>

            <!-- Carnet de Identidad -->
            <div>
              <label class="gp-label">Carnet de Identidad (CI) *</label>
              <input
                v-model.trim="formUsuario.carnetIdentidad"
                type="text"
                required
                placeholder="Ej. 7000007"
                class="gp-input font-mono"
              />
            </div>

            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="gp-label">Nombres *</label>
                <input
                  v-model.trim="formUsuario.nombres"
                  type="text"
                  required
                  placeholder="Ej. Sonia"
                  class="gp-input"
                />
              </div>
              <div>
                <label class="gp-label">Apellidos *</label>
                <input
                  v-model.trim="formUsuario.apellidos"
                  type="text"
                  required
                  placeholder="Ej. Quispe Condori"
                  class="gp-input"
                />
              </div>
            </div>

            <!-- Contraseña -->
            <div>
              <label class="gp-label">Contraseña Institucional *</label>
              <div class="relative">
                <input
                  v-model="formUsuario.password"
                  :type="mostrarPasswordModal ? 'text' : 'password'"
                  required
                  placeholder="Mínimo 6 caracteres (ej. 123456)"
                  class="gp-input pr-10"
                />
                <button
                  type="button"
                  @click="mostrarPasswordModal = !mostrarPasswordModal"
                  class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
                >
                  <EyeOff v-if="mostrarPasswordModal" :size="16" />
                  <Eye v-else :size="16" />
                </button>
              </div>
            </div>

            <!-- Rol Asignado -->
            <div>
              <label class="gp-label">Rol Institucional *</label>
              <select
                v-model.number="formUsuario.rol"
                :disabled="rolFijoModal"
                required
                class="gp-select font-semibold"
              >
                <!-- Opciones según el usuario autenticado -->
                <template v-if="authStore.isAdmin">
                  <option :value="1">Rol 1 &bull; Administrador UBM (Nivel Central)</option>
                  <option :value="4">Rol 4 &bull; Director de Unidad Educativa (Custodio Titular)</option>
                </template>
                <template v-else-if="authStore.isDme">
                  <option :value="3">Rol 3 &bull; Dirección Municipal de Educación (DME)</option>
                </template>
              </select>
            </div>

            <!-- Selector de Unidad Educativa (si es Rol 4) con SearchableSelect -->
            <div v-if="requiereUe" class="p-3.5 rounded-xl bg-purple-50/70 border border-purple-200/80 space-y-2">
              <label class="gp-label text-purple-900 font-bold mb-0">Unidad Educativa Asignada *</label>
              <SearchableSelect
                v-model="formUsuario.idUe"
                :options="opcionesUnidadesSelect"
                placeholder="Seleccione o busque una Unidad Educativa..."
                search-placeholder="Buscar por nombre de colegio o código SIE..."
                empty-message="No se encontró ninguna unidad educativa"
              />
              <p class="text-[11px] text-purple-700/80">
                Seleccione el colegio oficial para este funcionario.
              </p>
            </div>

            <!-- Advertencia si la U.E. ya cuenta con un director titular actual -->
            <div
              v-if="formUsuario.rol === 4 && directorTitularExistente"
              data-testid="aviso-cambio-director"
              class="p-3.5 rounded-xl bg-amber-50 border border-amber-300 text-amber-900 text-xs leading-relaxed flex items-start gap-2.5"
            >
              <AlertCircle :size="18" class="text-amber-600 shrink-0 mt-0.5" />
              <div>
                <p class="font-bold text-amber-950">Advertencia de Relevo / Cambio de Titularidad</p>
                <p class="mt-0.5">
                  Esta Unidad Educativa actualmente tiene como director titular a:
                  <strong class="font-semibold text-amber-950">{{ directorTitularExistente }}</strong>.
                  Al registrar este usuario se cambiará de director de
                  <strong class="font-semibold text-amber-950">{{ directorTitularExistente }}</strong>
                  a
                  <strong class="font-semibold text-amber-950">{{ nombreNuevoDirector || 'este nuevo usuario' }}</strong>.
                </p>
              </div>
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="cerrarModal"
              class="gp-btn gp-btn-secondary"
            >
              Cancelar
            </button>
            <button
              type="submit"
              :disabled="guardando"
              class="gp-btn gp-btn-primary"
            >
              <Loader2 v-if="guardando" :size="15" class="animate-spin" />
              <span>{{ guardando ? 'Guardando...' : 'Registrar Funcionario' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL DE CONFIRMACIÓN DE BAJA LÓGICA DE DIRECTOR CUSTODIO -->
    <div v-if="directorABajar" class="gp-modal-backdrop" @click.self="directorABajar = null">
      <div class="gp-modal max-w-md">
        <div class="gp-modal-header bg-rose-50/40">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-rose-100 text-rose-700 flex items-center justify-center shrink-0">
              <AlertCircle :size="18" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-800">Confirmar Baja de Director Custodio</h3>
              <p class="text-xs text-slate-500">Liberación formal de custodia directiva</p>
            </div>
          </div>
          <button type="button" @click="directorABajar = null" class="text-slate-400 hover:text-slate-600 text-lg font-bold">
            &times;
          </button>
        </div>

        <div class="gp-modal-body space-y-3.5">
          <div class="p-3.5 rounded-xl bg-amber-50/80 border border-amber-200 text-amber-900 text-xs leading-relaxed font-medium">
            Al dar de baja lógica a este Director Custodio, se desactivará su acceso al sistema y la Unidad Educativa quedará habilitada para el Director Entrante titular, conservando el historial inmutable de sus actas anteriores.
          </div>

          <div class="p-3 rounded-lg bg-slate-50 border border-slate-200 text-xs space-y-1.5">
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Funcionario:</span>
              <strong class="text-slate-800">{{ directorABajar.nombres }} {{ directorABajar.apellidos }}</strong>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Carnet de Identidad:</span>
              <span class="font-mono font-semibold text-slate-700">CI: {{ directorABajar.carnetIdentidad }}</span>
            </div>
            <div class="flex justify-between items-center">
              <span class="text-slate-500">Establecimiento:</span>
              <span class="text-slate-700 font-medium">{{ directorABajar.nombreColegio || 'Sin asignar' }}</span>
            </div>
          </div>
        </div>

        <div class="gp-modal-footer">
          <button
            type="button"
            @click="directorABajar = null"
            class="gp-btn gp-btn-secondary text-xs"
            :disabled="procesandoBaja"
          >
            Cancelar
          </button>
          <button
            type="button"
            @click="ejecutarBajaDirector"
            :disabled="procesandoBaja"
            class="gp-btn gp-btn-danger text-xs"
          >
            <Loader2 v-if="procesandoBaja" :size="14" class="animate-spin" />
            <span>Confirmar Baja Lógica</span>
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useAuthStore } from '@/store/authStore'
import { seguridadService } from '@/services/seguridadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { notifyError, confirmar } from '@/utils/notify'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import {
  Users,
  UserPlus,
  ShieldCheck,
  School,
  ClipboardList,
  Wrench,
  CheckCircle2,
  XCircle,
  AlertCircle,
  Eye,
  EyeOff,
  RefreshCw,
  Loader2,
  Search
} from 'lucide-vue-next'

const authStore = useAuthStore()

// Estado
const cargando = ref(false)
const guardando = ref(false)
const usuarios = ref([])
const listaUnidades = ref([])
const busqueda = ref('')
const filtroRol = ref(0)
const filtroEstado = ref('todos')

// Modal
const mostrarModal = ref(false)
const mostrarPasswordModal = ref(false)
const errorModal = ref(null)
const rolFijoModal = ref(false)
const directorABajar = ref(null)
const procesandoBaja = ref(false)

const formUsuario = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  password: '',
  rol: 1,
  idUe: null
})

const puedeCrearDirecto = computed(() => {
  return authStore.isAdmin || authStore.isDme
})

const textoBotonCrear = computed(() => {
  if (authStore.isAdmin) return 'Registrar Director o UBM'
  if (authStore.isDme) return 'Registrar Funcionario DME'
  return 'Nuevo Usuario'
})

const requiereUe = computed(() => {
  return [4, 5, 6].includes(formUsuario.rol)
})

const unidadSeleccionada = computed(() => {
  if (!formUsuario.idUe) return null
  return listaUnidades.value.find(u => u.idUe === formUsuario.idUe) || null
})

const directorTitularExistente = computed(() => {
  if (formUsuario.rol !== 4 || !unidadSeleccionada.value) return null
  return unidadSeleccionada.value.nombreDirectorTitularActual || null
})

const nombreNuevoDirector = computed(() => {
  const nom = `${formUsuario.nombres || ''} ${formUsuario.apellidos || ''}`.trim()
  return nom || ''
})

// Opciones formateadas para el componente SearchableSelect
const opcionesUnidadesSelect = computed(() => {
  return listaUnidades.value.map(ue => {
    let turnoNombre = ''
    switch (ue.turno) {
      case 1:
        turnoNombre = 'Mañana'
        break
      case 2:
        turnoNombre = 'Tarde'
        break
      case 3:
        turnoNombre = 'Noche'
        break
      case 4:
        turnoNombre = 'Continuo'
        break
      default:
        turnoNombre = 'General'
    }

    const sub = [
      `SIE: ${ue.codigoSieAcademico || 'N/A'}`,
      `Turno ${turnoNombre}`,
      `${ue.cantidadEstudiantes || 0} estudiantes`
    ]
    if (ue.nombreDirectorTitularActual) {
      sub.push(`Titular: ${ue.nombreDirectorTitularActual}`)
    }

    return {
      value: ue.idUe,
      label: ue.nombreColegio,
      sublabel: sub.join(' • '),
      badge: `Turno ${turnoNombre}`,
      directorTitular: ue.nombreDirectorTitularActual || null,
      idDirectorTitular: ue.usuarioDirectorTitularActual || null
    }
  })
})

// Filtrado de usuarios según permisos jerárquicos
const usuariosFiltrados = computed(() => {
  let res = [...usuarios.value]

  // Regla de Visibilidad y Jurisdicción Estricta:
  // Si es Director (Rol 4), solo ve el personal (Secretaría 5 y Conserje 6) de su colegio
  if (authStore.isDirector) {
    const miUe = authStore.usuario?.idUe
    res = res.filter(u => u.idUe === miUe && (u.rol === 5 || u.rol === 6))
  }
  // Si es DME (Rol 3), solo ve personal de su propia dirección (Rol 3)
  else if (authStore.isDme) {
    res = res.filter(u => u.rol === 3)
  }
  // Si es Admin UBM (Rol 1), ve exclusivamente UBM (Rol 1) y Directores Custodios (Rol 4)
  else if (authStore.isAdmin) {
    res = res.filter(u => u.rol === 1 || u.rol === 4)
    if (filtroRol.value > 0) {
      res = res.filter(u => u.rol === filtroRol.value)
    }
  }

  // Filtro por Estado (Activo / Baja)
  if (filtroEstado.value === 'activos') {
    res = res.filter(u => !u.marcaBaja)
  } else if (filtroEstado.value === 'bajas') {
    res = res.filter(u => u.marcaBaja)
  }

  // Filtro por búsqueda
  if (busqueda.value) {
    const q = busqueda.value.toLowerCase()
    res = res.filter(u =>
      (u.carnetIdentidad && u.carnetIdentidad.toLowerCase().includes(q)) ||
      (u.nombres && u.nombres.toLowerCase().includes(q)) ||
      (u.apellidos && u.apellidos.toLowerCase().includes(q)) ||
      (u.nombreColegio && u.nombreColegio.toLowerCase().includes(q))
    )
  }

  return res
})

const {
  currentPage: paginaUsuarios,
  pageSize: tamanoPaginaUsuarios,
  totalItems: totalUsuariosPaginados,
  totalPages: totalPaginasUsuarios,
  paginatedItems: usuariosPaginados,
  goToPage: irAPaginaUsuarios,
  setPageSize: cambiarTamanoUsuarios
} = usePagination(usuariosFiltrados, { initialPageSize: 20 })

function puedeGestionarEstado(u) {
  if (authStore.isAdmin) {
    return u.rol === 1 || u.rol === 4
  }
  if (authStore.isDme) {
    return u.rol === 3
  }
  if (authStore.isDirector) {
    // Solo puede alternar estado de Secretaría (5) o Conserje (6) de su establecimiento
    return (u.rol === 5 || u.rol === 6) && u.idUe === authStore.usuario?.idUe
  }
  return false
}

function formatearRol(rol) {
  switch (rol) {
    case 1: return 'Admin UBM'
    case 3: return 'Dir. Educación (DME)'
    case 4: return 'Director U.E.'
    case 5: return 'Secretaría U.E.'
    case 6: return 'Conserje U.E.'
    default: return 'Rol #' + rol
  }
}

function claseBadgeRol(rol) {
  switch (rol) {
    case 1: return 'gp-badge-danger'
    case 3: return 'gp-badge-warning'
    case 4: return 'gp-badge-success'
    case 5: return 'gp-badge-neutral'
    case 6: return 'gp-badge-info'
    default: return 'gp-badge-neutral'
  }
}

async function cargarDatos() {
  cargando.value = true
  try {
    const params = {
      idUsuarioSolicitante: authStore.usuario?.idUsuario,
      rolSolicitante: authStore.usuario?.rol,
      idUeSolicitante: authStore.usuario?.idUe
    }
    const [dataUsers, dataUes] = await Promise.all([
      seguridadService.listarUsuarios(params),
      infraestructuraService.listarTodasLasUnidadesEducativas()
    ])
    usuarios.value = dataUsers || []
    listaUnidades.value = dataUes || []
  } catch (err) {
    console.error('Error al cargar datos de usuarios:', err)
  } finally {
    cargando.value = false
  }
}

function abrirModalNuevoUsuario(rolPredeterminado = null) {
  errorModal.value = null
  mostrarPasswordModal.value = false
  formUsuario.carnetIdentidad = ''
  formUsuario.nombres = ''
  formUsuario.apellidos = ''
  formUsuario.password = '123456'

  if (authStore.isDme) {
    formUsuario.rol = 3
    formUsuario.idUe = null
    rolFijoModal.value = true
  } else {
    formUsuario.rol = rolPredeterminado || 4
    formUsuario.idUe = listaUnidades.value[0]?.idUe || 1
    rolFijoModal.value = false
  }

  mostrarModal.value = true
}

function cerrarModal() {
  mostrarModal.value = false
  errorModal.value = null
}

async function guardarNuevoUsuario() {
  errorModal.value = null

  let confirmarCambioDirector = false
  if (formUsuario.rol === 4 && directorTitularExistente.value) {
    const nombreAnterior = directorTitularExistente.value
    const nombreNuevo = `${formUsuario.nombres} ${formUsuario.apellidos}`.trim() || 'este nuevo director'
    const nombreColegio = unidadSeleccionada.value?.nombreColegio || 'la Unidad Educativa'

    const acepto = await confirmar({
      titulo: '¿Confirmar cambio de Director Titular?',
      mensaje: `La U.E. ${nombreColegio} cambiará de director de: ${nombreAnterior} a ${nombreNuevo}. ¿Desea continuar?`,
      textoConfirmar: 'Sí, cambiar director',
      textoCancelar: 'Cancelar',
      peligro: true
    })

    if (!acepto) {
      return
    }
    confirmarCambioDirector = true
  }

  guardando.value = true

  try {
    const payload = {
      carnetIdentidad: formUsuario.carnetIdentidad,
      nombres: formUsuario.nombres,
      apellidos: formUsuario.apellidos,
      password: formUsuario.password,
      rol: formUsuario.rol,
      idUe: requiereUe.value ? formUsuario.idUe : null,
      usuarioCreacion: authStore.usuario?.idUsuario || 1,
      confirmarCambioDirector
    }

    await seguridadService.registrarUsuario(payload)
    cerrarModal()
    await cargarDatos()
  } catch (err) {
    if (err.response && err.response.data && err.response.data.mensaje) {
      errorModal.value = err.response.data.mensaje
    } else if (err.message) {
      errorModal.value = err.message
    } else {
      errorModal.value = 'Ocurrió un error al registrar el funcionario.'
    }
  } finally {
    guardando.value = false
  }
}

async function toggleEstadoUsuario(u) {
  // Si es Director activo y el usuario actual es Admin UBM, abrir modal formal con advertencia
  if (!u.marcaBaja && u.rol === 4 && authStore.isAdmin) {
    directorABajar.value = u
    return
  }

  const accion = u.marcaBaja ? 'reactivar' : 'dar de baja lógica'
  const ok = await confirmar({
    titulo: u.marcaBaja ? 'Confirmar Reactivación' : 'Confirmar Baja Lógica',
    mensaje: `¿Está seguro de ${accion} al funcionario ${u.nombres} ${u.apellidos} (CI: ${u.carnetIdentidad})?`,
    textoConfirmar: u.marcaBaja ? 'Reactivar' : 'Dar de Baja',
    peligro: !u.marcaBaja
  })
  if (!ok) {
    return
  }

  try {
    const nuevoEstado = !u.marcaBaja
    await seguridadService.cambiarEstadoUsuario(
      u.idUsuario,
      nuevoEstado,
      authStore.usuario?.idUsuario || 1
    )
    u.marcaBaja = nuevoEstado
    await cargarDatos()
  } catch (err) {
    const errorMsg = err.response?.data?.mensaje || err.message || 'Error al actualizar el estado del funcionario'
    await notifyError(errorMsg)
  }
}

async function ejecutarBajaDirector() {
  if (!directorABajar.value) return
  procesandoBaja.value = true
  try {
    await seguridadService.cambiarEstadoUsuario(
      directorABajar.value.idUsuario,
      true,
      authStore.usuario?.idUsuario || 1
    )
    directorABajar.value = null
    await cargarDatos()
  } catch (err) {
    await notifyError('Error al aplicar la baja lógica del Director: ' + (err.response?.data?.mensaje || err.message))
  } finally {
    procesandoBaja.value = false
  }
}

onMounted(() => {
  cargarDatos()
})
</script>

