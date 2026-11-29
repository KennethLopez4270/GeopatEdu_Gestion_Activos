import api from '@/services/api'
import { triggerFileDownload } from '@/utils/downloadHelper'

/**
 * Servicio para el Cierre de Gestión Anual y Declaraciones Juradas en 3 Etapas (HU-13 / Pantalla 17)
 */
export const declaracionService = {
  /**
   * Lista todas las declaraciones anuales registradas (opcionalmente filtradas por UE)
   * @param {number} [idUe]
   */
  async listarDeclaraciones(idUe) {
    const params = idUe ? { idUe } : {}
    const response = await api.get('/declaraciones', { params })
    return response.data
  },

  /**
   * Etapa 1: Genera el balance patrimonial y emite la Declaración Jurada preliminar con UUID
   * @param {object} dto { idUe, idSieInfraestructura, usuarioDirector, gestion, observacion }
   */
  async generarCierreGestion(dto) {
    const response = await api.post('/declaraciones/generar', dto)
    return response.data
  },

  /**
   * Etapa 2A: Descarga el PDF preliminar en tamaño Carta con membrete GAMLP y recuadros de firma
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
   * Etapa 2B: El Director sube el documento escaneado con firma y sello físico
   * @param {number} idDeclaracion
   * @param {File} archivoSellado
   * @param {number} idUsuario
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
   * Etapa 3A: Descarga el documento escaneado firmado y sellado por el director
   * @param {number} idDeclaracion
   */
  async descargarPdfSelladoCierre(idDeclaracion) {
    const response = await api.get(`/declaraciones/${idDeclaracion}/documento-sellado`, {
      responseType: 'blob'
    })
    triggerFileDownload(response.data, `declaracion_cierre_${idDeclaracion}_sellada.pdf`, 'application/pdf')
    return response.data
  },

  /**
   * Etapa 3B: Dictamen de evaluación y archivado por la UBM (Aprobar/Archivar o Devolver/Observar)
   * @param {number} idDeclaracion
   * @param {object} dto { idUsuarioUbm, aprobado, accion, dictamenUbm, observaciones, archivoContrafirmaPdf }
   */
  async validarCierreUbm(idDeclaracion, dto) {
    if (dto?.archivoContrafirmaPdf) {
      return this.contrafirmarCierreUbm(idDeclaracion, dto)
    }
    const response = await api.patch(`/declaraciones/${idDeclaracion}/validar-ubm`, dto)
    return response.data
  },

  /**
   * Etapa 3B (Doble Firma): Contrafirma obligatoria y sellado definitivo UBM con PDF de ambas firmas
   * @param {number} idDeclaracion
   * @param {object} param1 { idUsuarioUbm, accion, dictamenUbm, archivoContrafirmaPdf }
   */
  async contrafirmarCierreUbm(idDeclaracion, { idUsuarioUbm, accion, dictamenUbm, archivoContrafirmaPdf }) {
    if (archivoContrafirmaPdf) {
      const formData = new FormData()
      formData.append('idUsuarioUbm', idUsuarioUbm)
      formData.append('accion', accion || 'APROBAR')
      formData.append('aprobado', (accion === 'APROBAR' || !accion) ? 'true' : 'false')
      if (dictamenUbm) formData.append('dictamenUbm', dictamenUbm)
      formData.append('archivoContrafirmaPdf', archivoContrafirmaPdf)

      const response = await api.post(`/declaraciones/${idDeclaracion}/contrafirma-ubm`, formData, {
        headers: { 'Content-Type': 'multipart/form-data' }
      })
      return response.data
    } else {
      const payload = {
        idUsuarioUbm,
        accion: accion || 'OBSERVAR',
        aprobado: accion === 'APROBAR',
        dictamenUbm
      }
      const response = await api.patch(`/declaraciones/${idDeclaracion}/validar-ubm`, payload)
      return response.data
    }
  },

  /**
   * Consulta el cuadre y conciliación de inventario físico del edificio vs actas emitidas (UBM)
   * @param {number} idSie ID de infraestructura escolar
   * @param {number} gestion Año fiscal auditado
   */
  async obtenerCuadreEdificio(idSie, gestion) {
    const response = await api.get(`/declaraciones/edificio/${idSie}/cuadre`, {
      params: { gestion }
    })
    return response.data
  },

  /**
   * Control de cumplimiento de Declaraciones Juradas por Unidad Educativa para una gestión (UBM / DME)
   * @param {number} [gestion] Año fiscal a consultar (por defecto año actual)
   */
  async obtenerCumplimientoPorGestion(gestion) {
    const params = gestion ? { gestion } : {}
    const response = await api.get('/declaraciones/cumplimiento-gestion', { params })
    return response.data
  },

  /**
   * Envía un recordatorio oficial UBM al Director Titular de una U.E. con declaración pendiente (Exclusivo UBM Rol 1)
   * @param {number} idUe ID de la Unidad Educativa
   * @param {number} [gestion] Año fiscal
   */
  async enviarRecordatorioDeclaracion(idUe, gestion) {
    const params = gestion ? { gestion } : {}
    const response = await api.post(`/declaraciones/cumplimiento-gestion/${idUe}/recordatorio`, null, { params })
    return response.data
  }
}

export default declaracionService

