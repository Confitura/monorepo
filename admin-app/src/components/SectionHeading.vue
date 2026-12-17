<script setup lang="ts">
defineProps<{ title: string; lead?: string; band?: boolean }>()
</script>

<template>
  <header class="section-heading" :class="{ 'section-heading--band': band }">
    <span class="section-heading__lid" aria-hidden="true" />
    <!-- brand headings are lowercase whatever the caller passes -->
    <h1 class="brand-heading">{{ title.toLowerCase() }}</h1>
    <p v-if="lead" class="section-heading__lead">{{ lead }}</p>
  </header>
</template>

<style scoped>
/* lid-width, lid-height and lid-gap from docs/design-system/tokens.css */
.section-heading__lid {
  display: block;
  width: 48px;
  height: 8px;
  margin-bottom: 4px;
  background: rgb(var(--v-theme-primary));
}
.section-heading__lead {
  margin-top: 24px;
  max-width: 44rem;
  font-size: 1.75rem;
  line-height: 1.15;
}
/* on a jam fill the title and lid are white */
.section-heading--band .section-heading__lid {
  background: rgb(var(--v-theme-on-primary));
}
.section-heading--band .brand-heading,
.section-heading--band .section-heading__lead {
  color: rgb(var(--v-theme-on-primary));
}
</style>
