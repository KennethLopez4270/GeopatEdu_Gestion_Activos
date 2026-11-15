/**
 * GEOPAT-EDU - Utilidad de Generación y Validación de Códigos Patrimoniales de 15 Dígitos
 *
 * Estructura de la Llave Numérica Pura GAMLP:
 * - Dígitos 1-2:   "10" (Prefijo institucional GAMLP / UBM)
 * - Dígitos 3-14:  12 dígitos numéricos secuenciales correlativos (000000000001..999999999999)
 * - Dígito 15:     Dígito verificador calculado mediante Algoritmo de Luhn (Módulo 10)
 *
 * Ejemplos Válidos:
 * - Secuencia 1: 100000000000017
 * - Secuencia 2: 100000000000025
 * - Secuencia 3: 100000000000033
 * - Secuencia 4: 100000000000041
 * - Secuencia 5: 100000000000059
 */

export function calcularDigitoLuhn(cadena14) {
  if (!cadena14 || cadena14.length !== 14) {
    throw new Error('La cadena base para calcular el dígito verificador debe tener exactamente 14 dígitos.')
  }

  let suma = 0
  let duplicar = true // Inicia duplicando desde la posición previa al DV (de derecha a izquierda)

  for (let i = cadena14.length - 1; i >= 0; i--) {
    let d = parseInt(cadena14.charAt(i), 10)
    if (isNaN(d)) {
      throw new Error(`Carácter no numérico encontrado en la posición ${i}: ${cadena14.charAt(i)}`)
    }
    if (duplicar) {
      d = d * 2
    }
    suma += d
    duplicar = !duplicar
  }

  const residuo = suma % 10
  return (10 - residuo) % 10
}

export function generarCodigo15Digitos(secuencia) {
  const num = Math.abs(parseInt(secuencia, 10)) || 1
  const seqStr = String(num).padStart(12, '0')
  const base14 = `10${seqStr}`
  const dv = calcularDigitoLuhn(base14)
  return `${base14}${dv}`
}

export function esValidoCodigo15Digitos(codigo) {
  if (!codigo || typeof codigo !== 'string') return false
  const limpio = codigo.trim()
  if (limpio.length !== 15 || !/^\d{15}$/.test(limpio)) return false
  if (!limpio.startsWith('10')) return false

  try {
    const base14 = limpio.substring(0, 14)
    const dvEsperado = calcularDigitoLuhn(base14)
    return parseInt(limpio.charAt(14), 10) === dvEsperado
  } catch (e) {
    return false
  }
}

