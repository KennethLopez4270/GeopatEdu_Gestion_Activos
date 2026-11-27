import { describe, it, expect, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import DashboardView from '@/views/dashboard/DashboardView.vue'

// Token con exp en el futuro (año 2033) para simular sesión vigente en pruebas
const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('DashboardView - Verificación de Tarjetas de Acción por Rol y RBAC', () => {
  let pinia
  let authStore

  beforeEach(() => {
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    authStore = useAuthStore()
    authStore.token = TOKEN_FUTURO
  })

  const rolesConfig = [
    { rol: 1, nombre: 'Admin UBM', tarjetasEsperadas: 6 },
    { rol: 3, nombre: 'DME', tarjetasEsperadas: 4 },
    { rol: 4, nombre: 'Director U.E.', tarjetasEsperadas: 7 },
    { rol: 5, nombre: 'Secretaria U.E.', tarjetasEsperadas: 4 },
    { rol: 6, nombre: 'Conserje U.E.', tarjetasEsperadas: 3 }
  ]

  rolesConfig.forEach(({ rol, nombre, tarjetasEsperadas }) => {
    it(`debe verificar que las tarjetas del ${nombre} (Rol ${rol}) existan en router y el rol este en rolesPermitidos`, () => {
      authStore.usuario = {
        idUsuario: rol,
        rol,
        nombreColegio: 'Colegio Experimental GAMLP'
      }

      const wrapper = mount(DashboardView, {
        global: {
          plugins: [pinia, router]
        }
      })

      const cards = wrapper.vm.actionCards
      expect(cards.length, `Rol ${rol} debe tener exactamente ${tarjetasEsperadas} tarjetas`).toBe(tarjetasEsperadas)

      const domCards = wrapper.findAll('.gp-card')
      expect(domCards.length, `Debe renderizar ${tarjetasEsperadas} elementos de tarjeta en el DOM`).toBe(tarjetasEsperadas)

      const allRoutes = router.getRoutes()

      cards.forEach((card) => {
        expect(card.title).toBeTruthy()
        expect(card.route).toBeTruthy()

        const matchedRoute = allRoutes.find((r) => r.path === card.route)
        expect(
          matchedRoute,
          `La ruta "${card.route}" de la tarjeta "${card.title}" debe existir registrada en el router`
        ).toBeDefined()

        expect(
          matchedRoute.meta?.rolesPermitidos,
          `La ruta "${card.route}" debe tener meta.rolesPermitidos definido`
        ).toBeDefined()

        expect(
          matchedRoute.meta.rolesPermitidos,
          `El rol ${rol} (${nombre}) debe estar incluido en rolesPermitidos de "${card.route}"`
        ).toContain(rol)
      })
    })
  })

  it('debe contener las tarjetas separadas de "Traslados entre Aulas" y "Relevo de Custodia" para el Rol 4 (Director)', () => {
    authStore.usuario = {
      idUsuario: 4,
      rol: 4,
      nombreColegio: 'Colegio Bolivar'
    }

    const wrapper = mount(DashboardView, {
      global: {
        plugins: [pinia, router]
      }
    })

    const cards = wrapper.vm.actionCards
    const trasladosCard = cards.find((c) => c.route === '/movimiento-interno')
    const relevoCard = cards.find((c) => c.route === '/relevo-custodia')

    expect(trasladosCard).toBeDefined()
    expect(trasladosCard.title).toBe('Traslados entre Aulas')

    expect(relevoCard).toBeDefined()
    expect(relevoCard.title).toBe('Relevo de Custodia')
  })

  it('en Modo Director Saliente debe mostrar exactamente las 3 tarjetas permitidas y el nombre de ueActiva', () => {
    authStore.usuario = {
      idUsuario: 4,
      rol: 4,
      idUe: 10,
      nombreColegio: 'Colegio Titular Nuevo'
    }
    authStore.seleccionarContexto(
      'SALIENTE',
      { idUe: 22, nombreColegio: 'U.E. Saliente Norte' },
      { diasTranscurridos: 12, diasRestantes: 78, activosPendientes: 14, nivelAlerta: 'NORMAL' }
    )

    const wrapper = mount(DashboardView, {
      global: {
        plugins: [pinia, router]
      }
    })

    expect(wrapper.find('[data-testid="dashboard-ambito-operacion"]').text()).toContain('U.E. Saliente Norte')
    expect(wrapper.find('[data-testid="dashboard-badge-saliente"]').exists()).toBe(true)

    const cards = wrapper.vm.actionCards
    expect(cards.map((c) => c.route)).toEqual(['/inventario', '/relevo-custodia', '/inspeccion-perimetral'])
  })

  it('debe usar la ruta canónica /inspeccion-perimetral en la tarjeta GPS del Rol 6 (Conserje)', () => {
    authStore.usuario = {
      idUsuario: 6,
      rol: 6,
      nombreColegio: 'U.E. Conserje Test'
    }

    const wrapper = mount(DashboardView, {
      global: {
        plugins: [pinia, router]
      }
    })

    const routes = wrapper.vm.actionCards.map((c) => c.route)
    expect(routes).toContain('/inspeccion-perimetral')
    expect(routes).not.toContain('/auditoria')
  })
})
