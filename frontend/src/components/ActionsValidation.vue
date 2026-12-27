<script setup lang="ts">
import { ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import { validationService } from '@/services/validationService'
import { useNotificationsStore } from '@/stores/notifications'
import type { Decision, Demande, EtapesCircuit } from '@/types/validation'

/** Valider, retourner ou rejeter une activité, après confirmation. */
const props = defineProps<{
  activite: { id: number; code: string; designation: string; etapes: EtapesCircuit }
  demande: Demande
}>()
const emit = defineEmits<{ decidee: [message: string] }>()

const TEXTES: Record<Decision, { titre: string; action: string; resultat: string }> = {
  VALIDEE: {
    titre: "Valider l'activité ?",
    action: 'Valider',
    resultat: 'est validée définitivement',
  },
  REJETEE: { titre: "Rejeter l'activité ?", action: 'Rejeter', resultat: 'est rejetée' },
  RETOUR_MODIFICATION: {
    titre: 'Retourner pour modification ?',
    action: 'Retour modification',
    resultat: 'est retournée pour modification',
  },
}

const notifications = useNotificationsStore()
const choix = ref<Decision>()
const commentaire = ref('')

function ouvrir(decision: Decision) {
  commentaire.value = ''
  choix.value = decision
}

async function decider() {
  const decision = choix.value!
  const { id, code, etapes } = props.activite
  await validationService.decider(id, props.demande.idValidation, decision, commentaire.value)
  void notifications.charger()
  const resultat =
    decision === 'VALIDEE' && etapes.suivante !== 'Validation finale'
      ? `est validée et soumise à l'étape « ${etapes.suivante} »`
      : TEXTES[decision].resultat
  emit('decidee', `L'activité ${code} ${resultat}.`)
}
</script>

<template>
  <div class="actions-validation">
    <button
      v-if="demande.peutValider"
      type="button"
      class="valider"
      :aria-label="`Valider ${activite.code}`"
      @click="ouvrir('VALIDEE')"
    >
      Valider
    </button>
    <button
      v-if="demande.peutRetourner"
      type="button"
      class="secondaire"
      :aria-label="`Retourner ${activite.code} pour modification`"
      @click="ouvrir('RETOUR_MODIFICATION')"
    >
      Retour modification
    </button>
    <button
      v-if="demande.peutRejeter"
      type="button"
      class="secondaire danger"
      :aria-label="`Rejeter ${activite.code}`"
      @click="ouvrir('REJETEE')"
    >
      Rejeter
    </button>

    <DialogueAction
      v-if="choix"
      :titre="TEXTES[choix].titre"
      :action="TEXTES[choix].action"
      :enregistrer="decider"
      @fermer="choix = undefined"
    >
      <p>
        <strong>{{ activite.code }}</strong> – {{ activite.designation }}
      </p>
      <p v-if="choix === 'VALIDEE'">Étape suivante : {{ activite.etapes.suivante }}.</p>
      <p v-else-if="choix === 'RETOUR_MODIFICATION'">
        {{
          activite.etapes.precedente === 'Création'
            ? "L'activité revient à son créateur, en brouillon."
            : `L'activité revient à l'étape « ${activite.etapes.precedente} ».`
        }}
      </p>
      <p v-else>
        Le demandeur de cette étape pourra modifier l'activité, la soumettre à nouveau ou la
        supprimer. Tous les participants seront prévenus.
      </p>
      <div class="champ">
        <label for="decision-commentaire">
          {{ choix === 'VALIDEE' ? 'Commentaire' : 'Motif *' }}
        </label>
        <textarea
          id="decision-commentaire"
          v-model="commentaire"
          rows="3"
          autofocus
          :required="choix !== 'VALIDEE'"
        ></textarea>
      </div>
    </DialogueAction>
  </div>
</template>

<style scoped>
.actions-validation {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
}

.valider {
  min-height: 40px;
  padding: 0 1rem;
}
</style>
