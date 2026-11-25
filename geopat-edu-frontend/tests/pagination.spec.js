import { describe, it, expect, beforeEach, vi } from 'vitest'
import { ref, nextTick } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { usePagination } from '@/composables/usePagination'
import BasePagination from '@/components/common/BasePagination.vue'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn(),
    listarActivos: vi.fn(),
    listarActivosPorUnidadEducativa: vi.fn(),
    listarCatalogoActivo: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarUnidadesEducativas: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarTodasLasUnidadesEducativas: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  },
  infraestructuraService: {
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarTodasLasUnidadesEducativas: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn().mockResolvedValue(null),
    obtenerContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/parametrosService', () => ({
  default: {
    listarCategoriasBienes: vi.fn().mockResolvedValue([]),
    listarTiposBaja: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyAdvertencia: vi.fn(),
  notifyError: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true),
  toast: vi.fn()
}))

import inventarioService from '@/services/inventarioService'
import { seguridadService } from '@/services/seguridadService'
import { useAuthStore } from '@/store/authStore'
import InventarioView from '@/views/inventario/InventarioView.vue'
import GestionUsuariosView from '@/views/usuarios/GestionUsuariosView.vue'

describe('usePagination - Composable reutilizable de paginación', () => {
  it('pagina de 20 en 20 por defecto (55 ítems -> 20, 20, 15)', () => {
    const items = ref(Array.from({ length: 55 }, (_, i) => ({ id: i + 1 })))
    const pag = usePagination(items)

    expect(pag.pageSize.value).toBe(20)
    expect(pag.totalItems.value).toBe(55)
    expect(pag.totalPages.value).toBe(3)
    expect(pag.currentPage.value).toBe(1)
    expect(pag.startIndex.value).toBe(1)
    expect(pag.endIndex.value).toBe(20)
    expect(pag.paginatedItems.value).toHaveLength(20)
    expect(pag.hasPrevPage.value).toBe(false)
    expect(pag.hasNextPage.value).toBe(true)

    pag.nextPage()
    expect(pag.currentPage.value).toBe(2)
    expect(pag.startIndex.value).toBe(21)
    expect(pag.endIndex.value).toBe(40)
    expect(pag.paginatedItems.value).toHaveLength(20)

    pag.goToPage(3)
    expect(pag.currentPage.value).toBe(3)
    expect(pag.startIndex.value).toBe(41)
    expect(pag.endIndex.value).toBe(55)
    expect(pag.paginatedItems.value).toHaveLength(15)
    expect(pag.hasNextPage.value).toBe(false)
  })

  it('reinicia a página 1 y recalcula totalPages al cambiar pageSize (20 -> 50 -> 10)', async () => {
    const items = ref(Array.from({ length: 55 }, (_, i) => ({ id: i + 1 })))
    const pag = usePagination(items)

    pag.goToPage(3)
    expect(pag.currentPage.value).toBe(3)

    pag.setPageSize(50)
    await nextTick()
    expect(pag.currentPage.value).toBe(1)
    expect(pag.totalPages.value).toBe(2)
    expect(pag.paginatedItems.value).toHaveLength(50)

    pag.goToPage(2)
    pag.setPageSize(10)
    await nextTick()
    expect(pag.currentPage.value).toBe(1)
    expect(pag.totalPages.value).toBe(6)
    expect(pag.paginatedItems.value).toHaveLength(10)
  })

  it('corrige automáticamente a página 1 al reducirse la lista filtrada sin dejar la tabla en blanco', async () => {
    const items = ref(Array.from({ length: 55 }, (_, i) => ({ id: i + 1 })))
    const pag = usePagination(items)

    pag.goToPage(3)
    expect(pag.currentPage.value).toBe(3)

    // Simular búsqueda que reduce resultados a 4 ítems
    items.value = items.value.slice(0, 4)
    await nextTick()

    expect(pag.currentPage.value).toBe(1)
    expect(pag.totalPages.value).toBe(1)
    expect(pag.paginatedItems.value).toHaveLength(4)
  })

  it('maneja limpiamente una lista vacía (0 registros)', () => {
    const items = ref([])
    const pag = usePagination(items)

    expect(pag.totalItems.value).toBe(0)
    expect(pag.totalPages.value).toBe(0)
    expect(pag.startIndex.value).toBe(0)
    expect(pag.endIndex.value).toBe(0)
    expect(pag.paginatedItems.value).toEqual([])
    expect(pag.hasPrevPage.value).toBe(false)
    expect(pag.hasNextPage.value).toBe(false)
  })
})

describe('BasePagination.vue - Componente visual de paginación', () => {
  it('muestra rango exacto, deshabilita extremos, genera elipsis y emite eventos', async () => {
    const wrapper = mount(BasePagination, {
      props: {
        currentPage: 1,
        totalPages: 12,
        totalItems: 235,
        pageSize: 20,
        itemLabel: 'registros'
      }
    })

    expect(wrapper.find('[data-testid="pagination-summary"]').text()).toContain('Mostrando 1–20 de 235 registros')
    expect(wrapper.find('[data-testid="pagination-prev"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="pagination-next"]').attributes('disabled')).toBeUndefined()
    expect(wrapper.findAll('[data-testid="pagination-ellipsis"]').length).toBeGreaterThanOrEqual(1)

    await wrapper.find('[data-testid="pagination-next"]').trigger('click')
    expect(wrapper.emitted('update:currentPage')?.[0]).toEqual([2])

    await wrapper.find('[data-testid="pagination-page-size"]').setValue('50')
    expect(wrapper.emitted('update:pageSize')?.[0]).toEqual([50])

    // En la última página, Siguiente debe quedar deshabilitado
    await wrapper.setProps({ currentPage: 12 })
    expect(wrapper.find('[data-testid="pagination-next"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="pagination-prev"]').attributes('disabled')).toBeUndefined()
  })

  it('no renderiza controles cuando totalItems es 0', () => {
    const wrapper = mount(BasePagination, {
      props: {
        currentPage: 1,
        totalPages: 0,
        totalItems: 0,
        pageSize: 20
      }
    })
    expect(wrapper.find('[data-testid="base-pagination"]').exists()).toBe(false)
  })
})

describe('Integración de Paginación en InventarioView.vue y GestionUsuariosView.vue', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
  })

  it('InventarioView.vue muestra 20 filas en página 1, conserva total real (27), pagina a página 2 (7 filas) y resetea a página 1 al buscar', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-admin'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const mockActivos = Array.from({ length: 27 }, (_, i) => ({
      idActivo: i + 1,
      codigoPatrimonial: `100000000000${String(i + 1).padStart(3, '0')}`,
      nombreBien: i === 25 ? 'Pizarra Especial Pagina Dos' : `Pupitre Escolar #${i + 1}`,
      categoria: 1,
      nombreCategoria: 'Mobiliario Escolar y de Oficina',
      estadoFisico: 1,
      esOperativo: true,
      estadoLegal: 1,
      marcaBaja: false,
      idUe: 10,
      nombreColegio: 'U.E. Copacabana',
      idAmbiente: 1,
      nombreAmbiente: 'Aula 101'
    }))
    inventarioService.listarTodosActivos.mockResolvedValue(mockActivos)

    const wrapper = mount(InventarioView, {
      global: {
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true,
          'router-link': true
        }
      }
    })
    await flushPromises()

    expect(wrapper.vm.activosFiltrados).toHaveLength(27)
    expect(wrapper.vm.activosPaginados).toHaveLength(20)
    expect(wrapper.find('[data-testid="pagination-summary"]').text()).toContain('Mostrando 1–20 de 27 activos')

    // Avanzar a página 2 -> 7 filas restantes
    await wrapper.find('[data-testid="pagination-next"]').trigger('click')
    await flushPromises()
    expect(wrapper.vm.paginaActivos).toBe(2)
    expect(wrapper.vm.activosPaginados).toHaveLength(7)
    expect(wrapper.find('[data-testid="pagination-summary"]').text()).toContain('Mostrando 21–27 de 27 activos')

    // Buscar texto -> vuelve automáticamente a página 1 sin dejar la tabla en blanco
    wrapper.vm.filtroBusqueda = 'Pizarra Especial'
    await flushPromises()
    expect(wrapper.vm.paginaActivos).toBe(1)
    expect(wrapper.vm.activosPaginados).toHaveLength(1)
    expect(wrapper.vm.activosPaginados[0].nombreBien).toBe('Pizarra Especial Pagina Dos')
  })

  it('GestionUsuariosView.vue muestra 20 filas en página 1, conserva total real (26), pagina a página 2 (6 filas) y resetea a página 1 al buscar', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-admin'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const mockUsuarios = Array.from({ length: 26 }, (_, i) => ({
      idUsuario: i + 1,
      carnetIdentidad: `7000${String(i + 1).padStart(3, '0')}`,
      nombres: i === 24 ? 'Zulema Unica' : `Funcionario ${i + 1}`,
      apellidos: `Apellido ${i + 1}`,
      rol: 4,
      idUe: 10 + i,
      nombreColegio: `U.E. Colegio ${i + 1}`,
      marcaBaja: false
    }))
    seguridadService.listarUsuarios.mockResolvedValue(mockUsuarios)

    const wrapper = mount(GestionUsuariosView, {
      global: {
        stubs: {
          SearchableSelect: true
        }
      }
    })
    await flushPromises()

    expect(wrapper.vm.usuariosFiltrados).toHaveLength(26)
    expect(wrapper.vm.usuariosPaginados).toHaveLength(20)
    expect(wrapper.findAll('tbody tr')).toHaveLength(20)
    expect(wrapper.find('[data-testid="pagination-summary"]').text()).toContain('Mostrando 1–20 de 26 funcionarios')

    // Avanzar a página 2 -> 6 filas
    await wrapper.find('[data-testid="pagination-next"]').trigger('click')
    await flushPromises()
    expect(wrapper.vm.paginaUsuarios).toBe(2)
    expect(wrapper.findAll('tbody tr')).toHaveLength(6)
    expect(wrapper.find('[data-testid="pagination-summary"]').text()).toContain('Mostrando 21–26 de 26 funcionarios')

    // Buscar texto -> vuelve automáticamente a página 1
    wrapper.vm.busqueda = 'Zulema Unica'
    await flushPromises()
    expect(wrapper.vm.paginaUsuarios).toBe(1)
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
    expect(wrapper.text()).toContain('Zulema Unica')
  })
})
