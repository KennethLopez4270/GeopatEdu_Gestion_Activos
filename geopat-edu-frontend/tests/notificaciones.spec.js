import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import { useNotificacionStore } from '@/stores/notificacionStore'
import MainLayout from '@/layouts/MainLayout.vue'
import NotificacionesView from '@/views/notificaciones/NotificacionesView.vue'
import parametrosService from '@/services/parametrosService'
import trazabilidadService from '@/services/trazabilidadService'
import * as notify from '@/utils/notify'

vi.mock('@/services/parametrosService', () => ({
  default: {
    listarMisNotificaciones: vi.fn(),
    contarNoLeidas: vi.fn(),
    marcarNotificacionLeida: vi.fn(),
    marcarTodasLeidas: vi.fn()
  }
}))

vi.mock('@/services/trazabilidadService', () => ({
  default: {
    obtenerMiContextoDirectivo: vi.fn()
  }
}))

vi.mock('@/utils/notify', () => ({
  toast: vi.fn(),
  notifyError: vi.fn(),
  notifyExito: vi.fn(),
  notifyAdvertencia: vi.fn()
}))

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

const RUTAS_BLOQUEADAS_SALIENTE = [
  '/cierre-gestion',
  '/declaraciones',
  '/resumen-directivo',
  '/altas',
  '/carga-plantillas',
  '/movimiento-interno',
  '/gestion-ambientes',
  '/visor',
  '/reporte-danos',
  '/visto-bueno',
  '/usuarios',
  '/mi-personal'
]

describe('Punto 19 — Notificaciones: store reactivo, MainLayout y navegación RBAC', () => {
  let pinia
  let authStore
  let notificacionStore

  beforeEach(async () => {
    vi.clearAllMocks()
    pinia = createPinia()
    setActivePinia(pinia)
    localStorage.clear()
    sessionStorage.clear()
    sessionStorage.setItem('contextoSeleccionado', 'true')

    authStore = useAuthStore()
    notificacionStore = useNotificacionStore()
    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 10, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

    parametrosService.contarNoLeidas.mockResolvedValue({ noLeidas: 0 })
    parametrosService.listarMisNotificaciones.mockResolvedValue([])
    parametrosService.marcarNotificacionLeida.mockResolvedValue({})
    parametrosService.marcarTodasLeidas.mockResolvedValue({ marcadas: 2 })
    trazabilidadService.obtenerMiContextoDirectivo.mockResolvedValue(null)
  })

  it('MainLayout oculta badge en 0, muestra número exacto (> 0) y muestra 99+ cuando supera 99', async () => {
    parametrosService.contarNoLeidas.mockResolvedValueOnce({ noLeidas: 0 })
    const wrapper = mount(MainLayout, {
      global: {
        plugins: [pinia, router],
        stubs: { AppSidebar: true, SelectorContextoDirectivo: true }
      }
    })
    await flushPromises()

    expect(wrapper.find('[data-testid="navbar-notificaciones-badge"]').exists()).toBe(false)

    notificacionStore.noLeidasCount = 7
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-testid="navbar-notificaciones-badge"]').exists()).toBe(true)
    expect(wrapper.find('[data-testid="navbar-notificaciones-badge"]').text()).toBe('7')

    notificacionStore.noLeidasCount = 124
    await wrapper.vm.$nextTick()
    expect(wrapper.find('[data-testid="navbar-notificaciones-badge"]').text()).toBe('99+')

    wrapper.unmount()
  })

  it('sincroniza notificacionStore entre NotificacionesView y MainLayout al cargar, marcar 1 y marcar todas', async () => {
    const listaMock = [
      {
        idNotificacion: 1,
        usuarioDestino: 10,
        rolDestino: 1,
        tituloAlerta: 'Alta pendiente',
        mensajeAlerta: 'Nueva solicitud de incorporación',
        leido: false,
        fechaEmision: '2026-11-27T10:00:00'
      },
      {
        idNotificacion: 2,
        usuarioDestino: null,
        rolDestino: 1,
        tituloAlerta: 'Baja grupal UBM',
        mensajeAlerta: 'Trámite de baja para revisión de área',
        leido: false,
        fechaEmision: '2026-11-27T11:00:00'
      }
    ]
    parametrosService.contarNoLeidas.mockResolvedValue({ noLeidas: 2 })
    parametrosService.listarMisNotificaciones.mockResolvedValue(listaMock)

    const layoutWrapper = mount(MainLayout, {
      global: {
        plugins: [pinia, router],
        stubs: { AppSidebar: true, SelectorContextoDirectivo: true }
      }
    })
    const notifWrapper = mount(NotificacionesView, {
      global: {
        plugins: [pinia, router]
      }
    })
    await flushPromises()

    expect(notificacionStore.noLeidasCount).toBe(2)
    expect(layoutWrapper.find('[data-testid="navbar-notificaciones-badge"]').text()).toBe('2')
    // Alerta compartida de rol global muestra aviso discreto
    expect(notifWrapper.find('[data-testid="aviso-alerta-compartida"]').exists()).toBe(true)

    // Marcar 1 como leída -> baja a 1 en store y navbar
    await notifWrapper.vm.marcarLeida(1)
    await flushPromises()
    expect(notificacionStore.noLeidasCount).toBe(1)
    expect(layoutWrapper.find('[data-testid="navbar-notificaciones-badge"]').text()).toBe('1')

    // Marcar todas como leídas -> 1 llamada batch a marcarTodasLeidas, badge desaparece
    await notifWrapper.vm.marcarTodasComoLeidas()
    await flushPromises()
    expect(parametrosService.marcarTodasLeidas).toHaveBeenCalledTimes(1)
    expect(notificacionStore.noLeidasCount).toBe(0)
    expect(layoutWrapper.find('[data-testid="navbar-notificaciones-badge"]').exists()).toBe(false)

    layoutWrapper.unmount()
    notifWrapper.unmount()
  })

  it('dispara notifyError cuando falla la carga de notificaciones (sin fallo silencioso)', async () => {
    parametrosService.listarMisNotificaciones.mockRejectedValueOnce({
      response: { data: { mensaje: 'Fallo temporal de bandeja' } }
    })

    const wrapper = mount(NotificacionesView, {
      global: {
        plugins: [pinia, router]
      }
    })
    await flushPromises()

    expect(notify.notifyError).toHaveBeenCalledWith('Fallo temporal de bandeja')
    wrapper.unmount()
  })

  it('navegarAlModulo nunca retorna una ruta prohibida por router/index.js para ningún rol ni en Modo Saliente', async () => {
    const allRoutes = router.getRoutes()
    const escenarios = [
      { nombre: 'Rol 1 UBM', rol: 1, saliente: false },
      { nombre: 'Rol 3 DME', rol: 3, saliente: false },
      { nombre: 'Rol 4 Director Titular', rol: 4, saliente: false },
      { nombre: 'Rol 4 Director Saliente', rol: 4, saliente: true },
      { nombre: 'Rol 5 Secretaría', rol: 5, saliente: false },
      { nombre: 'Rol 6 Conserje', rol: 6, saliente: false }
    ]

    const mensajes = [
      'Nueva solicitud de dotación mobiliaria',
      'Inspección perimetral GPS fuera de geocerca',
      'Traslado interno de pupitres entre aulas',
      'Lote de migración histórica cargado',
      'Reporte de daño y solicitud de baja técnica',
      'Nueva incorporación por donación escolar',
      'Relevo de custodia directiva iniciado',
      'Recordatorio de cierre anual y declaración jurada',
      'Alerta en ambiente compartido de predio',
      'Aviso informativo general del sistema'
    ]

    const wrapper = mount(NotificacionesView, {
      global: {
        plugins: [pinia, router]
      }
    })
    await flushPromises()

    for (const esc of escenarios) {
      authStore.usuario = { idUsuario: esc.rol * 10, rol: esc.rol, nombreColegio: 'U.E. Prueba' }
      if (esc.saliente) {
        authStore.seleccionarContexto('SALIENTE', { idUe: 88, nombreColegio: 'U.E. Anterior' }, { diasRestantes: 50 })
      } else {
        authStore.seleccionarContexto('TITULAR', { idUe: 10, nombreColegio: 'U.E. Prueba' }, null)
      }

      for (const msg of mensajes) {
        const ruta = wrapper.vm.resolverRutaModulo(msg)
        const matched = allRoutes.find((r) => r.path === ruta)
        expect(matched, `Ruta ${ruta} debe existir (${esc.nombre} / ${msg})`).toBeDefined()
        expect(
          matched.meta?.rolesPermitidos,
          `Rol ${esc.rol} debe tener permiso en ${ruta} (${esc.nombre} / ${msg})`
        ).toContain(esc.rol)

        if (esc.saliente) {
          const bloqueada = RUTAS_BLOQUEADAS_SALIENTE.some((b) => ruta.startsWith(b))
          expect(bloqueada, `Ruta ${ruta} NO puede estar bloqueada en Modo Saliente (${msg})`).toBe(false)
        }
      }
    }

    // Verificaciones puntuales de destino exacto
    authStore.usuario = { idUsuario: 40, rol: 4 }
    authStore.seleccionarContexto('TITULAR', { idUe: 10, nombreColegio: 'U.E. Titular' }, null)
    expect(wrapper.vm.resolverRutaModulo('Nueva dotación aprobada')).toBe('/resumen-directivo')
    expect(wrapper.vm.resolverRutaModulo('Traslado interno de mesas')).toBe('/movimiento-interno')
    expect(wrapper.vm.resolverRutaModulo('Reporte de daño en aula')).toBe('/visto-bueno')

    authStore.seleccionarContexto('SALIENTE', { idUe: 88, nombreColegio: 'U.E. Saliente' }, { diasRestantes: 30 })
    expect(wrapper.vm.resolverRutaModulo('Relevo de custodia pendiente')).toBe('/relevo-custodia')
    expect(wrapper.vm.resolverRutaModulo('Inspección perimetral GPS')).toBe('/inspeccion-perimetral')
    expect(wrapper.vm.resolverRutaModulo('Nueva dotación aprobada')).toBe('/inventario')

    wrapper.unmount()
  })
})
