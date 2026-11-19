/**
 * Funciones puras para construcción y alineación de payloads de dotaciones escolares (HU-14)
 * Garantiza coincidencia exacta de nombres con SolicitudDotacionCreateDTO del backend:
 * - cantidad (número de unidades requeridas)
 * - descripcionPedido (justificativo técnico o pedido)
 * - usuarioSolicitante (funcionario que inicia el trámite)
 * - usuarioDirector (para compatibilidad de titularidad)
 * - idCatalogo (bien solicitado)
 * - idUe (unidad educativa destino)
 */

/**
 * Construye el payload para registro de dotación de oficio por la DME
 * @param {object} form - Formulario reactivo con datos de oficio
 * @param {number} idUsuario - ID del usuario solicitante de DME
 * @returns {object} Payload alineado con SolicitudDotacionCreateDTO
 */
export function construirPayloadDotacionOficio(form, idUsuario) {
  const cantidad = Number(form?.cantidadSolicitada ?? form?.cantidad ?? 0)
  const descripcion = (form?.justificativo ?? form?.descripcionPedido ?? '').trim()
  return {
    idUe: form?.idUe ?? null,
    idCatalogo: form?.idCatalogo ?? null,
    cantidad,
    descripcionPedido: descripcion,
    usuarioDirector: idUsuario ?? null,
    usuarioSolicitante: idUsuario ?? null
  }
}

/**
 * Construye el payload para solicitud de dotación escolar emitida por el Director (HU-14)
 * @param {object} form - Formulario reactivo con datos de la solicitud
 * @param {number} idUe - ID de la Unidad Educativa solicitante
 * @param {number} idUsuario - ID del Director solicitante
 * @returns {object} Payload alineado con SolicitudDotacionCreateDTO
 */
export function construirPayloadSolicitudDotacion(form, idUe, idUsuario) {
  const cantidad = Number(form?.cantidadSolicitada ?? form?.cantidad ?? 0)
  const descripcion = (form?.justificativo ?? form?.descripcionPedido ?? '').trim()
  return {
    idUe: idUe ?? form?.idUe ?? null,
    idCatalogo: form?.idCatalogo ?? null,
    cantidad,
    descripcionPedido: descripcion,
    usuarioDirector: idUsuario ?? null,
    usuarioSolicitante: idUsuario ?? null
  }
}
