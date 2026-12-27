<script setup lang="ts">
import { ref, watch } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { planActionService } from '@/services/planActionService'
import type { PlanActionAffectations, PlanActionDetail } from '@/types/planAction'
import { formaterDate, formaterDateHeure } from '@/utils/activite'

const props = defineProps<{ id: number }>()

const detail = ref<PlanActionDetail | null>(null)
const affectations = ref<PlanActionAffectations | null>(null)
const chargement = ref(true)
const erreur = ref('')
const succes = ref('')
const modalAffectations = ref(false)
const idResponsable = ref<number | null>(null)
const idSuppleant = ref<number | null>(null)
const idsParticipants = ref<number[]>([])
let dernierAppel = 0

async function charger() {
  const appel = ++dernierAppel
  chargement.value = true
  erreur.value = ''
  detail.value = null
  try {
    const [resultat, resultatAffectations] = await Promise.all([
      planActionService.consulter(props.id),
      planActionService.consulterAffectations(props.id),
    ])
    if (appel === dernierAppel) {
      detail.value = resultat
      affectations.value = resultatAffectations
    }
  } catch (e) {
    if (appel === dernierAppel) erreur.value = messageErreur(e)
  } finally {
    if (appel === dernierAppel) chargement.value = false
  }
}

function ouvrirAffectations() {
  const lignes = affectations.value?.affectations ?? []
  idResponsable.value = lignes.find((ligne) => ligne.codeRole === 'RESPONSABLE')?.idUtilisateur ?? null
  idSuppleant.value = lignes.find((ligne) => ligne.codeRole === 'SUPPLEANT')?.idUtilisateur ?? null
  idsParticipants.value = lignes
    .filter((ligne) => ligne.codeRole === 'PARTICIPANT')
    .map((ligne) => ligne.idUtilisateur)
  modalAffectations.value = true
}

function choisirParticipants(evenement: Event) {
  const cible = evenement.target as HTMLSelectElement
  idsParticipants.value = Array.from(cible.selectedOptions, (option) => Number(option.value))
    .filter((id) => id !== idResponsable.value && id !== idSuppleant.value)
}

function choisirResponsable(evenement: Event) {
  idResponsable.value = Number((evenement.target as HTMLSelectElement).value) || null
  if (idResponsable.value === idSuppleant.value) idSuppleant.value = null
  idsParticipants.value = idsParticipants.value.filter((id) => id !== idResponsable.value)
}

function choisirSuppleant(evenement: Event) {
  idSuppleant.value = Number((evenement.target as HTMLSelectElement).value) || null
  if (idResponsable.value === idSuppleant.value) idResponsable.value = null
  idsParticipants.value = idsParticipants.value.filter((id) => id !== idSuppleant.value)
}

async function enregistrerAffectations() {
  await planActionService.enregistrerAffectations(props.id, {
    idResponsable: idResponsable.value,
    idSuppleant: idSuppleant.value,
    idsParticipants: idsParticipants.value,
  })
  affectations.value = await planActionService.consulterAffectations(props.id)
  succes.value = 'Les affectations du plan d’action ont été enregistrées.'
}

watch(() => props.id, () => void charger(), { immediate: true })
</script>

<template>
  <EspaceLayout espace="pro">
    <RouterLink :to="{ name: 'pro-plans-actions' }">Retour à la liste des plans d’action</RouterLink>
    <p v-if="chargement" aria-live="polite">Chargement du plan d’action…</p>
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <template v-if="detail">
      <h1>{{ detail.code }} — {{ detail.designation }}</h1>
      <div class="actions-plan">
        <button
          v-if="affectations?.peutGerer"
          type="button"
          class="valider"
          @click="ouvrirAffectations"
        >
          Gérer les affectations
        </button>
        <RouterLink class="secondaire lien-bouton" :to="{ name: 'pro-suivi-plans-actions' }">
          Suivi des plans d’action
        </RouterLink>
      </div>
      <dl class="informations">
        <div>
          <dt>Début prévu</dt>
          <dd>{{ formaterDate(detail.dateDebutPrevue) }}</dd>
        </div>
        <div>
          <dt>Fin prévue</dt>
          <dd>{{ formaterDate(detail.dateFinPrevue) }}</dd>
        </div>
      </dl>

      <section aria-labelledby="titre-origines">
        <h2 id="titre-origines">Origines rattachées</h2>
        <ul v-if="detail.origines.length" class="origines">
          <li v-for="origine in detail.origines" :key="origine.id" class="carte">
            <span>
              <strong>{{ origine.type }}</strong> · {{ origine.designation }}
            </span>
            <RouterLink :to="{ name: 'pro-signalement-detail', params: { id: origine.id } }">
              {{ origine.code }}
            </RouterLink>
          </li>
        </ul>
        <p v-else>Aucune origine accessible n’est rattachée à ce plan d’action.</p>
      </section>

      <section aria-labelledby="titre-affectations">
        <h2 id="titre-affectations">Affectations</h2>
        <ul v-if="affectations?.affectations.length" class="liste">
          <li v-for="ligne in affectations.affectations" :key="`${ligne.codeRole}-${ligne.idUtilisateur}`">
            <strong>
              {{
                ligne.codeRole === 'RESPONSABLE'
                  ? 'Responsable'
                  : ligne.codeRole === 'SUPPLEANT'
                    ? 'Suppléant'
                    : 'Participant'
              }}
            </strong>
            <span>{{ ligne.nomComplet }}</span>
          </li>
        </ul>
        <p v-else-if="detail.suivi.codeStatut === 'TERMINEE'">
          Les affectations ont été clôturées à la fin du plan d’action.
        </p>
        <p v-else>Aucune personne n’est affectée à ce plan d’action.</p>
      </section>

      <section aria-labelledby="titre-avancement">
        <h2 id="titre-avancement">Avancement</h2>
        <p>
          Statut : <strong>{{ detail.suivi.statut }}</strong> · Avancement :
          <strong>{{ detail.suivi.valeurPourcentage }} %</strong>
        </p>
        <progress
          :value="detail.suivi.valeurPourcentage"
          max="100"
          :aria-label="`Avancement de ${detail.designation}`"
        />
        <p v-if="detail.suivi.dateChangement">
          Modifié par {{ detail.suivi.modifiePar ?? 'Utilisateur' }},
          {{ formaterDateHeure(detail.suivi.dateChangement) }}
        </p>
        <p v-if="detail.suivi.commentaire">{{ detail.suivi.commentaire }}</p>
      </section>

      <section aria-labelledby="titre-historique">
        <h2 id="titre-historique">Historique</h2>
        <ul v-if="detail.historique.length" class="liste">
          <li v-for="(ligne, index) in detail.historique" :key="`${ligne.dateChangement}-${index}`">
            <div>
              <strong>{{ ligne.statut }}</strong>
              <span v-if="ligne.valeurPourcentage !== null">
                · {{ ligne.valeurPourcentage }} %
              </span>
              <p v-if="ligne.commentaire">{{ ligne.commentaire }}</p>
              <small>
                {{ ligne.modifiePar }} · {{ formaterDateHeure(ligne.dateChangement) }}
              </small>
            </div>
          </li>
        </ul>
        <p v-else>Aucune mise à jour d’avancement n’a encore été enregistrée.</p>
      </section>
    </template>

    <DialogueAction
      v-if="modalAffectations && affectations"
      titre="Gérer les affectations"
      action="Enregistrer"
      :enregistrer="enregistrerAffectations"
      @fermer="modalAffectations = false"
    >
      <p>Choisissez le responsable, le suppléant et les participants du plan.</p>
      <label for="responsable-plan">Responsable</label>
      <select
        id="responsable-plan"
        :value="idResponsable ?? ''"
        required
        @change="choisirResponsable"
      >
        <option value="" disabled>Choisir une personne</option>
        <option v-for="personne in affectations.utilisateurs" :key="personne.id" :value="personne.id">
          {{ personne.nom }}
        </option>
      </select>

      <label for="suppleant-plan">Suppléant</label>
      <select id="suppleant-plan" :value="idSuppleant ?? ''" @change="choisirSuppleant">
        <option value="">Aucun</option>
        <option
          v-for="personne in affectations.utilisateurs"
          :key="personne.id"
          :value="personne.id"
          :disabled="personne.id === idResponsable"
        >
          {{ personne.nom }}
        </option>
      </select>

      <label for="participants-plan">Participants</label>
      <select
        id="participants-plan"
        multiple
        :value="idsParticipants.map(String)"
        @change="choisirParticipants"
      >
        <option
          v-for="personne in affectations.utilisateurs"
          :key="personne.id"
          :value="personne.id"
          :disabled="personne.id === idResponsable || personne.id === idSuppleant"
        >
          {{ personne.nom }}
        </option>
      </select>
    </DialogueAction>
  </EspaceLayout>
</template>

<style scoped>
.informations {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(12rem, 1fr));
  gap: 0.75rem;
  margin-block: 1.5rem;
}

.actions-plan {
  display: flex;
  flex-wrap: wrap;
  gap: 0.75rem;
  margin-block: 1rem;
}

.lien-bouton {
  display: inline-flex;
  align-items: center;
  padding: 0.6rem 1rem;
  text-decoration: none;
}

.informations div,
.carte {
  padding: 0.75rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.liste {
  display: grid;
  gap: 0.75rem;
  padding: 0;
  list-style: none;
}

.liste li {
  padding: 0.75rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.liste li strong {
  margin-right: 0.5rem;
}

.liste p {
  margin-block: 0.4rem;
}

.liste small {
  display: block;
  margin-top: 0.25rem;
}

dt {
  font-weight: 600;
}

dd {
  margin: 0.25rem 0 0;
}

.origines {
  display: grid;
  gap: 0.75rem;
  padding: 0;
  list-style: none;
}

.carte {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem;
}
</style>
