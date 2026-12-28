<script setup lang="ts">
import { useRoomDoor, hhmm, languageTag, type RoomState } from '@/composables/useRoomDoor.ts'

definePage({
  meta: {
    title: 'Rooms',
    layout: 'no-distractions',
  },
})

const { loading, error, rooms, roomStateFor, roomColor, formatCountdown } = useRoomDoor('Failed to load rooms')

function stateLabel(state: RoomState): string {
  if (state.type === 'current') return 'Now'
  if (state.type === 'break') return 'Break'
  if (state.type === 'upcoming') return 'Next'
  return ''
}

function stateCountdown(state: RoomState): string {
  if (state.type === 'current') return `ends in ${formatCountdown(state.endsAt)}`
  if (state.type === 'break') return `ends in ${formatCountdown(state.endsAt)}`
  if (state.type === 'upcoming') return `starts in ${formatCountdown(state.next.startsAt)}`
  return ''
}

// --- Derived list (room + state; roomStateFor re-evaluates on the composable's tick) ---

const roomsWithState = computed(() =>
  rooms.value.map(r => ({ room: r, state: roomStateFor(r.id) })),
)
</script>

<template>
  <div class="rooms-page">
    <div v-if="loading" class="rooms-center">
      <v-progress-circular indeterminate color="primary" size="64" />
    </div>

    <v-alert v-else-if="error" type="info" variant="tonal" class="ma-6 text-center">
      {{ error }}
    </v-alert>

    <div v-else class="rooms-grid">
      <SectionHeading title="Rooms" class="px-6 pt-4" />
      <div v-for="{ room, state } in roomsWithState" :key="room.id" class="room-item">
        <!-- The lid carries the room's flavour; the name is printed next to a marker in the same colour -->
        <span class="room-lid" :style="{ background: roomColor(room.id) }" />
        <v-card
          :to="`/rooms/${room.id}`"
          color="surface"
          variant="flat"
          rounded="0"
          class="room-card"
        >
          <v-card-text class="room-card-content">
            <!-- Room name + state badge row -->
            <div class="d-flex justify-space-between align-center">
              <span class="room-label font-weight-bold">
                <span class="room-marker" :style="{ background: roomColor(room.id) }" />{{ room.label }}
              </span>
              <span
                v-if="stateLabel(state)"
                class="state-badge font-weight-bold"
                style="font-variant-numeric:tabular-nums"
              >
                {{ stateLabel(state) }} · {{ stateCountdown(state) }}
              </span>
            </div>

            <!-- Title -->
            <div class="presentation-title">
              <template v-if="state.type === 'current'">{{ state.title }}</template>
              <template v-else-if="state.type === 'break'">{{ state.label }}</template>
              <template v-else-if="state.type === 'upcoming'">{{ state.next.title }}</template>
              <template v-else><span class="text-medium-emphasis">No more presentations today</span></template>
            </div>

            <!-- Subtitle -->
            <div class="presentation-subtitle text-medium-emphasis">
              <template v-if="state.type === 'current'">
                <span class="mono">{{ hhmm(state.startsAt) }}–{{ hhmm(state.endsAt) }}</span> · {{ state.speakers }}
                <v-chip class="mono" size="small" variant="outlined" :title="languageTag(state.language).title">{{ languageTag(state.language).code }}</v-chip>
              </template>
              <template v-else-if="state.type === 'break' && state.next">Next: {{ state.next.title }}</template>
              <template v-else-if="state.type === 'upcoming'">
                {{ state.next.speakers }}
                <v-chip class="mono" size="small" variant="outlined" :title="languageTag(state.next.language).title">{{ languageTag(state.next.language).code }}</v-chip>
              </template>
            </div>
          </v-card-text>
        </v-card>
      </div>
    </div>
  </div>
</template>

<style scoped>
.rooms-page {
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
}

.rooms-center {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
}

.rooms-grid {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
  gap: 12px;
  max-width: 680px;
  width: 100%;
  margin: 0 auto;
}

.room-item {
  flex: 1;
  min-height: 0;
  display: flex;
  flex-direction: column;
  gap: 4px; /* lid-gap */
}

/* lid-height, lid-ratio from docs/design-system/tokens.css */
.room-lid {
  align-self: center;
  width: 69%;
  height: 8px;
  flex: none;
}

.room-marker {
  display: inline-block;
  width: 12px;
  height: 12px;
  margin-right: 8px;
}

.room-card {
  flex: 1;
  min-height: 0;
}

/* Make v-card-text fill the full card height */
.room-card :deep(.v-card-text) {
  height: 100%;
}

.room-card-content {
  height: 100%;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 16px 24px;
  gap: 4px;
}

.room-label {
  font-size: clamp(0.75rem, 1.5vh, 1rem);
}

.state-badge {
  font-size: clamp(0.65rem, 1.2vh, 0.875rem);
}

.presentation-title {
  font-size: clamp(1.1rem, 3vh, 2rem);
  font-weight: 700;
  line-height: 1.2;
}

.presentation-subtitle {
  font-size: clamp(0.8rem, 1.8vh, 1.1rem);
  line-height: 1.3;
  margin-top: 2px;
}
</style>
