import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import RelevoCustodiaView from '@/views/trazabilidad/RelevoCustodiaView.vue'
import { useAuthStore } from '@/store/authStore'
import { trazabilidadService } from '@/services/trazabilidadService'
import { inventarioService } from '@/services/inventarioService'
import { seguridadService } from '@/services/seguridadService'
import infraestructuraService from '@/services/infraestructuraService'

vi.mock('@/services/trazabilidadService', () => ({
  trazabilidadService: {
    listarRelevosCustodia: vi.fn(),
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

describe('RelevoCustodiaView - Marcado de Activos en Trámite de Baja en Pantalla de Recepción', () => {
  let authStore

  beforeEach(() => {
    setActivePinia(createPinia())
    authStore = useAuthStore()
    authStore.usuario = {
      idUsuario: 7,
      nombres: 'Rolando',
      apellidos: 'Mendoza Tapia',
      rol: 4,
      idUe: 1,
      nombreColegio: 'U.E. Copacabana "C"'
    }

    trazabilidadService.obtenerContextoJurisdiccionDirectiva.mockResolvedValue({
      idUsuario: 7,
      rol: 4,
      esDirectorSalienteConRelevoAbierto: false,
      esDirectorEntranteConRelevoAbierto: true,
      ueTitularActual: { idUe: 1, nombreColegio: 'U.E. Copacabana "C"' },
      ueSalienteRelevo: null,
      accesoPleno: true,
      soloRevisionYRelevo: false,
      relevoPendiente: { idRelevo: 10, estadoRelevo: 'PENDIENTE_FIRMA' }
    })

    infraestructuraService.listarEdificios.mockResolvedValue([])
    inventarioService.listarActivosPorUnidadEducativa.mockResolvedValue([])
    seguridadService.listarUsuarios.mockResolvedValue([])
  })

  it('debe mostrar el aviso destacado de activos en trámite de baja en Espacio 2 de recepción', async () => {
    trazabilidadService.listarRelevosCustodia.mockResolvedValue([
      {
        idMovimiento: 55,
        idRelevo: 10,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana "C"',
        codigoSieAcademico: '80730001',
        turnoDesc: 'Turno Mañana',
        idUsuarioSaliente: 4,
        nombreDirectorSaliente: 'Víctor Hugo Morales',
        carnetDirectorSaliente: '4000004',
        idUsuarioEntrante: 7,
        nombreDirectorEntrante: 'Rolando Mendoza',
        carnetDirectorEntrante: '4000007',
        totalActivos: 25,
        totalActivosEnBaja: 2,
        idsActivosEnBaja: [101, 102],
        estadoTramite: 2,
        estadoRelevo: 'PENDIENTE_FIRMA',
        detalleActivos: [
          {
            idActivo: 101,
            codigoPatrimonial: 'PAT-2026-0101',
            nombreBien: 'Proyector multimedia Epson',
            nombreAmbiente: 'Sala de Computación',
            estadoFisico: 3,
            estadoFisicoDesc: 'Malo',
            estadoLegal: 3,
            enTramiteBaja: true
          },
          {
            idActivo: 102,
            codigoPatrimonial: 'PAT-2026-0102',
            nombreBien: 'Impresora láser HP',
            nombreAmbiente: 'Dirección',
            estadoFisico: 4,
            estadoFisicoDesc: 'Irreparable',
            estadoLegal: 3,
            enTramiteBaja: true
          },
          {
            idActivo: 103,
            codigoPatrimonial: 'PAT-2026-0103',
            nombreBien: 'Mesa de reuniones',
            nombreAmbiente: 'Dirección',
            estadoFisico: 1,
            estadoFisicoDesc: 'Bueno',
            estadoLegal: 1,
            enTramiteBaja: false
          }
        ]
      }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: {
        stubs: {
          SearchableSelect: true
        }
      }
    })
    await flushPromises()

    // Cambiar a seccion firmar (Espacio 2)
    wrapper.vm.seccionActiva = 'firmar'
    await wrapper.vm.$nextTick()

    // Comprobar que aparece el badge en la cabecera
    expect(wrapper.text()).toContain('2 en trámite de baja')

    // Comprobar que aparece la alerta de atención para el director entrante
    expect(wrapper.text()).toContain('Atención: 2 activos se encuentran en trámite de baja')
    expect(wrapper.text()).toContain('Estos bienes figuran rotulados explícitamente como "En trámite de baja"')

    // Abrir desglose de bienes
    const btnVerDesglose = wrapper.find('button.cursor-pointer')
    expect(btnVerDesglose.exists()).toBe(true)
    await btnVerDesglose.trigger('click')
    await wrapper.vm.$nextTick()

    // Comprobar que se despliega la tabla con los activos y la etiqueta "En trámite de baja"
    expect(wrapper.text()).toContain('PAT-2026-0101')
    expect(wrapper.text()).toContain('Proyector multimedia Epson')
    expect(wrapper.text()).toContain('En trámite de baja')
    expect(wrapper.text()).toContain('Activo regular')
  })

  it('no debe mostrar la alerta de trámite de baja si totalActivosEnBaja es 0', async () => {
    trazabilidadService.listarRelevosCustodia.mockResolvedValue([
      {
        idMovimiento: 56,
        idRelevo: 11,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana "C"',
        totalActivos: 10,
        totalActivosEnBaja: 0,
        idsActivosEnBaja: [],
        estadoTramite: 2,
        estadoRelevo: 'PENDIENTE_FIRMA',
        detalleActivos: []
      }
    ])

    const wrapper = mount(RelevoCustodiaView, {
      global: {
        stubs: {
          SearchableSelect: true
        }
      }
    })
    await flushPromises()

    wrapper.vm.seccionActiva = 'firmar'
    await wrapper.vm.$nextTick()

    expect(wrapper.text()).not.toContain('en trámite de baja')
    expect(wrapper.text()).not.toContain('Atención: 0 activos')
  })
})
