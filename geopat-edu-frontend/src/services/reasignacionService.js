import api from './api'

export const reasignacionService = {
  /**
   * Obtiene el listado de unidades educativas con directores actuales
   */
  async obtenerUnidades() {
    const response = await api.get('/ubm/reasignacion-directores/unidades')
    return response.data
  },

  /**
   * Obtiene el listado de directores activos disponibles (Rol 4)
   */
  async obtenerDirectoresDisponibles() {
    const response = await api.get('/ubm/reasignacion-directores/directores-disponibles')
    return response.data
  },

  /**
   * Descarga la plantilla CSV
   */
  async descargarPlantillaCsv() {
    const response = await api.get('/ubm/reasignacion-directores/plantilla-csv', {
      responseType: 'blob'
    })
    const url = window.URL.createObjectURL(new Blob([response.data], { type: 'text/csv;charset=utf-8;' }))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'plantilla_reasignacion_directores.csv')
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  },

  /**
   * Descarga la plantilla Excel (.xlsx)
   */
  async descargarPlantillaXlsx() {
    const response = await api.get('/ubm/reasignacion-directores/plantilla-xlsx', {
      responseType: 'blob'
    })
    const url = window.URL.createObjectURL(new Blob([response.data], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    }))
    const link = document.createElement('a')
    link.href = url
    link.setAttribute('download', 'plantilla_reasignacion_directores.xlsx')
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
  },

  /**
   * Sube un archivo CSV o XLSX para análisis y validación previa
   * @param {File} archivo
   */
  async validarArchivo(archivo) {
    const formData = new FormData()
    formData.append('archivo', archivo)
    const response = await api.post('/ubm/reasignacion-directores/validar-archivo', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    return response.data
  },

  /**
   * Valida un listado manual de filas seleccionadas por interfaz
   * @param {Array} filas
   */
  async validarLote(filas) {
    const response = await api.post('/ubm/reasignacion-directores/validar', filas)
    return response.data
  },

  /**
   * Ejecuta atómicamente la reasignación de directores aprobada
   * @param {object} payload
   */
  async ejecutarReasignacion(payload) {
    const response = await api.post('/ubm/reasignacion-directores/ejecutar', payload)
    return response.data
  },

  /**
   * Obtiene el historial de reasignaciones realizadas
   */
  async obtenerHistorial() {
    const response = await api.get('/ubm/reasignacion-directores/historial')
    return response.data
  }
}

export default reasignacionService
