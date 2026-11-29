import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import ControlCumplimientoDeclaracionesTab from '@/views/declaraciones/tabs/ControlCumplimientoDeclaracionesTab.vue'
import CierreGestionView from '@/views/declaraciones/CierreGestionView.vue'

const mockObtenerCumplimiento = vi.fn()
const mockEnviarRecordatorio = vi.fn()
const mockDescargarPdfSellado = vi.fn()
const mockListarDeclaraciones = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarEdificios = vi.fn()
const mockListarActivosPorUe = vi.fn()
const mockListarUsuarios = vi.fn()

vi.mock('@/services/declaracionService', () => {
  const api = {
    obtenerCumplimientoPorGestion: (...args) => mockObtenerCumplimiento(...args),
    enviarRecordatorioDeclaracion: (...args) => mockEnviarRecordatorio(...args),
    descargarPdfSellado: (...args) => mockDescargarPdfSellado(...args),
    listarDeclaraciones: (...args) => mockListarDeclaraciones(...args)
  }
  return {
    default: api,
    declaracionService: api
  }
})

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarEdificios: (...args) => mockListarEdificios(...args)
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivosPorUnidadEducativa: (...args) => mockListarActivosPorUe(...args)
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: (...args) => mockListarUsuarios(...args)
  }
}))

vi.mock('@/utils/notify', () => ({
  notifySuccess: vi.fn(),
  notifyError: vi.fn(),
  notifyWarning: vi.fn()
}))

const resumenMock = (gestion = new Date().getFullYear()) => ({
  gestion,
  totalUnidadesEducativas: 4,
  totalSelladasUbm: 1,
  totalPendienteContrafirma: 1,
  totalPendienteFirmaDirector: 0,
  totalObservadas: 1,
  totalNoPresentaron: 1,
  porcentajeCumplimiento: 25.0,
  unidades: [
    {
      idUe: 11,
      codigoSie: '80730011',
      nombreColegio: 'U.E. Bolivar',
      turno: 1,
      nombreTurno: 'Mañana',
      macrodistrito: 'Centro',
      idDirectorTitular: 102,
      nombreDirectorTitular: 'Luis Mamani',
      ciDirectorTitular: '4829102 LP',
      gestion,
      estadoCumplimiento: 'ENVIADA_PENDIENTE_UBM',
      presentoDeclaracion: true,
      idDeclaracion: 501,
      estadoNumerico: 3,
      alcance: 3,
      nombreAlcance: 'Completa (Exclusivos y Compartidos)',
      totalActivosDeclarados: 42
    },
    {
      idUe: 14,
      codigoSie: '80730014',
      nombreColegio: 'U.E. Eduardo Avaroa',
      turno: 2,
      nombreTurno: 'Tarde',
      macrodistrito: 'Sur',
      idDirectorTitular: 104,
      nombreDirectorTitular: 'Elena Paredes',
      ciDirectorTitular: '4829104 LP',
      gestion,
      estadoCumplimiento: 'NO_PRESENTO',
      presentoDeclaracion: false,
      idDeclaracion: null,
      estadoNumerico: null,
      totalActivosDeclarados: null
    },
    {
      idUe: 12,
      codigoSie: '80730012',
      nombreColegio: 'U.E. Copacabana',
      turno: 2,
      nombreTurno: 'Tarde',
      macrodistrito: 'Cotahuma',
      idDirectorTitular: 103,
      nombreDirectorTitular: 'Rosa Quispe',
      ciDirectorTitular: '4829103 LP',
      gestion,
      estadoCumplimiento: 'OBSERVADA_UBM',
      presentoDeclaracion: false,
      idDeclaracion: 502,
      estadoNumerico: 5,
      totalActivosDeclarados: 18
    },
    {
      idUe: 10,
      codigoSie: '80730010',
      nombreColegio: 'U.E. Ayacucho',
      turno: 1,
      nombreTurno: 'Mañana',
      macrodistrito: 'Centro',
      idDirectorTitular: 101,
      nombreDirectorTitular: 'Ana Gomez',
      ciDirectorTitular: '4829101 LP',
      gestion,
      estadoCumplimiento: 'SELLADA_UBM',
      presentoDeclaracion: true,
      idDeclaracion: 500,
      estadoNumerico: 4,
      totalActivosDeclarados: 35
    }
  ]
})

describe('ControlCumplimientoDeclaracionesTab — Corroboración por Unidad Educativa (Sí / No)', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    authStore = useAuthStore()
    vi.clearAllMocks()
    mockObtenerCumplimiento.mockImplementation((g) => Promise.resolve(resumenMock(g)))
    mockEnviarRecordatorio.mockResolvedValue({ idUe: 14, estadoCumplimiento: 'NO_PRESENTO' })
    mockListarDeclaraciones.mockResolvedValue([])
    mockListarTodasUnidades.mockResolvedValue([])
    mockListarEdificios.mockResolvedValue([])
    mockListarActivosPorUe.mockResolvedValue([])
    mockListarUsuarios.mockResolvedValue([])
  })

  it('renderiza la tabla con U.E. que SÍ enviaron y que NO enviaron, y aplica filtros rápidos', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
    const wrapper = mount(ControlCumplimientoDeclaracionesTab, {
      props: { esAdminUbm: true, esDme: false }
    })
    await flushPromises()

    expect(wrapper.get('[data-testid="texto-progreso-cumplimiento"]').text()).toContain('1 de 4')
    expect(wrapper.get('[data-testid="texto-progreso-cumplimiento"]').text()).toContain('25%')

    // Todas (4 filas)
    expect(wrapper.findAll('tbody tr')).toHaveLength(4)
    expect(wrapper.get('[data-testid="fila-cumplimiento-ue-10"]').text()).toContain('SÍ')
    expect(wrapper.get('[data-testid="fila-cumplimiento-ue-11"]').text()).toContain('SÍ')
    expect(wrapper.get('[data-testid="fila-cumplimiento-ue-14"]').text()).toContain('NO')
    expect(wrapper.get('[data-testid="fila-cumplimiento-ue-12"]').text()).toContain('NO')

    // Filtro rápido: Sí enviaron (2 filas: Ayacucho y Bolivar)
    await wrapper.get('[data-testid="filtro-rapido-si"]').trigger('click')
    expect(wrapper.findAll('tbody tr')).toHaveLength(2)
    expect(wrapper.find('[data-testid="fila-cumplimiento-ue-10"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="fila-cumplimiento-ue-11"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="fila-cumplimiento-ue-14"]').exists()).toBe(false)

    // Filtro rápido: No enviaron (2 filas: Eduardo Avaroa y Copacabana)
    await wrapper.get('[data-testid="filtro-rapido-no"]').trigger('click')
    expect(wrapper.findAll('tbody tr')).toHaveLength(2)
    expect(wrapper.find('[data-testid="fila-cumplimiento-ue-14"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="fila-cumplimiento-ue-12"]').exists()).toBe(true)

    // Volver a Todas
    await wrapper.get('[data-testid="filtro-rapido-todas"]').trigger('click')
    expect(wrapper.findAll('tbody tr')).toHaveLength(4)
  })

  it('cambiar el selector de Gestión (Año) recarga el cumplimiento con la nueva gestión', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
    const wrapper = mount(ControlCumplimientoDeclaracionesTab, {
      props: { esAdminUbm: true, esDme: false }
    })
    await flushPromises()

    const anioAnterior = new Date().getFullYear() - 1
    const selectGestion = wrapper.get('[data-testid="select-gestion-cumplimiento"]')
    await selectGestion.setValue(String(anioAnterior))
    await flushPromises()

    expect(mockObtenerCumplimiento).toHaveBeenCalledWith(anioAnterior)
  })

  it('UBM (Rol 1) puede enviar recordatorio en NO_PRESENTO y abrir contrafirma en ENVIADA_PENDIENTE_UBM', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
    const wrapper = mount(ControlCumplimientoDeclaracionesTab, {
      props: { esAdminUbm: true, esDme: false }
    })
    await flushPromises()

    // Botón Contrafirmar en U.E. Bolivar (ENVIADA_PENDIENTE_UBM)
    const filaBolivar = wrapper.get('[data-testid="fila-cumplimiento-ue-11"]')
    const btnContrafirma = filaBolivar.get('[data-testid="btn-contrafirmar-ue"]')
    await btnContrafirma.trigger('click')
    expect(wrapper.emitted('abrir-contrafirma')).toBeTruthy()
    expect(wrapper.emitted('abrir-contrafirma')[0][0].idDeclaracion).toBe(501)

    // Botón Enviar Recordatorio en U.E. Eduardo Avaroa (NO_PRESENTO)
    const filaAvaroa = wrapper.get('[data-testid="fila-cumplimiento-ue-14"]')
    const btnRecordatorio = filaAvaroa.get('[data-testid="btn-enviar-recordatorio-ue"]')
    await btnRecordatorio.trigger('click')
    await flushPromises()

    expect(mockEnviarRecordatorio).toHaveBeenCalledWith(14, new Date().getFullYear())

    // En SELLADA_UBM (Ayacucho) muestra Ver PDF Final y NO muestra Enviar Recordatorio
    const filaAyacucho = wrapper.get('[data-testid="fila-cumplimiento-ue-10"]')
    expect(filaAyacucho.find('[data-testid="btn-ver-pdf-final-ue"]').exists()).toBe(true)
    expect(filaAyacucho.find('[data-testid="btn-enviar-recordatorio-ue"]').exists()).toBe(false)
  })

  it('DME (Rol 3) visualiza en modo auditoría solo lectura sin botones de contrafirma ni recordatorio', async () => {
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Lucia', apellidos: 'DME' }
    const wrapper = mount(ControlCumplimientoDeclaracionesTab, {
      props: { esAdminUbm: false, esDme: true }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('DME')
    expect(wrapper.find('[data-testid="btn-contrafirmar-ue"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="btn-enviar-recordatorio-ue"]').exists()).toBe(false)
    // Sí puede ver PDF final de la U.E. sellada
    expect(wrapper.get('[data-testid="fila-cumplimiento-ue-10"]').find('[data-testid="btn-ver-pdf-final-ue"]').exists()).toBe(true)
  })

  it('CierreGestionView muestra la pestaña de control por U.E. a UBM/DME y la oculta al Director (Rol 4)', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
    const wrapperUbm = mount(CierreGestionView)
    await flushPromises()
    expect(wrapperUbm.find('[data-testid="tab-control-cumplimiento"]').exists()).toBe(true)
    expect(wrapperUbm.find('[data-testid="panel-control-cumplimiento"]').exists()).toBe(true)

    authStore.usuario = { idUsuario: 40, rol: 4, idUe: 14, nombres: 'Elena', apellidos: 'Paredes' }
    const wrapperDir = mount(CierreGestionView)
    await flushPromises()
    expect(wrapperDir.find('[data-testid="tab-control-cumplimiento"]').exists()).toBe(false)
    expect(wrapperDir.find('[data-testid="panel-control-cumplimiento"]').exists()).toBe(false)
  })
})
