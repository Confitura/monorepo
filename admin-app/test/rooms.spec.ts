import { describe, it, expect, vi, afterAll } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref } from 'vue'
import { createVuetify } from 'vuetify'
import RoomsPage from '@/pages/rooms/index.vue'

vi.mock('@/composables/useRoomDoor.ts', async (importActual) => ({
  ...(await importActual<typeof import('@/composables/useRoomDoor.ts')>()),
  useRoomDoor: () => ({
    loading: ref(false),
    error: ref(null),
    rooms: ref([{ id: 'r1', label: 'Alpha' }, { id: 'r2', label: 'Beta' }]),
    roomStateFor: (id: string) =>
      id === 'r1'
        ? { type: 'current', title: 'First', speakers: 'Ann', language: 'English', startsAt: '10:00:00', endsAt: '11:00:00' }
        : { type: 'ended' },
    roomColor: (id: string) => `rgb(var(--v-theme-${id === 'r1' ? 'plum' : 'apricot'}))`,
    formatCountdown: () => '30 minutes',
  }),
}))

describe('rooms page', () => {
  const wrapper = mount(RoomsPage, {
    global: { plugins: [createVuetify()], stubs: { RouterLink: { template: '<a><slot /></a>' } } },
  })
  afterAll(() => wrapper.unmount())

  it('has a lowercase heading', () => {
    expect(wrapper.find('h1').text()).toBe('rooms')
  })

  it('tells rooms apart by a flavour lid and marker, with the room name printed', () => {
    const lids = wrapper.findAll('.room-lid').map((lid) => lid.attributes('style'))
    expect(lids[0]).toContain('--v-theme-plum')
    expect(lids[1]).toContain('--v-theme-apricot')
    expect(wrapper.findAll('.room-label').map((label) => label.text())).toEqual(['Alpha', 'Beta'])
    expect(wrapper.find('.room-marker').attributes('style')).toContain('--v-theme-plum')
  })

  it('writes the time range in mono with an en dash and the state as a word', () => {
    expect(wrapper.find('.mono').text()).toBe('10:00–11:00')
    expect(wrapper.find('.state-badge').text()).toContain('Now · ends in 30 minutes')
  })

  it('marks the talk PL / EN with the full language on hover', () => {
    const tag = wrapper.find('.v-chip')
    expect(tag.text()).toBe('EN')
    expect(tag.attributes('title')).toBe('In English')
  })
})
