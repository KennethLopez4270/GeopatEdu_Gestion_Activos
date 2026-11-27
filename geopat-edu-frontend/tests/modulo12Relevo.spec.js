import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import RelevoCustodiaView from '@/views/trazabilidad/RelevoCustodiaView.vue'
import router from '@/router'
import { useAuthStore } from '@/store/authStore'
import { trazabilidadService } from '@/services/trazabilidadService'
import { inventarioService } from '@/services/inventarioService'
import { seguridadService } from '@/services/seguridadService'
import infraestructuraService from '@/services/infraestructuraService'

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarRelevosCustodia: vi.fn(),
    obtenerMonitoreoPlazosRelevo: vi.fn(),
    generarActaConformidadPdfRelevo: vi.fn(),
    subirActaFirmadaRelevo: vi.fn(),
    resolverRelevoUbm: vi.fn(),
    descargarDocumentoSelladoRelevo: vi.fn(),
    obtenerContextoJurisdiccionDirectiva: vi.fn()
  }
}))

vi.mock('@/services/inventarioService', () => ({
  inventarioService: {
    listarActivosPorUnidadEducativa: vi.fn()
  }
}))

vi.mock('@/services/seguridadService', () => ({
  seguridadService: {
    listarUsuarios: vi.fn()
  }
}))

vi.mock('@/services/infraestructuraService', () => ({
  default: {
    listarEdificios: vi.fn()
  }
}))

vi.mock('@/services/inspeccionPerimetralService', () => ({
  default: {
    obtenerResumenUe: vi.fn().mockResolvedValue(null)
  }
}))

describe('Módulo 12 — Relevo de Custodia, Control de Plazos y Modo Saliente', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    authStore = useAuthStore()
    vi.clearAllMocks()
    infraestructuraService.listarEdificios.mockResolvedValue([])
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([])
    seguridadService.listarUsuarios.mockResolvedValue([])
    trazabilidadService.listarRelevosCustodia.mockResolvedValue([])
    trazabilidadService.obtenerMonitoreoPlazosRelevo.mockResolvedValue([])
  })

  it('Control de Plazos (90 días) renderiza campos reales de MonitoreoPlazoRelevoDTO y filtra por codigoSie', async () => {
    authStore.usuario = {
      idUsuario: 1,
      nombres: 'Elena',
      apellidos: 'Paredes',
      rol: 1
    }

    trazabilidadService.obtenerMonitoreoPlazosRelevo.mockResolvedValue([
      {
        idRelevo: 77,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana',
        codigoSie: '80730091',
        nombreDirectorSaliente: 'Víctor Hugo Morales',
        carnetDirectorSaliente: '4000004',
        nombreDirectorEntrante: 'Rolando Mendoza',
        carnetDirectorEntrante: '7000007',
        fechaCambioDirector: '2026-09-01T10:00:00',
        fechaLimite: '2026-11-30T10:00:00',
        diasTranscurridos: 45,
        diasRestantes: 45,
        nivelAlerta: 'NORMAL',
        activosPendientesCustodia: 18,
        estadoRelevo: 'PENDIENTE_FIRMA'
      },
      {
        idRelevo: 78,
        idUe: 2,
        nombreColegio: 'U.E. Simón Bolívar',
        codigoSie: '80730092',
        nombreDirectorSaliente: 'Ana Quispe',
        carnetDirectorSaliente: '5000005',
        nombreDirectorEntrante: 'Luis Mamani',
        carnetDirectorEntrante: '6000006',
        fechaCambioDirector: '2026-08-01T10:00:00',
        fechaLimite: '2026-10-30T10:00:00',
        diasTranscurridos: 95,
        diasRestantes: -5,
        nivelAlerta: 'VENCIDO',
        activosPendientesCustodia: 4,
        estadoRelevo: 'EN_VALIDACION_UBM'
      }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    wrapper.vm.seccionActiva = 'plazos'
    await wrapper.vm.$nextTick()

    const texto = wrapper.text()
    expect(texto).toContain('SIE: 80730091')
    expect(texto).toContain('CI: 4000004')
    expect(texto).toContain('CI: 7000007')
    expect(texto).toContain('18')
    expect(texto).toContain('Pendiente Firma')
    expect(texto).toContain('En Validación UBM')

    // Filtrar por codigoSie
    wrapper.vm.filtroPlazosTexto = '80730092'
    await wrapper.vm.$nextTick()
    expect(wrapper.text()).toContain('U.E. Simón Bolívar')
    expect(wrapper.text()).not.toContain('U.E. Copacabana')
  })

  it('Espacio 2 muestra relevos OBSERVADO_RECHAZADO para recarga y filtra relevos ajenos al Director', async () => {
    authStore.usuario = {
      idUsuario: 7,
      nombres: 'Rolando',
      apellidos: 'Mendoza',
      rol: 4,
      idUe: 1,
      nombreColegio: 'U.E. Copacabana'
    }

    trazabilidadService.listarRelevosCustodia.mockResolvedValue([
      {
        idMovimiento: 60,
        idRelevo: 60,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana',
        idUsuarioSaliente: 4,
        nombreDirectorSaliente: 'Víctor Morales',
        idUsuarioEntrante: 7,
        nombreDirectorEntrante: 'Rolando Mendoza',
        totalActivos: 12,
        estadoTramite: 5,
        estadoRelevo: 'OBSERVADO_RECHAZADO'
      },
      {
        idMovimiento: 99,
        idRelevo: 99,
        idUe: 99,
        nombreColegio: 'U.E. Ajena Que No Debe Verse',
        idUsuarioSaliente: 88,
        nombreDirectorSaliente: 'Otro Director',
        idUsuarioEntrante: 89,
        nombreDirectorEntrante: 'Otro Entrante',
        totalActivos: 5,
        estadoTramite: 2,
        estadoRelevo: 'PENDIENTE_FIRMA'
      }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    wrapper.vm.seccionActiva = 'firmar'
    await wrapper.vm.$nextTick()

    expect(wrapper.text()).toContain('OBSERVADO POR UBM')
    expect(wrapper.text()).toContain('U.E. Copacabana')
    expect(wrapper.text()).not.toContain('U.E. Ajena Que No Debe Verse')
  })

  it('Espacio 1 utiliza ueActiva en Modo Saliente y contabiliza estados físicos 1..4 (sin 701..703)', async () => {
    authStore.usuario = {
      idUsuario: 4,
      nombres: 'Víctor',
      apellidos: 'Morales',
      rol: 4,
      idUe: 2,
      nombreColegio: 'U.E. Titular Nueva'
    }
    authStore.seleccionarContexto('SALIENTE', { idUe: 1, nombreColegio: 'U.E. Saliente Histórica' }, { idRelevo: 15 })

    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([
      { idActivo: 1, estadoFisico: 1, ambiente: { idAmbiente: 10 } },
      { idActivo: 2, estadoFisico: 2, ambiente: { idAmbiente: 10 } },
      { idActivo: 3, estadoFisico: 3, ambiente: { idAmbiente: 11 } },
      { idActivo: 4, estadoFisico: 4, ambiente: { idAmbiente: 11 } },
      { idActivo: 5, estadoFisico: 701, ambiente: { idAmbiente: 12 } }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: { stubs: { SearchableSelect: true } }
    })
    await flushPromises()

    expect(inventarioService.listarActivosPorUnidadEducativa).toHaveBeenCalledWith(1)
    expect(wrapper.text()).toContain('U.E. Saliente Histórica')
    expect(wrapper.vm.totalBuenos).toBe(1)
    expect(wrapper.vm.totalRegulares).toBe(1)
    expect(wrapper.vm.totalMalos).toBe(1)
    expect(wrapper.vm.totalIrreparables).toBe(1)
  })

  it('Router bloquea Rol 2 legado en /relevo-custodia y bloquea rutas operativas en Modo Director Saliente', async () => {
    const rutaRelevo = router.getRoutes().find(r => r.name === 'relevo-custodia')
    expect(rutaRelevo.meta.rolesPermitidos).toEqual([1, 3, 4])
    expect(rutaRelevo.meta.rolesPermitidos).not.toContain(2)

    authStore.token = 'eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiI0In0.sig'
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 2 }
    authStore.seleccionarContexto('SALIENTE', { idUe: 1, nombreColegio: 'U.E. Saliente' }, { idRelevo: 10 })

    await router.push('/reporte-danos')
    expect(router.currentRoute.value.name).toBe('inventario')

    await router.push('/visto-bueno')
    expect(router.currentRoute.value.name).toBe('inventario')

    await router.push('/mi-personal')
    expect(router.currentRoute.value.name).toBe('inventario')
  })

  it('InventarioView etiqueta documento sellado de tipoMovimiento 3 como Acta de Relevo Firmada', async () => {
    const fs = await import('node:fs')
    const path = await import('node:path')
    const source = fs.readFileSync(
      path.resolve(process.cwd(), 'src/views/inventario/InventarioView.vue'),
      'utf-8'
    )
    expect(source).toContain("if (mov?.tipoMovimiento === 3)")
    expect(source).toContain("return 'Acta de Relevo Firmada'")
  })
})
