<script setup lang="ts">
import {getAllTags, getWorkshop, updateWorkshop, addWorkshopToUser} from "@/utils/api.ts";
import {talkLimits} from "@/utils/talk-limits.ts";
import {ref,onMounted} from 'vue'
import type {WorkshopRequest, Tag} from "@/utils/api";
import {useAuthStore} from "@/stores/auth.ts";
import {useRoute} from "vue-router";
import router from "@/plugins/router.ts";

const user = useAuthStore().user
const route = useRoute()
const workshopId = (route.params as { id?: string; userId?: string }).id
const userId = (route.params as { id?: string; userId?: string }).userId
const formValid = ref(false)

const actualUserId = computed(() => {
  return userId || user?.jti;
})
// definePage({
//   meta: {
//     icon: 'mdi-monitor-dashboard',
//     title: 'Submit Workshop',
//     drawerIndex: 5,
//     requiresAuth: true,
//   },
// })

const workshop = ref<WorkshopRequest>({
  title: '',
  shortDescription: '',
  description: '',
  level: '',
  language: 'Polish',
  tags: [],
  isFree: true,
  expectedPrice: 0,
  durationInMinutes: 45,
  maxGroupSize: 10,
})

const availableTags = ref<Tag[]>([])

// Validation rules
const requiredRule = (value: string) => !!value.trim() || 'This field is required'

onMounted(async () => {
  getAllTags()
    .then(response => response.data)
    .then(data => availableTags.value = data ?? [])
    .catch(error => console.error(error))

  if (workshopId && workshopId != 'new') {
    getWorkshop({ path: { id: actualUserId.value!, workshopId: workshopId! } })
      .then(response => response.data)
      .then(data => { if (data) workshop.value = data })
  } else {
    console.log('no id')
  }

})

const editing = !!workshopId && workshopId != 'new'

function doSubmit() {
  if (editing) {
    return updateWorkshop({ path: { userId: actualUserId.value!, workshopId: workshopId! }, body: workshop.value })
  } else {
    return addWorkshopToUser({ path: { userId: actualUserId.value! }, body: workshop.value });
  }
}

function handleSubmit() {
  if (!formValid.value) return;

  doSubmit()
    .then(_ => Notify.success(`Workshop ${workshop.value.title} saved`))
    .then(_ => router.back())
    .catch(error => {
      console.error('Submission failed:', error)
      Notify.error(`Failed to save workshop ${workshop.value.title}`)
    })
}


</script>
<template>
  <SectionHeading :title="editing ? 'Edit workshop' : 'New workshop'" class="mb-6" />
  <v-form v-model="formValid" @submit.prevent="handleSubmit">
    <v-text-field
      v-model="workshop.title"
      label="Title"
      counter
      :maxlength="talkLimits.title"
      outlined
      required
      :rules="[requiredRule]"
    />

    <v-text-field
      v-model="workshop.shortDescription"
      label="Short Description"
      counter
      :maxlength="talkLimits.shortDescription"
      outlined
      required
      :rules="[requiredRule]"
    />

    <v-textarea
      v-model="workshop.description"
      label="Description"
      counter
      :maxlength="talkLimits.description"
      outlined
      rows="4"
      required
      :rules="[requiredRule]"
    />

    <v-select
      v-model="workshop.level"
      :items="['Beginner', 'Intermediate', 'Advanced']"
      label="Level"
      outlined
      required
      :rules="[requiredRule]"
    />

    <v-select
      v-model="workshop.language"
      :items="['English', 'Polish']"
      label="Language"
      outlined
      required
      :rules="[requiredRule]"
    />


    <v-select
      v-model="workshop.tags"
      :items="availableTags"
      label="Tags"
      multiple
      item-title="name"
      item-value="id"
      outlined
    />

    <v-switch
      v-model="workshop.isFree"
      label="Is the workshop free?"
      inset
      outlined
    />

    <v-text-field
      v-if="!workshop.isFree"
      v-model="workshop.expectedPrice"
      label="Expected Price (in PLN)"
      outlined
      required
      type="number"
    />

    <v-text-field
      v-model="workshop.durationInMinutes"
      label="Duration (in minutes)"
      outlined
      required
      type="number"
    />

    <v-text-field
      v-model="workshop.maxGroupSize"
      label="Maximum Group Size"
      outlined
      required
      type="number"
    />

    <v-btn type="submit" color="primary" class="mt-4" :disabled="!formValid">
      Submit workshop
    </v-btn>
  </v-form>


</template>

<style scoped lang="scss">

</style>
