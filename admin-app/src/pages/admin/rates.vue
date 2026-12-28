<script setup lang="ts">
import DialogConfirm from '@/components/DialogConfirm.vue'
import type {DataTableHeaders} from '@/plugins/vuetify'
import {rates} from "@/utils/api.ts";
import {useEditionRows} from "@/composables/useEditionRows.ts";
import type {
  FullPresentation,
  ViewPresentationRate
} from "@/utils/api";


definePage({
  meta: {
    title: 'Ratings & Reviews',
    icon: 'mdi-animation',
  },
})

const search = ref('')



const headers: DataTableHeaders = [
  {title: 'Speakers', key: 'speakers'},
  {title: 'Title', key: 'title'},
  {title: 'count total', key: 'ratingCount'},
  {title: 'avg', key: 'avgRating'},
  {title: 'Awesome', key: 'ratingCountAwesome'},
  {title: 'Great', key: 'ratingCountGreat'},
  {title: 'ItWasFine', key: 'ratingCountItWasFine'},
  {title: 'Bad', key: 'ratingCountBad'},
  {title: 'Terrible', key: 'ratingCountTerrible'},
  {title: 'actions', key: 'actions'},
]
const {editions, year, rows: presentations, loading, pick, previewHref} =
  useEditionRows<ViewPresentationRate>(year => rates({query: {year}}))
</script>

<template>
  <v-container fluid>
    <SectionHeading title="Ratings & Reviews" class="mb-6" />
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
        <v-card>
          <teleport to="#app-bar">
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
          </teleport>
          <v-data-table
            ref="table"
            class="brand-table"
            items-per-page="100"
            :headers="headers"
            :items="presentations"
            :loading="loading"
            item-value="presentationId"
            :filter-keys="['title','speakers']"
            :search="search"
          >
            <template #item.speakers="{ item }">
              {{ item.speakers?.map(speaker => speaker.name).join(', ') || '' }}
            </template>
            <template #item.actions="{ item }">
              <v-defaults-provider
                :defaults="{
                  VBtn: {
                    size: 20,
                    rounded: 'sm',
                    variant: 'text',
                    class: 'ml-1',
                    color: '',
                  },
                  VIcon: {
                    size: 20,
                  },
                }"
              >

                <v-tooltip location="top">
                  <template #activator="{ props }">
                    <v-btn
                      icon="mdi-eye-outline"
                      v-bind="props"
                      :href="previewHref(item.presentationId)"
                      target="_blank"
                    />
                  </template>
                  <span>Preview</span>
                </v-tooltip>
              </v-defaults-provider>
            </template>
          </v-data-table>
        </v-card>
      </v-col>
    </v-row>
  </v-container>
</template>
