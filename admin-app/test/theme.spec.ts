import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import vuetify from '@/plugins/vuetify'

// The design tokens are the independent source of truth for the values.
const tokens: Record<string, string | Record<string, string>> =
  Object.fromEntries(
    JSON.parse(
      readFileSync('../docs/design-system/tokens.json', 'utf8'),
    ).color.tokens.map(
      (t: { name: string; value: string | Record<string, string> }) => [
        t.name,
        t.value,
      ],
    ),
  )
const token = (name: string, mode: string) => {
  const v = tokens[name]
  return typeof v === 'string' ? v : v[mode]
}

describe.each(['light', 'dark'])('%s theme', (mode) => {
  const theme = vuetify.theme.themes.value[mode]

  it('takes its colours from the design tokens', () => {
    expect(theme.dark).toBe(mode === 'dark')
    expect(theme.colors).toMatchObject({
      primary: token('jam', mode),
      'primary-press': token('jam-press', mode),
      'on-primary': token('on-jam', mode),
      black: token('black', mode),
      'on-black': token('white', mode),
      error: token('jam-ink', mode),
      'on-error': token('on-ink', mode),
      background: token('surface-sunk', mode),
      surface: token('surface-raised', mode),
      'surface-variant': token('surface', mode),
      'on-background': token('ink', mode),
      'on-surface': token('ink', mode),
      'on-surface-variant': token('ink-muted', mode),
      plum: token('plum', mode),
      apricot: token('apricot', mode),
      gooseberry: token('gooseberry', mode),
      blueberry: token('blueberry', mode),
    })
    expect(theme.variables['border-color']).toBe(token('line', mode))
  })

  it('is flat: a full-strength line border and no shadows', () => {
    expect(theme.variables['border-opacity']).toBe(1)
    expect(theme.variables['shadow-key-opacity']).toBe(0)
    expect(theme.variables['shadow-ambient-opacity']).toBe(0)
  })
})

describe('fonts', () => {
  it.each([
    'Outfit-Variable.woff2',
    'OFL-Outfit.txt',
    'JetBrainsMono-Variable.woff2',
    'OFL-JetBrainsMono.txt',
  ])('ships %s', (file) => {
    expect(readFileSync(`src/assets/fonts/${file}`).length).toBeGreaterThan(0)
  })
})
