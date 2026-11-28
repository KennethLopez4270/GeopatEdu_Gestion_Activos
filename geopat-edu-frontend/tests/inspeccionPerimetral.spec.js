import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import {
  clasificarEscaneoAmbiente,
  formatearEstadoGps,
  puedeOperarEscaneo,
  obtenerPestanaInicialInspeccion,
  enmascararCodigoPatrimonial
} from '@/utils/inspeccionPerimetral'

const mockValidarUbicacion = vi.fn()
const mockEscaneoLibre = vi.fn()
const mockObtenerPadronAmbiente = vi.fn()
const mockRegistrarInspeccionAmbiente = vi.fn()
const mockObtenerResumenUe = vi.fn()
const mockListarDiscrepancias = vi.fn()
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
    listarDiscrepancias: (...args) => mockListarDiscrepancias(...args),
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

  it('restringe escaneo operativo a Roles 1, 4, 5, 6, bloquea Rol 2 legado y deja a Rol 3 (DME) en pestaña Historial solo lectura', () => {
    for (const r of [1, 4, 5, 6]) {
      expect(puedeOperarEscaneo(r)).toBe(true)
      expect(obtenerPestanaInicialInspeccion(r)).toBe('libre')
    }
    expect(puedeOperarEscaneo(2)).toBe(false)
    expect(puedeOperarEscaneo(3)).toBe(false)
    expect(obtenerPestanaInicialInspeccion(3)).toBe('historial')
  })

  it('permite navegar a /inspeccion-perimetral para roles activos (1, 3, 4, 5, 6) y también en Modo Director Saliente', async () => {
    for (const r of [1, 3, 4, 5, 6]) {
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

  it('en Pestaña 2 rechaza mediante escaneo óptico por cámara un código ajeno al aula sin agregarlo a verificados', async () => {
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

      const selectAmb = wrapper.get('[data-testid="select-ambiente-inspeccion"]')
      await selectAmb.find('.cursor-pointer').trigger('click')
      await flushPromises()
      const opcionAula = selectAmb.findAll('button').find(b => b.text().includes('Aula 101'))
      expect(opcionAula).toBeTruthy()
      await opcionAula.trigger('click')
      await flushPromises()

      // Abrir cámara y emitir escaneo de código ajeno al aula
      await wrapper.get('[data-testid="btn-escanear-camara-ambiente"]').trigger('click')
      await flushPromises()
      const modal = wrapper.findComponent({ name: 'BarcodeCameraScannerModal' })
      modal.vm.$emit('scan', '100000000000099')
      await flushPromises()

      const errBox = wrapper.get('[data-testid="error-escaneo-ambiente"]')
      expect(errBox.text()).toContain('100000000000099')
      expect(errBox.text()).toContain('no corresponde al ambiente')
      expect(mockToast).toHaveBeenCalledWith(expect.stringContaining('no corresponde al ambiente'), 'error')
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
      perteneceUe: false,
      alertaUbicacionEnviada: true,
      alertaUbmEnviada: true,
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
      expect(alertaBox.text()).toContain('Activo fuera de su U.E.')
      expect(alertaBox.text()).toContain('Alerta enviada al Director Custodio')
      expect(alertaBox.text()).toContain('control global UBM')
      expect(alertaBox.text()).toContain('Víctor Morales — U.E. Copacabana')
      expect(alertaBox.text()).toContain('Edificio Bolívar')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('para Rol 1 (UBM) muestra en Pestaña 3 el Registro Global de Activos Fuera de su U.E. con filtros y registros de múltiples colegios', async () => {
    vi.clearAllMocks()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 1, rol: 1 }

    mockListarEdificios.mockResolvedValue([
      { idSieInfraestructura: 1, nombreEdificio: 'Módulo Copacabana', codigoSieInfraestructura: '80730001' },
      { idSieInfraestructura: 2, nombreEdificio: 'Edificio Bolívar', codigoSieInfraestructura: '80730002' }
    ])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 1, nombreColegio: 'U.E. Copacabana' },
      { idUe: 2, nombreColegio: 'U.E. Bolívar Tarde' }
    ])
    mockListarAmbientesPorEdificio.mockResolvedValue([])
    mockObtenerResumenUe.mockResolvedValue({
      idUe: 1,
      nombreColegio: 'U.E. Copacabana',
      totalActivosVigentes: 10,
      totalActivosVerificados: 8,
      porcentajeCobertura: 80,
      desgloseAmbientes: [],
      historialReciente: []
    })
    mockListarDiscrepancias.mockResolvedValue({
      totalDiscrepancias: 2,
      porOtraUe: 1,
      porAmbienteAjeno: 0,
      porFueraPerimetro: 1,
      esVistaGlobal: true,
      discrepancias: [
        {
          idVerificacion: 801,
          fechaVerificacion: '2026-11-24T15:30:00',
          codigoPatrimonial: '100000000000017',
          nombreBien: 'Pupitre Escolar',
          idUePropietaria: 1,
          nombreUePropietaria: 'U.E. Copacabana',
          nombreDirectorCustodio: 'Víctor Morales',
          idEdificioHallazgo: 2,
          nombreEdificioHallazgo: 'Edificio Bolívar',
          nombreAmbienteHallazgo: 'Aula 3ro B',
          perteneceUe: false,
          tipoDiscrepancia: 'OTRA_UE_EDIFICIO',
          lugarHallazgo: 'Hallado en Edificio SIE "Edificio Bolívar", ambiente "Aula 3ro B"',
          distanciaMetros: 410.0,
          dentroPerimetro: false,
          nombreInspector: 'Admin UBM'
        },
        {
          idVerificacion: 802,
          fechaVerificacion: '2026-11-24T15:25:00',
          codigoPatrimonial: '100000000000202',
          nombreBien: 'Proyector Multimedia',
          idUePropietaria: 2,
          nombreUePropietaria: 'U.E. Bolívar Tarde',
          nombreDirectorCustodio: 'Carlos Quispe',
          idEdificioHallazgo: 3,
          nombreEdificioHallazgo: 'Edificio Ayacucho',
          nombreAmbienteHallazgo: 'Escaneo Libre',
          perteneceUe: false,
          tipoDiscrepancia: 'FUERA_PERIMETRO_GPS',
          lugarHallazgo: 'Hallado en Edificio SIE "Edificio Ayacucho" (GPS -16.512000, -68.135000)',
          distanciaMetros: 820.5,
          dentroPerimetro: false,
          nombreInspector: 'Inspector Uno'
        }
      ]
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

      // Cambiar a Pestaña 3 (Historial y Resumen)
      await wrapper.get('[data-testid="tab-historial-resumen"]').trigger('click')
      await flushPromises()

      // Cambiar a vista global de discrepancias
      await wrapper.get('[data-testid="tab-discrepancias-globales"]').trigger('click')
      await flushPromises()

      expect(mockListarDiscrepancias).toHaveBeenCalled()
      const panel = wrapper.get('[data-testid="panel-discrepancias-globales"]')
      expect(panel.exists()).toBe(true)
      expect(wrapper.find('[data-testid="filtro-ue-discrepancias"]').exists()).toBe(true)
      expect(wrapper.find('[data-testid="filtro-tipo-discrepancia"]').exists()).toBe(true)
      expect(wrapper.find('[data-testid="filtro-busqueda-discrepancias"]').exists()).toBe(true)

      const tabla = wrapper.get('[data-testid="tabla-discrepancias-globales"]')
      expect(tabla.text()).toContain('100000000000017')
      expect(tabla.text()).toContain('U.E. Copacabana')
      expect(tabla.text()).toContain('Víctor Morales')
      expect(tabla.text()).toContain('100000000000202')
      expect(tabla.text()).toContain('U.E. Bolívar Tarde')
      expect(tabla.text()).toContain('Carlos Quispe')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('blindaje anti-fraude: en Pestaña 2 NO existe input manual ni botón "+ Marcar Verificado", sí botón "Escanear con Cámara" y enmascara códigos pendientes', async () => {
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
      activos: [
        {
          idActivo: 10,
          codigoPatrimonial: '100000000000942',
          nombreBien: 'Pupitre Escolar Metálico',
          categoria: 1,
          nombreCategoria: 'Mobiliario Escolar'
        },
        {
          idActivo: 11,
          codigoPatrimonial: '100000000000815',
          nombreBien: 'Pizarra Acrílica',
          categoria: 1,
          nombreCategoria: 'Mobiliario Escolar'
        }
      ]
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

      await wrapper.get('[data-testid="tab-escaneo-ambiente"]').trigger('click')
      await flushPromises()

      const selectAmb = wrapper.get('[data-testid="select-ambiente-inspeccion"]')
      await selectAmb.find('.cursor-pointer').trigger('click')
      await flushPromises()
      await selectAmb.findAll('button').find(b => b.text().includes('Aula 101')).trigger('click')
      await flushPromises()

      // 1. No debe existir input manual de código de barras ni botón "Marcar Verificado"
      expect(wrapper.find('input[placeholder*="código de barras"]').exists()).toBe(false)
      expect(wrapper.find('input[placeholder*="15 dígitos"]').exists()).toBe(false)
      expect(wrapper.text()).not.toContain('Marcar Verificado')

      // 2. Sí existe el botón principal de Escanear con Cámara y el aviso de auditoría física
      const btnCamara = wrapper.get('[data-testid="btn-escanear-camara-ambiente"]')
      expect(btnCamara.text()).toContain('Escanear con Cámara')
      expect(wrapper.get('[data-testid="aviso-auditoria-solo-camara"]').text()).toContain('ingreso manual deshabilitado')

      // 3. En Pendientes de Escanear los códigos se muestran enmascarados (•••••••••••0942) con select-none y SIN exponer el código completo en el DOM
      expect(enmascararCodigoPatrimonial('100000000000942')).toBe('•••••••••••0942')
      const celdasPendientes = wrapper.findAll('[data-testid="codigo-pendiente-enmascarado"]')
      expect(celdasPendientes).toHaveLength(2)
      expect(celdasPendientes[0].text()).toBe('•••••••••••0942')
      expect(celdasPendientes[0].classes()).toContain('select-none')
      expect(wrapper.html()).not.toContain('100000000000942')
      expect(wrapper.html()).not.toContain('100000000000815')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('callback de cámara: código del aula mueve a Verificados con badge "Escaneo Cámara" y código ajeno rechaza manteniendo el conteo', async () => {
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
      activos: [
        {
          idActivo: 10,
          codigoPatrimonial: '100000000000942',
          nombreBien: 'Pupitre Escolar Metálico',
          categoria: 1,
          nombreCategoria: 'Mobiliario Escolar'
        },
        {
          idActivo: 11,
          codigoPatrimonial: '100000000000815',
          nombreBien: 'Pizarra Acrílica',
          categoria: 1,
          nombreCategoria: 'Mobiliario Escolar'
        }
      ]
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

      await wrapper.get('[data-testid="tab-escaneo-ambiente"]').trigger('click')
      await flushPromises()
      const selectAmb = wrapper.get('[data-testid="select-ambiente-inspeccion"]')
      await selectAmb.find('.cursor-pointer').trigger('click')
      await flushPromises()
      await selectAmb.findAll('button').find(b => b.text().includes('Aula 101')).trigger('click')
      await flushPromises()

      // 1. Escanear por cámara un código perteneciente al aula
      await wrapper.get('[data-testid="btn-escanear-camara-ambiente"]').trigger('click')
      await flushPromises()
      let modal = wrapper.findComponent({ name: 'BarcodeCameraScannerModal' })
      expect(modal.props('soloCamara')).toBe(true)
      modal.vm.$emit('scan', '100000000000942')
      await flushPromises()

      expect(wrapper.text()).toContain('Verificados: 1 / 2 (50%)')
      expect(wrapper.text()).toContain('100000000000942')
      expect(wrapper.get('[data-testid="badge-escaneo-camara"]').text()).toContain('Escaneo Cámara')
      expect(wrapper.findAll('[data-testid="codigo-pendiente-enmascarado"]')).toHaveLength(1)

      // 2. Escanear por cámara un código ajeno al aula -> rechaza y mantiene el conteo en 1 / 2
      await wrapper.get('[data-testid="btn-escanear-camara-ambiente"]').trigger('click')
      await flushPromises()
      modal = wrapper.findComponent({ name: 'BarcodeCameraScannerModal' })
      modal.vm.$emit('scan', '100000000009999')
      await flushPromises()

      expect(wrapper.text()).toContain('Verificados: 1 / 2 (50%)')
      const errBox = wrapper.get('[data-testid="error-escaneo-ambiente"]')
      expect(errBox.text()).toContain('100000000009999')
      expect(errBox.text()).toContain('no corresponde al ambiente')

      // 3. Error de permiso/cámara no disponible muestra alerta clara
      await wrapper.get('[data-testid="btn-escanear-camara-ambiente"]').trigger('click')
      await flushPromises()
      modal = wrapper.findComponent({ name: 'BarcodeCameraScannerModal' })
      modal.vm.$emit('camera-error', 'Permiso de cámara denegado. Habilite el acceso a la cámara en su navegador.')
      await flushPromises()
      expect(wrapper.get('[data-testid="error-escaneo-ambiente"]').text()).toContain('Permiso de cámara denegado')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })
})
