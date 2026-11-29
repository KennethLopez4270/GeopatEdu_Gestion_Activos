import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

const mockListarTransferencias = vi.fn()
const mockCrearTransferencia = vi.fn()
const mockDescargarActaPdf = vi.fn()
const mockSubirActaFirmada = vi.fn()
const mockDescargarActaFirmada = vi.fn()
const mockValidarRespaldoUbm = vi.fn()
const mockListarTodasUnidades = vi.fn()
const mockListarAmbientesPorUnidad = vi.fn()
const mockListarActivosPorUe = vi.fn()

vi.mock('vue-router', () => ({
  useRoute: () => ({ query: {} }),
  useRouter: () => ({ push: vi.fn() })
}))

vi.mock('@/services/transferenciaCustodiaService', () => ({
  default: {
    listarTransferencias: (...args) => mockListarTransferencias(...args),
    crearTransferencia: (...args) => mockCrearTransferencia(...args),
    descargarActaPdf: (...args) => mockDescargarActaPdf(...args),
    subirActaFirmada: (...args) => mockSubirActaFirmada(...args),
    descargarActaFirmada: (...args) => mockDescargarActaFirmada(...args),
    validarRespaldoUbm: (...args) => mockValidarRespaldoUbm(...args),
    obtenerDetalle: vi.fn()
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarRelevos: vi.fn().mockResolvedValue([]),
    listarMonitoreoPlazosRelevo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: {
    listarActivosPorUnidadEducativa: (...args) => mockListarActivosPorUe(...args),
    listarActivosParaDirector: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: (...args) => mockListarTodasUnidades(...args),
    listarAmbientesPorUnidad: (...args) => mockListarAmbientesPorUnidad(...args)
  }
}))

vi.mock('@/services/inspeccionPerimetralService', () => ({
  default: {
    obtenerResumenUe: vi.fn().mockResolvedValue(null)
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyError: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true)
}))

import RelevoCustodiaView from '@/views/trazabilidad/RelevoCustodiaView.vue'

async function seleccionarEnSearchable(wrapper, testId, textoOpcion) {
  const cont = wrapper.get(`[data-testid="${testId}"]`)
  await cont.find('.cursor-pointer').trigger('click')
  await flushPromises()
  const btn = cont.findAll('button').find(b => b.text().includes(textoOpcion))
  if (!btn) {
    throw new Error(`Opción "${textoOpcion}" no encontrada en SearchableSelect[data-testid="${testId}"]`)
  }
  await btn.trigger('click')
  await flushPromises()
}

describe('transferenciaCustodia.spec.js - Pestaña Transferencias entre U.E. en RelevoCustodiaView', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
    authStore = useAuthStore()
  })

  it('UBM (Rol 1) ve Pestaña Transferencias entre U.E., botón crear, modal con scroll/footer fijo y selección múltiple', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarTransferencias.mockResolvedValue([])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana', usuarioDirectorTitularActual: 4, nombreDirectorTitularActual: 'Víctor Morales' },
      { idUe: 20, nombreColegio: 'U.E. Bolívar Tarde', usuarioDirectorTitularActual: 7, nombreDirectorTitularActual: 'Carlos Quispe' }
    ])
    mockListarActivosPorUe.mockResolvedValue([
      { idActivo: 1001, codigoPatrimonial: '100000000000017', nombreBien: 'Pupitre Escolar', nombreAmbiente: 'Aula 1ro A', nombreCategoria: 'Mobiliario Escolar', estadoFisico: 1, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1002, codigoPatrimonial: '100000000000025', nombreBien: 'Silla Metálica', nombreAmbiente: 'Aula 2do B', nombreCategoria: 'Mobiliario Escolar', estadoFisico: 2, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1003, codigoPatrimonial: '100000000000033', nombreBien: 'Mesa Congelada', nombreAmbiente: 'Aula 1ro A', nombreCategoria: 'Mobiliario Escolar', estadoFisico: 4, estadoLegal: 3, marcaBaja: false }
    ])
    mockListarAmbientesPorUnidad.mockResolvedValue([
      { idAmbiente: 201, nombreAmbiente: 'Aula 3ro B' }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: { stubs: { BarcodeCameraScannerModal: true } }
    })
    await flushPromises()

    const tabBtn = wrapper.find('[data-testid="tab-transferencias-ue"]')
    expect(tabBtn.exists()).toBe(true)
    await tabBtn.trigger('click')
    await flushPromises()

    const btnNueva = wrapper.find('[data-testid="btn-nueva-transferencia"]')
    expect(btnNueva.exists()).toBe(true)
    await btnNueva.trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-nueva-transferencia"]')
    expect(modal.exists()).toBe(true)
    expect(modal.html()).toContain('overflow-y-auto')
    expect(wrapper.find('[data-testid="footer-modal-nueva-transferencia"]').exists()).toBe(true)

    // Seleccionar U.E. origen y verificar nombre real del director + filtrado de activos elegibles
    await seleccionarEnSearchable(wrapper, 'select-ue-origen', 'U.E. Copacabana')

    expect(modal.text()).toContain('Víctor Morales')
    expect(modal.text()).not.toContain('Titular #')

    const checkboxes = modal.findAll('input[type="checkbox"]')
    expect(checkboxes.length).toBe(2)

    await checkboxes[0].setValue(true)
    await checkboxes[1].setValue(true)
    await flushPromises()

    expect(wrapper.get('[data-testid="contador-activos-seleccionados"]').text()).toContain('2 bienes seleccionados')
  })

  it('escaneo de código de 15 dígitos + Enter agrega el bien, detecta duplicados y alerta si no existe', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarTransferencias.mockResolvedValue([])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana', usuarioDirectorTitularActual: 4, nombreDirectorTitularActual: 'Víctor Morales' }
    ])
    mockListarActivosPorUe.mockResolvedValue([
      { idActivo: 1001, codigoPatrimonial: '100000000000017', nombreBien: 'Pupitre Escolar', nombreAmbiente: 'Aula 1ro A', nombreCategoria: 'Mobiliario Escolar', estadoFisico: 1, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1002, codigoPatrimonial: '100000000000025', nombreBien: 'Proyector Multimedia', nombreAmbiente: 'Laboratorio', nombreCategoria: 'Equipos de Computación', estadoFisico: 2, estadoLegal: 1, marcaBaja: false }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: { stubs: { BarcodeCameraScannerModal: true } }
    })
    await flushPromises()

    await wrapper.get('[data-testid="tab-transferencias-ue"]').trigger('click')
    await flushPromises()
    await wrapper.get('[data-testid="btn-nueva-transferencia"]').trigger('click')
    await flushPromises()

    await seleccionarEnSearchable(wrapper, 'select-ue-origen', 'U.E. Copacabana')

    // 1. Escaneo válido con Enter
    const inputEscaneo = wrapper.get('[data-testid="input-escaneo-transferencia"]')
    await inputEscaneo.setValue('100000000000017')
    await inputEscaneo.trigger('keydown.enter')
    await flushPromises()

    expect(wrapper.get('[data-testid="contador-activos-seleccionados"]').text()).toContain('1 bienes seleccionados')
    expect(wrapper.get('[data-testid="aviso-escaneo-transferencia"]').text()).toContain('Agregado a la lista: 100000000000017 — Pupitre Escolar')

    // 2. Re-escaneo del mismo código -> aviso azul ya seleccionado
    await inputEscaneo.setValue('100000000000017')
    await inputEscaneo.trigger('keydown.enter')
    await flushPromises()

    expect(wrapper.get('[data-testid="contador-activos-seleccionados"]').text()).toContain('1 bienes seleccionados')
    expect(wrapper.get('[data-testid="aviso-escaneo-transferencia"]').text()).toContain('ya se encuentra seleccionado')

    // 3. Código inexistente en esa U.E. -> aviso ámbar
    await inputEscaneo.setValue('999999999999999')
    await inputEscaneo.trigger('keydown.enter')
    await flushPromises()

    expect(wrapper.get('[data-testid="aviso-escaneo-transferencia"]').text()).toContain('no pertenece a un bien elegible de la U.E. de origen seleccionada')
  })

  it('filtra por Ambiente, Categoría y Estado Físico y permite Seleccionar visibles, Solo seleccionados y Limpiar selección', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarTransferencias.mockResolvedValue([])
    mockListarTodasUnidades.mockResolvedValue([
      { idUe: 10, nombreColegio: 'U.E. Copacabana', usuarioDirectorTitularActual: 4, nombreDirectorTitularActual: 'Víctor Morales' }
    ])
    mockListarActivosPorUe.mockResolvedValue([
      { idActivo: 1001, codigoPatrimonial: '100000000000017', nombreBien: 'Pupitre Escolar', nombreAmbiente: 'Aula 1ro A', nombreCategoria: 'Mobiliario Escolar', estadoFisico: 1, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1002, codigoPatrimonial: '100000000000025', nombreBien: 'Proyector Multimedia', nombreAmbiente: 'Laboratorio', nombreCategoria: 'Equipos de Computación', estadoFisico: 2, estadoLegal: 1, marcaBaja: false },
      { idActivo: 1003, codigoPatrimonial: '100000000000033', nombreBien: 'Silla Escolar', nombreAmbiente: 'Aula 1ro A', nombreCategoria: 'Mobiliario Escolar', estadoFisico: 3, estadoLegal: 1, marcaBaja: false }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: { stubs: { BarcodeCameraScannerModal: true } }
    })
    await flushPromises()

    await wrapper.get('[data-testid="tab-transferencias-ue"]').trigger('click')
    await flushPromises()
    await wrapper.get('[data-testid="btn-nueva-transferencia"]').trigger('click')
    await flushPromises()

    await seleccionarEnSearchable(wrapper, 'select-ue-origen', 'U.E. Copacabana')

    // Filtrar por Ambiente = Aula 1ro A + Categoría = Mobiliario Escolar + Estado = Bueno (1) -> solo 1 visible
    await seleccionarEnSearchable(wrapper, 'filtro-ambiente-modal', 'Aula 1ro A')
    await seleccionarEnSearchable(wrapper, 'filtro-categoria-modal', 'Mobiliario Escolar')
    await wrapper.get('[data-testid="filtro-estado-modal"]').setValue('1')
    await flushPromises()

    expect(wrapper.get('[data-testid="resumen-checklist-modal"]').text()).toContain('Mostrando 1 de 3 bienes elegibles')

    // Seleccionar visibles (1)
    await wrapper.get('[data-testid="btn-seleccionar-visibles"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-testid="contador-activos-seleccionados"]').text()).toContain('1 bienes seleccionados')

    // Limpiar filtros y activar Solo seleccionados -> muestra solo el 1 seleccionado
    await wrapper.get('[data-testid="btn-limpiar-filtros-modal"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-testid="resumen-checklist-modal"]').text()).toContain('Mostrando 3 de 3 bienes elegibles')

    await wrapper.get('[data-testid="btn-solo-seleccionados-modal"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-testid="resumen-checklist-modal"]').text()).toContain('Mostrando 1 de 3 bienes elegibles')

    // Limpiar selección -> contador vuelve a 0
    await wrapper.get('[data-testid="btn-limpiar-seleccion"]').trigger('click')
    await flushPromises()
    expect(wrapper.get('[data-testid="contador-activos-seleccionados"]').text()).toContain('0 bienes seleccionados')
  })

  it('Director (Rol 4) ve sus transferencias con Descargar Acta y Subir Acta Firmada, SIN botón de crear', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 7, rol: 4, idUe: 20, nombres: 'Carlos', apellidos: 'Quispe' }

    mockListarTransferencias.mockResolvedValue([
      {
        idTransferencia: 50,
        codigoActa: 'TRF-2026-0001',
        fechaCreacion: '2026-11-24T16:00:00',
        nombreUeOrigen: 'U.E. Copacabana',
        nombreUeDestino: 'U.E. Bolívar Tarde',
        nombreAmbienteDestino: 'Aula 3ro B',
        motivo: 'Redistribución de mobiliario',
        totalActivos: 2,
        estadoActa: 'PENDIENTE_FIRMA',
        rolMiUe: 'DESTINO',
        activos: []
      }
    ])

    const wrapper = mount(RelevoCustodiaView)
    await flushPromises()

    await wrapper.get('[data-testid="tab-transferencias-ue"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="btn-nueva-transferencia"]').exists()).toBe(false)
    expect(wrapper.get('[data-testid="tabla-transferencias-ue"]').text()).toContain('TRF-2026-0001')
    expect(wrapper.get('[data-testid="tabla-transferencias-ue"]').text()).toContain('Recibido')
    expect(wrapper.find('[data-testid="btn-descargar-acta-pdf"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-subir-acta-firmada"]').exists()).toBe(true)
  })

  it('DME (Rol 3) SÍ ve la pestaña Transferencias entre U.E. en modo solo consulta, y Rol 2 histórico NO la ve', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'Director', apellidos: 'DME' }

    const wrapperDme = mount(RelevoCustodiaView)
    await flushPromises()
    expect(wrapperDme.find('[data-testid="tab-transferencias-ue"]').exists()).toBe(true)

    authStore.usuario = { idUsuario: 2, rol: 2, nombres: 'Inspector', apellidos: 'Histórico' }
    const wrapperRol2 = mount(RelevoCustodiaView)
    await flushPromises()
    expect(wrapperRol2.find('[data-testid="tab-transferencias-ue"]').exists()).toBe(false)
  })

  it('UBM (Rol 1) en transferencia con PENDIENTE_REVISION_UBM ve botón Revisar y Aprobar, modal en 2 pasos sin file input, y puede Aprobar u Observar con motivo', async () => {
    authStore.token = 'mock-token'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarTransferencias.mockResolvedValue([
      {
        idTransferencia: 60,
        codigoActa: 'TRF-2026-0060',
        fechaCreacion: '2026-11-28T10:00:00',
        nombreUeOrigen: 'U.E. Copacabana',
        nombreUeDestino: 'U.E. Bolívar Tarde',
        nombreAmbienteDestino: 'Laboratorio de Física',
        motivo: 'Equipamiento de laboratorio',
        totalActivos: 3,
        estadoActa: 'PENDIENTE_REVISION_UBM',
        estadoDocumentalCodigo: 'PENDIENTE_REVISION_UBM',
        estadoDocumentalEtiqueta: 'Pendiente Revisión UBM',
        tieneActaFirmada: true,
        nombreArchivoPdf: 'acta_firmada_dir.pdf',
        idUsuarioSubioActa: 4,
        nombreUsuarioSubioActa: 'Víctor Morales (Director)',
        fechaSubidaActa: '2026-11-28T11:30:00',
        activos: []
      }
    ])
    mockValidarRespaldoUbm.mockResolvedValue({
      idTransferencia: 60,
      codigoActa: 'TRF-2026-0060',
      estadoActa: 'RESPALDADA'
    })

    const wrapper = mount(RelevoCustodiaView)
    await flushPromises()

    await wrapper.get('[data-testid="tab-transferencias-ue"]').trigger('click')
    await flushPromises()

    // 1. Verificación de KPI de pendientes de revisión
    expect(wrapper.get('[data-testid="kpi-pendientes-revision"]').text()).toBe('1')

    // 2. Columna Estado Documental con badge azul y detalle
    const fila = wrapper.get('[data-testid="tabla-transferencias-ue"]')
    expect(fila.text()).toContain('Pendiente Revisión UBM')
    expect(fila.text()).toContain('Subido por Víctor Morales (Director)')
    expect(fila.text()).toContain('Esperando visto bueno UBM')

    // 3. Botón "Revisar y Aprobar" visible para UBM
    const btnRevisar = wrapper.get('[data-testid="btn-revisar-transferencia"]')
    expect(btnRevisar.exists()).toBe(true)

    // 4. Abrir modal de revisión
    await btnRevisar.trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-revision-ubm"]')
    expect(modal.exists()).toBe(true)

    // Confirmar que el modal NO tiene inputs de tipo file (sin cargador)
    expect(modal.find('input[type="file"]').exists()).toBe(false)

    // Paso 1: Botón para inspeccionar el documento
    const btnVerDoc = modal.get('[data-testid="btn-modal-ver-acta-firmada"]')
    expect(btnVerDoc.exists()).toBe(true)
    await btnVerDoc.trigger('click')
    expect(mockDescargarActaFirmada).toHaveBeenCalledWith(60, 'acta_firmada_dir.pdf')

    // Paso 2: Flujo de observación con motivo obligatorio
    await modal.get('[data-testid="btn-modal-desplegar-observar"]').trigger('click')
    await flushPromises()

    const textarea = modal.get('[data-testid="textarea-motivo-observacion"]')
    const btnConfirmarObs = modal.get('[data-testid="btn-modal-confirmar-observacion"]')
    expect(btnConfirmarObs.attributes('disabled')).toBeDefined()

    await textarea.setValue('Falta firma del Director Destino')
    await flushPromises()
    expect(btnConfirmarObs.attributes('disabled')).toBeUndefined()

    await btnConfirmarObs.trigger('click')
    await flushPromises()
    expect(mockValidarRespaldoUbm).toHaveBeenCalledWith(60, {
      decision: 'OBSERVAR',
      observacion: 'Falta firma del Director Destino'
    })

    // 5. Flujo de aprobación directa sin subir PDF
    await btnRevisar.trigger('click')
    await flushPromises()
    await wrapper.get('[data-testid="btn-modal-aprobar-respaldo"]').trigger('click')
    await flushPromises()
    expect(mockValidarRespaldoUbm).toHaveBeenCalledWith(60, {
      decision: 'APROBAR'
    })
  })
})
