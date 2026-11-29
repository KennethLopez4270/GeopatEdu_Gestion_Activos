/**
 * Política centralizada de contraseñas institucionales (GEOPAT-EDU).
 * Sincronizada con PoliticaContrasena.java en el backend.
 */
export const DEFAULT_PASSWORD = 'Password123!'

const NIVEL_CONFIG = {
  vacia: {
    etiqueta: '',
    segmentos: 0,
    barClass: 'bg-slate-200',
    textClass: 'text-slate-400'
  },
  debil: {
    etiqueta: 'Débil',
    segmentos: 1,
    barClass: 'bg-rose-500',
    textClass: 'text-rose-600'
  },
  media: {
    etiqueta: 'Media',
    segmentos: 2,
    barClass: 'bg-amber-500',
    textClass: 'text-amber-600'
  },
  segura: {
    etiqueta: 'Segura',
    segmentos: 3,
    barClass: 'bg-sky-500',
    textClass: 'text-sky-600'
  },
  muy_segura: {
    etiqueta: 'Muy Segura',
    segmentos: 4,
    barClass: 'bg-emerald-500',
    textClass: 'text-emerald-700'
  }
}

/**
 * Evalúa una contraseña en texto plano frente a la política institucional.
 * @param {string} valor
 */
export function evaluarContrasena(valor) {
  const str = String(valor ?? '')
  const cumpleLongitud = str.length >= 8
  const cumpleMayuscula = /[A-Z]/.test(str)
  const cumpleMinuscula = /[a-z]/.test(str)
  const cumpleNumero = /\d/.test(str)
  const cumpleSigno = /[^A-Za-z0-9\s]/.test(str)
  const sinEspacios = !/\s/.test(str)

  const esValida = Boolean(
    str.length > 0
    && cumpleLongitud
    && cumpleMayuscula
    && cumpleMinuscula
    && cumpleNumero
    && cumpleSigno
    && sinEspacios
  )

  let nivel = 'vacia'
  if (str.length > 0) {
    const puntaje = [
      cumpleLongitud,
      cumpleMayuscula && cumpleMinuscula,
      cumpleNumero,
      cumpleSigno
    ].filter(Boolean).length

    if (!sinEspacios || puntaje <= 1) {
      nivel = 'debil'
    } else if (puntaje === 2) {
      nivel = 'media'
    } else if (puntaje === 3) {
      nivel = 'segura'
    } else {
      nivel = 'muy_segura'
    }
  }

  const config = NIVEL_CONFIG[nivel]

  return {
    cumpleLongitud,
    cumpleMayuscula,
    cumpleMinuscula,
    cumpleNumero,
    cumpleSigno,
    sinEspacios,
    esValida,
    nivel,
    etiqueta: config.etiqueta,
    segmentos: config.segmentos,
    barClass: config.barClass,
    textClass: config.textClass
  }
}

/**
 * Retorna un mensaje legible con los requisitos faltantes si la contraseña no es válida.
 * @param {string} valor
 */
export function obtenerMensajeErrorContrasena(valor) {
  const ev = evaluarContrasena(valor)
  if (ev.esValida) return ''
  const faltantes = []
  if (!ev.sinEspacios) faltantes.push('no contener espacios')
  if (!ev.cumpleLongitud) faltantes.push('mínimo 8 caracteres')
  if (!ev.cumpleMayuscula) faltantes.push('al menos 1 mayúscula (A-Z)')
  if (!ev.cumpleMinuscula) faltantes.push('al menos 1 minúscula (a-z)')
  if (!ev.cumpleNumero) faltantes.push('al menos 1 número (0-9)')
  if (!ev.cumpleSigno) faltantes.push('al menos 1 signo especial (ej. ! @ # $ %)')
  return `La contraseña no cumple la política de seguridad: requiere ${faltantes.join(', ')}.`
}
