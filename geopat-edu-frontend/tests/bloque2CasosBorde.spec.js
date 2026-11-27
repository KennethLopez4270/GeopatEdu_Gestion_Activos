import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import {
  MAX_CANTIDAD_DOTACION,
  validarCantidadDotacion
} from '@/utils/dotacionesPayload'

const notifyMocks = vi.hoisted(() => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn()
}))

const migracionMocks = vi.hoisted(() => ({
  descargarPlantillaExcel: vi.fn(),
  importarPlanillaExcel: vi.fn(),
  listarTodosLotes: vi.fn(),
  procesarLoteJson: vi.fn(),
  darVistoBuenoDirector: vi.fn(),
  observarLoteDirector: vi.fn(),
  listarPorLoteCustodio: vi.fn()
}))

const inventarioMocks = vi.hoisted(() => ({
  listarCatalogo: vi.fn(),
  listarDotaciones: vi.fn(),
  listarDotacionesPorUe: vi.fn(),
  crearSolicitudDotacion: vi.fn(),
  crearDotacionOficio: vi.fn(),
  calcularDeficitEdificio: vi.fn(),
  calcularDeficitTodosEdificios: vi.fn()
}))

const infraMocks = vi.hoisted(() => ({
  listarSubalcaldias: vi.fn(),
  listarDistritosPorSubalcaldia: vi.fn(),
  listarEdificios: vi.fn(),
  listarUnidadesEducativas: vi.fn(),
  listarTodasUnidades: vi.fn(),
  listarUnidadesPorEdificio: vi.fn(),
  listarAmbientes: vi.fn(),
  listarAmbientesPorEdificio: vi.fn(),
  listarAmbientesPorUnidad: vi.fn(),
  crearUnidadEducativa: vi.fn(),
  actualizarUnidadEducativa: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn(), replace: vi.fn() })
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: notifyMocks.notifyExito,
  notifyError: notifyMocks.notifyError,
  notifyAdvertencia: notifyMocks.notifyAdvertencia,
  confirmar: vi.fn().mockResolvedValue(true)
}))

vi.mock('@/services/migracionService', () => ({
  default: migracionMocks,
  migracionService: migracionMocks
}))

vi.mock('@/services/inventarioService', () => ({
  default: inventarioMocks,
  inventarioService: inventarioMocks
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: infraMocks,
  infraestructuraService: infraMocks
}))

vi.mock('@/services/reasignacionService', () => ({
  default: { obtenerDirectoresDisponibles: vi.fn().mockResolvedValue([]) },
  reasignacionService: { obtenerDirectoresDisponibles: vi.fn().mockResolvedValue([]) }
}))

vi.mock('@/utils/categoriasBienes', () => ({
  combinarOpcionesCategorias: () => [{ value: 1, label: 'Mobiliario Escolar' }],
  cargarCategoriasBienesDinamicas: vi.fn().mockResolvedValue([]),
  categoriasBienesCache: { value: [] }
}))

import { useAuthStore } from '@/store/authStore'
import MigracionView from '@/views/migracion/MigracionView.vue'
import ResumenDirectivoView from '@/views/inventario/ResumenDirectivoView.vue'
import InfraestructuraView from '@/views/infraestructura/InfraestructuraView.vue'

describe('Bloque 2 — Casos borde Frontend (UE, Migración Excel y Dotaciones)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()

    inventarioMocks.listarCatalogo.mockResolvedValue([
      { idCatalogo: 1, codigoClasificador: '43110', nombreBien: 'Pupitre Escolar', categoria: 1 }
    ])
    inventarioMocks.listarDotaciones.mockResolvedValue([])
    inventarioMocks.listarDotacionesPorUe.mockResolvedValue([])
    inventarioMocks.calcularDeficitEdificio.mockResolvedValue(null)
    inventarioMocks.calcularDeficitTodosEdificios.mockResolvedValue([])

    infraMocks.listarSubalcaldias.mockResolvedValue([])
    infraMocks.listarDistritosPorSubalcaldia.mockResolvedValue([])
    infraMocks.listarEdificios.mockResolvedValue([
      { idSieInfraestructura: 1, codigoSieInfraestructura: 'SIE-1', nombreEdificio: 'Edificio Central', marcaBaja: false }
    ])
    infraMocks.listarUnidadesEducativas.mockResolvedValue([])
    infraMocks.listarTodasUnidades.mockResolvedValue([])
    infraMocks.listarUnidadesPorEdificio.mockResolvedValue([])
    infraMocks.listarAmbientes.mockResolvedValue([])
    infraMocks.listarAmbientesPorEdificio.mockResolvedValue([])
    infraMocks.listarAmbientesPorUnidad.mockResolvedValue([])
  })

  it('validarCantidadDotacion rechaza <= 0, decimales y > 5000, y acepta 1..5000', () => {
    expect(MAX_CANTIDAD_DOTACION).toBe(5000)
    expect(validarCantidadDotacion(0).valido).toBe(false)
    expect(validarCantidadDotacion(-10).valido).toBe(false)
    expect(validarCantidadDotacion(5001).valido).toBe(false)
    expect(validarCantidadDotacion(12.5).valido).toBe(false)
    expect(validarCantidadDotacion(NaN).valido).toBe(false)
    expect(validarCantidadDotacion(1).valido).toBe(true)
    expect(validarCantidadDotacion(5000).valido).toBe(true)
  })

  it('ResumenDirectivoView bloquea envío de solicitud de dotación con cantidad > 5000 antes de llamar al API', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Prueba' }
    authStore.ueActiva = { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Prueba', turno: 1 }

    const wrapper = mount(ResumenDirectivoView, {
      global: { stubs: { SearchableSelect: true, BasePagination: true } }
    })
    await flushPromises()

    wrapper.vm.formSolicitud = { idCatalogo: 1, cantidadSolicitada: 5001, justificativo: 'Prueba exceso' }
    await wrapper.vm.enviarSolicitudDirector()

    expect(inventarioMocks.crearSolicitudDotacion).not.toHaveBeenCalled()
    expect(notifyMocks.notifyError).toHaveBeenCalledWith(expect.stringContaining('5000'))
  })

  it('InfraestructuraView rechaza cantidadEstudiantes negativa y turno fuera de 1..4 sin llamar al API', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'DME' }

    const wrapper = mount(InfraestructuraView, {
      global: { stubs: { BasePagination: true, SearchableSelect: true } }
    })
    await flushPromises()

    wrapper.vm.abrirModalNuevaUnidad()
    wrapper.vm.formUnidad.codigoSieAcademico = '80730999'
    wrapper.vm.formUnidad.nombreColegio = 'U.E. Negativa'
    wrapper.vm.formUnidad.turno = 1
    wrapper.vm.formUnidad.cantidadEstudiantes = -15
    await wrapper.vm.guardarNuevaUnidad()

    expect(infraMocks.crearUnidadEducativa).not.toHaveBeenCalled()
    expect(wrapper.vm.errorModalUnidad).toContain('mayor o igual a cero')

    wrapper.vm.formUnidad.cantidadEstudiantes = 100
    wrapper.vm.formUnidad.turno = 99
    await wrapper.vm.guardarNuevaUnidad()

    expect(infraMocks.crearUnidadEducativa).not.toHaveBeenCalled()
    expect(wrapper.vm.errorModalUnidad).toContain('Continuo (4)')
  })

  it('InfraestructuraView permite registrar U.E. con turno 4 (Continuo) y matrícula 0', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'DME' }
    infraMocks.crearUnidadEducativa.mockResolvedValue({
      idUe: 88,
      idSieInfraestructura: 1,
      codigoSieAcademico: '80730888',
      nombreColegio: 'U.E. Continuo',
      turno: 4,
      cantidadEstudiantes: 0
    })

    const wrapper = mount(InfraestructuraView, {
      global: { stubs: { BasePagination: true, SearchableSelect: true } }
    })
    await flushPromises()

    wrapper.vm.abrirModalNuevaUnidad()
    wrapper.vm.formUnidad.codigoSieAcademico = '80730888'
    wrapper.vm.formUnidad.nombreColegio = 'U.E. Continuo'
    wrapper.vm.formUnidad.turno = 4
    wrapper.vm.formUnidad.cantidadEstudiantes = 0
    await wrapper.vm.guardarNuevaUnidad()
    await flushPromises()

    expect(infraMocks.crearUnidadEducativa).toHaveBeenCalledWith(expect.objectContaining({
      turno: 4,
      cantidadEstudiantes: 0
    }))
  })

  it('MigracionView muestra el mensaje exacto del backend cuando se sube un Excel corrupto o vacío (HTTP 400)', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1 }
    migracionMocks.importarPlanillaExcel.mockRejectedValue({
      response: {
        status: 400,
        data: { mensaje: 'El archivo adjunto no es un documento Excel (.xlsx) válido.' }
      }
    })

    const wrapper = mount(MigracionView)
    const fakeFile = new File(['%PDF-1.4'], 'falso.xlsx', { type: 'application/pdf' })
    wrapper.vm.archivoSeleccionado = fakeFile

    await wrapper.vm.handleImportar()
    await flushPromises()

    expect(notifyMocks.notifyError).toHaveBeenCalledWith('El archivo adjunto no es un documento Excel (.xlsx) válido.')
    expect(wrapper.find('[role="alert"]').exists()).toBe(true)
    expect(wrapper.find('[role="alert"]').text()).toContain('no es un documento Excel (.xlsx) válido')
  })
})
