<script setup lang="ts">
import { onMounted, ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import { activiteService } from '@/services/activiteService'
import type { Objectif } from '@/types/activite'

const props = defineProps<{ idService: number; annee: number; texte: string }>()
const emit = defineEmits<{ cree: [objectif: Objectif]; fermer: [] }>()

const designation = ref(props.texte)
const code = ref('')

onMounted(async () => {
  try {
    code.value = (await activiteService.prochainCodeObjectif(props.idService, props.annee)).code
  } catch {
    // Le code n'est qu'une proposition : il est attribué à l'enregistrement.
  }
})

async function enregistrer() {
  emit('cree', await activiteService.creerObjectif(props.idService, props.annee, designation.value))
}
</script>

<template>
  <DialogueAction
    titre="Nouvel objectif spécifique"
    action="Créer"
    :enregistrer="enregistrer"
    @fermer="emit('fermer')"
  >
    <div class="champ">
      <label for="objectif-code">Code proposé ({{ annee }})</label>
      <!-- Hors du parcours Tab : rien à y saisir. -->
      <input id="objectif-code" :value="code" readonly tabindex="-1" />
    </div>
    <div class="champ">
      <label for="objectif-designation">Désignation *</label>
      <input
        id="objectif-designation"
        v-model="designation"
        autocomplete="off"
        autofocus
        required
        pattern=".*\S.*"
      />
    </div>
  </DialogueAction>
</template>
