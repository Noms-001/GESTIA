<script setup lang="ts">
import { computed, nextTick, onMounted, ref, useTemplateRef, watch } from 'vue'
import { useRouter } from 'vue-router'
import AffectationActiviteSection from '@/components/AffectationActiviteSection.vue'
import ActionsValidation from '@/components/ActionsValidation.vue'
import BarrePagination from '@/components/BarrePagination.vue'
import BoutonSoumettre from '@/components/BoutonSoumettre.vue'
import BoutonSupprimer from '@/components/BoutonSupprimer.vue'
import DialogueAction from '@/components/DialogueAction.vue'
import EditeurIndicateurs from '@/components/EditeurIndicateurs.vue'
import EditeurResultats from '@/components/EditeurResultats.vue'
import EditeurSousActivites from '@/components/EditeurSousActivites.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { activiteService } from '@/services/activiteService'
import { demarrageService } from '@/services/demarrageService'
import { messageErreur } from '@/services/http'
import {
  LIBELLES_TYPE_INDICATEUR,
  type Activite,
  type EnregistrementActivite,
  type Indicateur,
  type Resultat,
  type SousActivite,
} from '@/types/activite'
import type { ActiviteDemarrage, SousActiviteDemarrage } from '@/types/demarrage'
import {
  erreurResultats,
  erreurSousActivites,
  formaterDate,
  formaterDateHeure,
  resultatsRemplis,
  sousActivitesRemplies,
  versEnregistrement,
} from '@/utils/activite'
import { LIBELLES_DECISION } from '@/types/validation'

type Section = 'sousActivites' | 'resultats' | 'indicateurs'

const props = defineProps<{ id: number }>()
const router = useRouter()
const STATUTS_AVEC_AFFECTATION = new Set([
  'VALIDEE',
  'NON_COMMENCEE',
  'EN_COURS',
  'TERMINEE',
  'ANNULEE',
  'SUSPENDUE',
  'REPORTEE',
])

const activite = ref<Activite>()
const demarrage = ref<ActiviteDemarrage>()
const erreurDemarrage = ref('')
const sousActiviteAConfirmer = ref<SousActiviteDemarrage | null>(null)
const afficherAffectation = computed(() =>
  STATUTS_AVEC_AFFECTATION.has(activite.value?.statut.code ?? ''),
)
const afficherActionsDemarrage = computed(() =>
  ['NON_COMMENCEE', 'EN_COURS'].includes(activite.value?.statut.code ?? ''),
)
const demarrageParSousActivite = computed(
  () =>
    new Map<number, SousActiviteDemarrage>(
      (demarrage.value?.sousActivites ?? []).map(
        (sousActivite) => [sousActivite.id, sousActivite] as const,
      ),
    ),
)
const erreur = ref('')
const erreurSection = ref('')
const succes = ref((history.state as { message?: string } | null)?.message ?? '')

/** Une seule section est modifiée à la fois, sur une copie. */
const section = ref<Section | null>(null)
const sousActivites = ref<SousActivite[]>([])
const resultats = ref<Resultat[]>([])
const indicateurs = ref<Indicateur[]>([])
const editeurSousActivites = useTemplateRef('editeurSousActivites')
const editeurResultats = useTemplateRef('editeurResultats')
const editeurIndicateurs = useTemplateRef('editeurIndicateurs')

const SOUS_ACTIVITES_PAR_PAGE = 10
const page = ref(0)
const pages = computed(() =>
  Math.ceil((activite.value?.sousActivites.length ?? 0) / SOUS_ACTIVITES_PAR_PAGE),
)
const sousActivitesAffichees = computed(() => {
  const debut = page.value * SOUS_ACTIVITES_PAR_PAGE
  return activite.value?.sousActivites.slice(debut, debut + SOUS_ACTIVITES_PAR_PAGE) ?? []
})
// Après une suppression, la page affichée peut ne plus exister.
watch(pages, (nombre) => {
  page.value = Math.min(page.value, Math.max(0, nombre - 1))
})

const peutModifier = computed(() => !!activite.value?.modifiable && section.value === null)

onMounted(async () => {
  try {
    activite.value = await activiteService.consulter(props.id)
    await chargerDemarrages()
  } catch (e) {
    erreur.value = messageErreur(e)
  }
})

async function chargerDemarrages() {
  demarrage.value = undefined
  erreurDemarrage.value = ''
  if (!afficherActionsDemarrage.value) return

  try {
    const reponse = await demarrageService.lister()
    demarrage.value = reponse.activites.find((element) => element.id === props.id)
  } catch (e) {
    erreurDemarrage.value = messageErreur(e)
  }
}

function demarrageSousActivite(id: number | null) {
  return id === null ? undefined : demarrageParSousActivite.value.get(id)
}

async function demarrerSousActivite() {
  const sousActivite = sousActiviteAConfirmer.value
  if (!sousActivite) return

  const dateDebutReelle = await demarrageService.demarrerSousActivite(props.id, sousActivite.id)
  await recharger(`La sous-activité « ${sousActivite.designation} » a été démarrée.`)
  const sousActiviteActualisee = activite.value?.sousActivites.find(
    (element) => element.id === sousActivite.id,
  )
  if (sousActiviteActualisee) sousActiviteActualisee.dateDebutReelle = dateDebutReelle
}

/** Repart des données à jour, puis place le curseur sur l'ajout. */
async function ouvrir(choix: Section) {
  succes.value = ''
  erreur.value = ''
  erreurSection.value = ''
  try {
    activite.value = await activiteService.consulter(props.id)
  } catch (e) {
    erreur.value = messageErreur(e)
    return
  }
  sousActivites.value = activite.value.sousActivites.map((s) => ({ ...s }))
  resultats.value = activite.value.resultats.map((r) => ({ ...r }))
  indicateurs.value = [...activite.value.indicateurs]
  section.value = choix
  await nextTick()
  if (choix === 'sousActivites') await editeurSousActivites.value?.ajouter()
  else if (choix === 'resultats') editeurResultats.value?.focus()
  else editeurIndicateurs.value?.focus()
}

const confirmation = ref(false)

function demanderConfirmation() {
  erreurSection.value =
    (section.value === 'sousActivites' && erreurSousActivites(sousActivites.value)) ||
    (section.value === 'resultats' && erreurResultats(resultats.value)) ||
    ''
  confirmation.value = !erreurSection.value
}

async function enregistrer() {
  const changements: Record<Section, () => Partial<EnregistrementActivite>> = {
    sousActivites: () => ({ sousActivites: sousActivitesRemplies(sousActivites.value) }),
    resultats: () => ({ resultats: resultatsRemplis(resultats.value) }),
    indicateurs: () => ({ idsIndicateurs: indicateurs.value.map((i) => i.id) }),
  }
  activite.value = await activiteService.modifier(props.id, {
    ...versEnregistrement(activite.value!),
    ...changements[section.value!](),
  })
  section.value = null
  succes.value = 'Modifications enregistrées.'
}

/** Soumission ou décision : les droits et le circuit ont changé, l'activité peut ne plus être visible. */
async function recharger(message: string) {
  succes.value = message
  erreur.value = ''
  try {
    activite.value = await activiteService.consulter(props.id)
    await chargerDemarrages()
  } catch (e) {
    erreur.value = messageErreur(e)
  }
}

async function apresSuppression(message: string) {
  await router.replace({ name: 'pro-brouillons', state: { message } })
}
</script>

<template>
  <EspaceLayout espace="pro">
    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <template v-if="activite">
      <div class="barre">
        <div>
          <h1>{{ activite.designation }}</h1>
          <p>
            <strong>{{ activite.code }}</strong>
            <template v-if="activite.reference"> · {{ activite.reference }}</template>
            <span class="etiquette statut">{{ activite.statut.libelle }}</span>
          </p>
        </div>
        <div v-if="section === null" class="actions">
          <BoutonSupprimer
            v-if="activite.supprimable"
            :activite="activite"
            @supprimee="apresSuppression"
          />
          <RouterLink
            v-if="activite.modifiable && activite.statut.code !== 'EN_ATTENTE_VALIDATION'"
            class="secondaire"
            :to="{ name: 'pro-activite-modification', params: { id } }"
          >
            Modifier
          </RouterLink>
          <BoutonSoumettre v-if="activite.soumissible" :activite="activite" @soumise="recharger" />
          <ActionsValidation
            v-if="activite.demande"
            :activite="activite"
            :demande="activite.demande"
            @decidee="recharger"
          />
          <RouterLink
            class="secondaire"
            :to="{ name: 'pro-signalement', query: { idActivite: activite.id } }"
          >
            Déclarer un signalement
          </RouterLink>
        </div>
      </div>

      <section
        v-if="activite.validations.length || activite.etapes.suivante"
        class="carte"
        aria-labelledby="titre-circuit"
      >
        <h2 id="titre-circuit">Circuit de validation</h2>
        <dl v-if="activite.etapes.suivante" class="informations">
          <div>
            <dt>Étape précédente</dt>
            <dd>{{ activite.etapes.precedente ?? '–' }}</dd>
          </div>
          <div v-if="activite.etapes.actuelle">
            <dt>Étape actuelle</dt>
            <dd>{{ activite.etapes.actuelle }}</dd>
          </div>
          <div>
            <dt>Étape suivante</dt>
            <dd>{{ activite.etapes.suivante }}</dd>
          </div>
        </dl>
        <div v-if="activite.validations.length" class="tableau">
          <table>
            <thead>
              <tr>
                <th scope="col">Étape</th>
                <th scope="col">Demandée par</th>
                <th scope="col">Décision</th>
                <th scope="col">Décidée par</th>
                <th scope="col">Commentaire</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="validation in activite.validations" :key="validation.id">
                <td>{{ validation.etape }}</td>
                <td>
                  {{ validation.demandeur }}
                  <div>{{ formaterDateHeure(validation.dateDemande) }}</div>
                </td>
                <td>{{ LIBELLES_DECISION[validation.decision] }}</td>
                <td>
                  <template v-if="validation.decideur && validation.dateDecision">
                    {{ validation.decideur }}
                    <div>{{ formaterDateHeure(validation.dateDecision) }}</div>
                  </template>
                  <template v-else>–</template>
                </td>
                <td>{{ validation.commentaire ?? '–' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <section class="carte" aria-labelledby="titre-informations">
        <h2 id="titre-informations">Informations générales</h2>
        <dl class="informations">
          <div>
            <dt>Plan de travail annuel</dt>
            <dd>{{ activite.pta ? 'PTA' : 'Hors PTA' }} {{ activite.annee }}</dd>
          </div>
          <div v-if="activite.objectif">
            <dt>Objectif spécifique</dt>
            <dd>{{ activite.objectif.code }} – {{ activite.objectif.designation }}</dd>
          </div>
          <div>
            <dt>Type d'activité</dt>
            <dd>{{ activite.type?.nom ?? '–' }}</dd>
          </div>
          <div>
            <dt>Service</dt>
            <dd>{{ activite.service.nom }}</dd>
          </div>
          <div>
            <dt>Site</dt>
            <dd>{{ activite.site?.nom ?? '–' }}</dd>
          </div>
          <div>
            <dt>Priorité</dt>
            <dd>{{ activite.priorite?.nom ?? '–' }}</dd>
          </div>
          <div>
            <dt>Dates prévues</dt>
            <dd v-if="activite.dateDebutPrevue">
              {{ formaterDate(activite.dateDebutPrevue) }} →
              {{ formaterDate(activite.dateFinPrevue) }}
            </dd>
            <dd v-else>À définir par les sous-activités</dd>
          </div>
          <div>
            <dt>Créée par</dt>
            <dd>{{ activite.creePar }}, le {{ formaterDate(activite.dateCreation) }}</dd>
          </div>
        </dl>
      </section>

      <AffectationActiviteSection v-if="afficherAffectation" :id="activite.id" />
      <section class="carte" aria-labelledby="titre-sous-activites">
        <div class="barre">
          <h2 id="titre-sous-activites">Sous-activités</h2>
          <button
            v-if="peutModifier"
            type="button"
            class="secondaire"
            @click="ouvrir('sousActivites')"
          >
            Ajouter ou modifier
          </button>
        </div>
        <p v-if="afficherActionsDemarrage">
          Seuls les participants affectés peuvent démarrer leur sous-activité avec le bouton de sa
          ligne.
        </p>
        <form v-if="section === 'sousActivites'" novalidate @submit.prevent="demanderConfirmation">
          <EditeurSousActivites ref="editeurSousActivites" v-model="sousActivites" />
          <p v-if="erreurSection" class="message-erreur" role="alert">{{ erreurSection }}</p>
          <div class="actions">
            <button type="button" class="secondaire" @click="section = null">Annuler</button>
            <button type="submit" class="valider">Enregistrer</button>
          </div>
        </form>
        <div v-else-if="activite.sousActivites.length" class="tableau">
          <table>
            <thead>
              <tr>
                <th scope="col">Code et désignation</th>
                <th scope="col">Statut</th>
                <th scope="col">Début prévu</th>
                <th scope="col">Fin prévue</th>
                <th scope="col">Début réel</th>
                <th scope="col">Fin réelle</th>
                <th v-if="afficherActionsDemarrage" scope="col">Action</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="sousActivite in sousActivitesAffichees" :key="sousActivite.id!">
                <td>
                  <RouterLink
                    :to="{
                      name: 'pro-sous-activite',
                      params: { idActivite: props.id, idSousActivite: sousActivite.id },
                    }"
                  >
                    <strong class="insecable">{{ sousActivite.code }}</strong>
                    <div>{{ sousActivite.designation }}</div>
                  </RouterLink>
                </td>
                <td>{{ sousActivite.statut }}</td>
                <td>{{ formaterDate(sousActivite.dateDebutPrevue) }}</td>
                <td>{{ formaterDate(sousActivite.dateFinPrevue) }}</td>
                <td>{{ formaterDate(sousActivite.dateDebutReelle) }}</td>
                <td>{{ formaterDate(sousActivite.dateFinReelle) }}</td>
                <td v-if="afficherActionsDemarrage">
                  <button
                    v-if="demarrageSousActivite(sousActivite.id)?.peutDemarrer"
                    type="button"
                    class="valider"
                    @click="sousActiviteAConfirmer = demarrageSousActivite(sousActivite.id) ?? null"
                  >
                    Démarrer
                  </button>
                  <span v-else-if="sousActivite.dateDebutReelle" class="etiquette"> Démarrée </span>
                  <span v-else>–</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="erreurDemarrage" class="message-erreur" role="alert">{{ erreurDemarrage }}</p>
        <p v-else-if="!activite.sousActivites.length">Aucune sous-activité.</p>
        <BarrePagination
          v-if="section !== 'sousActivites'"
          v-model="page"
          :pages="pages"
          libelle="Pages des sous-activités"
        />
      </section>

      <div class="deux-colonnes">
        <section class="carte" aria-labelledby="titre-resultats">
          <div class="barre">
            <h2 id="titre-resultats">Résultats intermédiaires</h2>
            <button
              v-if="peutModifier"
              type="button"
              class="secondaire"
              @click="ouvrir('resultats')"
            >
              Ajouter ou modifier
            </button>
          </div>
          <form v-if="section === 'resultats'" novalidate @submit.prevent="demanderConfirmation">
            <EditeurResultats ref="editeurResultats" v-model="resultats" />
            <p v-if="erreurSection" class="message-erreur" role="alert">{{ erreurSection }}</p>
            <div class="actions">
              <button type="button" class="secondaire" @click="section = null">Annuler</button>
              <button type="submit" class="valider">Enregistrer</button>
            </div>
          </form>
          <ul v-else-if="activite.resultats.length" class="puces">
            <li v-for="resultat in activite.resultats" :key="resultat.id!">
              {{ resultat.designation }}
            </li>
          </ul>
          <p v-else>Aucun résultat intermédiaire.</p>
        </section>

        <section class="carte" aria-labelledby="titre-indicateurs">
          <div class="barre">
            <h2 id="titre-indicateurs">Indicateurs</h2>
            <button
              v-if="peutModifier"
              type="button"
              class="secondaire"
              @click="ouvrir('indicateurs')"
            >
              Ajouter ou modifier
            </button>
          </div>
          <form v-if="section === 'indicateurs'" novalidate @submit.prevent="demanderConfirmation">
            <EditeurIndicateurs ref="editeurIndicateurs" v-model="indicateurs" />
            <p v-if="erreurSection" class="message-erreur" role="alert">{{ erreurSection }}</p>
            <div class="actions">
              <button type="button" class="secondaire" @click="section = null">Annuler</button>
              <button type="submit" class="valider">Enregistrer</button>
            </div>
          </form>
          <ul v-else-if="activite.indicateurs.length" class="puces">
            <li v-for="indicateur in activite.indicateurs" :key="indicateur.id">
              <strong>{{ indicateur.code }}</strong> {{ indicateur.designation }}
              <span class="etiquette" :class="indicateur.type.toLowerCase()">
                {{ LIBELLES_TYPE_INDICATEUR[indicateur.type] }}
              </span>
            </li>
          </ul>
          <p v-else>Aucun indicateur.</p>
        </section>
      </div>

      <DialogueAction
        v-if="confirmation"
        titre="Enregistrer les modifications ?"
        action="Enregistrer"
        :enregistrer="enregistrer"
        @fermer="confirmation = false"
      >
        <p>
          <strong>{{ activite.code }}</strong> – {{ activite.designation }}
        </p>
      </DialogueAction>

      <DialogueAction
        v-if="sousActiviteAConfirmer"
        titre="Démarrer la sous-activité ?"
        action="Confirmer le démarrage"
        :enregistrer="demarrerSousActivite"
        @fermer="sousActiviteAConfirmer = null"
      >
        <p>Confirmez le démarrage de « {{ sousActiviteAConfirmer.designation }} ».</p>
      </DialogueAction>
    </template>
    <p v-else-if="!erreur">Chargement…</p>
  </EspaceLayout>
</template>

<style scoped>
.barre {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem 1rem;
}

.statut {
  margin-left: 0.75rem;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 0.75rem;
}

.informations {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 1rem;
}

.informations dt {
  font-weight: 600;
}

.informations dd {
  margin: 0;
}

.insecable {
  white-space: nowrap;
}

.puces {
  padding-left: 1.25rem;
}

form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.deux-colonnes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 1.25rem;
  align-items: start;
}
</style>
