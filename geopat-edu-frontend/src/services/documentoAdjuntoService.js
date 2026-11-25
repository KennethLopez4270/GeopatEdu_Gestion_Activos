import api from '@/services/api'
import { triggerFileDownload } from '@/utils/downloadHelper'

function basePath(modulo, idReferencia) {
  if (modulo === 'incorporaciones') {
    return `/inventario/incorporaciones/${idReferencia}`
  }
  return `/trazabilidad/bajas/${idReferencia}`
}

const documentoAdjuntoService = {
  async listarAdjuntos(modulo, idReferencia) {
    const response = await api.get(`${basePath(modulo, idReferencia)}/adjuntos`)
    return response.data
  },

  async subirAdjunto(modulo, idReferencia, { archivo, tipoDocumento = 'OTRO_RESPALDO', descripcion = '' }) {
    const formData = new FormData()
    formData.append('archivo', archivo)
    formData.append('tipoDocumento', tipoDocumento)
    if (descripcion && descripcion.trim()) {
      formData.append('descripcion', descripcion.trim())
    }
    const response = await api.post(`${basePath(modulo, idReferencia)}/adjuntos`, formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  async descargarAdjunto(modulo, idReferencia, adjunto) {
    let url
    if (adjunto?.esLegado || !adjunto?.idAdjunto) {
      url = modulo === 'incorporaciones'
        ? `/inventario/incorporaciones/${idReferencia}/documento-respaldo`
        : `/trazabilidad/bajas/${idReferencia}/expediente-pdf`
    } else {
      url = `${basePath(modulo, idReferencia)}/adjuntos/${adjunto.idAdjunto}/descargar`
    }
    const response = await api.get(url, { responseType: 'blob' })
    const filename = adjunto?.nombreArchivo || `adjunto_${idReferencia}.pdf`
    triggerFileDownload(response.data, filename)
  },

  async eliminarAdjunto(modulo, idReferencia, idAdjunto) {
    await api.delete(`${basePath(modulo, idReferencia)}/adjuntos/${idAdjunto}`)
  }
}

export default documentoAdjuntoService
