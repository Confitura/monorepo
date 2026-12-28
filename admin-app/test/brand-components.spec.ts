import { readFileSync } from 'node:fs'
import { describe, expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { defineComponent, h } from 'vue'
import vuetify from '@/plugins/vuetify'
import SectionHeading from '@/components/SectionHeading.vue'
import StatsCard from '@/components/StatsCard.vue'
import { useChartTheme } from '@/utils/chart-theme'

const global = { plugins: [vuetify] }

describe('SectionHeading', () => {
  it('sets the title in lowercase under the lid', () => {
    const wrapper = mount(SectionHeading, {
      props: { title: 'Our Partners' },
      global,
    })
    expect(wrapper.get('h1').text()).toBe('our partners')
    expect(wrapper.get('h1').classes()).toContain('brand-heading')
    expect(wrapper.get('.section-heading__lid').attributes('aria-hidden')).toBe(
      'true',
    )
    expect(wrapper.find('.section-heading__lead').exists()).toBe(false)
  })

  it('shows the optional lead and the white variant for a jam fill', () => {
    const wrapper = mount(SectionHeading, {
      props: { title: 'numbers', lead: 'What we did', band: true },
      global,
    })
    expect(wrapper.get('.section-heading__lead').text()).toBe('What we did')
    expect(wrapper.classes()).toContain('section-heading--band')
  })

  it('centres and shows a marker slot before the title', () => {
    const wrapper = mount(SectionHeading, {
      props: { title: 'Room A', align: 'center' },
      slots: { marker: '<i class="marker" />' },
      global,
    })
    expect(wrapper.classes()).toContain('section-heading--center')
    expect(wrapper.find('h1 .marker').exists()).toBe(true)
  })
})

describe('StatsCard', () => {
  it('shows the figure over its label, lowercased', () => {
    const wrapper = mount(StatsCard, {
      props: { title: 'Users', value: 1234, unit: 'people' },
      slots: { footer: 'Registered' },
      global,
    })
    expect(wrapper.get('.stats-label').text()).toBe('users')
    expect(wrapper.get('.stats-value').text()).toBe('1234 people')
    expect(wrapper.get('.stats-footer').text()).toBe('Registered')
  })

  it('shows no figure until the value is known', () => {
    const wrapper = mount(StatsCard, {
      props: { title: 'Users', value: null },
      global,
    })
    expect(wrapper.get('.stats-value').text()).toBe('')
  })
})

describe.each(['light', 'dark'])('chart theme in the %s theme', (mode) => {
  // The design tokens are the independent source of truth for the values.
  const tokens = JSON.parse(
    readFileSync('../docs/design-system/tokens.json', 'utf8'),
  ).color.tokens as { name: string; value: string | Record<string, string> }[]
  const token = (name: string) => {
    const v = tokens.find((t) => t.name === name)!.value
    return typeof v === 'string' ? v : v[mode]
  }

  it('paints jam, ink and the programme flavours, not the ECharts defaults', () => {
    vuetify.theme.change(mode)
    let themed!: ReturnType<typeof useChartTheme>
    mount(
      defineComponent({
        setup() {
          themed = useChartTheme()
          return () => h('div')
        },
      }),
      { global },
    )
    const ink = token('ink')
    const option = themed({
      title: { text: 'Votes', textStyle: { fontSize: 14 } },
      legend: { bottom: 10 },
      xAxis: { type: 'time' },
      yAxis: { type: 'value' },
    })
    expect(option.color).toEqual(
      ['jam', 'ink', 'plum', 'apricot', 'gooseberry', 'blueberry'].map(token),
    )
    // text keeps the chart's own settings and takes the ink colour
    expect(option.title).toMatchObject({
      textStyle: { fontSize: 14, color: ink },
    })
    expect(option.legend).toMatchObject({
      bottom: 10,
      textStyle: { color: ink },
    })
    expect(option.xAxis).toMatchObject({
      type: 'time',
      axisLabel: { color: ink },
    })
    expect(option.yAxis).toMatchObject({
      type: 'value',
      axisLabel: { color: ink },
    })
  })

  it('adds no axes to a chart that has none', () => {
    let themed!: ReturnType<typeof useChartTheme>
    mount(
      defineComponent({
        setup() {
          themed = useChartTheme()
          return () => h('div')
        },
      }),
      { global },
    )
    expect(themed({ series: [] }).xAxis).toBeUndefined()
  })
})
