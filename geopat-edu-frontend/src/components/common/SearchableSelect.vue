<template>
  <div class="relative w-full" ref="containerRef">
    <!-- Botón / Caja de Selección Principal -->
    <div
      type="button"
      data-testid="searchable-select-trigger"
      :title="selectedOption ? obtenerTituloOpcion(selectedOption) : placeholder"
      @click="toggleDropdown"
      :class="[
        'w-full px-3.5 py-2.5 rounded-xl border text-sm flex items-center justify-between cursor-pointer transition-all select-none',
        disabled ? 'bg-slate-100 border-slate-300 text-slate-400 cursor-not-allowed opacity-75' : 'bg-white border-slate-300 text-slate-800 hover:border-sky-500 focus:border-sky-500',
        isOpen ? 'ring-2 ring-sky-500/20 border-sky-500 shadow-sm' : ''
      ]"
    >
      <div class="flex items-center gap-2 min-w-0 pr-2 flex-1">
        <template v-if="selectedOption">
          <span class="font-semibold text-slate-800 truncate">{{ selectedOption.label }}</span>
          <span
            v-if="selectedOption.badge && !esBadgeLargo(selectedOption.badge)"
            class="gp-badge gp-badge-info text-[10px] shrink-0"
          >
            {{ selectedOption.badge }}
          </span>
        </template>
        <span v-else class="text-slate-400 font-normal truncate">
          {{ placeholder }}
        </span>
      </div>

      <div class="flex items-center gap-1.5 shrink-0 text-slate-400">
        <button
          v-if="selectedOption && !disabled && allowClear && !esValorLimpio"
          type="button"
          @click.stop="clearSelection"
          class="p-0.5 rounded-full hover:bg-slate-100 text-slate-400 hover:text-slate-600 transition-colors"
          title="Limpiar selección"
        >
          <X :size="14" />
        </button>
        <ChevronDown
          :size="16"
          class="transition-transform duration-200"
          :class="{ 'rotate-180': isOpen }"
        />
      </div>
    </div>

    <!-- Menú Desplegable Flotante (inline por defecto; Teleport opcional para tablas con overflow) -->
    <Teleport to="body" :disabled="!teleportToBody">
      <div
        v-if="isOpen && !disabled"
        ref="dropdownRef"
        data-testid="searchable-select-dropdown"
        :style="panelStyle"
        :class="teleportToBody
          ? 'fixed z-[9999] max-w-[calc(100vw-1.5rem)] bg-white rounded-xl shadow-xl border border-slate-200 overflow-hidden text-slate-800'
          : 'absolute z-50 mt-1.5 w-full max-w-full bg-white rounded-xl shadow-xl border border-slate-200 overflow-hidden text-slate-800 animate-in fade-in zoom-in-95 duration-100'"
      >
        <!-- Input de Búsqueda Rápida en Tiempo Real -->
        <div class="p-2 border-b border-slate-100 bg-slate-50/70">
          <div class="relative">
            <input
              ref="searchInputRef"
              v-model.trim="searchQuery"
              type="text"
              :placeholder="searchPlaceholder"
              class="w-full pl-8 pr-3 py-1.5 rounded-lg border border-slate-200 bg-white text-xs text-slate-800 placeholder-slate-400 focus:outline-none focus:ring-1 focus:ring-sky-500 focus:border-sky-500"
              @keydown.esc="closeDropdown"
            />
            <Search :size="14" class="text-slate-400 absolute left-2.5 top-2" />
          </div>
        </div>

        <!-- Lista Scrollable de Opciones -->
        <div class="max-h-72 overflow-y-auto p-1.5">
          <button
            v-for="opt in filteredOptions"
            :key="String(opt.value)"
            type="button"
            data-testid="searchable-select-option"
            :title="obtenerTituloOpcion(opt)"
            :disabled="Boolean(opt.disabled)"
            @click="selectOption(opt)"
            class="w-full text-left py-2.5 px-3 rounded-lg text-xs transition-colors flex items-start justify-between gap-2 border-b border-slate-100/80 last:border-b-0"
            :class="opt.disabled
              ? 'opacity-45 cursor-not-allowed text-slate-400'
              : (esSeleccionado(opt)
                ? 'bg-sky-50 text-sky-900 font-bold border-sky-200/60'
                : 'hover:bg-slate-50 text-slate-700')"
          >
            <!-- Layout vertical apilado cuando el badge es largo (> 14 chars) -->
            <div
              v-if="esBadgeLargo(opt.badge)"
              data-testid="option-content"
              class="min-w-0 flex-1 flex flex-col items-start gap-1"
            >
              <span
                data-testid="option-label"
                class="w-full font-medium whitespace-normal break-words leading-snug"
              >
                {{ opt.label }}
              </span>
              <span
                data-testid="option-badge"
                class="gp-badge gp-badge-info text-[10px] leading-tight max-w-full whitespace-normal px-2 py-0.5"
              >
                {{ opt.badge }}
              </span>
              <p
                v-if="opt.sublabel"
                class="text-[11px] text-slate-400 font-normal whitespace-normal break-words leading-snug"
              >
                {{ opt.sublabel }}
              </p>
            </div>

            <!-- Layout horizontal limpio cuando el badge es corto (<= 14 chars) o no existe -->
            <div
              v-else
              data-testid="option-content"
              class="min-w-0 flex-1"
            >
              <div class="flex items-start justify-between gap-2">
                <span
                  data-testid="option-label"
                  class="min-w-0 flex-1 whitespace-normal break-words leading-snug"
                >
                  {{ opt.label }}
                </span>
                <span
                  v-if="opt.badge"
                  data-testid="option-badge"
                  class="gp-badge gp-badge-info text-[10px] leading-tight shrink-0 mt-0.5 py-0.5 px-2"
                >
                  {{ opt.badge }}
                </span>
              </div>
              <p
                v-if="opt.sublabel"
                class="text-[11px] text-slate-400 font-normal whitespace-normal break-words leading-snug mt-0.5"
              >
                {{ opt.sublabel }}
              </p>
            </div>

            <Check v-if="esSeleccionado(opt)" :size="14" class="text-sky-600 shrink-0 mt-0.5" />
          </button>

          <!-- Mensaje de Sin Resultados -->
          <div
            v-if="filteredOptions.length === 0"
            class="py-6 px-3 text-center text-slate-400 text-xs"
          >
            <slot name="empty" :query="searchQuery" :close="closeDropdown">
              <Search :size="20" class="mx-auto mb-1.5 text-slate-300 opacity-60" />
              <p class="font-medium">{{ emptyMessage }}</p>
              <p class="text-[11px] text-slate-400 mt-0.5">Intente con otro término o código SIE</p>
            </slot>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import { Search, ChevronDown, Check, X } from 'lucide-vue-next'

const props = defineProps({
  modelValue: {
    type: [String, Number, null],
    default: null
  },
  options: {
    type: Array,
    default: () => []
  },
  placeholder: {
    type: String,
    default: 'Seleccione una opción...'
  },
  searchPlaceholder: {
    type: String,
    default: 'Buscar por nombre o código...'
  },
  disabled: {
    type: Boolean,
    default: false
  },
  allowClear: {
    type: Boolean,
    default: true
  },
  clearValue: {
    type: [String, Number, null],
    default: null
  },
  teleportToBody: {
    type: Boolean,
    default: false
  },
  emptyMessage: {
    type: String,
    default: 'No se encontraron resultados'
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const containerRef = ref(null)
const dropdownRef = ref(null)
const searchInputRef = ref(null)
const isOpen = ref(false)
const searchQuery = ref('')
const panelStyle = ref({})

const BADGE_LARGO_UMBRAL = 14
const ANCHO_MINIMO_PANEL = 320

function esBadgeLargo(badge) {
  return Boolean(badge && String(badge).trim().length > BADGE_LARGO_UMBRAL)
}

function esSeleccionado(opt) {
  if (!opt) return false
  return opt.value === props.modelValue || (props.modelValue != null && String(opt.value) === String(props.modelValue))
}

function obtenerTituloOpcion(opt) {
  if (!opt) return ''
  const partes = [opt.label]
  if (opt.badge) partes.push(`[${opt.badge}]`)
  if (opt.sublabel) partes.push(`— ${opt.sublabel}`)
  return partes.filter(Boolean).join(' ')
}

const esValorLimpio = computed(() => {
  if (props.clearValue === null || props.clearValue === undefined) {
    return props.modelValue === null || props.modelValue === undefined || props.modelValue === ''
  }
  return props.modelValue === props.clearValue || String(props.modelValue) === String(props.clearValue)
})

const selectedOption = computed(() => {
  if (props.modelValue === null || props.modelValue === undefined || props.modelValue === '') return null
  return props.options.find(opt => opt.value === props.modelValue || String(opt.value) === String(props.modelValue)) || null
})

const filteredOptions = computed(() => {
  if (!searchQuery.value) return props.options
  const q = searchQuery.value.toLowerCase()
  return props.options.filter(opt => {
    const matchLabel = (opt.label || '').toLowerCase().includes(q)
    const matchSublabel = (opt.sublabel || '').toLowerCase().includes(q)
    const matchBadge = (opt.badge || '').toLowerCase().includes(q)
    return matchLabel || matchSublabel || matchBadge
  })
})

function actualizarPosicionPanel() {
  if (!containerRef.value) return
  const rect = containerRef.value.getBoundingClientRect()
  const viewportWidth = typeof window !== 'undefined' && window.innerWidth > 0 ? window.innerWidth : 1280
  const maxWidth = Math.max(220, viewportWidth - 24)
  const panelWidth = Math.min(Math.max(rect.width, ANCHO_MINIMO_PANEL), maxWidth)

  if (props.teleportToBody) {
    let left = rect.left
    if (left + panelWidth > viewportWidth - 12) {
      left = Math.max(12, viewportWidth - panelWidth - 12)
    }
    panelStyle.value = {
      top: `${rect.bottom + 4}px`,
      left: `${left}px`,
      width: `${panelWidth}px`
    }
    return
  }

  // Modo inline (position: absolute respecto a containerRef):
  // Garantiza ancho mínimo legible (>= 320px) sin desbordar el borde derecho del viewport.
  let offsetLeft = 0
  if (rect.left + panelWidth > viewportWidth - 12) {
    const excesoDerecha = rect.left + panelWidth - (viewportWidth - 12)
    offsetLeft = -Math.min(excesoDerecha, Math.max(0, rect.left - 12))
  }
  panelStyle.value = {
    left: `${offsetLeft}px`,
    width: `${panelWidth}px`
  }
}

function toggleDropdown() {
  if (props.disabled) return
  if (isOpen.value) {
    closeDropdown()
  } else {
    openDropdown()
  }
}

function openDropdown() {
  isOpen.value = true
  searchQuery.value = ''
  actualizarPosicionPanel()
  nextTick(() => {
    actualizarPosicionPanel()
    searchInputRef.value?.focus()
  })
}

function closeDropdown() {
  isOpen.value = false
  searchQuery.value = ''
}

function selectOption(opt) {
  if (opt?.disabled) return
  emit('update:modelValue', opt.value)
  emit('change', opt)
  closeDropdown()
}

function clearSelection() {
  emit('update:modelValue', props.clearValue)
  emit('change', null)
}

function handleClickOutside(event) {
  const dentroContenedor = containerRef.value && containerRef.value.contains(event.target)
  const dentroDropdown = dropdownRef.value && dropdownRef.value.contains(event.target)
  if (!dentroContenedor && !dentroDropdown) {
    closeDropdown()
  }
}

function handleViewportChange() {
  if (isOpen.value) {
    actualizarPosicionPanel()
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
  window.addEventListener('resize', handleViewportChange)
  window.addEventListener('scroll', handleViewportChange, true)
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
  window.removeEventListener('resize', handleViewportChange)
  window.removeEventListener('scroll', handleViewportChange, true)
})
</script>

