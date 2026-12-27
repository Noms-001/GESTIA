<script setup lang="ts">
import { onMounted, ref, watch } from 'vue'
import EspaceLayout from '@/components/EspaceLayout.vue'
import { messageErreur } from '@/services/http'
import { planActionService } from '@/services/planActionService'
import type { SignalementExistant } from '@/types/signalement'

const code = ref('')
const designation = ref('')
const dateDebutPrevue = ref('')
const dateFinPrevue = ref('')
const rechercheOrigine = ref('')
const origines = ref<SignalementExistant[]>([])
const suggestions = ref<SignalementExistant[]>([])
const rechercheEnCours = ref(false)
const enregistrement = ref(false)
const erreur = ref('')
const succes = ref('')
let compteurRecherche = 0

async function rechercherOrigines() {
  const demande = ++compteurRecherche
  const terme = rechercheOrigine.value.trim()
  if (terme.length < 2) {
    suggestions.value = []
    rechercheEnCours.value = false
    return
  }

  rechercheEnCours.value = true
  try {
    const resultat = await planActionService.rechercherOrigines(terme)
    if (demande === compteurRecherche) {
      const dejaAjoutees = new Set(origines.value.map((origine) => origine.id))
      suggestions.value = resultat.signalements.filter((origine) => !dejaAjoutees.has(origine.id))
    }
  } catch (e) {
    if (demande === compteurRecherche) erreur.value = messageErreur(e)
  } finally {
    if (demande === compteurRecherche) rechercheEnCours.value = false
  }
}

async function chargerCode() {
  erreur.value = ''
  try {
    code.value = (await planActionService.prochainCode()).code
  } catch (e) {
    erreur.value = messageErreur(e)
    code.value = ''
  }
}

function ajouterOrigine(origine: SignalementExistant) {
  if (!origines.value.some((selectionnee) => selectionnee.id === origine.id)) {
    origines.value.push(origine)
  }
  compteurRecherche += 1
  rechercheOrigine.value = ''
  suggestions.value = []
  rechercheEnCours.value = false
}

function retirerOrigine(id: number) {
  origines.value = origines.value.filter((origine) => origine.id !== id)
}

async function enregistrer() {
  if (!origines.value.length) {
    erreur.value = 'Ajoutez au moins une origine au plan d’action.'
    return
  }
  enregistrement.value = true
  erreur.value = ''
  succes.value = ''
  try {
    const cree = await planActionService.creer({
      designation: designation.value.trim(),
      dateDebutPrevue: dateDebutPrevue.value,
      dateFinPrevue: dateFinPrevue.value,
      idsOrigines: origines.value.map((origine) => origine.id),
    })
    succes.value = `Le plan d’action ${cree.code} a été créé avec ${cree.idsOrigines.length} origine(s).`
    code.value = ''
    designation.value = ''
    dateDebutPrevue.value = ''
    dateFinPrevue.value = ''
    origines.value = []
    suggestions.value = []
    await chargerCode()
  } catch (e) {
    erreur.value = messageErreur(e)
  } finally {
    enregistrement.value = false
  }
}

watch(rechercheOrigine, () => void rechercherOrigines())
onMounted(() => void chargerCode())
</script>

<template>
  <EspaceLayout espace="pro">
    <h1>Créer un plan d’action</h1>
    <p>Renseignez le plan et rattachez-y une ou plusieurs origines existantes.</p>

    <p v-if="erreur" class="message-erreur" role="alert">{{ erreur }}</p>
    <p v-if="succes" class="message-succes" role="status">{{ succes }}</p>

    <form class="formulaire" @submit.prevent="enregistrer">
      <label class="champ">
        Code proposé
        <input :value="code || 'Chargement…'" type="text" readonly />
      </label>

      <label class="champ">
        Désignation
        <input v-model="designation" type="text" maxlength="255" required />
      </label>

      <div class="dates">
        <label class="champ">
          Date de début prévue
          <input v-model="dateDebutPrevue" type="date" required />
        </label>
        <label class="champ">
          Date de fin prévue
          <input
            v-model="dateFinPrevue"
            type="date"
            :min="dateDebutPrevue || undefined"
            required
          />
        </label>
      </div>

      <div class="champ zone-autocomplete">
        <label for="recherche-origine">Ajouter des origines</label>
        <input
          id="recherche-origine"
          v-model="rechercheOrigine"
          type="search"
          autocomplete="off"
          placeholder="Rechercher par code ou désignation"
          aria-autocomplete="list"
          aria-controls="suggestions-origines"
          :aria-expanded="suggestions.length > 0"
        />
        <ul
          v-if="suggestions.length"
          id="suggestions-origines"
          class="suggestions"
          role="listbox"
        >
          <li v-for="origine in suggestions" :key="origine.id" role="presentation">
            <button type="button" role="option" @click="ajouterOrigine(origine)">
              <strong>{{ origine.code }}</strong> — {{ origine.designation }}
              <small>{{ origine.type }}</small>
            </button>
          </li>
        </ul>
        <small v-else-if="rechercheEnCours">Recherche des origines…</small>
        <small v-else-if="rechercheOrigine.trim().length >= 2">
          Aucune origine disponible ne correspond à cette recherche.
        </small>
      </div>

      <section class="origines-selectionnees" aria-labelledby="titre-origines-selectionnees">
        <h2 id="titre-origines-selectionnees">Origines rattachées ({{ origines.length }})</h2>
        <ul v-if="origines.length">
          <li v-for="origine in origines" :key="origine.id">
            <span>
              <strong>{{ origine.code }}</strong> — {{ origine.designation }}
              <small>{{ origine.type }}</small>
            </span>
            <button
              type="button"
              class="secondaire"
              :aria-label="`Retirer ${origine.code}`"
              @click="retirerOrigine(origine.id)"
            >
              Retirer
            </button>
          </li>
        </ul>
        <p v-else>Ajoutez au moins une origine pour créer le plan d’action.</p>
      </section>

      <button type="submit" class="valider" :disabled="enregistrement || !code">
        {{ enregistrement ? 'Création…' : 'Créer le plan d’action' }}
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

.champ input {
  width: 100%;
}

.dates {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(14rem, 1fr));
  gap: 1rem;
}

.zone-autocomplete {
  position: relative;
}

.suggestions {
  position: absolute;
  z-index: 1;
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

.suggestions button {
  width: 100%;
  padding: 0.6rem;
  text-align: left;
  background: transparent;
  border: 0;
  cursor: pointer;
}

.suggestions button:hover,
.suggestions button:focus-visible {
  background: var(--color-background);
}

.origines-selectionnees ul {
  display: grid;
  gap: 0.5rem;
  padding: 0;
  list-style: none;
}

.origines-selectionnees li {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 1rem;
  padding: 0.75rem;
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius);
}
</style>
