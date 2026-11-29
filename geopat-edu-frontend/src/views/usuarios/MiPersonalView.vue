<template>
  <div class="gp-page pt-4 pb-12 space-y-6">
    <!-- Encabezado Institucional -->
    <div class="gp-header">
      <div>
        <div class="flex items-center gap-2 mb-1.5 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <Users class="w-3.5 h-3.5" />
            Dirección de Unidad Educativa
          </span>
          <span v-if="resumen.turno" class="gp-badge gp-badge-neutral">
            Turno {{ formatearTurno(resumen.turno) }}
          </span>
          <span v-if="resumen.codigoSieAcademico" class="gp-badge gp-badge-neutral font-mono">
            SIE {{ resumen.codigoSieAcademico }}
          </span>
        </div>
        <h2 class="gp-header-title">Mi Personal de Apoyo</h2>
        <p class="gp-header-desc">
          <span v-if="resumen.nombreColegio" class="font-semibold text-slate-700">{{ resumen.nombreColegio }} — </span>
          Gestione a sus Secretarías y Conserjes: registre nuevos funcionarios o vincule personal disponible para su Unidad Educativa.
        </p>
      </div>

      <div class="flex items-center gap-2 shrink-0 flex-wrap">
        <button
          type="button"
          @click="cargarMiPersonal"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary text-xs"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <button
          type="button"
          data-testid="btn-abrir-modal-registrar"
          @click="abrirModalRegistrar()"
          class="gp-btn gp-btn-primary text-xs"
        >
          <UserPlus class="w-4 h-4" />
          <span>+ Registrar Nuevo Personal</span>
        </button>
      </div>
    </div>

    <!-- Error global del servidor -->
    <div v-if="errorServidor" data-testid="mi-personal-error" class="gp-alert gp-alert-danger">
      <AlertCircle class="w-4 h-4 shrink-0" />
      <span>{{ errorServidor }}</span>
    </div>

    <!-- Tarjetas KPI de resumen -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
      <div class="gp-card flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Personal Vinculado</span>
          <div class="text-2xl font-bold text-slate-900 mt-1" data-testid="kpi-total-asignados">
            {{ resumen.personalAsignado.length }}
          </div>
          <span class="text-xs text-slate-500">En mi Unidad Educativa</span>
        </div>
        <div class="w-10 h-10 rounded-xl bg-sky-50 text-sky-700 flex items-center justify-center border border-sky-100">
          <Users class="w-5 h-5" />
        </div>
      </div>

      <div class="gp-card flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Secretarías (Rol 5)</span>
          <div class="text-2xl font-bold text-indigo-700 mt-1" data-testid="kpi-secretarias">
            {{ totalSecretariasAsignadas }}
          </div>
          <span class="text-xs text-slate-500">Apoyo administrativo</span>
        </div>
        <div class="w-10 h-10 rounded-xl bg-indigo-50 text-indigo-700 flex items-center justify-center border border-indigo-100">
          <UserCheck class="w-5 h-5" />
        </div>
      </div>

      <div class="gp-card flex items-center justify-between">
        <div>
          <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Conserjes (Rol 6)</span>
          <div class="text-2xl font-bold text-emerald-700 mt-1" data-testid="kpi-conserjes">
            {{ totalConserjesAsignados }}
          </div>
          <span class="text-xs text-slate-500">Resguardo y mantenimiento</span>
        </div>
        <div class="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center border border-emerald-100">
          <ShieldCheck class="w-5 h-5" />
        </div>
      </div>
    </div>

    <!-- SECCIÓN 1: PERSONAL ACTUAL DE MI UNIDAD EDUCATIVA -->
    <div class="gp-table-container">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
        <div>
          <h3 class="text-sm font-bold text-slate-900">Personal Actual de mi Unidad Educativa</h3>
          <p class="text-xs text-slate-500">
            Secretarías y Conserjes actualmente vinculados a {{ resumen.nombreColegio || 'su colegio' }}.
          </p>
        </div>
        <span class="gp-badge gp-badge-info">{{ resumen.personalAsignado.length }} activos</span>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table text-xs" data-testid="tabla-personal-asignado">
          <thead>
            <tr>
              <th>Funcionario</th>
              <th>Carnet de Identidad</th>
              <th>Cargo</th>
              <th class="text-right">Acción</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!cargando && resumen.personalAsignado.length === 0">
              <td colspan="4" class="py-8 text-center text-slate-400">
                Aún no tiene personal de apoyo vinculado a su Unidad Educativa.
              </td>
            </tr>
            <tr v-for="p in resumen.personalAsignado" :key="p.idUsuario">
              <td class="font-semibold text-slate-900">
                {{ p.nombreCompleto || `${p.nombres} ${p.apellidos}` }}
              </td>
              <td class="font-mono text-slate-600">{{ p.carnetIdentidad }}</td>
              <td>
                <span
                  class="inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-semibold"
                  :class="p.rol === 5
                    ? 'bg-indigo-50 text-indigo-700 border border-indigo-200'
                    : 'bg-emerald-50 text-emerald-700 border border-emerald-200'"
                >
                  {{ p.rol === 5 ? 'Secretaría' : 'Conserje' }}
                </span>
              </td>
              <td class="text-right">
                <div class="flex items-center justify-end gap-1.5 flex-wrap">
                  <button
                    v-if="!esModoSaliente"
                    type="button"
                    :data-testid="`btn-editar-personal-${p.idUsuario}`"
                    @click="abrirModalEditar(p)"
                    :disabled="procesandoId === p.idUsuario"
                    class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs"
                  >
                    <Pencil class="w-3.5 h-3.5" />
                    <span>Editar</span>
                  </button>
                  <button
                    type="button"
                    :data-testid="`btn-desvincular-${p.idUsuario}`"
                    @click="desvincular(p)"
                    :disabled="procesandoId === p.idUsuario || esModoSaliente"
                    class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-rose-700 hover:bg-rose-50 hover:border-rose-200"
                  >
                    <UserMinus class="w-3.5 h-3.5" />
                    <span>Desvincular</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- SECCIÓN 2: PERSONAL DISPONIBLE PARA VINCULAR (SIN U.E. ASIGNADA) -->
    <div class="gp-table-container">
      <div class="p-4 border-b border-slate-100 space-y-3">
        <div class="flex flex-col md:flex-row md:items-center justify-between gap-3">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Personal Disponible para Vincular (Sin U.E. Asignada)</h3>
            <p class="text-xs text-slate-500">
              Funcionarios registrados por la UBM que actualmente no pertenecen a ninguna Unidad Educativa.
            </p>
          </div>

          <div class="flex items-center gap-1.5 flex-wrap">
            <button
              type="button"
              data-testid="filtro-cargo-todos"
              @click="filtroCargo = 'TODOS'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors"
              :class="filtroCargo === 'TODOS' ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
            >
              Todos ({{ resumen.personalDisponible.length }})
            </button>
            <button
              type="button"
              data-testid="filtro-cargo-secretarias"
              @click="filtroCargo = '5'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors"
              :class="filtroCargo === '5' ? 'bg-indigo-700 text-white' : 'bg-indigo-50 text-indigo-700 hover:bg-indigo-100'"
            >
              Secretarías
            </button>
            <button
              type="button"
              data-testid="filtro-cargo-conserjes"
              @click="filtroCargo = '6'"
              class="px-3 py-1.5 rounded-lg text-xs font-semibold transition-colors"
              :class="filtroCargo === '6' ? 'bg-emerald-700 text-white' : 'bg-emerald-50 text-emerald-700 hover:bg-emerald-100'"
            >
              Conserjes
            </button>
          </div>
        </div>

        <div class="relative max-w-md">
          <Search class="w-4 h-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            v-model.trim="busquedaDisponible"
            data-testid="input-buscar-disponible"
            type="text"
            placeholder="Buscar por nombre, apellido o CI..."
            class="gp-input pl-9 text-xs"
          />
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table text-xs" data-testid="tabla-personal-disponible">
          <thead>
            <tr>
              <th>Funcionario</th>
              <th>Carnet de Identidad</th>
              <th>Cargo</th>
              <th class="text-right">Acción</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="!cargando && disponiblesFiltrados.length === 0">
              <td colspan="4" class="py-8 text-center text-slate-400">
                No existen funcionarios disponibles que coincidan con el filtro.
              </td>
            </tr>
            <tr v-for="d in disponiblesPaginados" :key="d.idUsuario">
              <td class="font-semibold text-slate-900">
                {{ d.nombreCompleto || `${d.nombres} ${d.apellidos}` }}
              </td>
              <td class="font-mono text-slate-600">{{ d.carnetIdentidad }}</td>
              <td>
                <span
                  class="inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-semibold"
                  :class="d.rol === 5
                    ? 'bg-indigo-50 text-indigo-700 border border-indigo-200'
                    : 'bg-emerald-50 text-emerald-700 border border-emerald-200'"
                >
                  {{ d.rol === 5 ? 'Secretaría' : 'Conserje' }}
                </span>
              </td>
              <td class="text-right">
                <button
                  type="button"
                  :data-testid="`btn-vincular-${d.idUsuario}`"
                  @click="vincular(d)"
                  :disabled="procesandoId === d.idUsuario"
                  class="gp-btn gp-btn-primary py-1 px-2.5 text-xs"
                >
                  <UserPlus class="w-3.5 h-3.5" />
                  <span>Vincular a mi Colegio</span>
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <BasePagination
        :current-page="paginaDisponibles"
        :total-pages="totalPaginasDisponibles"
        :total-items="totalDisponiblesPaginados"
        :page-size="tamanoPaginaDisponibles"
        item-label="funcionarios disponibles"
        @update:current-page="irAPaginaDisponibles"
        @update:page-size="cambiarTamanoDisponibles"
      />
    </div>

    <!-- MODAL: REGISTRAR NUEVO PERSONAL ESCOLAR (ROL 5 SECRETARÍA / ROL 6 CONSERJE) -->
    <div
      v-if="mostrarModalRegistrar"
      data-testid="modal-registrar-personal"
      class="gp-modal-backdrop"
      @click.self="cerrarModalRegistrar"
    >
      <div class="gp-modal max-w-lg">
        <div class="gp-modal-header">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-sky-50 text-sky-700 flex items-center justify-center">
              <UserPlus class="w-4 h-4" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-900">Registrar Nuevo Personal Escolar</h3>
              <p class="text-xs text-slate-500">
                Se vinculará automáticamente a {{ resumen.nombreColegio || 'su Unidad Educativa titular' }}
              </p>
            </div>
          </div>
          <button
            type="button"
            @click="cerrarModalRegistrar"
            class="text-slate-400 hover:text-slate-600 text-lg font-bold leading-none"
            aria-label="Cerrar modal"
          >
            &times;
          </button>
        </div>

        <form @submit.prevent="guardarNuevoPersonal" class="space-y-4">
          <div class="gp-modal-body space-y-3.5">
            <div
              v-if="errorModalRegistrar"
              data-testid="modal-registrar-error"
              class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2"
            >
              <AlertCircle class="w-4 h-4 shrink-0 mt-0.5" />
              <span>{{ errorModalRegistrar }}</span>
            </div>

            <div>
              <label class="gp-label">Carnet de Identidad (CI) *</label>
              <input
                v-model.trim="formRegistro.carnetIdentidad"
                data-testid="input-reg-ci"
                type="text"
                required
                maxlength="50"
                placeholder="Ej. 7654321"
                class="gp-input font-mono text-xs"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label class="gp-label">Nombres *</label>
                <input
                  v-model.trim="formRegistro.nombres"
                  data-testid="input-reg-nombres"
                  type="text"
                  required
                  maxlength="100"
                  placeholder="Ej. Sonia"
                  class="gp-input text-xs"
                />
              </div>
              <div>
                <label class="gp-label">Apellidos *</label>
                <input
                  v-model.trim="formRegistro.apellidos"
                  data-testid="input-reg-apellidos"
                  type="text"
                  required
                  maxlength="100"
                  placeholder="Ej. Quispe Condori"
                  class="gp-input text-xs"
                />
              </div>
            </div>

            <div>
              <label class="gp-label">Cargo / Rol Escolar *</label>
              <select
                v-model.number="formRegistro.rol"
                data-testid="select-reg-rol"
                required
                class="gp-select text-xs font-semibold"
              >
                <option :value="5">Rol 5 — Secretaría de Unidad Educativa</option>
                <option :value="6">Rol 6 — Conserje de Unidad Educativa</option>
              </select>
              <p class="text-[11px] text-slate-500 mt-1">
                Regla institucional: máximo 1 Secretaría y 1 Conserje activos por Unidad Educativa.
              </p>
            </div>

            <div>
              <div class="flex items-center justify-between gap-2 mb-1">
                <label class="gp-label mb-0">Contraseña Inicial</label>
                <button
                  v-if="formRegistro.password !== DEFAULT_PASSWORD"
                  type="button"
                  @click="formRegistro.password = DEFAULT_PASSWORD"
                  class="text-[11px] font-semibold text-sky-700 hover:text-sky-900 underline"
                >
                  Usar {{ DEFAULT_PASSWORD }}
                </button>
              </div>
              <div class="relative">
                <input
                  v-model="formRegistro.password"
                  data-testid="input-reg-password"
                  :type="mostrarPasswordRegistro ? 'text' : 'password'"
                  maxlength="100"
                  :placeholder="`Por defecto: ${DEFAULT_PASSWORD}`"
                  class="gp-input pr-10 text-xs"
                />
                <button
                  type="button"
                  @click="mostrarPasswordRegistro = !mostrarPasswordRegistro"
                  class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
                >
                  <EyeOff v-if="mostrarPasswordRegistro" class="w-4 h-4" />
                  <Eye v-else class="w-4 h-4" />
                </button>
              </div>
              <p class="text-[11px] text-slate-500 mt-1">
                Por defecto: <strong class="font-mono text-slate-700">{{ DEFAULT_PASSWORD }}</strong> (si deja el campo vacío se asignará automáticamente).
              </p>
              <PasswordStrengthMeter v-if="formRegistro.password" :password="formRegistro.password" />
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="cerrarModalRegistrar"
              :disabled="guardandoRegistro"
              class="gp-btn gp-btn-secondary text-xs"
            >
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="btn-submit-registrar"
              :disabled="guardandoRegistro"
              class="gp-btn gp-btn-primary text-xs"
            >
              <UserPlus class="w-3.5 h-3.5" />
              <span>{{ guardandoRegistro ? 'Registrando...' : 'Registrar Personal' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- MODAL: EDITAR PERSONAL DE APOYO VINCULADO (SIN CAMBIO DE U.E.) -->
    <div
      v-if="mostrarModalEditar"
      data-testid="modal-editar-personal"
      class="gp-modal-backdrop"
      @click.self="cerrarModalEditar"
    >
      <div class="gp-modal max-w-lg">
        <div class="gp-modal-header">
          <div class="flex items-center gap-2.5">
            <div class="w-8 h-8 rounded-lg bg-sky-50 text-sky-700 flex items-center justify-center">
              <Pencil class="w-4 h-4" />
            </div>
            <div>
              <h3 class="text-sm font-extrabold text-slate-900">Editar Personal de Apoyo</h3>
              <p class="text-xs text-slate-500">
                {{ resumen.nombreColegio || 'Unidad Educativa titular' }} &bull; sin cambio de establecimiento
              </p>
            </div>
          </div>
          <button
            type="button"
            @click="cerrarModalEditar"
            class="text-slate-400 hover:text-slate-600 text-lg font-bold leading-none"
            aria-label="Cerrar modal de edición"
          >
            &times;
          </button>
        </div>

        <form @submit.prevent="guardarEdicionPersonal" class="space-y-4">
          <div class="gp-modal-body space-y-3.5">
            <div
              v-if="errorModalEditar"
              data-testid="modal-editar-error"
              class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-700 text-xs flex items-start gap-2"
            >
              <AlertCircle class="w-4 h-4 shrink-0 mt-0.5" />
              <span>{{ errorModalEditar }}</span>
            </div>

            <div>
              <label class="gp-label">Carnet de Identidad (CI) *</label>
              <input
                v-model.trim="formEdicion.carnetIdentidad"
                data-testid="input-edit-ci"
                type="text"
                required
                maxlength="50"
                class="gp-input font-mono text-xs"
              />
            </div>

            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <div>
                <label class="gp-label">Nombres *</label>
                <input
                  v-model.trim="formEdicion.nombres"
                  data-testid="input-edit-nombres"
                  type="text"
                  required
                  maxlength="100"
                  class="gp-input text-xs"
                />
              </div>
              <div>
                <label class="gp-label">Apellidos *</label>
                <input
                  v-model.trim="formEdicion.apellidos"
                  data-testid="input-edit-apellidos"
                  type="text"
                  required
                  maxlength="100"
                  class="gp-input text-xs"
                />
              </div>
            </div>

            <div>
              <label class="gp-label">Cargo / Rol Escolar *</label>
              <select
                v-model.number="formEdicion.rol"
                data-testid="select-edit-rol"
                required
                class="gp-select text-xs font-semibold"
              >
                <option :value="5">Rol 5 — Secretaría de Unidad Educativa</option>
                <option :value="6">Rol 6 — Conserje de Unidad Educativa</option>
              </select>
              <p class="text-[11px] text-slate-500 mt-1">
                Solo puede cambiar entre Secretaría (Rol 5) y Conserje (Rol 6) si el cupo destino está libre en su U.E.
              </p>
            </div>

            <div>
              <label class="gp-label">Nueva Contraseña (Opcional)</label>
              <div class="relative">
                <input
                  v-model="formEdicion.password"
                  data-testid="input-edit-password"
                  :type="mostrarPasswordEdicion ? 'text' : 'password'"
                  placeholder="Dejar en blanco para mantener la contraseña actual"
                  class="gp-input pr-10 text-xs"
                />
                <button
                  type="button"
                  @click="mostrarPasswordEdicion = !mostrarPasswordEdicion"
                  class="absolute inset-y-0 right-0 pr-3 flex items-center text-slate-400 hover:text-slate-600"
                >
                  <EyeOff v-if="mostrarPasswordEdicion" class="w-4 h-4" />
                  <Eye v-else class="w-4 h-4" />
                </button>
              </div>
              <p class="text-[11px] text-slate-500 mt-1">
                Deje este campo vacío para conservar la contraseña actual (si la cambia, debe cumplir la política de seguridad).
              </p>
              <PasswordStrengthMeter v-if="formEdicion.password" :password="formEdicion.password" />
            </div>
          </div>

          <div class="gp-modal-footer">
            <button
              type="button"
              @click="cerrarModalEditar"
              :disabled="guardandoEdicion"
              class="gp-btn gp-btn-secondary text-xs"
            >
              Cancelar
            </button>
            <button
              type="submit"
              data-testid="btn-submit-editar"
              :disabled="guardandoEdicion"
              class="gp-btn gp-btn-primary text-xs"
            >
              <Pencil class="w-3.5 h-3.5" />
              <span>{{ guardandoEdicion ? 'Guardando...' : 'Guardar Cambios' }}</span>
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useAuthStore } from '@/store/authStore'
import personalService from '@/services/personalService'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import { formatearTurno } from '@/utils/formatoEducativo'
import { confirmar, toast, notifyError } from '@/utils/notify'
import PasswordStrengthMeter from '@/components/PasswordStrengthMeter.vue'
import { DEFAULT_PASSWORD, evaluarContrasena, obtenerMensajeErrorContrasena } from '@/utils/passwordPolicy'
import {
  Users,
  UserCheck,
  UserPlus,
  UserMinus,
  Pencil,
  ShieldCheck,
  RefreshCw,
  Search,
  AlertCircle,
  Eye,
  EyeOff
} from 'lucide-vue-next'

const authStore = useAuthStore()
const esModoSaliente = computed(() => Boolean(authStore.isModoSaliente || authStore.modoContexto === 'SALIENTE'))

const cargando = ref(false)
const procesandoId = ref(null)
const errorServidor = ref(null)
const busquedaDisponible = ref('')
const filtroCargo = ref('TODOS') // 'TODOS' | '5' | '6'

// Estado del modal de registro de nuevo personal escolar
const mostrarModalRegistrar = ref(false)
const guardandoRegistro = ref(false)
const errorModalRegistrar = ref(null)
const mostrarPasswordRegistro = ref(false)
const formRegistro = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  rol: 5,
  password: ''
})

// Estado del modal de edición de personal vinculado
const mostrarModalEditar = ref(false)
const personalEditando = ref(null)
const guardandoEdicion = ref(false)
const errorModalEditar = ref(null)
const mostrarPasswordEdicion = ref(false)
const formEdicion = reactive({
  carnetIdentidad: '',
  nombres: '',
  apellidos: '',
  rol: 5,
  password: ''
})

const resumen = ref({
  idUe: null,
  nombreColegio: '',
  codigoSieAcademico: '',
  turno: null,
  personalAsignado: [],
  personalDisponible: []
})

const totalSecretariasAsignadas = computed(() =>
  resumen.value.personalAsignado.filter((p) => Number(p.rol) === 5).length
)

const totalConserjesAsignados = computed(() =>
  resumen.value.personalAsignado.filter((p) => Number(p.rol) === 6).length
)

const disponiblesFiltrados = computed(() => {
  const q = busquedaDisponible.value.trim().toLowerCase()
  return (resumen.value.personalDisponible || []).filter((p) => {
    if (filtroCargo.value !== 'TODOS' && String(p.rol) !== filtroCargo.value) {
      return false
    }
    if (!q) return true
    const nombre = (p.nombreCompleto || `${p.nombres || ''} ${p.apellidos || ''}`).toLowerCase()
    const ci = String(p.carnetIdentidad || '').toLowerCase()
    return nombre.includes(q) || ci.includes(q)
  })
})

const {
  currentPage: paginaDisponibles,
  pageSize: tamanoPaginaDisponibles,
  totalItems: totalDisponiblesPaginados,
  totalPages: totalPaginasDisponibles,
  paginatedItems: disponiblesPaginados,
  goToPage: irAPaginaDisponibles,
  setPageSize: cambiarTamanoDisponibles
} = usePagination(disponiblesFiltrados, { initialPageSize: 20 })

function extraerError(err, fallback) {
  return err?.response?.data?.mensaje || err?.response?.data?.message || err?.message || fallback
}

async function cargarMiPersonal() {
  cargando.value = true
  errorServidor.value = null
  try {
    const data = await personalService.obtenerMiPersonal()
    resumen.value = {
      idUe: data?.idUe ?? null,
      nombreColegio: data?.nombreColegio || '',
      codigoSieAcademico: data?.codigoSieAcademico || '',
      turno: data?.turno ?? null,
      personalAsignado: Array.isArray(data?.personalAsignado) ? data.personalAsignado : [],
      personalDisponible: Array.isArray(data?.personalDisponible) ? data.personalDisponible : []
    }
  } catch (err) {
    errorServidor.value = extraerError(err, 'No se pudo cargar el listado de personal de la Unidad Educativa.')
  } finally {
    cargando.value = false
  }
}

async function vincular(persona) {
  procesandoId.value = persona.idUsuario
  errorServidor.value = null
  try {
    await personalService.vincularPersonal(persona.idUsuario)
    toast(`${persona.nombreCompleto || persona.nombres} vinculado(a) a ${resumen.value.nombreColegio || 'su colegio'}.`, 'success')
    await cargarMiPersonal()
  } catch (err) {
    const msg = extraerError(err, 'No se pudo vincular al funcionario.')
    errorServidor.value = msg
    await notifyError(msg)
  } finally {
    procesandoId.value = null
  }
}

async function desvincular(persona) {
  const ok = await confirmar({
    titulo: 'Desvincular personal de apoyo',
    mensaje: `¿Desea desvincular a ${persona.nombreCompleto || persona.nombres} de ${resumen.value.nombreColegio || 'su Unidad Educativa'}? El funcionario quedará disponible para otra U.E. sin perder su historial de auditoría.`,
    textoConfirmar: 'Desvincular',
    textoCancelar: 'Cancelar',
    peligro: true
  })
  if (!ok) return

  procesandoId.value = persona.idUsuario
  errorServidor.value = null
  try {
    await personalService.desvincularPersonal(persona.idUsuario)
    toast(`${persona.nombreCompleto || persona.nombres} desvinculado(a) correctamente.`, 'success')
    await cargarMiPersonal()
  } catch (err) {
    const msg = extraerError(err, 'No se pudo desvincular al funcionario.')
    errorServidor.value = msg
    await notifyError(msg)
  } finally {
    procesandoId.value = null
  }
}

function abrirModalRegistrar(rolInicial = null) {
  errorModalRegistrar.value = null
  mostrarPasswordRegistro.value = false
  formRegistro.carnetIdentidad = ''
  formRegistro.nombres = ''
  formRegistro.apellidos = ''
  formRegistro.password = DEFAULT_PASSWORD
  if (rolInicial === 5 || rolInicial === 6) {
    formRegistro.rol = rolInicial
  } else {
    formRegistro.rol = totalSecretariasAsignadas.value === 0 ? 5 : 6
  }
  mostrarModalRegistrar.value = true
}

function cerrarModalRegistrar() {
  if (guardandoRegistro.value) return
  mostrarModalRegistrar.value = false
  errorModalRegistrar.value = null
}

async function guardarNuevoPersonal() {
  errorModalRegistrar.value = null
  const ci = (formRegistro.carnetIdentidad || '').trim()
  const nombres = (formRegistro.nombres || '').trim()
  const apellidos = (formRegistro.apellidos || '').trim()
  const password = formRegistro.password && formRegistro.password.length > 0
    ? formRegistro.password
    : DEFAULT_PASSWORD

  if (!ci || !nombres || !apellidos) {
    errorModalRegistrar.value = 'Debe completar carnet de identidad, nombres y apellidos.'
    return
  }
  if (!evaluarContrasena(password).esValida) {
    errorModalRegistrar.value = obtenerMensajeErrorContrasena(password)
    return
  }
  if (![5, 6].includes(Number(formRegistro.rol))) {
    errorModalRegistrar.value = 'Solo se permite registrar Secretaría (Rol 5) o Conserje (Rol 6).'
    return
  }

  guardandoRegistro.value = true
  try {
    await personalService.registrarPersonal({
      carnetIdentidad: ci,
      nombres,
      apellidos,
      rol: Number(formRegistro.rol),
      password
    })
    mostrarModalRegistrar.value = false
    toast(`Personal registrado exitosamente. CI de acceso: ${ci}`, 'success')
    await cargarMiPersonal()
  } catch (err) {
    errorModalRegistrar.value = extraerError(err, 'No se pudo registrar al nuevo funcionario.')
  } finally {
    guardandoRegistro.value = false
  }
}

function abrirModalEditar(persona) {
  if (!persona || esModoSaliente.value) return
  personalEditando.value = persona
  errorModalEditar.value = null
  mostrarPasswordEdicion.value = false
  formEdicion.carnetIdentidad = persona.carnetIdentidad || ''
  formEdicion.nombres = persona.nombres || ''
  formEdicion.apellidos = persona.apellidos || ''
  formEdicion.rol = Number(persona.rol) === 6 ? 6 : 5
  formEdicion.password = ''
  mostrarModalEditar.value = true
}

function cerrarModalEditar() {
  if (guardandoEdicion.value) return
  mostrarModalEditar.value = false
  personalEditando.value = null
  errorModalEditar.value = null
}

async function guardarEdicionPersonal() {
  if (!personalEditando.value || esModoSaliente.value) return
  errorModalEditar.value = null

  const ci = (formEdicion.carnetIdentidad || '').trim()
  const nombres = (formEdicion.nombres || '').trim()
  const apellidos = (formEdicion.apellidos || '').trim()

  if (!ci || !nombres || !apellidos) {
    errorModalEditar.value = 'Debe completar carnet de identidad, nombres y apellidos.'
    return
  }

  const passwordIngresada = formEdicion.password && formEdicion.password.length > 0
    ? formEdicion.password
    : null
  if (passwordIngresada && !evaluarContrasena(passwordIngresada).esValida) {
    errorModalEditar.value = obtenerMensajeErrorContrasena(passwordIngresada)
    return
  }

  if (![5, 6].includes(Number(formEdicion.rol))) {
    errorModalEditar.value = 'Solo se permite Secretaría (Rol 5) o Conserje (Rol 6).'
    return
  }

  guardandoEdicion.value = true
  try {
    await personalService.actualizarPersonal(personalEditando.value.idUsuario, {
      carnetIdentidad: ci,
      nombres,
      apellidos,
      rol: Number(formEdicion.rol),
      password: passwordIngresada
    })
    mostrarModalEditar.value = false
    personalEditando.value = null
    toast('Datos del personal actualizados correctamente.', 'success')
    await cargarMiPersonal()
  } catch (err) {
    errorModalEditar.value = extraerError(err, 'No se pudo actualizar al funcionario.')
  } finally {
    guardandoEdicion.value = false
  }
}

onMounted(() => {
  cargarMiPersonal()
})
</script>
