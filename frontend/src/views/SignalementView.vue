<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { signalementService } from '@/services/signalementService'
import { messageErreur } from '@/services/http'
import type {
  ActiviteSignalement,
  Signalement,
  SignalementExistant,
  TypeSignalement,
} from '@/types/signalement'

const TYPES: { code: TypeSignalement; libelle: string }[] = [
  { code: 'INCIDENT', libelle: 'Incident' },
  { code: 'RISQUE', libelle: 'Risque' },
  { code: 'AUTRE', libelle: 'Autre' },
]

// 1 seul caractère suffit pour déclencher la recherche
const SEUIL_RECHERCHE = 1
// Hauteur max estimée du menu (16rem + marges) pour décider du flip-up
const HAUTEUR_SUGGESTIONS = 280

const route = useRoute()
const type = ref<TypeSignalement>('INCIDENT')
const code = ref('')
const designation = ref('')
const description = ref('')
const signalementChoisi = ref<SignalementExistant | null>(null)
const signalementSuggestions = ref<SignalementExistant[]>([])
const indexActifSignalement = ref(-1)

const activiteSaisie = ref('')
const activiteChoisie = ref<ActiviteSignalement | null>(null)
const suggestions = ref<ActiviteSignalement[]>([])
const indexActifActivite = ref(-1)

const rechercheSignalementsEnCours = ref(false)
const rechercheActivitesEnCours = ref(false)
const enregistrement = ref(false)
const chargementCode = ref(false)
const erreur = ref('')
const succes = ref('')
const signalementEnregistre = ref<Signalement | null>(null)

const inputSignalementRef = ref<HTMLInputElement | null>(null)
const inputActiviteRef = ref<HTMLInputElement | null>(null)
const dropdownSignalementAuDessus = ref(false)
const dropdownActiviteAuDessus = ref(false)

let compteurRecherche = 0
let compteurSignalement = 0
let compteurCode = 0
let timerBlurSignalement: number | undefined
let timerBlurActivite: number | undefined

const codeAffiche = computed(() => signalementChoisi.value?.code ?? code.value)
const typeExistantHorsListe = computed(() => {
  const typeExistant = signalementChoisi.value?.type
  return typeExistant && !TYPES.some((choix) => choix.code === typeExistant) ? typeExistant : null
})
const typeAffiche = computed({
  get: () => signalementChoisi.value?.type ?? type.value,
  set: (valeur: string) => {
    const choix = TYPES.find((option) => option.code === valeur)
    if (choix) type.value = choix.code
  },
})

/* ---------- Positionnement du menu (flip-up) ---------- */

function verifierPosition(el: HTMLInputElement | null, cible: { value: boolean }) {
  if (!el) return
  const rect = el.getBoundingClientRect()
  const espaceBas = window.innerHeight - rect.bottom - 8
  const espaceHaut = rect.top - 8
  // Si pas assez de place en bas ET qu'il y en a plus en haut → flip
  cible.value = espaceBas < HAUTEUR_SUGGESTIONS && espaceHaut > espaceBas
}

function verifierPositionSignalement() {
  verifierPosition(inputSignalementRef.value, dropdownSignalementAuDessus)
}
function verifierPositionActivite() {
  verifierPosition(inputActiviteRef.value, dropdownActiviteAuDessus)
}

/* ---------- Scroll de l'option active ---------- */

function scrollVersActif(id: string) {
  requestAnimationFrame(() => {
    document.getElementById(id)?.scrollIntoView({ block: 'nearest' })
  })
}

/* ---------- Navigation clavier ---------- */

function onKeydownSignalement(e: KeyboardEvent) {
  if (!signalementSuggestions.value.length) return
  const n = signalementSuggestions.value.length

  if (e.key === 'ArrowDown') {
    e.preventDefault()
    indexActifSignalement.value = (indexActifSignalement.value + 1) % n
    scrollVersActif(`signalement-option-${indexActifSignalement.value}`)
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    indexActifSignalement.value = indexActifSignalement.value <= 0 ? n - 1 : indexActifSignalement.value - 1
    scrollVersActif(`signalement-option-${indexActifSignalement.value}`)
  } else if (e.key === 'Enter' && indexActifSignalement.value >= 0) {
    e.preventDefault()
    const choix = signalementSuggestions.value[indexActifSignalement.value]
    if (choix) choisirSignalement(choix)
  } else if (e.key === 'Escape') {
    e.preventDefault()
    signalementSuggestions.value = []
    indexActifSignalement.value = -1
  }
}

function onKeydownActivite(e: KeyboardEvent) {
  if (!suggestions.value.length) return
  const n = suggestions.value.length

  if (e.key === 'ArrowDown') {
    e.preventDefault()
    indexActifActivite.value = (indexActifActivite.value + 1) % n
    scrollVersActif(`activite-option-${indexActifActivite.value}`)
  } else if (e.key === 'ArrowUp') {
    e.preventDefault()
    indexActifActivite.value = indexActifActivite.value <= 0 ? n - 1 : indexActifActivite.value - 1
    scrollVersActif(`activite-option-${indexActifActivite.value}`)
  } else if (e.key === 'Enter' && indexActifActivite.value >= 0) {
    e.preventDefault()
    const choix = suggestions.value[indexActifActivite.value]
    if (choix) choisirActivite(choix)
  } else if (e.key === 'Escape') {
    e.preventDefault()
    suggestions.value = []
    indexActifActivite.value = -1
  }
}

/* ---------- Focus / blur ---------- */

function onFocusSignalement() {
  window.clearTimeout(timerBlurSignalement)
  verifierPositionSignalement()
  if (designation.value.trim().length >= SEUIL_RECHERCHE && !signalementChoisi.value) {
    void rechercherSignalements()
  }
}

function onFocusActivite() {
  window.clearTimeout(timerBlurActivite)
  verifierPositionActivite()
  if (activiteSaisie.value.trim().length >= SEUIL_RECHERCHE && !activiteChoisie.value) {
    void rechercherActivites()
  }
}

function onBlurSignalement() {
  // Délai : laisse le temps au clic sur une suggestion (mousedown.prevent bloque déjà le blur)
  window.clearTimeout(timerBlurSignalement)
  timerBlurSignalement = window.setTimeout(() => {
    signalementSuggestions.value = []
    indexActifSignalement.value = -1
  }, 150)
}

function onBlurActivite() {
  window.clearTimeout(timerBlurActivite)
  timerBlurActivite = window.setTimeout(() => {
    suggestions.value = []
    indexActifActivite.value = -1
  }, 150)
}

/* ---------- Chargements / recherches ---------- */

async function chargerCode() {
  if (signalementChoisi.value) return
  const demande = ++compteurCode
  const typeDemande = type.value
  chargementCode.value = true
  erreur.value = ''
  try {
    const proposition = await signalementService.prochainCode(typeDemande)
    if (demande === compteurCode) code.value = proposition.code
  } catch (e) {
    if (demande === compteurCode) {
      erreur.value = messageErreur(e)
      code.value = ''
    }
  } finally {
    if (demande === compteurCode) chargementCode.value = false
  }
}

async function rechercherSignalements() {
  const numeroRecherche = ++compteurSignalement
  const terme = designation.value.trim()
  indexActifSignalement.value = -1

  if (terme.length < SEUIL_RECHERCHE) {
    signalementSuggestions.value = []
    rechercheSignalementsEnCours.value = false
    return
  }

  rechercheSignalementsEnCours.value = true
  try {
    const resultat = await signalementService.rechercherExistants(terme)
    if (numeroRecherche === compteurSignalement) {
      signalementSuggestions.value = resultat.signalements
    }
  } catch (e) {
    if (numeroRecherche === compteurSignalement) erreur.value = messageErreur(e)
  } finally {
    if (numeroRecherche === compteurSignalement) rechercheSignalementsEnCours.value = false
  }
}

async function rechercherActivites() {
  const numeroRecherche = ++compteurRecherche
  const terme = activiteSaisie.value.trim()
  indexActifActivite.value = -1
  activiteChoisie.value = null

  if (terme.length < SEUIL_RECHERCHE) {
    suggestions.value = []
    rechercheActivitesEnCours.value = false
    return
  }

  rechercheActivitesEnCours.value = true
  try {
    const resultat = await signalementService.rechercherActivites(terme)
    if (numeroRecherche === compteurRecherche) suggestions.value = resultat.activites
  } catch (e) {
    if (numeroRecherche === compteurRecherche) erreur.value = messageErreur(e)
  } finally {
    if (numeroRecherche === compteurRecherche) rechercheActivitesEnCours.value = false
  }
}

/* ---------- Sélections ---------- */

function choisirActivite(activite: ActiviteSignalement) {
  compteurRecherche += 1 // invalide les recherches en vol
  activiteChoisie.value = activite
  activiteSaisie.value = `${activite.code} — ${activite.designation}`
  suggestions.value = []
  indexActifActivite.value = -1
  rechercheActivitesEnCours.value = false
}

function choisirSignalement(signalement: SignalementExistant) {
  compteurSignalement += 1
  signalementChoisi.value = signalement
  designation.value = signalement.designation
  signalementSuggestions.value = []
  indexActifSignalement.value = -1
  rechercheSignalementsEnCours.value = false
}

async function preselectionnerActivite() {
  const id = Number(route.query.idActivite)
  if (!Number.isInteger(id) || id <= 0) return
  try {
    choisirActivite(await signalementService.consulterActivite(id))
  } catch (e) {
    erreur.value = messageErreur(e)
  }
}

async function enregistrer() {
  if (!activiteChoisie.value) {
    erreur.value = 'Sélectionnez une activité.'
    return
  }
  if (!signalementChoisi.value && !designation.value.trim()) {
    erreur.value = 'Indiquez la désignation du signalement.'
    return
  }
  enregistrement.value = true
  erreur.value = ''
  succes.value = ''
  try {
    if (signalementChoisi.value) {
      signalementEnregistre.value = await signalementService.lierExistant(
        signalementChoisi.value.id,
        activiteChoisie.value.id,
        description.value.trim(),
      )
      succes.value = `Le signalement ${signalementEnregistre.value.code} a été lié à l'activité.`
      signalementChoisi.value = null
      designation.value = ''
      description.value = ''
      signalementSuggestions.value = []
    } else {
      signalementEnregistre.value = await signalementService.declarer({
        type: type.value,
        designation: designation.value.trim(),
        description: description.value.trim() || undefined,
        idActivite: activiteChoisie.value.id,
      })
      succes.value = `Le signalement ${signalementEnregistre.value.code} a été déclaré.`
      designation.value = ''
      description.value = ''
      await chargerCode()
    }
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    enregistrement.value = false
  }
}

watch(type, () => void chargerCode())
watch(signalementChoisi, (selection) => {
  if (!selection) void chargerCode()
})
watch(designation, (valeur) => {
  if (signalementChoisi.value && valeur !== signalementChoisi.value.designation) {
    signalementChoisi.value = null
  }
  if (!signalementChoisi.value) void rechercherSignalements()
})
watch(activiteSaisie, (valeur) => {
  if (
    activiteChoisie.value &&
    valeur !== `${activiteChoisie.value.code} — ${activiteChoisie.value.designation}`
  ) {
    activiteChoisie.value = null
  }
  if (!activiteChoisie.value) void rechercherActivites()
})

onMounted(async () => {
  void chargerCode()
  await preselectionnerActivite()
})
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Ajouter un signalement à une activité</h1>
    <p>
      Choisissez un type, puis sélectionnez un signalement existant ou saisissez une nouvelle
      désignation.
    </p>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>
    <p v-if="signalementEnregistre">
      Signalement <strong>{{ signalementEnregistre.code }}</strong> associé à
      <RouterLink :to="{ name: 'pro-activite', params: { id: signalementEnregistre.idActivite } }">
        {{ signalementEnregistre.codeActivite }} — {{ signalementEnregistre.designationActivite }}
      </RouterLink>
    </p>

    <form class="formulaire" @submit.prevent="enregistrer">
      <label class="champ">
        Type de signalement
        <select v-model="typeAffiche" :disabled="!!signalementChoisi" required>
          <option v-if="typeExistantHorsListe" :value="typeExistantHorsListe">
            {{ typeExistantHorsListe }}
          </option>
          <option v-for="choix in TYPES" :key="choix.code" :value="choix.code">
            {{ choix.libelle }}
          </option>
        </select>
      </label>

      <label class="champ">
        Code du signalement
        <input :value="chargementCode && !signalementChoisi ? 'Chargement…' : codeAffiche" readonly />
      </label>

      <!-- ================= Désignation ================= -->
      <div class="champ zone-autocomplete">
        <label for="signalement-designation">Désignation du signalement</label>
        <input
          id="signalement-designation"
          ref="inputSignalementRef"
          v-model="designation"
          type="search"
          maxlength="255"
          autocomplete="off"
          placeholder="Saisir pour rechercher ou créer"
          required
          role="combobox"
          aria-autocomplete="list"
          aria-controls="signalement-suggestions"
          :aria-expanded="signalementSuggestions.length > 0"
          :aria-activedescendant="
            indexActifSignalement >= 0 ? `signalement-option-${indexActifSignalement}` : undefined
          "
          @keydown="onKeydownSignalement"
          @focus="onFocusSignalement"
          @input="verifierPositionSignalement"
          @blur="onBlurSignalement"
        />
        <ul
          v-if="signalementSuggestions.length"
          id="signalement-suggestions"
          class="suggestions"
          :class="{ 'suggestions--au-dessus': dropdownSignalementAuDessus }"
          role="listbox"
        >
          <li
            v-for="(signalement, index) in signalementSuggestions"
            :key="signalement.id"
            role="presentation"
          >
            <button
              :id="`signalement-option-${index}`"
              type="button"
              role="option"
              tabindex="-1"
              :aria-selected="index === indexActifSignalement"
              :class="{ actif: index === indexActifSignalement }"
              @mousedown.prevent
              @click="choisirSignalement(signalement)"
            >
              {{ signalement.designation }}
              <small>{{ signalement.code }} · {{ signalement.type }}</small>
            </button>
          </li>
        </ul>
        <small v-else-if="rechercheSignalementsEnCours">Recherche des signalements…</small>
        <small v-else-if="designation.trim().length >= SEUIL_RECHERCHE && !signalementChoisi">
          Aucun signalement correspondant : une nouvelle entrée sera créée avec ce code.
        </small>
        <small v-if="signalementChoisi" class="selection">
          Signalement existant sélectionné : {{ signalementChoisi.code }}.
        </small>
      </div>

      <label class="champ">
        Description du signalement (facultative)
        <textarea v-model="description" rows="4" />
      </label>

      <!-- ================= Activité ================= -->
      <div class="champ zone-autocomplete">
        <label for="activite-signalement">Activité concernée</label>
        <input
          id="activite-signalement"
          ref="inputActiviteRef"
          v-model="activiteSaisie"
          type="search"
          autocomplete="off"
          placeholder="Rechercher par code ou désignation"
          required
          role="combobox"
          aria-autocomplete="list"
          aria-controls="activite-suggestions"
          :aria-expanded="suggestions.length > 0"
          :aria-activedescendant="
            indexActifActivite >= 0 ? `activite-option-${indexActifActivite}` : undefined
          "
          @keydown="onKeydownActivite"
          @focus="onFocusActivite"
          @input="verifierPositionActivite"
          @blur="onBlurActivite"
        />
        <ul
          v-if="suggestions.length"
          id="activite-suggestions"
          class="suggestions"
          :class="{ 'suggestions--au-dessus': dropdownActiviteAuDessus }"
          role="listbox"
        >
          <li
            v-for="(activite, index) in suggestions"
            :key="activite.id"
            role="presentation"
          >
            <button
              :id="`activite-option-${index}`"
              type="button"
              role="option"
              tabindex="-1"
              :aria-selected="index === indexActifActivite"
              :class="{ actif: index === indexActifActivite }"
              @mousedown.prevent
              @click="choisirActivite(activite)"
            >
              <strong>{{ activite.code }}</strong> — {{ activite.designation }}
            </button>
          </li>
        </ul>
        <small v-else-if="rechercheActivitesEnCours">Recherche des activités…</small>
        <small v-else-if="activiteSaisie.trim().length >= SEUIL_RECHERCHE && !activiteChoisie">
          Aucune activité trouvée. Choisissez une activité proposée.
        </small>
        <small v-if="activiteChoisie" class="selection">
          Activité sélectionnée : {{ activiteChoisie.code }} — {{ activiteChoisie.designation }}
        </small>
      </div>

      <button
        type="submit"
        class="valider"
        :disabled="enregistrement || (!signalementChoisi && (chargementCode || !code))"
      >
        {{
          enregistrement
            ? 'Enregistrement…'
            : signalementChoisi
              ? 'Lier le signalement à l’activité'
              : 'Déclarer le signalement'
        }}
      </button>
    </form>
  </EspaceLayout>
</template>

<style scoped>
.formulaire {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  max-width: 700px;
}

.champ {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
}

.champ input,
.champ select {
  width: 100%;
}

.zone-autocomplete {
  position: relative;
}

.suggestions {
  position: absolute;
  z-index: 2;
  top: 100%;
  right: 0;
  left: 0;
  max-height: 16rem;
  overflow: auto;
  margin: 0;
  padding: 0.25rem;
  list-style: none;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
  box-shadow: 0 0.5rem 1rem rgb(0 0 0 / 12%);
}

/* Flip-up : positionné au-dessus de l'input */
.suggestions--au-dessus {
  top: auto;
  bottom: 100%;
}

.suggestions button {
  width: 100%;
  padding: 0.6rem;
  text-align: left;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.suggestions button:hover,
.suggestions button:focus-visible,
.suggestions button.actif {
  background: var(--color-background);
}

.selection {
  color: var(--color-primary);
}
</style>