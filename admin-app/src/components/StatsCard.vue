<script setup lang="ts">
withDefaults(
  defineProps<{
    title: string
    value: number | null
    unit?: string
    formatter?: (v: number) => string
  }>(),
  {
    value: null,
    unit: '',
    formatter: (v: number) => v.toString(),
  },
)
</script>

<template>
  <v-card class="stats-card" flat>
    <div class="stats-value">
      {{ value != null ? formatter(value) : '' }}
      <small v-if="unit">{{ unit }}</small>
    </div>
    <!-- StatGrid labels are lowercase; lowercased here so callers cannot break it -->
    <div class="stats-label">{{ title.toLowerCase() }}</div>
    <div v-if="$slots.footer" class="stats-footer">
      <slot name="footer" />
    </div>
  </v-card>
</template>

<style scoped>
/* StatGrid (docs/design-system/components.md): a big bold figure over a bold label, in words */
.stats-card {
  padding: 24px;
}
.stats-label {
  font-size: 1.25rem;
  font-weight: 700;
  line-height: 1.15;
  color: rgb(var(--v-theme-on-surface-variant));
}
.stats-value {
  font-size: 4rem;
  font-weight: 700;
  line-height: 1.15;
  font-variant-numeric: tabular-nums;
  /* jam passes on white only for large text, which the figure is */
  color: rgb(var(--v-theme-primary));
}
.stats-value small {
  font-size: 1.25rem;
}
.stats-footer {
  margin-top: 8px;
  font-size: 0.875rem;
  color: rgb(var(--v-theme-on-surface-variant));
}
</style>
