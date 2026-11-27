import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import BitacoraLogsView from '@/views/seguridad/BitacoraLogsView.vue'
import seguridadService from '@/services/seguridadService'
import { notifyError } from '@/utils/notify'

vi.mock('@/services/seguridadService', () => ({
  default: {
    listarBitacoraGeneral: vi.fn()
  },
  seguridadService: {
    listarBitacoraGeneral: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyError: vi.fn(),
  toast: vi.fn()
}))

const EVENTO_412 = {
  idLog: 412,
  idUsuario: 1,
  nombreUsuario: 'Gonzalo Alarcón',
  rolUsuario: 1,
  rolDescripcion: 'Administrador UBM',
  accion: 'CREACION_ACTIVO',
  accionRealizada: 'CREACION_ACTIVO',
  tablaAfectada: 'activos_fijos',
  idRegistroAfectado: 88,
  ipOrigen: '192.168.1.10',
  codigoUuidRespaldo: '550e8400-e29b-41d4-a716-446655440412',
  fechaHora: '2026-11-15T10:30:00',
  detalleCambio: 'Registro de activo patrimonial.'
}

describe('Bitácora de Auditoría — Filtros por fecha y modal forense', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
    seguridadService.listarBitacoraGeneral.mockResolvedValue([EVENTO_412])
  })

  it('renderiza controles Fecha Desde y Fecha Hasta, envía parámetros al servicio y reinicia paginación', async () => {
    const wrapper = mount(BitacoraLogsView)
    await flushPromises()

    const inputDesde = wrapper.find('#filtro-fecha-desde')
    const inputHasta = wrapper.find('#filtro-fecha-hasta')
    expect(inputDesde.exists()).toBe(true)
    expect(inputHasta.exists()).toBe(true)
    expect(wrapper.text()).toContain('Fecha Desde')
    expect(wrapper.text()).toContain('Fecha Hasta')

    seguridadService.listarBitacoraGeneral.mockClear()

    await inputDesde.setValue('2026-11-01')
    await inputDesde.trigger('change')
    await flushPromises()

    expect(seguridadService.listarBitacoraGeneral).toHaveBeenCalledWith({
      fechaDesde: '2026-11-01'
    })

    await inputHasta.setValue('2026-11-30')
    await inputHasta.trigger('change')
    await flushPromises()

    expect(seguridadService.listarBitacoraGeneral).toHaveBeenLastCalledWith({
      fechaDesde: '2026-11-01',
      fechaHasta: '2026-11-30'
    })
  })

  it('muestra alerta con notifyError y no invoca al backend cuando fechaDesde > fechaHasta', async () => {
    const wrapper = mount(BitacoraLogsView)
    await flushPromises()

    await wrapper.find('#filtro-fecha-desde').setValue('2026-12-10')
    await flushPromises()
    seguridadService.listarBitacoraGeneral.mockClear()

    await wrapper.find('#filtro-fecha-hasta').setValue('2026-11-01')
    await wrapper.find('#filtro-fecha-hasta').trigger('change')
    await flushPromises()

    expect(notifyError).toHaveBeenCalledWith('La fecha inicial no puede ser posterior a la fecha final.')
    expect(seguridadService.listarBitacoraGeneral).not.toHaveBeenCalled()
  })

  it('Limpiar filtros restablece fechas y recarga la bitácora sin filtros', async () => {
    const wrapper = mount(BitacoraLogsView)
    await flushPromises()

    await wrapper.find('#filtro-fecha-desde').setValue('2026-11-01')
    await wrapper.find('#filtro-fecha-desde').trigger('change')
    await flushPromises()
    seguridadService.listarBitacoraGeneral.mockClear()

    const btnLimpiar = wrapper.findAll('button').find(b => b.text().includes('Limpiar filtros'))
    expect(btnLimpiar).toBeTruthy()
    await btnLimpiar.trigger('click')
    await flushPromises()

    expect(wrapper.vm.filtroFechaDesde).toBe('')
    expect(wrapper.vm.filtroFechaHasta).toBe('')
    expect(seguridadService.listarBitacoraGeneral).toHaveBeenCalledWith()
  })

  it('muestra el ID numérico junto a # en el título del modal y la etiqueta CÓDIGO ÚNICO UUID DE RESPALDO (v4)', async () => {
    const wrapper = mount(BitacoraLogsView)
    await flushPromises()

    // En la tabla también debe mostrar #412
    expect(wrapper.text()).toContain('#412')

    const btnDetalle = wrapper.findAll('button').find(b => b.text().includes('Detalle'))
    expect(btnDetalle).toBeTruthy()
    await btnDetalle.trigger('click')
    await flushPromises()

    expect(wrapper.text()).toContain('Inspección Forense de Transacción')
    expect(wrapper.text()).toContain('#412')
    expect(wrapper.text()).toContain('CÓDIGO ÚNICO UUID DE RESPALDO (v4)')
    expect(wrapper.text()).toContain('Copiar UUID')
    expect(wrapper.text()).toContain('550e8400-e29b-41d4-a716-446655440412')
  })
})
