import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import { useAuthStore } from '@/store/authStore'
import MainLayout from '@/layouts/MainLayout.vue'
import ArchivoActasView from '@/views/trazabilidad/ArchivoActasView.vue'
import VisorSigView from '@/views/infraestructura/VisorSigView.vue'

const mockInvalidateSize = vi.fn()
const mockListarArchivoActas = vi.fn()
const mockObtenerBlobPdfActa = vi.fn()
const mockListarEdificios = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarSubalcaldias = vi.fn()
const mockListarResumenSigTodosPredios = vi.fn()

vi.mock('leaflet', () => {
  const layerMock = {
    addTo: vi.fn().mockReturnThis(),
    clearLayers: vi.fn(),
    on: vi.fn().mockReturnThis(),
    bindTooltip: vi.fn().mockReturnThis()
  }
  const mapMock = {
    setView: vi.fn().mockReturnThis(),
    panTo: vi.fn().mockReturnThis(),
    remove: vi.fn(),
    invalidateSize: (...args) => mockInvalidateSize(...args)
  }
  return {
    default: {
      map: vi.fn(() => mapMock),
      tileLayer: vi.fn(() => layerMock),
      layerGroup: vi.fn(() => layerMock),
      polygon: vi.fn(() => layerMock),
      divIcon: vi.fn(() => ({})),
      marker: vi.fn(() => layerMock)
    }
  }
})

vi.mock('@/services/archivoActasService', () => {
  const api = {
    listarArchivoActas: (...args) => mockListarArchivoActas(...args),
    obtenerBlobPdfActa: (...args) => mockObtenerBlobPdfActa(...args)
  }
  return { default: api, archivoActasService: api }
})

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: (...args) => mockListarEdificios(...args),
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarSubalcaldias: (...args) => mockListarSubalcaldias(...args)
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarResumenInventarioSigTodosPredios: (...args) => mockListarResumenSigTodosPredios(...args)
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: { obtenerMiContextoDirectivo: vi.fn().mockResolvedValue(null) }
}))

vi.mock('@/services/notificacionService', () => ({
  default: { contarNoLeidas: vi.fn().mockResolvedValue(0) }
}))

vi.mock('@/utils/notify', () => ({
  notifyError: vi.fn(),
  toast: vi.fn()
}))

describe('Adaptación Responsive Integral — Drawer Móvil, Visor PDF y Visor Geográfico SIG', () => {
  let originalCreateObjectURL
  let originalRevokeObjectURL

  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    originalCreateObjectURL = URL.createObjectURL
    originalRevokeObjectURL = URL.revokeObjectURL
    URL.createObjectURL = vi.fn(() => 'blob:http://localhost/pdf-movil')
    URL.revokeObjectURL = vi.fn()
  })

  afterEach(() => {
    URL.createObjectURL = originalCreateObjectURL
    URL.revokeObjectURL = originalRevokeObjectURL
  })

  it('MainLayout abre y cierra el drawer lateral móvil con botón hamburguesa, botón cerrar y backdrop', async () => {
    const authStore = useAuthStore()
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM', carnetIdentidad: '12345' }

    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/dashboard', name: 'dashboard', component: { template: '<div>Dashboard</div>' }, meta: { title: 'Panel Principal' } }
      ]
    })
    await router.push('/dashboard')
    await router.isReady()

    const wrapper = mount(MainLayout, {
      global: { plugins: [router] }
    })
    await flushPromises()

    const btnHamburguesa = wrapper.get('[data-testid="btn-abrir-menu-movil"]')
    expect(btnHamburguesa.attributes('aria-label')).toBe('Abrir menú')
    expect(wrapper.find('[data-testid="sidebar-mobile-backdrop"]').exists()).toBe(false)

    // Abrir drawer móvil
    await btnHamburguesa.trigger('click')
    expect(wrapper.get('[data-testid="app-sidebar"]').classes()).toContain('is-mobile-open')
    expect(wrapper.find('[data-testid="sidebar-mobile-backdrop"]').exists()).toBe(true)

    // Cerrar con botón X
    await wrapper.get('[data-testid="btn-cerrar-sidebar-movil"]').trigger('click')
    expect(wrapper.get('[data-testid="app-sidebar"]').classes()).not.toContain('is-mobile-open')
    expect(wrapper.find('[data-testid="sidebar-mobile-backdrop"]').exists()).toBe(false)

    // Reabrir y cerrar haciendo clic en el backdrop
    await btnHamburguesa.trigger('click')
    expect(wrapper.find('[data-testid="sidebar-mobile-backdrop"]').exists()).toBe(true)
    await wrapper.get('[data-testid="sidebar-mobile-backdrop"]').trigger('click')
    expect(wrapper.find('[data-testid="sidebar-mobile-backdrop"]').exists()).toBe(false)

    wrapper.unmount()
  })

  it('ArchivoActasView renderiza visor PDF móvil con nota orientativa y botones de descarga y nueva pestaña', async () => {
    mockListarTodasUnidades.mockResolvedValue([])
    mockListarArchivoActas.mockResolvedValue({
      totalActas: 1,
      totalSelladasRespaldadas: 1,
      totalPendientesFirmaRevision: 0,
      totalObservadas: 0,
      conteoPorTipo: { DOTACION: 1 },
      actas: [
        {
          idRegistro: 19,
          tipoActo: 'DOTACION',
          tipoActoEtiqueta: 'Dotación Escolar',
          codigoActa: 'ACTA-DOT-2026-00019',
          fechaActo: '2026-11-25T10:00:00',
          gestion: 2026,
          idUe: 10,
          nombreUnidadEducativa: 'U.E. Ayacucho',
          responsableResumen: 'Elena Paredes',
          cantidadActivos: 30,
          estadoDocumental: 'SELLADA_RESPALDADA',
          estadoDetalleEtiqueta: 'Concluida',
          tienePdfFirmado: true,
          tienePdfOficial: true
        }
      ]
    })
    mockObtenerBlobPdfActa.mockResolvedValue(new Blob(['%PDF-1.4'], { type: 'application/pdf' }))

    const wrapper = mount(ArchivoActasView)
    await flushPromises()

    await wrapper.get('[data-testid="btn-ver-acta-firmada"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="modal-visor-pdf"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="visor-nota-movil-pdf"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="visor-btn-descargar"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="visor-btn-nueva-pestana"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="visor-btn-cerrar"]').exists()).toBe(true)

    wrapper.unmount()
  })

  it('VisorSigView renderiza contenedor de mapa responsivo e invoca map.invalidateSize() al redimensionar', async () => {
    const authStore = useAuthStore()
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarEdificios.mockResolvedValue([
      {
        idSieInfraestructura: 1,
        codigoSieInfraestructura: '80730001',
        nombreEdificio: 'Módulo Copacabana',
        areaPoligonoGps: 'POLYGON((-68.12 -16.49, -68.11 -16.49, -68.11 -16.50, -68.12 -16.50, -68.12 -16.49))'
      }
    ])
    mockListarTodasUnidades.mockResolvedValue([])
    mockListarSubalcaldias.mockResolvedValue([])
    mockListarResumenSigTodosPredios.mockResolvedValue([])

    const mapaDiv = document.createElement('div')
    mapaDiv.id = 'mapa-visor'
    document.body.appendChild(mapaDiv)

    try {
      const wrapper = mount(VisorSigView, { attachTo: document.body })
      await flushPromises()

      const mapaEl = wrapper.get('[data-testid="contenedor-mapa-sig"]')
      expect(mapaEl.classes()).toContain('min-h-[300px]')

      window.dispatchEvent(new Event('resize'))
      expect(mockInvalidateSize).toHaveBeenCalled()

      wrapper.unmount()
    } finally {
      mapaDiv.remove()
    }
  })
})
