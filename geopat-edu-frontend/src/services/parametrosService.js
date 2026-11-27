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
   * Lista las categorías activas de bienes (conceptos grupo_id = 6) con conteo de bienes en catálogo
   */
  async listarCategoriasBienes() {
    const response = await api.get('/parametros/conceptos/categorias-bienes')
    return response.data
  },

  /**
   * Registra una nueva categoría de bienes en conceptos (grupo_id = 6). Exclusivo ADMIN_UBM (Rol 1).
   * @param {object} payload { descripcion, usuarioOperador? }
   */
  async crearCategoriaBien(payload) {
    const response = await api.post('/parametros/conceptos/categorias-bienes', payload)
    return response.data
  },

  /**
   * Actualiza la descripción de una categoría de bienes existente. Exclusivo ADMIN_UBM (Rol 1).
   * @param {number} conceptoId ID del registro en conceptos
   * @param {object} payload { descripcion, usuarioOperador? }
   */
  async actualizarCategoriaBien(conceptoId, payload) {
    const response = await api.put(`/parametros/conceptos/categorias-bienes/${conceptoId}`, payload)
    return response.data
  },

  /**
   * Lista los tipos de baja patrimonial activos (conceptos grupo_id = 17) con conteo de activos asociados
   */
  async listarTiposBaja() {
    const response = await api.get('/parametros/conceptos/tipos-baja')
    return response.data
  },

  /**
   * Registra un nuevo tipo de baja patrimonial en conceptos (grupo_id = 17). Exclusivo ADMIN_UBM (Rol 1).
   * @param {object} payload { descripcion, usuarioOperador? }
   */
  async crearTipoBaja(payload) {
    const response = await api.post('/parametros/conceptos/tipos-baja', payload)
    return response.data
  },

  /**
   * Actualiza la descripción de un tipo de baja patrimonial existente. Exclusivo ADMIN_UBM (Rol 1).
   * @param {number} conceptoId ID del registro en conceptos
   * @param {object} payload { descripcion, usuarioOperador? }
   */
  async actualizarTipoBaja(conceptoId, payload) {
    const response = await api.put(`/parametros/conceptos/tipos-baja/${conceptoId}`, payload)
    return response.data
  },

  /**
   * Obtiene las alertas activas no leídas del operador autenticado según su JWT
   */
  async listarMisNotificaciones() {
    const response = await api.get('/parametros/notificaciones/mias')
    return response.data
  },

  /**
   * Obtiene el conteo de alertas no leídas del operador autenticado según su JWT
   */
  async contarNoLeidas() {
    const response = await api.get('/parametros/notificaciones/mias/no-leidas/count')
    return response.data
  },

  /**
   * Marca en lote todas las notificaciones no leídas del operador autenticado
   */
  async marcarTodasLeidas() {
    const response = await api.patch('/parametros/notificaciones/leer-todas')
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

