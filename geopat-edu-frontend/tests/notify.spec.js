import { describe, it, expect, vi, beforeEach } from 'vitest'

const { mockFire, mockMixin } = vi.hoisted(() => {
  const mockFire = vi.fn().mockResolvedValue({
    isConfirmed: true,
    isDenied: false,
    isDismissed: false,
    value: true
  })
  const mockMixin = vi.fn(() => ({
    fire: mockFire
  }))
  return { mockFire, mockMixin }
})

vi.mock('sweetalert2', () => ({
  default: {
    mixin: (...args) => mockMixin(...args),
    fire: (...args) => mockFire(...args)
  }
}))

import {
  notifyExito,
  notifyError,
  notifyAdvertencia,
  notifyInfo,
  confirmar,
  toast
} from '@/utils/notify'

describe('notify.js - Envoltorio Central de SweetAlert2', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    mockFire.mockResolvedValue({
      isConfirmed: true,
      isDenied: false,
      isDismissed: false,
      value: true
    })
  })

  it('notifyExito debe invocar modal con icon success y parámetros requeridos', async () => {
    await notifyExito('Registro completado', 'Éxito')

    expect(mockFire).toHaveBeenCalledTimes(1)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        icon: 'success',
        title: 'Éxito',
        text: 'Registro completado',
        confirmButtonColor: '#16a34a',
        confirmButtonText: 'Aceptar'
      })
    )
  })

  it('notifyExito debe usar título por defecto si no se especifica', async () => {
    await notifyExito('Proceso terminado')

    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        icon: 'success',
        title: 'Operación exitosa',
        text: 'Proceso terminado'
      })
    )
  })

  it('notifyError debe invocar modal con icon error, color rojo y texto descriptivo', async () => {
    await notifyError('Fallo en la conexión')

    expect(mockFire).toHaveBeenCalledTimes(1)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        icon: 'error',
        title: 'Ocurrió un error',
        text: 'Fallo en la conexión',
        confirmButtonColor: '#dc2626',
        confirmButtonText: 'Entendido'
      })
    )
  })

  it('notifyError debe usar mensaje por defecto si no se proporciona', async () => {
    await notifyError()

    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        icon: 'error',
        text: 'Ha ocurrido un error inesperado. Por favor, reintente.'
      })
    )
  })

  it('notifyAdvertencia debe invocar modal con icon warning y color ámbar', async () => {
    await notifyAdvertencia('Faltan campos obligatorios', 'Cuidado')

    expect(mockFire).toHaveBeenCalledTimes(1)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        icon: 'warning',
        title: 'Cuidado',
        text: 'Faltan campos obligatorios',
        confirmButtonColor: '#d97706',
        confirmButtonText: 'Entendido'
      })
    )
  })

  it('notifyInfo debe invocar modal con icon info y color azul', async () => {
    await notifyInfo('Información de geocerca escolar', 'Aviso')

    expect(mockFire).toHaveBeenCalledTimes(1)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        icon: 'info',
        title: 'Aviso',
        text: 'Información de geocerca escolar',
        confirmButtonColor: '#2563eb',
        confirmButtonText: 'Aceptar'
      })
    )
  })

  it('confirmar debe retornar true cuando el usuario pulsa confirmar', async () => {
    mockFire.mockResolvedValueOnce({ isConfirmed: true })

    const resultado = await confirmar({
      titulo: '¿Eliminar ítem?',
      mensaje: 'Esta acción no se puede deshacer',
      textoConfirmar: 'Sí, eliminar',
      textoCancelar: 'Cancelar',
      peligro: true
    })

    expect(resultado).toBe(true)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '¿Eliminar ítem?',
        text: 'Esta acción no se puede deshacer',
        icon: 'warning',
        confirmButtonColor: '#dc2626',
        confirmButtonText: 'Sí, eliminar',
        cancelButtonText: 'Cancelar',
        showCancelButton: true,
        reverseButtons: true
      })
    )
  })

  it('confirmar debe retornar false cuando el usuario cancela o cierra el modal', async () => {
    mockFire.mockResolvedValueOnce({ isConfirmed: false })

    const resultado = await confirmar({
      titulo: '¿Reubicar activo?',
      mensaje: 'Mover al Aula 102',
      peligro: false
    })

    expect(resultado).toBe(false)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        title: '¿Reubicar activo?',
        text: 'Mover al Aula 102',
        icon: 'question',
        confirmButtonColor: '#2563eb'
      })
    )
  })

  it('toast debe invocar Swal.fire con configuración de notificación flotante no intrusiva', async () => {
    await toast('Activo escaneado correctamente', 'success')

    expect(mockFire).toHaveBeenCalledTimes(1)
    expect(mockFire).toHaveBeenCalledWith(
      expect.objectContaining({
        toast: true,
        position: 'top-end',
        icon: 'success',
        title: 'Activo escaneado correctamente',
        showConfirmButton: false,
        timer: 3000,
        timerProgressBar: true
      })
    )
  })
})
