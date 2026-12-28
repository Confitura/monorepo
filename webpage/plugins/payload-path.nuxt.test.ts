// @vitest-environment nuxt
import { describe, it, expect } from 'vitest'
import plugin from './payload-path.server'

describe('the rendered payload path', () => {
  it('leaves out the query string', () => {
    const nuxtApp = { payload: { path: '/speakers/1?a=1&b=2' } }
    ;(plugin as unknown as (app: unknown) => void)(nuxtApp)
    expect(nuxtApp.payload.path).toBe('/speakers/1')
  })
})
