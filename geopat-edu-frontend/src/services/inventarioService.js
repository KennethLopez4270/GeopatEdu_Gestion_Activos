import api from '@/services/api'
import { triggerFileDownload } from '@/utils/downloadHelper'

/**
 * Servicio para el Módulo de Inventario
 * Gestiona el catálogo de bienes, padrón de activos, operatividad, semáforo de déficit,
 * solicitudes de donación/incorporación y dotaciones escolares.
 */
export const inventarioService = {
  /**
   * Lista todos los activos fijos patrimoniales registrados
   */
  async listarTodosActivos() {
    const response = await api.get('/inventario/activos')
    return response.data
  },

  /**
   * Lista el catálogo oficial de bienes
   * @param {boolean} incluirInactivos Si es true, incluye bienes con marca_baja = true
   */
  async listarCatalogo(incluirInactivos = false) {
    const config = incluirInactivos ? { params: { incluirInactivos: true } } : undefined
    const response = config
      ? await api.get('/inventario/activos/catalogo', config)
      : await api.get('/inventario/activos/catalogo')
    return response.data
  },

  /**
   * Crea un nuevo clasificador en el catálogo institucional
   * @param {object} dto { codigoClasificador, nombreBien, categoria, nivelRecomendado, descripcion, usuarioCreacion }
   */
  async crearItemCatalogo(dto) {
    const response = await api.post('/inventario/activos/catalogo', dto)
    return response.data
  },

  /**
   * Actualiza un clasificador existente en el catálogo institucional
   * @param {number} id ID del ítem de catálogo
   * @param {object} dto { codigoClasificador, nombreBien, categoria, nivelRecomendado, descripcion, usuarioModificacion }
   */
  async actualizarItemCatalogo(id, dto) {
    const response = await api.put(`/inventario/activos/catalogo/${id}`, dto)
    return response.data
  },

  /**
   * Da de baja lógica un ítem del catálogo institucional
   * @param {number} id ID del ítem de catálogo
   * @param {number} usuarioModificacion ID del usuario UBM
   */
  async darBajaItemCatalogo(id, usuarioModificacion = 1) {
    const response = await api.patch(
      `/inventario/activos/catalogo/${id}/baja`,
      null,
      { params: { usuarioModificacion } }
    )
    return response.data
  },

  /**
   * Reactiva un ítem del catálogo institucional dado de baja
   * @param {number} id ID del ítem de catálogo
   * @param {number} usuarioModificacion ID del usuario UBM
   */
  async reactivarItemCatalogo(id, usuarioModificacion = 1) {
    const response = await api.patch(
      `/inventario/activos/catalogo/${id}/reactivar`,
      null,
      { params: { usuarioModificacion } }
    )
    return response.data
  },

  /**
   * Lista los activos fijos de todas las aulas de un edificio escolar
   * @param {number} idSieInfraestructura ID del predio
   */
  async listarActivosPorEdificio(idSieInfraestructura) {
    const response = await api.get(`/inventario/activos/edificio/${idSieInfraestructura}`)
    return response.data
  },

  /**
   * Lista y discrimina los activos fijos de una Unidad Educativa en predios compartidos
   * @param {number} idUe ID de la Unidad Educativa
   */
  async listarActivosPorUnidadEducativa(idUe) {
    const response = await api.get(`/inventario/activos/unidad-educativa/${idUe}`)
    return response.data
  },

  /**
   * Lista todos los activos fijos bajo la jurisdicción de un Director (incluye UE Titular y UE Saliente a su custodia)
   * @param {number} idDirector ID del Director
   */
  async listarActivosParaDirector(idDirector) {
    const response = await api.get(`/inventario/activos/director/${idDirector}`)
    return response.data
  },

  /**
   * Lista los activos fijos de un ambiente específico
   * @param {number} idAmbiente ID del ambiente
   */
  async listarActivosPorAmbiente(idAmbiente) {
    const response = await api.get(`/inventario/activos/ambiente/${idAmbiente}`)
    return response.data
  },

  /**
   * Obtiene el resumen patrimonial SIG de un predio con desglose por categorías MEFP 2026 y por Unidad Educativa
   */
  async obtenerResumenInventarioSigPredio(idSieInfraestructura) {
    const response = await api.get(`/inventario/activos/edificio/${idSieInfraestructura}/resumen-sig`)
    return response.data
  },

  /**
   * Obtiene el resumen patrimonial SIG consolidado de todos los predios escolares activos
   */
  async listarResumenInventarioSigTodosPredios() {
    const response = await api.get('/inventario/activos/edificios/resumen-sig')
    return response.data
  },

  /**
   * Descarga el Reporte Técnico SIG en PDF (por predio completo o enfocado en una U.E. específica)
   */
  async descargarReporteInfraestructuraSigPdf(idSieInfraestructura, idUe = null) {
    const params = idUe ? { idUe } : {}
    const response = await api.get(`/reportes/infraestructura-sig-pdf/${idSieInfraestructura}`, {
      params,
      responseType: 'blob'
    })
    const sufijo = idUe ? `ue_${idUe}` : `predio_${idSieInfraestructura}`
    triggerFileDownload(response.data, `reporte_sig_${sufijo}.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Registra un activo fijo individual en el padrón oficial
   * @param {object} dto { codigoPatrimonial, idCatalogo, idAmbiente, usuarioCustodio, origenAdquisicion, estadoFisico, esOperativo, usuarioCreacion }
   */
  async registrarActivo(dto) {
    const response = await api.post('/inventario/activos', dto)
    return response.data
  },

  /**
   * Actualiza el estado físico, operatividad y evidencia fotográfica del bien
   * @param {number} idActivo ID del bien
   * @param {object} dto { estadoFisico, esOperativo, observacion, evidenciaFoto, idUsuario }
   */
  async actualizarEstadoActivo(idActivo, dto) {
    const response = await api.patch(`/inventario/activos/${idActivo}/estado`, dto)
    return response.data
  },

  /**
   * Actualiza el estado físico de un bien en toma de inventario
   * @param {number} idActivo ID del bien
   * @param {number} estadoFisico Código de estado (1: Bueno, 2: Regular, 3: Malo, 4: Irreparable)
   * @param {number} usuarioModificacion ID del usuario que actualiza
   */
  async actualizarEstadoFisico(idActivo, estadoFisico, usuarioModificacion = 1) {
    const response = await api.patch(
      `/inventario/activos/${idActivo}/estado-fisico`,
      null,
      { params: { estadoFisico, usuarioModificacion } }
    )
    return response.data
  },

  /**
   * Habilita o deshabilita la operatividad del activo (HU-14)
   * @param {number} idActivo ID del bien
   * @param {boolean} esOperativo Estado operativo
   * @param {number} usuarioModificacion ID del usuario que actualiza
   */
  async cambiarOperatividad(idActivo, esOperativo, usuarioModificacion = 1) {
    const response = await api.patch(
      `/inventario/activos/${idActivo}/operatividad`,
      null,
      { params: { esOperativo, usuarioModificacion } }
    )
    return response.data
  },

  /**
   * Gestiona el activo en aula: estado físico, operatividad y ambiente escolar asignado
   * @param {number} idActivo ID del bien
   * @param {object} dto { estadoFisico, esOperativo, idAmbiente, observacion, idUsuario }
   */
  async gestionarActivoEnAula(idActivo, dto) {
    const response = await api.put(`/inventario/activos/${idActivo}/gestion-aula`, dto)
    return response.data
  },

  /**
   * Obtiene el semáforo y balance de déficit de mobiliario escolar (HU-14)
   * @param {number} idSieInfraestructura ID del predio
   */
  async calcularDeficitEdificio(idSieInfraestructura) {
    const response = await api.get(`/inventario/activos/edificio/${idSieInfraestructura}/deficit`)
    return response.data
  },

  /**
   * Obtiene el semáforo y balance consolidado de todos los predios escolares (DME / UBM)
   */
  async calcularDeficitTodosEdificios() {
    const response = await api.get('/inventario/activos/edificios/deficit')
    return response.data
  },

  /**
   * Consulta pública de transparencia ciudadana por código patrimonial (HU-15)
   * @param {string} codigoPatrimonial Código del activo
   */
  async consultarPublicoPorCodigo(codigoPatrimonial) {
    const response = await api.get(`/inventario/activos/publico/${codigoPatrimonial}`)
    return response.data
  },

  /**
   * Registra una nueva solicitud de incorporación por donación o recursos propios (HU-05)
   * @param {object} dto { idUe, nroActaDonacion, entidadDonante, documentoPdf, bienes, usuarioCreacion }
   */
  async crearSolicitudIncorporacion(dto) {
    const response = await api.post('/inventario/incorporaciones', dto)
    return response.data
  },

  /**
   * Lista todas las solicitudes de incorporación (Bandeja UBM)
   */
  async listarIncorporaciones() {
    const response = await api.get('/inventario/incorporaciones')
    return response.data
  },

  /**
   * Lista solicitudes de incorporación creadas por un usuario director
   * @param {number} idUsuario ID del director
   */
  async listarIncorporacionesPorUsuario(idUsuario) {
    const response = await api.get(`/inventario/incorporaciones/usuario/${idUsuario}`)
    return response.data
  },

  /**
   * Lista solicitudes de incorporación pertenecientes a una Unidad Educativa
   * @param {number} idUe ID de la Unidad Educativa
   */
  async listarIncorporacionesPorUnidadEducativa(idUe) {
    const response = await api.get(`/inventario/incorporaciones/unidad-educativa/${idUe}`)
    return response.data
  },

  /**
   * Descarga el documento PDF de respaldo de una solicitud de incorporación
   * @param {number} idSolicitudInc ID del trámite
   * @param {string} nombreArchivo Nombre sugerido del archivo
   */
  async descargarDocumentoRespaldoIncorporacion(idSolicitudInc, nombreArchivo = `respaldo_incorporacion_${idSolicitudInc}.pdf`) {
    const response = await api.get(`/inventario/incorporaciones/${idSolicitudInc}/documento-respaldo`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, nombreArchivo, 'application/pdf')
    return response.data
  },

  /**
   * Descarga el Acta Oficial GAMLP (Formulario I — Incorporación de Bienes de Uso) en PDF
   * @param {number} idSolicitudInc ID del trámite aprobado
   * @param {string} nombreArchivo Nombre sugerido del archivo PDF
   */
  async descargarActaOficialPdf(idSolicitudInc, nombreArchivo = `acta_oficial_incorporacion_${idSolicitudInc}.pdf`) {
    const response = await api.get(`/inventario/incorporaciones/${idSolicitudInc}/acta-oficial-pdf`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, nombreArchivo, 'application/pdf')
    return response.data
  },

  /**
   * Dictamina y evalúa una solicitud de incorporación homologando sus bienes (HU-06)
   * @param {number} idSolicitudInc ID del trámite de donación
   * @param {object} dto { aprobado, observacionesUbm, homologaciones, usuarioEvaluador }
   */
  async evaluarSolicitudIncorporacion(idSolicitudInc, dto) {
    const response = await api.put(`/inventario/incorporaciones/${idSolicitudInc}/evaluar`, dto)
    return response.data
  },

  /**
   * Lista todas las solicitudes de dotación escolar
   */
  async listarDotaciones() {
    const response = await api.get('/inventario/dotaciones')
    return response.data
  },

  /**
   * Lista las solicitudes de dotación por Unidad Educativa
   * @param {number} idUe ID de la Unidad Educativa
   */
  async listarDotacionesPorUe(idUe) {
    const response = await api.get(`/inventario/dotaciones/unidad-educativa/${idUe}`)
    return response.data
  },

  /**
   * Registra una solicitud de dotación escolar emitida por el Director (HU-14)
   * @param {object} dto { idUe, idCatalogo, cantidadSolicitada, justificativo, usuarioSolicitante }
   */
  async crearSolicitudDotacion(dto) {
    const response = await api.post('/inventario/dotaciones', dto)
    return response.data
  },

  /**
   * Registra una dotación directa de oficio por la DME
   * @param {object} dto { idUe, idCatalogo, cantidadSolicitada, justificativo, usuarioSolicitante }
   */
  async crearDotacionOficio(dto) {
    const response = await api.post('/inventario/dotaciones/oficio', dto)
    return response.data
  },

  /**
   * Deriva la solicitud de dotación a UBM Central (DME)
   * @param {number} idSolicitudDotacion ID de la solicitud
   * @param {number} usuarioDirEducacion ID de la autoridad DME
   */
  async derivarDotacionAUbm(idSolicitudDotacion, usuarioDirEducacion = 3) {
    const response = await api.patch(
      `/inventario/dotaciones/${idSolicitudDotacion}/derivar-ubm`,
      null,
      { params: { usuarioDirEducacion } }
    )
    return response.data
  },

  /**
   * Dictamina o despacha formalmente la dotación de mobiliario escolar (UBM)
   * @param {number} idSolicitudDotacion ID de la solicitud
   * @param {number} usuarioUbm ID del funcionario UBM
   * @param {boolean} aprobado Aprobación o rechazo
   */
  async dictaminarDotacionUbm(idSolicitudDotacion, usuarioUbm = 1, aprobado = true) {
    const response = await api.patch(
      `/inventario/dotaciones/${idSolicitudDotacion}/dictaminar`,
      null,
      { params: { usuarioUbm, aprobado } }
    )
    return response.data
  },

  /**
   * Rechaza formalmente una solicitud de dotación con motivo registrado (UBM)
   * @param {number} idSolicitudDotacion ID del trámite
   * @param {object} dto { usuarioUbm, motivoRechazo }
   */
  async rechazarDotacion(idSolicitudDotacion, dto) {
    const response = await api.patch(`/inventario/dotaciones/${idSolicitudDotacion}/rechazar`, dto)
    return response.data
  },

  /**
   * Aprueba la dotación y genera los activos físicos con código de 15 dígitos y Acta (UBM)
   * @param {number} idSolicitudDotacion ID del trámite
   * @param {object} dto { usuarioUbm, idAmbienteDestino, idCatalogo, cantidad, marca, modelo, color, observaciones }
   */
  async aprobarYRegistrarDotacion(idSolicitudDotacion, dto) {
    const response = await api.post(`/inventario/dotaciones/${idSolicitudDotacion}/aprobar-y-registrar`, dto)
    return response.data
  },

  /**
   * El Director confirma la recepción física y sube el acta firmada
   * @param {number} idSolicitudDotacion ID del trámite
   * @param {object} dto { usuarioDirector, actaFirmadaBase64 }
   */
  async confirmarRecepcionDirector(idSolicitudDotacion, dto) {
    const response = await api.patch(`/inventario/dotaciones/${idSolicitudDotacion}/confirmar-recepcion-director`, dto)
    return response.data
  },

  /**
   * Descarga el documento oficial de Acta de Asignación de Dotación en formato Carta
   * @param {number} idSolicitudDotacion ID del trámite
   * @param {string} nombreArchivo Nombre sugerido del archivo PDF
   */
  async descargarActaDotacionPdf(idSolicitudDotacion, nombreArchivo = `acta_dotacion_${idSolicitudDotacion}.pdf`) {
    const response = await api.get(`/inventario/dotaciones/${idSolicitudDotacion}/acta-pdf`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, nombreArchivo, 'application/pdf')
    return response.data
  },

  /**
   * Valida finalmente el acta firmada por parte de UBM Central (APROBAR / OBSERVAR / RECHAZAR)
   * @param {number} idSolicitudDotacion ID del trámite
   * @param {object} dto { usuarioUbm, decision, motivo }
   */
  async validarActaUbm(idSolicitudDotacion, dto) {
    const response = await api.patch(`/inventario/dotaciones/${idSolicitudDotacion}/validar-acta-ubm`, dto)
    return response.data
  },

  /**
   * Descarga o visualiza el acta firmada subida por el Director
   * @param {number} idSolicitudDotacion ID del trámite
   * @param {string} nombreArchivo Nombre sugerido del archivo
   */
  async descargarActaFirmada(idSolicitudDotacion, nombreArchivo = `acta_firmada_dotacion_${idSolicitudDotacion}.pdf`) {
    const response = await api.get(`/inventario/dotaciones/${idSolicitudDotacion}/acta-firmada`, {
      responseType: 'blob'
    })
    const contentType = response.headers?.['content-type'] || 'application/pdf'
    triggerFileDownload(response.data, nombreArchivo, contentType)
    return response.data
  },

  /**
   * Lista funcionarios custodios elegibles para emitir el Reporte Oficial de Asignaciones por Funcionario (Roles 1 y 3)
   * @param {number|null} idUsuarioSolicitante ID del operador UBM o DME solicitante
   */
  async listarCustodiosReporte(idUsuarioSolicitante = null) {
    const config = idUsuarioSolicitante ? { params: { idUsuarioSolicitante } } : undefined
    const response = config
      ? await api.get('/inventario/activos/custodios-reporte', config)
      : await api.get('/inventario/activos/custodios-reporte')
    return response.data
  },

  /**
   * Descarga el Reporte Oficial GAMLP: Asignaciones por Funcionario (Detallado) en formato PDF
   * @param {number} idUsuario ID del funcionario custodio
   * @param {number|null} idUsuarioSolicitante ID del operador solicitante (respaldo RBAC)
   * @param {string} nombreArchivo Nombre sugerido del archivo PDF
   */
  async descargarReporteAsignacionesFuncionarioPdf(
    idUsuario,
    idUsuarioSolicitante = null,
    nombreArchivo = `reporte_asignaciones_funcionario_${idUsuario}.pdf`
  ) {
    const config = { responseType: 'blob' }
    if (idUsuarioSolicitante) {
      config.params = { idUsuarioSolicitante }
    }
    const response = await api.get(`/inventario/activos/reporte-funcionario/${idUsuario}/pdf`, config)
    triggerFileDownload(response.data, nombreArchivo, 'application/pdf')
    return response.data
  },

  /**
   * Obtiene el Blob y URL de previsualización del acta firmada
   * @param {number} idSolicitudDotacion ID del trámite
   */
  async obtenerBlobActaFirmada(idSolicitudDotacion) {
    const response = await api.get(`/inventario/dotaciones/${idSolicitudDotacion}/acta-firmada`, {
      responseType: 'blob'
    })
    const contentType = response.headers?.['content-type'] || 'application/pdf'
    const blob = new Blob([response.data], { type: contentType })
    return {
      blob,
      contentType,
      url: URL.createObjectURL(blob)
    }
  },

  /**
   * Genera planchas A4 de etiquetas Code 128 vectoriales para los activos seleccionados
   * y registra automáticamente el lote en bitacora_auditoria.
   * @param {object} payload { idsActivos: number[], formatoGrilla: '3x8'|'2x7', copiasPorActivo: number, motivo?: string }
   * @returns {Promise<{ blob: Blob, uuid: string|null, filename: string }>}
   */
  async generarPdfEtiquetasMasivasA4(payload) {
    const response = await api.post('/inventario/activos/etiquetas-a4-pdf', payload, {
      responseType: 'blob'
    })
    const blob = response.data instanceof Blob
      ? response.data
      : new Blob([response.data], { type: 'application/pdf' })
    const headers = response.headers || {}
    const uuid = headers['x-bitacora-uuid'] || headers['X-Bitacora-Uuid'] || null
    const contentDisposition = headers['content-disposition'] || headers['Content-Disposition'] || ''
    const matchFilename = contentDisposition.match(/filename="?([^";]+)"?/i)
    const fechaHoy = new Date().toISOString().slice(0, 10).replace(/-/g, '')
    const cant = Array.isArray(payload?.idsActivos) ? payload.idsActivos.length : 0
    const filename = matchFilename ? matchFilename[1] : `Etiquetas_A4_${fechaHoy}_${cant}activos.pdf`
    return { blob, uuid, filename }
  }
}

export default inventarioService
