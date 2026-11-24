/**
 * Catálogo centralizado de Categorías de Bienes Patrimoniales (Grupo 6 de conceptos GAMLP).
 * Sincronizado con los clasificadores 1..7 (y equivalentes legados 501..507).
 */
export const CATEGORIAS_BIENES = [
  {
    value: 1,
    label: 'Mobiliario Escolar',
    shortLabel: 'Mobiliario Escolar',
    badge: 'Cat. 1',
    badgeClass: 'bg-sky-50 text-sky-800 border border-sky-200',
    textClass: 'text-sky-700',
    keywords: ['mobiliario']
  },
  {
    value: 2,
    label: 'Equipamiento Tecnológico y Computación',
    shortLabel: 'Equipamiento Tecnológico',
    badge: 'Cat. 2',
    badgeClass: 'bg-indigo-50 text-indigo-800 border border-indigo-200',
    textClass: 'text-indigo-700',
    keywords: ['tecnol', 'comput']
  },
  {
    value: 3,
    label: 'Equipamiento de Laboratorio',
    shortLabel: 'Equipamiento Laboratorio',
    badge: 'Cat. 3',
    badgeClass: 'bg-violet-50 text-violet-800 border border-violet-200',
    textClass: 'text-violet-700',
    keywords: ['laboratorio']
  },
  {
    value: 4,
    label: 'Maquinaria, Herramientas y Enseres',
    shortLabel: 'Maquinaria y Enseres',
    badge: 'Cat. 4',
    badgeClass: 'bg-amber-50 text-amber-800 border border-amber-200',
    textClass: 'text-amber-700',
    keywords: ['maquinaria', 'herramienta', 'enser']
  },
  {
    value: 5,
    label: 'Equipamiento Deportivo y Educación Física',
    shortLabel: 'Deportivo y Ed. Física',
    badge: 'Cat. 5',
    badgeClass: 'bg-emerald-50 text-emerald-800 border border-emerald-200',
    textClass: 'text-emerald-700',
    keywords: ['deport', 'educación física', 'educacion fisica', 'gimnasia']
  },
  {
    value: 6,
    label: 'Equipamiento de Educación Musical',
    shortLabel: 'Educación Musical',
    badge: 'Cat. 6',
    badgeClass: 'bg-rose-50 text-rose-800 border border-rose-200',
    textClass: 'text-rose-700',
    keywords: ['musical', 'música', 'musica', 'instrumento']
  },
  {
    value: 7,
    label: 'Juegos y Material Didáctico',
    shortLabel: 'Juegos y Didáctico',
    badge: 'Cat. 7',
    badgeClass: 'bg-teal-50 text-teal-800 border border-teal-200',
    textClass: 'text-teal-700',
    keywords: ['juego', 'didáctic', 'didactic', 'psicomotricidad']
  }
]

export const OPCIONES_CATEGORIAS_FILTRO = CATEGORIAS_BIENES.map((c) => ({
  value: c.value,
  label: c.label,
  badge: c.badge
}))

export const OPCIONES_CATEGORIAS_NUMERADAS = CATEGORIAS_BIENES.map((c) => ({
  value: c.value,
  label: `${c.value} - ${c.label}`
}))

/**
 * Normaliza códigos legados 501..507 hacia sus códigos canónicos 1..7.
 * @param {number|string|null|undefined} cat
 * @returns {number|null}
 */
export function normalizarCodigoCategoria(cat) {
  if (cat === null || cat === undefined || cat === '') return null
  const num = Number(cat)
  if (Number.isNaN(num) || num <= 0) return null
  if (num >= 501 && num <= 599) return num - 500
  return num
}

/**
 * Obtiene la etiqueta oficial legible para una categoría de bien (1..7).
 * Nunca degrada categorías 5, 6 o 7 a "Mobiliario Escolar" ni "Sin categoría".
 * @param {number|string|null|undefined} cat
 * @param {string|null} [fallbackNombre=null]
 * @returns {string}
 */
export function obtenerNombreCategoria(cat, fallbackNombre = null) {
  const norm = normalizarCodigoCategoria(cat)
  if (norm !== null) {
    const encontrada = CATEGORIAS_BIENES.find((c) => c.value === norm)
    if (encontrada) return encontrada.label
  }
  if (fallbackNombre && String(fallbackNombre).trim()) {
    return String(fallbackNombre).trim()
  }
  return 'Clasificador General'
}

/**
 * Retorna clases CSS sobrias y bien diferenciadas para el badge de cada categoría (1..7).
 * @param {number|string|null|undefined} cat
 * @returns {string}
 */
export function obtenerClaseBadgeCategoria(cat) {
  const norm = normalizarCodigoCategoria(cat)
  const encontrada = CATEGORIAS_BIENES.find((c) => c.value === norm)
  return encontrada ? encontrada.badgeClass : 'bg-slate-100 text-slate-700 border border-slate-200'
}

/**
 * Verifica si un registro de activo/catálogo coincide con una categoría filtrada (1..7).
 * Soporta código numérico directo, legado 501..507 y coincidencia textual de respaldo.
 * @param {object} item
 * @param {number|string} categoriaFiltro
 * @returns {boolean}
 */
export function coincideCategoriaBien(item, categoriaFiltro) {
  const catVal = normalizarCodigoCategoria(categoriaFiltro)
  if (catVal === null) return true

  const catItem = normalizarCodigoCategoria(item?.categoria)
  if (catItem !== null) {
    return catItem === catVal
  }

  const def = CATEGORIAS_BIENES.find((c) => c.value === catVal)
  if (!def) return false
  const nomCat = String(item?.nombreCategoria || '').toLowerCase()
  return def.keywords.some((kw) => nomCat.includes(kw))
}

/**
 * Combina el catálogo base 1..7 con conceptos dinámicos provenientes de /api/parametros/conceptos/grupo/6.
 * Mantiene las etiquetas canónicas 1..4 y refleja dinámicamente las categorías >= 5 desde base de datos.
 * @param {Array} conceptosGrupo6
 * @returns {Array<{value: number, label: string, badge: string}>}
 */
export function combinarOpcionesCategorias(conceptosGrupo6 = []) {
  const mapa = new Map()
  for (const c of CATEGORIAS_BIENES) {
    mapa.set(c.value, { value: c.value, label: c.label, badge: c.badge })
  }

  if (Array.isArray(conceptosGrupo6)) {
    for (const concepto of conceptosGrupo6) {
      const cod = normalizarCodigoCategoria(concepto?.codigo)
      const desc = String(concepto?.descripcion || '').trim()
      if (cod !== null && cod >= 5 && desc) {
        mapa.set(cod, { value: cod, label: desc, badge: `Cat. ${cod}` })
      }
    }
  }

  return Array.from(mapa.values()).sort((a, b) => a.value - b.value)
}
