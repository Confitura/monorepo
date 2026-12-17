<script setup lang="ts">
import { onMounted } from 'vue'
import {
  getUserEditions,
  getUserPresentations,
  getUserWorkshops,
  getById,
  getCospeakers,
  addCospeaker as apiAddCospeaker,
  removeCospeaker as apiRemoveCospeaker,
  deleteWorkshop,
  deletePresentation,
  resubmitPresentation,
  resubmitWorkshop,
} from '@/utils/api.ts'
import type {
  CospeakerDto,
  EditionDto,
  InlinePresentation,
  InlineWorkshop,
  User,
} from '@/utils/api'
import { useRoute } from 'vue-router'
import Rating from '@/components/homepage/rating.vue'

definePage({
  meta: {
    icon: 'mdi-home',
    title: 'Homepage',
    drawerIndex: 0,
    requiresAuth: true,
  },
})

const route = useRoute()

const presentations = ref<InlinePresentation[]>([])
const workshops = ref<InlineWorkshop[]>([])
const profile = ref<User>()
const cospeakers = ref<CospeakerDto[]>([])
const newCospeakerEmail = ref('')
const selectedPresentation = ref<InlinePresentation | null>(null)
const selectedWorkshop = ref<InlineWorkshop | null>(null)
const cospeakersDialogVisible = ref(false)
const isWorkshop = ref(false)
const editions = ref<EditionDto[]>([])
// Unset until the Editions load; the API then lists the Current Edition's talks.
const editionId = ref<string>()
// A past Edition's talks are read-only for speakers (ADR-0004).
const pastEdition = computed(() =>
  editions.value.some((e) => e.id === editionId.value && !e.current),
)

const user = useAuthStore().user
const userId = (route?.params as { id?: string })?.id || user?.jti || ''
// mirrors PresentationSecurity.canChangePresentation
const canChange = (item: InlinePresentation | InlineWorkshop) =>
  !pastEdition.value && (item.status !== 'accepted' || !!user?.isAdmin)

// Only the latest load may fill the lists, so a slow answer for an earlier pick is dropped.
// A counter, not the Edition id: the default load has none, yet the Current Edition gets preselected.
let latestLoad = 0

function loadPresentations() {
  const load = ++latestLoad
  const options = { path: { id: userId }, query: { editionId: editionId.value } }
  getUserPresentations(options)
    .then((res) => res.data)
    .then((data) => { if (load === latestLoad) presentations.value = data ?? [] })

  getUserWorkshops(options)
    .then((res) => res.data)
    .then((data) => { if (load === latestLoad) workshops.value = data ?? [] })
}

// The Current Edition is always listed, so the picker shows only for talks outside it.
function loadEditions() {
  getUserEditions({ path: { id: userId } })
    .then((res) => res.data)
    .then((data) => {
      editions.value = data ?? []
      editionId.value = editions.value.find((e) => e.current)?.id
    })
}

function loadUserProfile() {
  getById({ path: { id: userId } })
    .then((res) => res.data)
    .then((data) => { if (data) profile.value = data })
}

function loadCospeakers(id: string, workshop: boolean = false) {
  isWorkshop.value = workshop

  if (workshop) {
    selectedWorkshop.value = workshops.value.find((w) => w.id === id) || null
    selectedPresentation.value = null
  } else {
    selectedPresentation.value =
      presentations.value.find((p) => p.id === id) || null
    selectedWorkshop.value = null
  }

  getCospeakers({ path: { presentationId: id } })
    .then((res) => res.data)
    .then((data) => {
      cospeakers.value = Array.from(data ?? [])
      cospeakersDialogVisible.value = true
    })
    .catch((error) => {
      Notify.error(error.response?.data || 'Failed to load cospeakers')
    })
}

function addCospeaker(id: string) {
  if (!newCospeakerEmail.value) {
    Notify.warning('Please enter an email address')
    return
  }

  apiAddCospeaker({ path: { presentationId: id, email: newCospeakerEmail.value } })
    .then((res) => {
      Notify.success(`Cospeaker added`)
      newCospeakerEmail.value = ''
      loadCospeakers(id, isWorkshop.value)
    })
    .catch((error) => {
      Notify.error(error.response?.data || 'Failed to add cospeaker')
    })
}

function removeCospeaker(id: string, cospeakerId: string) {
  apiRemoveCospeaker({ path: { presentationId: id, id: cospeakerId } })
    .then((_) => {
      Notify.success(`Cospeaker removed`)
      loadCospeakers(id, isWorkshop.value)
    })
    .catch((error) => {
      Notify.error(error.response?.data || 'Failed to remove cospeaker')
    })
}

function deleteItem(
  item: InlinePresentation | InlineWorkshop,
  isWorkshop: boolean = false,
) {
  if (isWorkshop) {
    deleteWorkshop({ path: { userId, workshopId: item.id! } })
      .then((_) => Notify.success(`"${item.title}" deleted`))
      .then((_) => loadPresentations())
      .catch((error) => {
        Notify.error(error.response?.data || 'Failed to delete workshop')
      })
  } else {
    deletePresentation({ path: { userId, presentationId: item.id! } })
      .then((_) => Notify.success(`"${item.title}" deleted`))
      .then((_) => loadPresentations())
      .catch((error) => {
        Notify.error(error.response?.data || 'Failed to delete presentation')
      })
  }
}

// Copies a past Edition's talk into the Current Edition (ADR-0004), then shows the Current Edition.
async function submitAgain(item: InlinePresentation | InlineWorkshop, workshop: boolean = false) {
  try {
    if (workshop) {
      await resubmitWorkshop({ path: { userId, workshopId: item.id! } })
    } else {
      await resubmitPresentation({ path: { userId, presentationId: item.id! } })
    }
  } catch (error) {
    Notify.error(`Failed to submit "${item.title}" again`)
    return
  }
  Notify.success(`"${item.title}" submitted again`)
  editionId.value = editions.value.find((e) => e.current)?.id
  loadPresentations()
}

onMounted(() => {
  if (user) {
    loadPresentations()
    loadEditions()
    loadUserProfile()
  }
})

function getColor(item: InlinePresentation | InlineWorkshop) {
  if (item.status == 'accepted') {
    return 'green'
  } else {
    return undefined
  }
}

// Tag per components.md: PL / EN as an outline chip with the full name on hover
const languageCodes: Record<string, [string, string]> = {
  Polish: ['PL', 'In Polish'],
  English: ['EN', 'In English'],
}
const languageCode = (language?: string) => languageCodes[language ?? '']?.[0] ?? language
const languageTitle = (language?: string) => languageCodes[language ?? '']?.[1]
</script>

<template>
  <v-container>
    <v-row>
      <v-col cols="12" md="4">
        <v-card v-if="profile" class="mx-auto">
          <v-card-actions>
            <v-list-item class="w-100">
              <template #prepend>
                <v-avatar color="grey-darken-3" :image="profile.photo" />
              </template>

              <v-list-item-title>{{ profile.name }}</v-list-item-title>

              <v-list-item-subtitle>{{ profile.email }}</v-list-item-subtitle>

              <template #append>
                <div class="justify-self-end">
                  <v-btn variant="text" :to="'/profile-form/' + profile.id">Edit profile</v-btn>
                </div>
              </template>
            </v-list-item>
          </v-card-actions>
          <v-card-text class="py-2">
            {{ profile.bio }}
          </v-card-text>

          <v-list>
            <v-list-item>
              <template #prepend>
                <v-icon icon="mdi-account" />
              </template>
              <v-list-item-title v-text="profile.username" />
            </v-list-item>
            <v-list-item>
              <template #prepend>
                <v-icon icon="mdi-alpha-x" />
              </template>
              <v-list-item-title v-text="profile.twitter" />
            </v-list-item>
            <v-list-item>
              <template #prepend>
                <v-icon icon="mdi-github" />
              </template>
              <v-list-item-title v-text="profile.github" />
            </v-list-item>
            <v-list-item>
              <template #prepend>
                <v-icon icon="mdi-web" />
              </template>
              <v-list-item-title v-text="profile.www" />
            </v-list-item>
          </v-list>
        </v-card>
      </v-col>
      <v-col cols="12" md="8">
        <v-container>
          <v-row v-if="editions.length > 1">
            <v-select
              v-model="editionId"
              :items="editions"
              item-title="name"
              item-value="id"
              label="Edition"
              @update:model-value="loadPresentations"
            />
          </v-row>
          <v-row>
            <SectionHeading title="Workshops" class="mb-4" />

            <v-btn
              v-if="!pastEdition"
              size="large"
              variant="outlined"
              class="submit-new"
              :to="'/workshop-form/new/' + userId"
              >Submit new workshop
            </v-btn>
          </v-row>
          <v-row v-for="workshop in workshops" :key="workshop.id">
            <v-col>
              <v-card
                :color="getColor(workshop)"
                :title="workshop.title"
                :subtitle="workshop.shortDescription"
                :text="workshop.description"
              >
                <v-card-actions>
                  <v-chip v-if="workshop.status" class="status">{{ workshop.status }}</v-chip>
                  <v-chip v-if="workshop.isFree">Free</v-chip>
                  <v-chip v-else>{{ workshop.expectedPrice }}PLN</v-chip>
                  <v-chip class="mono">{{ workshop.durationInMinutes }} min</v-chip>
                  <v-chip>{{ workshop.maxGroupSize }} max</v-chip>
                  <v-chip class="mono" variant="outlined" :title="languageTitle(workshop.language)">{{ languageCode(workshop.language) }}</v-chip>
                  <v-chip> {{ workshop.level }}</v-chip>
                  <v-chip v-for="tag in workshop.tags"> {{ tag }}</v-chip>
                  <v-spacer />
                  <v-btn v-if="pastEdition" variant="outlined" @click="submitAgain(workshop, true)">Submit again</v-btn>
                  <v-btn v-if="canChange(workshop)" color="medium-emphasis" icon="mdi-delete" size="small">
                    <v-icon icon="mdi-delete" />

                    <v-menu activator="parent">
                      <v-btn @click="deleteItem(workshop, true)">
                        Delete
                      </v-btn>
                    </v-menu>
                  </v-btn>

                  <v-btn
                    v-if="canChange(workshop)"
                    color="medium-emphasis"
                    icon="mdi-pencil-outline"
                    size="small"
                    :to="`/workshop-form/${workshop.id}`"
                  />

                  <v-btn
                    v-if="canChange(workshop)"
                    color="medium-emphasis"
                    icon="mdi-account-multiple"
                    size="small"
                    @click="loadCospeakers(workshop.id!, true)"
                  />
                </v-card-actions>
                <Rating :presentation="workshop" />
              </v-card>
            </v-col>
          </v-row>
          <v-row>
            <SectionHeading title="Presentations" class="mb-4" />

            <v-btn
              v-if="!pastEdition"
              size="large"
              color="primary"
              class="submit-new"
              :to="'/presentation-form/new/' + userId"
              >Submit new presentation
            </v-btn>
          </v-row>
          <v-row v-for="presentation in presentations" :key="presentation.id">
            <v-col>
              <v-card
                :color="getColor(presentation)"
                :title="presentation.title"
                :subtitle="presentation.shortDescription"
                :text="presentation.description"
              >
                <v-card-actions>
                  <v-chip v-if="presentation.status" class="status">{{ presentation.status }}</v-chip>
                  <v-chip class="mono" variant="outlined" :title="languageTitle(presentation.language)">{{ languageCode(presentation.language) }}</v-chip>
                  <v-chip> {{ presentation.level }}</v-chip>
                  <v-chip v-for="tag in presentation.tags"> {{ tag }}</v-chip>
                  <v-spacer />
                  <v-btn v-if="pastEdition" variant="outlined" @click="submitAgain(presentation)">Submit again</v-btn>
                  <v-btn v-if="canChange(presentation)" color="medium-emphasis" icon="mdi-delete" size="small">
                    <v-icon icon="mdi-delete" />

                    <v-menu activator="parent">
                      <v-btn @click="deleteItem(presentation)">
                        Delete
                      </v-btn>
                    </v-menu>
                  </v-btn>

                  <v-btn
                    v-if="canChange(presentation)"
                    color="medium-emphasis"
                    icon="mdi-pencil-outline"
                    size="small"
                    :to="`/presentation-form/${presentation.id}`"
                  />

                  <v-btn
                    v-if="canChange(presentation)"
                    color="medium-emphasis"
                    icon="mdi-account-multiple"
                    size="small"
                    @click="loadCospeakers(presentation.id!)"
                  />
                </v-card-actions>
                <Rating :presentation="presentation" />
              </v-card>
            </v-col>
          </v-row>
        </v-container>
      </v-col>
    </v-row>
  </v-container>

  <!-- Cospeakers Dialog -->
  <v-dialog v-model="cospeakersDialogVisible" max-width="600px">
    <v-card v-if="selectedPresentation || selectedWorkshop">
      <v-card-title>
        Manage speakers for "{{
          isWorkshop ? selectedWorkshop?.title : selectedPresentation?.title
        }}"
      </v-card-title>

      <v-card-text>
        <v-list>
          <v-list-subheader>Current speakers</v-list-subheader>
          <v-list-item v-for="cospeaker in cospeakers" :key="cospeaker.id">
            <v-list-item-title
              >{{ cospeaker.name }} ({{ cospeaker.email }})
            </v-list-item-title>
            <template #append>
              <v-btn
                color="error"
                icon="mdi-delete"
                size="small"
                @click="
                  removeCospeaker(
                    isWorkshop
                      ? selectedWorkshop!.id!
                      : selectedPresentation!.id!,
                    cospeaker.id!,
                  )
                "
              />
            </template>
          </v-list-item>

          <v-divider class="my-4" />

          <v-list-subheader>Add new speaker</v-list-subheader>
          <v-form
            @submit.prevent="
              addCospeaker(
                isWorkshop ? selectedWorkshop!.id! : selectedPresentation!.id!,
              )
            "
          >
            <v-text-field
              v-model="newCospeakerEmail"
              label="Cospeaker Email"
              placeholder="Enter email address"
              required
            />
            <v-btn color="primary" type="submit" :disabled="!newCospeakerEmail">
              Add cospeaker
            </v-btn>
          </v-form>
        </v-list>
      </v-card-text>

      <v-card-actions>
        <v-spacer />
        <v-btn variant="text" @click="cospeakersDialogVisible = false"
          >Close
        </v-btn>
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
.wrapper {
  position: relative;
  top: calc(50vh - 330px);
  text-align: center;
}

.submit-new {
  width: 100%;
}
</style>
