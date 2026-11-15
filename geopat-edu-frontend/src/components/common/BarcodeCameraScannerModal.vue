<template>
  <div
    class="gp-modal-backdrop fixed inset-0 z-[9999] bg-slate-950/85 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto"
    @click.self="cerrar"
  >
    <div
      class="gp-modal relative w-full max-w-lg bg-slate-900 border border-slate-700 rounded-2xl text-white overflow-hidden shadow-2xl my-auto"
      role="dialog"
      aria-modal="true"
    >
      <!-- Encabezado del Escáner -->
      <div class="gp-modal-header border-b border-slate-800 bg-slate-950 px-4 py-3 flex items-center justify-between">
        <div class="flex items-center gap-2">
          <div class="p-1.5 rounded-lg bg-sky-500/10 text-sky-400 border border-sky-500/20">
            <Scan class="w-4 h-4" />
          </div>
          <div>
            <h3 class="text-sm font-bold text-white">Escáner de Código de Barras Lineal</h3>
            <p class="text-[11px] text-slate-400">Code 128 &bull; 15 Dígitos Numéricos Puros UBM</p>
          </div>
        </div>
        <button
          type="button"
          @click="cerrar"
          class="p-1.5 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors"
          title="Cerrar modal (Esc)"
        >
          <X class="w-5 h-5" />
        </button>
      </div>

      <!-- Cuerpo del Modal: Visor Quagga2 + BarcodeDetector -->
      <div class="p-4 space-y-4 bg-slate-950">
        <!-- Selector de Cámara si existen múltiples dispositivos -->
        <div v-if="dispositivosCamara.length > 1" class="flex items-center gap-2 text-xs">
          <Video class="w-4 h-4 text-sky-400 shrink-0" />
          <span class="text-slate-400 text-[11px] shrink-0">Cámara:</span>
          <select
            v-model="idDispositivoSeleccionado"
            @change="cambiarCamara"
            class="w-full bg-slate-900 border border-slate-700 rounded-lg py-1 px-2 text-xs text-slate-200 focus:outline-none focus:border-sky-500"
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

        <!-- Contenedor del Visor de Escáner -->
        <div class="relative w-full aspect-video bg-black rounded-2xl overflow-hidden border border-slate-800 flex items-center justify-center">
          <!-- Div contenedor montado por Quagga -->
          <div id="quagga-reader" ref="scannerContainerRef" class="w-full h-full"></div>

          <!-- Capa de Superposición con Visor Rectangular Horizontal 1D y Línea Láser Roja -->
          <div
            v-if="estadoCamara === 'activo'"
            class="absolute inset-0 pointer-events-none flex flex-col items-center justify-center p-4 z-20"
          >
            <!-- Marco Rectangular 1D -->
            <div class="relative w-[85%] max-w-[340px] h-[90px] border-2 border-sky-400/90 rounded-xl shadow-[0_0_0_9999px_rgba(0,0,0,0.55)] flex items-center justify-center overflow-hidden">
              <span class="absolute top-0 left-0 w-3 h-3 border-t-2 border-l-2 border-white"></span>
              <span class="absolute top-0 right-0 w-3 h-3 border-t-2 border-r-2 border-white"></span>
              <span class="absolute bottom-0 left-0 w-3 h-3 border-b-2 border-l-2 border-white"></span>
              <span class="absolute bottom-0 right-0 w-3 h-3 border-b-2 border-r-2 border-white"></span>

              <!-- Línea Láser Roja Animada Horizontal -->
              <div class="laser-line"></div>
            </div>

            <!-- Indicador de Enfoque -->
            <div class="mt-4 px-3 py-1 rounded-full bg-slate-900/90 border border-slate-700/80 text-[11px] font-medium text-slate-200 text-center shadow">
              Enfoque las barras lineales Code 128 (Lectura instantánea)
            </div>
          </div>

          <!-- Estado de Carga -->
          <div
            v-if="estadoCamara === 'cargando'"
            class="absolute inset-0 bg-slate-950/90 flex flex-col items-center justify-center text-slate-300 p-4 text-center z-30"
          >
            <RefreshCw class="w-8 h-8 text-sky-400 animate-spin mb-2" />
            <p class="text-xs font-semibold">Iniciando sensor óptico de cámara...</p>
          </div>

          <!-- Estado de Error de Cámara -->
          <div
            v-else-if="estadoCamara === 'error'"
            class="absolute inset-0 bg-slate-950/95 flex flex-col items-center justify-center text-slate-300 p-6 text-center space-y-2 z-30"
          >
            <AlertCircle class="w-8 h-8 text-amber-400 mb-1" />
            <p class="text-xs font-bold text-white">Sensor de cámara no disponible</p>
            <p class="text-[11px] text-slate-400 max-w-xs leading-relaxed">
              {{ mensajeErrorCamara || 'Habilite los permisos de cámara en su navegador o utilice el teclado numérico alternativo.' }}
            </p>
            <div class="flex items-center gap-2 mt-2">
              <button
                type="button"
                @click="iniciarScanner"
                class="gp-btn gp-btn-secondary !text-xs !py-1"
              >
                <RefreshCw class="w-3.5 h-3.5" />
                <span>Reintentar</span>
              </button>
            </div>
          </div>
        </div>

        <!-- Opciones Alternativas de Captura: Teclado Numérico y Fotografía -->
        <div class="space-y-3 pt-1">
          <!-- Entrada Numérica Directa (15 Dígitos) -->
          <div class="p-3 rounded-xl bg-slate-900 border border-slate-800 space-y-2">
            <div class="flex items-center justify-between">
              <label class="text-[11px] font-bold uppercase tracking-wider text-slate-300 flex items-center gap-1.5">
                <Keyboard class="w-3.5 h-3.5 text-sky-400" />
                <span>Ingreso Numérico Manual (15 Dígitos)</span>
              </label>
              <span class="text-[10px] font-mono text-slate-400">{{ codigoManual.length }} / 15</span>
            </div>

            <div class="flex items-center gap-2">
              <input
                ref="inputManualRef"
                type="text"
                inputmode="numeric"
                maxlength="15"
                v-model="codigoManual"
                @input="alEscribirManual"
                placeholder="Ej. 100000000000017..."
                class="gp-input !py-2 !text-xs font-mono tracking-wider flex-1 !bg-slate-950 !border-slate-700 !text-white focus:!border-sky-500"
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

          <!-- Captura por Imagen y Pruebas Rápidas -->
          <div class="flex flex-col sm:flex-row sm:items-center justify-between text-xs text-slate-400 gap-2 px-1">
            <label class="text-sky-400 hover:text-sky-300 cursor-pointer font-semibold flex items-center gap-1.5">
              <Camera class="w-4 h-4 text-sky-400" />
              <span>Capturar Imagen del Código</span>
              <input
                type="file"
                accept="image/*"
                capture="environment"
                class="hidden"
                @change="procesarFotoArchivo"
              />
            </label>

            <!-- Píldoras con Códigos de Prueba Semilla 15 Dígitos -->
            <div class="flex items-center gap-1.5">
              <span class="text-[10px] text-slate-500">Prueba Rápida:</span>
              <button
                type="button"
                @click="seleccionarCodigoPrueba('100000000000017')"
                class="text-[10px] font-mono bg-slate-800 hover:bg-slate-700 text-sky-300 px-2 py-0.5 rounded border border-slate-700 transition-colors"
                title="Cargar activo 1 (Copacabana - Pupitre)"
              >
                ...00017
              </button>
              <button
                type="button"
                @click="seleccionarCodigoPrueba('100000000000025')"
                class="text-[10px] font-mono bg-slate-800 hover:bg-slate-700 text-sky-300 px-2 py-0.5 rounded border border-slate-700 transition-colors"
                title="Cargar activo 2 (Copacabana - Silla)"
              >
                ...00025
              </button>
              <button
                type="button"
                @click="seleccionarCodigoPrueba('100000000000033')"
                class="text-[10px] font-mono bg-slate-800 hover:bg-slate-700 text-sky-300 px-2 py-0.5 rounded border border-slate-700 transition-colors"
                title="Cargar activo 3 (Copacabana - Pizarra)"
              >
                ...00033
              </button>
            </div>
          </div>
        </div>
      </div>

      <!-- Pie del Modal con Botón Cancelar -->
      <div class="gp-modal-footer border-t border-slate-800 bg-slate-950 px-4 py-3 flex items-center justify-between">
        <span class="text-[11px] text-slate-400">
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

// Emisión compatible para todas las vistas padre
const emit = defineEmits(['scan', 'detected', 'detectado', 'close', 'cerrar'])

const scannerContainerRef = ref(null)
const inputManualRef = ref(null)
const estadoCamara = ref('cargando') // 'cargando' | 'activo' | 'error'
const mensajeErrorCamara = ref('')
const codigoManual = ref('')
const dispositivosCamara = ref([])
const idDispositivoSeleccionado = ref(null)
const yaEscaneado = ref(false)

let nativeBarcodeDetector = null
let nativeScanInterval = null

const codigoManualValido = computed(() => {
  const digits = codigoManual.value.replace(/\D/g, '')
  return digits.length >= 4 // Permite 15 dígitos o secuencias directas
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

// Bucle ultra rápido de detección nativa sobre el elemento <video>
function iniciarLoopNativo(videoEl) {
  if (!nativeBarcodeDetector || !videoEl) return

  detenerLoopNativo()
  nativeScanInterval = setInterval(async () => {
    if (yaEscaneado.value) {
      detenerLoopNativo()
      return
    }
    if (!videoEl || videoEl.readyState < 2) return

    try {
      const barcodes = await nativeBarcodeDetector.detect(videoEl)
      if (barcodes && barcodes.length > 0 && barcodes[0].rawValue) {
        onBarcodeScanned(barcodes[0].rawValue)
      }
    } catch (e) {
      // Ignorar fallos de cuadros intermedios sin barras legibles
    }
  }, 80) // 80ms de escaneo ultra veloz
}

function detenerLoopNativo() {
  if (nativeScanInterval) {
    clearInterval(nativeScanInterval)
    nativeScanInterval = null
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
  estadoCamara.value = 'cargando'
  mensajeErrorCamara.value = ''
  detenerScanner()

  await nextTick()
  await listarCamaras()
  await inicializarNativeDetector()

  const constraints = {
    width: { min: 640, ideal: 1280 },
    height: { min: 480, ideal: 720 }
  }

  if (idDispositivoSeleccionado.value) {
    constraints.deviceId = { exact: idDispositivoSeleccionado.value }
  } else {
    constraints.facingMode = 'environment'
  }

  const quaggaConfig = {
    inputStream: {
      name: 'LiveStream',
      type: 'LiveStream',
      target: scannerContainerRef.value || '#quagga-reader',
      constraints: constraints,
      area: {
        top: '15%',
        right: '10%',
        left: '10%',
        bottom: '15%'
      }
    },
    locator: {
      patchSize: 'medium',
      halfSample: true
    },
    numOfWorkers: 2,
    frequency: 20, // 20 cuadros por segundo
    decoder: {
      readers: ['code_128_reader', 'code_39_reader', 'ean_reader']
    },
    locate: true
  }

  Quagga.init(quaggaConfig, (err) => {
    if (err) {
      console.warn('Error al iniciar sensor de cámara con Quagga:', err)
      estadoCamara.value = 'error'
      if (err.name === 'NotAllowedError' || String(err).includes('Permission')) {
        mensajeErrorCamara.value = 'Permiso de cámara denegado. Habilite el acceso en su navegador.'
      } else if (err.name === 'NotFoundError' || String(err).includes('device not found')) {
        mensajeErrorCamara.value = 'No se encontró cámara disponible en el equipo.'
      } else {
        mensajeErrorCamara.value = 'No se pudo acceder a la cámara. Ingrese los 15 dígitos manualmente.'
      }
      return
    }

    try {
      Quagga.start()
      estadoCamara.value = 'activo'

      // Registrar callback de detección de Quagga
      Quagga.onDetected(handleQuaggaDetected)

      // Activar además el motor nativo de BarcodeDetector si existe
      nextTick(() => {
        const videoEl = scannerContainerRef.value?.querySelector('video')
        if (videoEl) {
          iniciarLoopNativo(videoEl)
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
  if (yaEscaneado.value) return
  if (!result || !result.codeResult || !result.codeResult.code) return
  onBarcodeScanned(result.codeResult.code)
}

async function cambiarCamara() {
  await iniciarScanner()
}

// Acción al detectar código con éxito: Beep, Autocompletado y Auto-cierre sin clics intermedios
function onBarcodeScanned(codigoDetectado) {
  if (yaEscaneado.value) return
  yaEscaneado.value = true

  // 1. Emitir Beep de confirmación y vibración
  reproducirBeep()
  vibrar()

  const limpio = String(codigoDetectado || '').trim()

  // 2. Detener sensores de inmediato
  detenerScanner()

  // 3. Emitir eventos con el código al componente padre
  emit('scan', limpio)
  emit('detected', limpio)
  emit('detectado', limpio)

  // 4. Cerrar el modal automáticamente
  emit('close')
  emit('cerrar')
}

// Entrada manual instantánea al completar 15 dígitos
function alEscribirManual() {
  const digits = codigoManual.value.replace(/\D/g, '')
  if (digits.length === 15) {
    onBarcodeScanned(digits)
  }
}

function confirmarCodigoManual() {
  if (!codigoManualValido.value) return
  onBarcodeScanned(codigoManual.value)
}

function seleccionarCodigoPrueba(codigo) {
  codigoManual.value = codigo
  onBarcodeScanned(codigo)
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
      locate: true
    }, (result) => {
      URL.revokeObjectURL(objectUrl)
      if (result && result.codeResult && result.codeResult.code) {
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
  detenerLoopNativo()

  try {
    Quagga.offDetected(handleQuaggaDetected)
  } catch (e) {
    // ignorar
  }

  try {
    Quagga.stop()
  } catch (e) {
    // ignorar si no estaba iniciado
  }

  // Detener pistas del MediaStream en el video si existen
  try {
    const videoEl = scannerContainerRef.value?.querySelector('video')
    if (videoEl && videoEl.srcObject) {
      const stream = videoEl.srcObject
      if (stream && stream.getTracks) {
        stream.getTracks().forEach(track => track.stop())
      }
      videoEl.srcObject = null
    }
  } catch (e) {
    // ignorar
  }
}

// Cierre garantizado e incondicional (nunca queda atrapado)
function cerrar() {
  try {
    detenerScanner()
  } catch (e) {
    console.warn('Aviso al cerrar escáner:', e)
  }
  emit('close')
  emit('cerrar')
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
  nextTick(() => {
    inputManualRef.value?.focus()
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', manejarTeclaEscape)
  detenerScanner()
})
</script>

<style scoped>
.laser-line {
  position: absolute;
  width: 100%;
  height: 2px;
  background-color: #ef4444;
  box-shadow: 0 0 8px #ef4444, 0 0 16px #f87171;
  animation: scanLaser 1.8s ease-in-out infinite alternate;
}

@keyframes scanLaser {
  0% {
    top: 5%;
  }
  100% {
    top: 90%;
  }
}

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
