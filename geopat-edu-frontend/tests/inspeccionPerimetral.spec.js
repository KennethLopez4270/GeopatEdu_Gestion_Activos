import { describe, it, expect, beforeEach } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import {
  clasificarEscaneoAmbiente,
  formatearEstadoGps,
  puedeOperarEscaneo,
  obtenerPestanaInicialInspeccion
} from '@/utils/inspeccionPerimetral'

const TOKEN_FUTURO = 'eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjMiLCJleHAiOjIwMDAwMDAwMDB9.mockSignature'

describe('inspeccionPerimetral.spec.js - Escaneo por Ambiente, Estado GPS y Rutas RBAC', () => {
  let authStore

  beforeEach(async () => {
    setActivePinia(createPinia())
    localStorage.clear()
    authStore = useAuthStore()
    await router.push('/')
  })

  it('clasifica correctamente Escaneo por Ambiente (verificados, de otra aula, pendientes) y calcula porcentaje', () => {
    const padronEsperado = [
      { idActivo: 1, codigoPatrimonial: '100000000000017', nombreBien: 'Pupitre 1' },
      { idActivo: 2, codigoPatrimonial: '100000000000025', nombreBien: 'Pupitre 2' },
      { idActivo: 3, codigoPatrimonial: '100000000000033', nombreBien: 'Pizarra 1' },
      { idActivo: 4, codigoPatrimonial: '100000000000041', nombreBien: 'Escritorio 1' }
    ]

    const codigosEscaneados = ['100000000000017', '100000000000033', '100000000000099']
    const otroAmbiente = [
      { codigoPatrimonial: '100000000000099', nombreBien: 'Silla Aula 202', nombreAmbienteRegistrado: 'Aula 202' }
    ]

    const resultado = clasificarEscaneoAmbiente(padronEsperado, codigosEscaneados, otroAmbiente)

    expect(resultado.totalEsperados).toBe(4)
    expect(resultado.totalVerificados).toBe(2)
    expect(resultado.porcentaje).toBe(50)
    expect(resultado.verificadosEnAula.map((a) => a.idActivo)).toEqual([1, 3])
    expect(resultado.pendientes.map((a) => a.idActivo)).toEqual([2, 4])
    expect(resultado.deOtroAmbiente).toHaveLength(1)
    expect(resultado.deOtroAmbiente[0].nombreAmbienteRegistrado).toBe('Aula 202')
  })

  it('formatea correctamente el estado GPS (Dentro, Fuera a X m, Sin polígono, Sin señal)', () => {
    const dentro = formatearEstadoGps({ poligonoDisponible: true, dentroPerimetro: true, distanciaMetros: 8.4 })
    expect(dentro.tipo).toBe('dentro')
    expect(dentro.texto).toContain('Dentro del perímetro')
    expect(dentro.claseBadge).toContain('emerald')

    const fuera = formatearEstadoGps({ poligonoDisponible: true, dentroPerimetro: false, distanciaMetros: 142.7 })
    expect(fuera.tipo).toBe('fuera')
    expect(fuera.texto).toBe('Fuera de perímetro a 142.7 m')
    expect(fuera.claseBadge).toContain('rose')

    const sinPol = formatearEstadoGps({ poligonoDisponible: false, dentroPerimetro: false, distanciaMetros: null })
    expect(sinPol.tipo).toBe('sin_poligono')
    expect(sinPol.texto).toContain('sin polígono')

    const sinSenal = formatearEstadoGps({ latitud: null, distanciaMetros: null, poligonoDisponible: true })
    expect(sinSenal.tipo).toBe('sin_senal')
    expect(sinSenal.texto).toBe('Sin señal GPS')
  })

  it('restringe escaneo operativo a Roles 1, 2, 4, 5, 6 y deja a Rol 3 (DME) en pestaña Historial solo lectura', () => {
    for (const r of [1, 2, 4, 5, 6]) {
      expect(puedeOperarEscaneo(r)).toBe(true)
      expect(obtenerPestanaInicialInspeccion(r)).toBe('libre')
    }
    expect(puedeOperarEscaneo(3)).toBe(false)
    expect(obtenerPestanaInicialInspeccion(3)).toBe('historial')
  })

  it('permite navegar a /inspeccion-perimetral para todos los roles 1..6 y también en Modo Director Saliente', async () => {
    for (const r of [1, 2, 3, 4, 5, 6]) {
      authStore.token = null
      authStore.usuario = null
      await router.push('/login')

      authStore.token = TOKEN_FUTURO
      authStore.usuario = { idUsuario: r, rol: r, idUe: 1 }
      await router.push('/inspeccion-perimetral')
      expect(router.currentRoute.value.path).toBe('/inspeccion-perimetral')
    }

    // Modo Director Saliente debe tener acceso PERMITIDO a /inspeccion-perimetral
    authStore.token = null
    authStore.usuario = null
    await router.push('/login')

    authStore.token = TOKEN_FUTURO
    authStore.usuario = { idUsuario: 4, rol: 4, idUe: 1 }
    authStore.modoContexto = 'SALIENTE'
    authStore.ueActiva = { idUe: 1, nombreColegio: 'U.E. Copacabana' }

    await router.push('/inspeccion-perimetral')
    expect(router.currentRoute.value.path).toBe('/inspeccion-perimetral')
  })
})
