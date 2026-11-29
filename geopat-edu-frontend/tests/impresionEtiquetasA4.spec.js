import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import router from '@/router/index.js'
import InventarioView from '@/views/inventario/InventarioView.vue'
import inventarioService from '@/services/inventarioService'
import { notifyExito } from '@/utils/notify'
import { triggerFileDownload } from '@/utils/downloadHelper'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarActivosParaDirector: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([]),
    generarPdfEtiquetasMasivasA4: vi.fn().mockResolvedValue({
      blob: new Blob(['%PDF-1.4'], { type: 'application/pdf' }),
      uuid: '11111111-2222-3333-4444-555555555555',
      filename: 'Etiquetas_A4_20261129_2activos.pdf'
    })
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
    listarCategoriasBienes: vi.fn().mockResolvedValue([]),
    listarTiposBaja: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn().mockResolvedValue({ isConfirmed: true }),
  notifyError: vi.fn().mockResolvedValue({ isConfirmed: true }),
  notifyAdvertencia: vi.fn().mockResolvedValue({ isConfirmed: true }),
  confirmar: vi.fn().mockResolvedValue(true),
  toast: vi.fn()
}))

vi.mock('@/utils/downloadHelper', () => ({
  triggerFileDownload: vi.fn()
}))

function crearActivosMock(cantidadVigentes = 15, incluirDadoDeBaja = false) {
  const lista = []
  for (let i = 1; i <= cantidadVigentes; i++) {
    lista.push({
      idActivo: 100 + i,
      codigoPatrimonial: `100000000000${String(i).padStart(3, '0')}`,
      nombreBien: `Pupitre Escolar #${i}`,
      codigoClasificador: '43110',
      categoria: 1,
      nombreAmbiente: 'Aula 1A',
      nombreEdificio: 'Módulo Copacabana',
      estadoFisico: 1,
      esOperativo: true,
      estadoLegal: 1,
      marcaBaja: false,
      idUe: 10
    })
  }
  if (incluirDadoDeBaja) {
    lista.push({
      idActivo: 999,
      codigoPatrimonial: '999999999999999',
      nombreBien: 'Mesa Dada de Baja',
      codigoClasificador: '43110',
      categoria: 1,
      nombreAmbiente: 'Depósito',
      nombreEdificio: 'Módulo Copacabana',
      estadoFisico: 4,
      esOperativo: false,
      estadoLegal: 4,
      marcaBaja: true,
      idUe: 10
    })
  }
  return lista
}

describe('Impresión Masiva Selectiva de Etiquetas Code 128 en A4 (InventarioView)', () => {
  let pinia

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('permite selección individual, "Seleccionar todos los filtrados" (excluyendo baja) y calcula hojas A4 según formato 3x8/2x7 y copias', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const mockActivos = crearActivosMock(15, true)
    inventarioService.listarTodosActivos.mockResolvedValueOnce(mockActivos)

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
    await flushPromises()

    // Verificar que el checkbox del bien dado de baja esté deshabilitado
    const checkboxes = wrapper.findAll('[data-testid="checkbox-activo"]')
    expect(checkboxes.length).toBe(16)
    expect(checkboxes[15].attributes('disabled')).toBeDefined()

    // Selección individual de 1 activo vigente
    await checkboxes[0].trigger('change')
    const barra = wrapper.find('[data-testid="barra-seleccion-etiquetas"]')
    expect(barra.exists()).toBe(true)
    expect(barra.text()).toContain('1 activo(s) seleccionado(s)')

    // Botón "Seleccionar todos los filtrados (15)" agrega los 15 vigentes y excluye el de baja
    const btnTodos = wrapper.find('[data-testid="btn-seleccionar-todos-filtrados"]')
    expect(btnTodos.text()).toContain('15')
    await btnTodos.trigger('click')
    expect(wrapper.find('[data-testid="barra-seleccion-etiquetas"]').text()).toContain('15 activo(s) seleccionado(s)')

    // Abrir modal de configuración A4
    await wrapper.find('[data-testid="btn-abrir-modal-etiquetas"]').trigger('click')
    const modal = wrapper.find('[data-testid="modal-impresion-etiquetas-a4"]')
    expect(modal.exists()).toBe(true)

    // Por defecto: 3x8 (24/hoja) y 1 copia -> 15 etiquetas, 1 hoja A4
    expect(wrapper.find('[data-testid="resumen-hojas-a4"]').text()).toContain('15 etiqueta(s)')
    expect(wrapper.find('[data-testid="resumen-hojas-a4"]').text()).toContain('1 hoja(s) A4')

    // Cambiar copias a 2 -> 30 etiquetas -> ceil(30 / 24) = 2 hojas A4
    await wrapper.find('[data-testid="select-copias-etiquetas"]').setValue(2)
    expect(wrapper.find('[data-testid="resumen-hojas-a4"]').text()).toContain('30 etiqueta(s)')
    expect(wrapper.find('[data-testid="resumen-hojas-a4"]').text()).toContain('2 hoja(s) A4')

    // Cambiar formato a 2x7 (14/hoja) con 2 copias (30 etiquetas) -> ceil(30 / 14) = 3 hojas A4
    await wrapper.find('[data-testid="select-formato-a4"]').setValue('2x7')
    expect(wrapper.find('[data-testid="resumen-hojas-a4"]').text()).toContain('30 etiqueta(s)')
    expect(wrapper.find('[data-testid="resumen-hojas-a4"]').text()).toContain('3 hoja(s) A4')
  })

  it('al confirmar descarga envía idsActivos, formatoGrilla, copiasPorActivo y motivo al servicio y notifica éxito con UUID', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 40, rol: 4, idUe: 10, nombres: 'Ana', apellidos: 'Quispe' }

    const mockActivos = crearActivosMock(2, false)
    inventarioService.listarActivosParaDirector.mockResolvedValueOnce(mockActivos)
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValueOnce(mockActivos)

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
    await flushPromises()

    await wrapper.find('[data-testid="btn-seleccionar-todos-filtrados"]').trigger('click')
    await wrapper.find('[data-testid="btn-abrir-modal-etiquetas"]').trigger('click')

    await wrapper.find('[data-testid="select-formato-a4"]').setValue('2x7')
    await wrapper.find('[data-testid="select-copias-etiquetas"]').setValue(3)
    await wrapper.find('[data-testid="input-motivo-etiquetas"]').setValue('Reposición de etiquetas deterioradas')

    await wrapper.find('[data-testid="btn-descargar-etiquetas-a4"]').trigger('click')
    await flushPromises()

    expect(inventarioService.generarPdfEtiquetasMasivasA4).toHaveBeenCalledTimes(1)
    expect(inventarioService.generarPdfEtiquetasMasivasA4).toHaveBeenCalledWith({
      idsActivos: [101, 102],
      formatoGrilla: '2x7',
      copiasPorActivo: 3,
      motivo: 'Reposición de etiquetas deterioradas'
    })
    expect(triggerFileDownload).toHaveBeenCalledTimes(1)
    expect(notifyExito).toHaveBeenCalledTimes(1)
    expect(notifyExito.mock.calls[0][0]).toContain('11111111-2222-3333-4444-555555555555')
  })

  it('oculta checkboxes y barra de impresión masiva a roles no autorizados (Conserje Rol 6 y DME Rol 3)', async () => {
    const mockActivos = crearActivosMock(3, false)

    // Caso 1: Conserje (Rol 6)
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 60, rol: 6, idUe: 10, nombres: 'Pedro', apellidos: 'Choque' }
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValueOnce(mockActivos)

    const wrapperConserje = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })
    await flushPromises()

    expect(wrapperConserje.find('[data-testid="checkbox-seleccionar-pagina"]').exists()).toBe(false)
    expect(wrapperConserje.findAll('[data-testid="checkbox-activo"]').length).toBe(0)
    expect(wrapperConserje.find('[data-testid="btn-seleccionar-todos-filtrados"]').exists()).toBe(false)
    expect(wrapperConserje.find('[data-testid="barra-seleccion-etiquetas"]').exists()).toBe(false)

    // Caso 2: DME (Rol 3)
    authStore.usuario = { idUsuario: 30, rol: 3, nombres: 'Jefe', apellidos: 'DME' }
    inventarioService.listarTodosActivos.mockResolvedValueOnce(mockActivos)

    const wrapperDme = mount(InventarioView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })
    await flushPromises()

    expect(wrapperDme.find('[data-testid="checkbox-seleccionar-pagina"]').exists()).toBe(false)
    expect(wrapperDme.findAll('[data-testid="checkbox-activo"]').length).toBe(0)
    expect(wrapperDme.find('[data-testid="btn-seleccionar-todos-filtrados"]').exists()).toBe(false)
    expect(wrapperDme.find('[data-testid="barra-seleccion-etiquetas"]').exists()).toBe(false)
  })
})
