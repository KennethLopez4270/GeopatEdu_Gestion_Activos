import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import api from '@/services/api'
import BitacoraLogsView from '@/views/seguridad/BitacoraLogsView.vue'
import seguridadService from '@/services/seguridadService'
import { notifyError } from '@/utils/notify'

vi.mock('@/services/seguridadService', () => ({
  default: {
    listarBitacoraGeneral: vi.fn()
  },
  seguridadService: {
    listarBitacoraGeneral: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  notifyError: vi.fn(),
  toast: vi.fn()
}))

describe('Módulo 1 — Seguridad Frontend (Interceptor 401 y BitacoraLogsView)', () => {
  const originalLocation = window.location

  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
    vi.clearAllMocks()

    Object.defineProperty(window, 'location', {
      configurable: true,
      writable: true,
      value: { pathname: '/inventario', href: 'http://localhost:5173/inventario' }
    })
  })

  afterEach(() => {
    Object.defineProperty(window, 'location', {
      configurable: true,
      writable: true,
      value: originalLocation
    })
  })

  it('interceptor 401 en ruta protegida limpia localStorage + sessionStorage y redirige a /login', async () => {
    localStorage.setItem('token', 'jwt-expirado')
    localStorage.setItem('usuario', JSON.stringify({ idUsuario: 4, rol: 4 }))
    sessionStorage.setItem('modoContexto', 'SALIENTE')
    sessionStorage.setItem('ueActiva', JSON.stringify({ idUe: 10 }))
    sessionStorage.setItem('resumenRelevoActivo', JSON.stringify({ diasRestantes: 15 }))
    sessionStorage.setItem('contextoSeleccionado', 'true')

    const rejectedHandler = api.interceptors.response.handlers[0].rejected
    await expect(
      rejectedHandler({
        config: { url: '/inventario/activos' },
        response: { status: 401, data: { mensaje: 'Sesión expirada' } }
      })
    ).rejects.toBeTruthy()

    expect(localStorage.getItem('token')).toBeNull()
    expect(localStorage.getItem('usuario')).toBeNull()
    expect(sessionStorage.getItem('modoContexto')).toBeNull()
    expect(sessionStorage.getItem('ueActiva')).toBeNull()
    expect(sessionStorage.getItem('resumenRelevoActivo')).toBeNull()
    expect(sessionStorage.getItem('contextoSeleccionado')).toBeNull()
    expect(window.location.href).toBe('/login')
  })

  it('interceptor 401 en /seguridad/usuarios/login NO redirige ni recarga la pantalla', async () => {
    window.location.pathname = '/login'
    window.location.href = 'http://localhost:5173/login'
    localStorage.setItem('token', 'token-previo')

    const rejectedHandler = api.interceptors.response.handlers[0].rejected
    await expect(
      rejectedHandler({
        config: { url: '/seguridad/usuarios/login' },
        response: { status: 401, data: { mensaje: 'Credenciales inválidas' } }
      })
    ).rejects.toBeTruthy()

    expect(localStorage.getItem('token')).toBe('token-previo')
    expect(window.location.href).toBe('http://localhost:5173/login')
  })

  it('BitacoraLogsView filtra correctamente AUTENTICACION e INTENTO_LOGIN_FALLIDO con badges diferenciados', async () => {
    seguridadService.listarBitacoraGeneral.mockResolvedValue([
      {
        idLog: 1,
        idUsuario: 1,
        nombreUsuario: 'Gonzalo Alarcón',
        rolUsuario: 1,
        accion: 'AUTENTICACION',
        accionRealizada: 'INICIO_SESION',
        tablaAfectada: 'usuarios',
        idRegistroAfectado: 1,
        ipOrigen: '127.0.0.1',
        fechaHora: '2026-11-27T08:00:00',
        detalleCambio: 'Inicio de sesión exitoso del usuario Gonzalo Alarcón (CI: 1000001).'
      },
      {
        idLog: 2,
        idUsuario: null,
        nombreUsuario: 'Acceso No Identificado',
        rolUsuario: null,
        accion: 'INTENTO_LOGIN_FALLIDO',
        accionRealizada: 'INTENTO_LOGIN_FALLIDO',
        tablaAfectada: 'usuarios',
        idRegistroAfectado: null,
        ipOrigen: '190.181.10.99',
        fechaHora: '2026-11-27T08:05:00',
        detalleCambio: 'Intento de inicio de sesión fallido para CI: 9999999 desde IP 190.181.10.99.'
      }
    ])

    const wrapper = mount(BitacoraLogsView)
    await flushPromises()

    expect(wrapper.text()).toContain('AUTENTICACION')
    expect(wrapper.text()).toContain('INTENTO_LOGIN_FALLIDO')
    expect(wrapper.text()).toContain('Acceso No Identificado')

    // Filtrar por AUTENTICACION
    wrapper.vm.filtroAccion = 'AUTENTICACION'
    await flushPromises()
    expect(wrapper.vm.bitacoraFiltrada).toHaveLength(1)
    expect(wrapper.vm.bitacoraFiltrada[0].accion).toBe('AUTENTICACION')
    expect(wrapper.vm.obtenerBadgeAccion('AUTENTICACION')).toBe('gp-badge-warning')

    // Filtrar por INTENTO_LOGIN_FALLIDO
    wrapper.vm.filtroAccion = 'INTENTO_LOGIN_FALLIDO'
    await flushPromises()
    expect(wrapper.vm.bitacoraFiltrada).toHaveLength(1)
    expect(wrapper.vm.bitacoraFiltrada[0].accion).toBe('INTENTO_LOGIN_FALLIDO')
    expect(wrapper.vm.obtenerBadgeAccion('INTENTO_LOGIN_FALLIDO')).toBe('gp-badge-danger')
  })

  it('BitacoraLogsView notifica error visible al usuario si falla la carga de bitácora', async () => {
    seguridadService.listarBitacoraGeneral.mockRejectedValue({
      response: { status: 403, data: { mensaje: 'Acceso denegado: solo UBM puede consultar la bitácora.' } }
    })

    mount(BitacoraLogsView)
    await flushPromises()

    expect(notifyError).toHaveBeenCalledWith('Acceso denegado: solo UBM puede consultar la bitácora.')
  })
})
