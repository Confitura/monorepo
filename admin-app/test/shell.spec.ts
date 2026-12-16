import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { h } from 'vue'
import { VLayout } from 'vuetify/components'
import { createTestingPinia } from '@pinia/testing'
import { createRouter, createMemoryHistory } from 'vue-router'
import vuetify from '@/plugins/vuetify'
import AppBar from '@/components/layout/AppBar.vue'
import AppBarNoLinks from '@/components/layout/AppBarNoLinks.vue'
import AppDrawerItem from '@/components/layout/AppDrawerItem.vue'

const logos = '../docs/design-system/assets/logos'

// Mounts a component the way the layouts do: inside a Vuetify layout, with the real theme.
async function mountInLayout(component: object, props = {}) {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      {
        path: '/dashboard',
        name: 'dashboard',
        component: { template: '<div/>' },
      },
    ],
  })
  await router.push('/dashboard')
  return mount(() => h(VLayout, () => h(component, props)), {
    global: { plugins: [vuetify, createTestingPinia(), router] },
  })
}

describe.each([
  ['AppBar', AppBar],
  ['AppBarNoLinks', AppBarNoLinks],
])('%s', (_name, component) => {
  it('is a black bar with the reversed logo from the design system', async () => {
    const wrapper = await mountInLayout(component)
    expect(wrapper.get('header').classes()).toContain('bg-black')
    const img = wrapper.get('header img')
    expect(img.attributes('src')).toBe('/confitura-logo-reversed.svg')
    expect(Number(img.attributes('height'))).toBeGreaterThanOrEqual(24)
  })
})

describe('AppDrawerItem', () => {
  const item = {
    name: 'dashboard',
    path: '/dashboard',
    meta: { title: 'Dashboard', icon: 'mdi-home' },
  }

  it('lowercases the label', async () => {
    const wrapper = await mountInLayout(AppDrawerItem, { item })
    expect(wrapper.get('.v-list-item-title').text()).toBe('dashboard')
  })

  it('marks the current item with the brand underline class, not a red tint', async () => {
    const wrapper = await mountInLayout(AppDrawerItem, { item })
    const current = wrapper.get('.v-list-item')
    expect(current.classes()).toContain('drawer-item--active')
    expect(current.classes()).not.toContain('text-primary')
  })
})

describe('brand assets', () => {
  it('ships the logos untouched from the design system', () => {
    expect(readFileSync('public/confitura-logo-reversed.svg', 'utf8')).toBe(
      readFileSync(`${logos}/confitura-logo-reversed.svg`, 'utf8'),
    )
  })

  it('uses the Confitura jar as the favicon', () => {
    expect(readFileSync('public/favicon.svg', 'utf8')).toBe(
      readFileSync(`${logos}/confitura-jar.svg`, 'utf8'),
    )
    expect(readFileSync('index.html', 'utf8')).toContain('href="/favicon.svg"')
  })
})
