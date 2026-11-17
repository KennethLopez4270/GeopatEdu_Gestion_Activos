import { describe, it, expect } from 'vitest'
import {
  evaluarVisibilidadConmutador,
  esModoSalienteFila,
  evaluarPermisosOperacionActivo,
  filtrarActivos
} from '@/utils/filtrosInventario'

describe('jurisdiccionDirector.spec.js - Reglas de Negocio de Doble Jurisdicción Directiva', () => {
  // 1. Visibilidad del conmutador
  describe('evaluarVisibilidadConmutador', () => {
    const directorUser = { idUsuario: 4, rol: 4, rolNombre: 'DIRECTOR_UE' }
    const adminUser = { idUsuario: 1, rol: 1, rolNombre: 'ADMIN_UBM' }
    const distritalUser = { idUsuario: 3, rol: 3, rolNombre: 'DIRECCION_EDUCACION' }

    it('un director con doble jurisdicción activa VE el conmutador de colegios', () => {
      const contexto = {
        tieneDobleJurisdiccion: true,
        ueEntranteTitular: { idUe: 2, nombreColegio: 'Colegio Brasil' },
        ueSalienteEnRelevo: { idUe: 1, nombreColegio: 'Colegio Copacabana' }
      }
      expect(evaluarVisibilidadConmutador(directorUser, contexto)).toBe(true)
    })

    it('un director con una sola U.E. (sin relevo saliente activo) NO ve el conmutador', () => {
      const contexto = {
        tieneDobleJurisdiccion: false,
        ueEntranteTitular: { idUe: 2, nombreColegio: 'Colegio Brasil' },
        ueSalienteEnRelevo: null
      }
      expect(evaluarVisibilidadConmutador(directorUser, contexto)).toBe(false)
    })

    it('un director sin contexto directivo cargado NO ve el conmutador', () => {
      expect(evaluarVisibilidadConmutador(directorUser, null)).toBe(false)
      expect(evaluarVisibilidadConmutador(directorUser, undefined)).toBe(false)
    })

    it('usuarios con otros roles (UBM, Distrital) NO ven el conmutador de jurisdicción', () => {
      const contexto = { tieneDobleJurisdiccion: true }
      expect(evaluarVisibilidadConmutador(adminUser, contexto)).toBe(false)
      expect(evaluarVisibilidadConmutador(distritalUser, contexto)).toBe(false)
      expect(evaluarVisibilidadConmutador(null, contexto)).toBe(false)
    })
  })

  // 2. Filtrado de activos en modo Saliente vs modo Entrante
  describe('filtrarActivos con jurisdicción directiva', () => {
    const todasUnidades = [
      { idUe: 1, idSieInfraestructura: 10, nombreColegio: 'Colegio Saliente Copacabana' },
      { idUe: 2, idSieInfraestructura: 20, nombreColegio: 'Colegio Entrante Brasil' }
    ]

    const activosPrueba = [
      {
        idActivo: 101,
        codigoPatrimonial: '100000000000101',
        nombreBien: 'Pupitre Escolar Saliente a mi nombre',
        idUe: 1,
        idSieInfraestructura: 10,
        usuarioCustodio: 4, // Director 4 (Saliente)
        tipoUsoAmbiente: 1
      },
      {
        idActivo: 102,
        codigoPatrimonial: '100000000000102',
        nombreBien: 'Pizarra Acrílica Saliente a nombre de otro custodio',
        idUe: 1,
        idSieInfraestructura: 10,
        usuarioCustodio: 7, // Otro custodio en la UE saliente
        tipoUsoAmbiente: 1
      },
      {
        idActivo: 201,
        codigoPatrimonial: '100000000000201',
        nombreBien: 'Escritorio Docente en UE Entrante (Exclusivo)',
        idUe: 2,
        idSieInfraestructura: 20,
        usuarioCustodio: 99,
        tipoUsoAmbiente: 1
      },
      {
        idActivo: 202,
        codigoPatrimonial: '100000000000202',
        nombreBien: 'Microscopio en Aula Compartida de UE Entrante',
        idUe: 2,
        idSieInfraestructura: 20,
        usuarioCustodio: 88,
        tipoUsoAmbiente: 2 // Compartido
      }
    ]

    it('en modo saliente SOLO se listan los activos de esa U.E. a nombre del director saliente', () => {
      const res = filtrarActivos(
        activosPrueba,
        {
          esModoSaliente: true,
          filtroUe: 1,
          idUsuarioCustodio: 4
        },
        todasUnidades
      )

      expect(res).toHaveLength(1)
      expect(res[0].idActivo).toBe(101)
      expect(res[0].usuarioCustodio).toBe(4)
      expect(res.some(a => a.idActivo === 102)).toBe(false)
      expect(res.some(a => a.idUe === 2)).toBe(false)
    })

    it('en modo entrante hay gestión total del inventario de la U.E. (ambientes exclusivos y compartidos)', () => {
      const res = filtrarActivos(
        activosPrueba,
        {
          esModoSaliente: false,
          filtroUe: 2
        },
        todasUnidades
      )

      expect(res).toHaveLength(2)
      const ids = res.map(a => a.idActivo)
      expect(ids).toContain(201)
      expect(ids).toContain(202)
      // No debe contener activos de la UE saliente
      expect(ids).not.toContain(101)
      expect(ids).not.toContain(102)
    })
  })

  // 3. Permisos de operación sobre activos (Edición, Traslado y Solicitud de Baja)
  describe('evaluarPermisosOperacionActivo y esModoSalienteFila', () => {
    const contextoDoble = {
      tieneDobleJurisdiccion: true,
      ueEntranteTitular: { idUe: 2 },
      ueSalienteEnRelevo: { idUe: 1 }
    }

    const activoUeSaliente = { idActivo: 101, idUe: 1, nombreBien: 'Pupitre Saliente' }
    const activoUeEntrante = { idActivo: 201, idUe: 2, nombreBien: 'Pupitre Entrante' }

    it('en modo saliente se bloquean las operaciones (no editar, no trasladar, no dar de baja)', () => {
      const permisos = evaluarPermisosOperacionActivo(activoUeSaliente, 'saliente', contextoDoble)

      expect(permisos.puedeEditar).toBe(false)
      expect(permisos.puedeTrasladar).toBe(false)
      expect(permisos.puedeDarBaja).toBe(false)
      expect(permisos.esSoloLectura).toBe(true)
      expect(esModoSalienteFila(activoUeSaliente, 'saliente', contextoDoble)).toBe(true)
    })

    it('en modo entrante el director tiene gestión total sobre activos de su U.E. titular', () => {
      const permisos = evaluarPermisosOperacionActivo(activoUeEntrante, 'entrante', contextoDoble)

      expect(permisos.puedeEditar).toBe(true)
      expect(permisos.puedeTrasladar).toBe(true)
      expect(permisos.puedeDarBaja).toBe(true)
      expect(permisos.esSoloLectura).toBe(false)
      expect(esModoSalienteFila(activoUeEntrante, 'entrante', contextoDoble)).toBe(false)
    })

    it('un activo de la U.E. saliente permanece protegido en solo lectura incluso en contexto mixto', () => {
      // Si por alguna razón se evalúa un activo de UE 1 mientras modoDirectorio está en 'entrante'
      const permisos = evaluarPermisosOperacionActivo(activoUeSaliente, 'entrante', contextoDoble)

      expect(permisos.puedeEditar).toBe(false)
      expect(permisos.puedeTrasladar).toBe(false)
      expect(permisos.puedeDarBaja).toBe(false)
      expect(permisos.esSoloLectura).toBe(true)
      expect(esModoSalienteFila(activoUeSaliente, 'entrante', contextoDoble)).toBe(true)
    })
  })
})
