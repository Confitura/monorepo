import { describe, it, expect, vi } from 'vitest'

vi.stubGlobal('defineEventHandler', (handler: unknown) => handler)
const { default: middleware } = await import('./cache-key')

const keyedUrl = (originalUrl: string) => {
  const event = { node: { req: { originalUrl } } }
  middleware(event as never)
  return event.node.req.originalUrl
}

describe('page cache key', () => {
  it.each(['/speakers/1', '/speakers/1?a=1', '/speakers/1?b=2&c=?'])('is the page path for %s', (url) => {
    expect(keyedUrl(url)).toBe('/speakers/1')
  })

  it('keeps the path as it was requested', () => {
    expect(keyedUrl('/news/za%C5%BC%3F?a=1')).toBe('/news/za%C5%BC%3F')
  })
})
