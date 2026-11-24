/**
 * Utilidades de formato para la plataforma institucional GEOPAT-EDU (GAMLP).
 * Convierte códigos normalizados de la base de datos a denominaciones legibles.
 */

/**
 * Convierte un código numérico o texto de turno escolar a su denominación formal.
 * Admite códigos correlativos normalizados (1=Mañana, 2=Tarde, 3=Noche, 4=Continuo) y texto.
 *
 * @param {number|string|null|undefined} turno - Código o texto del turno
 * @returns {string} Denominación legible: "Mañana", "Tarde", "Noche", "Vespertino / Continuo" o "Regular"
 */
export function formatearTurno(turno) {
  if (turno === null || turno === undefined || turno === '') {
    return 'Regular'
  }

  if (typeof turno === 'string') {
    const normalizado = turno.trim().toLowerCase()
    if (normalizado === 'mañana' || normalizado === 'manana') return 'Mañana'
    if (normalizado === 'tarde') return 'Tarde'
    if (normalizado === 'noche' || normalizado === 'nocturno') return 'Noche'
    if (normalizado === 'vespertino' || normalizado === 'continuo') return 'Vespertino / Continuo'
    const parsed = parseInt(turno, 10)
    if (isNaN(parsed)) return turno
    turno = parsed
  }

  switch (turno) {
    case 1:
      return 'Mañana'
    case 2:
      return 'Tarde'
    case 3:
      return 'Noche'
    case 4:
      return 'Vespertino / Continuo'
    default:
      return 'Regular'
  }
}
