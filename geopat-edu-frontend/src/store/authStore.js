import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { jwtDecode } from 'jwt-decode'
import api from '@/services/api'
import { toast } from '@/utils/notify'

export const ROLES_SISTEMA = {
  1: 'Administrador UBM',
  3: 'Dirección Municipal de Educación',
  4: 'Director de Unidad Educativa',
  5: 'Secretaría de Unidad Educativa',
  6: 'Conserje de Unidad Educativa'
}

export const useAuthStore = defineStore('auth', () => {
  // Estado
  const token = ref(localStorage.getItem('token') || null)
  const usuario = ref(
    localStorage.getItem('usuario') ? JSON.parse(localStorage.getItem('usuario')) : null
  )
  const loading = ref(false)
  const errorMensaje = ref(null)

  // Getters
  const isAuthenticated = computed(() => !!token.value)
  const userRole = computed(() => usuario.value?.rol || null)
  const rolNombre = computed(() => ROLES_SISTEMA[userRole.value] || 'Usuario')
  const isAdmin = computed(() => userRole.value === 1)
  const isDme = computed(() => userRole.value === 3)
  const isDirector = computed(() => userRole.value === 4)
  const isSecretaria = computed(() => userRole.value === 5)
  const isConserje = computed(() => userRole.value === 6)
  const isNivelCentral = computed(() => [1, 3].includes(userRole.value))
  const isCustodioEscolar = computed(() => [4, 5, 6].includes(userRole.value))
  const nombreCompleto = computed(() => {
    if (!usuario.value) return ''
    return `${usuario.value.nombres || ''} ${usuario.value.apellidos || ''}`.trim()
  })

  // Acciones
  async function login(credentials) {
    loading.value = true
    errorMensaje.value = null

    try {
      const response = await api.post('/seguridad/usuarios/login', {
        carnetIdentidad: credentials.carnetIdentidad,
        password: credentials.password,
        ipOrigen: credentials.ipOrigen || '127.0.0.1'
      })

      const data = response.data
      const jwtToken = data.token

      // 1. Guardar token
      token.value = jwtToken
      localStorage.setItem('token', jwtToken)

      // 2. Decodificar JWT para validar claims
      let decodedPayload = null
      try {
        decodedPayload = jwtDecode(jwtToken)
      } catch (decodeErr) {
        console.warn('Error al decodificar JWT payload:', decodeErr)
      }

      // 3. Establecer información del usuario institucional
      usuario.value = {
        idUsuario: data.idUsuario,
        carnetIdentidad: data.carnetIdentidad,
        nombres: data.nombres,
        apellidos: data.apellidos,
        rol: data.rol,
        idUe: data.idUe,
        nombreColegio: data.nombreColegio,
        tokenClaims: decodedPayload
      }

      localStorage.setItem('usuario', JSON.stringify(usuario.value))
      return data
    } catch (err) {
      console.error('Error durante el inicio de sesión:', err)
      if (err.response && err.response.status === 401) {
        errorMensaje.value = 'Credenciales incorrectas. Verifique carnet y contraseña.'
      } else if (err.response && err.response.data && err.response.data.mensaje) {
        errorMensaje.value = err.response.data.mensaje
      } else {
        errorMensaje.value = 'Error al comunicarse con el servidor de autenticación.'
      }
      throw err
    } finally {
      loading.value = false
    }
  }

  function logout() {
    token.value = null
    usuario.value = null
    errorMensaje.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('usuario')
  }

  function initAuth(routerInstance = null) {
    const rawToken = token.value || localStorage.getItem('token')
    if (!rawToken) {
      logout()
      return false
    }

    let esValido = true
    try {
      const decoded = jwtDecode(rawToken)
      if (decoded && decoded.exp !== undefined && decoded.exp !== null) {
        if (decoded.exp * 1000 <= Date.now()) {
          esValido = false
        }
      }
      // Token sin claim exp se trata como vigente
    } catch (err) {
      // Un token que no se puede decodificar se trata como inválido
      esValido = false
    }

    if (!esValido) {
      logout()
      toast('Su sesión expiró. Ingrese nuevamente.', 'warning')
      if (routerInstance && routerInstance.push) {
        routerInstance.push({ name: 'login' })
      }
      return false
    }

    token.value = rawToken
    const storedUser = localStorage.getItem('usuario')
    usuario.value = storedUser ? JSON.parse(storedUser) : null
    return true
  }

  return {
    // Estado
    token,
    usuario,
    loading,
    errorMensaje,
    // Getters
    isAuthenticated,
    userRole,
    rolNombre,
    isAdmin,
    isDme,
    isDirector,
    isSecretaria,
    isConserje,
    isNivelCentral,
    isCustodioEscolar,
    nombreCompleto,
    // Acciones
    login,
    logout,
    initAuth
  }
})

