import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { VBtn, VSelect } from 'vuetify/components'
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
  getAllEditions: vi.fn(),
}))

vi.mock('@/utils/api.ts', () => api)

const editions = [
  { id: 'e2026', year: 2026, name: 'Confitura 2026', current: true },
  { id: 'e2025', year: 2025, name: 'Confitura 2025', current: false },
]

let appBar: HTMLElement

describe('admin presentations page', () => {
  beforeEach(() => {
    // the page teleports its search bar into the layout's #app-bar
    appBar = document.createElement('div')
    appBar.id = 'app-bar'
    document.body.appendChild(appBar)
    api.getAllPresentations.mockResolvedValue({ data: presentations, status: 200 })
    api.getAllEditions.mockResolvedValue({ data: editions, status: 200 })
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

  const lastYears = [{ id: 'old', title: 'Java 8 in anger', status: 'reported', ratingEnabled: false }]

  async function mountPage() {
    const wrapper = mount(PresentationsPage, { global: { plugins: [createVuetify()] } })
    await flushPromises()
    return wrapper
  }

  async function pick(wrapper: Awaited<ReturnType<typeof mountPage>>, year: number) {
    await wrapper.findComponent(VSelect).setValue(year)
    await flushPromises()
  }

  const rowControls = (wrapper: Awaited<ReturnType<typeof mountPage>>) =>
    wrapper.get('tbody tr').findAllComponents(VBtn).map((button: any) => button.props('to') ?? button.props('href') ?? button.props('icon'))

  const currentControls = ['mdi-close', '/presentation-form/p1', '/rate/p1', 'mdi-star-off-outline', '/admin/presentation-preview/p1']

  it('opens on the Current Edition and shows a picked past one read-only, until switched back', async () => {
    api.getAllPresentations.mockImplementation(({ query }) =>
      Promise.resolve({ data: query.year === 2025 ? lastYears : presentations }))
    const wrapper = await mountPage()

    expect(wrapper.findComponent(VSelect).props('modelValue')).toBe(2026)
    expect(rowControls(wrapper)).toEqual(currentControls)

    await pick(wrapper, 2025)

    expect(api.getAllPresentations).toHaveBeenLastCalledWith({ query: { year: 2025 } })
    expect(wrapper.get('tbody').text()).toContain('Java 8 in anger')
    expect(rowControls(wrapper)).toEqual(['/admin/presentation-preview/old?year=2025'])

    await pick(wrapper, 2026)

    expect(rowControls(wrapper)).toEqual(currentControls)
  })

  it('never shows one Edition\'s talks under another\'s controls, however late they answer', async () => {
    const answers: (() => void)[] = []
    const wrapper = await mountPage()
    api.getAllPresentations.mockImplementation(({ query }) =>
      new Promise((resolve) => answers.push(() => resolve({ data: query.year === 2025 ? lastYears : presentations }))))

    await pick(wrapper, 2025)
    expect(wrapper.text()).not.toContain('Loom in anger')
    answers[0]!()
    await flushPromises()
    await pick(wrapper, 2026)
    // the past talks must not sit under the Current Edition's controls while it loads
    expect(wrapper.text()).not.toContain('Java 8 in anger')

    await pick(wrapper, 2025)
    answers[2]!()
    answers[1]!()
    await flushPromises()

    expect(wrapper.get('tbody').text()).toContain('Java 8 in anger')
    expect(wrapper.get('tbody').text()).not.toContain('Loom in anger')
  })

  it('says a past Edition with no talks has no data', async () => {
    const wrapper = await mountPage()
    api.getAllPresentations.mockResolvedValue({ data: [] })

    await pick(wrapper, 2025)

    expect(wrapper.get('tbody').text()).toBe('No data available')
  })
})
