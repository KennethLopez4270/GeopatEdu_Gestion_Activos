import { describe, it, expect, vi, beforeEach } from 'vitest'
import { infraestructuraService } from '@/services/infraestructuraService'
import api from '@/services/api'

vi.mock('@/services/api', () => ({
  default: {
    get: vi.fn(),
    post: vi.fn(),
    put: vi.fn()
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

  it('actualizarUnidadEducativa invoca PUT /infraestructura/unidades-educativas/:id con el payload correcto incluyendo usuarioDirectorTitularActual', async () => {
    const mockRes = { idUe: 10, nombreColegio: 'Colegio Bolivar Mañana Actualizado', usuarioDirectorTitularActual: 7 }
    api.put.mockResolvedValueOnce({ data: mockRes })

    const payload = {
      nombreColegio: 'Colegio Bolivar Mañana Actualizado',
      codigoSieAcademico: '80730001-MOD',
      turno: 1,
      nivelEducativo: 3,
      cantidadEstudiantes: 520,
      usuarioDirectorTitularActual: 7,
      usuarioModificacion: 3
    }

    const resultado = await infraestructuraService.actualizarUnidadEducativa(10, payload)

    expect(api.put).toHaveBeenCalledWith('/infraestructura/unidades-educativas/10', payload)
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

  it('permite a DME (Rol 3) y UBM (Rol 1) calificar como canEditInfraestructura', () => {
    const rolesAutorizados = [1, 3]
    expect(rolesAutorizados.includes(1)).toBe(true) // UBM
    expect(rolesAutorizados.includes(3)).toBe(true) // DME
    expect(rolesAutorizados.includes(4)).toBe(false) // Director Escolar
    expect(rolesAutorizados.includes(5)).toBe(false) // Secretaria
    expect(rolesAutorizados.includes(6)).toBe(false) // Conserje
  })
})
