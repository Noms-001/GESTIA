<script setup lang="ts">
import {
  computed,
  nextTick,
  onBeforeUnmount,
  onMounted,
  reactive,
  ref,
  useTemplateRef,
  watch,
} from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import ChampRecherche from '@/components/ChampRecherche.vue'
import DialogueAction from '@/components/DialogueAction.vue'
import DialogueObjectif from '@/components/DialogueObjectif.vue'
import EditeurIndicateurs from '@/components/EditeurIndicateurs.vue'
import EditeurResultats from '@/components/EditeurResultats.vue'
import EditeurSousActivites from '@/components/EditeurSousActivites.vue'
import { activiteService } from '@/services/activiteService'
import { messageErreur } from '@/services/http'
import { useAuthStore } from '@/stores/auth'
import type {
  Activite,
  EnregistrementActivite,
  Indicateur,
  Numero,
  Objectif,
  ReferentielsActivite,
  Resultat,
  SousActivite,
} from '@/types/activite'
import {
  erreurResultats,
  erreurSousActivites,
  formaterDate,
  periode,
  resultatsRemplis,
  sousActivitesRemplies,
} from '@/utils/activite'

/** Sans activité, le formulaire en crée une nouvelle. */
const props = defineProps<{ activite?: Activite; referentiels: ReferentielsActivite }>()
const emit = defineEmits<{ enregistree: [activite: Activite, message: string] }>()

const auth = useAuthStore('pro')
const origine = props.activite

const formulaire = reactive({
  pta: origine?.pta ?? true,
  annee: origine?.annee ?? props.referentiels.annees[0]!,
  idService: origine?.service.id ?? props.referentiels.idServiceUtilisateur,
  idObjectif: origine?.objectif?.id ?? null,
  designation: origine?.designation ?? '',
  idType: origine?.type?.id ?? null,
  idSite: origine?.site?.id ?? null,
  idPriorite:
    origine?.priorite?.id ??
    props.referentiels.priorites.find((p) => p.code === 'NORMALE')?.id ??
    null,
  sousActivites: (origine?.sousActivites ?? []).map((s) => ({ ...s })) as SousActivite[],
  resultats: (origine?.resultats ?? []).map((r) => ({ ...r })) as Resultat[],
  indicateurs: [...(origine?.indicateurs ?? [])] as Indicateur[],
})

/** Une valeur devenue inactive reste proposée pour l'activité qui l'utilise déjà. */
function avecActuel<T extends { id: number }>(options: T[], actuel: T | null | undefined) {
  return actuel && !options.some((o) => o.id === actuel.id) ? [actuel, ...options] : options
}
const types = computed(() => avecActuel(props.referentiels.types, origine?.type))
const sites = computed(() => avecActuel(props.referentiels.sites, origine?.site))
const priorites = computed(() => avecActuel(props.referentiels.priorites, origine?.priorite))
const services = computed(() => avecActuel(props.referentiels.services, origine?.service))
const annees = computed(() =>
  origine && !props.referentiels.annees.includes(origine.annee)
    ? [origine.annee, ...props.referentiels.annees]
    : props.referentiels.annees,
)

const serviceImpose = computed(
  () =>
    props.referentiels.idServiceUtilisateur !== null ||
    !!origine?.sousActivites.length ||
    // Le service détermine les décideurs : il est figé pendant la validation.
    !!origine?.etapes.actuelle,
)
const nomService = computed(
  () => services.value.find((s) => s.id === formulaire.idService)?.nom ?? '–',
)

// --- Objectifs spécifiques du département et de l'année ---
const objectifs = ref<Objectif[]>([])
const creationObjectif = ref<string | null>(null)
const champObjectif = useTemplateRef('champObjectif')

async function chargerObjectifs() {
  const { idService, annee } = formulaire
  if (idService === null) {
    objectifs.value = []
    return
  }
  try {
    const liste = await activiteService.listerObjectifs(idService, annee)
    // Réponse dépassée : le service ou l'année a changé depuis.
    if (idService !== formulaire.idService || annee !== formulaire.annee) return
    objectifs.value = liste
    if (!liste.some((o) => o.id === formulaire.idObjectif)) formulaire.idObjectif = null
  } catch (e) {
    erreur.value = messageErreur(e)
  }
}
watch(() => [formulaire.idService, formulaire.annee], chargerObjectifs)

function apresCreationObjectif(objectif: Objectif) {
  objectifs.value.push(objectif)
  formulaire.idObjectif = objectif.id
}

async function fermerCreationObjectif() {
  creationObjectif.value = null
  await nextTick()
  if (formulaire.idObjectif !== null) focus('activite-designation')
  else champObjectif.value?.focus()
}

// --- Code et référence proposés ---
const numero = ref<Numero | null>(null)

async function proposerNumero() {
  const { pta, annee, idService } = formulaire
  const idObjectif = pta ? formulaire.idObjectif : null
  if (
    origine &&
    pta === origine.pta &&
    annee === origine.annee &&
    idService === origine.service.id &&
    idObjectif === (origine.objectif?.id ?? null)
  ) {
    numero.value = origine
    return
  }
  numero.value = null
  if (idService === null || (pta && idObjectif === null)) return
  try {
    const propose = await activiteService.prochainNumero(idService, annee, idObjectif)
    const inchange =
      pta === formulaire.pta &&
      annee === formulaire.annee &&
      idService === formulaire.idService &&
      idObjectif === (pta ? formulaire.idObjectif : null)
    if (inchange) numero.value = propose
  } catch {
    // Simple proposition : le code est attribué à l'enregistrement.
  }
}
watch(
  () => [formulaire.pta, formulaire.annee, formulaire.idService, formulaire.idObjectif],
  proposerNumero,
)

const dates = computed(() => periode(formulaire.sousActivites))

// --- Contrôles ---
const chargement = ref(false)
const erreur = ref('')
const erreurs = reactive<Record<string, string>>({})
const bandeau = useTemplateRef<HTMLElement>('bandeau')

function focus(id: string) {
  document.getElementById(id)?.focus()
}

/** Dans l'ordre du formulaire : le curseur va sur la première erreur. */
function controler() {
  const { sousActivites, resultats } = formulaire
  const controles: [string, string | false | null][] = [
    ['activite-service', formulaire.idService === null && 'Choisissez un service.'],
    [
      'activite-objectif',
      formulaire.pta && formulaire.idObjectif === null && 'Choisissez un objectif spécifique.',
    ],
    ['activite-designation', !formulaire.designation.trim() && 'Renseignez la désignation.'],
    ['activite-type', formulaire.idType === null && "Choisissez un type d'activité."],
    ['ajouter-sous-activite', erreurSousActivites(sousActivites)],
    ['nouveau-resultat', erreurResultats(resultats)],
  ]
  for (const [champ, message] of controles) erreurs[champ] = message || ''
  const premiere = controles.find(([, message]) => message)
  if (premiere) focus(premiere[0])
  return !premiere
}

// Une erreur affichée disparaît dès que le champ est corrigé.
watch(formulaire, () => {
  if (formulaire.idService !== null) erreurs['activite-service'] = ''
  if (!formulaire.pta || formulaire.idObjectif !== null) erreurs['activite-objectif'] = ''
  if (formulaire.designation.trim()) erreurs['activite-designation'] = ''
  if (formulaire.idType !== null) erreurs['activite-type'] = ''
  if (!erreurSousActivites(formulaire.sousActivites)) erreurs['ajouter-sous-activite'] = ''
  if (!erreurResultats(formulaire.resultats)) erreurs['nouveau-resultat'] = ''
})

// --- Enregistrement ---
function contenu(): EnregistrementActivite {
  const { indicateurs, ...champs } = formulaire
  return {
    ...champs,
    idObjectif: formulaire.pta ? formulaire.idObjectif : null,
    sousActivites: sousActivitesRemplies(formulaire.sousActivites),
    resultats: resultatsRemplis(formulaire.resultats),
    idsIndicateurs: indicateurs.map((i) => i.id),
  }
}

let dernierEnregistrement = JSON.stringify(contenu())
const derniereCreee = ref<Activite | null>(null)

const confirmation = ref(false)

async function enregistrer(continuer = false) {
  if (chargement.value || confirmation.value) return
  // Un résultat en cours de frappe est ajouté quand son champ perd le focus.
  if (document.activeElement instanceof HTMLElement) document.activeElement.blur()
  await nextTick()
  erreur.value = ''
  derniereCreee.value = null
  if (!controler()) return
  if (origine) {
    confirmation.value = true
    return
  }

  chargement.value = true
  try {
    await envoyer(continuer)
  } catch (e) {
    erreur.value = messageErreur(e)
    await nextTick()
    bandeau.value?.scrollIntoView({ block: 'center' })
  } finally {
    chargement.value = false
  }
}

async function envoyer(continuer = false) {
  const codePropose = numero.value?.code
  const enregistree = origine
    ? await activiteService.modifier(origine.id, contenu())
    : await activiteService.creer(contenu())
  if (continuer) {
    await recommencer(enregistree)
    return
  }
  dernierEnregistrement = JSON.stringify(contenu())
  emit(
    'enregistree',
    enregistree,
    codePropose && codePropose !== enregistree.code
      ? `Activité enregistrée sous le code ${enregistree.code} : ${codePropose} venait d'être utilisé.`
      : `Activité ${enregistree.code} enregistrée.`,
  )
}

/** Garde le contexte (plan, année, service, objectif, type, site, priorité) pour l'activité suivante. */
async function recommencer(creee: Activite) {
  formulaire.designation = ''
  formulaire.sousActivites = []
  formulaire.resultats = []
  formulaire.indicateurs = []
  dernierEnregistrement = JSON.stringify(contenu())
  derniereCreee.value = creee
  await proposerNumero()
  await nextTick()
  focus('activite-designation')
  window.scrollTo({ top: 0 })
}

// --- Clavier et sortie de la page ---
function raccourcis(evenement: KeyboardEvent) {
  if (!evenement.ctrlKey && !evenement.metaKey) return
  const enregistrement = evenement.key.toLowerCase() === 's'
  const suite = evenement.key === 'Enter' && !origine
  if (!enregistrement && !suite) return
  evenement.preventDefault()
  if (!document.querySelector('dialog[open]')) void enregistrer(suite)
}

/** Entrée dans un champ ne doit pas enregistrer un formulaire à moitié rempli. */
function bloquerEntree(evenement: KeyboardEvent) {
  if (evenement.target instanceof HTMLInputElement) evenement.preventDefault()
}

const estModifie = () => JSON.stringify(contenu()) !== dernierEnregistrement

function avantFermeture(evenement: BeforeUnloadEvent) {
  if (estModifie()) evenement.preventDefault()
}

onBeforeRouteLeave(
  () =>
    !auth.estConnecte ||
    !estModifie() ||
    window.confirm('Quitter sans enregistrer ? Les informations saisies seront perdues.'),
)

onMounted(async () => {
  window.addEventListener('keydown', raccourcis)
  window.addEventListener('beforeunload', avantFermeture)
  void proposerNumero()
  await chargerObjectifs()
  if (origine) focus('activite-designation')
  else if (!serviceImpose.value) focus('activite-service')
  else champObjectif.value?.focus()
})
onBeforeUnmount(() => {
  window.removeEventListener('keydown', raccourcis)
  window.removeEventListener('beforeunload', avantFermeture)
})
</script>

<template>
  <form
    class="activite"
    novalidate
    :aria-busy="chargement"
    @submit.prevent="enregistrer()"
    @keydown.enter="bloquerEntree"
  >
    <p v-if="erreur" ref="bandeau" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="derniereCreee" class="message-succes" role="status">
      Activité
      <RouterLink :to="{ name: 'pro-activite', params: { id: derniereCreee.id } }">
        {{ derniereCreee.code }}
      </RouterLink>
      enregistrée. Vous pouvez saisir la suivante.
    </p>

    <dl class="resume" aria-live="polite">
      <div>
        <dt>Code</dt>
        <dd>{{ numero?.code ?? '–' }}</dd>
      </div>
      <div v-if="formulaire.pta">
        <dt>Référence</dt>
        <dd>{{ numero?.reference ?? '–' }}</dd>
      </div>
      <div>
        <dt>Dates prévues</dt>
        <dd>{{ formaterDate(dates.debut) }} → {{ formaterDate(dates.fin) }}</dd>
      </div>
      <div>
        <dt>Statut</dt>
        <dd>{{ origine?.statut.libelle ?? 'Brouillon' }}</dd>
      </div>
    </dl>

    <section class="carte" aria-labelledby="titre-informations">
      <h2 id="titre-informations">Informations générales</h2>
      <div class="grille">
        <fieldset class="choix">
          <legend>Plan de travail annuel *</legend>
          <label>
            <input v-model="formulaire.pta" type="radio" name="pta" :value="true" />
            PTA
          </label>
          <label>
            <input v-model="formulaire.pta" type="radio" name="pta" :value="false" />
            Hors PTA
          </label>
        </fieldset>
        <div class="champ">
          <label for="activite-annee">Année *</label>
          <select id="activite-annee" v-model="formulaire.annee">
            <option v-for="annee in annees" :key="annee" :value="annee">{{ annee }}</option>
          </select>
        </div>
        <div class="champ">
          <template v-if="serviceImpose">
            <span class="libelle">Service</span>
            <p class="valeur">{{ nomService }}</p>
          </template>
          <template v-else>
            <label for="activite-service">Service *</label>
            <select
              id="activite-service"
              v-model="formulaire.idService"
              :aria-invalid="!!erreurs['activite-service']"
              aria-describedby="erreur-service"
            >
              <option :value="null" disabled>Choisir un service</option>
              <option v-for="service in services" :key="service.id" :value="service.id">
                {{ service.nom }}
              </option>
            </select>
            <p v-if="erreurs['activite-service']" id="erreur-service" class="erreur-champ">
              {{ erreurs['activite-service'] }}
            </p>
          </template>
        </div>

        <div v-if="formulaire.pta" class="champ ligne">
          <label for="activite-objectif">Objectif spécifique *</label>
          <div class="avec-bouton">
            <ChampRecherche
              id="activite-objectif"
              ref="champObjectif"
              v-model="formulaire.idObjectif"
              :options="objectifs"
              :disabled="formulaire.idService === null"
              :placeholder="
                formulaire.idService === null
                  ? 'Choisissez d\'abord un service'
                  : 'Rechercher par code ou désignation'
              "
              :invalide="!!erreurs['activite-objectif']"
              decrit-par="erreur-objectif"
              libelle-ajout="l'objectif"
              @ajouter="creationObjectif = $event"
            />
            <button
              type="button"
              class="secondaire"
              :disabled="formulaire.idService === null"
              @click="creationObjectif = ''"
            >
              + Nouveau
            </button>
          </div>
          <p v-if="erreurs['activite-objectif']" id="erreur-objectif" class="erreur-champ">
            {{ erreurs['activite-objectif'] }}
          </p>
        </div>

        <div class="champ ligne">
          <label for="activite-designation">Désignation *</label>
          <input
            id="activite-designation"
            v-model="formulaire.designation"
            maxlength="255"
            autocomplete="off"
            :aria-invalid="!!erreurs['activite-designation']"
            aria-describedby="erreur-designation"
          />
          <p v-if="erreurs['activite-designation']" id="erreur-designation" class="erreur-champ">
            {{ erreurs['activite-designation'] }}
          </p>
        </div>
        <div class="champ">
          <label for="activite-type">Type d'activité *</label>
          <select
            id="activite-type"
            v-model="formulaire.idType"
            :aria-invalid="!!erreurs['activite-type']"
            aria-describedby="erreur-type"
          >
            <option :value="null" disabled>Choisir un type</option>
            <option v-for="type in types" :key="type.id" :value="type.id">{{ type.nom }}</option>
          </select>
          <p v-if="erreurs['activite-type']" id="erreur-type" class="erreur-champ">
            {{ erreurs['activite-type'] }}
          </p>
        </div>
        <div class="champ">
          <label for="activite-site">Site</label>
          <select id="activite-site" v-model="formulaire.idSite">
            <option :value="null">Aucun</option>
            <option v-for="site in sites" :key="site.id" :value="site.id">{{ site.nom }}</option>
          </select>
        </div>
        <div class="champ">
          <label for="activite-priorite">Priorité *</label>
          <select id="activite-priorite" v-model="formulaire.idPriorite">
            <option v-for="priorite in priorites" :key="priorite.id" :value="priorite.id">
              {{ priorite.nom }}
            </option>
          </select>
        </div>
      </div>
    </section>

    <section class="carte" aria-labelledby="titre-sous-activites">
      <h2 id="titre-sous-activites">Sous-activités</h2>
      <p>
        Elles déterminent les dates prévues de l'activité. Entrée sur la date de fin ajoute une
        ligne.
      </p>
      <EditeurSousActivites
        v-model="formulaire.sousActivites"
        :code-activite="origine ? undefined : numero?.code"
        decrit-par="erreur-sous-activites"
      />
      <p
        v-if="erreurs['ajouter-sous-activite']"
        id="erreur-sous-activites"
        class="erreur-champ"
        role="alert"
      >
        {{ erreurs['ajouter-sous-activite'] }}
      </p>
    </section>

    <div class="deux-colonnes">
      <section class="carte" aria-labelledby="titre-resultats">
        <h2 id="titre-resultats">Résultats intermédiaires</h2>
        <EditeurResultats v-model="formulaire.resultats" />
        <p v-if="erreurs['nouveau-resultat']" class="erreur-champ" role="alert">
          {{ erreurs['nouveau-resultat'] }}
        </p>
      </section>
      <section class="carte" aria-labelledby="titre-indicateurs">
        <h2 id="titre-indicateurs">Indicateurs</h2>
        <EditeurIndicateurs v-model="formulaire.indicateurs" />
      </section>
    </div>

    <div class="actions">
      <span class="aide">
        Ctrl+S : enregistrer<template v-if="!origine">
          · Ctrl+Entrée : enregistrer et créer une autre</template
        >
      </span>
      <button
        v-if="!origine"
        type="button"
        class="secondaire"
        :disabled="chargement"
        @click="enregistrer(true)"
      >
        Enregistrer et créer une autre
      </button>
      <button type="submit" class="valider" :disabled="chargement">
        {{
          chargement
            ? 'Enregistrement…'
            : origine
              ? 'Enregistrer les modifications'
              : 'Enregistrer comme brouillon'
        }}
      </button>
    </div>

    <DialogueAction
      v-if="origine && confirmation"
      titre="Enregistrer les modifications ?"
      action="Enregistrer"
      :enregistrer="envoyer"
      @fermer="confirmation = false"
    >
      <p>
        <strong>{{ origine.code }}</strong> – {{ formulaire.designation }}
      </p>
      <p v-if="numero && numero.code !== origine.code">
        Son code deviendra <strong>{{ numero.code }}</strong>.
      </p>
    </DialogueAction>

    <DialogueObjectif
      v-if="creationObjectif !== null && formulaire.idService !== null"
      :id-service="formulaire.idService"
      :annee="formulaire.annee"
      :texte="creationObjectif"
      @cree="apresCreationObjectif"
      @fermer="fermerCreationObjectif"
    />
  </form>
</template>

<style scoped>
.activite {
  display: flex;
  flex-direction: column;
  gap: 1.25rem;
}

.resume {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem 2.5rem;
  padding: 0.75rem 1.25rem;
  color: #fff;
  background: var(--color-primary);
  border-radius: var(--radius);
}

.resume dd {
  margin: 0;
  font-weight: 600;
}

.grille {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 1rem;
}

.grille > * {
  min-width: 0;
}

.grille > .ligne {
  grid-column: 1 / -1;
}

.libelle {
  font-weight: 600;
}

.valeur {
  display: flex;
  align-items: center;
  min-height: 46px;
}

.avec-bouton {
  display: flex;
  gap: 0.5rem;
}

.deux-colonnes {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
  gap: 1.25rem;
  align-items: start;
}

.actions {
  position: sticky;
  z-index: 5;
  bottom: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: flex-end;
  gap: 0.75rem;
  padding: 0.75rem 0;
  background: var(--color-background);
  border-top: 1px solid var(--color-border);
}

.aide {
  margin-right: auto;
}

/* Le champ au clavier ne doit pas être caché par la barre d'actions. */
.activite :deep(:is(input, select, button)) {
  scroll-margin-bottom: 90px;
}

@media (max-width: 800px) {
  .grille > * {
    grid-column: 1 / -1;
  }

  /* Petit écran : la barre fixe masquerait le formulaire. */
  .actions {
    position: static;
  }

  .aide {
    display: none;
  }
}
</style>
