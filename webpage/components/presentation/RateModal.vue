<script setup lang="ts">
import { useArchiveFetch } from '~/composables/useAPIFetch'
import { watch } from 'vue'

const { presentationId } = defineProps<{ presentationId: string | null }>()
const presentation = useState('rate_presentation', () => null as any)

// The accepted presentations and workshops are large, so they load on the client only when the popup opens.
const lists = { immediate: false, server: false }
const { data: presentations, execute: loadPresentations } = useArchiveFetch('/presentations/accepted.json', lists)
const { data: workshops, execute: loadWorkshops } = useArchiveFetch('/workshops/accepted.json', lists)
let loaded = false
watch(() => presentationId, (id) => {
  if (!id || loaded || !import.meta.client) return
  loaded = true
  loadPresentations()
  loadWorkshops()
}, { immediate: true })

const findById = (id?: string | null) => {
  if (!id) return null
  const inPresentations = presentations?.value?.find((p: any) => p.id === id) || null
  if (inPresentations) return inPresentations
  return workshops?.value?.find((w: any) => w.id === id) || null
}

watch(
  () => [presentationId, presentations?.value, workshops?.value],
  () => {
    presentation.value = findById(presentationId)
  },
  { immediate: true }
)
</script>

<template>
  <Modal v-if="presentationId" fit-content @close="$emit('close')">
    <div class="rateModal">
      <PresentationBox v-if="presentation" :presentation="presentation"/>
    </div>
  </Modal>
</template>

<style scoped lang="scss">
.rateModal {
}

</style>