import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore, ROLES_SISTEMA } from '@/store/authStore'

describe('authStore - Gestión de Autenticación y RBAC', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
  })

  it('debe inicializarse sin autenticación por defecto', () => {
    const store = useAuthStore()
    expect(store.token).toBeNull()
    expect(store.usuario).toBeNull()
    expect(store.isAuthenticated).toBe(false)
    expect(store.userRole).toBeNull()
  })

  it('debe computar correctamente los getters para Rol 1 (Administrador UBM)', () => {
    const store = useAuthStore()
    store.token = 'mock.jwt.token'
    store.usuario = { idUsuario: 1, carnetIdentidad: '1000001', nombres: 'Admin', apellidos: 'UBM', rol: 1 }

    expect(store.isAuthenticated).toBe(true)
    expect(store.isAdmin).toBe(true)
    expect(store.isDme).toBe(false)
    expect(store.isDirector).toBe(false)
    expect(store.isNivelCentral).toBe(true)
    expect(store.isCustodioEscolar).toBe(false)
    expect(store.rolNombre).toBe('Administrador UBM')
  })

  it('debe computar correctamente los getters para Rol 3 (DME)', () => {
    const store = useAuthStore()
    store.token = 'mock.jwt.token'
    store.usuario = { idUsuario: 3, carnetIdentidad: '3000001', rol: 3 }

    expect(store.isAdmin).toBe(false)
    expect(store.isDme).toBe(true)
    expect(store.isNivelCentral).toBe(true)
    expect(store.isCustodioEscolar).toBe(false)
    expect(store.rolNombre).toBe('Dirección Municipal de Educación')
  })

  it('debe computar correctamente los getters para Roles Escolares (4=Director, 5=Secretaría, 6=Conserje)', () => {
    const store = useAuthStore()
    store.token = 'mock.jwt.token'

    // Rol 4: Director
    store.usuario = { idUsuario: 4, rol: 4 }
    expect(store.isDirector).toBe(true)
    expect(store.isCustodioEscolar).toBe(true)
    expect(store.isNivelCentral).toBe(false)

    // Rol 5: Secretaría
    store.usuario = { idUsuario: 5, rol: 5 }
    expect(store.isSecretaria).toBe(true)
    expect(store.isCustodioEscolar).toBe(true)

    // Rol 6: Conserje
    store.usuario = { idUsuario: 6, rol: 6 }
    expect(store.isConserje).toBe(true)
    expect(store.isCustodioEscolar).toBe(true)
  })

  it('debe limpiar token y usuario en localStorage al invocar logout()', () => {
    const store = useAuthStore()
    store.token = 'token.valido'
    store.usuario = { idUsuario: 1, rol: 1 }
    localStorage.setItem('token', 'token.valido')
    localStorage.setItem('usuario', JSON.stringify({ idUsuario: 1, rol: 1 }))

    store.logout()

    expect(store.token).toBeNull()
    expect(store.usuario).toBeNull()
    expect(store.isAuthenticated).toBe(false)
    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('usuario')).toBeNull()
  })
})

