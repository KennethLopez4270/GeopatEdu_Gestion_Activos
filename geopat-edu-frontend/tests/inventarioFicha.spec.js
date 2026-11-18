import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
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
    expect(texto).not.toContain('2345678 LP')
    expect(texto).toContain('—')
  })

  it('cuando no hay custodio asignado, debe mostrar "—" en CI y Cargo sin valores por omisión inventados', async () => {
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
      idActivo: 100,
      codigoPatrimonial: 'PAT-2026-TEST-00',
      nombreBien: 'Mesa de Computación',
      nombreCustodio: null,
      ciCustodio: null,
      cargoCustodio: null
    }

    await wrapper.vm.verFichaTecnica(activoSinCustodio)

    const texto = wrapper.text()
    expect(texto).not.toContain('2345678 LP')
    expect(texto).not.toContain('Director de Unidad Educativa')
    expect(texto).toContain('Sin custodio asignado')
    expect(texto).toContain('—')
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

  it('para Rol 5 (Secretaria) debe ocultar el selector de reubicacion y mostrar el enlace a /movimiento-interno', async () => {
    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 5,
      rol: 5,
      nombreColegio: 'Colegio Nacional San Simón de Ayacucho'
    }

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

    const activo = {
      idActivo: 50,
      codigoPatrimonial: 'PAT-2026-TEST-50',
      nombreBien: 'Pupitre Escolar',
      idAmbiente: 1,
      estadoFisico: 1,
      esOperativo: true
    }

    wrapper.vm.abrirModalGestionAula(activo)
    await wrapper.vm.$nextTick()

    // El selector de reubicacion no debe estar visible para Secretaria
    expect(wrapper.text()).not.toContain('Ambiente o Aula Asignada (Reubicación)')

    // Debe contener el mensaje instructivo con enlace a Movimiento interno
    expect(wrapper.text()).toContain('La Secretaría debe solicitar el traslado de aula desde')
    expect(wrapper.text()).toContain('Movimiento interno')

    const link = wrapper.findComponent({ name: 'RouterLink' })
    expect(link.exists()).toBe(true)
    expect(link.props('to')).toBe('/movimiento-interno')
  })
})
