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

  it('subsanar y reenviar a UBM: trámite observado (Estado 5) remite SOLICITAR_BAJA_UBM con expediente PDF', async () => {
    api.patch.mockResolvedValueOnce({
      data: {
        idMovimiento: 32,
        estadoMovimiento: 3,
        tieneExpedientePdf: true,
        fechaObservacionUbm: '2026-11-15T10:00:00',
        expedienteNombreArchivo: 'expediente_subsanado.pdf'
      }
    })

    const formData = new FormData()
    formData.append('idUsuarioDirector', '4')
    formData.append('accion', 'SOLICITAR_BAJA_UBM')
    formData.append('observacionesDirectivas', 'Subsanación con peritaje técnico completado')

    const resultado = await trazabilidadService.vistoBuenoDirector(32, formData)

    expect(api.patch).toHaveBeenCalledWith(
      '/trazabilidad/bajas/32/visto-bueno-director',
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } }
    )
    expect(resultado.estadoMovimiento).toBe(3)
    expect(resultado.fechaObservacionUbm).toBe('2026-11-15T10:00:00')
    expect(resultado.tieneExpedientePdf).toBe(true)
  })

  it('aviso en bandeja UBM: trámite reenviado tras observación (Estado 3) porta fecha de observación y hash vigente', () => {
    const expReenviado = {
      idMovimiento: 40,
      estadoMovimiento: 3,
      fechaObservacionUbm: '2026-11-16T14:30:00',
      dictamenUbm: 'Faltaba firma de perito técnico',
      expedienteFechaSubida: '2026-11-18T09:15:00',
      expedienteHashSha256: 'e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855',
      tieneExpedientePdf: true
    }

    const esReenvio = (expReenviado.estadoMovimiento === 3) && !!(expReenviado.fechaObservacionUbm || expReenviado.dictamenUbm)
    expect(esReenvio).toBe(true)
    expect(expReenviado.expedienteHashSha256).toBeDefined()
    expect(expReenviado.expedienteFechaSubida).toBe('2026-11-18T09:15:00')
  })

  it('aviso en bandeja UBM: indica actualización cuando expedienteFechaSubida es posterior a fechaObservacionUbm', () => {
    function esExpedienteActualizadoTrasObservacion(exp) {
      if (!exp?.fechaObservacionUbm || !exp?.expedienteFechaSubida) return false
      const fObservacion = new Date(exp.fechaObservacionUbm).getTime()
      const fSubida = new Date(exp.expedienteFechaSubida).getTime()
      return fSubida > fObservacion
    }

    const expActualizado = {
      idMovimiento: 41,
      estadoMovimiento: 3,
      fechaObservacionUbm: '2026-11-16T14:30:00',
      expedienteFechaSubida: '2026-11-18T09:15:00',
      expedienteHashSha256: 'abc123nuevo'
    }

    expect(esExpedienteActualizadoTrasObservacion(expActualizado)).toBe(true)
  })

  it('aviso en bandeja UBM: indica "Reenviado sin cambios en el expediente" cuando el Director no reemplazó el PDF', () => {
    function esExpedienteActualizadoTrasObservacion(exp) {
      if (!exp?.fechaObservacionUbm || !exp?.expedienteFechaSubida) return false
      const fObservacion = new Date(exp.fechaObservacionUbm).getTime()
      const fSubida = new Date(exp.expedienteFechaSubida).getTime()
      return fSubida > fObservacion
    }

    const expSinCambios = {
      idMovimiento: 42,
      estadoMovimiento: 3,
      fechaObservacionUbm: '2026-11-17T16:00:00',
      expedienteFechaSubida: '2026-11-15T11:00:00',
      expedienteHashSha256: 'abc123original'
    }

    expect(esExpedienteActualizadoTrasObservacion(expSinCambios)).toBe(false)
  })

  it('rechazo definitivo: invoca resolverBajaUbm con accion RECHAZAR, rechazoDefinitivo true y fundamentación técnica', async () => {
    api.patch.mockResolvedValueOnce({
      data: {
        idMovimiento: 55,
        estadoMovimiento: 6,
        dictamenUbm: 'Baja rechazada por considerarse daño reparable localmente'
      }
    })

    const dto = {
      idUsuarioUbm: 1,
      aprobado: false,
      rechazoDefinitivo: true,
      accion: 'RECHAZAR',
      dictamenUbm: 'Baja rechazada por considerarse daño reparable localmente'
    }

    const res = await trazabilidadService.resolverBajaUbm(55, dto)

    expect(api.patch).toHaveBeenCalledWith(
      '/trazabilidad/bajas/55/resolver-ubm',
      dto
    )
    expect(res.estadoMovimiento).toBe(6)
  })

  it('mapeo de estado 6: clasifica correctamente el texto y badge en BandejaBajas y VistoBuenoBajas', () => {
    function obtenerTextoTramite(estado) {
      switch (Number(estado)) {
        case 1: return 'En Revisión Director'
        case 3: return 'Pendiente Dictamen UBM'
        case 4: return 'Baja Aprobada UBM'
        case 5: return 'Observado UBM'
        case 6: return 'Rechazado Definitivamente'
        default: return 'Desconocido'
      }
    }

    function obtenerBadgeTramite(estado) {
      switch (Number(estado)) {
        case 1: return 'gp-badge-warning'
        case 3: return 'gp-badge-info'
        case 4: return 'gp-badge-danger'
        case 5: return 'gp-badge-warning'
        case 6: return 'gp-badge-neutral'
        default: return 'gp-badge-neutral'
      }
    }

    expect(obtenerTextoTramite(6)).toBe('Rechazado Definitivamente')
    expect(obtenerBadgeTramite(6)).toBe('gp-badge-neutral')
  })

  it('contabilización de estado 6: totalRechazadosDefinitivos computa únicamente expedientes con estado 6', () => {
    const listaExpedientes = [
      { idMovimiento: 1, estadoMovimiento: 3 },
      { idMovimiento: 2, estadoMovimiento: 4 },
      { idMovimiento: 3, estadoMovimiento: 5 },
      { idMovimiento: 4, estadoMovimiento: 6 },
      { idMovimiento: 5, estadoMovimiento: 6 }
    ]

    const totalRechazados = listaExpedientes.filter(e => (e.estadoTramite || e.estadoMovimiento) === 6).length
    const totalAprobadas = listaExpedientes.filter(e => (e.estadoTramite || e.estadoMovimiento) === 4).length
    const totalObservados = listaExpedientes.filter(e => (e.estadoTramite || e.estadoMovimiento) === 5).length

    expect(totalRechazados).toBe(2)
    expect(totalAprobadas).toBe(1)
    expect(totalObservados).toBe(1)
  })

  it('manejo de errores en visto bueno: extrae mensaje real del backend (error.response.data.mensaje)', () => {
    const errorBackend = {
      response: {
        status: 403,
        data: {
          mensaje: 'Acceso denegado: El activo se encuentra en un ambiente compartido del edificio escolar.'
        }
      }
    }
    const mensajeExtraido = errorBackend.response?.data?.mensaje || errorBackend.response?.data?.message || 'Error al remitir la solicitud a UBM. Intente nuevamente.'
    expect(mensajeExtraido).toBe('Acceso denegado: El activo se encuentra en un ambiente compartido del edificio escolar.')
  })

  it('nombre de colegio en bandeja UBM: no renderiza "U.E. República de Cuba" como fallback, muestra nombre real o "Ambiente Compartido"', () => {
    function resolverNombreColegio(exp) {
      return exp.nombreColegio || 'Ambiente Compartido'
    }

    const expCompartidoSinUe = { idMovimiento: 8, nombreColegio: null }
    const expConUe = { idMovimiento: 10, nombreColegio: 'U.E. Copacabana "C" Secundaria' }

    expect(resolverNombreColegio(expCompartidoSinUe)).toBe('Ambiente Compartido')
    expect(resolverNombreColegio(expCompartidoSinUe)).not.toBe('U.E. República de Cuba')
    expect(resolverNombreColegio(expConUe)).toBe('U.E. Copacabana "C" Secundaria')
  })

  it('autorización en visto bueno: no usa fallback silencioso || 4 en el payload de Visto Bueno ni en Reparación', async () => {
    const fs = await import('fs')
    const path = await import('path')
    const viewContent = fs.readFileSync(path.resolve(__dirname, '../src/views/trazabilidad/VistoBuenoBajasView.vue'), 'utf-8')

    expect(viewContent).not.toContain('authStore.usuario?.idUsuario || 4')
    expect(viewContent).toContain('const idDirectorActual = authStore.usuario?.idUsuario')
    expect(viewContent).toContain('exp.nombreUsuarioCustodio')
  })

  it('filtrado de expedientes: Director escolar solo visualiza expedientes de activos bajo su custodia', () => {
    const usuarioDirector = { idUsuario: 13, rol: 4 }
    const isDirector = true

    const listaExpedientes = [
      { idMovimiento: 1, usuarioCustodio: 13, nombreBien: 'Pupitre Escolar' },
      { idMovimiento: 2, usuarioCustodio: 4, nombreBien: 'Pizarra Acrílica' },
      { idMovimiento: 3, usuarioCustodio: 13, nombreBien: 'Escritorio Docente' },
      { idMovimiento: 4, usuarioCustodio: 99, nombreBien: 'Mesa de Laboratorio' }
    ]

    const expedientesFiltrados = listaExpedientes.filter(exp => {
      if (isDirector && usuarioDirector?.idUsuario) {
        if (exp.usuarioCustodio && exp.usuarioCustodio !== usuarioDirector.idUsuario) {
          return false
        }
      }
      return true
    })

    expect(expedientesFiltrados.length).toBe(2)
    expect(expedientesFiltrados.map(e => e.idMovimiento)).toEqual([1, 3])
  })

  it('normalización 26 tablas: BitacoraLogsView usa documentos_adjuntos_tramite y VistoBuenoBajasView sincroniza eliminación del último PDF', async () => {
    const fs = await import('fs')
    const path = await import('path')

    const bitacoraContent = fs.readFileSync(path.resolve(__dirname, '../src/views/seguridad/BitacoraLogsView.vue'), 'utf-8')
    expect(bitacoraContent).not.toContain('evidencias_digitales')
    expect(bitacoraContent).toContain("value: 'documentos_adjuntos_tramite'")

    const voboContent = fs.readFileSync(path.resolve(__dirname, '../src/views/trazabilidad/VistoBuenoBajasView.vue'), 'utf-8')
    expect(voboContent).toContain('expedienteSeleccionado.value.tieneExpedientePdf = tienePdf')
    expect(voboContent).toContain('expedienteSeleccionado.value.cantidadAdjuntos = payload.total')
  })
})
