<script setup lang="ts">
import { onMounted, ref, useId, useTemplateRef } from 'vue'
import { messageErreur } from '@/services/http'

/** Fenêtre de saisie rapide ou de confirmation : ouverte dès son affichage, fermée après l'enregistrement. */
const props = defineProps<{ titre: string; action: string; enregistrer: () => Promise<void> }>()
const emit = defineEmits<{ fermer: [] }>()

const dialogue = useTemplateRef<HTMLDialogElement>('dialogue')
const idTitre = useId()
const chargement = ref(false)
const erreur = ref('')

onMounted(() => dialogue.value?.showModal())

async function valider() {
  if (chargement.value) return
  chargement.value = true
  erreur.value = ''
  try {
    await props.enregistrer()
    dialogue.value?.close()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}
</script>

<template>
  <!-- Hors du formulaire de l'activité : deux formulaires ne peuvent pas être imbriqués. -->
  <Teleport to="body">
    <dialog ref="dialogue" :aria-labelledby="idTitre" @close="emit('fermer')">
      <form class="formulaire" :aria-busy="chargement" @submit.prevent="valider">
        <h2 :id="idTitre">{{ titre }}</h2>
        <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
        <slot />
        <div class="actions">
          <button type="button" class="secondaire" @click="dialogue?.close()">Annuler</button>
          <button type="submit" class="valider" :disabled="chargement">
            {{ chargement ? 'Enregistrement…' : action }}
          </button>
        </div>
      </form>
    </dialog>
  </Teleport>
</template>

<style scoped>
dialog {
  width: min(520px, calc(100% - 2rem));
  margin: auto;
  padding: 1.5rem;
  color: var(--color-text);
  background: var(--color-surface);
  border: 0;
  border-radius: var(--radius);
}

dialog::backdrop {
  background: rgb(4 30 79 / 60%);
}

.formulaire {
  max-width: none;
}

.actions {
  display: flex;
  justify-content: flex-end;
  gap: 0.75rem;
}
</style>
