import { ref, computed, watch, unref } from 'vue'

/**
 * Composable reutilizable de paginación en cliente para listas ya filtradas.
 * Mantiene intacta la fuente original para KPIs, totales y exportaciones.
 *
 * @param {import('vue').Ref<Array>|import('vue').ComputedRef<Array>|Function|Array} itemsSource
 * @param {{ initialPageSize?: number, pageSizeOptions?: number[] }} [options]
 */
export function usePagination(itemsSource, { initialPageSize = 20, pageSizeOptions = [10, 20, 50, 100] } = {}) {
  const currentPage = ref(1)
  const pageSize = ref(Number(initialPageSize) > 0 ? Number(initialPageSize) : 20)
  const normalizedOptions = Array.isArray(pageSizeOptions) && pageSizeOptions.length > 0
    ? pageSizeOptions
    : [10, 20, 50, 100]

  const resolvedItems = computed(() => {
    const raw = typeof itemsSource === 'function' ? itemsSource() : unref(itemsSource)
    return Array.isArray(raw) ? raw : []
  })

  const totalItems = computed(() => resolvedItems.value.length)

  const totalPages = computed(() => {
    if (totalItems.value === 0) return 0
    return Math.ceil(totalItems.value / pageSize.value)
  })

  const startIndex = computed(() => {
    if (totalItems.value === 0) return 0
    return (currentPage.value - 1) * pageSize.value + 1
  })

  const endIndex = computed(() => {
    if (totalItems.value === 0) return 0
    return Math.min(currentPage.value * pageSize.value, totalItems.value)
  })

  const paginatedItems = computed(() => {
    if (totalItems.value === 0) return []
    const start = (currentPage.value - 1) * pageSize.value
    return resolvedItems.value.slice(start, start + pageSize.value)
  })

  const hasPrevPage = computed(() => currentPage.value > 1)
  const hasNextPage = computed(() => currentPage.value < totalPages.value)

  function goToPage(page) {
    const parsed = Number(page)
    if (!Number.isFinite(parsed)) return
    const maxPage = Math.max(1, totalPages.value)
    currentPage.value = Math.min(Math.max(1, Math.trunc(parsed)), maxPage)
  }

  function nextPage() {
    if (hasNextPage.value) {
      currentPage.value += 1
    }
  }

  function prevPage() {
    if (hasPrevPage.value) {
      currentPage.value -= 1
    }
  }

  function setPageSize(size) {
    const parsed = Number(size)
    if (!Number.isFinite(parsed) || parsed <= 0) return
    pageSize.value = Math.trunc(parsed)
    currentPage.value = 1
  }

  function resetPage() {
    currentPage.value = 1
  }

  // Reajuste automático a página 1 cuando cambia la lista filtrada o su longitud
  watch(
    [resolvedItems, () => resolvedItems.value.length],
    () => {
      currentPage.value = 1
    }
  )

  watch(pageSize, () => {
    currentPage.value = 1
  })

  return {
    currentPage,
    pageSize,
    pageSizeOptions: normalizedOptions,
    totalItems,
    totalPages,
    startIndex,
    endIndex,
    paginatedItems,
    hasPrevPage,
    hasNextPage,
    goToPage,
    nextPage,
    prevPage,
    setPageSize,
    resetPage
  }
}
