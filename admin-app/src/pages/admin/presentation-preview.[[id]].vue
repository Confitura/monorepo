<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getAllPresentations, getById, getCospeakers, accept, reject } from '@/utils/api.ts'
import type { FullPresentation, User } from '@/utils/api'
import { Notify } from '@/stores/notification'

const route = useRoute()
const presentationId = (route.params as { id?: string }).id as string
// Set only by the links of a past Edition's pages, so the talk is read-only.
const pastYear = route.query.year ? Number(route.query.year) : undefined

const loading = ref(true)
const actionLoading = ref(false)
const presentation = ref<FullPresentation | null>(null)
const cospeakers = ref<User[]>([])

// Profiles saved before the backend stored a bare host with https:// still hold one; the webpage links it over https too.
function websiteUrl(www?: string) {
  const url = www && !/^[a-z][a-z0-9+-]*:/i.test(www) ? `https://${www}` : www
  return /^https?:\/\//i.test(url ?? '') ? url : undefined
}

// Tag per components.md: PL / EN as an outline chip with the full name on hover
const languageCodes: Record<string, [string, string]> = {
  Polish: ['PL', 'In Polish'],
  English: ['EN', 'In English'],
}

async function loadData() {
  try {
    // There is no get-by-id in PresentationControllerApi, fetch all and find one
    const presList = await getAllPresentations({ query: { year: pastYear } })
    const items = presList.data || []
    presentation.value = (items as FullPresentation[]).find(p => p.id === presentationId) || null
  } catch (e) {
    console.error('Failed to load presentation', e)
  }
  try {
    // getCospeakers names the speakers; their bios and links come from each one's profile.
    const cos = await getCospeakers({ path: { presentationId } })
    // A profile that fails to load leaves out that speaker, not all of them.
    const profiles = await Promise.allSettled((cos.data || []).map((sp) => getById({ path: { id: sp.id! } })))
    cospeakers.value = profiles.flatMap((profile) => (profile.status === 'fulfilled' ? [profile.value.data] : []))
  } catch (e) {
    console.warn('Failed to load cospeakers', e)
  } finally {
    loading.value = false
  }
}

async function acceptPresentation() {
  if (!presentation.value?.id) return
  actionLoading.value = true
  try {
    await accept({ path: { presentationId: presentation.value.id } })
    Notify.success(`Approved ${presentation.value.title}`)
    await loadData()
  } catch (e) {
    console.error(e)
    Notify.error('Failed to approve')
  } finally {
    actionLoading.value = false
  }
}

async function rejectPresentation() {
  if (!presentation.value?.id) return
  actionLoading.value = true
  try {
    await reject({ path: { presentationId: presentation.value.id } })
    Notify.success(`Rejected ${presentation.value.title}`)
    await loadData()
  } catch (e) {
    console.error(e)
    Notify.error('Failed to reject')
  } finally {
    actionLoading.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<template>
  <v-container fluid>
    <v-row justify="center">
      <v-col cols="12" md="10" lg="8">
        <div class="d-flex justify-space-between align-end mb-6">
          <SectionHeading title="Presentation preview" />
          <!-- the one page-level action: approving, or taking the approval back -->
          <template v-if="presentation && !pastYear">
            <v-btn
              v-if="presentation.status !== 'accepted'"
              :loading="actionLoading"
              color="primary"
              prepend-icon="mdi-check-outline"
              @click="acceptPresentation"
            >Accept</v-btn>
            <v-btn
              v-else
              :loading="actionLoading"
              color="error"
              variant="outlined"
              prepend-icon="mdi-close"
              @click="rejectPresentation"
            >Remove acceptance</v-btn>
          </template>
        </div>
        <v-progress-circular v-if="loading" indeterminate color="primary" />
        <v-alert v-else-if="!presentation" type="error" title="Not found" text="Presentation could not be loaded." />
        <!-- SessionCard (components.md): a lid over a square card. The lid is jam because the room is not known here. -->
        <div v-else class="preview-session">
          <span class="preview-lid" />
          <v-card rounded="0" class="preview">
            <v-card-text>
              <div class="d-flex flex-wrap align-center ga-2 mb-2">
                <v-chip label size="small" variant="outlined">{{ presentation.isWorkshop ? 'Workshop' : 'Presentation' }}</v-chip>
                <v-chip
                  v-if="presentation.language"
                  label
                  size="small"
                  variant="outlined"
                  class="mono"
                  :title="languageCodes[presentation.language]?.[1]"
                >{{ languageCodes[presentation.language]?.[0] ?? presentation.language }}</v-chip>
              </div>
              <h2 class="mb-2">{{ presentation.title }}</h2>
              <div v-if="presentation.shortDescription" class="mb-4 text-body-2">
                {{ presentation.shortDescription }}
              </div>
              <div class="mb-6" style="white-space: pre-wrap">{{ presentation.description }}</div>

              <v-row class="mb-4" dense>
                <v-col cols="12" md="6">
                  <strong>Status:</strong>
                  <v-chip
                    size="small"
                    label
                    class="ml-2 text-capitalize"
                    :color="presentation.status === 'accepted' ? 'green' : (presentation.status === 'rejected' ? 'red' : 'grey')"
                    variant="tonal"
                  >{{ presentation.status || '-' }}</v-chip>
                </v-col>
                <v-col cols="12" md="6">
                  <strong>Level:</strong> {{ presentation.level || '-' }}
                </v-col>
                <v-col v-if="presentation.isWorkshop" cols="12" md="6">
                  <div><strong>Free:</strong> {{ presentation.isFree ? 'Yes' : 'No' }}</div>
                  <div v-if="presentation.expectedPrice != null"><strong>Expected price:</strong> <span class="mono">{{ presentation.expectedPrice }}</span> PLN</div>
                  <div v-if="presentation.durationInMinutes != null"><strong>Duration:</strong> <span class="mono">{{ presentation.durationInMinutes }}</span> min</div>
                  <div v-if="presentation.maxGroupSize != null"><strong>Max group size:</strong> <span class="mono">{{ presentation.maxGroupSize }}</span></div>
                </v-col>
                <v-col cols="12">
                  <strong>Tags:</strong>
                  <v-chip
                    v-for="tag in (presentation.tags || [])"
                    :key="String(tag)"
                    class="ma-1"
                    size="small"
                    label
                    color="primary"
                    variant="tonal"
                  >{{ String(tag) }}</v-chip>
                </v-col>
              </v-row>

              <h3 class="mt-6 mb-2">speakers</h3>
              <div v-if="(presentation.speakers && presentation.speakers.length) || cospeakers.length">
                <v-row>
                  <!-- Names from presentation payload -->
                  <v-col v-if="presentation.speakers && presentation.speakers.length" cols="12">
                    <div class="text-subtitle-2 mb-2">Declared speakers:</div>
                    <div>
                      {{ presentation.speakers.map(s => s.name).join(', ') }}
                    </div>
                  </v-col>

                  <!-- Detailed bios from cospeakers endpoint -->
                  <v-col v-for="sp in cospeakers" :key="sp.id" cols="12" md="6">
                    <v-card variant="tonal" rounded="0" class="mb-3">
                      <v-card-title class="py-3">
                        <div class="d-flex align-center">
                          <v-avatar v-if="sp.photo" size="40" class="mr-3">
                            <v-img :src="sp.photo" alt="" />
                          </v-avatar>
                          <div>
                            <div class="text-subtitle-1">{{ sp.name }}</div>
                            <div v-if="sp.www || sp.twitter || sp.github" class="text-caption">
                              <a v-if="websiteUrl(sp.www)" :href="websiteUrl(sp.www)" target="_blank" rel="noopener noreferrer">Website</a>
                              <span v-if="sp.twitter"> • @{{ sp.twitter }}</span>
                              <span v-if="sp.github"> • {{ sp.github }}</span>
                            </div>
                          </div>
                        </div>
                      </v-card-title>
                      <v-card-text>
                        <div v-if="sp.bio" style="white-space: pre-wrap">{{ sp.bio }}</div>
                        <div v-else class="text-medium-emphasis">No bio provided.</div>
                      </v-card-text>
                    </v-card>
                  </v-col>
                </v-row>
                <div v-if="!cospeakers.length" class="text-caption text-medium-emphasis">
                  Bios are not available for the listed speakers in this view.
                </div>
              </div>
              <div v-else class="text-medium-emphasis">No speakers assigned.</div>
              <div>
                <Rating :presentation="presentation"/>
              </div>
            </v-card-text>
          </v-card>
        </div>
      </v-col>
    </v-row>
  </v-container>
</template>

<style scoped>
/* lid-height, lid-ratio and lid-gap from docs/design-system/tokens.css */
.preview-session {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.preview-lid {
  width: 69%;
  height: 8px;
  background: rgb(var(--v-theme-primary));
}

.preview-session .preview {
  align-self: stretch;
}
</style>
