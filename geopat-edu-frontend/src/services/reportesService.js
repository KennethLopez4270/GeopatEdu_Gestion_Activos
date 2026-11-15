import api from './api'

export const reportesService = {
  // Descargar Padrón Oficial de Activos Fijos en PDF Carta
  async descargarPadronActivosPdf(idUe) {
    const response = await api.get('/reportes/padron-activos-pdf', {
      params: idUe ? { idUe } : {},
      responseType: 'blob'
    })
    return response.data
  },

  // Descargar Acta Oficial de Custodia Patrimonial en PDF Carta
  async descargarActaCustodiaPdf(idUe) {
    const response = await api.get('/reportes/acta-custodia-pdf', {
      params: idUe ? { idUe } : {},
      responseType: 'blob'
    })
    return response.data
  },

  // Descargar Informe Técnico de Bajas y Deterioro en PDF Carta
  async descargarBajasDeterioroPdf(idUe) {
    const response = await api.get('/reportes/bajas-deterioro-pdf', {
      params: idUe ? { idUe } : {},
      responseType: 'blob'
    })
    return response.data
  },

  // Descargar Declaración Jurada Anual oficial en PDF Carta
  async descargarDeclaracionJuradaPdf(idDeclaracion) {
    const response = await api.get(`/declaraciones/${idDeclaracion}/pdf-carta`, {
      responseType: 'blob'
    })
    return response.data
  },

  // Verificar autenticidad criptográfica de cualquier documento oficial por UUID
  async verificarUuidCriptografico(uuid) {
    const response = await api.get(`/trazabilidad/verificar-uuid/${uuid}`)
    return response.data
  },

  // Listar UUIDs recientes de la base de datos para pruebas rápidas
  async listarUuidsRecientes() {
    const response = await api.get('/trazabilidad/uuids-recientes')
    return response.data
  }
}

export default reportesService

