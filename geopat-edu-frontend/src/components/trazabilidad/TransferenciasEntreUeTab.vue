<template>
  <div data-testid="panel-transferencias-ue" class="space-y-5">
    <!-- Encabezado y botón exclusivo UBM -->
    <div class="bg-white border border-slate-200 rounded-2xl p-5 shadow-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div>
        <div class="flex items-center gap-2 flex-wrap">
          <span class="gp-badge gp-badge-info">
            <ArrowLeftRight class="w-3.5 h-3.5" />
            Transferencias Parciales entre Unidades Educativas
          </span>
          <span v-if="esInspector" class="gp-badge gp-badge-neutral">
            Solo consulta (Inspector)
          </span>
        </div>
        <h3 class="text-base font-black text-slate-900 mt-1.5">
          Registro de Transferencias de Custodia entre U.E.
        </h3>
        <p class="text-xs text-slate-600 mt-0.5">
          Ejecución directa por la UBM con acta oficial PDF de 3 firmas y respaldo documental cargado por cualquiera de los dos Directores involucrados o por la UBM.
        </p>
      </div>

      <div class="flex items-center gap-2 shrink-0">
        <button
          type="button"
          @click="cargarTransferencias"
          :disabled="cargando"
          class="gp-btn gp-btn-secondary text-xs"
        >
          <RefreshCw class="w-3.5 h-3.5" :class="{ 'animate-spin': cargando }" />
          <span>Actualizar</span>
        </button>

        <button
          v-if="esAdminUbm"
          type="button"
          data-testid="btn-nueva-transferencia"
          @click="abrirModalNuevaTransferencia()"
          class="gp-btn gp-btn-primary text-xs font-bold"
        >
          <Plus class="w-4 h-4" />
          <span>+ Nueva Transferencia entre U.E.</span>
        </button>
      </div>
    </div>

    <!-- Banner de éxito tras crear transferencia con descarga directa del Acta PDF -->
    <div
      v-if="ultimaCreada"
      data-testid="banner-transferencia-creada"
      class="bg-emerald-50 border border-emerald-300 rounded-2xl p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
    >
      <div class="text-xs text-emerald-900">
        <p class="font-black text-sm">
          Transferencia {{ ultimaCreada.codigoActa }} ejecutada correctamente ({{ ultimaCreada.totalActivos }} bienes).
        </p>
        <p class="mt-0.5 text-emerald-800">
          {{ ultimaCreada.nombreUeOrigen }} → {{ ultimaCreada.nombreUeDestino }} ({{ ultimaCreada.nombreAmbienteDestino }}).
          Descargue ahora el Acta Oficial PDF para recabar las firmas.
        </p>
      </div>
      <div class="flex items-center gap-2 shrink-0">
        <button
          type="button"
          @click="descargarActaOficial(ultimaCreada)"
          class="gp-btn gp-btn-success text-xs font-bold"
        >
          <Download class="w-3.5 h-3.5" />
          <span>Descargar Acta PDF</span>
        </button>
        <button
          type="button"
          @click="ultimaCreada = null"
          class="text-emerald-700 hover:text-emerald-950 p-1"
          title="Cerrar aviso"
        >
          <X class="w-4 h-4" />
        </button>
      </div>
    </div>

    <!-- Mini-KPIs -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4">
      <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm">
        <span class="text-[11px] uppercase tracking-wider font-semibold text-slate-500">Total Transferencias</span>
        <div class="text-2xl font-black text-slate-900 mt-1">{{ kpis.total }}</div>
      </div>
      <div class="bg-white border border-amber-200 rounded-2xl p-4 shadow-sm">
        <span class="text-[11px] uppercase tracking-wider font-semibold text-amber-700">Pendientes de Acta Firmada</span>
        <div class="text-2xl font-black text-amber-700 mt-1">{{ kpis.pendientes }}</div>
      </div>
      <div class="bg-white border border-emerald-200 rounded-2xl p-4 shadow-sm">
        <span class="text-[11px] uppercase tracking-wider font-semibold text-emerald-700">Respaldadas con PDF Firmado</span>
        <div class="text-2xl font-black text-emerald-700 mt-1">{{ kpis.respaldadas }}</div>
      </div>
    </div>

    <!-- Filtros -->
    <div class="bg-white border border-slate-200 rounded-2xl p-4 shadow-sm grid grid-cols-1 md:grid-cols-3 gap-3 items-end">
      <div>
        <label class="block text-[11px] font-bold text-slate-600 mb-1">Estado Documental</label>
        <select
          v-model="filtroEstado"
          data-testid="filtro-estado-transferencia"
          class="gp-select text-xs w-full"
        >
          <option value="TODAS">Todas</option>
          <option value="PENDIENTE_FIRMA">Pendiente de Firma</option>
          <option value="RESPALDADA">Respaldada</option>
        </select>
      </div>

      <div class="md:col-span-2">
        <label class="block text-[11px] font-bold text-slate-600 mb-1">Buscar por código de acta, colegio o código de bien</label>
        <div class="relative">
          <Search class="w-3.5 h-3.5 text-slate-400 absolute left-3 top-2.5" />
          <input
            v-model.trim="filtroBusqueda"
            data-testid="filtro-busqueda-transferencia"
            type="text"
            placeholder="Ej. TRF-2026-0001, U.E. Bolívar o 100000000000017..."
            class="gp-input text-xs pl-8 w-full"
          />
        </div>
      </div>
    </div>

    <!-- Error de carga -->
    <div v-if="errorCarga" class="bg-rose-50 border border-rose-200 text-rose-800 text-xs rounded-xl p-3">
      {{ errorCarga }}
    </div>

    <!-- Tabla Paginada de Transferencias -->
    <div class="gp-table-container bg-white border border-slate-200 rounded-2xl shadow-sm overflow-hidden">
      <div class="overflow-x-auto">
        <table data-testid="tabla-transferencias-ue" class="gp-table text-xs w-full">
          <thead>
            <tr>
              <th>Código / Fecha</th>
              <th>Origen → Destino</th>
              <th>Activos</th>
              <th>Estado Documental</th>
              <th class="text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-if="cargando">
              <td colspan="5" class="text-center py-8 text-slate-400">
                Cargando transferencias de custodia...
              </td>
            </tr>
            <tr v-else-if="transferenciasFiltradas.length === 0">
              <td colspan="5" class="text-center py-8 text-slate-400">
                No existen transferencias entre Unidades Educativas con los filtros actuales.
              </td>
            </tr>
            <tr v-for="t in transferenciasPaginadas" :key="t.idTransferencia">
              <!-- Código / Fecha -->
              <td class="whitespace-nowrap">
                <div class="font-mono font-black text-slate-900">{{ t.codigoActa }}</div>
                <div class="text-[11px] text-slate-500">{{ formatearFecha(t.fechaCreacion) }}</div>
              </td>

              <!-- Origen -> Destino -->
              <td>
                <div class="flex items-center gap-1.5 flex-wrap">
                  <span class="font-semibold text-slate-800">{{ t.nombreUeOrigen }}</span>
                  <span class="text-slate-400 font-bold">→</span>
                  <span class="font-bold text-sky-900">{{ t.nombreUeDestino }}</span>
                  <span
                    v-if="t.rolMiUe === 'ORIGEN'"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-amber-100 text-amber-800 border border-amber-200"
                  >
                    Entregado
                  </span>
                  <span
                    v-else-if="t.rolMiUe === 'DESTINO'"
                    class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sky-100 text-sky-800 border border-sky-200"
                  >
                    Recibido
                  </span>
                </div>
                <div class="text-[11px] text-slate-500 mt-0.5">
                  Ambiente destino: <strong class="text-slate-700">{{ t.nombreAmbienteDestino }}</strong> &bull;
                  Motivo: {{ t.motivo }}
                </div>
              </td>

              <!-- Activos -->
              <td class="whitespace-nowrap">
                <div class="flex items-center gap-2">
                  <span class="px-2 py-0.5 rounded-full bg-slate-100 text-slate-800 font-bold">
                    {{ t.totalActivos }} bien(es)
                  </span>
                  <button
                    type="button"
                    @click="verBienesTransferencia(t)"
                    class="text-sky-700 hover:text-sky-900 underline font-semibold text-[11px]"
                  >
                    Ver bienes
                  </button>
                </div>
              </td>

              <!-- Estado Documental -->
              <td>
                <span
                  class="inline-flex px-2.5 py-0.5 rounded-full text-[10px] font-bold border"
                  :class="t.estadoActa === 'RESPALDADA'
                    ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                    : 'bg-amber-50 text-amber-800 border-amber-200'"
                >
                  {{ t.estadoActa === 'RESPALDADA' ? 'Respaldada' : 'Pendiente de Firma' }}
                </span>
                <div v-if="t.estadoActa === 'RESPALDADA' && t.nombreUsuarioSubioActa" class="text-[10px] text-slate-500 mt-1">
                  Subido por {{ t.nombreUsuarioSubioActa }} ({{ formatearFecha(t.fechaSubidaActa) }})
                </div>
              </td>

              <!-- Acciones -->
              <td class="text-right whitespace-nowrap">
                <div class="inline-flex items-center gap-1.5 flex-wrap justify-end">
                  <button
                    type="button"
                    data-testid="btn-descargar-acta-pdf"
                    @click="descargarActaOficial(t)"
                    class="gp-btn gp-btn-secondary text-[11px] py-1 px-2.5"
                    title="Descargar Acta Oficial PDF para firmas"
                  >
                    <Download class="w-3.5 h-3.5" />
                    <span>Descargar Acta PDF</span>
                  </button>

                  <button
                    v-if="puedeSubirActa(t)"
                    type="button"
                    data-testid="btn-subir-acta-firmada"
                    @click="abrirSelectorArchivo(t)"
                    :disabled="subiendoId === t.idTransferencia"
                    class="gp-btn gp-btn-primary text-[11px] py-1 px-2.5"
                  >
                    <Upload class="w-3.5 h-3.5" />
                    <span>{{ t.estadoActa === 'RESPALDADA' ? 'Reemplazar Acta' : 'Subir Acta Firmada (PDF)' }}</span>
                  </button>

                  <button
                    v-if="t.estadoActa === 'RESPALDADA'"
                    type="button"
                    data-testid="btn-ver-acta-firmada"
                    @click="descargarActaFirmada(t)"
                    class="gp-btn gp-btn-success text-[11px] py-1 px-2.5"
                  >
                    <FileText class="w-3.5 h-3.5" />
                    <span>Ver Acta Firmada</span>
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <BasePagination
        :current-page="paginaActual"
        :total-pages="totalPaginas"
        :total-items="totalItemsPag"
        :page-size="tamanoPagina"
        item-label="transferencias"
        @update:current-page="irAPagina"
        @update:page-size="cambiarTamano"
      />
    </div>

    <!-- Input file oculto para subir PDF firmado -->
    <input
      ref="inputArchivoPdfRef"
      type="file"
      accept="application/pdf,.pdf"
      class="hidden"
      @change="onArchivoPdfSeleccionado"
    />

    <!-- ================================================================ -->
    <!-- MODAL NUEVA TRANSFERENCIA ENTRE U.E. (EXCLUSIVO ROL 1 UBM)       -->
    <!-- ================================================================ -->
    <div
      v-if="mostrarModalNueva"
      data-testid="modal-nueva-transferencia"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
    >
      <div class="bg-white border border-slate-200 max-w-3xl w-full max-h-[90vh] flex flex-col overflow-hidden shadow-2xl rounded-2xl text-slate-800">
        <!-- Header fijo -->
        <div class="flex items-center justify-between px-6 py-4 border-b border-slate-200 shrink-0 bg-white">
          <div>
            <h3 class="font-black text-base text-slate-900">
              Nueva Transferencia Parcial de Custodia entre U.E.
            </h3>
            <p class="text-xs text-slate-500">
              Ejecución directa UBM. Los bienes seleccionados pasarán inmediatamente a la custodia de la U.E. destino y se generará el Acta Oficial PDF.
            </p>
          </div>
          <button type="button" @click="cerrarModalNueva" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <!-- Cuerpo scrolleable -->
        <div class="p-6 overflow-y-auto flex-1 space-y-5 text-xs">
          <div v-if="errorModal" class="p-3 rounded-xl bg-rose-50 border border-rose-200 text-rose-800 font-medium">
            {{ errorModal }}
          </div>

          <!-- 1. U.E. de Origen -->
          <div class="space-y-2">
            <label class="block font-bold text-slate-800">1. Unidad Educativa de Origen *</label>
            <select
              v-model.number="form.idUeOrigen"
              data-testid="select-ue-origen"
              @change="onCambioUeOrigen"
              class="gp-select text-xs w-full"
            >
              <option :value="null">— Seleccione Unidad Educativa de Origen —</option>
              <option v-for="ue in unidadesEducativas" :key="ue.idUe" :value="ue.idUe">
                {{ ue.nombreColegio }}
              </option>
            </select>
            <div v-if="ueOrigenSeleccionada" class="text-[11px] text-slate-600 bg-slate-50 border border-slate-200 rounded-lg px-3 py-2">
              Director Custodio Origen:
              <strong class="text-slate-900">
                {{ ueOrigenSeleccionada.nombreDirectorTitular || (ueOrigenSeleccionada.usuarioDirectorTitularActual ? 'Titular #' + ueOrigenSeleccionada.usuarioDirectorTitularActual : 'Dirección Vacante / Sin Titular') }}
              </strong>
            </div>
          </div>

          <!-- 2. Selección múltiple de activos elegibles -->
          <div class="space-y-2">
            <div class="flex items-center justify-between gap-2 flex-wrap">
              <label class="font-bold text-slate-800">2. Seleccione los Bienes a Transferir *</label>
              <span
                data-testid="contador-activos-seleccionados"
                class="px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-sky-100 text-sky-800 border border-sky-200"
              >
                {{ form.activosIds.length }} bienes seleccionados
              </span>
            </div>

            <input
              v-model.trim="busquedaActivosModal"
              data-testid="buscador-activos-modal"
              type="text"
              placeholder="Buscar por código 15 dígitos o nombre del bien..."
              class="gp-input text-xs w-full"
              :disabled="!form.idUeOrigen"
            />

            <div class="border border-slate-200 rounded-xl max-h-52 overflow-y-auto divide-y divide-slate-100 bg-slate-50/40">
              <div v-if="!form.idUeOrigen" class="p-4 text-center text-slate-400">
                Seleccione primero la Unidad Educativa de Origen para cargar sus activos elegibles.
              </div>
              <div v-else-if="cargandoActivosOrigen" class="p-4 text-center text-slate-400">
                Cargando bienes vigentes de la U.E. origen...
              </div>
              <div v-else-if="activosOrigenFiltrados.length === 0" class="p-4 text-center text-slate-400">
                No se encontraron activos elegibles (se excluyen bienes dados de baja o congelados en trámite de baja).
              </div>
              <label
                v-for="act in activosOrigenFiltrados"
                :key="act.idActivo"
                class="flex items-start gap-3 px-3 py-2.5 hover:bg-sky-50/60 cursor-pointer"
              >
                <input
                  type="checkbox"
                  :value="act.idActivo"
                  v-model="form.activosIds"
                  class="mt-0.5 rounded border-slate-300 text-sky-600 focus:ring-sky-500"
                />
                <div class="flex-1 min-w-0">
                  <div class="flex items-center gap-2 flex-wrap">
                    <span class="font-mono font-bold text-slate-900">{{ act.codigoPatrimonial }}</span>
                    <span class="font-semibold text-slate-800">{{ act.nombreBien || act.catalogoBien?.nombreBien || 'Bien Mueble' }}</span>
                  </div>
                  <div class="text-[11px] text-slate-500 truncate">
                    Ambiente actual: {{ act.nombreAmbiente || act.ambiente?.nombreAmbiente || '-' }} &bull;
                    Estado: {{ act.nombreEstadoFisico || formatearEstadoFisico(act.estadoFisico) }}
                  </div>
                </div>
              </label>
            </div>
          </div>

          <!-- 3. U.E. de Destino y Ambiente Destino -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div class="space-y-2">
              <label class="block font-bold text-slate-800">3. Unidad Educativa de Destino *</label>
              <select
                v-model.number="form.idUeDestino"
                data-testid="select-ue-destino"
                @change="onCambioUeDestino"
                class="gp-select text-xs w-full"
              >
                <option :value="null">— Seleccione Unidad Educativa de Destino —</option>
                <option
                  v-for="ue in unidadesEducativas"
                  :key="ue.idUe"
                  :value="ue.idUe"
                  :disabled="ue.idUe === form.idUeOrigen"
                >
                  {{ ue.nombreColegio }}
                </option>
              </select>

              <div
                v-if="ueDestinoSeleccionada"
                class="text-[11px] rounded-lg px-3 py-2 border"
                :class="ueDestinoTieneTitular
                  ? 'bg-emerald-50 border-emerald-200 text-emerald-900'
                  : 'bg-rose-50 border-rose-200 text-rose-800 font-semibold'"
              >
                <span v-if="ueDestinoTieneTitular">
                  Director Titular Receptor: <strong>{{ ueDestinoSeleccionada.nombreDirectorTitular || ('Titular #' + ueDestinoSeleccionada.usuarioDirectorTitularActual) }}</strong>
                </span>
                <span v-else>
                  Atención: Esta U.E. no tiene Director Titular activo asignado y no puede recibir transferencias.
                </span>
              </div>
            </div>

            <div class="space-y-2">
              <label class="block font-bold text-slate-800">4. Ambiente Destino *</label>
              <select
                v-model.number="form.idAmbienteDestino"
                data-testid="select-ambiente-destino"
                class="gp-select text-xs w-full"
                :disabled="!form.idUeDestino || cargandoAmbientesDestino"
              >
                <option :value="null">— Seleccione Ambiente Destino —</option>
                <option v-for="amb in ambientesDestino" :key="amb.idAmbiente" :value="amb.idAmbiente">
                  {{ amb.nombreAmbiente }}
                </option>
              </select>
            </div>
          </div>

          <!-- 5. Motivo -->
          <div class="space-y-1.5">
            <label class="block font-bold text-slate-800">5. Motivo / Respaldo Administrativo *</label>
            <textarea
              v-model.trim="form.motivo"
              data-testid="textarea-motivo-transferencia"
              rows="3"
              placeholder="Ej. Reasignación por excedente de mobiliario escolar según Informe Técnico UBM-2026-042..."
              class="gp-input text-xs w-full resize-none"
            ></textarea>
          </div>
        </div>

        <!-- Pie fijo -->
        <div
          data-testid="footer-modal-nueva-transferencia"
          class="flex items-center justify-end gap-2 px-6 py-3.5 border-t border-slate-200 shrink-0 bg-white"
        >
          <button
            type="button"
            @click="cerrarModalNueva"
            class="gp-btn gp-btn-secondary text-xs"
          >
            Cancelar
          </button>
          <button
            type="button"
            data-testid="btn-confirmar-transferencia"
            @click="confirmarNuevaTransferencia"
            :disabled="guardando || !formularioValido"
            class="gp-btn gp-btn-primary text-xs font-bold"
          >
            <RefreshCw v-if="guardando" class="w-3.5 h-3.5 animate-spin" />
            <span>Confirmar Transferencia ({{ form.activosIds.length }})</span>
          </button>
        </div>
      </div>
    </div>

    <!-- ================================================================ -->
    <!-- MODAL DETALLE DE BIENES DE UNA TRANSFERENCIA                     -->
    <!-- ================================================================ -->
    <div
      v-if="transferenciaDetalle"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm"
    >
      <div class="bg-white border border-slate-200 max-w-2xl w-full max-h-[85vh] flex flex-col overflow-hidden shadow-2xl rounded-2xl text-slate-800">
        <div class="flex items-center justify-between px-5 py-4 border-b border-slate-200 shrink-0 bg-white">
          <div>
            <h4 class="font-black text-sm text-slate-900">
              Bienes Transferidos — {{ transferenciaDetalle.codigoActa }}
            </h4>
            <p class="text-[11px] text-slate-500">
              {{ transferenciaDetalle.nombreUeOrigen }} → {{ transferenciaDetalle.nombreUeDestino }} ({{ transferenciaDetalle.nombreAmbienteDestino }})
            </p>
          </div>
          <button type="button" @click="transferenciaDetalle = null" class="text-slate-400 hover:text-slate-700">
            <X class="w-5 h-5" />
          </button>
        </div>

        <div class="p-5 overflow-y-auto flex-1">
          <table class="gp-table text-xs w-full">
            <thead>
              <tr>
                <th>Código 15 díg.</th>
                <th>Bien</th>
                <th>Categoría</th>
                <th>Estado Físico</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="a in (transferenciaDetalle.activos || [])" :key="a.idActivo">
                <td class="font-mono font-bold text-slate-900">{{ a.codigoPatrimonial }}</td>
                <td>
                  <div class="font-semibold text-slate-800">{{ a.nombreBien }}</div>
                  <div v-if="a.descripcion" class="text-[11px] text-slate-500">{{ a.descripcion }}</div>
                </td>
                <td>{{ a.nombreCategoria || '-' }}</td>
                <td>{{ a.nombreEstadoFisico || formatearEstadoFisico(a.estadoFisico) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="flex items-center justify-end gap-2 px-5 py-3 border-t border-slate-200 shrink-0 bg-white">
          <button type="button" @click="transferenciaDetalle = null" class="gp-btn gp-btn-secondary text-xs">
            Cerrar
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import {
  ArrowLeftRight,
  Plus,
  RefreshCw,
  Download,
  Upload,
  FileText,
  Search,
  X
} from 'lucide-vue-next'
import { useAuthStore } from '@/store/authStore'
import BasePagination from '@/components/common/BasePagination.vue'
import { usePagination } from '@/composables/usePagination'
import transferenciaCustodiaService from '@/services/transferenciaCustodiaService'
import infraestructuraService from '@/services/infraestructuraService'
import { inventarioService } from '@/services/inventarioService'
import { toast, notifyError } from '@/utils/notify'

const props = defineProps({
  preseleccion: {
    type: Object,
    default: null
  }
})

const authStore = useAuthStore()
const esAdminUbm = computed(() => authStore.userRole === 1)
const esInspector = computed(() => authStore.userRole === 2)
const esDirector = computed(() => authStore.userRole === 4)

const cargando = ref(false)
const errorCarga = ref('')
const transferencias = ref([])
const filtroEstado = ref('TODAS')
const filtroBusqueda = ref('')
const ultimaCreada = ref(null)
const transferenciaDetalle = ref(null)

// Subida de PDF firmado
const inputArchivoPdfRef = ref(null)
const transferenciaParaSubida = ref(null)
const subiendoId = ref(null)

// Modal nueva transferencia (UBM)
const mostrarModalNueva = ref(false)
const guardando = ref(false)
const errorModal = ref('')
const unidadesEducativas = ref([])
const activosOrigen = ref([])
const cargandoActivosOrigen = ref(false)
const busquedaActivosModal = ref('')
const ambientesDestino = ref([])
const cargandoAmbientesDestino = ref(false)

const form = ref({
  idUeOrigen: null,
  idUeDestino: null,
  idAmbienteDestino: null,
  motivo: '',
  activosIds: []
})

const kpis = computed(() => {
  const lista = transferencias.value || []
  return {
    total: lista.length,
    pendientes: lista.filter(t => t.estadoActa === 'PENDIENTE_FIRMA').length,
    respaldadas: lista.filter(t => t.estadoActa === 'RESPALDADA').length
  }
})

const transferenciasFiltradas = computed(() => {
  let lista = transferencias.value || []
  if (filtroEstado.value !== 'TODAS') {
    lista = lista.filter(t => t.estadoActa === filtroEstado.value)
  }
  if (filtroBusqueda.value) {
    const q = filtroBusqueda.value.toLowerCase()
    lista = lista.filter(t =>
      (t.codigoActa && t.codigoActa.toLowerCase().includes(q)) ||
      (t.nombreUeOrigen && t.nombreUeOrigen.toLowerCase().includes(q)) ||
      (t.nombreUeDestino && t.nombreUeDestino.toLowerCase().includes(q)) ||
      (t.motivo && t.motivo.toLowerCase().includes(q)) ||
      (Array.isArray(t.activos) && t.activos.some(a =>
        (a.codigoPatrimonial && a.codigoPatrimonial.toLowerCase().includes(q)) ||
        (a.nombreBien && a.nombreBien.toLowerCase().includes(q))
      ))
    )
  }
  return lista
})

const {
  currentPage: paginaActual,
  pageSize: tamanoPagina,
  totalItems: totalItemsPag,
  totalPages: totalPaginas,
  paginatedItems: transferenciasPaginadas,
  goToPage: irAPagina,
  setPageSize: cambiarTamano
} = usePagination(transferenciasFiltradas, { initialPageSize: 20 })

const ueOrigenSeleccionada = computed(() =>
  unidadesEducativas.value.find(u => u.idUe === form.value.idUeOrigen) || null
)

const ueDestinoSeleccionada = computed(() =>
  unidadesEducativas.value.find(u => u.idUe === form.value.idUeDestino) || null
)

const ueDestinoTieneTitular = computed(() => {
  if (!ueDestinoSeleccionada.value) return false
  return Boolean(ueDestinoSeleccionada.value.usuarioDirectorTitularActual || ueDestinoSeleccionada.value.nombreDirectorTitular)
})

const activosOrigenFiltrados = computed(() => {
  const elegibles = (activosOrigen.value || []).filter(a =>
    !a.marcaBaja && a.estadoLegal !== 3 && a.estadoLegal !== 4
  )
  if (!busquedaActivosModal.value) return elegibles
  const q = busquedaActivosModal.value.toLowerCase()
  return elegibles.filter(a =>
    (a.codigoPatrimonial && a.codigoPatrimonial.toLowerCase().includes(q)) ||
    (a.nombreBien && a.nombreBien.toLowerCase().includes(q)) ||
    (a.catalogoBien?.nombreBien && a.catalogoBien.nombreBien.toLowerCase().includes(q))
  )
})

const formularioValido = computed(() =>
  form.value.idUeOrigen &&
  form.value.idUeDestino &&
  form.value.idUeOrigen !== form.value.idUeDestino &&
  form.value.idAmbienteDestino &&
  form.value.activosIds.length > 0 &&
  form.value.motivo.trim().length >= 5
)

function extraerMensajeError(err, fallback) {
  return err?.response?.data?.mensaje || err?.response?.data?.message || err?.message || fallback
}

function puedeSubirActa(t) {
  if (esAdminUbm.value) return true
  if (esDirector.value && t.estadoActa === 'PENDIENTE_FIRMA') return true
  return false
}

async function cargarTransferencias() {
  cargando.value = true
  errorCarga.value = ''
  try {
    const data = await transferenciaCustodiaService.listarTransferencias()
    transferencias.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorCarga.value = extraerMensajeError(err, 'No se pudo cargar el registro de transferencias.')
  } finally {
    cargando.value = false
  }
}

async function cargarUnidadesSiNecesario() {
  if (unidadesEducativas.value.length > 0) return
  try {
    const data = await infraestructuraService.listarTodasUnidades()
    unidadesEducativas.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'No se pudieron cargar las Unidades Educativas.')
  }
}

async function abrirModalNuevaTransferencia(pre = null) {
  errorModal.value = ''
  busquedaActivosModal.value = ''
  form.value = {
    idUeOrigen: pre?.ueOrigen ? Number(pre.ueOrigen) : null,
    idUeDestino: pre?.ueDestino ? Number(pre.ueDestino) : null,
    idAmbienteDestino: null,
    motivo: '',
    activosIds: pre?.activoId ? [Number(pre.activoId)] : []
  }
  mostrarModalNueva.value = true
  await cargarUnidadesSiNecesario()
  if (form.value.idUeOrigen) {
    await onCambioUeOrigen(true)
  }
  if (form.value.idUeDestino) {
    await onCambioUeDestino()
  }
}

function cerrarModalNueva() {
  mostrarModalNueva.value = false
  errorModal.value = ''
}

async function onCambioUeOrigen(mantenerPreseleccion = false) {
  if (!mantenerPreseleccion) {
    form.value.activosIds = []
  }
  activosOrigen.value = []
  if (!form.value.idUeOrigen) return
  cargandoActivosOrigen.value = true
  try {
    const data = await inventarioService.listarActivosPorUnidadEducativa(form.value.idUeOrigen)
    activosOrigen.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'Error al cargar los bienes de la U.E. origen.')
  } finally {
    cargandoActivosOrigen.value = false
  }
}

async function onCambioUeDestino() {
  form.value.idAmbienteDestino = null
  ambientesDestino.value = []
  if (!form.value.idUeDestino) return
  cargandoAmbientesDestino.value = true
  try {
    const data = await infraestructuraService.listarAmbientesPorUnidad(form.value.idUeDestino)
    ambientesDestino.value = Array.isArray(data) ? data : []
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'Error al cargar los ambientes de la U.E. destino.')
  } finally {
    cargandoAmbientesDestino.value = false
  }
}

async function confirmarNuevaTransferencia() {
  errorModal.value = ''
  guardando.value = true
  try {
    const creada = await transferenciaCustodiaService.crearTransferencia({
      idUeOrigen: form.value.idUeOrigen,
      idUeDestino: form.value.idUeDestino,
      idAmbienteDestino: form.value.idAmbienteDestino,
      motivo: form.value.motivo,
      activosIds: form.value.activosIds
    })
    ultimaCreada.value = creada
    mostrarModalNueva.value = false
    toast(`Transferencia ${creada.codigoActa} ejecutada correctamente.`, 'success')
    await cargarTransferencias()
  } catch (err) {
    errorModal.value = extraerMensajeError(err, 'No se pudo ejecutar la transferencia entre U.E.')
  } finally {
    guardando.value = false
  }
}

async function descargarActaOficial(t) {
  try {
    await transferenciaCustodiaService.descargarActaPdf(t.idTransferencia, t.codigoActa)
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo descargar el Acta Oficial PDF.'))
  }
}

function abrirSelectorArchivo(t) {
  transferenciaParaSubida.value = t
  if (inputArchivoPdfRef.value) {
    inputArchivoPdfRef.value.value = ''
    inputArchivoPdfRef.value.click()
  }
}

async function onArchivoPdfSeleccionado(event) {
  const file = event.target.files?.[0]
  const t = transferenciaParaSubida.value
  if (!file || !t) return

  subiendoId.value = t.idTransferencia
  try {
    await transferenciaCustodiaService.subirActaFirmada(t.idTransferencia, file)
    toast(`Acta firmada cargada correctamente para ${t.codigoActa}.`, 'success')
    await cargarTransferencias()
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo subir el Acta Firmada PDF.'))
  } finally {
    subiendoId.value = null
    transferenciaParaSubida.value = null
  }
}

async function descargarActaFirmada(t) {
  try {
    await transferenciaCustodiaService.descargarActaFirmada(t.idTransferencia, t.nombreArchivoPdf)
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo abrir el Acta Firmada PDF.'))
  }
}

async function verBienesTransferencia(t) {
  if (Array.isArray(t.activos) && t.activos.length > 0) {
    transferenciaDetalle.value = t
    return
  }
  try {
    transferenciaDetalle.value = await transferenciaCustodiaService.obtenerDetalle(t.idTransferencia)
  } catch (err) {
    await notifyError(extraerMensajeError(err, 'No se pudo obtener el detalle de bienes.'))
  }
}

function formatearFecha(valor) {
  if (!valor) return '-'
  const d = new Date(valor)
  if (Number.isNaN(d.getTime())) return String(valor)
  return d.toLocaleString('es-BO', { dateStyle: 'short', timeStyle: 'short' })
}

function formatearEstadoFisico(estado) {
  const map = { 1: 'Bueno', 2: 'Regular', 3: 'Malo', 4: 'Irreparable' }
  return map[estado] || 'N/A'
}

watch(
  () => props.preseleccion,
  (val) => {
    if (val && esAdminUbm.value && (val.ueOrigen || val.ueDestino || val.activoId)) {
      abrirModalNuevaTransferencia(val)
    }
  },
  { deep: true }
)

onMounted(async () => {
  await cargarTransferencias()
  if (props.preseleccion && esAdminUbm.value && (props.preseleccion.ueOrigen || props.preseleccion.ueDestino || props.preseleccion.activoId)) {
    await abrirModalNuevaTransferencia(props.preseleccion)
  }
})
</script>
