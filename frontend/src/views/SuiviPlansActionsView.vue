<script setup lang="ts">
import { onMounted, ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { planActionService } from '@/services/planActionService'
import type { PlanActionSuiviItem } from '@/types/planAction'
import { formaterDate } from '@/utils/activite'

const plansAction = ref<PlanActionSuiviItem[]>([])
const chargement = ref(true)
const erreur = ref('')
const succes = ref('')
const planAMettreAJour = ref<PlanActionSuiviItem | null>(null)
const valeurPourcentage = ref(0)
const commentaire = ref('')

async function charger() {
  chargement.value = true
  erreur.value = ''
  try {
    const resultat = await planActionService.listerSuivi()
    plansAction.value = resultat.plansAction
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

function ouvrirMiseAJour(plan: PlanActionSuiviItem) {
  planAMettreAJour.value = plan
  valeurPourcentage.value = plan.valeurPourcentage
  commentaire.value = ''
}

async function enregistrerAvancement() {
  const plan = planAMettreAJour.value
  if (!plan) return
  await planActionService.mettreAJourAvancement(plan.id, {
    valeurPourcentage: valeurPourcentage.value,
    commentaire: commentaire.value.trim(),
  })
  succes.value = `L’avancement de « ${plan.designation} » a été mis à jour.`
  await charger()
}

onMounted(() => void charger())
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Suivi des plans d’action</h1>
    <p>Cette liste contient les plans auxquels vous êtes affecté.</p>
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>
    <p v-if="chargement" aria-live="polite">Chargement…</p>

    <template v-else-if="plansAction.length">
      <article v-for="plan in plansAction" :key="plan.id" class="carte-plan">
        <header class="entete-plan">
          <div>
            <h2>
              <RouterLink :to="{ name: 'pro-plan-action-detail', params: { id: plan.id } }">
                {{ plan.code }} — {{ plan.designation }}
              </RouterLink>
            </h2>
            <p>
              Statut : <strong>{{ plan.statut }}</strong> · Dates prévues :
              {{ formaterDate(plan.dateDebutPrevue) }} – {{ formaterDate(plan.dateFinPrevue) }}
            </p>
          </div>
          <button
            v-if="plan.codeStatut !== 'TERMINEE'"
            type="button"
            class="valider"
            @click="ouvrirMiseAJour(plan)"
          >
            Mettre à jour
          </button>
        </header>
        <div class="avancement">
          <progress
            :value="plan.valeurPourcentage"
            max="100"
            :aria-label="`Avancement de ${plan.designation}`"
          />
          <strong>{{ plan.valeurPourcentage }} %</strong>
        </div>
        <p v-if="plan.commentaire">
          <strong>Dernier commentaire :</strong> {{ plan.commentaire }}
        </p>
      </article>
    </template>
    <p v-else-if="!chargement">Aucun plan d’action ne vous est affecté.</p>

    <DialogueAction
      v-if="planAMettreAJour"
      :titre="`Mettre à jour ${planAMettreAJour.code}`"
      action="Enregistrer l’avancement"
      :enregistrer="enregistrerAvancement"
      @fermer="planAMettreAJour = null"
    >
      <p>{{ planAMettreAJour.designation }}</p>
      <label for="avancement-plan-action">
        Avancement : <strong>{{ valeurPourcentage }} %</strong>
      </label>
      <input
        id="avancement-plan-action"
        v-model.number="valeurPourcentage"
        type="range"
        :min="planAMettreAJour.valeurPourcentage"
        max="100"
        step="1"
      />
      <label for="commentaire-plan-action">Commentaire obligatoire</label>
      <textarea
        id="commentaire-plan-action"
        v-model="commentaire"
        required
        rows="3"
        maxlength="2000"
      />
      <p>
        Le statut passera automatiquement à « Non commencée », « En cours » ou « Terminée »
        selon le pourcentage.
      </p>
    </DialogueAction>
  </EspaceLayout>
</template>

<style scoped>
.carte-plan {
  margin-bottom: 1rem;
  padding: 1rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.entete-plan {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}

.entete-plan h2 {
  margin-block: 0.25rem;
}

.avancement {
  display: flex;
  align-items: center;
  gap: 0.75rem;
  margin-top: 0.75rem;
}

progress {
  flex: 1;
  min-width: 8rem;
}

textarea {
  width: 100%;
}
</style>
