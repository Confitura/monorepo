<script setup lang="ts">
const dialog = ref(false)
const confirmed = ref(false)
let resolve: (value: boolean) => void
const message = ref('')
const action = ref('Confirm')
watch(dialog, (v) => {
  if (!v) {
    resolve(confirmed.value)
  }
})
// `confirmLabel` is the verb on the primary button, so the action is named in words
function open(text: string, confirmLabel = 'Confirm') {
  confirmed.value = false
  dialog.value = true
  message.value = text
  action.value = confirmLabel
  return new Promise<boolean>((resolveFn) => {
    resolve = resolveFn
  })
}
function confirm() {
  confirmed.value = true
  dialog.value = false
}
function cancel() {
  confirmed.value = false
  dialog.value = false
}
defineExpose({ open })
</script>

<template>
  <v-dialog v-model="dialog" max-width="400px">
    <v-card style="z-index: -1">
      <v-card-text class="font-weight-bold d-flex">
        <v-icon class="mr-2" color="error">$warning</v-icon>
        <span>{{ message }}</span>
      </v-card-text>
      <v-card-actions>
        <v-spacer />
        <v-btn class="dialog-action" variant="outlined" @click="cancel"
          >Cancel</v-btn
        >
        <v-btn
          class="dialog-action"
          color="primary"
          variant="flat"
          @click="confirm"
          >{{ action }}</v-btn
        >
        <v-spacer />
      </v-card-actions>
    </v-card>
  </v-dialog>
</template>

<style scoped>
/* brand buttons: 20px bold labels, the size white on jam needs for contrast */
.dialog-action {
  height: 48px;
  font-size: 1.25rem;
  font-weight: 700;
}
</style>
