<script setup lang="ts">
import type {DataTableHeaders} from '@/plugins/vuetify'
import {results as fetchResults, setPreSelection as apiSetPreSelection, accept, reject} from '@/utils/api.ts'
import type {VoteResult} from '@/utils/api'
import {useEditionRows} from '@/composables/useEditionRows.ts'

definePage({
  meta: {
    title: 'Vote Results',
    icon: 'mdi-poll',
  },
})

interface Voter {
  name: string
  token: string
}

const VOTERS_STORAGE_KEY = 'vote-results-voters'

const search = ref('')
const voters = ref<Voter[]>(loadVoters())
const votersText = ref(voters.value.map(v => `${v.name}=${v.token}`).join('\n'))

const preSelectionOptions = [
  {title: 'None', value: 'NONE', color: 'grey'},
  {title: 'Pre-approved', value: 'PRE_APPROVED', color: 'green'},
  {title: 'Pre-rejected', value: 'PRE_REJECTED', color: 'red'},
  {title: 'In reserve', value: 'IN_RESERVE', color: 'amber-darken-2'},
]

function statusCountsFor(items: VoteResult[]): Record<string, number> {
  const counts: Record<string, number> = {NONE: 0, PRE_APPROVED: 0, PRE_REJECTED: 0, IN_RESERVE: 0}
  for (const r of items) {
    counts[r.preSelectionStatus] = (counts[r.preSelectionStatus] ?? 0) + 1
  }
  return counts
}

function preApprovedByTagFor(items: VoteResult[]): [string, number][] {
  const counts: Record<string, number> = {}
  for (const r of items) {
    if (r.preSelectionStatus !== 'PRE_APPROVED') continue
    for (const tag of (r.flatTags || '').split(',').map(t => t.trim()).filter(Boolean)) {
      counts[tag] = (counts[tag] ?? 0) + 1
    }
  }
  return Object.entries(counts).sort((a, b) => b[1] - a[1])
}

const presentationItems = computed(() => results.value.filter(r => !r.workshop))
const workshopItems = computed(() => results.value.filter(r => r.workshop))

const statusGroups = computed(() => [
  {label: 'Presentations', counts: statusCountsFor(presentationItems.value), total: presentationItems.value.length},
  {label: 'Workshops', counts: statusCountsFor(workshopItems.value), total: workshopItems.value.length},
])

const tagGroups = computed(() => [
  {label: 'Presentations', tags: preApprovedByTagFor(presentationItems.value)},
  {label: 'Workshops', tags: preApprovedByTagFor(workshopItems.value)},
])

const baseHeaders: DataTableHeaders = [
  {title: 'Title', key: 'title'},
  {title: 'Speakers', key: 'flatSpeakers'},
  {title: 'Total', key: 'total', align: 'end'},
  {title: 'Score', key: 'score', align: 'end'},
  {title: 'Positive', key: 'positive', align: 'end'},
  {title: 'Negative', key: 'negative', align: 'end'},
  {title: 'Neutral', key: 'neutral', align: 'end'},
  {title: 'Positive %', key: 'positivePercent', align: 'end'},
  {title: 'Negative %', key: 'negativePercent', align: 'end'},
  {title: 'Neutral %', key: 'neutralPercent', align: 'end'},
  {title: 'Workshop', key: 'workshop'},
  {title: 'Tags', key: 'flatTags'},
  {title: 'Pre-selection', key: 'preSelectionStatus', sortable: false},
  {title: 'Comment', key: 'preSelectionComment', sortable: false},
]

const headers = computed<DataTableHeaders>(() => [
  ...baseHeaders,
  ...voters.value.map(voter => ({
    title: voter.name || voter.token,
    key: voter.token,
    align: 'end' as const,
    value: (item: VoteResult) => item.voterScores?.[voter.token] ?? 0,
  })),
  {title: 'Status', key: 'accepted', align: 'center' as const, sortable: false},
])

function loadVoters(): Voter[] {
  try {
    return JSON.parse(localStorage.getItem(VOTERS_STORAGE_KEY) || '[]')
  } catch {
    return []
  }
}

function applyVoters() {
  voters.value = votersText.value
    .split('\n')
    .map(line => line.trim())
    .filter(Boolean)
    .map(line => {
      const [name, token] = line.split('=').map(part => part.trim())
      return token ? {name, token} : {name: '', token: name}
    })
    .filter(v => v.token)
  localStorage.setItem(VOTERS_STORAGE_KEY, JSON.stringify(voters.value))
  reload()
}

const {editions, year, pastYear, rows: results, loading, reload, pick, previewHref} =
  useEditionRows<VoteResult>(year => {
    const tokens = voters.value.map(v => v.token)
    return fetchResults({ query: { tokens: tokens.length ? tokens : undefined, year } })
  })

function rowClass(item: VoteResult): string {
  if (item.preSelectionStatus === 'PRE_APPROVED') return 'pre-approved-row'
  if (item.preSelectionStatus === 'PRE_REJECTED') return 'pre-rejected-row'
  if (item.preSelectionStatus === 'IN_RESERVE') return 'in-reserve-row'
  if (item.speakerHasPreSelectedPresentation) return 'speaker-preselected-row'
  return ''
}

function scoreColor(value: number | undefined): string {
  if (value === undefined || value === 0) return ''
  return value > 0 ? 'text-light-green-darken-2' : 'text-red-darken-1'
}

function savePreSelection(item: VoteResult) {
  return apiSetPreSelection({
    path: { presentationId: item.presentationId },
    body: {
      status: item.preSelectionStatus as any,
      comment: item.preSelectionComment ?? '',
    },
  })
}

function setPreSelection(item: VoteResult, status: string) {
  const previous = item.preSelectionStatus
  item.preSelectionStatus = status as VoteResult['preSelectionStatus']
  savePreSelection(item)
    .then(() => Notify.success(`Updated ${item.title}`))
    .catch(() => {
      item.preSelectionStatus = previous
      Notify.error('Failed to update pre-selection')
    })
}

function saveComment(item: VoteResult) {
  savePreSelection(item)
    .then(() => Notify.success(`Saved comment for ${item.title}`))
    .catch(() => Notify.error('Failed to save comment'))
}

function toggleAccepted(item: VoteResult) {
  const next = !item.accepted
  item.accepted = next
  const request = next
    ? accept({ path: { presentationId: item.presentationId } })
    : reject({ path: { presentationId: item.presentationId } })
  request
    .then(() => Notify.success(`${next ? 'Accepted' : 'Reported'} ${item.title}`))
    .catch(() => {
      item.accepted = !next
      Notify.error('Failed to update status')
    })
}
</script>

<template>
  <v-container fluid>
    <SectionHeading title="Vote results" class="mb-6" />
    <v-select
      v-model="year"
      :items="editions"
      item-title="name"
      item-value="year"
      label="Edition"
      hide-details
      class="mb-4"
      @update:model-value="pick"
    />
    <v-row>
      <v-col>
        <teleport to="#app-bar">
          <div class="d-flex align-center">
            <v-text-field
              v-model="search"
              prepend-inner-icon="mdi-magnify"
              label="Search"
              single-line
              hide-details
              density="compact"
              class="mr-2"
              rounded="xl"
              flat
              variant="solo"
              style="width: 250px"
            />
            <v-btn
              icon="mdi-refresh"
              variant="text"
              :loading="loading"
              title="Refresh"
              @click="reload"
            />
          </div>
        </teleport>

        <v-card class="mb-4">
          <v-card-title class="text-subtitle-1">voter columns</v-card-title>
          <v-card-text>
            <v-textarea
              v-model="votersText"
              label="One voter per line, format: Name=token"
              placeholder="Alice=00000000-0000-0000-0000-000000000000"
              rows="3"
              auto-grow
              hide-details
            />
          </v-card-text>
          <v-card-actions>
            <v-btn color="primary" variant="flat" @click="applyVoters">Apply voters</v-btn>
          </v-card-actions>
        </v-card>

        <v-card class="mb-4">
          <v-card-title class="text-subtitle-1">pre-approved per tag</v-card-title>
          <v-card-text>
            <div v-for="group in tagGroups" :key="group.label" class="d-flex ga-2 flex-wrap align-center mb-2">
              <strong style="width: 110px">{{ group.label }}</strong>
              <template v-if="group.tags.length">
                <v-chip v-for="[tag, count] in group.tags" :key="tag" color="green" variant="tonal" label>
                  {{ tag }}: {{ count }}
                </v-chip>
              </template>
              <span v-else class="text-medium-emphasis">none pre-approved</span>
            </div>
          </v-card-text>
        </v-card>

        <v-card>
          <v-card-text>
            <div v-for="group in statusGroups" :key="group.label" class="d-flex ga-2 flex-wrap align-center mb-2">
              <strong style="width: 110px">{{ group.label }}</strong>
              <v-chip
                v-for="option in preSelectionOptions"
                :key="option.value"
                :color="option.color"
                variant="flat"
                label
              >
                {{ option.title }}: {{ group.counts[option.value] }}
              </v-chip>
              <v-chip color="primary" variant="tonal" label>Total: {{ group.total }}</v-chip>
            </div>
          </v-card-text>
          <v-data-table
            class="brand-table"
            :headers="headers"
            :items="results"
            :loading="loading"
            items-per-page="100"
            item-value="presentationId"
            :filter-keys="['title', 'flatSpeakers', 'flatTags']"
            :search="search"
            :sort-by="[{ key: 'score', order: 'desc' }]"
            :row-props="({ item }) => ({ class: rowClass(item) })"
          >
            <template #item.title="{ item }">
              <a
                :href="previewHref(item.presentationId)"
                target="_blank"
                class="text-primary"
              >{{ item.title }}</a>
            </template>
            <template #item.flatSpeakers="{ item }">
              <template v-for="(speaker, i) in item.speakers" :key="speaker.id">
                <span v-if="pastYear">{{ speaker.name }}</span>
                <RouterLink v-else :to="`/homepage/${speaker.id}`" class="text-primary">{{ speaker.name }}</RouterLink><span v-if="i < item.speakers.length - 1">, </span>
              </template>
              <v-chip v-if="item.speakerHasPreSelectedPresentation" color="blue" size="small" label class="ml-2">Speaker pre-approved</v-chip>
            </template>
            <template #item.workshop="{ item }">
              <v-chip v-if="item.workshop" color="purple" label size="small">Workshop</v-chip>
            </template>
            <template #item.positivePercent="{ item }">{{ item.positivePercent }}%</template>
            <template #item.negativePercent="{ item }">{{ item.negativePercent }}%</template>
            <template #item.neutralPercent="{ item }">{{ item.neutralPercent }}%</template>
            <template #item.preSelectionStatus="{ item }">
              <span v-if="pastYear">{{ preSelectionOptions.find(o => o.value === item.preSelectionStatus)?.title }}</span>
              <v-select
                v-else
                :model-value="item.preSelectionStatus"
                :items="preSelectionOptions"
                density="compact"
                variant="plain"
                hide-details
                style="min-width: 130px"
                @update:model-value="status => setPreSelection(item, status)"
              />
            </template>
            <template #item.preSelectionComment="{ item }">
              <span v-if="pastYear">{{ item.preSelectionComment }}</span>
              <v-text-field
                v-else
                v-model="item.preSelectionComment"
                density="compact"
                variant="plain"
                hide-details
                placeholder="add comment"
                style="min-width: 160px"
                @blur="saveComment(item)"
                @keyup.enter="saveComment(item)"
              />
            </template>
            <template
              v-for="voter in voters"
              :key="voter.token"
              #[`item.${voter.token}`]="{ item }"
            >
              <span :class="scoreColor(item.voterScores?.[voter.token])">
                {{ item.voterScores?.[voter.token] ?? 0 }}
              </span>
            </template>
            <template #item.accepted="{ item }">
              <span v-if="pastYear">{{ item.accepted ? 'Accepted' : 'Reported' }}</span>
              <v-btn
                v-else
                :color="item.accepted ? 'green' : 'grey'"
                :variant="item.accepted ? 'flat' : 'outlined'"
                size="small"
                @click="toggleAccepted(item)"
              >
                {{ item.accepted ? 'Accepted' : 'Reported' }}
              </v-btn>
            </template>
          </v-data-table>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>

<style scoped>
:deep(tr.pre-approved-row) > td {
  background-color: rgba(76, 175, 80, 0.14);
}

:deep(tr.pre-rejected-row) > td {
  background-color: rgba(244, 67, 54, 0.12);
}

:deep(tr.in-reserve-row) > td {
  background-color: rgba(255, 193, 7, 0.16);
}

:deep(tr.speaker-preselected-row) > td {
  background-color: rgba(33, 150, 243, 0.14);
}
</style>
