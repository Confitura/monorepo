import { describe, it, expect, vi, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { createTestingPinia } from '@pinia/testing'
import VoteForPapersPage from '@/pages/vote-for-papers.vue'
import { useNotificationStore } from '@/stores/notification'

const api = vi.hoisted(() => ({
  start: vi.fn(),
  save: vi.fn(),
}))

vi.mock('@/utils/api.ts', () => api)

describe('vote-for-papers page', () => {
  afterEach(() => {
    vi.clearAllMocks()
    localStorage.clear()
  })

  it('opens with a lowercase heading and one primary button', async () => {
    const wrapper = mount(VoteForPapersPage, {
      global: { plugins: [createVuetify(), createTestingPinia({ createSpy: vi.fn })] },
    })

    expect(wrapper.find('h1').text()).toBe('vote 4 papers')
    expect(wrapper.findAll('button.bg-primary').map((button) => button.text())).toEqual(['Start voting'])
    wrapper.unmount()
  })

  // The 10px bar is too thin to hold its label, so the percentage is printed under it.
  it('shows the progress percentage under the bar, not inside it', async () => {
    const vote = { presentation: { title: 'A talk', speakers: [] }, rate: 0 }
    const wrapper = mount(VoteForPapersPage, {
      global: {
        plugins: [
          createVuetify(),
          createTestingPinia({
            createSpy: vi.fn,
            initialState: { v4p: { votes: [vote, vote, vote, vote], currentPosition: 1 } },
          }),
        ],
      },
    })

    expect(wrapper.get('.vote-progress').text()).toBe('25%')
    expect(wrapper.get('.v-progress-linear').text()).toBe('')
    wrapper.unmount()
  })

  // Enter on the focused Start button clicks it and also reaches the page's own Enter shortcut.
  it('starts voting once while a start is in flight', async () => {
    api.start.mockReturnValue(new Promise(() => {}))
    const wrapper = mount(VoteForPapersPage, {
      global: { plugins: [createVuetify(), createTestingPinia({ createSpy: vi.fn })] },
    })
    const startButton = wrapper.findAll('button').find((button) => button.text() === 'Start voting')!

    await startButton.trigger('click')
    document.dispatchEvent(new KeyboardEvent('keyup', { code: 'Enter' }))
    await startButton.trigger('click')

    expect(api.start).toHaveBeenCalledTimes(1)
    wrapper.unmount()
  })

  // The backend refuses a new ballot when the voter's network has started too many (429).
  it('asks to try again later and keeps the Start button when voting cannot start', async () => {
    api.start.mockRejectedValue(new Error('Request failed with status code 429'))
    const wrapper = mount(VoteForPapersPage, {
      global: { plugins: [createVuetify(), createTestingPinia({ createSpy: vi.fn })] },
    })

    await wrapper.findAll('button').find((button) => button.text() === 'Start voting')!.trigger('click')
    await flushPromises()

    const notifications = useNotificationStore().addNotification as ReturnType<typeof vi.fn>
    expect(notifications.mock.calls).toEqual([['Voting could not start, please try again later', 'error']])
    expect(wrapper.findAll('button').map((button) => button.text())).toContain('Start voting')
    wrapper.unmount()
  })

  it('shows the Start button, not the summary, when a saved ballot cannot be reopened', async () => {
    localStorage.setItem('v4p-position', '3')
    api.start.mockRejectedValue(new Error('Request failed with status code 429'))
    const wrapper = mount(VoteForPapersPage, {
      global: { plugins: [createVuetify(), createTestingPinia({ createSpy: vi.fn })] },
    })
    await flushPromises()

    expect(wrapper.text()).not.toContain('Thank you!')
    expect(wrapper.findAll('button').map((button) => button.text())).toContain('Start voting')
    wrapper.unmount()
  })
})
