/**
 * Utilidades para la gestión de Solicitudes de Incorporación y Donaciones Escolares
 */

/**
 * Resuelve la preselección inteligente del catálogo municipal oficial
 * para un bien propuesto en una solicitud de incorporación / donación.
 *
 * Orden estricto:
 * 1) d.idCatalogo (si viene del trámite y existe en la lista de catálogo cargada).
 * 2) Coincidencia exacta (case-insensitive y trim) de d.nombreBien contra c.nombreBien.
 * 3) null (sin fallback ciego a catálogo[0] ni a pupitre ni a ningún bien arbitrario).
 *
 * @param {Object} d Detalle del bien a incorporar
 * @param {Array} listaCatalogo Listado oficial de catalogo_bienes
 * @returns {Number|null} ID del bien del catálogo preseleccionado o null
 */
export function resolverCatalogoInicial(d, listaCatalogo = []) {
  if (!d || !Array.isArray(listaCatalogo) || listaCatalogo.length === 0) {
    return null
  }

  // 1) Por idCatalogo si viene en el detalle y existe en el catálogo cargado
  if (d.idCatalogo && listaCatalogo.some(c => c.idCatalogo === d.idCatalogo)) {
    return d.idCatalogo
  }

  // 2) Por coincidencia exacta (case-insensitive y trim) de nombreBien
  if (d.nombreBien) {
    const nombreNormalizado = d.nombreBien.trim().toLowerCase()
    const match = listaCatalogo.find(
      c => c.nombreBien && c.nombreBien.trim().toLowerCase() === nombreNormalizado
    )
    if (match) {
      return match.idCatalogo
    }
  }

  // 3) Si no coincide, dejar explícitamente en null
  return null
}

/**
 * Valida si el lote de catalogaciones para dictamen UBM tiene bienes sin clasificador asignado.
 *
 * @param {Array} catalogaciones Lista de asignaciones { idDetalleInc, idCatalogo, codigoPatrimonial }
 * @returns {Boolean} true si algún bien tiene idCatalogo nulo o indefinido
 */
export function validarCatalogoIncompleto(catalogaciones = []) {
  if (!catalogaciones || catalogaciones.length === 0) return false
  return catalogaciones.some(c => c.idCatalogo == null)
}
