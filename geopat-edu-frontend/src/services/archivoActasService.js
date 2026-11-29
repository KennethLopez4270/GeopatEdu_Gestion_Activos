import api from './api'

export const archivoActasService = {
  async listarArchivoActas(filtros = {}) {
    const params = {}
    if (filtros.tipoActo && filtros.tipoActo !== 'TODOS') params.tipoActo = filtros.tipoActo
    if (filtros.estadoDocumental && filtros.estadoDocumental !== 'TODOS') params.estadoDocumental = filtros.estadoDocumental
    if (filtros.idUe) params.idUe = filtros.idUe
    if (filtros.gestion && filtros.gestion !== 'TODAS') params.gestion = filtros.gestion
    if (filtros.q && String(filtros.q).trim()) params.q = String(filtros.q).trim()
    const { data } = await api.get('/archivo-actas', { params })
    return data
  },

  async obtenerBlobPdfActa(tipoActo, idRegistro, variante = 'FIRMADO') {
    const response = await api.get(`/archivo-actas/${tipoActo}/${idRegistro}/pdf`, {
      params: { variante },
      responseType: 'blob'
    })
    return response.data
  }
}

export default archivoActasService
