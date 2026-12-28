<script setup lang="ts">
import type { RouteMeta, RouteLocationRaw } from 'vue-router'

const { item } = defineProps<{
  item: { name: string; meta?: RouteMeta }
}>()
const title = toRef(() => item.meta?.title?.toLowerCase())
const icon = toRef(() => item.meta?.icon)
const to = computed(() => ({ name: item.name }) as RouteLocationRaw)
</script>

<template>
  <v-list-item
    :to="to"
    :prepend-icon="icon"
    active-class="drawer-item--active"
    :title="title"
  />
</template>

<style>
/* Current item: bold ink with a 2px jam underline, no tinted pill */
.drawer-item--active {
  font-weight: 700;
  & > .v-list-item__overlay {
    opacity: 0;
  }
  .v-list-item-title {
    text-decoration: underline 2px rgb(var(--v-theme-primary));
    text-underline-offset: 4px;
  }
}
</style>
