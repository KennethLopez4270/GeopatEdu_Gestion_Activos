import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import MigracionView from '@/views/migracion/MigracionView.vue'
import CargaPlantillasView from '@/views/migracion/CargaPlantillasView.vue'
import { migracionService } from '@/services/migracionService'
import api from '@/services/api'
import { useAuthStore } from '@/store/authStore'

const notifyMocks = vi.hoisted(() => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn()
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: notifyMocks.notifyExito,
  notifyError: notifyMocks.notifyError,
  notifyAdvertencia: notifyMocks.notifyAdvertencia,
  confirmar: vi.fn().mockResolvedValue(true)
}))

vi.mock('@/utils/downloadHelper', () => ({
  triggerFileDownload: vi.fn()
}))

vi.mock('@/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarCatalogo: vi.fn().mockResolvedValue([]),
    listarDotaciones: vi.fn().mockResolvedValue([])
  },
  inventarioService: {
    listarCatalogo: vi.fn().mockResolvedValue([]),
    listarDotaciones: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientesPorEdificio: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([])
  },
  infraestructuraService: {
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientesPorEdificio: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() })
}))

describe('Migración Histórica — Plantilla Dinámica de 2 Hojas y Descarga con idUe', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('migracionService.descargarPlantillaExcel invoca el endpoint con idUe en query params cuando se provee', async () => {
    api.get.mockResolvedValueOnce({
      data: new Blob(['fake-excel-content'])
    })

    await migracionService.descargarPlantillaExcel(14)

    expect(api.get).toHaveBeenCalledWith(
      '/migracion/historico/plantilla-excel',
      expect.objectContaining({
        params: { idUe: 14 },
        responseType: 'blob'
      })
    )
  })

  it('migracionService.descargarPlantillaExcel invoca sin params si idUe es null', async () => {
    api.get.mockResolvedValueOnce({
      data: new Blob(['fake-excel-content'])
    })

    await migracionService.descargarPlantillaExcel(null)

    expect(api.get).toHaveBeenCalledWith(
      '/migracion/historico/plantilla-excel',
      expect.objectContaining({
        params: {},
        responseType: 'blob'
      })
    )
  })

  it('MigracionView muestra la nota informativa de 2 pestañas y avisa que solo se importa la Hoja 1', () => {
    const wrapper = mount(MigracionView)
    const text = wrapper.text()

    expect(text).toContain('Estructura dinámica de 2 pestañas')
    expect(text).toContain('Datos_Validos')
    expect(text).toContain('Complete únicamente la Hoja 1')
    expect(text).toContain('el sistema ignora la Hoja 2 al importar')
  })

  it('MigracionView invoca la descarga de plantilla pasando el idUe de la sesión del usuario', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 14, nombres: 'Director Simón Bolívar' }

    const spyDescarga = vi.spyOn(migracionService, 'descargarPlantillaExcel').mockResolvedValueOnce(new Blob([]))

    const wrapper = mount(MigracionView)
    const botonDescargar = wrapper.find('button')
    await botonDescargar.trigger('click')
    await flushPromises()

    expect(spyDescarga).toHaveBeenCalledWith(14)
    expect(notifyMocks.notifyExito).toHaveBeenCalledWith(
      expect.stringContaining('Plantilla oficial descargada')
    )
  })

  it('CargaPlantillasView contiene el aviso de las 2 hojas e invoca la descarga con el idUe activo', async () => {
    api.get.mockResolvedValue({ data: [] })
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 14, rol: 4, idUe: 14, nombres: 'Director' }

    const spyDescarga = vi.spyOn(migracionService, 'descargarPlantillaExcel').mockResolvedValue(new Blob([]))

    const wrapper = mount(CargaPlantillasView, {
      global: {
        stubs: {
          BasePagination: true,
          SearchableSelect: true
        }
      }
    })
    wrapper.vm.etapaActiva = 1
    await flushPromises()

    const text = wrapper.text()
    expect(text).toContain('Datos_Validos')
    expect(text).toContain('el sistema ignora la Hoja 2 al importar')

    await wrapper.vm.descargarPlantilla()
    await flushPromises()

    expect(spyDescarga).toHaveBeenCalledWith(14)
  })

  it('MigracionView para UBM sin UE seleccionada deshabilita el boton y muestra la advertencia', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, idUe: null, nombres: 'Admin UBM' }

    const wrapper = mount(MigracionView)
    await flushPromises()

    const botonDescargar = wrapper.find('[data-testid="btn-descargar-plantilla-migracion"]')
    expect(botonDescargar.attributes('disabled')).toBeDefined()

    const aviso = wrapper.find('[data-testid="aviso-requiere-ue-migracion"]')
    expect(aviso.exists()).toBe(true)
    expect(aviso.text()).toContain('Seleccione primero una Unidad Educativa')

    // Al seleccionar una U.E., se habilita el botón
    wrapper.vm.idUeSeleccionada = 14
    await flushPromises()

    expect(botonDescargar.attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-testid="aviso-requiere-ue-migracion"]').exists()).toBe(false)

    const spyDescarga = vi.spyOn(migracionService, 'descargarPlantillaExcel').mockResolvedValue(new Blob([]))
    await botonDescargar.trigger('click')
    await flushPromises()

    expect(spyDescarga).toHaveBeenCalledWith(14)
  })

  it('CargaPlantillasView para UBM sin UE seleccionada deshabilita la descarga y muestra leyenda explicativa', async () => {
    api.get.mockResolvedValue({ data: [] })
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, idUe: null, nombres: 'Admin UBM' }

    const wrapper = mount(CargaPlantillasView, {
      global: {
        stubs: {
          BasePagination: true,
          SearchableSelect: true
        }
      }
    })
    wrapper.vm.etapaActiva = 1
    await flushPromises()

    const botonDescargar = wrapper.find('[data-testid="btn-descargar-plantilla"]')
    expect(botonDescargar.attributes('disabled')).toBeDefined()

    const aviso = wrapper.find('[data-testid="aviso-requiere-ue-plantilla"]')
    expect(aviso.exists()).toBe(true)
    expect(aviso.text()).toContain('Seleccione primero una Unidad Educativa')

    // Al seleccionar U.E., se habilita
    wrapper.vm.idUeSeleccionada = 14
    await flushPromises()

    expect(botonDescargar.attributes('disabled')).toBeUndefined()
    expect(wrapper.find('[data-testid="aviso-requiere-ue-plantilla"]').exists()).toBe(false)

    const spyDescarga = vi.spyOn(migracionService, 'descargarPlantillaExcel').mockResolvedValue(new Blob([]))
    await wrapper.vm.descargarPlantilla()
    await flushPromises()

    expect(spyDescarga).toHaveBeenCalledWith(14)
  })
})
