import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { setActivePinia, createPinia } from 'pinia'
import router from '@/router/index.js'
import { useAuthStore } from '@/store/authStore'
import {
  evaluarVisibilidadConmutador,
  esModoSalienteFila,
  evaluarPermisosOperacionActivo
} from '@/utils/filtrosInventario'
import {
  limpiarAsignacionesVacias,
  evaluarEstadoTablaEnVivo,
  construirFilasParaValidacion,
  precargarTablaDesdePlantilla,
  pareceCarnetIdentidad,
  resolverFilasNoRecuperablesTrasAlta
} from '@/utils/reasignacionDirectoresHelper'
import ReasignacionDirectoresView from '@/views/ubm/ReasignacionDirectoresView.vue'

const mocksService = vi.hoisted(() => ({
  obtenerUnidades: vi.fn(),
  obtenerDirectoresDisponibles: vi.fn(),
  obtenerHistorial: vi.fn(),
  validarArchivo: vi.fn(),
  validarLote: vi.fn(),
  ejecutarReasignacion: vi.fn(),
  descargarPlantillaCsv: vi.fn(),
  descargarPlantillaXlsx: vi.fn()
}))

const mocksSeguridad = vi.hoisted(() => ({
  registrarUsuario: vi.fn()
}))

vi.mock('@/services/reasignacionService', () => ({
  default: mocksService,
  reasignacionService: mocksService
}))

vi.mock('@/services/seguridadService', () => ({
  default: mocksSeguridad,
  seguridadService: mocksSeguridad
}))

vi.mock('@/utils/notify', () => ({
  notifyExito: vi.fn(),
  notifyError: vi.fn(),
  notifyAdvertencia: vi.fn()
}))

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
      const esValidoParaEjecutar = errores === 0 && validos > 0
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

    it('NO permite ejecución cuando solo existen filas SIN_CAMBIO sin modificaciones efectivas', () => {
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
      expect(resumen.esValidoParaEjecutar).toBe(false)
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

  // 4. Evaluación en vivo de tabla, duplicados, rotaciones cruzadas y precarga no bloqueante
  describe('reasignacionDirectoresHelper - Evaluación en vivo y Precarga de Plantilla', () => {
    const unidadesBase = [
      { idUe: 1, codigoSieAcademico: '80730091', nombreColegio: 'U.E. Copacabana', ciDirectorActual: '4000004', totalActivosCustodioActual: 8 },
      { idUe: 2, codigoSieAcademico: '80730092', nombreColegio: 'U.E. Simón Bolívar', ciDirectorActual: '7000007', totalActivosCustodioActual: 5 },
      { idUe: 3, codigoSieAcademico: '80730093', nombreColegio: 'U.E. Murillo', ciDirectorActual: '9000009', totalActivosCustodioActual: 0 }
    ]

    it('detecta duplicado en 2+ U.E. del lote marcando TODAS las filas implicadas con el colegio en conflicto', () => {
      const res = evaluarEstadoTablaEnVivo(unidadesBase, { 1: '1111111', 2: '1111111' })

      expect(res.totalFilasConConflicto).toBe(2)
      expect(res.porUe[1].estado).toBe('DUPLICADO')
      expect(res.porUe[2].estado).toBe('DUPLICADO')
      expect(res.porUe[1].colegiosConflicto[0]).toContain('U.E. Simón Bolívar (SIE: 80730092)')
      expect(res.porUe[2].colegiosConflicto[0]).toContain('U.E. Copacabana (SIE: 80730091)')
    })

    it('detecta director titular de otra U.E. no liberada marcando ambas filas implicadas', () => {
      const res = evaluarEstadoTablaEnVivo(unidadesBase, { 1: '7000007' })

      expect(res.porUe[1].estado).toBe('TITULAR_OCUPADO')
      expect(res.porUe[1].tieneConflicto).toBe(true)
      expect(res.porUe[1].colegiosConflicto[0]).toContain('80730092')
      expect(res.porUe[2].estado).toBe('CONFLICTO_TITULAR_ACTUAL')
      expect(res.porUe[2].tieneConflicto).toBe(true)
      expect(res.porUe[2].colegiosConflicto[0]).toContain('80730091')
    })

    it('soporta rotación cruzada de 3 colegios sin falsos conflictos', () => {
      const res = evaluarEstadoTablaEnVivo(unidadesBase, {
        1: '7000007',
        2: '9000009',
        3: '4000004'
      })

      expect(res.totalFilasConConflicto).toBe(0)
      expect(res.totalValidosEnVivo).toBe(3)
      expect(res.totalCambiosEfectivos).toBe(3)
      expect(res.porUe[1].esCambioCruzado).toBe(true)
      expect(res.porUe[2].esCambioCruzado).toBe(true)
      expect(res.porUe[3].esCambioCruzado).toBe(true)
    })

    it('advierte "Ya es el titular actual (sin cambio)", lo excluye de cambios efectivos y limpia nulos', () => {
      const limpias = limpiarAsignacionesVacias({ 1: '4000004', 2: null, 3: '   ' })
      expect(limpias).toEqual({ 1: '4000004' })

      const estado = evaluarEstadoTablaEnVivo(unidadesBase, { 1: '4000004', 2: null })
      expect(estado.porUe[1].estado).toBe('SIN_CAMBIO')
      expect(estado.porUe[1].mensaje).toBe('Ya es el titular actual (sin cambio)')
      expect(estado.totalCambiosEfectivos).toBe(0)
      expect(estado.totalSinCambioEnVivo).toBe(1)

      const filasPayload = construirFilasParaValidacion(unidadesBase, { 1: '4000004', 2: null })
      expect(filasPayload).toEqual([])
    })

    it('precarga asignaciones válidas desde plantilla en tabla y separa filas no recuperables y U.E. no mencionadas', () => {
      const respuestaApi = {
        totalFilas: 2,
        totalValidos: 1,
        totalSinCambio: 0,
        totalErrores: 1,
        esValidoParaEjecutar: false,
        totalNoRecuperables: 1,
        filasNoRecuperables: [
          {
            numeroFila: 3,
            codigoSie: '99999999',
            ciDirectorNuevo: '7000007',
            estadoValidacion: 'ERROR',
            mensaje: 'Unidad Educativa no encontrada con código SIE: 99999999'
          }
        ],
        totalUesNoMencionadas: 2,
        uesNoMencionadas: [
          'U.E. Simón Bolívar (SIE: 80730092)',
          'U.E. Murillo (SIE: 80730093)'
        ],
        filas: [
          {
            numeroFila: 2,
            idUe: 1,
            codigoSie: '80730091',
            idDirectorNuevo: 7,
            ciDirectorNuevo: '7000007',
            estadoValidacion: 'VALIDO'
          },
          {
            numeroFila: 3,
            idUe: null,
            codigoSie: '99999999',
            idDirectorNuevo: null,
            ciDirectorNuevo: '7000007',
            estadoValidacion: 'ERROR',
            mensaje: 'Unidad Educativa no encontrada con código SIE: 99999999'
          }
        ]
      }

      const { asignacionesCargadas, resumenPlantilla } = precargarTablaDesdePlantilla(
        respuestaApi,
        unidadesBase,
        'rotacion.xlsx'
      )

      expect(asignacionesCargadas).toEqual({ 1: '7000007' })
      expect(resumenPlantilla.totalCargadasEnTabla).toBe(1)
      expect(resumenPlantilla.totalNoRecuperables).toBe(1)
      expect(resumenPlantilla.filasNoRecuperables[0].numeroFila).toBe(3)
      expect(resumenPlantilla.totalUesNoMencionadas).toBe(2)
    })
  })

  // 5. Pruebas de componente ReasignacionDirectoresView.vue
  describe('ReasignacionDirectoresView.vue - Carga de Plantilla en Tabla y Control de Duplicados', () => {
    const unidadesMock = [
      {
        idUe: 1,
        codigoSieAcademico: '80730091',
        nombreColegio: 'U.E. Copacabana',
        turno: 1,
        nombreEdificio: 'Edificio Copacabana',
        idDirectorActual: 4,
        nombreDirectorActual: 'Víctor Hugo Morales',
        ciDirectorActual: '4000004',
        totalActivosCustodioActual: 10,
        tieneRelevoAbierto: false
      },
      {
        idUe: 2,
        codigoSieAcademico: '80730092',
        nombreColegio: 'U.E. Simón Bolívar',
        turno: 1,
        nombreEdificio: 'Edificio Bolívar',
        idDirectorActual: 7,
        nombreDirectorActual: 'Carlos Condori',
        ciDirectorActual: '7000007',
        totalActivosCustodioActual: 4,
        tieneRelevoAbierto: true,
        idRelevoAbierto: 15
      }
    ]

    const directoresMock = [
      { idUsuario: 4, carnetIdentidad: '4000004', nombres: 'Víctor Hugo', apellidos: 'Morales', rol: 4 },
      { idUsuario: 7, carnetIdentidad: '7000007', nombres: 'Carlos', apellidos: 'Condori', rol: 4 },
      { idUsuario: 9, carnetIdentidad: '9000009', nombres: 'Elena', apellidos: 'Mamani', rol: 4 }
    ]

    beforeEach(() => {
      vi.clearAllMocks()
      mocksService.obtenerUnidades.mockResolvedValue(unidadesMock)
      mocksService.obtenerDirectoresDisponibles.mockResolvedValue(directoresMock)
      mocksService.obtenerHistorial.mockResolvedValue([])
    })

    it('al subir plantilla muestra botón "Cargar Plantilla en Tabla", precarga tabla sin saltar a vista previa y muestra resumen no bloqueante', async () => {
      mocksService.validarArchivo.mockResolvedValue({
        totalFilas: 2,
        totalValidos: 1,
        totalSinCambio: 0,
        totalErrores: 1,
        esValidoParaEjecutar: false,
        totalNoRecuperables: 1,
        filasNoRecuperables: [
          {
            numeroFila: 3,
            codigoSie: '99999999',
            ciDirectorNuevo: '9000009',
            estadoValidacion: 'ERROR',
            mensaje: 'Unidad Educativa no encontrada con código SIE: 99999999'
          }
        ],
        totalUesNoMencionadas: 1,
        uesNoMencionadas: ['U.E. Simón Bolívar (SIE: 80730092)'],
        filas: [
          {
            numeroFila: 2,
            idUe: 1,
            codigoSie: '80730091',
            idDirectorNuevo: 9,
            ciDirectorNuevo: '9000009',
            estadoValidacion: 'VALIDO'
          },
          {
            numeroFila: 3,
            idUe: null,
            codigoSie: '99999999',
            idDirectorNuevo: null,
            ciDirectorNuevo: '9000009',
            estadoValidacion: 'ERROR',
            mensaje: 'Unidad Educativa no encontrada con código SIE: 99999999'
          }
        ]
      })

      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      const file = new File(['codigo_sie,ci_director_nuevo\n80730091,9000009\n'], 'rotacion.csv', { type: 'text/csv' })
      const fileInput = wrapper.find('input[type="file"]')
      Object.defineProperty(fileInput.element, 'files', { value: [file] })
      await fileInput.trigger('change')

      const btnCargar = wrapper.findAll('button').find(b => b.text().includes('Cargar Plantilla en Tabla'))
      expect(btnCargar).toBeTruthy()
      await btnCargar.trigger('click')
      await flushPromises()

      // Permanece en Pestaña 1 y renderiza el resumen no bloqueante con filas no recuperables y U.E. omitidas
      expect(wrapper.text()).toContain('Resumen de Plantilla Cargada en Tabla')
      expect(wrapper.text()).toContain('Unidad Educativa no encontrada con código SIE: 99999999')
      expect(wrapper.text()).toContain('#3')
      expect(wrapper.text()).toContain('Cambios efectivos en tabla: 1')
      expect(wrapper.text()).toContain('Validar Cambios de Tabla y Ver Vista Previa')
    })

    it('al seleccionar 2+ colegios no muestra selector para asignar un mismo director a múltiples colegios', async () => {
      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      const checkboxes = wrapper.findAll('tbody input[type="checkbox"]')
      expect(checkboxes.length).toBe(2)

      await checkboxes[0].trigger('change')
      await checkboxes[1].trigger('change')

      expect(wrapper.text()).toContain('2 colegios seleccionados')
      expect(wrapper.text()).toContain('Limpiar Propuestas')
      expect(wrapper.text()).not.toContain('Asignar Director a esta U.E...')
    })

    it('detecta CI vs nombre y resuelve filas no recuperables tras alta rápida', () => {
      expect(pareceCarnetIdentidad('7000007')).toBe(true)
      expect(pareceCarnetIdentidad('7654321LP')).toBe(true)
      expect(pareceCarnetIdentidad('Carlos Condori')).toBe(false)

      const filaOrigen = { numeroFila: 2, codigoSie: '80730091', ciDirectorNuevo: '8888888', ciNoRegistrado: true }
      const resumen = {
        totalNoRecuperables: 3,
        filasNoRecuperables: [
          filaOrigen,
          { numeroFila: 3, codigoSie: '80730092', ciDirectorNuevo: '8888889', ciNoRegistrado: true },
          { numeroFila: 4, codigoSie: '99999999', ciDirectorNuevo: '7000007', ciNoRegistrado: false }
        ]
      }

      // Incluso si el operador corrigió el CI en el modal (8888888 -> 8888889), remueve la fila origen y la que coincide con el CI creado
      const actualizado = resolverFilasNoRecuperablesTrasAlta(resumen, { filaOrigen, ciCreado: '8888889' })
      expect(actualizado.totalNoRecuperables).toBe(1)
      expect(actualizado.filasNoRecuperables[0].numeroFila).toBe(4)
    })

    it('alta rápida desde filas no recuperables: precarga CI + Rol 4, permite corregir CI, auto-asigna y conserva resto de la tabla', async () => {
      mocksService.validarArchivo.mockResolvedValue({
        totalFilas: 2,
        totalValidos: 1,
        totalSinCambio: 0,
        totalErrores: 1,
        esValidoParaEjecutar: false,
        totalNoRecuperables: 1,
        filasNoRecuperables: [
          {
            numeroFila: 3,
            idUe: 1,
            codigoSie: '80730091',
            nombreColegio: 'U.E. Copacabana',
            ciDirectorNuevo: '8888888',
            ciNoRegistrado: true,
            motivoError: 'CI_NO_REGISTRADO',
            estadoValidacion: 'ERROR',
            mensaje: 'Director no registrado; debe registrarse primero en Gestión de Usuarios'
          }
        ],
        totalUesNoMencionadas: 0,
        uesNoMencionadas: [],
        filas: [
          {
            numeroFila: 2,
            idUe: 2,
            codigoSie: '80730092',
            idDirectorNuevo: 9,
            ciDirectorNuevo: '9000009',
            estadoValidacion: 'VALIDO'
          },
          {
            numeroFila: 3,
            idUe: 1,
            codigoSie: '80730091',
            nombreColegio: 'U.E. Copacabana',
            idDirectorNuevo: null,
            ciDirectorNuevo: '8888888',
            ciNoRegistrado: true,
            motivoError: 'CI_NO_REGISTRADO',
            estadoValidacion: 'ERROR',
            mensaje: 'Director no registrado; debe registrarse primero en Gestión de Usuarios'
          }
        ]
      })

      const directorNuevo = {
        idUsuario: 20,
        carnetIdentidad: '8888889',
        nombres: 'Sonia',
        apellidos: 'Quispe',
        rol: 4,
        idUe: null,
        marcaBaja: false
      }
      mocksSeguridad.registrarUsuario.mockResolvedValue(directorNuevo)
      mocksService.obtenerDirectoresDisponibles
        .mockResolvedValueOnce(directoresMock)
        .mockResolvedValueOnce([...directoresMock, directorNuevo])

      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      const file = new File(['codigo_sie,ci_director_nuevo\n'], 'rotacion.csv', { type: 'text/csv' })
      const fileInput = wrapper.find('input[type="file"]')
      Object.defineProperty(fileInput.element, 'files', { value: [file] })
      await fileInput.trigger('change')

      const btnCargar = wrapper.findAll('button').find(b => b.text().includes('Cargar Plantilla en Tabla'))
      await btnCargar.trigger('click')
      await flushPromises()

      expect(wrapper.text()).toContain('No existe un director registrado con el CI 8888888')
      const btnCrear = wrapper.find('[data-testid="btn-crear-director-plantilla"]')
      expect(btnCrear.exists()).toBe(true)
      expect(btnCrear.text()).toContain('+ Crear director y asignar')

      await btnCrear.trigger('click')
      await flushPromises()

      // Modal abierto con CI precargado y Rol fijado en 4
      const inputCi = wrapper.find('[data-testid="modal-director-ci"]')
      const selectRol = wrapper.find('[data-testid="modal-director-rol"]')
      expect(inputCi.element.value).toBe('8888888')
      expect(selectRol.element.value).toBe('4')
      expect(selectRol.attributes('disabled')).toBeDefined()

      // Corregir CI dentro del modal y completar nombres/apellidos
      await inputCi.setValue('8888889')
      await wrapper.find('[data-testid="modal-director-nombres"]').setValue('Sonia')
      await wrapper.find('[data-testid="modal-director-apellidos"]').setValue('Quispe')
      await wrapper.find('form').trigger('submit')
      await flushPromises()

      expect(mocksSeguridad.registrarUsuario).toHaveBeenCalledWith(expect.objectContaining({
        carnetIdentidad: '8888889',
        nombres: 'Sonia',
        apellidos: 'Quispe',
        rol: 4,
        idUe: null,
        permitirSinUe: true
      }))

      // Conserva la fila previa (UE 2 -> 9000009) y suma la nueva asignación automática (UE 1 -> 8888889)
      expect(wrapper.text()).toContain('Cambios efectivos en tabla: 2')
      expect(wrapper.text()).toContain('Sonia Quispe (CI: 8888889)')
      expect(wrapper.find('[data-testid="btn-crear-director-plantilla"]').exists()).toBe(false)
    })

    it('SearchableSelect ofrece crear director cuando no hay coincidencias, precarga CI buscado y auto-asigna en la fila', async () => {
      const directorNuevo = {
        idUsuario: 21,
        carnetIdentidad: '7777777',
        nombres: 'Luis',
        apellidos: 'Vargas',
        rol: 4,
        idUe: null,
        marcaBaja: false
      }
      mocksSeguridad.registrarUsuario.mockResolvedValue(directorNuevo)
      mocksService.obtenerDirectoresDisponibles
        .mockResolvedValueOnce(directoresMock)
        .mockResolvedValueOnce([...directoresMock, directorNuevo])

      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      // Abrir SearchableSelect de la fila 1 (UE 1) y escribir un CI inexistente
      const primeraFila = wrapper.find('tr[data-ue-id="1"]')
      await primeraFila.find('.cursor-pointer').trigger('click')
      await flushPromises()

      const inputBuscador = primeraFila.find('input[type="text"]')
      await inputBuscador.setValue('7777777')
      await flushPromises()

      const btnCrearSelect = primeraFila.find('[data-testid="btn-crear-director-select"]')
      expect(btnCrearSelect.exists()).toBe(true)
      expect(btnCrearSelect.text()).toContain('+ No existe este director. ¿Desea crearlo?')

      await btnCrearSelect.trigger('click')
      await flushPromises()

      expect(wrapper.find('[data-testid="modal-director-ci"]').element.value).toBe('7777777')
      await wrapper.find('[data-testid="modal-director-nombres"]').setValue('Luis')
      await wrapper.find('[data-testid="modal-director-apellidos"]').setValue('Vargas')
      await wrapper.find('form').trigger('submit')
      await flushPromises()

      expect(wrapper.text()).toContain('Cambios efectivos en tabla: 1')
      expect(wrapper.find('tr[data-ue-id="1"]').text()).toContain('Luis Vargas (CI: 7777777)')
    })

    it('botón "Ir a [Nombre U.E.]" en alerta de rotación limpia filtros, cambia a la página destino y resalta la fila', async () => {
      const muchasUes = Array.from({ length: 25 }, (_, i) => ({
        idUe: i + 1,
        codigoSieAcademico: String(80730001 + i),
        nombreColegio: `U.E. Colegio ${i + 1}`,
        turno: 1,
        nombreEdificio: `Edificio ${i + 1}`,
        idDirectorActual: 100 + i,
        nombreDirectorActual: `Director ${i + 1}`,
        ciDirectorActual: String(5000001 + i),
        totalActivosCustodioActual: 2,
        tieneRelevoAbierto: false
      }))
      const muchosDirectores = muchasUes.map(u => ({
        idUsuario: u.idDirectorActual,
        carnetIdentidad: u.ciDirectorActual,
        nombres: 'Director',
        apellidos: String(u.idUe),
        rol: 4
      }))

      mocksService.obtenerUnidades.mockResolvedValue(muchasUes)
      mocksService.obtenerDirectoresDisponibles.mockResolvedValue(muchosDirectores)

      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      // En UE 1 (página 1), seleccionar al titular actual de UE 25 (página 2)
      const fila1 = wrapper.find('tr[data-ue-id="1"]')
      await fila1.find('.cursor-pointer').trigger('click')
      await flushPromises()

      const buscadorSelect = fila1.find('input[type="text"]')
      await buscadorSelect.setValue('5000025')
      await flushPromises()

      const opcionDir25 = fila1.findAll('button').find(b => b.text().includes('5000025'))
      expect(opcionDir25).toBeTruthy()
      await opcionDir25.trigger('click')
      await flushPromises()

      // Debe aparecer el botón "Ir a U.E. Colegio 25"
      const btnIr = fila1.find('[data-testid="btn-ir-a-ue"]')
      expect(btnIr.exists()).toBe(true)
      expect(btnIr.text()).toContain('Ir a U.E. Colegio 25')

      // UE 25 aún no está visible en página 1
      expect(wrapper.find('tr[data-ue-id="25"]').exists()).toBe(false)

      // Al pulsar "Ir a U.E. Colegio 25", cambia a página 2 y resalta la fila 25
      await btnIr.trigger('click')
      await flushPromises()

      const fila25 = wrapper.find('tr[data-ue-id="25"]')
      expect(fila25.exists()).toBe(true)
      expect(fila25.classes()).toContain('ring-sky-500')
    })

    it('recalcula totalCargadasEnTabla y totalValidasCargadas tras alta rápida desde plantilla (sin quedar 0 / 0 / 11)', () => {
      const resumenInicial = {
        nombreArchivo: 'rotacion_13.csv',
        totalFilasArchivo: 2,
        totalCargadasEnTabla: 0,
        totalValidasCargadas: 0,
        totalSinCambioCargadas: 0,
        totalConflictosCargados: 0,
        totalNoRecuperables: 2,
        filasNoRecuperables: [
          { numeroFila: 2, idUe: 1, codigoSie: '80730091', ciDirectorNuevo: '9000101', ciNoRegistrado: true },
          { numeroFila: 3, idUe: 2, codigoSie: '80730092', ciDirectorNuevo: '9000102', ciNoRegistrado: true }
        ],
        totalUesNoMencionadas: 11,
        uesNoMencionadas: Array.from({ length: 11 }, (_, i) => `U.E. ${i + 3}`)
      }

      const paso1 = resolverFilasNoRecuperablesTrasAlta(resumenInicial, {
        filaOrigen: resumenInicial.filasNoRecuperables[0],
        ciCreado: '9000101',
        asignacionesManuales: { 1: '9000101' }
      })
      expect(paso1.totalCargadasEnTabla).toBe(1)
      expect(paso1.totalValidasCargadas).toBe(1)
      expect(paso1.totalNoRecuperables).toBe(1)
      expect(paso1.uesResueltas).toEqual([1])

      const paso2 = resolverFilasNoRecuperablesTrasAlta(paso1, {
        filaOrigen: paso1.filasNoRecuperables[0],
        ciCreado: '9000102',
        asignacionesManuales: { 1: '9000101', 2: '9000102' }
      })
      expect(paso2.totalCargadasEnTabla).toBe(2)
      expect(paso2.totalValidasCargadas).toBe(2)
      expect(paso2.totalNoRecuperables).toBe(0)
      expect(paso2.totalUesNoMencionadas).toBe(11)
      expect(paso2.uesResueltas).toEqual([2])
    })

    it('detecta conflicto en vivo RELEVO_ABIERTO en evaluarEstadoTablaEnVivo y explica bloqueo en rotación cruzada', () => {
      const uesConRelevo = [
        { idUe: 1, codigoSieAcademico: '80730091', nombreColegio: 'U.E. Copacabana', ciDirectorActual: '4000004', tieneRelevoAbierto: true, idRelevoAbierto: 42 },
        { idUe: 2, codigoSieAcademico: '80730092', nombreColegio: 'U.E. Simón Bolívar', ciDirectorActual: '7000007', tieneRelevoAbierto: false }
      ]

      const estado = evaluarEstadoTablaEnVivo(uesConRelevo, {
        1: '7000007',
        2: '4000004'
      })

      expect(estado.porUe[1].estado).toBe('RELEVO_ABIERTO')
      expect(estado.porUe[1].tieneConflicto).toBe(true)
      expect(estado.porUe[1].mensaje).toContain('#42')
      expect(estado.porUe[2].estado).toBe('TITULAR_OCUPADO')
      expect(estado.porUe[2].tieneConflicto).toBe(true)
      expect(estado.porUe[2].mensaje.toLowerCase()).toContain('relevo de custodia abierto')
      expect(estado.totalFilasConConflicto).toBe(2)
    })

    it('soporta rotación cruzada de 2 y 3 colegios y envía únicamente { codigoSie, ciDirectorNuevo } limpios al ejecutar', async () => {
      const tresUes = [
        { idUe: 1, codigoSieAcademico: '80730091', nombreColegio: 'U.E. Copacabana', turno: 1, idDirectorActual: 4, nombreDirectorActual: 'Víctor Hugo Morales', ciDirectorActual: '4000004', totalActivosCustodioActual: 5, tieneRelevoAbierto: false },
        { idUe: 2, codigoSieAcademico: '80730092', nombreColegio: 'U.E. Simón Bolívar', turno: 1, idDirectorActual: 7, nombreDirectorActual: 'Carlos Condori', ciDirectorActual: '7000007', totalActivosCustodioActual: 3, tieneRelevoAbierto: false },
        { idUe: 3, codigoSieAcademico: '80730093', nombreColegio: 'U.E. Murillo', turno: 1, idDirectorActual: 9, nombreDirectorActual: 'Elena Mamani', ciDirectorActual: '9000009', totalActivosCustodioActual: 0, tieneRelevoAbierto: false }
      ]

      // Rotación 2 colegios (A <-> B) en vivo sin conflictos
      const rot2 = evaluarEstadoTablaEnVivo(tresUes, { 1: '7000007', 2: '4000004' })
      expect(rot2.totalFilasConConflicto).toBe(0)
      expect(rot2.totalValidosEnVivo).toBe(2)
      expect(rot2.porUe[1].esCambioCruzado).toBe(true)
      expect(rot2.porUe[2].esCambioCruzado).toBe(true)

      mocksService.obtenerUnidades.mockResolvedValue(tresUes)
      mocksService.obtenerDirectoresDisponibles.mockResolvedValue(directoresMock)
      mocksService.validarLote.mockResolvedValue({
        totalFilas: 3,
        totalValidos: 3,
        totalSinCambio: 0,
        totalErrores: 0,
        esValidoParaEjecutar: true,
        filas: [
          { codigoSie: '80730091', ciDirectorNuevo: '7000007', estadoValidacion: 'VALIDO', esCambioCruzado: true, mensaje: 'OK', idUe: 1 },
          { codigoSie: '80730092', ciDirectorNuevo: '9000009', estadoValidacion: 'VALIDO', esCambioCruzado: true, mensaje: 'OK', idUe: 2 },
          { codigoSie: '80730093', ciDirectorNuevo: '4000004', estadoValidacion: 'VALIDO', esCambioCruzado: true, mensaje: 'OK', idUe: 3 }
        ]
      })
      mocksService.ejecutarReasignacion.mockResolvedValue({
        totalReasignados: 3,
        totalRelevosCreados: 2,
        totalSinRelevo: 1,
        mensaje: 'Se reasignaron 3 directores exitosamente.'
      })

      const wrapper = mount(ReasignacionDirectoresView)
      await flushPromises()

      wrapper.vm.asignacionesManuales = { 1: '7000007', 2: '9000009', 3: '4000004' }
      await flushPromises()

      await wrapper.vm.validarAsignacionesManuales()
      await flushPromises()

      await wrapper.vm.ejecutarReasignacionFinal()
      await flushPromises()

      expect(mocksService.ejecutarReasignacion).toHaveBeenCalledTimes(1)
      const payloadEnviado = mocksService.ejecutarReasignacion.mock.calls[0][0]
      expect(payloadEnviado.filas).toEqual([
        { codigoSie: '80730091', ciDirectorNuevo: '7000007' },
        { codigoSie: '80730092', ciDirectorNuevo: '9000009' },
        { codigoSie: '80730093', ciDirectorNuevo: '4000004' }
      ])
    })
  })
})
