import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

const mockListarTransferencias = vi.fn()
const mockCrearTransferencia = vi.fn()
const mockDescargarActaPdf = vi.fn()
const mockSubirActaFirmada = vi.fn()
const mockDescargarActaFirmada = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarAmbientesPorUnidad = vi.fn()
const mockListarActivosPorUe = vi.fn()

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn() })
}))

vi.mock('@/services/transferenciaCustodiaService', () => ({
  default: {
    listarTransferencias: (...args) => mockListarTransferencias(...args),
    crearTransferencia: (...args) => mockCrearTransferencia(...args),
    descargarActaPdf: (...args) => mockDescargarActaPdf(...args),
    subirActaFirmada: (...args) => mockSubirActaFirmada(...args),
    descargarActaFirmada: (...args) => mockDescargarActaFirmada(...args),
    obtenerDetalle: vi.fn()
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarRelevos: vi.fn().mockResolvedValue([]),
    listarMonitoreoPlazosRelevo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: {
    listarActivosPorUnidadEducativa: (...args) => mockListarActivosPorUe(...args),
    listarActivosParaDirector: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarAmbientesPorUnidad: (...args) => mockListarAmbientesPorUnidad(...args)
  }
}))

vi.mock('@/services/inspeccionPerimetralService', () => ({
  default: {
    obtenerResumenUe: vi.fn().mockResolvedValue(null)
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyError: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true)
}))

import RelevoCustodiaView from '@/views/trazabilidad/RelevoCustodiaView.vue'

describe('transferenciaCustodia.spec.js - Pestaña Transferencias entre U.E. en RelevoCustodiaView', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
    authStore = useAuthStore()
  })

  it('UBM (Rol 1) ve Pestaña Transferencias entre U.E., botón crear, modal con scroll/footer fijo y selección múltiple', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarTransferencias.mockResolvedValue([])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana', usuarioDirectorTitularActual: 4, nombreDirectorTitular: 'Víctor Morales' },
      { idUe: 20, nombreColegio: 'U.E. Bolívar Tarde', usuarioDirectorTitularActual: 7, nombreDirectorTitular: 'Carlos Quispe' }
    ])
    mockListarActivosPorUe.mockResolvedValue([
      { idActivo: 1001, codigoPatrimonial: '100000000000017', nombreBien: 'Pupitre Escolar', estadoFisico: 1, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1002, codigoPatrimonial: '100000000000025', nombreBien: 'Silla Metálica', estadoFisico: 2, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1003, codigoPatrimonial: '100000000000033', nombreBien: 'Mesa Congelada', estadoFisico: 4, estadoLegal: 3, marcaBaja: false }
    ])
    mockListarAmbientesPorUnidad.mockResolvedValue([
      { idAmbiente: 201, nombreAmbiente: 'Aula 3ro B' }
    ])

    const wrapper = mount(RelevoCustodiaView)
    await flushPromises()

    const tabBtn = wrapper.find('[data-testid="tab-transferencias-ue"]')
    expect(tabBtn.exists()).toBe(true)
    await tabBtn.trigger('click')
    await flushPromises()

    const btnNueva = wrapper.find('[data-testid="btn-nueva-transferencia"]')
    expect(btnNueva.exists()).toBe(true)
    await btnNueva.trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-nueva-transferencia"]')
    expect(modal.exists()).toBe(true)
    expect(modal.html()).toContain('overflow-y-auto')
    expect(wrapper.find('[data-testid="footer-modal-nueva-transferencia"]').exists()).toBe(true)

    // Seleccionar U.E. origen y verificar filtrado de activos elegibles (excluye estadoLegal=3)
    const selectOrigen = wrapper.get('[data-testid="select-ue-origen"]')
    await selectOrigen.setValue('10')
    await selectOrigen.trigger('change')
    await flushPromises()

    const checkboxes = modal.findAll('input[type="checkbox"]')
    expect(checkboxes.length).toBe(2)

    await checkboxes[0].setValue(true)
    await checkboxes[1].setValue(true)
    await flushPromises()

    expect(wrapper.get('[data-testid="contador-activos-seleccionados"]').text()).toContain('2 bienes seleccionados')
  })

  it('Director (Rol 4) ve sus transferencias con Descargar Acta y Subir Acta Firmada, SIN botón de crear', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 7, rol: 4, idUe: 20, nombres: 'Carlos', apellidos: 'Quispe' }

    mockListarTransferencias.mockResolvedValue([
      {
        idTransferencia: 50,
        codigoActa: 'TRF-2026-0001',
        fechaCreacion: '2026-11-24T16:00:00',
        nombreUeOrigen: 'U.E. Copacabana',
        nombreUeDestino: 'U.E. Bolívar Tarde',
        nombreAmbienteDestino: 'Aula 3ro B',
        motivo: 'Redistribución de mobiliario',
        totalActivos: 2,
        estadoActa: 'PENDIENTE_FIRMA',
        rolMiUe: 'DESTINO',
        activos: []
      }
    ])

    const wrapper = mount(RelevoCustodiaView)
    await flushPromises()

    await wrapper.get('[data-testid="tab-transferencias-ue"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="btn-nueva-transferencia"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="tabla-transferencias-ue"]').text()).toContain('TRF-2026-0001')
    expect(wrapper.get('[data-testid="tabla-transferencias-ue"]').text()).toContain('Recibido')
    expect(wrapper.find('[data-testid="btn-descargar-acta-pdf"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-subir-acta-firmada"]').exists()).toBe(true)
  })

  it('DME (Rol 3) NO ve la pestaña Transferencias entre U.E.', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Director', apellidos: 'DME' }

    const wrapper = mount(RelevoCustodiaView)
    await flushPromises()

    expect(wrapper.find('[data-testid="tab-transferencias-ue"]').exists()).toBe(false)
  })
})
