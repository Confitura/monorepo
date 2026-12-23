<script setup lang="ts">
import type {RouteLocationRaw, RouteMap} from 'vue-router'

// The menu by topic, in order. Each page file still decides whether its link shows: it needs an icon,
// no skipMenu, and the visitor must pass its requiresAuth/requiresAdmin.
const groups: { heading?: string; pages: (keyof RouteMap)[] }[] = [
  {pages: ['/dashboard']},
  {heading: 'my confitura', pages: ['/homepage.[[id]]', '/vote-for-papers', '/rate.[[entryId]]', '/rooms/']},
  {heading: 'programme', pages: ['/admin/presentations', '/admin/vote-results', '/admin/agenda', '/admin/rates']},
  {heading: 'website', pages: ['/admin/news', '/admin/faq', '/admin/pages', '/admin/partners']},
  {heading: 'settings', pages: ['/admin/editions', '/admin/users']},
]

const appStore = useAppStore()
const {drawer: drawerStored} = storeToRefs(appStore)

const {mobile, lgAndUp, width} = useDisplay()
const drawer = computed({
  get() {
    return drawerStored.value || !mobile.value
  },
  set(val: boolean) {
    drawerStored.value = val
  },
})
const rail = computed(() => !drawerStored.value && !mobile.value)

drawerStored.value = lgAndUp.value && width.value !== 1280

const router = useRouter()
const authStore = useAuthStore()
const menu = computed(() => {
  const user = authStore.user
  return groups
    .map(({heading, pages}) => ({
      heading,
      items: pages
        // resolved, so a child of /admin carries the parent's requiresAdmin
        .map((name) => ({name, meta: router.resolve({name} as RouteLocationRaw).meta}))
        .filter(({meta}) => meta.icon && !meta.skipMenu
          && (!meta.requiresAuth || user) && (!meta.requiresAdmin || user?.isAdmin)),
    }))
    .filter(({items}) => items.length)
})
</script>

<template>
  <v-navigation-drawer
    v-model="drawer"
    :expand-on-hover="rail"
    :rail="rail"
    floating
  >
    <template #prepend>
      <v-list>
        <v-list-item class="pa-1" href="https://confitura.pl"  target="_blank">
          <template #prepend>
            <v-icon
              icon="custom:confitura"
              size="x-large"
              class="drawer-header-icon"
              color="primary"
            />
          </template>
          <v-list-item-title
            class="text-h5 font-weight-bold"
            style="line-height: 2rem; text-overflow: clip"
          >
            <span class="text-primary">welcome</span>
          </v-list-item-title>
        </v-list-item>
      </v-list>
    </template>
    <v-list nav density="compact">
      <template v-for="group in menu" :key="group.heading">
        <v-list-subheader v-if="group.heading">{{ group.heading }}</v-list-subheader>
        <AppDrawerItem v-for="item in group.items" :key="item.name" :item="item"/>
      </template>
    </v-list>
    <v-spacer/>
    <template #append>
      <v-list-item class="drawer-footer px-0 d-flex flex-column justify-center">
        <div class="text-caption pt-6 pb-1 pt-md-0 text-center text-no-wrap">
          &copy; Confitura 2026
        </div>
      </v-list-item>
    </template>
  </v-navigation-drawer>
</template>

<style>
.v-navigation-drawer {
  transition-property: box-shadow, transform, visibility, width, height, left, right, top, bottom,
  border-radius !important;
  overflow: hidden;

  &.v-navigation-drawer--rail {
    &:not(.v-navigation-drawer--is-hovering) {
      .drawer-footer {
        transform: translateX(-160px);
      }

      .drawer-header-icon {
        height: 1em !important;
        width: 1em !important;
      }

      /* no room for headings in the rail; hidden, not removed, so the icons don't jump on hover */
      .v-list-subheader__text {
        opacity: 0;
      }
    }
  }

  .v-navigation-drawer__content {
    overflow-y: hidden;

    &:hover {
      overflow-y: overlay;
    }
  }

  .drawer-footer {
    transition: all 0.2s;
    min-height: 30px;
  }

  .drawer-header-icon {
    opacity: 1 !important;
    height: 1.2em !important;
    width: 1.2em !important;
    transition: all 0.2s;
    margin-right: -10px;
  }

  .v-list-item {
    /* the rail geometry keeps 0.2s; for a repeated property the last entry wins, so colours take 150ms */
    transition:
      all 0.2s,
      color 150ms,
      background-color 150ms,
      border-color 150ms,
      outline-color 150ms;
  }
}
</style>
