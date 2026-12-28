import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { VSelect } from 'vuetify/components'
import RatesPage from '@/pages/admin/rates.vue'
import { Notify } from '@/stores/notification'

global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

const api = vi.hoisted(() => ({ rates: vi.fn(), getAllEditions: vi.fn() }))

vi.mock('@/utils/api.ts', () => api)

const editions = [
  { id: 'e2026', year: 2026, name: 'Confitura 2026', current: true },
  { id: 'e2025', year: 2025, name: 'Confitura 2025', current: false },
]

let appBar: HTMLElement

describe('admin rates page', () => {
  beforeEach(() => {
    // the page teleports its search bar into the layout's #app-bar
    appBar = document.createElement('div')
    appBar.id = 'app-bar'
    document.body.appendChild(appBar)
    api.rates.mockResolvedValue({
      data: [{ presentationId: 'p1', title: 'Loom in anger', speakers: [{ id: 's1', name: 'Ada' }], ratingCount: 3, avgRating: 4.5 }],
      status: 200,
    })
    api.getAllEditions.mockResolvedValue({ data: editions, status: 200 })
  })

  afterEach(() => {
    appBar.remove()
    vi.clearAllMocks()
  })

  it('is a brand page: lowercase heading, no primary button, square line-bordered table', async () => {
    const wrapper = mount(RatesPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    expect(wrapper.get('h1.brand-heading').text()).toBe('ratings & reviews')
    expect(wrapper.findAll('button.bg-primary')).toEqual([])
    expect(wrapper.find('table').element.closest('.brand-table')).not.toBeNull()
    expect(wrapper.find('tbody').text()).toContain('Loom in anger')
  })

  it("opens on the Current Edition and shows a picked past Edition's rates", async () => {
    const wrapper = mount(RatesPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    expect(wrapper.findComponent(VSelect).props('modelValue')).toBe(2026)
    expect(wrapper.get('tbody a').attributes('href')).toBe('/admin/presentation-preview/p1')

    api.rates.mockResolvedValue({ data: [{ presentationId: 'old', title: 'Java 8 in anger' }] })
    await wrapper.findComponent(VSelect).setValue(2025)
    await flushPromises()

    expect(api.rates).toHaveBeenLastCalledWith({ query: { year: 2025 } })
    expect(wrapper.get('tbody').text()).toContain('Java 8 in anger')
    expect(wrapper.get('tbody').text()).not.toContain('Loom in anger')
    expect(wrapper.get('tbody a').attributes('href')).toBe('/admin/presentation-preview/old?year=2025')
  })

  it("says when a picked Edition's rates fail to load, and keeps none of the earlier rows", async () => {
    const notify = vi.spyOn(Notify, 'error').mockImplementation(() => {})
    const wrapper = mount(RatesPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()

    api.rates.mockRejectedValue(new Error('500'))
    await wrapper.findComponent(VSelect).setValue(2025)
    await flushPromises()

    expect(notify).toHaveBeenCalledWith('Failed to load')
    expect(wrapper.get('tbody').text()).toBe('No data available')
  })

  it('says when the Editions fail to load, and still lists the Current one', async () => {
    const notify = vi.spyOn(Notify, 'error').mockImplementation(() => {})
    api.getAllEditions.mockRejectedValue(new Error('500'))
    const wrapper = mount(RatesPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()

    expect(notify).toHaveBeenCalledWith('Failed to load Editions')
    expect(wrapper.get('tbody').text()).toContain('Loom in anger')
  })
})

