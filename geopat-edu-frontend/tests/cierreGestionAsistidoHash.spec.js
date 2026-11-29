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
const HASH_MOCK = 'a'.repeat(64)

describe('Puntos 16.3 y 16.4 — CierreGestionView: Emisión Asistida UBM, Solo Consulta DME y SHA-256', () => {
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
    declaracionService.listarDeclaraciones.mockResolvedValue([])
  })

  it('para Rol 1 UBM exige modal de Emisión Asistida con motivo y checkbox, envía emisionAsistidaUbm=true y muestra UUID + SHA-256', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Gonzalo', apellidos: 'Alarcón' }

    const declaracionGenerada = {
      idDeclaracion: 91,
      idUe: 10,
      nombreColegio: 'U.E. Copacabana',
      nombreDirector: 'Ramiro Quispe',
      gestion: new Date().getFullYear(),
      tipoAlcance: 3,
      estadoDeclaracion: 1,
      totalActivosValidados: 1,
      codigoVerificacionUuid: '550e8400-e29b-41d4-a716-446655440091',
      hashSha256Padron: HASH_MOCK,
      emisionAsistidaUbm: true
    }

    declaracionService.generarCierreGestion.mockResolvedValueOnce(declaracionGenerada)
    declaracionService.listarDeclaraciones
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([declaracionGenerada])

    const wrapper = mount(CierreGestionView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    await wrapper.get('[data-testid="tab-historial-declaraciones"]').trigger('click')
    await flushPromises()

    // Pulsar generar abre el modal de emisión asistida (no llama directo al backend)
    await wrapper.find('[data-testid="btn-generar-cierre-anual"]').trigger('click')
    expect(declaracionService.generarCierreGestion).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="modal-emision-asistida-ubm"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="modal-emision-asistida-ubm"]').text()).toContain('Ramiro Quispe')
    expect(wrapper.find('[data-testid="modal-emision-asistida-ubm"]').text()).toContain('4000007')

    // Botón de confirmación deshabilitado hasta llenar motivo y marcar checkbox
    const btnConfirmar = wrapper.find('[data-testid="btn-confirmar-asistida-ubm"]')
    expect(btnConfirmar.attributes('disabled')).toBeDefined()

    await wrapper.find('[data-testid="input-motivo-asistida-ubm"]').setValue('Asistencia técnica presencial en UBM')
    expect(btnConfirmar.attributes('disabled')).toBeDefined()

    await wrapper.find('[data-testid="check-confirmacion-asistida-ubm"]').setValue(true)
    expect(btnConfirmar.attributes('disabled')).toBeUndefined()

    await btnConfirmar.trigger('click')
    await flushPromises()

    expect(declaracionService.generarCierreGestion).toHaveBeenCalledWith(expect.objectContaining({
      idUe: 10,
      usuarioDirector: 1,
      emisionAsistidaUbm: true,
      motivoEmisionAsistida: 'Asistencia técnica presencial en UBM'
    }))

    // Automáticamente en Etapa 2: muestra UUID, SHA-256 y badge Emisión Asistida UBM
    expect(wrapper.find('[data-testid="etapa2-uuid"]').text()).toContain('550e8400-e29b-41d4-a716-446655440091')
    expect(wrapper.find('[data-testid="etapa2-hash-sha256"]').text()).toBe(HASH_MOCK)
    expect(wrapper.find('[data-testid="badge-emision-asistida-etapa2"]').exists()).toBe(true)

    wrapper.unmount()
  })

  it('para Rol 3 DME oculta el botón de emisión y muestra etiqueta de solo consulta', async () => {
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Miriam', apellidos: 'Flores' }

    const wrapper = mount(CierreGestionView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true, BasePagination: true }
      }
    })
    await flushPromises()

    await wrapper.get('[data-testid="tab-historial-declaraciones"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="btn-generar-cierre-anual"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="aviso-solo-consulta-dme"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="aviso-solo-consulta-dme"]').text()).toContain('Solo consulta')

    wrapper.unmount()
  })
})
