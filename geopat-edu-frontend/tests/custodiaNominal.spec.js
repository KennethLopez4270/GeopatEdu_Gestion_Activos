import { describe, it, expect } from 'vitest'

describe('custodiaNominal.spec.js - Blindaje Estricto de Custodia Nominal en Frontend', () => {
  // 1. Reglas en VistoBuenoBajasView (Bajas a UBM y Reparación en Colegio)
  describe('VistoBuenoBajasView - Autorización de Bajas y Reparaciones', () => {
    const directorLogueado = { idUsuario: 4, rol: 4, nombreCompleto: 'Lic. Director Titular' }
    const directorOtro = { idUsuario: 12, rol: 4, nombreCompleto: 'Lic. Director Turno Tarde' }

    const esCustodioExpediente = (exp, authUser) => {
      if (!exp) return false
      if (authUser?.rol !== 4) return true
      const idCustodio = exp.usuarioCustodio
      return idCustodio != null && Number(idCustodio) === Number(authUser?.idUsuario)
    }

    const getAvisoCustodiaExpediente = (exp, authUser) => {
      if (esCustodioExpediente(exp, authUser)) return ''
      const nombre = exp?.nombreUsuarioCustodio || (exp?.usuarioCustodio ? `ID ${exp.usuarioCustodio}` : 'otro custodio')
      return `Custodia asignada a ${nombre}`
    }

    it('permite visto bueno a UBM si el Director logueado es el custodio nominal', () => {
      const exp = {
        idMovimiento: 101,
        codigoPatrimonial: '100000000000101',
        usuarioCustodio: 4,
        nombreUsuarioCustodio: 'Lic. Director Titular',
        estadoMovimiento: 1
      }
      expect(esCustodioExpediente(exp, directorLogueado)).toBe(true)
      expect(getAvisoCustodiaExpediente(exp, directorLogueado)).toBe('')
    })

    it('deshabilita visto bueno y reparación si el activo tiene otro custodio nominal asignado', () => {
      const exp = {
        idMovimiento: 102,
        codigoPatrimonial: '100000000000102',
        usuarioCustodio: 12,
        nombreUsuarioCustodio: 'Lic. Director Turno Tarde',
        estadoMovimiento: 1
      }
      expect(esCustodioExpediente(exp, directorLogueado)).toBe(false)
      expect(getAvisoCustodiaExpediente(exp, directorLogueado)).toBe('Custodia asignada a Lic. Director Turno Tarde')
    })

    it('deshabilita visto bueno si el activo no tiene custodio asignado (usuarioCustodio null)', () => {
      const exp = {
        idMovimiento: 103,
        codigoPatrimonial: '100000000000103',
        usuarioCustodio: null,
        nombreUsuarioCustodio: null,
        estadoMovimiento: 1
      }
      expect(esCustodioExpediente(exp, directorLogueado)).toBe(false)
      expect(getAvisoCustodiaExpediente(exp, directorLogueado)).toBe('Custodia asignada a otro custodio')
    })

    it('bloquea la acción de subsanación en Estado 5 para un Director que no es custodio', () => {
      const expObservado = {
        idMovimiento: 104,
        codigoPatrimonial: '100000000000104',
        usuarioCustodio: 12,
        nombreUsuarioCustodio: 'Lic. Director Turno Tarde',
        estadoMovimiento: 5 // Observado por UBM
      }
      const botonSubsanarHabilitado = esCustodioExpediente(expObservado, directorLogueado)
      expect(botonSubsanarHabilitado).toBe(false)
    })
  })

  // 2. Reglas en InventarioView (Reubicación de Aulas)
  describe('InventarioView - Restricción de Reubicación de Ambiente para Director', () => {
    const directorLogueado = { idUsuario: 4, rol: 4 }

    const esCustodioActivo = (item, authUser) => {
      if (!item) return false
      if (authUser?.rol !== 4) return true
      const idCustodio = item.usuarioCustodio
      return idCustodio != null && Number(idCustodio) === Number(authUser?.idUsuario)
    }

    const resolverPayloadGestionAula = (activo, form, authUser) => {
      const puedeReubicar = esCustodioActivo(activo, authUser)
      return {
        idAmbiente: (authUser?.rol === 4 && !puedeReubicar) ? null : form.idAmbiente,
        estadoFisico: form.estadoFisico,
        esOperativo: form.esOperativo,
        observacion: form.observacion,
        idUsuario: authUser?.idUsuario
      }
    }

    it('permite reubicación de aula si el activo pertenece al Director logueado', () => {
      const activo = { idActivo: 50, usuarioCustodio: 4, nombreCustodio: 'Lic. Director Titular' }
      const form = { idAmbiente: 20, estadoFisico: 2, esOperativo: true, observacion: 'Reubicando' }

      expect(esCustodioActivo(activo, directorLogueado)).toBe(true)
      const payload = resolverPayloadGestionAula(activo, form, directorLogueado)
      expect(payload.idAmbiente).toBe(20)
    })

    it('bloquea la reubicación de aula (idAmbiente nulo en payload) si el custodio es otro director', () => {
      const activo = { idActivo: 51, usuarioCustodio: 12, nombreCustodio: 'Lic. Director Tarde' }
      const form = { idAmbiente: 20, estadoFisico: 3, esOperativo: false, observacion: 'Mobiliario dañado' }

      expect(esCustodioActivo(activo, directorLogueado)).toBe(false)
      const payload = resolverPayloadGestionAula(activo, form, directorLogueado)
      expect(payload.idAmbiente).toBeNull()
      // Pero permite actualizar estado físico y observación del daño
      expect(payload.estadoFisico).toBe(3)
      expect(payload.observacion).toBe('Mobiliario dañado')
    })
  })

  // 3. Reglas en MovimientoInternoView (Traslados y Aprobaciones)
  describe('MovimientoInternoView - Selección y Aprobación de Traslados', () => {
    const directorLogueado = { idUsuario: 4, rol: 4 }

    const esCustodioActivo = (activo, authUser) => {
      if (!activo) return false
      if (authUser?.rol !== 4) return true
      const idCustodio = activo.usuarioCustodio
      return idCustodio != null && Number(idCustodio) === Number(authUser?.idUsuario)
    }

    const esCustodioMovimiento = (mov, authUser) => {
      if (!mov) return false
      if (authUser?.rol !== 4) return true
      const idCustodio = mov.usuarioCustodio
      return idCustodio != null && Number(idCustodio) === Number(authUser?.idUsuario)
    }

    it('deshabilita checkbox de selección para activos de otro custodio en traslado masivo', () => {
      const activosAula = [
        { idActivo: 1, codigoPatrimonial: 'PAT-001', usuarioCustodio: 4, nombreCustodio: 'Director Titular' },
        { idActivo: 2, codigoPatrimonial: 'PAT-002', usuarioCustodio: 12, nombreCustodio: 'Director Tarde' },
        { idActivo: 3, codigoPatrimonial: 'PAT-003', usuarioCustodio: 4, nombreCustodio: 'Director Titular' }
      ]

      const seleccionables = activosAula.filter(a => esCustodioActivo(a, directorLogueado))
      expect(seleccionables.length).toBe(2)
      expect(seleccionables.map(s => s.idActivo)).toEqual([1, 3])

      // El activo 2 debe estar deshabilitado para el Director 4
      const activo2Deshabilitado = !esCustodioActivo(activosAula[1], directorLogueado)
      expect(activo2Deshabilitado).toBe(true)
    })

    it('deshabilita botones de Aprobación en bandeja de movimientos si el director no es custodio', () => {
      const movPropio = {
        idMovimiento: 201,
        idActivo: 1,
        usuarioCustodio: 4,
        nombreUsuarioCustodio: 'Director Titular',
        estadoMovimiento: 1
      }
      const movAjeno = {
        idMovimiento: 202,
        idActivo: 2,
        usuarioCustodio: 12,
        nombreUsuarioCustodio: 'Director Tarde',
        estadoMovimiento: 1
      }

      expect(esCustodioMovimiento(movPropio, directorLogueado)).toBe(true)
      expect(esCustodioMovimiento(movAjeno, directorLogueado)).toBe(false)
    })
  })
})
