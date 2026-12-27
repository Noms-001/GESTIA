<script setup lang="ts">
import { computed, ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import { validationService } from '@/services/validationService'
import { useNotificationsStore } from '@/stores/notifications'
import type { EtapesCircuit } from '@/types/validation'

const props = defineProps<{
  activite: {
    id: number
    code: string
    designation: string
    validationDirecte: boolean
    etapes: EtapesCircuit
  }
}>()
const emit = defineEmits<{ soumise: [message: string] }>()

const notifications = useNotificationsStore()
const confirmation = ref(false)
const action = computed(() => (props.activite.validationDirecte ? 'Valider' : 'Soumettre'))
const etapeSoumission = computed(
  () => props.activite.etapes.suivante ?? props.activite.etapes.precedente,
)

async function soumettre() {
  const { id, code, validationDirecte } = props.activite
  await validationService.soumettre(id)
  void notifications.charger()
  let message: string
  if (validationDirecte) {
    message = `L'activité ${code} est validée définitivement.`
  } else if (etapeSoumission.value) {
    message = `L'activité ${code} est soumise à l'étape « ${etapeSoumission.value} ».`
  } else {
    message = `L'activité ${code} est soumise dans le circuit de validation.`
  }
  emit('soumise', message)
}
</script>

<template>
  <button
    type="button"
    class="valider"
    :aria-label="`${action} ${activite.code}`"
    @click="confirmation = true"
  >
    {{ action }}
  </button>
  <DialogueAction
    v-if="confirmation"
    :titre="`${action} l'activité ?`"
    :action="action"
    :enregistrer="soumettre"
    @fermer="confirmation = false"
  >
    <p>
      <strong>{{ activite.code }}</strong> – {{ activite.designation }}
    </p>
    <p v-if="activite.validationDirecte">
      Vous êtes le décideur final : elle sera validée définitivement et ne pourra plus être
      modifiée.
    </p>
    <p v-else-if="etapeSoumission">
      Elle sera envoyée à l'étape « {{ etapeSoumission }} », dont les décideurs seront
      prévenus.
    </p>
    <p v-else>Elle sera envoyée dans le circuit de validation.</p>
  </DialogueAction>
</template>
