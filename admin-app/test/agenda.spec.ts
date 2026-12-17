import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import AgendaPage from '@/pages/admin/agenda.vue'

global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

const api = vi.hoisted(() => ({
  getAllDays: vi.fn(),
  updateDay: vi.fn(),
  saveDay: vi.fn(),
  deleteDay: vi.fn(),
}))

vi.mock('@/utils/api.ts', () => api)
vi.mock('@/components/admin/agenda-editor.vue', () => ({ default: { template: '<div />' } }))

describe('admin agenda page', () => {
  it('is a brand page: lowercase heading, one primary "Add day" button, the date in mono', async () => {
    api.getAllDays.mockResolvedValue({ data: [{ id: 'day-1', label: 'Friday', date: '2026-09-25', displayOrder: 1 }] })
    const wrapper = mount(AgendaPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()

    expect(wrapper.get('h1.brand-heading').text()).toBe('agenda')
    expect(wrapper.findAll('button.bg-primary').map((b) => b.text())).toEqual(['Add day'])
    expect(wrapper.get('.mono').text()).toBe('2026-09-25')
    wrapper.unmount()
  })
})
