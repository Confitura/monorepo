import { describe, expect, it } from 'vitest'
import DialogConfirm from '@/components/DialogConfirm.vue'
import { mountWithVuetify } from './helpers'
import { VCard } from 'vuetify/components'

describe('component DialogConfirm.vue', () => {
  it('should not open', async () => {
    const wrapper = mountWithVuetify(DialogConfirm)
    expect(wrapper.text()).toBe('')
  })

  it('should open and close', async () => {
    const wrapper = mountWithVuetify(DialogConfirm)
    wrapper.vm.open('message')
    await nextTick()
    const cardWrapper = wrapper.getComponent(VCard)
    expect(cardWrapper.text()).toContain('message')
    expect(cardWrapper.html()).toMatchSnapshot()
    expect(cardWrapper.find('button').exists()).toBe(true)

    // one primary action, a ghost cancel beside it
    const buttons = cardWrapper.findAll('button')
    expect(buttons.map((b) => b.text())).toEqual(['Cancel', 'Confirm'])
    expect(buttons.filter((b) => b.classes().includes('bg-primary')).map((b) => b.text())).toEqual(['Confirm'])
    expect(buttons[1].classes()).toContain('v-btn--variant-flat')

    await cardWrapper.find('button').trigger('click')
    await nextTick()
    expect(cardWrapper.isVisible()).toBe(false)
  })

  it('names the action with a verb on the primary button', async () => {
    const wrapper = mountWithVuetify(DialogConfirm)
    wrapper.vm.open('Delete room "A"?', 'Delete')
    await nextTick()
    const buttons = wrapper.getComponent(VCard).findAll('button')
    expect(buttons.map((b) => b.text())).toEqual(['Cancel', 'Delete'])
  })
})
