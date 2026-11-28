import { describe, it, expect } from 'vitest'
import {
  ALCANCES,
  LABELS_ALCANCE,
  determinarAlcancesPermitidos,
  determinarAlcanceRelevo,
  filtrarActivosPorAlcance
} from '@/utils/alcanceRules'

describe('alcanceRules.spec.js - Reglas de Negocio de Responsable de lo Compartido y Alcances', () => {
  describe('determinarAlcancesPermitidos', () => {
    it('no bloquea la emisión de la Declaración Jurada por trámites de relevo de custodia', () => {
      const opciones = determinarAlcancesPermitidos(true, [])
      expect(opciones).toHaveLength(3)
      expect(opciones.every(op => op.permitido)).toBe(true)
    })

    it('restringe Alcance 2 (Compartidos) y Alcance 3 (Completa) para una U.E. NO responsable', () => {
      const opciones = determinarAlcancesPermitidos(false, [])
      expect(opciones[0].codigo).toBe(ALCANCES.SOLO_EXCLUSIVOS)
      expect(opciones[0].permitido).toBe(true)

      expect(opciones[1].codigo).toBe(ALCANCES.SOLO_COMPARTIDOS)
      expect(opciones[1].permitido).toBe(false)
      expect(opciones[1].motivoBloqueo).toContain('responsable de lo compartido')

      expect(opciones[2].codigo).toBe(ALCANCES.COMPLETA)
      expect(opciones[2].permitido).toBe(false)
      expect(opciones[2].motivoBloqueo).toContain('responsable de lo compartido')
    })

    it('permite los tres alcances a una U.E. responsable sin declaraciones previas', () => {
      const opciones = determinarAlcancesPermitidos(true, [])
      expect(opciones.every(op => op.permitido)).toBe(true)
    })

    it('bloquea todos los alcances si ya existe un Acta Completa (Alcance 3) para esa gestión', () => {
      const declaraciones = [
        { idDeclaracion: 1, tipoAlcance: ALCANCES.COMPLETA, estadoDeclaracion: 1 }
      ]
      const opciones = determinarAlcancesPermitidos(true, declaraciones)
      opciones.forEach(op => {
        expect(op.permitido).toBe(false)
        expect(op.motivoBloqueo).toContain('Acta Completa (Alcance 3)')
      })
    })

    it('bloquea Alcance 3 (Completa) y Alcance 1 (Exclusivos) si ya emitió Alcance 1', () => {
      const declaraciones = [
        { idDeclaracion: 1, tipoAlcance: ALCANCES.SOLO_EXCLUSIVOS, estadoDeclaracion: 1 }
      ]
      const opciones = determinarAlcancesPermitidos(true, declaraciones)
      expect(opciones[0].permitido).toBe(false)
      expect(opciones[0].motivoBloqueo).toContain('Ya emitió acta de bienes exclusivos')

      expect(opciones[1].permitido).toBe(true)

      expect(opciones[2].permitido).toBe(false)
      expect(opciones[2].motivoBloqueo).toContain('Ya cuenta con actas parciales emitidas')
    })

    it('bloquea Alcance 2 si ya emitió Alcance 2, permitiendo Alcance 1 si aún no lo emitió', () => {
      const declaraciones = [
        { idDeclaracion: 1, tipoAlcance: ALCANCES.SOLO_COMPARTIDOS, estadoDeclaracion: 4 }
      ]
      const opciones = determinarAlcancesPermitidos(true, declaraciones)
      expect(opciones[0].permitido).toBe(true)

      expect(opciones[1].permitido).toBe(false)
      expect(opciones[1].motivoBloqueo).toContain('Ya emitió acta de bienes compartidos')

      expect(opciones[2].permitido).toBe(false)
      expect(opciones[2].motivoBloqueo).toContain('Ya cuenta con actas parciales emitidas')
    })

    it('ignora declaraciones anuladas o devueltas en la evaluación de conflictos', () => {
      const declaraciones = [
        { idDeclaracion: 1, tipoAlcance: ALCANCES.COMPLETA, estadoDeclaracion: 5 }, // Devuelta / Observada
        { idDeclaracion: 2, tipoAlcance: ALCANCES.SOLO_EXCLUSIVOS, estado: 'ANULADA' }
      ]
      const opciones = determinarAlcancesPermitidos(true, declaraciones)
      expect(opciones.every(op => op.permitido)).toBe(true)
    })
  })

  describe('determinarAlcanceRelevo', () => {
    it('asigna Alcance 3 (Completa) para una U.E. responsable de lo compartido', () => {
      const res = determinarAlcanceRelevo(true)
      expect(res.codigo).toBe(ALCANCES.COMPLETA)
      expect(res.label).toContain('Completa')
    })

    it('asigna Alcance 1 (Solo Exclusivos) para una U.E. no responsable', () => {
      const res = determinarAlcanceRelevo(false)
      expect(res.codigo).toBe(ALCANCES.SOLO_EXCLUSIVOS)
      expect(res.label).toContain('Solo Bienes Exclusivos')
    })
  })

  describe('filtrarActivosPorAlcance', () => {
    const bienes = [
      { idActivo: 1, nombreBien: 'Pupitre Turno Mañana', tipoUsoAmbiente: 1 },
      { idActivo: 2, nombreBien: 'Proyector Sala Audiovisual', esCompartido: true },
      { idActivo: 3, nombreBien: 'Pizarra Laboratorio Quimica', ambiente: { tipoUso: 2 } }
    ]

    it('filtra solo bienes exclusivos con Alcance 1', () => {
      const resultado = filtrarActivosPorAlcance(bienes, ALCANCES.SOLO_EXCLUSIVOS)
      expect(resultado).toHaveLength(1)
      expect(resultado[0].idActivo).toBe(1)
    })

    it('filtra solo bienes compartidos con Alcance 2', () => {
      const resultado = filtrarActivosPorAlcance(bienes, ALCANCES.SOLO_COMPARTIDOS)
      expect(resultado).toHaveLength(2)
      expect(resultado.map(b => b.idActivo)).toEqual([2, 3])
    })

    it('devuelve todos los bienes con Alcance 3', () => {
      const resultado = filtrarActivosPorAlcance(bienes, ALCANCES.COMPLETA)
      expect(resultado).toHaveLength(3)
    })

    it('partición estricta por usuarioCustodio: Mañana (ue_responsable) NO absorbe bienes de Tarde en Alcance 2/3 y Tarde incluye sus bienes en aula compartida dentro de Alcance 1', () => {
      const padronEdificio = [
        // 2 bienes exclusivos en Dirección Mañana (custodio 9001)
        { idActivo: 1, nombreBien: 'Escritorio Dir 1', tipoUsoAmbiente: 1, esAmbienteCompartido: false, usuarioCustodio: 9001 },
        { idActivo: 2, nombreBien: 'Escritorio Dir 2', tipoUsoAmbiente: 1, esAmbienteCompartido: false, usuarioCustodio: 9001 },
        // 3 bienes en Aula 101 compartida (custodio 9001 - Mañana)
        { idActivo: 3, nombreBien: 'Pupitre M1', tipoUsoAmbiente: 2, esAmbienteCompartido: true, usuarioCustodio: 9001 },
        { idActivo: 4, nombreBien: 'Pupitre M2', tipoUsoAmbiente: 2, esAmbienteCompartido: true, usuarioCustodio: 9001 },
        { idActivo: 5, nombreBien: 'Pupitre M3', tipoUsoAmbiente: 2, esAmbienteCompartido: true, usuarioCustodio: 9001 },
        // 2 bienes en Aula 101 compartida (custodio 9002 - Tarde)
        { idActivo: 6, nombreBien: 'Pupitre T1', tipoUsoAmbiente: 2, esAmbienteCompartido: true, usuarioCustodio: 9002 },
        { idActivo: 7, nombreBien: 'Pupitre T2', tipoUsoAmbiente: 2, esAmbienteCompartido: true, usuarioCustodio: 9002 }
      ]

      const ctxManana = { esUeResponsable: true, idDirectorTitular: 9001, idsOtrosDirectores: [9002] }
      const ctxTarde = { esUeResponsable: false, idDirectorTitular: 9002, idsOtrosDirectores: [9001] }

      const mananaA1 = filtrarActivosPorAlcance(padronEdificio, ALCANCES.SOLO_EXCLUSIVOS, ctxManana)
      const mananaA2 = filtrarActivosPorAlcance(padronEdificio, ALCANCES.SOLO_COMPARTIDOS, ctxManana)
      const mananaA3 = filtrarActivosPorAlcance(padronEdificio, ALCANCES.COMPLETA, ctxManana)
      const tardeA1 = filtrarActivosPorAlcance(padronEdificio, ALCANCES.SOLO_EXCLUSIVOS, ctxTarde)

      expect(mananaA1.map(a => a.idActivo)).toEqual([1, 2])
      expect(mananaA2.map(a => a.idActivo)).toEqual([3, 4, 5])
      expect(mananaA3.map(a => a.idActivo)).toEqual([1, 2, 3, 4, 5])
      expect(tardeA1.map(a => a.idActivo)).toEqual([6, 7])
    })
  })
})
