import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import CierreGestionView from '@/views/declaraciones/CierreGestionView.vue'
import infraestructuraService from '@/services/infraestructuraService'
import inventarioService from '@/services/inventarioService'
import declaracionService from '@/services/declaracionService'
import { seguridadService } from '@/services/seguridadService'

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarTodasUnidades: vi.fn(),
    listarEdificios: vi.fn()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivosPorUnidadEducativa: vi.fn()
  }
}))

vi.mock('@/services/declaracionService', () => ({
  default: {
    listarDeclaraciones: vi.fn(),
    generarCierreGestion: vi.fn(),
    descargarPdfCartaCierre: vi.fn(),
    subirPdfSelladoCierre: vi.fn(),
    validarCierreUbm: vi.fn(),
    contrafirmarCierreUbm: vi.fn(),
    descargarPdfSelladoCierre: vi.fn(),
    obtenerCuadreEdificio: vi.fn()
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(() => Promise.resolve()),
  notifyError: vi.fn(() => Promise.resolve()),
  notifyAdvertencia: vi.fn(() => Promise.resolve()),
  toast: vi.fn()
}))

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('Formalización de Declaración Jurada Anual — Doble Firma y Contrafirma UBM', () => {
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

    seguridadService.listarUsuarios.mockResolvedValue([
      { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Ramiro', apellidos: 'Quispe', carnetIdentidad: '4000007' }
    ])
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana', codigoSieAcademico: '80730010', turno: 1 }
    ])
    infraestructuraService.listarEdificios.mockResolvedValue([
      { idSieInfraestructura: 1, idUeResponsable: 10, nombreEdificio: 'Edificio Copacabana', codigoSieInfraestructura: '80730001' }
    ])
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([
      { idActivo: 101, codigoPatrimonial: '100000000000101', nombreCatalogo: 'Pupitre', nombreAmbiente: 'Aula 1', tipoUso: 1, estadoFisico: 1, esOperativo: true }
    ])
  })

  it('en estado 3 (PENDIENTE CONTRAFIRMA UBM): Admin UBM ve botón contrafirmar, modal exige PDF final para sellar y permite observar', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Gonzalo', apellidos: 'Alarcón' }

    const declaracionPendienteUbm = {
      idDeclaracion: 93,
      idUe: 10,
      nombreColegio: 'U.E. Copacabana',
      nombreDirector: 'Ramiro Quispe',
      gestion: 2026,
      tipoAlcance: 1,
      estadoDeclaracion: 3,
      totalActivosValidados: 1,
      codigoVerificacionUuid: '550e8400-e29b-41d4-a716-446655440093',
      tienePdfSellado: true,
      estaSellado: false
    }

    declaracionService.listarDeclaraciones.mockResolvedValue([declaracionPendienteUbm])

    const wrapper = mount(CierreGestionView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    // Cambiar a pestaña Historial y Gestión de Declaraciones e ir a Etapa 3 (Bandeja UBM)
    await wrapper.get('[data-testid="tab-historial-declaraciones"]').trigger('click')
    await flushPromises()
    const btnEtapa3 = wrapper.findAll('button').find(b => b.text().includes('Etapa 3'))
    await btnEtapa3.trigger('click')
    await flushPromises()

    // Verificar texto de badge en la tabla
    expect(wrapper.text()).toContain('PENDIENTE CONTRAFIRMA UBM')

    // Botón para abrir modal de contrafirma
    const btnAbrirModal = wrapper.find('[data-testid="btn-abrir-contrafirma-ubm"]')
    expect(btnAbrirModal.exists()).toBe(true)
    await btnAbrirModal.trigger('click')
    await flushPromises()

    // Modal abierto
    expect(wrapper.find('[data-testid="modal-contrafirma-ubm"]').exists()).toBe(true)

    // Botón descargar PDF firmado por Director disponible
    const btnDescargarDir = wrapper.find('[data-testid="btn-descargar-pdf-firmado-director"]')
    expect(btnDescargarDir.exists()).toBe(true)
    await btnDescargarDir.trigger('click')
    expect(declaracionService.descargarPdfSelladoCierre).toHaveBeenCalledWith(93)

    // En decisión APROBAR: botón confirmar contrafirma deshabilitado mientras no haya PDF adjunto
    const btnConfirmar = wrapper.find('[data-testid="btn-confirmar-contrafirma-ubm"]')
    expect(btnConfirmar.attributes('disabled')).toBeDefined()

    // Simular adjuntar archivo PDF final con contrafirma UBM
    const file = new File(['%PDF-1.4 prueba final'], 'declaracion_contrafirmada.pdf', { type: 'application/pdf' })
    const inputPdf = wrapper.find('[data-testid="input-pdf-contrafirma-ubm"]')
    Object.defineProperty(inputPdf.element, 'files', { value: [file] })
    await inputPdf.trigger('change')
    await flushPromises()

    // Botón de confirmación debe habilitarse
    expect(wrapper.find('[data-testid="btn-confirmar-contrafirma-ubm"]').attributes('disabled')).toBeUndefined()

    // Ejecutar contrafirma y sellado
    declaracionService.contrafirmarCierreUbm.mockResolvedValueOnce({
      ...declaracionPendienteUbm,
      estadoDeclaracion: 4,
      estaSellado: true
    })
    await wrapper.find('[data-testid="btn-confirmar-contrafirma-ubm"]').trigger('click')
    await flushPromises()

    expect(declaracionService.contrafirmarCierreUbm).toHaveBeenCalledWith(93, expect.objectContaining({
      idUsuarioUbm: 1,
      accion: 'APROBAR',
      archivoContrafirmaPdf: file
    }))

    wrapper.unmount()
  })

  it('en modal UBM: la opción Devolver / Observar no exige PDF pero exige dictamen obligatorio', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Gonzalo', apellidos: 'Alarcón' }

    const declaracionPendienteUbm = {
      idDeclaracion: 94,
      idUe: 10,
      nombreColegio: 'U.E. Copacabana',
      nombreDirector: 'Ramiro Quispe',
      gestion: 2026,
      tipoAlcance: 1,
      estadoDeclaracion: 3,
      totalActivosValidados: 1,
      codigoVerificacionUuid: '550e8400-e29b-41d4-a716-446655440094',
      tienePdfSellado: true,
      estaSellado: false
    }

    declaracionService.listarDeclaraciones.mockResolvedValue([declaracionPendienteUbm])

    const wrapper = mount(CierreGestionView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    // Cambiar a pestaña Historial y Gestión de Declaraciones, ir a Etapa 3 y abrir modal
    await wrapper.get('[data-testid="tab-historial-declaraciones"]').trigger('click')
    await flushPromises()
    const btnEtapa3 = wrapper.findAll('button').find(b => b.text().includes('Etapa 3'))
    await btnEtapa3.trigger('click')
    await flushPromises()
    await wrapper.find('[data-testid="btn-abrir-contrafirma-ubm"]').trigger('click')
    await flushPromises()

    // Cambiar a sentido Observar / Devolver
    await wrapper.find('[data-testid="btn-sentido-observar"]').trigger('click')
    await flushPromises()

    // Borrar texto de dictamen
    const textarea = wrapper.find('[data-testid="textarea-dictamen-ubm"]')
    await textarea.setValue('')
    await flushPromises()

    const btnObservar = wrapper.find('[data-testid="btn-observar-declaracion-ubm"]')
    expect(btnObservar.attributes('disabled')).toBeDefined()

    // Escribir motivo
    await textarea.setValue('Falta sello institucional del establecimiento en la página 2')
    await flushPromises()
    expect(wrapper.find('[data-testid="btn-observar-declaracion-ubm"]').attributes('disabled')).toBeUndefined()

    declaracionService.contrafirmarCierreUbm.mockResolvedValueOnce({
      ...declaracionPendienteUbm,
      estadoDeclaracion: 5,
      dictamenUbm: 'Falta sello institucional del establecimiento en la página 2'
    })

    await wrapper.find('[data-testid="btn-observar-declaracion-ubm"]').trigger('click')
    await flushPromises()

    expect(declaracionService.contrafirmarCierreUbm).toHaveBeenCalledWith(94, expect.objectContaining({
      idUsuarioUbm: 1,
      accion: 'OBSERVAR_ACTA',
      dictamenUbm: 'Falta sello institucional del establecimiento en la página 2',
      archivoContrafirmaPdf: null
    }))

    wrapper.unmount()
  })

  it('en Etapa 2: estado 5 (DEVUELTA / OBSERVADA) muestra banner con dictamen UBM', async () => {
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Ramiro', apellidos: 'Quispe' }

    const declaracionObservada = {
      idDeclaracion: 95,
      idUe: 10,
      nombreColegio: 'U.E. Copacabana',
      nombreDirector: 'Ramiro Quispe',
      gestion: 2026,
      tipoAlcance: 1,
      estadoDeclaracion: 5,
      totalActivosValidados: 1,
      codigoVerificacionUuid: '550e8400-e29b-41d4-a716-446655440095',
      dictamenUbm: 'Observación formal: corregir numeración de página y firmas.'
    }

    declaracionService.listarDeclaraciones.mockResolvedValue([declaracionObservada])

    const wrapper = mount(CierreGestionView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    // Ir a Etapa 2
    const btnEtapa2 = wrapper.findAll('button').find(b => b.text().includes('Etapa 2'))
    await btnEtapa2.trigger('click')
    await flushPromises()

    // Verifica badge y banner de observación
    expect(wrapper.text()).toContain('DEVUELTA / OBSERVADA POR UBM')
    const banner = wrapper.find('[data-testid="banner-observacion-ubm-etapa2"]')
    expect(banner.exists()).toBe(true)
    expect(banner.text()).toContain('Observación formal: corregir numeración de página y firmas.')

    wrapper.unmount()
  })
})
