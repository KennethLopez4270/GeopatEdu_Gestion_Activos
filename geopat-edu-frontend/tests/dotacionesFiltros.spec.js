import { describe, it, expect } from 'vitest'
import {
  filtrarDotaciones,
  extraerSoloFecha,
  obtenerEtapasLineaTiempo,
  formatearOrigenDotacion,
  obtenerBadgeOrigen,
  formatearEstadoDotacion,
  obtenerBadgeFlujoDotacion,
  filtrarAmbientesValidosDespacho
} from '../src/utils/dotacionesFiltros'

describe('dotacionesFiltros - Utilidades puras de filtrado y línea de tiempo', () => {
  const listaMuestra = [
    {
      idSolicitudDotacion: 101,
      idUe: 1,
      idSieInfraestructura: 10,
      nombreColegio: 'Colegio Simón Bolívar',
      nombreBien: 'Pupitre Escolar Bipersonal',
      categoria: 1,
      nombreCategoria: 'Mobiliario Escolar',
      tipoOrigen: 1,
      nombreUsuarioSolicitante: 'Director Roberto Choque',
      descripcionPedido: 'Dotación urgente por incremento de matrícula',
      cantidad: 30,
      cantidadEntregada: 0,
      estadoFlujo: 1,
      fechaSolicitud: '2026-03-01T10:00:00'
    },
    {
      idSolicitudDotacion: 102,
      idUe: 2,
      idSieInfraestructura: 20,
      nombreColegio: 'Colegio Brasil',
      nombreBien: 'Escritorio Metálico',
      categoria: 1,
      nombreCategoria: 'Mobiliario Escolar',
      tipoOrigen: 2,
      nombreUsuarioSolicitante: 'Ing. Carlos DME',
      descripcionPedido: 'Dotación de oficio por plan municipal',
      cantidad: 50,
      cantidadEntregada: 50,
      estadoFlujo: 3,
      fechaSolicitud: '2026-03-05T14:30:00',
      fechaDerivacion: '2026-03-05T14:30:00',
      fechaDictamen: '2026-03-06T09:00:00',
      numeroActaAsignacion: 'ACTA-DOT-2026-0042'
    },
    {
      idSolicitudDotacion: 103,
      idUe: 1,
      idSieInfraestructura: 10,
      nombreColegio: 'Colegio Simón Bolívar',
      nombreBien: 'Computadora Portátil Core i5',
      categoria: 2,
      nombreCategoria: 'Equipamiento Tecnológico',
      tipoOrigen: 1,
      nombreUsuarioSolicitante: 'Director Roberto Choque',
      descripcionPedido: 'Equipos para sala de computación',
      cantidad: 15,
      cantidadEntregada: 0,
      estadoFlujo: 4,
      motivoRechazo: 'Partida presupuestaria no disponible para tecnología',
      fechaSolicitud: '2026-03-10T11:15:00',
      fechaDerivacion: '2026-03-11T08:00:00',
      fechaDictamen: '2026-03-12T16:00:00'
    },
    {
      idSolicitudDotacion: 104,
      idUe: 3,
      idSieInfraestructura: 30,
      nombreColegio: 'Unidad Educativa Copacabana',
      nombreBien: 'Mesa Hexagonal Inicial',
      categoria: 1,
      nombreCategoria: 'Mobiliario Escolar',
      tipoOrigen: 2,
      nombreUsuarioSolicitante: 'Lic. Laura DME',
      descripcionPedido: 'Reposición preventiva de mobiliario',
      cantidad: 20,
      cantidadEntregada: 20,
      estadoFlujo: 5,
      numeroActaAsignacion: 'ACTA-DOT-2026-0099',
      fechaSolicitud: '2026-03-15T09:00:00',
      fechaDerivacion: '2026-03-15T09:30:00',
      fechaDictamen: '2026-03-16T11:00:00',
      fechaRecepcionDirector: '2026-03-17T15:20:00'
    }
  ]

  describe('filtrarDotaciones', () => {
    it('debe retornar todos los registros si no se pasan filtros', () => {
      const res = filtrarDotaciones(listaMuestra)
      expect(res).toHaveLength(4)
    })

    it('debe filtrar por búsqueda libre insensible a mayúsculas/minúsculas', () => {
      const porNro = filtrarDotaciones(listaMuestra, { busqueda: '#dot-102' })
      expect(porNro).toHaveLength(1)
      expect(porNro[0].idSolicitudDotacion).toBe(102)

      const porColegio = filtrarDotaciones(listaMuestra, { busqueda: 'copacabana' })
      expect(porColegio).toHaveLength(1)
      expect(porColegio[0].idSolicitudDotacion).toBe(104)

      const porBien = filtrarDotaciones(listaMuestra, { busqueda: 'pupitre' })
      expect(porBien).toHaveLength(1)
      expect(porBien[0].idSolicitudDotacion).toBe(101)

      const porActa = filtrarDotaciones(listaMuestra, { busqueda: 'ACTA-DOT-2026-0042' })
      expect(porActa).toHaveLength(1)
      expect(porActa[0].idSolicitudDotacion).toBe(102)
    })

    it('debe filtrar por tipo de origen (1: Solicitud Director, 2: De Oficio DME)', () => {
      const directores = filtrarDotaciones(listaMuestra, { tipoOrigen: 1 })
      expect(directores).toHaveLength(2)
      expect(directores.map(d => d.idSolicitudDotacion)).toEqual([101, 103])

      const dme = filtrarDotaciones(listaMuestra, { tipoOrigen: 2 })
      expect(dme).toHaveLength(2)
      expect(dme.map(d => d.idSolicitudDotacion)).toEqual([102, 104])
    })

    it('debe filtrar por bandera soloOficio (pestaña rápida DME)', () => {
      const oficios = filtrarDotaciones(listaMuestra, { soloOficio: true })
      expect(oficios).toHaveLength(2)
      expect(oficios.every(d => d.tipoOrigen === 2)).toBe(true)
    })

    it('debe filtrar por estado del flujo (1 a 5)', () => {
      const solicitados = filtrarDotaciones(listaMuestra, { estadoFlujo: 1 })
      expect(solicitados).toHaveLength(1)
      expect(solicitados[0].idSolicitudDotacion).toBe(101)

      const rechazados = filtrarDotaciones(listaMuestra, { estadoFlujo: 4 })
      expect(rechazados).toHaveLength(1)
      expect(rechazados[0].idSolicitudDotacion).toBe(103)
      expect(rechazados[0].motivoRechazo).toContain('Partida presupuestaria')
    })

    it('debe filtrar por categoría de bien (Categoría 1: Mobiliario)', () => {
      const mobiliario = filtrarDotaciones(listaMuestra, { categoria: 1 })
      expect(mobiliario).toHaveLength(3)
      expect(mobiliario.map(d => d.idSolicitudDotacion)).toEqual([101, 102, 104])

      const tecnologia = filtrarDotaciones(listaMuestra, { categoria: 2 })
      expect(tecnologia).toHaveLength(1)
      expect(tecnologia[0].idSolicitudDotacion).toBe(103)
    })

    it('debe filtrar por rango de fechas (desde / hasta)', () => {
      const entre = filtrarDotaciones(listaMuestra, {
        fechaDesde: '2026-03-04',
        fechaHasta: '2026-03-11'
      })
      expect(entre).toHaveLength(2)
      expect(entre.map(d => d.idSolicitudDotacion)).toEqual([102, 103])
    })

    it('debe combinar múltiples filtros simultáneamente', () => {
      const combinados = filtrarDotaciones(listaMuestra, {
        categoria: 1,
        tipoOrigen: 2,
        estadoFlujo: 5
      })
      expect(combinados).toHaveLength(1)
      expect(combinados[0].idSolicitudDotacion).toBe(104)
    })

    it('debe manejar entradas vacías o nulas de forma segura', () => {
      expect(filtrarDotaciones(null)).toEqual([])
      expect(filtrarDotaciones([])).toEqual([])
      expect(filtrarDotaciones([null, undefined])).toEqual([])
    })
  })

  describe('extraerSoloFecha', () => {
    it('debe extraer YYYY-MM-DD correctamente de cadenas ISO o Date', () => {
      expect(extraerSoloFecha('2026-03-15T09:00:00')).toBe('2026-03-15')
      expect(extraerSoloFecha('2026-11-20')).toBe('2026-11-20')
      expect(extraerSoloFecha(null)).toBeNull()
      expect(extraerSoloFecha('')).toBeNull()
    })
  })

  describe('obtenerEtapasLineaTiempo', () => {
    it('debe estructurar las 5 etapas para una dotación regular en estado Solicitado', () => {
      const etapas = obtenerEtapasLineaTiempo(listaMuestra[0])
      expect(etapas).toHaveLength(5)
      expect(etapas[0].codigo).toBe('SOLICITUD')
      expect(etapas[0].completado).toBe(true)
      expect(etapas[1].codigo).toBe('DERIVACION')
      expect(etapas[1].completado).toBe(false)
      expect(etapas[2].codigo).toBe('DICTAMEN')
      expect(etapas[2].completado).toBe(false)
      expect(etapas[3].codigo).toBe('RECEPCION')
      expect(etapas[3].completado).toBe(false)
      expect(etapas[4].codigo).toBe('VALIDACION_UBM')
      expect(etapas[4].completado).toBe(false)
    })

    it('debe marcar etapa 3 como rechazada para una dotación en estadoFlujo = 4', () => {
      const etapas = obtenerEtapasLineaTiempo(listaMuestra[2])
      const etapaDictamen = etapas.find(e => e.codigo === 'DICTAMEN')
      expect(etapaDictamen.completado).toBe(true)
      expect(etapaDictamen.rechazado).toBe(true)
      expect(etapaDictamen.detalle).toContain('Partida presupuestaria')
      expect(etapas[3].detalle).toContain('No aplica')
      expect(etapas[4].detalle).toContain('No aplica')
    })

    it('debe reflejar origen de oficio en la primera etapa para tipoOrigen = 2', () => {
      const etapas = obtenerEtapasLineaTiempo(listaMuestra[1])
      expect(etapas[0].etiqueta).toBe('Registro de Oficio (DME)')
      expect(etapas[0].responsable).toContain('DME')
    })

    it('debe completar etapas 1 a 4 para una dotación con acta firmada en validación UBM (estadoFlujo = 5)', () => {
      const etapas = obtenerEtapasLineaTiempo(listaMuestra[3])
      expect(etapas.slice(0, 4).every(e => e.completado)).toBe(true)
      expect(etapas[4].completado).toBe(false)
      expect(etapas[4].actual).toBe(true)
      expect(etapas[3].fecha).toBe('2026-03-17T15:20:00')
      expect(etapas[3].detalle).toContain('ACTA-DOT-2026-0099')
    })

    it('debe completar todas las 5 etapas para una dotación concluida y consolidada por UBM (estadoFlujo = 7)', () => {
      const dotacionConsolidada = {
        ...listaMuestra[3],
        idSolicitudDotacion: 108,
        estadoFlujo: 7,
        fechaDictamen: '2026-03-18T16:00:00'
      }
      const etapas = obtenerEtapasLineaTiempo(dotacionConsolidada)
      expect(etapas).toHaveLength(5)
      expect(etapas.every(e => e.completado)).toBe(true)
      expect(etapas[4].etiqueta).toContain('Concluida y Consolidada')
    })

    it('debe reflejar estado observado en etapa 4 cuando estadoFlujo = 6', () => {
      const dotacionObservada = {
        ...listaMuestra[3],
        idSolicitudDotacion: 109,
        estadoFlujo: 6,
        motivoDictamen: 'Firma ilegible en el sello del director'
      }
      const etapas = obtenerEtapasLineaTiempo(dotacionObservada)
      expect(etapas[3].observado).toBe(true)
      expect(etapas[3].etiqueta).toContain('Observada')
      expect(etapas[3].detalle).toContain('Firma ilegible')
    })

    it('debe retornar arreglo vacío para entrada nula', () => {
      expect(obtenerEtapasLineaTiempo(null)).toEqual([])
    })

    it('debe mostrar "Sin director titular asignado" en la etapa de recepción cuando usuarioDirector es null', () => {
      const dotacionAcefala = {
        idSolicitudDotacion: 105,
        idUe: 5,
        tipoOrigen: 2,
        usuarioDirector: null,
        estadoFlujo: 2,
        fechaSolicitud: '2026-03-20T10:00:00'
      }
      const etapas = obtenerEtapasLineaTiempo(dotacionAcefala)
      const etapaRecepcion = etapas.find(e => e.codigo === 'RECEPCION')
      expect(etapaRecepcion.responsable).toBe('Sin director titular asignado')
      expect(etapaRecepcion.detalle).toContain('sin director titular asignado')
    })
  })

  describe('formatearOrigenDotacion y obtenerBadgeOrigen', () => {
    it('debe formatear los nombres de origen correctamente', () => {
      expect(formatearOrigenDotacion(1)).toBe('Solicitud del Director')
      expect(formatearOrigenDotacion(2)).toBe('De Oficio (DME)')
      expect(formatearOrigenDotacion(null)).toBe('Solicitud')
    })

    it('debe retornar estilos adecuados para cada tipo de origen', () => {
      expect(obtenerBadgeOrigen(2)).toContain('purple')
      expect(obtenerBadgeOrigen(1)).toContain('blue')
    })
  })

  describe('formatearEstadoDotacion y obtenerBadgeFlujoDotacion', () => {
    it('debe formatear los 7 estados de flujo de forma precisa', () => {
      expect(formatearEstadoDotacion(1)).toBe('Solicitado por Dirección')
      expect(formatearEstadoDotacion(2)).toBe('Derivado a UBM por DME')
      expect(formatearEstadoDotacion(3)).toBe('Despachado / Pendiente Firma')
      expect(formatearEstadoDotacion(4)).toBe('Rechazado por UBM')
      expect(formatearEstadoDotacion(5)).toBe('Acta Firmada en Validación UBM')
      expect(formatearEstadoDotacion(6)).toBe('Acta Observada por UBM')
      expect(formatearEstadoDotacion(7)).toBe('Concluida / Consolidada por UBM')
      expect(formatearEstadoDotacion(99)).toBe('En trámite')
    })

    it('debe devolver clases CSS de badges para los 7 estados', () => {
      expect(obtenerBadgeFlujoDotacion(5)).toContain('amber')
      expect(obtenerBadgeFlujoDotacion(6)).toContain('orange')
      expect(obtenerBadgeFlujoDotacion(7)).toContain('emerald')
    })
  })

  describe('filtrarAmbientesValidosDespacho', () => {
    const catalogoAmbientesPrueba = [
      {
        idAmbiente: 1,
        nombreAmbiente: 'Dirección Secundaria',
        tipoUso: 1, // Exclusivo
        idSieInfraestructura: 1,
        idUe: 1
      },
      {
        idAmbiente: 2,
        nombreAmbiente: 'Aula 101 - Multiuso Copacabana',
        tipoUso: 2, // Compartido
        idSieInfraestructura: 1,
        idUe: null
      },
      {
        idAmbiente: 6,
        nombreAmbiente: 'Dirección Primaria',
        tipoUso: 1, // Exclusivo
        idSieInfraestructura: 1,
        idUe: 2
      },
      {
        idAmbiente: 20,
        nombreAmbiente: 'Aula Exclusiva Edificio 3',
        tipoUso: 1, // Exclusivo
        idSieInfraestructura: 3,
        idUe: 6
      },
      {
        idAmbiente: 21,
        nombreAmbiente: 'Laboratorio Compartido Edificio 3',
        tipoUso: 2, // Compartido
        idSieInfraestructura: 3,
        idUe: null
      }
    ]

    it('debe retornar array vacío si la lista de ambientes es nula o vacía', () => {
      expect(filtrarAmbientesValidosDespacho(null, 1, 1)).toEqual([])
      expect(filtrarAmbientesValidosDespacho([], 1, 1)).toEqual([])
    })

    it('debe descartar ambientes que pertenecen a otro edificio (idSieInfraestructura distinto)', () => {
      // U.E. 6 pertenece al Edificio 3: los ambientes del Edificio 1 no deben aparecer
      const res = filtrarAmbientesValidosDespacho(catalogoAmbientesPrueba, 6, 3)
      expect(res.some(a => a.idAmbiente === 1)).toBe(false)
      expect(res.some(a => a.idAmbiente === 2)).toBe(false)
      expect(res.some(a => a.idAmbiente === 6)).toBe(false)
      expect(res.every(a => a.idSieInfraestructura === 3)).toBe(true)
    })

    it('debe descartar ambientes exclusivos de otra U.E. del mismo edificio', () => {
      // Para U.E. 1 en Edificio 1: el ambiente 6 (exclusivo de U.E. 2) debe ser descartado
      const res = filtrarAmbientesValidosDespacho(catalogoAmbientesPrueba, 1, 1)
      expect(res.some(a => a.idAmbiente === 6)).toBe(false)
    })

    it('debe incluir ambientes exclusivos de la misma U.E. y asignar etiqueta "(Exclusivo)"', () => {
      const res = filtrarAmbientesValidosDespacho(catalogoAmbientesPrueba, 1, 1)
      const amb1 = res.find(a => a.idAmbiente === 1)
      expect(amb1).toBeDefined()
      expect(amb1.etiquetaTipo).toBe('(Exclusivo)')
      expect(amb1.esCompartido).toBe(false)
    })

    it('debe incluir ambientes compartidos del mismo edificio y asignar etiqueta "(Compartido - Edificio)"', () => {
      const res = filtrarAmbientesValidosDespacho(catalogoAmbientesPrueba, 1, 1)
      const amb2 = res.find(a => a.idAmbiente === 2)
      expect(amb2).toBeDefined()
      expect(amb2.etiquetaTipo).toBe('(Compartido - Edificio)')
      expect(amb2.esCompartido).toBe(true)

      // También para U.E. 2 en el mismo Edificio 1 debe estar disponible el compartido 2
      const resUe2 = filtrarAmbientesValidosDespacho(catalogoAmbientesPrueba, 2, 1)
      expect(resUe2.some(a => a.idAmbiente === 2)).toBe(true)
    })

    it('debe retornar lista vacía si la infraestructura de la U.E. no tiene ningún ambiente registrado', () => {
      // Edificio 99 sin ambientes
      const res = filtrarAmbientesValidosDespacho(catalogoAmbientesPrueba, 88, 99)
      expect(res).toEqual([])
    })
  })
})
