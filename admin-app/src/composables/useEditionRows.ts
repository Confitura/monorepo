import { computed, onMounted, ref, type Ref } from 'vue'
import { getAllEditions } from '@/utils/api.ts'
import type { EditionDto } from '@/utils/api'
import { Notify } from '@/stores/notification'

/** The rows of an admin page for the Edition picked on it; a past Edition is read-only (ADR-0004). */
export function useEditionRows<T>(read: (year?: number) => Promise<{ data?: T[] }>) {
  const editions = ref<EditionDto[]>([])
  // Unset until the Editions load; the API then answers for the Current Edition.
  const year = ref<number>()
  const pastYear = computed(() =>
    editions.value.some((e) => e.year === year.value && !e.current) ? year.value : undefined,
  )
  // Deep: vote results edits its rows in place.
  const rows = ref([]) as Ref<T[]>
  const loading = ref(false)
  // Only the latest load may fill the rows, so a slow answer for an earlier pick is dropped.
  let latestLoad = 0

  function reload() {
    const load = ++latestLoad
    loading.value = true
    return read(year.value)
      .then((res) => {
        if (load === latestLoad) rows.value = res.data ?? []
      })
      .catch((e) => {
        console.error(e)
        if (load === latestLoad) Notify.error('Failed to load')
      })
      .finally(() => {
        if (load === latestLoad) loading.value = false
      })
  }

  // Drops the rows first, so one Edition's talks never show under another's controls.
  function pick() {
    rows.value = []
    reload()
  }

  // The preview finds only the Current Edition's talks unless it is told the year.
  const previewHref = (id?: string) =>
    `/admin/presentation-preview/${id}${pastYear.value ? `?year=${pastYear.value}` : ''}`

  onMounted(() => {
    reload()
    getAllEditions()
      .then((res) => {
        editions.value = res.data ?? []
        year.value = editions.value.find((e) => e.current)?.year
      })
      .catch((e) => {
        console.error(e)
        Notify.error('Failed to load Editions')
      })
  })

  return { editions, year, pastYear, rows, loading, reload, pick, previewHref }
}
