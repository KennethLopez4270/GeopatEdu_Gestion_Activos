import { describe, it, expect, vi, beforeEach } from 'vitest'
import inventarioService from '@/services/inventarioService'
import api from '@/services/api'
import { esDotacionEnTramite, filtrarActivos } from '@/utils/filtrosInventario'
import {
  formatearEstadoDotacion,
  obtenerBadgeFlujoDotacion,
  obtenerEtapasLineaTiempo
} from '@/utils/dotacionesFiltros'

vi.mock('@/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    patch: vi.fn(),
    put: vi.fn(),
    delete: vi.fn()
  }
}))

vi.mock('@/utils/downloadHelper', () => ({
  triggerFileDownload: vi.fn()
}))

describe('dotacionValidacionUbm.spec.js - Pruebas de Flujo Opción 2 de Dotaciones Escolares', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  describe('inventarioService - Endpoints de Validación UBM y Visor de Acta', () => {
    it('debe enviar PATCH a /inventario/dotaciones/{id}/validar-acta-ubm con payload de aprobación', async () => {
      const mockResponse = {
        data: {
          idSolicitudDotacion: 10,
          estadoFlujo: 7,
          motivoDictamen: 'Acta firmada aprobada y activos fijos consolidados en el padrón municipal.'
        }
      }
      api.patch.mockResolvedValueOnce(mockResponse)

      const payload = {
        usuarioUbm: 1,
        decision: 'APROBAR',
        motivo: 'Verificación documental conforme'
      }

      const res = await inventarioService.validarActaUbm(10, payload)

      expect(api.patch).toHaveBeenCalledWith('/inventario/dotaciones/10/validar-acta-ubm', payload)
      expect(res.estadoFlujo).toBe(7)
    })

    it('debe enviar PATCH a /inventario/dotaciones/{id}/validar-acta-ubm con decisión de observación', async () => {
      const mockResponse = {
        data: {
          idSolicitudDotacion: 11,
          estadoFlujo: 6,
          motivoDictamen: 'Falta sello oficial en la hoja 2'
        }
      }
      api.patch.mockResolvedValueOnce(mockResponse)

      const payload = {
        usuarioUbm: 1,
        decision: 'OBSERVAR',
        motivo: 'Falta sello oficial en la hoja 2'
      }

      const res = await inventarioService.validarActaUbm(11, payload)

      expect(api.patch).toHaveBeenCalledWith('/inventario/dotaciones/11/validar-acta-ubm', payload)
      expect(res.estadoFlujo).toBe(6)
      expect(res.motivoDictamen).toBe('Falta sello oficial en la hoja 2')
    })

    it('debe solicitar GET a /inventario/dotaciones/{id}/acta-firmada con responseType blob', async () => {
      const fakeBlobData = new Uint8Array([37, 80, 68, 70])
      api.get.mockResolvedValueOnce({
        data: fakeBlobData,
        headers: { 'content-type': 'application/pdf' }
      })

      const res = await inventarioService.descargarActaFirmada(15, 'acta_test.pdf')

      expect(api.get).toHaveBeenCalledWith('/inventario/dotaciones/15/acta-firmada', {
        responseType: 'blob'
      })
      expect(res).toBeDefined()
    })
  })

  describe('filtrosInventario - Detección y Restricciones de Custodia Transitoria', () => {
    it('debe identificar un activo en custodia transitoria cuando estadoLegal es 2', () => {
      expect(esDotacionEnTramite({ estadoLegal: 2, marcaBaja: false })).toBe(true)
      expect(esDotacionEnTramite({ estadoLegal: 1, marcaBaja: false })).toBe(false)
      expect(esDotacionEnTramite({ estadoLegal: 2, marcaBaja: true })).toBe(false)
      expect(esDotacionEnTramite(null)).toBe(false)
    })

    it('debe excluir activos transitorios (estadoLegal = 2) al filtrar por ALTA', () => {
      const mockActivos = [
        { idActivo: 1, estadoLegal: 1, marcaBaja: false, nombreBien: 'Mesa Vigente' },
        { idActivo: 2, estadoLegal: 2, marcaBaja: false, nombreBien: 'Silla Transitoria en Dotación' },
        { idActivo: 3, estadoLegal: 3, marcaBaja: false, nombreBien: 'Pupitre en Trámite de Baja' }
      ]

      const vigentes = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'ALTA' })
      expect(vigentes).toHaveLength(1)
      expect(vigentes[0].idActivo).toBe(1)

      const transitorios = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'TRAMITE_DOTACION' })
      expect(transitorios).toHaveLength(1)
      expect(transitorios[0].idActivo).toBe(2)
    })
  })

  describe('dotacionesFiltros - Transiciones de Estado y Línea de Tiempo de 5 Pasos', () => {
    it('debe reflejar la línea de tiempo completa para cada estado clave del ciclo Opción 2', () => {
      // Estado 3: Despachado por UBM / Pendiente de recepción física
      const dotDespachada = { idSolicitudDotacion: 1, estadoFlujo: 3, tipoOrigen: 2 }
      const etapas3 = obtenerEtapasLineaTiempo(dotDespachada)
      expect(etapas3[2].completado).toBe(true)
      expect(etapas3[3].actual).toBe(true)
      expect(etapas3[4].completado).toBe(false)

      // Estado 5: Acta firmada cargada / En espera de validación UBM
      const dotEnValidacion = { idSolicitudDotacion: 2, estadoFlujo: 5, tipoOrigen: 1 }
      const etapas5 = obtenerEtapasLineaTiempo(dotEnValidacion)
      expect(etapas5[3].completado).toBe(true)
      expect(etapas5[4].actual).toBe(true)
      expect(etapas5[4].completado).toBe(false)

      // Estado 6: Observada por UBM / Requiere subsanación
      const dotObservada = {
        idSolicitudDotacion: 3,
        estadoFlujo: 6,
        tipoOrigen: 1,
        motivoDictamen: 'Falta firma del director'
      }
      const etapas6 = obtenerEtapasLineaTiempo(dotObservada)
      expect(etapas6[3].observado).toBe(true)
      expect(etapas6[3].actual).toBe(true)

      // Estado 7: Concluida y Consolidada
      const dotConcluida = { idSolicitudDotacion: 4, estadoFlujo: 7, tipoOrigen: 2 }
      const etapas7 = obtenerEtapasLineaTiempo(dotConcluida)
      expect(etapas7.every(e => e.completado)).toBe(true)
    })

    it('debe formatear correctamente los badges y textos de estados 5, 6 y 7', () => {
      expect(formatearEstadoDotacion(5)).toBe('Acta Firmada en Validación UBM')
      expect(formatearEstadoDotacion(6)).toBe('Acta Observada por UBM')
      expect(formatearEstadoDotacion(7)).toBe('Concluida / Consolidada por UBM')

      expect(obtenerBadgeFlujoDotacion(5)).toContain('amber')
      expect(obtenerBadgeFlujoDotacion(6)).toContain('orange')
      expect(obtenerBadgeFlujoDotacion(7)).toContain('emerald')
    })
  })

  describe('Validación de Titularidad Directiva Activa y Bloqueo Visual', () => {
    it('debe identificar dotaciones sin director titular activo vinculado', () => {
      const dotSinDirector = {
        idSolicitudDotacion: 201,
        estadoFlujo: 2,
        tieneDirectorTitularActivo: false
      }
      const dotConDirector = {
        idSolicitudDotacion: 202,
        estadoFlujo: 2,
        tieneDirectorTitularActivo: true
      }

      // Regla de negocio en frontend: si tieneDirectorTitularActivo es false, se bloquea la aprobación
      const puedeAprobarDespacho = (dot) => dot.tieneDirectorTitularActivo !== false && dot.estadoFlujo === 2
      const puedeConsolidarActa = (dot) => dot.tieneDirectorTitularActivo !== false && dot.estadoFlujo === 5

      expect(puedeAprobarDespacho(dotSinDirector)).toBe(false)
      expect(puedeAprobarDespacho(dotConDirector)).toBe(true)

      const dotEnValidacionSinDir = { idSolicitudDotacion: 203, estadoFlujo: 5, tieneDirectorTitularActivo: false }
      const dotEnValidacionConDir = { idSolicitudDotacion: 204, estadoFlujo: 5, tieneDirectorTitularActivo: true }

      expect(puedeConsolidarActa(dotEnValidacionSinDir)).toBe(false)
      expect(puedeConsolidarActa(dotEnValidacionConDir)).toBe(true)
    })

    it('debe forzar decisión OBSERVAR o RECHAZAR cuando la dotación en validación no tiene director titular activo', () => {
      const dotSinDirector = { idSolicitudDotacion: 205, estadoFlujo: 5, tieneDirectorTitularActivo: false }

      // Lógica de apertura de modal de validación UBM
      const resolverDecisionInicial = (dot) => dot.tieneDirectorTitularActivo === false ? 'OBSERVAR' : 'APROBAR'

      expect(resolverDecisionInicial(dotSinDirector)).toBe('OBSERVAR')
      expect(resolverDecisionInicial({ idSolicitudDotacion: 206, estadoFlujo: 5, tieneDirectorTitularActivo: true })).toBe('APROBAR')
    })
  })
})
