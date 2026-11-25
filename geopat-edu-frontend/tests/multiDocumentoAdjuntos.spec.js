import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

const mockListarAdjuntos = vi.fn()
const mockSubirAdjunto = vi.fn()
const mockSubirAdjuntosMultiples = vi.fn()
const mockDescargarAdjunto = vi.fn()
const mockEliminarAdjunto = vi.fn()
const mockReportarDano = vi.fn()

vi.mock('@/services/documentoAdjuntoService', () => ({
  default: {
    listarAdjuntos: (...args) => mockListarAdjuntos(...args),
    subirAdjunto: (...args) => mockSubirAdjunto(...args),
    subirAdjuntosMultiples: (...args) => mockSubirAdjuntosMultiples(...args),
    descargarAdjunto: (...args) => mockDescargarAdjunto(...args),
    eliminarAdjunto: (...args) => mockEliminarAdjunto(...args)
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarBajas: vi.fn().mockResolvedValue([]),
    reportarDano: (...args) => mockReportarDano(...args)
  }
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: {
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([
      {
        idActivo: 101,
        codigoPatrimonial: '100000000000017',
        nombreBien: 'Pupitre Escolar',
        nombreAmbiente: 'Aula 101',
        estadoFisico: 1,
        estadoLegal: 1,
        marcaBaja: false
      }
    ]),
    listarActivosPorEdificio: vi.fn().mockResolvedValue([]),
    listarActivosParaDirector: vi.fn().mockResolvedValue([
      {
        idActivo: 101,
        codigoPatrimonial: '100000000000017',
        nombreBien: 'Pupitre Escolar',
        nombreAmbiente: 'Aula 101',
        estadoFisico: 1,
        estadoLegal: 1,
        marcaBaja: false
      }
    ])
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  infraestructuraService: {
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyExito: vi.fn(),
  notifyAdvertencia: vi.fn(),
  notifyError: vi.fn()
}))

import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'
import ReporteDanosView from '@/views/trazabilidad/ReporteDanosView.vue'

describe('multiDocumentoAdjuntos.spec.js - Componente Reutilizable 1:N', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('en modo servidor muestra adjuntos persistidos y legado, oculta eliminar en legado y en soloLectura', async () => {
    mockListarAdjuntos.mockResolvedValue([
      {
        idAdjunto: null,
        tipoDocumento: 'Expediente Principal',
        nombreArchivo: 'expediente_antiguo.pdf',
        contentType: 'application/pdf',
        tamanoBytes: 204800,
        esLegado: true
      },
      {
        idAdjunto: 12,
        tipoDocumento: 'DENUNCIA_POLICIAL',
        descripcion: 'Denuncia FELCC N° 44',
        nombreArchivo: 'denuncia.pdf',
        contentType: 'application/pdf',
        tamanoBytes: 512000,
        esLegado: false
      }
    ])

    const wrapper = mount(MultiDocumentoAdjuntos, {
      props: {
        modulo: 'bajas',
        idReferencia: 100,
        soloLectura: false
      }
    })
    await flushPromises()

    expect(mockListarAdjuntos).toHaveBeenCalledWith('bajas', 100)
    expect(wrapper.get('[data-testid="contador-adjuntos"]').text()).toContain('2 / 10 archivo(s)')
    expect(wrapper.findAll('[data-testid="item-adjunto-servidor"]').length).toBe(2)
    expect(wrapper.text()).toContain('Respaldo principal')
    expect(wrapper.text()).toContain('Denuncia Policial')
    // Solo el adjunto no legado tiene botón eliminar
    expect(wrapper.findAll('[data-testid="btn-eliminar-adjunto"]').length).toBe(1)

    // Modo soloLectura oculta formulario de subida y botones eliminar
    const wrapperReadOnly = mount(MultiDocumentoAdjuntos, {
      props: {
        modulo: 'bajas',
        idReferencia: 100,
        soloLectura: true
      }
    })
    await flushPromises()

    expect(wrapperReadOnly.find('[data-testid="form-subir-adjunto"]').exists()).toBe(false)
    expect(wrapperReadOnly.findAll('[data-testid="btn-eliminar-adjunto"]').length).toBe(0)
  })

  it('en modo staging (previo a crear trámite) encola múltiples archivos y los sube con subirPendientes()', async () => {
    mockSubirAdjuntosMultiples.mockResolvedValue([{ idAdjunto: 1 }, { idAdjunto: 2 }])

    const wrapper = mount(MultiDocumentoAdjuntos, {
      props: {
        modulo: 'incorporaciones',
        idReferencia: null,
        soloLectura: false
      }
    })
    await flushPromises()

    const file1 = new File(['%PDF-1.4 acta'], 'acta_donacion.pdf', { type: 'application/pdf' })
    const file2 = new File(['%PDF-1.4 factura'], 'factura.pdf', { type: 'application/pdf' })

    const input = wrapper.get('[data-testid="input-archivo-adjunto"]')
    Object.defineProperty(input.element, 'files', { value: [file1], configurable: true })
    await input.trigger('change')
    await flushPromises()

    Object.defineProperty(input.element, 'files', { value: [file2], configurable: true })
    await input.trigger('change')
    await flushPromises()

    expect(wrapper.get('[data-testid="contador-adjuntos"]').text()).toContain('2 / 10 archivo(s)')
    expect(wrapper.findAll('[data-testid="item-adjunto-pendiente"]').length).toBe(2)

    await wrapper.vm.subirPendientes(99)
    expect(mockSubirAdjuntosMultiples).toHaveBeenCalledTimes(1)
    expect(mockSubirAdjuntosMultiples).toHaveBeenCalledWith(
      'incorporaciones',
      99,
      expect.arrayContaining([
        expect.objectContaining({ archivo: file1 }),
        expect.objectContaining({ archivo: file2 })
      ])
    )
  })

  it('ReporteDanosView elimina el bloque antiguo de PDF único y usa únicamente el bloque 7 unificado para subir múltiples adjuntos', async () => {
    setActivePinia(createPinia())
    const authStore = useAuthStore()
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 9, rol: 4, idUe: 3, nombres: 'Elena', apellidos: 'Choque' }

    mockReportarDano.mockResolvedValue({ idMovimiento: 777 })
    mockSubirAdjuntosMultiples.mockResolvedValue([{ idAdjunto: 1 }, { idAdjunto: 2 }])

    const wrapper = mount(ReporteDanosView, {
      global: { stubs: { BarcodeCameraScannerModal: true, Code128Barcode: true } }
    })
    await flushPromises()

    // Verificar que ya NO existe el bloque antiguo duplicado
    expect(wrapper.text()).not.toContain('7. Expediente Escaneado en PDF (Opcional)')
    expect(wrapper.text()).toContain('7. Documentos y Evidencias de Respaldo')

    // Encolar 2 archivos en el cargador unificado
    const file1 = new File(['%PDF-1.4 informe'], 'informe.pdf', { type: 'application/pdf' })
    const file2 = new File(['%PDF-1.4 denuncia'], 'denuncia.pdf', { type: 'application/pdf' })
    const inputAdj = wrapper.get('[data-testid="input-archivo-adjunto"]')

    Object.defineProperty(inputAdj.element, 'files', { value: [file1], configurable: true })
    await inputAdj.trigger('change')
    await flushPromises()

    Object.defineProperty(inputAdj.element, 'files', { value: [file2], configurable: true })
    await inputAdj.trigger('change')
    await flushPromises()

    expect(wrapper.get('[data-testid="contador-adjuntos"]').text()).toContain('2 / 10 archivo(s)')
  })
})
