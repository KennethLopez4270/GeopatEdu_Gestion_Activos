import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

const mockListarAdjuntos = vi.fn()
const mockSubirAdjunto = vi.fn()
const mockSubirAdjuntosMultiples = vi.fn()
const mockEliminarAdjunto = vi.fn()
const mockListarBajas = vi.fn()
const mockReportarDano = vi.fn()
const mockVistoBuenoDirector = vi.fn()
const mockResolverBajaUbm = vi.fn()
const mockDescargarActaOficialBajaPdf = vi.fn()
const mockDescargarInformeBajasDeterioroPdf = vi.fn()
const mockSubirActaBajaDirector = vi.fn()
const mockFinalizarBajaContrafirmaUbm = vi.fn()
const mockDescargarActaSelladaBaja = vi.fn()
const mockNotifyAdvertencia = vi.fn()
const mockNotifyExito = vi.fn()
const mockNotifyError = vi.fn()

vi.mock('@/services/documentoAdjuntoService', () => ({
  default: {
    listarAdjuntos: (...args) => mockListarAdjuntos(...args),
    subirAdjunto: (...args) => mockSubirAdjunto(...args),
    subirAdjuntosMultiples: (...args) => mockSubirAdjuntosMultiples(...args),
    descargarAdjunto: vi.fn(),
    eliminarAdjunto: (...args) => mockEliminarAdjunto(...args)
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarBajas: (...args) => mockListarBajas(...args),
    reportarDano: (...args) => mockReportarDano(...args),
    vistoBuenoDirector: (...args) => mockVistoBuenoDirector(...args),
    resolverBajaUbm: (...args) => mockResolverBajaUbm(...args),
    descargarActaOficialBajaPdf: (...args) => mockDescargarActaOficialBajaPdf(...args),
    descargarInformeBajasDeterioroPdf: (...args) => mockDescargarInformeBajasDeterioroPdf(...args),
    subirActaBajaDirector: (...args) => mockSubirActaBajaDirector(...args),
    finalizarBajaContrafirmaUbm: (...args) => mockFinalizarBajaContrafirmaUbm(...args),
    descargarActaSelladaBaja: (...args) => mockDescargarActaSelladaBaja(...args),
    descargarExpedientePdf: vi.fn(),
    descargarDocumentoSelladoMovimiento: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  infraestructuraService: {
    listarTodasUnidades: vi.fn().mockResolvedValue([
      { idUe: 10, idSieInfraestructura: 1, nombreColegio: 'U.E. Copacabana', codigoSieAcademico: '80730001' }
    ]),
    listarAmbientesVisiblesPorUnidadEducativa: vi.fn().mockResolvedValue([
      { idAmbiente: 15, nombreAmbiente: 'Aula 101', tipoUso: 1 }
    ])
  }
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: {
    listarActivosPorUnidadEducativa: vi.fn().mockResolvedValue([
      {
        idActivo: 77,
        idAmbiente: 15,
        codigoPatrimonial: '100000000000077',
        nombreBien: 'Pupitre Escolar',
        usuarioCustodio: 4,
        estadoFisico: 1,
        esOperativo: true
      }
    ])
  }
}))

vi.mock('@/services/parametrosService', () => ({
  default: {
    listarTiposBaja: vi.fn().mockResolvedValue([
      { conceptoId: 84, codigo: 1, descripcion: 'Deterioro o Desgaste Irreparable' }
    ])
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyExito: (...args) => mockNotifyExito(...args),
  notifyAdvertencia: (...args) => mockNotifyAdvertencia(...args),
  notifyError: (...args) => mockNotifyError(...args),
  confirmar: vi.fn().mockResolvedValue(true)
}))

import MultiDocumentoAdjuntos from '@/components/common/MultiDocumentoAdjuntos.vue'
import VistoBuenoBajasView from '@/views/trazabilidad/VistoBuenoBajasView.vue'
import BandejaBajasView from '@/views/trazabilidad/BandejaBajasView.vue'
import ReporteDanosView from '@/views/trazabilidad/ReporteDanosView.vue'

describe('modulo11Bajas.spec.js - Módulo 11 (Cargador PDF, Estado 7, Bandeja UBM y PDFs Oficiales)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
    vi.clearAllMocks()
  })

  it('MultiDocumentoAdjuntos emite un único payload { adjuntos, tienePdf: true, total } al subir PDF y habilita inmediatamente "Confirmar y Remitir a UBM" en VistoBuenoBajasView', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-dir'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombreColegio: 'U.E. Copacabana' }

    const expPendiente = {
      idMovimiento: 501,
      idActivo: 77,
      codigoPatrimonial: '100000000000077',
      nombreBien: 'Pupitre Escolar',
      usuarioCustodio: 4,
      nombreUsuarioCustodio: 'Director Gómez',
      estadoFisico: 4,
      esOperativo: false,
      estadoMovimiento: 1,
      estadoTramite: 1,
      tieneExpedientePdf: false,
      observaciones: 'Estructura metálica fracturada en dos puntos'
    }

    const expReparacion = {
      idMovimiento: 502,
      idActivo: 78,
      codigoPatrimonial: '100000000000078',
      nombreBien: 'Silla Docente',
      usuarioCustodio: 4,
      estadoFisico: 2,
      esOperativo: true,
      estadoMovimiento: 7,
      estadoTramite: 7,
      observaciones: 'Soldadura menor en taller escolar'
    }

    mockListarBajas.mockResolvedValue([expPendiente, expReparacion])
    mockListarAdjuntos
      .mockResolvedValueOnce([])
      .mockResolvedValueOnce([
        {
          idAdjunto: 91,
          tipoDocumento: 'INFORME_TECNICO',
          nombreArchivo: 'informe_pericial.pdf',
          contentType: 'application/pdf',
          tamanoBytes: 120000,
          esLegado: false
        }
      ])
    mockSubirAdjunto.mockResolvedValue({ idAdjunto: 91 })

    const wrapper = mount(VistoBuenoBajasView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    // Estado 7 se muestra como "Reparación en Colegio" y NO ofrece "Subsanar y Reenviar a UBM"
    expect(wrapper.text()).toContain('Reparación en Colegio')
    expect(wrapper.text()).not.toContain('Subsanar y Reenviar a UBM')

    // Abrir modal Visto Bueno del expediente 501 (sin PDF todavía)
    const btnSolicitar = wrapper.findAll('button').find(b => b.text().includes('Solicitar Baja UBM'))
    await btnSolicitar.trigger('click')
    await flushPromises()

    const textarea = wrapper.find('[data-testid="modal-visto-bueno-baja"] textarea')
    await textarea.setValue('Justificación técnica directiva para baja definitiva del mobiliario.')
    await flushPromises()

    const btnConfirmar = wrapper.findAll('[data-testid="modal-visto-bueno-baja"] button')
      .find(b => b.text().includes('Confirmar y Remitir a UBM'))
    expect(btnConfirmar.attributes('disabled')).toBeDefined()

    // Subir PDF en MultiDocumentoAdjuntos
    const uploader = wrapper.findComponent(MultiDocumentoAdjuntos)
    const input = uploader.get('[data-testid="input-archivo-adjunto"]')
    const pdfFile = new File(['%PDF-1.4 informe'], 'informe_pericial.pdf', { type: 'application/pdf' })
    Object.defineProperty(input.element, 'files', { value: [pdfFile], configurable: true })
    await input.trigger('change')
    await flushPromises()

    // Verificar que MultiDocumentoAdjuntos emitió payloads objeto { adjuntos, tienePdf, total } y NUNCA un Array crudo
    const emisiones = uploader.emitted('actualizado')
    expect(emisiones.length).toBe(2) // 1 carga inicial + 1 tras subir (sin doble emit)
    const ultimoPayload = emisiones[emisiones.length - 1][0]
    expect(Array.isArray(ultimoPayload)).toBe(false)
    expect(ultimoPayload.tienePdf).toBe(true)
    expect(ultimoPayload.total).toBe(1)

    // El botón "Confirmar y Remitir a UBM" queda habilitado inmediatamente
    expect(btnConfirmar.attributes('disabled')).toBeUndefined()
  })

  it('BandejaBajasView separa observaciones del Director vs dictamenUbm, muestra botón Acta Oficial de Baja (PDF) en aprobadas e Informe de Bajas y Deterioro (PDF) en cabecera', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-ubm'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarBajas.mockResolvedValue([
      {
        idMovimiento: 601,
        idActivo: 90,
        idUe: 10,
        codigoPatrimonial: '100000000000090',
        nombreBien: 'Impresora Láser',
        nombreColegio: 'U.E. Copacabana',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 4,
        estadoTramite: 4,
        nroResolucionRespaldo: 'RES-UBM-BAJA-2026-099',
        observaciones: 'Justificación exclusiva del Director escolar sobre fusor quemado.',
        dictamenUbm: 'Dictamen oficial UBM aprobando baja conforme a R.A. 002/2008.'
      }
    ])
    mockDescargarActaOficialBajaPdf.mockResolvedValue(new Blob(['%PDF-1.4']))
    mockDescargarInformeBajasDeterioroPdf.mockResolvedValue(new Blob(['%PDF-1.4']))

    const wrapper = mount(BandejaBajasView, {
      global: { stubs: { SearchableSelect: true, MultiDocumentoAdjuntos: true } }
    })
    await flushPromises()

    // Botón de cabecera para Informe de Bajas y Deterioro (PDF)
    const btnInforme = wrapper.get('[data-testid="btn-informe-bajas-pdf"]')
    await btnInforme.trigger('click')
    expect(mockDescargarInformeBajasDeterioroPdf).toHaveBeenCalledWith(null)

    // Botón Acta Sellada Final (PDF) en fila aprobada (estado 4)
    const btnActa = wrapper.get('[data-testid="btn-acta-sellada-final-baja"]')
    await btnActa.trigger('click')
    expect(mockDescargarActaOficialBajaPdf).toHaveBeenCalledWith(601)

    // Abrir modal de detalle y verificar separación de bloques Director vs UBM
    const btnVer = wrapper.findAll('button').find(b => b.text().includes('Ver Expediente'))
    await btnVer.trigger('click')
    await flushPromises()

    const bloqueDir = wrapper.get('[data-testid="bloque-justificacion-director"]')
    const bloqueUbm = wrapper.get('[data-testid="bloque-dictamen-ubm"]')
    expect(bloqueDir.text()).toContain('Justificación exclusiva del Director escolar sobre fusor quemado.')
    expect(bloqueDir.text()).not.toContain('Dictamen oficial UBM')
    expect(bloqueUbm.text()).toContain('Dictamen oficial UBM aprobando baja conforme a R.A. 002/2008.')
    expect(wrapper.find('[data-testid="btn-acta-oficial-baja-detalle"]').exists()).toBe(true)
  })

  it('ReporteDanosView limpia el formulario y advierte sin duplicar reporte si falla subirPendientes() tras registrar el daño', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-dir'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombreColegio: 'U.E. Copacabana' }

    mockListarBajas.mockResolvedValue([])
    mockReportarDano.mockResolvedValue({ idMovimiento: 808 })
    mockSubirAdjuntosMultiples.mockRejectedValueOnce(new Error('Fallo de red al subir adjunto'))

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

    // Encolar un archivo pendiente
    const inputAdj = wrapper.get('[data-testid="input-archivo-adjunto"]')
    const file = new File(['%PDF-1.4 extra'], 'extra.pdf', { type: 'application/pdf' })
    Object.defineProperty(inputAdj.element, 'files', { value: [file], configurable: true })
    await inputAdj.trigger('change')
    await flushPromises()

    wrapper.vm.idActivoSeleccionado = 77
    wrapper.vm.nuevoEstadoFisico = 4
    wrapper.vm.tipoBajaReporte = 1
    wrapper.vm.descripcionDano = 'Deterioro estructural total del pupitre escolar.'
    wrapper.vm.evidenciaFotoBase64 = 'data:image/png;base64,iVBORw0KGgo='
    await flushPromises()

    await wrapper.vm.enviarReporteDano()
    await flushPromises()

    expect(mockReportarDano).toHaveBeenCalledTimes(1)
    expect(wrapper.vm.idActivoSeleccionado).toBeNull()
    expect(wrapper.vm.descripcionDano).toBe('')
    expect(mockNotifyAdvertencia).toHaveBeenCalledWith(
      expect.stringContaining('ya fue registrado'),
      expect.any(String)
    )
    expect(mockNotifyError).not.toHaveBeenCalled()
  })

  it('BandejaBajasView modal Resolución Administrativa: con adjuntos NO renderiza cajas duplicadas Expediente escaneado ni Evidencia Fotográfica In Situ y lista todos los archivos', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-ubm'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarBajas.mockResolvedValue([
      {
        idMovimiento: 602,
        idActivo: 91,
        idUe: 10,
        codigoPatrimonial: '100000000000091',
        nombreBien: 'Escritorio Metálico',
        nombreColegio: 'U.E. Copacabana',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 3,
        estadoTramite: 3,
        tieneExpedientePdf: true,
        expedienteNombreArchivo: 'informe_tecnico.pdf',
        expedienteTamanoBytes: 150000,
        evidenciaFoto: 'data:image/jpeg;base64,/9j/4AAQ',
        totalDocumentosAdjuntos: 2,
        observaciones: 'Estructura doblada e irreparable tras hundimiento.'
      }
    ])

    mockListarAdjuntos.mockResolvedValue([
      {
        idAdjunto: 3001,
        idMovimiento: 602,
        tipoDocumento: 'INFORME_TECNICO',
        nombreArchivo: 'informe_tecnico.pdf',
        contentType: 'application/pdf',
        tamanoBytes: 150000,
        nombreUsuarioSubida: 'Lic. Director Copacabana'
      },
      {
        idAdjunto: 3002,
        idMovimiento: 602,
        tipoDocumento: 'Fotografía de Evidencia',
        nombreArchivo: 'foto_dano_1.jpg',
        contentType: 'image/jpeg',
        tamanoBytes: 92000,
        nombreUsuarioSubida: 'Lic. Director Copacabana'
      }
    ])

    const wrapper = mount(BandejaBajasView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    // Abrir modal "Resolución Administrativa de Baja"
    const btnDictamen = wrapper.findAll('button').find(b => b.text().includes('Emitir Dictamen UBM'))
    await btnDictamen.trigger('click')
    await flushPromises()

    // NO deben renderizarse las cajas duplicadas legadas
    expect(wrapper.find('[data-testid="bloque-expediente-legado-baja"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="bloque-evidencia-foto-legada-baja"]').exists()).toBe(false)
    expect(wrapper.text()).not.toContain('Expediente escaneado:')
    expect(wrapper.text()).not.toContain('Evidencia Fotográfica In Situ:')

    // Todos los archivos aparecen en la lista unificada con botón Vista previa para la foto
    expect(wrapper.text()).toContain('2 / 10 archivo(s)')
    expect(wrapper.text()).toContain('informe_tecnico.pdf')
    expect(wrapper.text()).toContain('foto_dano_1.jpg')
    expect(wrapper.find('[data-testid="btn-preview-adjunto-imagen"]').exists()).toBe(true)
  })

  it('BandejaBajasView tabla previa: muestra botón Ver Documentos (N) y al hacer clic lista todos los archivos del expediente', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-ubm'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarBajas.mockResolvedValue([
      {
        idMovimiento: 603,
        idActivo: 92,
        idUe: 10,
        codigoPatrimonial: '100000000000092',
        nombreBien: 'Pizarra Acrílica',
        nombreColegio: 'U.E. Copacabana',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 3,
        estadoTramite: 3,
        totalDocumentosAdjuntos: 2,
        observaciones: 'Marco roto.'
      }
    ])

    mockListarAdjuntos.mockResolvedValue([
      {
        idAdjunto: 4001,
        idMovimiento: 603,
        tipoDocumento: 'DENUNCIA_POLICIAL',
        nombreArchivo: 'denuncia_felcc.pdf',
        contentType: 'application/pdf',
        tamanoBytes: 180000,
        nombreUsuarioSubida: 'Lic. Director Copacabana'
      },
      {
        idAdjunto: 4002,
        idMovimiento: 603,
        tipoDocumento: 'Fotografía de Evidencia',
        nombreArchivo: 'pizarra_rota.png',
        contentType: 'image/png',
        tamanoBytes: 75000,
        nombreUsuarioSubida: 'Lic. Director Copacabana'
      }
    ])

    const wrapper = mount(BandejaBajasView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    const btnVerDocs = wrapper.find('[data-testid="btn-ver-documentos-baja"]')
    expect(btnVerDocs.exists()).toBe(true)
    expect(btnVerDocs.text()).toContain('Ver Documentos (2)')

    await btnVerDocs.trigger('click')
    await flushPromises()

    const modalDocs = wrapper.find('[data-testid="modal-documentos-baja"]')
    expect(modalDocs.exists()).toBe(true)
    expect(modalDocs.text()).toContain('denuncia_felcc.pdf')
    expect(modalDocs.text()).toContain('pizarra_rota.png')
    expect(modalDocs.findAll('[data-testid="btn-descargar-adjunto"]').length).toBe(2)
  })

  it('VistoBuenoBajasView (estado 8 PENDIENTE FIRMA DIRECTOR): modal del Director deshabilita envío hasta cargar PDF firmado', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-dir'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Carlos', apellidos: 'Mendoza' }

    mockListarBajas.mockResolvedValue([
      {
        idMovimiento: 701,
        idActivo: 95,
        idUe: 10,
        usuarioCustodio: 4,
        codigoPatrimonial: '100000000000095',
        nombreBien: 'Mesa Escolar',
        nombreColegio: 'U.E. Copacabana',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 8,
        estadoTramite: 8,
        nroResolucionRespaldo: 'ACTA-BAJ-2026-00001',
        totalDocumentosAdjuntos: 1
      }
    ])

    const wrapper = mount(VistoBuenoBajasView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('PENDIENTE FIRMA DIRECTOR')
    await wrapper.get('[data-testid="btn-firmar-acta-baja-director"]').trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-firma-acta-baja-director"]')
    const btnRemitir = modal.get('[data-testid="btn-remitir-acta-director"]')
    expect(btnRemitir.attributes('disabled')).toBeDefined()

    // Cargar un archivo PDF firmado habilita el botón de envío
    const file = new File(['%PDF-1.4 firmado'], 'acta_firmada_director.pdf', { type: 'application/pdf' })
    const input = modal.get('[data-testid="input-acta-firmada-director"]')
    Object.defineProperty(input.element, 'files', { value: [file] })
    await input.trigger('change')
    await flushPromises()

    expect(btnRemitir.attributes('disabled')).toBeUndefined()
  })

  it('BandejaBajasView (estado 9 PENDIENTE CONTRAFIRMA UBM): deshabilita cierre definitivo hasta cargar PDF contrafirmado y permite Observar Acta sin PDF con motivo', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-ubm'
    authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    mockListarBajas.mockResolvedValue([
      {
        idMovimiento: 702,
        idActivo: 96,
        idUe: 10,
        codigoPatrimonial: '100000000000096',
        nombreBien: 'Escritorio Docente',
        nombreColegio: 'U.E. Copacabana',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 9,
        estadoTramite: 9,
        nroResolucionRespaldo: 'ACTA-BAJ-2026-00002',
        totalDocumentosAdjuntos: 1
      }
    ])

    const wrapper = mount(BandejaBajasView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    expect(wrapper.text()).toContain('PENDIENTE CONTRAFIRMA UBM')
    await wrapper.get('[data-testid="btn-contrafirmar-baja-ubm"]').trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-contrafirma-baja-ubm"]')
    const btnEjecutar = modal.get('[data-testid="btn-ejecutar-baja-definitiva-ubm"]')
    const btnObservar = modal.get('[data-testid="btn-observar-acta-baja-ubm"]')

    // Ambos deshabilitados inicialmente
    expect(btnEjecutar.attributes('disabled')).toBeDefined()
    expect(btnObservar.attributes('disabled')).toBeDefined()

    // Observar acta se habilita solo con motivo (sin requerir PDF)
    await modal.get('[data-testid="textarea-motivo-observar-acta-baja"]').setValue('Falta sello oficial del colegio')
    await flushPromises()
    expect(btnObservar.attributes('disabled')).toBeUndefined()
    expect(btnEjecutar.attributes('disabled')).toBeDefined()

    // Cargar PDF contrafirmado habilita el botón de baja definitiva
    const pdfFinal = new File(['%PDF-1.4 ambas firmas'], 'acta_final_ubm.pdf', { type: 'application/pdf' })
    const input = modal.get('[data-testid="input-acta-contrafirmada-ubm"]')
    Object.defineProperty(input.element, 'files', { value: [pdfFinal] })
    await input.trigger('change')
    await flushPromises()

    expect(btnEjecutar.attributes('disabled')).toBeUndefined()
  })

  it('VistoBuenoBajasView: al elegir Reparar en Colegio muestra selector de estado físico (REGULAR por defecto, MALO y BUENO, sin IRREPARABLE), leyenda OPERATIVO (EN USO) y envía nuevoEstadoFisico', async () => {
    const authStore = useAuthStore()
    authStore.token = 'jwt-dir'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10, nombres: 'Carlos', apellidos: 'Mendoza' }

    mockListarBajas.mockResolvedValue([
      {
        idMovimiento: 703,
        idActivo: 97,
        idUe: 10,
        usuarioCustodio: 4,
        nombreUsuarioCustodio: 'Carlos Mendoza',
        codigoPatrimonial: '100000000000097',
        nombreBien: 'Silla Escolar Metálica',
        nombreColegio: 'U.E. Copacabana',
        estadoFisico: 4,
        esOperativo: false,
        estadoMovimiento: 1,
        estadoTramite: 1,
        observaciones: 'Pata metálica desoldada reportada por conserjería'
      }
    ])
    mockVistoBuenoDirector.mockResolvedValue({
      idMovimiento: 703,
      estadoMovimiento: 7,
      estadoFisico: 3,
      esOperativo: true
    })

    const wrapper = mount(VistoBuenoBajasView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    // Abrir modal de Reparar en Colegio
    await wrapper.get('[data-testid="btn-abrir-reparacion"]').trigger('click')
    await flushPromises()

    const modal = wrapper.get('[data-testid="modal-reparacion-colegio"]')
    const selectEstado = modal.get('[data-testid="select-estado-fisico-reparacion"]')

    // Valor preseleccionado por defecto: REGULAR (2)
    expect(selectEstado.element.value).toBe('2')

    // Opciones permitidas: REGULAR (2), MALO (3), BUENO (1) — SIN IRREPARABLE (4)
    const optionValues = selectEstado.findAll('option').map(o => o.element.value)
    expect(optionValues).toEqual(['2', '3', '1'])
    expect(optionValues).not.toContain('4')
    expect(selectEstado.text()).not.toMatch(/irreparable/i)

    // Leyenda clara de retorno automático a OPERATIVO (EN USO)
    const leyenda = modal.get('[data-testid="leyenda-rehabilitacion-operativo"]')
    expect(leyenda.text()).toContain('OPERATIVO (EN USO)')

    // Seleccionar MALO (3) y completar instrucción >= 10 caracteres
    await selectEstado.setValue('3')
    await modal.get('[data-testid="textarea-instruccion-reparacion"]').setValue('Soldar refuerzo metálico en taller del colegio y reintegrar al aula.')
    await flushPromises()

    const btnConfirmar = modal.get('[data-testid="btn-confirmar-reparacion"]')
    expect(btnConfirmar.attributes('disabled')).toBeUndefined()
    await btnConfirmar.trigger('click')
    await flushPromises()

    expect(mockVistoBuenoDirector).toHaveBeenCalledWith(
      703,
      expect.objectContaining({
        idUsuarioDirector: 4,
        accion: 'REPARAR_EN_COLEGIO',
        nuevoEstadoFisico: 3
      })
    )
  })
})
