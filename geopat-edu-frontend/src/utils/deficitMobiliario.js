/**
 * Utilidades puras para el cálculo de cobertura, balance y semáforo de déficit de mobiliario escolar (HU-14).
 * Desacoplado de la vista para asegurar testabilidad unitaria y consistencia con las entidades de PostgreSQL y Spring Boot.
 */

/**
 * Calcula el balance neto de mobiliario para un edificio escolar.
 * Fórmula oficial UBM/DME: Total Mobiliario Operativo - Matrícula Máxima por Turno.
 * Valor negativo = Déficit de pupitres.
 * Valor positivo = Superávit de pupitres.
 * 
 * @param {object} ed Objeto o DTO de infraestructura escolar (DeficitMobiliarioDTO)
 * @returns {number} Balance numérico entero
 */
export function calcularBalance(ed) {
  if (!ed || typeof ed !== 'object') return 0

  // 1. Prioridad: campo oficial retornado por el backend DTO (diferenciaDeficitSuperavit)
  if (ed.diferenciaDeficitSuperavit !== undefined && ed.diferenciaDeficitSuperavit !== null) {
    const parsed = Number(ed.diferenciaDeficitSuperavit)
    if (!isNaN(parsed)) return parsed
  }

  // 2. Compatibilidad con propiedad balance si estuviera presente
  if (ed.balance !== undefined && ed.balance !== null) {
    const parsed = Number(ed.balance)
    if (!isNaN(parsed)) return parsed
  }

  // 3. Cálculo dinámico a partir de cantidades: Mobiliario Operativo - Matrícula Máxima
  const mob = Number(ed.totalMobiliarioOperativo) || 0
  const mat = Number(ed.matriculaMaximaTurno) || 0
  return mob - mat
}

/**
 * Evalúa el semáforo institucional según el balance calculado o el estado semafórico del backend.
 * Umbrales oficiales del backend (CatalogoActivoServiceImpl):
 * - balance < 0: 'DEFICIT_CRITICO'
 * - 0 <= balance <= 20: 'EQUILIBRADO'
 * - balance > 20: 'SUPERAVIT'
 * 
 * @param {object} ed Objeto o DTO de infraestructura escolar
 * @returns {'DEFICIT_CRITICO' | 'EQUILIBRADO' | 'SUPERAVIT'}
 */
export function calcularEstadoSemaforo(ed) {
  if (!ed || typeof ed !== 'object') return 'EQUILIBRADO'

  // Si el backend ya calculó el semáforo formalmente
  if (ed.estadoSemaforo && typeof ed.estadoSemaforo === 'string') {
    const s = ed.estadoSemaforo.toUpperCase().trim()
    if (s === 'DEFICIT_CRITICO' || s === 'EQUILIBRADO' || s === 'SUPERAVIT') {
      return s
    }
  }

  const balance = calcularBalance(ed)
  if (balance < 0) return 'DEFICIT_CRITICO'
  if (balance <= 20) return 'EQUILIBRADO'
  return 'SUPERAVIT'
}

/**
 * Formatea el balance numérico con signo explícito (+/-).
 * @param {object|number} ed Objeto edificio o balance numérico
 * @returns {string} Cadena formateada, p. ej. "-411", "+30", "0"
 */
export function formatearBalance(ed) {
  const val = typeof ed === 'number' ? ed : calcularBalance(ed)
  if (val > 0) return `+${val}`
  return `${val}`
}

/**
 * Retorna la etiqueta amigable para el semáforo institucional.
 * @param {object} ed Objeto edificio
 * @returns {string} 'Déficit Crítico', 'Equilibrado', 'Superávit'
 */
export function obtenerEtiquetaSemaforo(ed) {
  const sem = calcularEstadoSemaforo(ed)
  switch (sem) {
    case 'DEFICIT_CRITICO':
      return 'Déficit Crítico'
    case 'SUPERAVIT':
      return 'Superávit'
    case 'EQUILIBRADO':
    default:
      return 'Equilibrado'
  }
}

/**
 * Retorna las clases de Tailwind CSS para el badge del semáforo.
 * @param {object} ed Objeto edificio
 * @returns {string} Clases CSS del badge
 */
export function obtenerClaseBadgeSemaforo(ed) {
  const sem = calcularEstadoSemaforo(ed)
  switch (sem) {
    case 'DEFICIT_CRITICO':
      return 'gp-badge-danger'
    case 'SUPERAVIT':
      return 'gp-badge-success'
    case 'EQUILIBRADO':
    default:
      return 'gp-badge-warning'
  }
}

/**
 * Retorna las clases CSS para la celda o recuadro del balance numérico.
 * @param {object} ed Objeto edificio
 * @returns {string} Clases CSS
 */
export function obtenerClaseBalance(ed) {
  const sem = calcularEstadoSemaforo(ed)
  switch (sem) {
    case 'DEFICIT_CRITICO':
      return 'bg-rose-50 text-rose-700 border border-rose-200'
    case 'SUPERAVIT':
      return 'bg-emerald-50 text-emerald-700 border border-emerald-200'
    case 'EQUILIBRADO':
    default:
      return 'bg-amber-50 text-amber-700 border border-amber-200'
  }
}
