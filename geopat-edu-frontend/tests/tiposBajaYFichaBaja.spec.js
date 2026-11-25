import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'

vi.mock('@/services/parametrosService', () => ({
  default: {
    listarTiposBaja: vi.fn(),
    crearTipoBaja: vi.fn(),
    actualizarTipoBaja: vi.fn(),
    listarCategoriasBienes: vi.fn()
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: vi.fn().mockResolvedValue([])
  },
  trazabilidadService: {
    listarBajas: vi.fn(),
    resolverBajaUbm: vi.fn(),
    reportarDano: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarUnidadesEducativas: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([])
  },
  infraestructuraService: {
    listarTodasUnidades: vi.fn(),
    listarAmbientesVisiblesPorUnidadEducativa: vi.fn(),
    listarAmbientesPorEdificio: vi.fn()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivos: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarCatalogoActivo: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    gestionarActivoEnAula: vi.fn().mockResolvedValue({}),
    actualizarEstadoActivo: vi.fn().mockResolvedValue({})
  },
  inventarioService: {
    listarActivosPorUnidadEducativa: vi.fn(),
    listarTodosActivos: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyAdvertencia: vi.fn(),
  notifyError: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true),
  toast: vi.fn()
}))

import parametrosService from '@/services/parametrosService'
import { trazabilidadService } from '@/services/trazabilidadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import { inventarioService } from '@/services/inventarioService'
import { useAuthStore } from '@/store/authStore'
import {
  cargarTiposBaja,
  invalidarCacheTiposBaja,
  obtenerNombreTipoBaja,
  obtenerOpcionesTiposBaja
} from '@/utils/tiposBaja'
import BandejaBajasView from '@/views/trazabilidad/BandejaBajasView.vue'
import InventarioView from '@/views/inventario/InventarioView.vue'
import ReporteDanosView from '@/views/trazabilidad/ReporteDanosView.vue'

describe('tiposBaja.js - Helper reactivo de Tipos de Baja Patrimonial (Grupo 17)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    invalidarCacheTiposBaja()
  })

  it('carga tipos de baja dinámicamente desde backend, invalida caché y resuelve nombres', async () => {
    parametrosService.listarTiposBaja.mockResolvedValueOnce([
      { conceptoId: 84, codigo: 1, descripcion: 'Deterioro o Desgaste Irreparable', totalActivosConTipoBaja: 2 },
      { conceptoId: 90, codigo: 7, descripcion: 'Transferencia Definitiva Externa', totalActivosConTipoBaja: 0 }
    ])

    const lista1 = await cargarTiposBaja()
    expect(lista1).toHaveLength(2)
    expect(obtenerNombreTipoBaja(1)).toBe('Deterioro o Desgaste Irreparable')
    expect(obtenerNombreTipoBaja(7)).toBe('Transferencia Definitiva Externa')
    expect(obtenerOpcionesTiposBaja()).toEqual([
      { value: 1, label: '1 - Deterioro o Desgaste Irreparable' },
      { value: 7, label: '7 - Transferencia Definitiva Externa' }
    ])

    // Segunda llamada sin forzar usa caché
    await cargarTiposBaja()
    expect(parametrosService.listarTiposBaja).toHaveBeenCalledTimes(1)

    // Invalidar y recargar trae nueva versión
    invalidarCacheTiposBaja()
    parametrosService.listarTiposBaja.mockResolvedValueOnce([
      { conceptoId: 90, codigo: 7, descripcion: 'Transferencia Actualizada', totalActivosConTipoBaja: 1 }
    ])
    await cargarTiposBaja({ forzar: true })
    expect(parametrosService.listarTiposBaja).toHaveBeenCalledTimes(2)
    expect(obtenerNombreTipoBaja(7)).toBe('Transferencia Actualizada')
  })
})

describe('BandejaBajasView.vue - Ficha de Confirmación del Activo y Selector de Tipo de Baja', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
    invalidarCacheTiposBaja()

    parametrosService.listarTiposBaja.mockResolvedValue([
      { conceptoId: 84, codigo: 1, descripcion: 'Deterioro o Desgaste Irreparable', totalActivosConTipoBaja: 1 },
      { conceptoId: 88, codigo: 5, descripcion: 'Siniestro o Caso Fortuito', totalActivosConTipoBaja: 0 }
    ])
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana' }
    ])
    trazabilidadService.listarBajas.mockResolvedValue([
      {
        idMovimiento: 301,
        idActivo: 60,
        codigoPatrimonial: '100000000000060',
        nombreBien: 'Pizarra Acrílica Mural',
        descripcionActivo: 'Pizarra acrílica 2.40m x 1.20m con marco de aluminio',
        nombreCategoria: 'Mobiliario Escolar y de Oficina',
        nombreColegio: 'U.E. Copacabana',
        nombreAmbienteOrigen: 'Aula 101',
        nombreUsuarioCustodio: 'Víctor Morales',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 3,
        estadoTramite: 3,
        tipoBaja: 5,
        nombreTipoBaja: 'Siniestro o Caso Fortuito',
        observaciones: 'Daño por cortocircuito en aula'
      }
    ])
    trazabilidadService.resolverBajaUbm.mockResolvedValue({ idMovimiento: 301, estadoMovimiento: 4 })
  })

  it('muestra la Ficha de Confirmación con descripción del activo y selector de Tipo de Baja, enviando tipoBaja al dictaminar', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-ubm'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const wrapper = mount(BandejaBajasView, {
      global: {
        stubs: { SearchableSelect: true }
      }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('Siniestro o Caso Fortuito')

    // Abrir modal de dictamen UBM
    const btnDictamen = wrapper.findAll('button').find((b) => b.text().includes('Emitir Dictamen UBM'))
    expect(btnDictamen).toBeDefined()
    await btnDictamen.trigger('click')
    await flushPromises()

    const ficha = wrapper.find('[data-testid="ficha-confirmacion-activo-baja"]')
    expect(ficha.exists()).toBe(true)
    expect(ficha.text()).toContain('100000000000060')
    expect(ficha.text()).toContain('Pizarra acrílica 2.40m x 1.20m con marco de aluminio')
    expect(ficha.text()).toContain('Víctor Morales')

    const selectTipo = wrapper.find('[data-testid="select-tipo-baja-ubm"]')
    expect(selectTipo.exists()).toBe(true)
    expect(selectTipo.element.value).toBe('5')

    // Completar fundamentación y aprobar
    await wrapper.find('textarea').setValue('Resolución técnica emitida tras verificación física completa.')
    const btnAprobar = wrapper.findAll('button').find((b) => b.text().includes('Admitir Baja'))
    await btnAprobar.trigger('click')
    await flushPromises()

    expect(trazabilidadService.resolverBajaUbm).toHaveBeenCalledWith(
      301,
      expect.objectContaining({
        aprobado: true,
        tipoBaja: 5
      })
    )
  })
})

describe('InventarioView.vue - Modal Actualizar Estado Físico con scroll interno y footer fijo', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
    invalidarCacheTiposBaja()
    parametrosService.listarTiposBaja.mockResolvedValue([
      { conceptoId: 84, codigo: 1, descripcion: 'Deterioro o Desgaste Irreparable', totalActivosConTipoBaja: 0 },
      { conceptoId: 88, codigo: 5, descripcion: 'Siniestro o Caso Fortuito', totalActivosConTipoBaja: 0 }
    ])
    parametrosService.listarCategoriasBienes.mockResolvedValue([])
  })

  it('activa Tipo de Baja solo por operatividad (Fuera de Uso) y mantiene scroll interno y footer fijo', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-director'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Director', apellidos: 'Titular' }

    const wrapper = mount(InventarioView, {
      global: {
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true,
          'router-link': true
        }
      }
    })
    await flushPromises()

    await wrapper.vm.abrirModalGestionAula({
      idActivo: 77,
      codigoPatrimonial: '100000000000077',
      nombreBien: 'Proyector Multimedia Epson',
      descripcion: 'Proyector 3600 lúmenes con HDMI',
      nombreCategoria: 'Equipos de Computación y Tecnología',
      nombreAmbiente: 'Laboratorio 1',
      estadoFisico: 2,
      esOperativo: true,
      usuarioCustodio: 4
    })

    // Cambiar solo estadoFisico a 4 NO debe activar Tipo de Baja si sigue En Uso (esOperativo = true)
    wrapper.vm.onCambioEstadoFisico(4)
    await flushPromises()
    expect(wrapper.find('[data-testid="select-tipo-baja-inventario"]').exists()).toBe(false)

    // Cambiar operatividad a Fuera de Uso (false) SÍ activa Tipo de Baja (incluso con estadoFisico = 2)
    wrapper.vm.onCambioEstadoFisico(2)
    wrapper.vm.onCambioOperatividad(false)
    await flushPromises()

    const modal = wrapper.find('[data-testid="modal-gestion-aula"]')
    const body = wrapper.find('[data-testid="modal-gestion-aula-body"]')
    const footer = wrapper.find('[data-testid="modal-gestion-aula-footer"]')

    expect(modal.exists()).toBe(true)
    expect(modal.classes()).toContain('max-h-[90vh]')
    expect(modal.classes()).toContain('flex-col')

    expect(body.exists()).toBe(true)
    expect(body.classes()).toContain('overflow-y-auto')

    expect(footer.exists()).toBe(true)
    expect(footer.classes()).toContain('shrink-0')
    expect(footer.text()).toContain('Cancelar')
    expect(footer.text()).toContain('Actualizar Estado Físico')
    expect(wrapper.find('[data-testid="select-tipo-baja-inventario"]').exists()).toBe(true)
  })
})

describe('ReporteDanosView.vue - Tipo/Motivo de Baja siempre visible y Ficha de Confirmación del Activo', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
    invalidarCacheTiposBaja()

    parametrosService.listarTiposBaja.mockResolvedValue([
      { conceptoId: 84, codigo: 1, descripcion: 'Deterioro o Desgaste Irreparable', totalActivosConTipoBaja: 0 },
      { conceptoId: 88, codigo: 5, descripcion: 'Siniestro o Caso Fortuito', totalActivosConTipoBaja: 0 }
    ])
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana' }
    ])
    infraestructuraService.listarAmbientesVisiblesPorUnidadEducativa.mockResolvedValue([
      { idAmbiente: 15, nombreAmbiente: 'Aula 2do A', tipoUso: 1 }
    ])
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([
      {
        idActivo: 77,
        idAmbiente: 15,
        codigoPatrimonial: '100000000000077',
        nombreBien: 'Proyector Multimedia Epson',
        descripcion: 'Proyector 3600 lúmenes instalado en techo',
        nombreCategoria: 'Equipos de Computación y Tecnología',
        nombreAmbiente: 'Aula 2do A',
        nombreColegio: 'U.E. Copacabana',
        nombreCustodio: 'Lic. Víctor Morales',
        usuarioCustodio: 4,
        estadoFisico: 1,
        esOperativo: true
      }
    ])
    trazabilidadService.listarBajas.mockResolvedValue([])
    trazabilidadService.reportarDano.mockResolvedValue({ idMovimiento: 501 })
  })

  it('muestra siempre el selector de Tipo/Motivo (opcional en Malo/Regular, obligatorio en Irreparable, sin texto Grupo 17) y la Ficha de Confirmación del Activo', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-director'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombreColegio: 'U.E. Copacabana' }

    const wrapper = mount(ReporteDanosView, {
      global: {
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })
    await flushPromises()

    // 1. Al cargar (estado por defecto Malo = 3): selector visible como opcional y sin "Grupo 17"
    expect(wrapper.find('[data-testid="aviso-seleccionar-activo-reporte"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="select-tipo-baja-reporte"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="badge-estado-tipo-baja-reporte"]').text()).toContain('Opcional — Clasificación de deterioro')
    expect(wrapper.find('[data-testid="bloque-tipo-baja-reporte"]').text()).not.toContain('Grupo 17')
    expect(wrapper.find('[data-testid="badge-estado-tipo-baja-reporte"]').text()).not.toContain('Obligatorio')

    // 2. Seleccionar activo: aparece Ficha de Confirmación completa
    wrapper.vm.idActivoSeleccionado = 77
    await flushPromises()

    const ficha = wrapper.find('[data-testid="ficha-confirmacion-activo-reporte"]')
    expect(ficha.exists()).toBe(true)
    expect(ficha.text()).toContain('100000000000077')
    expect(ficha.text()).toContain('Proyector 3600 lúmenes instalado en techo')
    expect(ficha.text()).toContain('Equipos de Computación y Tecnología')
    expect(ficha.text()).toContain('U.E. Copacabana')
    expect(ficha.text()).toContain('Lic. Víctor Morales')

    // 3. En Malo (3), si se elige un motivo grave (5 = Siniestro), aparece la sugerencia de marcar IRREPARABLE
    wrapper.vm.nuevoEstadoFisico = 3
    wrapper.vm.tipoBajaReporte = 5
    await flushPromises()
    expect(wrapper.find('[data-testid="aviso-sugerencia-irreparable"]').exists()).toBe(true)

    // 4. En Malo (3) sin tipoBaja: sigue siendo válido (opcional) y envía tipoBaja: null
    wrapper.vm.tipoBajaReporte = null
    wrapper.vm.descripcionDano = 'Ventilador con ruido fuerte y sobrecalentamiento.'
    wrapper.vm.evidenciaFotoBase64 = 'data:image/png;base64,iVBORw0KGgo='
    await flushPromises()
    expect(wrapper.vm.formularioValido).toBeTruthy()
    await wrapper.vm.enviarReporteDano()
    await flushPromises()

    expect(trazabilidadService.reportarDano).toHaveBeenCalledWith(
      expect.objectContaining({
        idActivo: 77,
        nuevoEstadoFisico: 3,
        tipoBaja: null
      })
    )

    // 5. Al pasar a Irreparable (4) sin tipoBaja: cambia a Obligatorio y bloquea envío
    wrapper.vm.idActivoSeleccionado = 77
    wrapper.vm.nuevoEstadoFisico = 4
    wrapper.vm.tipoBajaReporte = null
    wrapper.vm.descripcionDano = 'Lámpara quemada y placa madre fundida sin repuesto.'
    wrapper.vm.evidenciaFotoBase64 = 'data:image/png;base64,iVBORw0KGgo='
    await flushPromises()

    expect(wrapper.find('[data-testid="badge-estado-tipo-baja-reporte"]').text()).toContain('Obligatorio — Motivo oficial del expediente')
    expect(wrapper.find('[data-testid="aviso-sugerencia-irreparable"]').exists()).toBe(false)
    expect(wrapper.vm.formularioValido).toBeFalsy()

    // 6. Al elegir tipoBaja = 5 en Irreparable (4): habilita envío y remite tipoBaja: 5
    wrapper.vm.tipoBajaReporte = 5
    await flushPromises()
    expect(wrapper.vm.formularioValido).toBeTruthy()
    await wrapper.vm.enviarReporteDano()
    await flushPromises()

    expect(trazabilidadService.reportarDano).toHaveBeenLastCalledWith(
      expect.objectContaining({
        idActivo: 77,
        nuevoEstadoFisico: 4,
        tipoBaja: 5
      })
    )
  })
})
