import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import MainLayout from '@/layouts/MainLayout.vue'
import LoginView from '@/views/auth/LoginView.vue'
import { seguridadService } from '@/services/seguridadService'
import parametrosService from '@/services/parametrosService'
import trazabilidadService from '@/services/trazabilidadService'
import * as notify from '@/utils/notify'

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    cambiarMiContrasena: vi.fn(),
    obtenerUsuariosDemostracion: vi.fn()
  }
}))

vi.mock('@/services/parametrosService', () => ({
  default: {
    contarNoLeidas: vi.fn()
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyExito: vi.fn(() => Promise.resolve()),
  notifyError: vi.fn(() => Promise.resolve()),
  notifyAdvertencia: vi.fn(() => Promise.resolve())
}))

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('Punto 1.4 — Cambio de contraseña propio, banner 123456 y aviso en Login', () => {
  let pinia
  let authStore

  beforeEach(() => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    sessionStorage.clear()
    sessionStorage.setItem('contextoSeleccionado', 'true')

    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
    parametrosService.contarNoLeidas.mockResolvedValue({ noLeidas: 0 })
    trazabilidadService.obtenerMiContextoDirectivo.mockResolvedValue(null)
    seguridadService.obtenerUsuariosDemostracion.mockResolvedValue([])
    seguridadService.cambiarMiContrasena.mockResolvedValue({ mensaje: 'Contraseña actualizada exitosamente.' })
  })

  it('MainLayout muestra menú de perfil y ModalCambiarContrasena incluso en Modo Director Saliente y banner por 123456', async () => {
    authStore.usuario = {
      idUsuario: 44,
      rol: 4,
      carnetIdentidad: '4000044',
      nombres: 'Elena',
      apellidos: 'Paredes',
      requiereCambioPassword: true
    }
    authStore.seleccionarContexto(
      'SALIENTE',
      { idUe: 22, nombreColegio: 'U.E. Saliente Norte' },
      { diasTranscurridos: 10, diasRestantes: 80, activosPendientes: 5, nivelAlerta: 'NORMAL' }
    )

    const wrapper = mount(MainLayout, {
      global: {
        plugins: [pinia, router],
        stubs: { AppSidebar: true, SelectorContextoDirectivo: true }
      }
    })
    await flushPromises()

    // Banner por clave por defecto visible
    expect(wrapper.find('[data-testid="banner-cambio-password-defecto"]').exists()).toBe(true)

    // Abrir menú de perfil y abrir modal de cambio de contraseña
    await wrapper.find('[data-testid="navbar-perfil-btn"]').trigger('click')
    expect(wrapper.find('[data-testid="navbar-perfil-menu"]').exists()).toBe(true)
    await wrapper.find('[data-testid="btn-menu-cambiar-contrasena"]').trigger('click')
    expect(wrapper.find('[data-testid="modal-cambiar-contrasena"]').exists()).toBe(true)

    // Intentar poner "123456" -> bloqueado en cliente
    await wrapper.find('[data-testid="input-password-actual"]').setValue('claveAnterior1')
    await wrapper.find('[data-testid="input-password-nueva"]').setValue('123456')
    await wrapper.find('[data-testid="input-password-confirmacion"]').setValue('123456')
    await wrapper.find('[data-testid="modal-cambiar-contrasena"] form').trigger('submit.prevent')
    await flushPromises()

    expect(seguridadService.cambiarMiContrasena).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="error-cambio-contrasena"]').text()).toContain('123456')

    // Ingresar contraseña válida -> llama al backend, limpia requiereCambioPassword y oculta el banner
    await wrapper.find('[data-testid="input-password-actual"]').setValue('123456')
    await wrapper.find('[data-testid="input-password-nueva"]').setValue('ClaveSegura#2026')
    await wrapper.find('[data-testid="input-password-confirmacion"]').setValue('ClaveSegura#2026')
    await wrapper.find('[data-testid="modal-cambiar-contrasena"] form').trigger('submit.prevent')
    await flushPromises()

    expect(seguridadService.cambiarMiContrasena).toHaveBeenCalledWith({
      passwordActual: '123456',
      passwordNueva: 'ClaveSegura#2026',
      confirmacionPassword: 'ClaveSegura#2026'
    })
    expect(authStore.usuario.requiereCambioPassword).toBe(false)
    expect(notify.notifyExito).toHaveBeenCalled()
    expect(wrapper.find('[data-testid="banner-cambio-password-defecto"]').exists()).toBe(false)

    wrapper.unmount()
  })

  it('LoginView muestra panel informativo de restablecimiento asistido al pulsar "¿Olvidó su contraseña?"', async () => {
    const wrapper = mount(LoginView, {
      global: {
        plugins: [pinia, router]
      }
    })
    await flushPromises()

    expect(wrapper.find('[data-testid="panel-recuperacion-asistida"]').exists()).toBe(false)
    await wrapper.find('[data-testid="btn-olvido-contrasena"]').trigger('click')
    const panel = wrapper.find('[data-testid="panel-recuperacion-asistida"]')
    expect(panel.exists()).toBe(true)
    expect(panel.text()).toContain('Director de su Unidad Educativa')
    expect(panel.text()).toContain('Administrador UBM')
    expect(panel.text()).toContain('Dirección Municipal de Educación (DME)')

    wrapper.unmount()
  })

  it('ModalCambiarContrasena rechaza en cliente contraseñas solo con espacios ("      "), " 123456 " y espacios en bordes', async () => {
    authStore.usuario = {
      idUsuario: 1,
      rol: 1,
      carnetIdentidad: '1000001',
      nombres: 'Admin',
      apellidos: 'UBM',
      requiereCambioPassword: false
    }

    const wrapper = mount(MainLayout, {
      global: {
        plugins: [pinia, router],
        stubs: { AppSidebar: true, SelectorContextoDirectivo: true }
      }
    })
    await flushPromises()

    await wrapper.find('[data-testid="navbar-perfil-btn"]').trigger('click')
    await wrapper.find('[data-testid="btn-menu-cambiar-contrasena"]').trigger('click')
    expect(wrapper.find('[data-testid="modal-cambiar-contrasena"]').exists()).toBe(true)

    // 1) Solo espacios ("      ")
    await wrapper.find('[data-testid="input-password-actual"]').setValue('ClaveActual1')
    await wrapper.find('[data-testid="input-password-nueva"]').setValue('      ')
    await wrapper.find('[data-testid="input-password-confirmacion"]').setValue('      ')
    await wrapper.find('[data-testid="modal-cambiar-contrasena"] form').trigger('submit.prevent')
    await flushPromises()

    expect(seguridadService.cambiarMiContrasena).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="error-cambio-contrasena"]').text()).toContain('solo espacios')

    // 2) Clave por defecto con espacios (" 123456 ")
    await wrapper.find('[data-testid="input-password-nueva"]').setValue(' 123456 ')
    await wrapper.find('[data-testid="input-password-confirmacion"]').setValue(' 123456 ')
    await wrapper.find('[data-testid="modal-cambiar-contrasena"] form').trigger('submit.prevent')
    await flushPromises()

    expect(seguridadService.cambiarMiContrasena).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="error-cambio-contrasena"]').text()).toContain('123456')

    // 3) Contraseña con espacios al inicio/fin (" ClaveNueva1 ")
    await wrapper.find('[data-testid="input-password-nueva"]').setValue(' ClaveNueva1 ')
    await wrapper.find('[data-testid="input-password-confirmacion"]').setValue(' ClaveNueva1 ')
    await wrapper.find('[data-testid="modal-cambiar-contrasena"] form').trigger('submit.prevent')
    await flushPromises()

    expect(seguridadService.cambiarMiContrasena).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="error-cambio-contrasena"]').text()).toContain('espacios al inicio o al final')

    wrapper.unmount()
  })
})
