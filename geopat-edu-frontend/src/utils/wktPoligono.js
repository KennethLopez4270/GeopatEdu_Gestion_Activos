/**
 * Utilidades puras para el parseo, serialización y cálculo geométrico
 * de polígonos WKT (Well-Known Text) en formato PostGIS EPSG:4326.
 */

/**
 * Coordenadas de referencia cívica de la ciudad de La Paz (Centro / Plaza Murillo)
 */
export const COORDENADAS_DEFECTO_LA_PAZ = {
  lat: -16.4957,
  lng: -68.1335
}

/**
 * Longitud máxima permitida por la columna sie_infraestructura.area_poligono_gps (varchar(255)).
 */
export const MAX_WKT_POLIGONO_LENGTH = 255

/**
 * Parsea una cadena WKT POLYGON((lon1 lat1, lon2 lat2, ...)) a una lista de vértices únicos { lat, lng }.
 * Elimina automáticamente el vértice de cierre si coincide con el inicial.
 * Tolerante a espacios múltiples, mayúsculas/minúsculas y formatos numéricos con signo negativo.
 *
 * @param {string|null|undefined} wkt Cadena en formato WKT POLYGON
 * @returns {Array<{ lat: number, lng: number }>} Lista de vértices únicos
 */
export function parsearWktAPuntos(wkt) {
  if (!wkt || typeof wkt !== 'string') {
    return []
  }

  // Extraer el contenido entre los paréntesis más internos (( ... ))
  const matches = wkt.match(/\(\s*\(\s*([^()]+)\s*\)\s*\)/i)
  if (!matches || !matches[1]) {
    return []
  }

  const pares = matches[1].split(',')
  const vertices = []

  for (const par of pares) {
    const partes = par.trim().split(/\s+/)
    if (partes.length >= 2) {
      const p0 = parseFloat(partes[0])
      const p1 = parseFloat(partes[1])
      if (!isNaN(p0) && !isNaN(p1)) {
        // En La Paz / Bolivia: Longitud ~ -68.x (magnitud mayor) y Latitud ~ -16.x
        // Si el WKT viene en formato estándar lon lat:
        let lng = p0
        let lat = p1
        if (Math.abs(p0) < Math.abs(p1)) {
          // Si por error vinieron invertidas (lat lon)
          lat = p0
          lng = p1
        }
        vertices.push({ lat, lng })
      }
    }
  }

  // Eliminar el punto de cierre duplicado si coincide con el primero
  if (vertices.length > 1) {
    const primerPunto = vertices[0]
    const ultimoPunto = vertices[vertices.length - 1]
    const deltaLat = Math.abs(primerPunto.lat - ultimoPunto.lat)
    const deltaLng = Math.abs(primerPunto.lng - ultimoPunto.lng)
    if (deltaLat < 1e-6 && deltaLng < 1e-6) {
      vertices.pop()
    }
  }

  return vertices
}

/**
 * Serializa un array de puntos [{ lat, lng }] o [[lat, lng]] a una cadena WKT POLYGON.
 * Requiere un mínimo de 3 vértices únicos.
 * Cierra automáticamente el anillo repitiendo el primer vértice al final.
 *
 * @param {Array<{ lat: number, lng: number }|number[]>} puntos Lista de vértices
 * @returns {string|null} Cadena POLYGON((lon1 lat1, ...)) o null si no cuenta con al menos 3 vértices
 */
export function serializarPuntosAWkt(puntos) {
  if (!Array.isArray(puntos) || puntos.length < 3) {
    return null
  }

  const normalizados = puntos.map(pt => {
    if (Array.isArray(pt)) {
      return { lat: Number(pt[0]), lng: Number(pt[1]) }
    }
    return { lat: Number(pt.lat), lng: Number(pt.lng) }
  }).filter(pt => !isNaN(pt.lat) && !isNaN(pt.lng))

  if (normalizados.length < 3) {
    return null
  }

  const coordsStr = normalizados.map(pt => `${pt.lng.toFixed(5)} ${pt.lat.toFixed(5)}`).join(', ')
  const primerPunto = normalizados[0]
  const cierreStr = `${primerPunto.lng.toFixed(5)} ${primerPunto.lat.toFixed(5)}`

  return `POLYGON((${coordsStr}, ${cierreStr}))`
}

/**
 * Verifica que una cadena WKT no exceda el límite de caracteres de BD (255 por defecto).
 *
 * @param {string|null|undefined} wkt Cadena WKT
 * @param {number} maxLen Longitud máxima permitida
 * @returns {boolean} true si está dentro del límite
 */
export function esWktDentroDeLimite(wkt, maxLen = MAX_WKT_POLIGONO_LENGTH) {
  if (!wkt || typeof wkt !== 'string') {
    return true
  }
  return wkt.trim().length <= maxLen
}

/**
 * Calcula el centroide geométrico promedio de una lista de puntos.
 *
 * @param {Array<{ lat: number, lng: number }|number[]>} puntos Lista de puntos
 * @returns {{ lat: number, lng: number }} Centroide o coordenadas por defecto de La Paz
 */
export function calcularCentroide(puntos) {
  if (!Array.isArray(puntos) || puntos.length === 0) {
    return { ...COORDENADAS_DEFECTO_LA_PAZ }
  }

  let sumaLat = 0
  let sumaLng = 0
  let validos = 0

  for (const pt of puntos) {
    const lat = Array.isArray(pt) ? Number(pt[0]) : Number(pt.lat)
    const lng = Array.isArray(pt) ? Number(pt[1]) : Number(pt.lng)
    if (!isNaN(lat) && !isNaN(lng)) {
      sumaLat += lat
      sumaLng += lng
      validos++
    }
  }

  if (validos === 0) {
    return { ...COORDENADAS_DEFECTO_LA_PAZ }
  }

  return {
    lat: sumaLat / validos,
    lng: sumaLng / validos
  }
}
