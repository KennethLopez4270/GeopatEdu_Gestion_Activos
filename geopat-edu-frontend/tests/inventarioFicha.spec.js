import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import InventarioView from '@/views/inventario/InventarioView.vue'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivos: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarCatalogoActivo: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    gestionarActivoEnAula: vi.fn().mockResolvedValue({}),
    actualizarEstadoActivo: vi.fn().mockResolvedValue({})
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarUnidadesEducativas: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: vi.fn().mockResolvedValue([])
  }
}))

describe('InventarioView - Ficha Tecnica y Custodio Titular', () => {
  let pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('no debe mostrar el nombre fijo "Lic. Rene Gutierrez Ramos" y debe mostrar "Sin custodio asignado" cuando el activo no tiene custodio', async () => {
    const wrapper = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })

    const activoSinCustodio = {
      idActivo: 99,
      codigoPatrimonial: 'PAT-2026-TEST-01',
      nombreBien: 'Pupitre Escolar',
      nombreCustodio: null,
      ciCustodio: null,
      cargoCustodio: null
    }

    // Invocar apertura de ficha tecnica
    await wrapper.vm.verFichaTecnica(activoSinCustodio)

    const texto = wrapper.text()
    expect(texto).not.toContain('Lic. René Gutiérrez Ramos')
    expect(texto).toContain('Sin custodio asignado')
  })

  it('debe mostrar el nombre del custodio cuando el activo tiene custodio asignado', async () => {
    const wrapper = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })

    const activoConCustodio = {
      idActivo: 101,
      codigoPatrimonial: 'PAT-2026-TEST-02',
      nombreBien: 'Pizarra Acrilica',
      nombreCustodio: 'Prof. Carlos Mendoza Morales',
      ciCustodio: '4892110 LP',
      cargoCustodio: 'Docente Titular'
    }

    await wrapper.vm.verFichaTecnica(activoConCustodio)

    const texto = wrapper.text()
    expect(texto).not.toContain('Lic. René Gutiérrez Ramos')
    expect(texto).toContain('Prof. Carlos Mendoza Morales')
  })
})
