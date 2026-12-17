import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref } from 'vue'
import { createVuetify } from 'vuetify'
import { createRouter, createWebHistory } from 'vue-router'
import RoomPage from '@/pages/rooms/[id].vue'

vi.mock('@/composables/useRoomDoor.ts', async (importActual) => ({
  ...(await importActual<typeof import('@/composables/useRoomDoor.ts')>()),
  useRoomDoor: () => ({
    loading: ref(false),
    error: ref(null),
    findRoom: () => ({ id: 'r1', label: 'Alpha' }),
    roomStateFor: () => ({ type: 'current', title: 'First', speakers: 'Ann', language: 'Polish', startsAt: '10:00:00', endsAt: '11:00:00' }),
    roomColor: () => 'rgb(var(--v-theme-plum))',
    formatCountdown: () => '30 minutes',
  }),
}))

describe('room door page', () => {
  it('names the room in a centred lowercase heading with its flavour marker, and marks the language', async () => {
    const router = createRouter({ history: createWebHistory(), routes: [{ path: '/rooms/:id', component: RoomPage }] })
    await router.push('/rooms/r1')
    const wrapper = mount(RoomPage, { global: { plugins: [createVuetify(), router] } })

    expect(wrapper.find('h1').text()).toBe('alpha')
    expect(wrapper.find('.section-heading').classes()).toContain('section-heading--center')
    expect(wrapper.find('h1 .room-marker').attributes('style')).toContain('--v-theme-plum')
    expect(wrapper.find('.mono').text()).toBe('10:00–11:00')
    const tag = wrapper.find('.v-chip')
    expect(tag.text()).toBe('PL')
    expect(tag.attributes('title')).toBe('In Polish')
    wrapper.unmount()
  })
})
