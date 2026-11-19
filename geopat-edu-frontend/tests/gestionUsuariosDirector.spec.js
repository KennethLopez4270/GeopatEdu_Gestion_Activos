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
})
