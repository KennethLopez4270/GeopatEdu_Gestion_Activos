import { describe, it, expect } from 'vitest'
import { filtrarActivos, esDadoDeBaja, esBajaEnTramite } from '@/utils/filtrosInventario'

describe('filtrosInventario.js - Pruebas Unitarias de Lógica Pura de Filtrado', () => {
  // Test 1: Buscador por código de 15 dígitos y por código antiguo
  describe('Buscador rápido (filtroBusqueda)', () => {
    const mockActivos = [
      {
        idActivo: 1,
        codigoPatrimonial: '100000000000017',
        codigoAnterior: 'SISPAM-2015-099',
        nombreBien: 'Pupitre Escolar Unipersonal'
      },
      {
        idActivo: 2,
        codigoPatrimonial: '100000000000028',
        codigoAnterior: 'BERTHIN-8841',
        nombreBien: 'Pizarra Acrílica'
      },
      {
        idActivo: 3,
        codigoPatrimonial: 'PAT-100000000000099',
        codigoAnterior: 'SPAM-1044',
        nombreBien: 'Escritorio Metálico'
      }
    ]

    it('debe localizar un activo por su código numérico exacto de 15 dígitos', () => {
      const res = filtrarActivos(mockActivos, { filtroBusqueda: '100000000000017' })
      expect(res).toHaveLength(1)
      expect(res[0].idActivo).toBe(1)
    })

    it('debe localizar un activo por código antiguo histórico (SISPAM, Berthin, SPAM)', () => {
      const resSispam = filtrarActivos(mockActivos, { filtroBusqueda: 'SISPAM-2015-099' })
      expect(resSispam).toHaveLength(1)
      expect(resSispam[0].idActivo).toBe(1)

      const resBerthin = filtrarActivos(mockActivos, { filtroBusqueda: 'BERTHIN-8841' })
      expect(resBerthin).toHaveLength(1)
      expect(resBerthin[0].idActivo).toBe(2)

      const resSpam = filtrarActivos(mockActivos, { filtroBusqueda: 'SPAM-1044' })
      expect(resSpam).toHaveLength(1)
      expect(resSpam[0].idActivo).toBe(3)
    })
  })

  // Test 2: Categoría correlativa 1..N
  describe('Categoría y Clasificadores presupuestarios', () => {
    const mockActivos = [
      { idActivo: 1, categoria: 1, nombreCategoria: 'Mobiliario Escolar' },
      { idActivo: 2, categoria: 2, nombreCategoria: 'Equipamiento Tecnológico y Computación' },
      { idActivo: 3, categoria: 3, nombreCategoria: 'Equipamiento de Laboratorio' },
      { idActivo: 4, categoria: 4, nombreCategoria: 'Maquinaria y Herramientas' }
    ]

    it('debe filtrar categoría 2 seleccionada en el UI con código correlativo 2 del backend', () => {
      const res = filtrarActivos(mockActivos, { filtroCategoria: 2 })
      expect(res).toHaveLength(1)
      expect(res[0].idActivo).toBe(2)
      expect(res[0].categoria).toBe(2)
    })
  })

  // Test 3: Un activo en aula compartida (idUe nulo) aparece al filtrar por una unidad educativa del mismo edificio
  describe('Aulas Compartidas e Infraestructura (filtroUe)', () => {
    const mockUes = [
      { idUe: 10, idSieInfraestructura: 100, nombreColegio: 'Colegio Copacabana Mañana' },
      { idUe: 20, idSieInfraestructura: 100, nombreColegio: 'Colegio Copacabana Tarde' },
      { idUe: 30, idSieInfraestructura: 200, nombreColegio: 'Colegio Brasil' }
    ]

    const mockActivos = [
      {
        idActivo: 1,
        idSieInfraestructura: 100,
        idUe: 10,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        nombreAmbiente: 'Aula 101 - Mañana'
      },
      {
        idActivo: 2,
        idSieInfraestructura: 100,
        idUe: null, // Aula compartida multiturno
        tipoUsoAmbiente: 2,
        esAmbienteCompartido: true,
        nombreAmbiente: 'Laboratorio de Computación Compartido'
      },
      {
        idActivo: 3,
        idSieInfraestructura: 200,
        idUe: 30,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        nombreAmbiente: 'Aula Primaria Brasil'
      },
      {
        idActivo: 4,
        idSieInfraestructura: 200,
        idUe: null,
        tipoUsoAmbiente: 2,
        esAmbienteCompartido: true,
        nombreAmbiente: 'Gimnasio Compartido Brasil'
      }
    ]

    it('debe incluir activo en aula compartida con idUe nulo al filtrar por una UE del mismo edificio escolar', () => {
      const resUe10 = filtrarActivos(mockActivos, { filtroUe: 10 }, mockUes)
      // Debe incluir activo 1 (exclusivo de UE 10) y activo 2 (compartido del edificio 100)
      expect(resUe10.map(a => a.idActivo)).toEqual([1, 2])
    })

    it('no debe incluir activos compartidos de otro edificio escolar', () => {
      const resUe10 = filtrarActivos(mockActivos, { filtroUe: 10 }, mockUes)
      expect(resUe10.some(a => a.idActivo === 4)).toBe(false)
    })
  })

  // Test 4: Filtros combinados (estado físico + operatividad)
  describe('Filtros combinados (Estado Físico + Operatividad)', () => {
    const mockActivos = [
      { idActivo: 1, estadoFisico: 1, esOperativo: true, nombreBien: 'Laptop 1' },
      { idActivo: 2, estadoFisico: 1, esOperativo: false, nombreBien: 'Laptop 2' },
      { idActivo: 3, estadoFisico: 2, esOperativo: true, nombreBien: 'Laptop 3' },
      { idActivo: 4, estadoFisico: 2, esOperativo: false, nombreBien: 'Laptop 4' }
    ]

    it('debe aplicar la conjunción de filtros sin omitir operatividad cuando coincide estado físico', () => {
      const res = filtrarActivos(mockActivos, {
        filtroEstadoFisico: 1, // Bueno
        filtroOperatividad: true // Operativo
      })
      expect(res).toHaveLength(1)
      expect(res[0].idActivo).toBe(1)
    })
  })

  // Test 5: Operatividad con 1/0 y true/false
  describe('Coerción de tipos en Operatividad (1/0 vs true/false)', () => {
    const mockActivos = [
      { idActivo: 1, esOperativo: 1, nombreBien: 'Bien con 1' },
      { idActivo: 2, esOperativo: 0, nombreBien: 'Bien con 0' },
      { idActivo: 3, esOperativo: true, nombreBien: 'Bien con true' },
      { idActivo: 4, esOperativo: false, nombreBien: 'Bien con false' }
    ]

    it('debe filtrar correctamente bienes operativos tanto con valor booleano true como numérico 1', () => {
      const res = filtrarActivos(mockActivos, { filtroOperatividad: true })
      expect(res.map(a => a.idActivo)).toEqual([1, 3])
    })

    it('debe filtrar correctamente bienes inoperativos tanto con valor booleano false como numérico 0', () => {
      const res = filtrarActivos(mockActivos, { filtroOperatividad: false })
      expect(res.map(a => a.idActivo)).toEqual([2, 4])
    })
  })

  // Test 6: Estado Patrimonial ALTA, TRAMITE_BAJA y BAJA
  describe('Estado Patrimonial (ALTA, TRAMITE_BAJA, BAJA)', () => {
    const mockActivos = [
      {
        idActivo: 1,
        estadoLegal: 1,
        marcaBaja: false,
        nombreBien: 'Pupitre Consolidado GAMLP'
      },
      {
        idActivo: 2,
        estadoLegal: 2,
        marcaBaja: false,
        nombreBien: 'Activo en trámite de incorporación'
      },
      {
        idActivo: 3,
        estadoLegal: 3,
        marcaBaja: false,
        nombreBien: 'Activo con solicitud de baja en trámite'
      },
      {
        idActivo: 4,
        estadoLegal: 3,
        marcaBaja: true,
        nombreBien: 'Activo con baja definitiva aprobada'
      }
    ]

    it('debe clasificar { estadoLegal: 1, marcaBaja: false } como ALTA', () => {
      expect(esDadoDeBaja(mockActivos[0])).toBe(false)
      expect(esBajaEnTramite(mockActivos[0])).toBe(false)
      const res = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'ALTA' })
      expect(res.some(a => a.idActivo === 1)).toBe(true)
    })

    it('debe clasificar { estadoLegal: 2 } como TRAMITE_DOTACION (y no baja ni trámite de baja)', () => {
      expect(esDadoDeBaja(mockActivos[1])).toBe(false)
      expect(esBajaEnTramite(mockActivos[1])).toBe(false)
      const res = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'TRAMITE_DOTACION' })
      expect(res.some(a => a.idActivo === 2)).toBe(true)
    })

    it('debe filtrar bienes con estado patrimonial ALTA (solo vigentes consolidados)', () => {
      const res = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'ALTA' })
      expect(res.map(a => a.idActivo)).toEqual([1])
    })

    it('debe clasificar { estadoLegal: 3, marcaBaja: false } como TRAMITE_BAJA (y no BAJA)', () => {
      expect(esBajaEnTramite(mockActivos[2])).toBe(true)
      expect(esDadoDeBaja(mockActivos[2])).toBe(false)
      const res = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'TRAMITE_BAJA' })
      expect(res.map(a => a.idActivo)).toEqual([3])
    })

    it('debe asegurar que un activo en trámite NO aparece al filtrar por BAJA', () => {
      const resBaja = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'BAJA' })
      expect(resBaja.some(a => a.idActivo === 3)).toBe(false)
    })

    it('debe clasificar { estadoLegal: 3, marcaBaja: true } como BAJA definitiva', () => {
      expect(esDadoDeBaja(mockActivos[3])).toBe(true)
      expect(esBajaEnTramite(mockActivos[3])).toBe(false)
      const res = filtrarActivos(mockActivos, { filtroEstadoPatrimonial: 'BAJA' })
      expect(res.map(a => a.idActivo)).toEqual([4])
    })
  })

  // Test 7: Normalización de variantes DTO en aIdSie (camelCase, snake_case, anidado)
  describe('Normalización de variantes DTO en aIdSie e idUe', () => {
    const mockActivosVariantes = [
      {
        idActivo: 1,
        id_sie_infraestructura: 10,
        id_ue: 5,
        tipo_uso: 1,
        nombreBien: 'Pupitre con snake_case'
      },
      {
        idActivo: 2,
        ambiente: {
          idSieInfraestructura: 10,
          idUe: 5,
          tipoUso: 1
        },
        nombreBien: 'Pupitre con ambiente anidado'
      },
      {
        idActivo: 3,
        idSieInfraestructura: 10,
        idUe: null,
        tipoUsoAmbiente: 2,
        esAmbienteCompartido: true,
        nombreBien: 'Pizarra compartida'
      }
    ]

    it('debe reconocer id_sie_infraestructura en snake_case y filtrar por edificio', () => {
      const res = filtrarActivos(mockActivosVariantes, { filtroEdificio: 10 })
      expect(res).toHaveLength(3)
    })

    it('debe descartar activo de otro edificio aún con nombres en snake_case', () => {
      const res = filtrarActivos(mockActivosVariantes, { filtroEdificio: 99 })
      expect(res).toHaveLength(0)
    })
  })

  // Test 8: Bienes en ambientes compartidos de Director/Personal nunca descartados con filtro vacío o sin todasUnidades
  describe('Protección de Bienes Compartidos y Custodia para Director / Personal de Colegio', () => {
    const mockActivosJurisdiccion = [
      {
        idActivo: 1,
        idSieInfraestructura: 1,
        idUe: 1,
        tipoUsoAmbiente: 1,
        esAmbienteCompartido: false,
        usuarioCustodio: 8,
        nombreBien: 'Escritorio Dirección Secundaria'
      },
      {
        idActivo: 2,
        idSieInfraestructura: 1,
        idUe: null, // Aula compartida
        tipoUsoAmbiente: 2,
        esAmbienteCompartido: true,
        usuarioCustodio: 100,
        nombreBien: 'Proyector Aula Multiuso Compartida'
      },
      {
        idActivo: 3,
        idSieInfraestructura: 1,
        idUe: null,
        tipoUsoAmbiente: 2,
        esAmbienteCompartido: true,
        usuarioCustodio: 8, // Bajo custodia del Director 8
        nombreBien: 'Sistema de Audio Auditorio Compartido'
      }
    ]

    it('no debe descartar bienes en ambientes compartidos cuando todasUnidades aún no ha cargado (lista vacía) para roles de colegio', () => {
      const res = filtrarActivos(
        mockActivosJurisdiccion,
        {
          filtroUe: 1,
          filtroEdificio: null,
          esNivelCentral: false
        },
        [] // todasUnidades vacía
      )
      // Debe incluir activo exclusivo 1 y compartidos 2 y 3
      expect(res.map(a => a.idActivo)).toEqual([1, 2, 3])
    })

    it('debe preservar activos bajo la custodia del usuario logueado (item.usuarioCustodio === idUsuario) ante cualquier filtro de UE', () => {
      const res = filtrarActivos(
        mockActivosJurisdiccion,
        {
          filtroUe: 1,
          filtroEdificio: 1,
          idUsuarioCustodio: 8,
          esNivelCentral: false
        },
        [{ idUe: 1, idSieInfraestructura: 1 }]
      )
      expect(res.some(a => a.idActivo === 3)).toBe(true)
    })
  })

  // Test 9: Filtro por Bien / Tipo de Bien (filtroBien)
  describe('Filtro por Bien / Tipo de Bien (filtroBien)', () => {
    const mockActivos = [
      { idActivo: 1, idCatalogo: 1, codigoClasificador: '43110-01', nombreBien: 'Pupitre Unipersonal Metálico' },
      { idActivo: 2, idCatalogo: 3, codigoClasificador: '43110-02', nombreBien: 'Silla Escolar Ergonómica' },
      { idActivo: 3, idCatalogo: 3, codigoClasificador: '43110-02', nombreBien: 'Silla Escolar Ergonómica' },
      { idActivo: 4, idCatalogo: 6, codigoClasificador: '43120-01', nombreBien: 'Computadora de Escritorio Completa' },
      { idActivo: 5, idCatalogo: null, codigoClasificador: '43110-02', nombreBien: 'Silla Escolar Ergonómica' }
    ]

    it('debe filtrar activos por idCatalogo numérico exacto', () => {
      const res = filtrarActivos(mockActivos, { filtroBien: 3 })
      expect(res).toHaveLength(2)
      expect(res.every(a => a.idCatalogo === 3)).toBe(true)
    })

    it('debe filtrar por idCatalogo cuando se pasa como idCatalogoBien', () => {
      const res = filtrarActivos(mockActivos, { idCatalogoBien: 6 })
      expect(res).toHaveLength(1)
      expect(res[0].idActivo).toBe(4)
    })

    it('debe aplicar fallback por codigoClasificador o nombreBien si el activo no trae idCatalogo', () => {
      const resClas = filtrarActivos(mockActivos, { filtroBien: '43110-02' })
      expect(resClas).toHaveLength(3) // activos 2, 3 y 5
      expect(resClas.map(a => a.idActivo)).toEqual([2, 3, 5])

      const resNom = filtrarActivos(mockActivos, { filtroBien: 'Silla Escolar Ergonómica' })
      expect(resNom).toHaveLength(3)
    })

    it('debe devolver todos los activos si filtroBien es null, vacío o no definido', () => {
      const resNull = filtrarActivos(mockActivos, { filtroBien: null })
      expect(resNull).toHaveLength(5)

      const resEmpty = filtrarActivos(mockActivos, { filtroBien: '' })
      expect(resEmpty).toHaveLength(5)
    })
  })
})
