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
 * @param {boolean} tieneRelevoAbierto Si la U.E. tiene un trámite de relevo abierto (PENDIENTE_FIRMA o EN_VALIDACION_UBM)
 * @returns {Array<{ codigo: number, label: string, permitido: boolean, motivoBloqueo?: string|null }>}
 */
export function determinarAlcancesPermitidos(esResponsable, declaracionesGestion = [], tieneRelevoAbierto = false) {
  const opciones = [
    { codigo: ALCANCES.SOLO_EXCLUSIVOS, label: LABELS_ALCANCE[ALCANCES.SOLO_EXCLUSIVOS], permitido: true, motivoBloqueo: null },
    { codigo: ALCANCES.SOLO_COMPARTIDOS, label: LABELS_ALCANCE[ALCANCES.SOLO_COMPARTIDOS], permitido: true, motivoBloqueo: null },
    { codigo: ALCANCES.COMPLETA, label: LABELS_ALCANCE[ALCANCES.COMPLETA], permitido: true, motivoBloqueo: null }
  ]

  // Regla 1: Trámite de relevo de custodia abierto bloquea la emisión de actas anuales
  if (tieneRelevoAbierto) {
    opciones.forEach(op => {
      op.permitido = false
      op.motivoBloqueo = 'Trámite de Relevo de Custodia en curso'
    })
    return opciones
  }

  // Regla 2: Solo la U.E. responsable del edificio puede emitir Alcance 2 (Compartidos) o Alcance 3 (Completa)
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
 * Filtra una lista de activos según el alcance seleccionado
 * 
 * @param {Array} activos Lista de activos
 * @param {number} tipoAlcance Código de alcance (1, 2 o 3)
 * @returns {Array} Activos filtrados
 */
export function filtrarActivosPorAlcance(activos = [], tipoAlcance = ALCANCES.COMPLETA) {
  if (!Array.isArray(activos)) return []

  const esCompartido = (act) => {
    if (act.esCompartido === true) return true
    if (act.tipoUso === 2 || act.tipoUsoAmbiente === 2) return true
    if (act.ambiente && (act.ambiente.tipoUso === 2 || act.ambiente.idUe == null)) return true
    return false
  }

  if (tipoAlcance === ALCANCES.SOLO_EXCLUSIVOS) {
    return activos.filter(a => !esCompartido(a))
  }
  if (tipoAlcance === ALCANCES.SOLO_COMPARTIDOS) {
    return activos.filter(a => esCompartido(a))
  }
  return activos
}
