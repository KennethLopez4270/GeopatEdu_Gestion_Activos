import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import SearchableSelect from '@/components/common/SearchableSelect.vue'

describe('SearchableSelect.vue — Layout adaptable sin truncamiento y ancho inteligente', () => {
  beforeEach(() => {
    Object.defineProperty(window, 'innerWidth', {
      writable: true,
      configurable: true,
      value: 1280
    })
  })

  it('renderiza opciones con badge largo (> 14 chars) en layout vertical apilado (flex-col) sin truncate y con :title descriptivo', async () => {
    const opciones = [
      {
        value: 1,
        label: 'Computadora Portátil Institucional de Laboratorio',
        badge: 'EQUIPOS DE COMPUTACIÓN Y COMUNICACIÓN',
        sublabel: 'Clasificador 43120'
      }
    ]

    const wrapper = mount(SearchableSelect, {
      props: {
        modelValue: 1,
        options: opciones
      }
    })

    // En el trigger cerrado, el badge largo se oculta para no aplastar el nombre, pero el :title conserva el texto completo
    const trigger = wrapper.find('[data-testid="searchable-select-trigger"]')
    expect(trigger.attributes('title')).toContain('Computadora Portátil Institucional de Laboratorio')
    expect(trigger.attributes('title')).toContain('EQUIPOS DE COMPUTACIÓN Y COMUNICACIÓN')
    expect(trigger.text()).not.toContain('EQUIPOS DE COMPUTACIÓN Y COMUNICACIÓN')

    await trigger.trigger('click')
    await wrapper.vm.$nextTick()

    const optBtn = wrapper.find('[data-testid="searchable-select-option"]')
    expect(optBtn.exists()).toBe(true)
    expect(optBtn.attributes('title')).toContain('Computadora Portátil Institucional de Laboratorio')
    expect(optBtn.attributes('title')).toContain('EQUIPOS DE COMPUTACIÓN Y COMUNICACIÓN')

    const content = optBtn.find('[data-testid="option-content"]')
    expect(content.classes()).toContain('flex-col')

    const label = optBtn.find('[data-testid="option-label"]')
    expect(label.text()).toBe('Computadora Portátil Institucional de Laboratorio')
    expect(label.classes()).toContain('whitespace-normal')
    expect(label.classes()).not.toContain('truncate')

    const badge = optBtn.find('[data-testid="option-badge"]')
    expect(badge.text()).toBe('EQUIPOS DE COMPUTACIÓN Y COMUNICACIÓN')
    expect(badge.classes()).toContain('whitespace-normal')
  })

  it('renderiza opciones con badge corto (<= 14 chars) en layout horizontal con nombre completo (whitespace-normal, sin truncate)', async () => {
    const opciones = [
      {
        value: 2,
        label: 'Impresora Multifuncional Láser de Alto Rendimiento',
        badge: 'CAT. 2'
      }
    ]

    const wrapper = mount(SearchableSelect, {
      props: {
        modelValue: 2,
        options: opciones
      }
    })

    // Badge corto sí se muestra en el trigger
    const trigger = wrapper.find('[data-testid="searchable-select-trigger"]')
    expect(trigger.text()).toContain('CAT. 2')

    await trigger.trigger('click')
    await wrapper.vm.$nextTick()

    const optBtn = wrapper.find('[data-testid="searchable-select-option"]')
    const content = optBtn.find('[data-testid="option-content"]')
    expect(content.classes()).not.toContain('flex-col')

    const label = optBtn.find('[data-testid="option-label"]')
    expect(label.text()).toBe('Impresora Multifuncional Láser de Alto Rendimiento')
    expect(label.classes()).toContain('whitespace-normal')
    expect(label.classes()).not.toContain('truncate')

    const badge = optBtn.find('[data-testid="option-badge"]')
    expect(badge.text()).toBe('CAT. 2')
    expect(badge.classes()).toContain('shrink-0')
  })

  it('aplica ancho mínimo legible (>= 320px) cuando el trigger es angosto y el viewport lo permite', async () => {
    const wrapper = mount(SearchableSelect, {
      props: {
        modelValue: null,
        options: [{ value: 1, label: 'Opción de prueba' }]
      }
    })

    vi.spyOn(wrapper.element, 'getBoundingClientRect').mockReturnValue({
      top: 100,
      bottom: 140,
      left: 50,
      right: 230,
      width: 180,
      height: 40
    })

    await wrapper.find('[data-testid="searchable-select-trigger"]').trigger('click')
    await wrapper.vm.$nextTick()

    const dropdown = wrapper.find('[data-testid="searchable-select-dropdown"]')
    expect(dropdown.exists()).toBe(true)
    expect(dropdown.element.style.width).toBe('320px')
    expect(dropdown.element.style.left).toBe('0px')
  })

  it('ajusta left para evitar desborde horizontal cuando el trigger está cerca del borde derecho del viewport', async () => {
    // 1. Modo teleportToBody
    const wrapperTeleport = mount(SearchableSelect, {
      props: {
        modelValue: null,
        teleportToBody: true,
        options: [{ value: 1, label: 'Opción borde derecho' }]
      },
      attachTo: document.body
    })

    vi.spyOn(wrapperTeleport.element, 'getBoundingClientRect').mockReturnValue({
      top: 100,
      bottom: 140,
      left: 1120,
      right: 1260,
      width: 140,
      height: 40
    })

    await wrapperTeleport.find('[data-testid="searchable-select-trigger"]').trigger('click')
    await wrapperTeleport.vm.$nextTick()

    const dropdownTeleport = document.body.querySelector('[data-testid="searchable-select-dropdown"]')
    expect(dropdownTeleport).not.toBeNull()
    expect(dropdownTeleport.style.width).toBe('320px')
    // 1280 - 320 - 12 = 948px
    expect(dropdownTeleport.style.left).toBe('948px')
    wrapperTeleport.unmount()

    // 2. Modo inline (position: absolute)
    const wrapperInline = mount(SearchableSelect, {
      props: {
        modelValue: null,
        teleportToBody: false,
        options: [{ value: 1, label: 'Opción borde derecho inline' }]
      }
    })

    vi.spyOn(wrapperInline.element, 'getBoundingClientRect').mockReturnValue({
      top: 100,
      bottom: 140,
      left: 1120,
      right: 1260,
      width: 140,
      height: 40
    })

    await wrapperInline.find('[data-testid="searchable-select-trigger"]').trigger('click')
    await wrapperInline.vm.$nextTick()

    const dropdownInline = wrapperInline.find('[data-testid="searchable-select-dropdown"]')
    expect(dropdownInline.element.style.width).toBe('320px')
    // Desplazamiento negativo: -(1120 + 320 - (1280 - 12)) = -172px
    expect(dropdownInline.element.style.left).toBe('-172px')
  })
})
