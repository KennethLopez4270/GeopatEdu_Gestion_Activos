import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import LoginView from '@/views/auth/LoginView.vue'

describe('LoginView - Panel de Acceso Rapido de Usuarios de Prueba', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
  })

  afterEach(() => {
    vi.unstubAllEnvs()
  })

  it('no debe renderizar el panel de usuarios de prueba si DEV es false y VITE_MOSTRAR_USUARIOS_PRUEBA es false', () => {
    vi.stubEnv('DEV', false)
    vi.stubEnv('VITE_MOSTRAR_USUARIOS_PRUEBA', 'false')

    const wrapper = mount(LoginView, {
      global: {
        plugins: [router]
      }
    })

    expect(wrapper.text()).not.toContain('Acceso Rápido de Prueba')
    expect(wrapper.find('input[placeholder*="Filtrar usuario de prueba"]').exists()).toBe(false)
  })

  it('debe renderizar el panel si VITE_MOSTRAR_USUARIOS_PRUEBA es true aun en modo no DEV', () => {
    vi.stubEnv('DEV', false)
    vi.stubEnv('VITE_MOSTRAR_USUARIOS_PRUEBA', 'true')

    const wrapper = mount(LoginView, {
      global: {
        plugins: [router]
      }
    })

    expect(wrapper.text()).toContain('Acceso Rápido de Prueba')
    expect(wrapper.find('input[placeholder*="Filtrar usuario de prueba"]').exists()).toBe(true)
  })
})
