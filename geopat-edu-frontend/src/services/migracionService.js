import api from '@/services/api'
import { triggerFileDownload } from '@/utils/downloadHelper'

/**
 * Servicio para el Módulo de Migración Histórica
 * Gestiona la descarga de plantilla Excel, carga masiva multipart/form-data,
 * búsqueda de códigos SISPAM/Berthin, visto bueno de director y homologación UBM (HU-04).
 */
export const migracionService = {
  /**
   * Descarga la plantilla oficial en Excel (.xlsx) dinámica de 2 hojas para el cargado de inventarios históricos
   * y dispara automáticamente la descarga en el navegador.
   * @param {number|null} idUe ID de la Unidad Educativa para filtrar ambientes válidos en la Hoja 2
   */
  async descargarPlantillaExcel(idUe = null) {
    const params = idUe ? { idUe } : {}
    const response = await api.get('/migracion/historico/plantilla-excel', {
      params,
      responseType: 'blob'
    })

    let filename = 'plantilla_inventario_historico_gamlp.xlsx'
    const disposition = response.headers?.['content-disposition'] || response.headers?.get?.('content-disposition')
    if (disposition && disposition.includes('filename=')) {
      const match = disposition.match(/filename=["']?([^"';]+)["']?/)
      if (match && match[1]) {
        filename = match[1].trim()
      }
    } else if (idUe) {
      filename = `Plantilla_Migracion_UE_${idUe}.xlsx`
    }

    triggerFileDownload(
      response.data,
      filename,
      'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    )
    return response.data
  },

  /**
   * Importa y procesa una planilla Excel mediante MultipartFile
   * @param {File} archivoExcel Archivo binario .xlsx
   * @param {object} metadatos Parámetros del acta (usuarioRegistro, macrodistrito, codigoSie, centroEducativo, turno, nombreDirector, ciDirector, fechaDocumentoOriginal)
   */
  async importarPlanillaExcel(archivoExcel, metadatos) {
    const formData = new FormData()
    formData.append('archivoExcel', archivoExcel)

    const params = {
      usuarioRegistro: metadatos.usuarioRegistro,
      macrodistrito: metadatos.macrodistrito,
      codigoSie: metadatos.codigoSie,
      centroEducativo: metadatos.centroEducativo,
      turno: metadatos.turno,
      nombreDirector: metadatos.nombreDirector,
      ciDirector: metadatos.ciDirector
    }

    if (metadatos.fechaDocumentoOriginal) {
      params.fechaDocumentoOriginal = metadatos.fechaDocumentoOriginal
    }

    const response = await api.post('/migracion/historico/lotes/excel', formData, {
      params
    })
    return response.data
  },

  /**
   * Carga un lote histórico mediante JSON DTO (para carga manual interactiva)
   * @param {object} dto LoteHistoricoCreateDTO
   */
  async procesarLoteJson(dto) {
    const response = await api.post('/migracion/historico/lotes', dto)
    return response.data
  },

  /**
   * Lista todos los lotes de migración histórica
   */
  async listarTodosLotes() {
    const response = await api.get('/migracion/historico/lotes')
    return response.data
  },

  /**
   * Busca activos históricos por correlativo o código antiguo (SISPAM, Berthin, etc.)
   * @param {string} valorCodigo Código antiguo buscado
   */
  async buscarPorCodigoAntiguo(valorCodigo) {
    const response = await api.get(`/migracion/historico/buscar-codigo/${encodeURIComponent(valorCodigo)}`)
    return response.data
  },

  /**
   * Vincula un activo histórico rezagado con su nuevo código oficial en el padrón
   * @param {object} dto { idHistoricoActivo, idActivo, observacionesVinculacion, usuarioVinculacion }
   */
  async vincularActivoHistorico(dto) {
    const response = await api.post('/migracion/historico/vincular', dto)
    return response.data
  },

  /**
   * Lista los activos contenidos en un lote histórico específico
   * @param {number} idHistoricoCustodio ID del lote
   */
  async listarPorLoteCustodio(idHistoricoCustodio) {
    const response = await api.get(`/migracion/historico/lotes/${idHistoricoCustodio}/activos`)
    return response.data
  },

  /**
   * Lista el histórico de lotes de actas cargados para una unidad educativa
   * @param {string} codigoSie Código SIE escolar
   */
  async listarLotesPorCodigoSie(codigoSie) {
    const response = await api.get(`/migracion/historico/sie/${codigoSie}/lotes`)
    return response.data
  },

  /**
   * Da el Visto Bueno oficial del Director a una planilla histórica remitida por Secretaría
   * @param {number} idHistoricoCustodio ID del lote
   * @param {number} usuarioDirector ID del usuario director
   */
  async darVistoBuenoDirector(idHistoricoCustodio, usuarioDirector = 4) {
    const response = await api.patch(
      `/migracion/historico/lotes/${idHistoricoCustodio}/visto-bueno-director`,
      null,
      { params: { usuarioDirector } }
    )
    return response.data
  },

  /**
   * Actualiza los datos de un ítem histórico en staging antes de su homologación
   * @param {number} idHistoricoActivo ID del ítem histórico
   * @param {object} dto ItemHistoricoCreateDTO
   */
  async actualizarItemHistorico(idHistoricoActivo, dto) {
    const response = await api.put(`/migracion/historico/activos/${idHistoricoActivo}`, dto)
    return response.data
  },

  /**
   * Homologa un ítem histórico creándolo en el padrón oficial de activos fijos (UBM)
   * @param {object} dto HomologacionItemDTO { idHistoricoActivo, idCatalogo, idAmbiente, codigoPatrimonial, origenAdquisicion, estadoFisico, esOperativo, usuarioCreacion }
   */
  async homologarItemHistorico(dto) {
    const response = await api.post('/migracion/historico/homologar', dto)
    return response.data
  },

  /**
   * Otorga el Visto Bueno oficial de UBM a un lote y da de alta automáticamente todos sus ítems en el padrón
   * @param {number} idHistoricoCustodio ID del lote
   * @param {number} usuarioUbm ID del usuario Administrador UBM
   */
  async darVistoBuenoUbmLote(idHistoricoCustodio, usuarioUbm = 1) {
    const response = await api.patch(
      `/migracion/historico/lotes/${idHistoricoCustodio}/visto-bueno-ubm`,
      null,
      { params: { usuarioUbm } }
    )
    return response.data
  },

  /**
   * Actualiza en lote las correcciones hechas por el Director a los ítems del lote
   * @param {number} idHistoricoCustodio ID del lote
   * @param {Array} items Lista de ítems modificados
   */
  async actualizarItemsLote(idHistoricoCustodio, items) {
    const response = await api.put(`/migracion/historico/lotes/${idHistoricoCustodio}/items`, items)
    return response.data
  },

  /**
   * El Director observa el lote y lo devuelve a Secretaría para correcciones
   * @param {number} idHistoricoCustodio ID del lote
   * @param {number} usuarioDirector ID del Director
   * @param {string} motivoObservacion Motivo de observación
   */
  async observarLoteDirector(idHistoricoCustodio, usuarioDirector, motivoObservacion = '') {
    const response = await api.patch(
      `/migracion/historico/lotes/${idHistoricoCustodio}/observar-director`,
      null,
      { params: { usuarioDirector, motivoObservacion } }
    )
    return response.data
  },

  /**
   * UBM observa el lote en estado 3 y lo devuelve a estado 2 para correcciones
   */
  async observarLoteUbm(idHistoricoCustodio, usuarioUbm, motivo) {
    const response = await api.patch(
      `/migracion/historico/lotes/${idHistoricoCustodio}/observar-ubm`,
      null,
      { params: { usuarioUbm, motivo } }
    )
    return response.data
  },

  /**
   * UBM rechaza y anula definitivamente un lote (estado 5), liberando sus códigos antiguos
   */
  async rechazarLoteUbm(idHistoricoCustodio, usuarioUbm, motivo) {
    const response = await api.patch(
      `/migracion/historico/lotes/${idHistoricoCustodio}/rechazar-ubm`,
      null,
      { params: { usuarioUbm, motivo } }
    )
    return response.data
  }
}

export default migracionService
