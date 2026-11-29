import axios from 'axios'

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || import.meta.env.VITE_API_URL || '/api',
  headers: {
    'Content-Type': 'application/json'
  },
  timeout: 30000
})

// Interceptor de peticiones: inyecta automáticamente el token JWT
api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token')
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    // Para FormData, eliminar Content-Type fijo para que el navegador genere multipart/form-data con boundary válido
    if (typeof FormData !== 'undefined' && config.data instanceof FormData) {
      delete config.headers['Content-Type']
    }
    return config
  },
  (error) => {
    return Promise.reject(error)
  }
)

// Interceptor de respuestas: captura expiración de sesión (HTTP 401)
api.interceptors.response.use(
  (response) => response,
  (error) => {
    const requestUrl = error.config?.url || ''
    const esLoginRequest =
      requestUrl.includes('/seguridad/usuarios/login') || requestUrl.endsWith('/login')

    if (error.response && error.response.status === 401 && !esLoginRequest) {
      console.warn('Sesión no autorizada o token JWT expirado. Redirigiendo al login...')
      localStorage.removeItem('token')
      localStorage.removeItem('usuario')
      sessionStorage.removeItem('modoContexto')
      sessionStorage.removeItem('ueActiva')
      sessionStorage.removeItem('resumenRelevoActivo')
      sessionStorage.removeItem('contextoSeleccionado')
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

export default api

