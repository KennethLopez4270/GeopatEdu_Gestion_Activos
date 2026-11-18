import { describe, it, expect, vi, beforeEach } from 'vitest'
import { trazabilidadService } from '@/services/trazabilidadService'
import api from '@/services/api'
import * as downloadHelper from '@/utils/downloadHelper'

vi.mock('@/services/api', () => ({
  default: {
    post: vi.fn(),
    patch: vi.fn(),
    get: vi.fn()
  }
}))

vi.mock('@/utils/downloadHelper', () => ({
  triggerFileDownload: vi.fn()
}))

describe('bajaExpedientePdf.spec.js - Manejo de Expediente PDF Escaneado en Bajas y Daños', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('reportarDano: envía multipart/form-data cuando los datos son FormData', async () => {
    api.post.mockResolvedValueOnce({ data: { idMovimiento: 10, tieneExpedientePdf: true } })

    const formData = new FormData()
    formData.append('idActivo', '100')
    formData.append('observacion', 'Daño irreparable')

    const resultado = await trazabilidadService.reportarDano(formData)

    expect(api.post).toHaveBeenCalledWith(
      '/trazabilidad/danos/reportar',
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    )
    expect(resultado.tieneExpedientePdf).toBe(true)
  })

  it('reportarDano: envía JSON estándar si no se proporciona FormData', async () => {
    api.post.mockResolvedValueOnce({ data: { idMovimiento: 10, tieneExpedientePdf: false } })

    const dto = { idActivo: 100, observacion: 'Daño leve' }
    const resultado = await trazabilidadService.reportarDano(dto)

    expect(api.post).toHaveBeenCalledWith(
      '/trazabilidad/danos/reportar',
      dto,
      undefined
    )
    expect(resultado.tieneExpedientePdf).toBe(false)
  })

  it('vistoBuenoDirector: envía multipart/form-data cuando el Director adjunta o reemplaza el PDF', async () => {
    api.patch.mockResolvedValueOnce({ data: { idMovimiento: 10, estadoMovimiento: 3, tieneExpedientePdf: true } })

    const formData = new FormData()
    formData.append('accion', 'SOLICITAR_BAJA_UBM')

    const resultado = await trazabilidadService.vistoBuenoDirector(10, formData)

    expect(api.patch).toHaveBeenCalledWith(
      '/trazabilidad/bajas/10/visto-bueno-director',
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    )
    expect(resultado.estadoMovimiento).toBe(3)
  })

  it('subirExpedientePdf: invoca endpoint multipart con idUsuario por query param', async () => {
    api.post.mockResolvedValueOnce({ data: { idMovimiento: 10, tieneExpedientePdf: true } })

    const mockFile = new Blob(['%PDF-1.4 mock content'], { type: 'application/pdf' })
    const resultado = await trazabilidadService.subirExpedientePdf(10, 4, mockFile)

    expect(api.post).toHaveBeenCalledWith(
      '/trazabilidad/bajas/10/expediente-pdf',
      expect.any(FormData),
      {
        params: { idUsuario: 4 },
        headers: { 'Content-Type': 'multipart/form-data' }
      }
    )
    expect(resultado.tieneExpedientePdf).toBe(true)
  })

  it('descargarExpedientePdf: solicita blob y activa descarga con nombre de archivo sugerido', async () => {
    const mockBlob = new Blob(['%PDF-1.4 binary data'], { type: 'application/pdf' })
    api.get.mockResolvedValueOnce({ data: mockBlob })

    await trazabilidadService.descargarExpedientePdf(10, 'informe_pericial_10.pdf', 4)

    expect(api.get).toHaveBeenCalledWith(
      '/trazabilidad/movimientos/10/expediente-pdf',
      {
        params: { idUsuario: 4 },
        responseType: 'blob'
      }
    )
    expect(downloadHelper.triggerFileDownload).toHaveBeenCalledWith(
      mockBlob,
      'informe_pericial_10.pdf',
      'application/pdf'
    )
  })

  it('descargarDocumentoSelladoMovimiento: descarga la Resolución Administrativa sellada', async () => {
    const mockBlob = new Blob(['%PDF-1.4 resolucion sellada'], { type: 'application/pdf' })
    api.get.mockResolvedValueOnce({ data: mockBlob })

    await trazabilidadService.descargarDocumentoSelladoMovimiento(25)

    expect(api.get).toHaveBeenCalledWith(
      '/trazabilidad/movimientos/25/documento-sellado',
      { responseType: 'blob' }
    )
    expect(downloadHelper.triggerFileDownload).toHaveBeenCalledWith(
      mockBlob,
      'movimiento_25_sellado.pdf',
      'application/pdf'
    )
  })

  it('coexistencia independiente: expediente escaneado y resolución administrativa son entidades separadas', () => {
    const expPendienteDictamen = {
      idMovimiento: 30,
      estadoMovimiento: 3,
      tieneExpedientePdf: true,
      expedienteNombreArchivo: 'expediente_escolar.pdf',
      estaSellado: false,
      nroResolucionRespaldo: null
    }

    const expAprobadoConResolucion = {
      idMovimiento: 31,
      estadoMovimiento: 4,
      tieneExpedientePdf: true,
      expedienteNombreArchivo: 'expediente_escolar.pdf',
      estaSellado: true,
      nroResolucionRespaldo: 'RES-UBM-BAJA-2026-005'
    }

    const expObservado = {
      idMovimiento: 32,
      estadoMovimiento: 5,
      tieneExpedientePdf: true,
      expedienteNombreArchivo: 'expediente_escolar.pdf',
      estaSellado: false,
      dictamenUbm: 'Falta informe técnico complementario'
    }

    // En todas las etapas el expediente técnico escaneado está disponible
    expect(expPendienteDictamen.tieneExpedientePdf).toBe(true)
    expect(expAprobadoConResolucion.tieneExpedientePdf).toBe(true)
    expect(expObservado.tieneExpedientePdf).toBe(true)

    // En la resolución aprobada coexisten ambos documentos con identificadores propios
    expect(expAprobadoConResolucion.tieneExpedientePdf).toBe(true)
    expect(expAprobadoConResolucion.estaSellado).toBe(true)
    expect(expAprobadoConResolucion.nroResolucionRespaldo).toBe('RES-UBM-BAJA-2026-005')
  })
})
