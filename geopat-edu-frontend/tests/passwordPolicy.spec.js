import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { DEFAULT_PASSWORD, evaluarContrasena } from '@/utils/passwordPolicy'
import PasswordStrengthMeter from '@/components/PasswordStrengthMeter.vue'
import ModalCambiarContrasena from '@/components/ModalCambiarContrasena.vue'
import { useAuthStore } from '@/store/authStore'
import { seguridadService } from '@/services/seguridadService'

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    cambiarMiContrasena: vi.fn(),
    restablecerContrasena: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyExito: vi.fn(() => Promise.resolve()),
  notifyError: vi.fn(() => Promise.resolve()),
  confirmar: vi.fn(() => Promise.resolve(true))
}))

describe('passwordPolicy.spec.js - Política de Contraseñas, Medidor Visual y Formularios', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    setActivePinia(createPinia())
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 1, rol: 1, requiereCambioPassword: true }
  })

  it('evalúa correctamente cada regla, los niveles de fortaleza y valida Password123! como muy_segura', () => {
    expect(DEFAULT_PASSWORD).toBe('Password123!')

    const vacia = evaluarContrasena('')
    expect(vacia.esValida).toBe(false)
    expect(vacia.nivel).toBe('vacia')

    const debil = evaluarContrasena('abc')
    expect(debil.esValida).toBe(false)
    expect(debil.nivel).toBe('debil')
    expect(debil.cumpleLongitud).toBe(false)

    const media = evaluarContrasena('Password')
    expect(media.esValida).toBe(false)
    expect(media.nivel).toBe('media')
    expect(media.cumpleLongitud).toBe(true)
    expect(media.cumpleMayuscula).toBe(true)
    expect(media.cumpleMinuscula).toBe(true)
    expect(media.cumpleNumero).toBe(false)
    expect(media.cumpleSigno).toBe(false)

    const segura = evaluarContrasena('Password123')
    expect(segura.esValida).toBe(false)
    expect(segura.nivel).toBe('segura')
    expect(segura.cumpleNumero).toBe(true)
    expect(segura.cumpleSigno).toBe(false)

    const conEspacio = evaluarContrasena('Pass word1!')
    expect(conEspacio.esValida).toBe(false)
    expect(conEspacio.sinEspacios).toBe(false)
    expect(conEspacio.nivel).toBe('debil')

    const defaultPwd = evaluarContrasena('Password123!')
    expect(defaultPwd.esValida).toBe(true)
    expect(defaultPwd.nivel).toBe('muy_segura')
    expect(defaultPwd.etiqueta).toBe('Muy Segura')
    expect(defaultPwd.segmentos).toBe(4)
  })

  it('PasswordStrengthMeter.vue renderiza la barra de 4 segmentos, etiqueta y checklist en tiempo real', async () => {
    const wrapper = mount(PasswordStrengthMeter, {
      props: { password: 'abc' }
    })

    expect(wrapper.get('[data-testid="password-strength-label"]').text()).toBe('Débil')
    expect(wrapper.get('[data-testid="password-strength-bar"]').findAll('div')).toHaveLength(4)
    expect(wrapper.get('[data-testid="password-strength-checklist"]').text()).toContain('Mínimo 8 caracteres')
    expect(wrapper.get('[data-testid="password-strength-checklist"]').text()).toContain('Al menos un signo especial')

    await wrapper.setProps({ password: 'Password123!' })
    expect(wrapper.get('[data-testid="password-strength-label"]').text()).toBe('Muy Segura')
    expect(wrapper.get('[data-testid="pwd-check-longitud"]').classes()).toContain('text-emerald-700')
    expect(wrapper.get('[data-testid="pwd-check-signo"]').classes()).toContain('text-emerald-700')
  })

  it('ModalCambiarContrasena bloquea el botón guardar con claves débiles y habilita el envío con clave fuerte válida', async () => {
    seguridadService.cambiarMiContrasena.mockResolvedValue({ mensaje: 'OK' })

    const wrapper = mount(ModalCambiarContrasena, {
      props: { mostrar: true }
    })

    const btnGuardar = wrapper.get('[data-testid="btn-guardar-contrasena"]')
    expect(btnGuardar.attributes('disabled')).toBeDefined()

    // Clave débil sin signo -> botón sigue deshabilitado
    await wrapper.get('[data-testid="input-password-actual"]').setValue('Password123!')
    await wrapper.get('[data-testid="input-password-nueva"]').setValue('Password123')
    await wrapper.get('[data-testid="input-password-confirmacion"]').setValue('Password123')
    expect(btnGuardar.attributes('disabled')).toBeDefined()
    expect(wrapper.get('[data-testid="password-strength-label"]').text()).toBe('Segura')

    // Clave fuerte válida -> botón habilitado y envío exitoso
    await wrapper.get('[data-testid="input-password-nueva"]').setValue('Geopat#2026')
    await wrapper.get('[data-testid="input-password-confirmacion"]').setValue('Geopat#2026')
    expect(btnGuardar.attributes('disabled')).toBeUndefined()
    expect(wrapper.get('[data-testid="password-strength-label"]').text()).toBe('Muy Segura')

    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(seguridadService.cambiarMiContrasena).toHaveBeenCalledWith({
      passwordActual: 'Password123!',
      passwordNueva: 'Geopat#2026',
      confirmacionPassword: 'Geopat#2026'
    })
  })
})
