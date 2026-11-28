import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import InfraestructuraView from '@/views/infraestructura/InfraestructuraView.vue'
import GestionAmbientesView from '@/views/infraestructura/GestionAmbientesView.vue'
import infraestructuraService from '@/services/infraestructuraService'
import { reasignacionService } from '@/services/reasignacionService'
import { confirmar, notifyExito } from '@/utils/notify'

vi.mock('leaflet', () => {
  const layerMock = {
    addTo: vi.fn().mockReturnThis(),
    setLatLngs: vi.fn(),
    on: vi.fn(),
    bindTooltip: vi.fn().mockReturnThis(),
    openTooltip: vi.fn().mockReturnThis(),
    getBounds: vi.fn(() => ({}))
  }
  const mapMock = {
    setView: vi.fn().mockReturnThis(),
    on: vi.fn(),
    off: vi.fn(),
    remove: vi.fn(),
    removeLayer: vi.fn(),
    fitBounds: vi.fn(),
    invalidateSize: vi.fn(),
    flyTo: vi.fn()
  }
  return {
    default: {
      map: vi.fn(() => mapMock),
      tileLayer: vi.fn(() => layerMock),
      polygon: vi.fn(() => layerMock),
      marker: vi.fn(() => layerMock),
      circleMarker: vi.fn(() => layerMock),
      divIcon: vi.fn(() => ({})),
      latLngBounds: vi.fn(() => ({}))
    }
  }
})

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn(),
    listarSubalcaldias: vi.fn(),
    listarDistritosPorSubalcaldia: vi.fn(),
    listarTodasUnidades: vi.fn(),
    listarUnidadesPorEdificio: vi.fn(),
    listarAmbientesPorEdificio: vi.fn(),
    listarAmbientesVisiblesPorUnidadEducativa: vi.fn(),
    crearEdificio: vi.fn(),
    actualizarEdificio: vi.fn(),
    crearUnidadEducativa: vi.fn(),
    actualizarUnidadEducativa: vi.fn(),
    designarDirectorTitular: vi.fn(),
    designarResponsableCompartido: vi.fn(),
    crearAmbiente: vi.fn(),
    actualizarAmbiente: vi.fn(),
    darBajaAmbiente: vi.fn()
  }
}))

vi.mock('@/services/reasignacionService', () => ({
  reasignacionService: {
    obtenerDirectoresDisponibles: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  confirmar: vi.fn()
}))

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('Módulos 3 y 4 — InfraestructuraView y GestionAmbientesView', () => {
  let pinia
  let authStore

  beforeEach(async () => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO

    infraestructuraService.listarSubalcaldias.mockResolvedValue([
      { idSubalcaldia: 1, nombreSubalcaldia: 'Centro' }
    ])
    infraestructuraService.listarDistritosPorSubalcaldia.mockResolvedValue([
      { idDistrito: 1, numeroDistrito: 1, nombreSubalcaldia: 'Centro' }
    ])
    infraestructuraService.listarEdificios.mockResolvedValue([
      {
        idSieInfraestructura: 1,
        codigoSieInfraestructura: '80730001',
        nombreEdificio: 'Edificio Central Copacabana',
        idDistrito: 1,
        numeroDistrito: 1,
        nombreSubalcaldia: 'Centro',
        areaPoligonoGps: 'POLYGON((-68.13500 -16.50200, -68.13400 -16.50200, -68.13400 -16.50300, -68.13500 -16.50200))',
        marcaBaja: false
      }
    ])
    infraestructuraService.listarUnidadesPorEdificio.mockResolvedValue([
      {
        idUe: 10,
        idSieInfraestructura: 1,
        codigoSieAcademico: '80730010',
        nombreColegio: 'U.E. Copacabana Mañana',
        turno: 1,
        nivelEducativo: 3,
        cantidadEstudiantes: 400,
        marcaBaja: false
      },
      {
        idUe: 11,
        idSieInfraestructura: 1,
        codigoSieAcademico: '80730011',
        nombreColegio: 'U.E. Copacabana Noche',
        turno: 3,
        nivelEducativo: 5,
        cantidadEstudiantes: 210,
        marcaBaja: false
      },
      {
        idUe: 12,
        idSieInfraestructura: 1,
        codigoSieAcademico: '80730012',
        nombreColegio: 'U.E. Copacabana Continuo',
        turno: 4,
        nivelEducativo: 4,
        cantidadEstudiantes: 150,
        marcaBaja: false
      }
    ])
    infraestructuraService.listarAmbientesPorEdificio.mockResolvedValue([
      {
        idAmbiente: 100,
        idSieInfraestructura: 1,
        idUe: 10,
        nombreUnidadEducativa: 'U.E. Copacabana Mañana',
        nombreAmbiente: 'Dirección Mañana',
        tipoUso: 1,
        categoriaEspacio: 2,
        nivelEscolar: 4,
        capacidadAlumnos: 0,
        totalActivos: 7,
        marcaBaja: false
      },
      {
        idAmbiente: 101,
        idSieInfraestructura: 1,
        idUe: null,
        nombreUnidadEducativa: null,
        nombreAmbiente: 'Aula 101 Compartida',
        tipoUso: 2,
        categoriaEspacio: 1,
        nivelEscolar: 3,
        capacidadAlumnos: 35,
        totalActivos: 0,
        marcaBaja: false
      }
    ])
    reasignacionService.obtenerDirectoresDisponibles.mockResolvedValue([
      { idUsuario: 7, nombres: 'Elena', apellidos: 'Quispe', carnetIdentidad: '7777777' }
    ])
  })

  describe('InfraestructuraView', () => {
    it('guarda edición de edificio y creación de U.E. sin ReferenceError y recarga el catálogo', async () => {
      authStore.usuario = { idUsuario: 3, rol: 3 }
      infraestructuraService.actualizarEdificio.mockResolvedValue({
        idSieInfraestructura: 1,
        codigoSieInfraestructura: '80730001',
        nombreEdificio: 'Edificio Central Actualizado',
        idDistrito: 1,
        areaPoligonoGps: 'POLYGON((-68.13500 -16.50200, -68.13400 -16.50200, -68.13400 -16.50300, -68.13500 -16.50200))'
      })
      infraestructuraService.crearUnidadEducativa.mockResolvedValue({
        idUe: 20,
        idSieInfraestructura: 1,
        codigoSieAcademico: '80730020',
        nombreColegio: 'U.E. Nueva',
        turno: 2,
        nivelEducativo: 4,
        cantidadEstudiantes: 300
      })

      const wrapper = mount(InfraestructuraView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      // Editar edificio
      await wrapper.vm.abrirModalEditarEdificio(wrapper.vm.edificios[0])
      wrapper.vm.formEdificio.nombreEdificio = 'Edificio Central Actualizado'
      await wrapper.vm.guardarNuevoEdificio()
      await flushPromises()

      expect(infraestructuraService.actualizarEdificio).toHaveBeenCalledTimes(1)
      expect(wrapper.vm.errorModalEdificio).toBeNull()
      expect(notifyExito).toHaveBeenCalled()

      // Crear U.E.
      wrapper.vm.abrirModalNuevaUnidad()
      wrapper.vm.formUnidad.codigoSieAcademico = '80730020'
      wrapper.vm.formUnidad.nombreColegio = 'U.E. Nueva'
      wrapper.vm.formUnidad.nivelEducativo = 4
      await wrapper.vm.guardarNuevaUnidad()
      await flushPromises()

      expect(infraestructuraService.crearUnidadEducativa).toHaveBeenCalledTimes(1)
      expect(wrapper.vm.errorModalUnidad).toBeNull()
    })

    it('formatea correctamente turnos 1..4 en opcionesUnidadesResponsable y niveles 4..5 en el modal U.E.', async () => {
      authStore.usuario = { idUsuario: 1, rol: 1 }
      const wrapper = mount(InfraestructuraView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      await wrapper.vm.abrirModalDesignarResponsable(wrapper.vm.edificios[0])
      await flushPromises()

      const labels = wrapper.vm.opcionesUnidadesResponsable.map(o => o.label)
      expect(labels.some(l => l.includes('Turno: Mañana'))).toBe(true)
      expect(labels.some(l => l.includes('Turno: Noche'))).toBe(true)
      expect(labels.some(l => l.includes('Turno: Continuo'))).toBe(true)

      expect(wrapper.vm.formatearNivel(4)).toBe('Educación Especial')
      expect(wrapper.vm.formatearNivel(5)).toBe('Educación Alternativa (CEA)')

      // Verificar que designarDirectorTitular tampoco lanza ReferenceError
      infraestructuraService.designarDirectorTitular.mockResolvedValue({ idUe: 10, usuarioDirectorTitularActual: 7 })
      await wrapper.vm.abrirModalDirectorTitular(wrapper.vm.unidades[0])
      wrapper.vm.formDirectorTitular.idDirectorTitular = 7
      await wrapper.vm.guardarDirectorTitular()
      await flushPromises()

      expect(infraestructuraService.designarDirectorTitular).toHaveBeenCalledTimes(1)
      expect(wrapper.vm.errorModalDirector).toBeNull()
    })

    it('bloquea visualmente y no envía al backend si el WKT del polígono supera 255 caracteres', async () => {
      authStore.usuario = { idUsuario: 3, rol: 3 }
      const wrapper = mount(InfraestructuraView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      await wrapper.vm.abrirModalNuevoEdificio()
      wrapper.vm.formEdificio.codigoSieInfraestructura = '80739999'
      wrapper.vm.formEdificio.nombreEdificio = 'Edificio Muchos Vértices'
      wrapper.vm.formEdificio.idDistrito = 1

      // Cargar 14 vértices para exceder 255 caracteres
      wrapper.vm.puntosPoligono = Array.from({ length: 14 }, (_, i) => ({
        lat: -16.5 - i * 0.0001,
        lng: -68.13 - i * 0.0001
      }))
      wrapper.vm.sincronizarWktDesdePuntos()
      await flushPromises()

      expect(wrapper.vm.wktExcedeLimite).toBe(true)
      expect(wrapper.find('[data-testid="alerta-wkt-limite"]').exists()).toBe(true)

      await wrapper.vm.guardarNuevoEdificio()
      expect(infraestructuraService.crearEdificio).not.toHaveBeenCalled()
      expect(wrapper.vm.errorModalEdificio).toContain('255')
    })

    it('muestra la pestaña Ambientes con filtro por U.E./Compartidos, columna U.E. y totalActivos real', async () => {
      authStore.usuario = { idUsuario: 1, rol: 1 }
      const wrapper = mount(InfraestructuraView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      wrapper.vm.tabActiva = 'ambientes'
      await flushPromises()

      expect(wrapper.find('[data-testid="filtro-ue-ambiente-infra"]').exists()).toBe(true)
      expect(wrapper.text()).toContain('U.E. Copacabana Mañana')
      expect(wrapper.text()).toContain('Todo el Predio (Compartido)')
      expect(wrapper.text()).toContain('7 activos')
    })

    it('muestra el aviso normativo de relevo de 90 dias en el modal de asignacion de director titular cuando la UE ya cuenta con titular', async () => {
      authStore.usuario = { idUsuario: 1, rol: 1 }
      const wrapper = mount(InfraestructuraView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      // Abrir modal con UE que ya tiene titular asignado
      const ueConTitular = {
        idUe: 10,
        nombreColegio: 'U.E. Con Titular',
        codigoSieAcademico: '80730010',
        usuarioDirectorTitularActual: 4
      }
      await wrapper.vm.abrirModalDirectorTitular(ueConTitular)
      await flushPromises()

      expect(wrapper.vm.mostrarModalDirectorTitular).toBe(true)
      const aviso = wrapper.find('[data-testid="aviso-relevo-titular-asignado"]')
      expect(aviso.exists()).toBe(true)
      expect(aviso.text()).toContain('90 días')
      expect(aviso.text()).toContain('Relevo de Custodia')

      // Abrir modal con UE sin titular asignado
      const ueSinTitular = {
        idUe: 20,
        nombreColegio: 'U.E. Sin Titular',
        codigoSieAcademico: '80730020',
        usuarioDirectorTitularActual: null
      }
      await wrapper.vm.abrirModalDirectorTitular(ueSinTitular)
      await flushPromises()
      expect(wrapper.find('[data-testid="aviso-relevo-titular-asignado"]').exists()).toBe(false)
    })
  })

  describe('GestionAmbientesView', () => {
    it('bloquea a Secretaría (Rol 5) a su edificio fijo en el modal y muestra totalActivos real', async () => {
      authStore.usuario = {
        idUsuario: 5,
        rol: 5,
        idUe: 10,
        nombreColegio: 'U.E. Copacabana Mañana'
      }
      infraestructuraService.listarTodasUnidades.mockResolvedValue([
        { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana Mañana' }
      ])
      infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa.mockResolvedValue([
        {
          idAmbiente: 100,
          idSieInfraestructura: 1,
          idUe: 10,
          nombreUnidadEducativa: 'U.E. Copacabana Mañana',
          nombreAmbiente: 'Secretaría Principal',
          tipoUso: 1,
          categoriaEspacio: 2,
          nivelEscolar: 4,
          capacidadAlumnos: 0,
          totalActivos: 7,
          marcaBaja: false
        }
      ])

      const wrapper = mount(GestionAmbientesView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      // Columna Activos Asignados muestra el total real del backend
      expect(wrapper.text()).toContain('7 activos')

      // Advertencia previa de baja incluye los 7 activos reales
      confirmar.mockResolvedValueOnce(false)
      await wrapper.vm.confirmarBajaAmbiente(wrapper.vm.ambientesDelPredio[0])
      expect(confirmar).toHaveBeenCalledWith(expect.objectContaining({
        mensaje: expect.stringContaining('7 activo(s) asignado(s)')
      }))

      // Al abrir modal de ambiente como Secretaría (Rol 5), muestra edificio fijo y NO el selector
      wrapper.vm.abrirModalNuevoAmbiente()
      await flushPromises()

      expect(wrapper.find('[data-testid="edificio-fijo-ambiente-modal"]').exists()).toBe(true)
      expect(wrapper.find('[data-testid="select-edificio-ambiente-modal"]').exists()).toBe(false)
    })

    it('no hace fallback al Edificio #1 cuando un Director (Rol 4) no tiene idUe asignada', async () => {
      authStore.usuario = {
        idUsuario: 44,
        rol: 4,
        idUe: null,
        nombreColegio: null
      }

      const wrapper = mount(GestionAmbientesView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      expect(wrapper.find('[data-testid="aviso-director-sin-ue"]').exists()).toBe(true)
      expect(wrapper.vm.miEdificio).toBeNull()
      expect(wrapper.vm.ambientesDelPredio).toEqual([])
      expect(infraestructuraService.listarAmbientesPorEdificio).not.toHaveBeenCalled()
      expect(infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa).not.toHaveBeenCalled()
    })

    it('en uso exclusivo (tipoUso = 1) deshabilita el guardado y exige idUe si el usuario es UBM/DME', async () => {
      authStore.usuario = {
        idUsuario: 1,
        rol: 1,
        idUe: null,
        nombreColegio: null
      }
      infraestructuraService.listarEdificios.mockResolvedValue([
        { idSieInfraestructura: 1, nombreEdificio: 'Edificio Central' }
      ])
      infraestructuraService.listarUnidadesPorEdificio.mockResolvedValue([
        { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Mañana' }
      ])
      infraestructuraService.listarAmbientesPorEdificio.mockResolvedValue([])

      const wrapper = mount(GestionAmbientesView, {
        global: { plugins: [pinia, router] }
      })
      await flushPromises()

      wrapper.vm.abrirModalNuevoAmbiente()
      await flushPromises()

      wrapper.vm.formAmbiente.tipoUso = 1
      wrapper.vm.formAmbiente.idUe = null
      await flushPromises()

      const submitBtn = wrapper.find('.gp-modal-footer button[type="submit"]')
      expect(submitBtn.attributes('disabled')).toBeDefined()

      await wrapper.vm.guardarNuevoAmbiente()
      expect(wrapper.vm.errorModalAmbiente).toContain('Debe seleccionar la Unidad Educativa asignada')
      expect(infraestructuraService.crearAmbiente).not.toHaveBeenCalled()
    })
  })
})
