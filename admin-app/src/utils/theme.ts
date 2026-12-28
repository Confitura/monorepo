// Vuetify themes built from docs/design-system/tokens.json (light and dark values per token).
const common = {
  'border-opacity': 1,
  'shadow-key-opacity': 0,
  'shadow-ambient-opacity': 0,
  'high-emphasis-opacity': 1,
}

export const themes = {
  light: {
    dark: false,
    colors: {
      primary: '#ee1f46', // jam
      'primary-press': '#cb0f33', // jam-press, hover/active of a jam fill
      'on-primary': '#ffffff',
      black: '#000000', // black, the header band in both themes
      'on-black': '#ffffff',
      error: '#d60036', // jam-ink
      'on-error': '#ffffff',
      background: '#f6f2f3', // surface-sunk
      surface: '#ffffff', // surface-raised
      'surface-variant': '#ffffff', // surface
      'on-background': '#000000', // ink
      'on-surface': '#000000',
      'on-surface-variant': '#5f575a', // ink-muted
      plum: '#7a3b9c', // the programme flavours, for charts and tracks
      apricot: '#cc7000',
      gooseberry: '#4e8a1a',
      blueberry: '#2f55d4',
    },
    variables: { ...common, 'border-color': '#eaeaea' }, // line
  },
  dark: {
    dark: true,
    colors: {
      primary: '#ee1f46',
      'primary-press': '#cb0f33',
      'on-primary': '#ffffff',
      black: '#000000',
      'on-black': '#ffffff',
      error: '#ff3d6b',
      'on-error': '#000000',
      background: '#0e0c0d',
      surface: '#171415',
      'surface-variant': '#000000',
      'on-background': '#ffffff',
      'on-surface': '#ffffff',
      'on-surface-variant': '#aba2a5',
      plum: '#c08ae0',
      apricot: '#ffb547',
      gooseberry: '#94cf5f',
      blueberry: '#7f9cff',
    },
    variables: { ...common, 'border-color': '#2e292b' },
  },
}
