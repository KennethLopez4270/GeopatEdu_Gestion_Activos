import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import MovimientoInternoView from '@/views/trazabilidad/MovimientoInternoView.vue'
import RelevoCustodiaView from '@/views/trazabilidad/RelevoCustodiaView.vue'
import TransferenciasEntreUeTab from '@/components/trazabilidad/TransferenciasEntreUeTab.vue'
import InventarioView from '@/views/inventario/InventarioView.vue'

const mockListarTodasUnidades = vi.fn()
const mockListarAmbientesVisibles = vi.fn()
const mockListarActivosPorAmbiente = vi.fn()
const mockListarMovimientosUe = vi.fn()
const mockDescargarActaBorrador = vi.fn()
const mockListarTransferencias = vi.fn()
const mockListarHistorialPorActivo = vi.fn()

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn() })
}))

vi.mock('@/services/infraestructuraService', () => ({
  infraestructuraService: {
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarAmbientesVisiblesPorUnidadEducativa: (...args) => mockListarAmbientesVisibles(...args),
    listarAmbientesPorEdificio: vi.fn().mockResolvedValue([]),
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  },
  default: {
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarAmbientesVisiblesPorUnidadEducativa: (...args) => mockListarAmbientesVisibles(...args),
    listarAmbientesPorEdificio: vi.fn().mockResolvedValue([]),
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: {
    listarActivosPorAmbiente: (...args) => mockListarActivosPorAmbiente(...args),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarActivosParaDirector: vi.fn().mockResolvedValue([]),
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    listarCustodiosReporte: vi.fn().mockResolvedValue([])
  },
  default: {
    listarActivosPorAmbiente: (...args) => mockListarActivosPorAmbiente(...args),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarActivosParaDirector: vi.fn().mockResolvedValue([]),
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    listarCustodiosReporte: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarMovimientosPorUnidadEducativa: (...args) => mockListarMovimientosUe(...args),
    descargarActaBorradorMovimiento: (...args) => mockDescargarActaBorrador(...args),
    solicitarTraslado: vi.fn().mockResolvedValue({}),
    autorizarMovimiento: vi.fn().mockResolvedValue({}),
    listarRelevos: vi.fn().mockResolvedValue([]),
    listarRelevosCustodia: vi.fn().mockResolvedValue([]),
    listarMonitoreoPlazosRelevo: vi.fn().mockResolvedValue([]),
    obtenerMiContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: (...args) => mockListarHistorialPorActivo(...args),
    obtenerHistorialActivo: (...args) => mockListarHistorialPorActivo(...args),
    descargarDocumentoSelladoMovimiento: vi.fn().mockResolvedValue(new Blob(['%PDF-1.4']))
  },
  default: {
    listarMovimientosPorUnidadEducativa: (...args) => mockListarMovimientosUe(...args),
    descargarActaBorradorMovimiento: (...args) => mockDescargarActaBorrador(...args),
    listarRelevos: vi.fn().mockResolvedValue([]),
    listarRelevosCustodia: vi.fn().mockResolvedValue([]),
    listarMonitoreoPlazosRelevo: vi.fn().mockResolvedValue([]),
    obtenerMiContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: (...args) => mockListarHistorialPorActivo(...args),
    obtenerHistorialActivo: (...args) => mockListarHistorialPorActivo(...args),
    descargarDocumentoSelladoMovimiento: vi.fn().mockResolvedValue(new Blob(['%PDF-1.4']))
  }
}))

vi.mock('@/services/transferenciaCustodiaService', () => ({
  default: {
    listarTransferencias: (...args) => mockListarTransferencias(...args),
    crearTransferencia: vi.fn(),
    descargarActaPdf: vi.fn(),
    subirActaFirmada: vi.fn(),
    descargarActaFirmada: vi.fn(),
    obtenerDetalle: vi.fn()
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn().mockResolvedValue([])
  },
  default: {
    listarUsuarios: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/inspeccionPerimetralService', () => ({
  default: {
    obtenerResumenUe: vi.fn().mockResolvedValue(null)
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true),
  toast: vi.fn()
}))

const commonStubs = {
  SearchableSelect: true,
  Code128Barcode: true,
  BarcodeCameraScannerModal: true,
  MultiDocumentoAdjuntos: true
}

describe('Módulos 9 y 10 - Movimientos Internos y Transferencias entre U.E.', () => {
  let pinia
  let authStore

  beforeEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
    sessionStorage.clear()
    pinia = createPinia()
    setActivePinia(pinia)
    authStore = useAuthStore()

    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana' }
    ])
    mockListarAmbientesVisibles.mockResolvedValue([
      { idAmbiente: 101, nombreAmbiente: 'Aula 1ro A', tipoUso: 1 },
      { idAmbiente: 102, nombreAmbiente: 'Aula 2do B', tipoUso: 1 }
    ])
    mockListarActivosPorAmbiente.mockResolvedValue([
      {
        idActivo: 501,
        codigoPatrimonial: '100000000000501',
        nombreBien: 'Escritorio Docente de Madera',
        estadoFisico: 1,
        usuarioCustodio: 4
      }
    ])
    mockListarMovimientosUe.mockResolvedValue([
      {
        idMovimiento: 88,
        codigoPatrimonial: '100000000000501',
        nombreBien: 'Escritorio Docente de Madera',
        nombreAmbienteOrigen: 'Aula 1ro A',
        nombreAmbienteDestino: 'Aula 2do B',
        tipoUsoAmbienteOrigen: 1,
        tipoUsoAmbienteDestino: 1,
        usuarioEmisor: 4,
        nombreUsuarioEmisor: 'Víctor Morales',
        rolUsuarioEmisor: 4,
        usuarioCustodio: 4,
        estadoMovimiento: 4,
        fechaHoraMovimiento: '2026-11-27T10:00:00'
      }
    ])
    mockDescargarActaBorrador.mockResolvedValue(new Blob(['%PDF-1.4']))
    mockListarTransferencias.mockResolvedValue([
      {
        idTransferencia: 55,
        codigoActa: 'TRF-2026-0055',
        fechaCreacion: '2026-11-27T09:00:00',
        nombreUeOrigen: 'U.E. Copacabana',
        nombreUeDestino: 'U.E. Bolívar',
        nombreAmbienteDestino: 'Aula 3ro B',
        motivo: 'Redistribución de excedentes',
        totalActivos: 2,
        estadoActa: 'PENDIENTE_FIRMA',
        rolMiUe: 'ORIGEN',
        activos: []
      }
    ])
    mockListarHistorialPorActivo.mockResolvedValue([])
  })

  it('MovimientoInternoView: renderiza activo.nombreBien en Paso 1, limpia destino igual a origen, muestra aviso directo y NO expone botón Acta PDF', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Víctor', apellidos: 'Morales' }

    const wrapper = mount(MovimientoInternoView, {
      global: { plugins: [pinia], stubs: commonStubs }
    })
    await flushPromises()

    // Verificar aviso de ejecución directa y notificación a demás directores
    const aviso = wrapper.find('[data-testid="aviso-movimiento-directo-aulas"]')
    expect(aviso.exists()).toBe(true)
    expect(aviso.text()).toContain('notificará automáticamente a los demás directores de esta infraestructura')

    // Simular selección de aula destino = 101 y luego cambio de aula origen = 101 -> limpia destino
    wrapper.vm.idAmbienteDestino = 101
    wrapper.vm.idAmbienteOrigen = 101
    await wrapper.vm.onCambioAulaOrigen()
    await flushPromises()

    expect(wrapper.vm.idAmbienteDestino).toBeNull()
    expect(wrapper.text()).toContain('Escritorio Docente de Madera')
    expect(wrapper.text()).not.toContain('Activo Escolar')

    // Cambiar a pestaña historial y verificar que NO existe botón Acta PDF para movimientos internos
    wrapper.vm.pestanaActiva = 'bandeja'
    await flushPromises()

    const btnPdf = wrapper.find('[data-testid="btn-acta-pdf-movimiento"]')
    expect(btnPdf.exists()).toBe(false)
    expect(mockDescargarActaBorrador).not.toHaveBeenCalled()
  })

  it('Modo Director Saliente oculta pestaña Transferencias entre U.E. en RelevoCustodiaView y bloquea subida de acta en TransferenciasEntreUeTab', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Víctor', apellidos: 'Morales' }
    authStore.seleccionarContexto('SALIENTE', { idUe: 10, nombreColegio: 'U.E. Copacabana' })

    const wrapperRelevo = mount(RelevoCustodiaView, {
      global: { plugins: [pinia], stubs: commonStubs }
    })
    await flushPromises()
    expect(wrapperRelevo.find('[data-testid="tab-transferencias-ue"]').exists()).toBe(false)

    const wrapperTab = mount(TransferenciasEntreUeTab, {
      global: { plugins: [pinia], stubs: commonStubs }
    })
    await flushPromises()
    expect(wrapperTab.find('[data-testid="btn-subir-acta-firmada"]').exists()).toBe(false)
  })

  it('DME (Rol 3) accede a Transferencias entre U.E. en modo solo consulta sin botón crear ni subir acta', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Director', apellidos: 'DME' }

    const wrapperRelevo = mount(RelevoCustodiaView, {
      global: { plugins: [pinia], stubs: commonStubs }
    })
    await flushPromises()

    const tabBtn = wrapperRelevo.find('[data-testid="tab-transferencias-ue"]')
    expect(tabBtn.exists()).toBe(true)
    await tabBtn.trigger('click')
    await flushPromises()

    expect(wrapperRelevo.text()).toContain('Solo consulta (DME)')
    expect(wrapperRelevo.find('[data-testid="btn-nueva-transferencia"]').exists()).toBe(false)
    expect(wrapperRelevo.find('[data-testid="btn-subir-acta-firmada"]').exists()).toBe(false)
  })

  it('InventarioView: retorna etiqueta "Acta de Transferencia entre U.E." para respaldos TRF-*', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const wrapper = mount(InventarioView, {
      global: { plugins: [pinia], stubs: commonStubs }
    })
    await flushPromises()

    expect(
      wrapper.vm.obtenerEtiquetaDocumentoSellado({
        tipoMovimiento: 9,
        nroResolucionRespaldo: 'TRF-2026-0055'
      })
    ).toBe('Acta de Transferencia entre U.E.')
  })

  it('InventarioView: en Ficha Técnica renderiza "Movimiento entre Aulas", ruta "Aula 101 → Aula 104" y oculta botones de acta PDF', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Elena', apellidos: 'Tarde' }

    mockListarHistorialPorActivo.mockResolvedValue([
      {
        idMovimiento: 777,
        tipoMovimiento: 2,
        nombreTipoMovimiento: 'Traslado de Ambiente',
        nombreAmbienteOrigen: 'Aula 101',
        nombreAmbienteDestino: 'Aula 104',
        nombreUsuarioEmisor: 'Elena Tarde',
        nombreUsuarioAutorizador: 'Elena Tarde',
        observaciones: 'Traslado interno: Aula 101 -> Aula 104 | Motivo: Reacomodo de mobiliario',
        fechaHoraMovimiento: '2026-11-27T14:30:00',
        tieneDocumentoSellado: true,
        tieneExpedientePdf: true
      }
    ])

    const wrapper = mount(InventarioView, {
      global: { plugins: [pinia], stubs: commonStubs }
    })
    await flushPromises()

    await wrapper.vm.verFichaTecnica({
      idActivo: 500,
      codigoPatrimonial: '100000000000500',
      nombreBien: 'Pupitre Bipersonal',
      estadoFisico: 1,
      estadoLegal: 1
    })
    await flushPromises()

    expect(wrapper.text()).toContain('Movimiento entre Aulas')
    expect(wrapper.text()).toContain('Aula 101')
    expect(wrapper.text()).toContain('Aula 104')
    expect(wrapper.find('[data-testid="btn-documento-sellado-historial"]').exists()).toBe(false)
  })
})
