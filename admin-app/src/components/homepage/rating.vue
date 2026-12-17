<script setup lang="ts">
import type {
  InlinePresentation,
  InlineWorkshop, User, ViewPresentationRate
} from "@/utils/api";
import {rates1} from "@/utils/api.ts";

const {presentation} = defineProps<{
  presentation: InlinePresentation | InlineWorkshop;
}>();

const ratings = ref<ViewPresentationRate>()
const ratingsStats = ref([
  {'count': 0, 'label': 'TERRIBLE'},
  {'count': 0, 'label': 'BAD'},
  {'count': 0, 'label': 'IT_WAS_FINE'},
  {'count': 0, 'label': 'GREAT'},
  {'count': 0, 'label': 'AWESOME'},
])


function loadRates(presentation: InlinePresentation | InlineWorkshop) {
  rates1({ path: { presentationId: presentation.id } })
    .then((data) => {
      const value = data.data!;
      ratings.value = value
      ratingsStats.value = [
        {'count': value.ratingCountTerrible!, 'label': 'TERRIBLE'},
        {'count': value.ratingCountBad!, 'label': 'BAD'},
        {'count': value.ratingCountItWasFine!, 'label': 'IT_WAS_FINE'},
        {'count': value.ratingCountGreat!, 'label': 'GREAT'},
        {'count': value.ratingCountAwesome!, 'label': 'AWESOME'},
      ]
    })
}

onMounted(() => {
  loadRates(presentation);
})
</script>

<template>

  <v-card v-if="ratings" class="container">
    <v-card
      class="summary"
      elevation="0"
      height="500"
      width="360"
    >

      <div class="d-flex align-center flex-column my-auto">
        <div class="text-h2 mt-5" style="font-variant-numeric: tabular-nums">
          {{ ratings.avgRating }}
          <span class="text-h6 ml-n3">/5</span>
        </div>

        <v-rating
          :model-value="ratings.avgRating"
          color="primary"
          half-increments
        />
        <div class="px-3"><span style="font-variant-numeric: tabular-nums">{{ ratings.ratingCount }}</span> ratings</div>
      </div>

      <v-list
        bg-color="transparent"
        class="d-flex flex-column-reverse"
        density="compact"
      >
        <v-list-item v-for="(rating,i) in 5" :key="i">
          <v-progress-linear
            :model-value="ratingsStats[i].count"
            :max="ratings.ratingCount"
            class="mx-n5"
            color="primary"
            height="20"
            rounded
          />

          <template #prepend>
            <span class="rating-label">
              {{ ratingsStats[i].label }} ({{ rating }})
            </span>
          </template>

          <template #append>
            <div class="rating-values">
              <span class="d-flex justify-end" style="font-variant-numeric: tabular-nums"> {{
                  ratingsStats[i].count
                }} </span>
            </div>
          </template>
        </v-list-item>
      </v-list>
    </v-card>
    <div class="rates-list">

      <v-list lines="two">
        <v-list-item
          v-for="(r, i) in ratings.ratings"
          :key="i"
          :title="r.value"
          :subtitle="r.comment"
        />
      </v-list>
    </div>
  </v-card>
</template>

<style scoped lang="scss">

.rating-label {
  width: 9em;
}


.rates-list {
  background-color: rgb(var(--v-theme-surface));
}

.container {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.summary {
  order: 1;
}

.rates-list {
  order: 2;
}

@media (min-width: 768px) {
  .container {
    flex-direction: row;
    align-items: flex-start;
  }
  .summary {
    order: 1;
    flex: 1;
    margin-right: 1rem;
  }
  .rates-list {
    order: 2;
    flex: 2;
  }
}
</style>
