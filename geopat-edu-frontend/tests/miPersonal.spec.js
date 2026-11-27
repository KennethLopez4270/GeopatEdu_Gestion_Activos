import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'

vi.mock('@/services/personalService', () => ({
  default: {
    obtenerMiPersonal: vi.fn(),
    registrarPersonal: vi.fn(),
    actualizarPersonal: vi.fn(),
    vincularPersonal: vi.fn(),
    desvincularPersonal: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  confirmar: vi.fn(),
  toast: vi.fn(),
  notifyError: vi.fn()
}))

import MiPersonalView from '@/views/usuarios/MiPersonalView.vue'
import personalService from '@/services/personalService'
import { confirmar, toast } from '@/utils/notify'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

const mockResumenInicial = {
  idUe: 10,
  nombreColegio: 'U.E. Copacabana Mañana',
  codigoSieAcademico: '80730010',
  turno: 1,
  personalAsignado: [
    {
      idUsuario: 51,
      carnetIdentidad: '510001 LP',
      nombres: 'Ana',
      apellidos: 'Gómez',
      nombreCompleto: 'Ana Gómez',
      rol: 5,
      idUe: 10
    }
  ],
  personalDisponible: [
    {
      idUsuario: 52,
      carnetIdentidad: '520002 LP',
      nombres: 'Elena',
      apellidos: 'Mamani',
      nombreCompleto: 'Elena Mamani',
      rol: 5,
      idUe: null
    },
    {
      idUsuario: 61,
      carnetIdentidad: '610003 LP',
      nombres: 'Pedro',
      apellidos: 'Choque',
      nombreCompleto: 'Pedro Choque',
      rol: 6,
      idUe: null
    }
  ]
}

describe('MiPersonalView.vue - Gestión de Personal de Apoyo (Exclusivo Director Titular Rol 4)', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    localStorage.clear()
    vi.clearAllMocks()
    personalService.obtenerMiPersonal.mockResolvedValue(mockResumenInicial)
    personalService.registrarPersonal.mockResolvedValue({
      idUsuario: 70,
      carnetIdentidad: '7654321',
      nombres: 'Sonia',
      apellidos: 'Quispe',
      rol: 6,
      idUe: 10
    })
    personalService.vincularPersonal.mockResolvedValue({ idUsuario: 52, idUe: 10 })
    personalService.desvincularPersonal.mockResolvedValue({ idUsuario: 51, idUe: null })
    personalService.actualizarPersonal.mockResolvedValue({
      idUsuario: 51,
      carnetIdentidad: '510001 LP',
      nombres: 'Ana Editada',
      apellidos: 'Gómez',
      rol: 6,
      idUe: 10
    })
    confirmar.mockResolvedValue(true)
  })

  it('renderiza encabezado de la UE, KPIs, personal asignado y personal disponible', async () => {
    const wrapper = mount(MiPersonalView)
    await flushPromises()

    expect(personalService.obtenerMiPersonal).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('U.E. Copacabana Mañana')
    expect(wrapper.text()).toContain('SIE 80730010')
    expect(wrapper.find('[data-testid="kpi-total-asignados"]').text()).toBe('1')
    expect(wrapper.find('[data-testid="kpi-secretarias"]').text()).toBe('1')
    expect(wrapper.find('[data-testid="kpi-conserjes"]').text()).toBe('0')

    const tablaAsignados = wrapper.find('[data-testid="tabla-personal-asignado"]').text()
    expect(tablaAsignados).toContain('Ana Gómez')

    const tablaDisponibles = wrapper.find('[data-testid="tabla-personal-disponible"]').text()
    expect(tablaDisponibles).toContain('Elena Mamani')
    expect(tablaDisponibles).toContain('Pedro Choque')
  })

  it('filtra el personal disponible por cargo (Secretarías / Conserjes / Todos) y por texto (nombre o CI)', async () => {
    const wrapper = mount(MiPersonalView)
    await flushPromises()

    // Filtrar solo Conserjes
    await wrapper.find('[data-testid="filtro-cargo-conserjes"]').trigger('click')
    let textoTabla = wrapper.find('[data-testid="tabla-personal-disponible"]').text()
    expect(textoTabla).toContain('Pedro Choque')
    expect(textoTabla).not.toContain('Elena Mamani')

    // Filtrar solo Secretarías
    await wrapper.find('[data-testid="filtro-cargo-secretarias"]').trigger('click')
    textoTabla = wrapper.find('[data-testid="tabla-personal-disponible"]').text()
    expect(textoTabla).toContain('Elena Mamani')
    expect(textoTabla).not.toContain('Pedro Choque')

    // Volver a Todos y buscar por CI
    await wrapper.find('[data-testid="filtro-cargo-todos"]').trigger('click')
    await wrapper.find('[data-testid="input-buscar-disponible"]').setValue('610003')
    textoTabla = wrapper.find('[data-testid="tabla-personal-disponible"]').text()
    expect(textoTabla).toContain('Pedro Choque')
    expect(textoTabla).not.toContain('Elena Mamani')
  })

  it('invoca vincularPersonal al pulsar "Vincular a mi Colegio" y recarga el listado', async () => {
    const wrapper = mount(MiPersonalView)
    await flushPromises()

    await wrapper.find('[data-testid="btn-vincular-52"]').trigger('click')
    await flushPromises()

    expect(personalService.vincularPersonal).toHaveBeenCalledWith(52)
    expect(toast).toHaveBeenCalled()
    expect(personalService.obtenerMiPersonal).toHaveBeenCalledTimes(2)
  })

  it('invoca desvincularPersonal tras confirmar y recarga el listado; no llama si el usuario cancela', async () => {
    confirmar.mockResolvedValueOnce(false)
    const wrapper = mount(MiPersonalView)
    await flushPromises()

    await wrapper.find('[data-testid="btn-desvincular-51"]').trigger('click')
    await flushPromises()
    expect(personalService.desvincularPersonal).not.toHaveBeenCalled()

    confirmar.mockResolvedValueOnce(true)
    await wrapper.find('[data-testid="btn-desvincular-51"]').trigger('click')
    await flushPromises()
    expect(personalService.desvincularPersonal).toHaveBeenCalledWith(51)
    expect(personalService.obtenerMiPersonal).toHaveBeenCalledTimes(2)
  })

  it('abre el modal "+ Registrar Nuevo Personal", valida contraseña mínima, registra y recarga el listado', async () => {
    const wrapper = mount(MiPersonalView)
    await flushPromises()

    expect(wrapper.find('[data-testid="modal-registrar-personal"]').exists()).toBe(false)
    await wrapper.find('[data-testid="btn-abrir-modal-registrar"]').trigger('click')
    expect(wrapper.find('[data-testid="modal-registrar-personal"]').exists()).toBe(true)

    // Contraseña demasiado corta -> muestra error sin llamar al backend
    await wrapper.find('[data-testid="input-reg-ci"]').setValue('7654321')
    await wrapper.find('[data-testid="input-reg-nombres"]').setValue('Sonia')
    await wrapper.find('[data-testid="input-reg-apellidos"]').setValue('Quispe')
    await wrapper.find('[data-testid="select-reg-rol"]').setValue('6')
    await wrapper.find('[data-testid="input-reg-password"]').setValue('123')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(personalService.registrarPersonal).not.toHaveBeenCalled()
    expect(wrapper.find('[data-testid="modal-registrar-error"]').text()).toContain('al menos 6 caracteres')

    // Contraseña válida -> envía al servicio, cierra modal, muestra toast con CI y recarga
    await wrapper.find('[data-testid="input-reg-password"]').setValue('Clave2026*')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(personalService.registrarPersonal).toHaveBeenCalledWith({
      carnetIdentidad: '7654321',
      nombres: 'Sonia',
      apellidos: 'Quispe',
      rol: 6,
      password: 'Clave2026*'
    })
    expect(wrapper.find('[data-testid="modal-registrar-personal"]').exists()).toBe(false)
    expect(toast).toHaveBeenCalledWith(expect.stringContaining('7654321'), 'success')
    expect(personalService.obtenerMiPersonal).toHaveBeenCalledTimes(2)
  })

  it('muestra literalmente el mensaje de error del backend dentro del modal (ej. CI duplicado o cupo lleno)', async () => {
    personalService.registrarPersonal.mockRejectedValueOnce({
      response: {
        data: {
          mensaje: 'Ya existe un usuario registrado con el carnet de identidad: 7654321'
        }
      }
    })

    const wrapper = mount(MiPersonalView)
    await flushPromises()

    await wrapper.find('[data-testid="btn-abrir-modal-registrar"]').trigger('click')
    await wrapper.find('[data-testid="input-reg-ci"]').setValue('7654321')
    await wrapper.find('[data-testid="input-reg-nombres"]').setValue('Sonia')
    await wrapper.find('[data-testid="input-reg-apellidos"]').setValue('Quispe')
    await wrapper.find('[data-testid="select-reg-rol"]').setValue('5')
    await wrapper.find('[data-testid="input-reg-password"]').setValue('Clave2026*')
    await wrapper.find('form').trigger('submit.prevent')
    await flushPromises()

    expect(wrapper.find('[data-testid="modal-registrar-personal"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="modal-registrar-error"]').text()).toBe(
      'Ya existe un usuario registrado con el carnet de identidad: 7654321'
    )
  })

  it('abre el modal de edición para personal vinculado, envía password: null si se deja vacío y recarga el listado', async () => {
    const wrapper = mount(MiPersonalView)
    await flushPromises()

    await wrapper.get('[data-testid="btn-editar-personal-51"]').trigger('click')
    await flushPromises()

    expect(wrapper.find('[data-testid="modal-editar-personal"]').exists()).toBe(true)
    expect(wrapper.get('[data-testid="input-edit-ci"]').element.value).toBe('510001 LP')
    expect(wrapper.get('[data-testid="input-edit-nombres"]').element.value).toBe('Ana')
    expect(wrapper.get('[data-testid="input-edit-password"]').element.value).toBe('')

    await wrapper.get('[data-testid="input-edit-nombres"]').setValue('Ana Editada')
    await wrapper.get('[data-testid="select-edit-rol"]').setValue('6')
    await wrapper.get('[data-testid="modal-editar-personal"] form').trigger('submit.prevent')
    await flushPromises()

    expect(personalService.actualizarPersonal).toHaveBeenCalledWith(51, {
      carnetIdentidad: '510001 LP',
      nombres: 'Ana Editada',
      apellidos: 'Gómez',
      rol: 6,
      password: null
    })
    expect(wrapper.find('[data-testid="modal-editar-personal"]').exists()).toBe(false)
    expect(personalService.obtenerMiPersonal).toHaveBeenCalledTimes(2)
  })

  it('oculta el botón Editar cuando el Director está en modo SALIENTE y muestra errores del backend en edición', async () => {
    const authStore = useAuthStore()
    authStore.usuario = { idUsuario: 40, rol: 4, idUe: 10 }
    authStore.modoContexto = 'SALIENTE'

    const wrapperSaliente = mount(MiPersonalView)
    await flushPromises()

    expect(wrapperSaliente.find('[data-testid="btn-editar-personal-51"]').exists()).toBe(false)
    expect(wrapperSaliente.get('[data-testid="btn-desvincular-51"]').attributes('disabled')).toBeDefined()

    // Volver a modo TITULAR y probar error de cupo ocupado en modal de edición
    authStore.modoContexto = 'TITULAR'
    personalService.actualizarPersonal.mockRejectedValueOnce({
      response: { data: { mensaje: 'La Unidad Educativa ya cuenta con un(a) Conserje (Rol 6) activo(a): Pedro Choque (CI: 610099 LP).' } }
    })

    const wrapperTitular = mount(MiPersonalView)
    await flushPromises()

    await wrapperTitular.get('[data-testid="btn-editar-personal-51"]').trigger('click')
    await wrapperTitular.get('[data-testid="select-edit-rol"]').setValue('6')
    await wrapperTitular.get('[data-testid="modal-editar-personal"] form').trigger('submit.prevent')
    await flushPromises()

    expect(wrapperTitular.get('[data-testid="modal-editar-error"]').text()).toContain('Pedro Choque (CI: 610099 LP)')
    expect(wrapperTitular.find('[data-testid="modal-editar-personal"]').exists()).toBe(true)
  })
})

describe('router - Protección de /mi-personal (Rol 4 Titular vs Director Saliente y otros roles)', () => {
  beforeEach(async () => {
    setActivePinia(createPinia())
    localStorage.clear()
    sessionStorage.clear()
    await router.push('/login')
    await router.isReady()
  })

  it('permite acceso a /mi-personal solo a Rol 4 en titularidad activa', async () => {
    const authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = {
      idUsuario: 40,
      rol: 4,
      idUe: 10
    }
    authStore.modoContexto = 'TITULAR'

    await router.push('/mi-personal')
    expect(router.currentRoute.value.path).toBe('/mi-personal')
  })

  it('bloquea /mi-personal para Rol 4 en Modo Director Saliente redirigiendo a /inventario', async () => {
    const authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = {
      idUsuario: 40,
      rol: 4,
      idUe: 10
    }
    authStore.modoContexto = 'SALIENTE'

    await router.push('/mi-personal')
    expect(router.currentRoute.value.path).toBe('/inventario')
  })

  it('bloquea /mi-personal para Roles 1, 3, 5 y 6 redirigiendo a /dashboard, y cierra sesión para Rol 2 legado', async () => {
    const authStore = useAuthStore()
    for (const rol of [1, 3, 5, 6]) {
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: 100 + rol, rol, idUe: rol >= 5 ? 10 : null }
      authStore.modoContexto = 'TITULAR'

      await router.push('/mi-personal')
      expect(router.currentRoute.value.path).toBe('/dashboard')
    }

    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 102, rol: 2, idUe: null }
    authStore.modoContexto = 'TITULAR'
    await router.push('/mi-personal')
    expect(router.currentRoute.value.name).toBe('login')
    expect(authStore.token).toBeNull()
  })
})
