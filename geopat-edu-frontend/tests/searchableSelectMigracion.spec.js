import { describe, it, expect, beforeEach, vi } from 'vitest'
import { defineComponent, ref } from 'vue'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import SearchableSelect from '@/components/common/SearchableSelect.vue'

const mocksReasignacion = vi.hoisted(() => ({
  obtenerUnidades: vi.fn(),
  obtenerDirectoresDisponibles: vi.fn(),
  obtenerHistorial: vi.fn(),
  validarArchivo: vi.fn(),
  validarLote: vi.fn(),
  ejecutarReasignacion: vi.fn(),
  descargarPlantillaCsv: vi.fn(),
  descargarPlantillaXlsx: vi.fn()
}))

const mocksInfra = vi.hoisted(() => ({
  listarEdificios: vi.fn(),
  listarTodasUnidades: vi.fn(),
  listarAmbientesPorEdificio: vi.fn(),
  listarAmbientesPorUnidad: vi.fn()
}))

const mocksInspeccion = vi.hoisted(() => ({
  validarUbicacion: vi.fn(),
  escaneoLibre: vi.fn(),
  obtenerPadronAmbiente: vi.fn(),
  registrarInspeccionAmbiente: vi.fn(),
  obtenerResumenUe: vi.fn(),
  listarDiscrepancias: vi.fn(),
  descargarConstanciaPdf: vi.fn()
}))

const mocksTransferencia = vi.hoisted(() => ({
  listarTransferencias: vi.fn(),
  crearTransferencia: vi.fn(),
  descargarActaPdf: vi.fn(),
  subirActaFirmada: vi.fn(),
  descargarActaFirmada: vi.fn(),
  obtenerDetalle: vi.fn()
}))

const mocksInventario = vi.hoisted(() => ({
  listarActivosPorUnidadEducativa: vi.fn(),
  listarActivosParaDirector: vi.fn()
}))

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn() })
}))

vi.mock('@/services/reasignacionService', () => ({
  default: mocksReasignacion,
  reasignacionService: mocksReasignacion
}))

vi.mock('@/services/seguridadService', () => ({
  default: { registrarUsuario: vi.fn(), listarUsuarios: vi.fn().mockResolvedValue([]) },
  seguridadService: { registrarUsuario: vi.fn(), listarUsuarios: vi.fn().mockResolvedValue([]) }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: mocksInfra,
  infraestructuraService: mocksInfra
}))

vi.mock('@/services/inspeccionPerimetralService', () => ({
  default: mocksInspeccion
}))

vi.mock('@/services/transferenciaCustodiaService', () => ({
  default: mocksTransferencia
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: mocksInventario
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn(),
  toast: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true)
}))

import ReasignacionDirectoresView from '@/views/ubm/ReasignacionDirectoresView.vue'
import InspeccionPerimetralView from '@/views/trazabilidad/InspeccionPerimetralView.vue'
import TransferenciasEntreUeTab from '@/components/trazabilidad/TransferenciasEntreUeTab.vue'

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('searchableSelectMigracion.spec.js - SearchableSelect y vistas migradas', () => {
  let authStore

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
  })

  describe('SearchableSelect.vue - filtrado, clearValue, orden de eventos y teleport', () => {
    const opcionesPrueba = [
      { value: 0, label: 'Todas las Subalcaldías (La Paz)' },
      { value: 10, label: 'U.E. Copacabana "C"', sublabel: 'Turno Mañana • Distrito 14', badge: 'SIE 80730091' },
      { value: 20, label: 'U.E. Simón Bolívar', sublabel: 'Turno Tarde • Distrito 1', badge: 'SIE 80730055' },
      { value: 30, label: 'U.E. Bloqueada', sublabel: 'No elegible', badge: 'SIE 80730099', disabled: true }
    ]

    it('filtra opciones por nombre (label) y por código SIE (badge/sublabel)', async () => {
      const wrapper = mount(SearchableSelect, {
        props: { modelValue: null, options: opcionesPrueba }
      })

      await wrapper.find('.cursor-pointer').trigger('click')
      const input = wrapper.find('input[type="text"]')

      await input.setValue('80730055')
      let botones = wrapper.findAll('button[type="button"]')
      expect(botones).toHaveLength(1)
      expect(botones[0].text()).toContain('Simón Bolívar')

      await input.setValue('Copacabana')
      botones = wrapper.findAll('button[type="button"]')
      expect(botones).toHaveLength(1)
      expect(botones[0].text()).toContain('80730091')
    })

    it('emite clearValue configurado (0 y "") al limpiar y oculta el botón X cuando ya está en clearValue', async () => {
      const wrapperCero = mount(SearchableSelect, {
        props: { modelValue: 0, options: opcionesPrueba, clearValue: 0 }
      })
      expect(wrapperCero.find('button[title="Limpiar selección"]').exists()).toBe(false)

      await wrapperCero.setProps({ modelValue: 10 })
      const btnLimpiarCero = wrapperCero.find('button[title="Limpiar selección"]')
      expect(btnLimpiarCero.exists()).toBe(true)
      await btnLimpiarCero.trigger('click')
      expect(wrapperCero.emitted('update:modelValue')[0]).toEqual([0])
      expect(wrapperCero.emitted('change')[0]).toEqual([null])

      const wrapperVacio = mount(SearchableSelect, {
        props: {
          modelValue: 'Edificio Norte',
          options: [
            { value: '', label: 'Todos los Edificios' },
            { value: 'Edificio Norte', label: 'Edificio Norte' }
          ],
          clearValue: ''
        }
      })
      const btnLimpiarVacio = wrapperVacio.find('button[title="Limpiar selección"]')
      expect(btnLimpiarVacio.exists()).toBe(true)
      await btnLimpiarVacio.trigger('click')
      expect(wrapperVacio.emitted('update:modelValue')[0]).toEqual([''])
      expect(wrapperVacio.emitted('change')[0]).toEqual([null])
    })

    it('emite update:modelValue ANTES de change al seleccionar y al limpiar para que el handler lea el v-model actualizado', async () => {
      const valoresLeidosEnChange = []
      const Padre = defineComponent({
        components: { SearchableSelect },
        setup() {
          const valor = ref(0)
          const opciones = opcionesPrueba
          const onCambio = () => {
            valoresLeidosEnChange.push(valor.value)
          }
          return { valor, opciones, onCambio }
        },
        template: `
          <SearchableSelect
            v-model="valor"
            :options="opciones"
            :clear-value="0"
            @change="onCambio"
          />
        `
      })

      const wrapper = mount(Padre)
      await wrapper.find('.cursor-pointer').trigger('click')
      const btnBolivar = wrapper.findAll('button[type="button"]').find(b => b.text().includes('Simón Bolívar'))
      await btnBolivar.trigger('click')

      expect(valoresLeidosEnChange).toEqual([20])

      await wrapper.find('button[title="Limpiar selección"]').trigger('click')
      expect(valoresLeidosEnChange).toEqual([20, 0])
    })

    it('bloquea la selección de opciones con disabled=true y oculta X cuando allowClear=false', async () => {
      const wrapper = mount(SearchableSelect, {
        props: { modelValue: 10, options: opcionesPrueba, allowClear: false }
      })

      expect(wrapper.find('button[title="Limpiar selección"]').exists()).toBe(false)

      await wrapper.find('.cursor-pointer').trigger('click')
      const btnDeshabilitado = wrapper.findAll('button[type="button"]').find(b => b.text().includes('Bloqueada'))
      expect(btnDeshabilitado.attributes('disabled')).toBeDefined()
      await btnDeshabilitado.trigger('click')
      expect(wrapper.emitted('update:modelValue')).toBeUndefined()
    })

    it('soporta teleportToBody=true montando el desplegable en document.body sin recorte', async () => {
      const wrapper = mount(SearchableSelect, {
        props: { modelValue: null, options: opcionesPrueba, teleportToBody: true },
        attachTo: document.body
      })

      await wrapper.find('.cursor-pointer').trigger('click')
      await flushPromises()

      const inputEnBody = document.body.querySelector('input[type="text"]')
      expect(inputEnBody).not.toBeNull()

      const botonesBody = Array.from(document.body.querySelectorAll('button[type="button"]'))
      const btnCopacabana = botonesBody.find(b => b.textContent.includes('Copacabana'))
      expect(btnCopacabana).toBeDefined()
      btnCopacabana.click()
      await flushPromises()

      expect(wrapper.emitted('update:modelValue')[0]).toEqual([10])
      wrapper.unmount()
    })
  })

  describe('Integración en vistas migradas', () => {
    it('ReasignacionDirectoresView: filtra por edificio y al limpiar restablece clearValue="" mostrando todas las U.E.', async () => {
      mocksReasignacion.obtenerUnidades.mockResolvedValue([
        {
          idUe: 1,
          codigoSie: '80730001',
          nombreColegio: 'U.E. Copacabana',
          nombreEdificio: 'Edificio Copacabana',
          turno: 'MAÑANA',
          ciDirectorActual: '111',
          nombreDirectorActual: 'Dir Uno'
        },
        {
          idUe: 2,
          codigoSie: '80730002',
          nombreColegio: 'U.E. Simón Bolívar',
          nombreEdificio: 'Edificio Centro',
          turno: 'TARDE',
          ciDirectorActual: '222',
          nombreDirectorActual: 'Dir Dos'
        }
      ])
      mocksReasignacion.obtenerDirectoresDisponibles.mockResolvedValue([])
      mocksReasignacion.obtenerHistorial.mockResolvedValue([])

      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      expect(wrapper.text()).toContain('U.E. Copacabana')
      expect(wrapper.text()).toContain('U.E. Simón Bolívar')

      const filtroEdificio = wrapper.get('[data-testid="filtro-edificio-reasignacion"]')
      await filtroEdificio.find('.cursor-pointer').trigger('click')
      await filtroEdificio.find('input[type="text"]').setValue('Centro')

      const opciones = filtroEdificio.findAll('button[type="button"]').filter(b => b.text().includes('Edificio Centro'))
      expect(opciones).toHaveLength(1)
      await opciones[0].trigger('click')
      await flushPromises()

      expect(wrapper.text()).toContain('U.E. Simón Bolívar')
      expect(wrapper.text()).not.toContain('U.E. Copacabana')

      await filtroEdificio.find('button[title="Limpiar selección"]').trigger('click')
      await flushPromises()

      expect(wrapper.text()).toContain('U.E. Copacabana')
      expect(wrapper.text()).toContain('U.E. Simón Bolívar')
    })

    it('InspeccionPerimetralView: busca edificio por código SIE y dispara onCambioEdificio con el nuevo idEdificioSeleccionado', async () => {
      mocksInfra.listarEdificios.mockResolvedValue([
        { idSieInfraestructura: 11, nombreEdificio: 'Edificio Norte', codigoSieInfraestructura: '80730011' },
        { idSieInfraestructura: 22, nombreEdificio: 'Edificio Sur', codigoSieInfraestructura: '80730055' }
      ])
      mocksInfra.listarTodasUnidades.mockResolvedValue([
        { idUe: 1, nombreColegio: 'U.E. Norte', codigoSie: '80730011' },
        { idUe: 2, nombreColegio: 'U.E. Sur', codigoSie: '80730055' }
      ])
      mocksInfra.listarAmbientesPorEdificio.mockResolvedValue([
        { idAmbiente: 101, nombreAmbiente: 'Aula 101', tipoUso: 1, idSieInfraestructura: 22 }
      ])
      mocksInspeccion.listarDiscrepancias.mockResolvedValue({
        totalDiscrepancias: 0,
        porOtraUe: 0,
        porAmbienteAjeno: 0,
        porFueraPerimetro: 0,
        hallazgos: []
      })

      const wrapper = mount(InspeccionPerimetralView)
      await flushPromises()

      mocksInfra.listarAmbientesPorEdificio.mockClear()

      const selectEdificio = wrapper.get('[data-testid="select-edificio-inspeccion-header"]')
      expect(selectEdificio.find('button[title="Limpiar selección"]').exists()).toBe(false)

      await selectEdificio.find('.cursor-pointer').trigger('click')
      await selectEdificio.find('input[type="text"]').setValue('80730055')

      const btnSur = selectEdificio.findAll('button[type="button"]').find(b => b.text().includes('Edificio Sur'))
      expect(btnSur).toBeDefined()
      await btnSur.trigger('click')
      await flushPromises()

      expect(mocksInfra.listarAmbientesPorEdificio).toHaveBeenCalledWith(22)
    })

    it('TransferenciasEntreUeTab: filtra U.E. origen por SIE, actualiza v-model antes de onCambioUeOrigen y deshabilita esa U.E. en destino', async () => {
      mocksTransferencia.listarTransferencias.mockResolvedValue([])
      mocksInfra.listarTodasUnidades.mockResolvedValue([
        { idUe: 1, nombreColegio: 'U.E. Copacabana', codigoSieAcademico: '80730001' },
        { idUe: 2, nombreColegio: 'U.E. Simón Bolívar', codigoSieAcademico: '80730002' }
      ])
      mocksInfra.listarAmbientesPorUnidad.mockResolvedValue([])
      mocksInventario.listarActivosPorUnidadEducativa.mockResolvedValue([])

      const wrapper = mount(TransferenciasEntreUeTab)
      await flushPromises()

      await wrapper.get('[data-testid="btn-nueva-transferencia"]').trigger('click')
      await flushPromises()

      const selectOrigen = wrapper.get('[data-testid="select-ue-origen"]')
      await selectOrigen.find('.cursor-pointer').trigger('click')
      await selectOrigen.find('input[type="text"]').setValue('80730002')

      const btnBolivar = selectOrigen.findAll('button[type="button"]').find(b => b.text().includes('Simón Bolívar'))
      expect(btnBolivar).toBeDefined()
      await btnBolivar.trigger('click')
      await flushPromises()

      expect(mocksInventario.listarActivosPorUnidadEducativa).toHaveBeenCalledWith(2)

      const selectDestino = wrapper.get('[data-testid="select-ue-destino"]')
      await selectDestino.find('.cursor-pointer').trigger('click')
      const btnBolivarDestino = selectDestino.findAll('button[type="button"]').find(b => b.text().includes('Simón Bolívar'))
      expect(btnBolivarDestino.attributes('disabled')).toBeDefined()
    })
  })
})
