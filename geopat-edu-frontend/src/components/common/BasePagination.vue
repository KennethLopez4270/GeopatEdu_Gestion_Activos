<template>
  <div
    v-if="totalItems > 0"
    data-testid="base-pagination"
    class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 px-4 py-3 border-t border-slate-200 bg-slate-50/80 text-xs text-slate-600"
  >
    <!-- Resumen e indicador de tamaño de página -->
    <div class="flex flex-wrap items-center gap-x-4 gap-y-2">
      <span data-testid="pagination-summary" class="font-medium text-slate-700">
        Mostrando <strong class="text-slate-900">{{ startIndex }}–{{ endIndex }}</strong> de
        <strong class="text-slate-900">{{ totalItems }}</strong> {{ itemLabel }}
      </span>

      <label class="inline-flex items-center gap-1.5 text-slate-600">
        <span>Mostrar</span>
        <select
          data-testid="pagination-page-size"
          :value="pageSize"
          aria-label="Registros por página"
          class="rounded-lg border border-slate-300 bg-white px-2 py-1 text-xs font-semibold text-slate-800 focus:border-sky-500 focus:outline-none focus:ring-1 focus:ring-sky-500"
          @change="onPageSizeChange"
        >
          <option v-for="opt in pageSizeOptions" :key="opt" :value="opt">
            {{ opt }}
          </option>
        </select>
        <span>por página</span>
      </label>
    </div>

    <!-- Controles de navegación -->
    <nav
      aria-label="Paginación de tabla"
      class="flex items-center gap-1 flex-wrap"
    >
      <button
        type="button"
        data-testid="pagination-prev"
        aria-label="Página anterior"
        :disabled="currentPage <= 1"
        class="inline-flex items-center gap-1 rounded-lg border px-2.5 py-1.5 text-xs font-semibold transition-colors"
        :class="currentPage <= 1
          ? 'border-slate-200 bg-slate-100 text-slate-400 cursor-not-allowed'
          : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-100 hover:text-slate-900 cursor-pointer'"
        @click="cambiarPagina(currentPage - 1)"
      >
        <ChevronLeft class="w-3.5 h-3.5" />
        <span>Anterior</span>
      </button>

      <template v-for="(item, idx) in visiblePages" :key="`${item}-${idx}`">
        <span
          v-if="item === '...'"
          data-testid="pagination-ellipsis"
          class="px-2 py-1 text-slate-400 select-none font-semibold"
          aria-hidden="true"
        >
          ...
        </span>
        <button
          v-else
          type="button"
          :data-testid="`pagination-page-${item}`"
          :aria-label="`Ir a página ${item}`"
          :aria-current="item === currentPage ? 'page' : undefined"
          class="min-w-[30px] rounded-lg border px-2 py-1.5 text-xs font-semibold transition-colors"
          :class="item === currentPage
            ? 'border-sky-600 bg-sky-600 text-white shadow-xs'
            : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-100 hover:text-slate-900 cursor-pointer'"
          @click="cambiarPagina(item)"
        >
          {{ item }}
        </button>
      </template>

      <button
        type="button"
        data-testid="pagination-next"
        aria-label="Página siguiente"
        :disabled="currentPage >= totalPages"
        class="inline-flex items-center gap-1 rounded-lg border px-2.5 py-1.5 text-xs font-semibold transition-colors"
        :class="currentPage >= totalPages
          ? 'border-slate-200 bg-slate-100 text-slate-400 cursor-not-allowed'
          : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-100 hover:text-slate-900 cursor-pointer'"
        @click="cambiarPagina(currentPage + 1)"
      >
        <span>Siguiente</span>
        <ChevronRight class="w-3.5 h-3.5" />
      </button>
    </nav>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'

const props = defineProps({
  currentPage: {
    type: Number,
    required: true
  },
  totalPages: {
    type: Number,
    required: true
  },
  totalItems: {
    type: Number,
    required: true
  },
  pageSize: {
    type: Number,
    required: true
  },
  pageSizeOptions: {
    type: Array,
    default: () => [10, 20, 50, 100]
  },
  itemLabel: {
    type: String,
    default: 'registros'
  }
})

const emit = defineEmits(['update:currentPage', 'update:pageSize'])

const startIndex = computed(() => {
  if (props.totalItems <= 0) return 0
  return (props.currentPage - 1) * props.pageSize + 1
})

const endIndex = computed(() => {
  if (props.totalItems <= 0) return 0
  return Math.min(props.currentPage * props.pageSize, props.totalItems)
})

const visiblePages = computed(() => {
  const total = props.totalPages
  const current = props.currentPage
  if (total <= 0) return []
  if (total <= 7) {
    return Array.from({ length: total }, (_, i) => i + 1)
  }

  const pages = [1]
  if (current <= 4) {
    pages.push(2, 3, 4, 5, '...', total)
  } else if (current >= total - 3) {
    pages.push('...', total - 4, total - 3, total - 2, total - 1, total)
  } else {
    pages.push('...', current - 1, current, current + 1, '...', total)
  }
  return pages
})

function cambiarPagina(nuevaPagina) {
  if (nuevaPagina < 1 || nuevaPagina > props.totalPages || nuevaPagina === props.currentPage) return
  emit('update:currentPage', nuevaPagina)
}

function onPageSizeChange(event) {
  const nuevoTamano = Number(event.target.value)
  if (!Number.isFinite(nuevoTamano) || nuevoTamano <= 0) return
  emit('update:pageSize', nuevoTamano)
}
</script>
