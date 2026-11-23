import { describe, it, expect, vi } from 'vitest'

describe('reporteDanosCustodia.spec.js - Pruebas de Custodia Nominal, Validacion de PDF y Manejo de Errores en Reporte de Danos', () => {
  // 1. Calculo estricto de esDirectorCustodio
  describe('Calculo estricto de esDirectorCustodio por usuarioCustodio nominal', () => {
    const calcularEsDirectorCustodio = (activo, usuario) => {
      if (!activo || !usuario?.idUsuario) return false
      return Number(activo.usuarioCustodio) === Number(usuario.idUsuario)
    }

    it('retorna true cuando el usuario logueado coincide exactamente con activo.usuarioCustodio', () => {
      const activo = { idActivo: 101, codigoPatrimonial: '100000000000101', usuarioCustodio: 4 }
      const usuarioDirectorCustodio = { idUsuario: 4, rol: 4, nombres: 'Victor' }

      expect(calcularEsDirectorCustodio(activo, usuarioDirectorCustodio)).toBe(true)
    })

    it('retorna false para Director (Rol 4) que NO es el custodio nominal del activo en aula compartida', () => {
      const activo = { idActivo: 101, codigoPatrimonial: '100000000000101', usuarioCustodio: 4 }
      const usuarioDirectorNocheNoCustodio = { idUsuario: 14, rol: 4, nombres: 'Elena' }

      expect(calcularEsDirectorCustodio(activo, usuarioDirectorNocheNoCustodio)).toBe(false)
    })

    it('retorna false para Secretaria (Rol 5) y Conserje (Rol 6)', () => {
      const activo = { idActivo: 101, codigoPatrimonial: '100000000000101', usuarioCustodio: 4 }
      const secretaria = { idUsuario: 5, rol: 5 }
      const conserje = { idUsuario: 6, rol: 6 }

      expect(calcularEsDirectorCustodio(activo, secretaria)).toBe(false)
      expect(calcularEsDirectorCustodio(activo, conserje)).toBe(false)
    })

    it('retorna false si activo no tiene custodio asignado (null o undefined)', () => {
      const activoSinCustodio = { idActivo: 102, codigoPatrimonial: '100000000000102', usuarioCustodio: null }
      const usuario = { idUsuario: 4, rol: 4 }

      expect(calcularEsDirectorCustodio(activoSinCustodio, usuario)).toBe(false)
    })

    it('maneja correctamente comparacion de tipos String y Number sin falsos negativos', () => {
      const activo = { idActivo: 103, usuarioCustodio: '4' }
      const usuario = { idUsuario: 4 }

      expect(calcularEsDirectorCustodio(activo, usuario)).toBe(true)
    })
  })

  // 2. Validacion de archivos PDF y formato de tamano
  describe('Validacion de archivo PDF y formateo de tamano', () => {
    const procesarArchivoPdf = (file, notifyAdvertencia) => {
      if (file.type !== 'application/pdf' && !file.name.toLowerCase().endsWith('.pdf')) {
        notifyAdvertencia('Solo se admiten documentos en formato PDF.', 'Formato no Válido')
        return null
      }
      if (!file.size || file.size === 0) {
        notifyAdvertencia('El archivo PDF seleccionado está vacío (0 bytes).', 'Archivo Vacío')
        return null
      }
      if (file.size > 15 * 1024 * 1024) {
        notifyAdvertencia('El archivo PDF no debe exceder los 15 MB de tamaño.', 'Archivo Demasiado Grande')
        return null
      }
      return file
    }

    const formatearTamanoArchivo = (bytes) => {
      if (!bytes || bytes <= 0) return '0 KB'
      if (bytes < 1024 * 1024) {
        return `${(bytes / 1024).toFixed(1)} KB`
      }
      return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
    }

    it('rechaza y advierte si el archivo PDF esta vacio (0 bytes)', () => {
      const mockWarn = vi.fn()
      const archivoVacio = { name: 'vacio.pdf', type: 'application/pdf', size: 0 }

      const resultado = procesarArchivoPdf(archivoVacio, mockWarn)

      expect(resultado).toBeNull()
      expect(mockWarn).toHaveBeenCalledWith('El archivo PDF seleccionado está vacío (0 bytes).', 'Archivo Vacío')
    })

    it('rechaza archivos que no sean PDF', () => {
      const mockWarn = vi.fn()
      const archivoImagen = { name: 'foto.jpg', type: 'image/jpeg', size: 1024 }

      const resultado = procesarArchivoPdf(archivoImagen, mockWarn)

      expect(resultado).toBeNull()
      expect(mockWarn).toHaveBeenCalledWith('Solo se admiten documentos en formato PDF.', 'Formato no Válido')
    })

    it('rechaza archivos que excedan 15 MB', () => {
      const mockWarn = vi.fn()
      const archivoGigante = { name: 'pesado.pdf', type: 'application/pdf', size: 16 * 1024 * 1024 }

      const resultado = procesarArchivoPdf(archivoGigante, mockWarn)

      expect(resultado).toBeNull()
      expect(mockWarn).toHaveBeenCalledWith('El archivo PDF no debe exceder los 15 MB de tamaño.', 'Archivo Demasiado Grande')
    })

    it('acepta archivos PDF validos con tamano mayor a 0 y menor a 15 MB', () => {
      const mockWarn = vi.fn()
      const archivoOk = { name: 'informe.pdf', type: 'application/pdf', size: 250 * 1024 }

      const resultado = procesarArchivoPdf(archivoOk, mockWarn)

      expect(resultado).toBe(archivoOk)
      expect(mockWarn).not.toHaveBeenCalled()
    })

    it('formatea tamanos menores a 1 MB en KB en vez de 0.00 MB', () => {
      expect(formatearTamanoArchivo(512)).toBe('0.5 KB')
      expect(formatearTamanoArchivo(100 * 1024)).toBe('100.0 KB')
      expect(formatearTamanoArchivo(0)).toBe('0 KB')
    })

    it('formatea tamanos mayores o iguales a 1 MB en MB con dos decimales', () => {
      expect(formatearTamanoArchivo(1024 * 1024)).toBe('1.00 MB')
      expect(formatearTamanoArchivo(2.5 * 1024 * 1024)).toBe('2.50 MB')
    })
  })

  // 3. Extraccion del mensaje real de error HTTP del backend
  describe('Extraccion del mensaje de error real del backend', () => {
    const extraerMensajeError = (error) => {
      return (
        error.response?.data?.mensaje ||
        error.response?.data?.message ||
        error.response?.data?.error ||
        error.message ||
        'Error al registrar el reporte. Por favor verifique los datos.'
      )
    }

    it('extrae el mensaje de error de error.response.data.mensaje', () => {
      const errorBackend = {
        response: {
          data: {
            mensaje: 'Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.'
          }
        }
      }
      expect(extraerMensajeError(errorBackend)).toBe(
        'Acceso denegado: Solo el custodio asignado a este activo puede remitirlo a la UBM para baja.'
      )
    })

    it('extrae el mensaje de error de error.response.data.message si mensaje no viene', () => {
      const errorBackend = {
        response: {
          data: {
            message: 'El archivo PDF del expediente está vacío (0 bytes)'
          }
        }
      }
      expect(extraerMensajeError(errorBackend)).toBe('El archivo PDF del expediente está vacío (0 bytes)')
    })

    it('extrae el mensaje de error.message para errores de red o javascript', () => {
      const errorRed = new Error('Network Error')
      expect(extraerMensajeError(errorRed)).toBe('Network Error')
    })

    it('usa el texto por defecto solo si no existe ninguna propiedad en el error', () => {
      const errorVacio = {}
      expect(extraerMensajeError(errorVacio)).toBe(
        'Error al registrar el reporte. Por favor verifique los datos.'
      )
    })
  })
})
