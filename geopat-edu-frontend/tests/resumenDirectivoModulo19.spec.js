import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import ResumenDirectivoView from '@/views/inventario/ResumenDirectivoView.vue'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import * as notify from '@/utils/notify'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarCatalogo: vi.fn(),
    listarDotaciones: vi.fn(),
    listarDotacionesPorUe: vi.fn(),
    calcularDeficitEdificio: vi.fn(),
    calcularDeficitTodosEdificios: vi.fn(),
    crearSolicitudDotacion: vi.fn(),
    crearDotacionOficio: vi.fn(),
    derivarDotacionAUbm: vi.fn(),
    rechazarDotacion: vi.fn(),
    aprobarYRegistrarDotacion: vi.fn(),
    confirmarRecepcionDirector: vi.fn(),
    validarActaUbm: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn(),
    listarTodasUnidades: vi.fn(),
    listarAmbientesPorEdificio: vi.fn(),
    listarAmbientesPorUnidad: vi.fn()
  }
}))

vi.mock('@/utils/categoriasBienes', async (importOriginal) => {
  const actual = await importOriginal()
  return {
    ...actual,
    cargarCategoriasBienesDinamicas: vi.fn(() => Promise.resolve([]))
  }
})

vi.mock('@/utils/notify', () => ({
  notifyError: vi.fn(),
  notifyExito: vi.fn(),
  notifyAdvertencia: vi.fn(),
  toast: vi.fn()
}))

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('Punto 19 — ResumenDirectivoView: ueActiva, alcance de edificio y manejo de errores', () => {
  let pinia
  let authStore

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    sessionStorage.clear()

    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO

    inventarioService.listarCatalogo.mockResolvedValue([
      { idCatalogo: 1, nombreBien: 'Pupitre Bipersonal', codigoClasificador: '43100', categoria: 1 }
    ])
    inventarioService.listarDotacionesPorUe.mockResolvedValue([])
    inventarioService.calcularDeficitEdificio.mockResolvedValue({
      matriculaMaximaTurno: 180,
      totalMobiliarioOperativo: 150,
      diferenciaDeficitSuperavit: -30,
      estadoSemaforo: 'DEFICIT_CRITICO'
    })
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      { idUe: 77, idSieInfraestructura: 909, nombreColegio: 'U.E. Activa La Paz', turno: 2, codigoSie: '80730077' }
    ])
  })

  it('usa authStore.ueActiva (sin fallbacks hardcodeados) y muestra turno formateado y nota de edificio compartido', async () => {
    authStore.usuario = {
      idUsuario: 44,
      rol: 4,
      idUe: 10,
      nombreColegio: 'Colegio Anterior',
      turno: 1
    }
    authStore.seleccionarContexto('TITULAR', {
      idUe: 77,
      idSieInfraestructura: 909,
      nombreColegio: 'U.E. Activa La Paz',
      turno: 2
    }, null)

    const wrapper = mount(ResumenDirectivoView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    expect(inventarioService.listarDotacionesPorUe).toHaveBeenCalledWith(77)
    expect(inventarioService.calcularDeficitEdificio).toHaveBeenCalledWith(909)

    // Cambiar a la pestaña de Semáforo de Cobertura
    const btnSemaforo = wrapper.findAll('button').find((b) => b.text().includes('Semáforo'))
    expect(btnSemaforo).toBeDefined()
    await btnSemaforo.trigger('click')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="resumen-ue-asignada"]').text()).toContain('U.E. Activa La Paz')
    expect(wrapper.find('[data-testid="resumen-ue-asignada"]').text()).toContain('Tarde')
    expect(wrapper.find('[data-testid="aviso-alcance-edificio"]').text()).toContain('edificio escolar completo')

    wrapper.unmount()
  })

  it('dispara notifyError cuando falla cargarDatos en lugar de fallar silenciosamente', async () => {
    authStore.usuario = { idUsuario: 44, rol: 4, idUe: 77, nombreColegio: 'U.E. Activa La Paz' }
    inventarioService.listarCatalogo.mockRejectedValueOnce({
      response: { data: { mensaje: 'Servicio de catálogo no disponible' } }
    })

    const wrapper = mount(ResumenDirectivoView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    expect(notify.notifyError).toHaveBeenCalledWith('Servicio de catálogo no disponible')
    wrapper.unmount()
  })

  it('aborta con notifyError si el Director no tiene idUe válido (no usa fallback hardcodeado || 1)', async () => {
    authStore.usuario = { idUsuario: 44, rol: 4, idUe: null, nombreColegio: null }

    const wrapper = mount(ResumenDirectivoView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    expect(inventarioService.listarDotacionesPorUe).not.toHaveBeenCalled()
    expect(notify.notifyError).toHaveBeenCalled()
    wrapper.unmount()
  })
})
