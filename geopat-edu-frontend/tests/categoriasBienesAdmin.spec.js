import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import InventarioView from '@/views/inventario/InventarioView.vue'
import { useAuthStore } from '@/store/authStore'
import api from '@/services/api'
import { parametrosService } from '@/services/parametrosService'
import { invalidarCacheCategoriasBienes } from '@/utils/categoriasBienes'

vi.mock('vue-router', () => ({
  useRouter: () => ({ push: vi.fn() }),
  useRoute: () => ({ query: {} })
}))

vi.mock('@/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    patch: vi.fn()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarActivosParaDirector: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientesPorEdificio: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerContextoJurisdiccionDirectiva: vi.fn().mockResolvedValue(null)
  }
}))

describe('categoriasBienesAdmin.spec.js - Pestaña Categorías de Bienes (Solo Rol 1) y Servicio', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    authStore = useAuthStore()
    vi.clearAllMocks()
    invalidarCacheCategoriasBienes()
    api.get.mockResolvedValue({
      data: [
        { conceptoId: 26, codigo: 1, descripcion: 'Mobiliario Escolar y de Oficina', totalBienesCatalogo: 8, esCategoriaProtegida: true },
        { conceptoId: 66, codigo: 5, descripcion: 'Equipamiento Deportivo y Educación Física', totalBienesCatalogo: 5, esCategoriaProtegida: false }
      ]
    })
  })

  it('muestra la pestaña "Categorías de Bienes" EXCLUSIVAMENTE para Rol 1 (ADMIN_UBM)', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const wrapper = mount(InventarioView, {
      global: {
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })
    await flushPromises()

    const tab = wrapper.find('[data-testid="tab-categorias-bienes"]')
    expect(tab.exists()).toBe(true)
    expect(tab.text()).toContain('Categorías de Bienes')

    await tab.trigger('click')
    await flushPromises()
    expect(wrapper.find('[data-testid="seccion-tipos-baja"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-nuevo-tipo-baja"]').exists()).toBe(true)
  })

  it('oculta la pestaña "Categorías de Bienes" para todos los demás roles (Roles 2, 3, 4, 5 y 6)', async () => {
    for (const rol of [2, 3, 4, 5, 6]) {
      authStore.usuario = { idUsuario: rol, rol, idUe: 1, nombres: 'Usuario', apellidos: `Rol${rol}` }

      const wrapper = mount(InventarioView, {
        global: {
          stubs: {
            SearchableSelect: true,
            Code128Barcode: true,
            BarcodeCameraScannerModal: true
          }
        }
      })
      await flushPromises()

      expect(wrapper.find('[data-testid="tab-categorias-bienes"]').exists()).toBe(false)
      wrapper.unmount()
    }
  })

  it('parametrosService.crearCategoriaBien y actualizarCategoriaBien invocan los endpoints REST correctos', async () => {
    const creadaMock = { conceptoId: 69, codigo: 8, descripcion: 'Equipamiento Audiovisual', totalBienesCatalogo: 0 }
    api.post.mockResolvedValueOnce({ data: creadaMock })

    const resCrear = await parametrosService.crearCategoriaBien({
      descripcion: 'Equipamiento Audiovisual',
      usuarioOperador: 1
    })
    expect(api.post).toHaveBeenCalledWith('/parametros/conceptos/categorias-bienes', {
      descripcion: 'Equipamiento Audiovisual',
      usuarioOperador: 1
    })
    expect(resCrear).toEqual(creadaMock)

    const editadaMock = { conceptoId: 69, codigo: 8, descripcion: 'Equipamiento Audiovisual y Multimedia', totalBienesCatalogo: 0 }
    api.put.mockResolvedValueOnce({ data: editadaMock })

    const resEditar = await parametrosService.actualizarCategoriaBien(69, {
      descripcion: 'Equipamiento Audiovisual y Multimedia',
      usuarioOperador: 1
    })
    expect(api.put).toHaveBeenCalledWith('/parametros/conceptos/categorias-bienes/69', {
      descripcion: 'Equipamiento Audiovisual y Multimedia',
      usuarioOperador: 1
    })
    expect(resEditar).toEqual(editadaMock)
  })
})
