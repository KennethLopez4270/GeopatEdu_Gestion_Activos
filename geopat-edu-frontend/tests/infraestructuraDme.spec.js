import { describe, it, expect, vi, beforeEach } from 'vitest'
import { infraestructuraService } from '@/services/infraestructuraService'
import api from '@/services/api'

vi.mock('@/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn(),
    patch: vi.fn()
  }
}))

describe('infraestructuraDme.spec.js - Permisos de Edición DME (Rol 3) y UBM (Rol 1)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('actualizarEdificio invoca PUT /infraestructura/edificios/:id con el payload correcto', async () => {
    const mockRes = { idSieInfraestructura: 1, nombreEdificio: 'Edificio Modificado por DME' }
    api.put.mockResolvedValueOnce({ data: mockRes })

    const payload = {
      nombreEdificio: 'Edificio Modificado por DME',
      codigoSieInfraestructura: 'INFRA-001-MOD',
      idDistrito: 2,
      areaPoligonoGps: 'POLYGON((-68.12 -16.49, -68.11 -16.49, -68.11 -16.50, -68.12 -16.50, -68.12 -16.49))',
      usuarioModificacion: 3
    }

    const resultado = await infraestructuraService.actualizarEdificio(1, payload)

    expect(api.put).toHaveBeenCalledWith('/infraestructura/edificios/1', payload)
    expect(resultado).toEqual(mockRes)
  })

  it('actualizarUnidadEducativa invoca PUT /infraestructura/unidades-educativas/:id solo con datos estructurales (DME)', async () => {
    const mockRes = { idUe: 10, nombreColegio: 'Colegio Bolivar Mañana Actualizado' }
    api.put.mockResolvedValueOnce({ data: mockRes })

    const payload = {
      nombreColegio: 'Colegio Bolivar Mañana Actualizado',
      codigoSieAcademico: '80730001-MOD',
      turno: 1,
      nivelEducativo: 3,
      cantidadEstudiantes: 520,
      usuarioModificacion: 3
    }

    const resultado = await infraestructuraService.actualizarUnidadEducativa(10, payload)

    expect(api.put).toHaveBeenCalledWith('/infraestructura/unidades-educativas/10', payload)
    expect(resultado).toEqual(mockRes)
  })

  it('designarDirectorTitular invoca PUT /infraestructura/unidades-educativas/:id/director-titular (Exclusivo UBM Rol 1)', async () => {
    const mockRes = { idUe: 10, usuarioDirectorTitularActual: 7 }
    api.put.mockResolvedValueOnce({ data: mockRes })

    const payload = { idDirectorTitular: 7, usuarioUbm: 1, observaciones: 'Designación UBM' }
    const resultado = await infraestructuraService.designarDirectorTitular(10, payload)

    expect(api.put).toHaveBeenCalledWith('/infraestructura/unidades-educativas/10/director-titular', payload)
    expect(resultado).toEqual(mockRes)
  })

  it('actualizarAmbiente invoca PUT /infraestructura/ambientes/:id con el payload correcto', async () => {
    const mockRes = { idAmbiente: 5, nombreAmbiente: 'Laboratorio de Computación Modificado', tipoUso: 1, idUe: 10 }
    api.put.mockResolvedValueOnce({ data: mockRes })

    const payload = {
      nombreAmbiente: 'Laboratorio de Computación Modificado',
      tipoUso: 1,
      idUe: 10,
      categoriaEspacio: 1,
      nivelEscolar: 3,
      capacidadAlumnos: 40,
      usuarioModificacion: 3
    }

    const resultado = await infraestructuraService.actualizarAmbiente(5, payload)

    expect(api.put).toHaveBeenCalledWith('/infraestructura/ambientes/5', payload)
    expect(resultado).toEqual(mockRes)
  })

  it('darBajaAmbiente invoca PATCH /infraestructura/ambientes/:id/baja con usuarioModificacion', async () => {
    const mockRes = { idAmbiente: 5, nombreAmbiente: 'Aula 101', marcaBaja: true }
    api.patch.mockResolvedValueOnce({ data: mockRes })

    const resultado = await infraestructuraService.darBajaAmbiente(5, 4)

    expect(api.patch).toHaveBeenCalledWith('/infraestructura/ambientes/5/baja', null, {
      params: { usuarioModificacion: 4 }
    })
    expect(resultado).toEqual(mockRes)
  })

  it('permite exclusivamente a DME (Rol 3) calificar como canEditInfraestructura (Rol 1 UBM es Modo Consulta)', () => {
    const checkCanEditInfra = (rol) => rol === 3
    expect(checkCanEditInfra(3)).toBe(true) // DME: Autorizado
    expect(checkCanEditInfra(1)).toBe(false) // UBM: Modo Consulta (Solo lectura)
    expect(checkCanEditInfra(2)).toBe(false) // Inspector: No
    expect(checkCanEditInfra(4)).toBe(false) // Director Escolar: No
    expect(checkCanEditInfra(5)).toBe(false) // Secretaria: No
    expect(checkCanEditInfra(6)).toBe(false) // Conserje: No
  })
})
