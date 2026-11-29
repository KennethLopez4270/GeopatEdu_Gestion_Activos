import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import LoginView from '@/views/auth/LoginView.vue'
import { seguridadService } from '@/services/seguridadService'

// Mock de seguridadService
vi.mock('@/services/seguridadService', () => ({
  default: {
    obtenerUsuariosDemostracion: vi.fn()
  },
  seguridadService: {
    obtenerUsuariosDemostracion: vi.fn()
  }
}))

describe('LoginView - Panel de Acceso Rapido de Usuarios de Demostracion', () => {
  const usuariosMock = [
    {
      idUsuario: 1,
      rol: 1,
      nombres: 'Gonzalo',
      apellidos: 'Alarcón Quiroga',
      carnetIdentidad: '1000001',
      nombreColegio: null,
      turno: null
    },
    {
      idUsuario: 3,
      rol: 3,
      nombres: 'Miriam',
      apellidos: 'Flores Salcedo',
      carnetIdentidad: '3000003',
      nombreColegio: null,
      turno: null
    },
    {
      idUsuario: 4,
      rol: 4,
      nombres: 'Víctor Hugo',
      apellidos: 'Morales Mamani',
      carnetIdentidad: '4000004',
      nombreColegio: 'U.E. Copacabana "C" Secundaria',
      turno: 'Mañana'
    },
    {
      idUsuario: 5,
      rol: 5,
      nombres: 'Sonia',
      apellidos: 'Quispe Condori',
      carnetIdentidad: '5000005',
      nombreColegio: 'U.E. Copacabana "C" Secundaria',
      turno: 'Mañana'
    },
    {
      idUsuario: 6,
      rol: 6,
      nombres: 'Raúl',
      apellidos: 'Choque Huanca',
      carnetIdentidad: '6000006',
      nombreColegio: 'U.E. Copacabana "C" Secundaria',
      turno: 'Mañana'
    }
  ]

  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  afterEach(() => {
    vi.unstubAllEnvs()
  })

  // 1. PANEL OCULTO SIN LAS CONDICIONES
  describe('Panel oculto sin las condiciones requeridas', () => {
    it('no debe renderizar el panel si DEV es false y VITE_MOSTRAR_USUARIOS_PRUEBA es false', async () => {
      vi.stubEnv('DEV', false)
      vi.stubEnv('VITE_MOSTRAR_USUARIOS_PRUEBA', 'false')
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      expect(wrapper.text()).not.toContain('Acceso Rápido de Prueba')
      expect(wrapper.find('input[placeholder*="Filtrar por nombre"]').exists()).toBe(false)
      expect(seguridadService.obtenerUsuariosDemostracion).not.toHaveBeenCalled()
    })

    it('no debe renderizar el panel si el endpoint responde 404 o falla, sin mostrar mensaje de error', async () => {
      vi.stubEnv('DEV', true)
      vi.stubEnv('VITE_MOSTRAR_USUARIOS_PRUEBA', 'false')
      seguridadService.obtenerUsuariosDemostracion.mockRejectedValue({
        response: { status: 404, data: { mensaje: 'Not Found' } }
      })

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      expect(wrapper.text()).not.toContain('Acceso Rápido de Prueba')
      expect(wrapper.find('input[placeholder*="Filtrar por nombre"]').exists()).toBe(false)
      // Debe mantenerse sin mensaje de error visible
      expect(wrapper.find('.bg-rose-950\\/60').exists()).toBe(false)
    })

    it('no debe renderizar el panel si el endpoint devuelve una lista vacia', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue([])

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      expect(wrapper.text()).not.toContain('Acceso Rápido de Prueba')
    })
  })

  // 2. AGRUPACION POR ROL CON NOMBRES OFICIALES
  describe('Agrupacion por rol y detalle de filas', () => {
    it('debe agrupar la lista por rol con los nombres oficiales y mostrar nombre completo, carnet, colegio y turno', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      expect(wrapper.text()).toContain('Acceso Rápido de Prueba (Contraseña: Password123!)')
      expect(wrapper.text()).toContain('5 disponibles')

      // Validar nombres oficiales de grupos por rol
      expect(wrapper.text()).toContain('1 Administrador UBM')
      expect(wrapper.text()).toContain('3 Dirección Municipal de Educación (DME)')
      expect(wrapper.text()).toContain('4 Director de Unidad Educativa')
      expect(wrapper.text()).toContain('5 Secretaría')
      expect(wrapper.text()).toContain('6 Conserje')

      // Validar fila de Director: nombre completo, carnet, colegio y turno
      expect(wrapper.text()).toContain('Víctor Hugo Morales Mamani')
      expect(wrapper.text()).toContain('CI: 4000004')
      expect(wrapper.text()).toContain('U.E. Copacabana "C" Secundaria')
      expect(wrapper.text()).toContain('Turno Mañana')

      // Validar fila de Administrador UBM (Nivel Central)
      expect(wrapper.text()).toContain('Gonzalo Alarcón Quiroga')
      expect(wrapper.text()).toContain('CI: 1000001')
      expect(wrapper.text()).toContain('Nivel Central')

      // Validar texto de ayuda institucional
      expect(wrapper.text()).toContain(
        'Contraseña por defecto de los usuarios de prueba: Password123! (un usuario con otra contraseña no ingresará con el autocompletado)'
      )
    })

    it('no debe mostrar al Rol 2 legado en los grupos oficiales del panel de acceso rápido', async () => {
      const usuariosConInspector = [
        ...usuariosMock,
        {
          idUsuario: 2,
          rol: 2,
          nombres: 'Marcelo',
          apellidos: 'Vargas Luna',
          carnetIdentidad: '2000002',
          nombreColegio: null,
          turno: null
        }
      ]
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosConInspector)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      expect(wrapper.text()).not.toContain('2 Inspector GAMLP')
      expect(wrapper.text()).not.toContain('Marcelo Vargas Luna')
      expect(wrapper.text()).toContain('Unidad de Bienes Muebles (UBM)')
    })
  })

  // 3. BUSCADOR (NOMBRE, CARNET O COLEGIO) Y CONTADOR
  describe('Buscador y contador de resultados', () => {
    it('debe filtrar los usuarios por nombre y actualizar el contador', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      const input = wrapper.find('input[placeholder*="Filtrar por nombre"]')
      expect(input.exists()).toBe(true)

      // Filtrar por nombre 'Víctor'
      await input.setValue('Víctor')
      expect(wrapper.text()).toContain('1 disponibles')
      expect(wrapper.text()).toContain('Víctor Hugo Morales Mamani')
      expect(wrapper.text()).not.toContain('Gonzalo Alarcón Quiroga')
    })

    it('debe filtrar los usuarios por carnet de identidad', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      const input = wrapper.find('input[placeholder*="Filtrar por nombre"]')
      await input.setValue('5000005')
      expect(wrapper.text()).toContain('1 disponibles')
      expect(wrapper.text()).toContain('Sonia Quispe Condori')
      expect(wrapper.text()).not.toContain('Raúl Choque Huanca')
    })

    it('debe filtrar los usuarios por nombre de colegio', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      const input = wrapper.find('input[placeholder*="Filtrar por nombre"]')
      await input.setValue('Copacabana')
      // Hay 3 usuarios del colegio Copacabana (Director, Secretaría, Conserje)
      expect(wrapper.text()).toContain('3 disponibles')
      expect(wrapper.text()).toContain('Víctor Hugo Morales Mamani')
      expect(wrapper.text()).toContain('Sonia Quispe Condori')
      expect(wrapper.text()).toContain('Raúl Choque Huanca')
      expect(wrapper.text()).not.toContain('Gonzalo Alarcón Quiroga')
    })

    it('debe mostrar mensaje cuando ningun usuario coincide con la busqueda', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      const input = wrapper.find('input[placeholder*="Filtrar por nombre"]')
      await input.setValue('InexistenteXYZ')
      expect(wrapper.text()).toContain('0 disponibles')
      expect(wrapper.text()).toContain('No se encontró ningún usuario con ese criterio de búsqueda.')
    })
  })

  // 4. AUTOCOMPLETADO AL HACER CLIC
  describe('Autocompletado de credenciales', () => {
    it('al hacer clic en un usuario debe rellenar carnetIdentidad y password con 123456', async () => {
      vi.stubEnv('DEV', true)
      seguridadService.obtenerUsuariosDemostracion.mockResolvedValue(usuariosMock)

      const wrapper = mount(LoginView, {
        global: { plugins: [router] }
      })
      await flushPromises()

      // Buscar el boton del usuario con CI 4000004
      const botones = wrapper.findAll('button[type="button"]')
      const botonDirector = botones.find(b => b.text().includes('4000004'))
      expect(botonDirector).toBeDefined()

      await botonDirector.trigger('click')

      // Verificar que los inputs del formulario se hayan rellenado
      const carnetInput = wrapper.find('#carnet')
      const passInput = wrapper.find('#password')

      expect(carnetInput.element.value).toBe('4000004')
      expect(passInput.element.value).toBe('Password123!')
    })
  })
})
