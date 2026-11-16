import { describe, it, expect } from 'vitest'
import {
  calcularBalance,
  calcularEstadoSemaforo,
  formatearBalance,
  obtenerEtiquetaSemaforo,
  obtenerClaseBadgeSemaforo,
  obtenerClaseBalance
} from '../src/utils/deficitMobiliario'

describe('Utilidades de Déficit y Semáforo de Mobiliario (HU-14)', () => {
  it('debe calcular balance negativo y clasificar Déficit Crítico para predios escolares con faltante de mobiliario', () => {
    // Caso real Copacabana: 420 matricula maxima, 9 mobiliario operativo
    const edCopacabana = {
      idSieInfraestructura: 1,
      codigoSieInfraestructura: '80730099',
      nombreEdificio: 'Módulo Educativo Copacabana',
      matriculaMaximaTurno: 420,
      totalMobiliarioOperativo: 9,
      diferenciaDeficitSuperavit: -411,
      estadoSemaforo: 'DEFICIT_CRITICO'
    }

    expect(calcularBalance(edCopacabana)).toBe(-411)
    expect(formatearBalance(edCopacabana)).toBe('-411')
    expect(calcularEstadoSemaforo(edCopacabana)).toBe('DEFICIT_CRITICO')
    expect(obtenerEtiquetaSemaforo(edCopacabana)).toBe('Déficit Crítico')
    expect(obtenerClaseBadgeSemaforo(edCopacabana)).toBe('gp-badge-danger')
    expect(obtenerClaseBalance(edCopacabana)).toContain('bg-rose-50')
  })

  it('debe calcular correctamente la diferencia cuando el backend no envía diferenciaDeficitSuperavit (fallback dinámico)', () => {
    // Caso real Simón Bolívar sin campos calculados
    const edSimonBolivar = {
      idSieInfraestructura: 2,
      nombreEdificio: 'Complejo Escolar Simón Bolívar',
      matriculaMaximaTurno: 510,
      totalMobiliarioOperativo: 6
    }

    expect(calcularBalance(edSimonBolivar)).toBe(-504)
    expect(formatearBalance(edSimonBolivar)).toBe('-504')
    expect(calcularEstadoSemaforo(edSimonBolivar)).toBe('DEFICIT_CRITICO')
    expect(obtenerEtiquetaSemaforo(edSimonBolivar)).toBe('Déficit Crítico')
    expect(obtenerClaseBadgeSemaforo(edSimonBolivar)).toBe('gp-badge-danger')
  })

  it('debe clasificar como Equilibrado cuando el balance está entre 0 y 20 unidades', () => {
    const edEquilibrado = {
      matriculaMaximaTurno: 400,
      totalMobiliarioOperativo: 410,
      diferenciaDeficitSuperavit: 10,
      estadoSemaforo: 'EQUILIBRADO'
    }

    expect(calcularBalance(edEquilibrado)).toBe(10)
    expect(formatearBalance(edEquilibrado)).toBe('+10')
    expect(calcularEstadoSemaforo(edEquilibrado)).toBe('EQUILIBRADO')
    expect(obtenerEtiquetaSemaforo(edEquilibrado)).toBe('Equilibrado')
    expect(obtenerClaseBadgeSemaforo(edEquilibrado)).toBe('gp-badge-warning')
    expect(obtenerClaseBalance(edEquilibrado)).toContain('bg-amber-50')
  })

  it('debe clasificar como Superávit cuando el balance supera 20 unidades sobre la matrícula', () => {
    const edSuperavit = {
      matriculaMaximaTurno: 300,
      totalMobiliarioOperativo: 335,
      diferenciaDeficitSuperavit: 35,
      estadoSemaforo: 'SUPERAVIT'
    }

    expect(calcularBalance(edSuperavit)).toBe(35)
    expect(formatearBalance(edSuperavit)).toBe('+35')
    expect(calcularEstadoSemaforo(edSuperavit)).toBe('SUPERAVIT')
    expect(obtenerEtiquetaSemaforo(edSuperavit)).toBe('Superávit')
    expect(obtenerClaseBadgeSemaforo(edSuperavit)).toBe('gp-badge-success')
    expect(obtenerClaseBalance(edSuperavit)).toContain('bg-emerald-50')
  })

  it('NO debe evaluar a Superávit por defecto cuando los datos vienen incompletos, nulos o con balance indefinido', () => {
    const edCorrupto = {
      matriculaMaximaTurno: 420,
      totalMobiliarioOperativo: 9,
      balance: undefined
    }

    // Nunca debe decir Superávit si los pupitres (9) son menores que la matrícula (420)
    expect(calcularBalance(edCorrupto)).toBe(-411)
    expect(calcularEstadoSemaforo(edCorrupto)).toBe('DEFICIT_CRITICO')
    expect(obtenerEtiquetaSemaforo(edCorrupto)).toBe('Déficit Crítico')
    expect(obtenerClaseBadgeSemaforo(edCorrupto)).not.toBe('gp-badge-success')
  })
})
