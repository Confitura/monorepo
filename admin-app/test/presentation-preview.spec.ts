import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { createTestingPinia } from '@pinia/testing'
import { createRouter, createWebHistory } from 'vue-router'
import PresentationPreview from '@/pages/admin/presentation-preview.[[id]].vue'

const api = vi.hoisted(() => ({
  getAllPresentations: vi.fn(),
  getCospeakers: vi.fn(),
  getById: vi.fn(),
  accept: vi.fn(),
  reject: vi.fn(),
}))

vi.mock('@/utils/api.ts', () => api)

async function mountPreview(query = '') {
  const router = createRouter({
    history: createWebHistory(),
    routes: [{ path: '/admin/presentation-preview/:id?', component: PresentationPreview }],
  })
  await router.push(`/admin/presentation-preview/p1${query}`)

  const wrapper = mount(PresentationPreview, {
    global: {
      plugins: [createVuetify(), createTestingPinia(), router],
      stubs: { Rating: true },
    },
  })
  await flushPromises()
  return wrapper
}

describe('admin presentation preview', () => {
  it("shows each speaker's bio and links from their profile", async () => {
    api.getAllPresentations.mockResolvedValue({ data: [{ id: 'p1', title: 'Talk', speakers: [{ name: 'Ada' }] }] })
    api.getCospeakers.mockResolvedValue({ data: [{ id: 'u1', name: 'Ada', email: 'ada@example.test' }] })
    api.getById.mockResolvedValue({ data: { id: 'u1', name: 'Ada', bio: 'Writes compilers', twitter: 'ada' } })

    const wrapper = await mountPreview()

    expect(api.getById).toHaveBeenCalledWith({ path: { id: 'u1' } })
    expect(wrapper.text()).toContain('Writes compilers')
    expect(wrapper.text()).toContain('@ada')
  })

  it('links a speaker website over http(s) only', async () => {
    const profiles: Record<string, object> = {
      u1: { id: 'u1', name: 'Ada', www: 'https://ada.example.test' },
      u2: { id: 'u2', name: 'Grace', www: 'ftp://grace.example.test' },
      u3: { id: 'u3', name: 'Linus', www: 'linus.example.test' },
    }
    api.getAllPresentations.mockResolvedValue({ data: [{ id: 'p1', title: 'Talk' }] })
    api.getCospeakers.mockResolvedValue({ data: [{ id: 'u1' }, { id: 'u2' }, { id: 'u3' }] })
    api.getById.mockImplementation(({ path }: { path: { id: string } }) => Promise.resolve({ data: profiles[path.id] }))

    const wrapper = await mountPreview()

    const links = wrapper.findAll('a')
    expect(links.map((link) => link.attributes('href'))).toEqual(['https://ada.example.test', 'https://linus.example.test'])
    expect(links[0]!.attributes('rel')).toBe('noopener noreferrer')
  })

  it('headlines the page in lowercase with Accept as the one primary button', async () => {
    api.getAllPresentations.mockResolvedValue({ data: [{ id: 'p1', title: 'Talk', status: 'reported' }] })
    api.getCospeakers.mockResolvedValue({ data: [] })
    api.accept.mockResolvedValue({})

    const wrapper = await mountPreview()

    expect(wrapper.get('h1').text()).toBe('presentation preview')
    const primary = wrapper.findAll('button.bg-primary')
    expect(primary.map((button) => button.text())).toEqual(['Accept'])
    await primary[0]!.trigger('click')
    expect(api.accept).toHaveBeenCalledWith({ path: { presentationId: 'p1' } })
  })

  it('offers to remove the acceptance of an accepted presentation, without a primary button', async () => {
    api.getAllPresentations.mockResolvedValue({ data: [{ id: 'p1', title: 'Talk', status: 'accepted' }] })
    api.getCospeakers.mockResolvedValue({ data: [] })

    const wrapper = await mountPreview()

    expect(wrapper.findAll('button.bg-primary')).toEqual([])
    expect(wrapper.findAll('button').map((button) => button.text())).toContain('Remove acceptance')
    expect(wrapper.text()).toContain('accepted')
  })

  it('shapes the talk as a session card: lid, kind tag, language code and mono workshop numbers', async () => {
    api.getAllPresentations.mockResolvedValue({
      data: [{ id: 'p1', title: 'Jam', status: 'accepted', isWorkshop: true, language: 'Polish', durationInMinutes: 90, expectedPrice: 120 }],
    })
    api.getCospeakers.mockResolvedValue({ data: [] })

    const wrapper = await mountPreview()

    expect(wrapper.find('.preview-lid').exists()).toBe(true)
    const tags = wrapper.findAll('.v-chip.v-chip--label')
    expect(tags.map((tag) => tag.text())).toEqual(expect.arrayContaining(['Workshop', 'PL']))
    expect(wrapper.get('[title="In Polish"]').classes()).toContain('mono')
    expect(wrapper.findAll('.mono').map((mono) => mono.text())).toEqual(expect.arrayContaining(['90', '120']))
  })

  it("shows a past Edition's talk with no way to change its acceptance", async () => {
    api.getAllPresentations.mockResolvedValue({ data: [{ id: 'p1', title: 'Java 8 in anger', status: 'accepted' }] })
    api.getCospeakers.mockResolvedValue({ data: [] })

    const wrapper = await mountPreview('?year=2025')

    expect(api.getAllPresentations).toHaveBeenLastCalledWith({ query: { year: 2025 } })
    expect(wrapper.text()).toContain('Java 8 in anger')
    expect(wrapper.findAll('button')).toEqual([])
  })
})
