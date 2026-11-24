import { ref } from 'vue'
import parametrosService from '@/services/parametrosService'

/**
 * Catálogo centralizado de Categorías de Bienes Patrimoniales (Grupo 6 de conceptos GAMLP).
 * Sincronizado con los clasificadores 1..7 (y equivalentes legados 501..507), con soporte
 * reactivo y determinístico para categorías dinámicas creadas por ADMIN_UBM (código >= 8).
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

// Paleta sobria y determinística para categorías personalizadas (código >= 8)
export const PALETA_CATEGORIAS_DINAMICAS = [
  { badgeClass: 'bg-cyan-50 text-cyan-800 border border-cyan-200', textClass: 'text-cyan-700' },
  { badgeClass: 'bg-orange-50 text-orange-800 border border-orange-200', textClass: 'text-orange-700' },
  { badgeClass: 'bg-slate-100 text-slate-800 border border-slate-300', textClass: 'text-slate-700' },
  { badgeClass: 'bg-lime-50 text-lime-800 border border-lime-200', textClass: 'text-lime-700' }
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

// Estado reactivo compartido entre vistas (InventarioView, DeclaracionAltasView, BandejaIncorporacionesView)
export const categoriasBienesCache = ref([])
let cacheCargada = false

/**
 * Invalida la caché compartida de categorías de bienes para forzar recarga desde backend.
 */
export function invalidarCacheCategoriasBienes() {
  cacheCargada = false
  categoriasBienesCache.value = []
}

/**
 * Actualiza directamente la caché reactiva con una lista de categorías proveniente del backend.
 * @param {Array} lista
 */
export function establecerCacheCategoriasBienes(lista = []) {
  if (Array.isArray(lista)) {
    categoriasBienesCache.value = [...lista]
    cacheCargada = true
  }
}

/**
 * Carga las categorías de bienes (grupo 6) desde el backend con caché reactiva compartida.
 * @param {object} [opciones]
 * @param {boolean} [opciones.forzar=false] Si es true, invalida y vuelve a consultar la API.
 * @returns {Promise<Array>}
 */
export async function cargarCategoriasBienesDinamicas({ forzar = false } = {}) {
  if (cacheCargada && !forzar && categoriasBienesCache.value.length > 0) {
    return categoriasBienesCache.value
  }
  try {
    const lista = await parametrosService.listarCategoriasBienes()
    if (Array.isArray(lista) && lista.length > 0) {
      establecerCacheCategoriasBienes(lista)
      return categoriasBienesCache.value
    }
  } catch {
    try {
      const listaGrupo = await parametrosService.listarConceptosPorGrupo(6)
      if (Array.isArray(listaGrupo) && listaGrupo.length > 0) {
        establecerCacheCategoriasBienes(listaGrupo)
        return categoriasBienesCache.value
      }
    } catch {
      // Respaldo al catálogo estático 1..7
    }
  }
  return categoriasBienesCache.value
}

/**
 * Normaliza códigos legados 501..599 hacia sus códigos canónicos 1..N.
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
 * Obtiene la etiqueta oficial legible para una categoría de bien (1..7 y dinámicas >= 8).
 * Consulta primero la caché reactiva cargada desde conceptos (grupo_id = 6) y luego el respaldo estático.
 * Nunca degrada categorías >= 5 a "Mobiliario Escolar" ni "Sin categoría".
 * @param {number|string|null|undefined} cat
 * @param {string|null} [fallbackNombre=null]
 * @returns {string}
 */
export function obtenerNombreCategoria(cat, fallbackNombre = null) {
  const norm = normalizarCodigoCategoria(cat)
  if (norm !== null) {
    if (Array.isArray(categoriasBienesCache.value) && categoriasBienesCache.value.length > 0) {
      const dinamica = categoriasBienesCache.value.find(
        (c) => normalizarCodigoCategoria(c?.codigo) === norm
      )
      if (dinamica && String(dinamica.descripcion || '').trim()) {
        return String(dinamica.descripcion).trim()
      }
    }
    const encontrada = CATEGORIAS_BIENES.find((c) => c.value === norm)
    if (encontrada) return encontrada.label
  }
  if (fallbackNombre && String(fallbackNombre).trim()) {
    return String(fallbackNombre).trim()
  }
  return norm !== null ? `Categoría ${norm}` : 'Clasificador General'
}

/**
 * Retorna clases CSS sobrias y bien diferenciadas para el badge de cada categoría (1..7 y dinámicas >= 8).
 * Para códigos >= 8 asigna un color determinístico de la paleta institucional (cyan, orange, slate, lime).
 * @param {number|string|null|undefined} cat
 * @returns {string}
 */
export function obtenerClaseBadgeCategoria(cat) {
  const norm = normalizarCodigoCategoria(cat)
  if (norm === null) return 'bg-slate-100 text-slate-700 border border-slate-200'

  const encontrada = CATEGORIAS_BIENES.find((c) => c.value === norm)
  if (encontrada) return encontrada.badgeClass

  const idx = Math.abs(norm - 8) % PALETA_CATEGORIAS_DINAMICAS.length
  return PALETA_CATEGORIAS_DINAMICAS[idx].badgeClass
}

/**
 * Retorna la clase de color de texto determinística para métricas/desgloses por categoría.
 * @param {number|string|null|undefined} cat
 * @returns {string}
 */
export function obtenerClaseTextoCategoria(cat) {
  const norm = normalizarCodigoCategoria(cat)
  if (norm === null) return 'text-slate-700'

  const encontrada = CATEGORIAS_BIENES.find((c) => c.value === norm)
  if (encontrada) return encontrada.textClass

  const idx = Math.abs(norm - 8) % PALETA_CATEGORIAS_DINAMICAS.length
  return PALETA_CATEGORIAS_DINAMICAS[idx].textClass
}

/**
 * Verifica si un registro de activo/catálogo coincide con una categoría filtrada (1..N).
 * Soporta código numérico directo, legado 501..599 y coincidencia textual de respaldo.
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
  const nomCat = String(item?.nombreCategoria || '').toLowerCase()
  if (def) {
    return def.keywords.some((kw) => nomCat.includes(kw))
  }

  const nombreDinamico = obtenerNombreCategoria(catVal, '').toLowerCase()
  return Boolean(nombreDinamico && nomCat.includes(nombreDinamico))
}

/**
 * Combina el catálogo base 1..7 con conceptos dinámicos provenientes de /api/parametros/conceptos/grupo/6
 * o /api/parametros/conceptos/categorias-bienes.
 * Refleja dinámicamente cualquier categoría nueva (código >= 8) y ediciones de UBM.
 * @param {Array} conceptosGrupo6
 * @returns {Array<{value: number, label: string, badge: string}>}
 */
export function combinarOpcionesCategorias(conceptosGrupo6 = []) {
  const mapa = new Map()
  for (const c of CATEGORIAS_BIENES) {
    mapa.set(c.value, { value: c.value, label: c.label, badge: c.badge })
  }

  const fuente = Array.isArray(conceptosGrupo6) && conceptosGrupo6.length > 0
    ? conceptosGrupo6
    : categoriasBienesCache.value

  if (Array.isArray(fuente)) {
    for (const concepto of fuente) {
      const cod = normalizarCodigoCategoria(concepto?.codigo)
      const desc = String(concepto?.descripcion || '').trim()
      if (cod !== null && desc) {
        // Para códigos >= 5 o registros provenientes del endpoint dedicado de categorías (con totalBienesCatalogo),
        // reflejar siempre la descripción viva de BD; para respuestas genéricas grupo/6 en códigos 1..4 preservar etiquetas canónicas.
        const esEndpointCategorias = concepto?.totalBienesCatalogo !== undefined
        if (cod >= 5 || esEndpointCategorias) {
          mapa.set(cod, { value: cod, label: desc, badge: `Cat. ${cod}` })
        }
      }
    }
  }

  return Array.from(mapa.values()).sort((a, b) => a.value - b.value)
}
