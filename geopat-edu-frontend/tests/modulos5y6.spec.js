import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import InventarioView from '@/views/inventario/InventarioView.vue'
import CargaPlantillasView from '@/views/migracion/CargaPlantillasView.vue'
import ResumenDirectivoView from '@/views/inventario/ResumenDirectivoView.vue'
import inventarioService from '@/services/inventarioService'
import infraestructuraService from '@/services/infraestructuraService'
import trazabilidadService from '@/services/trazabilidadService'
import migracionService from '@/services/migracionService'
import parametrosService from '@/services/parametrosService'
import { confirmar, notifyExito } from '@/utils/notify'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn(),
    listarActivosPorUnidadEducativa: vi.fn(),
    listarActivosParaDirector: vi.fn(),
    listarCatalogo: vi.fn(),
    crearItemCatalogo: vi.fn(),
    actualizarItemCatalogo: vi.fn(),
    darBajaItemCatalogo: vi.fn(),
    reactivarItemCatalogo: vi.fn(),
    listarDotaciones: vi.fn(),
    listarDotacionesPorUe: vi.fn(),
    calcularDeficitTodosEdificios: vi.fn(),
    calcularDeficitEdificio: vi.fn(),
    derivarDotacionAUbm: vi.fn(),
    rechazarDotacion: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn(),
    listarTodasUnidades: vi.fn(),
    listarAmbientes: vi.fn(),
    listarAmbientesPorEdificio: vi.fn(),
    listarAmbientesPorUnidad: vi.fn()
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn(),
    listarHistorialPorActivo: vi.fn(),
    descargarDocumentoSelladoMovimiento: vi.fn(),
    descargarExpedientePdf: vi.fn()
  }
}))

vi.mock('@/services/migracionService', () => ({
  default: {
    listarTodosLotes: vi.fn(),
    listarPorLoteCustodio: vi.fn(),
    actualizarItemsLote: vi.fn(),
    darVistoBuenoDirector: vi.fn(),
    observarLoteDirector: vi.fn(),
    darVistoBuenoUbmLote: vi.fn(),
    procesarLoteJson: vi.fn(),
    descargarPlantillaExcel: vi.fn()
  }
}))

vi.mock('@/services/parametrosService', () => ({
  default: {
    listarCategoriasBienes: vi.fn(),
    listarTiposBaja: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn(),
  confirmar: vi.fn(),
  toast: vi.fn()
}))

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxIiwiZXhwIjoyMDAwMDAwMDAwfQ.mock'

describe('Módulos 5 y 6 — Catálogo, Ficha Técnica, Migración y Dotaciones', () => {
  let pinia
  let authStore

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO

    parametrosService.listarCategoriasBienes.mockResolvedValue([
      { conceptoId: 1, codigo: 1, descripcion: 'Mobiliario Escolar' },
      { conceptoId: 2, codigo: 2, descripcion: 'Equipos de Computación' },
      { conceptoId: 5, codigo: 5, descripcion: 'Equipamiento Deportivo y Educación Física' },
      { conceptoId: 6, codigo: 6, descripcion: 'Equipamiento de Educación Musical' }
    ])
    parametrosService.listarTiposBaja.mockResolvedValue([])
    infraestructuraService.listarEdificios.mockResolvedValue([
      { idSieInfraestructura: 7, codigoSieInfraestructura: '80730007', nombreEdificio: 'Edificio Bolivia' }
    ])
    infraestructuraService.listarTodasUnidades.mockResolvedValue([
      {
        idUe: 20,
        idSieInfraestructura: 7,
        codigoSieAcademico: '80730020',
        nombreColegio: 'U.E. Bolivia Continuo',
        turno: 4
      }
    ])
    infraestructuraService.listarAmbientes.mockResolvedValue([
      { idAmbiente: 70, nombreAmbiente: 'Aula 7A', tipoUso: 1, idSieInfraestructura: 7, idUe: 20 }
    ])
    infraestructuraService.listarAmbientesPorEdificio.mockResolvedValue([
      { idAmbiente: 70, nombreAmbiente: 'Aula 7A', tipoUso: 1, idSieInfraestructura: 7, idUe: 20 }
    ])
    inventarioService.listarTodosActivos.mockResolvedValue([
      {
        idActivo: 100,
        codigoPatrimonial: '100000000000100',
        nombreBien: 'Pupitre Escolar',
        categoria: 1,
        estadoFisico: 1,
        esOperativo: true,
        estadoLegal: 1,
        idAmbiente: 70,
        nombreAmbiente: 'Aula 7A',
        idUe: 20,
        idSieInfraestructura: 7
      }
    ])
    inventarioService.listarCatalogo.mockResolvedValue([
      {
        idCatalogo: 10,
        codigoClasificador: '43110',
        nombreBien: 'Pupitre Unipersonal',
        categoria: 1,
        nivelRecomendado: 2,
        nombreNivelRecomendado: 'Primaria',
        descripcion: 'Pupitre de melamina y acero',
        marcaBaja: false
      }
    ])
  })

  it('InventarioView envía nivelRecomendado numérico y permite editar y dar de baja ítems de Catálogo (UBM)', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    inventarioService.crearItemCatalogo.mockResolvedValue({
      idCatalogo: 11,
      codigoClasificador: '43120',
      nombreBien: 'Escritorio Docente',
      categoria: 1,
      nivelRecomendado: 3,
      nombreNivelRecomendado: 'Secundaria',
      descripcion: 'Escritorio metálico normado',
      marcaBaja: false
    })
    inventarioService.actualizarItemCatalogo.mockResolvedValue({
      idCatalogo: 10,
      codigoClasificador: '43110',
      nombreBien: 'Pupitre Unipersonal Actualizado',
      categoria: 1,
      nivelRecomendado: 2,
      nombreNivelRecomendado: 'Primaria',
      descripcion: 'Pupitre reforzado',
      marcaBaja: false
    })
    inventarioService.darBajaItemCatalogo.mockResolvedValue({
      idCatalogo: 10,
      codigoClasificador: '43110',
      nombreBien: 'Pupitre Unipersonal Actualizado',
      categoria: 1,
      nivelRecomendado: 2,
      marcaBaja: true
    })
    confirmar.mockResolvedValue(true)

    const wrapper = mount(InventarioView, {
      global: { plugins: [pinia] }
    })
    await flushPromises()

    expect(inventarioService.listarCatalogo).toHaveBeenCalledWith(true)

    // Cambiar a pestaña Clasificador Municipal de Bienes (Catálogo)
    const tabCatalogo = wrapper.findAll('button').find(b => b.text().includes('Clasificador Municipal de Bienes'))
    expect(tabCatalogo).toBeTruthy()
    await tabCatalogo.trigger('click')
    await flushPromises()

    // Abrir modal Nuevo Ítem y crear con nivelRecomendado numérico (3 = Secundaria)
    await wrapper.find('[data-testid="btn-nuevo-catalogo"]').trigger('click')
    await wrapper.find('[data-testid="input-catalogo-codigo"]').setValue('43120')
    await wrapper.find('[data-testid="input-catalogo-nombre"]').setValue('Escritorio Docente')
    await wrapper.find('[data-testid="select-catalogo-nivel"]').setValue('3')
    await wrapper.find('[data-testid="input-catalogo-descripcion"]').setValue('Escritorio metálico normado')
    await wrapper.find('[data-testid="modal-catalogo"] form').trigger('submit.prevent')
    await flushPromises()

    expect(inventarioService.crearItemCatalogo).toHaveBeenCalledWith(
      expect.objectContaining({
        codigoClasificador: '43120',
        nivelRecomendado: 3,
        descripcion: 'Escritorio metálico normado'
      })
    )
    expect(typeof inventarioService.crearItemCatalogo.mock.calls[0][0].nivelRecomendado).toBe('number')

    // Editar ítem existente
    await wrapper.findAll('[data-testid="btn-editar-catalogo"]')[1].trigger('click')
    await wrapper.find('[data-testid="input-catalogo-nombre"]').setValue('Pupitre Unipersonal Actualizado')
    await wrapper.find('[data-testid="modal-catalogo"] form').trigger('submit.prevent')
    await flushPromises()

    expect(inventarioService.actualizarItemCatalogo).toHaveBeenCalledWith(
      10,
      expect.objectContaining({ nombreBien: 'Pupitre Unipersonal Actualizado', nivelRecomendado: 2 })
    )

    // Dar de baja lógica
    await wrapper.findAll('[data-testid="btn-baja-catalogo"]')[1].trigger('click')
    await flushPromises()
    expect(inventarioService.darBajaItemCatalogo).toHaveBeenCalledWith(10, 1)
    expect(notifyExito).toHaveBeenCalled()
  })

  it('InventarioView muestra Acta de Dotación Firmada solo cuando tieneDocumentoSellado es true', async () => {
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    trazabilidadService.listarHistorialPorActivo.mockResolvedValue([
      {
        idMovimiento: 1,
        tipoMovimiento: 1,
        nombreTipoMovimiento: 'Asignación Inicial',
        nroResolucionRespaldo: 'ACTA-DOT-2026-0013',
        estaSellado: true,
        tieneDocumentoSellado: true,
        observaciones: 'Dotación escolar consolidada'
      },
      {
        idMovimiento: 2,
        tipoMovimiento: 1,
        nombreTipoMovimiento: 'Asignación Inicial',
        nroResolucionRespaldo: 'ACTA-DOT-2026-0014',
        estaSellado: true,
        tieneDocumentoSellado: false,
        observaciones: 'Sin archivo adjunto real'
      },
      {
        idMovimiento: 3,
        tipoMovimiento: 6,
        nombreTipoMovimiento: 'Baja Definitiva',
        nroResolucionRespaldo: 'RES-BAJA-001',
        estaSellado: true,
        tieneDocumentoSellado: true,
        observaciones: 'Resolución administrativa de baja'
      }
    ])

    const wrapper = mount(InventarioView, {
      global: { plugins: [pinia] }
    })
    await flushPromises()

    const btnFicha = wrapper.findAll('button').find(b => b.attributes('title')?.includes('Ficha'))
    expect(btnFicha).toBeTruthy()
    await btnFicha.trigger('click')
    await flushPromises()

    const botonesDoc = wrapper.findAll('[data-testid="btn-documento-sellado-historial"]')
    expect(botonesDoc).toHaveLength(2)
    expect(botonesDoc[0].text()).toContain('Acta de Dotación Firmada')
    expect(botonesDoc[1].text()).toContain('Resolución Administrativa')
  })

  it('CargaPlantillasView carga dinámicamente ambientes del edificio real (sin hardcoding id=1) y soporta estadoLote = 2', async () => {
    authStore.usuario = { idUsuario: 5, rol: 5, idUe: 20, nombres: 'Ana', apellidos: 'Secretaria' }

    migracionService.listarTodosLotes.mockResolvedValue([
      {
        idHistoricoCustodio: 40,
        codigoSie: '80730020',
        centroEducativo: 'U.E. Bolivia Continuo',
        nombreDirector: 'Director Prueba',
        turno: 'Continuo',
        estadoLote: 2,
        totalActivos: 2
      }
    ])
    migracionService.listarPorLoteCustodio.mockResolvedValue([
      {
        idHistoricoActivo: 401,
        descripcionOriginal: 'Mesa antigua',
        ubicacionOriginal: 'Aula 7A',
        estadoOriginal: 'BUENO',
        codigosAntiguos: []
      }
    ])

    const wrapper = mount(CargaPlantillasView, {
      global: { plugins: [pinia] }
    })
    await flushPromises()

    // Cargó ambientes del edificio 7 correspondiente a la U.E. 20, nunca edificio 1 hardcoded
    expect(infraestructuraService.listarAmbientesPorEdificio).toHaveBeenCalledWith(7)
    expect(infraestructuraService.listarAmbientesPorEdificio).not.toHaveBeenCalledWith(1)

    // Muestra panel de lotes observados (estadoLote = 2) y permite abrir modal en modo edición
    expect(wrapper.find('[data-testid="panel-lotes-observados"]').exists()).toBe(true)
    await wrapper.find('[data-testid="btn-corregir-lote-observado"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="btn-guardar-correcciones-lote"]').exists()).toBe(true)
  })

  it('ResumenDirectivoView habilita botón Rechazar para DME (Rol 3) en estado 1 y refleja turno Continuo', async () => {
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Operador', apellidos: 'DME' }

    inventarioService.listarDotaciones.mockResolvedValue([
      {
        idSolicitudDotacion: 88,
        idUe: 20,
        nombreColegio: 'U.E. Bolivia Continuo',
        codigoSie: '80730020',
        turno: 'Continuo',
        nombreBien: 'Balón Deportivo',
        categoria: 5,
        nombreCategoria: 'Equipamiento Deportivo y Educación Física',
        cantidadSolicitada: 15,
        cantidadEntregada: 0,
        estadoFlujo: 1,
        tipoOrigen: 1
      }
    ])
    inventarioService.calcularDeficitTodosEdificios.mockResolvedValue([])
    inventarioService.rechazarDotacion.mockResolvedValue({
      idSolicitudDotacion: 88,
      estadoFlujo: 4
    })

    const wrapper = mount(ResumenDirectivoView, {
      global: { plugins: [pinia] }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('Continuo')
    expect(wrapper.text()).toContain('Equipamiento Deportivo y Educación Física')

    const btnRechazarDme = wrapper.find('[data-testid="btn-rechazar-dme"]')
    expect(btnRechazarDme.exists()).toBe(true)
    await btnRechazarDme.trigger('click')
    await flushPromises()

    const textarea = wrapper.find('textarea')
    await textarea.setValue('Fuera de presupuesto trimestral DME')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(inventarioService.rechazarDotacion).toHaveBeenCalledWith(
      88,
      expect.objectContaining({
        usuarioUbm: 3,
        usuarioOperador: 3,
        motivoRechazo: 'Fuera de presupuesto trimestral DME'
      })
    )
  })
})
