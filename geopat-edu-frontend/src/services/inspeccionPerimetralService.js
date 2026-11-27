import api from '@/services/api'

/**
 * Servicio para el Módulo de Inspección Perimetral GPS (PostGIS + OpenPDF).
 * Estrictamente informativo: ninguna operación modifica registros de activos_fijos.
 */
export const inspeccionPerimetralService = {
  async validarUbicacion(payload) {
    const response = await api.post('/inspeccion-perimetral/validar-ubicacion', payload)
    return response.data
  },

  async escaneoLibre(payload) {
    const response = await api.post('/inspeccion-perimetral/escaneo-libre', payload)
    return response.data
  },

  async obtenerPadronAmbiente(idAmbiente) {
    const response = await api.get(`/inspeccion-perimetral/ambiente/${idAmbiente}/padron`)
    return response.data
  },

  async registrarInspeccionAmbiente(idAmbiente, payload) {
    const response = await api.post(`/inspeccion-perimetral/ambiente/${idAmbiente}/registrar-inspeccion`, payload)
    return response.data
  },

  async obtenerResumenUe(idUe) {
    const response = await api.get(`/inspeccion-perimetral/resumen-ue/${idUe}`)
    return response.data
  },

  async listarDiscrepancias(params = {}) {
    const response = await api.get('/inspeccion-perimetral/discrepancias', { params })
    return response.data
  },

  async listarHistorialPorActivo(idActivo) {
    const response = await api.get(`/inspeccion-perimetral/activo/${idActivo}/historial`)
    return response.data
  },

  async descargarConstanciaPdf(idAmbiente) {
    const response = await api.get(`/inspeccion-perimetral/ambiente/${idAmbiente}/constancia-pdf`, {
      responseType: 'blob'
    })
    return response.data
  }
}

export default inspeccionPerimetralService
