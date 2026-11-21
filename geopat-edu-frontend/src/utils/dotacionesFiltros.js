/**
 * Utilidades puras para el filtrado avanzado y cálculo de línea de tiempo
 * del módulo de Dotaciones Escolares (ResumenDirectivoView).
 */

/**
 * Filtra la lista de trámites de dotación aplicando múltiples criterios combinables.
 *
 * @param {Array} dotaciones - Lista de dotaciones
 * @param {Object} filtros - Criterios de filtrado
 * @param {string} [filtros.busqueda] - Texto libre (trámite, colegio, bien, acta, solicitante)
 * @param {number|null} [filtros.idUe] - ID de unidad educativa
 * @param {number|null} [filtros.idSie] - ID de infraestructura SIE
 * @param {number|null} [filtros.categoria] - Categoría de bien (1 = Mobiliario, etc.)
 * @param {number|null} [filtros.estadoFlujo] - Estado de flujo (1 a 5)
 * @param {number|null} [filtros.tipoOrigen] - Origen (1 = Solicitud Director, 2 = De Oficio DME)
 * @param {string|null} [filtros.fechaDesde] - Fecha inicial en formato YYYY-MM-DD
 * @param {string|null} [filtros.fechaHasta] - Fecha final en formato YYYY-MM-DD
 * @param {boolean} [filtros.soloOficio] - Si es true, solo retorna trámites de oficio (tipoOrigen = 2)
 * @returns {Array} Subconjunto filtrado de dotaciones
 */
export function filtrarDotaciones(dotaciones, filtros = {}) {
  if (!Array.isArray(dotaciones)) return []

  const busqueda = (filtros.busqueda || '').toLowerCase().trim()
  const idUe = filtros.idUe !== undefined && filtros.idUe !== null ? Number(filtros.idUe) : null
  const idSie = filtros.idSie !== undefined && filtros.idSie !== null ? Number(filtros.idSie) : null
  const categoria = filtros.categoria !== undefined && filtros.categoria !== null ? Number(filtros.categoria) : null
  const estadoFlujo = filtros.estadoFlujo !== undefined && filtros.estadoFlujo !== null ? Number(filtros.estadoFlujo) : null
  const tipoOrigen = filtros.tipoOrigen !== undefined && filtros.tipoOrigen !== null ? Number(filtros.tipoOrigen) : null
  const soloOficio = Boolean(filtros.soloOficio)
  const fechaDesde = filtros.fechaDesde ? filtros.fechaDesde.trim() : null
  const fechaHasta = filtros.fechaHasta ? filtros.fechaHasta.trim() : null

  return dotaciones.filter((d) => {
    if (!d) return false

    // 1. Solo oficio (pestaña o filtro rápido DME)
    if (soloOficio && d.tipoOrigen !== 2) {
      return false
    }

    // 2. Tipo de origen explícito
    if (tipoOrigen !== null && d.tipoOrigen !== tipoOrigen) {
      return false
    }

    // 3. Estado de flujo (1..5)
    if (estadoFlujo !== null && d.estadoFlujo !== estadoFlujo) {
      return false
    }

    // 4. Unidad Educativa
    if (idUe !== null && d.idUe !== idUe) {
      return false
    }

    // 5. Edificio / SIE Infraestructura
    if (idSie !== null && d.idSieInfraestructura !== idSie && d.idSie !== idSie) {
      return false
    }

    // 6. Categoría de bien
    if (categoria !== null) {
      const catBien = d.categoria !== undefined && d.categoria !== null
        ? Number(d.categoria)
        : (d.idCategoria !== undefined && d.idCategoria !== null ? Number(d.idCategoria) : null)

      if (catBien !== null) {
        if (catBien !== categoria) return false
      } else if (d.nombreCategoria) {
        const mapa = { 1: 'mobiliario', 2: 'tecnol', 3: 'laboratorio', 4: 'deport' }
        const esperado = mapa[categoria]
        if (esperado && !d.nombreCategoria.toLowerCase().includes(esperado)) {
          return false
        }
      }
    }

    // 7. Rango de Fechas (desde / hasta) evaluado sobre fechaSolicitud
    if (fechaDesde || fechaHasta) {
      const fechaSolStr = extraerSoloFecha(d.fechaSolicitud)
      if (fechaSolStr) {
        if (fechaDesde && fechaSolStr < fechaDesde) return false
        if (fechaHasta && fechaSolStr > fechaHasta) return false
      }
    }

    // 8. Búsqueda por texto libre
    if (busqueda) {
      const idStr = `#dot-${d.idSolicitudDotacion || ''}`.toLowerCase()
      const nroSolo = String(d.idSolicitudDotacion || '')
      const colegio = (d.nombreColegio || '').toLowerCase()
      const bien = (d.nombreBien || '').toLowerCase()
      const acta = (d.numeroActaAsignacion || '').toLowerCase()
      const solicitante = (d.nombreUsuarioSolicitante || '').toLowerCase()
      const pedido = (d.descripcionPedido || d.justificacion || d.justificativo || '').toLowerCase()
      const motivo = (d.motivoDictamen || d.motivoRechazo || '').toLowerCase()

      const coincide =
        idStr.includes(busqueda) ||
        nroSolo.includes(busqueda) ||
        colegio.includes(busqueda) ||
        bien.includes(busqueda) ||
        acta.includes(busqueda) ||
        solicitante.includes(busqueda) ||
        pedido.includes(busqueda) ||
        motivo.includes(busqueda)

      if (!coincide) return false
    }

    return true
  })
}

/**
 * Extrae la fecha en formato ISO YYYY-MM-DD para comparaciones lexicográficas precisas.
 *
 * @param {string|Date} valor
 * @returns {string|null} YYYY-MM-DD o null si inválido
 */
export function extraerSoloFecha(valor) {
  if (!valor) return null
  if (typeof valor === 'string') {
    // Si viene como YYYY-MM-DD...
    const match = valor.match(/^(\d{4}-\d{2}-\d{2})/)
    if (match) return match[1]
  }
  try {
    const d = new Date(valor)
    if (isNaN(d.getTime())) return null
    return d.toISOString().slice(0, 10)
  } catch {
    return null
  }
}

/**
 * Retorna las etapas cronológicas del ciclo de vida de una dotación para la línea de tiempo.
 *
 * @param {Object} dotacion - Objeto SolicitudDotacion
 * @returns {Array<Object>} Lista estructurada de etapas con estado, fecha y responsable
 */
export function obtenerEtapasLineaTiempo(dotacion) {
  if (!dotacion) return []

  const estado = Number(dotacion.estadoFlujo) || 1
  const esOficio = dotacion.tipoOrigen === 2
  const esRechazado = estado === 4

  const etapas = [
    {
      etiqueta: esOficio ? 'Registro de Oficio (DME)' : 'Solicitud de Dirección',
      codigo: 'SOLICITUD',
      numeroPaso: 1,
      fecha: dotacion.fechaSolicitud || null,
      completado: true,
      actual: estado === 1 && !esOficio,
      rechazado: false,
      responsable: dotacion.nombreUsuarioSolicitante || (esOficio ? 'Dirección Municipal de Educación' : 'Director Titular'),
      detalle: dotacion.descripcionPedido || dotacion.justificacion || (esOficio ? 'Dotación iniciada de oficio por DME' : 'Solicitud inicial de equipamiento')
    },
    {
      etiqueta: 'Derivación a UBM',
      codigo: 'DERIVACION',
      numeroPaso: 2,
      fecha: dotacion.fechaDerivacion || (esOficio ? dotacion.fechaSolicitud : null),
      completado: estado >= 2 || (esOficio && Boolean(dotacion.fechaDerivacion || dotacion.fechaSolicitud)),
      actual: estado === 1 && !esOficio,
      rechazado: false,
      responsable: 'Dirección Municipal de Educación (DME)',
      detalle: estado >= 2 || esOficio
        ? 'Trámite derivado formalmente a UBM Central'
        : 'Pendiente de derivación y validación por DME'
    },
    {
      etiqueta: esRechazado ? 'Dictamen UBM: Rechazado' : 'Despacho y Asignación UBM',
      codigo: 'DICTAMEN',
      numeroPaso: 3,
      fecha: dotacion.fechaDictamen || null,
      completado: estado >= 3,
      actual: estado === 2,
      rechazado: esRechazado,
      responsable: 'Unidad de Bienes Municipales (UBM)',
      detalle: esRechazado
        ? (dotacion.motivoRechazo || dotacion.motivoDictamen || 'Solicitud rechazada en dictamen técnico')
        : (estado >= 3
          ? (dotacion.motivoDictamen || `Despacho transitorio registrado (Acta: ${dotacion.numeroActaAsignacion || 'Generada'})`)
          : 'Pendiente de dictamen técnico y despacho de bienes')
    },
    {
      etiqueta: estado === 6 ? 'Acta Observada (Requiere Subsanación)' : 'Recepción y Acta Firmada',
      codigo: 'RECEPCION',
      numeroPaso: 4,
      fecha: dotacion.fechaRecepcion || dotacion.fechaRecepcionDirector || null,
      completado: estado === 5 || estado === 6 || estado === 7,
      actual: estado === 3 || estado === 6,
      rechazado: false,
      observado: estado === 6,
      responsable: dotacion.usuarioDirector
        ? (dotacion.nombreUsuarioDirector || 'Director de Unidad Educativa')
        : (dotacion.usuarioDirector === null ? 'Sin director titular asignado' : 'Director de Unidad Educativa'),
      detalle: estado === 6
        ? `Acta observada por UBM: ${dotacion.motivoDictamen || 'Requiere subsanación y re-carga del documento firmado'}`
        : ((estado === 5 || estado === 7)
          ? `Recepción física confirmada con acta firmada (${dotacion.numeroActaAsignacion || 'Oficial'})`
          : (esRechazado
            ? 'No aplica por rechazo de dotación'
            : (dotacion.usuarioDirector === null
              ? 'Pendiente: U.E. sin director titular asignado para la recepción'
              : (estado === 3 ? 'Pendiente de recepción física en colegio y firma de acta' : 'Pendiente de etapas previas'))))
    },
    {
      etiqueta: estado === 7 ? 'Dotación Concluida y Consolidada' : 'Validación Final UBM',
      codigo: 'VALIDACION_UBM',
      numeroPaso: 5,
      fecha: estado === 7 ? (dotacion.fechaDictamen || null) : null,
      completado: estado === 7,
      actual: estado === 5,
      rechazado: false,
      responsable: 'Unidad de Bienes Municipales (UBM)',
      detalle: estado === 7
        ? 'Acta firmada validada y bienes consolidados formalmente en padrón oficial'
        : (estado === 5
          ? 'Acta en revisión técnica por UBM para dictamen de consolidación'
          : (estado === 6
            ? 'En espera de subsanación de acta por el Director'
            : (esRechazado ? 'No aplica por rechazo' : 'Pendiente de recepción de acta firmada')))
    }
  ]

  return etapas
}

/**
 * Retorna la descripción textual estándar del estado de flujo de la dotación (1 a 7).
 *
 * @param {number|string} estadoFlujo
 * @returns {string}
 */
export function formatearEstadoDotacion(estadoFlujo) {
  const code = Number(estadoFlujo)
  switch (code) {
    case 1: return 'Solicitado por Dirección'
    case 2: return 'Derivado a UBM por DME'
    case 3: return 'Despachado / Pendiente Firma'
    case 4: return 'Rechazado por UBM'
    case 5: return 'Acta Firmada en Validación UBM'
    case 6: return 'Acta Observada por UBM'
    case 7: return 'Concluida / Consolidada por UBM'
    default: return 'En trámite'
  }
}

/**
 * Retorna las clases visuales de Tailwind/estilo para el badge de estado de flujo.
 *
 * @param {number|string} estadoFlujo
 * @returns {string} Clases CSS
 */
export function obtenerBadgeFlujoDotacion(estadoFlujo) {
  const code = Number(estadoFlujo)
  switch (code) {
    case 1: return 'bg-amber-100 text-amber-800 border-amber-200'
    case 2: return 'bg-indigo-100 text-indigo-800 border-indigo-200'
    case 3: return 'bg-blue-100 text-blue-800 border-blue-200'
    case 4: return 'bg-red-100 text-red-800 border-red-200'
    case 5: return 'bg-amber-100 text-amber-800 border-amber-300'
    case 6: return 'bg-orange-100 text-orange-800 border-orange-300'
    case 7: return 'bg-emerald-100 text-emerald-800 border-emerald-300'
    default: return 'bg-slate-100 text-slate-700 border-slate-200'
  }
}

/**
 * Formatea el texto legible del origen de la dotación.
 *
 * @param {number|string} tipoOrigen
 * @returns {string}
 */
export function formatearOrigenDotacion(tipoOrigen) {
  const code = Number(tipoOrigen)
  if (code === 2) return 'De Oficio (DME)'
  if (code === 1) return 'Solicitud del Director'
  return 'Solicitud'
}

/**
 * Retorna las clases visuales de Tailwind/estilo para el badge de origen.
 *
 * @param {number|string} tipoOrigen
 * @returns {string} Clases CSS
 */
export function obtenerBadgeOrigen(tipoOrigen) {
  const code = Number(tipoOrigen)
  if (code === 2) {
    return 'bg-purple-100 text-purple-800 border-purple-200'
  }
  return 'bg-blue-100 text-blue-800 border-blue-200'
}

/**
 * Filtra los ambientes válidos para el despacho de dotaciones a una Unidad Educativa.
 * Solo son válidos:
 * 1. Ambientes exclusivos de la misma U.E. beneficiaria (tipo_uso === 1 y mismo id_ue).
 * 2. Ambientes compartidos del mismo edificio escolar (tipo_uso === 2 y mismo id_sie_infraestructura).
 *
 * @param {Array} ambientes Lista de ambientes disponibles
 * @param {number|string} idUe ID de la Unidad Educativa beneficiaria
 * @param {number|string} idSieInfraestructura ID de la infraestructura escolar (edificio)
 * @returns {Array} Ambientes filtrados y enriquecidos con su etiqueta de tipo
 */
export function filtrarAmbientesValidosDespacho(ambientes = [], idUe, idSieInfraestructura = null) {
  if (!Array.isArray(ambientes)) return []
  const targetUe = idUe ? Number(idUe) : null
  const targetSie = idSieInfraestructura ? Number(idSieInfraestructura) : null

  return ambientes.filter(amb => {
    if (!amb) return false
    const ambSie = Number(amb.idSieInfraestructura ?? amb.id_sie_infraestructura ?? amb.sieInfraestructura?.idSieInfraestructura)
    const ambUe = Number(amb.idUe ?? amb.id_ue ?? amb.unidadEducativa?.idUe)
    const tipoUso = Number(amb.tipoUso ?? amb.tipo_uso)

    // Si se conoce el edificio de la UE beneficiaria, el ambiente debe pertenecer al mismo edificio
    if (targetSie && ambSie && ambSie !== targetSie) {
      return false
    }

    // Ambiente exclusivo (tipo_uso === 1): debe pertenecer a la misma Unidad Educativa beneficiaria
    if (tipoUso === 1) {
      return targetUe !== null && ambUe === targetUe
    }

    // Ambiente compartido (tipo_uso === 2): debe ser del mismo edificio escolar
    if (tipoUso === 2) {
      return targetSie ? ambSie === targetSie : true
    }

    // Por defecto si no tiene tipoUso definido, exigir coincidencia con la UE
    return targetUe !== null && ambUe === targetUe
  }).map(amb => {
    const tipoUso = Number(amb.tipoUso ?? amb.tipo_uso)
    const esCompartido = tipoUso === 2
    return {
      ...amb,
      esCompartido,
      etiquetaTipo: esCompartido ? '(Compartido - Edificio)' : '(Exclusivo)'
    }
  })
}
