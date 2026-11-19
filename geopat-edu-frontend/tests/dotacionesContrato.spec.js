import { describe, it, expect } from 'vitest'
import {
  construirPayloadDotacionOficio,
  construirPayloadSolicitudDotacion
} from '../src/utils/dotacionesPayload'

describe('Contrato de Dotaciones - Alineación con SolicitudDotacionCreateDTO', () => {
  it('construirPayloadDotacionOficio genera las propiedades exactas requeridas por el backend', () => {
    const form = {
      idUe: 1,
      idCatalogo: 2,
      cantidadSolicitada: 50,
      justificativo: 'Dotación planificada por DME para cobertura de déficit'
    }
    const idUsuarioDme = 3

    const payload = construirPayloadDotacionOficio(form, idUsuarioDme)

    // Debe contener nombres exactos del backend SolicitudDotacionCreateDTO
    expect(payload).toHaveProperty('cantidad', 50)
    expect(payload).toHaveProperty('descripcionPedido', 'Dotación planificada por DME para cobertura de déficit')
    expect(payload).toHaveProperty('idUe', 1)
    expect(payload).toHaveProperty('idCatalogo', 2)
    expect(payload).toHaveProperty('usuarioDirector', 3)
    expect(payload).toHaveProperty('usuarioSolicitante', 3)

    // No debe usar nombres discordantes que causaban cantidad null en backend
    expect(payload).not.toHaveProperty('cantidadSolicitada')
    expect(payload).not.toHaveProperty('justificativo')
  })

  it('construirPayloadDotacionOficio procesa cantidad 50 correctamente sin quedar en null ni 0', () => {
    const form = {
      idUe: 5,
      idCatalogo: 10,
      cantidadSolicitada: '50', // entrada como string de input
      justificativo: '  Necesidad urgente  '
    }
    const payload = construirPayloadDotacionOficio(form, 2)

    expect(payload.cantidad).toBe(50)
    expect(payload.descripcionPedido).toBe('Necesidad urgente')
    expect(payload.usuarioSolicitante).toBe(2)
  })

  it('construirPayloadSolicitudDotacion alinea nombres para la solicitud del Director', () => {
    const form = {
      idCatalogo: 4,
      cantidadSolicitada: 30,
      justificativo: 'Requerimiento de pupitres de primaria'
    }
    const idUe = 10
    const idDirector = 4

    const payload = construirPayloadSolicitudDotacion(form, idUe, idDirector)

    expect(payload.idUe).toBe(10)
    expect(payload.idCatalogo).toBe(4)
    expect(payload.cantidad).toBe(30)
    expect(payload.descripcionPedido).toBe('Requerimiento de pupitres de primaria')
    expect(payload.usuarioDirector).toBe(4)
    expect(payload.usuarioSolicitante).toBe(4)
  })
})
