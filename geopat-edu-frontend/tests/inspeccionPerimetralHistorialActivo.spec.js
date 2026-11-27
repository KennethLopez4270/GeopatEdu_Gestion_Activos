import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import router from '@/router/index.js'
import api from '@/services/api'
import inspeccionPerimetralService from '@/services/inspeccionPerimetralService'
import trazabilidadService from '@/services/trazabilidadService'
import InventarioView from '@/views/inventario/InventarioView.vue'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivos: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarCatalogoActivo: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    gestionarActivoEnAula: vi.fn().mockResolvedValue({}),
    actualizarEstadoActivo: vi.fn().mockResolvedValue({})
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarUnidadesEducativas: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/parametrosService', () => ({
  default: {
    listarConceptosPorGrupo: vi.fn().mockResolvedValue([])
  }
}))

describe('Punto 14.4 — Historial de Inspección Perimetral GPS en Ficha Técnica del Activo', () => {
  let pinia

  beforeEach(() => {
    vi.restoreAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }
    trazabilidadService.listarHistorialPorActivo.mockResolvedValue([])
  })

  it('inspeccionPerimetralService.listarHistorialPorActivo invoca GET /inspeccion-perimetral/activo/:id/historial', async () => {
    const payload = [{ idVerificacion: 11, dentroPerimetro: true, nombreVerificador: 'Carlos Quispe' }]
    const spyGet = vi.spyOn(api, 'get').mockResolvedValueOnce({ data: payload })

    const res = await inspeccionPerimetralService.listarHistorialPorActivo(77)

    expect(spyGet).toHaveBeenCalledWith('/inspeccion-perimetral/activo/77/historial')
    expect(res).toEqual(payload)
  })

  it('renderiza verificaciones GPS (en perímetro, fuera de perímetro, discrepancias y verificador real) y sincroniza el resumen superior', async () => {
    const spyGps = vi.spyOn(inspeccionPerimetralService, 'listarHistorialPorActivo').mockResolvedValueOnce([
      {
        idVerificacion: 202,
        fechaVerificacion: '2026-11-27T10:15:00',
        modoEscaneo: 'LIBRE',
        idUsuarioVerificador: 4,
        nombreVerificador: 'Lic. Elena Mamani',
        dentroPerimetro: false,
        distanciaPerimetroM: 74.6,
        precisionGpsM: 8.2,
        coincideAmbiente: false,
        perteneceUe: false,
        tipoDiscrepancia: 'FUERA_PERIMETRO_GPS',
        lugarHallazgo: 'A 74.6 m fuera del polígono escolar',
        ambienteEscaneado: null,
        ambienteRegistrado: 'Laboratorio de Física',
        edificioSie: 'Módulo Escolar Copacabana',
        unidadEducativaContexto: 'U.E. Copacabana Mañana',
        observacion: 'Hallado en depósito externo'
      },
      {
        idVerificacion: 201,
        fechaVerificacion: '2026-11-20T09:00:00',
        modoEscaneo: 'AMBIENTE',
        idUsuarioVerificador: 5,
        nombreVerificador: 'Ana Flores',
        dentroPerimetro: true,
        distanciaPerimetroM: 3.2,
        precisionGpsM: 5.0,
        coincideAmbiente: true,
        perteneceUe: true,
        tipoDiscrepancia: null,
        lugarHallazgo: null,
        ambienteEscaneado: 'Laboratorio de Física',
        ambienteRegistrado: 'Laboratorio de Física',
        edificioSie: 'Módulo Escolar Copacabana',
        unidadEducativaContexto: 'U.E. Copacabana Mañana',
        observacion: 'Verificación de rutina conforme'
      }
    ])

    const wrapper = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })

    await wrapper.vm.verFichaTecnica({
      idActivo: 500,
      codigoPatrimonial: '100000000000500',
      nombreBien: 'Microscopio Óptico',
      nombreAmbiente: 'Laboratorio de Física',
      ultimaFechaVerificacion: null,
      ultimoDentroPerimetro: null
    })
    await flushPromises()

    expect(spyGps).toHaveBeenCalledWith(500)

    // Resumen superior sincronizado con la verificación más reciente y verificador real
    const resumen = wrapper.find('[data-testid="resumen-ultima-verificacion-gps"]').text()
    expect(resumen).toContain('Fuera de perímetro')
    expect(resumen).toContain('Lic. Elena Mamani')

    // Cambiar a la pestaña de Verificaciones Perimetrales GPS
    const tabGps = wrapper.find('[data-testid="tab-ficha-inspecciones-gps"]')
    expect(tabGps.text()).toContain('2')
    await tabGps.trigger('click')

    const items = wrapper.findAll('[data-testid="item-verificacion-gps"]')
    expect(items).toHaveLength(2)

    const textoGps = wrapper.find('[data-testid="panel-historial-inspecciones-gps"]').text()
    expect(textoGps).toContain('Fuera de perímetro')
    expect(textoGps).toContain('En perímetro')
    expect(textoGps).toContain('74.6 m')
    expect(textoGps).toContain('3.2 m')
    expect(textoGps).toContain('LIBRE')
    expect(textoGps).toContain('AMBIENTE')
    expect(textoGps).toContain('Lic. Elena Mamani')
    expect(textoGps).toContain('Ana Flores')
    expect(textoGps).toContain('FUERA_PERIMETRO_GPS')
    expect(textoGps).toContain('A 74.6 m fuera del polígono escolar')
    expect(textoGps).toContain('Hallado en depósito externo')
    expect(textoGps).toContain('Laboratorio de Física')
  })

  it('muestra estado vacío claro cuando el activo no registra verificaciones perimetrales GPS', async () => {
    vi.spyOn(inspeccionPerimetralService, 'listarHistorialPorActivo').mockResolvedValueOnce([])

    const wrapper = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })

    await wrapper.vm.verFichaTecnica({
      idActivo: 501,
      codigoPatrimonial: '100000000000501',
      nombreBien: 'Pupitre Escolar'
    })
    await flushPromises()

    await wrapper.find('[data-testid="tab-ficha-inspecciones-gps"]').trigger('click')
    const emptyState = wrapper.find('[data-testid="empty-historial-gps"]')
    expect(emptyState.exists()).toBe(true)
    expect(emptyState.text()).toContain('Sin verificaciones perimetrales GPS registradas')
  })

  it('tolera fallo parcial con Promise.allSettled sin bloquear movimientos cuando falla GPS y viceversa', async () => {
    // Caso A: Falla GPS, Movimientos responde OK
    trazabilidadService.listarHistorialPorActivo.mockResolvedValueOnce([
      {
        idMovimiento: 10,
        tipoMovimiento: 1,
        nombreTipoMovimiento: 'Asignación Inicial',
        fechaHoraMovimiento: '2026-11-20T08:00:00',
        nombreUsuarioAutorizador: 'Admin UBM'
      }
    ])
    vi.spyOn(inspeccionPerimetralService, 'listarHistorialPorActivo').mockRejectedValueOnce({
      response: { data: { mensaje: 'Sin permiso territorial para historial GPS' } }
    })

    const wrapper = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })

    await wrapper.vm.verFichaTecnica({
      idActivo: 502,
      codigoPatrimonial: '100000000000502',
      nombreBien: 'Silla Escolar'
    })
    await flushPromises()

    // Movimientos sigue visible sin error
    expect(wrapper.text()).toContain('Asignación Inicial')
    expect(wrapper.find('[data-testid="error-historial-movimientos"]').exists()).toBe(false)

    // Pestaña GPS muestra su error independiente
    await wrapper.find('[data-testid="tab-ficha-inspecciones-gps"]').trigger('click')
    const errGps = wrapper.find('[data-testid="error-historial-gps"]')
    expect(errGps.exists()).toBe(true)
    expect(errGps.text()).toContain('Sin permiso territorial para historial GPS')

    // Caso B: Falla Movimientos, GPS responde OK
    trazabilidadService.listarHistorialPorActivo.mockRejectedValueOnce(new Error('Timeout trazabilidad'))
    vi.spyOn(inspeccionPerimetralService, 'listarHistorialPorActivo').mockResolvedValueOnce([
      {
        idVerificacion: 301,
        fechaVerificacion: '2026-11-27T11:00:00',
        modoEscaneo: 'AMBIENTE',
        nombreVerificador: 'Juan Pérez',
        dentroPerimetro: true,
        distanciaPerimetroM: 2.1,
        tipoDiscrepancia: 'OTRA_UE_EDIFICIO',
        ambienteEscaneado: 'Aula 105',
        ambienteRegistrado: 'Aula 101'
      }
    ])

    await wrapper.vm.verFichaTecnica({
      idActivo: 503,
      codigoPatrimonial: '100000000000503',
      nombreBien: 'Proyector Multimedia'
    })
    await flushPromises()

    // Pestaña Movimientos muestra su error
    const errMov = wrapper.find('[data-testid="error-historial-movimientos"]')
    expect(errMov.exists()).toBe(true)
    expect(errMov.text()).toContain('Timeout trazabilidad')

    // Pestaña GPS funciona normalmente
    await wrapper.find('[data-testid="tab-ficha-inspecciones-gps"]').trigger('click')
    expect(wrapper.find('[data-testid="error-historial-gps"]').exists()).toBe(false)
    const panelGps = wrapper.find('[data-testid="panel-historial-inspecciones-gps"]').text()
    expect(panelGps).toContain('Juan Pérez')
    expect(panelGps).toContain('OTRA_UE_EDIFICIO')
  })
})
