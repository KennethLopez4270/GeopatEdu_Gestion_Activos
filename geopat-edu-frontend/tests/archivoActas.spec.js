import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import ArchivoActasView from '@/views/trazabilidad/ArchivoActasView.vue'

const mockListarArchivoActas = vi.fn()
const mockObtenerBlobPdfActa = vi.fn()
const mockListarTodasUnidades = vi.fn()

vi.mock('@/services/archivoActasService', () => {
  const api = {
    listarArchivoActas: (...args) => mockListarArchivoActas(...args),
    obtenerBlobPdfActa: (...args) => mockObtenerBlobPdfActa(...args)
  }
  return {
    default: api,
    archivoActasService: api
  }
})

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args)
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyError: vi.fn(),
  notifySuccess: vi.fn(),
  notifyWarning: vi.fn()
}))

const resumenMock = {
  totalActas: 3,
  totalSelladasRespaldadas: 1,
  totalPendientesFirmaRevision: 1,
  totalObservadas: 1,
  conteoPorTipo: {
    DOTACION: 1,
    RELEVO_CUSTODIA: 0,
    TRANSFERENCIA_UE: 1,
    BAJA_PATRIMONIAL: 1,
    DECLARACION_JURADA: 0,
    INCORPORACION: 0
  },
  actas: [
    {
      idRegistro: 3,
      tipoActo: 'TRANSFERENCIA_UE',
      tipoActoEtiqueta: 'Transferencia entre U.E.',
      codigoActa: 'TRF-2026-0003',
      fechaActo: '2026-11-28T15:30:00',
      gestion: 2026,
      idUe: 10,
      idUeOrigen: 10,
      idUeDestino: 20,
      nombreUnidadEducativa: 'U.E. Ayacucho → U.E. Bolivar',
      responsableResumen: 'Elena Paredes → Luis Mamani',
      cantidadActivos: 5,
      estadoDocumental: 'PENDIENTE_FIRMA_REVISION',
      estadoDetalleEtiqueta: 'Pendiente Revisión UBM',
      tienePdfFirmado: true,
      tienePdfOficial: true
    },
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
      estadoDetalleEtiqueta: 'Concluida y Consolidada por UBM',
      tienePdfFirmado: true,
      tienePdfOficial: true
    },
    {
      idRegistro: 88,
      tipoActo: 'BAJA_PATRIMONIAL',
      tipoActoEtiqueta: 'Baja Patrimonial',
      codigoActa: 'ACTA-BAJ-2026-00004',
      fechaActo: '2026-11-20T09:00:00',
      gestion: 2026,
      idUe: 20,
      nombreUnidadEducativa: 'U.E. Bolivar',
      responsableResumen: 'Luis Mamani',
      cantidadActivos: 1,
      estadoDocumental: 'OBSERVADA',
      estadoDetalleEtiqueta: 'Baja Observada por UBM',
      tienePdfFirmado: false,
      tienePdfOficial: false
    }
  ]
}

describe('ArchivoActasView — Archivo Central de Actas y Visor PDF Integrado', () => {
  let originalCreateObjectURL
  let originalRevokeObjectURL

  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    mockListarArchivoActas.mockResolvedValue(resumenMock)
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Ayacucho', codigoSieAcademico: '80730010' },
      { idUe: 20, nombreColegio: 'U.E. Bolivar', codigoSieAcademico: '80730020' }
    ])
    mockObtenerBlobPdfActa.mockResolvedValue(new Blob(['%PDF-1.4 mock'], { type: 'application/pdf' }))

    originalCreateObjectURL = URL.createObjectURL
    originalRevokeObjectURL = URL.revokeObjectURL
    URL.createObjectURL = vi.fn(() => 'blob:http://localhost/acta-mock-1')
    URL.revokeObjectURL = vi.fn()
  })

  afterEach(() => {
    URL.createObjectURL = originalCreateObjectURL
    URL.revokeObjectURL = originalRevokeObjectURL
  })

  it('renderiza el listado unificado de actas de múltiples tipos y sus 4 KPIs', async () => {
    const wrapper = mount(ArchivoActasView)
    await flushPromises()

    expect(wrapper.get('[data-testid="kpi-total-actas"]').text()).toContain('3')
    expect(wrapper.get('[data-testid="kpi-selladas-respaldadas"]').text()).toContain('1')
    expect(wrapper.get('[data-testid="kpi-pendientes-firma"]').text()).toContain('1')
    expect(wrapper.get('[data-testid="kpi-observadas"]').text()).toContain('1')

    expect(wrapper.findAll('tbody tr')).toHaveLength(3)
    expect(wrapper.find('[data-testid="fila-acta-TRANSFERENCIA_UE-3"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="fila-acta-DOTACION-19"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="fila-acta-BAJA_PATRIMONIAL-88"]').exists()).toBe(true)
  })

  it('filtra correctamente por tipo de acta, estado documental y búsqueda por código', async () => {
    const wrapper = mount(ArchivoActasView)
    await flushPromises()

    // Chip Tipo de Acto: Dotaciones
    await wrapper.get('[data-testid="chip-tipo-DOTACION"]').trigger('click')
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
    expect(wrapper.find('[data-testid="fila-acta-DOTACION-19"]').exists()).toBe(true)

    // Volver a Todas y filtrar por KPI Observadas
    await wrapper.get('[data-testid="chip-tipo-TODOS"]').trigger('click')
    await wrapper.get('[data-testid="kpi-observadas"]').trigger('click')
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
    expect(wrapper.find('[data-testid="fila-acta-BAJA_PATRIMONIAL-88"]').exists()).toBe(true)

    // Limpiar y buscar por código TRF-2026-0003
    await wrapper.get('[data-testid="btn-limpiar-filtros-archivo"]').trigger('click')
    await wrapper.get('[data-testid="input-busqueda-archivo"]').setValue('TRF-2026-0003')
    expect(wrapper.findAll('tbody tr')).toHaveLength(1)
    expect(wrapper.find('[data-testid="fila-acta-TRANSFERENCIA_UE-3"]').exists()).toBe(true)
  })

  it('al hacer clic en Ver Acta Firmada invoca obtenerBlobPdfActa, abre el visor modal y libera el blob al cerrar', async () => {
    const wrapper = mount(ArchivoActasView)
    await flushPromises()

    const filaDot = wrapper.get('[data-testid="fila-acta-DOTACION-19"]')
    await filaDot.get('[data-testid="btn-ver-acta-firmada"]').trigger('click')
    await flushPromises()

    expect(mockObtenerBlobPdfActa).toHaveBeenCalledWith('DOTACION', 19, 'FIRMADO')
    expect(wrapper.find('[data-testid="modal-visor-pdf"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="visor-codigo-acta"]').text()).toBe('ACTA-DOT-2026-00019')
    expect(wrapper.get('[data-testid="visor-badge-variante"]').text()).toContain('PDF FIRMADO / SELLADO')
    expect(wrapper.get('[data-testid="visor-pdf-iframe"]').attributes('src')).toBe('blob:http://localhost/acta-mock-1')

    // Cambiar a pestaña Oficial dentro del modal
    await wrapper.get('[data-testid="visor-tab-oficial"]').trigger('click')
    await flushPromises()
    expect(mockObtenerBlobPdfActa).toHaveBeenCalledWith('DOTACION', 19, 'OFICIAL')
    expect(wrapper.get('[data-testid="visor-badge-variante"]').text()).toContain('ACTA OFICIAL DEL SISTEMA')

    // Cerrar modal libera URL con revokeObjectURL
    await wrapper.get('[data-testid="visor-btn-cerrar"]').trigger('click')
    expect(wrapper.find('[data-testid="modal-visor-pdf"]').exists()).toBe(false)
    expect(URL.revokeObjectURL).toHaveBeenCalledWith('blob:http://localhost/acta-mock-1')
  })
})
