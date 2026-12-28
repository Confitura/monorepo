import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createVuetify } from 'vuetify'
import { createTestingPinia } from '@pinia/testing'
import { createRouter, createWebHistory } from 'vue-router'

// ---------------------------------------------------------------------------
// Page imports (after mocks are hoisted)
// ---------------------------------------------------------------------------
import LoginPage from '@/pages/login.vue'
import LoginProviderPage from '@/pages/login.[provider].vue'
import CatchAllPage from '@/pages/[...all].vue'
import PrivacyPolicyPage from '@/pages/privacy-policy.vue'
import DashboardPage from '@/pages/dashboard.vue'
import HomepagePage from '@/pages/homepage.[[id]].vue'
import ProfileFormPage from '@/pages/profile-form.[[id]].vue'
import PresentationFormPage from '@/pages/presentation-form.[[id]].[[userId]].vue'
import WorkshopFormPage from '@/pages/workshop-form.[[id]].[[userId]].vue'
import RatePage from '@/pages/rate.[[entryId]].vue'
import VoteForPapersPage from '@/pages/vote-for-papers.vue'
import AdminPage from '@/pages/admin.vue'
import AdminAgendaPage from '@/pages/admin/agenda.vue'
import AdminPagesPage from '@/pages/admin/pages.vue'
import AdminFaqPage from '@/pages/admin/faq.vue'
import AdminPartnersPage from '@/pages/admin/partners.vue'
import AdminPresentationsPage from '@/pages/admin/presentations.vue'
import AdminPresentationPreviewPage from '@/pages/admin/presentation-preview.[[id]].vue'
import AdminRatesPage from '@/pages/admin/rates.vue'
import AdminUsersPage from '@/pages/admin/users.vue'
import { startSignInAttempt } from '@/utils/sign-in-attempt.ts'
import * as api from '@/utils/api.ts'
import appRouter from '@/plugins/router.ts'

// jsdom doesn't implement ResizeObserver, required by Vuetify's VSlideGroup, VPagination, etc.
global.ResizeObserver = class ResizeObserver {
  observe() {}
  unobserve() {}
  disconnect() {}
}

// ---------------------------------------------------------------------------
// Mock all API clients — pages call these in onMounted, we don't want real HTTP
// ---------------------------------------------------------------------------
// The generated hey-api SDK exposes one flat function per operation, each resolving to a
// hey-api result that spreads the axios response ({ data, status, ... }). Mock them here.
vi.mock('@/utils/api.ts', () => {
  const ok = (data: unknown) => vi.fn().mockResolvedValue({ data, status: 200 })
  return {
    // presentations & workshops
    getAllPresentations: ok([]),
    getAllEditions: ok([]),
    getAllTags: ok([]),
    getCospeakers: ok([]),
    getPresentation: ok({}),
    updatePresentation: ok({}),
    addPresentationToUser: ok({}),
    deletePresentation: ok({}),
    getWorkshop: ok({}),
    updateWorkshop: ok({}),
    addWorkshopToUser: ok({}),
    deleteWorkshop: ok({}),
    addCospeaker: ok({}),
    removeCospeaker: ok({}),
    addRating: ok({}),
    rates1: ok({}),
    accept: ok({}),
    reject: ok({}),
    rates: ok([]),
    setPreSelection: ok({}),
    results: ok([]),
    // users
    save1: ok({}),
    getById: ok({}),
    getUserPresentations: ok([]),
    getUserWorkshops: ok([]),
    getAllUsers: ok([]),
    createManual: ok({}),
    markAsAdmin: ok({}),
    markAsVolunteer: ok({}),
    getUserLogins: ok([]),
    unlinkLogin: ok({}),
    previewMerge: ok({}),
    mergeUsers: ok(''),
    cancelMerge: ok({}),
    // pages
    getPage: ok(''),
    getPages: ok([]),
    createPage: ok({}),
    updatePage: ok({}),
    deletePage: ok({}),
    // faq
    getAllFaqEntries: ok([]),
    getPublishedFaqEntries: ok([]),
    getFaqEntry: ok({}),
    createFaqEntry: ok({}),
    updateFaqEntry: ok({}),
    deleteFaqEntry: ok({}),
    reorderFaqEntries: ok({}),
    getFaqCategories: ok([]),
    createFaqCategory: ok({}),
    updateFaqCategory: ok({}),
    reorderFaqCategories: ok({}),
    mergeFaqCategories: ok({}),
    deleteFaqCategory: ok({}),
    // partners
    getAllPartners: ok([]),
    getPublishedPartners: ok([]),
    getPartner: ok({}),
    createPartner: ok({}),
    updatePartner: ok({}),
    deletePartner: ok({}),
    storePartnerLogo: ok({}),
    // dashboard
    usersStats: ok({ total: 0 }),
    submissionStats: ok({ total: 0, workshops: 0, presentations: 0 }),
    newsletterStat: ok({ subscribersCount: 0 }),
    votes: ok([['date', 'total']]),
    // tokens / resources / votes / tasks
    refreshToken: ok(''),
    storeUserProfilePicture: ok({}),
    start: ok([]),
    save: ok({}),
    getLastWebpageDump: ok({}),
    triggerWebpageDump: ok({}),
    // days & agenda
    getAllDays: ok([]),
    saveDay: ok({}),
    updateDay: ok({}),
    deleteDay: ok({}),
    getAllTimeSlots: ok([]),
    getAllRooms: ok([]),
    getAgendaEntriesByDay: ok([]),
  }
})

// vuedraggable renders its #item slot per element; stub it to a simple passthrough
vi.mock('vuedraggable', () => ({
  default: {
    name: 'draggable',
    props: ['modelValue'],
    template:
      '<div><template v-for="element in modelValue" :key="element.id"><slot name="item" :element="element" /></template></div>',
  },
}))

// login.vue and login.[provider].vue import the router singleton directly
vi.mock('@/plugins/router.ts', async () => {
  const { createRouter, createWebHistory } = await import('vue-router')
  const router = createRouter({
    history: createWebHistory(),
    routes: [{ path: '/:pathMatch(.*)*', component: { template: '<div/>' } }],
  })
  return { default: router }
})

// ---------------------------------------------------------------------------
// Mount helper + lifecycle
// Each test mounts into a real DOM container so Vuetify's internal Teleport
// targets (#app-bar) are present. The wrapper is unmounted in afterEach so
// Vue's reactive system is fully torn down before the next test starts,
// preventing "update after unmount" unhandled rejections.
// ---------------------------------------------------------------------------
function fakeJwt(claims: object = { jti: 'u1', sub: 'Test', isAdmin: false }) {
  const part = (o: object) =>
    btoa(JSON.stringify(o)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '')
  return `${part({ alg: 'HS256' })}.${part(claims)}.sig`
}

let _wrapper: ReturnType<typeof mount> | null = null
let _container: HTMLElement | null = null
let _appBar: HTMLElement | null = null

async function mountPage(component: any, route = '/') {
  const vuetify = createVuetify()
  const pinia = createTestingPinia({ stubActions: false })
  const router = createRouter({
    history: createWebHistory(),
    routes: [
      // The OAuth callback page reads the provider from its route, the profile page the User's id.
      { path: '/login/:provider', component: { template: '<div/>' } },
      { path: '/profile-form/:id?', component: { template: '<div/>' } },
      { path: '/:pathMatch(.*)*', component: { template: '<div/>' } },
    ],
  })

  await router.push(route)
  await router.isReady()

  _wrapper = mount(component, {
    attachTo: _container!,
    global: {
      plugins: [vuetify, pinia, router],
      stubs: {
        // Stub chart/editor components that rely on canvas/WebGL unavailable in jsdom
        ChartUserTypes: { template: '<div class="stub-chart" />' },
        ChartSubmissionTypes: { template: '<div class="stub-chart" />' },
        AgendaEditor: { template: '<div class="stub-agenda-editor" />' },
        RouterWrapper: { template: '<div class="stub-router-wrapper" />' },
        Rating: { template: '<div class="stub-rating" />' },
      },
    },
  })
  // Flush all pending promises so onMounted async calls complete while the
  // component is alive — eliminates post-test reactive-update errors.
  await flushPromises()
  return _wrapper
}

// jsdom can't leave the page, so capture where a click sends the browser instead
async function clickAndCaptureNavigation(wrapper: ReturnType<typeof mount>, target: string | ReturnType<typeof button>) {
  const assign = vi.fn()
  vi.stubGlobal('location', { ...window.location, assign })
  try {
    await (typeof target === 'string' ? wrapper.get(target) : target).trigger('click')
  } finally {
    vi.unstubAllGlobals()
  }
  expect(assign).toHaveBeenCalledOnce()
  return new URL(assign.mock.calls[0][0])
}

function button(wrapper: ReturnType<typeof mount>, text: string) {
  const found = wrapper.findAll('button').find((b) => b.text() === text)
  expect(found, `a "${text}" button`).toBeDefined()
  return found!
}

// ---------------------------------------------------------------------------
// Tests
// ---------------------------------------------------------------------------
describe('admin-app pages render without errors', () => {
  beforeEach(() => {
    // Provide a mount container and the #app-bar teleport target that
    // Vuetify's VCard and VDialog internally teleport content into.
    _container = document.createElement('div')
    document.body.appendChild(_container)
    _appBar = document.createElement('div')
    _appBar.id = 'app-bar'
    document.body.appendChild(_appBar)
  })

  afterEach(async () => {
    _wrapper?.unmount()
    _wrapper = null
    _container?.remove()
    _container = null
    _appBar?.remove()
    _appBar = null
    sessionStorage.clear()
    vi.clearAllMocks()
    // Drain any final microtasks scheduled during unmount
    await flushPromises()
  })
  it('renders the login page', async () => {
    const wrapper = await mountPage(LoginPage)
    expect(wrapper.html()).toContain('Call for Papers')
  })

  it('keeps the intro free of the edition year and conference dates', async () => {
    const text = (await mountPage(LoginPage)).text()
    expect(text).toContain('Thanks for deciding to join Confitura!')
    expect(text).not.toMatch(/20\d\d|Friday|Saturday|First things first/)
  })

  it('titles the login page with a lowercase brand heading and the logo', async () => {
    const wrapper = await mountPage(LoginPage)
    expect(wrapper.get('h1.brand-heading').text()).toBe('sign in')
    expect(wrapper.get('img').attributes('alt')).toBe('Confitura')
  })

  it('labels every sign-in button with a verb and the provider', async () => {
    const wrapper = await mountPage(LoginPage)
    const labels = wrapper.findAll('button').map((b) => b.text())
    expect(labels).toEqual(['Sign in with GitHub', 'Sign in with Google', 'Sign in with Facebook', 'Sign in with X'])
  })

  it('starts every sign-in with a fresh random state, stored with its intent for this tab', async () => {
    const wrapper = await mountPage(LoginPage)

    const first = await clickAndCaptureNavigation(wrapper, button(wrapper, 'Sign in with GitHub'))
    const second = await clickAndCaptureNavigation(wrapper, button(wrapper, 'Sign in with GitHub'))

    expect(`${second.origin}${second.pathname}`).toBe(`${import.meta.env.VITE_API_URL}/login/github`)
    expect(second.searchParams.get('redirect_uri')).toBe(`${import.meta.env.VITE_SELF_URL}/login/github`)
    const state = second.searchParams.get('state')
    expect(state).toMatch(/^[\w-]{32,}$/)
    expect(state).not.toBe(first.searchParams.get('state'))
    expect(JSON.parse(sessionStorage.getItem('sign-in-attempt')!)).toEqual({ state, intent: 'sign-in' })
  })

  it('renders the OAuth callback page', async () => {
    const wrapper = await mountPage(LoginProviderPage)
    // Shows loading state while processing the OAuth token
    expect(wrapper.html()).toBeDefined()
  })

  it('takes the OAuth token from the URL fragment', async () => {
    const jwt = fakeJwt()
    const state = startSignInAttempt('sign-in')
    try {
      await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${jwt}`)
      expect(localStorage.getItem('token')).toBe(jwt)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('discards the OAuth token when the returned state is not the sign-in attempt\'s', async () => {
    startSignInAttempt('sign-in')
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=forged#access_token=${fakeJwt()}`)
      expect(localStorage.getItem('token')).toBeNull()
      expect(wrapper.get('h1.brand-heading').text()).toBe('sign-in failed')
      expect(wrapper.get('a[href="/login"]').text()).toBe('Back to login')
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('discards the OAuth token when this tab never started a sign-in', async () => {
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=forged#access_token=${fakeJwt()}`)
      expect(localStorage.getItem('token')).toBeNull()
      expect(wrapper.get('a[href="/login"]').text()).toBe('Back to login')
    } finally {
      localStorage.removeItem('token')
    }
  })

  it.each([
    ['github', 'GitHub'],
    ['google', 'Google'],
    ['facebook', 'Facebook'],
    ['twitter', 'X'],
  ])('signs in with %s when the callback returns the state the login page sent', async (provider, label) => {
    const loginPage = await mountPage(LoginPage)
    const sent = await clickAndCaptureNavigation(loginPage, button(loginPage, `Sign in with ${label}`))
    loginPage.unmount()
    const jwt = fakeJwt()
    try {
      await mountPage(LoginProviderPage, `/login/${provider}?state=${sent.searchParams.get('state')}#access_token=${jwt}`)
      expect(localStorage.getItem('token')).toBe(jwt)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('ignores an OAuth token passed in the query string', async () => {
    try {
      await mountPage(LoginProviderPage, `/login/google?access_token=${fakeJwt()}`)
      expect(localStorage.getItem('token')).toBeNull()
    } finally {
      localStorage.removeItem('token')
    }
  })

  it("lists the signed-in User's Logins and offers Add for each provider not yet linked", async () => {
    localStorage.setItem('token', fakeJwt())
    vi.mocked(api.getUserLogins).mockResolvedValueOnce({
      data: [{ id: 'l1', provider: 'github', createdDate: '2026-03-14T10:00:00Z' }],
      status: 200,
    } as any)
    try {
      const wrapper = await mountPage(ProfileFormPage, '/profile-form')

      expect(api.getUserLogins).toHaveBeenCalledWith({ path: { id: 'u1' } })
      const logins = wrapper.get('[aria-label="Logins"]')
      expect(logins.text()).toContain('GitHub')
      expect(logins.get('.mono').text()).toBe('14.03.2026')
      expect(wrapper.find('[aria-label="Add GitHub login"]').exists()).toBe(false)
      for (const label of ['Google', 'Facebook', 'X']) {
        expect(wrapper.find(`[aria-label="Add ${label} login"]`).exists()).toBe(true)
      }
    } finally {
      localStorage.removeItem('token')
    }
  })

  it("shows no Logins section on someone else's profile", async () => {
    // An admin opening another User's profile: Logins can only be added to the signed-in User.
    localStorage.setItem('token', fakeJwt({ jti: 'u1', sub: 'Admin', isAdmin: true }))
    try {
      const wrapper = await mountPage(ProfileFormPage, '/profile-form/u2')

      expect(api.getById).toHaveBeenCalledWith({ path: { id: 'u2' } })
      expect(api.getUserLogins).not.toHaveBeenCalled()
      expect(wrapper.find('[aria-label="Logins"]').exists()).toBe(false)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('removes a Login from the signed-in User, offering to add it again', async () => {
    localStorage.setItem('token', fakeJwt())
    vi.mocked(api.getUserLogins).mockResolvedValueOnce({
      data: [{ id: 'l1', provider: 'github' }, { id: 'l2', provider: 'google' }],
      status: 200,
    } as any)
    try {
      const wrapper = await mountPage(ProfileFormPage, '/profile-form')

      await wrapper.get('[aria-label="Remove GitHub login"]').trigger('click')
      await flushPromises()

      expect(api.unlinkLogin).toHaveBeenCalledWith(expect.objectContaining({ path: { id: 'u1', loginId: 'l1' } }))
      expect(wrapper.find('[aria-label="Remove GitHub login"]').exists()).toBe(false)
      expect(wrapper.find('[aria-label="Add GitHub login"]').exists()).toBe(true)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('does not let the signed-in User remove their last Login', async () => {
    localStorage.setItem('token', fakeJwt())
    vi.mocked(api.getUserLogins).mockResolvedValueOnce({ data: [{ id: 'l1', provider: 'github' }], status: 200 } as any)
    try {
      const wrapper = await mountPage(ProfileFormPage, '/profile-form')

      expect(wrapper.get('[aria-label="Remove GitHub login"]').attributes('disabled')).toBeDefined()
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('adds a Login by signing in with its provider under the add-login intent', async () => {
    localStorage.setItem('token', fakeJwt())
    try {
      const wrapper = await mountPage(ProfileFormPage, '/profile-form')

      const sent = await clickAndCaptureNavigation(wrapper, '[aria-label="Add Google login"]')

      expect(`${sent.origin}${sent.pathname}`).toBe(`${import.meta.env.VITE_API_URL}/login/google`)
      expect(sent.searchParams.get('redirect_uri')).toBe(`${import.meta.env.VITE_SELF_URL}/login/google`)
      expect(JSON.parse(sessionStorage.getItem('sign-in-attempt')!)).toEqual({
        state: sent.searchParams.get('state'),
        intent: 'add-login',
      })
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('asks to confirm adding the Login, previewing the resulting profile, role change and that it is final', async () => {
    const signedIn = fakeJwt()
    localStorage.setItem('token', signedIn)
    const state = startSignInAttempt('add-login')
    const second = fakeJwt({ jti: 'u2', sub: 'Other', isAdmin: true })
    vi.mocked(api.previewMerge).mockResolvedValueOnce({
      data: { name: 'Test', email: 'other@example.com', becomesAdmin: true, becomesVolunteer: false },
      status: 200,
    } as any)
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${second}`)

      expect(api.previewMerge).toHaveBeenCalledWith(expect.objectContaining({ body: { token: second } }))
      expect(wrapper.text()).toContain('Add your Google login to this account?')
      expect(wrapper.text()).toContain('other@example.com')
      expect(wrapper.text()).toContain('You also become an admin.')
      expect(wrapper.text()).not.toContain('volunteer')
      expect(wrapper.text()).toContain('This cannot be undone.')
      button(wrapper, 'Add login')
      button(wrapper, 'Cancel')
      expect(localStorage.getItem('token')).toBe(signedIn)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('lists the talks that will move to the signed-in User', async () => {
    localStorage.setItem('token', fakeJwt())
    const state = startSignInAttempt('add-login')
    const second = fakeJwt({ jti: 'u2', sub: 'Speaker', isAdmin: false })
    vi.mocked(api.previewMerge).mockResolvedValueOnce({
      data: { name: 'Test', talksToMove: ['Kotlin in prod', 'Testing with style'] },
      status: 200,
    } as any)
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${second}`)

      expect(wrapper.text()).toContain('These talks move to this account:')
      expect(wrapper.text()).toContain('Kotlin in prod')
      expect(wrapper.text()).toContain('Testing with style')
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('never offers to add a Login from a callback this tab did not start', async () => {
    localStorage.setItem('token', fakeJwt())
    startSignInAttempt('add-login')
    try {
      const second = fakeJwt({ jti: 'attacker', sub: 'Attacker', isAdmin: false })
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=forged#access_token=${second}`)

      expect(wrapper.text()).toContain('sign-in failed')
      expect(wrapper.text()).not.toContain('Add login')
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('confirming merges with the second token and swaps in the fresh token it returns', async () => {
    localStorage.setItem('token', fakeJwt())
    const state = startSignInAttempt('add-login')
    const second = fakeJwt({ jti: 'u2', sub: 'New', isAdmin: false })
    const fresh = fakeJwt({ jti: 'u1', sub: 'Test', isAdmin: false, iat: 1 })
    vi.mocked(api.mergeUsers).mockResolvedValueOnce({ data: fresh, status: 200 } as any)
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${second}`)

      await button(wrapper, 'Add login').trigger('click')
      await flushPromises()

      expect(api.mergeUsers).toHaveBeenCalledWith(expect.objectContaining({ body: { token: second } }))
      expect(localStorage.getItem('token')).toBe(fresh)
      expect(appRouter.currentRoute.value.path).toBe('/profile-form')
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('a refused merge says why, offers no merge and keeps the signed-in token', async () => {
    const signedIn = fakeJwt()
    localStorage.setItem('token', signedIn)
    const state = startSignInAttempt('add-login')
    const second = fakeJwt({ jti: 'u2', sub: 'Participant', isAdmin: false })
    const reason = 'Both users have a ticket, so they cannot be merged. Please contact an admin.'
    vi.mocked(api.previewMerge).mockRejectedValueOnce({ status: 409, response: { data: reason } })
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${second}`)

      expect(wrapper.text()).toContain(reason)
      expect(wrapper.findAll('button').some((b) => b.text() === 'Add login')).toBe(false)
      expect(wrapper.get('a[href="/profile-form"]').text()).toBe('Back to profile')
      expect(api.mergeUsers).not.toHaveBeenCalled()
      expect(localStorage.getItem('token')).toBe(signedIn)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('cancelling discards the User the second sign-in created and keeps the signed-in token', async () => {
    const signedIn = fakeJwt()
    localStorage.setItem('token', signedIn)
    const state = startSignInAttempt('add-login')
    const second = fakeJwt({ jti: 'u2', sub: 'New', isAdmin: false })
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${second}`)

      await button(wrapper, 'Cancel').trigger('click')
      await flushPromises()

      expect(api.cancelMerge).toHaveBeenCalledWith(expect.objectContaining({ body: { token: second } }))
      expect(api.mergeUsers).not.toHaveBeenCalled()
      expect(localStorage.getItem('token')).toBe(signedIn)
      expect(appRouter.currentRoute.value.path).toBe('/profile-form')
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('signing in again with a Login of the signed-in User changes nothing and says so', async () => {
    const signedIn = fakeJwt()
    localStorage.setItem('token', signedIn)
    const state = startSignInAttempt('add-login')
    try {
      const wrapper = await mountPage(LoginProviderPage, `/login/google?state=${state}#access_token=${fakeJwt()}`)

      expect(wrapper.text()).toContain('This Google login already signs in to your account.')
      expect(wrapper.find('button').exists()).toBe(false)
      expect(wrapper.get('a[href="/profile-form"]').text()).toBe('Back to profile')
      expect(api.mergeUsers).not.toHaveBeenCalled()
      expect(api.cancelMerge).not.toHaveBeenCalled()
      expect(localStorage.getItem('token')).toBe(signedIn)
    } finally {
      localStorage.removeItem('token')
    }
  })

  it('renders the catch-all / 404 page', async () => {
    const wrapper = await mountPage(CatchAllPage, '/some-unknown-path')
    expect(wrapper.get('h1.brand-heading').text()).toBe('whoops, 404')
    const home = wrapper.get('a[href="/"]')
    expect(home.text()).toBe('Go home')
    expect(home.classes()).toContain('bg-primary')
  })

  it('renders the privacy policy page', async () => {
    vi.mocked(api.getPage).mockResolvedValueOnce({ data: 'We keep your data safe.', status: 200 } as any)
    const wrapper = await mountPage(PrivacyPolicyPage)
    expect(wrapper.get('h1.brand-heading').text()).toBe('privacy policy')
  })

  it('renders the dashboard page', async () => {
    const wrapper = await mountPage(DashboardPage)
    expect(wrapper.get('h1.brand-heading').text()).toBe('dashboard')
    expect(wrapper.findAll('.stats-value')).toHaveLength(3)
    // brand: StatGrid labels are lowercase
    expect(wrapper.findAll('.stats-label').map((l) => l.text())).toEqual([
      'users',
      'submissions',
      'newsletter',
    ])
  })

  it('renders the homepage page', async () => {
    const wrapper = await mountPage(HomepagePage)
    expect(wrapper.findAll('h1.brand-heading').map((h) => h.text())).toEqual(['workshops', 'presentations'])
  })

  it('renders the profile form page', async () => {
    const wrapper = await mountPage(ProfileFormPage)
    expect(wrapper.get('h1.brand-heading').text()).toBe('profile')
    expect(wrapper.get('button[type="submit"]').text()).toBe('Save profile')
  })

  it('renders the presentation form page', async () => {
    const wrapper = await mountPage(PresentationFormPage)
    expect(wrapper.get('h1.brand-heading').text()).toBe('new presentation')
    expect(wrapper.get('button[type="submit"]').text()).toBe('Submit presentation')
  })

  it('renders the workshop form page', async () => {
    const wrapper = await mountPage(WorkshopFormPage)
    expect(wrapper.get('h1.brand-heading').text()).toBe('new workshop')
    expect(wrapper.get('button[type="submit"]').text()).toBe('Submit workshop')
  })

  it('renders the rate page', async () => {
    const wrapper = await mountPage(RatePage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the vote-for-papers page', async () => {
    const wrapper = await mountPage(VoteForPapersPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin layout wrapper', async () => {
    const wrapper = await mountPage(AdminPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin agenda page', async () => {
    const wrapper = await mountPage(AdminAgendaPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin pages management page', async () => {
    const wrapper = await mountPage(AdminPagesPage)
    expect(wrapper.html()).toBeDefined()
    expect(wrapper.get('h1.brand-heading').text()).toBe('pages')
    expect(wrapper.findAll('button.bg-primary').map((b) => b.text())).toEqual(['Create page'])
    expect(wrapper.find('table').element.closest('.brand-table')).not.toBeNull()
  })

  it('renders the admin faq page', async () => {
    const wrapper = await mountPage(AdminFaqPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin partners page', async () => {
    const wrapper = await mountPage(AdminPartnersPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin presentations page', async () => {
    const wrapper = await mountPage(AdminPresentationsPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin presentation preview page', async () => {
    const wrapper = await mountPage(AdminPresentationPreviewPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin rates page', async () => {
    const wrapper = await mountPage(AdminRatesPage)
    expect(wrapper.html()).toBeDefined()
  })

  it('renders the admin users page', async () => {
    const wrapper = await mountPage(AdminUsersPage)
    expect(wrapper.html()).toBeDefined()
  })
})
