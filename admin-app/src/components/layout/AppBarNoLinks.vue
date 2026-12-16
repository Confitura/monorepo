<script setup lang="ts">
import {useToggle, useDark} from '@vueuse/core'

const theme = useTheme()
const {user} = storeToRefs(useAuthStore())
const route = useRoute()
const isDark = useDark({
  onChanged(dark: boolean) {
    theme.global.name.value = dark ? 'dark' : 'light'
  },
})
const toggleDark = useToggle<true, false | null>(isDark)

function logout() {
  useAuthStore().logout()
}
</script>

<template>
  <v-app-bar flat color="black">
    <a href="https://confitura.pl" class="app-bar-logo ml-4">
      <img src="/confitura-logo-reversed.svg" alt="Confitura" height="32"/>
    </a>
    <v-spacer/>

    <div>
      <v-switch
        :model-value="isDark"
        color=""
        hide-details
        density="compact"
        inset
        false-icon="mdi-white-balance-sunny"
        true-icon="mdi-weather-night"
        style="opacity: 0.8"
        @update:model-value="toggleDark"
      />
    </div>
  </v-app-bar>
</template>

<style scoped>
:deep(.v-breadcrumbs-divider) {
  opacity: 0.5;
}

:deep(.v-switch__thumb .v-icon) {
  --v-icon-size-multiplier: 1.2 !important;
}

.app-bar-logo {
  display: flex;
}

</style>
