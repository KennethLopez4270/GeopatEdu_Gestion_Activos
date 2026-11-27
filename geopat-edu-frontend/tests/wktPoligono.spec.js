import { describe, it, expect } from 'vitest'
import {
  parsearWktAPuntos,
  serializarPuntosAWkt,
  calcularCentroide,
  esWktDentroDeLimite,
  MAX_WKT_POLIGONO_LENGTH,
  COORDENADAS_DEFECTO_LA_PAZ
} from '@/utils/wktPoligono'

describe('wktPoligono.spec.js - Parseo y Serialización de Geometrías PostGIS WKT', () => {
  const wktLaPazReal = 'POLYGON((-68.135000 -16.502000, -68.134000 -16.502000, -68.134000 -16.503000, -68.135000 -16.503000, -68.135000 -16.502000))'

  describe('parsearWktAPuntos', () => {
    it('parsea un WKT real de La Paz a vértices únicos eliminando el punto de cierre repetido', () => {
      const vertices = parsearWktAPuntos(wktLaPazReal)
      expect(vertices).toHaveLength(4) // 5 pares en WKT pero el último cierra el anillo -> 4 únicos
      expect(vertices[0]).toEqual({ lat: -16.502, lng: -68.135 })
      expect(vertices[1]).toEqual({ lat: -16.502, lng: -68.134 })
      expect(vertices[2]).toEqual({ lat: -16.503, lng: -68.134 })
      expect(vertices[3]).toEqual({ lat: -16.503, lng: -68.135 })
    })

    it('soporta espacios arbitrarios y formatos con minúsculas', () => {
      const wktEspaciado = '  polygon ( ( -68.120000   -16.495000 ,  -68.118000  -16.495000 , -68.118000 -16.496500, -68.120000 -16.495000 ) )  '
      const vertices = parsearWktAPuntos(wktEspaciado)
      expect(vertices).toHaveLength(3) // 4 pares con cierre repetido -> 3 vértices
      expect(vertices[0]).toEqual({ lat: -16.495, lng: -68.12 })
    })

    it('retorna array vacío ante entradas nulas, vacías o malformadas', () => {
      expect(parsearWktAPuntos(null)).toEqual([])
      expect(parsearWktAPuntos(undefined)).toEqual([])
      expect(parsearWktAPuntos('')).toEqual([])
      expect(parsearWktAPuntos('NO_ES_UN_WKT')).toEqual([])
      expect(parsearWktAPuntos('POINT(-68.12 -16.49)')).toEqual([])
    })
  })

  describe('serializarPuntosAWkt', () => {
    it('serializa un array de puntos a WKT respetando orden (lon lat) y cerrando el polígono', () => {
      const puntos = [
        { lat: -16.502, lng: -68.135 },
        { lat: -16.502, lng: -68.134 },
        { lat: -16.503, lng: -68.134 },
        { lat: -16.503, lng: -68.135 }
      ]

      const wkt = serializarPuntosAWkt(puntos)
      expect(wkt).toBe('POLYGON((-68.13500 -16.50200, -68.13400 -16.50200, -68.13400 -16.50300, -68.13500 -16.50300, -68.13500 -16.50200))')
    })

    it('soporta arrays de arrays [[lat, lng], ...]', () => {
      const puntosArray = [
        [-16.502, -68.135],
        [-16.502, -68.134],
        [-16.503, -68.134]
      ]

      const wkt = serializarPuntosAWkt(puntosArray)
      expect(wkt).toBe('POLYGON((-68.13500 -16.50200, -68.13400 -16.50200, -68.13400 -16.50300, -68.13500 -16.50200))')
    })

    it('retorna null si tiene menos de 3 vértices o entrada inválida', () => {
      expect(serializarPuntosAWkt([])).toBeNull()
      expect(serializarPuntosAWkt([{ lat: -16.5, lng: -68.1 }])).toBeNull()
      expect(serializarPuntosAWkt([{ lat: -16.5, lng: -68.1 }, { lat: -16.6, lng: -68.2 }])).toBeNull()
      expect(serializarPuntosAWkt(null)).toBeNull()
    })
  })

  describe('Round-trip y manipulación de geometría', () => {
    it('permite ciclo completo: parsear -> agregar/mover punto -> serializar a WKT válido', () => {
      const verticesIniciales = parsearWktAPuntos(wktLaPazReal)
      expect(verticesIniciales).toHaveLength(4)

      // Simular arrastre o ajuste de un vértice (ej. esquina suroeste)
      verticesIniciales[3].lat = -16.5035
      verticesIniciales[3].lng = -68.1355

      // Agregar un 5to vértice
      verticesIniciales.push({ lat: -16.5025, lng: -68.1360 })

      const nuevoWkt = serializarPuntosAWkt(verticesIniciales)
      expect(nuevoWkt).toContain('POLYGON((')
      expect(nuevoWkt.endsWith('-68.13500 -16.50200))')).toBe(true) // Cierra con el primer punto

      // Volver a parsear el nuevo WKT generado
      const reparsed = parsearWktAPuntos(nuevoWkt)
      expect(reparsed).toHaveLength(5)
      expect(reparsed[3]).toEqual({ lat: -16.5035, lng: -68.1355 })
      expect(reparsed[4]).toEqual({ lat: -16.5025, lng: -68.136 })
    })
  })

  describe('calcularCentroide', () => {
    it('calcula el centro promedio de los vértices', () => {
      const puntos = [
        { lat: -16.5, lng: -68.1 },
        { lat: -16.5, lng: -68.3 },
        { lat: -16.7, lng: -68.2 }
      ]
      const centro = calcularCentroide(puntos)
      expect(centro.lat).toBeCloseTo(-16.5667, 3)
      expect(centro.lng).toBeCloseTo(-68.2, 3)
    })

    it('retorna centroide por defecto de La Paz ante entrada vacía', () => {
      const centro = calcularCentroide([])
      expect(centro).toEqual(COORDENADAS_DEFECTO_LA_PAZ)
    })
  })

  describe('esWktDentroDeLimite (límite BD varchar(255))', () => {
    it('acepta polígonos de hasta 255 caracteres y rechaza los que exceden el límite', () => {
      expect(MAX_WKT_POLIGONO_LENGTH).toBe(255)
      const poligonoNormal = serializarPuntosAWkt([
        { lat: -16.502, lng: -68.135 },
        { lat: -16.502, lng: -68.134 },
        { lat: -16.503, lng: -68.134 },
        { lat: -16.503, lng: -68.135 }
      ])
      expect(esWktDentroDeLimite(poligonoNormal)).toBe(true)

      // 14 vértices a 5 decimales supera los 255 caracteres
      const muchosPuntos = Array.from({ length: 14 }, (_, i) => ({
        lat: -16.5 - i * 0.0001,
        lng: -68.13 - i * 0.0001
      }))
      const wktLargo = serializarPuntosAWkt(muchosPuntos)
      expect(wktLargo.length).toBeGreaterThan(255)
      expect(esWktDentroDeLimite(wktLargo)).toBe(false)
    })
  })
})
