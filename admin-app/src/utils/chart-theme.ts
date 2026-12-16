import { computed } from 'vue'
import { useTheme } from 'vuetify'

// ECharts colours from the design tokens (not ECharts' defaults): jam and ink first, then the flavours.
export function useChartTheme() {
  const theme = useTheme()
  return computed(() => {
    const c = theme.current.value.colors as Record<string, string>
    return {
      color: [
        c.primary,
        c['on-surface'],
        c.plum,
        c.apricot,
        c.gooseberry,
        c.blueberry,
      ],
      textStyle: { color: c['on-surface'] },
    }
  })
}
