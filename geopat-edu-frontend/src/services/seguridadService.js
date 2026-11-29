import api from '@/services/api'

/**
 * Servicio para el Módulo de Seguridad y Auditoría
 * Gestiona personal custodio, roles, bajas lógicas y bitácora inmutable.
 */
export const seguridadService = {
  /**
   * Obtiene la lista de usuarios activos para acceso de demostración en login (HU-01)
   */
  async obtenerUsuariosDemostracion() {
    const response = await api.get('/seguridad/usuarios/acceso-demostracion')
    return response.data
  },

  /**
   * Lista usuarios activos del sistema aplicando jurisdicción opcional
   * @param {object} params { idUsuarioSolicitante, rolSolicitante, idUeSolicitante }
   */
  async listarUsuarios(params = {}) {
    const response = await api.get('/seguridad/usuarios', { params })
    return response.data
  },

  /**
   * Registra un nuevo usuario institucional con hash BCrypt
   * @param {object} dto { carnetIdentidad, nombres, apellidos, password, rol, idUe, usuarioCreacion }
   */
  async registrarUsuario(dto) {
    const response = await api.post('/seguridad/usuarios', dto)
    return response.data
  },

  /**
   * Actualiza los datos de un usuario activo (contraseña opcional)
   * @param {number} idUsuario ID del usuario a editar
   * @param {object} dto { carnetIdentidad, nombres, apellidos, password, rol, idUe, usuarioModificacion }
   */
  async actualizarUsuario(idUsuario, dto) {
    const response = await api.put(`/seguridad/usuarios/${idUsuario}`, dto)
    return response.data
  },

  /**
   * Lista el Personal de Apoyo (Roles 5 y 6, vinculados y libres) para el apartado exclusivo UBM
   * @param {object} params { idUsuarioSolicitante }
   */
  async listarPersonalApoyo(params = {}) {
    const response = await api.get('/seguridad/usuarios/personal-apoyo', { params })
    return response.data
  },

  /**
   * Actualiza datos, cargo {5,6} y asignación/traslado/desvinculación de U.E. de Personal de Apoyo (UBM)
   * @param {number} idUsuario ID del funcionario (Rol 5 o 6)
   * @param {object} dto { carnetIdentidad, nombres, apellidos, password, rol, idUe, usuarioModificacion }
   */
  async actualizarPersonalApoyo(idUsuario, dto) {
    const response = await api.put(`/seguridad/usuarios/personal-apoyo/${idUsuario}`, dto)
    return response.data
  },

  /**
   * Aplica baja lógica a un funcionario de Personal de Apoyo (Rol 5 o 6) desde UBM
   */
  async darBajaPersonalApoyo(idUsuario, usuarioModificacion) {
    const params = usuarioModificacion != null ? { usuarioModificacion } : {}
    const response = await api.patch(
      `/seguridad/usuarios/personal-apoyo/${idUsuario}/baja`,
      null,
      { params }
    )
    return response.data
  },

  /**
   * Reactiva a un funcionario de Personal de Apoyo (Rol 5 o 6) desde UBM validando cupo
   */
  async reactivarPersonalApoyo(idUsuario, usuarioModificacion) {
    const params = usuarioModificacion != null ? { usuarioModificacion } : {}
    const response = await api.patch(
      `/seguridad/usuarios/personal-apoyo/${idUsuario}/reactivar`,
      null,
      { params }
    )
    return response.data
  },

  /**
   * Ejecuta la baja lógica o reactivación de un usuario
   * @param {number} idUsuario ID del usuario
   * @param {boolean} marcaBaja Indicador de estado (true: dar de baja, false: reactivar)
   * @param {number} [usuarioModificacion] ID del administrador que ejecuta la acción (opcional; el backend prioriza el JWT)
   */
  async cambiarEstadoUsuario(idUsuario, marcaBaja = true, usuarioModificacion) {
    if (marcaBaja === false) {
      const params = usuarioModificacion != null ? { usuarioModificacion } : {}
      const response = await api.patch(
        `/seguridad/usuarios/${idUsuario}/reactivar`,
        null,
        { params }
      )
      return response.data
    }
    const params = usuarioModificacion != null
      ? { usuarioModificacion, marcaBaja: true }
      : { marcaBaja: true }
    const response = await api.patch(
      `/seguridad/usuarios/${idUsuario}/baja`,
      null,
      { params }
    )
    return response.data
  },

  /**
   * Reactiva a un usuario previamente dado de baja lógica
   * @param {number} idUsuario ID del usuario
   * @param {number} [usuarioModificacion] ID del administrador que ejecuta la acción (opcional; el backend prioriza el JWT)
   */
  async reactivarUsuario(idUsuario, usuarioModificacion) {
    const params = usuarioModificacion != null ? { usuarioModificacion } : {}
    const response = await api.patch(
      `/seguridad/usuarios/${idUsuario}/reactivar`,
      null,
      { params }
    )
    return response.data
  },

  /**
   * Obtiene la bitácora de auditoría asociada a un usuario específico
   * @param {number} idUsuario ID del usuario
   */
  async listarBitacoraPorUsuario(idUsuario) {
    const response = await api.get(`/seguridad/bitacora/usuario/${idUsuario}`)
    return response.data
  },

  /**
   * Busca un evento en la bitácora inmutable por su código UUID de respaldo
   * @param {string} uuid Código UUID de verificación (36 caracteres)
   */
  async buscarBitacoraPorUuid(uuid) {
    const response = await api.get(`/seguridad/bitacora/uuid/${uuid}`)
    return response.data
  },

  /**
   * Lista todos los eventos registrados en la bitácora de auditoría, con filtro opcional por fechas (YYYY-MM-DD)
   * @param {{ fechaDesde?: string, fechaHasta?: string }} [filtros]
   */
  async listarBitacoraGeneral(filtros = {}) {
    const params = {}
    if (filtros?.fechaDesde) params.fechaDesde = filtros.fechaDesde
    if (filtros?.fechaHasta) params.fechaHasta = filtros.fechaHasta
    const response = Object.keys(params).length > 0
      ? await api.get('/seguridad/bitacora', { params })
      : await api.get('/seguridad/bitacora')
    return response.data
  },

  /**
   * Permite al usuario autenticado cambiar su propia contraseña (identidad extraída del JWT)
   * @param {object} payload { passwordActual, passwordNueva, confirmacionPassword }
   */
  async cambiarMiContrasena(payload) {
    const response = await api.patch('/seguridad/usuarios/mi-contrasena', payload)
    return response.data
  },

  /**
   * Restablece la contraseña de un usuario activo a Password123! (exclusivo Admin UBM Rol 1)
   * @param {number} idUsuario ID del usuario a restablecer
   * @param {number} [usuarioModificacion] ID del administrador UBM (opcional; el backend prioriza el JWT)
   */
  async restablecerContrasena(idUsuario, usuarioModificacion) {
    const params = usuarioModificacion != null ? { usuarioModificacion } : {}
    const response = await api.patch(
      `/seguridad/usuarios/${idUsuario}/restablecer-contrasena`,
      null,
      { params }
    )
    return response.data
  },

  /**
   * Valida un token JWT con el backend verificando su vigencia y claims
   * @param {string} token Cadena JWT a evaluar
   */
  async validarToken(token) {
    const response = await api.get('/seguridad/usuarios/validar-token', { params: { token } })
    return response.data
  }
}

export default seguridadService

