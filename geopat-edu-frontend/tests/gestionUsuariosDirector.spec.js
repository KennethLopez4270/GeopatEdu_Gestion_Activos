import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import router from '@/router/index.js'
import GestionUsuariosView from '@/views/usuarios/GestionUsuariosView.vue'
import { seguridadService } from '@/services/seguridadService'
import { infraestructuraService } from '@/services/infraestructuraService'
import * as notifyModule from '@/utils/notify'

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn(),
    registrarUsuario: vi.fn(),
    actualizarUsuario: vi.fn(),
    cambiarEstadoUsuario: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  infraestructuraService: {
    listarTodasLasUnidadesEducativas: vi.fn()
  }
}))

describe('GestionUsuariosView - Titularidad y Advertencia de Cambio de Director', () => {
  let pinia
  let authStore

  const mockUsuarios = [
    {
      idUsuario: 1,
      carnetIdentidad: '1000001',
      nombres: 'Gonzalo',
      apellidos: 'Alarcón',
      rol: 1,
      idUe: null,
      nombreColegio: null,
      marcaBaja: false,
      esTitularActual: null,
      esSalienteEnRelevo: null
    },
    {
      idUsuario: 4,
      carnetIdentidad: '4000004',
      nombres: 'Víctor Hugo',
      apellidos: 'Morales Mamani',
      rol: 4,
      idUe: 1,
      nombreColegio: 'U.E. Copacabana "C" Secundaria',
      marcaBaja: false,
      esTitularActual: true,
      esSalienteEnRelevo: false
    },
    {
      idUsuario: 7,
      carnetIdentidad: '4000007',
      nombres: 'Ramiro',
      apellidos: 'Quispe Mamani',
      rol: 4,
      idUe: 1,
      nombreColegio: 'U.E. Copacabana "C" Secundaria',
      marcaBaja: false,
      esTitularActual: false,
      esSalienteEnRelevo: true
    }
  ]

  const mockUes = [
    {
      idUe: 1,
      nombreColegio: 'U.E. Copacabana "C" Secundaria',
      codigoSieAcademico: '80730091',
      turno: 1,
      cantidadEstudiantes: 420,
      usuarioDirectorTitularActual: 4,
      nombreDirectorTitularActual: 'Víctor Hugo Morales Mamani'
    },
    {
      idUe: 2,
      nombreColegio: 'U.E. Acefala Sin Director',
      codigoSieAcademico: '80730092',
      turno: 2,
      cantidadEstudiantes: 300,
      usuarioDirectorTitularActual: null,
      nombreDirectorTitularActual: null
    }
  ]

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    authStore = useAuthStore()
    authStore.token = 'mock-valid-jwt-token'
    authStore.usuario = {
      idUsuario: 1,
      rol: 1,
      nombres: 'Admin',
      apellidos: 'UBM'
    }

    vi.clearAllMocks()
    seguridadService.listarUsuarios.mockResolvedValue(mockUsuarios)
    infraestructuraService.listarTodasLasUnidadesEducativas.mockResolvedValue(mockUes)
  })

  it('muestra insignias diferenciadas "Titular" y "Saliente en Relevo" en la tabla de funcionarios', async () => {
    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true
        }
      }
    })

    // Esperar a que cargue la tabla
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    const badges = wrapper.findAll('.gp-badge')
    const badgeTexts = badges.map(b => b.text().trim())

    expect(badgeTexts).toContain('Titular')
    expect(badgeTexts).toContain('Saliente en Relevo')
  })

  it('muestra aviso en modal cuando Rol = 4 y la U.E. seleccionada ya tiene director titular', async () => {
    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true
        }
      }
    })

    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    // Abrir modal
    wrapper.vm.abrirModalNuevoUsuario()
    wrapper.vm.formUsuario.rol = 4
    wrapper.vm.formUsuario.idUe = 1
    wrapper.vm.formUsuario.nombres = 'Carlos'
    wrapper.vm.formUsuario.apellidos = 'Mendoza'
    await wrapper.vm.$nextTick()

    const aviso = wrapper.find('[data-testid="aviso-cambio-director"]')
    expect(aviso.exists()).toBe(true)
    expect(aviso.text()).toContain('Víctor Hugo Morales Mamani')
    expect(aviso.text()).toContain('Carlos Mendoza')
    expect(aviso.text()).toContain('Esta Unidad Educativa actualmente tiene como director titular a:')
  })

  it('no muestra aviso en modal si la U.E. seleccionada está acéfala (sin director titular)', async () => {
    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true
        }
      }
    })

    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    wrapper.vm.abrirModalNuevoUsuario()
    wrapper.vm.formUsuario.rol = 4
    wrapper.vm.formUsuario.idUe = 2 // Acéfala
    await wrapper.vm.$nextTick()

    const aviso = wrapper.find('[data-testid="aviso-cambio-director"]')
    expect(aviso.exists()).toBe(false)
  })

  it('solicita confirmación y cancela el registro si el usuario rechaza el SweetAlert2', async () => {
    const spyConfirmar = vi.spyOn(notifyModule, 'confirmar').mockResolvedValue(false)

    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true
        }
      }
    })

    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    wrapper.vm.abrirModalNuevoUsuario()
    wrapper.vm.formUsuario.carnetIdentidad = '8888888'
    wrapper.vm.formUsuario.nombres = 'Nuevo'
    wrapper.vm.formUsuario.apellidos = 'Director'
    wrapper.vm.formUsuario.rol = 4
    wrapper.vm.formUsuario.idUe = 1 // Tiene a Víctor Hugo como titular

    await wrapper.vm.guardarNuevoUsuario()

    expect(spyConfirmar).toHaveBeenCalledTimes(1)
    expect(spyConfirmar).toHaveBeenCalledWith(
      expect.objectContaining({
        titulo: '¿Confirmar cambio de Director Titular?',
        mensaje: expect.stringContaining('La U.E. U.E. Copacabana "C" Secundaria cambiará de director de: Víctor Hugo Morales Mamani a Nuevo Director')
      })
    )
    // No debe haber llamado a registrarUsuario porque el usuario canceló
    expect(seguridadService.registrarUsuario).not.toHaveBeenCalled()
  })

  it('envía confirmarCambioDirector = true al aceptar el diálogo de confirmación', async () => {
    vi.spyOn(notifyModule, 'confirmar').mockResolvedValue(true)
    seguridadService.registrarUsuario.mockResolvedValue({ idUsuario: 99 })

    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: {
          SearchableSelect: true
        }
      }
    })

    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    wrapper.vm.abrirModalNuevoUsuario()
    wrapper.vm.formUsuario.carnetIdentidad = '8888888'
    wrapper.vm.formUsuario.nombres = 'Nuevo'
    wrapper.vm.formUsuario.apellidos = 'Director'
    wrapper.vm.formUsuario.rol = 4
    wrapper.vm.formUsuario.idUe = 1

    await wrapper.vm.guardarNuevoUsuario()

    expect(seguridadService.registrarUsuario).toHaveBeenCalledWith(
      expect.objectContaining({
        carnetIdentidad: '8888888',
        rol: 4,
        idUe: 1,
        confirmarCambioDirector: true
      })
    )
  })

  it('abre el modal en modo edición con datos precargados, contraseña opcional y oculta Editar para usuarios inactivos', async () => {
    seguridadService.listarUsuarios.mockResolvedValue([
      ...mockUsuarios,
      {
        idUsuario: 9,
        carnetIdentidad: '4000009',
        nombres: 'Director',
        apellidos: 'Inactivo',
        rol: 4,
        idUe: null,
        nombreColegio: null,
        marcaBaja: true,
        esTitularActual: false,
        esSalienteEnRelevo: false,
        esEntranteEnRelevo: false,
        tieneActivosEnCustodia: false
      }
    ])

    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true }
      }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="btn-editar-usuario-4"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-editar-usuario-9"]').exists()).toBe(false)

    await wrapper.get('[data-testid="btn-editar-usuario-4"]').trigger('click')
    await wrapper.vm.$nextTick()

    expect(wrapper.get('[data-testid="input-ci-usuario"]').element.value).toBe('4000004')
    expect(wrapper.get('[data-testid="input-nombres-usuario"]').element.value).toBe('Víctor Hugo')
    expect(wrapper.get('[data-testid="input-apellidos-usuario"]').element.value).toBe('Morales Mamani')
    expect(wrapper.get('[data-testid="input-password-usuario"]').element.value).toBe('')
    expect(wrapper.get('[data-testid="input-password-usuario"]').attributes('required')).toBeUndefined()
    expect(wrapper.get('[data-testid="select-rol-usuario"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="aviso-bloqueo-integridad"]').exists()).toBe(true)
  })

  it('envía actualización sin contraseña nueva (password: null) y recarga la tabla', async () => {
    seguridadService.actualizarUsuario.mockResolvedValue({
      idUsuario: 4,
      carnetIdentidad: '4000004',
      nombres: 'Víctor Hugo Editado',
      apellidos: 'Morales Mamani',
      rol: 4,
      idUe: 1
    })

    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true }
      }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="btn-editar-usuario-4"]').trigger('click')
    await wrapper.get('[data-testid="input-nombres-usuario"]').setValue('  Víctor Hugo Editado  ')
    await wrapper.find('form').trigger('submit')
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 30))

    expect(seguridadService.actualizarUsuario).toHaveBeenCalledWith(
      4,
      expect.objectContaining({
        carnetIdentidad: '4000004',
        nombres: 'Víctor Hugo Editado',
        apellidos: 'Morales Mamani',
        password: null,
        rol: 4,
        idUe: 1,
        usuarioModificacion: 1
      })
    )
    expect(wrapper.find('[data-testid="modal-usuario"]').exists()).toBe(false)
    expect(seguridadService.listarUsuarios).toHaveBeenCalledTimes(2)
  })

  it('permite auto-edición del administrador con rol bloqueado y envía nueva contraseña opcional', async () => {
    seguridadService.actualizarUsuario.mockResolvedValue({
      idUsuario: 1,
      carnetIdentidad: '1000001',
      nombres: 'Gonzalo Actualizado',
      apellidos: 'Alarcón',
      rol: 1
    })

    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true }
      }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="btn-editar-usuario-1"]').trigger('click')
    await wrapper.vm.$nextTick()

    expect(wrapper.get('[data-testid="select-rol-usuario"]').attributes('disabled')).toBeDefined()
    expect(wrapper.find('[data-testid="aviso-autoedicion-rol"]').exists()).toBe(true)

    await wrapper.get('[data-testid="input-nombres-usuario"]').setValue('Gonzalo Actualizado')
    await wrapper.get('[data-testid="input-password-usuario"]').setValue('ClaveSegura2026')
    await wrapper.find('form').trigger('submit')
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 30))

    expect(seguridadService.actualizarUsuario).toHaveBeenCalledWith(
      1,
      expect.objectContaining({
        nombres: 'Gonzalo Actualizado',
        password: 'ClaveSegura2026',
        rol: 1,
        idUe: null,
        usuarioModificacion: 1
      })
    )
  })

  it('muestra error en el modal cuando el backend rechaza la edición (ej. CI duplicado)', async () => {
    seguridadService.actualizarUsuario.mockRejectedValue({
      response: { data: { mensaje: 'Ya existe otro usuario registrado con el carnet de identidad: 1000001' } }
    })

    const wrapper = mount(GestionUsuariosView, {
      global: {
        plugins: [pinia, router],
        stubs: { SearchableSelect: true }
      }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="btn-editar-usuario-4"]').trigger('click')
    await wrapper.get('[data-testid="input-ci-usuario"]').setValue('1000001')
    await wrapper.find('form').trigger('submit')
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 30))

    const err = wrapper.find('[data-testid="error-modal-usuario"]')
    expect(err.exists()).toBe(true)
    expect(err.text()).toContain('Ya existe otro usuario registrado con el carnet de identidad: 1000001')
    expect(wrapper.find('[data-testid="modal-usuario"]').exists()).toBe(true)
  })
})
