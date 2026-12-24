import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { createTestingPinia } from '@pinia/testing'
import { VBtn, VSelect, VTextField } from 'vuetify/components'
import VoteResultsPage from '@/pages/admin/vote-results.vue'

global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

const api = vi.hoisted(() => ({
  results: vi.fn(),
  setPreSelection: vi.fn(),
  accept: vi.fn(),
  reject: vi.fn(),
  getAllEditions: vi.fn(),
}))

vi.mock('@/utils/api.ts', () => api)

const editions = [
  { id: 'e2026', year: 2026, name: 'Confitura 2026', current: true },
  { id: 'e2025', year: 2025, name: 'Confitura 2025', current: false },
]

let appBar: HTMLElement

describe('admin vote results page', () => {
  beforeEach(() => {
    // the page teleports its search bar into the layout's #app-bar
    appBar = document.createElement('div')
    appBar.id = 'app-bar'
    document.body.appendChild(appBar)
    api.results.mockResolvedValue({
      data: [{
        presentationId: 'p1', title: 'Loom in anger', speakers: [{ id: 's1', name: 'Ada' }], flatSpeakers: 'Ada', flatTags: 'java',
        score: -2, preSelectionStatus: 'PRE_APPROVED', accepted: false, workshop: true,
      }],
      status: 200,
    })
    api.getAllEditions.mockResolvedValue({ data: editions, status: 200 })
  })

  afterEach(() => {
    appBar.remove()
    vi.clearAllMocks()
  })

  it('is a brand page: lowercase heading, one primary "Apply voters" button, square line-bordered table', async () => {
    const wrapper = mount(VoteResultsPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    expect(wrapper.get('h1.brand-heading').text()).toBe('vote results')
    expect(wrapper.findAll('button.bg-primary').map((b) => b.text())).toEqual(['Apply voters'])
    expect(wrapper.find('table').element.closest('.brand-table')).not.toBeNull()
  })

  it('says in words when a speaker already has a pre-approved talk, whatever the row status', async () => {
    api.results.mockResolvedValue({
      data: [{
        presentationId: 'p2', title: 'Second talk', speakers: [{ id: 's1', name: 'Ada' }], flatSpeakers: 'Ada', flatTags: '',
        score: 1, preSelectionStatus: 'NONE', accepted: false, workshop: false, speakerHasPreSelectedPresentation: true,
      }],
      status: 200,
    })
    const wrapper = mount(VoteResultsPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    expect(wrapper.find('tbody tr .v-chip').text()).toBe('Speaker pre-approved')
  })

  it('names the status of a row in words, not only by its colour', async () => {
    const wrapper = mount(VoteResultsPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    const row = wrapper.find('tbody tr').text()
    expect(row).toContain('Pre-approved')
    expect(row).toContain('Reported')
    expect(row).toContain('Workshop')
    expect(row).toContain('-2')
  })

  it("shows a picked past Edition's results as text, with nothing to change them by", async () => {
    localStorage.setItem('vote-results-voters', JSON.stringify([{ name: 'Ada', token: 't1' }]))
    const wrapper = mount(VoteResultsPage, {
      global: { plugins: [createVuetify()], stubs: { RouterLink: { template: '<a class="speaker-link"><slot /></a>' } } },
    })
    await flushPromises()
    const table = () => wrapper.get('tbody')
    const controls = () => [VSelect, VTextField, VBtn].flatMap((c) => wrapper.get('.v-data-table tbody').findAllComponents(c))

    expect(wrapper.findComponent(VSelect).props('modelValue')).toBe(2026)
    expect(controls()).not.toEqual([])
    expect(table().find('.speaker-link').exists()).toBe(true)

    api.results.mockResolvedValue({
      data: [{
        presentationId: 'old', title: 'Java 8 in anger', speakers: [{ id: 's1', name: 'Ada' }, { id: 's2', name: 'Bob' }],
        score: 3, preSelectionStatus: 'IN_RESERVE', preSelectionComment: 'maybe', accepted: true, workshop: false,
      }],
    })
    await wrapper.findComponent(VSelect).setValue(2025)
    await flushPromises()

    expect(api.results).toHaveBeenLastCalledWith({ query: { tokens: ['t1'], year: 2025 } })
    expect(controls()).toEqual([])
    expect(table().find('.speaker-link').exists()).toBe(false)
    expect(table().text()).toContain('Ada, Bob')
    expect(table().text()).toContain('In reserve')
    expect(table().text()).toContain('maybe')
    expect(table().text()).toContain('Accepted')
    expect(table().get('a').attributes('href')).toBe('/admin/presentation-preview/old?year=2025')
    localStorage.clear()
  })

  it('shows a row as accepted as soon as it is accepted', async () => {
    api.accept.mockResolvedValue({})
    const wrapper = mount(VoteResultsPage, { global: { plugins: [createVuetify(), createTestingPinia()] } })
    await flushPromises()
    const status = wrapper.findAll('tbody tr button').find((button) => button.text() === 'Reported')!

    await status.trigger('click')

    expect(status.text()).toBe('Accepted')
  })
})
