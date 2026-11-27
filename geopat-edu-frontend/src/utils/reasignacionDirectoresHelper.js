/**
 * Utilidades puras para evaluación en vivo de la tabla de Reasignación Masiva de Directores
 * y precarga no bloqueante desde plantillas CSV/Excel.
 */

export function formatearNombreUe(ue) {
  if (!ue) return 'Unidad Educativa'
  const nombre = (ue.nombreColegio || 'Unidad Educativa').trim()
  const sie = (ue.codigoSieAcademico || ue.codigoSie || 'S/N').toString().trim()
  return `${nombre} (SIE: ${sie})`
}

export function normalizarCi(valor) {
  if (valor === null || valor === undefined) return ''
  return String(valor).trim()
}

/**
 * Determina si el texto escrito en el buscador tiene formato probable de Carnet de Identidad
 * (entre 4 y 20 caracteres alfanuméricos sin espacios con al menos 4 dígitos).
 * @param {string} texto
 * @returns {boolean}
 */
export function pareceCarnetIdentidad(texto) {
  const limpio = normalizarCi(texto)
  if (!limpio || /\s/.test(limpio) || limpio.length < 4 || limpio.length > 20) return false
  const soloAlfanum = /^[0-9A-Za-z-]+$/.test(limpio)
  const digitos = (limpio.match(/\d/g) || []).length
  return soloAlfanum && digitos >= 4
}

function crearDetalleUe(ue) {
  return {
    idUe: ue.idUe,
    nombreColegio: (ue.nombreColegio || 'Unidad Educativa').trim(),
    codigoSie: (ue.codigoSieAcademico || ue.codigoSie || 'S/N').toString().trim()
  }
}

/**
 * Retorna una copia limpia del mapa de asignaciones eliminando valores nulos o vacíos.
 * @param {Record<string|number, string|null|undefined>} asignaciones
 * @returns {Record<number, string>}
 */
export function limpiarAsignacionesVacias(asignaciones) {
  const limpio = {}
  if (!asignaciones || typeof asignaciones !== 'object') return limpio
  for (const [idUeStr, valor] of Object.entries(asignaciones)) {
    const ci = normalizarCi(valor)
    if (ci) {
      limpio[Number(idUeStr)] = ci
    }
  }
  return limpio
}

/**
 * Evalúa en vivo el estado de cada fila de la tabla editable:
 * - Detecta mismo titular actual ("Ya es el titular actual (sin cambio)") y lo excluye de cambios efectivos.
 * - Detecta directores propuestos duplicados en 2+ U.E. del mismo lote marcando TODAS las filas implicadas.
 * - Evalúa titularidad sobre el estado final consolidado de todas las U.E. activas:
 *   soporta rotaciones cruzadas (2, 3 o N colegios) y marca TODAS las filas implicadas cuando
 *   un director sigue siendo titular de otra U.E. no liberada en el mismo lote.
 *
 * @param {Array} unidades
 * @param {Record<string|number, string|null|undefined>} asignacionesManuales
 */
export function evaluarEstadoTablaEnVivo(unidades = [], asignacionesManuales = {}) {
  const asignacionesLimpias = limpiarAsignacionesVacias(asignacionesManuales)
  const porUe = {}

  const uesInicialesPorCi = new Map()
  for (const ue of unidades) {
    const ciActual = normalizarCi(ue.ciDirectorActual)
    if (ciActual) {
      if (!uesInicialesPorCi.has(ciActual)) uesInicialesPorCi.set(ciActual, [])
      uesInicialesPorCi.get(ciActual).push(ue)
    }
  }

  // Paso 1: clasificación individual por fila
  const propuestasPorCi = new Map()
  const idsUeBloqueadasPorRelevo = new Set()
  for (const ue of unidades) {
    const ciPropuesto = asignacionesLimpias[ue.idUe] || ''
    const ciActual = normalizarCi(ue.ciDirectorActual)

    if (!ciPropuesto) {
      porUe[ue.idUe] = {
        estado: 'SIN_SELECCION',
        esCambioEfectivo: false,
        tieneConflicto: false,
        esCambioCruzado: false,
        colegiosConflicto: [],
        colegiosConflictoDetalle: [],
        mensaje: ''
      }
      continue
    }

    if (!propuestasPorCi.has(ciPropuesto)) propuestasPorCi.set(ciPropuesto, [])
    propuestasPorCi.get(ciPropuesto).push(ue)

    if (ciActual && ciActual === ciPropuesto) {
      porUe[ue.idUe] = {
        estado: 'SIN_CAMBIO',
        esCambioEfectivo: false,
        tieneConflicto: false,
        esCambioCruzado: false,
        colegiosConflicto: [],
        colegiosConflictoDetalle: [],
        mensaje: 'Ya es el titular actual (sin cambio)'
      }
    } else if (ue.tieneRelevoAbierto) {
      idsUeBloqueadasPorRelevo.add(ue.idUe)
      const sufijoRelevo = ue.idRelevoAbierto ? ` (#${ue.idRelevoAbierto})` : ''
      porUe[ue.idUe] = {
        estado: 'RELEVO_ABIERTO',
        esCambioEfectivo: true,
        tieneConflicto: true,
        esCambioCruzado: false,
        colegiosConflicto: [],
        colegiosConflictoDetalle: [],
        mensaje: `Tiene un Relevo de Custodia abierto${sufijoRelevo} pendiente de conclusión; conclúyalo en /relevo-custodia antes de reasignar.`
      }
    } else {
      porUe[ue.idUe] = {
        estado: 'VALIDO',
        esCambioEfectivo: true,
        tieneConflicto: false,
        esCambioCruzado: false,
        colegiosConflicto: [],
        colegiosConflictoDetalle: [],
        mensaje: 'Cambio efectivo listo para vista previa'
      }
    }
  }

  // Paso 2: duplicados del mismo director propuesto en 2+ U.E. del mismo lote (marcar TODAS las filas implicadas)
  for (const [ci, grupoUes] of propuestasPorCi.entries()) {
    if (grupoUes.length >= 2) {
      for (const ue of grupoUes) {
        const otrasUes = grupoUes.filter(o => o.idUe !== ue.idUe)
        const otros = otrasUes.map(o => formatearNombreUe(o))
        const otrosDetalle = otrasUes.map(o => crearDetalleUe(o))
        const estadoActual = porUe[ue.idUe]
        porUe[ue.idUe] = {
          ...estadoActual,
          estado: 'DUPLICADO',
          tieneConflicto: true,
          esCambioCruzado: false,
          colegiosConflicto: otros,
          colegiosConflictoDetalle: otrosDetalle,
          mensaje: `Duplicado en el mismo lote (CI: ${ci}) con: ${otros.join(', ')}`
        }
      }
    }
  }

  // Paso 3: simular estado final consolidado sobre TODAS las U.E. activas
  const titularFinalPorUe = new Map()
  for (const ue of unidades) {
    const st = porUe[ue.idUe]
    const ciPropuesto = asignacionesLimpias[ue.idUe] || ''
    if (st && st.estado === 'VALIDO' && ciPropuesto) {
      titularFinalPorUe.set(ue.idUe, ciPropuesto)
    } else {
      titularFinalPorUe.set(ue.idUe, normalizarCi(ue.ciDirectorActual))
    }
  }

  const uesFinalesPorCi = new Map()
  for (const ue of unidades) {
    const ciFinal = titularFinalPorUe.get(ue.idUe)
    if (ciFinal) {
      if (!uesFinalesPorCi.has(ciFinal)) uesFinalesPorCi.set(ciFinal, [])
      uesFinalesPorCi.get(ciFinal).push(ue)
    }
  }

  // Paso 4: verificar titularidad en otra U.E. no liberada vs rotación cruzada válida
  for (const ue of unidades) {
    const st = porUe[ue.idUe]
    if (!st || st.estado !== 'VALIDO') continue

    const ciPropuesto = asignacionesLimpias[ue.idUe]
    const uesPrevias = (uesInicialesPorCi.get(ciPropuesto) || []).filter(u => u.idUe !== ue.idUe)
    const uesFinalesOtras = (uesFinalesPorCi.get(ciPropuesto) || []).filter(u => u.idUe !== ue.idUe)

    if (uesFinalesOtras.length > 0) {
      const nombresConflicto = uesFinalesOtras.map(u => formatearNombreUe(u))
      const detalleConflicto = uesFinalesOtras.map(u => crearDetalleUe(u))
      const bloqueadasPorRelevo = uesFinalesOtras.filter(u => idsUeBloqueadasPorRelevo.has(u.idUe))
      const mensajeConflicto = bloqueadasPorRelevo.length > 0
        ? `No puede liberar su titularidad en ${bloqueadasPorRelevo.map(u => formatearNombreUe(u)).join(', ')} porque tiene un Relevo de Custodia abierto`
        : `Ya es titular de ${nombresConflicto.join(', ')} (no liberada en este lote)`

      porUe[ue.idUe] = {
        ...st,
        estado: 'TITULAR_OCUPADO',
        tieneConflicto: true,
        esCambioCruzado: false,
        colegiosConflicto: nombresConflicto,
        colegiosConflictoDetalle: detalleConflicto,
        mensaje: mensajeConflicto
      }

      // Marcar también las U.E. cuyo titular actual está en conflicto para que TODAS las filas implicadas muestren alerta
      for (const ueOtra of uesFinalesOtras) {
        const stOtra = porUe[ueOtra.idUe]
        if (!stOtra) continue
        const conflictoConEsta = formatearNombreUe(ue)
        const lista = Array.from(new Set([...(stOtra.colegiosConflicto || []), conflictoConEsta]))
        const detalleExistente = stOtra.colegiosConflictoDetalle || []
        const detalleActualizado = detalleExistente.some(d => d.idUe === ue.idUe)
          ? detalleExistente
          : [...detalleExistente, crearDetalleUe(ue)]
        if (stOtra.estado === 'SIN_SELECCION' || stOtra.estado === 'SIN_CAMBIO' || stOtra.estado === 'CONFLICTO_TITULAR_ACTUAL') {
          porUe[ueOtra.idUe] = {
            ...stOtra,
            estado: 'CONFLICTO_TITULAR_ACTUAL',
            tieneConflicto: true,
            colegiosConflicto: lista,
            colegiosConflictoDetalle: detalleActualizado,
            mensaje: `Su titular actual fue propuesto en ${lista.join(', ')} (rote esta U.E. o corrija la otra fila)`
          }
        }
      }
    } else if (uesPrevias.length > 0) {
      const origen = uesPrevias.map(u => formatearNombreUe(u)).join(', ')
      porUe[ue.idUe] = {
        ...st,
        esCambioCruzado: true,
        mensaje: `Rotación cruzada en lote (libera ${origen})`
      }
    }
  }

  let totalCambiosEfectivos = 0
  let totalValidosEnVivo = 0
  let totalSinCambioEnVivo = 0
  let totalFilasConConflicto = 0

  for (const ue of unidades) {
    const st = porUe[ue.idUe]
    if (!st) continue
    if (st.esCambioEfectivo) totalCambiosEfectivos++
    if (st.estado === 'VALIDO') totalValidosEnVivo++
    if (st.estado === 'SIN_CAMBIO') totalSinCambioEnVivo++
    if (st.tieneConflicto) totalFilasConConflicto++
  }

  return {
    porUe,
    totalCambiosEfectivos,
    totalValidosEnVivo,
    totalSinCambioEnVivo,
    totalFilasConConflicto
  }
}

/**
 * Construye las filas efectivas para enviar a POST /validar,
 * excluyendo entradas vacías y filas donde el director propuesto es el titular actual (SIN_CAMBIO).
 *
 * @param {Array} unidades
 * @param {Record<string|number, string|null|undefined>} asignacionesManuales
 */
export function construirFilasParaValidacion(unidades = [], asignacionesManuales = {}) {
  const limpias = limpiarAsignacionesVacias(asignacionesManuales)
  const filas = []
  for (const ue of unidades) {
    const ciPropuesto = limpias[ue.idUe]
    if (!ciPropuesto) continue
    const ciActual = normalizarCi(ue.ciDirectorActual)
    if (ciActual && ciActual === ciPropuesto) {
      // No se cuenta ni envía como modificación efectiva
      continue
    }
    filas.push({
      codigoSie: ue.codigoSieAcademico,
      ciDirectorNuevo: ciPropuesto
    })
  }
  return filas
}

/**
 * Procesa la respuesta de POST /validar-archivo para precargar de forma NO BLOQUEANTE
 * todas las asignaciones recuperables en la tabla editable y armar el resumen claro.
 *
 * @param {object} respuestaValidacion
 * @param {Array} unidades
 * @param {string} nombreArchivo
 */
export function precargarTablaDesdePlantilla(respuestaValidacion, unidades = [], nombreArchivo = '') {
  const filas = Array.isArray(respuestaValidacion?.filas) ? respuestaValidacion.filas : []
  const noRecuperablesBackend = Array.isArray(respuestaValidacion?.filasNoRecuperables)
    ? respuestaValidacion.filasNoRecuperables
    : []

  const claveFila = (f) => `${f?.numeroFila ?? ''}|${normalizarCi(f?.codigoSie)}|${normalizarCi(f?.ciDirectorNuevo)}`
  const clavesNoRec = new Set(noRecuperablesBackend.map(claveFila))
  const asignacionesCargadas = {}
  const filasNoRecuperables = [...noRecuperablesBackend]

  let totalValidasCargadas = 0
  let totalSinCambioCargadas = 0
  let totalConflictosCargados = 0
  const idsUeEnPlantilla = new Set()

  for (const f of filas) {
    if (f.idUe != null) {
      idsUeEnPlantilla.add(f.idUe)
    }

    if (clavesNoRec.has(claveFila(f))) continue

    // Recuperable para tabla editable si resolvió U.E. y Director válido (Rol 4)
    const ciNuevo = normalizarCi(f.ciDirectorNuevo)
    if (f.idUe != null && f.idDirectorNuevo != null && ciNuevo) {
      asignacionesCargadas[f.idUe] = ciNuevo
      if (f.estadoValidacion === 'VALIDO') {
        totalValidasCargadas++
      } else if (f.estadoValidacion === 'SIN_CAMBIO') {
        totalSinCambioCargadas++
      } else {
        totalConflictosCargados++
      }
    } else if (noRecuperablesBackend.length === 0 && f.estadoValidacion === 'ERROR') {
      filasNoRecuperables.push(f)
    }
  }

  let uesNoMencionadas = Array.isArray(respuestaValidacion?.uesNoMencionadas)
    ? respuestaValidacion.uesNoMencionadas
    : null

  if (uesNoMencionadas === null) {
    uesNoMencionadas = unidades
      .filter(u => !idsUeEnPlantilla.has(u.idUe))
      .map(u => formatearNombreUe(u))
  }

  return {
    asignacionesCargadas,
    resumenPlantilla: {
      nombreArchivo,
      totalFilasArchivo: respuestaValidacion?.totalFilas ?? filas.length,
      totalCargadasEnTabla: Object.keys(asignacionesCargadas).length,
      totalValidasCargadas,
      totalSinCambioCargadas,
      totalConflictosCargados,
      totalNoRecuperables: filasNoRecuperables.length,
      filasNoRecuperables,
      totalUesNoMencionadas: respuestaValidacion?.totalUesNoMencionadas ?? uesNoMencionadas.length,
      uesNoMencionadas
    }
  }
}

/**
 * Remueve de `filasNoRecuperables` la fila exacta que originó el alta (por referencia o
 * `numeroFila + codigoSie`) y cualquier otra fila no recuperable cuyo CI coincida con el
 * director recién creado, recalculando `totalNoRecuperables`, `totalCargadasEnTabla` y
 * `totalValidasCargadas`, y devolviendo `uesResueltas` para auto-asignar todas las filas afectadas.
 *
 * @param {object|null} resumenPlantilla
 * @param {{ filaOrigen?: object|null, ciCreado: string, asignacionesManuales?: Record<string|number, string> }} opciones
 */
export function resolverFilasNoRecuperablesTrasAlta(
  resumenPlantilla,
  { filaOrigen = null, ciCreado = '', asignacionesManuales = null } = {}
) {
  if (!resumenPlantilla || !Array.isArray(resumenPlantilla.filasNoRecuperables)) {
    return resumenPlantilla
  }
  const ciNorm = normalizarCi(ciCreado)
  const resueltas = []
  const restantes = []

  for (const nr of resumenPlantilla.filasNoRecuperables) {
    const esMismaRef = Boolean(filaOrigen && nr === filaOrigen)
    const esMismaFilaSie = Boolean(
      filaOrigen &&
      filaOrigen.numeroFila != null &&
      nr.numeroFila === filaOrigen.numeroFila &&
      normalizarCi(nr.codigoSie) === normalizarCi(filaOrigen.codigoSie)
    )
    const esMismoCiNoReg = Boolean(ciNorm && nr.ciNoRegistrado && normalizarCi(nr.ciDirectorNuevo) === ciNorm)

    if (esMismaRef || esMismaFilaSie || esMismoCiNoReg) {
      resueltas.push(nr)
    } else {
      restantes.push(nr)
    }
  }

  const uesResueltasSet = new Set()
  if (filaOrigen?.idUe != null) {
    uesResueltasSet.add(filaOrigen.idUe)
  }
  for (const r of resueltas) {
    if (r?.idUe != null) {
      uesResueltasSet.add(r.idUe)
    }
  }
  const uesResueltas = Array.from(uesResueltasSet)

  const prevCargadas = Number(resumenPlantilla.totalCargadasEnTabla || 0)
  const prevValidas = Number(resumenPlantilla.totalValidasCargadas || 0)
  const nuevasConUe = uesResueltas.length

  const totalCargadasEnTabla = asignacionesManuales && typeof asignacionesManuales === 'object'
    ? Object.keys(limpiarAsignacionesVacias(asignacionesManuales)).length
    : prevCargadas + nuevasConUe

  const totalValidasCargadas = prevValidas + nuevasConUe

  return {
    ...resumenPlantilla,
    filasNoRecuperables: restantes,
    totalNoRecuperables: restantes.length,
    totalCargadasEnTabla,
    totalValidasCargadas,
    uesResueltas
  }
}

