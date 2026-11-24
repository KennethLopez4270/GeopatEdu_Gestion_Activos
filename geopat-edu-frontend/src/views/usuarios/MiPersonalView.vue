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
          {{ resumen.nombreColegio || 'Mi Unidad Educativa Titular' }} — Seleccione personal de apoyo ya registrado por la UBM sin colegio asignado.
        </p>
      </div>

      <div class="flex items-center gap-2 shrink-0">
        <button
          type="button"
          @click="cargarMiPersonal"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary text-xs"
        >
          <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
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
                <button
                  type="button"
                  :data-testid="`btn-desvincular-${p.idUsuario}`"
                  @click="desvincular(p)"
                  :disabled="procesandoId === p.idUsuario"
                  class="gp-btn gp-btn-secondary py-1 px-2.5 text-xs text-rose-700 hover:bg-rose-50 hover:border-rose-200"
                >
                  <UserMinus class="w-3.5 h-3.5" />
                  <span>Desvincular</span>
                </button>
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
            <tr v-for="d in disponiblesFiltrados" :key="d.idUsuario">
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
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import personalService from '@/services/personalService'
import { formatearTurno } from '@/utils/formatoEducativo'
import { confirmar, toast, notifyError } from '@/utils/notify'
import {
  Users,
  UserCheck,
  UserPlus,
  UserMinus,
  ShieldCheck,
  RefreshCw,
  Search,
  AlertCircle
} from 'lucide-vue-next'

const cargando = ref(false)
const procesandoId = ref(null)
const errorServidor = ref(null)
const busquedaDisponible = ref('')
const filtroCargo = ref('TODOS') // 'TODOS' | '5' | '6'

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

onMounted(() => {
  cargarMiPersonal()
})
</script>
