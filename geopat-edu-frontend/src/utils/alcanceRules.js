/**
 * Reglas de negocio para Alcance de Actas Anuales y Relevos de Custodia
 * Grupos Concepto: Grupo 15 (1 = solo exclusivos, 2 = solo compartidos, 3 = completa)
 */

export const ALCANCES = {
  SOLO_EXCLUSIVOS: 1,
  SOLO_COMPARTIDOS: 2,
  COMPLETA: 3
}

export const LABELS_ALCANCE = {
  [ALCANCES.SOLO_EXCLUSIVOS]: 'Bienes Exclusivos (Turno)',
  [ALCANCES.SOLO_COMPARTIDOS]: 'Bienes Compartidos del Edificio',
  [ALCANCES.COMPLETA]: 'Declaración Completa (Exclusivos y Compartidos)'
}

/**
 * Determina qué alcances de declaración anual están permitidos para una U.E. y gestión fiscal.
 * 
 * @param {boolean} esResponsable Si la U.E. es la designada responsable de lo compartido del edificio
 * @param {Array} declaracionesGestion Lista de declaraciones existentes para la gestión fiscal
 * @returns {Array<{ codigo: number, label: string, permitido: boolean, motivoBloqueo?: string|null }>}
 */
export function determinarAlcancesPermitidos(esResponsable, declaracionesGestion = []) {
  const opciones = [
    { codigo: ALCANCES.SOLO_EXCLUSIVOS, label: LABELS_ALCANCE[ALCANCES.SOLO_EXCLUSIVOS], permitido: true, motivoBloqueo: null },
    { codigo: ALCANCES.SOLO_COMPARTIDOS, label: LABELS_ALCANCE[ALCANCES.SOLO_COMPARTIDOS], permitido: true, motivoBloqueo: null },
    { codigo: ALCANCES.COMPLETA, label: LABELS_ALCANCE[ALCANCES.COMPLETA], permitido: true, motivoBloqueo: null }
  ]

  // Regla 1: Solo la U.E. responsable del edificio puede emitir Alcance 2 (Compartidos) o Alcance 3 (Completa)
  if (!esResponsable) {
    opciones[1].permitido = false
    opciones[1].motivoBloqueo = 'Solo disponible para la Unidad Educativa responsable de lo compartido'

    opciones[2].permitido = false
    opciones[2].motivoBloqueo = 'Solo disponible para la Unidad Educativa responsable de lo compartido'
  }

  // Filtrar declaraciones activas (no anuladas ni devueltas)
  const activas = (declaracionesGestion || []).filter(d => {
    const estado = d.estado || d.estadoDeclaracion
    return estado !== 'ANULADA' && estado !== 'RECHAZADA' && estado !== 5
  })

  const tieneCompleta = activas.some(d => d.tipoAlcance === ALCANCES.COMPLETA)
  const tieneExclusivos = activas.some(d => d.tipoAlcance === ALCANCES.SOLO_EXCLUSIVOS)
  const tieneCompartidos = activas.some(d => d.tipoAlcance === ALCANCES.SOLO_COMPARTIDOS)

  // Regla 3: Si ya tiene Acta Completa (3), no puede emitir ninguna otra acta para esa gestión
  if (tieneCompleta) {
    opciones.forEach(op => {
      op.permitido = false
      op.motivoBloqueo = 'Ya cuenta con Acta Completa (Alcance 3) emitida para esta gestión'
    })
    return opciones
  }

  // Regla 4: Si tiene actas parciales (1 o 2), no puede emitir Acta Completa (3)
  if (tieneExclusivos || tieneCompartidos) {
    if (opciones[2].permitido) {
      opciones[2].permitido = false
      opciones[2].motivoBloqueo = 'Ya cuenta con actas parciales emitidas para esta gestión'
    }
  }

  // Regla 5: Duplicados por alcance específico
  if (tieneExclusivos && opciones[0].permitido) {
    opciones[0].permitido = false
    opciones[0].motivoBloqueo = 'Ya emitió acta de bienes exclusivos para esta gestión'
  }

  if (tieneCompartidos && opciones[1].permitido) {
    opciones[1].permitido = false
    opciones[1].motivoBloqueo = 'Ya emitió acta de bienes compartidos para esta gestión'
  }

  return opciones
}

/**
 * Determina el alcance automático que corresponde al relevo de custodia.
 * 
 * @param {boolean} esResponsable Si la U.E. es responsable de los bienes compartidos del edificio
 * @returns {{ codigo: number, label: string }}
 */
export function determinarAlcanceRelevo(esResponsable) {
  if (esResponsable) {
    return {
      codigo: ALCANCES.COMPLETA,
      label: 'Completa (Exclusivos y Compartidos)'
    }
  }
  return {
    codigo: ALCANCES.SOLO_EXCLUSIVOS,
    label: 'Solo Bienes Exclusivos'
  }
}

/**
 * Determina si un activo está ubicado físicamente en un ambiente compartido (tipo_uso = 2 o sin idUe).
 * @param {object} act
 * @returns {boolean}
 */
export function esActivoEnAmbienteCompartido(act) {
  if (!act) return false
  if (act.esCompartido === true || act.esAmbienteCompartido === true) return true
  if (act.tipoUso === 2 || act.tipoUsoAmbiente === 2) return true
  if (act.ambiente && (act.ambiente.tipoUso === 2 || act.ambiente.idUe == null)) return true
  return false
}

/**
 * Filtra una lista de activos según el alcance seleccionado y la custodia titular real (usuarioCustodio).
 *
 * Reglas espejo del backend (`DeclaracionJuradaServiceImpl.resolverActivosPorAlcanceYCustodio`):
 * - U.E. responsable (`esUeResponsable = true`):
 *   * Alcance 1: exclusivos propios (excluyendo bienes con custodio de otro director titular).
 *   * Alcance 2: compartidos del edificio donde `usuarioCustodio == idDirectorTitular` o `usuarioCustodio == null`
 *     (jamás absorbe bienes de otros turnos como Tarde/Noche).
 *   * Alcance 3: unión sin duplicados de Alcance 1 + Alcance 2.
 * - U.E. concurrente (`esUeResponsable = false`, ej. Turno Tarde/Noche):
 *   * Alcance 1: exclusivos propios + bienes ubicados en aulas compartidas cuyo `usuarioCustodio == idDirectorTitular`.
 *
 * @param {Array} activos Lista de activos
 * @param {number} tipoAlcance Código de alcance (1, 2 o 3)
 * @param {object} [opciones] Contexto directivo opcional { esUeResponsable, idDirectorTitular, idsOtrosDirectores }
 * @returns {Array} Activos filtrados
 */
export function filtrarActivosPorAlcance(activos = [], tipoAlcance = ALCANCES.COMPLETA, opciones = {}) {
  if (!Array.isArray(activos)) return []

  const {
    esUeResponsable = true,
    idDirectorTitular = null,
    idsOtrosDirectores = []
  } = opciones || {}

  const idDir = idDirectorTitular != null ? Number(idDirectorTitular) : null
  const otrosSet = new Set(
    (Array.isArray(idsOtrosDirectores) ? idsOtrosDirectores : [])
      .filter((v) => v != null)
      .map((v) => Number(v))
  )

  const obtenerCustodio = (act) => {
    const raw = act?.usuarioCustodio ?? act?.idUsuarioCustodio ?? null
    return raw != null ? Number(raw) : null
  }

  const esExclusivoPropio = (act) => {
    if (esActivoEnAmbienteCompartido(act)) return false
    const cust = obtenerCustodio(act)
    if (cust != null && otrosSet.has(cust)) return false
    return true
  }

  const esCompartidoPropio = (act) => {
    if (!esActivoEnAmbienteCompartido(act)) return false
    const cust = obtenerCustodio(act)
    if (esUeResponsable) {
      if (cust == null) return true
      if (idDir != null) return cust === idDir
      return !otrosSet.has(cust)
    }
    return idDir != null && cust === idDir
  }

  if (tipoAlcance === ALCANCES.SOLO_EXCLUSIVOS) {
    if (esUeResponsable) {
      return activos.filter(esExclusivoPropio)
    }
    return activos.filter((a) => esExclusivoPropio(a) || esCompartidoPropio(a))
  }
  if (tipoAlcance === ALCANCES.SOLO_COMPARTIDOS) {
    return activos.filter(esCompartidoPropio)
  }
  return activos.filter((a) => esExclusivoPropio(a) || esCompartidoPropio(a))
}
