import { describe, it, expect } from 'vitest'
import { readFileSync } from 'fs'
import { resolve } from 'path'

describe('Formularios de Infraestructura - Validaciones y formato de Código SIE', () => {
  const infraPath = resolve(__dirname, '../src/views/infraestructura/InfraestructuraView.vue')
  const ambPath = resolve(__dirname, '../src/views/infraestructura/GestionAmbientesView.vue')

  const infraContent = readFileSync(infraPath, 'utf-8')
  const ambContent = readFileSync(ambPath, 'utf-8')

  it('no debe autocompletar con prefijo SIE- en abrirModalNuevoEdificio de InfraestructuraView', () => {
    expect(infraContent).not.toMatch(/formEdificio\.codigoSieInfraestructura\s*=\s*`SIE-\$/)
    expect(infraContent).toContain("formEdificio.codigoSieInfraestructura = ''")
  })

  it('no debe autocompletar con prefijo SIE- en abrirModalNuevoEdificio de GestionAmbientesView', () => {
    expect(ambContent).not.toMatch(/formEdificio\.codigoSieInfraestructura\s*=\s*`SIE-\$/)
    expect(ambContent).toContain("formEdificio.codigoSieInfraestructura = ''")
  })

  it('el placeholder de Código SIE Infraestructura debe ser puramente numérico (sin SIE-)', () => {
    expect(infraContent).toContain('placeholder="Ej. 80730099"')
    expect(infraContent).not.toContain('placeholder="Ej. SIE-80730099"')
    expect(ambContent).toContain('placeholder="Ej. 80730099"')
    expect(ambContent).not.toContain('placeholder="Ej. SIE-80730099"')
  })

  it('debe filtrar caracteres no numéricos al ingresar Código SIE Infraestructura y Académico', () => {
    // Sanitizador de regex \D/g que asegura que solo sea un número
    const sanitizar = (val) => val.replace(/\D/g, '')

    expect(sanitizar('SIE-29481512')).toBe('29481512')
    expect(sanitizar('SIE-80730099')).toBe('80730099')
    expect(sanitizar('ABC 12345678 XYZ')).toBe('12345678')
    expect(sanitizar('80730099')).toBe('80730099')

    expect(infraContent).toContain("replace(/\\D/g, '')")
    expect(ambContent).toContain("replace(/\\D/g, '')")
  })

  it('no debe usar SIE-INFRAESTRUCTURA como fallback de texto', () => {
    expect(ambContent).not.toContain("'SIE-INFRAESTRUCTURA'")
  })
})
