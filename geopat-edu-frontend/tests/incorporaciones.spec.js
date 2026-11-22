import { describe, it, expect } from 'vitest'
import { resolverCatalogoInicial, validarCatalogoIncompleto } from '@/utils/incorporaciones'

describe('incorporaciones.spec.js - Preservación y Preselección Inteligente de Catálogo en Incorporaciones', () => {
  const catalogoMock = [
    { idCatalogo: 1, codigoClasificador: '43110', nombreBien: 'Pupitre Unipersonal Metálico' },
    { idCatalogo: 2, codigoClasificador: '43111', nombreBien: 'Escritorio Administrativo de Dirección' },
    { idCatalogo: 6, codigoClasificador: '48110', nombreBien: 'Computadora de Escritorio Core i7' },
    { idCatalogo: 7, codigoClasificador: '48120', nombreBien: 'Proyector Multimedia Epson' },
    { idCatalogo: 17, codigoClasificador: '48111', nombreBien: 'Computadora Portátil (Laptop)' },
    { idCatalogo: 18, codigoClasificador: '48121', nombreBien: 'Televisor Smart TV 55 Pulgadas' },
    { idCatalogo: 22, codigoClasificador: '45130', nombreBien: 'Kit Educativo de Robótica y Electrónica' }
  ]

  describe('resolverCatalogoInicial', () => {
    it('debe preseleccionar por d.idCatalogo cuando viene especificado y existe en el catálogo', () => {
      const detalle = {
        idDetalleInc: 10,
        idCatalogo: 6,
        nombreBien: 'Computadora donada'
      }

      const res = resolverCatalogoInicial(detalle, catalogoMock)
      expect(res).toBe(6)
    })

    it('debe preseleccionar un ítem nuevo del catálogo ampliado (Laptop ID 17) por idCatalogo', () => {
      const detalle = {
        idDetalleInc: 11,
        idCatalogo: 17,
        nombreBien: 'Laptop Lenovo para laboratorio'
      }

      const res = resolverCatalogoInicial(detalle, catalogoMock)
      expect(res).toBe(17)
    })

    it('debe preseleccionar por coincidencia de nombreBien (case-insensitive y con espacios trim) si no trae idCatalogo', () => {
      const detalle = {
        idDetalleInc: 12,
        idCatalogo: null,
        nombreBien: '   Computadora de Escritorio Core i7   '
      }

      const res = resolverCatalogoInicial(detalle, catalogoMock)
      expect(res).toBe(6)
    })

    it('debe preseleccionar por coincidencia en minúsculas para un ítem nuevo ampliado', () => {
      const detalle = {
        idDetalleInc: 13,
        idCatalogo: null,
        nombreBien: 'computadora portátil (laptop)'
      }

      const res = resolverCatalogoInicial(detalle, catalogoMock)
      expect(res).toBe(17)
    })

    it('debe devolver estrictamente null y NUNCA catalogo[0] (Pupitre) cuando el bien no coincide', () => {
      const detalleGenerico = {
        idDetalleInc: 14,
        idCatalogo: null,
        nombreBien: 'Estante de Melamina Desconocido'
      }

      const res = resolverCatalogoInicial(detalleGenerico, catalogoMock)
      expect(res).toBeNull()
      expect(res).not.toBe(1) // Pupitre
    })

    it('debe devolver null si el idCatalogo proporcionado no existe en el catálogo disponible', () => {
      const detalleInexistente = {
        idDetalleInc: 15,
        idCatalogo: 9999, // Inexistente
        nombreBien: 'Bien con ID obsoleto'
      }

      const res = resolverCatalogoInicial(detalleInexistente, catalogoMock)
      expect(res).toBeNull()
    })

    it('debe manejar detalle nulo o catálogo vacío sin lanzar error', () => {
      expect(resolverCatalogoInicial(null, catalogoMock)).toBeNull()
      expect(resolverCatalogoInicial({ idDetalleInc: 1 }, [])).toBeNull()
      expect(resolverCatalogoInicial({ idDetalleInc: 1 }, null)).toBeNull()
    })
  })

  describe('validarCatalogoIncompleto', () => {
    it('debe retornar true si algún ítem tiene idCatalogo == null, bloqueando la aprobación', () => {
      const catalogaciones = [
        { idDetalleInc: 1, idCatalogo: 6, codigoPatrimonial: '100000000000017' },
        { idDetalleInc: 2, idCatalogo: null, codigoPatrimonial: '100000000000025' }
      ]

      expect(validarCatalogoIncompleto(catalogaciones)).toBe(true)
    })

    it('debe retornar false si todos los ítems tienen su idCatalogo seleccionado', () => {
      const catalogaciones = [
        { idDetalleInc: 1, idCatalogo: 6, codigoPatrimonial: '100000000000017' },
        { idDetalleInc: 2, idCatalogo: 17, codigoPatrimonial: '100000000000025' }
      ]

      expect(validarCatalogoIncompleto(catalogaciones)).toBe(false)
    })

    it('debe retornar false para lista vacía', () => {
      expect(validarCatalogoIncompleto([])).toBe(false)
      expect(validarCatalogoIncompleto(null)).toBe(false)
    })
  })
})
