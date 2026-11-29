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
    listarPersonalApoyo: vi.fn(),
    actualizarPersonalApoyo: vi.fn(),
    darBajaPersonalApoyo: vi.fn(),
    reactivarPersonalApoyo: vi.fn(),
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
    seguridadService.listarPersonalApoyo.mockResolvedValue([])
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
    await wrapper.get('[data-testid="input-password-usuario"]').setValue('ClaveSegura2026!')
    await wrapper.find('form').trigger('submit')
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 30))

    expect(seguridadService.actualizarUsuario).toHaveBeenCalledWith(
      1,
      expect.objectContaining({
        nombres: 'Gonzalo Actualizado',
        password: 'ClaveSegura2026!',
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

  it('muestra la pestaña Personal de Apoyo exclusivamente para Rol 1 (UBM) y la oculta para DME (Rol 3)', async () => {
    const wrapperAdmin = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapperAdmin.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 40))
    await wrapperAdmin.vm.$nextTick()

    expect(wrapperAdmin.find('[data-testid="tab-admin-directores"]').exists()).toBe(true)
    expect(wrapperAdmin.find('[data-testid="tab-personal-apoyo"]').exists()).toBe(true)

    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'DME', apellidos: 'Central' }
    const wrapperDme = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapperDme.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 40))
    await wrapperDme.vm.$nextTick()

    expect(wrapperDme.find('[data-testid="tab-personal-apoyo"]').exists()).toBe(false)
  })

  it('en el apartado Personal de Apoyo filtra vinculados/libres, muestra aviso de traslado y envía password: null', async () => {
    seguridadService.listarPersonalApoyo.mockResolvedValue([
      {
        idUsuario: 51,
        carnetIdentidad: '510001 LP',
        nombres: 'Ana',
        apellidos: 'Gómez',
        rol: 5,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana "C" Secundaria',
        codigoSieAcademico: '80730091',
        marcaBaja: false
      },
      {
        idUsuario: 61,
        carnetIdentidad: '610001 LP',
        nombres: 'Pedro',
        apellidos: 'Choque',
        rol: 6,
        idUe: null,
        nombreColegio: null,
        codigoSieAcademico: null,
        marcaBaja: false
      },
      {
        idUsuario: 62,
        carnetIdentidad: '620002 LP',
        nombres: 'Luis',
        apellidos: 'Inactivo',
        rol: 6,
        idUe: null,
        nombreColegio: null,
        codigoSieAcademico: null,
        marcaBaja: true
      }
    ])
    seguridadService.actualizarPersonalApoyo.mockResolvedValue({ idUsuario: 51, idUe: 2 })

    const wrapper = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="tab-personal-apoyo"]').trigger('click')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="panel-personal-apoyo"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-editar-apoyo-51"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="btn-editar-apoyo-62"]').exists()).toBe(false)

    // Filtro SIN_UE muestra solo personal libre
    wrapper.vm.filtroUeApoyo = 'SIN_UE'
    await wrapper.vm.$nextTick()
    const tablaLibre = wrapper.get('[data-testid="tabla-personal-apoyo"]').text()
    expect(tablaLibre).toContain('Pedro Choque')
    expect(tablaLibre).not.toContain('Ana Gómez')

    // Volver a TODAS y abrir modal de edición de Ana Gómez (U.E. 1)
    wrapper.vm.filtroUeApoyo = 'TODAS'
    await wrapper.vm.$nextTick()
    await wrapper.get('[data-testid="btn-editar-apoyo-51"]').trigger('click')
    await wrapper.vm.$nextTick()

    expect(wrapper.find('[data-testid="modal-editar-apoyo"]').exists()).toBe(true)
    // Simular traslado a U.E. 2 -> muestra aviso claro de traslado
    wrapper.vm.formApoyo.idUe = 2
    await wrapper.vm.$nextTick()
    expect(wrapper.get('[data-testid="aviso-traslado-apoyo"]').text()).toContain('se trasladará a U.E. Acefala Sin Director')

    // Simular desvinculación -> aviso claro de libre sin U.E.
    wrapper.vm.formApoyo.idUe = null
    await wrapper.vm.$nextTick()
    expect(wrapper.get('[data-testid="aviso-traslado-apoyo"]').text()).toContain('quedará libre sin U.E. asignada')

    // Volver a traslado U.E. 2 y guardar sin nueva contraseña
    wrapper.vm.formApoyo.idUe = 2
    await wrapper.get('[data-testid="modal-editar-apoyo"] form').trigger('submit')
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 30))

    expect(seguridadService.actualizarPersonalApoyo).toHaveBeenCalledWith(
      51,
      expect.objectContaining({
        carnetIdentidad: '510001 LP',
        nombres: 'Ana',
        apellidos: 'Gómez',
        password: null,
        rol: 5,
        idUe: 2,
        usuarioModificacion: 1
      })
    )
    expect(wrapper.find('[data-testid="modal-editar-apoyo"]').exists()).toBe(false)
  })

  it('muestra error de cupo ocupado con nombre/CI en el modal de Personal de Apoyo', async () => {
    seguridadService.listarPersonalApoyo.mockResolvedValue([
      {
        idUsuario: 51,
        carnetIdentidad: '510001 LP',
        nombres: 'Ana',
        apellidos: 'Gómez',
        rol: 5,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana',
        marcaBaja: false
      }
    ])
    seguridadService.actualizarPersonalApoyo.mockRejectedValue({
      response: {
        data: {
          mensaje: 'La Unidad Educativa U.E. Bolívar ya cuenta con un(a) Secretaría (Rol 5) activo(a): Rosa Paredes (CI: 590099 LP).'
        }
      }
    })

    const wrapper = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="tab-personal-apoyo"]').trigger('click')
    await wrapper.get('[data-testid="btn-editar-apoyo-51"]').trigger('click')
    wrapper.vm.formApoyo.idUe = 2
    await wrapper.get('[data-testid="modal-editar-apoyo"] form').trigger('submit')
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 30))

    expect(wrapper.get('[data-testid="error-modal-apoyo"]').text()).toContain('Rosa Paredes (CI: 590099 LP)')
    expect(wrapper.find('[data-testid="modal-editar-apoyo"]').exists()).toBe(true)
  })

  it('habilita filtro "Solo Bajas / Inactivos" con incluirInactivos=true, oculta auto-baja y deshabilita baja de Director Titular', async () => {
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
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    expect(seguridadService.listarUsuarios).toHaveBeenCalledWith(
      expect.objectContaining({ incluirInactivos: true })
    )
    // Propia fila del Admin autenticado (idUsuario=1): NO muestra botón Baja Lógica
    expect(wrapper.find('[data-testid="btn-estado-usuario-1"]').exists()).toBe(false)
    // Director Titular (idUsuario=4): botón Baja Lógica deshabilitado
    expect(wrapper.get('[data-testid="btn-estado-usuario-4"]').attributes('disabled')).toBeDefined()

    // Filtrar "Solo Bajas / Inactivos" -> muestra al usuario inactivo con botón Reactivar
    await wrapper.get('[data-testid="select-filtro-estado"]').setValue('bajas')
    await wrapper.vm.$nextTick()
    const btnReactivar = wrapper.get('[data-testid="btn-estado-usuario-9"]')
    expect(btnReactivar.text()).toContain('Reactivar')
    expect(btnReactivar.attributes('disabled')).toBeUndefined()
  })

  it('muestra botones Baja Lógica y Reactivar en pestaña Personal de Apoyo y omite cargar U.E.s para DME', async () => {
    vi.spyOn(notifyModule, 'confirmar').mockResolvedValue(true)
    seguridadService.darBajaPersonalApoyo.mockResolvedValue({})
    seguridadService.reactivarPersonalApoyo.mockResolvedValue({})
    seguridadService.listarPersonalApoyo.mockResolvedValue([
      {
        idUsuario: 51,
        carnetIdentidad: '510001 LP',
        nombres: 'Ana',
        apellidos: 'Gómez',
        rol: 5,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana',
        marcaBaja: false
      },
      {
        idUsuario: 62,
        carnetIdentidad: '620002 LP',
        nombres: 'Luis',
        apellidos: 'Inactivo',
        rol: 6,
        idUe: null,
        nombreColegio: null,
        marcaBaja: true
      }
    ])

    const wrapper = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="tab-personal-apoyo"]').trigger('click')
    await wrapper.vm.$nextTick()

    await wrapper.get('[data-testid="btn-baja-apoyo-51"]').trigger('click')
    await new Promise(resolve => setTimeout(resolve, 30))
    expect(seguridadService.darBajaPersonalApoyo).toHaveBeenCalledWith(51, 1)

    await wrapper.get('[data-testid="btn-reactivar-apoyo-62"]').trigger('click')
    await new Promise(resolve => setTimeout(resolve, 30))
    expect(seguridadService.reactivarPersonalApoyo).toHaveBeenCalledWith(62, 1)

    // Verificar que DME no invoca listarTodasLasUnidadesEducativas()
    infraestructuraService.listarTodasLasUnidadesEducativas.mockClear()
    authStore.usuario = { idUsuario: 3, rol: 3, nombres: 'DME', apellidos: 'Central' }
    mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await new Promise(resolve => setTimeout(resolve, 40))
    expect(infraestructuraService.listarTodasLasUnidadesEducativas).not.toHaveBeenCalled()
  })

  it('permite crear Director Rol 4 sin U.E. con banner ámbar, reseteo de checkbox y envío de permitirSinUe=true', async () => {
    seguridadService.registrarUsuario.mockResolvedValue({ idUsuario: 120, rol: 4, idUe: null })

    const wrapper = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    wrapper.vm.abrirModalNuevoUsuario()
    wrapper.vm.formUsuario.carnetIdentidad = '9991122'
    wrapper.vm.formUsuario.nombres = 'Roberto'
    wrapper.vm.formUsuario.apellidos = 'Quispe'
    wrapper.vm.formUsuario.rol = 4
    wrapper.vm.formUsuario.idUe = 1 // Ocupada -> muestra aviso de cambio de director
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-testid="aviso-cambio-director"]').exists()).toBe(true)

    // Limpiar U.E. -> oculta aviso de cambio de director y muestra aviso de Director sin U.E.
    wrapper.vm.formUsuario.idUe = null
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-testid="aviso-cambio-director"]').exists()).toBe(false)
    expect(wrapper.find('[data-testid="aviso-director-sin-ue"]').exists()).toBe(true)

    // Sin marcar checkbox -> bloquea el envío
    await wrapper.vm.guardarNuevoUsuario()
    await wrapper.vm.$nextTick()
    expect(seguridadService.registrarUsuario).not.toHaveBeenCalled()
    expect(wrapper.get('[data-testid="error-modal-usuario"]').text()).toContain('confirmación')

    // Marcar checkbox y cambiar de rol -> debe resetear confirmarSinUe a false
    await wrapper.get('[data-testid="check-confirmar-sin-ue"]').setValue(true)
    expect(wrapper.vm.confirmarSinUe).toBe(true)
    wrapper.vm.formUsuario.rol = 1
    await wrapper.vm.$nextTick()
    expect(wrapper.vm.confirmarSinUe).toBe(false)

    // Volver a Rol 4 sin U.E., marcar checkbox y registrar
    wrapper.vm.formUsuario.rol = 4
    wrapper.vm.formUsuario.idUe = null
    await wrapper.vm.$nextTick()
    await wrapper.get('[data-testid="check-confirmar-sin-ue"]').setValue(true)
    await wrapper.vm.guardarNuevoUsuario()
    await wrapper.vm.$nextTick()

    expect(seguridadService.registrarUsuario).toHaveBeenCalledWith(
      expect.objectContaining({
        carnetIdentidad: '9991122',
        rol: 4,
        idUe: null,
        confirmarCambioDirector: false,
        permitirSinUe: true
      })
    )
  })

  it('muestra badge "Sin U.E. (Disponible)" para Directores activos sin U.E. y "Sin U.E." neutro para inactivos', async () => {
    seguridadService.listarUsuarios.mockResolvedValue([
      ...mockUsuarios,
      {
        idUsuario: 15,
        carnetIdentidad: '4000015',
        nombres: 'Director',
        apellidos: 'Disponible',
        rol: 4,
        idUe: null,
        nombreColegio: null,
        marcaBaja: false,
        esTitularActual: false,
        esSalienteEnRelevo: false
      },
      {
        idUsuario: 16,
        carnetIdentidad: '4000016',
        nombres: 'Director',
        apellidos: 'InactivoSinUe',
        rol: 4,
        idUe: null,
        nombreColegio: null,
        marcaBaja: true,
        esTitularActual: false,
        esSalienteEnRelevo: false
      }
    ])

    const wrapper = mount(GestionUsuariosView, {
      global: { plugins: [pinia, router], stubs: { SearchableSelect: true } }
    })
    await wrapper.vm.$nextTick()
    await new Promise(resolve => setTimeout(resolve, 50))
    await wrapper.vm.$nextTick()

    const badgeActivo = wrapper.get('[data-testid="badge-sin-ue-director-15"]')
    expect(badgeActivo.text().trim()).toBe('Sin U.E. (Disponible)')
    expect(badgeActivo.classes()).toContain('gp-badge-warning')

    const badgeInactivo = wrapper.get('[data-testid="badge-sin-ue-director-16"]')
    expect(badgeInactivo.text().trim()).toBe('Sin U.E.')
    expect(badgeInactivo.classes()).toContain('gp-badge-neutral')
  })
})
