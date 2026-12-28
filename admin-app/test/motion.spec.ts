import { readdirSync, readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'

// jsdom computes no Vuetify CSS, so this reads the sources: global.css (what we cap) and
// Vuetify's own component CSS (what already transitions).
const strip = (css: string) => css.replace(/\/\*[\s\S]*?\*\//g, '')
const rules = (css: string) =>
  [...strip(css).matchAll(/([^{}]+)\{([^{}]*)\}/g)].map((m) => ({
    selectors: m[1].split(',').map((s) => s.trim().replace(/\s+/g, ' ')),
    body: m[2],
  }))
const ms = (v: string) => parseFloat(v) * (v.endsWith('ms') ? 1 : 1000)

const vuetifyDir = 'node_modules/vuetify/lib'
const vuetifyRules = readdirSync(vuetifyDir, { recursive: true })
  .filter((f) => String(f).endsWith('.css'))
  .flatMap((f) => rules(readFileSync(`${vuetifyDir}/${f}`, 'utf8')))
const globalCss = readFileSync('src/assets/styles/global.css', 'utf8')

describe('colour transitions (brand: 150ms at most)', () => {
  const capped = rules(globalCss).filter(
    (r) => /(^|[\s;])transition-duration:/.test(r.body), // not the progress bar's --v-…-transition-duration
  )

  it('caps some Vuetify parts', () => {
    expect(capped.length).toBeGreaterThan(0)
  })

  it.each(capped.map((r) => [r.selectors.join(', '), r] as const))(
    '%s runs in 150ms or less',
    (_, r) => {
      const durations = r.body.match(/transition-duration:\s*([^;]+)/)![1]
      for (const d of durations.split(','))
        expect(ms(d.trim())).toBeLessThanOrEqual(150)
    },
  )

  // A duration alone on an element without a transition would give it `all <duration>`.
  it.each(capped.flatMap((r) => r.selectors))(
    '%s only caps a transition Vuetify already declares',
    (selector) => {
      // the dialog scrim is scoped from Vuetify's generic .fade-transition-*
      const base = selector
        .replace(/:not\([^)]*\)/g, '')
        .replace('.v-overlay__scrim.', '.')
      const original = vuetifyRules.find(
        (r) =>
          r.selectors.includes(base) &&
          /transition-property:|transition:[^;]*\b(opacity|background|background-color|color|outline-color)\b/.test(
            r.body,
          ),
      )
      expect(original, base).toBeDefined()
    },
  )

  it('keeps the prefers-reduced-motion rule', () => {
    expect(globalCss).toMatch(
      /prefers-reduced-motion: reduce\)[^}]*\{[^}]*\{[^}]*transition: none !important/,
    )
  })

  // `transition: 0.2s ...` has no property (or says `all`): restate it with the colours at 150ms
  const restated = rules(globalCss).filter((r) =>
    /transition:\s*all/.test(r.body),
  )
  it.each(restated.flatMap((r) => r.selectors))(
    '%s keeps its `all` and takes colours in 150ms',
    (selector) => {
      const own = restated.find((r) => r.selectors.includes(selector))!
      expect(own.body).toMatch(
        /(^|[\s,:])color (150ms|min\(150ms, var\([^)]*\)\))/,
      )
      const original = vuetifyRules
        .find((r) => r.selectors.includes(selector))
        ?.body.match(
          /transition:\s*([\d.]+m?s|var\([^)]*\))\s+(?:all\s+)?(cubic-bezier\([^)]*\))([^;]*)/,
        )
      expect(original, selector).not.toBeNull()
      // Vuetify's duration and easing, and any entries after them (the progress bar's `mask-size 0s`)
      expect(own.body.replace(/\s+/g, ' ')).toContain(
        `all ${original![1]} ${original![2]}${original![3]}`,
      )
    },
  )

  it("narrows the drawer's list items to colours in 150ms", () => {
    const item = rules(
      readFileSync('src/components/layout/AppDrawer.vue', 'utf8').split(
        '<style>',
      )[1],
    ).find((r) => r.selectors.includes('.v-list-item'))!
    for (const p of [
      'color',
      'background-color',
      'border-color',
      'outline-color',
    ])
      expect(item.body).toMatch(new RegExp(`(^|[\\s,:])${p} 150ms`))
  })
})
