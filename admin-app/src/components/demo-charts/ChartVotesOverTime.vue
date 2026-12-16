<script setup lang="ts">
import type {ECOption} from '@/plugins/echarts'
import {useChartTheme} from "@/utils/chart-theme.ts";

const props = defineProps<{ source: unknown[] }>()

const chartTheme = useChartTheme()

const option = computed<ECOption>(() => ({
  ...chartTheme.value,
  backgroundColor: 'transparent',
  title: {
    text: 'Votes over time',
    left: 'center',
    textStyle: {fontSize: 14},
  },
  tooltip: {
    trigger: 'axis',
  },
  grid: {
    top: 40,
    left: '2%',
    right: '3%',
    bottom: '3%',
    containLabel: true,
  },
  xAxis: {
    type: 'time',
  },
  yAxis: {
    type: 'value',
  },
  dataset: {source: props.source as any},
  series: [
    {
      name: 'votes',
      type: 'line',
      showSymbol: false,
      encode: {x: 'date', y: 'total'},
      lineStyle: {width: 3},
      areaStyle: {},
    },
  ],
}))
</script>

<template>
  <v-chart :option="option" autoresize/>
</template>
