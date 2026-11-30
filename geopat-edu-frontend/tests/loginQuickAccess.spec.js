import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import LoginView from '@/views/auth/LoginView.vue'
import { seguridadService } from '@/services/seguridadService'

vi.mock('@/services/seguridadService', () => ({
  default: {
    obtenerUsuariosDemostracion: vi.fn()
  },
  seguridadService: {
    obtenerUsuariosDemostracion: vi.fn()
  }
}))

describe('LoginView - Versión Final sin Panel de Acceso Rápido de Prueba', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  afterEach(() => {
    vi.unstubAllEnvs()
  })

  it('no renderiza el panel de usuarios de prueba ni consulta obtenerUsuariosDemostracion incluso en modo DEV', async () => {
    vi.stubEnv('DEV', true)
    vi.stubEnv('VITE_MOSTRAR_USUARIOS_PRUEBA', 'true')

    const wrapper = mount(LoginView, {
      global: { plugins: [router] }
    })
    await flushPromises()

    expect(wrapper.text()).not.toContain('Acceso Rápido de Prueba')
    expect(wrapper.text()).not.toContain('Password123!')
    expect(wrapper.text()).not.toContain('CI: 1000001')
    expect(wrapper.find('input[placeholder*="Filtrar por nombre"]').exists()).toBe(false)
    expect(seguridadService.obtenerUsuariosDemostracion).not.toHaveBeenCalled()
  })

  it('mantiene operativo el formulario institucional de CI, contraseña y ayuda de restablecimiento asistido', async () => {
    const wrapper = mount(LoginView, {
      global: { plugins: [router] }
    })
    await flushPromises()

    expect(wrapper.find('#carnet').exists()).toBe(true)
    expect(wrapper.find('#password').exists()).toBe(true)
    expect(wrapper.find('button[type="submit"]').text()).toContain('Acceder al Sistema')
    expect(wrapper.find('[data-testid="btn-olvido-contrasena"]').exists()).toBe(true)
  })
})
