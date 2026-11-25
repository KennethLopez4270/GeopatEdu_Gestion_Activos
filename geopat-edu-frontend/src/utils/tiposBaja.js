import { ref } from 'vue'
import parametrosService from '@/services/parametrosService'

/**
 * Catálogo paramétrico de Tipos de Baja Patrimonial (conceptos grupo_id = 17).
 * Resuelve descripciones dinámicamente desde el backend con caché reactiva compartida
 * y respaldo determinístico para los 6 motivos base normativos (códigos 1..6).
 */
export const TIPOS_BAJA_BASE = [
  { codigo: 1, descripcion: 'Deterioro o Desgaste Irreparable' },
  { codigo: 2, descripcion: 'Obsolescencia Tecnológica o Funcional' },
  { codigo: 3, descripcion: 'Robo o Hurto' },
  { codigo: 4, descripcion: 'Extravío o Pérdida' },
  { codigo: 5, descripcion: 'Siniestro o Caso Fortuito' },
  { codigo: 6, descripcion: 'Destrucción Accidental o Vandalismo' }
]

export const tiposBajaCache = ref([])
let cacheCargada = false

export function invalidarCacheTiposBaja() {
  cacheCargada = false
  tiposBajaCache.value = []
}

export function establecerCacheTiposBaja(lista = []) {
  if (Array.isArray(lista)) {
    tiposBajaCache.value = [...lista]
    cacheCargada = true
  }
}

export async function cargarTiposBaja({ forzar = false } = {}) {
  if (cacheCargada && !forzar && tiposBajaCache.value.length > 0) {
    return tiposBajaCache.value
  }
  try {
    const data = await parametrosService.listarTiposBaja()
    if (Array.isArray(data) && data.length > 0) {
      tiposBajaCache.value = data
      cacheCargada = true
      return tiposBajaCache.value
    }
  } catch (err) {
    console.warn('No se pudo cargar tipos de baja desde backend; usando respaldo base:', err?.message || err)
  }
  if (tiposBajaCache.value.length === 0) {
    tiposBajaCache.value = TIPOS_BAJA_BASE.map((t) => ({
      conceptoId: null,
      codigo: t.codigo,
      descripcion: t.descripcion,
      totalActivosConTipoBaja: 0
    }))
  }
  return tiposBajaCache.value
}

export function obtenerTiposBajaDinamicos() {
  if (tiposBajaCache.value.length > 0) {
    return tiposBajaCache.value
  }
  return TIPOS_BAJA_BASE
}

export function obtenerOpcionesTiposBaja() {
  return obtenerTiposBajaDinamicos().map((t) => ({
    value: Number(t.codigo),
    label: `${t.codigo} - ${t.descripcion}`
  }))
}

export function obtenerNombreTipoBaja(codigo, listaOverride = null) {
  if (codigo === null || codigo === undefined || codigo === '') return null
  const num = Number(codigo)
  const fuente = Array.isArray(listaOverride) && listaOverride.length > 0
    ? listaOverride
    : obtenerTiposBajaDinamicos()
  const encontrado = fuente.find((t) => Number(t.codigo) === num)
  if (encontrado?.descripcion) {
    return encontrado.descripcion
  }
  const base = TIPOS_BAJA_BASE.find((t) => t.codigo === num)
  return base ? base.descripcion : `Motivo #${num}`
}
