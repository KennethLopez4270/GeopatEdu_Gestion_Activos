import api from '@/services/api'
import { triggerFileDownload } from '@/utils/downloadHelper'

/**
 * Servicio para el Módulo de Trazabilidad y Declaraciones Juradas
 * Cubre inspecciones GPS con Geofencing, traslados, traspasos, bajas,
 * generación y descarga de actas PDF tamaño Carta y registro de documentos sellados.
 */
export const trazabilidadService = {
  // ==========================================
  // 1. MOVIMIENTOS E INSPECCIONES IN SITU
  // ==========================================

  /**
   * Registra una inspección física in situ validando Geofencing GPS (HU-08)
   * @param {object} dto { idActivo, usuarioInspector, latitud, longitud, nuevoEstadoFisico, evidenciaFotografica, observaciones }
   */
  async registrarInspeccionGps(dto) {
    const response = await api.post('/trazabilidad/movimientos/inspeccion-gps', dto)
    return response.data
  },

  /**
   * Registra el hallazgo inter-UE de un activo físico perteneciente a otra UE
   * @param {object} dto { idActivo, latitud, longitud, colegioActual, nombreAmbiente, observacion, idUsuarioInspector }
   */
  async registrarHallazgoInterUe(dto) {
    const response = await api.post('/trazabilidad/movimientos/hallazgo-inter-ue', dto)
    return response.data
  },

  /**
   * Solicita o ejecuta un traslado entre ambientes escolares (HU-10)
   * @param {object} dto { idActivo, idsActivos, idAmbienteDestino, usuarioSolicitante, observaciones }
   */
  async solicitarTrasladoAmbiente(dto) {
    const response = await api.post('/trazabilidad/movimientos/traslado', dto)
    return response.data
  },

  /**
   * Alias de solicitud/ejecución de traslado
   */
  async solicitarTraslado(dto) {
    return this.solicitarTrasladoAmbiente(dto)
  },

  /**
   * Lista los movimientos de traslado interno de una Unidad Educativa
   * @param {number} idUe ID de la Unidad Educativa
   */
  async listarMovimientosPorUnidadEducativa(idUe) {
    const response = await api.get(`/trazabilidad/movimientos/unidad-educativa/${idUe}`)
    return response.data
  },

  /**
   * Dictamina o resuelve un movimiento (Aprobación o Rechazo por Director o UBM)
   * @param {number} idMovimiento ID del movimiento
   * @param {object} dto { usuarioAutorizador, aprobado, observaciones, nroResolucionRespaldo }
   */
  async autorizarMovimiento(idMovimiento, dto) {
    const response = await api.patch(`/trazabilidad/movimientos/${idMovimiento}/autorizar`, dto)
    return response.data
  },

  // ==========================================
  // 1.1 RELEVO DE CUSTODIA DIRECTIVA EN 3 ETAPAS
  // ==========================================

  /**
   * Lista todos los expedientes de relevo de custodia directiva
   */
  async listarRelevosCustodia() {
    const response = await api.get('/trazabilidad/relevos')
    return response.data
  },

  /**
   * Etapa 1: Inicia el acta de relevo de custodia directiva escolar
   * @param {object} dto { idUe, idUsuarioSaliente, idUsuarioEntrante, observaciones, idsActivos }
   */
  async iniciarRelevoCustodia(dto) {
    const response = await api.post('/trazabilidad/relevos/iniciar', dto)
    return response.data
  },

  /**
   * Etapa 2A: Descarga el acta oficial preliminar en PDF tamaño Carta
   * @param {number} idMovimiento ID del movimiento de relevo
   */
  async descargarActaConformidadPdf(idMovimiento) {
    const response = await api.get(`/trazabilidad/relevos/${idMovimiento}/acta-conformidad-pdf`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `acta_relevo_custodia_${idMovimiento}.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Etapa 2B: El Director Entrante sube el PDF firmado y sellado
   * @param {number} idMovimiento ID del movimiento de relevo
   * @param {File} archivoFirmado Archivo PDF firmado
   */
  async subirActaFirmadaRelevo(idMovimiento, archivoFirmado) {
    const formData = new FormData()
    formData.append('archivoFirmado', archivoFirmado)

    const response = await api.patch(
      `/trazabilidad/relevos/${idMovimiento}/subir-acta-firmada`,
      formData
    )
    return response.data
  },

  /**
   * Etapa 3: Dictamen final UBM (Homologación o Devolución con Observación)
   * @param {number} idMovimiento ID del movimiento de relevo
   * @param {object} dto { idUsuarioUbm, aprobado, nroResolucion, observaciones }
   */
  async resolverRelevoUbm(idMovimiento, dto) {
    const response = await api.patch(`/trazabilidad/relevos/${idMovimiento}/resolver-ubm`, dto)
    return response.data
  },

  /**
   * Descarga el documento sellado y firmado adjunto al trámite de relevo
   * @param {number} idMovimiento ID del relevo o movimiento de relevo
   */
  async descargarDocumentoSelladoRelevo(idMovimiento) {
    const response = await api.get(`/trazabilidad/relevos/${idMovimiento}/acta-firmada`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `acta_relevo_${idMovimiento}_firmada.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Obtiene el contexto de jurisdicción directiva (Unidad Educativa Titular vs. Saliente en Relevo)
   * @param {number} [idUsuario] ID opcional del Director (se infiere del token JWT si se omite)
   */
  async obtenerMiContextoDirectivo(idUsuario) {
    const params = idUsuario ? { idUsuario } : {}
    const response = await api.get('/trazabilidad/relevos/mi-contexto-directivo', { params })
    return response.data
  },

  /**
   * Obtiene el tablero de control de plazos y reloj legal de 90 días para la UBM
   */
  async obtenerMonitoreoPlazosRelevo() {
    const response = await api.get('/trazabilidad/relevos/monitoreo-plazos')
    return response.data
  },

  // ==========================================
  // 1.2 REPORTES DE DAÑOS Y BAJAS PATRIMONIALES (DIRECTO CON UBM)
  // ==========================================

  /**
   * Lista todos los expedientes de reporte de daño y baja patrimonial
   * @param {number} [idUe] ID opcional de Unidad Educativa para filtrar
   */
  async listarBajas(idUe) {
    const params = idUe ? { idUe } : {}
    const response = await api.get('/trazabilidad/bajas', { params })
    return response.data
  },

  /**
   * Paso 1: Registra el reporte de daño en aula con evidencia fotográfica (Conserje, Secretaría o Director)
   * Acepta DTO JSON o FormData (multipart/form-data) con evidencia fotográfica y expediente PDF opcional.
   * @param {object|FormData} data DTO o FormData
   */
  async reportarDano(data) {
    const isFormData = typeof FormData !== 'undefined' && data instanceof FormData
    const response = await api.post(
      '/trazabilidad/danos/reportar',
      data,
      isFormData ? { headers: { 'Content-Type': 'multipart/form-data' } } : undefined
    )
    return response.data
  },

  /**
   * Paso 2: Visto Bueno del Director Escolar (Solicitar baja UBM o derivar a reparación interna)
   * Acepta DTO JSON o FormData (multipart/form-data) para adjuntar o reemplazar el expediente PDF.
   * @param {number} idMovimiento ID del movimiento de daño/baja
   * @param {object|FormData} data { idUsuarioDirector, accion, observacionesDirectivas, tipoBaja, nuevoEstadoFisico } o FormData
   */
  async vistoBuenoDirector(idMovimiento, data) {
    const isFormData = typeof FormData !== 'undefined' && data instanceof FormData
    const response = await api.patch(
      `/trazabilidad/bajas/${idMovimiento}/visto-bueno-director`,
      data,
      isFormData ? { headers: { 'Content-Type': 'multipart/form-data' } } : undefined
    )
    return response.data
  },

  /**
   * Adjunta o reemplaza el expediente PDF escaneado de un trámite de daño/baja
   * @param {number} idMovimiento ID del movimiento
   * @param {number} idUsuario ID del usuario que sube el archivo
   * @param {File} archivo Archivo PDF (máx 15MB)
   */
  async subirExpedientePdf(idMovimiento, idUsuario, archivo) {
    const formData = new FormData()
    formData.append('archivo', archivo)
    const response = await api.post(
      `/trazabilidad/bajas/${idMovimiento}/expediente-pdf`,
      formData,
      {
        params: { idUsuario },
        headers: { 'Content-Type': 'multipart/form-data' }
      }
    )
    return response.data
  },

  /**
   * Descarga el expediente escaneado PDF del trámite de baja o daño
   * @param {number} idMovimiento ID del movimiento
   * @param {string} [nombreSugerido] Nombre sugerido para guardar el archivo
   * @param {number} [idUsuario] ID opcional del usuario solicitante
   */
  async descargarExpedientePdf(idMovimiento, nombreSugerido, idUsuario) {
    const params = idUsuario ? { idUsuario } : {}
    const response = await api.get(`/trazabilidad/movimientos/${idMovimiento}/expediente-pdf`, {
      params,
      responseType: 'blob'
    })
    const filename = nombreSugerido || `expediente_baja_${idMovimiento}.pdf`
    triggerFileDownload(response.data, filename, 'application/pdf')
    return response.data
  },

  /**
   * Paso 3: Dictamen final de la Unidad de Bienes Municipales (UBM)
   * Acepta DTO JSON o FormData (multipart/form-data) cuando se adjunta el PDF de Resolución Administrativa firmada.
   * @param {number} idMovimiento ID del movimiento de daño/baja
   * @param {object|FormData} data { idUsuarioUbm, aprobado, rechazoDefinitivo, accion, nroResolucion, dictamenUbm, tipoBaja } o FormData
   */
  async resolverBajaUbm(idMovimiento, data) {
    const isFormData = typeof FormData !== 'undefined' && data instanceof FormData
    const response = isFormData
      ? await api.patch(`/trazabilidad/bajas/${idMovimiento}/resolver-ubm`, data, {
          headers: { 'Content-Type': 'multipart/form-data' }
        })
      : await api.patch(`/trazabilidad/bajas/${idMovimiento}/resolver-ubm`, data)
    return response.data
  },

  /**
   * Descarga el Acta / Resolución Oficial de Baja en formato PDF GAMLP (disponible desde pre-aprobación UBM)
   * @param {number} idMovimiento ID del movimiento de baja
   */
  async descargarActaOficialBajaPdf(idMovimiento) {
    const response = await api.get(`/trazabilidad/bajas/${idMovimiento}/acta-oficial-pdf`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `acta_oficial_baja_${idMovimiento}.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Paso Adicional 1 (Director): Sube el Acta Oficial de Baja firmada físicamente por el Director Titular
   * @param {number} idMovimiento ID del movimiento de baja (estado 8)
   * @param {File} archivoPdf Archivo PDF firmado por el Director (<= 15 MB)
   */
  async subirActaBajaDirector(idMovimiento, archivoPdf) {
    const formData = new FormData()
    formData.append('archivo', archivoPdf)
    const response = await api.post(`/trazabilidad/bajas/${idMovimiento}/acta-firmada-director`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  /**
   * Paso Adicional 2 (UBM): Contrafirma obligatoria con PDF final (ambas firmas) para ejecutar baja definitiva, u observar acta
   * @param {number} idMovimiento ID del movimiento de baja (estado 9)
   * @param {object} payload { accion: 'APROBAR'|'OBSERVAR_ACTA', motivoObservacion?, archivoPdf? }
   */
  async finalizarBajaContrafirmaUbm(idMovimiento, { accion = 'APROBAR', motivoObservacion = '', archivoPdf = null } = {}) {
    const formData = new FormData()
    formData.append('accion', accion)
    if (motivoObservacion) {
      formData.append('motivoObservacion', motivoObservacion)
    }
    if (archivoPdf) {
      formData.append('archivo', archivoPdf)
    }
    const response = await api.post(`/trazabilidad/bajas/${idMovimiento}/contrafirma-ubm`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  /**
   * Descarga el Acta Oficial de Baja firmada por el Director (estado 9) o sellada final con ambas firmas (estado 4)
   * @param {number} idMovimiento ID del movimiento de baja
   */
  async descargarActaSelladaBaja(idMovimiento) {
    const response = await api.get(`/trazabilidad/bajas/${idMovimiento}/acta-sellada`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `acta_baja_sellada_${idMovimiento}.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Descarga el Informe Consolidado de Bajas y Deterioro en formato PDF GAMLP
   * @param {number|null} [idUe] ID opcional de Unidad Educativa para filtrar
   */
  async descargarInformeBajasDeterioroPdf(idUe) {
    const params = idUe ? { idUe } : {}
    const response = await api.get('/reportes/bajas-deterioro-pdf', {
      params,
      responseType: 'blob'
    })
    const filename = idUe
      ? `informe_bajas_deterioro_ue_${idUe}.pdf`
      : 'informe_bajas_deterioro_global.pdf'
    triggerFileDownload(response.data, filename, 'application/pdf')
    return response.data
  },

  /**
   * Inicia el traspaso de custodia de uno o más activos (HU-11)
   * @param {object} dto { idsActivos, usuarioEmisor, usuarioReceptor, observaciones }
   */
  async iniciarTraspasoCustodia(dto) {
    const response = await api.post('/trazabilidad/movimientos/traspaso-custodia', dto)
    return response.data
  },

  /**
   * Ejecuta la reasignación masiva institucional de bienes de un director saliente a uno entrante (HU-11)
   * @param {object} dto { idSieInfraestructura, usuarioDirectorSaliente, usuarioDirectorEntrante, usuarioEjecutorUbm, nroResolucionRespaldo, observaciones }
   */
  async ejecutarReasignacionMasiva(dto) {
    const response = await api.post('/trazabilidad/movimientos/reasignacion-masiva', dto)
    return response.data
  },

  /**
   * Inicia la solicitud de baja congelando el activo (HU-12)
   * @param {object} dto { idActivo, usuarioSolicitante, fotografiaEvidencia, observaciones }
   */
  async solicitarBajaActivo(dto) {
    const response = await api.post('/trazabilidad/movimientos/solicitud-baja', dto)
    return response.data
  },

  /**
   * Aprueba o rechaza una resolución de movimiento con documento administrativo sellado en PDF
   * @param {number} idMovimiento ID del movimiento
   * @param {object} params { usuarioAutorizador, aprobado, nuevoEstadoMovimiento, nroResolucionRespaldo, observaciones }
   * @param {File} archivoSellado Archivo PDF escaneado con firmas
   */
  async autorizarMovimientoConArchivo(idMovimiento, params, archivoSellado) {
    const formData = new FormData()
    if (archivoSellado) {
      formData.append('archivoSellado', archivoSellado)
    }

    const queryParams = {
      usuarioAutorizador: params.usuarioAutorizador,
      aprobado: params.aprobado
    }
    if (params.nuevoEstadoMovimiento) queryParams.nuevoEstadoMovimiento = params.nuevoEstadoMovimiento
    if (params.nroResolucionRespaldo) queryParams.nroResolucionRespaldo = params.nroResolucionRespaldo
    if (params.observaciones) queryParams.observaciones = params.observaciones

    const response = await api.post(
      `/trazabilidad/movimientos/${idMovimiento}/autorizar-con-archivo`,
      formData,
      {
        params: queryParams,
        headers: { 'Content-Type': 'multipart/form-data' }
      }
    )
    return response.data
  },

  /**
   * Obtiene la línea de tiempo cronológica completa de un activo (HU-09)
   * @param {number} idActivo ID del activo
   */
  async obtenerHistorialActivo(idActivo) {
    const response = await api.get(`/trazabilidad/movimientos/activo/${idActivo}/historial`)
    return response.data
  },

  async listarHistorialPorActivo(idActivo) {
    return this.obtenerHistorialActivo(idActivo)
  },

  /**
   * Descarga el acta PDF borrador oficial en tamaño Carta previo a su firma
   * @param {number} idMovimiento ID del movimiento
   */
  async descargarActaBorradorMovimiento(idMovimiento) {
    const response = await api.get(`/trazabilidad/movimientos/${idMovimiento}/acta-pdf-borrador`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `acta_movimiento_${idMovimiento}.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Descarga el documento PDF sellado y firmado formalmente de un movimiento
   * @param {number} idMovimiento ID del movimiento
   */
  async descargarDocumentoSelladoMovimiento(idMovimiento) {
    const response = await api.get(`/trazabilidad/movimientos/${idMovimiento}/documento-sellado`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `movimiento_${idMovimiento}_sellado.pdf`, 'application/pdf')
    return response.data
  },

  // ==========================================
  // 2. DECLARACIONES JURADAS Y SELLADO DIGITAL
  // ==========================================

  /**
   * Emite una Declaración Jurada digital con UUID, congelando el inventario escolar (HU-13)
   * Si no se provee documentoPdf, el backend genera automáticamente el PDF en tamaño Carta con OpenPDF.
   * @param {object} dto { idSieInfraestructura, usuarioDirector, tipoActa, documentoPdf }
   */
  async emitirDeclaracionJurada(dto) {
    const response = await api.post('/trazabilidad/declaraciones-juradas', dto)
    return response.data
  },

  /**
   * Cierra y sella la Declaración Jurada adjuntando el PDF físico firmado y sellado
   * @param {number} idDeclaracion ID de la declaración
   * @param {number} usuarioEjecutor ID del funcionario responsable
   * @param {File} archivoSellado Archivo PDF firmado
   */
  async sellarDeclaracionConArchivo(idDeclaracion, usuarioEjecutor, archivoSellado) {
    const formData = new FormData()
    formData.append('archivoSellado', archivoSellado)

    const response = await api.post(
      `/trazabilidad/declaraciones-juradas/${idDeclaracion}/sellar-archivo`,
      formData,
      {
        params: { usuarioEjecutor },
        headers: { 'Content-Type': 'multipart/form-data' }
      }
    )
    return response.data
  },

  /**
   * Verificación pública de autenticidad de una Declaración Jurada mediante su código UUID (HU-13)
   * @param {string} uuid Código UUID de verificación (36 caracteres)
   */
  async verificarDeclaracionUuid(uuid) {
    const response = await api.get(`/trazabilidad/declaraciones-juradas/verificar/${encodeURIComponent(uuid)}`)
    return response.data
  },

  /**
   * Lista las declaraciones juradas de un predio escolar
   * @param {number} idSieInfraestructura ID del predio
   */
  async listarDeclaracionesPorEdificio(idSieInfraestructura) {
    const response = await api.get(`/trazabilidad/declaraciones-juradas/edificio/${idSieInfraestructura}`)
    return response.data
  },

  /**
   * Lista las declaraciones juradas selladas de un predio escolar
   * @param {number} idSieInfraestructura ID del predio
   */
  async listarDeclaracionesSelladas(idSieInfraestructura) {
    const response = await api.get(`/trazabilidad/declaraciones-juradas/edificio/${idSieInfraestructura}/selladas`)
    return response.data
  },

  /**
   * Descarga el PDF original generado por el sistema de la Declaración Jurada
   * @param {number} idDeclaracion ID de la declaración
   */
  async descargarPdfOriginalDeclaracion(idDeclaracion) {
    const response = await api.get(`/trazabilidad/declaraciones-juradas/${idDeclaracion}/pdf-original`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `declaracion_${idDeclaracion}_original.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Descarga el PDF sellado físicamente y escaneado de la Declaración Jurada
   * @param {number} idDeclaracion ID de la declaración
   */
  async descargarPdfSelladoDeclaracion(idDeclaracion) {
    const response = await api.get(`/trazabilidad/declaraciones-juradas/${idDeclaracion}/pdf-sellado`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `declaracion_${idDeclaracion}_sellado.pdf`, 'application/pdf')
    return response.data
  },

  // ==========================================
  // 3. INSPECCIÓN FÍSICA IN SITU CON GEOCERCA GPS (HU-08 / PANTALLA 16)
  // ==========================================

  /**
   * Registra la inspección física in situ de un aula completa validando coordenadas GPS
   * @param {object} dto { idAmbiente, usuarioInspector, latitud, longitud, observaciones, items }
   */
  async registrarInspeccionAula(dto) {
    const response = await api.post('/trazabilidad/inspecciones', dto)
    return response.data
  },

  /**
   * Lista el histórico de inspecciones físicas georreferenciadas
   * @param {number} [idUe]
   */
  async listarInspecciones(idUe) {
    const params = idUe ? { idUe } : {}
    const response = await api.get('/trazabilidad/inspecciones', { params })
    return response.data
  },

  // ==========================================
  // 4. CIERRE DE GESTIÓN ANUAL EN 3 ETAPAS (HU-13 / PANTALLA 17)
  // ==========================================

  /**
   * Lista las declaraciones anuales de cierre de gestión
   * @param {number} [idUe]
   */
  async listarDeclaracionesCierre(idUe) {
    const params = idUe ? { idUe } : {}
    const response = await api.get('/declaraciones', { params })
    return response.data
  },

  /**
   * Etapa 1: Genera el Cierre de Gestión Anual y emite la Declaración Jurada preliminar con UUID
   * @param {object} dto
   */
  async generarCierreGestion(dto) {
    const response = await api.post('/declaraciones/generar', dto)
    return response.data
  },

  /**
   * Etapa 2A: Descarga el PDF preliminar en tamaño Carta con membrete GAMLP
   * @param {number} idDeclaracion
   */
  async descargarPdfCartaCierre(idDeclaracion) {
    const response = await api.get(`/declaraciones/${idDeclaracion}/pdf-carta`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `declaracion_cierre_${idDeclaracion}.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Etapa 2B: El Director sube el documento escaneado firmado y sellado físicamente
   * @param {number} idDeclaracion
   * @param {File} archivoSellado
   * @param {number} [idUsuario]
   */
  async subirPdfSelladoCierre(idDeclaracion, archivoSellado, idUsuario) {
    const formData = new FormData()
    formData.append('archivoSellado', archivoSellado)
    if (idUsuario) {
      formData.append('idUsuario', idUsuario)
    }

    const response = await api.patch(
      `/declaraciones/${idDeclaracion}/subir-pdf-sellado`,
      formData,
      {
        headers: { 'Content-Type': 'multipart/form-data' }
      }
    )
    return response.data
  },

  /**
   * Etapa 3A: Descarga el documento escaneado con firma y sello físico
   * @param {number} idDeclaracion
   */
  async descargarPdfSelladoCierre(idDeclaracion) {
    const response = await api.get(`/declaraciones/${idDeclaracion}/documento-sellado`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `declaracion_cierre_${idDeclaracion}_firmada.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Etapa 3B: Dictamen de evaluación formal por la UBM (Aprobar y Archivar o Devolver)
   * @param {number} idDeclaracion
   * @param {object} dto { idUsuarioUbm, aprobado, dictamenUbm, observaciones }
   */
  async validarCierreUbm(idDeclaracion, dto) {
    const response = await api.patch(`/declaraciones/${idDeclaracion}/validar-ubm`, dto)
    return response.data
  },

  /**
   * Consulta el cuadre y conciliación de inventario del edificio vs actas emitidas (UBM)
   * @param {number} idSie ID de infraestructura escolar
   * @param {number} gestion Año fiscal auditado
   */
  async obtenerCuadreEdificio(idSie, gestion) {
    const response = await api.get(`/trazabilidad/declaraciones/edificio/${idSie}/cuadre`, {
      params: { gestion }
    })
    return response.data
  }
}

export default trazabilidadService

