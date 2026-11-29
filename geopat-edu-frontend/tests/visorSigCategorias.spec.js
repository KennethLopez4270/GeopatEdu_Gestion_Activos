import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import VisorSigView from '@/views/infraestructura/VisorSigView.vue'

const mockListarEdificios = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarSubalcaldias = vi.fn()
const mockListarTodosActivos = vi.fn()
const mockListarResumenSigTodosPredios = vi.fn()
const mockDescargarReporteSigPdf = vi.fn()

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

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: (...args) => mockListarEdificios(...args),
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarSubalcaldias: (...args) => mockListarSubalcaldias(...args)
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: (...args) => mockListarTodosActivos(...args),
    listarResumenInventarioSigTodosPredios: (...args) => mockListarResumenSigTodosPredios(...args),
    descargarReporteInfraestructuraSigPdf: (...args) => mockDescargarReporteSigPdf(...args)
  }
}))

const mockNotifyError = vi.fn()
const mockToast = vi.fn()

vi.mock('@/utils/notify', () => ({
  notifyError: (...args) => mockNotifyError(...args),
  toast: (...args) => mockToast(...args)
}))

describe('VisorSigView — Conteo real por categorías MEFP 2026, selección de U.E. y semáforo operativo', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    authStore = useAuthStore()
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
    vi.clearAllMocks()

    mockListarEdificios.mockResolvedValue([
      {
        idSieInfraestructura: 1,
        codigoSieInfraestructura: '80730001',
        nombreEdificio: 'Módulo Copacabana',
        numeroDistrito: 1,
        nombreSubalcaldia: 'Subalcaldía Centro',
        areaPoligonoGps: 'POLYGON((-68.12 -16.49, -68.11 -16.49, -68.11 -16.50, -68.12 -16.50, -68.12 -16.49))'
      }
    ])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana Mañana', codigoSieAcademico: '80731010', turno: 1, nivelEducativo: 2, cantidadEstudiantes: 50 },
      { idUe: 20, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana Tarde', codigoSieAcademico: '80731020', turno: 2, nivelEducativo: 3, cantidadEstudiantes: 80 }
    ])
    mockListarSubalcaldias.mockResolvedValue([{ idSubalcaldia: 1, nombreSubalcaldia: 'Subalcaldía Centro' }])
    mockListarTodosActivos.mockResolvedValue([])
    mockDescargarReporteSigPdf.mockResolvedValue(new Blob(['%PDF-1.4'], { type: 'application/pdf' }))

    mockListarResumenSigTodosPredios.mockResolvedValue([
      {
        idSieInfraestructura: 1,
        codigoSieInfraestructura: '80730001',
        nombreEdificio: 'Módulo Copacabana',
        totalActivosVigentes: 12,
        totalOperativos: 11,
        totalFueraDeUso: 1,
        porcentajeOperatividad: 91.7,
        totalCompartidos: 5,
        totalExclusivos: 7,
        estadoOperativoSemaforo: 'OPTIMO',
        conteoPorCategoria: [
          {
            idCategoria: 1,
            nombreCategoria: 'Mobiliario Escolar y de Oficina',
            totalActivos: 6,
            operativos: 5,
            fueraDeUso: 1,
            detalleBienes: [
              { codigoClasificador: '43110', nombreBien: 'Pupitre Unipersonal Metálico', cantidad: 3, operativos: 3, fueraDeUso: 0 },
              { codigoClasificador: '43120', nombreBien: 'Silla Escolar Ergonómica', cantidad: 3, operativos: 2, fueraDeUso: 1 }
            ]
          },
          {
            idCategoria: 5,
            nombreCategoria: 'Equipamiento Deportivo',
            totalActivos: 4,
            operativos: 4,
            fueraDeUso: 0,
            detalleBienes: [
              { codigoClasificador: '45210', nombreBien: 'Set de Balones Deportivos', cantidad: 4, operativos: 4, fueraDeUso: 0 }
            ]
          },
          {
            idCategoria: 2,
            nombreCategoria: 'Equipo de Computación',
            totalActivos: 2,
            operativos: 2,
            fueraDeUso: 0,
            detalleBienes: [
              { codigoClasificador: '43121', nombreBien: 'Computadora de Escritorio', cantidad: 2, operativos: 2, fueraDeUso: 0 }
            ]
          }
        ],
        unidadesEducativas: [
          {
            idUe: 10,
            codigoSieAcademico: '80731010',
            nombreColegio: 'U.E. Copacabana Mañana',
            matriculaEstudiantes: 50,
            totalActivosVigentes: 8,
            totalOperativos: 7,
            totalFueraDeUso: 1,
            porcentajeOperatividad: 87.5,
            totalCompartidos: 5,
            totalExclusivos: 3,
            estadoOperativoSemaforo: 'OPTIMO',
            conteoPorCategoria: [
              {
                idCategoria: 1,
                nombreCategoria: 'Mobiliario Escolar y de Oficina',
                totalActivos: 6,
                operativos: 5,
                fueraDeUso: 1,
                detalleBienes: [
                  { codigoClasificador: '43110', nombreBien: 'Pupitre Unipersonal Metálico', cantidad: 3, operativos: 3, fueraDeUso: 0 },
                  { codigoClasificador: '43120', nombreBien: 'Silla Escolar Ergonómica', cantidad: 3, operativos: 2, fueraDeUso: 1 }
                ]
              },
              {
                idCategoria: 2,
                nombreCategoria: 'Equipo de Computación',
                totalActivos: 2,
                operativos: 2,
                fueraDeUso: 0,
                detalleBienes: [
                  { codigoClasificador: '43121', nombreBien: 'Computadora de Escritorio', cantidad: 2, operativos: 2, fueraDeUso: 0 }
                ]
              }
            ]
          },
          {
            idUe: 20,
            codigoSieAcademico: '80731020',
            nombreColegio: 'U.E. Copacabana Tarde',
            matriculaEstudiantes: 80,
            totalActivosVigentes: 9,
            totalOperativos: 9,
            totalFueraDeUso: 0,
            porcentajeOperatividad: 100.0,
            totalCompartidos: 5,
            totalExclusivos: 4,
            estadoOperativoSemaforo: 'OPTIMO',
            conteoPorCategoria: [
              {
                idCategoria: 1,
                nombreCategoria: 'Mobiliario Escolar y de Oficina',
                totalActivos: 5,
                operativos: 5,
                fueraDeUso: 0,
                detalleBienes: [
                  { codigoClasificador: '43110', nombreBien: 'Pupitre Unipersonal Metálico', cantidad: 3, operativos: 3, fueraDeUso: 0 },
                  { codigoClasificador: '43120', nombreBien: 'Silla Escolar Ergonómica', cantidad: 2, operativos: 2, fueraDeUso: 0 }
                ]
              },
              {
                idCategoria: 5,
                nombreCategoria: 'Equipamiento Deportivo',
                totalActivos: 4,
                operativos: 4,
                fueraDeUso: 0,
                detalleBienes: [
                  { codigoClasificador: '45210', nombreBien: 'Set de Balones Deportivos', cantidad: 4, operativos: 4, fueraDeUso: 0 }
                ]
              }
            ]
          }
        ]
      }
    ])
  })

  it('al hacer clic en una Unidad Educativa actualiza totales, categorías y desglose de bienes sin mostrar déficit antiguo', async () => {
    const mapaDiv = document.createElement('div')
    mapaDiv.id = 'mapa-visor'
    document.body.appendChild(mapaDiv)

    try {
      const wrapper = mount(VisorSigView, { attachTo: document.body })
      await flushPromises()

      // Vista inicial: Consolidado del predio (12 activos vigentes)
      expect(wrapper.get('[data-testid="total-activos-vigentes-sig"]').text()).toBe('12')
      expect(wrapper.get('[data-testid="porcentaje-operatividad-sig"]').text()).toBe('91.7%')
      expect(wrapper.text()).not.toContain('Matrícula Base para Mobiliario')
      expect(wrapper.text()).not.toContain('Indicador de Cobertura y Déficit')
      expect(wrapper.text()).not.toContain('pupitres/mesas')

      // Hacer clic en U.E. Copacabana Mañana (id=10)
      await wrapper.get('[data-testid="tarjeta-ue-sig-10"]').trigger('click')
      await flushPromises()

      expect(wrapper.get('[data-testid="titulo-alcance-sig"]').text()).toContain('U.E. Copacabana Mañana')
      expect(wrapper.get('[data-testid="total-activos-vigentes-sig"]').text()).toBe('8')
      expect(wrapper.get('[data-testid="total-operativos-sig"]').text()).toBe('7')
      expect(wrapper.get('[data-testid="total-fuera-uso-sig"]').text()).toBe('1')
      expect(wrapper.find('[data-testid="categoria-sig-1"]').exists()).toBe(true)
      expect(wrapper.find('[data-testid="categoria-sig-2"]').exists()).toBe(true)
      expect(wrapper.find('[data-testid="categoria-sig-5"]').exists()).toBe(false)

      // Expandir Mobiliario Escolar y verificar desglose Pupitres vs Sillas
      await wrapper.get('[data-testid="btn-toggle-categoria-1"]').trigger('click')
      const detalle = wrapper.get('[data-testid="detalle-bienes-cat-1"]').text()
      expect(detalle).toContain('Pupitre Unipersonal Metálico')
      expect(detalle).toContain('Silla Escolar Ergonómica')

      // Generar reporte enfocado en U.E. 10
      await wrapper.get('[data-testid="btn-generar-reporte-sig"]').trigger('click')
      await flushPromises()
      expect(mockDescargarReporteSigPdf).toHaveBeenCalledWith(1, 10)
      expect(mockToast).toHaveBeenCalledWith('Reporte patrimonial SIG generado en PDF.', 'success')
      expect(mockNotifyError).not.toHaveBeenCalled()

      // Volver a Todo el Predio
      await wrapper.get('[data-testid="btn-todo-el-predio"]').trigger('click')
      await flushPromises()
      expect(wrapper.get('[data-testid="total-activos-vigentes-sig"]').text()).toBe('12')

      wrapper.unmount()
    } finally {
      mapaDiv.remove()
    }
  })
})
