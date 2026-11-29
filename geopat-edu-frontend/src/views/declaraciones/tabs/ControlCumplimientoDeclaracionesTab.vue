<template>
  <div data-testid="panel-control-cumplimiento" class="space-y-6">
    <!-- Cabecera de Gestión, Barra de Progreso Municipal y Botón Actualizar -->
    <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm space-y-4">
      <div class="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div class="flex items-center gap-2 flex-wrap">
            <h3 class="text-base font-black text-slate-900">
              Control de Cumplimiento por Unidad Educativa &bull; Gestión {{ gestionSeleccionada }}
            </h3>
            <span v-if="esAdminUbm" class="gp-badge gp-badge-info text-[10px]">UBM &bull; Control y Contrafirma</span>
            <span v-else-if="esDme" class="gp-badge gp-badge-warning text-[10px]">DME &bull; Auditoría Solo Lectura</span>
          </div>
          <p class="text-xs text-slate-500 mt-1">
            Corroboración consolidada del estado de presentación y sellado de Declaraciones Juradas Anuales de todas las Unidades Educativas activas.
          </p>
        </div>

        <div class="flex items-center gap-2.5 flex-wrap">
          <div class="flex items-center gap-2">
            <label for="select-gestion-cumplimiento" class="text-xs font-bold text-slate-700 whitespace-nowrap">
              Gestión (Año):
            </label>
            <select
              id="select-gestion-cumplimiento"
              v-model.number="gestionSeleccionada"
              data-testid="select-gestion-cumplimiento"
              @change="cargarCumplimiento"
              class="gp-select text-xs font-bold py-2 px-3 bg-white border-slate-300 text-slate-900 min-w-[100px]"
            >
              <option v-for="anio in opcionesGestiones" :key="anio" :value="anio">
                {{ anio }}
              </option>
            </select>
          </div>

          <button
            type="button"
            data-testid="btn-actualizar-cumplimiento"
            @click="cargarCumplimiento"
            :disabled="cargando"
            class="gp-btn gp-btn-secondary text-xs font-bold py-2 px-3.5 flex items-center gap-1.5"
          >
            <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargando }" />
            <span>Actualizar</span>
          </button>
        </div>
      </div>

      <!-- Barra de Progreso Municipal -->
      <div class="pt-2 border-t border-slate-100 space-y-2">
        <div class="flex items-center justify-between text-xs">
          <span class="font-semibold text-slate-700">
            Avance de Cumplimiento Municipal:
            <strong class="text-emerald-700" data-testid="texto-progreso-cumplimiento">
              {{ resumen.totalSelladasUbm }} de {{ resumen.totalUnidadesEducativas }} Unidades Educativas selladas &mdash; {{ resumen.porcentajeCumplimiento }}%
            </strong>
          </span>
          <span class="text-[11px] font-mono text-slate-500">
            Enviadas (Sí): {{ totalSiEnviaron }} &bull; Pendientes / No presentaron: {{ totalNoEnviaron }}
          </span>
        </div>
        <div class="w-full h-3 bg-slate-100 rounded-full overflow-hidden border border-slate-200/80">
          <div
            class="h-full bg-gradient-to-r from-emerald-500 to-teal-500 transition-all duration-500 rounded-full"
            :style="{ width: Math.min(100, Math.max(0, resumen.porcentajeCumplimiento || 0)) + '%' }"
          ></div>
        </div>
      </div>
    </div>

    <!-- 4 Tarjetas KPI Interactivas -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <!-- KPI 1: Total U.E. Activas -->
      <button
        type="button"
        data-testid="kpi-total-ues"
        @click="aplicarKpiFiltro('TODAS')"
        class="text-left bg-white border rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroRapido === 'TODAS' && filtroEstadoExacto === 'TODOS'
          ? 'border-sky-500 ring-2 ring-sky-500/20'
          : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total U.E. Activas</p>
          <h4 class="text-2xl font-black text-slate-900 mt-1">{{ resumen.totalUnidadesEducativas }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">Ver padrón completo</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-slate-100 text-slate-700 flex items-center justify-center border border-slate-200">
          <School class="w-5 h-5" />
        </div>
      </button>

      <!-- KPI 2: Sí Cumplieron (Selladas UBM) -->
      <button
        type="button"
        data-testid="kpi-selladas-ubm"
        @click="aplicarKpiFiltro('SELLADA_UBM')"
        class="text-left bg-white border border-l-4 border-l-emerald-500 rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroEstadoExacto === 'SELLADA_UBM'
          ? 'border-emerald-500 ring-2 ring-emerald-500/20'
          : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-emerald-700">Sí Cumplieron (Selladas UBM)</p>
          <h4 class="text-2xl font-black text-emerald-600 mt-1">{{ resumen.totalSelladasUbm }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">{{ resumen.porcentajeCumplimiento }}% consolidadas</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center border border-emerald-200">
          <CheckCircle2 class="w-5 h-5" />
        </div>
      </button>

      <!-- KPI 3: Enviadas — Por Contrafirmar -->
      <button
        type="button"
        data-testid="kpi-pendiente-contrafirma"
        @click="aplicarKpiFiltro('ENVIADA_PENDIENTE_UBM')"
        class="text-left bg-white border border-l-4 border-l-sky-500 rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroEstadoExacto === 'ENVIADA_PENDIENTE_UBM'
          ? 'border-sky-500 ring-2 ring-sky-500/20'
          : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-sky-700">Enviadas &mdash; Por Contrafirmar</p>
          <h4 class="text-2xl font-black text-sky-600 mt-1">{{ resumen.totalPendienteContrafirma }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">Requieren contrafirma UBM</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-sky-50 text-sky-600 flex items-center justify-center border border-sky-200">
          <FileCheck2 class="w-5 h-5" />
        </div>
      </button>

      <!-- KPI 4: No Presentaron / Pendientes -->
      <button
        type="button"
        data-testid="kpi-no-presentaron"
        @click="aplicarKpiFiltro('NO')"
        class="text-left bg-white border border-l-4 border-l-rose-500 rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroRapido === 'NO' && filtroEstadoExacto === 'TODOS'
          ? 'border-rose-500 ring-2 ring-rose-500/20'
          : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-rose-700">No Presentaron / Pendientes</p>
          <h4 class="text-2xl font-black text-rose-600 mt-1">{{ totalNoEnviaron }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">
            {{ resumen.totalNoPresentaron }} sin ningún registro
          </p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center border border-rose-200">
          <AlertTriangle class="w-5 h-5" />
        </div>
      </button>
    </div>

    <!-- Barra de Filtros y Corroboración Rápida -->
    <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm space-y-4">
      <div class="flex flex-wrap items-center justify-between gap-3">
        <!-- Botones Rápidos Sí / No -->
        <div class="inline-flex rounded-xl bg-slate-100 p-1 border border-slate-200">
          <button
            type="button"
            data-testid="filtro-rapido-todas"
            @click="seleccionarFiltroRapido('TODAS')"
            class="px-3.5 py-1.5 rounded-lg text-xs font-bold transition-all"
            :class="filtroRapido === 'TODAS' ? 'bg-white text-slate-900 shadow-xs' : 'text-slate-600 hover:text-slate-900'"
          >
            Todas ({{ resumen.totalUnidadesEducativas }})
          </button>
          <button
            type="button"
            data-testid="filtro-rapido-si"
            @click="seleccionarFiltroRapido('SI')"
            class="px-3.5 py-1.5 rounded-lg text-xs font-bold transition-all"
            :class="filtroRapido === 'SI' ? 'bg-emerald-600 text-white shadow-xs' : 'text-emerald-700 hover:bg-emerald-50'"
          >
            Sí enviaron ({{ totalSiEnviaron }})
          </button>
          <button
            type="button"
            data-testid="filtro-rapido-no"
            @click="seleccionarFiltroRapido('NO')"
            class="px-3.5 py-1.5 rounded-lg text-xs font-bold transition-all"
            :class="filtroRapido === 'NO' ? 'bg-rose-600 text-white shadow-xs' : 'text-rose-700 hover:bg-rose-50'"
          >
            No enviaron ({{ totalNoEnviaron }})
          </button>
        </div>

        <button
          v-if="tieneFiltrosActivos"
          type="button"
          @click="limpiarFiltros"
          class="text-xs font-semibold text-sky-700 hover:text-sky-900 underline"
        >
          Limpiar filtros
        </button>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <!-- Buscador -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Buscar Colegio, SIE o Director</label>
          <div class="relative">
            <Search class="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              v-model="busquedaTexto"
              data-testid="input-busqueda-cumplimiento"
              placeholder="Ej. Copacabana, 8073..., Morales"
              class="gp-input pl-8 text-xs w-full bg-white"
            />
          </div>
        </div>

        <!-- Estado exacto -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Estado Exacto</label>
          <select
            v-model="filtroEstadoExacto"
            data-testid="select-estado-exacto"
            class="gp-select text-xs w-full bg-white"
          >
            <option value="TODOS">Todos los estados</option>
            <option value="SELLADA_UBM">Sellada Definitiva (UBM)</option>
            <option value="ENVIADA_PENDIENTE_UBM">Enviada — Pendiente Contrafirma UBM</option>
            <option value="OBSERVADA_UBM">Observada por UBM</option>
            <option value="PENDIENTE_FIRMA_DIRECTOR">Borrador — Pendiente Firma Director</option>
            <option value="NO_PRESENTO">No Presentó (Sin registro)</option>
          </select>
        </div>

        <!-- Turno -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Turno</label>
          <select
            v-model="filtroTurno"
            data-testid="select-turno-cumplimiento"
            class="gp-select text-xs w-full bg-white"
          >
            <option value="TODOS">Todos los turnos</option>
            <option v-for="t in opcionesTurnos" :key="t" :value="t">{{ t }}</option>
          </select>
        </div>

        <!-- Macrodistrito -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Macrodistrito / Infraestructura</label>
          <select
            v-model="filtroMacrodistrito"
            data-testid="select-macrodistrito-cumplimiento"
            class="gp-select text-xs w-full bg-white"
          >
            <option value="TODOS">Todos los macrodistritos</option>
            <option v-for="m in opcionesMacrodistritos" :key="m" :value="m">{{ m }}</option>
          </select>
        </div>
      </div>
    </div>

    <!-- Tabla de Corroboración por Unidad Educativa -->
    <div class="bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between bg-slate-50/70">
        <div class="flex items-center gap-2">
          <ClipboardCheck class="w-4 h-4 text-sky-600" />
          <h4 class="font-bold text-slate-900 text-sm">Corroboración por Unidad Educativa</h4>
          <span class="gp-badge gp-badge-neutral text-xs font-mono">
            {{ unidadesFiltradas.length }} U.E.
          </span>
        </div>
        <span class="text-[11px] text-slate-500">
          Gestión fiscal <strong>{{ gestionSeleccionada }}</strong>
        </span>
      </div>

      <div class="overflow-x-auto">
        <table data-testid="tabla-cumplimiento-ue" class="gp-table w-full">
          <thead>
            <tr>
              <th>Unidad Educativa / SIE / Turno</th>
              <th>Director Titular</th>
              <th class="text-center">¿Presentó?</th>
              <th>Estado de Gestión</th>
              <th>Último Movimiento / Activos</th>
              <th class="text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="6" class="text-center py-10 text-slate-400">
                <RefreshCw class="w-5 h-5 mx-auto animate-spin mb-2 text-sky-500" />
                <p class="text-xs">Consultando cumplimiento municipal de Declaraciones Juradas...</p>
              </td>
            </tr>

            <tr v-else-if="errorCarga">
              <td colspan="6" class="text-center py-10 text-rose-600">
                <AlertTriangle class="w-6 h-6 mx-auto mb-2" />
                <p class="text-xs font-semibold">{{ errorCarga }}</p>
              </td>
            </tr>

            <tr v-else-if="unidadesFiltradas.length === 0">
              <td colspan="6" class="text-center py-10 text-slate-400">
                <School class="w-6 h-6 mx-auto mb-2 opacity-40" />
                <p class="text-xs font-medium">No se encontraron Unidades Educativas con los filtros seleccionados.</p>
              </td>
            </tr>

            <tr
              v-for="item in unidadesPaginadas"
              :key="item.idUe"
              :data-testid="`fila-cumplimiento-ue-${item.idUe}`"
              class="hover:bg-slate-50/80 transition-colors"
            >
              <!-- Unidad Educativa / SIE / Turno -->
              <td>
                <div class="font-bold text-xs text-slate-900">{{ item.nombreColegio }}</div>
                <div class="text-[11px] text-slate-500 flex items-center gap-1.5 mt-0.5 flex-wrap">
                  <span class="font-mono font-semibold text-sky-700">SIE {{ item.codigoSie || 'S/C' }}</span>
                  <span>&bull;</span>
                  <span>{{ item.nombreTurno || 'Sin turno' }}</span>
                  <span v-if="item.macrodistrito">&bull; {{ item.macrodistrito }}</span>
                </div>
              </td>

              <!-- Director Titular -->
              <td>
                <div
                  class="text-xs font-semibold"
                  :class="item.idDirectorTitular ? 'text-slate-800' : 'text-slate-400 italic'"
                >
                  {{ item.nombreDirectorTitular || 'Sin director titular asignado' }}
                </div>
                <div v-if="item.ciDirectorTitular" class="text-[11px] text-slate-500 font-mono">
                  CI: {{ item.ciDirectorTitular }}
                </div>
              </td>

              <!-- ¿Presentó? (Badge binario SÍ / NO) -->
              <td class="text-center">
                <span
                  v-if="item.presentoDeclaracion"
                  data-testid="badge-presento-si"
                  class="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-black bg-emerald-100 text-emerald-800 border border-emerald-300"
                >
                  <CheckCircle2 class="w-3.5 h-3.5" />
                  SÍ
                </span>
                <span
                  v-else
                  data-testid="badge-presento-no"
                  class="inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-[11px] font-black bg-rose-100 text-rose-800 border border-rose-300"
                >
                  <XCircle class="w-3.5 h-3.5" />
                  NO
                </span>
              </td>

              <!-- Estado de Gestión -->
              <td>
                <span class="gp-badge text-[11px] font-bold" :class="obtenerClaseEstado(item.estadoCumplimiento)">
                  {{ obtenerEtiquetaEstado(item.estadoCumplimiento) }}
                </span>
                <p
                  v-if="item.estadoCumplimiento === 'OBSERVADA_UBM' && item.dictamenUbm"
                  class="text-[10px] text-rose-700 mt-1 max-w-xs truncate"
                  :title="item.dictamenUbm"
                >
                  Obs: {{ item.dictamenUbm }}
                </p>
              </td>

              <!-- Último Movimiento / Activos -->
              <td>
                <div v-if="item.idDeclaracion" class="text-xs text-slate-700 space-y-0.5">
                  <div class="font-semibold text-slate-900">
                    {{ item.totalActivosDeclarados ?? 0 }} activo(s) declarados
                  </div>
                  <div class="text-[11px] text-slate-500">
                    <span v-if="item.fechaSellado">Sellado: {{ formatearFecha(item.fechaSellado) }}</span>
                    <span v-else-if="item.fechaGeneracion">Generado: {{ formatearFecha(item.fechaGeneracion) }}</span>
                  </div>
                  <div v-if="item.cantidadDeclaracionesGestion > 1" class="text-[10px] text-sky-700 font-semibold">
                    {{ item.cantidadDeclaracionesGestion }} actas en gestión {{ item.gestion }}
                  </div>
                </div>
                <span v-else class="text-xs text-slate-400 italic">Sin trámite registrado</span>
              </td>

              <!-- Acciones -->
              <td class="text-right">
                <div class="flex items-center justify-end gap-1.5 flex-wrap">
                  <!-- ENVIADA_PENDIENTE_UBM -> UBM: Contrafirmar y Sellar -->
                  <button
                    v-if="item.estadoCumplimiento === 'ENVIADA_PENDIENTE_UBM' && esAdminUbm"
                    type="button"
                    data-testid="btn-contrafirmar-ue"
                    @click="solicitarContrafirma(item)"
                    class="gp-btn gp-btn-primary !py-1.5 !px-2.5 !text-xs font-bold flex items-center gap-1"
                  >
                    <ShieldCheck class="w-3.5 h-3.5" />
                    <span>Contrafirmar y Sellar</span>
                  </button>

                  <!-- SELLADA_UBM -> UBM y DME: Ver PDF Final -->
                  <button
                    v-else-if="item.estadoCumplimiento === 'SELLADA_UBM' && item.idDeclaracion"
                    type="button"
                    data-testid="btn-ver-pdf-final-ue"
                    @click="descargarPdfFinal(item)"
                    :disabled="descargandoId === item.idDeclaracion"
                    class="gp-btn gp-btn-secondary !py-1.5 !px-2.5 !text-xs text-emerald-700 border-emerald-200 bg-emerald-50 hover:bg-emerald-100 font-bold flex items-center gap-1"
                  >
                    <Download class="w-3.5 h-3.5" />
                    <span>{{ descargandoId === item.idDeclaracion ? 'Descargando...' : 'Ver PDF Final' }}</span>
                  </button>

                  <!-- NO_PRESENTO / PENDIENTE_FIRMA_DIRECTOR / OBSERVADA_UBM -> UBM: Enviar Recordatorio -->
                  <button
                    v-else-if="esAdminUbm && ['NO_PRESENTO', 'PENDIENTE_FIRMA_DIRECTOR', 'OBSERVADA_UBM'].includes(item.estadoCumplimiento)"
                    type="button"
                    data-testid="btn-enviar-recordatorio-ue"
                    @click="enviarRecordatorio(item)"
                    :disabled="!item.idDirectorTitular || enviandoRecordatorioId === item.idUe"
                    class="gp-btn gp-btn-secondary !py-1.5 !px-2.5 !text-xs font-bold flex items-center gap-1"
                    :class="item.idDirectorTitular
                      ? 'text-amber-700 border-amber-300 bg-amber-50 hover:bg-amber-100'
                      : 'opacity-50 cursor-not-allowed'"
                    :title="!item.idDirectorTitular
                      ? 'La U.E. no cuenta con un Director Titular activo asignado'
                      : 'Enviar notificación institucional de recordatorio al Director Titular'"
                  >
                    <Bell class="w-3.5 h-3.5" />
                    <span>{{ enviandoRecordatorioId === item.idUe ? 'Enviando...' : 'Enviar Recordatorio' }}</span>
                  </button>

                  <!-- DME en estados no sellados: Solo consulta -->
                  <span v-else-if="esDme" class="text-[11px] text-slate-400 italic">
                    Solo lectura (DME)
                  </span>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <BasePagination
        :current-page="paginaActual"
        :total-pages="totalPaginas"
        :total-items="totalItemsPaginados"
        :page-size="tamanoPagina"
        item-label="unidades educativas"
        @update:current-page="irAPagina"
        @update:page-size="cambiarTamano"
      />
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import {
  RefreshCw,
  School,
  CheckCircle2,
  XCircle,
  FileCheck2,
  AlertTriangle,
  Search,
  ClipboardCheck,
  ShieldCheck,
  Download,
  Bell
} from 'lucide-vue-next'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import declaracionService from '@/services/declaracionService'
import { notifyExito, notifyError } from '@/utils/notify'

const props = defineProps({
  esAdminUbm: { type: Boolean, default: false },
  esDme: { type: Boolean, default: false },
  gestionInicial: { type: Number, default: () => new Date().getFullYear() }
})

const emit = defineEmits(['abrir-contrafirma'])

const anioActual = new Date().getFullYear()
const opcionesGestiones = [anioActual, anioActual - 1, anioActual - 2, anioActual - 3, anioActual - 4]

const gestionSeleccionada = ref(props.gestionInicial || anioActual)
const cargando = ref(false)
const errorCarga = ref(null)
const enviandoRecordatorioId = ref(null)
const descargandoId = ref(null)

const resumen = ref({
  gestion: gestionSeleccionada.value,
  totalUnidadesEducativas: 0,
  totalSelladasUbm: 0,
  totalPendienteContrafirma: 0,
  totalPendienteFirmaDirector: 0,
  totalObservadas: 0,
  totalNoPresentaron: 0,
  porcentajeCumplimiento: 0,
  unidades: []
})

// Filtros
const filtroRapido = ref('TODAS') // 'TODAS' | 'SI' | 'NO'
const filtroEstadoExacto = ref('TODOS')
const filtroTurno = ref('TODOS')
const filtroMacrodistrito = ref('TODOS')
const busquedaTexto = ref('')

const totalSiEnviaron = computed(() =>
  (resumen.value.totalSelladasUbm || 0) + (resumen.value.totalPendienteContrafirma || 0)
)

const totalNoEnviaron = computed(() =>
  (resumen.value.totalNoPresentaron || 0)
  + (resumen.value.totalPendienteFirmaDirector || 0)
  + (resumen.value.totalObservadas || 0)
)

const opcionesTurnos = computed(() => {
  const set = new Set()
  for (const u of (resumen.value.unidades || [])) {
    if (u.nombreTurno) set.add(u.nombreTurno)
  }
  return Array.from(set)
})

const opcionesMacrodistritos = computed(() => {
  const set = new Set()
  for (const u of (resumen.value.unidades || [])) {
    if (u.macrodistrito) set.add(u.macrodistrito)
  }
  return Array.from(set).sort((a, b) => a.localeCompare(b, 'es'))
})

const tieneFiltrosActivos = computed(() =>
  filtroRapido.value !== 'TODAS'
  || filtroEstadoExacto.value !== 'TODOS'
  || filtroTurno.value !== 'TODOS'
  || filtroMacrodistrito.value !== 'TODOS'
  || busquedaTexto.value.trim().length > 0
)

const unidadesFiltradas = computed(() => {
  return (resumen.value.unidades || []).filter(item => {
    if (filtroRapido.value === 'SI' && !item.presentoDeclaracion) return false
    if (filtroRapido.value === 'NO' && item.presentoDeclaracion) return false

    if (filtroEstadoExacto.value !== 'TODOS' && item.estadoCumplimiento !== filtroEstadoExacto.value) {
      return false
    }
    if (filtroTurno.value !== 'TODOS' && item.nombreTurno !== filtroTurno.value) {
      return false
    }
    if (filtroMacrodistrito.value !== 'TODOS' && item.macrodistrito !== filtroMacrodistrito.value) {
      return false
    }
    if (busquedaTexto.value.trim()) {
      const q = busquedaTexto.value.trim().toLowerCase()
      const nom = (item.nombreColegio || '').toLowerCase()
      const sie = (item.codigoSie || '').toLowerCase()
      const dir = (item.nombreDirectorTitular || '').toLowerCase()
      if (!nom.includes(q) && !sie.includes(q) && !dir.includes(q)) return false
    }
    return true
  })
})

const {
  currentPage: paginaActual,
  pageSize: tamanoPagina,
  totalItems: totalItemsPaginados,
  totalPages: totalPaginas,
  paginatedItems: unidadesPaginadas,
  goToPage: irAPagina,
  setPageSize: cambiarTamano
} = usePagination(unidadesFiltradas, { initialPageSize: 20 })

function seleccionarFiltroRapido(valor) {
  filtroRapido.value = valor
  filtroEstadoExacto.value = 'TODOS'
}

function aplicarKpiFiltro(modo) {
  if (modo === 'TODAS') {
    filtroRapido.value = 'TODAS'
    filtroEstadoExacto.value = 'TODOS'
  } else if (modo === 'NO') {
    filtroRapido.value = 'NO'
    filtroEstadoExacto.value = 'TODOS'
  } else {
    filtroRapido.value = 'TODAS'
    filtroEstadoExacto.value = modo
  }
}

function limpiarFiltros() {
  filtroRapido.value = 'TODAS'
  filtroEstadoExacto.value = 'TODOS'
  filtroTurno.value = 'TODOS'
  filtroMacrodistrito.value = 'TODOS'
  busquedaTexto.value = ''
}

async function cargarCumplimiento() {
  if (typeof declaracionService.obtenerCumplimientoPorGestion !== 'function') {
    return
  }
  cargando.value = true
  errorCarga.value = null
  try {
    const data = await declaracionService.obtenerCumplimientoPorGestion(gestionSeleccionada.value)
    if (data) {
      resumen.value = {
        gestion: data.gestion ?? gestionSeleccionada.value,
        totalUnidadesEducativas: data.totalUnidadesEducativas ?? 0,
        totalSelladasUbm: data.totalSelladasUbm ?? 0,
        totalPendienteContrafirma: data.totalPendienteContrafirma ?? 0,
        totalPendienteFirmaDirector: data.totalPendienteFirmaDirector ?? 0,
        totalObservadas: data.totalObservadas ?? 0,
        totalNoPresentaron: data.totalNoPresentaron ?? 0,
        porcentajeCumplimiento: data.porcentajeCumplimiento ?? 0,
        unidades: Array.isArray(data.unidades) ? data.unidades : []
      }
    }
  } catch (err) {
    console.error('Error al cargar control de cumplimiento por U.E.:', err)
    errorCarga.value = err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudo cargar el control de cumplimiento municipal.'
  } finally {
    cargando.value = false
  }
}

function solicitarContrafirma(item) {
  emit('abrir-contrafirma', {
    idDeclaracion: item.idDeclaracion,
    idUe: item.idUe,
    nombreColegio: item.nombreColegio,
    nombreDirector: item.nombreDirectorTitular,
    gestion: item.gestion,
    tipoAlcance: item.alcance || 1,
    estadoDeclaracion: 3,
    totalActivosValidados: item.totalActivosDeclarados ?? 0,
    tienePdfSellado: true,
    estaSellado: false
  })
}

async function descargarPdfFinal(item) {
  if (!item?.idDeclaracion) return
  descargandoId.value = item.idDeclaracion
  try {
    await declaracionService.descargarPdfSelladoCierre(item.idDeclaracion)
  } catch (err) {
    notifyError(err?.response?.data?.mensaje || 'No se pudo descargar el PDF final sellado.')
  } finally {
    descargandoId.value = null
  }
}

async function enviarRecordatorio(item) {
  if (!item?.idUe || !item?.idDirectorTitular) return
  enviandoRecordatorioId.value = item.idUe
  try {
    await declaracionService.enviarRecordatorioDeclaracion(item.idUe, gestionSeleccionada.value)
    await notifyExito(
      `Recordatorio institucional enviado al Director Titular de ${item.nombreColegio} para la gestión ${gestionSeleccionada.value}.`,
      'Recordatorio Enviado'
    )
  } catch (err) {
    const msg = err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudo enviar el recordatorio.'
    await notifyError(msg, 'Error al Enviar Recordatorio')
  } finally {
    enviandoRecordatorioId.value = null
  }
}

function obtenerEtiquetaEstado(estado) {
  switch (estado) {
    case 'SELLADA_UBM': return 'Sellada Definitiva (UBM)'
    case 'ENVIADA_PENDIENTE_UBM': return 'Enviada — Por Contrafirmar'
    case 'OBSERVADA_UBM': return 'Observada por UBM'
    case 'PENDIENTE_FIRMA_DIRECTOR': return 'Pendiente Firma Director'
    case 'NO_PRESENTO': return 'No Presentó'
    default: return estado || 'Sin Definir'
  }
}

function obtenerClaseEstado(estado) {
  switch (estado) {
    case 'SELLADA_UBM': return 'gp-badge-success'
    case 'ENVIADA_PENDIENTE_UBM': return 'gp-badge-info'
    case 'OBSERVADA_UBM': return 'gp-badge-danger'
    case 'PENDIENTE_FIRMA_DIRECTOR': return 'gp-badge-warning'
    case 'NO_PRESENTO': return 'bg-rose-50 text-rose-800 border-rose-200'
    default: return 'gp-badge-neutral'
  }
}

function formatearFecha(fechaStr) {
  if (!fechaStr) return 'N/A'
  try {
    return new Date(fechaStr).toLocaleDateString('es-BO', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric'
    })
  } catch {
    return fechaStr
  }
}

defineExpose({ cargarCumplimiento })

onMounted(() => {
  cargarCumplimiento()
})
</script>
