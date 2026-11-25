import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import {
  clasificarEscaneoAmbiente,
  formatearEstadoGps,
  puedeOperarEscaneo,
  obtenerPestanaInicialInspeccion
} from '@/utils/inspeccionPerimetral'

const mockValidarUbicacion = vi.fn()
const mockEscaneoLibre = vi.fn()
const mockObtenerPadronAmbiente = vi.fn()
const mockRegistrarInspeccionAmbiente = vi.fn()
const mockObtenerResumenUe = vi.fn()
const mockListarEdificios = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarAmbientesPorEdificio = vi.fn()
const mockListarAmbientesPorUnidad = vi.fn()
const mockToast = vi.fn()

vi.mock('@/services/inspeccionPerimetralService', () => ({
  default: {
    validarUbicacion: (...args) => mockValidarUbicacion(...args),
    escaneoLibre: (...args) => mockEscaneoLibre(...args),
    obtenerPadronAmbiente: (...args) => mockObtenerPadronAmbiente(...args),
    registrarInspeccionAmbiente: (...args) => mockRegistrarInspeccionAmbiente(...args),
    obtenerResumenUe: (...args) => mockObtenerResumenUe(...args),
    descargarConstanciaPdf: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: (...args) => mockListarEdificios(...args),
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarAmbientesPorEdificio: (...args) => mockListarAmbientesPorEdificio(...args),
    listarAmbientesPorUnidad: (...args) => mockListarAmbientesPorUnidad(...args)
  }
}))

vi.mock('@/utils/notify', () => ({
  confirmar: vi.fn().mockResolvedValue(true),
  toast: (...args) => mockToast(...args),
  notifyError: vi.fn()
}))

import InspeccionPerimetralView from '@/views/trazabilidad/InspeccionPerimetralView.vue'

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('inspeccionPerimetral.spec.js - Escaneo por Ambiente, Estado GPS y Rutas RBAC', () => {
  let authStore

  beforeEach(async () => {
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
    await router.push('/')
  })

  it('clasifica correctamente Escaneo por Ambiente (verificados, de otra aula, pendientes) y calcula porcentaje', () => {
    const padronEsperado = [
      { idActivo: 1, codigoPatrimonial: '100000000000017', nombreBien: 'Pupitre 1' },
      { idActivo: 2, codigoPatrimonial: '100000000000025', nombreBien: 'Pupitre 2' },
      { idActivo: 3, codigoPatrimonial: '100000000000033', nombreBien: 'Pizarra 1' },
      { idActivo: 4, codigoPatrimonial: '100000000000041', nombreBien: 'Escritorio 1' }
    ]

    const codigosEscaneados = ['100000000000017', '100000000000033', '100000000000099']
    const otroAmbiente = [
      { codigoPatrimonial: '100000000000099', nombreBien: 'Silla Aula 202', nombreAmbienteRegistrado: 'Aula 202' }
    ]

    const resultado = clasificarEscaneoAmbiente(padronEsperado, codigosEscaneados, otroAmbiente)

    expect(resultado.totalEsperados).toBe(4)
    expect(resultado.totalVerificados).toBe(2)
    expect(resultado.porcentaje).toBe(50)
    expect(resultado.verificadosEnAula.map((a) => a.idActivo)).toEqual([1, 3])
    expect(resultado.pendientes.map((a) => a.idActivo)).toEqual([2, 4])
    expect(resultado.deOtroAmbiente).toHaveLength(1)
    expect(resultado.deOtroAmbiente[0].nombreAmbienteRegistrado).toBe('Aula 202')
  })

  it('formatea correctamente el estado GPS (Dentro, Fuera a X m, Sin polígono, Sin señal)', () => {
    const dentro = formatearEstadoGps({ poligonoDisponible: true, dentroPerimetro: true, distanciaMetros: 8.4 })
    expect(dentro.tipo).toBe('dentro')
    expect(dentro.texto).toContain('Dentro del perímetro')
    expect(dentro.claseBadge).toContain('emerald')

    const fuera = formatearEstadoGps({ poligonoDisponible: true, dentroPerimetro: false, distanciaMetros: 142.7 })
    expect(fuera.tipo).toBe('fuera')
    expect(fuera.texto).toBe('Fuera de perímetro a 142.7 m')
    expect(fuera.claseBadge).toContain('rose')

    const sinPol = formatearEstadoGps({ poligonoDisponible: false, dentroPerimetro: false, distanciaMetros: null })
    expect(sinPol.tipo).toBe('sin_poligono')
    expect(sinPol.texto).toContain('sin polígono')

    const sinSenal = formatearEstadoGps({ latitud: null, distanciaMetros: null, poligonoDisponible: true })
    expect(sinSenal.tipo).toBe('sin_senal')
    expect(sinSenal.texto).toBe('Sin señal GPS')
  })

  it('restringe escaneo operativo a Roles 1, 2, 4, 5, 6 y deja a Rol 3 (DME) en pestaña Historial solo lectura', () => {
    for (const r of [1, 2, 4, 5, 6]) {
      expect(puedeOperarEscaneo(r)).toBe(true)
      expect(obtenerPestanaInicialInspeccion(r)).toBe('libre')
    }
    expect(puedeOperarEscaneo(3)).toBe(false)
    expect(obtenerPestanaInicialInspeccion(3)).toBe('historial')
  })

  it('permite navegar a /inspeccion-perimetral para todos los roles 1..6 y también en Modo Director Saliente', async () => {
    for (const r of [1, 2, 3, 4, 5, 6]) {
      authStore.token = null
      authStore.usuario = null
      await router.push('/login')

      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r, idUe: 1 }
      await router.push('/inspeccion-perimetral')
      expect(router.currentRoute.value.path).toBe('/inspeccion-perimetral')
    }

    // Modo Director Saliente debe tener acceso PERMITIDO a /inspeccion-perimetral
    authStore.token = null
    authStore.usuario = null
    await router.push('/login')

    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 1 }
    authStore.modoContexto = 'SALIENTE'
    authStore.ueActiva = { idUe: 1, nombreColegio: 'U.E. Copacabana' }

    await router.push('/inspeccion-perimetral')
    expect(router.currentRoute.value.path).toBe('/inspeccion-perimetral')
  })

  it('ejecuta validarUbicacion sin condición de carrera aunque inicializarContexto sea asíncrono', async () => {
    vi.clearAllMocks()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 1, rol: 1 }

    // Simular respuesta asíncrona retardada para inicializarContexto
    mockListarEdificios.mockImplementation(
      () => new Promise((resolve) => setTimeout(() => resolve([
        { idSieInfraestructura: 3, nombreEdificio: 'Edificio Prueba', codigoSieInfraestructura: '80739900' }
      ]), 20))
    )
    mockListarTodasUnidades.mockResolvedValue([{ idUe: 1, nombreColegio: 'U.E. Prueba' }])
    mockListarAmbientesPorEdificio.mockResolvedValue([
      { idAmbiente: 13, nombreAmbiente: 'Direccion Tarde', tipoUso: 1, idSieInfraestructura: 3 }
    ])
    mockValidarUbicacion.mockResolvedValue({
      idSieInfraestructura: 3,
      nombrePredio: 'Edificio Prueba',
      poligonoDisponible: true,
      dentroPerimetro: true,
      distanciaMetros: 0.0,
      mensaje: 'Dentro del perímetro escolar (distancia 0.0 m <= 25 m).'
    })

    const originalGeo = navigator.geolocation
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: {
        getCurrentPosition: vi.fn((ok) => ok({ coords: { latitude: -16.4955, longitude: -68.1190, accuracy: 8 } }))
      }
    })

    try {
      mount(InspeccionPerimetralView, {
        global: { stubs: { BarcodeCameraScannerModal: true } }
      })
      await new Promise((r) => setTimeout(r, 40))
      await flushPromises()

      expect(mockValidarUbicacion).toHaveBeenCalledTimes(1)
      expect(mockValidarUbicacion).toHaveBeenCalledWith({
        idSieInfraestructura: 3,
        latitud: -16.4955,
        longitud: -68.1190,
        precisionGpsM: 8
      })
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('en Pestaña 2 muestra el error real del servidor ante HTTP 500 y NO el falso aviso de no figura en el padrón', async () => {
    vi.clearAllMocks()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 1 }
    authStore.ueActiva = { idUe: 1, nombreColegio: 'U.E. Copacabana' }

    mockListarAmbientesPorUnidad.mockResolvedValue([
      { idAmbiente: 2, nombreAmbiente: 'Aula 101', tipoUso: 2, idSieInfraestructura: 1 }
    ])
    mockObtenerPadronAmbiente.mockResolvedValue({
      idAmbiente: 2,
      nombreAmbiente: 'Aula 101',
      idSieInfraestructura: 1,
      nombrePredio: 'Módulo Copacabana',
      activos: []
    })
    mockEscaneoLibre.mockRejectedValue({
      response: { status: 500, data: { mensaje: 'Error interno al evaluar geocerca en servidor' } }
    })

    const originalGeo = navigator.geolocation
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: { getCurrentPosition: vi.fn() }
    })

    try {
      const wrapper = mount(InspeccionPerimetralView, {
        global: { stubs: { BarcodeCameraScannerModal: true } }
      })
      await flushPromises()

      // Cambiar a Pestaña 2 (Escaneo por Ambiente) y seleccionar Aula 101
      await wrapper.get('[data-testid="tab-escaneo-ambiente"]').trigger('click')
      await flushPromises()

      const selectAmb = wrapper.findAll('select')[0]
      await selectAmb.setValue('2')
      await selectAmb.trigger('change')
      await flushPromises()

      // Escanear código no listado en el aula para disparar escaneoLibre (que responde HTTP 500)
      const inputCod = wrapper.find('input[placeholder*="Escanee código de barras"]')
      await inputCod.setValue('100000000000099')
      await wrapper.find('form').trigger('submit.prevent')
      await flushPromises()

      const errBox = wrapper.get('[data-testid="error-escaneo-ambiente"]')
      expect(errBox.text()).toContain('Error interno al evaluar geocerca en servidor')
      expect(errBox.text()).not.toContain('no figura en el padrón oficial')
      expect(mockToast).toHaveBeenCalledWith('Error interno al evaluar geocerca en servidor', 'error')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('muestra aviso confirmando alerta enviada al Director Custodio cuando el escaneo detecta bien fuera de su U.E.', async () => {
    vi.clearAllMocks()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 1, rol: 1 }

    mockListarEdificios.mockResolvedValue([
      { idSieInfraestructura: 2, nombreEdificio: 'Edificio Bolívar', codigoSieInfraestructura: '80730002' }
    ])
    mockListarTodasUnidades.mockResolvedValue([{ idUe: 1, nombreColegio: 'U.E. Copacabana' }])
    mockListarAmbientesPorEdificio.mockResolvedValue([])
    mockEscaneoLibre.mockResolvedValue({
      idActivo: 101,
      codigoPatrimonial: '100000000000017',
      nombreBien: 'Pupitre Escolar',
      categoria: 1,
      nombreCategoria: 'Mobiliario Escolar y de Oficina',
      nombreEstadoFisico: 'Bueno',
      nombreEstadoLegal: 'Vigente',
      esOperativo: true,
      marcaBaja: false,
      nombreAmbiente: 'Aula 101',
      nombrePredio: 'Módulo Copacabana',
      nombreUe: 'U.E. Copacabana',
      nombreCustodio: 'Víctor Morales',
      verificacionRegistrada: true,
      idVerificacionRegistrada: 901,
      resultadoGps: {
        poligonoDisponible: true,
        dentroPerimetro: false,
        distanciaMetros: 310.5
      },
      alertaUbicacionEnviada: true,
      destinatarioAlerta: 'Víctor Morales — U.E. Copacabana',
      lugarHallazgoResumen: 'Hallado en Edificio SIE "Edificio Bolívar"'
    })

    const originalGeo = navigator.geolocation
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: { getCurrentPosition: vi.fn() }
    })

    try {
      const wrapper = mount(InspeccionPerimetralView, {
        global: { stubs: { BarcodeCameraScannerModal: true } }
      })
      await flushPromises()

      const inputLibre = wrapper.find('input[placeholder*="Escanee o digite"]')
      await inputLibre.setValue('100000000000017')
      await wrapper.find('form').trigger('submit.prevent')
      await flushPromises()

      const alertaBox = wrapper.get('[data-testid="alerta-ubicacion-libre"]')
      expect(alertaBox.text()).toContain('Alerta enviada al Director Custodio')
      expect(alertaBox.text()).toContain('Víctor Morales — U.E. Copacabana')
      expect(alertaBox.text()).toContain('Edificio Bolívar')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })
})
