import { describe, it, expect } from 'vitest'
import {
  CATEGORIAS_BIENES,
  OPCIONES_CATEGORIAS_FILTRO,
  OPCIONES_CATEGORIAS_NUMERADAS,
  normalizarCodigoCategoria,
  obtenerNombreCategoria,
  obtenerClaseBadgeCategoria,
  coincideCategoriaBien,
  combinarOpcionesCategorias
} from '@/utils/categoriasBienes'
import { filtrarActivos } from '@/utils/filtrosInventario'

describe('categoriasBienes.spec.js - Categorías 1..7, Etiquetas, Badges y Filtrado', () => {
  it('debe exponer las 7 categorías oficiales en opciones de filtro y formulario', () => {
    expect(CATEGORIAS_BIENES).toHaveLength(7)
    expect(OPCIONES_CATEGORIAS_FILTRO.map((c) => c.value)).toEqual([1, 2, 3, 4, 5, 6, 7])
    expect(OPCIONES_CATEGORIAS_NUMERADAS.map((c) => c.label)).toContain('5 - Equipamiento Deportivo y Educación Física')
    expect(OPCIONES_CATEGORIAS_NUMERADAS.map((c) => c.label)).toContain('6 - Equipamiento de Educación Musical')
    expect(OPCIONES_CATEGORIAS_NUMERADAS.map((c) => c.label)).toContain('7 - Juegos y Material Didáctico')
  })

  it('debe resolver etiquetas exactas para categorías 5, 6 y 7 (incluyendo códigos legados 505..507)', () => {
    expect(obtenerNombreCategoria(5)).toBe('Equipamiento Deportivo y Educación Física')
    expect(obtenerNombreCategoria(6)).toBe('Equipamiento de Educación Musical')
    expect(obtenerNombreCategoria(7)).toBe('Juegos y Material Didáctico')
    expect(obtenerNombreCategoria(505)).toBe('Equipamiento Deportivo y Educación Física')
    expect(obtenerNombreCategoria(506)).toBe('Equipamiento de Educación Musical')
    expect(obtenerNombreCategoria(507)).toBe('Juegos y Material Didáctico')

    // Nunca degrada a "Mobiliario Escolar" ni "Sin categoría"
    for (const cat of [5, 6, 7]) {
      const nombre = obtenerNombreCategoria(cat)
      expect(nombre).not.toBe('Mobiliario Escolar')
      expect(nombre).not.toBe('Sin categoría')
    }
  })

  it('debe asignar clases de badge sobrias y diferenciadas para cada categoría 1..7', () => {
    const clases = [1, 2, 3, 4, 5, 6, 7].map((c) => obtenerClaseBadgeCategoria(c))
    const unicas = new Set(clases)
    expect(unicas.size).toBe(7)
    expect(obtenerClaseBadgeCategoria(5)).toContain('emerald')
    expect(obtenerClaseBadgeCategoria(6)).toContain('rose')
    expect(obtenerClaseBadgeCategoria(7)).toContain('teal')
  })

  it('debe normalizar códigos 501..507 hacia 1..7', () => {
    expect(normalizarCodigoCategoria(501)).toBe(1)
    expect(normalizarCodigoCategoria(505)).toBe(5)
    expect(normalizarCodigoCategoria(506)).toBe(6)
    expect(normalizarCodigoCategoria(507)).toBe(7)
    expect(normalizarCodigoCategoria(null)).toBeNull()
  })

  it('debe combinar conceptos dinámicos del Grupo 6 sin sobrescribir etiquetas oficiales 1..4', () => {
    const conceptosApi = [
      { grupoId: 6, codigo: 3, descripcion: 'Maquinaria y Equipamiento Pedagógico' },
      { grupoId: 6, codigo: 5, descripcion: 'Equipamiento Deportivo y Educación Física' },
      { grupoId: 6, codigo: 6, descripcion: 'Equipamiento de Educación Musical' },
      { grupoId: 6, codigo: 7, descripcion: 'Juegos y Material Didáctico' }
    ]

    const combinadas = combinarOpcionesCategorias(conceptosApi)
    expect(combinadas).toHaveLength(7)
    expect(combinadas.find((c) => c.value === 3)?.label).toBe('Equipamiento de Laboratorio')
    expect(combinadas.find((c) => c.value === 5)?.label).toBe('Equipamiento Deportivo y Educación Física')
    expect(combinadas.find((c) => c.value === 6)?.label).toBe('Equipamiento de Educación Musical')
    expect(combinadas.find((c) => c.value === 7)?.label).toBe('Juegos y Material Didáctico')
  })

  it('debe filtrar activos correctamente para categorías 5, 6 y 7 y separar Instrumento Musical de Laboratorio', () => {
    const activos = [
      { idActivo: 1, nombreBien: 'Microscopio Binocular Óptico', categoria: 3, nombreCategoria: 'Equipamiento de Laboratorio', marcaBaja: false },
      { idActivo: 2, nombreBien: 'Set de Balones Deportivos', categoria: 5, nombreCategoria: 'Equipamiento Deportivo y Educación Física', marcaBaja: false },
      { idActivo: 3, nombreBien: 'Instrumento Musical de Banda Escolar', categoria: 6, nombreCategoria: 'Equipamiento de Educación Musical', marcaBaja: false },
      { idActivo: 4, nombreBien: 'Guitarra Acústica Pedagógica', categoria: 6, nombreCategoria: 'Equipamiento de Educación Musical', marcaBaja: false },
      { idActivo: 5, nombreBien: 'Tablero y Piezas de Ajedrez Escolar', categoria: 7, nombreCategoria: 'Juegos y Material Didáctico', marcaBaja: false },
      { idActivo: 6, nombreBien: 'Colchoneta sin código numérico', categoria: null, nombreCategoria: 'Equipamiento Deportivo y Educación Física', marcaBaja: false }
    ]

    // Filtro Cat 3 (Laboratorio): NO debe incluir Instrumento Musical
    const cat3 = filtrarActivos(activos, { filtroCategoria: 3 })
    expect(cat3.map((a) => a.idActivo)).toEqual([1])

    // Filtro Cat 5 (Deportivo): incluye numérico y respaldo textual
    const cat5 = filtrarActivos(activos, { filtroCategoria: 5 })
    expect(cat5.map((a) => a.idActivo)).toEqual([2, 6])

    // Filtro Cat 6 (Educación Musical): incluye ítem reclasificado 45140 y Guitarra
    const cat6 = filtrarActivos(activos, { filtroCategoria: 6 })
    expect(cat6.map((a) => a.idActivo)).toEqual([3, 4])

    // Filtro Cat 7 (Juegos y Material Didáctico)
    const cat7 = filtrarActivos(activos, { filtroCategoria: 7 })
    expect(cat7.map((a) => a.idActivo)).toEqual([5])

    expect(coincideCategoriaBien(activos[2], 6)).toBe(true)
    expect(coincideCategoriaBien(activos[2], 3)).toBe(false)
  })
})
