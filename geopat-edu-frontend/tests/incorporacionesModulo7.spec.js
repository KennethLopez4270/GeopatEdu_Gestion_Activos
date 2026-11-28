import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import router from '@/router/index.js'
import DeclaracionAltasView from '@/views/inventario/DeclaracionAltasView.vue'
import BandejaIncorporacionesView from '@/views/inventario/BandejaIncorporacionesView.vue'
import InventarioView from '@/views/inventario/InventarioView.vue'
import inventarioService from '@/services/inventarioService'
import trazabilidadService from '@/services/trazabilidadService'
import documentoAdjuntoService from '@/services/documentoAdjuntoService'
import { notifyAdvertencia, notifyError } from '@/utils/notify'

vi.mock('@/services/documentoAdjuntoService', () => ({
  default: {
    listarAdjuntos: vi.fn().mockResolvedValue([]),
    subirAdjunto: vi.fn().mockResolvedValue({}),
    subirAdjuntosMultiples: vi.fn().mockResolvedValue([]),
    descargarAdjunto: vi.fn().mockResolvedValue(new Blob(['%PDF-1.4'])),
    eliminarAdjunto: vi.fn().mockResolvedValue()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  default: {
    listarTodosActivos: vi.fn().mockResolvedValue([]),
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([]),
    listarCatalogo: vi.fn().mockResolvedValue([
      { idCatalogo: 10, codigoClasificador: '43110', nombreBien: 'Pupitre Escolar', categoria: 1 }
    ]),
    listarIncorporaciones: vi.fn().mockResolvedValue([
      {
        idSolicitudInc: 11,
        idUe: 1,
        nombreColegio: 'U.E. Simón Bolívar',
        usuarioDirector: 4,
        origenIncorporacion: 2,
        estadoTramite: 1,
        fechaRegistro: '2026-11-20T10:00:00',
        observacion: '',
        detalles: [
          {
            idDetalleInc: 101,
            idCatalogo: 10,
            nombreBien: 'Pupitre Escolar',
            estadoFisico: 1,
            costoAdquisicion: 350
          }
        ]
      },
      {
        idSolicitudInc: 12,
        idUe: 1,
        nombreColegio: 'U.E. Simón Bolívar',
        usuarioDirector: 4,
        origenIncorporacion: 3,
        estadoTramite: 2,
        fechaRegistro: '2026-11-21T10:00:00',
        observacion: 'Aprobada conforme',
        detalles: [
          {
            idDetalleInc: 102,
            idCatalogo: 10,
            nombreBien: 'Pupitre Escolar',
            estadoFisico: 1,
            costoAdquisicion: 400
          }
        ]
      }
    ]),
    listarIncorporacionesPorUnidadEducativa: vi.fn().mockResolvedValue([
      {
        idSolicitudInc: 12,
        idUe: 1,
        nombreColegio: 'U.E. Simón Bolívar',
        usuarioDirector: 4,
        origenIncorporacion: 2,
        estadoTramite: 2,
        fechaRegistro: '2026-11-21T10:00:00',
        observacion: 'Aprobada',
        detalles: [{ idDetalleInc: 102, nombreBien: 'Pupitre Escolar' }]
      }
    ]),
    listarIncorporacionesPorUsuario: vi.fn().mockResolvedValue([]),
    crearSolicitudIncorporacion: vi.fn().mockResolvedValue({
      idSolicitudInc: 99,
      estadoTramite: 1,
      detalles: []
    }),
    evaluarSolicitudIncorporacion: vi.fn().mockResolvedValue({ idSolicitudInc: 11, estadoTramite: 3 }),
    descargarDocumentoRespaldoIncorporacion: vi.fn().mockResolvedValue(new Blob(['%PDF-1.4'])),
    descargarActaOficialPdf: vi.fn().mockResolvedValue(new Blob(['%PDF-1.4']))
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn().mockResolvedValue([]),
    listarTodasUnidades: vi.fn().mockResolvedValue([
      { idUe: 1, idSieInfraestructura: 1, nombreColegio: 'U.E. Simón Bolívar', codigoSieAcademico: '80730001' }
    ]),
    listarAmbientes: vi.fn().mockResolvedValue([]),
    listarAmbientesPorUnidad: vi.fn().mockResolvedValue([]),
    listarAmbientesVisiblesPorUnidadEducativa: vi.fn().mockResolvedValue([
      { idAmbiente: 1, nombreAmbiente: 'Aula 101', tipoUso: 1 }
    ]),
    listarAmbientesPorEdificio: vi.fn().mockResolvedValue([
      { idAmbiente: 1, nombreAmbiente: 'Aula 101', tipoUso: 1 }
    ])
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn().mockResolvedValue(null),
    listarHistorialPorActivo: vi.fn().mockResolvedValue([])
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn(),
  confirmar: vi.fn().mockResolvedValue(true),
  toast: vi.fn()
}))

const commonStubs = {
  SearchableSelect: true,
  Code128Barcode: true,
  BarcodeCameraScannerModal: true,
  MultiDocumentoAdjuntos: {
    template: '<div data-testid="stub-multi-adjuntos"></div>',
    methods: { subirPendientes: vi.fn().mockResolvedValue([]) }
  }
}

describe('Módulo 7 - Donaciones e Incorporaciones (Frontend)', () => {
  let pinia

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
  })

  it('DeclaracionAltasView: exige foto obligatoria, valida tamaño <= 5 MB y conserva donante + fechaActa en observacion', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 1, nombreColegio: 'U.E. Simón Bolívar' }

    const wrapper = mount(DeclaracionAltasView, {
      global: { plugins: [pinia, router], stubs: commonStubs }
    })
    await flushPromises()

    // Sin foto -> botón "+ Añadir Activo al Acta" bloqueado (esItemValido = false)
    wrapper.vm.formItem.nombreBien = 'Mesa Hexagonal'
    wrapper.vm.formItem.idAmbiente = 1
    wrapper.vm.formItem.costoAdquisicion = 450
    wrapper.vm.formItem.evidenciaFoto = null
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.esItemValido).toBe(false)

    // Foto mayor a 5 MB -> rechazada con notifyError
    const bigFile = new File([new Uint8Array(6 * 1024 * 1024)], 'grande.jpg', { type: 'image/jpeg' })
    wrapper.vm.onFotoItemSeleccionada({ target: { files: [bigFile], value: 'grande.jpg' } })
    expect(notifyError).toHaveBeenCalled()
    expect(wrapper.vm.formItem.evidenciaFoto).toBeNull()

    // Con foto válida -> esItemValido = true y enviar conserva entidadDonante + fechaActa junto con observacion
    wrapper.vm.formItem.evidenciaFoto = 'data:image/jpeg;base64,/9j/4AAQ'
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.esItemValido).toBe(true)

    wrapper.vm.agregarItemAlActa()
    wrapper.vm.formCabecera.entidadDonante = 'Fundación Suyana'
    wrapper.vm.formCabecera.fechaActa = '2026-10-15'
    wrapper.vm.formCabecera.observacion = 'Entrega en acto oficial'
    wrapper.vm.archivoPdf = new File(['%PDF-1.4'], 'acta.pdf', { type: 'application/pdf' })
    wrapper.vm.base64Pdf = 'JVBERi0xLjQ='

    await wrapper.vm.enviarDeclaracionFinal()
    await flushPromises()

    expect(inventarioService.crearSolicitudIncorporacion).toHaveBeenCalledTimes(1)
    const payload = inventarioService.crearSolicitudIncorporacion.mock.calls[0][0]
    expect(payload.observacion).toContain('Fundación Suyana')
    expect(payload.observacion).toContain('2026-10-15')
    expect(payload.observacion).toContain('Entrega en acto oficial')

    // En historial (ya cambió automáticamente), solicitud aprobada muestra botón Acta Oficial GAMLP (PDF)
    const btnActa = wrapper.find('[data-testid="btn-acta-oficial-incorporacion"]')
    expect(btnActa.exists()).toBe(true)
    await btnActa.trigger('click')
    await flushPromises()
    expect(inventarioService.descargarActaOficialPdf).toHaveBeenCalledWith(12, 'Acta_Oficial_Incorporacion_12.pdf')
  })

  it('BandejaIncorporacionesView: exige motivo obligatorio al rechazar y muestra botón Acta Oficial GAMLP (PDF) en aprobadas', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    const wrapper = mount(BandejaIncorporacionesView, {
      global: { plugins: [pinia, router], stubs: commonStubs }
    })
    await flushPromises()

    // Botón Acta Oficial presente para trámite aprobado #12
    const btnActa = wrapper.find('[data-testid="btn-acta-oficial-incorporacion"]')
    expect(btnActa.exists()).toBe(true)
    await btnActa.trigger('click')
    await flushPromises()
    expect(inventarioService.descargarActaOficialPdf).toHaveBeenCalledWith(12, 'Acta_Oficial_Incorporacion_12.pdf')

    // Abrir modal de evaluación del trámite pendiente #11 e intentar rechazar sin motivo
    const botonesEval = wrapper.findAll('[data-testid="btn-abrir-evaluacion"]')
    await botonesEval[0].trigger('click')
    await wrapper.vm.$nextTick()

    wrapper.vm.formEval.observacion = '   '
    await wrapper.find('[data-testid="btn-rechazar-incorporacion"]').trigger('click')
    await flushPromises()

    expect(notifyAdvertencia).toHaveBeenCalled()
    expect(inventarioService.evaluarSolicitudIncorporacion).not.toHaveBeenCalled()
  })

  it('InventarioView: etiqueta documento sellado ACTA-INC-* como "Acta de Incorporación / Donación"', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1 }

    trazabilidadService.listarHistorialPorActivo.mockResolvedValueOnce([
      {
        idMovimiento: 901,
        tipoMovimiento: 1,
        nombreTipoMovimiento: 'Asignación Inicial de Custodia',
        nroResolucionRespaldo: 'ACTA-INC-2026-0012',
        tieneDocumentoSellado: true,
        fechaHoraMovimiento: '2026-11-26T12:00:00'
      }
    ])

    const wrapper = mount(InventarioView, {
      global: { plugins: [pinia, router], stubs: commonStubs }
    })
    await flushPromises()

    await wrapper.vm.verFichaTecnica({
      idActivo: 77,
      codigoPatrimonial: '100000000000771',
      nombreBien: 'Pupitre Donado'
    })
    await flushPromises()

    const btnDoc = wrapper.find('[data-testid="btn-documento-sellado-historial"]')
    expect(btnDoc.exists()).toBe(true)
    expect(btnDoc.text()).toContain('Acta de Incorporación / Donación')
  })

  it('DeclaracionAltasView: en Mis Trámites muestra Ver Documentos (N) y al abrirlo lista todos los adjuntos con descarga individual', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 1, nombreColegio: 'U.E. Simón Bolívar' }

    inventarioService.listarIncorporacionesPorUnidadEducativa.mockResolvedValueOnce([
      {
        idSolicitudInc: 12,
        idUe: 1,
        nombreColegio: 'U.E. Simón Bolívar',
        usuarioDirector: 4,
        origenIncorporacion: 2,
        estadoTramite: 2,
        tieneDocumentoActa: true,
        totalDocumentosAdjuntos: 2,
        fechaRegistro: '2026-11-21T10:00:00',
        observacion: 'Aprobada',
        detalles: [{ idDetalleInc: 102, nombreBien: 'Pupitre Escolar' }]
      }
    ])

    documentoAdjuntoService.listarAdjuntos.mockResolvedValueOnce([
      {
        idAdjunto: 1001,
        idSolicitudInc: 12,
        tipoDocumento: 'ACTA_DONACION',
        nombreArchivo: 'acta_donacion.pdf',
        contentType: 'application/pdf',
        tamanoBytes: 120400,
        nombreUsuarioSubida: 'Lic. Director Bolívar',
        esLegado: false
      },
      {
        idAdjunto: 1002,
        idSolicitudInc: 12,
        tipoDocumento: 'Fotografía de Evidencia',
        nombreArchivo: 'evidencia_entrega.jpg',
        contentType: 'image/jpeg',
        tamanoBytes: 85200,
        nombreUsuarioSubida: 'Lic. Director Bolívar',
        esLegado: false
      }
    ])

    const wrapper = mount(DeclaracionAltasView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          BasePagination: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })
    await flushPromises()

    wrapper.vm.modoVista = 'historial'
    await wrapper.vm.$nextTick()

    const btnDocs = wrapper.find('[data-testid="btn-ver-documentos-incorporacion"]')
    expect(btnDocs.exists()).toBe(true)
    expect(btnDocs.text()).toContain('Ver Documentos (2)')
    expect(wrapper.text()).not.toContain('Respaldo PDF')

    await btnDocs.trigger('click')
    await flushPromises()

    const modal = wrapper.find('[data-testid="modal-documentos-incorporacion"]')
    expect(modal.exists()).toBe(true)
    expect(modal.text()).toContain('acta_donacion.pdf')
    expect(modal.text()).toContain('evidencia_entrega.jpg')
    expect(modal.text()).toContain('Fotografía de Evidencia')

    const btnsDescarga = modal.findAll('[data-testid="btn-descargar-adjunto"]')
    expect(btnsDescarga.length).toBe(2)
    await btnsDescarga[1].trigger('click')
    await flushPromises()

    expect(documentoAdjuntoService.descargarAdjunto).toHaveBeenCalledWith(
      'incorporaciones',
      12,
      expect.objectContaining({ idAdjunto: 1002, nombreArchivo: 'evidencia_entrega.jpg' })
    )
  })

  it('BandejaIncorporacionesView: con adjuntos múltiples NO renderiza la caja duplicada "Ver PDF del Acta" y muestra todos los archivos en una sola lista', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    documentoAdjuntoService.listarAdjuntos.mockResolvedValueOnce([
      {
        idAdjunto: 2001,
        idSolicitudInc: 11,
        tipoDocumento: 'ACTA_DONACION',
        nombreArchivo: 'acta_notariada.pdf',
        contentType: 'application/pdf',
        tamanoBytes: 245000,
        nombreUsuarioSubida: 'Lic. Director Bolívar',
        esLegado: false
      },
      {
        idAdjunto: 2002,
        idSolicitudInc: 11,
        tipoDocumento: 'Fotografía de Evidencia',
        nombreArchivo: 'foto_bienes.jpg',
        contentType: 'image/jpeg',
        tamanoBytes: 98000,
        nombreUsuarioSubida: 'Lic. Director Bolívar',
        esLegado: false
      }
    ])

    const wrapper = mount(BandejaIncorporacionesView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true,
          BasePagination: true,
          Code128Barcode: true,
          BarcodeCameraScannerModal: true
        }
      }
    })
    await flushPromises()

    const botonesEval = wrapper.findAll('[data-testid="btn-abrir-evaluacion"]')
    await botonesEval[0].trigger('click')
    await flushPromises()

    // No debe existir la caja duplicada "Ver PDF del Acta"
    expect(wrapper.find('[data-testid="bloque-acta-legada-fallback"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Ver PDF del Acta')

    // Todos los archivos aparecen en una sola lista unificada con contador 2 / 10
    expect(wrapper.text()).toContain('2 / 10 archivo(s)')
    expect(wrapper.text()).toContain('acta_notariada.pdf')
    expect(wrapper.text()).toContain('foto_bienes.jpg')
    expect(wrapper.findAll('[data-testid="btn-descargar-adjunto"]').length).toBe(2)
  })
})
