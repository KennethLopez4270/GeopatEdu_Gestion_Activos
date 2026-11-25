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
  trazabilidadService: {
    listarBajas: vi.fn(),
    resolverBajaUbm: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  infraestructuraService: {
    listarTodasUnidades: vi.fn()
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
import { useAuthStore } from '@/store/authStore'
import {
  cargarTiposBaja,
  invalidarCacheTiposBaja,
  obtenerNombreTipoBaja,
  obtenerOpcionesTiposBaja
} from '@/utils/tiposBaja'
import BandejaBajasView from '@/views/trazabilidad/BandejaBajasView.vue'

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
