import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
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
    validarActaUbm: vi.fn(),
    descargarActaFirmada: vi.fn(),
    descargarActaDotacionPdf: vi.fn()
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

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxIiwiZXhwIjoyMDAwMDAwMDAwfQ.mockSignature'

describe('dotacionContrafirmaUbm.spec.js — Flujo obligatorio de contrafirma PDF UBM en validación de dotaciones', () => {
  let pinia
  let authStore
  const OriginalFileReader = global.FileReader

  const dotacionEnValidacion = {
    idSolicitudDotacion: 77,
    idUe: 10,
    nombreColegio: 'U.E. Simón Bolívar',
    codigoSie: '80730001',
    nombreBien: 'Pupitre Bipersonal',
    cantidadSolicitada: 25,
    cantidadEntregada: 25,
    estadoFlujo: 5,
    tipoOrigen: 1,
    numeroActaAsignacion: 'ACTA-DOT-2026-00015',
    tieneActaFirmada: true,
    tieneDirectorTitularActivo: true
  }

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    sessionStorage.clear()

    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = {
      idUsuario: 1,
      rol: 1,
      nombres: 'Admin',
      apellidos: 'UBM'
    }

    inventarioService.listarCatalogo.mockResolvedValue([
      { idCatalogo: 1, nombreBien: 'Pupitre Bipersonal', codigoClasificador: '43110', categoria: 1 }
    ])
    inventarioService.listarDotaciones.mockResolvedValue([dotacionEnValidacion])
    inventarioService.calcularDeficitTodosEdificios.mockResolvedValue([])
    inventarioService.validarActaUbm.mockResolvedValue({
      ...dotacionEnValidacion,
      estadoFlujo: 7
    })
    infraestructuraService.listarEdificios.mockResolvedValue([])
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Simón Bolívar', turno: 1, codigoSie: '80730001' }
    ])
  })

  afterEach(() => {
    global.FileReader = OriginalFileReader
  })

  async function montarYAbrirModalValidacion() {
    const wrapper = mount(ResumenDirectivoView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    const btnValidar = wrapper.findAll('button').find((b) => b.text().includes('Validar Acta'))
    expect(btnValidar).toBeDefined()
    await btnValidar.trigger('click')
    await wrapper.vm.$nextTick()
    return wrapper
  }

  it('mantiene deshabilitado el botón Validar y Finalizar Dotación mientras no se adjunte el PDF contrafirmado', async () => {
    const wrapper = await montarYAbrirModalValidacion()

    expect(wrapper.find('[data-testid="btn-paso1-descargar-acta"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="input-acta-contrafirmada-ubm"]').exists()).toBe(true)

    const btnConfirmar = wrapper.find('[data-testid="btn-confirmar-validacion-ubm"]')
    expect(btnConfirmar.text()).toContain('Validar y Finalizar Dotación')
    expect(btnConfirmar.attributes('disabled')).toBeDefined()

    wrapper.unmount()
  })

  it('rechaza archivos no PDF o mayores a 15 MB con notifyAdvertencia y mantiene el botón deshabilitado', async () => {
    const wrapper = await montarYAbrirModalValidacion()
    const input = wrapper.find('[data-testid="input-acta-contrafirmada-ubm"]')

    // 1. Archivo no PDF (.txt)
    const archivoTxt = new File(['texto plano'], 'acta.txt', { type: 'text/plain' })
    Object.defineProperty(input.element, 'files', { value: [archivoTxt], configurable: true })
    await input.trigger('change')

    expect(notify.notifyAdvertencia).toHaveBeenCalledWith(
      expect.stringContaining('PDF (.pdf)'),
      'Formato Inválido'
    )
    expect(wrapper.find('[data-testid="btn-confirmar-validacion-ubm"]').attributes('disabled')).toBeDefined()

    // 2. PDF mayor a 15 MB
    const archivoGrande = new File(['%PDF-1.4'], 'acta_grande.pdf', { type: 'application/pdf' })
    Object.defineProperty(archivoGrande, 'size', { value: 16 * 1024 * 1024 })
    Object.defineProperty(input.element, 'files', { value: [archivoGrande], configurable: true })
    await input.trigger('change')

    expect(notify.notifyAdvertencia).toHaveBeenCalledWith(
      expect.stringContaining('15 MB'),
      'Tamaño Excedido'
    )
    expect(wrapper.find('[data-testid="btn-confirmar-validacion-ubm"]').attributes('disabled')).toBeDefined()

    wrapper.unmount()
  })

  it('habilita el botón al cargar un PDF válido y envía actaContrafirmadaBase64 al servicio', async () => {
    const fakePdfBase64 = 'data:application/pdf;base64,JVBERi0xLjQK%AMBAS_FIRMAS'
    global.FileReader = class {
      readAsDataURL() {
        if (this.onload) {
          this.onload({ target: { result: fakePdfBase64 } })
        }
      }
    }

    const wrapper = await montarYAbrirModalValidacion()
    const input = wrapper.find('[data-testid="input-acta-contrafirmada-ubm"]')

    const archivoPdf = new File(['%PDF-1.4 contenido contrafirmado'], 'ACTA-DOT-2026-00015-FIRMADA.pdf', {
      type: 'application/pdf'
    })
    Object.defineProperty(input.element, 'files', { value: [archivoPdf], configurable: true })
    await input.trigger('change')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="resumen-acta-contrafirmada"]').text()).toContain('ACTA-DOT-2026-00015-FIRMADA.pdf')
    const btnConfirmar = wrapper.find('[data-testid="btn-confirmar-validacion-ubm"]')
    expect(btnConfirmar.attributes('disabled')).toBeUndefined()

    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(inventarioService.validarActaUbm).toHaveBeenCalledWith(77, {
      usuarioUbm: 1,
      decision: 'APROBAR',
      motivo: '',
      actaContrafirmadaBase64: fakePdfBase64
    })

    wrapper.unmount()
  })

  it('permite OBSERVAR sin exigir PDF contrafirmado cuando se ingresa el motivo obligatorio', async () => {
    const wrapper = await montarYAbrirModalValidacion()

    const btnObservar = wrapper.findAll('button').find((b) => b.text().includes('Observar Acta'))
    expect(btnObservar).toBeDefined()
    await btnObservar.trigger('click')
    await wrapper.vm.$nextTick()

    // Sin motivo sigue deshabilitado
    const btnConfirmar = wrapper.find('[data-testid="btn-confirmar-validacion-ubm"]')
    expect(btnConfirmar.attributes('disabled')).toBeDefined()

    // Al escribir motivo se habilita sin necesidad de PDF
    await wrapper.find('textarea').setValue('Falta sello de dirección en página 2')
    await wrapper.vm.$nextTick()
    expect(btnConfirmar.attributes('disabled')).toBeUndefined()

    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(inventarioService.validarActaUbm).toHaveBeenCalledWith(77, {
      usuarioUbm: 1,
      decision: 'OBSERVAR',
      motivo: 'Falta sello de dirección en página 2'
    })

    wrapper.unmount()
  })
})
