import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

const mockListarAdjuntos = vi.fn()
const mockSubirAdjunto = vi.fn()
const mockDescargarAdjunto = vi.fn()
const mockEliminarAdjunto = vi.fn()

vi.mock('@/services/documentoAdjuntoService', () => ({
  default: {
    listarAdjuntos: (...args) => mockListarAdjuntos(...args),
    subirAdjunto: (...args) => mockSubirAdjunto(...args),
    descargarAdjunto: (...args) => mockDescargarAdjunto(...args),
    eliminarAdjunto: (...args) => mockEliminarAdjunto(...args)
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyError: vi.fn()
}))

import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'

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
    mockSubirAdjunto.mockResolvedValue({ idAdjunto: 1 })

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
    expect(mockSubirAdjunto).toHaveBeenCalledTimes(2)
    expect(mockSubirAdjunto).toHaveBeenNthCalledWith(1, 'incorporaciones', 99, expect.objectContaining({ archivo: file1 }))
    expect(mockSubirAdjunto).toHaveBeenNthCalledWith(2, 'incorporaciones', 99, expect.objectContaining({ archivo: file2 }))
  })
})
