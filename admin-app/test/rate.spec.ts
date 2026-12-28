import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { createRouter, createWebHistory } from 'vue-router'
import RatePage from '@/pages/rate.[[entryId]].vue'
import { addRating, getRatingStatus } from '@/utils/api.ts'

// Whatever zone the browser is in, the opening day must not shift.
process.env.TZ = 'America/New_York'

global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

vi.mock('@/utils/api.ts', () => ({
  addRating: vi.fn(),
  getRatingEnabled: vi.fn().mockResolvedValue({ data: { ratingEnabled: true }, status: 200 }),
  getRatingStatus: vi.fn().mockResolvedValue({ data: { open: false, opensAt: '2026-09-25' }, status: 200 }),
}))

describe('rate page before rating opens', () => {
  it('names the opening day as the backend dates it', async () => {
    const router = createRouter({ history: createWebHistory(), routes: [{ path: '/rate/:entryId?', component: RatePage }] })
    await router.push('/rate/p1')
    const wrapper = mount(RatePage, { global: { plugins: [createVuetify(), router] } })
    await flushPromises()

    expect(wrapper.text()).toContain('Rating will be enabled on September 25, 2026')
  })
})

describe('rate page while rating is open', () => {
  // The backend refuses a new rating (429) when the reviewer's network has sent too many.
  it('asks to try again later when a rating is refused', async () => {
    vi.mocked(getRatingStatus).mockResolvedValueOnce({ data: { open: true, opensAt: '2026-09-25' }, status: 200 } as any)
    vi.mocked(addRating).mockRejectedValue(new Error('Request failed with status code 429'))
    const router = createRouter({ history: createWebHistory(), routes: [{ path: '/rate/:entryId?', component: RatePage }] })
    await router.push('/rate/p1')
    const wrapper = mount(RatePage, { global: { plugins: [createVuetify(), router] } })
    await flushPromises()

    await wrapper.findAll('.v-rating__item label')[4]!.trigger('click')
    await wrapper.findAll('button').find((button) => button.text().startsWith('Submit'))!.trigger('click')
    await flushPromises()

    expect(wrapper.find('h1').text()).toBe('rate this session')
    expect(addRating).toHaveBeenCalledTimes(1)
    expect(wrapper.text()).toContain('Failed to submit rating. Please try again later.')
    expect(wrapper.text()).not.toContain('Thanks for your feedback!')
  })
})
