<template>
  <div class="space-y-6">
    <!-- Encabezado del Módulo -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
      <div>
        <div class="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-semibold bg-indigo-100 text-indigo-800 mb-2">
          <span>Módulo 5</span> &bull; <span>Declaraciones Juradas y Custodia Legal</span>
        </div>
        <h2 class="text-2xl font-bold text-slate-800">Actas Oficiales y Validación UUID</h2>
        <p class="text-xs sm:text-sm text-slate-500 mt-1">
          Emisión de actas de inventario en PDF tamaño Carta (OpenPDF), sellado físico con escaneo y verificación pública por código UUID (HU-13).
        </p>
      </div>

      <div class="flex items-center gap-2">
        <button
          @click="emitirDeclaracionAutomatica"
          :disabled="emitiendo"
          class="px-4 py-2.5 rounded-lg bg-indigo-600 hover:bg-indigo-700 disabled:bg-indigo-400 text-white text-xs font-medium shadow-sm transition-colors flex items-center gap-2"
        >
          <Loader2 v-if="emitiendo" class="w-4 h-4 animate-spin" />
          <span>{{ emitiendo ? 'Generando PDF...' : 'Emitir Declaración Jurada Digital' }}</span>
        </button>
      </div>
    </div>

    <!-- Verificación Pública por Código UUID -->
    <div class="bg-white p-6 rounded-2xl border border-slate-200 shadow-sm">
      <h3 class="text-base font-bold text-slate-800 mb-2">Fiscalización Pública de Autenticidad por UUID</h3>
      <p class="text-xs text-slate-500 mb-4">
        Ingresa el código UUID de 36 caracteres impreso en el acta física para validar su inmutabilidad y los activos certificados.
      </p>

      <div class="flex items-center gap-3 max-w-xl">
        <input
          v-model.trim="uuidBuscar"
          type="text"
          placeholder="Ej. e0a12f45-6789-4bcd-8ef0-1234567890ab"
          class="w-full px-3 py-2 text-xs font-mono rounded-lg border border-slate-300 focus:ring-2 focus:ring-indigo-500"
        />
        <button
          @click="verificarUuid"
          :disabled="!uuidBuscar || verificando"
          class="px-4 py-2 text-xs font-semibold rounded-lg bg-slate-800 hover:bg-slate-900 disabled:bg-slate-300 text-white whitespace-nowrap transition-colors"
        >
          {{ verificando ? 'Verificando...' : 'Verificar Acta' }}
        </button>
      </div>

      <!-- Tarjeta de Resultado de Verificación -->
      <div v-if="declaracionVerificada" class="mt-4 p-4 rounded-xl border border-indigo-200 bg-indigo-50/50 space-y-2 text-xs">
        <div class="flex items-center justify-between">
          <span class="font-bold text-indigo-900 text-sm">Declaración Jurada Auténtica Verificada</span>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase" :class="declaracionVerificada.estaSellado ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'">
            {{ declaracionVerificada.estaSellado ? 'Sellada Físicamente' : 'Pendiente de Sellado' }}
          </span>
        </div>
        <p class="text-slate-700">Edificio Escolar: <span class="font-semibold">{{ declaracionVerificada.nombreEdificio }}</span> (SIE: {{ declaracionVerificada.codigoSieInfraestructura }})</p>
        <p class="text-slate-700">Total Activos Validados: <span class="font-bold">{{ declaracionVerificada.totalActivosValidados }} bienes</span></p>
        <div class="pt-2 flex gap-2">
          <button
            @click="descargarPdfOriginal(declaracionVerificada.idDeclaracion)"
            class="px-3 py-1.5 rounded bg-indigo-600 text-white font-medium hover:bg-indigo-700"
          >
            Descargar PDF Original
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { Loader2 } from 'lucide-vue-next'
import trazabilidadService from '@/services/trazabilidadService'
import { useAuthStore } from '@/store/authStore'

const authStore = useAuthStore()

const emitiendo = ref(false)
const uuidBuscar = ref('')
const verificando = ref(false)
const declaracionVerificada = ref(null)

async function emitirDeclaracionAutomatica() {
  emitiendo.value = true
  try {
    const res = await trazabilidadService.emitirDeclaracionJurada({
      idSieInfraestructura: 1, // Copacabana
      usuarioDirector: authStore.usuario?.idUsuario || 4,
      tipoActa: 1001 // Acta de Inicio de Gestión
    })
    declaracionVerificada.value = res
    uuidBuscar.value = res.codigoVerificacionUuid
  } catch (err) {
    console.warn('Error al emitir declaración jurada:', err)
  } finally {
    emitiendo.value = false
  }
}

async function verificarUuid() {
  if (!uuidBuscar.value) return
  verificando.value = true
  declaracionVerificada.value = null
  try {
    const res = await trazabilidadService.verificarDeclaracionUuid(uuidBuscar.value)
    declaracionVerificada.value = res
  } catch (err) {
    console.warn('Error al verificar UUID:', err)
  } finally {
    verificando.value = false
  }
}

async function descargarPdfOriginal(id) {
  try {
    await trazabilidadService.descargarPdfOriginalDeclaracion(id)
  } catch (err) {
    console.warn('Error al descargar PDF:', err)
  }
}
</script>

