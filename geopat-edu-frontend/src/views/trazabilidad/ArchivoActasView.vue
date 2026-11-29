<template>
  <div class="space-y-6" data-testid="vista-archivo-actas">
    <!-- Cabecera -->
    <div class="bg-white border border-slate-200 rounded-2xl p-6 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div class="flex items-start gap-3.5">
        <div class="w-12 h-12 rounded-2xl bg-sky-50 border border-sky-200 text-sky-700 flex items-center justify-center shrink-0">
          <FolderArchive class="w-6 h-6" />
        </div>
        <div>
          <div class="flex items-center gap-2 flex-wrap">
            <h1 class="text-xl font-black text-slate-900 tracking-tight">
              Archivo Central de Actas y Respaldos
            </h1>
            <span class="gp-badge gp-badge-info text-[10px]">UBM / DME</span>
          </div>
          <p class="text-xs text-slate-500 mt-1">
            Consulta centralizada y visualización directa de actas oficiales y documentos firmados (UBM / DME)
          </p>
        </div>
      </div>

      <button
        type="button"
        data-testid="btn-actualizar-archivo"
        @click="cargarArchivo"
        :disabled="cargando"
        class="gp-btn gp-btn-secondary text-xs font-bold py-2.5 px-4 flex items-center gap-2 self-start md:self-auto"
      >
        <RefreshCw class="w-4 h-4" :class="{ 'animate-spin': cargando }" />
        <span>Actualizar</span>
      </button>
    </div>

    <!-- 4 Tarjetas KPI Interactivas -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
      <button
        type="button"
        data-testid="kpi-total-actas"
        @click="seleccionarEstadoKpi('TODOS')"
        class="text-left bg-white border rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroEstado === 'TODOS' ? 'border-sky-500 ring-2 ring-sky-500/20' : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-slate-500">Total Actas Registradas</p>
          <h4 class="text-2xl font-black text-slate-900 mt-1">{{ resumen.totalActas }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">Ver todo el archivo</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-slate-100 text-slate-700 flex items-center justify-center border border-slate-200">
          <FileStack class="w-5 h-5" />
        </div>
      </button>

      <button
        type="button"
        data-testid="kpi-selladas-respaldadas"
        @click="seleccionarEstadoKpi('SELLADA_RESPALDADA')"
        class="text-left bg-white border border-l-4 border-l-emerald-500 rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroEstado === 'SELLADA_RESPALDADA' ? 'border-emerald-500 ring-2 ring-emerald-500/20' : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-emerald-700">Selladas / Respaldadas (PDF Final)</p>
          <h4 class="text-2xl font-black text-emerald-600 mt-1">{{ resumen.totalSelladasRespaldadas }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">Validadas por UBM</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center border border-emerald-200">
          <CheckCircle2 class="w-5 h-5" />
        </div>
      </button>

      <button
        type="button"
        data-testid="kpi-pendientes-firma"
        @click="seleccionarEstadoKpi('PENDIENTE_FIRMA_REVISION')"
        class="text-left bg-white border border-l-4 border-l-amber-500 rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroEstado === 'PENDIENTE_FIRMA_REVISION' ? 'border-amber-500 ring-2 ring-amber-500/20' : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-amber-700">Pendientes de Firma / Revisión</p>
          <h4 class="text-2xl font-black text-amber-600 mt-1">{{ resumen.totalPendientesFirmaRevision }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">En trámite documental</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-amber-50 text-amber-600 flex items-center justify-center border border-amber-200">
          <Clock class="w-5 h-5" />
        </div>
      </button>

      <button
        type="button"
        data-testid="kpi-observadas"
        @click="seleccionarEstadoKpi('OBSERVADA')"
        class="text-left bg-white border border-l-4 border-l-rose-500 rounded-2xl p-4 shadow-sm transition-all hover:shadow-md flex items-center justify-between"
        :class="filtroEstado === 'OBSERVADA' ? 'border-rose-500 ring-2 ring-rose-500/20' : 'border-slate-200'"
      >
        <div>
          <p class="text-[11px] font-bold uppercase tracking-wider text-rose-700">Observadas</p>
          <h4 class="text-2xl font-black text-rose-600 mt-1">{{ resumen.totalObservadas }}</h4>
          <p class="text-[11px] text-slate-500 mt-0.5">Devueltas para subsanación</p>
        </div>
        <div class="w-11 h-11 rounded-xl bg-rose-50 text-rose-600 flex items-center justify-center border border-rose-200">
          <AlertTriangle class="w-5 h-5" />
        </div>
      </button>
    </div>

    <!-- Barra de Chips por Tipo de Acta + Filtros Avanzados -->
    <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm space-y-4">
      <div class="flex items-center justify-between flex-wrap gap-2">
        <div class="flex flex-wrap gap-1.5" data-testid="chips-tipo-acto">
          <button
            v-for="chip in chipsTipoActo"
            :key="chip.value"
            type="button"
            :data-testid="`chip-tipo-${chip.value}`"
            @click="filtroTipoActo = chip.value"
            class="px-3 py-1.5 rounded-xl text-xs font-bold border transition-all flex items-center gap-1.5"
            :class="filtroTipoActo === chip.value
              ? 'bg-slate-900 text-white border-slate-900 shadow-xs'
              : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-slate-100'"
          >
            <span>{{ chip.label }}</span>
            <span
              class="text-[10px] px-1.5 py-0.5 rounded-full font-mono"
              :class="filtroTipoActo === chip.value ? 'bg-white/20 text-white' : 'bg-slate-200/80 text-slate-600'"
            >
              {{ chip.count }}
            </span>
          </button>
        </div>

        <button
          v-if="tieneFiltrosActivos"
          type="button"
          data-testid="btn-limpiar-filtros-archivo"
          @click="limpiarFiltros"
          class="text-xs font-semibold text-sky-700 hover:text-sky-900 underline"
        >
          Limpiar filtros
        </button>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <!-- Buscador -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Buscar Código, U.E. o Responsable</label>
          <div class="relative">
            <Search class="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              v-model="busquedaTexto"
              data-testid="input-busqueda-archivo"
              placeholder="Ej. ACTA-DOT-2026, TRF-, Copacabana"
              class="gp-input pl-8 text-xs w-full bg-white"
            />
          </div>
        </div>

        <!-- Estado Documental -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Estado Documental</label>
          <select
            v-model="filtroEstado"
            data-testid="select-estado-archivo"
            class="gp-select text-xs w-full bg-white"
          >
            <option value="TODOS">Todos los estados</option>
            <option value="SELLADA_RESPALDADA">Sellada / Respaldada (PDF Final)</option>
            <option value="PENDIENTE_FIRMA_REVISION">Pendiente de Firma / Revisión</option>
            <option value="OBSERVADA">Observada</option>
          </select>
        </div>

        <!-- Unidad Educativa (buscable) -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Unidad Educativa</label>
          <SearchableSelect
            v-model="filtroIdUe"
            :options="opcionesUnidades"
            placeholder="Todas las Unidades Educativas"
            data-testid="select-ue-archivo"
          />
        </div>

        <!-- Gestión (Año) -->
        <div>
          <label class="block text-[11px] font-bold text-slate-600 mb-1">Gestión (Año)</label>
          <select
            v-model="filtroGestion"
            data-testid="select-gestion-archivo"
            class="gp-select text-xs w-full bg-white"
          >
            <option value="TODAS">Todas las gestiones</option>
            <option v-for="anio in opcionesGestiones" :key="anio" :value="String(anio)">
              {{ anio }}
            </option>
          </select>
        </div>
      </div>
    </div>

    <!-- Tabla Unificada de Actas -->
    <div class="bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
      <div class="px-5 py-3.5 border-b border-slate-100 flex items-center justify-between flex-wrap gap-2">
        <div class="flex items-center gap-2">
          <h3 class="text-sm font-black text-slate-900">Expedientes y Actas Consolidadas</h3>
          <span class="gp-badge gp-badge-neutral text-[11px] font-bold">
            {{ actasFiltradas.length }} documento(s)
          </span>
        </div>
        <span class="text-[11px] text-slate-500">
          Ordenado de la más reciente a la más antigua
        </span>
      </div>

      <div class="overflow-x-auto">
        <table class="gp-table w-full" data-testid="tabla-archivo-actas">
          <thead>
            <tr>
              <th>Código de Acta y Fecha</th>
              <th>Tipo de Acto</th>
              <th>Unidad Educativa / Responsable</th>
              <th class="text-center">Bienes</th>
              <th>Estado Documental</th>
              <th class="text-right">Acciones (Visor PDF)</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="6" class="text-center py-12 text-slate-400">
                <RefreshCw class="w-5 h-5 mx-auto animate-spin mb-2 text-sky-500" />
                <p class="text-xs">Consolidando actas y respaldos documentales...</p>
              </td>
            </tr>

            <tr v-else-if="errorCarga">
              <td colspan="6" class="text-center py-12 text-rose-600">
                <AlertTriangle class="w-6 h-6 mx-auto mb-2" />
                <p class="text-xs font-semibold">{{ errorCarga }}</p>
              </td>
            </tr>

            <tr v-else-if="actasFiltradas.length === 0">
              <td colspan="6" class="text-center py-12 text-slate-400">
                <FolderArchive class="w-7 h-7 mx-auto mb-2 opacity-40" />
                <p class="text-xs font-medium">No se encontraron actas que coincidan con los filtros actuales.</p>
              </td>
            </tr>

            <tr
              v-for="acta in actasPaginadas"
              :key="`${acta.tipoActo}-${acta.idRegistro}`"
              :data-testid="`fila-acta-${acta.tipoActo}-${acta.idRegistro}`"
              class="hover:bg-slate-50/80 transition-colors"
            >
              <!-- Código de Acta y Fecha -->
              <td>
                <div class="font-mono font-bold text-xs text-slate-900">{{ acta.codigoActa }}</div>
                <div class="text-[11px] text-slate-500 mt-0.5">
                  {{ formatearFecha(acta.fechaActo) }} &bull; Gestión {{ acta.gestion || '—' }}
                </div>
              </td>

              <!-- Tipo de Acto -->
              <td>
                <span
                  class="inline-flex items-center px-2.5 py-1 rounded-lg text-[11px] font-bold border"
                  :class="claseBadgeTipo(acta.tipoActo)"
                >
                  {{ acta.tipoActoEtiqueta }}
                </span>
              </td>

              <!-- Unidad Educativa / Responsable -->
              <td>
                <div class="font-bold text-xs text-slate-900">{{ acta.nombreUnidadEducativa }}</div>
                <div class="text-[11px] text-slate-500 mt-0.5">{{ acta.responsableResumen }}</div>
              </td>

              <!-- Bienes -->
              <td class="text-center">
                <span
                  v-if="acta.cantidadActivos !== null && acta.cantidadActivos !== undefined"
                  class="inline-flex items-center justify-center px-2 py-0.5 rounded-md bg-slate-100 text-slate-700 font-mono font-bold text-xs"
                >
                  {{ acta.cantidadActivos }}
                </span>
                <span v-else class="text-xs text-slate-400">—</span>
              </td>

              <!-- Estado Documental -->
              <td>
                <span
                  class="gp-badge text-[11px] font-bold"
                  :class="claseBadgeEstado(acta.estadoDocumental)"
                >
                  {{ etiquetaEstado(acta.estadoDocumental) }}
                </span>
                <div class="text-[10px] text-slate-500 mt-0.5">
                  {{ acta.estadoDetalleEtiqueta }}
                </div>
              </td>

              <!-- Acciones -->
              <td class="text-right">
                <div class="inline-flex items-center justify-end gap-2 flex-wrap">
                  <button
                    v-if="acta.tienePdfFirmado"
                    type="button"
                    data-testid="btn-ver-acta-firmada"
                    @click="abrirVisorPdf(acta, 'FIRMADO')"
                    class="gp-btn gp-btn-primary text-[11px] font-bold py-1.5 px-3 flex items-center gap-1.5"
                  >
                    <FileCheck2 class="w-3.5 h-3.5" />
                    <span>Ver Acta Firmada</span>
                  </button>

                  <button
                    v-if="acta.tienePdfOficial"
                    type="button"
                    data-testid="btn-ver-acta-oficial"
                    @click="abrirVisorPdf(acta, 'OFICIAL')"
                    class="gp-btn gp-btn-secondary text-[11px] font-bold py-1.5 px-3 flex items-center gap-1.5"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>Ver Acta Oficial</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="actasFiltradas.length > 0" class="px-4 py-3 border-t border-slate-100">
        <BasePagination
          :total-items="actasFiltradas.length"
          :total-pages="totalPaginas"
          :current-page="paginaActual"
          :page-size="tamanoPagina"
          item-label="actas"
          @update:current-page="paginaActual = $event"
          @update:page-size="tamanoPagina = $event; paginaActual = 1"
        />
      </div>
    </div>

    <!-- Visor Modal Integrado de PDF -->
    <div
      v-if="modalVisorAbierto"
      data-testid="modal-visor-pdf"
      class="fixed inset-0 z-50 bg-slate-900/70 backdrop-blur-xs flex items-center justify-center p-2 sm:p-6"
    >
      <div class="bg-white rounded-2xl shadow-2xl border border-slate-200 w-[95vw] sm:w-full max-w-6xl max-h-[92dvh] flex flex-col overflow-hidden">
        <!-- Cabecera del Modal -->
        <div class="px-5 py-3.5 bg-slate-900 text-white flex flex-col sm:flex-row sm:items-center justify-between gap-3 shrink-0">
          <div class="min-w-0">
            <div class="flex items-center gap-2 flex-wrap">
              <span class="font-mono font-black text-sm truncate" data-testid="visor-codigo-acta">
                {{ actaEnVisor?.codigoActa }}
              </span>
              <span class="px-2 py-0.5 rounded-md text-[10px] font-bold bg-white/15 text-white">
                {{ actaEnVisor?.tipoActoEtiqueta }}
              </span>
              <span
                data-testid="visor-badge-variante"
                class="px-2.5 py-0.5 rounded-full text-[10px] font-black uppercase tracking-wide"
                :class="varianteVisor === 'FIRMADO'
                  ? 'bg-emerald-500/25 text-emerald-200 border border-emerald-400/40'
                  : 'bg-sky-500/25 text-sky-200 border border-sky-400/40'"
              >
                {{ varianteVisor === 'FIRMADO' ? 'PDF FIRMADO / SELLADO' : 'ACTA OFICIAL DEL SISTEMA' }}
              </span>
            </div>
            <p class="text-[11px] text-slate-300 mt-0.5 truncate">
              {{ actaEnVisor?.nombreUnidadEducativa }} &bull; {{ actaEnVisor?.responsableResumen }}
            </p>
          </div>

          <div class="flex items-center gap-2 flex-wrap">
            <!-- Selector rápido si tiene ambos PDFs -->
            <div
              v-if="actaEnVisor?.tienePdfFirmado && actaEnVisor?.tienePdfOficial"
              class="inline-flex rounded-lg bg-slate-800 p-0.5 border border-slate-700"
            >
              <button
                type="button"
                data-testid="visor-tab-firmado"
                @click="cambiarVarianteVisor('FIRMADO')"
                class="px-2.5 py-1 rounded-md text-[11px] font-bold transition-colors"
                :class="varianteVisor === 'FIRMADO' ? 'bg-emerald-600 text-white' : 'text-slate-300 hover:text-white'"
              >
                Firmado
              </button>
              <button
                type="button"
                data-testid="visor-tab-oficial"
                @click="cambiarVarianteVisor('OFICIAL')"
                class="px-2.5 py-1 rounded-md text-[11px] font-bold transition-colors"
                :class="varianteVisor === 'OFICIAL' ? 'bg-sky-600 text-white' : 'text-slate-300 hover:text-white'"
              >
                Oficial
              </button>
            </div>

            <button
              type="button"
              data-testid="visor-btn-descargar"
              @click="descargarPdfActual"
              :disabled="!pdfBlobUrl || cargandoPdf"
              class="px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 disabled:opacity-50 text-white text-xs font-bold flex items-center gap-1.5"
            >
              <Download class="w-3.5 h-3.5" />
              <span>Descargar PDF</span>
            </button>

            <button
              type="button"
              data-testid="visor-btn-nueva-pestana"
              @click="abrirEnNuevaPestana"
              :disabled="!pdfBlobUrl || cargandoPdf"
              class="px-3 py-1.5 rounded-lg bg-slate-700 hover:bg-slate-600 disabled:opacity-50 text-white text-xs font-bold flex items-center gap-1.5"
            >
              <ExternalLink class="w-3.5 h-3.5" />
              <span>Abrir en nueva pestaña</span>
            </button>

            <button
              type="button"
              data-testid="visor-btn-cerrar"
              @click="cerrarVisorPdf"
              class="p-1.5 rounded-lg bg-slate-800 hover:bg-rose-600 text-slate-200 hover:text-white transition-colors"
              title="Cerrar visor"
            >
              <X class="w-4 h-4" />
            </button>
          </div>
        </div>

        <!-- Nota orientativa para navegadores móviles (< 640px) -->
        <div
          data-testid="visor-nota-movil-pdf"
          class="sm:hidden px-4 py-2 bg-sky-50 border-b border-sky-200 text-[11px] text-sky-900 flex items-center justify-between gap-2"
        >
          <span>Si tu navegador móvil no previsualiza el PDF, usa <strong>Abrir en nueva pestaña</strong> o <strong>Descargar PDF</strong>.</span>
        </div>

        <!-- Cuerpo del Visor -->
        <div class="h-[65dvh] sm:h-[75dvh] bg-slate-100 relative overflow-hidden">
          <div v-if="cargandoPdf" class="absolute inset-0 flex flex-col items-center justify-center text-slate-500 gap-2">
            <RefreshCw class="w-7 h-7 animate-spin text-sky-600" />
            <p class="text-xs font-semibold">Cargando documento PDF...</p>
          </div>

          <div v-else-if="errorPdf" class="absolute inset-0 flex flex-col items-center justify-center text-rose-600 p-6 text-center gap-2">
            <AlertTriangle class="w-8 h-8" />
            <p class="text-sm font-bold">No se pudo cargar el documento PDF</p>
            <p class="text-xs text-slate-600 max-w-md">{{ errorPdf }}</p>
          </div>

          <iframe
            v-else-if="pdfBlobUrl"
            data-testid="visor-pdf-iframe"
            :src="pdfBlobUrl"
            class="w-full h-full border-0"
            title="Visor de Acta PDF"
          ></iframe>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import {
  FolderArchive,
  RefreshCw,
  FileStack,
  CheckCircle2,
  Clock,
  AlertTriangle,
  Search,
  FileCheck2,
  FileText,
  Download,
  ExternalLink,
  X
} from 'lucide-vue-next'
import archivoActasService from '@/services/archivoActasService'
import infraestructuraService from '@/services/infraestructuraService'
import SearchableSelect from '@/components/common/SearchableSelect.vue'
import BasePagination from '@/components/common/BasePagination.vue'
import { notifyError } from '@/utils/notify'

const cargando = ref(false)
const errorCarga = ref('')
const resumen = ref({
  totalActas: 0,
  totalSelladasRespaldadas: 0,
  totalPendientesFirmaRevision: 0,
  totalObservadas: 0,
  conteoPorTipo: {},
  actas: []
})
const unidadesEducativas = ref([])

// Filtros
const filtroTipoActo = ref('TODOS')
const filtroEstado = ref('TODOS')
const filtroIdUe = ref('')
const filtroGestion = ref('TODAS')
const busquedaTexto = ref('')

// Paginación
const paginaActual = ref(1)
const tamanoPagina = ref(15)

// Visor PDF Modal
const modalVisorAbierto = ref(false)
const actaEnVisor = ref(null)
const varianteVisor = ref('FIRMADO')
const cargandoPdf = ref(false)
const errorPdf = ref('')
const pdfBlobUrl = ref('')

const chipsTipoActo = computed(() => {
  const conteos = resumen.value.conteoPorTipo || {}
  return [
    { value: 'TODOS', label: 'Todas', count: resumen.value.totalActas || 0 },
    { value: 'DOTACION', label: 'Dotaciones', count: conteos.DOTACION || 0 },
    { value: 'RELEVO_CUSTODIA', label: 'Relevos', count: conteos.RELEVO_CUSTODIA || 0 },
    { value: 'TRANSFERENCIA_UE', label: 'Transferencias entre U.E.', count: conteos.TRANSFERENCIA_UE || 0 },
    { value: 'BAJA_PATRIMONIAL', label: 'Bajas', count: conteos.BAJA_PATRIMONIAL || 0 },
    { value: 'DECLARACION_JURADA', label: 'Declaraciones Juradas', count: conteos.DECLARACION_JURADA || 0 },
    { value: 'INCORPORACION', label: 'Incorporaciones', count: conteos.INCORPORACION || 0 }
  ]
})

const opcionesUnidades = computed(() => [
  { value: '', label: 'Todas las Unidades Educativas' },
  ...(unidadesEducativas.value || []).map(ue => ({
    value: String(ue.idUe),
    label: `${ue.nombreColegio}${ue.codigoSieAcademico ? ` (SIE ${ue.codigoSieAcademico})` : ''}`
  }))
])

const opcionesGestiones = computed(() => {
  const set = new Set([new Date().getFullYear()])
  for (const a of resumen.value.actas || []) {
    if (a.gestion) set.add(Number(a.gestion))
  }
  return Array.from(set).sort((a, b) => b - a)
})

const tieneFiltrosActivos = computed(() =>
  filtroTipoActo.value !== 'TODOS'
  || filtroEstado.value !== 'TODOS'
  || Boolean(filtroIdUe.value)
  || filtroGestion.value !== 'TODAS'
  || Boolean(busquedaTexto.value.trim())
)

const actasFiltradas = computed(() => {
  const q = busquedaTexto.value.trim().toLowerCase()
  const ueIdNum = filtroIdUe.value ? Number(filtroIdUe.value) : null
  const gestionNum = filtroGestion.value !== 'TODAS' ? Number(filtroGestion.value) : null

  return (resumen.value.actas || []).filter(a => {
    if (filtroTipoActo.value !== 'TODOS' && a.tipoActo !== filtroTipoActo.value) return false
    if (filtroEstado.value !== 'TODOS' && a.estadoDocumental !== filtroEstado.value) return false
    if (ueIdNum !== null) {
      const matchUe = Number(a.idUe) === ueIdNum
        || Number(a.idUeOrigen) === ueIdNum
        || Number(a.idUeDestino) === ueIdNum
      if (!matchUe) return false
    }
    if (gestionNum !== null && Number(a.gestion) !== gestionNum) return false
    if (q) {
      const haystack = [
        a.codigoActa,
        a.nombreUnidadEducativa,
        a.responsableResumen,
        a.tipoActoEtiqueta,
        a.estadoDetalleEtiqueta
      ]
        .filter(Boolean)
        .join(' ')
        .toLowerCase()
      if (!haystack.includes(q)) return false
    }
    return true
  })
})

const totalPaginas = computed(() => Math.max(1, Math.ceil(actasFiltradas.value.length / tamanoPagina.value)))

const actasPaginadas = computed(() => {
  const inicio = (paginaActual.value - 1) * tamanoPagina.value
  return actasFiltradas.value.slice(inicio, inicio + tamanoPagina.value)
})

watch([filtroTipoActo, filtroEstado, filtroIdUe, filtroGestion, busquedaTexto], () => {
  paginaActual.value = 1
})

function seleccionarEstadoKpi(estado) {
  filtroEstado.value = estado
}

function limpiarFiltros() {
  filtroTipoActo.value = 'TODOS'
  filtroEstado.value = 'TODOS'
  filtroIdUe.value = ''
  filtroGestion.value = 'TODAS'
  busquedaTexto.value = ''
  paginaActual.value = 1
}

function claseBadgeTipo(tipo) {
  switch (tipo) {
    case 'DOTACION':
      return 'bg-sky-50 text-sky-800 border-sky-200'
    case 'RELEVO_CUSTODIA':
      return 'bg-indigo-50 text-indigo-800 border-indigo-200'
    case 'TRANSFERENCIA_UE':
      return 'bg-violet-50 text-violet-800 border-violet-200'
    case 'BAJA_PATRIMONIAL':
      return 'bg-rose-50 text-rose-800 border-rose-200'
    case 'DECLARACION_JURADA':
      return 'bg-emerald-50 text-emerald-800 border-emerald-200'
    case 'INCORPORACION':
      return 'bg-amber-50 text-amber-800 border-amber-200'
    default:
      return 'bg-slate-100 text-slate-700 border-slate-200'
  }
}

function claseBadgeEstado(estado) {
  if (estado === 'SELLADA_RESPALDADA') return 'gp-badge-success'
  if (estado === 'OBSERVADA') return 'gp-badge-danger'
  return 'gp-badge-warning'
}

function etiquetaEstado(estado) {
  if (estado === 'SELLADA_RESPALDADA') return 'Sellada / Respaldada'
  if (estado === 'OBSERVADA') return 'Observada'
  return 'Pendiente Firma / Revisión'
}

function formatearFecha(iso) {
  if (!iso) return 'Sin fecha'
  try {
    const d = new Date(iso)
    return d.toLocaleDateString('es-BO', { day: '2-digit', month: '2-digit', year: 'numeric' })
  } catch {
    return String(iso)
  }
}

async function cargarArchivo() {
  cargando.value = true
  errorCarga.value = ''
  try {
    const data = await archivoActasService.listarArchivoActas()
    resumen.value = {
      totalActas: data?.totalActas ?? 0,
      totalSelladasRespaldadas: data?.totalSelladasRespaldadas ?? 0,
      totalPendientesFirmaRevision: data?.totalPendientesFirmaRevision ?? 0,
      totalObservadas: data?.totalObservadas ?? 0,
      conteoPorTipo: data?.conteoPorTipo || {},
      actas: Array.isArray(data?.actas) ? data.actas : []
    }
  } catch (err) {
    const msg = err?.response?.data?.mensaje || 'No se pudo cargar el Archivo Central de Actas.'
    errorCarga.value = msg
    notifyError(msg)
  } finally {
    cargando.value = false
  }
}

async function cargarUnidades() {
  try {
    const data = await infraestructuraService.listarTodasUnidades()
    unidadesEducativas.value = Array.isArray(data) ? data : []
  } catch {
    unidadesEducativas.value = []
  }
}

function liberarBlobUrl() {
  if (pdfBlobUrl.value && typeof URL !== 'undefined' && typeof URL.revokeObjectURL === 'function') {
    URL.revokeObjectURL(pdfBlobUrl.value)
  }
  pdfBlobUrl.value = ''
}

async function abrirVisorPdf(acta, variante = 'FIRMADO') {
  actaEnVisor.value = acta
  varianteVisor.value = variante
  modalVisorAbierto.value = true
  await cargarPdfEnVisor()
}

async function cambiarVarianteVisor(nuevaVariante) {
  if (varianteVisor.value === nuevaVariante || !actaEnVisor.value) return
  varianteVisor.value = nuevaVariante
  await cargarPdfEnVisor()
}

async function cargarPdfEnVisor() {
  if (!actaEnVisor.value) return
  liberarBlobUrl()
  cargandoPdf.value = true
  errorPdf.value = ''
  try {
    const blob = await archivoActasService.obtenerBlobPdfActa(
      actaEnVisor.value.tipoActo,
      actaEnVisor.value.idRegistro,
      varianteVisor.value
    )
    const pdfBlob = blob instanceof Blob ? blob : new Blob([blob], { type: 'application/pdf' })
    pdfBlobUrl.value = URL.createObjectURL(pdfBlob)
  } catch (err) {
    const msg = err?.response?.data?.mensaje || 'El documento PDF solicitado no está disponible.'
    errorPdf.value = msg
    notifyError(msg)
  } finally {
    cargandoPdf.value = false
  }
}

function descargarPdfActual() {
  if (!pdfBlobUrl.value || !actaEnVisor.value) return
  const link = document.createElement('a')
  link.href = pdfBlobUrl.value
  const sufijo = varianteVisor.value === 'FIRMADO' ? '-firmado' : ''
  link.download = `${actaEnVisor.value.codigoActa || 'acta'}${sufijo}.pdf`
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
}

function abrirEnNuevaPestana() {
  if (!pdfBlobUrl.value) return
  window.open(pdfBlobUrl.value, '_blank', 'noopener')
}

function cerrarVisorPdf() {
  modalVisorAbierto.value = false
  actaEnVisor.value = null
  errorPdf.value = ''
  liberarBlobUrl()
}

onMounted(() => {
  cargarArchivo()
  cargarUnidades()
})

onBeforeUnmount(() => {
  liberarBlobUrl()
})
</script>
