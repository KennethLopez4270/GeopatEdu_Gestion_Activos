/**
 * Utilidad transversal para disparar la descarga en el navegador de archivos binarios (Blob)
 * generados por el backend (PDFs tamaño Carta de actas y planillas Excel .xlsx).
 *
 * @param {Blob|ArrayBuffer} data Datos binarios del archivo
 * @param {string} filename Nombre del archivo sugerido para guardado
 * @param {string} mimeType Tipo MIME opcional
 */
export function triggerFileDownload(data, filename = 'documento.pdf', mimeType = 'application/pdf') {
  const blob = data instanceof Blob ? data : new Blob([data], { type: mimeType })
  const url = window.URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.setAttribute('download', filename)
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  window.URL.revokeObjectURL(url)
}

