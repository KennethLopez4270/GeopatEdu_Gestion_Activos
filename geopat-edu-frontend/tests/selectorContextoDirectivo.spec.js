import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'
import { formatearTurno } from '@/utils/formatoEducativo'
import SelectorContextoDirectivo from '@/components/SelectorContextoDirectivo.vue'
import MainLayout from '@/layouts/MainLayout.vue'

const mockPush = vi.fn()

vi.mock('vue-router', () => ({
  useRouter: () => ({
    push: mockPush
  }),
  useRoute: () => ({
    path: '/dashboard',
    meta: { title: 'Panel de Control' }
  })
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn().mockResolvedValue({
      unidadTitular: { idUe: 1, nombreColegio: 'Colegio Demo', turno: 1 },
      unidadesCustodiaPendiente: []
    })
  }
}))

describe('Selector de Contexto Directivo y Utilidades de Formato Educativo', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    sessionStorage.clear()
    localStorage.clear()
    mockPush.mockClear()
    vi.clearAllMocks()
  })

  describe('1. Utilidad formatearTurno', () => {
    it('debe formatear turnos manana (codigo 1, texto y variaciones)', () => {
      expect(formatearTurno(1)).toBe('Mañana')
      expect(formatearTurno('1')).toBe('Mañana')
      expect(formatearTurno('Mañana')).toBe('Mañana')
      expect(formatearTurno('manana')).toBe('Mañana')
    })

    it('debe formatear turnos tarde (codigo 2, texto y variaciones)', () => {
      expect(formatearTurno(2)).toBe('Tarde')
      expect(formatearTurno('2')).toBe('Tarde')
      expect(formatearTurno('Tarde')).toBe('Tarde')
      expect(formatearTurno('tarde')).toBe('Tarde')
    })

    it('debe formatear turnos noche (codigo 3, texto y variaciones)', () => {
      expect(formatearTurno(3)).toBe('Noche')
      expect(formatearTurno('3')).toBe('Noche')
      expect(formatearTurno('Noche')).toBe('Noche')
      expect(formatearTurno('nocturno')).toBe('Noche')
    })

    it('debe formatear turnos vespertino / continuo (codigo 4, texto)', () => {
      expect(formatearTurno(4)).toBe('Vespertino / Continuo')
      expect(formatearTurno('4')).toBe('Vespertino / Continuo')
      expect(formatearTurno('vespertino')).toBe('Vespertino / Continuo')
      expect(formatearTurno('continuo')).toBe('Vespertino / Continuo')
    })

    it('debe retornar Regular cuando el turno es nulo, indefinido, vacio o desconocido', () => {
      expect(formatearTurno(null)).toBe('Regular')
      expect(formatearTurno(undefined)).toBe('Regular')
      expect(formatearTurno('')).toBe('Regular')
      expect(formatearTurno(999)).toBe('Regular')
    })
  })

  describe('2. Estado Vacio en SelectorContextoDirectivo', () => {
    it('debe renderizar mensaje informativo y boton de cerrar sesion cuando no hay instituciones asignadas', () => {
      const authStore = useAuthStore()
      authStore.usuario = {
        idUsuario: 10,
        rol: 4,
        nombres: 'Roberto',
        apellidos: 'Vargas Silva',
        carnetIdentidad: '4999001'
      }

      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: {
            unidadTitular: null,
            unidadesCustodiaPendiente: []
          },
          puedeCerrar: false
        }
      })

      expect(wrapper.text()).toContain('Sin institución educativa vinculada')
      expect(wrapper.text()).toContain('Comunícate con la UBM o la DME para regularizar tu asignación')
      expect(wrapper.text()).toContain('Cerrar Sesión')
      expect(wrapper.text()).toContain('Reintentar verificación')

      // Verificar que no se renderiza la barra de conteo ni las tarjetas del carrusel
      expect(wrapper.text()).not.toContain('institución disponible')
      expect(wrapper.text()).not.toContain('Director Titular • Activo')
      expect(wrapper.text()).not.toContain('Director Saliente • Entrega de Custodia')
    })

    it('debe emitir reintentar al hacer clic en el boton de reintentar verificacion', async () => {
      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: {
            unidadTitular: null,
            unidadesCustodiaPendiente: []
          }
        }
      })

      const btnReintentar = wrapper.findAll('button').find(b => b.text().includes('Reintentar verificación'))
      expect(btnReintentar.exists()).toBe(true)
      await btnReintentar.trigger('click')

      expect(wrapper.emitted('reintentar')).toBeTruthy()
      expect(wrapper.emitted('reintentar').length).toBe(1)
    })
  })

  describe('3. Renderizado de Tarjetas de Contexto (Titular y Saliente)', () => {
    const contextoMock = {
      unidadTitular: {
        idUe: 1,
        nombreColegio: 'U.E. República de Canadá',
        turno: 1,
        codigoSieAcademico: '80730001',
        idSieInfraestructura: 'INF-100',
        nombreEdificio: 'Edificio Central Canadá'
      },
      unidadesCustodiaPendiente: [
        {
          idUe: 2,
          nombreColegio: 'U.E. Copacabana "A"',
          turno: 2,
          codigoSieAcademico: '80730002',
          activosPendientes: 12,
          totalActivosACustodia: 12,
          diasTranscurridos: 75,
          diasRestantes: 15,
          nivelAlerta: 'ADVERTENCIA',
          nombreDirectorEntrante: 'Prof. Mario Quispe',
          fechaCambioDirector: '2026-09-01'
        }
      ]
    }

    it('debe renderizar la tarjeta de Director Titular con metadatos y turno formateado', () => {
      const authStore = useAuthStore()
      authStore.usuario = {
        idUsuario: 4,
        rol: 4,
        nombres: 'Carlos',
        apellidos: 'Mamani',
        carnetIdentidad: '4000004'
      }

      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock
        }
      })

      expect(wrapper.text()).toContain('Director Titular • Activo')
      expect(wrapper.text()).toContain('U.E. República de Canadá')
      expect(wrapper.text()).toContain('Turno: Mañana')
      expect(wrapper.text()).toContain('SIE: 80730001')
      expect(wrapper.text()).toContain('Edificio Central Canadá')
      expect(wrapper.text()).toContain('Ingresar a mi Colegio')
      expect(wrapper.text()).toContain('Competencias Plenas')
    })

    it('debe renderizar la tarjeta de Director Saliente con reloj de 90 dias y conteo destacado de activos', () => {
      const authStore = useAuthStore()
      authStore.usuario = {
        idUsuario: 4,
        rol: 4,
        nombres: 'Carlos',
        apellidos: 'Mamani',
        carnetIdentidad: '4000004'
      }

      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock
        }
      })

      expect(wrapper.text()).toContain('Director Saliente • Entrega de Custodia')
      expect(wrapper.text()).toContain('U.E. Copacabana "A"')
      expect(wrapper.text()).toContain('Turno: Tarde')
      expect(wrapper.text()).toContain('12 activos a tu nombre')
      expect(wrapper.text()).toContain('Pendientes de entrega formal')
      expect(wrapper.text()).toContain('15d restantes (75/90d)')
      expect(wrapper.text()).toContain('Prof. Mario Quispe')
      expect(wrapper.text()).toContain('Gestionar Entrega')
    })

    it('debe mostrar el total correcto de instituciones disponibles en la cabecera del carrusel', () => {
      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock
        }
      })

      expect(wrapper.text()).toContain('2 instituciones disponibles')
    })
  })

  describe('4. Interacciones y Emision de Eventos', () => {
    const contextoMock = {
      unidadTitular: {
        idUe: 1,
        nombreColegio: 'U.E. República de Canadá',
        turno: 1
      },
      unidadesCustodiaPendiente: [
        {
          idUe: 2,
          nombreColegio: 'U.E. Copacabana',
          turno: 2,
          activosPendientes: 5,
          diasRestantes: 20,
          diasTranscurridos: 70,
          nivelAlerta: 'NORMAL'
        }
      ]
    }

    it('debe emitir seleccionar-titular al hacer clic en Ingresar a mi Colegio', async () => {
      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock
        }
      })

      const btnTitular = wrapper.findAll('button').find(b => b.text().includes('Ingresar a mi Colegio'))
      expect(btnTitular.exists()).toBe(true)
      await btnTitular.trigger('click')

      expect(wrapper.emitted('seleccionar-titular')).toBeTruthy()
      expect(wrapper.emitted('seleccionar-titular')[0][0]).toEqual(contextoMock.unidadTitular)
    })

    it('debe emitir seleccionar-saliente al hacer clic en Gestionar Entrega', async () => {
      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock
        }
      })

      const btnSaliente = wrapper.findAll('button').find(b => b.text().includes('Gestionar Entrega'))
      expect(btnSaliente.exists()).toBe(true)
      await btnSaliente.trigger('click')

      expect(wrapper.emitted('seleccionar-saliente')).toBeTruthy()
      expect(wrapper.emitted('seleccionar-saliente')[0][0]).toEqual(contextoMock.unidadesCustodiaPendiente[0])
    })

    it('debe mostrar el boton Volver solo si puedeCerrar es true y emitir cerrar al pulsarlo', async () => {
      const wrapperSinVolver = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock,
          puedeCerrar: false
        }
      })

      const btnVolverOculto = wrapperSinVolver.findAll('button').find(b => b.text().includes('Volver'))
      expect(btnVolverOculto).toBeUndefined()

      const wrapperConVolver = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock,
          puedeCerrar: true
        }
      })

      const btnVolver = wrapperConVolver.findAll('button').find(b => b.text().includes('Volver'))
      expect(btnVolver.exists()).toBe(true)
      await btnVolver.trigger('click')

      expect(wrapperConVolver.emitted('cerrar')).toBeTruthy()
    })

    it('debe cerrar sesion y redirigir a /login al pulsar el boton Cerrar Sesion', async () => {
      const authStore = useAuthStore()
      authStore.usuario = { idUsuario: 4, rol: 4 }
      authStore.token = 'token-prueba'

      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: contextoMock
        }
      })

      const btnLogout = wrapper.findAll('button').find(b => b.text().includes('Cerrar Sesión'))
      expect(btnLogout.exists()).toBe(true)
      await btnLogout.trigger('click')

      expect(authStore.token).toBeNull()
      expect(authStore.usuario).toBeNull()
      expect(mockPush).toHaveBeenCalledWith('/login')
    })
  })

  describe('5. MainLayout - Aislamiento Completo y Ocultamiento del Sidebar y Contenido', () => {
    it('debe ocultar AppSidebar y main-wrapper cuando mostrarSelectorContexto esta activo', async () => {
      const authStore = useAuthStore()
      authStore.usuario = {
        idUsuario: 4,
        rol: 4,
        nombres: 'Carlos',
        apellidos: 'Mamani'
      }
      // Sin seleccion previa en sessionStorage para que se abra automaticamente
      sessionStorage.removeItem('contextoSeleccionado')

      const wrapper = mount(MainLayout, {
        global: {
          stubs: {
            'router-view': true,
            'router-link': true
          }
        }
      })
      await flushPromises()

      // Al no haber contexto seleccionado, mostrarSelectorContexto se activa
      // Verificar que AppSidebar y main-wrapper NO estan en el arbol de componentes
      expect(wrapper.find('aside.app-sidebar').exists()).toBe(false)
      expect(wrapper.find('.main-wrapper').exists()).toBe(false)
      expect(wrapper.findComponent(SelectorContextoDirectivo).exists()).toBe(true)
    })

    it('debe renderizar AppSidebar y main-wrapper cuando mostrarSelectorContexto es falso', async () => {
      const authStore = useAuthStore()
      authStore.usuario = {
        idUsuario: 1,
        rol: 1,
        nombres: 'Gonzalo',
        apellidos: 'Alarcon'
      }
      sessionStorage.setItem('contextoSeleccionado', 'true')

      const wrapper = mount(MainLayout, {
        global: {
          stubs: {
            'router-view': true,
            'router-link': true
          }
        }
      })
      await flushPromises()

      // Para usuario UBM o contexto ya seleccionado, el selector no se muestra
      expect(wrapper.find('aside.app-sidebar').exists()).toBe(true)
      expect(wrapper.find('.main-wrapper').exists()).toBe(true)
      expect(wrapper.findComponent(SelectorContextoDirectivo).exists()).toBe(false)
    })

    it('debe contar con clases fixed inset-0 w-screen h-screen z-[9999] overflow-y-auto en el contenedor del selector', () => {
      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: {
            unidadTitular: { idUe: 1, nombreColegio: 'Colegio Demo', turno: 1 },
            unidadesCustodiaPendiente: []
          }
        }
      })

      const root = wrapper.find('.fixed.inset-0')
      expect(root.exists()).toBe(true)
      expect(root.classes()).toContain('w-screen')
      expect(root.classes()).toContain('h-screen')
      expect(root.classes()).toContain('z-[9999]')
      expect(root.classes()).toContain('overflow-y-auto')
    })

    it('debe renderizar únicamente la tarjeta de Director Saliente cuando no cuenta con titularidad (unidadTitular = null)', async () => {
      const wrapper = mount(SelectorContextoDirectivo, {
        props: {
          mostrar: true,
          contextoDirectivo: {
            idUsuario: 4,
            tieneDobleJurisdiccion: false,
            unidadTitular: null,
            unidadesCustodiaPendiente: [
              {
                idUe: 1,
                nombreColegio: 'U.E. Copacabana Secundaria',
                turno: 1,
                modoAcceso: 'SALIENTE',
                nivelAlerta: 'NORMAL',
                diasTranscurridos: 3,
                diasRestantes: 87,
                activosPendientesEntrega: 5
              }
            ]
          }
        }
      })
      await flushPromises()

      expect(wrapper.text()).not.toContain('Director Titular • Activo')
      expect(wrapper.text()).not.toContain('Competencias Plenas')
      expect(wrapper.text()).toContain('Director Saliente • Entrega de Custodia')
      expect(wrapper.text()).toContain('U.E. Copacabana Secundaria')
      expect(wrapper.text()).toContain('87')
    })

    it('debe mostrar la Unidad Educativa en el navbar para Director (4), Secretaria (5) y Conserje (6), y ocultarla para UBM (1) y DME (3)', async () => {
      sessionStorage.setItem('contextoSeleccionado', 'true')
      const authStore = useAuthStore()

      for (const rol of [4, 5, 6]) {
        authStore.ueActiva = null
        authStore.usuario = {
          idUsuario: 10 + rol,
          rol,
          nombres: 'Usuario',
          apellidos: `Rol ${rol}`,
          idUe: 2,
          nombreColegio: 'U.E. Copacabana "C" Secundaria'
        }
        const wrapper = mount(MainLayout, {
          global: { stubs: { 'router-view': true, 'router-link': true } }
        })
        await flushPromises()
        const badge = wrapper.find('[data-testid="navbar-ue-badge"]')
        expect(badge.exists()).toBe(true)
        expect(badge.text().trim().length).toBeGreaterThan(0)
        if (rol !== 4) {
          expect(badge.text()).toContain('U.E. Copacabana "C" Secundaria')
        }
      }

      for (const rol of [1, 3]) {
        authStore.usuario = {
          idUsuario: 20 + rol,
          rol,
          nombres: 'Central',
          apellidos: `Rol ${rol}`,
          nombreColegio: 'Nivel Central'
        }
        const wrapper = mount(MainLayout, {
          global: { stubs: { 'router-view': true, 'router-link': true } }
        })
        await flushPromises()
        expect(wrapper.find('[data-testid="navbar-ue-badge"]').exists()).toBe(false)
      }
    })
  })
})
