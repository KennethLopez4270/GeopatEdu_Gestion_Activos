<template>
  <div class="relative w-full" ref="containerRef">
    <!-- Botón / Caja de Selección Principal -->
    <div
      type="button"
      @click="toggleDropdown"
      :class="[
        'w-full px-3.5 py-2.5 rounded-xl border text-sm flex items-center justify-between cursor-pointer transition-all select-none',
        disabled ? 'bg-slate-100 border-slate-300 text-slate-400 cursor-not-allowed opacity-75' : 'bg-white border-slate-300 text-slate-800 hover:border-sky-500 focus:border-sky-500',
        isOpen ? 'ring-2 ring-sky-500/20 border-sky-500 shadow-sm' : ''
      ]"
    >
      <div class="flex items-center gap-2 truncate pr-2 flex-1">
        <template v-if="selectedOption">
          <span class="font-semibold text-slate-800 truncate">{{ selectedOption.label }}</span>
          <span v-if="selectedOption.badge" class="gp-badge gp-badge-info text-[10px] shrink-0">
            {{ selectedOption.badge }}
          </span>
        </template>
        <span v-else class="text-slate-400 font-normal truncate">
          {{ placeholder }}
        </span>
      </div>

      <div class="flex items-center gap-1.5 shrink-0 text-slate-400">
        <button
          v-if="selectedOption && !disabled && allowClear"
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

    <!-- Menú Desplegable Flotante -->
    <div
      v-if="isOpen && !disabled"
      class="absolute z-50 left-0 right-0 mt-1.5 bg-white rounded-xl shadow-xl border border-slate-200 overflow-hidden text-slate-800 animate-in fade-in zoom-in-95 duration-100"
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
      <div class="max-h-56 overflow-y-auto p-1.5 space-y-1">
        <button
          v-for="opt in filteredOptions"
          :key="String(opt.value)"
          type="button"
          @click="selectOption(opt)"
          class="w-full text-left px-3 py-2 rounded-lg text-xs transition-colors flex items-center justify-between gap-2"
          :class="(opt.value === modelValue || (modelValue != null && String(opt.value) === String(modelValue)))
            ? 'bg-sky-50 text-sky-900 font-bold border border-sky-200/60'
            : 'hover:bg-slate-50 text-slate-700'"
        >
          <div class="truncate flex-1">
            <div class="flex items-center gap-1.5">
              <span class="truncate">{{ opt.label }}</span>
              <span v-if="opt.badge" class="gp-badge gp-badge-info text-[9px] py-0 px-1.5">
                {{ opt.badge }}
              </span>
            </div>
            <p v-if="opt.sublabel" class="text-[11px] text-slate-400 font-normal truncate mt-0.5">
              {{ opt.sublabel }}
            </p>
          </div>

          <Check v-if="opt.value === modelValue || (modelValue != null && String(opt.value) === String(modelValue))" :size="14" class="text-sky-600 shrink-0" />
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
  emptyMessage: {
    type: String,
    default: 'No se encontraron resultados'
  }
})

const emit = defineEmits(['update:modelValue', 'change'])

const containerRef = ref(null)
const searchInputRef = ref(null)
const isOpen = ref(false)
const searchQuery = ref('')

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
  nextTick(() => {
    searchInputRef.value?.focus()
  })
}

function closeDropdown() {
  isOpen.value = false
  searchQuery.value = ''
}

function selectOption(opt) {
  emit('update:modelValue', opt.value)
  emit('change', opt)
  closeDropdown()
}

function clearSelection() {
  emit('update:modelValue', null)
  emit('change', null)
}

function handleClickOutside(event) {
  if (containerRef.value && !containerRef.value.contains(event.target)) {
    closeDropdown()
  }
}

onMounted(() => {
  document.addEventListener('click', handleClickOutside)
})

onUnmounted(() => {
  document.removeEventListener('click', handleClickOutside)
})
</script>

