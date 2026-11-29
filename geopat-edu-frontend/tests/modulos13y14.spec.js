import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

const mockListarUsuarios = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarEdificios = vi.fn()
const mockListarSubalcaldias = vi.fn()
const mockListarActivosPorUe = vi.fn()
const mockListarTodosActivos = vi.fn()
const mockCalcularDeficitEdificio = vi.fn()
const mockListarDeclaraciones = vi.fn()
const mockObtenerCuadreEdificio = vi.fn()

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
    remove: vi.fn()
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

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: (...args) => mockListarUsuarios(...args)
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarEdificios: (...args) => mockListarEdificios(...args),
    listarSubalcaldias: (...args) => mockListarSubalcaldias(...args)
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivosPorUnidadEducativa: (...args) => mockListarActivosPorUe(...args),
    listarTodosActivos: (...args) => mockListarTodosActivos(...args),
    calcularDeficitEdificio: (...args) => mockCalcularDeficitEdificio(...args)
  }
}))

vi.mock('@/services/declaracionService', () => ({
  default: {
    listarDeclaraciones: (...args) => mockListarDeclaraciones(...args),
    obtenerCuadreEdificio: (...args) => mockObtenerCuadreEdificio(...args),
    generarCierreGestion: vi.fn(),
    descargarPdfCartaCierre: vi.fn(),
    subirPdfSelladoCierre: vi.fn(),
    descargarPdfSelladoCierre: vi.fn(),
    validarCierreUbm: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn()
}))

import CierreGestionView from '@/views/declaraciones/CierreGestionView.vue'
import VisorSigView from '@/views/infraestructura/VisorSigView.vue'

describe('Módulos 13 y 14 — CierreGestionView y VisorSigView', () => {
  let authStore

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
  })

  it('CierreGestionView renderiza el modal de Cuadre de Edificio con los campos reales de CuadreInventarioEdificioDTO', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarUsuarios.mockResolvedValue([
      { idUsuario: 4, rol: 4, nombres: 'Elena', apellidos: 'Paredes', carnetIdentidad: '6123456', idUe: 10 }
    ])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana', codigoSieAcademico: '80731010', idSieInfraestructura: 1, turno: 1 }
    ])
    mockListarEdificios.mockResolvedValue([
      { idSieInfraestructura: 1, codigoSieInfraestructura: '80730001', nombreEdificio: 'Módulo Copacabana', idUeResponsable: 10 }
    ])
    mockListarActivosPorUe.mockResolvedValue([
      { idActivo: 1, codigoPatrimonial: '100000000000001', estadoFisico: 1, esOperativo: true }
    ])
    mockListarDeclaraciones.mockResolvedValue([])
    mockObtenerCuadreEdificio.mockResolvedValue({
      idSieInfraestructura: 1,
      codigoSieInfraestructura: '80730001',
      nombreEdificio: 'Módulo Copacabana',
      gestion: new Date().getFullYear(),
      totalActivosFisicos: 12,
      totalActivosDeclarados: 10,
      diferencia: 2,
      estaCuadrado: false,
      cantidadActas: 2,
      activosFaltantes: ['100000000000011', '100000000000012'],
      activosSobrantes: ['100000000000099']
    })

    const wrapper = mount(CierreGestionView)
    await flushPromises()

    await wrapper.get('[data-testid="tab-historial-declaraciones"]').trigger('click')
    await flushPromises()

    const btnCuadre = wrapper.findAll('button').find(b => b.text().includes('Cuadre Edificio'))
    expect(btnCuadre).toBeTruthy()
    await btnCuadre.trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-cuadre-edificio"]')
    expect(modal.text()).toContain('Inconsistencia Detectada en Cierre Fiscal')
    expect(wrapper.get('[data-testid="cuadre-fisicos"]').text()).toBe('12')
    expect(wrapper.get('[data-testid="cuadre-declarados"]').text()).toBe('10')
    expect(wrapper.get('[data-testid="cuadre-diferencia"]').text()).toBe('2')
    expect(wrapper.get('[data-testid="cuadre-cantidad-actas"]').text()).toBe('2')
    expect(wrapper.get('[data-testid="cuadre-faltantes"]').text()).toContain('100000000000011')
    expect(wrapper.get('[data-testid="cuadre-sobrantes"]').text()).toContain('100000000000099')
  })

  it('CierreGestionView bloquea la carga de PDF sellado en Etapa 2 cuando la declaración está Aprobada (4) o Enviada (3)', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Elena', apellidos: 'Paredes' }

    mockListarUsuarios.mockResolvedValue([])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana', codigoSieAcademico: '80731010', idSieInfraestructura: 1, turno: 1 }
    ])
    mockListarEdificios.mockResolvedValue([
      { idSieInfraestructura: 1, codigoSieInfraestructura: '80730001', nombreEdificio: 'Módulo Copacabana', idUeResponsable: 10 }
    ])
    mockListarActivosPorUe.mockResolvedValue([])
    mockListarDeclaraciones.mockResolvedValue([
      {
        idDeclaracion: 77,
        idUe: 10,
        nombreColegio: 'U.E. Copacabana',
        gestion: new Date().getFullYear(),
        estadoDeclaracion: 4,
        codigoVerificacionUuid: 'UUID-APROBADA-77',
        totalActivosVigentes: 15
      }
    ])

    const wrapper = mount(CierreGestionView)
    await flushPromises()

    // Ir a Etapa 2
    const btnEtapa2 = wrapper.findAll('button').find(b => b.text().includes('Etapa 2: Descarga y Remisión'))
    await btnEtapa2.trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="aviso-bloqueo-carga-pdf"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="aviso-bloqueo-carga-pdf"]').text()).toContain('aprobada y archivada')
    expect(wrapper.get('[data-testid="input-pdf-sellado-cierre"]').attributes('disabled')).toBeDefined()
    expect(wrapper.get('[data-testid="btn-subir-pdf-sellado-cierre"]').attributes('disabled')).toBeDefined()
  })

  it('VisorSigView monta sin errores de Compass, muestra filtros para Admin UBM y carga subalcaldías dinámicamente', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarEdificios.mockResolvedValue([
      {
        idSieInfraestructura: 1,
        codigoSieInfraestructura: '80730001',
        nombreEdificio: 'Edificio Central',
        nombreSubalcaldia: 'Subalcaldía Centro',
        areaPoligonoGps: 'POLYGON((-68.12 -16.49, -68.11 -16.49, -68.11 -16.50, -68.12 -16.50, -68.12 -16.49))'
      }
    ])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana', codigoSieAcademico: '80731010', turno: 4, nivelEducativo: 2, cantidadEstudiantes: 200 }
    ])
    mockListarTodosActivos.mockResolvedValue([])
    mockListarSubalcaldias.mockResolvedValue([
      { idSubalcaldia: 1, nombreSubalcaldia: 'Subalcaldía Centro' },
      { idSubalcaldia: 2, nombreSubalcaldia: 'Subalcaldía Cotahuma' },
      { idSubalcaldia: 3, nombreSubalcaldia: 'Subalcaldía Hampaturi' }
    ])
    mockCalcularDeficitEdificio.mockResolvedValue({
      matriculaMaximaTurno: 200,
      totalMobiliarioOperativo: 210,
      diferenciaDeficitSuperavit: 10,
      estadoSemaforo: 'EQUILIBRADO'
    })

    const warnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {})
    const mapaDiv = document.createElement('div')
    mapaDiv.id = 'mapa-visor'
    document.body.appendChild(mapaDiv)

    try {
      const wrapper = mount(VisorSigView, { attachTo: document.body })
      await flushPromises()

      expect(mockListarSubalcaldias).toHaveBeenCalledTimes(1)
      const selectMacro = wrapper.get('[data-testid="filtro-macrodistrito-sig"]')
      expect(selectMacro.text()).toContain('Subalcaldía Centro')
      expect(selectMacro.text()).toContain('Subalcaldía Cotahuma')
      expect(selectMacro.text()).toContain('Subalcaldía Hampaturi')
      expect(wrapper.text()).toContain('Vista La Paz Central')
      expect(wrapper.text()).toContain('Continuo')

      const warningsCompass = warnSpy.mock.calls.filter(args => String(args[0] || '').includes('Compass'))
      expect(warningsCompass).toHaveLength(0)

      wrapper.unmount()
    } finally {
      warnSpy.mockRestore()
      mapaDiv.remove()
    }
  })
})
