import { coincideCategoriaBien } from '@/utils/categoriasBienes'

/**
 * Utilidades puras para el filtrado reactivo del padrón maestro de inventario.
 * Función pura desacoplada de la vista para garantizar testabilidad unitaria y coherencia RBAC.
 */

/**
 * Determina si un activo fijo se encuentra con baja definitiva aprobada (marcaBaja === true).
 * @param {object} item Objeto activo (plano o DTO)
 * @returns {boolean}
 */
export function esDadoDeBaja(item) {
  if (!item) return false
  return item.marcaBaja === true || Number(item.estadoLegal) === 4
}

/**
 * Determina si un activo fijo se encuentra en proceso o trámite de baja (congelado por solicitud/reporte de daño).
 * En el backend (MovimientoTrazabilidadServiceImpl), mientras no se aprueba la resolución UBM,
 * marcaBaja permanece en false y estadoLegal se establece en 3.
 * Trámites de incorporación (código 2) no cuentan como baja.
 * @param {object} item Objeto activo (plano o DTO)
 * @returns {boolean}
 */
export function esBajaEnTramite(item) {
  if (!item) return false
  if (item.marcaBaja === true) return false
  const leg = Number(item.estadoLegal)
  return leg === 3
}

/**
 * Determina si un activo fijo se encuentra en custodia transitoria de dotación/incorporación (estadoLegal === 2).
 * @param {object} item Objeto activo (plano o DTO)
 * @returns {boolean}
 */
export function esDotacionEnTramite(item) {
  if (!item) return false
  if (item.marcaBaja === true) return false
  return Number(item.estadoLegal) === 2
}

/**
 * Filtra la lista de activos fijos según los criterios discriminantes y la unidad educativa.
 * 
 * @param {Array} activos Lista completa de activos a filtrar
 * @param {object} filtros Criterios de filtrado (busqueda, edificio, ue, ambiente, categoria, regimen, estadoFisico, operatividad, estadoPatrimonial)
 * @param {Array} todasUnidades Lista maestra de unidades educativas con su idSieInfraestructura
 * @returns {Array} Lista resultante de activos filtrados
 */
export function filtrarActivos(activos = [], filtros = {}, todasUnidades = []) {
  if (!Array.isArray(activos)) return []

  const filtroBusqueda = (filtros.filtroBusqueda ?? filtros.busqueda ?? '').trim()
  const filtroEdificio = filtros.filtroEdificio ?? filtros.idSieInfraestructura ?? null
  const filtroUe = filtros.filtroUe ?? filtros.idUe ?? null
  const filtroAmbiente = filtros.filtroAmbiente ?? filtros.idAmbiente ?? null
  const filtroCategoria = filtros.filtroCategoria ?? filtros.categoria ?? null
  const filtroBien = filtros.filtroBien ?? filtros.idCatalogo ?? filtros.idCatalogoBien ?? null
  const filtroRegimen = filtros.filtroRegimen ?? filtros.regimen ?? null
  const filtroEstadoFisico = filtros.filtroEstadoFisico ?? filtros.estadoFisico ?? null
  const filtroOperatividad = filtros.filtroOperatividad ?? filtros.operatividad ?? filtros.esOperativo ?? null
  const filtroEstadoPatrimonial = filtros.filtroEstadoPatrimonial ?? filtros.estadoPatrimonial ?? null

  return activos.filter(item => {
    if (!item) return false

    // 0. Normalización de atributos del activo (propiedades planas o anidadas)
    const rawSie = item.idSieInfraestructura ?? item.id_sie_infraestructura ?? item.ambiente?.idSieInfraestructura ?? item.ambiente?.id_sie_infraestructura ?? item.ambiente?.sieInfraestructura?.idSieInfraestructura ?? item.sieInfraestructura?.idSieInfraestructura
    const aIdSie = rawSie !== null && rawSie !== undefined && rawSie !== '' && !isNaN(Number(rawSie)) ? Number(rawSie) : null

    const rawUe = item.idUe ?? item.id_ue ?? item.ambiente?.idUe ?? item.ambiente?.id_ue ?? item.ambiente?.unidadEducativa?.idUe ?? item.unidadEducativa?.idUe
    const aIdUe = rawUe !== null && rawUe !== undefined && rawUe !== '' && !isNaN(Number(rawUe)) ? Number(rawUe) : null

    const rawAmbiente = item.idAmbiente ?? item.id_ambiente ?? item.ambiente?.idAmbiente ?? item.ambiente?.id_ambiente
    const aIdAmbiente = rawAmbiente !== null && rawAmbiente !== undefined && rawAmbiente !== '' && !isNaN(Number(rawAmbiente)) ? Number(rawAmbiente) : null

    const aTipoUso = Number(item.tipoUsoAmbiente ?? item.tipoUso ?? item.tipo_uso ?? item.ambiente?.tipoUso ?? item.ambiente?.tipo_uso ?? (item.esAmbienteCompartido ? 2 : 1))
    const esCompartido = aTipoUso === 2 || item.esAmbienteCompartido === true

    const rawCustodio = item.usuarioCustodio ?? item.idUsuarioCustodio ?? item.id_usuario_custodio
    const aIdCustodio = rawCustodio !== null && rawCustodio !== undefined && rawCustodio !== '' && !isNaN(Number(rawCustodio)) ? Number(rawCustodio) : null
    const esBajoMiCustodia = Boolean(filtros.idUsuarioCustodio && aIdCustodio !== null && aIdCustodio === Number(filtros.idUsuarioCustodio))

    // 1. Filtro por texto libre (Buscador instantáneo en tiempo real)
    if (filtroBusqueda) {
      const q = filtroBusqueda.toLowerCase()
      const qDigits = q.replace(/\D/g, '')
      const codPat = String(item.codigoPatrimonial || '').toLowerCase()
      const codPatDigits = codPat.replace(/\D/g, '')
      const nomBien = String(item.nombreBien || '').toLowerCase()
      const desc = String(item.descripcion || '').toLowerCase()
      const codClas = String(item.codigoClasificador || '').toLowerCase()
      const codSec = String(item.codigoSecundario || '').toLowerCase()
      const codAnt = String(item.codigoAnterior || '').toLowerCase()
      const custodio = String(item.usuarioCustodio || item.nombreCustodio || '').toLowerCase()
      const ciCustodio = String(item.ciCustodio || '').toLowerCase()
      const cargoCustodio = String(item.cargoCustodio || '').toLowerCase()
      const detalleCustodia = String(item.detalleCustodiaCompartida || '').toLowerCase()
      const ambiente = String(item.nombreAmbiente || '').toLowerCase()

      const coincideCodigo = codPat.includes(q) ||
        (qDigits.length >= 4 && codPatDigits.includes(qDigits)) ||
        codSec.includes(q) ||
        codAnt.includes(q) ||
        codClas.includes(q)

      const coincideTexto = nomBien.includes(q) ||
        desc.includes(q) ||
        custodio.includes(q) ||
        ciCustodio.includes(q) ||
        cargoCustodio.includes(q) ||
        detalleCustodia.includes(q) ||
        ambiente.includes(q)

      if (!coincideCodigo && !coincideTexto) {
        return false
      }
    }

    // 2. Filtro por edificio escolar
    if (filtroEdificio !== null && filtroEdificio !== '' && filtroEdificio !== undefined) {
      const idEdificioSel = Number(filtroEdificio)
      const coincideEdificio = aIdSie !== null && aIdSie === idEdificioSel
      if (!coincideEdificio && !esBajoMiCustodia) return false
    }

    // 3. Filtro por unidad educativa (Regla de uso exclusivo y uso compartido en edificio, o custodia saliente)
    if (filtroUe !== null && filtroUe !== '' && filtroUe !== undefined) {
      const idUeSel = Number(filtroUe)
      const ueObj = Array.isArray(todasUnidades)
        ? todasUnidades.find(u => Number(u.idUe ?? u.id_ue) === idUeSel)
        : null
      const idSieDeLaUe = ueObj
        ? (Number(ueObj.idSieInfraestructura ?? ueObj.id_sie_infraestructura) || Number(ueObj.sieInfraestructura?.idSieInfraestructura))
        : null

      if (filtros.esModoSaliente) {
        // En modo saliente, muestra activos de esa UE que correspondan a la custodia del director saliente
        const coincideUe = aIdUe === idUeSel || (idSieDeLaUe && aIdSie === idSieDeLaUe)
        const coincideCustodio = !filtros.idUsuarioCustodio || aIdCustodio === Number(filtros.idUsuarioCustodio)
        if (!coincideUe || !coincideCustodio) {
          return false
        }
      } else {
        // Activos en aulas exclusivas asignadas a esta UE
        const esExclusivoDeEstaUe = !esCompartido && aIdUe === idUeSel

        // Activos en aulas compartidas del mismo edificio escolar
        // Si el usuario es Director o personal de colegio (!filtros.esNivelCentral) y el backend ya filtró
        // los activos de su jurisdicción, los bienes en ambientes compartidos de su edificio
        // o bajo su custodia nunca deben ser descartados por un filtroEdificio vacío o falta de idSieDeLaUe.
        const esMismoPredio = idSieDeLaUe && aIdSie ? aIdSie === idSieDeLaUe : true
        const esCompartidoDelMismoEdificio = esCompartido && esMismoPredio && (
          (idSieDeLaUe && aIdSie && aIdSie === idSieDeLaUe) ||
          (aIdSie && filtroEdificio && aIdSie === Number(filtroEdificio)) ||
          (aIdUe === idUeSel) ||
          (filtros.esNivelCentral === false) ||
          (!idSieDeLaUe && !filtroEdificio)
        )

        if (!esExclusivoDeEstaUe && !esCompartidoDelMismoEdificio && !esBajoMiCustodia) {
          return false
        }
      }
    }

    // 4. Filtro por ambiente
    if (filtroAmbiente !== null && filtroAmbiente !== '' && filtroAmbiente !== undefined) {
      if (aIdAmbiente !== Number(filtroAmbiente)) return false
    }

    // 5. Filtro por categoría (1..7 homologado con clasificadores 501..507 y texto)
    if (filtroCategoria !== null && filtroCategoria !== undefined && filtroCategoria !== '' && filtroCategoria !== 0) {
      if (!coincideCategoriaBien(item, filtroCategoria)) {
        return false
      }
    }

    // 5b. Filtro por Bien / Tipo de Bien (idCatalogo o fallback seguro por clasificador / nombreBien)
    if (filtroBien !== null && filtroBien !== undefined && filtroBien !== '') {
      const idCatalogoSel = !isNaN(Number(filtroBien)) ? Number(filtroBien) : null
      const strBienSel = String(filtroBien).trim().toLowerCase()

      const rawIdCat = item.idCatalogo ?? item.id_catalogo ?? item.idCatalogoBien ?? item.catalogoBien?.idCatalogo ?? item.catalogo?.idCatalogo
      const aIdCat = rawIdCat !== null && rawIdCat !== undefined && rawIdCat !== '' && !isNaN(Number(rawIdCat)) ? Number(rawIdCat) : null

      const aCodClas = String(item.codigoClasificador ?? item.codigo_clasificador ?? item.catalogoBien?.codigoClasificador ?? '').trim().toLowerCase()
      const aNomBien = String(item.nombreBien ?? item.nombre_bien ?? item.catalogoBien?.nombreBien ?? '').trim().toLowerCase()

      let coincideBien = false
      if (idCatalogoSel !== null && aIdCat !== null) {
        coincideBien = aIdCat === idCatalogoSel
      }
      if (!coincideBien && strBienSel) {
        coincideBien = (aCodClas && aCodClas === strBienSel) || (aNomBien && aNomBien === strBienSel)
      }

      if (!coincideBien) {
        return false
      }
    }

    // 6. Filtro por régimen
    if (filtroRegimen !== null && filtroRegimen !== '') {
      if (filtroRegimen === 'compartido' && !esCompartido) return false
      if (filtroRegimen === 'exclusivo' && esCompartido) return false
    }

    // 7. Filtro por estado físico (1=Bueno, 2=Regular, 3=Malo, 4=Irreparable)
    if (filtroEstadoFisico !== null && filtroEstadoFisico !== undefined && filtroEstadoFisico !== '') {
      const efVal = Number(filtroEstadoFisico)
      const efItem = Number(item.estadoFisico)
      const nomEf = String(item.nombreEstadoFisico || '').toUpperCase()
      let coincideEf = false

      if (efVal === 1 && (efItem === 1 || nomEf.includes('BUENO') || nomEf.includes('ÓPTIMO'))) coincideEf = true
      else if (efVal === 2 && (efItem === 2 || nomEf.includes('REGULAR'))) coincideEf = true
      else if (efVal === 3 && (efItem === 3 || nomEf.includes('MALO') || nomEf.includes('REPARABLE'))) coincideEf = true
      else if (efVal === 4 && (efItem === 4 || nomEf.includes('IRREPARABLE') || nomEf.includes('BAJA'))) coincideEf = true
      else if (efItem === efVal) coincideEf = true

      if (!coincideEf) return false
    }

    // 8. Filtro por operatividad
    if (filtroOperatividad !== null && filtroOperatividad !== undefined && filtroOperatividad !== '') {
      const opEsperada = Boolean(filtroOperatividad)
      const opActual = Boolean(item.esOperativo)
      if (opActual !== opEsperada) return false
    }

    // 9. Filtro por Estado Patrimonial (Alta / Baja / En Trámite)
    if (filtroEstadoPatrimonial !== null && filtroEstadoPatrimonial !== '' && filtroEstadoPatrimonial !== undefined) {
      const deBaja = esDadoDeBaja(item)
      const enTramiteBaja = esBajaEnTramite(item)
      const enTramiteDotacion = esDotacionEnTramite(item)

      if (filtroEstadoPatrimonial === 'ALTA' && (deBaja || enTramiteBaja || enTramiteDotacion)) return false
      if (filtroEstadoPatrimonial === 'TRAMITE_DOTACION' && !enTramiteDotacion) return false
      if (filtroEstadoPatrimonial === 'TRAMITE_BAJA' && !enTramiteBaja) return false
      if (filtroEstadoPatrimonial === 'BAJA' && !deBaja) return false
    }

    return true
  })
}

/**
 * Evalúa si el usuario actual debe visualizar el conmutador de doble jurisdicción directiva.
 * Un director con una sola U.E. no ve el conmutador; solo directores con doble jurisdicción activa.
 * 
 * @param {object} usuario Usuario autenticado en el sistema
 * @param {object} contextoDirectivo Objeto de contexto de jurisdicción directiva
 * @returns {boolean}
 */
export function evaluarVisibilidadConmutador(usuario, contextoDirectivo) {
  if (!usuario) return false
  const esDirector = Number(usuario.rol) === 4 ||
    String(usuario.rolNombre || usuario.rolDesc || '').toUpperCase().includes('DIRECTOR')
  if (!esDirector) return false
  return Boolean(contextoDirectivo?.tieneDobleJurisdiccion)
}

/**
 * Determina si una fila/activo está en modo solo lectura de U.E. saliente.
 * En modo saliente, o si el activo pertenece a la U.E. saliente en relevo, se deshabilita la operación.
 * 
 * @param {object} item Activo a evaluar
 * @param {string} modoDirectorio Modo actual ('entrante' | 'saliente')
 * @param {object} contextoDirectivo Contexto directivo del usuario
 * @returns {boolean}
 */
export function esModoSalienteFila(item, modoDirectorio = 'entrante', contextoDirectivo = null) {
  if (modoDirectorio === 'saliente') return true
  if (contextoDirectivo?.ueSalienteEnRelevo && item) {
    const aIdUe = Number(item.idUe ?? item.ambiente?.idUe ?? item.ambiente?.unidadEducativa?.idUe)
    if (aIdUe === Number(contextoDirectivo.ueSalienteEnRelevo.idUe)) return true
  }
  return false
}

/**
 * Evalúa los permisos de operación de un activo físico para el Director:
 * En modo saliente: NO se pueden editar, trasladar ni dar de baja (solo lectura para relevo).
 * En modo entrante / titular: gestión total permitida.
 * 
 * @param {object} item Activo físico
 * @param {string} modoDirectorio Modo actual ('entrante' | 'saliente')
 * @param {object} contextoDirectivo Contexto directivo del usuario
 * @returns {{ puedeEditar: boolean, puedeTrasladar: boolean, puedeDarBaja: boolean, esSoloLectura: boolean }}
 */
export function evaluarPermisosOperacionActivo(item, modoDirectorio = 'entrante', contextoDirectivo = null) {
  const saliente = esModoSalienteFila(item, modoDirectorio, contextoDirectivo)
  return {
    puedeEditar: !saliente,
    puedeTrasladar: !saliente,
    puedeDarBaja: !saliente,
    esSoloLectura: saliente
  }
}

