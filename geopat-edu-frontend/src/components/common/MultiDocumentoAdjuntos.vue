<template>
  <div data-testid="multi-documento-adjuntos" class="rounded-xl border border-slate-200 bg-slate-50/60 p-4 space-y-3">
    <!-- Encabezado -->
    <div class="flex items-center justify-between gap-2 flex-wrap">
      <div class="flex items-center gap-2">
        <Paperclip class="w-4 h-4 text-sky-600 shrink-0" />
        <h4 class="text-xs font-bold text-slate-800">
          {{ titulo }}
        </h4>
      </div>
      <span
        data-testid="contador-adjuntos"
        class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-sky-100 text-sky-800 border border-sky-200"
      >
        {{ totalVisibles }} / {{ maxArchivos }} archivo(s)
      </span>
    </div>

    <!-- Nota de ayuda contextual -->
    <p v-if="notaAyuda" class="text-[11px] text-slate-600 leading-relaxed -mt-1">
      {{ notaAyuda }}
    </p>

    <!-- Error inline -->
    <div
      v-if="errorMensaje"
      data-testid="error-adjuntos"
      class="px-3 py-2 rounded-lg bg-rose-50 border border-rose-200 text-rose-800 text-[11px] font-medium"
    >
      {{ errorMensaje }}
    </div>

    <!-- Barra de subida (solo cuando NO es soloLectura y no alcanzó el límite) -->
    <div
      v-if="!soloLectura && totalVisibles < maxArchivos"
      data-testid="form-subir-adjunto"
      class="bg-white border border-slate-200 rounded-xl p-3 space-y-2.5"
    >
      <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
        <div>
          <label class="block text-[10px] font-bold text-slate-600 mb-1">Tipo de Documento</label>
          <select
            v-model="tipoDocumento"
            data-testid="select-tipo-documento-adjunto"
            class="gp-select text-xs w-full"
            @change="tipoModificadoManualmente = true"
          >
            <option v-for="op in opcionesTipoDocumento" :key="op.value" :value="op.value">
              {{ op.label }}
            </option>
          </select>
        </div>
        <div>
          <label class="block text-[10px] font-bold text-slate-600 mb-1">Descripción breve (opcional)</label>
          <input
            v-model.trim="descripcion"
            data-testid="input-descripcion-adjunto"
            type="text"
            maxlength="255"
            placeholder="Ej. Denuncia FELCC N° 123, Factura original..."
            class="gp-input text-xs w-full"
          />
        </div>
      </div>

      <div class="flex items-center justify-between gap-2 flex-wrap">
        <span class="text-[10px] text-slate-500">
          Formatos permitidos: PDF, JPEG, PNG o WebP (máx. 15 MB por archivo).
        </span>
        <label
          class="gp-btn gp-btn-primary text-[11px] py-1.5 px-3 cursor-pointer inline-flex items-center gap-1.5"
          :class="{ 'opacity-60 pointer-events-none': subiendo }"
        >
          <Upload class="w-3.5 h-3.5" />
          <span>{{ subiendo ? 'Subiendo...' : 'Agregar Archivo' }}</span>
          <input
            ref="fileInputRef"
            data-testid="input-archivo-adjunto"
            type="file"
            accept=".pdf,application/pdf,image/jpeg,image/png,image/webp"
            class="hidden"
            :disabled="subiendo"
            @change="onArchivoSeleccionado"
          />
        </label>
      </div>
    </div>

    <!-- Listado de archivos (modo servidor o modo staging previo a guardar) -->
    <div v-if="cargando" class="text-center py-4 text-xs text-slate-400">
      Cargando documentos adjuntos...
    </div>

    <div v-else-if="totalVisibles === 0" class="text-center py-3 text-[11px] text-slate-400">
      No hay documentos adicionales adjuntos todavía.
    </div>

    <div v-else class="space-y-1.5">
      <!-- Archivos persistidos en servidor -->
      <div
        v-for="(adj, idx) in adjuntosServidor"
        :key="adj.idAdjunto || `legado-${idx}`"
        data-testid="item-adjunto-servidor"
        class="flex items-center justify-between gap-3 bg-white border border-slate-200 rounded-xl px-3 py-2 text-xs"
      >
        <div class="flex items-start gap-2.5 min-w-0 flex-1">
          <!-- Miniatura clicable para imágenes (cuando ya cargó la vista previa) -->
          <button
            v-if="esAdjuntoImagen(adj) && miniaturasUrl[claveAdjunto(adj)]"
            type="button"
            data-testid="miniatura-adjunto-imagen"
            @click="abrirVistaPreviaImagen(adj)"
            class="w-11 h-11 rounded-lg overflow-hidden border border-indigo-200 bg-slate-100 shrink-0 hover:border-sky-500 transition-colors cursor-pointer"
            :title="`Ampliar imagen: ${adj.nombreArchivo}`"
          >
            <img
              :src="miniaturasUrl[claveAdjunto(adj)]"
              :alt="adj.nombreArchivo"
              class="w-full h-full object-cover"
            />
          </button>
          <span
            v-else
            class="px-1.5 py-0.5 rounded text-[10px] font-black uppercase shrink-0 mt-0.5 border"
            :class="adj.contentType === 'application/pdf'
              ? 'bg-rose-50 text-rose-700 border-rose-200'
              : 'bg-indigo-50 text-indigo-700 border-indigo-200'"
          >
            {{ adj.contentType === 'application/pdf' ? 'PDF' : 'IMG' }}
          </span>
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-1.5 flex-wrap">
              <span class="font-bold text-slate-800 truncate">{{ adj.nombreArchivo }}</span>
              <span class="px-1.5 py-0.5 rounded-full text-[10px] font-semibold bg-slate-100 text-slate-700">
                {{ formatearTipoDocumento(adj.tipoDocumento) }}
              </span>
              <span
                v-if="adj.esLegado"
                class="px-1.5 py-0.5 rounded-full text-[10px] font-semibold bg-amber-50 text-amber-800 border border-amber-200"
              >
                Respaldo principal
              </span>
            </div>
            <div class="text-[10px] text-slate-500 mt-0.5 flex items-center gap-2 flex-wrap">
              <span>{{ formatearTamano(adj.tamanoBytes) }}</span>
              <span v-if="adj.descripcion">&bull; {{ adj.descripcion }}</span>
              <span v-if="adj.nombreUsuarioSubida">&bull; {{ adj.nombreUsuarioSubida }}</span>
            </div>
          </div>
        </div>

        <div class="flex items-center gap-1.5 shrink-0">
          <button
            v-if="esAdjuntoImagen(adj)"
            type="button"
            data-testid="btn-preview-adjunto-imagen"
            @click="abrirVistaPreviaImagen(adj)"
            class="gp-btn gp-btn-secondary text-[11px] py-1 px-2"
            title="Vista previa rápida de la fotografía"
          >
            <Eye class="w-3.5 h-3.5 text-indigo-600" />
            <span>Vista previa</span>
          </button>

          <button
            type="button"
            data-testid="btn-descargar-adjunto"
            @click="descargar(adj)"
            class="gp-btn gp-btn-secondary text-[11px] py-1 px-2"
            title="Descargar o visualizar documento"
          >
            <Download class="w-3.5 h-3.5" />
            <span>Ver / Descargar</span>
          </button>

          <button
            v-if="!soloLectura && !adj.esLegado && adj.idAdjunto"
            type="button"
            data-testid="btn-eliminar-adjunto"
            @click="eliminar(adj)"
            class="gp-btn gp-btn-danger text-[11px] py-1 px-2"
            title="Quitar adjunto"
          >
            <Trash2 class="w-3.5 h-3.5" />
          </button>
        </div>
      </div>

      <!-- Archivos en cola local (modo previo a creación de trámite) -->
      <div
        v-for="(item, idx) in archivosPendientes"
        :key="`pend-${idx}`"
        data-testid="item-adjunto-pendiente"
        class="flex items-center justify-between gap-3 bg-sky-50/70 border border-sky-200 rounded-xl px-3 py-2 text-xs"
      >
        <div class="flex items-start gap-2.5 min-w-0 flex-1">
          <span class="px-1.5 py-0.5 rounded text-[10px] font-black uppercase shrink-0 mt-0.5 bg-sky-100 text-sky-800 border border-sky-200">
            {{ item.archivo.type === 'application/pdf' || item.archivo.name.toLowerCase().endsWith('.pdf') ? 'PDF' : 'IMG' }}
          </span>
          <div class="min-w-0 flex-1">
            <div class="flex items-center gap-1.5 flex-wrap">
              <span class="font-bold text-slate-800 truncate">{{ item.archivo.name }}</span>
              <select
                v-model="item.tipoDocumento"
                data-testid="select-tipo-pendiente"
                class="px-2 py-0.5 rounded-full text-[10px] font-semibold bg-white text-sky-800 border border-sky-200 focus:outline-none focus:ring-1 focus:ring-sky-400"
                @change="emit('update:pendientes', [...archivosPendientes])"
              >
                <option v-for="op in opcionesTipoDocumento" :key="op.value" :value="op.value">
                  {{ op.label }}
                </option>
              </select>
            </div>
            <div class="text-[10px] text-slate-500 mt-0.5">
              {{ formatearTamano(item.archivo.size) }}
              <span v-if="item.descripcion">&bull; {{ item.descripcion }}</span>
              <span>&bull; Se subirá al registrar el trámite</span>
            </div>
          </div>
        </div>

        <button
          type="button"
          data-testid="btn-quitar-pendiente"
          @click="quitarPendiente(idx)"
          class="gp-btn gp-btn-danger text-[11px] py-1 px-2 shrink-0"
          title="Quitar de la cola"
        >
          <Trash2 class="w-3.5 h-3.5" />
        </button>
      </div>
    </div>

    <!-- Modal rápido de vista previa de fotografía adjunta -->
    <div
      v-if="imagenPreviewUrl"
      data-testid="modal-preview-adjunto-imagen"
      class="gp-modal-backdrop !z-[70]"
      @click.self="cerrarVistaPreviaImagen"
    >
      <div class="gp-modal max-w-2xl bg-white border border-slate-200 shadow-2xl rounded-2xl overflow-hidden">
        <div class="gp-modal-header border-b border-slate-100">
          <div class="gp-modal-title text-slate-900 text-xs font-bold truncate">
            {{ imagenPreviewTitulo }}
          </div>
          <button
            type="button"
            @click="cerrarVistaPreviaImagen"
            class="gp-modal-close text-slate-400 hover:text-slate-600"
            title="Cerrar vista previa"
          >
            <X class="w-4 h-4" />
          </button>
        </div>
        <div class="p-4 bg-slate-100 flex items-center justify-center min-h-[260px]">
          <img
            :src="imagenPreviewUrl"
            :alt="imagenPreviewTitulo"
            class="max-w-full max-h-[70vh] object-contain rounded-lg"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { Paperclip, Upload, Download, Trash2, Eye, X } from 'lucide-vue-next'
import documentoAdjuntoService from '@/services/documentoAdjuntoService'
import { toast } from '@/utils/notify'

const MAX_BYTES = 15 * 1024 * 1024

const props = defineProps({
  modulo: {
    type: String,
    required: true,
    validator: (v) => ['bajas', 'incorporaciones'].includes(v)
  },
  idReferencia: {
    type: Number,
    default: null
  },
  soloLectura: {
    type: Boolean,
    default: false
  },
  titulo: {
    type: String,
    default: 'Documentos y Evidencias Adjuntas'
  },
  notaAyuda: {
    type: String,
    default: ''
  },
  maxArchivos: {
    type: Number,
    default: 10
  }
})

const emit = defineEmits(['actualizado', 'update:pendientes'])

const fileInputRef = ref(null)
const cargando = ref(false)
const subiendo = ref(false)
const errorMensaje = ref('')
const adjuntosServidor = ref([])
const archivosPendientes = ref([])
const descripcion = ref('')
const miniaturasUrl = ref({})
const imagenPreviewUrl = ref('')
const imagenPreviewTitulo = ref('')

function claveAdjunto(adj) {
  return String(adj?.idAdjunto || adj?.nombreArchivo || 'adj')
}

function esAdjuntoImagen(adj) {
  if (!adj) return false
  if (String(adj.contentType || '').toLowerCase().startsWith('image/')) return true
  return /\.(jpe?g|png|webp)$/i.test(String(adj.nombreArchivo || ''))
}

function liberarMiniaturas() {
  if (typeof URL !== 'undefined' && typeof URL.revokeObjectURL === 'function') {
    for (const url of Object.values(miniaturasUrl.value)) {
      try { URL.revokeObjectURL(url) } catch { /* noop */ }
    }
  }
  miniaturasUrl.value = {}
}

async function cargarMiniaturasImagenes(lista) {
  liberarMiniaturas()
  if (typeof documentoAdjuntoService.obtenerBlobAdjunto !== 'function') return
  if (typeof URL === 'undefined' || typeof URL.createObjectURL !== 'function') return
  const imagenes = (lista || []).filter(adj => esAdjuntoImagen(adj) && adj.idAdjunto)
  for (const img of imagenes) {
    try {
      const blob = await documentoAdjuntoService.obtenerBlobAdjunto(props.modulo, props.idReferencia, img)
      if (blob instanceof Blob && blob.size > 0) {
        miniaturasUrl.value = {
          ...miniaturasUrl.value,
          [claveAdjunto(img)]: URL.createObjectURL(blob)
        }
      }
    } catch {
      // Silencioso: conserva la insignia IMG y el botón Ver / Descargar
    }
  }
}

async function abrirVistaPreviaImagen(adj) {
  const key = claveAdjunto(adj)
  if (!miniaturasUrl.value[key] && typeof documentoAdjuntoService.obtenerBlobAdjunto === 'function'
      && typeof URL !== 'undefined' && typeof URL.createObjectURL === 'function') {
    try {
      const blob = await documentoAdjuntoService.obtenerBlobAdjunto(props.modulo, props.idReferencia, adj)
      if (blob instanceof Blob && blob.size > 0) {
        miniaturasUrl.value = { ...miniaturasUrl.value, [key]: URL.createObjectURL(blob) }
      }
    } catch (err) {
      errorMensaje.value = extraerError(err, 'No se pudo cargar la vista previa de la fotografía.')
      return
    }
  }
  if (miniaturasUrl.value[key]) {
    imagenPreviewTitulo.value = adj.nombreArchivo || 'Fotografía de Evidencia'
    imagenPreviewUrl.value = miniaturasUrl.value[key]
  }
}

function cerrarVistaPreviaImagen() {
  imagenPreviewUrl.value = ''
  imagenPreviewTitulo.value = ''
}

const opcionesTipoDocumento = computed(() => {
  if (props.modulo === 'incorporaciones') {
    return [
      { value: 'ACTA_DONACION', label: 'Acta / Respaldo PDF' },
      { value: 'FOTOGRAFIA_ADICIONAL', label: 'Fotografía de Evidencia' },
      { value: 'FACTURA_COMPROBANTE', label: 'Factura / Recibo' },
      { value: 'INFORME_TECNICO', label: 'Informe Técnico / Nota de Remisión' },
      { value: 'OTRO_RESPALDO', label: 'Documento de Respaldo' }
    ]
  }
  return [
    { value: 'INFORME_TECNICO', label: 'Informe Técnico de Deterioro' },
    { value: 'DENUNCIA_POLICIAL', label: 'Denuncia Policial / Acta de Siniestro' },
    { value: 'FACTURA_REPOSICION', label: 'Factura / Comprobante de Reposición' },
    { value: 'ACTA_REPOSICION', label: 'Acta de Reposición de Activos' },
    { value: 'RESOLUCION_ADMINISTRATIVA', label: 'Resolución Administrativa' },
    { value: 'FOTOGRAFIA_ADICIONAL', label: 'Fotografía de Evidencia' },
    { value: 'OTRO_RESPALDO', label: 'Otro Documento de Respaldo' }
  ]
})

const tipoDocumento = ref(
  props.modulo === 'incorporaciones' ? 'ACTA_DONACION' : 'INFORME_TECNICO'
)
const tipoModificadoManualmente = ref(false)

function esArchivoImagen(file) {
  if (!file) return false
  if (String(file.type || '').toLowerCase().startsWith('image/')) return true
  return /\.(jpe?g|png|webp)$/i.test(String(file.name || ''))
}

function sugerirTipoDocumentoParaArchivo(file) {
  if (tipoModificadoManualmente.value) {
    return tipoDocumento.value
  }
  if (esArchivoImagen(file)) {
    return 'FOTOGRAFIA_ADICIONAL'
  }
  return props.modulo === 'incorporaciones' ? 'ACTA_DONACION' : tipoDocumento.value
}

const totalVisibles = computed(() => adjuntosServidor.value.length + archivosPendientes.value.length)

function extraerError(err, fallback) {
  return err?.response?.data?.mensaje || err?.response?.data?.message || err?.message || fallback
}

function tienePdfEnLista(lista) {
  return (lista || []).some(a =>
    a?.contentType === 'application/pdf' ||
    String(a?.nombreArchivo || '').toLowerCase().endsWith('.pdf')
  )
}

async function cargarAdjuntos() {
  if (!props.idReferencia) {
    adjuntosServidor.value = []
    return
  }
  cargando.value = true
  errorMensaje.value = ''
  try {
    const data = await documentoAdjuntoService.listarAdjuntos(props.modulo, props.idReferencia)
    adjuntosServidor.value = Array.isArray(data) ? data : []
    emit('actualizado', {
      adjuntos: adjuntosServidor.value,
      tienePdf: tienePdfEnLista(adjuntosServidor.value),
      total: adjuntosServidor.value.length
    })
    cargarMiniaturasImagenes(adjuntosServidor.value)
  } catch (err) {
    errorMensaje.value = extraerError(err, 'No se pudieron cargar los documentos adjuntos.')
  } finally {
    cargando.value = false
  }
}

async function onArchivoSeleccionado(event) {
  const file = event.target.files?.[0]
  if (fileInputRef.value) {
    fileInputRef.value.value = ''
  }
  if (!file) return

  errorMensaje.value = ''
  if (file.size === 0) {
    errorMensaje.value = 'El archivo seleccionado está vacío (0 bytes).'
    return
  }
  if (file.size > MAX_BYTES) {
    errorMensaje.value = 'El archivo supera el límite máximo permitido de 15 MB.'
    return
  }
  if (totalVisibles.value >= props.maxArchivos) {
    errorMensaje.value = `Se alcanzó el máximo de ${props.maxArchivos} archivos adjuntos.`
    return
  }

  const tipoResuelto = sugerirTipoDocumentoParaArchivo(file)

  // Modo staging (antes de crear el trámite)
  if (!props.idReferencia) {
    archivosPendientes.value = [
      ...archivosPendientes.value,
      {
        archivo: file,
        tipoDocumento: tipoResuelto,
        descripcion: descripcion.value
      }
    ]
    descripcion.value = ''
    tipoModificadoManualmente.value = false
    emit('update:pendientes', archivosPendientes.value)
    return
  }

  // Modo en vivo (trámite ya existente)
  subiendo.value = true
  try {
    await documentoAdjuntoService.subirAdjunto(props.modulo, props.idReferencia, {
      archivo: file,
      tipoDocumento: tipoResuelto,
      descripcion: descripcion.value
    })
    descripcion.value = ''
    tipoModificadoManualmente.value = false
    toast(`Archivo "${file.name}" adjuntado correctamente.`, 'success')
    await cargarAdjuntos()
  } catch (err) {
    errorMensaje.value = extraerError(err, 'No se pudo subir el archivo adjunto.')
  } finally {
    subiendo.value = false
  }
}

function quitarPendiente(index) {
  archivosPendientes.value = archivosPendientes.value.filter((_, i) => i !== index)
  emit('update:pendientes', archivosPendientes.value)
}

async function subirPendientes(nuevoIdReferencia) {
  if (!nuevoIdReferencia || archivosPendientes.value.length === 0) return []
  subiendo.value = true
  errorMensaje.value = ''
  try {
    let resultados = []
    if (typeof documentoAdjuntoService.subirAdjuntosMultiples === 'function') {
      resultados = await documentoAdjuntoService.subirAdjuntosMultiples(
        props.modulo,
        nuevoIdReferencia,
        archivosPendientes.value
      )
    } else {
      for (const item of archivosPendientes.value) {
        const res = await documentoAdjuntoService.subirAdjunto(props.modulo, nuevoIdReferencia, item)
        resultados.push(res)
      }
    }
    archivosPendientes.value = []
    emit('update:pendientes', [])
    return resultados
  } catch (err) {
    errorMensaje.value = extraerError(err, 'Error al subir los archivos adjuntos.')
    throw err
  } finally {
    subiendo.value = false
  }
}

function obtenerPendientes() {
  return archivosPendientes.value
}

function limpiarPendientes() {
  archivosPendientes.value = []
  errorMensaje.value = ''
  emit('update:pendientes', [])
}

async function descargar(adj) {
  errorMensaje.value = ''
  try {
    await documentoAdjuntoService.descargarAdjunto(props.modulo, props.idReferencia, adj)
  } catch (err) {
    errorMensaje.value = extraerError(err, 'No se pudo descargar el archivo adjunto.')
  }
}

async function eliminar(adj) {
  errorMensaje.value = ''
  try {
    await documentoAdjuntoService.eliminarAdjunto(props.modulo, props.idReferencia, adj.idAdjunto)
    toast('Archivo adjunto eliminado.', 'success')
    await cargarAdjuntos()
  } catch (err) {
    errorMensaje.value = extraerError(err, 'No se pudo eliminar el archivo adjunto.')
  }
}

function formatearTipoDocumento(tipo) {
  const map = {
    INFORME_TECNICO: 'Informe Técnico',
    DENUNCIA_POLICIAL: 'Denuncia Policial',
    FACTURA_REPOSICION: 'Factura / Comprobante de Reposición',
    ACTA_REPOSICION: 'Acta de Reposición de Activos',
    RESOLUCION_ADMINISTRATIVA: 'Resolución Administrativa',
    ACTA_DONACION: 'Acta / Respaldo PDF',
    FACTURA_COMPROBANTE: 'Factura / Recibo',
    FOTOGRAFIA_ADICIONAL: 'Fotografía de Evidencia',
    'Fotografía de Evidencia': 'Fotografía de Evidencia',
    OTRO_RESPALDO: 'Documento de Respaldo'
  }
  return map[tipo] || tipo || 'Respaldo'
}

function formatearTamano(bytes) {
  if (!bytes || bytes <= 0) return '0 KB'
  if (bytes >= 1024 * 1024) return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
  return `${Math.max(1, Math.round(bytes / 1024))} KB`
}

watch(() => props.idReferencia, () => {
  cargarAdjuntos()
})

onMounted(() => {
  if (props.idReferencia) {
    cargarAdjuntos()
  }
})

onUnmounted(() => {
  liberarMiniaturas()
})

defineExpose({ subirPendientes, cargarAdjuntos, obtenerPendientes, limpiarPendientes })
</script>
