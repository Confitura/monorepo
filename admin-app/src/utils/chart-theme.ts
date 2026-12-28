import { useTheme } from 'vuetify'
import type { ECOption } from '@/plugins/echarts'

// Gives a chart option the design-token colours (not ECharts' defaults): jam and ink first, then the
// flavours. Call it inside the template so it follows the theme. ECharts' legend, axis and title
// defaults set their own greys, so each gets the ink colour too (only where the option has it).
export function useChartTheme() {
  const theme = useTheme()
  return (option: ECOption): ECOption => {
    const c = theme.current.value.colors as Record<string, string>
    const ink = c['on-surface']
    const inked = (part: unknown, key: 'textStyle' | 'axisLabel') =>
      part && {
        ...(part as object),
        [key]: { ...(part as Record<string, object>)[key], color: ink },
      }
    return {
      ...option,
      color: [c.primary, ink, c.plum, c.apricot, c.gooseberry, c.blueberry],
      textStyle: { color: ink },
      legend: inked(option.legend, 'textStyle'),
      title: inked(option.title, 'textStyle'),
      xAxis: inked(option.xAxis, 'axisLabel'),
      yAxis: inked(option.yAxis, 'axisLabel'),
    } as ECOption
  }
}
