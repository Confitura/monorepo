<template>
  <div class="partners">
    <PageHeader class="header" type="peace">
      <template #title>
        <span class="header__partner-type">{{ partner.type }} partner</span>
        {{ partner.name }}
      </template>
    </PageHeader>
    <Box class="content" color="white" :full="false">
      <article class="partner">
        <div class="partner__logo-container">
          <a :href="partner.www" target="_blank" rel="noopener">
            <img
              class="partner__logo"
              :class="{
                [`partner__logo--${partner.orientation}`]: partner.orientation
              }"
              :src="resolveImage(partner.logo)"
              :alt="partner.name"
            />
          </a>
        </div>
        <div class="partner__description" v-html="description"></div>
      </article>
    </Box>
    <Contact />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import Box from '@/components/Box.vue'
import Contact from '@/components/Contact.vue'
import { usePartnersStore, type Partner } from '@/stores/partnersStore'
import { useRoute } from 'vue-router'

const route = useRoute()
const partnersStore = usePartnersStore()
const {data: partnersData, error: partnersError} = await useArchiveFetch('/partners/list.json', {key: 'partners'})
partnersStore.setPartners(partnersData.value as never)
// A failed list fetch (not a 404) leaves the hardcoded fallback list, which may lack a real partner: keep the 503.
const listFailed = partnersError.value && partnersError.value.statusCode !== 404
if (!listFailed && !partnersStore.getPartnerById(route.params.id as string)) {
  throw createError({statusCode: 404, statusMessage: 'Partner not found', fatal: true})
}
const partner = ref<Partner>({
  name: "",
  description: "",
  id: "",
  logo: "",
  type: "",
  www: ""
})

function loadPartner() {
  const id = route.params.id as string
  const foundPartner = partnersStore.getPartnerById(id)
  if (foundPartner) {
    partner.value = foundPartner
  }
}

await callOnce('partner', () => {
  loadPartner();
})

const description = computed(() => {
  return renderMarkdown(partner.value.description)
})

const imgUrls = import.meta.glob('~/assets/partners/2026/*', {
  import: 'default',
  eager: true
})

function resolveImage(path: string): string {
  if (!path) return ''
  if (/^https?:\/\//.test(path)) return path
  return `${imgUrls[path] ?? path}`
}

onMounted(() => {
  loadPartner();
  window.scrollTo(0, 0)

})

// --- SEO: Dynamic head tags for partner detail page ---
function capitalizeFirst(s: string): string {
  if (!s) return s
  return s.charAt(0).toUpperCase() + s.slice(1)
}

function plainText(input: string): string {
  if (!input) return ''
  // Basic markdown cleanup: links, emphasis, headers, images
  return input
    .replace(/!\[[^\]]*\]\([^\)]*\)/g, ' ')
    .replace(/\[([^\]]+)\]\([^\)]*\)/g, '$1')
    .replace(/[#>*_`~>-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
}

const seoTitle = computed(() => {
  const name = partner.value?.name
  const type = capitalizeFirst(partner.value?.type || '')
  return name ? `${name} — ${type ? type + ' ' : ''}Partner — Confitura 2026` : 'Partner — Confitura 2026'
})

const seoDescription = computed(() => {
  const base = plainText(partner.value?.description || 'Learn more about our partners and sponsors at Confitura 2026.')
  return base.length > 160 ? base.slice(0, 157) + '...' : base
})

const seoImage = computed(() => partner.value?.logo ? resolveImage(partner.value.logo) : '')

useHead({
  title: seoTitle,
  meta: [
    { name: 'description', content: seoDescription },
    { property: 'og:title', content: seoTitle },
    { property: 'og:description', content: seoDescription },
    { property: 'og:type', content: 'website' },
    { property: 'og:image', content: seoImage },
    { name: 'twitter:card', content: 'summary' },
    { name: 'twitter:title', content: seoTitle },
    { name: 'twitter:description', content: seoDescription },
    { name: 'twitter:image', content: seoImage }
  ]
})
</script>

<style lang="scss" scoped>
.partners {
  overflow: hidden;
}

.header {
  overflow: hidden;

  &__partner-type {
    display: block;

    ::first-letter {
      text-transform: capitalize;
    }
  }
}

.header-img {
  width: 500px;
  top: 50px;
  left: 60px;
  transform: rotate(-10deg);
  position: absolute;
  @media (max-width: 576px) {
    width: 500px;
    top: 0;
    position: unset;
    margin-top: 470px;
  }
}

.type-header {
  font-size: 2.7rem;
  color: var(--brand-color);
  margin-bottom: 3rem;
  font-weight: bold;

  &__breaker {
    @media (max-width: 576px) {
      display: none;
    }
  }

  &:first-letter {
    text-transform: capitalize;
  }
}

.partner {
  display: grid;
  grid-template-columns: 1fr;
  grid-gap: 2rem;
  @media (min-width: 768px) {
    grid-template-columns: 1fr 2fr;
  }

  & &__logo-container {
    padding: 1.5rem 1rem 1rem;
    text-align: center;

    .partner__logo {
      width: auto;
      height: auto;
      max-width: 500px;
      max-height: 200px;
      min-width: 190px;
      object-fit: contain;
    }

    .partner__logo--horizontal {
      min-width: 250px;
      max-width: 300px;
    }
  }

  & &__description {
    font-size: 1.5rem;
    line-height: 2rem;
  }
}
</style>
<style lang="scss">
.partner {
  a {
    color: var(--brand-color);
  }
}
</style>