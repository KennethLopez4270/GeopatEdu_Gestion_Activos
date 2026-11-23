import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import {
  evaluarVisibilidadConmutador,
  esModoSalienteFila,
  evaluarPermisosOperacionActivo
} from '@/utils/filtrosInventario'

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('reasignacionDirectores.spec.js - Reasignación Masiva de Directores y Doble Jurisdicción', () => {
  let authStore

  beforeEach(async () => {
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
    await router.push('/')
  })

  // 1. RBAC y Guardián de Navegación para la ruta /reasignacion-directores
  describe('Control de Acceso RBAC a /reasignacion-directores', () => {
    it('debe permitir el acceso exclusivo a Rol 1 (Administrador UBM)', async () => {
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: 1, rol: 1, nombres: 'Admin', apellidos: 'UBM' }

      await router.push('/reasignacion-directores')
      expect(router.currentRoute.value.path).toBe('/reasignacion-directores')
      expect(router.currentRoute.value.meta.title).toBe('Reasignación de Directores')
    })

    it('debe bloquear a Rol 4 (Director) y redirigir a /dashboard', async () => {
      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: 4, rol: 4, nombres: 'Director', apellidos: 'Titular' }

      await router.push('/reasignacion-directores')
      expect(router.currentRoute.value.path).toBe('/dashboard')
    })

    it('debe bloquear a Rol 3 (DME), Rol 5 (Secretaría) y Rol 6 (Conserje)', async () => {
      for (const rol of [3, 5, 6]) {
        authStore.token = TOKEN_FUTURO
        authStore.usuario = { idUsuario: rol, rol }

        await router.push('/reasignacion-directores')
        expect(router.currentRoute.value.path).toBe('/dashboard')
      }
    })

    it('debe redirigir a /login cuando el usuario no está autenticado', async () => {
      authStore.token = null
      authStore.usuario = null

      await router.push('/reasignacion-directores')
      expect(router.currentRoute.value.name).toBe('login')
    })
  })

  // 2. Lógica del Semáforo de Validación Masiva
  describe('Lógica del Semáforo y Clasificación de Estados en Vista Previa', () => {
    function categorizarSemaforo(filas) {
      const validos = filas.filter(f => f.estadoSemaforo === 'VALIDO').length
      const sinCambio = filas.filter(f => f.estadoSemaforo === 'SIN_CAMBIO').length
      const errores = filas.filter(f => f.estadoSemaforo === 'ERROR').length
      const esValidoParaEjecutar = errores === 0 && (validos > 0 || sinCambio > 0)
      return { validos, sinCambio, errores, esValidoParaEjecutar }
    }

    it('clasifica correctamente un lote con filas válidas, neutras y con error', () => {
      const filas = [
        {
          codigoSie: '80730091',
          nombreColegio: 'U.E. Copacabana',
          ciDirectorActual: '123456',
          ciDirectorNuevo: '999888',
          nombreDirectorNuevo: 'Lic. Nuevo Director',
          estadoSemaforo: 'VALIDO',
          mensajeValidacion: 'Válido para asignación'
        },
        {
          codigoSie: '80730092',
          nombreColegio: 'U.E. Brasil',
          ciDirectorActual: '555444',
          ciDirectorNuevo: '555444',
          nombreDirectorNuevo: 'Lic. Mismo Director',
          estadoSemaforo: 'SIN_CAMBIO',
          mensajeValidacion: 'El director nuevo es el mismo director titular actual'
        },
        {
          codigoSie: '80730093',
          nombreColegio: 'U.E. Inexistente',
          ciDirectorActual: '—',
          ciDirectorNuevo: '111222',
          nombreDirectorNuevo: '—',
          estadoSemaforo: 'ERROR',
          mensajeValidacion: 'Director no registrado; debe registrarse primero en Gestión de Usuarios'
        }
      ]

      const resumen = categorizarSemaforo(filas)
      expect(resumen.validos).toBe(1)
      expect(resumen.sinCambio).toBe(1)
      expect(resumen.errores).toBe(1)
      expect(resumen.esValidoParaEjecutar).toBe(false)
    })

    it('permite la ejecución cuando no existen errores bloqueantes y hay al menos un cambio válido', () => {
      const filas = [
        {
          codigoSie: '80730091',
          estadoSemaforo: 'VALIDO',
          ciDirectorNuevo: '999888'
        },
        {
          codigoSie: '80730092',
          estadoSemaforo: 'SIN_CAMBIO',
          ciDirectorNuevo: '555444'
        }
      ]

      const resumen = categorizarSemaforo(filas)
      expect(resumen.validos).toBe(1)
      expect(resumen.sinCambio).toBe(1)
      expect(resumen.errores).toBe(0)
      expect(resumen.esValidoParaEjecutar).toBe(true)
    })

    it('permite ejecución cuando todos son ratificaciones (SIN_CAMBIO) sin errores bloqueantes', () => {
      const filas = [
        {
          codigoSie: '80730091',
          estadoSemaforo: 'SIN_CAMBIO',
          ciDirectorNuevo: '123456'
        }
      ]

      const resumen = categorizarSemaforo(filas)
      expect(resumen.validos).toBe(0)
      expect(resumen.sinCambio).toBe(1)
      expect(resumen.errores).toBe(0)
      expect(resumen.esValidoParaEjecutar).toBe(true)
    })
  })

  // 3. Caso Director Saliente en una UE y Entrante en otra (Doble Jurisdicción)
  describe('Director Saliente y Entrante Simultáneo (Doble Jurisdicción)', () => {
    const directorUser = { idUsuario: 4, rol: 4, rolNombre: 'DIRECTOR_UE' }

    const contextoDobleJurisdiccion = {
      tieneDobleJurisdiccion: true,
      ueEntranteTitular: {
        idUe: 2,
        idSieInfraestructura: 20,
        nombreColegio: 'Colegio Brasil',
        turno: 1
      },
      ueSalienteEnRelevo: {
        idUe: 1,
        idSieInfraestructura: 10,
        nombreColegio: 'Colegio Copacabana',
        turno: 1,
        totalActivosACustodia: 5
      }
    }

    it('activa el conmutador cuando tiene doble jurisdicción', () => {
      expect(evaluarVisibilidadConmutador(directorUser, contextoDobleJurisdiccion)).toBe(true)
    })

    it('en la UE saliente: los activos están en modo solo lectura/entrega', () => {
      const activoSaliente = {
        idActivo: 101,
        idUe: 1,
        usuarioCustodio: 4
      }

      // En modo saliente
      const permisos = evaluarPermisosOperacionActivo(activoSaliente, 'saliente', contextoDobleJurisdiccion)
      expect(permisos.puedeEditar).toBe(false)
      expect(permisos.puedeTrasladar).toBe(false)
      expect(permisos.puedeDarBaja).toBe(false)
      expect(permisos.esSoloLectura).toBe(true)
      expect(esModoSalienteFila(activoSaliente, 'saliente', contextoDobleJurisdiccion)).toBe(true)
    })

    it('en la UE entrante: tiene todas las facultades de gestión plena', () => {
      const activoEntrante = {
        idActivo: 201,
        idUe: 2,
        usuarioCustodio: 4
      }

      // En modo entrante
      const permisos = evaluarPermisosOperacionActivo(activoEntrante, 'entrante', contextoDobleJurisdiccion)
      expect(permisos.puedeEditar).toBe(true)
      expect(permisos.puedeTrasladar).toBe(true)
      expect(permisos.puedeDarBaja).toBe(true)
      expect(permisos.esSoloLectura).toBe(false)
      expect(esModoSalienteFila(activoEntrante, 'entrante', contextoDobleJurisdiccion)).toBe(false)
    })

    it('un director con una sola UE no activa doble jurisdicción', () => {
      const contextoUnico = {
        tieneDobleJurisdiccion: false,
        ueEntranteTitular: { idUe: 2, nombreColegio: 'Colegio Brasil' },
        ueSalienteEnRelevo: null
      }
      expect(evaluarVisibilidadConmutador(directorUser, contextoUnico)).toBe(false)
    })
  })
})
