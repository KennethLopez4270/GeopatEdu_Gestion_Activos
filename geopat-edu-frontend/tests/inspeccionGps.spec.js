import { describe, it, expect, vi } from 'vitest'

// Funciones lógicas extraídas de InspeccionGpsView.vue para prueba unitaria
function parseWktPolygon(wkt) {
  if (!wkt || typeof wkt !== 'string') return []
  const matches = wkt.match(/\(\((.*?)\)\)/)
  if (!matches || !matches[1]) return []
  const pairs = matches[1].split(',')
  const latlngs = []
  for (const pair of pairs) {
    const parts = pair.trim().split(/\s+/)
    if (parts.length >= 2) {
      const p0 = parseFloat(parts[0])
      const p1 = parseFloat(parts[1])
      if (!isNaN(p0) && !isNaN(p1)) {
        const lng = Math.abs(p0) > Math.abs(p1) ? p0 : p1
        const lat = Math.abs(p0) > Math.abs(p1) ? p1 : p0
        latlngs.push([lat, lng])
      }
    }
  }
  return latlngs
}

function calcularCentroide(coords) {
  if (!coords || coords.length === 0) return { lat: -16.4955, lng: -68.1190 }
  let sumLat = 0
  let sumLng = 0
  coords.forEach(([lat, lng]) => {
    sumLat += lat
    sumLng += lng
  })
  return {
    lat: sumLat / coords.length,
    lng: sumLng / coords.length
  }
}

function validarPuntoEnGeocerca(lat, lng, centro, radioToleranciaMetros = 80.0) {
  const dLat = (lat - centro.lat) * 111320
  const dLng = (lng - centro.lng) * 111320 * Math.cos(lat * Math.PI / 180)
  const dist = Math.sqrt(dLat * dLat + dLng * dLng)
  return {
    distanciaMetros: dist,
    dentroDelPerimetro: dist <= radioToleranciaMetros
  }
}

function intentarGuardarInspeccion(dentroDelPerimetro, alertCallback) {
  if (!dentroDelPerimetro) {
    alertCallback('Operación bloqueada. Debe encontrarse dentro de la geocerca perimetral para registrar la auditoría in situ.')
    return false
  }
  return true // Procede al guardado
}

describe('InspeccionGpsView - Lógica de Geocercas y Bloqueo sin GPS', () => {
  const wktPoligono = 'POLYGON((-68.135 -16.495, -68.130 -16.495, -68.130 -16.500, -68.135 -16.500, -68.135 -16.495))'

  it('debe parsear correctamente una definición WKT POLYGON a pares [lat, lng]', () => {
    const coords = parseWktPolygon(wktPoligono)
    expect(coords.length).toBe(5)
    expect(coords[0][0]).toBeCloseTo(-16.495)
    expect(coords[0][1]).toBeCloseTo(-68.135)
  })

  it('debe calcular el centroide geográfico del predio escolar', () => {
    const coords = parseWktPolygon(wktPoligono)
    const centro = calcularCentroide(coords)

    expect(centro.lat).toBeCloseTo(-16.4975, 2)
    expect(centro.lng).toBeCloseTo(-68.133, 2)
  })

  it('debe validar como DENTRO del perímetro una coordenada próxima al centroide (< 80 m)', () => {
    const coords = parseWktPolygon(wktPoligono)
    const centro = calcularCentroide(coords)

    // Coordenada a ~15 metros del centroide
    const latIn = centro.lat + 0.0001
    const lngIn = centro.lng + 0.0001
    const res = validarPuntoEnGeocerca(latIn, lngIn, centro)

    expect(res.dentroDelPerimetro).toBe(true)
    expect(res.distanciaMetros).toBeLessThan(80.0)
  })

  it('debe validar como FUERA del perímetro (Bloqueo Satelital) una coordenada lejana (> 80 m)', () => {
    const coords = parseWktPolygon(wktPoligono)
    const centro = calcularCentroide(coords)

    // Coordenada desplazada 10 km al sur
    const latOut = -16.6000
    const lngOut = -68.1325
    const res = validarPuntoEnGeocerca(latOut, lngOut, centro)

    expect(res.dentroDelPerimetro).toBe(false)
    expect(res.distanciaMetros).toBeGreaterThan(1000)
  })

  it('debe BLOQUEAR la confirmación de la auditoría si el inspector está fuera del perímetro', () => {
    const alertMock = vi.fn()
    const dentro = false

    const guardadoExitoso = intentarGuardarInspeccion(dentro, alertMock)

    expect(guardadoExitoso).toBe(false)
    expect(alertMock).toHaveBeenCalledWith(
      expect.stringContaining('Operación bloqueada. Debe encontrarse dentro de la geocerca perimetral')
    )
  })

  it('debe AUTORIZAR la confirmación de la auditoría cuando el inspector está dentro del perímetro', () => {
    const alertMock = vi.fn()
    const dentro = true

    const guardadoExitoso = intentarGuardarInspeccion(dentro, alertMock)

    expect(guardadoExitoso).toBe(true)
    expect(alertMock).not.toHaveBeenCalled()
  })
})
