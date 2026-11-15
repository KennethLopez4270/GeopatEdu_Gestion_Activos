<template>
  <div class="code128-card p-4 rounded-xl border border-slate-200 bg-white shadow-sm flex flex-col items-center text-center">
    <!-- Cabecera Institucional GAMLP -->
    <div class="w-full flex items-center justify-between border-b border-slate-100 pb-2 mb-3">
      <div class="flex items-center gap-1.5 text-slate-700">
        <Barcode class="w-4 h-4 text-slate-800" />
        <span class="text-[11px] font-black uppercase tracking-wider text-slate-800">GAMLP &bull; UBM CUSTODIA ESCOLAR</span>
      </div>
      <span class="text-[10px] font-mono px-2 py-0.5 rounded bg-slate-100 text-slate-600 font-semibold border border-slate-200">
        Code 128 ISO/IEC 15417
      </span>
    </div>

    <!-- Contenedor Imprimible del Código de Barras Oficial -->
    <div id="etiqueta-code128" class="p-3 bg-white rounded-lg border border-slate-200/80 flex flex-col items-center w-full max-w-[340px]">
      <div class="text-[10px] font-bold text-slate-500 uppercase tracking-widest mb-1">
        GOBIERNO AUTÓNOMO MUNICIPAL DE LA PAZ
      </div>

      <!-- Renderizado SVG real mediante JsBarcode con Quiet Zone >= 18px -->
      <div class="w-full flex items-center justify-center my-1 overflow-hidden bg-white p-1 rounded">
        <svg
          ref="svgRef"
          class="w-full max-w-[320px] h-[64px] select-none block"
        ></svg>
      </div>

      <!-- Número de 15 Dígitos Numéricos Puros -->
      <div class="font-mono text-sm font-black tracking-[0.22em] text-slate-900 mt-1 select-all">
        {{ codigoNormalizado }}
      </div>
      <div class="text-[9px] text-slate-400 font-semibold uppercase tracking-wider mt-0.5">
        Patrimonio Municipal Escolar Inmutable
      </div>
    </div>

    <!-- Barra de Acciones: Imprimir Etiqueta y Copiar Código -->
    <div class="w-full flex items-center justify-center gap-2 mt-3 pt-2 border-t border-slate-100">
      <button
        type="button"
        @click="imprimirEtiqueta"
        class="gp-btn gp-btn-secondary !text-xs !py-1.5 flex items-center gap-1.5"
        title="Imprimir etiqueta física oficial en 1 sola página"
      >
        <Printer class="w-3.5 h-3.5" />
        <span>Imprimir Etiqueta Code 128</span>
      </button>

      <button
        type="button"
        @click="copiarCodigo"
        class="gp-btn gp-btn-neutral !text-xs !py-1.5 flex items-center gap-1.5"
        title="Copiar los 15 dígitos al portapapeles"
      >
        <Check v-if="copiado" class="w-3.5 h-3.5 text-emerald-600" />
        <Copy v-else class="w-3.5 h-3.5" />
        <span>{{ copiado ? 'Copiado' : 'Copiar' }}</span>
      </button>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { Barcode, Printer, Copy, Check } from 'lucide-vue-next'
import JsBarcode from 'jsbarcode'

const props = defineProps({
  codigo: {
    type: [String, Number],
    required: true,
    default: '100000000000017'
  },
  nombreBien: {
    type: String,
    default: ''
  }
})

const svgRef = ref(null)
const copiado = ref(false)

function calcularLuhn15(primeros14) {
  let sum = 0
  for (let i = primeros14.length - 1; i >= 0; i--) {
    let d = parseInt(primeros14[i], 10)
    let duplicar = (primeros14.length - 1 - i) % 2 === 0
    if (duplicar) {
      d *= 2
    }
    sum += d
  }
  let rem = sum % 10
  return (10 - rem) % 10
}

// Normalización estricta del código patrimonial a 15 dígitos numéricos puros
const codigoNormalizado = computed(() => {
  const raw = String(props.codigo || '').trim()
  const digits = raw.replace(/\D/g, '')
  if (digits.length === 15) return digits
  if (digits.length > 0 && digits.length < 15) {
    const seq = parseInt(digits, 10) || 1
    const base14 = '10' + String(seq).padStart(12, '0')
    return base14 + calcularLuhn15(base14)
  }
  return raw || '100000000000017'
})

// Generación del código de barras real ISO/IEC 15417 mediante JsBarcode
function generarCodigoBarrasReal() {
  if (!svgRef.value) return

  const texto = codigoNormalizado.value
  try {
    JsBarcode(svgRef.value, texto, {
      format: 'CODE128',
      width: 2,
      height: 56,
      displayValue: false, // Tipografía renderizada con estilos oficiales GAMLP
      margin: 18, // Margen lateral blanco (Quiet Zone > 16px) para lectura instantánea
      background: '#ffffff',
      lineColor: '#000000'
    })
  } catch (err) {
    console.warn('Aviso al generar código de barras con JsBarcode:', err)
  }
}

watch(
  () => codigoNormalizado.value,
  () => {
    nextTick(() => generarCodigoBarrasReal())
  }
)

onMounted(() => {
  nextTick(() => generarCodigoBarrasReal())
})

// Función para imprimir la etiqueta oficial en exactamente 1 SOLA PÁGINA
function imprimirEtiqueta() {
  const printWindow = window.open('', '_blank')
  if (!printWindow) {
    window.print()
    return
  }

  const svgElemento = svgRef.value ? svgRef.value.outerHTML : ''

  const html = `
    <!DOCTYPE html>
    <html>
      <head>
        <meta charset="UTF-8">
        <title>Etiqueta Code 128 - ${codigoNormalizado.value}</title>
        <style>
          @page {
            size: auto;
            margin: 0mm;
          }
          * {
            box-sizing: border-box;
            -webkit-print-color-adjust: exact !important;
            print-color-adjust: exact !important;
          }
          html, body {
            margin: 0;
            padding: 0;
            background: #ffffff;
            color: #0f172a;
            font-family: Arial, -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            display: flex;
            align-items: center;
            justify-content: center;
          }
          .etiqueta-wrapper {
            width: 78mm;
            max-width: 100%;
            padding: 3.5mm 4mm 3mm 4mm;
            border: 1px dashed #94a3b8;
            border-radius: 4px;
            text-align: center;
            background: #ffffff;
            page-break-inside: avoid !important;
            break-inside: avoid !important;
            page-break-after: avoid !important;
            page-break-before: avoid !important;
            margin: 4mm auto;
          }
          .title {
            font-size: 8pt;
            font-weight: 900;
            letter-spacing: 0.5px;
            color: #0f172a;
            line-height: 1.1;
            margin-bottom: 1.5px;
            text-transform: uppercase;
          }
          .subtitle {
            font-size: 6.5pt;
            font-weight: 600;
            color: #475569;
            line-height: 1.1;
            margin-bottom: 2mm;
            text-transform: uppercase;
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
          }
          .barcode-box {
            width: 100%;
            height: 38px;
            margin: 0 auto;
            display: flex;
            align-items: center;
            justify-content: center;
          }
          svg {
            width: 100%;
            height: 100%;
            display: block;
          }
          .code {
            font-family: 'Courier New', Courier, monospace;
            font-size: 9.5pt;
            font-weight: 900;
            letter-spacing: 2px;
            color: #0f172a;
            margin-top: 2px;
            line-height: 1.1;
          }
        </style>
      </head>
      <body>
        <div class="etiqueta-wrapper">
          <div class="title">GAMLP &bull; UBM CUSTODIA ESCOLAR</div>
          <div class="subtitle">${props.nombreBien || 'ACTIVO PATRIMONIAL ESCOLAR'}</div>
          <div class="barcode-box">
            ${svgElemento}
          </div>
          <div class="code">${codigoNormalizado.value}</div>
        </div>
        <script>
          window.onload = function() {
            window.print();
            setTimeout(function() { window.close(); }, 600);
          };
        <\/script>
      </body>
    </html>
  `
  printWindow.document.write(html)
  printWindow.document.close()
}

async function copiarCodigo() {
  try {
    await navigator.clipboard.writeText(codigoNormalizado.value)
    copiado.value = true
    setTimeout(() => {
      copiado.value = false
    }, 2000)
  } catch (err) {
    console.warn('Error al copiar al portapapeles:', err)
  }
}
</script>

<style scoped>
.code128-card {
  min-width: 280px;
}
</style>
