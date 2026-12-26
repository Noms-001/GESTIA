<script setup lang="ts">
import { ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import { activiteService } from '@/services/activiteService'

const props = defineProps<{ activite: { id: number; code: string; designation: string } }>()
const emit = defineEmits<{ supprimee: [message: string] }>()

const confirmation = ref(false)

async function supprimer() {
  const { id, code } = props.activite
  await activiteService.supprimer(id)
  emit('supprimee', `L'activité ${code} est supprimée.`)
}
</script>

<template>
  <button
    type="button"
    class="secondaire danger"
    :aria-label="`Supprimer ${activite.code}`"
    @click="confirmation = true"
  >
    Supprimer
  </button>
  <DialogueAction
    v-if="confirmation"
    titre="Supprimer l'activité ?"
    action="Supprimer"
    :enregistrer="supprimer"
    @fermer="confirmation = false"
  >
    <p>
      <strong>{{ activite.code }}</strong> – {{ activite.designation }}
    </p>
    <p>Elle sera supprimée définitivement, avec ses sous-activités.</p>
  </DialogueAction>
</template>
