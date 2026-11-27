import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import router from '@/router/index.js'
import InventarioView from '@/views/inventario/InventarioView.vue'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarActivosParaDirector: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    listarCustodiosReporte: vi.fn().mockResolvedValue([
      {
        idUsuario: 4,
        carnetIdentidad: '4892110 LP',
        nombres: 'Víctor Hugo',
        apellidos: 'Morales Mamani',
        nombreColegio: 'U.E. Simón Bolívar',
        codigoSieAcademico: '80730001',
        totalActivosCustodia: 18
      },
      {
        idUsuario: 9,
        carnetIdentidad: '6012233 LP',
        nombres: 'María Elena',
        apellidos: 'Quispe',
        nombreColegio: 'U.E. Ayacucho',
        codigoSieAcademico: '80730002',
        totalActivosCustodia: 0
      }
    ]),
    descargarReporteAsignacionesFuncionarioPdf: vi.fn().mockResolvedValue(new Blob(['%PDF-1.4']))
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([
      {
        idUe: 10,
        nombreColegio: 'U.E. Simón Bolívar',
        codigoSieAcademico: '80730001',
        usuarioDirectorTitularActual: 4,
        nombreDirectorTitularActual: 'Víctor Hugo Morales Mamani'
      }
    ]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true),
  toast: vi.fn()
}))

function mountInventario(pinia) {
  return mount(InventarioView, {
    global: {
      plugins: [pinia, router],
      stubs: {
        SearchableSelect: {
          props: ['modelValue', 'options'],
          emits: ['update:modelValue'],
          template: `<select data-testid="stub-searchable-select" :value="modelValue" @change="$emit('update:modelValue', Number($event.target.value))"><option v-for="o in options" :key="o.value" :value="o.value">{{ o.label }} ({{ o.badge }})</option></select>`
        },
        Code128Barcode: true,
        BarcodeCameraScannerModal: true
      }
    }
  })
}

describe('InventarioView - Reporte Oficial de Asignaciones por Funcionario (PDF)', () => {
  let pinia

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('UBM (Rol 1): abre modal con endpoint dedicado custodios-reporte y descarga PDF del custodio seleccionado', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const wrapper = mountInventario(pinia)
    await flushPromises()

    const btn = wrapper.find('[data-testid="btn-reporte-funcionario"]')
    expect(btn.exists()).toBe(true)

    await btn.trigger('click')
    await flushPromises()

    expect(inventarioService.listarCustodiosReporte).toHaveBeenCalledWith(1)
    const modal = wrapper.find('[data-testid="modal-reporte-funcionario"]')
    expect(modal.exists()).toBe(true)
    expect(modal.text()).toContain('Morales Mamani Víctor Hugo')
    expect(modal.text()).toContain('18 activos')

    // Seleccionar custodio ID 4 y confirmar descarga
    const select = modal.find('[data-testid="stub-searchable-select"]')
    await select.setValue('4')
    await wrapper.find('[data-testid="btn-confirmar-reporte-funcionario"]').trigger('click')
    await flushPromises()

    expect(inventarioService.descargarReporteAsignacionesFuncionarioPdf).toHaveBeenCalledWith(
      4,
      1,
      'reporte_asignaciones_4892110LP.pdf'
    )
  })

  it('DME (Rol 3): accede al selector de custodios vía endpoint dedicado sin bloqueo RBAC y descarga PDF', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Autoridad', apellidos: 'DME' }

    const wrapper = mountInventario(pinia)
    await flushPromises()

    await wrapper.find('[data-testid="btn-reporte-funcionario"]').trigger('click')
    await flushPromises()

    expect(inventarioService.listarCustodiosReporte).toHaveBeenCalledWith(3)
    const modal = wrapper.find('[data-testid="modal-reporte-funcionario"]')
    expect(modal.exists()).toBe(true)
    expect(modal.text()).toContain('Quispe María Elena')

    const select = modal.find('[data-testid="stub-searchable-select"]')
    await select.setValue('9')
    await wrapper.find('[data-testid="btn-confirmar-reporte-funcionario"]').trigger('click')
    await flushPromises()

    expect(inventarioService.descargarReporteAsignacionesFuncionarioPdf).toHaveBeenCalledWith(
      9,
      3,
      'reporte_asignaciones_6012233LP.pdf'
    )
  })

  it('Director (Rol 4): descarga directamente su propio reporte sin abrir modal', async () => {
    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 4,
      rol: 4,
      idUe: 10,
      carnetIdentidad: '4892110 LP',
      nombres: 'Víctor Hugo',
      apellidos: 'Morales'
    }

    const wrapper = mountInventario(pinia)
    await flushPromises()

    await wrapper.find('[data-testid="btn-reporte-funcionario"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="modal-reporte-funcionario"]').exists()).toBe(false)
    expect(inventarioService.listarCustodiosReporte).not.toHaveBeenCalled()
    expect(inventarioService.descargarReporteAsignacionesFuncionarioPdf).toHaveBeenCalledWith(
      4,
      4,
      'reporte_asignaciones_4892110LP.pdf'
    )
  })

  it('Secretaría (Rol 5): descarga directamente el reporte del Director Titular de su propia U.E.', async () => {
    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 5,
      rol: 5,
      idUe: 10,
      nombres: 'Ana',
      apellidos: 'Rojas'
    }

    const wrapper = mountInventario(pinia)
    await flushPromises()

    expect(infraestructuraService.listarTodasUnidades).toHaveBeenCalled()

    await wrapper.find('[data-testid="btn-reporte-funcionario"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="modal-reporte-funcionario"]').exists()).toBe(false)
    expect(inventarioService.descargarReporteAsignacionesFuncionarioPdf).toHaveBeenCalledWith(
      4,
      5,
      'reporte_asignaciones_ue_80730001.pdf'
    )
  })
})
