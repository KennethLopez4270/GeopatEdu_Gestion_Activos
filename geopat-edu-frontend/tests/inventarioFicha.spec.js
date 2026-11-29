import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import router from '@/router/index.js'
import InventarioView from '@/views/inventario/InventarioView.vue'
import inventarioService from '@/services/inventarioService'
import trazabilidadService from '@/services/trazabilidadService'

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarActivos: vi.fn().mockResolvedValue([]),
    listarTodosActivos: vi.fn().mockResolvedValue([]),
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

vi.mock('@/utils/notify', () => ({
  notifySuccess: vi.fn().mockResolvedValue({ isConfirmed: true }),
  notifyError: vi.fn().mockResolvedValue({ isConfirmed: true }),
  notifyWarning: vi.fn().mockResolvedValue({ isConfirmed: true }),
  notifyInfo: vi.fn().mockResolvedValue({ isConfirmed: true }),
  confirmAction: vi.fn().mockResolvedValue(true)
}))

describe('InventarioView - Ficha Tecnica y Custodio Titular', () => {
  let pinia

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('no debe mostrar el nombre fijo "Lic. Rene Gutierrez Ramos" y debe mostrar "Sin custodio asignado" cuando el activo no tiene custodio', async () => {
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

    const activoSinCustodio = {
      idActivo: 99,
      codigoPatrimonial: 'PAT-2026-TEST-01',
      nombreBien: 'Pupitre Escolar',
      nombreCustodio: null,
      ciCustodio: null,
      cargoCustodio: null
    }

    // Invocar apertura de ficha tecnica
    await wrapper.vm.verFichaTecnica(activoSinCustodio)

    const texto = wrapper.text()
    expect(texto).not.toContain('Lic. René Gutiérrez Ramos')
    expect(texto).toContain('Sin custodio asignado')
    expect(texto).not.toContain('2345678 LP')
    expect(texto).toContain('—')
  })

  it('cuando no hay custodio asignado, debe mostrar "—" en CI y Cargo sin valores por omisión inventados', async () => {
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

    const activoSinCustodio = {
      idActivo: 100,
      codigoPatrimonial: 'PAT-2026-TEST-00',
      nombreBien: 'Mesa de Computación',
      nombreCustodio: null,
      ciCustodio: null,
      cargoCustodio: null
    }

    await wrapper.vm.verFichaTecnica(activoSinCustodio)

    const texto = wrapper.text()
    expect(texto).not.toContain('2345678 LP')
    expect(texto).not.toContain('Director de Unidad Educativa')
    expect(texto).toContain('Sin custodio asignado')
    expect(texto).toContain('—')
  })

  it('debe mostrar el nombre del custodio cuando el activo tiene custodio asignado', async () => {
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

    const activoConCustodio = {
      idActivo: 101,
      codigoPatrimonial: 'PAT-2026-TEST-02',
      nombreBien: 'Pizarra Acrilica',
      nombreCustodio: 'Prof. Carlos Mendoza Morales',
      ciCustodio: '4892110 LP',
      cargoCustodio: 'Docente Titular'
    }

    await wrapper.vm.verFichaTecnica(activoConCustodio)

    const texto = wrapper.text()
    expect(texto).not.toContain('Lic. René Gutiérrez Ramos')
    expect(texto).toContain('Prof. Carlos Mendoza Morales')
  })

  it('para Rol 5 (Secretaria) debe ocultar el selector de reubicacion y mostrar el enlace a /movimiento-interno', async () => {
    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 5,
      rol: 5,
      nombreColegio: 'Colegio Nacional San Simón de Ayacucho'
    }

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

    const activo = {
      idActivo: 50,
      codigoPatrimonial: 'PAT-2026-TEST-50',
      nombreBien: 'Pupitre Escolar',
      idAmbiente: 1,
      estadoFisico: 1,
      esOperativo: true
    }

    wrapper.vm.abrirModalGestionAula(activo)
    await wrapper.vm.$nextTick()

    // El selector de reubicacion no debe estar visible para Secretaria
    expect(wrapper.text()).not.toContain('Ambiente o Aula Asignada (Reubicación)')

    // Debe contener el mensaje instructivo indicando que solo un Director Titular o UBM puede reubicar
    expect(wrapper.text()).toContain('La reubicación de activos entre aulas solo puede ser ejecutada por un Director Titular')
    expect(wrapper.text()).toContain('Administrador UBM')
  })

  it('renderiza fechaHoraMovimiento real, usuario registrador, ambiente, observaciones y respaldo en la línea de tiempo sin caer en "-" ni "Funcionario Oficial"', async () => {
    trazabilidadService.listarHistorialPorActivo.mockResolvedValueOnce([
      {
        idMovimiento: 501,
        tipoMovimiento: 1,
        nombreTipoMovimiento: 'Asignación Inicial',
        fechaHoraMovimiento: '2026-11-25T15:30:00',
        observaciones: 'Asignación inicial por Dotación Escolar — Acta ACTA-DOT-2026-0012',
        nombreAmbienteOrigen: null,
        nombreAmbienteDestino: 'Aula 201 - Primaria',
        nombreUsuarioEmisor: 'Admin UBM Central',
        nombreUsuarioReceptor: 'Víctor Hugo Morales',
        nombreUsuarioAutorizador: 'Lic. Jorge Condori UBM',
        nroResolucionRespaldo: 'ACTA-DOT-2026-0012',
        estadoFisico: 1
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
      idActivo: 501,
      codigoPatrimonial: '100000000000501',
      nombreBien: 'Pupitre Escolar',
      nombreCustodio: 'Víctor Hugo Morales'
    })
    await wrapper.vm.$nextTick()

    const texto = wrapper.text()
    expect(texto).toContain('Asignación Inicial')
    expect(texto).toContain('2026')
    expect(texto).toContain('Asignación inicial por Dotación Escolar — Acta ACTA-DOT-2026-0012')
    expect(texto).toContain('Aula 201 - Primaria')
    expect(texto).toContain('Lic. Jorge Condori UBM')
    expect(texto).toContain('Respaldo: ACTA-DOT-2026-0012')
    expect(texto).not.toContain('Funcionario Oficial')
  })

  it('para Rol 4 (Director Titular activo) que NO es el custodio nominal, habilita el selector de reubicacion, muestra aviso y envia idAmbiente al guardar', async () => {
    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 15,
      rol: 4,
      idUe: 2,
      idSieInfraestructura: 10,
      nombreColegio: 'U.E. Bolívar Tarde',
      esDirectorSaliente: false
    }

    inventarioService.gestionarActivoEnAula.mockResolvedValueOnce({
      idActivo: 77,
      idAmbiente: 2,
      nombreAmbiente: 'Aula 102',
      estadoFisico: 1,
      esOperativo: true,
      usuarioCustodio: 4,
      nombreCustodio: 'Director Mañana'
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

    const activoOtroCustodio = {
      idActivo: 77,
      codigoPatrimonial: '100000000000077',
      nombreBien: 'Proyector Multimedia',
      idAmbiente: 1,
      nombreAmbiente: 'Aula 101',
      estadoFisico: 1,
      esOperativo: true,
      usuarioCustodio: 4,
      nombreCustodio: 'Director Mañana'
    }

    wrapper.vm.abrirModalGestionAula(activoOtroCustodio)
    await wrapper.vm.$nextTick()

    // No debe aparecer el bloqueo legacy de "Solo el custodio actual"
    expect(wrapper.text()).toContain('Ambiente o Aula Asignada (Reubicación)')
    expect(wrapper.text()).not.toContain('Solo el custodio actual puede reubicar este activo')

    // Al cambiar de aula muestra el aviso discreto de aplicacion inmediata y notificacion
    wrapper.vm.formGestionAula.idAmbiente = 2
    wrapper.vm.formGestionAula.observacion = 'Traslado a Aula 102 para clase de ciencias'
    await wrapper.vm.$nextTick()

    expect(wrapper.text()).toContain(
      'El cambio de aula se aplicará de inmediato, quedará en el historial del activo y notificará a los demás directores de esta infraestructura.'
    )

    // Al guardar envia idAmbiente: 2 (no null) al endpoint PUT /gestion-aula
    await wrapper.vm.guardarGestionAula()
    expect(inventarioService.gestionarActivoEnAula).toHaveBeenCalledWith(
      77,
      expect.objectContaining({
        idAmbiente: 2,
        idUsuario: 15
      })
    )
  })

  it('muestra "Custodio titular" en la columna RÉGIMEN de InventarioView para un activo en aula compartida (sin "Directores Co-responsables")', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 15, rol: 4, idUe: 2, nombres: 'Lucía', apellidos: 'Mamani' }
    authStore.token = 'fake-jwt'

    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([
      {
        idActivo: 701,
        codigoPatrimonial: '100000000000701',
        nombreBien: 'Pupitre Unipersonal',
        categoria: 1,
        nombreCategoria: 'Mobiliario Escolar',
        idAmbiente: 1,
        nombreAmbiente: 'Aula 101',
        nombreEdificio: 'Edificio Prueba A',
        idSieInfraestructura: 10,
        idUe: null,
        esAmbienteCompartido: true,
        tipoUsoAmbiente: 2,
        usuarioCustodio: 15,
        nombreCustodio: 'Lucía Mamani',
        ciCustodio: '8888882',
        detalleCustodiaCompartida: 'Custodio titular: Lucía Mamani (Tarde Prueba A • CI: 8888882)',
        estadoFisico: 1,
        esOperativo: true,
        estadoLegal: 1,
        marcaBaja: false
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

    await flushPromises()

    const detalleRegimen = wrapper.get('[data-testid="detalle-regimen-custodio"]')
    expect(detalleRegimen.text()).toContain('Custodio titular: Lucía Mamani')
    expect(detalleRegimen.text()).toContain('Tarde Prueba A')
    expect(wrapper.text()).not.toContain('Directores Co-responsables')
  })

  it('en InventarioView el selector de Ambiente/Aula combina ambientes de la API y de activos, sincronizando con filtroRegimen', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Director', apellidos: 'Titular' }
    authStore.token = 'fake-jwt'

    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([
      {
        idActivo: 1,
        codigoPatrimonial: '100000000000001',
        nombreBien: 'Escritorio Dirección',
        idAmbiente: 101,
        nombreAmbiente: 'Dirección Mañana',
        idSieInfraestructura: 1,
        idUe: 10,
        nombreColegio: 'Colegio Copacabana',
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        usuarioCustodio: 4,
        estadoFisico: 1,
        esOperativo: true,
        marcaBaja: false
      },
      {
        idActivo: 2,
        codigoPatrimonial: '100000000000002',
        nombreBien: 'Pupitre Aula 101',
        idAmbiente: 102,
        nombreAmbiente: 'Aula 101',
        idSieInfraestructura: 1,
        idUe: null,
        tipoUsoAmbiente: 2,
        esAmbienteCompartido: true,
        usuarioCustodio: 4,
        estadoFisico: 1,
        esOperativo: true,
        marcaBaja: false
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

    await flushPromises()

    // 1. Sin filtro de regimen (null): se muestran tanto exclusivos como compartidos
    wrapper.vm.filtroRegimen = null
    await wrapper.vm.$nextTick()
    let opciones = wrapper.vm.opcionesAmbientes
    expect(opciones.length).toBeGreaterThanOrEqual(2)
    const optExcl = opciones.find(o => o.value === 101)
    const optComp = opciones.find(o => o.value === 102)
    expect(optExcl).toBeDefined()
    expect(optExcl.badge).toContain('EXCLUSIVO')
    expect(optComp).toBeDefined()
    expect(optComp.badge).toBe('COMPARTIDO')

    // 2. Filtro de regimen exclusivo: solo debe mostrar ambientes exclusivos
    wrapper.vm.filtroRegimen = 'exclusivo'
    await wrapper.vm.$nextTick()
    opciones = wrapper.vm.opcionesAmbientes
    expect(opciones.some(o => o.value === 101)).toBe(true)
    expect(opciones.some(o => o.value === 102)).toBe(false)

    // 3. Si un ambiente exclusivo estaba seleccionado y cambiamos a 'compartido', se resetea filtroAmbiente
    wrapper.vm.filtroAmbiente = 101
    await wrapper.vm.$nextTick()
    wrapper.vm.filtroRegimen = 'compartido'
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.filtroAmbiente).toBeNull()
    opciones = wrapper.vm.opcionesAmbientes
    expect(opciones.some(o => o.value === 101)).toBe(false)
    expect(opciones.some(o => o.value === 102)).toBe(true)
  })

  it('filtro reactivo Bien / Tipo de Bien: sincronización con categoría, restricción de tabla y reseteo automático', async () => {
    // Configurar catálogo oficial mockeado
    inventarioService.listarCatalogo.mockResolvedValue([
      { idCatalogo: 1, codigoClasificador: '43110-01', nombreBien: 'Pupitre Unipersonal Metálico', categoria: 1, marcaBaja: false },
      { idCatalogo: 3, codigoClasificador: '43110-02', nombreBien: 'Silla Escolar Ergonómica', categoria: 1, marcaBaja: false },
      { idCatalogo: 6, codigoClasificador: '43120-01', nombreBien: 'Computadora de Escritorio Completa', categoria: 2, marcaBaja: false }
    ])

    // Configurar activos en la tabla
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([
      {
        idActivo: 1,
        idCatalogo: 1,
        codigoClasificador: '43110-01',
        nombreBien: 'Pupitre Unipersonal Metálico',
        categoria: 1,
        idAmbiente: 1,
        idUe: 1,
        idSieInfraestructura: 1,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        marcaBaja: false,
        esOperativo: true
      },
      {
        idActivo: 2,
        idCatalogo: 3,
        codigoClasificador: '43110-02',
        nombreBien: 'Silla Escolar Ergonómica',
        categoria: 1,
        idAmbiente: 1,
        idUe: 1,
        idSieInfraestructura: 1,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        marcaBaja: false,
        esOperativo: true
      },
      {
        idActivo: 3,
        idCatalogo: 3,
        codigoClasificador: '43110-02',
        nombreBien: 'Silla Escolar Ergonómica',
        categoria: 1,
        idAmbiente: 1,
        idUe: 1,
        idSieInfraestructura: 1,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        marcaBaja: false,
        esOperativo: true
      },
      {
        idActivo: 4,
        idCatalogo: 6,
        codigoClasificador: '43120-01',
        nombreBien: 'Computadora de Escritorio Completa',
        categoria: 2,
        idAmbiente: 2,
        idUe: 1,
        idSieInfraestructura: 1,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        marcaBaja: false,
        esOperativo: true
      }
    ])

    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 4,
      nombres: 'Victor Hugo',
      apellidos: 'Morales',
      rol: 4,
      rolNombre: 'DIRECTOR',
      idUe: 1,
      nombreColegio: 'Copacabana Mañana'
    }
    authStore.token = 'fake-jwt'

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

    // 1. Sin filtro de bien, se muestran todos los activos (4 activos)
    expect(wrapper.vm.activosFiltrados).toHaveLength(4)
    expect(wrapper.vm.opcionesBienes.length).toBeGreaterThanOrEqual(3)

    // 2. Al seleccionar Silla Escolar Ergonómica (idCatalogo = 3), se muestran únicamente los activos de ese bien (2 sillas)
    wrapper.vm.filtroBien = 3
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.activosFiltrados).toHaveLength(2)
    expect(wrapper.vm.activosFiltrados.every(a => a.idCatalogo === 3)).toBe(true)

    // 3. Sincronización con Categoría: al seleccionar Categoría 1 (Mobiliario), opcionesBienes contiene Pupitre y Silla pero NO Computadora
    wrapper.vm.filtroCategoria = 1
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.opcionesBienes.some(b => b.value === 1)).toBe(true)
    expect(wrapper.vm.opcionesBienes.some(b => b.value === 3)).toBe(true)
    expect(wrapper.vm.opcionesBienes.some(b => b.value === 6)).toBe(false)
    expect(wrapper.vm.filtroBien).toBe(3) // Silla sigue seleccionada porque pertenece a Cat 1

    // 4. Al cambiar a Categoría 2 (Cómputo), la Silla ya no pertenece a las nuevas opciones, por lo que filtroBien se resetea automáticamente a null
    wrapper.vm.filtroCategoria = 2
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.filtroBien).toBeNull()
    expect(wrapper.vm.opcionesBienes.some(b => b.value === 6)).toBe(true)
    expect(wrapper.vm.opcionesBienes.some(b => b.value === 3)).toBe(false)

    // 5. Restablecer Filtros limpia filtroBien
    wrapper.vm.filtroBien = 6
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.filtroBien).toBe(6)
    wrapper.vm.limpiarFiltros()
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.filtroBien).toBeNull()
    expect(wrapper.vm.filtroCategoria).toBeNull()
  })

  it('renderiza activo dado de baja con custodio nulo como "Sin custodio (Dado de Baja)" para UBM sin null/undefined y oculta opción BAJA en Estado Patrimonial para Director', async () => {
    const activoBajaSinCustodio = {
      idActivo: 901,
      codigoPatrimonial: '100000000000901',
      nombreBien: 'Mesa Escolar Dada de Baja',
      idCatalogo: 1,
      categoria: 1,
      idAmbiente: 1,
      nombreAmbiente: 'Aula 101',
      idUe: 1,
      nombreUnidadEducativa: 'Copacabana Mañana',
      idSieInfraestructura: 1,
      nombreEdificio: 'Edificio Copacabana',
      tipoUsoAmbiente: 1,
      esAmbienteCompartido: false,
      estadoFisico: 4,
      esOperativo: false,
      estadoLegal: 4,
      marcaBaja: true,
      usuarioCustodio: null,
      nombreCustodio: null,
      ciCustodio: null,
      cargoCustodio: null
    }

    inventarioService.listarTodosActivos.mockResolvedValue([activoBajaSinCustodio])
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([])

    const authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 1,
      nombres: 'Admin',
      apellidos: 'UBM',
      rol: 1,
      rolNombre: 'ADMIN_UBM'
    }
    authStore.token = 'fake-jwt-ubm'

    const wrapperUbm = mount(InventarioView, {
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

    const etiquetaCustodio = wrapperUbm.get('[data-testid="etiqueta-custodio-activo"]')
    expect(etiquetaCustodio.text()).toContain('Sin custodio (Dado de Baja)')
    expect(etiquetaCustodio.text()).not.toContain('null')
    expect(etiquetaCustodio.text()).not.toContain('undefined')

    // UBM tiene la opción BAJA disponible y filtrable
    expect(wrapperUbm.vm.opcionesEstadoPatrimonial.some(o => o.value === 'BAJA')).toBe(true)
    wrapperUbm.vm.filtroEstadoPatrimonial = 'BAJA'
    await wrapperUbm.vm.$nextTick()
    expect(wrapperUbm.vm.activosFiltrados).toHaveLength(1)
    expect(wrapperUbm.vm.activosFiltrados[0].idActivo).toBe(901)

    // Para Director (Rol 4), la opción BAJA no aparece en Estado Patrimonial
    authStore.usuario = {
      idUsuario: 4,
      nombres: 'Victor',
      apellidos: 'Morales',
      rol: 4,
      rolNombre: 'DIRECTOR',
      idUe: 1
    }
    await wrapperUbm.vm.$nextTick()
    expect(wrapperUbm.vm.opcionesEstadoPatrimonial.some(o => o.value === 'BAJA')).toBe(false)
  })
})
