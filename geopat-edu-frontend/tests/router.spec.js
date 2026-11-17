import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'

// Token con exp en el futuro (año 2033) para simular sesión vigente en pruebas RBAC
const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('router - Guardianes de Navegación y RBAC (Roles 1 a 6)', () => {
  let authStore

  beforeEach(async () => {
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
    // Reset router navigation
    await router.push('/')
  })

  it('debe redirigir a /login cuando un usuario NO autenticado intenta acceder a una ruta protegida', async () => {
    authStore.token = null
    authStore.usuario = null

    await router.push('/inventario')
    expect(router.currentRoute.value.name).toBe('login')
  })

  it('debe permitir a Rol 1 (Admin UBM) acceder a rutas exclusivas (/bandeja-incorporaciones, /logs)', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 1, rol: 1 }

    await router.push('/bandeja-incorporaciones')
    expect(router.currentRoute.value.path).toBe('/bandeja-incorporaciones')

    await router.push('/logs')
    expect(router.currentRoute.value.path).toBe('/logs')
  })

  it('debe bloquear a Rol 4 (Director) en rutas exclusivas de Rol 1 y redirigir a /dashboard', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4 }

    await router.push('/bandeja-incorporaciones')
    // rolesPermitidos: [1] -> debe rebotar a dashboard
    expect(router.currentRoute.value.path).toBe('/dashboard')

    // Pero debe permitirle entrar a rutas permitidas para Director (rol 4)
    await router.push('/visto-bueno')
    expect(router.currentRoute.value.path).toBe('/visto-bueno')
  })

  it('debe evaluar acceso de Rol 3 (DME) a Catastro e Infraestructura (/infraestructura-catastro, /resumen-directivo)', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 3, rol: 3 }

    await router.push('/infraestructura-catastro')
    expect(router.currentRoute.value.path).toBe('/infraestructura-catastro')

    await router.push('/resumen-directivo')
    expect(router.currentRoute.value.path).toBe('/resumen-directivo')
  })

  it('debe restringir a Rol 5 (Secretaría) impidiéndole acceso a gestión de usuarios y permitiéndole declaración de altas', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 5, rol: 5 }

    await router.push('/usuarios')
    // rolesPermitidos: [1, 3, 4] -> rebota a dashboard
    expect(router.currentRoute.value.path).toBe('/dashboard')

    await router.push('/altas')
    // rolesPermitidos: [4, 5] -> acceso permitido
    expect(router.currentRoute.value.path).toBe('/altas')
  })

  it('debe restringir a Rol 6 (Conserje) impidiéndole acceso a Relevo de Custodia pero permitiéndole Reporte de Daños', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 6, rol: 6 }

    await router.push('/relevo-custodia')
    // rolesPermitidos: [1, 4] -> rebota a dashboard
    expect(router.currentRoute.value.path).toBe('/dashboard')

    await router.push('/reporte-danos')
    // rolesPermitidos: [4, 5, 6] -> acceso permitido
    expect(router.currentRoute.value.path).toBe('/reporte-danos')
  })

  it('debe limpiar sesión y redirigir a /login cuando el guardián detecta un token expirado', async () => {
    const TOKEN_EXPIRADO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjEwMDB9.mockSignature'
    authStore.token = TOKEN_EXPIRADO
    authStore.usuario = { idUsuario: 1, rol: 1 }

    await router.push('/inventario')
    expect(authStore.token).toBeNull()
    expect(authStore.usuario).toBeNull()
    expect(router.currentRoute.value.name).toBe('login')
  })

  it('debe limpiar sesión y redirigir a /login cuando el guardián detecta un token malformado', async () => {
    authStore.token = 'token.malformado.invalido'
    authStore.usuario = { idUsuario: 1, rol: 1 }

    await router.push('/inventario')
    expect(authStore.token).toBeNull()
    expect(authStore.usuario).toBeNull()
    expect(router.currentRoute.value.name).toBe('login')
  })

  it('debe tratar como vigente y permitir la navegación cuando el token no tiene claim exp', async () => {
    const TOKEN_SIN_EXP = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMifQ.mockSignature'
    authStore.token = TOKEN_SIN_EXP
    authStore.usuario = { idUsuario: 1, rol: 1 }

    await router.push('/inventario')
    expect(authStore.isAuthenticated).toBe(true)
    expect(router.currentRoute.value.path).toBe('/inventario')
  })
})

