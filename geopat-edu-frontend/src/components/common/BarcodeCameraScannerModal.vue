<template>
  <div
    ref="backdropRef"
    v-if="modalVisible"
    class="gp-modal-backdrop fixed inset-0 z-[9999] bg-slate-900/60 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto"
    @click.self="cerrar"
  >
    <div
      class="gp-modal relative w-full max-w-lg bg-white border border-slate-200 rounded-2xl text-slate-800 overflow-hidden shadow-2xl my-auto"
      role="dialog"
      aria-modal="true"
    >
      <!-- Encabezado del Escáner (Estilo Claro Institucional) -->
      <div class="gp-modal-header border-b border-slate-100 bg-slate-50/80 px-5 py-4 flex items-center justify-between">
        <div class="flex items-center gap-2.5">
          <div class="p-2 rounded-xl bg-sky-50 text-sky-600 border border-sky-100 shadow-sm">
            <Scan class="w-4 h-4" />
          </div>
          <div>
            <h3 class="text-sm font-bold text-slate-900">Escáner de Código de Barras Lineal</h3>
            <p class="text-[11px] text-slate-500">Code 128 &bull; 15 Dígitos Numéricos Puros UBM</p>
          </div>
        </div>
        <button
          type="button"
          @click="cerrar"
          class="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100 transition-colors"
          title="Cerrar modal (Esc)"
        >
          <X class="w-5 h-5" />
        </button>
      </div>

      <!-- Cuerpo del Modal: Visor Óptico + Controles -->
      <div class="p-5 space-y-4 bg-white">
        <!-- Selector de Cámara si existen múltiples dispositivos -->
        <div v-if="dispositivosCamara.length > 1" class="flex items-center gap-2 text-xs">
          <Video class="w-4 h-4 text-sky-600 shrink-0" />
          <span class="text-slate-500 text-[11px] shrink-0 font-medium">Cámara:</span>
          <select
            v-model="idDispositivoSeleccionado"
            @change="cambiarCamara"
            class="w-full bg-slate-50 border border-slate-200 rounded-lg py-1.5 px-2.5 text-xs text-slate-700 focus:outline-none focus:border-sky-500 focus:ring-1 focus:ring-sky-500 transition-all"
          >
            <option
              v-for="(dev, idx) in dispositivosCamara"
              :key="dev.deviceId || idx"
              :value="dev.deviceId"
            >
              {{ dev.label || `Cámara ${idx + 1}` }}
            </option>
          </select>
        </div>

        <!-- Contenedor del Visor de Escáner Óptico -->
        <div class="relative w-full aspect-video bg-slate-900 rounded-2xl overflow-hidden border border-slate-200 shadow-inner flex items-center justify-center">
          <!-- Div contenedor montado por Quagga -->
          <div id="quagga-reader" ref="scannerContainerRef" class="w-full h-full"></div>

          <!-- Capa de Superposición con Recuadro de Esquinas Marcadas -->
          <div
            v-if="estadoCamara === 'activo'"
            class="absolute inset-0 pointer-events-none flex flex-col items-center justify-center p-4 z-20"
          >
            <!-- Recuadro Centrado con Esquinas Marcadas -->
            <div class="relative w-[75%] max-w-[280px] aspect-[4/3] max-h-[200px] border border-sky-400/30 rounded-2xl flex items-center justify-center bg-sky-500/5">
              <!-- 4 Esquinas Marcadas en Azul Cielo Institucional -->
              <span class="absolute -top-[2px] -left-[2px] w-7 h-7 border-t-4 border-l-4 border-sky-500 rounded-tl-xl shadow-sm"></span>
              <span class="absolute -top-[2px] -right-[2px] w-7 h-7 border-t-4 border-r-4 border-sky-500 rounded-tr-xl shadow-sm"></span>
              <span class="absolute -bottom-[2px] -left-[2px] w-7 h-7 border-b-4 border-l-4 border-sky-500 rounded-bl-xl shadow-sm"></span>
              <span class="absolute -bottom-[2px] -right-[2px] w-7 h-7 border-b-4 border-r-4 border-sky-500 rounded-br-xl shadow-sm"></span>
            </div>

            <!-- Indicador de Enfoque -->
            <div class="mt-3 px-3.5 py-1 rounded-full bg-slate-900/80 backdrop-blur-sm border border-slate-700 text-[11px] font-medium text-slate-100 text-center shadow">
              Ubique el código dentro de las esquinas
            </div>
          </div>

          <!-- Estado de Carga -->
          <div
            v-if="estadoCamara === 'cargando'"
            class="absolute inset-0 bg-slate-900/85 backdrop-blur-sm flex flex-col items-center justify-center text-white p-4 text-center z-30"
          >
            <RefreshCw class="w-8 h-8 text-sky-400 animate-spin mb-2" />
            <p class="text-xs font-semibold">Iniciando sensor óptico de cámara...</p>
          </div>

          <!-- Estado de Error de Cámara -->
          <div
            v-else-if="estadoCamara === 'error'"
            class="absolute inset-0 bg-slate-900/90 backdrop-blur-sm flex flex-col items-center justify-center text-slate-200 p-6 text-center space-y-2 z-30"
          >
            <AlertCircle class="w-8 h-8 text-amber-400 mb-1" />
            <p class="text-xs font-bold text-white">Sensor de cámara no disponible</p>
            <p class="text-[11px] text-slate-300 max-w-xs leading-relaxed">
              {{ mensajeErrorCamara || (soloCamara
                ? 'Habilite los permisos de cámara en su navegador para continuar con la verificación óptica.'
                : 'Habilite los permisos de cámara en su navegador o utilice el teclado numérico alternativo.') }}
            </p>
            <div class="flex items-center gap-2 mt-2">
              <button
                type="button"
                @click="iniciarScanner"
                class="gp-btn gp-btn-secondary !text-xs !py-1.5"
              >
                <RefreshCw class="w-3.5 h-3.5" />
                <span>Reintentar</span>
              </button>
            </div>
          </div>
        </div>

        <!-- Aviso en modo solo cámara (anti-fraude) -->
        <div
          v-if="soloCamara"
          data-testid="aviso-solo-camara-modal"
          class="p-3 rounded-xl bg-sky-50 border border-sky-200 text-[11px] text-sky-900 leading-relaxed"
        >
          Modo de auditoría física estricto: apunte la cámara a la etiqueta Code 128 del bien. El ingreso manual se encuentra deshabilitado.
        </div>

        <!-- Entrada Numérica Directa (15 Dígitos) y Foto (solo cuando NO es modo soloCamara) -->
        <div v-else class="space-y-3 pt-1">
          <!-- Entrada Numérica Directa (15 Dígitos) -->
          <div class="p-3.5 rounded-xl bg-slate-50 border border-slate-200 space-y-2">
            <div class="flex items-center justify-between">
              <label class="text-[11px] font-bold uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
                <Keyboard class="w-3.5 h-3.5 text-sky-600" />
                <span>Ingreso Manual de Código</span>
              </label>
              <span class="text-[10px] font-mono text-slate-400">{{ codigoManual.length }} caracteres</span>
            </div>

            <div class="flex items-center gap-2">
              <input
                ref="inputManualRef"
                type="text"
                maxlength="50"
                v-model="codigoManual"
                @input="alEscribirManual"
                placeholder="Ej. 100000000000017..."
                class="gp-input !py-2 !text-xs font-mono tracking-wider flex-1 !bg-white !border-slate-300 !text-slate-900 focus:!border-sky-500 shadow-sm"
                @keyup.enter="confirmarCodigoManual"
              />
              <button
                type="button"
                @click="confirmarCodigoManual"
                :disabled="!codigoManualValido"
                class="gp-btn gp-btn-primary !text-xs !py-2 !px-4 font-bold"
              >
                <Check class="w-3.5 h-3.5" />
                <span>Confirmar</span>
              </button>
            </div>
          </div>

          <!-- Captura alternativa por imagen/archivo -->
          <div class="flex items-center justify-between text-xs text-slate-500 px-1">
            <label class="text-sky-600 hover:text-sky-700 cursor-pointer font-semibold flex items-center gap-1.5 transition-colors">
              <Camera class="w-4 h-4 text-sky-600" />
              <span>Subir o fotografiar código</span>
              <input
                type="file"
                accept="image/*"
                capture="environment"
                class="hidden"
                @change="procesarFotoArchivo"
              />
            </label>

            <span class="text-[11px] text-slate-400 font-medium">Code 128 &bull; 1D</span>
          </div>
        </div>
      </div>

      <!-- Pie del Modal con Botón Cancelar -->
      <div class="gp-modal-footer border-t border-slate-100 bg-slate-50 px-5 py-3 flex items-center justify-between">
        <span class="text-[11px] text-slate-500">
          Formatos: Code 128 &bull; Code 39 &bull; EAN-13
        </span>
        <button
          type="button"
          @click="cerrar"
          class="gp-btn gp-btn-secondary !text-xs !py-2 !px-5 font-bold"
        >
          Cancelar
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue'
import {
  Scan,
  X,
  Camera,
  Keyboard,
  AlertCircle,
  RefreshCw,
  Check,
  Video
} from 'lucide-vue-next'
import Quagga from '@ericblade/quagga2'
import { notifyAdvertencia, notifyError } from '@/utils/notify'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: true
  },
  soloCamara: {
    type: Boolean,
    default: false
  }
})

// Emisión canónica unificada para vistas consumidoras
const emit = defineEmits([
  'update:modelValue',
  'scan',
  'close',
  'camera-error'
])

const scannerContainerRef = ref(null)
const backdropRef = ref(null)
const modalVisible = ref(true)
const inputManualRef = ref(null)
const estadoCamara = ref('cargando') // 'cargando' | 'activo' | 'error'
const mensajeErrorCamara = ref('')
const codigoManual = ref('')
const dispositivosCamara = ref([])
const idDispositivoSeleccionado = ref(null)

// Candado único atómico de lectura y estados de ejecución
let lecturaBloqueada = false
let cerrandoModal = false
let escaneando = false
let rafId = null
let nativeBarcodeDetector = null
let activeStream = null

const codigoManualValido = computed(() => {
  return codigoManual.value.trim().length >= 1
})

// Reproductor de Audio Beep instantáneo (<0.2s) con Web Audio API pura
function reproducirBeep() {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext
    if (!AudioCtx) return
    const ctx = new AudioCtx()
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.type = 'sine'
    osc.frequency.setValueAtTime(1400, ctx.currentTime) // Tono agudo claro de confirmación (1400 Hz)
    gain.gain.setValueAtTime(0.35, ctx.currentTime)
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.12) // 120ms
    osc.connect(gain)
    gain.connect(ctx.destination)
    osc.start()
    osc.stop(ctx.currentTime + 0.12)
  } catch (err) {
    console.warn('Audio Beep no disponible:', err)
  }
}

function vibrar() {
  try {
    if (navigator.vibrate) {
      navigator.vibrate(80)
    }
  } catch (err) {
    // ignorar fallo de vibración
  }
}

// Inicializar detector nativo si el navegador lo soporta
async function inicializarNativeDetector() {
  if ('BarcodeDetector' in window) {
    try {
      const formats = await window.BarcodeDetector.getSupportedFormats()
      const deseados = ['code_128', 'code_39', 'ean_13', 'itf']
      const disponibles = deseados.filter(f => formats.includes(f))
      if (disponibles.length > 0) {
        nativeBarcodeDetector = new window.BarcodeDetector({ formats: disponibles })
      }
    } catch (e) {
      console.warn('BarcodeDetector no soportado nativamente:', e)
      nativeBarcodeDetector = null
    }
  }
}

// Bucle nativo ultra rápido y ligero con requestAnimationFrame cancelable
function scanFrame() {
  if (!escaneando || lecturaBloqueada) return
  const videoEl = scannerContainerRef.value?.querySelector('video')
  if (videoEl && videoEl.readyState >= 2 && videoEl.videoWidth > 0 && nativeBarcodeDetector) {
    nativeBarcodeDetector.detect(videoEl)
      .then(barcodes => {
        if (!escaneando || lecturaBloqueada) return
        if (barcodes && barcodes.length > 0 && barcodes[0].rawValue) {
          onBarcodeScanned(barcodes[0].rawValue)
          return
        }
        if (escaneando && !lecturaBloqueada) {
          rafId = requestAnimationFrame(scanFrame)
        }
      })
      .catch(() => {
        if (escaneando && !lecturaBloqueada) {
          rafId = requestAnimationFrame(scanFrame)
        }
      })
  } else {
    if (escaneando && !lecturaBloqueada) {
      rafId = requestAnimationFrame(scanFrame)
    }
  }
}

function iniciarLoopNativo(videoEl) {
  if (!nativeBarcodeDetector || !videoEl) return
  detenerLoopNativo()
  escaneando = true
  rafId = requestAnimationFrame(scanFrame)
}

function detenerLoopNativo() {
  escaneando = false
  if (rafId) {
    cancelAnimationFrame(rafId)
    rafId = null
  }
}

// Listar dispositivos de video
async function listarCamaras() {
  if (!navigator.mediaDevices?.enumerateDevices) return
  try {
    const devices = await navigator.mediaDevices.enumerateDevices()
    const videoInputs = devices.filter(d => d.kind === 'videoinput')
    dispositivosCamara.value = videoInputs

    if (videoInputs.length > 0 && !idDispositivoSeleccionado.value) {
      const trasera = videoInputs.find(c =>
        (c.label || '').toLowerCase().includes('back') ||
        (c.label || '').toLowerCase().includes('rear') ||
        (c.label || '').toLowerCase().includes('environment') ||
        (c.label || '').toLowerCase().includes('trasera')
      )
      idDispositivoSeleccionado.value = trasera ? trasera.deviceId : videoInputs[0].deviceId
    }
  } catch (err) {
    console.warn('Aviso listando dispositivos de cámara:', err)
  }
}

// Iniciar decodificador Quagga2 + loop BarcodeDetector nativo
async function iniciarScanner() {
  modalVisible.value = true
  if (backdropRef.value) {
    backdropRef.value.style.display = ''
  }
  estadoCamara.value = 'cargando'
  mensajeErrorCamara.value = ''
  codigoManual.value = ''
  lecturaBloqueada = false
  cerrandoModal = false
  detenerScanner()

  await nextTick()
  if (scannerContainerRef.value) {
    scannerContainerRef.value.innerHTML = ''
  }

  if (typeof window !== 'undefined' && window.isSecureContext === false) {
    estadoCamara.value = 'error'
    mensajeErrorCamara.value = 'El acceso a la cámara desde celular requiere conexión segura HTTPS (inicie con "npm run dev:wifi" y abra https://<IP>:5173).'
    emit('camera-error', mensajeErrorCamara.value)
    return
  }

  await listarCamaras()
  await inicializarNativeDetector()

  const constraints = {
    width: { ideal: 1280 },
    height: { ideal: 720 }
  }

  if (idDispositivoSeleccionado.value) {
    constraints.deviceId = { ideal: idDispositivoSeleccionado.value }
  } else {
    constraints.facingMode = { ideal: 'environment' }
  }

  const quaggaConfig = {
    inputStream: {
      name: 'LiveStream',
      type: 'LiveStream',
      target: scannerContainerRef.value || '#quagga-reader',
      constraints: constraints,
      size: 800,
      area: {
        top: '10%',
        right: '10%',
        left: '10%',
        bottom: '10%'
      }
    },
    locator: {
      patchSize: 'medium',
      halfSample: true
    },
    locate: false,
    numOfWorkers: 0,
    frequency: 20, // 20 cuadros por segundo
    decoder: {
      readers: ['code_128_reader', 'code_39_reader', 'ean_reader']
    }
  }

  Quagga.init(quaggaConfig, (err) => {
    if (err) {
      console.warn('Error al iniciar sensor de cámara con Quagga:', err)
      estadoCamara.value = 'error'
      if (err.name === 'NotAllowedError' || String(err).includes('Permission')) {
        mensajeErrorCamara.value = 'Permiso de cámara denegado. Habilite el acceso a la cámara en su navegador.'
      } else if (err.name === 'NotFoundError' || String(err).includes('device not found')) {
        mensajeErrorCamara.value = 'No se encontró cámara disponible en el equipo.'
      } else {
        mensajeErrorCamara.value = props.soloCamara
          ? 'No se pudo acceder a la cámara del dispositivo. Verifique que exista una cámara activa y con permisos habilitados.'
          : 'No se pudo acceder a la cámara. Ingrese los 15 dígitos manualmente.'
      }
      emit('camera-error', mensajeErrorCamara.value)
      return
    }

    if (lecturaBloqueada) {
      try { Quagga.stop() } catch (e) {}
      return
    }

    try {
      Quagga.start()
      estadoCamara.value = 'activo'
      escaneando = true

      // Guardar referencia directa al stream de la cámara activa
      const videoEl = scannerContainerRef.value?.querySelector('video')
      if (videoEl && videoEl.srcObject) {
        activeStream = videoEl.srcObject
      }

      // Registrar callback de detección de Quagga
      Quagga.onDetected(handleQuaggaDetected)

      // Activar además el motor nativo de BarcodeDetector si existe y asegurar reproducción del video
      nextTick(() => {
        const vEl = scannerContainerRef.value?.querySelector('video')
        if (vEl) {
          if (!activeStream && vEl.srcObject) {
            activeStream = vEl.srcObject
          }
          vEl.setAttribute('autoplay', 'true')
          vEl.setAttribute('muted', 'true')
          vEl.setAttribute('playsinline', 'true')
          vEl.muted = true
          vEl.play().catch(() => {})
          iniciarLoopNativo(vEl)
        }
      })
    } catch (startErr) {
      console.warn('Error en Quagga.start():', startErr)
      estadoCamara.value = 'error'
      mensajeErrorCamara.value = 'Fallo al inicializar transmisión de video.'
    }
  })
}

function handleQuaggaDetected(result) {
  if (lecturaBloqueada || !escaneando) return
  if (!result || !result.codeResult || !result.codeResult.code) return
  const code = String(result.codeResult.code).trim()
  if (code.length < 4) return // Descartar ruidos ópticos espurios (< 4 caracteres)

  // Validar nivel de error promedio si Quagga lo provee
  if (result.codeResult.decodedCodes && result.codeResult.decodedCodes.length > 0) {
    const errorList = result.codeResult.decodedCodes.filter(c => c.error !== undefined).map(c => c.error)
    if (errorList.length > 0) {
      const avgError = errorList.reduce((acc, val) => acc + val, 0) / errorList.length
      if (avgError > 0.25) return // Descartar lecturas con error alto
    }
  }

  onBarcodeScanned(code)
}

async function cambiarCamara() {
  await iniciarScanner()
}

// Acción al detectar código con éxito: Beep, Autocompletado y Auto-cierre garantizado
function onBarcodeScanned(codigoDetectado) {
  if (lecturaBloqueada || cerrandoModal) return
  lecturaBloqueada = true
  cerrandoModal = true
  escaneando = false

  // 1. Detener cámara y Quagga INMEDIATAMENTE mientras el <video> sigue en el DOM
  detenerScanner()

  // 2. Feedback sonoro
  reproducirBeep()
  vibrar()

  // 3. Limpiar código de 15 dígitos
  const rawStr = String(codigoDetectado || '')
  const soloDigitos = rawStr.replace(/\D/g, '')
  const codigoLimpio = soloDigitos.length === 15 ? soloDigitos : (soloDigitos || rawStr.replace(/[\r\n\t\s]/g, '').trim())

  // 4. Ocultar el modal de inmediato en el DOM y en el estado local
  if (backdropRef.value) {
    backdropRef.value.style.display = 'none'
  }
  modalVisible.value = false

  // 5. Emitir síncronamente al padre para que actualice el buscador y desmonte el componente en el mismo tick
  emit('scan', codigoLimpio)
  emit('update:modelValue', false)
  emit('close')
}

// Entrada manual instantánea al completar 15 dígitos
function alEscribirManual() {
  const digits = codigoManual.value.replace(/\D/g, '')
  if (digits.length === 15) {
    lecturaBloqueada = false
    onBarcodeScanned(digits)
  }
}

function confirmarCodigoManual() {
  const code = codigoManual.value.trim()
  if (!code) return
  lecturaBloqueada = false
  onBarcodeScanned(code)
}

// Procesar foto capturada con la cámara o subida de archivo
async function procesarFotoArchivo(event) {
  const file = event.target.files?.[0]
  if (!file) return

  try {
    const objectUrl = URL.createObjectURL(file)

    // Intento 1: BarcodeDetector nativo sobre ImageBitmap si está disponible
    if (nativeBarcodeDetector && window.createImageBitmap) {
      try {
        const bitmap = await createImageBitmap(file)
        const barcodes = await nativeBarcodeDetector.detect(bitmap)
        if (barcodes && barcodes.length > 0 && barcodes[0].rawValue) {
          URL.revokeObjectURL(objectUrl)
          lecturaBloqueada = false
          onBarcodeScanned(barcodes[0].rawValue)
          return
        }
      } catch (errNative) {
        console.warn('Aviso en BarcodeDetector sobre foto:', errNative)
      }
    }

    // Intento 2: Quagga decodeSingle
    Quagga.decodeSingle({
      src: objectUrl,
      numOfWorkers: 0,
      inputStream: {
        size: 800
      },
      decoder: {
        readers: ['code_128_reader', 'code_39_reader', 'ean_reader']
      },
      locate: false
    }, (result) => {
      URL.revokeObjectURL(objectUrl)
      if (result && result.codeResult && result.codeResult.code) {
        lecturaBloqueada = false
        onBarcodeScanned(result.codeResult.code)
      } else {
        notifyAdvertencia('No se pudo decodificar el código de barras en la imagen. Por favor ingrese los 15 dígitos numéricos manualmente.')
      }
    })
  } catch (err) {
    console.warn('Error decodificando foto:', err)
    notifyError('No se pudo procesar la imagen seleccionada. Digite los 15 dígitos manualmente.')
  }
}

function detenerScanner() {
  escaneando = false
  detenerLoopNativo()

  try { Quagga.offDetected(handleQuaggaDetected) } catch (e) {}
  try { Quagga.offProcessed() } catch (e) {}
  try { Quagga.stop() } catch (e) {}

  // Apagar pistas desde activeStream y desde cualquier <video> del contenedor
  try {
    if (activeStream && activeStream.getTracks) {
      activeStream.getTracks().forEach(track => {
        try { track.stop() } catch (e) {}
      })
      activeStream = null
    }
    const videos = scannerContainerRef.value?.querySelectorAll('video') || []
    videos.forEach(v => {
      if (v.srcObject && v.srcObject.getTracks) {
        v.srcObject.getTracks().forEach(t => { try { t.stop() } catch (e) {} })
      }
      try { v.pause() } catch (e) {}
      v.srcObject = null
    })
  } catch (e) {}
}

// Cierre garantizado e incondicional (nunca queda atrapado)
function cerrar() {
  if (cerrandoModal) return
  lecturaBloqueada = true
  cerrandoModal = true
  detenerScanner()
  if (backdropRef.value) {
    backdropRef.value.style.display = 'none'
  }
  modalVisible.value = false
  emit('update:modelValue', false)
  emit('close')
}

// Atajo global con tecla Escape
function manejarTeclaEscape(event) {
  if (event.key === 'Escape' || event.key === 'Esc') {
    cerrar()
  }
}

onMounted(() => {
  window.addEventListener('keydown', manejarTeclaEscape)
  iniciarScanner()
  if (!props.soloCamara) {
    nextTick(() => {
      inputManualRef.value?.focus()
    })
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', manejarTeclaEscape)
  if (!cerrandoModal) {
    detenerScanner()
  }
})
</script>

<style scoped>
:deep(#quagga-reader) {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

:deep(#quagga-reader video) {
  width: 100% !important;
  height: 100% !important;
  object-fit: cover !important;
  border-radius: 0.75rem;
}

:deep(#quagga-reader canvas.drawingBuffer) {
  position: absolute;
  top: 0;
  left: 0;
  width: 100% !important;
  height: 100% !important;
  pointer-events: none;
}
</style>
