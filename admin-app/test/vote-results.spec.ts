import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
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
}))

vi.mock('@/utils/api.ts', () => api)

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
})
