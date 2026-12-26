<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter, type LocationQueryRaw } from 'vue-router'
import BarrePagination from '@/components/BarrePagination.vue'
import ChampMois from '@/components/ChampMois.vue'
import DialogueAction from '@/components/DialogueAction.vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import type { ActiviteSuivi, ListeActivites, ReferentielsActivite } from '@/types/activite'
import { formaterDate } from '@/utils/activite'
import { bornes, periodeDuJour } from '@/utils/periode'

const FILTRES = [
  'recherche',
  'statut',
  'idPriorite',
  'idType',
  'idObjectif',
  'annee',
  'idService',
  'periode',
  'debut',
  'fin',
] as const
type Filtre = (typeof FILTRES)[number]

const route = useRoute()
const router = useRouter()

const referentiels = ref<ReferentielsActivite>()
const liste = ref<ListeActivites>()
const chargement = ref(false)
const erreur = ref('')
const succes = ref('')

// Les filtres sont dans l'adresse : le retour depuis le détail les retrouve.
const valeur = (nom: Filtre | 'page' | 'plan') => String(route.query[nom] ?? '')
const pta = computed(() => valeur('plan') !== 'non-pta')
const filtres = computed(
  () => Object.fromEntries(FILTRES.map((nom) => [nom, valeur(nom)])) as Record<Filtre, string>,
)
const filtresActifs = computed(() => FILTRES.some((nom) => filtres.value[nom]))
const total = computed(() => liste.value?.statuts.reduce((somme, s) => somme + s.nombre, 0) ?? 0)

const page = computed({
  get: () => Math.max(0, (Number(valeur('page')) || 1) - 1),
  set: (numero) => router.push({ query: { ...route.query, page: numero + 1 } }),
})

let attente: ReturnType<typeof setTimeout> | undefined
function annulerAttente() {
  clearTimeout(attente)
  attente = undefined
}

/** Changer un filtre revient à la première page. */
function filtrer(choix: Partial<Record<Filtre, string>>) {
  succes.value = ''
  const query: LocationQueryRaw = { ...route.query, ...choix, page: undefined }
  for (const nom of FILTRES) query[nom] ||= undefined
  router.replace({ query })
}

/** PTA et non PTA gardent chacun leurs filtres quand on passe de l'un à l'autre. */
let autrePlan: LocationQueryRaw = {}
function choisirPlan(choix: boolean) {
  if (choix === pta.value) return
  annulerAttente()
  succes.value = ''
  const query = { ...autrePlan, plan: choix ? undefined : 'non-pta' }
  autrePlan = { ...route.query }
  router.replace({ query })
}

// --- Période ---
const anneeEnCours = new Date().getFullYear()
/** Une activité peut se terminer l'année qui suit celle de son code. */
const anneesPeriode = computed(() => {
  const annees = [anneeEnCours, ...(liste.value?.annees ?? [])]
  const saisies = [filtres.value.debut, filtres.value.fin].map((v) => Number(v.slice(0, 4)))
  return [...new Set([...annees, ...annees.map((a) => a + 1), ...saisies])]
    .filter((a) => a >= 1900)
    .sort((a, b) => b - a)
})
const periodeInversee = computed(() => {
  const { periode, debut, fin } = filtres.value
  const { du, au } = bornes(periode, debut, fin)
  return !!du && !!au && au < du
})
function choisirPeriode(evenement: Event) {
  const periode = (evenement.target as HTMLSelectElement).value
  annulerAttente()
  filtrer({ periode, ...periodeDuJour(periode) })
}
// --- Champs saisis au clavier ---
// Appliqués après une courte pause : l'adresse ne doit pas écraser la frappe en cours.
const recherche = ref(filtres.value.recherche)
const debut = ref(filtres.value.debut)
const fin = ref(filtres.value.fin)

watch([recherche, debut, fin], () => {
  clearTimeout(attente)
  attente = setTimeout(() => {
    attente = undefined
    const saisie = { recherche: recherche.value.trim(), debut: debut.value, fin: fin.value }
    const { recherche: texte, debut: du, fin: au } = filtres.value
    if (saisie.recherche !== texte || saisie.debut !== du || saisie.fin !== au) filtrer(saisie)
  }, 300)
})
onBeforeUnmount(() => clearTimeout(attente))

/** Autre filtre, changement de plan ou retour en arrière : les champs suivent l'adresse. */
watch(filtres, (actuels) => {
  if (attente !== undefined) return
  if (actuels.recherche !== recherche.value.trim()) recherche.value = actuels.recherche
  debut.value = actuels.debut
  fin.value = actuels.fin
})

function reinitialiser() {
  annulerAttente()
  router.replace({ query: { plan: route.query.plan } })
}

let dernierAppel = 0
async function charger() {
  const appel = ++dernierAppel
  if (periodeInversee.value) return
  const { periode, debut, fin, ...criteres } = filtres.value
  chargement.value = true
  erreur.value = ''
  try {
    const reponse = await activiteService.lister(
      pta.value,
      { ...criteres, ...bornes(periode, debut, fin) },
      page.value,
    )
    if (appel !== dernierAppel) return
    // La page demandée n'existe plus : retour à la dernière.
    if (reponse.pages > 0 && page.value >= reponse.pages) {
      await router.replace({ query: { ...route.query, page: reponse.pages } })
      return
    }
    liste.value = reponse
  } catch (e) {
    if (appel === dernierAppel) erreur.value = messageErreur(e)
  } finally {
    if (appel === dernierAppel) chargement.value = false
  }
}
watch([pta, filtres, page], charger)

onMounted(async () => {
  void charger()
  try {
    referentiels.value = await activiteService.listerReferentiels()
  } catch (e) {
    erreur.value = messageErreur(e)
  }
})

function ouvrir(activite: ActiviteSuivi) {
  router.push({ name: 'pro-activite', params: { id: activite.id } })
}

// --- Changement de priorité, après confirmation ---
const changement = ref<{ activite: ActiviteSuivi; idPriorite: number }>()
const nomPriorite = (id: number | null) =>
  referentiels.value?.priorites.find((p) => p.id === id)?.nom ?? 'Aucune'
const codePriorite = (id: number | null) =>
  referentiels.value?.priorites.find((p) => p.id === id)?.code.toLowerCase()

/** La liste déroulante garde l'ancienne valeur tant que le changement n'est pas confirmé. */
function demanderChangement(activite: ActiviteSuivi, evenement: Event) {
  const champ = evenement.target as HTMLSelectElement
  const idPriorite = Number(champ.value)
  if (idPriorite === activite.idPriorite) return
  champ.value = String(activite.idPriorite ?? '')
  succes.value = ''
  changement.value = { activite, idPriorite }
}

async function changerPriorite() {
  const { activite, idPriorite } = changement.value!
  await activiteService.changerPriorite(activite.id, idPriorite)
  succes.value = `La priorité de ${activite.code} est maintenant « ${nomPriorite(idPriorite)} ».`
  await charger()
}
</script>

<template>
  <EspaceLayout espace="pro">
    <div class="entete">
      <h1>Liste des activités</h1>
      <div class="plans" role="group" aria-label="Plan de travail annuel">
        <button type="button" :aria-pressed="pta" @click="choisirPlan(true)">PTA</button>
        <button type="button" :aria-pressed="!pta" @click="choisirPlan(false)">Non PTA</button>
      </div>
    </div>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <div
      v-if="liste && !periodeInversee"
      class="compteurs"
      role="group"
      aria-label="Filtrer par statut"
    >
      <button
        type="button"
        class="compteur"
        :aria-pressed="!filtres.statut"
        @click="filtrer({ statut: '' })"
      >
        <strong>{{ total }}</strong>
        <span>Total</span>
      </button>
      <button
        v-for="statut in liste.statuts"
        :key="statut.code"
        type="button"
        class="compteur"
        :aria-pressed="filtres.statut === statut.code"
        @click="filtrer({ statut: filtres.statut === statut.code ? '' : statut.code })"
      >
        <strong>{{ statut.nombre }}</strong>
        <span>{{ statut.libelle }}</span>
      </button>
    </div>

    <form class="filtres" role="search" @submit.prevent>
      <div class="champ large">
        <label for="filtre-recherche">Rechercher</label>
        <input
          id="filtre-recherche"
          v-model="recherche"
          type="search"
          autocomplete="off"
          :placeholder="pta ? 'Code, référence ou désignation' : 'Code ou désignation'"
        />
      </div>
      <div class="champ">
        <label for="filtre-priorite">Priorité</label>
        <select
          id="filtre-priorite"
          :value="filtres.idPriorite"
          @change="filtrer({ idPriorite: ($event.target as HTMLSelectElement).value })"
        >
          <option value="">Toutes</option>
          <option v-for="p in referentiels?.priorites" :key="p.id" :value="p.id">
            {{ p.nom }}
          </option>
        </select>
      </div>
      <div class="champ">
        <label for="filtre-type">Type d'activité</label>
        <select
          id="filtre-type"
          :value="filtres.idType"
          @change="filtrer({ idType: ($event.target as HTMLSelectElement).value })"
        >
          <option value="">Tous</option>
          <option v-for="t in referentiels?.types" :key="t.id" :value="t.id">{{ t.nom }}</option>
        </select>
      </div>
      <div v-if="pta" class="champ">
        <label for="filtre-objectif">Objectif spécifique</label>
        <select
          id="filtre-objectif"
          :value="filtres.idObjectif"
          @change="filtrer({ idObjectif: ($event.target as HTMLSelectElement).value })"
        >
          <option value="">Tous</option>
          <option v-for="o in liste?.objectifs" :key="o.id" :value="o.id">
            {{ o.code }} ({{ o.annee }}) – {{ o.designation }}
          </option>
        </select>
      </div>
      <div class="champ">
        <label for="filtre-annee">Année</label>
        <select
          id="filtre-annee"
          :value="filtres.annee"
          @change="filtrer({ annee: ($event.target as HTMLSelectElement).value })"
        >
          <option value="">Toutes</option>
          <option v-for="annee in liste?.annees" :key="annee" :value="annee">{{ annee }}</option>
        </select>
      </div>
      <div v-if="referentiels && referentiels.services.length > 1" class="champ">
        <label for="filtre-service">Service</label>
        <select
          id="filtre-service"
          :value="filtres.idService"
          @change="filtrer({ idService: ($event.target as HTMLSelectElement).value })"
        >
          <option value="">Tous</option>
          <option v-for="s in referentiels.services" :key="s.id" :value="s.id">{{ s.nom }}</option>
        </select>
      </div>
      <div class="champ">
        <label for="filtre-periode">Dates prévues</label>
        <select id="filtre-periode" :value="filtres.periode" @change="choisirPeriode">
          <option value="">Toutes</option>
          <option value="date">Date</option>
          <option value="mois">Mois</option>
          <option value="trimestre">Trimestre</option>
          <optgroup label="Personnalisée">
            <option value="dates">Entre deux dates</option>
            <option value="plage-mois">Entre deux mois</option>
          </optgroup>
        </select>
      </div>
      <div v-if="filtres.periode === 'date'" class="champ">
        <label for="periode-date">Date</label>
        <input id="periode-date" v-model="debut" type="date" />
      </div>
      <ChampMois
        v-else-if="filtres.periode === 'mois' || filtres.periode === 'trimestre'"
        id="periode-mois"
        v-model="debut"
        :libelle="filtres.periode === 'mois' ? 'Mois' : 'Trimestre'"
        :annees="anneesPeriode"
        :trimestre="filtres.periode === 'trimestre'"
      />
      <template v-else-if="filtres.periode === 'dates'">
        <div class="champ">
          <label for="periode-du">Du</label>
          <input id="periode-du" v-model="debut" type="date" />
        </div>
        <div class="champ">
          <label for="periode-au">Au</label>
          <input id="periode-au" v-model="fin" type="date" />
        </div>
      </template>
      <template v-else-if="filtres.periode === 'plage-mois'">
        <ChampMois id="periode-de" v-model="debut" libelle="De" :annees="anneesPeriode" />
        <ChampMois id="periode-a" v-model="fin" libelle="À" :annees="anneesPeriode" />
      </template>
      <button type="button" class="secondaire" :disabled="!filtresActifs" @click="reinitialiser">
        Réinitialiser
      </button>
    </form>

    <p v-if="periodeInversee" class="message-erreur" role="alert">
      La fin de la période précède son début.
    </p>

    <template v-else-if="liste && referentiels">
      <div v-if="liste.activites.length" class="tableau" :aria-busy="chargement">
        <table>
          <thead>
            <tr>
              <th scope="col">Code</th>
              <th scope="col">Désignation</th>
              <th scope="col">Type</th>
              <th v-if="referentiels.services.length > 1" scope="col">Service</th>
              <th scope="col">Dates prévues</th>
              <th scope="col">Statut</th>
              <th scope="col">Priorité</th>
            </tr>
          </thead>
          <tbody>
            <!-- Au clavier, le lien de la désignation ouvre aussi le détail. -->
            <tr
              v-for="activite in liste.activites"
              :key="activite.id"
              class="ligne"
              @click="ouvrir(activite)"
            >
              <td class="insecable">
                <strong>{{ activite.code }}</strong>
                <div v-if="pta">{{ activite.reference }}</div>
              </td>
              <td>
                <RouterLink :to="{ name: 'pro-activite', params: { id: activite.id } }" @click.stop>
                  {{ activite.designation }}
                </RouterLink>
              </td>
              <td>{{ activite.type ?? '–' }}</td>
              <td v-if="referentiels.services.length > 1">{{ activite.service }}</td>
              <td class="insecable">
                <template v-if="activite.dateDebutPrevue">
                  {{ formaterDate(activite.dateDebutPrevue) }}<br />
                  {{ formaterDate(activite.dateFinPrevue) }}
                </template>
                <template v-else>À définir</template>
              </td>
              <td class="insecable">
                <span class="etiquette">{{ activite.statut }}</span>
              </td>
              <td @click.stop>
                <select
                  class="priorite"
                  :class="codePriorite(activite.idPriorite)"
                  :value="activite.idPriorite ?? ''"
                  :aria-label="`Priorité de ${activite.code}`"
                  @change="demanderChangement(activite, $event)"
                >
                  <option v-if="activite.idPriorite === null" value="" disabled>Aucune</option>
                  <option v-for="p in referentiels.priorites" :key="p.id" :value="p.id">
                    {{ p.nom }}
                  </option>
                </select>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
      <p v-else>
        {{ filtresActifs ? 'Aucune activité ne correspond aux filtres.' : 'Aucune activité.' }}
      </p>
      <BarrePagination v-model="page" :pages="liste.pages" libelle="Pages des activités" />
    </template>
    <p v-else-if="!erreur">Chargement…</p>

    <DialogueAction
      v-if="changement"
      titre="Changer la priorité ?"
      action="Confirmer"
      :enregistrer="changerPriorite"
      @fermer="changement = undefined"
    >
      <p>
        <strong>{{ changement.activite.code }}</strong> – {{ changement.activite.designation }}
      </p>
      <p>
        La priorité passera de « {{ nomPriorite(changement.activite.idPriorite) }} » à «
        {{ nomPriorite(changement.idPriorite) }} ».
      </p>
    </DialogueAction>
  </EspaceLayout>
</template>

<style scoped>
.entete {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 0.75rem 1rem;
}

.plans {
  display: flex;
  padding: 0.25rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border-strong);
  border-radius: var(--radius);
}

.plans button {
  min-width: 110px;
  min-height: 40px;
  padding: 0 1rem;
  font-weight: 600;
  background: transparent;
  border: 0;
  border-radius: 6px;
  cursor: pointer;
}

.plans button[aria-pressed='true'] {
  color: #fff;
  background: var(--color-primary);
}

.compteurs {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(125px, 1fr));
  gap: 0.75rem;
}

.compteur {
  display: flex;
  flex-direction: column;
  padding: 0.75rem 1rem;
  text-align: left;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  cursor: pointer;
}

.compteur strong {
  font-size: 1.5rem;
  line-height: 1.3;
}

.compteur:hover {
  border-color: var(--color-primary);
}

.compteur[aria-pressed='true'] {
  color: #fff;
  background: var(--color-primary);
  border-color: var(--color-primary);
}

.filtres {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-end;
  gap: 0.75rem;
}

.filtres .champ {
  flex: 1 1 140px;
}

.filtres .large {
  flex-grow: 2;
  flex-basis: 240px;
}

.filtres .secondaire {
  min-height: 46px;
}

.ligne {
  cursor: pointer;
}

.ligne:hover {
  background: var(--color-background);
}

.insecable {
  white-space: nowrap;
}

.priorite {
  height: 38px;
  padding: 0 0.5rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border-strong);
  border-radius: var(--radius);
  cursor: pointer;
}

.priorite.critique,
.priorite.haute {
  color: var(--color-error);
  font-weight: 600;
}

.priorite.critique {
  background: var(--color-error-background);
}
</style>
