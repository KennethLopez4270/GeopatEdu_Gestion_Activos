import Swal from 'sweetalert2'

/**
 * Instancia base de SweetAlert2 con estilos coherentes con Tailwind CSS,
 * soporte responsivo para pantallas móviles (ancho mínimo 390px)
 * y protección estricta contra inyección XSS (solo texto plano).
 */
const baseSwal = Swal.mixin({
  customClass: {
    popup: 'rounded-2xl p-6 shadow-2xl border border-slate-200 font-sans max-w-[90vw] sm:max-w-md',
    title: 'text-xl font-bold text-slate-800 tracking-tight',
    htmlContainer: 'text-sm text-slate-600 leading-relaxed mt-2',
    confirmButton: 'inline-flex items-center justify-center px-4 py-2.5 rounded-xl font-semibold text-sm text-white shadow-sm transition-all focus:outline-none focus:ring-2 focus:ring-offset-2',
    cancelButton: 'inline-flex items-center justify-center px-4 py-2.5 rounded-xl font-semibold text-sm text-slate-700 bg-slate-100 hover:bg-slate-200 shadow-sm transition-all focus:outline-none focus:ring-2 focus:ring-offset-2 focus:ring-slate-400 mr-3',
    actions: 'mt-6 flex flex-row-reverse justify-center gap-3 w-full'
  },
  buttonsStyling: true,
  allowEscapeKey: true,
  focusConfirm: true
})

/**
 * Notificación modal de éxito.
 * @param {string} mensaje - Texto descriptivo (seguro contra XSS).
 * @param {string} [titulo='Operación exitosa'] - Título de la alerta.
 * @returns {Promise<SweetAlertResult>}
 */
export function notifyExito(mensaje, titulo = 'Operación exitosa') {
  return baseSwal.fire({
    icon: 'success',
    title: titulo,
    text: String(mensaje || ''),
    confirmButtonColor: '#16a34a', // Verde Tailwind (emerald-600 / green-600)
    confirmButtonText: 'Aceptar'
  })
}

/**
 * Notificación modal de error.
 * @param {string} mensaje - Mensaje descriptivo o del backend.
 * @param {string} [titulo='Ocurrió un error'] - Título de la alerta.
 * @returns {Promise<SweetAlertResult>}
 */
export function notifyError(mensaje, titulo = 'Ocurrió un error') {
  return baseSwal.fire({
    icon: 'error',
    title: titulo,
    text: String(mensaje || 'Ha ocurrido un error inesperado. Por favor, reintente.'),
    confirmButtonColor: '#dc2626', // Rojo Tailwind (red-600)
    confirmButtonText: 'Entendido'
  })
}

/**
 * Notificación modal de advertencia o validación previa.
 * @param {string} mensaje - Detalle de la observación.
 * @param {string} [titulo='Atención'] - Título de la alerta.
 * @returns {Promise<SweetAlertResult>}
 */
export function notifyAdvertencia(mensaje, titulo = 'Atención') {
  return baseSwal.fire({
    icon: 'warning',
    title: titulo,
    text: String(mensaje || ''),
    confirmButtonColor: '#d97706', // Ámbar Tailwind (amber-600)
    confirmButtonText: 'Entendido'
  })
}

/**
 * Notificación modal informativa.
 * @param {string} mensaje - Texto informativo.
 * @param {string} [titulo='Información'] - Título de la alerta.
 * @returns {Promise<SweetAlertResult>}
 */
export function notifyInfo(mensaje, titulo = 'Información') {
  return baseSwal.fire({
    icon: 'info',
    title: titulo,
    text: String(mensaje || ''),
    confirmButtonColor: '#2563eb', // Azul Tailwind (blue-600)
    confirmButtonText: 'Aceptar'
  })
}

/**
 * Diálogo de confirmación interactivo.
 * @param {Object} opciones
 * @param {string} opciones.titulo - Título descriptivo.
 * @param {string} opciones.mensaje - Mensaje con la pregunta o impacto.
 * @param {string} [opciones.textoConfirmar='Confirmar'] - Etiqueta del botón positivo.
 * @param {string} [opciones.textoCancelar='Cancelar'] - Etiqueta del botón negativo.
 * @param {boolean} [opciones.peligro=false] - Si es true, el botón se colorea de rojo.
 * @returns {Promise<boolean>} Devuelve true si el usuario confirmó, false si canceló o cerró.
 */
export async function confirmar({
  titulo = '¿Está seguro de continuar?',
  mensaje = '',
  textoConfirmar = 'Confirmar',
  textoCancelar = 'Cancelar',
  peligro = false
}) {
  const result = await baseSwal.fire({
    title: titulo,
    text: String(mensaje || ''),
    icon: peligro ? 'warning' : 'question',
    showCancelButton: true,
    confirmButtonText: textoConfirmar,
    cancelButtonText: textoCancelar,
    confirmButtonColor: peligro ? '#dc2626' : '#2563eb', // Rojo peligro o Azul estándar
    cancelButtonColor: '#64748b', // Slate gris
    reverseButtons: true
  })
  return Boolean(result.isConfirmed)
}

/**
 * Toast flotante no intrusivo en la esquina superior derecha.
 * @param {string} mensaje - Texto breve del aviso.
 * @param {'success'|'error'|'warning'|'info'} [tipo='success'] - Ícono del aviso.
 * @returns {Promise<SweetAlertResult>}
 */
export function toast(mensaje, tipo = 'success') {
  if (typeof window !== 'undefined' && !window.matchMedia) {
    window.matchMedia = () => ({
      matches: false,
      addListener: () => {},
      removeListener: () => {}
    })
  }
  try {
    return Swal.fire({
      toast: true,
      position: 'top-end',
      icon: tipo,
      title: String(mensaje || ''),
      showConfirmButton: false,
      timer: 3000,
      timerProgressBar: true,
      customClass: {
        popup: 'rounded-xl shadow-lg border border-slate-100 text-sm font-sans'
      }
    })
  } catch (err) {
    return Promise.resolve()
  }
}
