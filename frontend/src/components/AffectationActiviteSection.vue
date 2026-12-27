<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import DialogueAction from '@/components/DialogueAction.vue'
import { affectationService } from '@/services/affectationService'
import { messageErreur } from '@/services/http'
import type { ActiviteAffectation, ServiceAffectation } from '@/types/affectation'

type ActionAffectation = 'initiale' | 'responsables' | 'participants'

const props = defineProps<{ id: number }>()

const donnees = ref<ServiceAffectation>()
const activite = computed<ActiviteAffectation | undefined>(() => donnees.value?.activites[0])
const chargement = ref(true)
const erreur = ref('')
const succes = ref('')
const action = ref<ActionAffectation | null>(null)
const idResponsable = ref<number | null>(null)
const idSuppleant = ref<number | null>(null)
const idsParticipantsInitiaux = ref<number[]>([])
const idsParticipantsAAjouter = ref<number[]>([])

const utilisateursParId = computed(
  () => new Map((donnees.value?.utilisateurs ?? []).map((personne) => [personne.id, personne.nom])),
)

async function charger() {
  chargement.value = true
  erreur.value = ''
  try {
    const reponse = await affectationService.consulter(props.id)
    if (!Array.isArray(reponse?.activites) || !reponse.activites[0]) {
      donnees.value = undefined
      erreur.value = "Les affectations de cette activité n'ont pas été renvoyées par le serveur."
      return
    }

    donnees.value = {
      ...reponse,
      utilisateurs: Array.isArray(reponse.utilisateurs) ? reponse.utilisateurs : [],
      activites: reponse.activites.map((element) => ({
        ...element,
        idsParticipants: Array.isArray(element.idsParticipants) ? element.idsParticipants : [],
        sousActivites: Array.isArray(element.sousActivites) ? element.sousActivites : [],
      })),
    }
    idResponsable.value = activite.value?.idResponsable ?? null
    idSuppleant.value = activite.value?.idSuppleant ?? null
    idsParticipantsInitiaux.value = [...(activite.value?.idsParticipants ?? [])]
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    chargement.value = false
  }
}

function nomUtilisateur(id: number | null) {
  return id === null ? 'Non affecté' : (utilisateursParId.value.get(id) ?? `Utilisateur ${id}`)
}

function utilisateursInitialisables() {
  return (donnees.value?.utilisateurs ?? []).filter(
    (personne) => personne.id !== idResponsable.value && personne.id !== idSuppleant.value,
  )
}

function utilisateursParRole(idAutreRole: number | null) {
  return (donnees.value?.utilisateurs ?? []).filter(
    (personne) =>
      personne.id !== idAutreRole && !activite.value?.idsParticipants.includes(personne.id),
  )
}

function utilisateursAjoutables() {
  return (donnees.value?.utilisateurs ?? []).filter(
    (personne) =>
      !activite.value?.idsParticipants.includes(personne.id) &&
      personne.id !== activite.value?.idResponsable &&
      personne.id !== activite.value?.idSuppleant,
  )
}

function nomsParticipants(ids: number[]) {
  return ids.map(nomUtilisateur).join(', ') || 'Aucun'
}

async function enregistrer() {
  const equipe = activite.value
  const actionDemandee = action.value
  if (!equipe || !actionDemandee) return

  if (actionDemandee === 'initiale') {
    if (idResponsable.value === null && idSuppleant.value === null) {
      throw new Error('Choisissez un responsable ou un suppléant.')
    }
    if (idResponsable.value !== null && idResponsable.value === idSuppleant.value) {
      throw new Error('Le responsable et le suppléant doivent être deux personnes différentes.')
    }
    await affectationService.confirmer(equipe.id, {
      idResponsable: idResponsable.value,
      idSuppleant: idSuppleant.value,
      idsParticipants: idsParticipantsInitiaux.value.filter(
        (id) => id !== idResponsable.value && id !== idSuppleant.value,
      ),
    })
    succes.value = "L'équipe initiale a été affectée."
  } else if (actionDemandee === 'responsables') {
    if (idResponsable.value === null && idSuppleant.value === null) {
      throw new Error('Il faut au moins un responsable ou un suppléant.')
    }
    if (idResponsable.value !== null && idResponsable.value === idSuppleant.value) {
      throw new Error('Le responsable et le suppléant doivent être deux personnes différentes.')
    }
    await affectationService.modifierResponsables(equipe.id, {
      idResponsable: idResponsable.value,
      idSuppleant: idSuppleant.value,
    })
    succes.value = 'Le responsable et le suppléant ont été modifiés.'
  } else if (actionDemandee === 'participants') {
    if (!idsParticipantsAAjouter.value.length) {
      throw new Error('Sélectionnez au moins un participant à ajouter.')
    }
    await affectationService.ajouterParticipants(equipe.id, {
      idsParticipants: idsParticipantsAAjouter.value,
    })
    succes.value = 'Les participants ont été ajoutés.'
  }

  await charger()
}

onMounted(charger)
</script>

<template>
  <section class="carte affectation" aria-labelledby="titre-affectation">
    <h2 id="titre-affectation">Affectation</h2>
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>
    <p v-if="chargement">Chargement des affectations…</p>

    <template v-else-if="activite">
      <template v-if="activite.confirmee">
        <dl class="equipe">
          <div>
            <dt>Responsable</dt>
            <dd>{{ nomUtilisateur(activite.idResponsable) }}</dd>
          </div>
          <div>
            <dt>Suppléant</dt>
            <dd>{{ nomUtilisateur(activite.idSuppleant) }}</dd>
          </div>
          <div>
            <dt>Participants</dt>
            <dd>{{ nomsParticipants(activite.idsParticipants) }}</dd>
          </div>
        </dl>
      </template>
      <p v-else>Aucune équipe n'est encore affectée à cette activité.</p>

      <details
        v-if="
          activite.peutAffecterInitial ||
          activite.peutModifierResponsables ||
          activite.peutGererAffectation
        "
        class="gestion"
      >
        <summary>Gérer les affectations</summary>
        <div class="gestion-contenu">
          <fieldset v-if="activite.peutAffecterInitial" class="editeur">
            <legend>Équipe initiale</legend>
            <div class="roles">
              <label>
                Responsable
                <select v-model="idResponsable">
                  <option :value="null">Aucun responsable</option>
                  <option
                    v-for="personne in utilisateursInitialisables()"
                    :key="personne.id"
                    :value="personne.id"
                  >
                    {{ personne.nom }}
                  </option>
                </select>
              </label>
              <label>
                Suppléant
                <select v-model="idSuppleant">
                  <option :value="null">Aucun suppléant</option>
                  <option
                    v-for="personne in utilisateursInitialisables()"
                    :key="personne.id"
                    :value="personne.id"
                  >
                    {{ personne.nom }}
                  </option>
                </select>
              </label>
            </div>
            <label>
              Participants initiaux
              <select v-model="idsParticipantsInitiaux" multiple size="5">
                <option
                  v-for="personne in utilisateursInitialisables()"
                  :key="personne.id"
                  :value="personne.id"
                >
                  {{ personne.nom }}
                </option>
              </select>
            </label>
            <button type="button" class="valider" @click="action = 'initiale'">
              Confirmer l'équipe initiale
            </button>
          </fieldset>

          <fieldset v-if="activite.peutModifierResponsables" class="editeur">
            <legend>Modifier les responsables</legend>
            <div class="roles">
              <label>
                Responsable
                <select v-model="idResponsable">
                  <option :value="null">Aucun responsable</option>
                  <option
                    v-for="personne in utilisateursParRole(idSuppleant)"
                    :key="personne.id"
                    :value="personne.id"
                  >
                    {{ personne.nom }}
                  </option>
                </select>
              </label>
              <label>
                Suppléant
                <select v-model="idSuppleant">
                  <option :value="null">Aucun suppléant</option>
                  <option
                    v-for="personne in utilisateursParRole(idResponsable)"
                    :key="personne.id"
                    :value="personne.id"
                  >
                    {{ personne.nom }}
                  </option>
                </select>
              </label>
            </div>
            <button type="button" class="secondaire" @click="action = 'responsables'">
              Confirmer la modification des responsables
            </button>
          </fieldset>

          <fieldset v-if="activite.peutGererAffectation" class="editeur">
            <legend>Ajouter des participants</legend>
            <label>
              Nouveaux participants
              <select v-model="idsParticipantsAAjouter" multiple size="5">
                <option
                  v-for="personne in utilisateursAjoutables()"
                  :key="personne.id"
                  :value="personne.id"
                >
                  {{ personne.nom }}
                </option>
              </select>
            </label>
            <p v-if="!utilisateursAjoutables().length">Aucune autre personne admissible.</p>
            <button
              type="button"
              class="secondaire"
              :disabled="!idsParticipantsAAjouter.length"
              @click="action = 'participants'"
            >
              Ajouter les participants sélectionnés
            </button>
          </fieldset>
        </div>
      </details>
    </template>
  </section>

  <DialogueAction
    v-if="action"
    :titre="
      action === 'responsables'
        ? 'Modifier le responsable et le suppléant ?'
        : action === 'participants'
          ? 'Ajouter les participants sélectionnés ?'
          : 'Confirmer l’affectation initiale ?'
    "
    action="Confirmer"
    :enregistrer="enregistrer"
    @fermer="action = null"
  >
    <p v-if="action === 'initiale'">Confirmez l'affectation de l'équipe de l'activité.</p>
    <p v-else-if="action === 'responsables'">
      Le responsable et son suppléant seront remplacés par les personnes sélectionnées.
    </p>
    <p v-else-if="action === 'participants'">
      Les personnes sélectionnées recevront une notification et un email.
    </p>
  </DialogueAction>
</template>

<style scoped>
.affectation,
.editeur,
.gestion-contenu {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.gestion > summary {
  font-weight: 600;
  cursor: pointer;
}

.gestion-contenu {
  padding-top: 1rem;
}

.equipe {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 1rem;
}

.equipe dt,
label {
  font-weight: 600;
}

.equipe dd {
  margin: 0;
}

.roles {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 1rem;
}

.editeur {
  padding: 1rem;
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}

.editeur label,
.sous-activite label {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

select {
  max-width: 100%;
}
</style>
