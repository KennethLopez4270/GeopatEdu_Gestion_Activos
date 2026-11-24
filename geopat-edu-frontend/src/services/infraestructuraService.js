import api from '@/services/api'

/**
 * Servicio para el Módulo de Infraestructura
 * Gestiona subalcaldías, distritos, predios escolares SIE, geocercas, colegios y ambientes.
 */
export const infraestructuraService = {
  /**
   * Lista las subalcaldías del municipio de La Paz
   */
  async listarSubalcaldias() {
    const response = await api.get('/infraestructura/edificios/subalcaldias')
    return response.data
  },

  /**
   * Lista los distritos municipales de una subalcaldía
   * @param {number} idSubalcaldia ID de la subalcaldía
   */
  async listarDistritosPorSubalcaldia(idSubalcaldia) {
    const response = await api.get(`/infraestructura/edificios/subalcaldias/${idSubalcaldia}/distritos`)
    return response.data
  },

  /**
   * Lista todos los edificios e infraestructuras escolares activas
   */
  async listarEdificios() {
    const response = await api.get('/infraestructura/edificios')
    return response.data
  },

  /**
   * Registra un nuevo edificio escolar con su polígono geográfico WKT
   * @param {object} dto { codigoSieInfraestructura, nombreEdificio, areaPoligonoGps, idDistrito, usuarioCreacion }
   */
  async crearEdificio(dto) {
    const response = await api.post('/infraestructura/edificios', dto)
    return response.data
  },

  /**
   * Actualiza un edificio escolar existente (UBM Rol 1 o DME Rol 3)
   * @param {number} idSieInfraestructura ID del predio
   * @param {object} dto { codigoSieInfraestructura, nombreEdificio, areaPoligonoGps, idDistrito, idUeResponsable, usuarioModificacion, observaciones }
   */
  async actualizarEdificio(idSieInfraestructura, dto) {
    const response = await api.put(`/infraestructura/edificios/${idSieInfraestructura}`, dto)
    return response.data
  },

  /**
   * Valida si un par de coordenadas GPS se encuentra dentro de la geocerca perimetral escolar (HU-08)
   * @param {number} idSieInfraestructura ID del predio
   * @param {number} latitud Latitud geográfica
   * @param {number} longitud Longitud geográfica
   */
  async validarPerimetroGps(idSieInfraestructura, latitud, longitud) {
    const response = await api.post('/infraestructura/edificios/validar-geofencing', {
      idSieInfraestructura,
      latitud,
      longitud
    })
    return response.data
  },

  /**
   * Alias de validación de ubicación GPS dentro de la geocerca perimetral
   */
  async validarUbicacionGps(idSieInfraestructura, latitud, longitud) {
    return this.validarPerimetroGps(idSieInfraestructura, latitud, longitud)
  },

  /**
   * Lista todas las unidades educativas registradas en el municipio
   */
  async listarTodasUnidades() {
    try {
      const response = await api.get('/infraestructura/unidades-educativas')
      if (Array.isArray(response.data) && response.data.length > 0) {
        return response.data
      }
    } catch (e) {
      console.warn('Aviso al consultar /infraestructura/unidades-educativas:', e)
    }

    // Fallback: Recorrer edificios y aplanar sus unidades educativas para garantizar datos
    try {
      const edificiosResp = await api.get('/infraestructura/edificios')
      if (Array.isArray(edificiosResp.data) && edificiosResp.data.length > 0) {
        const promesas = edificiosResp.data.map(ed =>
          api.get(`/infraestructura/unidades-educativas/edificio/${ed.idSieInfraestructura}`)
            .then(r => r.data)
            .catch(() => [])
        )
        const resultados = await Promise.all(promesas)
        const consolidado = resultados.flat()
        if (consolidado.length > 0) {
          return consolidado
        }
      }
    } catch (e) {
      console.warn('Aviso en fallback de unidades educativas:', e)
    }

    return []
  },

  /**
   * Alias explícito para garantizar que el listado de unidades educativas nunca aparezca vacío
   */
  async listarTodasLasUnidadesEducativas() {
    return this.listarTodasUnidades()
  },

  async listarTodasLasUnidades() {
    return this.listarTodasUnidades()
  },

  /**
   * Lista las unidades educativas que funcionan en un edificio escolar específico
   * @param {number} idSieInfraestructura ID del predio
   */
  async listarUnidadesPorEdificio(idSieInfraestructura) {
    const response = await api.get(`/infraestructura/unidades-educativas/edificio/${idSieInfraestructura}`)
    return response.data
  },

  /**
   * Designa la Unidad Educativa responsable de los ambientes compartidos de un edificio escolar (HU-02 / UBM)
   * @param {number} idSieInfraestructura ID del predio
   * @param {object} dto { idUeResponsable, usuarioUbm, observaciones }
   */
  async designarResponsableCompartido(idSieInfraestructura, dto) {
    const response = await api.put(`/infraestructura/edificios/${idSieInfraestructura}/responsable-compartido`, dto)
    return response.data
  },

  /**
   * Registra una nueva unidad educativa asociada a un predio escolar
   * @param {object} dto { idSieInfraestructura, nombreColegio, codigoSieAcademico, turno, nivelEducativo, cantidadEstudiantes, usuarioCreacion }
   */
  async crearUnidadEducativa(dto) {
    const response = await api.post('/infraestructura/unidades-educativas', dto)
    return response.data
  },

  /**
   * Actualiza una unidad educativa existente (UBM Rol 1 o DME Rol 3)
   * @param {number} idUe ID de la Unidad Educativa
   * @param {object} dto { nombreColegio, codigoSieAcademico, turno, nivelEducativo, cantidadEstudiantes, usuarioModificacion }
   */
  async actualizarUnidadEducativa(idUe, dto) {
    const response = await api.put(`/infraestructura/unidades-educativas/${idUe}`, dto)
    return response.data
  },

  /**
   * Designa o cambia el Director Titular (Rol 4) de una Unidad Educativa (Exclusivo Rol 1 UBM)
   */
  async designarDirectorTitular(idUe, dto) {
    const response = await api.put(`/infraestructura/unidades-educativas/${idUe}/director-titular`, dto)
    return response.data
  },

  /**
   * Lista todos los ambientes activos del municipio (para Administradores y DME)
   */
  async listarAmbientes() {
    try {
      const response = await api.get('/infraestructura/ambientes')
      if (Array.isArray(response.data) && response.data.length > 0) {
        return response.data
      }
    } catch (e) {
      console.warn('Aviso al listar /infraestructura/ambientes:', e)
    }

    // Fallback de contingencia: si el endpoint raíz no está disponible o viene vacío, consolidar por edificios
    try {
      const eds = await this.listarEdificios()
      if (Array.isArray(eds) && eds.length > 0) {
        const promesas = eds.map(ed => this.listarAmbientesPorEdificio(ed.idSieInfraestructura).catch(() => []))
        const res = await Promise.all(promesas)
        return res.flat()
      }
    } catch (err) {
      console.warn('Error en fallback listarAmbientes:', err)
    }
    return []
  },

  /**
   * Lista los ambientes visibles para una Unidad Educativa específica (aulas compartidas + exclusivas)
   * @param {number} idUe ID de la Unidad Educativa
   * @param {number} [idSieInfraestructura] ID opcional del edificio
   */
  async listarAmbientesPorUnidad(idUe, idSieInfraestructura = null) {
    if (!idUe) return []

    // 1. Intentar endpoint directo por unidad educativa
    try {
      const response = await api.get(`/infraestructura/ambientes/unidad-educativa/${idUe}`)
      if (Array.isArray(response.data) && response.data.length > 0) {
        return response.data
      }
    } catch (e) {
      // Fallback
    }

    // 2. Si se tiene el idSieInfraestructura o se determina desde las UEs
    try {
      let idSie = idSieInfraestructura
      if (!idSie) {
        const ues = await this.listarTodasUnidades()
        const miUe = ues.find(u => u.idUe === idUe)
        idSie = miUe?.idSieInfraestructura || miUe?.sieInfraestructura?.idSieInfraestructura
      }

      if (idSie) {
        try {
          const resp = await api.get(`/infraestructura/ambientes/edificio/${idSie}/unidad-educativa/${idUe}`)
          if (Array.isArray(resp.data) && resp.data.length > 0) return resp.data
        } catch {}

        try {
          const resp = await api.get(`/infraestructura/edificios/${idSie}/ambientes/unidad-educativa/${idUe}`)
          if (Array.isArray(resp.data) && resp.data.length > 0) return resp.data
        } catch {}

        return await this.listarAmbientesPorEdificio(idSie)
      }
    } catch (err) {
      console.warn('Error en listarAmbientesPorUnidad:', err)
    }

    return []
  },

  /**
   * Lista las aulas y dependencias físicas (ambientes) de un edificio escolar
   * @param {number} idSieInfraestructura ID del predio
   */
  async listarAmbientesPorEdificio(idSieInfraestructura) {
    const response = await api.get(`/infraestructura/ambientes/edificio/${idSieInfraestructura}`)
    return response.data
  },

  /**
   * Lista los ambientes visibles para una Unidad Educativa (ambientes compartidos + exclusivos de su UE)
   * @param {number} idSieInfraestructura ID del predio
   * @param {number} idUe ID de la Unidad Educativa
   */
  async listarAmbientesVisiblesPorUnidadEducativa(idSieInfraestructura, idUe) {
    const response = await api.get(`/infraestructura/edificios/${idSieInfraestructura}/ambientes/unidad-educativa/${idUe}`)
    return response.data
  },

  /**
   * Registra un nuevo ambiente físico dentro de un predio escolar
   * @param {object} dto { idSieInfraestructura, nombreAmbiente, tipoUso, categoriaEspacio, nivelEscolar, capacidadAlumnos, usuarioCreacion }
   */
  async crearAmbiente(dto) {
    const response = await api.post('/infraestructura/ambientes', dto)
    return response.data
  },

  /**
   * Actualiza un ambiente escolar existente (Rol 4 Titular o Rol 5 Secretaria del predio)
   * @param {number} idAmbiente ID del ambiente
   * @param {object} dto { nombreAmbiente, tipoUso, idUe, categoriaEspacio, nivelEscolar, capacidadAlumnos, usuarioModificacion }
   */
  async actualizarAmbiente(idAmbiente, dto) {
    const response = await api.put(`/infraestructura/ambientes/${idAmbiente}`, dto)
    return response.data
  },

  /**
   * Da de baja lógica a un ambiente físico (solo si no tiene activos activos asignados)
   * @param {number} idAmbiente ID del ambiente
   * @param {number} usuarioModificacion ID del usuario que solicita la baja
   */
  async darBajaAmbiente(idAmbiente, usuarioModificacion) {
    const response = await api.patch(`/infraestructura/ambientes/${idAmbiente}/baja`, null, {
      params: { usuarioModificacion }
    })
    return response.data
  }
}

export default infraestructuraService

