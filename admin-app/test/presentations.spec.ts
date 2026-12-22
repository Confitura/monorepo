import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import PresentationsPage from '@/pages/admin/presentations.vue'

global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

const presentations = [
  { id: 'p1', title: 'Loom in anger', flatSpeakers: 'Ada', status: 'accepted', ratingEnabled: true },
  { id: 'p2', title: 'Spring Cleaning', flatSpeakers: 'Bob', status: 'reported', ratingEnabled: false },
]

const api = vi.hoisted(() => ({
  accept: vi.fn(),
  reject: vi.fn(),
  enableRating: vi.fn(),
  disableRating: vi.fn(),
  getAllPresentations: vi.fn(),
}))

vi.mock('@/utils/api.ts', () => api)

let appBar: HTMLElement

describe('admin presentations page', () => {
  beforeEach(() => {
    // the page teleports its search bar into the layout's #app-bar
    appBar = document.createElement('div')
    appBar.id = 'app-bar'
    document.body.appendChild(appBar)
    api.getAllPresentations.mockResolvedValue({ data: presentations, status: 200 })
  })

  afterEach(() => {
    appBar.remove()
    vi.clearAllMocks()
  })

  it('is a brand page: lowercase heading, no primary button, square line-bordered table', async () => {
    const wrapper = mount(PresentationsPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    expect(wrapper.get('h1.brand-heading').text()).toBe('presentations & workshops')
    expect(wrapper.findAll('button.bg-primary')).toEqual([])
    expect(wrapper.find('table').element.closest('.brand-table')).not.toBeNull()
  })

  it('names each status in words', async () => {
    const wrapper = mount(PresentationsPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    const rows = wrapper.findAll('tbody tr')
    expect(rows[0].find('.v-chip').text()).toBe('accepted')
    expect(rows[1].find('.v-chip').text()).toBe('reported')
  })
})
