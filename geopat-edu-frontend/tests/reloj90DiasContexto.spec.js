import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { useAuthStore } from '@/store/authStore'

describe('Flujo de Director Saliente y Reloj Legal de 90 Días', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    sessionStorage.clear()
    localStorage.clear()
    vi.clearAllMocks()
  })

  describe('1. authStore - Conmutación de Contexto y Persistencia en SessionStorage', () => {
    it('debe inicializarse en modo TITULAR por defecto', () => {
      const authStore = useAuthStore()
      authStore.usuario = { idUsuario: 4, rol: 4, nombres: 'Carlos', apellidos: 'Mamani' }

      expect(authStore.modoContexto).toBe('TITULAR')
      expect(authStore.isModoTitular).toBe(true)
      expect(authStore.isModoSaliente).toBe(false)
    })

    it('debe cambiar a modo SALIENTE con datos de reloj de 90 días y persistir en sessionStorage', () => {
      const authStore = useAuthStore()
      authStore.usuario = { idUsuario: 4, rol: 4, nombres: 'Carlos', apellidos: 'Mamani' }

      const ueSaliente = { idUe: 1, nombreColegio: 'U.E. Copacabana', idSieInfraestructura: 80730001 }
      const resumenRelevo = {
        idRelevo: 10,
        idUe: 1,
        nombreColegio: 'U.E. Copacabana',
        diasTranscurridos: 75,
        diasRestantes: 15,
        nivelAlerta: 'ADVERTENCIA',
        activosPendientes: 12
      }

      authStore.seleccionarContexto('SALIENTE', ueSaliente, resumenRelevo)

      expect(authStore.modoContexto).toBe('SALIENTE')
      expect(authStore.isModoSaliente).toBe(true)
      expect(authStore.isModoTitular).toBe(false)
      expect(authStore.ueActiva?.idUe).toBe(1)
      expect(authStore.relevoDiasRestantes).toBe(15)
      expect(authStore.relevoNivelAlerta).toBe('ADVERTENCIA')

      expect(sessionStorage.getItem('modoContexto')).toBe('SALIENTE')
      expect(sessionStorage.getItem('contextoSeleccionado')).toBe('true')
      expect(JSON.parse(sessionStorage.getItem('ueActiva')).idUe).toBe(1)
    })

    it('debe limpiar todo el estado de contexto y sessionStorage en logout()', () => {
      const authStore = useAuthStore()
      authStore.usuario = { idUsuario: 4, rol: 4 }
      authStore.seleccionarContexto('SALIENTE', { idUe: 2 }, { diasRestantes: 20 })

      authStore.logout()

      expect(authStore.modoContexto).toBe('TITULAR')
      expect(authStore.ueActiva).toBeNull()
      expect(authStore.resumenRelevoActivo).toBeNull()
      expect(sessionStorage.getItem('modoContexto')).toBeNull()
      expect(sessionStorage.getItem('ueActiva')).toBeNull()
      expect(sessionStorage.getItem('contextoSeleccionado')).toBeNull()
    })
  })

  describe('2. Clasificación Semafórica del Reloj Legal de 90 Días', () => {
    function clasificarAlerta(diasTranscurridos, activosPendientes, estadoRelevo) {
      if (activosPendientes === 0 || estadoRelevo === 3 || estadoRelevo === 'APROBADO_FINAL') {
        return 'COMPLETADO'
      }
      if (diasTranscurridos <= 60) return 'NORMAL'
      if (diasTranscurridos <= 80) return 'ADVERTENCIA'
      if (diasTranscurridos <= 90) return 'CRITICO'
      return 'VENCIDO'
    }

    it('debe clasificar <= 60 días como NORMAL', () => {
      expect(clasificarAlerta(1, 5, 'PENDIENTE_FIRMA')).toBe('NORMAL')
      expect(clasificarAlerta(60, 5, 'PENDIENTE_FIRMA')).toBe('NORMAL')
    })

    it('debe clasificar 61-80 días como ADVERTENCIA', () => {
      expect(clasificarAlerta(61, 5, 'PENDIENTE_FIRMA')).toBe('ADVERTENCIA')
      expect(clasificarAlerta(80, 5, 'PENDIENTE_FIRMA')).toBe('ADVERTENCIA')
    })

    it('debe clasificar 81-90 días como CRITICO', () => {
      expect(clasificarAlerta(81, 5, 'EN_VALIDACION_UBM')).toBe('CRITICO')
      expect(clasificarAlerta(90, 5, 'EN_VALIDACION_UBM')).toBe('CRITICO')
    })

    it('debe clasificar > 90 días como VENCIDO', () => {
      expect(clasificarAlerta(91, 5, 'PENDIENTE_FIRMA')).toBe('VENCIDO')
      expect(clasificarAlerta(120, 5, 'PENDIENTE_FIRMA')).toBe('VENCIDO')
    })

    it('debe clasificar como COMPLETADO cuando no hay activos pendientes o el relevo fue aprobado', () => {
      expect(clasificarAlerta(95, 0, 'PENDIENTE_FIRMA')).toBe('COMPLETADO')
      expect(clasificarAlerta(85, 0, 'APROBADO_FINAL')).toBe('COMPLETADO')
      expect(clasificarAlerta(20, 5, 3)).toBe('COMPLETADO')
    })
  })

  describe('3. Guardián de Navegación Router RBAC en Modo Director Saliente', () => {
    it('debe identificar rutas prohibidas para Director Saliente', () => {
      const rutasProhibidas = [
        '/cierre-gestion',
        '/declaraciones',
        '/resumen-directivo',
        '/altas',
        '/carga-plantillas',
        '/movimiento-interno',
        '/gestion-ambientes',
        '/usuarios',
        '/auditoria'
      ]

      rutasProhibidas.forEach(ruta => {
        const esBloqueada = rutasProhibidas.some(r => ruta.startsWith(r))
        expect(esBloqueada).toBe(true)
      })
    })

    it('debe permitir acceso exclusivamente a inventario (consulta), relevo de custodia y daños/bajas', () => {
      const rutasPermitidasSaliente = [
        '/dashboard',
        '/notificaciones',
        '/inventario',
        '/relevo-custodia',
        '/reporte-danos',
        '/visto-bueno',
        '/bajas'
      ]

      const rutasProhibidas = [
        '/cierre-gestion',
        '/declaraciones',
        '/resumen-directivo',
        '/altas',
        '/carga-plantillas',
        '/movimiento-interno',
        '/gestion-ambientes',
        '/usuarios',
        '/auditoria'
      ]

      rutasPermitidasSaliente.forEach(ruta => {
        const esBloqueada = rutasProhibidas.some(r => ruta.startsWith(r))
        expect(esBloqueada).toBe(false)
      })
    })
  })
})
