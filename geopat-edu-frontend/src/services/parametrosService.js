import api from '@/services/api'

/**
 * Servicio para el Módulo de Parámetros y Notificaciones
 * Mapea las operaciones de catálogos y avisos transversales de GEOPAT-EDU.
 */
export const parametrosService = {
  /**
   * Obtiene la lista de conceptos activos pertenecientes a un grupo específico
   * @param {number} grupoId Identificador numérico del grupo de conceptos
   */
  async listarConceptosPorGrupo(grupoId) {
    const response = await api.get(`/parametros/conceptos/grupo/${grupoId}`)
    return response.data
  },

  /**
   * Registra un nuevo concepto paramétrico en el catálogo
   * @param {object} dto { grupoId, codigo, descripcion }
   */
  async crearConcepto(dto) {
    const response = await api.post('/parametros/conceptos', dto)
    return response.data
  },

  /**
   * Obtiene las alertas activas no leídas para un usuario y su rol
   * @param {number} idUsuario ID del usuario autenticado
   * @param {number} rol ID del rol del usuario (opcional, default 0)
   */
  async listarNotificacionesUsuario(idUsuario, rol = 0) {
    const response = await api.get(`/parametros/notificaciones/usuario/${idUsuario}/rol/${rol}`)
    return response.data
  },

  /**
   * Obtiene las alertas destinadas a un rol específico
   * @param {number} rol Identificador del rol
   */
  async listarNotificacionesRol(rol) {
    const response = await api.get(`/parametros/notificaciones/usuario/0/rol/${rol}`)
    return response.data
  },

  /**
   * Marca una notificación como leída
   * @param {number} idNotificacion ID único de la notificación
   */
  async marcarNotificacionLeida(idNotificacion) {
    const response = await api.patch(`/parametros/notificaciones/${idNotificacion}/leer`)
    return response.data
  }
}

export default parametrosService

