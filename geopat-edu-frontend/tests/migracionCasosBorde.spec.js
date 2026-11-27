import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import CargaPlantillasView from '@/views/migracion/CargaPlantillasView.vue'
import { useAuthStore } from '@/store/authStore'
import migracionService from '@/services/migracionService'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'

vi.mock('@/services/migracionService', () => ({
  default: {
    descargarPlantillaExcel: vi.fn(),
    listarTodosLotes: vi.fn(),
    listarPorLoteCustodio: vi.fn(),
    procesarLoteJson: vi.fn(),
    actualizarItemsLote: vi.fn(),
    darVistoBuenoDirector: vi.fn(),
    observarLoteDirector: vi.fn(),
    darVistoBuenoUbmLote: vi.fn(),
    observarLoteUbm: vi.fn(),
    rechazarLoteUbm: vi.fn()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarCatalogo: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarTodasUnidades: vi.fn(),
    listarAmbientesPorEdificio: vi.fn(),
    listarAmbientes: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn().mockResolvedValue(true),
  notifyError: vi.fn().mockResolvedValue(true),
  notifyAdvertencia: vi.fn().mockResolvedValue(true),
  confirmar: vi.fn().mockResolvedValue(true)
}))

describe('Migración Histórica — Bloqueo 0 activos, mapeo de catálogo y rechazo UBM', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()

    inventarioService.listarCatalogo.mockResolvedValue([
      { idCatalogo: 1, nombreBien: 'Pupitre Unipersonal Escolar', codigoClasificador: '43110' },
      { idCatalogo: 2, nombreBien: 'Escritorio Pedagógico', codigoClasificador: '43120' }
    ])
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      { idUe: 1, idSieInfraestructura: 10, codigoSieAcademico: '80730091', nombreColegio: 'U.E. Copacabana' }
    ])
    infraestructuraService.listarAmbientesPorEdificio.mockResolvedValue([
      { idAmbiente: 1, nombreAmbiente: 'Dirección', tipoUso: 1 },
      { idAmbiente: 2, nombreAmbiente: 'Aula 1A', tipoUso: 1 },
      { idAmbiente: 3, nombreAmbiente: 'Aula 1B', tipoUso: 1 }
    ])
  })

  it('deshabilita el botón de envío y muestra banner cuando los activos nuevos válidos son 0 (todos duplicados en lotes activos)', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 5, rol: 5, idUe: 1, nombres: 'Ana', apellidos: 'Secretaria' }

    // Los 3 códigos por defecto de staging ya existen en un lote activo (estado 1)
    migracionService.listarTodosLotes.mockResolvedValue([
      {
        idHistoricoCustodio: 10,
        codigoSie: '80730091',
        centroEducativo: 'U.E. Copacabana',
        estadoLote: 1,
        items: [
          { codigosAntiguos: [{ tipoCodigo: 1, valorCodigo: 'SISPAM-SA-2015-0892' }] },
          { codigosAntiguos: [{ tipoCodigo: 1, valorCodigo: 'SISPAM-SA-2017-0104' }] },
          { codigosAntiguos: [{ tipoCodigo: 2, valorCodigo: 'BERTHIN-LPZ-44120' }] }
        ]
      }
    ])

    const wrapper = mount(CargaPlantillasView)
    await flushPromises()

    expect(wrapper.find('[data-testid="banner-cero-activos-nuevos"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="contador-activos-nuevos"]').text()).toBe('0')
    expect(wrapper.get('[data-testid="btn-enviar-lote-staging"]').attributes('disabled')).toBeDefined()
  })

  it('en modal UBM (estado 3) muestra controles de catálogo, alerta sin coincidencia y botón para rechazar/anular el lote', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const loteEstado3 = {
      idHistoricoCustodio: 2,
      codigoSie: '80730091',
      centroEducativo: 'U.E. Copacabana',
      nombreDirector: 'Víctor Hugo Morales',
      turno: 'Mañana',
      estadoLote: 3,
      totalActivos: 1
    }

    migracionService.listarTodosLotes.mockResolvedValue([loteEstado3])
    migracionService.listarPorLoteCustodio.mockResolvedValue([
      {
        idHistoricoActivo: 55,
        idHistoricoCustodio: 2,
        descripcionOriginal: 'Artefacto sin catálogo conocido',
        ubicacionOriginal: 'Aula 1A',
        estadoOriginal: 'BUENO',
        codigosAntiguos: [{ idCodigoAntiguo: 1, tipoCodigo: 1, valorCodigo: 'SISPAM-999' }],
        esPosibleDuplicado: false,
        idCatalogoCoincidente: null,
        nombreCatalogoCoincidente: null,
        sinCatalogoMatch: true
      }
    ])
    migracionService.rechazarLoteUbm.mockResolvedValue({ ...loteEstado3, estadoLote: 5 })

    const wrapper = mount(CargaPlantillasView)
    await flushPromises()

    // Abrir modal del lote estado 3 desde Etapa 3
    const btnVerItems = wrapper.findAll('button').find(b => b.text().includes('Ver Ítems'))
    expect(btnVerItems).toBeTruthy()
    await btnVerItems.trigger('click')
    await flushPromises()

    // Verifica alerta de sin coincidencia, selector de catálogo, botón Visto Bueno deshabilitado y botón rechazar
    expect(wrapper.find('[data-testid="alerta-items-sin-catalogo"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="badge-sin-catalogo"]').text()).toContain('Sin coincidencia en catálogo')
    expect(wrapper.find('[data-testid="select-catalogo-modal-item"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="btn-visto-bueno-ubm-modal"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="btn-observar-ubm-lote"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-rechazar-ubm-lote"]').exists()).toBe(true)

    // Abrir modal de rechazo y enviar motivo obligatorio
    await wrapper.get('[data-testid="btn-rechazar-ubm-lote"]').trigger('click')
    await wrapper.get('[data-testid="input-motivo-accion-ubm"]').setValue('Lote con bienes fuera de catálogo')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(migracionService.rechazarLoteUbm).toHaveBeenCalledWith(2, 1, 'Lote con bienes fuera de catálogo')
  })
})
