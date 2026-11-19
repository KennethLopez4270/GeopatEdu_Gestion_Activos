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
      etiqueta: esRechazado ? 'Dictamen UBM: Rechazado' : 'Dictamen UBM: Aprobado',
      codigo: 'DICTAMEN',
      numeroPaso: 3,
      fecha: dotacion.fechaDictamen || null,
      completado: estado === 3 || estado === 4 || estado === 5,
      actual: estado === 2,
      rechazado: esRechazado,
      responsable: 'Unidad de Bienes Municipales (UBM)',
      detalle: esRechazado
        ? (dotacion.motivoRechazo || dotacion.motivoDictamen || 'Solicitud rechazada en dictamen técnico')
        : (estado >= 3
          ? (dotacion.motivoDictamen || `Aprobado y registrado en patrimonio (Acta: ${dotacion.numeroActaAsignacion || 'Generada'})`)
          : 'Pendiente de dictamen técnico y alta patrimonial')
    },
    {
      etiqueta: 'Recepción y Acta Firmada',
      codigo: 'RECEPCION',
      numeroPaso: 4,
      fecha: dotacion.fechaRecepcion || dotacion.fechaRecepcionDirector || null,
      completado: estado === 5,
      actual: estado === 3,
      rechazado: false,
      responsable: dotacion.usuarioDirector
        ? (dotacion.nombreUsuarioDirector || 'Director de Unidad Educativa')
        : (dotacion.usuarioDirector === null ? 'Sin director titular asignado' : 'Director de Unidad Educativa'),
      detalle: estado === 5
        ? `Recepción física confirmada con acta firmada (${dotacion.numeroActaAsignacion || 'Oficial'})`
        : (esRechazado
          ? 'No aplica por rechazo de dotación'
          : (dotacion.usuarioDirector === null
            ? 'Pendiente: U.E. sin director titular asignado para la recepción'
            : (estado === 3 ? 'Pendiente de recepción física en colegio y firma de acta' : 'Pendiente de etapas previas')))
    }
  ]

  return etapas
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
