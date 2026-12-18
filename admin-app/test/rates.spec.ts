import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import RatesPage from '@/pages/admin/rates.vue'

global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

const api = vi.hoisted(() => ({ rates: vi.fn() }))

vi.mock('@/utils/api.ts', () => api)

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
})
