/**
 * Helpers puros para el Módulo de Inspección Perimetral GPS.
 */

export const ROLES_ESCANEO_PERIMETRAL = [1, 4, 5, 6]
export const ROLES_ACCESO_PERIMETRAL = [1, 3, 4, 5, 6]

export function puedeOperarEscaneo(rol) {
  return ROLES_ESCANEO_PERIMETRAL.includes(Number(rol))
}

export function obtenerPestanaInicialInspeccion(rol) {
  return Number(rol) === 3 ? 'historial' : 'libre'
}

/**
 * Formatea el estado GPS para mostrar badges claros y sobrios en la UI.
 * @param {object|null} gps { poligonoDisponible, dentroPerimetro, distanciaMetros, toleranciaMetros, latitud, longitud }
 */
export function formatearEstadoGps(gps) {
  if (!gps || (gps.latitud === null && gps.distanciaMetros === null && gps.poligonoDisponible !== false)) {
    return {
      tipo: 'sin_senal',
      texto: 'Sin señal GPS',
      claseBadge: 'bg-slate-100 text-slate-700 border border-slate-300'
    }
  }

  if (gps.poligonoDisponible === false) {
    return {
      tipo: 'sin_poligono',
      texto: 'Predio sin polígono registrado',
      claseBadge: 'bg-amber-50 text-amber-800 border border-amber-200'
    }
  }

  if (gps.dentroPerimetro === true) {
    const dist = gps.distanciaMetros !== null && gps.distanciaMetros !== undefined
      ? ` (${Number(gps.distanciaMetros).toFixed(1)} m)`
      : ''
    return {
      tipo: 'dentro',
      texto: `Dentro del perímetro${dist}`,
      claseBadge: 'bg-emerald-50 text-emerald-800 border border-emerald-200'
    }
  }

  if (gps.distanciaMetros !== null && gps.distanciaMetros !== undefined) {
    return {
      tipo: 'fuera',
      texto: `Fuera de perímetro a ${Number(gps.distanciaMetros).toFixed(1)} m`,
      claseBadge: 'bg-rose-50 text-rose-800 border border-rose-200'
    }
  }

  return {
    tipo: 'sin_senal',
    texto: 'Sin señal GPS',
    claseBadge: 'bg-slate-100 text-slate-700 border border-slate-300'
  }
}

/**
 * Enmascara un código patrimonial dejando visibles únicamente los últimos 4 dígitos
 * (ej. "100000000000942" -> "•••••••••••0942") para evitar copia visual/manual en inspección física.
 * @param {string|number|null|undefined} codigo
 * @returns {string}
 */
export function enmascararCodigoPatrimonial(codigo) {
  const str = String(codigo || '').trim()
  if (!str) return '••••'
  if (str.length <= 4) return '•'.repeat(str.length)
  return `${'•'.repeat(str.length - 4)}${str.slice(-4)}`
}

/**
 * Clasifica los códigos escaneados en una sesión de Escaneo por Ambiente.
 * @param {Array} padronEsperado Activos registrados oficialmente en el aula
 * @param {Array<string>} codigosEscaneados Lista de códigos patrimoniales escaneados
 * @param {Array} detectadosOtroAmbiente Activos detectados que pertenecen a otro ambiente
 */
export function clasificarEscaneoAmbiente(
  padronEsperado = [],
  codigosEscaneados = [],
  detectadosOtroAmbiente = []
) {
  const setEscaneados = new Set(
    (codigosEscaneados || [])
      .map((c) => String(c || '').trim())
      .filter(Boolean)
  )

  const verificadosEnAula = []
  const pendientes = []

  for (const activo of padronEsperado || []) {
    const cod = String(activo?.codigoPatrimonial || '').trim()
    if (cod && setEscaneados.has(cod)) {
      verificadosEnAula.push(activo)
    } else {
      pendientes.push(activo)
    }
  }

  const totalEsperados = (padronEsperado || []).length
  const totalVerificados = verificadosEnAula.length
  const porcentaje = totalEsperados > 0
    ? Math.round((totalVerificados * 10000) / totalEsperados) / 100
    : 0

  return {
    verificadosEnAula,
    deOtroAmbiente: Array.isArray(detectadosOtroAmbiente) ? detectadosOtroAmbiente : [],
    pendientes,
    totalEsperados,
    totalVerificados,
    porcentaje
  }
}
