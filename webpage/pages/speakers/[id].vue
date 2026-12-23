<template>
  <div class="speaker">
    <PageHeader :title="speaker?.name" type="coder"></PageHeader>
    <Box class="content" color="white" :full="false">
      <div v-if="speaker" class="speaker__container">
        <div class="speaker__left">
          <img :src="photoUrl(speaker.photo, 400)" class="speaker__photo"/>
          <div class="speaker__social">
            <SocialLink
                class="speaker__social-link"
                type="twitter"
                :id="speaker.twitter"
            ></SocialLink>
            <SocialLink
                class="speaker__social-link"
                type="facebook"
                :id="speaker.facebook"
            ></SocialLink>
            <SocialLink
                class="speaker__social-link"
                type="github"
                :id="speaker.github"
            ></SocialLink>
            <SocialLink
                class="speaker__social-link"
                type="www"
                :id="speaker.www"
            ></SocialLink>
          </div>
        </div>
        <div class="speaker__right">
          <div class="speaker__name">{{ speaker.name }}</div>
          <div class="speaker__bio">{{ speaker.bio }}</div>
          <div class="speaker__presentation" v-for="presentation in speaker.presentations">
            <h2 class="speaker__presentation-title">
              <nuxt-link :to="presentation.isWorkshop ? `/workshops#${presentation.id}` : `/presentations#${presentation.id}`">
                <i class=" fas fa-hammer" title="workshop" v-if="presentation.isWorkshop"></i>
                <i class=" fas fa-microphone" title="presentation" v-else></i>
                {{ presentation.name }}
              </nuxt-link>
              <a v-if="scheduledIds.has(presentation.id)" class="speaker__calendar"
                 :href="icalUrl(presentation.id)" download
                 title="Add this talk to your calendar">
                <i class="fas fa-calendar-alt"></i>
              </a>
            </h2>
          </div>
        </div>
      </div>
    </Box>
    <Contact/>
  </div>
</template>

<script setup lang="ts">
import {useArchiveFetch} from '~/composables/useAPIFetch'
import {useScheduledPresentationIds} from '~/composables/useScheduledPresentationIds'
import { computed } from 'vue'

let route = useRoute()
let {data: speaker, error} = await useArchiveFetch(`/users/${route.params.id}/public.json`)
if (error.value?.statusCode === 404) {
  throw createError({statusCode: 404, statusMessage: 'Speaker not found', fatal: true})
}

const scheduledIds = useScheduledPresentationIds()
const icalUrl = (id: string) => `https://api.confitura.pl/api/agenda/ical/presentation/${id}`

// SEO: Dynamic head tags based on speaker data
const title = computed(() => {
  const name = (speaker as any)?.value?.name
  return name ? `${name} — Confitura 2026 Speaker` : 'Speaker — Confitura 2026'
})

const description = computed(() => {
  const base = ((speaker as any)?.value?.bio || 'Discover speakers and sessions at Confitura 2026.') as string
  const text = String(base)
  return text.length > 160 ? `${text.slice(0, 157)}...` : text
})

const image = computed(() => (speaker as any)?.value?.photo || '')

const speakerId = computed(() => (speaker as any)?.value?.id || route.params.id)

useHead({
  title,
  meta: [
    { name: 'description', content: description },
    { property: 'og:title', content: title },
    { property: 'og:description', content: description },
    { property: 'og:type', content: 'profile' },
    { property: 'og:image', content: image },
    { name: 'twitter:card', content: 'summary_large_image' },
    { name: 'twitter:title', content: title },
    { name: 'twitter:description', content: description },
    { name: 'twitter:image', content: image },
  ],
  script: computed(() => [{
    type: 'application/ld+json',
    innerHTML: JSON.stringify({
      '@context': 'https://schema.org',
      '@type': 'Person',
      name: (speaker as any)?.value?.name,
      image: (speaker as any)?.value?.photo,
      description: description.value,
      url: `https://confitura.pl/speakers/${speakerId.value}`,
    })
  }])
})
</script>

<style lang="scss" scoped>
@use "~/assets/colors" as *;
@use "~/assets/sizes" as *;
@use "~/assets/media" as *;
@use "~/assets/fonts" as *;

.speaker__presentation {
  margin-top: 2rem;

  a {
    text-decoration: none;
    color: inherit;

    &:hover {
      color: $brand;
    }
  }
}

.speaker__calendar {
  margin-left: 1rem;
  font-size: 0.9em;
  cursor: pointer;
}

.speaker {
  overflow: hidden;
}

.speaker__container {
  display: flex;
  flex-direction: column;
  @include md() {
    flex-direction: row;
  }
}

.speaker__left {
  flex-shrink: 0;
}

.speaker__right {
  @include md() {
    margin-left: 3rem;
  }
}

.speaker__photo {
  width: calc(100vw - 50px);
  height: calc(100vw - 50px);
  object-fit: cover;
  box-sizing: border-box;
  @include md() {
    width: 400px;
    height: 400px;
  }
}

.speaker__name {
  font-family: $font-bold;
  font-size: 2.5rem;
  color: $brand;
  margin-top: 2rem;
  @include md() {
    margin-top: 0;
    font-size: 3rem;
  }
}

.speaker__bio {
  font-size: 1.2rem;
  line-height: 1.7rem;
  margin-top: 2rem;
  white-space: pre-wrap;
  @include md() {
    font-size: 1.5rem;
    line-height: 2rem;
  }
}

.speaker__social {
  margin-top: 2rem;
  font-size: 3rem;
  @include md() {
    text-align: center;
  }

  &-link {
    margin-right: 2rem;
  }
}
</style>
