import api from '@/services/api'

/**
 * Servicio para el módulo "Mi Personal" (Exclusivo Director Titular - Rol 4).
 * Permite vincular o desvincular Secretarías (Rol 5) y Conserjes (Rol 6)
 * previamente registrados por la UBM sin Unidad Educativa asignada.
 */
export const personalService = {
  async obtenerMiPersonal() {
    const response = await api.get('/usuarios/mi-personal')
    return response.data
  },

  async registrarPersonal(dto) {
    const response = await api.post('/usuarios/mi-personal/registrar', dto)
    return response.data
  },

  async actualizarPersonal(idUsuario, dto) {
    const response = await api.put(`/usuarios/mi-personal/${idUsuario}`, dto)
    return response.data
  },

  async vincularPersonal(idUsuario) {
    const response = await api.post(`/usuarios/mi-personal/vincular/${idUsuario}`)
    return response.data
  },

  async desvincularPersonal(idUsuario) {
    const response = await api.delete(`/usuarios/mi-personal/desvincular/${idUsuario}`)
    return response.data
  }
}

export default personalService
