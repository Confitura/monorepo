<script setup lang="ts">
import {start, save} from "@/utils/api.ts";
import {v4 as uuidv4} from 'uuid';
import type {InlineVote, InlineVoteSpeaker} from "@/utils/api";
import {useV4PStore} from "@/stores/v4p.ts";

definePage({
  meta: {
    icon: 'mdi-home',
    title: 'Vote for papers',
    drawerIndex: 0,
    skipMenu: true,
    layout: 'whole-page',
  },
})

const isMobile = ref(window.innerWidth < 600)

const store = useV4PStore()
const {votes, currentPosition} = storeToRefs(store);
const currentVote = computed(() => store.currentVote)

const showShort = ref(true);
const showSpeaker: Ref<InlineVoteSpeaker | null> = ref(null);

// Snackbar properties
const snackbar = ref(false);
const snackbarTimeout = ref(5000);

function showBio(speaker: InlineVoteSpeaker | null) {
  if (showSpeaker.value === speaker) {
    showSpeaker.value = null;
  } else {
    showSpeaker.value = speaker;
  }
}

function getV4Ptoken(): string {
  const token = localStorage.getItem('v4p-token')
  if (!token) {
    localStorage.setItem('v4p-token', uuidv4())
    return localStorage.getItem('v4p-token')!
  }
  return token;
}

// Enter on the focused Start button both clicks it and reaches doc_keyUp, so a start already in flight is reused.
let startInFlight: Promise<void> | null = null

function startVoting() {
  startInFlight ??= loadVotes().finally(() => (startInFlight = null))
  return startInFlight
}

async function loadVotes() {
  const token = getV4Ptoken();
  let result
  try {
    result = await start({ path: { token } })
  } catch {
    // Back to the intro, so the voter can press Start again instead of seeing an empty summary.
    currentPosition.value = -1
    Notify.error('Voting could not start, please try again later')
    return
  }
  votes.value = (result.data ?? []).map((it: InlineVote) => {
    if (it.rate == undefined) {
      it.rate = 0
    }
    return it
  })

  const savedPosition = localStorage.getItem('v4p-position');
  if (savedPosition !== null && parseInt(savedPosition) >= 0 && parseInt(savedPosition) < votes.value.length) {
    currentPosition.value = parseInt(savedPosition);
  } else {
    currentPosition.value = 0;
  }
}


onMounted(async () => {
  document.addEventListener('keyup', doc_keyUp, false);

  const savedPosition = localStorage.getItem('v4p-position');
  if (savedPosition !== null) {
    const position = parseInt(savedPosition);
    if (position >= -1) {
      currentPosition.value = position;

      if (position >= 0 && votes.value.length === 0) {
        await startVoting();
      }
    }
  }
})

onUnmounted(() => {
  document.removeEventListener('keyup', doc_keyUp, false);
})

function goToPosition(position: number) {
  currentPosition.value = position;
  showBio(null)
  localStorage.setItem('v4p-position', currentPosition.value.toString());
}

function doc_keyUp(e: any) {

  if (e.key == '?') {
    snackbar.value = true;
  }

  if (currentVote.value) {
    if (e.code === 'ArrowLeft' || e.code === 'KeyA') {
      const rate = currentVote.value.rate || 0;
      currentVote.value.rate = Math.max(rate - 1, -1);
    }
    if (e.code === 'ArrowRight' || e.code === 'KeyD') {
      const rate = currentVote.value.rate || 0;
      currentVote.value.rate = Math.min(rate + 1, 1);
    }
    if (e.code === 'Enter') {
      vote(currentVote.value, currentVote.value.rate || 0)
    }
    if (e.code === 'Backspace') {
      goToPosition(currentPosition.value - 1);
    }
    if (e.code === 'Space') {
      showShort.value = !showShort.value;
    }
  } else {
    if (e.code === 'Enter') {
      startVoting()
    }
  }
}

function toggleDescription() {
  showShort.value = !showShort.value;
}

async function vote(vote: InlineVote, value: number) {
  vote.rate = value;
  try {
    await save({ body: { id: vote.id, rate: vote.rate } })
  } catch {
    Notify.error('Your vote was not saved, please try again')
    return
  }
  goToPosition(currentPosition.value + 1);
}
</script>

<template>
  <div class="content">

    <v-container class="mx-auto" style="max-width: 1200px;">
      <div v-if="currentPosition==-1">
        <div class="intro">
          <SectionHeading title="Vote 4 Papers" class="mb-4" />

          <div class="text-body-1	">
            The moment you were waiting for is here! Vote 4 Papers is open.
            You have over 100 presentations to choose from!
          </div>

          <div class="text-body-1">
            For each and every presentation you can either say that you are
            interested in seeing it (+1), not interested at all (-1), or you
            don't mind it (0).
          </div>

          <div class="text-body-1	">
            Since we know that you are very busy, we have asked our speakers
            to
            provide TL;DR version of the description of their presentations
            (max
            300 characters). If it's not enough for you to make a decision you
            can switch to full description.

          </div>

          <div class="text-body-1	">
            <p>We are waiting for your votes till end of July 1st (Wednesday)</p>

          </div>
          <br/>
          <div>
            <v-btn color="primary" block @click="startVoting()">Start voting</v-btn>
          </div>
          <br/>
          <div v-if="!isMobile" class="text-body-1	">
            <p>
              btw. you can also vote with keyboard shortcuts. <b>press '?'</b> to check them out
            </p>

          </div>
        </div>
      </div>
      <div v-if="currentPosition>=votes?.length">
        <div class="intro">
          <SectionHeading title="Thank you!" class="mb-4" />
          <div class="v4p_summary">
            <p>
              For going through all presentations. We know it was not easy :)
            </p>
            <p>
              If for some reason you want to review your votes, just click a
              button below
            </p>
          </div>

          <div class="v4p__start-again-button">
            <v-btn block color="primary" @click="goToPosition(currentPosition = -1)">
              Start again
            </v-btn>
          </div>
        </div>
      </div>
      <!-- SessionCard (components.md): a lid over a square card. Votes know no room, so the lid keeps the default jam.
           The three vote buttons are equal choices, so none is primary: a primary +1 would nudge the vote. -->
      <div v-if="currentVote" class="vote-session">
        <span class="vote-lid" />
        <v-card
          class="vote"
          rounded="0"
          height="100%"
          :title="currentVote?.presentation?.title"
        >
          <template #prepend>
            <v-chip
              v-if="currentVote?.presentation?.workshop"
              class="ma-2"
              label
              variant="outlined"
            >
              Workshop
            </v-chip>
            <v-chip
              v-else
              class="ma-2"
              label
              variant="outlined"
            >
              Presentation
            </v-chip>
          </template>


          <v-list-item
            v-for="speaker in currentVote?.presentation?.speakers"
            :key="speaker.id"
            @click="showBio(speaker)">
            <template #title>{{ speaker.name }}</template>
            <template #prepend>
              <v-avatar color="primary">
                <v-img
                  :alt="speaker.name + ' photo'"
                  :src="speaker.photo"
                />
              </v-avatar>
            </template>
          </v-list-item>


          <v-card-text v-if="showShort" class="pt-4">
            {{ currentVote?.presentation?.shortDescription }}
          </v-card-text>
          <v-card-text v-else class="pt-4">
            {{ currentVote?.presentation?.longDescription }}
          </v-card-text>
          <v-card-actions>
            <v-btn block variant="outlined" @click="toggleDescription">Toggle description</v-btn>
          </v-card-actions>
          <v-card-actions>
            <v-container style="font-variant-numeric: tabular-nums">
              <v-row align="center" justify="center">
                <v-col cols="auto">
                  <v-btn
  :variant="currentVote?.rate == -1 ? 'tonal':'outlined' "
                         @click="vote(currentVote, -1)">-1
                  </v-btn>
                </v-col>
                <v-col cols="auto">
                  <v-btn
  :variant="currentVote?.rate == 0 ? 'tonal':'outlined' "
                         @click="vote(currentVote, 0)">0
                  </v-btn>
                </v-col>
                <v-col cols="auto">
                  <v-btn
  :variant="currentVote?.rate == 1 ? 'tonal':'outlined' "
                         @click="vote(currentVote, 1)">+1
                  </v-btn>
                </v-col>
              </v-row>
            </v-container>


          </v-card-actions>

          <v-expand-transition>
            <div v-if="showSpeaker">
              <v-card-title class="pb-0">{{ showSpeaker.name }}</v-card-title>
              <v-card-text class="pb-0">
                <p class="text-medium-emphasis">
                  {{ showSpeaker.bio }}
                </p>
              </v-card-text>

              <v-card-actions class="pt-0">
                <v-btn
                  text="Close"
                  variant="text"
                  @click="showBio(null)"
                />
              </v-card-actions>
            </div>
          </v-expand-transition>

          <!-- the percentage sits under the bar: a 10px bar is too thin to hold the label -->
          <v-progress-linear
            :model-value="(currentPosition / votes.length) * 100"
            color="primary"
            height="10"
          />
          <div class="vote-progress text-right font-weight-bold px-4 py-1">
            {{ Math.ceil((currentPosition / votes.length) * 100) }}%
          </div>
        </v-card>
      </div>
    </v-container>
    <v-snackbar
      v-model="snackbar"
      :timeout="snackbarTimeout"
      color="info"
    >
      Available shortcuts:
      <pre>
enter        -> start/next
backspace    -> go back

space        -> toggle description

a | left     -> -1
d | right    -> +1

?            -> self
      </pre>
      <template #actions>
        <v-btn
          color="white"
          variant="text"
          @click="snackbar = false"
        >
          Close
        </v-btn>
      </template>
    </v-snackbar>
  </div>
</template>

<style scoped>
.content {
  width: 100%;
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
}

/* lid-height, lid-ratio and lid-gap from docs/design-system/tokens.css */
.vote-session {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.vote-progress {
  font-variant-numeric: tabular-nums;
}

.vote-lid {
  width: 69%;
  height: 8px;
  background: rgb(var(--v-theme-primary));
}

.vote-session .vote {
  align-self: stretch;
}

v-container {
  max-width: 1200px;
  margin: 0 auto;
}
</style>
