import { describe, expect, it } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { h } from 'vue'
import { VLayout } from 'vuetify/components'
import { createTestingPinia } from '@pinia/testing'
import vuetify from '@/plugins/vuetify'
// The real router with every page, so the menu is judged against the real titles, addresses and
// permissions. Imported before the drawer: the pages and the auth store import it back.
import router from '@/plugins/router.ts'
import AppDrawer from '@/components/layout/AppDrawer.vue'

// The menu top to bottom: '# heading' or 'label address'.
async function menuFor(user: { isAdmin: boolean } | null) {
  const wrapper = mount(() => h(VLayout, () => h(AppDrawer)), {
    global: {
      plugins: [
        vuetify,
        createTestingPinia({ initialState: { auth: { user } } }),
        router,
      ],
    },
  })
  await flushPromises()
  return wrapper
    .findAll(
      '.v-navigation-drawer__content .v-list-subheader, .v-navigation-drawer__content a',
    )
    .map((e) => {
      const href = e.attributes('href')
      return href ? `${e.text()} ${href}` : `# ${e.text()}`
    })
}

describe('the menu', () => {
  it('shows an admin every group', async () => {
    expect(await menuFor({ isAdmin: true })).toEqual([
      'dashboard /dashboard',
      '# my confitura',
      'homepage /homepage',
      '# programme',
      'presentations & workshops /admin/presentations',
      'vote results /admin/vote-results',
      'agenda management /admin/agenda',
      'ratings & reviews /admin/rates',
      '# website',
      'news /admin/news',
      'faq /admin/faq',
      'pages /admin/pages',
      'partners /admin/partners',
      '# settings',
      'editions /admin/editions',
      'users /admin/users',
    ])
  })

  it('shows a signed-in User only My Confitura', async () => {
    expect(await menuFor({ isAdmin: false })).toEqual([
      '# my confitura',
      'homepage /homepage',
    ])
  })

  it('shows a signed-out visitor nothing, headings included', async () => {
    expect(await menuFor(null)).toEqual([])
  })

  // The menu lists its pages by hand, so a new admin page has to be added to a group.
  it('links every admin page that has an icon', async () => {
    const linked = await menuFor({ isAdmin: true })
    const adminPages = router
      .getRoutes()
      .filter((r) => r.path.startsWith('/admin/') && r.meta.icon)

    for (const { path } of adminPages)
      expect(linked.join('\n')).toContain(` ${path}`)
  })
})
