import api from '@/services/api'
import { triggerFileDownload } from '@/utils/downloadHelper'

const transferenciaCustodiaService = {
  async crearTransferencia(dto) {
    const response = await api.post('/transferencias-custodia', dto)
    return response.data
  },

  async listarTransferencias(params = {}) {
    const response = await api.get('/transferencias-custodia', { params })
    return response.data
  },

  async obtenerDetalle(idTransferencia) {
    const response = await api.get(`/transferencias-custodia/${idTransferencia}`)
    return response.data
  },

  async descargarActaPdf(idTransferencia, codigoActa) {
    const response = await api.get(`/transferencias-custodia/${idTransferencia}/acta-pdf`, {
      responseType: 'blob'
    })
    const filename = codigoActa
      ? `Acta_Transferencia_${codigoActa}.pdf`
      : `Acta_Transferencia_${idTransferencia}.pdf`
    triggerFileDownload(response.data, filename)
  },

  async subirActaFirmada(idTransferencia, archivo) {
    const formData = new FormData()
    formData.append('archivo', archivo)
    const response = await api.post(`/transferencias-custodia/${idTransferencia}/acta-firmada`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  async descargarActaFirmada(idTransferencia, nombreArchivo) {
    const response = await api.get(`/transferencias-custodia/${idTransferencia}/acta-firmada`, {
      responseType: 'blob'
    })
    const filename = nombreArchivo || `Acta_Firmada_${idTransferencia}.pdf`
    triggerFileDownload(response.data, filename)
  },

  async validarRespaldoUbm(idTransferencia, { decision, observacion } = {}) {
    const response = await api.post(`/transferencias-custodia/${idTransferencia}/validar-respaldo-ubm`, {
      decision,
      observacion
    })
    return response.data
  }
}

export default transferenciaCustodiaService
