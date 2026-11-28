import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { jwtDecode } from 'jwt-decode'
import api from '@/services/api'
import { toast } from '@/utils/notify'

export const ROLES_SISTEMA = {
  1: 'Administrador UBM',
  3: 'Dirección Municipal de Educación (DME)',
  4: 'Director de Unidad Educativa',
  5: 'Secretaría',
  6: 'Conserje'
}

export const useAuthStore = defineStore('auth', () => {
  // Estado
  const token = ref(localStorage.getItem('token') || null)
  const usuario = ref(
    localStorage.getItem('usuario') ? JSON.parse(localStorage.getItem('usuario')) : null
  )
  const loading = ref(false)
  const errorMensaje = ref(null)

  // Estado de contexto para directores (Titular vs. Saliente con activos a su cargo)
  const modoContexto = ref(sessionStorage.getItem('modoContexto') || 'TITULAR') // 'TITULAR' | 'SALIENTE'
  const ueActiva = ref(
    sessionStorage.getItem('ueActiva') ? JSON.parse(sessionStorage.getItem('ueActiva')) : null
  )
  const resumenRelevoActivo = ref(
    sessionStorage.getItem('resumenRelevoActivo')
      ? JSON.parse(sessionStorage.getItem('resumenRelevoActivo'))
      : null
  )
  const contextoDirectivo = ref(null)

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

  // Getters de Contexto Directivo
  const isModoSaliente = computed(() => isDirector.value && modoContexto.value === 'SALIENTE')
  const isModoTitular = computed(() => isDirector.value && modoContexto.value === 'TITULAR')
  const esDirectorSaliente = isModoSaliente
  const isDirectorSaliente = isModoSaliente
  const relevoDiasRestantes = computed(() => resumenRelevoActivo.value?.diasRestantes ?? 90)
  const relevoNivelAlerta = computed(() => resumenRelevoActivo.value?.nivelAlerta ?? 'NORMAL')

  // Acciones
  async function login(credentials) {
    loading.value = true
    errorMensaje.value = null

    try {
      const response = await api.post('/seguridad/usuarios/login', {
        carnetIdentidad: credentials.carnetIdentidad,
        password: credentials.password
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
        requiereCambioPassword: Boolean(data.requiereCambioPassword),
        tokenClaims: decodedPayload
      }

      localStorage.setItem('usuario', JSON.stringify(usuario.value))

      // Limpiar contexto previo de sesión para evaluar selector post-login
      sessionStorage.removeItem('contextoSeleccionado')
      sessionStorage.removeItem('modoContexto')
      sessionStorage.removeItem('ueActiva')
      sessionStorage.removeItem('resumenRelevoActivo')
      modoContexto.value = 'TITULAR'
      ueActiva.value = null
      resumenRelevoActivo.value = null
      contextoDirectivo.value = null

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

  function seleccionarContexto(modo, ue, resumen = null) {
    modoContexto.value = modo
    ueActiva.value = ue
    resumenRelevoActivo.value = resumen
    sessionStorage.setItem('modoContexto', modo)
    if (ue) {
      sessionStorage.setItem('ueActiva', JSON.stringify(ue))
    } else {
      sessionStorage.removeItem('ueActiva')
    }
    if (resumen) {
      sessionStorage.setItem('resumenRelevoActivo', JSON.stringify(resumen))
    } else {
      sessionStorage.removeItem('resumenRelevoActivo')
    }
    sessionStorage.setItem('contextoSeleccionado', 'true')
  }

  function setContextoDirectivo(ctx) {
    contextoDirectivo.value = ctx
    if (!ctx) return

    const yaSeleccionado = sessionStorage.getItem('contextoSeleccionado') === 'true'
    const pendientes = ctx.unidadesCustodiaPendiente || []

    if (!yaSeleccionado) {
      if (ctx.unidadTitular) {
        modoContexto.value = 'TITULAR'
        ueActiva.value = ctx.unidadTitular
      } else if (pendientes.length > 0) {
        const primera = pendientes[0]
        modoContexto.value = 'SALIENTE'
        ueActiva.value = primera.unidadEducativa || primera
        resumenRelevoActivo.value = primera
      }
      // No marcar contextoSeleccionado para que MainLayout.vue abra siempre el modal post-login
    } else {
      if (modoContexto.value === 'SALIENTE' && ueActiva.value) {
        const match = pendientes.find(p => p.idUe === ueActiva.value.idUe)
        if (match) {
          resumenRelevoActivo.value = match
          sessionStorage.setItem('resumenRelevoActivo', JSON.stringify(match))
        }
      } else if (modoContexto.value === 'TITULAR' && ctx.unidadTitular) {
        ueActiva.value = ctx.unidadTitular
        sessionStorage.setItem('ueActiva', JSON.stringify(ctx.unidadTitular))
      }
    }
  }

  function marcarPasswordCambiada() {
    if (!usuario.value) return
    usuario.value = {
      ...usuario.value,
      requiereCambioPassword: false
    }
    localStorage.setItem('usuario', JSON.stringify(usuario.value))
  }

  function logout() {
    token.value = null
    usuario.value = null
    errorMensaje.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('usuario')
    sessionStorage.removeItem('modoContexto')
    sessionStorage.removeItem('ueActiva')
    sessionStorage.removeItem('resumenRelevoActivo')
    sessionStorage.removeItem('contextoSeleccionado')
    modoContexto.value = 'TITULAR'
    ueActiva.value = null
    resumenRelevoActivo.value = null
    contextoDirectivo.value = null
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
    modoContexto,
    ueActiva,
    resumenRelevoActivo,
    contextoDirectivo,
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
    isModoSaliente,
    isModoTitular,
    esDirectorSaliente,
    isDirectorSaliente,
    relevoDiasRestantes,
    relevoNivelAlerta,
    // Acciones
    login,
    logout,
    initAuth,
    marcarPasswordCambiada,
    seleccionarContexto,
    setContextoDirectivo
  }
})

