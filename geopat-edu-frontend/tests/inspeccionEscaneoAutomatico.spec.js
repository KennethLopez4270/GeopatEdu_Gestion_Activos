import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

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

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiI0MCIsImV4cCI6MjAwMDAwMDAwMH0.mockSignature'

describe('inspeccionEscaneoAutomatico.spec.js - Registro Automático Inmediato y Hallazgos de Otra U.E.', () => {
  let authStore
  let originalGeo

  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 40, rol: 4, idUe: 1, nombreCompleto: 'Director Copacabana' }
    authStore.ueActiva = { idUe: 1, nombreColegio: 'U.E. Copacabana' }

    mockListarAmbientesPorUnidad.mockResolvedValue([
      { idAmbiente: 10, nombreAmbiente: 'Aula 101', tipoUso: 1, idSieInfraestructura: 1 }
    ])
    mockValidarUbicacion.mockResolvedValue({
      idSieInfraestructura: 1,
      poligonoDisponible: true,
      dentroPerimetro: true,
      distanciaMetros: 4.2
    })

    originalGeo = navigator.geolocation
    Object.defineProperty(navigator, 'geolocation', {
      configurable: true,
      value: { getCurrentPosition: vi.fn() }
    })
  })

  it('al escanear un activo conforme registra automáticamente (registrarVerificacion: true), sin checkbox ni botón de guardado manual, y lo agrega al historial inmediato sin opción de borrar', async () => {
    mockEscaneoLibre.mockResolvedValue({
      idActivo: 101,
      codigoPatrimonial: '100000000000017',
      nombreBien: 'Pupitre Escolar',
      categoria: 1,
      nombreCategoria: 'Mobiliario Escolar',
      nombreEstadoFisico: 'Bueno',
      nombreEstadoLegal: 'Vigente',
      esOperativo: true,
      marcaBaja: false,
      nombreAmbiente: 'Aula 101',
      nombrePredio: 'Módulo Copacabana',
      nombreUe: 'U.E. Copacabana',
      verificacionRegistrada: true,
      idVerificacionRegistrada: 501,
      tipoHallazgo: 'CONFORME',
      esActivoOtraUe: false,
      duplicadoReciente: false,
      resultadoGps: { poligonoDisponible: true, dentroPerimetro: true, distanciaMetros: 3.1 }
    })

    try {
      const wrapper = mount(InspeccionPerimetralView, {
        global: { stubs: { BarcodeCameraScannerModal: true } }
      })
      await flushPromises()

      // No existe checkbox opcional ni botón manual de guardar
      expect(wrapper.find('input[type="checkbox"]').exists()).toBe(false)
      expect(wrapper.get('[data-testid="badge-registro-automatico"]').text()).toContain('Registro automático inmediato')

      const inputLibre = wrapper.find('input[placeholder*="Escanee o digite"]')
      await inputLibre.setValue('100000000000017')
      await wrapper.find('form').trigger('submit.prevent')
      await flushPromises()

      expect(mockEscaneoLibre).toHaveBeenCalledTimes(1)
      expect(mockEscaneoLibre).toHaveBeenCalledWith(expect.objectContaining({
        codigoPatrimonial: '100000000000017',
        registrarVerificacion: true,
        idUeInspeccion: 1
      }))

      expect(wrapper.get('[data-testid="banner-escaneo-conforme"]').text()).toContain('registrado automáticamente en el historial')
      expect(wrapper.text()).not.toContain('Registrar verificación GPS de este bien')

      const tablaSesion = wrapper.get('[data-testid="historial-sesion-libre"]')
      expect(tablaSesion.text()).toContain('100000000000017')
      expect(tablaSesion.text()).toContain('Conforme')
      expect(tablaSesion.findAll('button')).toHaveLength(0)
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('muestra alerta prominente de activo perteneciente a otra U.E. aclarando registro automático y notificación UBM, y aviso en doble lectura reciente', async () => {
    mockEscaneoLibre
      .mockResolvedValueOnce({
        idActivo: 202,
        codigoPatrimonial: '100000000000202',
        nombreBien: 'Proyector Multimedia',
        categoria: 2,
        nombreCategoria: 'Equipos de Computación',
        nombreEstadoFisico: 'Bueno',
        nombreEstadoLegal: 'Vigente',
        esOperativo: true,
        marcaBaja: false,
        nombreAmbiente: 'Aula 205',
        nombrePredio: 'Edificio Bolívar',
        nombreUe: 'U.E. Bolívar',
        verificacionRegistrada: true,
        idVerificacionRegistrada: 601,
        perteneceUe: false,
        tipoHallazgo: 'ACTIVO_OTRA_UE',
        esActivoOtraUe: true,
        nombreUePropietaria: 'U.E. Bolívar',
        alertaMensaje: 'Este hallazgo ya fue registrado automáticamente en el historial y notificado a la UBM.',
        alertaUbicacionEnviada: true,
        alertaUbmEnviada: true,
        destinatarioAlerta: 'Director Bolívar',
        lugarHallazgoResumen: 'Hallado en Módulo Copacabana',
        duplicadoReciente: false,
        resultadoGps: { poligonoDisponible: true, dentroPerimetro: false, distanciaMetros: 250.0 }
      })
      .mockResolvedValueOnce({
        idActivo: 202,
        codigoPatrimonial: '100000000000202',
        nombreBien: 'Proyector Multimedia',
        categoria: 2,
        nombreCategoria: 'Equipos de Computación',
        nombreEstadoFisico: 'Bueno',
        nombreEstadoLegal: 'Vigente',
        esOperativo: true,
        marcaBaja: false,
        verificacionRegistrada: true,
        idVerificacionRegistrada: 601,
        perteneceUe: false,
        tipoHallazgo: 'ACTIVO_OTRA_UE',
        esActivoOtraUe: true,
        nombreUePropietaria: 'U.E. Bolívar',
        duplicadoReciente: true,
        resultadoGps: { poligonoDisponible: true, dentroPerimetro: false, distanciaMetros: 250.0 }
      })

    try {
      const wrapper = mount(InspeccionPerimetralView, {
        global: { stubs: { BarcodeCameraScannerModal: true } }
      })
      await flushPromises()

      const inputLibre = wrapper.find('input[placeholder*="Escanee o digite"]')
      await inputLibre.setValue('100000000000202')
      await wrapper.find('form').trigger('submit.prevent')
      await flushPromises()

      const alerta = wrapper.get('[data-testid="alerta-activo-otra-ue"]')
      expect(alerta.text()).toContain('U.E. Bolívar')
      expect(alerta.text()).toContain('registrado automáticamente en el historial y notificado a la UBM')

      const tablaSesion = wrapper.get('[data-testid="historial-sesion-libre"]')
      expect(tablaSesion.text()).toContain('Activo de otra U.E.')
      expect(tablaSesion.text()).toContain('Propietario: U.E. Bolívar')
      expect(tablaSesion.findAll('tbody tr')).toHaveLength(1)

      // Segunda lectura en menos de 30s -> aviso de duplicado reciente y sin duplicar fila
      await inputLibre.setValue('100000000000202')
      await wrapper.find('form').trigger('submit.prevent')
      await flushPromises()

      expect(wrapper.get('[data-testid="aviso-duplicado-reciente"]').text()).toContain('ya fue registrado hace unos segundos')
      expect(wrapper.get('[data-testid="historial-sesion-libre"]').findAll('tbody tr')).toHaveLength(1)
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })

  it('en Pestaña 3 muestra badge "Activo de otra U.E.", filtra por "Solo hallazgos y alertas" y no ofrece botón eliminar', async () => {
    mockObtenerResumenUe.mockResolvedValue({
      idUe: 1,
      nombreColegio: 'U.E. Copacabana',
      totalActivosVigentes: 10,
      totalActivosVerificados: 2,
      porcentajeCobertura: 20,
      desgloseAmbientes: [],
      historialReciente: [
        {
          idVerificacion: 901,
          codigoPatrimonial: '100000000000202',
          nombreBien: 'Proyector Multimedia',
          modoEscaneo: 'LIBRE',
          nombreAmbienteEscaneado: 'Escaneo Libre',
          nombreAmbienteRegistrado: 'Aula 205',
          coincideAmbiente: true,
          dentroPerimetro: false,
          distanciaPerimetroM: 310,
          nombreVerificador: 'Director Copacabana',
          fechaVerificacion: '2026-11-29T10:00:00',
          perteneceUe: false,
          tipoHallazgo: 'ACTIVO_OTRA_UE',
          esActivoOtraUe: true,
          nombreUePropietaria: 'U.E. Bolívar'
        },
        {
          idVerificacion: 902,
          codigoPatrimonial: '100000000000017',
          nombreBien: 'Pupitre Escolar',
          modoEscaneo: 'LIBRE',
          nombreAmbienteEscaneado: 'Aula 101',
          nombreAmbienteRegistrado: 'Aula 101',
          coincideAmbiente: true,
          dentroPerimetro: true,
          distanciaPerimetroM: 5,
          nombreVerificador: 'Director Copacabana',
          fechaVerificacion: '2026-11-29T09:55:00',
          perteneceUe: true,
          tipoHallazgo: 'CONFORME',
          esActivoOtraUe: false,
          nombreUePropietaria: 'U.E. Copacabana'
        }
      ]
    })

    try {
      const wrapper = mount(InspeccionPerimetralView, {
        global: { stubs: { BarcodeCameraScannerModal: true } }
      })
      await flushPromises()

      await wrapper.get('[data-testid="tab-historial-resumen"]').trigger('click')
      await flushPromises()

      const tabla = wrapper.get('[data-testid="tabla-historial-verificaciones"]')
      expect(tabla.findAll('tbody tr')).toHaveLength(2)
      expect(tabla.get('[data-testid="badge-otra-ue"]').text()).toBe('Activo de otra U.E.')
      expect(tabla.text()).toContain('U.E. Propietaria: U.E. Bolívar')
      // Cero botones de eliminar en filas del historial
      expect(tabla.findAll('tbody button')).toHaveLength(0)

      // Filtrar solo hallazgos y alertas
      const filtro = wrapper.get('[data-testid="filtro-historial-hallazgos"]')
      const btnHallazgos = filtro.findAll('button').find((b) => b.text().includes('Solo hallazgos'))
      await btnHallazgos.trigger('click')
      await flushPromises()

      expect(tabla.findAll('tbody tr')).toHaveLength(1)
      expect(tabla.text()).toContain('100000000000202')
      expect(tabla.text()).not.toContain('100000000000017')
    } finally {
      Object.defineProperty(navigator, 'geolocation', { configurable: true, value: originalGeo })
    }
  })
})
