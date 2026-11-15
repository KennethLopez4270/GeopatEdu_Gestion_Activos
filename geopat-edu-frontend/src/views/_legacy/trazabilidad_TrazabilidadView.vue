<template>
  <div class="space-y-6">
    <!-- Encabezado del Módulo -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div>
        <div class="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-sky-100 text-sky-800 mb-2">
          <span>Módulo 5</span> &bull; <span>Trazabilidad y Geofencing</span>
        </div>
        <h2 class="text-2xl font-bold text-slate-800">Inspecciones GPS y Movimientos</h2>
        <p class="text-xs sm:text-sm text-slate-500 mt-1">
          Validación perimetral in situ, traspasos de custodia, traslados entre ambientes y descarga de actas oficiales PDF en tamaño Carta.
        </p>
      </div>
    </div>

    <!-- Panel de Descarga Rápida de Actas PDF en Tamaño Carta -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
      <h3 class="text-base font-bold text-slate-800 mb-2">Descargar Acta de Movimiento en PDF (Tamaño Carta)</h3>
      <p class="text-xs text-slate-500 mb-4">
        Genera el documento imprimible oficial con cabecera GAMLP, metadatos, recuadros de firma y verificación UUID.
      </p>

      <div class="flex items-center gap-3 max-w-md">
        <input
          v-model.number="movimientoIdPdf"
          type="number"
          min="1"
          placeholder="ID de Movimiento (Ej. 1)"
          class="w-full px-3 py-2 text-xs rounded-lg border border-slate-300 focus:ring-2 focus:ring-sky-500"
        />
        <button
          @click="descargarActaBorrador"
          :disabled="!movimientoIdPdf || descargandoPdf"
          class="px-4 py-2 text-xs font-semibold rounded-lg bg-sky-600 hover:bg-sky-700 disabled:bg-slate-300 text-white whitespace-nowrap transition-colors flex items-center gap-2"
        >
          <Loader2 v-if="descargandoPdf" class="w-4 h-4 animate-spin" />
          <span>{{ descargandoPdf ? 'Generando...' : 'Descargar PDF Carta' }}</span>
        </button>
      </div>
    </div>

    <!-- Formulario de Inspección Física In Situ Geofencing -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
      <h3 class="text-base font-bold text-slate-800 mb-4">Registrar Inspección Física In Situ (Geofencing GPS)</h3>

      <form @submit.prevent="handleInspeccionGps" class="space-y-4">
        <div class="grid grid-cols-1 sm:grid-cols-4 gap-3 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">ID del Activo Fijo</label>
            <input v-model.number="formInspeccion.idActivo" type="number" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Latitud GPS</label>
            <input v-model.number="formInspeccion.latitud" type="number" step="0.000001" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Longitud GPS</label>
            <input v-model.number="formInspeccion.longitud" type="number" step="0.000001" required class="w-full p-2 rounded-lg border border-slate-300" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Estado Físico Evaluado</label>
            <select v-model.number="formInspeccion.nuevoEstadoFisico" class="w-full p-2 rounded-lg border border-slate-300">
              <option :value="701">Bueno</option>
              <option :value="702">Regular</option>
              <option :value="703">Malo</option>
              <option :value="704">Irreparable</option>
            </select>
          </div>
        </div>

        <div>
          <label class="block font-semibold text-slate-700 text-xs mb-1">Observaciones Técnicas</label>
          <textarea v-model="formInspeccion.observaciones" rows="2" class="w-full p-2 rounded-lg border border-slate-300 text-xs"></textarea>
        </div>

        <button
          type="submit"
          :disabled="enviandoInspeccion"
          class="py-2.5 px-4 rounded-lg bg-emerald-600 hover:bg-emerald-700 disabled:bg-slate-300 text-white text-xs font-semibold shadow-sm transition-colors flex items-center gap-2"
        >
          <Loader2 v-if="enviandoInspeccion" class="w-4 h-4 animate-spin" />
          <span>{{ enviandoInspeccion ? 'Validando Geocerca...' : 'Validar y Registrar Inspección' }}</span>
        </button>
      </form>

      <!-- Mensaje de Respuesta -->
      <div v-if="resultadoInspeccion" class="mt-4 p-3 rounded-lg text-xs" :class="resultadoInspeccion.exito ? 'bg-emerald-50 text-emerald-800 border border-emerald-200' : 'bg-rose-50 text-rose-800 border border-rose-200'">
        {{ resultadoInspeccion.mensaje }}
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { Loader2 } from 'lucide-vue-next'
import trazabilidadService from '@/services/trazabilidadService'
import { useAuthStore } from '@/store/authStore'

const authStore = useAuthStore()

const movimientoIdPdf = ref(1)
const descargandoPdf = ref(false)

const enviandoInspeccion = ref(false)
const resultadoInspeccion = ref(null)

const formInspeccion = reactive({
  idActivo: 1,
  latitud: -16.4955,
  longitud: -68.1190,
  nuevoEstadoFisico: 701,
  observaciones: 'Inspección técnica física in situ en campus escolar'
})

async function descargarActaBorrador() {
  if (!movimientoIdPdf.value) return
  descargandoPdf.value = true
  try {
    await trazabilidadService.descargarActaBorradorMovimiento(movimientoIdPdf.value)
  } catch (err) {
    console.warn('Error al descargar acta PDF:', err)
  } finally {
    descargandoPdf.value = false
  }
}

async function handleInspeccionGps() {
  enviandoInspeccion.value = true
  resultadoInspeccion.value = null
  try {
    const res = await trazabilidadService.registrarInspeccionGps({
      ...formInspeccion,
      usuarioInspector: authStore.usuario?.idUsuario || 2
    })
    resultadoInspeccion.value = {
      exito: true,
      mensaje: `Inspección registrada con éxito. Movimiento ID #${res.idMovimiento} con UUID: ${res.codigoVerificacionUuid}`
    }
  } catch (err) {
    resultadoInspeccion.value = {
      exito: false,
      mensaje: err.response?.data?.mensaje || 'Error al validar geocerca o registrar inspección.'
    }
  } finally {
    enviandoInspeccion.value = false
  }
}
</script>

