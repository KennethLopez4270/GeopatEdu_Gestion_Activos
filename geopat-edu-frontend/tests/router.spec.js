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

    await router.push('/bajas')
    // Bandeja de Bajas UBM es exclusiva de Rol 1 -> debe rebotar a dashboard para Director
    expect(router.currentRoute.value.path).toBe('/dashboard')

    // Pero debe permitirle entrar a rutas permitidas para Director (rol 4)
    await router.push('/visto-bueno')
    expect(router.currentRoute.value.path).toBe('/visto-bueno')
    await router.push('/reporte-danos')
    expect(router.currentRoute.value.path).toBe('/reporte-danos')
  })

  it('debe bloquear a Rol 4 (Director) en /usuarios (Gestión de Usuarios) y permitirle /mi-personal; Rol 1 conserva /usuarios', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10 }
    authStore.modoContexto = 'TITULAR'

    await router.push('/usuarios')
    expect(router.currentRoute.value.path).toBe('/dashboard')

    await router.push('/mi-personal')
    expect(router.currentRoute.value.path).toBe('/mi-personal')

    await router.push('/')
    authStore.usuario = { idUsuario: 1, rol: 1 }
    await router.push('/usuarios')
    expect(router.currentRoute.value.path).toBe('/usuarios')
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
    // rolesPermitidos: [1, 3, 4] -> rebota a dashboard
    expect(router.currentRoute.value.path).toBe('/dashboard')

    await router.push('/reporte-danos')
    // rolesPermitidos: [4, 5, 6] -> acceso permitido
    expect(router.currentRoute.value.path).toBe('/reporte-danos')
  })

  it('debe permitir /reasignacion-directores solo a Rol 1 (UBM) y bloquear a Rol 3, 4, 5 y 6', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 1, rol: 1 }
    await router.push('/reasignacion-directores')
    expect(router.currentRoute.value.path).toBe('/reasignacion-directores')

    for (const r of [3, 4, 5, 6]) {
      await router.push('/')
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r }
      await router.push('/reasignacion-directores')
      expect(router.currentRoute.value.path).toBe('/dashboard')
    }
  })

  it('debe permitir /gestion-ambientes a Rol 1, 3, 4 y 5, y bloquear a Rol 6 (Conserje)', async () => {
    for (const r of [1, 3, 4, 5]) {
      await router.push('/')
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r }
      await router.push('/gestion-ambientes')
      expect(router.currentRoute.value.path).toBe('/gestion-ambientes')
    }

    await router.push('/')
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 6, rol: 6 }
    await router.push('/gestion-ambientes')
    expect(router.currentRoute.value.path).toBe('/dashboard')
  })

  it('debe redirigir /infraestructura a /infraestructura-catastro para UBM/DME (1, 3) y a /gestion-ambientes para Director/Secretaría (4, 5)', async () => {
    for (const r of [1, 3]) {
      await router.push('/')
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r }
      await router.push('/infraestructura')
      expect(router.currentRoute.value.path).toBe('/infraestructura-catastro')
    }

    for (const r of [4, 5]) {
      await router.push('/')
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r, idUe: 10 }
      await router.push('/infraestructura')
      expect(router.currentRoute.value.path).toBe('/gestion-ambientes')
    }
  })

  it('debe permitir /relevo-custodia a Rol 1, 3 y 4, y bloquear a Rol 5 y 6', async () => {
    for (const r of [1, 3, 4]) {
      await router.push('/')
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r }
      await router.push('/relevo-custodia')
      expect(router.currentRoute.value.path).toBe('/relevo-custodia')
    }

    for (const r of [5, 6]) {
      await router.push('/')
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r }
      await router.push('/relevo-custodia')
      expect(router.currentRoute.value.path).toBe('/dashboard')
    }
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

  it('debe bloquear /reporte-danos y /visto-bueno en Modo Director Saliente redirigiendo a /inventario', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10 }
    authStore.seleccionarContexto('SALIENTE', { idUe: 10, nombreColegio: 'U.E. Saliente' }, { diasRestantes: 20 })

    await router.push('/reporte-danos')
    expect(router.currentRoute.value.path).toBe('/inventario')

    await router.push('/visto-bueno')
    expect(router.currentRoute.value.path).toBe('/inventario')

    // En modo TITULAR el Director sí puede ingresar a ambas rutas
    authStore.seleccionarContexto('TITULAR', { idUe: 10, nombreColegio: 'U.E. Titular' }, null)
    await router.push('/reporte-danos')
    expect(router.currentRoute.value.path).toBe('/reporte-danos')

    await router.push('/visto-bueno')
    expect(router.currentRoute.value.path).toBe('/visto-bueno')
  })

  it('debe bloquear /visor en Modo Director Saliente y rechazar Rol 2 legado en /inspeccion-perimetral', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 10 }
    authStore.seleccionarContexto('SALIENTE', { idUe: 10, nombreColegio: 'U.E. Saliente' }, { diasRestantes: 15 })

    await router.push('/visor')
    expect(router.currentRoute.value.path).toBe('/inventario')

    // Rol 2 legado no debe figurar en rolesPermitidos ni poder ingresar a /inspeccion-perimetral
    const rutaInspeccion = router.getRoutes().find((r) => r.name === 'inspeccion-perimetral')
    expect(rutaInspeccion.meta.rolesPermitidos).toEqual([1, 3, 4, 5, 6])
    expect(rutaInspeccion.meta.rolesPermitidos).not.toContain(2)

    authStore.seleccionarContexto('TITULAR', { idUe: 10, nombreColegio: 'U.E. Titular' }, null)
    await router.push('/dashboard')
    authStore.usuario = { idUsuario: 2, rol: 2, idUe: 10 }
    await router.push('/inspeccion-perimetral')
    expect(router.currentRoute.value.name).toBe('login')
    expect(authStore.token).toBeNull()
  })

  it('debe evitar bucle infinito y cerrar sesión si un rol no habilitado intenta acceder a /dashboard', async () => {
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 2, rol: 2, idUe: null }

    await router.push('/dashboard')
    expect(router.currentRoute.value.name).toBe('login')
    expect(authStore.token).toBeNull()
    expect(authStore.usuario).toBeNull()
  })
})

