<template>
  <div class="space-y-6">
    <!-- Encabezado del Módulo -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div>
        <div class="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-amber-100 text-amber-800 mb-2">
          <span>Módulo 4</span> &bull; <span>Migración y Conciliación Histórica</span>
        </div>
        <h2 class="text-2xl font-bold text-slate-800">Carga Masiva de Planillas Excel</h2>
        <p class="text-xs sm:text-sm text-slate-500 mt-1">
          Importación depurada de inventarios legados con Apache POI, incorporación de códigos SISPAM / Berthin y trazabilidad de rezago (HU-04).
        </p>
      </div>

      <div>
        <button
          @click="descargarPlantilla"
          :disabled="descargando"
          class="px-4 py-2.5 rounded-lg bg-emerald-600 hover:bg-emerald-700 disabled:bg-emerald-400 text-white text-xs font-medium shadow-sm transition-colors flex items-center gap-2"
        >
          <svg xmlns="http://www.w3.org/2000/svg" class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor">
            <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M4 16v1a3 3 0 003 3h10a3 3 0 003-3v-1m-4-4l-4 4m0 0l-4-4m4 4V4" />
          </svg>
          <span>{{ descargando ? 'Descargando...' : 'Descargar Plantilla .XLSX' }}</span>
        </button>
      </div>
    </div>

    <!-- Nota Informativa Plantilla Dinámica de 2 Hojas -->
    <div class="p-3.5 bg-amber-50 border border-amber-200 rounded-xl text-amber-900 text-xs flex items-start gap-2.5 shadow-sm">
      <FileSpreadsheet class="w-5 h-5 text-amber-600 shrink-0 mt-0.5" />
      <div>
        <p class="font-semibold text-amber-950">Estructura dinámica de 2 pestañas:</p>
        <p class="text-amber-800 mt-0.5 leading-relaxed">
          La plantilla incluye la pestaña <strong>'Datos_Validos'</strong> con el catálogo MEFP 2026, ambientes y estados aceptados. Complete únicamente la <strong>Hoja 1</strong>; el sistema ignora la Hoja 2 al importar.
        </p>
      </div>
    </div>

    <!-- Formulario de Importación Masiva -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
      <h3 class="text-base font-bold text-slate-800 mb-4">Subir Planilla Histórica Diligenciada</h3>

      <form @submit.prevent="handleImportar" class="space-y-4">
        <!-- Selector de Archivo -->
        <div class="border-2 border-dashed border-slate-300 rounded-xl p-6 text-center hover:border-sky-500 transition-colors bg-slate-50">
          <input
            type="file"
            accept=".xlsx"
            id="excelFile"
            @change="handleFileChange"
            class="hidden"
          />
          <label for="excelFile" class="cursor-pointer flex flex-col items-center">
            <div class="w-12 h-12 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mb-2">
              <FileSpreadsheet class="w-6 h-6" />
            </div>
            <p class="text-xs font-semibold text-slate-700">
              {{ archivoSeleccionado ? archivoSeleccionado.name : 'Haz clic para seleccionar el archivo Excel (.xlsx)' }}
            </p>
            <p class="text-[11px] text-slate-400 mt-0.5">Estructura oficial de 8 columnas del GAMLP</p>
          </label>
        </div>

        <!-- Metadatos de Cabecera del Acta -->
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Código SIE Escolar</label>
            <input v-model="formMeta.codigoSie" type="text" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Centro Educativo</label>
            <input v-model="formMeta.centroEducativo" type="text" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Macrodistrito</label>
            <input v-model="formMeta.macrodistrito" type="text" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Turno</label>
            <input v-model="formMeta.turno" type="text" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Nombre del Director</label>
            <input v-model="formMeta.nombreDirector" type="text" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">CI del Director</label>
            <input v-model="formMeta.ciDirector" type="text" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
        </div>

        <div v-if="errorCarga" class="p-3 rounded-lg bg-rose-50 border border-rose-200 text-rose-700 text-xs font-medium" role="alert">
          {{ errorCarga }}
        </div>

        <button
          type="submit"
          :disabled="!archivoSeleccionado || subiendo"
          class="w-full py-2.5 rounded-lg bg-sky-600 hover:bg-sky-700 disabled:bg-slate-300 text-white text-xs font-semibold shadow-sm transition-colors flex items-center justify-center gap-2"
        >
          <Loader2 v-if="subiendo" class="w-4 h-4 animate-spin" />
          <span v-if="subiendo">Procesando planilla...</span>
          <span v-else>Procesar y Cargar Inventario Histórico</span>
        </button>
      </form>
    </div>

    <!-- Resumen de Carga (Resultado HU-04) -->
    <div v-if="resultadoCarga" class="bg-emerald-50 border border-emerald-200 rounded-2xl p-6 overflow-x-auto w-full">
      <h4 class="font-bold text-emerald-900 text-sm mb-2">¡Planilla Procesada Exitosamente!</h4>
      <div class="grid grid-cols-1 sm:grid-cols-4 gap-3 text-xs min-w-max sm:min-w-0">
        <div class="bg-white p-3 rounded-lg border border-emerald-100">
          <p class="text-slate-500">ID Lote Custodio</p>
          <p class="text-base font-bold text-slate-800">#{{ resultadoCarga.idHistoricoCustodio }}</p>
        </div>
        <div class="bg-white p-3 rounded-lg border border-emerald-100">
          <p class="text-slate-500">Total Filas Leídas</p>
          <p class="text-base font-bold text-slate-800">{{ resultadoCarga.totalRecibidos }}</p>
        </div>
        <div class="bg-white p-3 rounded-lg border border-emerald-100">
          <p class="text-slate-500">Activos Incorporados</p>
          <p class="text-base font-bold text-emerald-700">{{ resultadoCarga.totalInsertados }}</p>
        </div>
        <div class="bg-white p-3 rounded-lg border border-emerald-100">
          <p class="text-slate-500">Descartados por Anomalía</p>
          <p class="text-base font-bold text-rose-600">{{ resultadoCarga.totalDescartadosPorAnomalia }}</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { FileSpreadsheet, Loader2 } from 'lucide-vue-next'
import migracionService from '@/services/migracionService'
import { useAuthStore } from '@/store/authStore'
import { notifyError, notifyExito } from '@/utils/notify'

const authStore = useAuthStore()

const descargando = ref(false)
const subiendo = ref(false)
const archivoSeleccionado = ref(null)
const resultadoCarga = ref(null)
const errorCarga = ref(null)

const formMeta = reactive({
  codigoSie: '80730091',
  centroEducativo: 'U.E. Copacabana "C" Secundaria',
  macrodistrito: 'San Antonio',
  turno: 'Mañana',
  nombreDirector: 'Víctor Hugo Morales Mamani',
  ciDirector: '4000004'
})

async function descargarPlantilla() {
  descargando.value = true
  try {
    const idUe = authStore.usuario?.idUe || formMeta.idUe || null
    await migracionService.descargarPlantillaExcel(idUe)
    notifyExito('Plantilla oficial descargada exitosamente con pestañas Plantilla_Migracion y Datos_Validos.')
  } catch (err) {
    console.warn('Error al descargar plantilla:', err)
    notifyError(err?.response?.data?.mensaje || err?.response?.data?.message || 'No se pudo descargar la plantilla Excel.')
  } finally {
    descargando.value = false
  }
}

function handleFileChange(e) {
  if (e.target.files && e.target.files[0]) {
    archivoSeleccionado.value = e.target.files[0]
    errorCarga.value = null
  }
}

async function handleImportar() {
  if (!archivoSeleccionado.value) return
  subiendo.value = true
  resultadoCarga.value = null
  errorCarga.value = null
  try {
    const res = await migracionService.importarPlanillaExcel(archivoSeleccionado.value, {
      ...formMeta,
      usuarioRegistro: authStore.usuario?.idUsuario || 1
    })
    resultadoCarga.value = res
    notifyExito(`Planilla procesada correctamente (Lote #${res.idHistoricoCustodio}).`)
  } catch (err) {
    console.warn('Error al procesar planilla Excel:', err)
    const msg = err?.response?.data?.mensaje
      || err?.response?.data?.message
      || 'Error al procesar la planilla Excel. Verifique que sea un archivo .xlsx válido y contenga filas de bienes.'
    errorCarga.value = msg
    notifyError(msg)
  } finally {
    subiendo.value = false
  }
}
</script>

